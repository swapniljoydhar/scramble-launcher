package com.scramble.launcher.ui.gate

import android.app.Application
import android.view.accessibility.AccessibilityManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.scramble.launcher.ScrambleApplication
import com.scramble.launcher.domain.gate.LoopBreaker
import com.scramble.launcher.domain.gate.MazeChallenge
import com.scramble.launcher.domain.model.AppDial
import com.scramble.launcher.data.database.CooldownDao
import com.scramble.launcher.data.database.GateLogDao
import com.scramble.launcher.data.database.LastReasonDao
import com.scramble.launcher.data.database.NotificationMetadataDao
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class GateViewModel(application: Application) : AndroidViewModel(application) {

    enum class GateStatus {
        Idle, Active, Cooldown, Aborted, Bypassed, LoopDetected, MazeUnlock
    }

    data class Chip(
        val type: String,
        val label: String
    )

    data class GateState(
        val status: GateStatus = GateStatus.Idle,
        val packageName: String? = null,
        val appLabel: String = "",
        val timerRemainingMs: Long = 0,
        val timerType: String = "2s",
        val reasonInput: String = "",
        val isCooldown: Boolean = false,
        val cooldownRemaining: Long = 0,
        val loopTriggered: Boolean = false,
        val dialDownSuggestion: String = "",
        val lastReason: String? = null,
        val abortLogged: Boolean = false,
        val bypassLogged: Boolean = false,
        val chips: List<Chip> = listOf(
            Chip("message", "Message someone"),
            Chip("kill_time", "Kill time"),
            Chip("habit", "Habit")
        ),
        val showReasonInput: Boolean = false,
        val chipRotationIndex: Int = 0,
        // --- Maze challenge (MAZE dial). mazeStepsTotal == 0 means "not a maze". ---
        val mazeStepsDone: Int = 0,
        val mazeStepsTotal: Int = 0,
        val mazeTargetTile: Int = -1,
        /** Bumped on every wrong turn; the sheet shakes in response. */
        val shakeCounter: Int = 0,
        /** Tile index to impact-flash after a wrong turn; -1 when idle. */
        val flashTile: Int = -1
    )

    private val _state = MutableStateFlow<GateState>(GateState())
    val state: StateFlow<GateState> = _state.asStateFlow()

    private val db: com.scramble.launcher.data.database.ScrambleDatabase by lazy {
        (getApplication() as ScrambleApplication).getDatabase()
    }

    private val appRepository: com.scramble.launcher.domain.repo.AppRepository by lazy {
        (getApplication() as ScrambleApplication).getAppRepository()
    }
    private val gateLogDao: GateLogDao by lazy { db.gateLogDao() }
    private val lastReasonDao: LastReasonDao by lazy { db.lastReasonDao() }
    private val cooldownDao: CooldownDao by lazy { db.cooldownDao() }
    private val notificationMetadataDao: NotificationMetadataDao by lazy { db.notificationMetadataDao() }

    companion object {
        const val GATE_TIMER_2S_MS = 2_000L
        const val GATE_TIMER_5S_MS = 5_000L
        const val COOLDOWN_MS = 10 * 60 * 1000L // 10-minute cooldown after bypass
        const val BYPASS_THRESHOLD = 3
        const val ABORT_THRESHOLD = 1
        const val LAST_REASON_TTL_MS = 24 * 60 * 60 * 1000L // 24 hours

        // Window for bypass/abort suggestions; matches the log size the old fetch counted over.
        const val SUGGESTION_LOG_WINDOW = 100

        /** Maze constants live in the pure domain object; the UI reads them from here. */
        const val MAZE_STEPS = MazeChallenge.DEFAULT_STEPS
        const val MAZE_TILES = MazeChallenge.DEFAULT_TILES
    }

    /** The live maze challenge, or null when the gate is not in maze mode. */
    private var mazeChallenge: MazeChallenge? = null

    init {
        // Start periodic cooldown cleanup
        startPeriodicCooldownCleanup()
        // Start periodic last reason TTL cleanup
        startLastReasonTTLCleanup()
    }

    fun openGate(packageName: String) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            // The gate speaks the app's name, never its package identifier.
            val app = appRepository.getApp(packageName)
            val appLabel = app?.label ?: packageName
            val isMaze = app?.frictionDial == AppDial.MAZE

            // Clean expired cooldowns
            cooldownDao.cleanExpired(now)

            val cooldownUntil = cooldownDao.getCooldown(packageName)?.cooldownUntilMs ?: 0L
            if (cooldownUntil > now) {
                _state.value = _state.value.copy(
                    status = GateStatus.Cooldown,
                    isCooldown = true,
                    cooldownRemaining = (cooldownUntil - now) / 1000,
                    packageName = packageName,
                    appLabel = appLabel
                )
                return@launch
            }

            // Only successful opens count toward the loop breaker. Thresholds and windows
            // come from LoopBreaker — one source of truth.
            val singleAppCount = gateLogDao.getOpenedCountSince(packageName, now - LoopBreaker.SINGLE_APP_WINDOW_MS)
            val totalCount = gateLogDao.getTotalOpenedSince(now - LoopBreaker.TOTAL_WINDOW_MS)

            if (LoopBreaker.shouldTrigger(singleAppCount, totalCount)) {
                val count = if (singleAppCount >= LoopBreaker.SINGLE_APP_THRESHOLD) singleAppCount else totalCount
                _state.value = _state.value.copy(
                    status = GateStatus.LoopDetected,
                    loopTriggered = true,
                    lastReason = "Opened $count times recently. Put phone down?",
                    packageName = packageName,
                    appLabel = appLabel
                )
                return@launch
            }

            val lastReason = lastReasonDao.getReason(packageName)
            
            // Disable chip rotation if TalkBack is enabled
            val talkBackEnabled = isTalkBackEnabled()
            val rotatedChips = if (talkBackEnabled) {
                _state.value.chips
            } else {
                rotateChips(_state.value.chips, _state.value.chipRotationIndex + 1)
            }
            val newRotationIndex = if (talkBackEnabled) _state.value.chipRotationIndex else (_state.value.chipRotationIndex + 1) % 3

            if (isMaze) {
                // MAZE is the hardest pause: no timer, no chips — a short sequence of
                // rings to trace. Completing it lands in MazeUnlock, which decelerates
                // over the final 150ms before launch (the finisher).
                mazeChallenge = MazeChallenge()
                _state.value = _state.value.copy(
                    status = GateStatus.Active,
                    packageName = packageName,
                    appLabel = appLabel,
                    timerRemainingMs = 0,
                    reasonInput = "",
                    lastReason = lastReason?.reason,
                    chips = emptyList(),
                    showReasonInput = false,
                    abortLogged = false,
                    bypassLogged = false,
                    mazeStepsDone = 0,
                    mazeStepsTotal = MAZE_STEPS,
                    mazeTargetTile = mazeChallenge?.targetTile ?: -1,
                    flashTile = -1
                )
                return@launch
            }
            mazeChallenge = null

            _state.value = _state.value.copy(
                status = GateStatus.Active,
                packageName = packageName,
                appLabel = appLabel,
                timerRemainingMs = GATE_TIMER_2S_MS,
                timerType = "2s",
                reasonInput = "",
                lastReason = lastReason?.reason,
                chips = rotatedChips,
                chipRotationIndex = newRotationIndex,
                showReasonInput = false,
                abortLogged = false,
                bypassLogged = false,
                mazeStepsDone = 0,
                mazeStepsTotal = 0,
                mazeTargetTile = -1,
                flashTile = -1
            )

            startTimer(packageName, GATE_TIMER_2S_MS)
        }
    }

    /**
     * Maze interaction, delegated to the pure [MazeChallenge] state machine.
     * A correct tap advances; completing all rings transitions to
     * [GateStatus.MazeUnlock] (the finisher decelerates 150ms before launch).
     * A wrong turn shakes the sheet, flashes the tile and restarts the sequence.
     */
    fun onMazeTileTap(packageName: String, tile: Int) {
        val s = _state.value
        val maze = mazeChallenge
        if (s.status != GateStatus.Active || maze == null) return
        when (maze.tap(tile)) {
            MazeChallenge.Tap.ADVANCE -> _state.value = s.copy(
                mazeStepsDone = maze.stepsDone,
                mazeTargetTile = maze.targetTile
            )
            MazeChallenge.Tap.COMPLETE -> {
                mazeChallenge = null
                _state.value = s.copy(
                    status = GateStatus.MazeUnlock,
                    mazeStepsDone = 0,
                    mazeStepsTotal = 0,
                    mazeTargetTile = -1,
                    flashTile = -1
                )
            }
            MazeChallenge.Tap.WRONG -> _state.value = s.copy(
                mazeStepsDone = 0,
                mazeTargetTile = maze.targetTile,
                shakeCounter = s.shakeCounter + 1,
                flashTile = tile
            )
        }
    }

    private fun rotateChips(chips: List<Chip>, rotation: Int): List<Chip> {
        val mod = rotation % chips.size
        return chips.drop(mod) + chips.take(mod)
    }

    private fun startTimer(packageName: String, durationMs: Long) {
        viewModelScope.launch {
            var remaining = durationMs
            while (isActive && _state.value.status == GateStatus.Active && remaining > 0) {
                delay(100)
                remaining -= 100
                // Countdown is a cool-off wait; it must NOT auto-abort. The user chooses.
                _state.value = _state.value.copy(timerRemainingMs = remaining.coerceAtLeast(0))
            }
            // Timer expired - stay in Active state, user must choose
            // Don't auto-transition to any other state
        }
    }

    fun handleChipSelection(packageName: String, chipType: String) {
        viewModelScope.launch {
            when (chipType) {
                "bypass" -> {
                    _state.value = _state.value.copy(
                        status = GateStatus.Bypassed,
                        bypassLogged = true,
                        timerRemainingMs = 0
                    )
                    logOutcome(packageName, "bypass")
                }
                "abort" -> {
                    _state.value = _state.value.copy(
                        status = GateStatus.Aborted,
                        abortLogged = true,
                        timerRemainingMs = 0
                    )
                    logOutcome(packageName, "abort")
                }
                "message", "kill_time", "habit" -> {
                    _state.value = _state.value.copy(
                        showReasonInput = true,
                        timerRemainingMs = GATE_TIMER_5S_MS,
                        timerType = "5s"
                    )
                    startTimer(packageName, GATE_TIMER_5S_MS)
                }
            }
        }
    }

    fun setReason(packageName: String, reason: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(reasonInput = reason)
        }
    }

    fun onReasonSubmitted(packageName: String) {
        viewModelScope.launch {
            logOutcome(packageName, "opened")
            _state.value = _state.value.copy(
                status = GateStatus.Idle,
                packageName = null,
                timerRemainingMs = 0,
                timerType = "2s",
                reasonInput = "",
                showReasonInput = false,
                lastReason = null,
                abortLogged = false,
                bypassLogged = false
            )
        }
    }

    fun onTripleTapHeader(packageName: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(
                status = GateStatus.Bypassed,
                bypassLogged = true,
                timerRemainingMs = 0
            )
            logOutcome(packageName, "bypass")
        }
    }

    fun onBackPressed(packageName: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(
                status = GateStatus.Aborted,
                abortLogged = true,
                timerRemainingMs = 0
            )
            logOutcome(packageName, "abort")
        }
    }

    fun onSwipeDown(packageName: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(
                status = GateStatus.Aborted,
                abortLogged = true,
                timerRemainingMs = 0
            )
            logOutcome(packageName, "abort")
        }
    }

    private suspend fun logOutcome(packageName: String, outcome: String) {
        val now = System.currentTimeMillis()
        val outcomeInt = when (outcome) {
            "bypass" -> 2
            "abort" -> 1
            else -> 0
        }

        gateLogDao.insert(
            com.scramble.launcher.data.database.GateLogEntity(
                appPackage = packageName,
                outcome = outcomeInt,
                timestamp = now
            )
        )

        if (outcome != "abort" && outcome != "bypass") {
            lastReasonDao.upsert(
                com.scramble.launcher.data.database.LastReasonEntity(
                    packageName = packageName,
                    reason = _state.value.reasonInput,
                    timestamp = now
                )
            )
        } else {
            // Delete is idempotent; no read needed to check existence.
            lastReasonDao.deleteReason(packageName)
        }

        val cooldownMs = if (outcome == "bypass") COOLDOWN_MS else 0L
        cooldownDao.upsert(
            com.scramble.launcher.data.database.CooldownEntity(
                packageName = packageName,
                cooldownUntilMs = now + cooldownMs
            )
        )

        // Opening through the gate clears the held-notification metadata for that app.
        if (outcome == "opened") {
            notificationMetadataDao.clearMetadata(packageName)
        }

        val outcomeCounts = gateLogDao.getOutcomeCountsLast(packageName, SUGGESTION_LOG_WINDOW)
            .associateBy({ it.outcome }, { it.count })
        val bypassCount = outcomeCounts[2] ?: 0
        val abortCount = outcomeCounts[1] ?: 0

        val suggestion = when {
            bypassCount >= BYPASS_THRESHOLD && abortCount <= ABORT_THRESHOLD ->
                "You've been bypassing gates frequently. Consider adjusting your friction dial."
            abortCount >= 2 ->
                "Good job avoiding gates. Keep maintaining your focus."
            else -> ""
        }
        if (suggestion.isNotBlank()) {
            _state.value = _state.value.copy(dialDownSuggestion = suggestion)
        }
    }

    private fun startPeriodicCooldownCleanup() {
        viewModelScope.launch {
            while (isActive) {
                delay(5 * 60 * 1000) // Every 5 minutes
                if (!isActive) break
                val now = System.currentTimeMillis()
                cooldownDao.cleanExpired(now)
            }
        }
    }

    private fun startLastReasonTTLCleanup() {
        viewModelScope.launch {
            while (isActive) {
                delay(60 * 60 * 1000) // Every hour
                if (!isActive) break
                val now = System.currentTimeMillis()
                lastReasonDao.deleteOldReasons(now - LAST_REASON_TTL_MS)
            }
        }
    }

    fun clearDialDownSuggestion() {
        _state.value = _state.value.copy(dialDownSuggestion = "")
    }

    fun isTalkBackEnabled(): Boolean {
        val am = getApplication<Application>().getSystemService(AccessibilityManager::class.java)
        return am.isTouchExplorationEnabled
    }

    fun reset() {
        mazeChallenge = null
        _state.value = GateState()
    }
}
