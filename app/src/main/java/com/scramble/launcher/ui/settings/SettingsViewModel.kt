package com.scramble.launcher.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.scramble.launcher.ScrambleApplication
import com.scramble.launcher.data.prefs.PreferencesRepository
import com.scramble.launcher.domain.geometry.SessionManager.DrawerGesture
import com.scramble.launcher.domain.geometry.SessionManager.SessionMode
import com.scramble.launcher.domain.model.Anchor
import com.scramble.launcher.domain.model.AppDial
import com.scramble.launcher.domain.model.AppInfo
import com.scramble.launcher.domain.quiet.QuietEligibility
import com.scramble.launcher.domain.repo.AppRepository
import com.scramble.launcher.service.DigestWorker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

data class SettingsUiState(
    val apps: List<AppInfo> = emptyList(),
    val dockApps: List<String> = emptyList(),
    val dials: Map<String, AppDial> = emptyMap(),
    val anchors: List<Anchor> = emptyList(),
    val drawerGesture: DrawerGesture = DrawerGesture.SWIPE_UP,
    val sessionMode: SessionMode = SessionMode.SCREEN_ON,
    val grayscaleEnabled: Boolean = false,
    val quietEnabled: Boolean = false,
    val quietOptInPackages: Set<String> = emptySet(),
    val iconPack: String = "",
    val iconPackPackage: String = "",
    val iconSizeDp: Int = 48,
    val timeUse24h: Boolean = true,
    val stats: Stats = Stats()
)

data class Stats(
    val abortRate: Float = 0f,
    val bypassRate: Float = 0f,
    val gatedOpensLast7Days: Int = 0,
    val totalAborts: Long = 0,
    val totalBypasses: Long = 0
)

fun modeDisplayName(mode: SessionMode): String = when (mode) {
    SessionMode.SCREEN_ON -> "Screen on"
    SessionMode.UNLOCK -> "On unlock"
    SessionMode.TIME_BASED -> "Every 4 hours"
}

fun modeDescription(mode: SessionMode): String = when (mode) {
    SessionMode.SCREEN_ON -> "New session on screen on"
    SessionMode.UNLOCK -> "New session on unlock"
    SessionMode.TIME_BASED -> "Time-based sessions (every 4 hours)"
}

// Messaging detection lives in domain/quiet/QuietEligibility.kt

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val app: ScrambleApplication = application as ScrambleApplication
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState = _uiState.asStateFlow()

    private val prefs: PreferencesRepository = app.getPreferencesRepository()
    private val appRepository: AppRepository = app.getAppRepository()
    private val gateLogDao = app.getDatabase().gateLogDao()

    init {
        loadData()
        viewModelScope.launch { appRepository.refreshApps() }
        observeStats()
        pruneQuietOptIn()
    }

    /** Drop held-app opt-ins that no longer qualify (app un-gated or uninstalled). */
    private fun pruneQuietOptIn() {
        viewModelScope.launch {
            val apps = appRepository.allApps.first()
            val current = prefs.quietOptInPackages.first()
            val pruned = QuietEligibility.pruneIneligible(current, apps)
            if (pruned != current) prefs.setQuietOptInPackages(pruned)
        }
    }

    private fun loadData() {
        viewModelScope.launch { appRepository.allApps.collect { apps -> _uiState.value = _uiState.value.copy(apps = apps) } }
        viewModelScope.launch { prefs.dials.collect { d -> _uiState.value = _uiState.value.copy(dials = d) } }
        viewModelScope.launch { prefs.dockApps.collect { packages -> _uiState.value = _uiState.value.copy(dockApps = packages) } }
        viewModelScope.launch { prefs.anchors.collect { a -> _uiState.value = _uiState.value.copy(anchors = a) } }
        viewModelScope.launch { prefs.drawerGesture.collect { g -> _uiState.value = _uiState.value.copy(drawerGesture = g) } }
        viewModelScope.launch { prefs.sessionMode.collect { m -> _uiState.value = _uiState.value.copy(sessionMode = m) } }
        viewModelScope.launch { prefs.grayscaleEnabled.collect { e -> _uiState.value = _uiState.value.copy(grayscaleEnabled = e) } }
        viewModelScope.launch { prefs.quietEnabled.collect { e -> _uiState.value = _uiState.value.copy(quietEnabled = e) } }
        viewModelScope.launch { prefs.quietOptInPackages.collect { p -> _uiState.value = _uiState.value.copy(quietOptInPackages = p) } }
        viewModelScope.launch { prefs.iconPack.collect { p -> _uiState.value = _uiState.value.copy(iconPack = p) } }
        viewModelScope.launch { prefs.iconPackPackage.collect { p -> _uiState.value = _uiState.value.copy(iconPackPackage = p) } }
        viewModelScope.launch { prefs.iconSizeDp.collect { s -> _uiState.value = _uiState.value.copy(iconSizeDp = s) } }
        viewModelScope.launch { prefs.timeUse24h.collect { v -> _uiState.value = _uiState.value.copy(timeUse24h = v) } }
    }

    private fun observeStats() {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val weekStart = now - TimeUnit.DAYS.toMillis(7)
            gateLogDao.getLogsSince(weekStart).collect { weekLogs ->
                val totalGatedOpens = weekLogs.count { it.outcome == 0 }
                val totalAborts = weekLogs.count { it.outcome == 1 }
                val totalBypasses = weekLogs.count { it.outcome == 2 }
                val totalInteractions = totalGatedOpens + totalAborts + totalBypasses

                val abortRate = if (totalInteractions > 0) totalAborts.toFloat() / totalInteractions * 100 else 0f
                val bypassRate = if (totalInteractions > 0) totalBypasses.toFloat() / totalInteractions * 100 else 0f
                _uiState.value = _uiState.value.copy(
                    stats = Stats(
                        abortRate = abortRate,
                        bypassRate = bypassRate,
                        gatedOpensLast7Days = totalGatedOpens,
                        totalAborts = totalAborts.toLong(),
                        totalBypasses = totalBypasses.toLong()
                    )
                )
            }
        }
    }

    fun setDial(packageName: String, dial: AppDial) {
        viewModelScope.launch {
            prefs.setDial(packageName, dial)
            // An app that leaves the gated set can no longer hold notifications;
            // release any outstanding opt-in instead of leaking it.
            if (dial != AppDial.ASK && dial != AppDial.MAZE) {
                prefs.removeQuietOptInPackage(packageName)
            }
        }
    }

    fun toggleDockApp(packageName: String) {
        val selected = _uiState.value.dockApps.toMutableList()
        if (packageName in selected) selected.remove(packageName)
        else if (selected.size < 5) selected.add(packageName)
        viewModelScope.launch { prefs.setDockApps(selected) }
    }

    fun reorderAnchors(from: Int, to: Int) {
        viewModelScope.launch {
            val current = _uiState.value.anchors.toMutableList()
            val item = current.removeAt(from)
            current.add(to, item)
            val reindexed = current.mapIndexed { index, anchor -> anchor.copy(position = index) }
            prefs.setAnchors(reindexed)
            _uiState.value = _uiState.value.copy(anchors = reindexed)
        }
    }

    fun removeAnchor(packageName: String) {
        viewModelScope.launch {
            val current = _uiState.value.anchors.filter { it.packageName != packageName }
                .mapIndexed { index, anchor -> anchor.copy(position = index) }
            prefs.setAnchors(current)
            prefs.removeQuietOptInPackage(packageName)
            _uiState.value = _uiState.value.copy(anchors = current)
        }
    }

    fun addAnchor(packageName: String) {
        viewModelScope.launch {
            val current = _uiState.value.anchors.toMutableList()
            if (current.size < 5 && current.none { it.packageName == packageName }) {
                current.add(Anchor(packageName = packageName, position = current.size))
                prefs.setAnchors(current)
                _uiState.value = _uiState.value.copy(anchors = current)
            }
        }
    }

    fun setDrawerGesture(gesture: DrawerGesture) {
        viewModelScope.launch {
            prefs.setDrawerGesture(gesture)
            _uiState.value = _uiState.value.copy(drawerGesture = gesture)
        }
    }

    fun setSessionMode(mode: SessionMode) {
        viewModelScope.launch {
            prefs.setSessionMode(mode)
            _uiState.value = _uiState.value.copy(sessionMode = mode)
        }
    }

    fun setGrayscaleEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setGrayscaleEnabled(enabled)
            _uiState.value = _uiState.value.copy(grayscaleEnabled = enabled)
        }
    }

    fun setQuietEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setQuietEnabled(enabled)
            _uiState.value = _uiState.value.copy(quietEnabled = enabled)
            if (enabled) {
                DigestWorker.scheduleDigestWorkers(getApplication())
            } else {
                DigestWorker.cancelDigestWorkers(getApplication())
                DigestWorker.scheduleImmediateDigest(
                    getApplication(),
                    deliverWhenQuietDisabled = true
                )
            }
        }
    }

    fun setQuietOptIn(packageName: String, optedIn: Boolean) {
        viewModelScope.launch {
            if (optedIn) {
                prefs.addQuietOptInPackage(packageName)
            } else {
                prefs.removeQuietOptInPackage(packageName)
            }
            val current = _uiState.value.quietOptInPackages.toMutableSet()
            if (optedIn) current.add(packageName) else current.remove(packageName)
            _uiState.value = _uiState.value.copy(quietOptInPackages = current)
        }
    }

    fun setIconPack(pack: String) {
        viewModelScope.launch {
            prefs.setIconPack(pack)
            _uiState.value = _uiState.value.copy(iconPack = pack)
        }
    }

    fun setIconPackPackage(packageName: String) {
        viewModelScope.launch {
            prefs.setIconPackPackage(packageName)
            _uiState.value = _uiState.value.copy(iconPackPackage = packageName)
        }
    }

    fun setIconSizeDp(size: Int) {
        val safeSize = size.coerceIn(40, 72)
        _uiState.value = _uiState.value.copy(iconSizeDp = safeSize)
        viewModelScope.launch { prefs.setIconSizeDp(safeSize) }
    }

    fun setTimeUse24h(use24h: Boolean) {
        _uiState.value = _uiState.value.copy(timeUse24h = use24h)
        viewModelScope.launch { prefs.setTimeUse24h(use24h) }
    }
}
