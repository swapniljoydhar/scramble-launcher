package com.scramble.launcher.service

import android.app.Notification
import android.content.ComponentName
import android.content.pm.ApplicationInfo
import android.os.Build
import android.os.Process
import android.util.Log
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.scramble.launcher.ScrambleApplication
import com.scramble.launcher.data.database.NotificationMetadataDao
import com.scramble.launcher.data.prefs.PreferencesRepository
import com.scramble.launcher.domain.model.AppDial
import com.scramble.launcher.domain.quiet.QuietEligibility
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class NotificationListener : NotificationListenerService() {

    private lateinit var metadataDao: NotificationMetadataDao
    private lateinit var prefs: PreferencesRepository
    private val appRepository: com.scramble.launcher.domain.repo.AppRepository by lazy {
        (application as ScrambleApplication).getAppRepository()
    }
    private val serviceJob = SupervisorJob()
    private val ioScope = CoroutineScope(Dispatchers.IO + serviceJob)
    private var disconnectFlushJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        val app = application as ScrambleApplication
        metadataDao = app.getDatabase().notificationMetadataDao()
        prefs = app.getPreferencesRepository()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        debugTrace("posted")
        val packageName = sbn.packageName
        val notification = sbn.notification

        ioScope.launch {
            // Read current preference StateFlows so Quiet changes take effect
            // without waiting for this system service to reconnect.
            val quietEnabled = prefs.quietEnabled.first()
            if (!quietEnabled) return@launch debugTrace("ignored: quiet off")
            val isOptedIn = packageName in prefs.quietOptInPackages.first()
            val isPersonalProfile = sbn.user == Process.myUserHandle()
            if (!isOptedIn || !isPersonalProfile) return@launch debugTrace("ignored: opt-in or profile")

            // Re-check eligibility at hold time, never trusting a stale opt-in list:
            // if the app was since un-gated (or is a messaging app), it must not be held.
            val dial = prefs.dials.first()[packageName] ?: AppDial.MOVE
            if (dial != AppDial.ASK && dial != AppDial.MAZE) return@launch debugTrace("ignored: dial")
            val appInfo = runCatching { appRepository.getApp(packageName) }.getOrNull()
                ?: return@launch debugTrace("ignored: app missing")
            if (QuietEligibility.isMessagingApp(appInfo)) return@launch debugTrace("ignored: messaging app")

            if (!shouldHoldNotification(notification, quietEnabled, isOptedIn, isPersonalProfile)) {
                return@launch debugTrace("ignored: notification policy")
            }

            // One atomic SQL upsert per held notification. Persist before cancelling so a
            // listener kill in between still leaves a durable digest entry.
            metadataDao.incrementMetadata(packageName, System.currentTimeMillis())
            cancelNotification(sbn.key)
            debugTrace("held")
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        debugTrace("connected")
        disconnectFlushJob?.cancel()
        disconnectFlushJob = null
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        debugTrace("disconnected")
        disconnectFlushJob?.cancel()
        disconnectFlushJob = ioScope.launch {
            delay(DISCONNECT_FLUSH_DELAY_MS)
            flushHeldNotifications()
            requestRebind(ComponentName(this@NotificationListener, NotificationListener::class.java))
        }
    }

    private fun shouldHoldNotification(
        notification: Notification,
        quietEnabled: Boolean,
        isOptedIn: Boolean,
        isPersonalProfile: Boolean
    ): Boolean =
        NotificationHoldPolicy.shouldHold(
            quietEnabled = quietEnabled,
            isOptedIn = isOptedIn,
            isPersonalProfile = isPersonalProfile,
            isOngoing = notification.flags and Notification.FLAG_ONGOING_EVENT != 0,
            isForegroundService = notification.flags and Notification.FLAG_FOREGROUND_SERVICE != 0,
            category = notification.category,
            isGroupSummary = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
                notification.flags and Notification.FLAG_GROUP_SUMMARY != 0,
            hasBubble = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && notification.bubbleMetadata != null
        )

    private suspend fun flushHeldNotifications() {
        if (metadataDao.hasUnreadNotifications()) {
            val quietStillEnabled = prefs.quietEnabled.first()
            DigestWorker.scheduleImmediateDigest(this, deliverWhenQuietDisabled = !quietStillEnabled)
        }
    }

    override fun onDestroy() {
        disconnectFlushJob?.cancel()
        serviceJob.cancel()
        super.onDestroy()
    }

    private fun debugTrace(message: String) {
        if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) {
            Log.d("ScrambleQuietMode", message)
        }
    }

    companion object {
        private const val DISCONNECT_FLUSH_DELAY_MS = 5_000L
    }
}
