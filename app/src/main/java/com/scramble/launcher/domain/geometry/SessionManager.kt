package com.scramble.launcher.domain.geometry

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleObserver
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.OnLifecycleEvent
import com.scramble.launcher.data.database.ScrambleDatabase
import com.scramble.launcher.data.database.SessionSeedDao
import com.scramble.launcher.data.prefs.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import java.util.concurrent.atomic.AtomicReference

class SessionManager(
    private val context: Context,
    private val db: ScrambleDatabase,
    private val prefs: PreferencesRepository
) : LifecycleObserver {

    enum class SessionMode {
        SCREEN_ON, UNLOCK, TIME_BASED
    }

    enum class DrawerGesture {
        SWIPE_UP, CUSTOM_EDGE
    }

    private val sessionSeedDao = db.sessionSeedDao()
    private val currentSessionId = AtomicReference<String>()
    private val currentSeed = AtomicReference<Long>()
    private var screenReceiver: BroadcastReceiver? = null
    private var unlockReceiver: BroadcastReceiver? = null
    private var timeBasedJob: Job? = null

    private val ioScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val _sessionSeed = MutableLiveData<Long>()
    val sessionSeedLiveData: LiveData<Long> = _sessionSeed

    @OnLifecycleEvent(Lifecycle.Event.ON_START)
    fun onStart() {
        registerReceivers()
    }

    @OnLifecycleEvent(Lifecycle.Event.ON_STOP)
    fun onStop() {
        unregisterReceivers()
    }

    private fun registerReceivers() {
        ioScope.launch {
            val sessionMode = prefs.sessionMode.first()

            // Register screen receiver for SCREEN_ON and TIME_BASED modes
            if (sessionMode == SessionMode.SCREEN_ON || sessionMode == SessionMode.TIME_BASED) {
                screenReceiver = object : BroadcastReceiver() {
                    override fun onReceive(context: Context?, intent: Intent?) {
                        when (intent?.action) {
                            Intent.ACTION_SCREEN_ON -> {
                                if (sessionMode == SessionMode.SCREEN_ON) {
                                    startNewSession()
                                }
                                // For TIME_BASED, screen on doesn't trigger new session
                                // but we track it for potential future use
                            }
                            Intent.ACTION_SCREEN_OFF -> {
                                // Session ends on screen off for SCREEN_ON mode
                            }
                        }
                    }
                }
                context.registerReceiver(
                    screenReceiver!!,
                    IntentFilter().apply {
                        addAction(Intent.ACTION_SCREEN_ON)
                        addAction(Intent.ACTION_SCREEN_OFF)
                    },
                    Context.RECEIVER_NOT_EXPORTED
                )
            }

            if (sessionMode == SessionMode.UNLOCK) {
                unlockReceiver = object : BroadcastReceiver() {
                    override fun onReceive(context: Context?, intent: Intent?) {
                        if (intent?.action == Intent.ACTION_USER_PRESENT) {
                            val keyguardManager = context?.getSystemService(KeyguardManager::class.java)
                            if (keyguardManager?.isKeyguardLocked != true) {
                                startNewSession()
                            }
                        }
                    }
                }
                context.registerReceiver(
                    unlockReceiver!!,
                    IntentFilter().apply {
                        addAction(Intent.ACTION_USER_PRESENT)
                    },
                    Context.RECEIVER_NOT_EXPORTED
                )
            }

            // Start time-based session timer
            if (sessionMode == SessionMode.TIME_BASED) {
                startTimeBasedTimer()
            }
        }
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
            val job = coroutineContext[Job]!!
            while (job.isActive) {
                // Wait for 4 hours (configurable later)
                val fourHoursMs = 4L * 60 * 60 * 1000
                val startTime = System.currentTimeMillis()
                
                while (job.isActive && System.currentTimeMillis() - startTime < fourHoursMs) {
                    delay(60_000) // Check every minute
                    
                    // Check if mode changed - use a fresh flow collection
                    val currentMode = prefs.sessionMode.first()
                    if (currentMode != SessionMode.TIME_BASED) {
                        return@launch
                    }
                }

                if (job.isActive) {
                    startNewSession()
                }
            }
        }
    }

    fun startNewSession() {
        val sessionId = java.util.UUID.randomUUID().toString()
        val seed = System.currentTimeMillis()

        currentSessionId.set(sessionId)
        currentSeed.set(seed)
        _sessionSeed.postValue(seed)

        ioScope.launch {
            sessionSeedDao.insert(
                com.scramble.launcher.data.database.SessionSeedEntity(
                    sessionId = sessionId,
                    seed = seed
                )
            )
        }
    }

    fun getCurrentSessionId(): String {
        var id = currentSessionId.getAndSet(java.util.UUID.randomUUID().toString())
        if (id.isNullOrEmpty()) {
            id = java.util.UUID.randomUUID().toString()
            currentSessionId.set(id)
        }
        return id!!
    }

    fun getCurrentSeed(): Long {
        var seed = currentSeed.getAndSet(System.currentTimeMillis())
        if (seed == 0L) {
            seed = System.currentTimeMillis()
            currentSeed.set(seed)
        }
        return seed
    }

    fun getOrCreateSession(): Pair<String, Long> {
        val sessionId = getCurrentSessionId()
        val seed = getCurrentSeed()
        return sessionId to seed
    }

    suspend fun restoreLastSession(): Long? {
        return sessionSeedDao.getSeed("last")?.seed
    }
}