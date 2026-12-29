package com.scramble.launcher.domain.geometry

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.scramble.launcher.data.database.ScrambleDatabase
import com.scramble.launcher.data.database.SessionSeedDao
import com.scramble.launcher.data.prefs.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference

class SessionManager(
    private val context: Context,
    private val db: ScrambleDatabase,
    private val prefs: PreferencesRepository
) {

    enum class SessionMode {
        SCREEN_ON, UNLOCK, TIME_BASED
    }

    enum class DrawerGesture {
        SWIPE_UP, CUSTOM_EDGE
    }

    private val sessionSeedDao = db.sessionSeedDao()
    private val currentSessionId = AtomicReference<String?>(null)
    private val currentSeed = AtomicLong(0L)
    private var screenReceiver: BroadcastReceiver? = null
    private var unlockReceiver: BroadcastReceiver? = null
    private var timeBasedJob: Job? = null
    private var modeJob: Job? = null
    private val initializationLock = Any()
    @Volatile private var initialized = false

    private val ioScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val _sessionSeed = MutableLiveData<Long>()
    val sessionSeedLiveData: LiveData<Long> = _sessionSeed

    @Synchronized
    fun startObserving() {
        if (modeJob?.isActive == true) return
        modeJob = ioScope.launch {
            val restored = restoreLastSession()
            // let-binding keeps the posted value provably non-null (lint: NullSafeMutableLiveData)
            restored?.let { seed ->
                currentSessionId.set("last")
                currentSeed.set(seed)
                _sessionSeed.postValue(seed)
            }
            synchronized(initializationLock) { initialized = true }
            prefs.sessionMode.distinctUntilChanged().collectLatest { mode ->
                unregisterReceivers()
                registerReceivers(mode)
                if (restored == null) startNewSession()
            }
        }
    }

    private fun registerReceivers(sessionMode: SessionMode) {
        if (sessionMode == SessionMode.SCREEN_ON) {
            screenReceiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context?, intent: Intent?) {
                    if (intent?.action == Intent.ACTION_SCREEN_ON) startNewSession()
                }
            }
            context.registerReceiver(
                screenReceiver!!,
                IntentFilter(Intent.ACTION_SCREEN_ON),
                Context.RECEIVER_NOT_EXPORTED
            )
        }

        if (sessionMode == SessionMode.UNLOCK) {
            unlockReceiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context?, intent: Intent?) {
                    if (intent?.action == Intent.ACTION_USER_PRESENT) {
                        val keyguardManager = context?.getSystemService(KeyguardManager::class.java)
                        if (keyguardManager?.isKeyguardLocked != true) startNewSession()
                    }
                }
            }
            context.registerReceiver(
                unlockReceiver!!,
                IntentFilter(Intent.ACTION_USER_PRESENT),
                Context.RECEIVER_NOT_EXPORTED
            )
        }

        if (sessionMode == SessionMode.TIME_BASED) startTimeBasedTimer()
    }

    private fun unregisterReceivers() {
        screenReceiver?.let { context.unregisterReceiver(it) }
        unlockReceiver?.let { context.unregisterReceiver(it) }
        screenReceiver = null
        unlockReceiver = null
        timeBasedJob?.cancel()
        timeBasedJob = null
    }

    private fun startTimeBasedTimer() {
        timeBasedJob = ioScope.launch {
            val fourHoursMs = 4L * 60 * 60 * 1000
            while (true) {
                delay(fourHoursMs)
                startNewSession()
            }
        }
    }

    fun startNewSession() {
        if (!initialized) return
        val sessionId = java.util.UUID.randomUUID().toString()
        val seed = currentSeed.updateAndGet { previous ->
            maxOf(System.currentTimeMillis(), previous + 1L)
        }

        currentSessionId.set(sessionId)
        _sessionSeed.postValue(seed)

        ioScope.launch {
            sessionSeedDao.insert(
                com.scramble.launcher.data.database.SessionSeedEntity(
                    sessionId = sessionId,
                    seed = seed
                )
            )
            sessionSeedDao.insert(
                com.scramble.launcher.data.database.SessionSeedEntity(
                    sessionId = LAST_SESSION_KEY,
                    seed = seed
                )
            )
        }
    }

    fun getCurrentSessionId(): String {
        currentSessionId.get()?.let { return it }
        val generated = java.util.UUID.randomUUID().toString()
        return if (currentSessionId.compareAndSet(null, generated)) generated else currentSessionId.get()!!
    }

    fun getCurrentSeed(): Long = currentSeed.updateAndGet { seed ->
        if (seed == 0L) System.currentTimeMillis() else seed
    }

    fun getOrCreateSession(): Pair<String, Long> {
        val sessionId = getCurrentSessionId()
        val seed = getCurrentSeed()
        return sessionId to seed
    }

    suspend fun restoreLastSession(): Long? {
        return sessionSeedDao.getLastSeed()?.seed
    }

    companion object {
        private const val LAST_SESSION_KEY = "last"
    }
}
