package com.scramble.launcher.service

import android.app.Notification
import android.content.ComponentName
import android.os.Build
import android.os.Process
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.scramble.launcher.ScrambleApplication
import com.scramble.launcher.data.database.NotificationMetadataDao
import com.scramble.launcher.data.database.NotificationMetadataEntity
import com.scramble.launcher.data.prefs.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class NotificationListener : NotificationListenerService() {

    private lateinit var metadataDao: NotificationMetadataDao
    private lateinit var prefs: PreferencesRepository
    private val serviceJob = SupervisorJob()
    private val ioScope = CoroutineScope(Dispatchers.IO + serviceJob)
    private val heldPackages = mutableSetOf<String>()
    private val heldPackagesMutex = Mutex()
    private var disconnectFlushJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        val app = application as ScrambleApplication
        metadataDao = app.getDatabase().notificationMetadataDao()
        prefs = app.getPreferencesRepository()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val packageName = sbn.packageName
        val notification = sbn.notification

        ioScope.launch {
            // Read current preference StateFlows so Quiet changes take effect
            // without waiting for this system service to reconnect.
            val quietEnabled = prefs.quietEnabled.first()
            val isOptedIn = packageName in prefs.quietOptInPackages.first()
            val isPersonalProfile = sbn.user == Process.myUserHandle()
            if (!shouldHoldNotification(notification, quietEnabled, isOptedIn, isPersonalProfile)) return@launch

            heldPackagesMutex.withLock {
                val existing = metadataDao.getMetadata(packageName)
                val now = System.currentTimeMillis()
                val updated = if (existing != null) {
                    existing.copy(
                        count = existing.count + 1,
                        firstTimestamp = if (existing.firstTimestamp == 0L) now else existing.firstTimestamp,
                        lastTimestamp = now
                    )
                } else {
                    NotificationMetadataEntity(
                        packageName = packageName,
                        count = 1,
                        firstTimestamp = now,
                        lastTimestamp = now
                    )
                }
                metadataDao.upsert(updated)
                heldPackages.add(packageName)
            }
            // Persist first: if Android kills the listener between these calls,
            // the notification still has a durable digest entry.
            cancelNotification(sbn.key)
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        disconnectFlushJob?.cancel()
        disconnectFlushJob = null
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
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
        val packages = heldPackagesMutex.withLock {
            heldPackages.toList().also { heldPackages.clear() }
        }
        val hasHeldMetadata = packages.any { (metadataDao.getMetadata(it)?.count ?: 0) > 0 }
        if (hasHeldMetadata) {
            val quietStillEnabled = prefs.quietEnabled.first()
            DigestWorker.scheduleImmediateDigest(this, deliverWhenQuietDisabled = !quietStillEnabled)
        }
    }

    fun clearPackageMetadata(packageName: String) {
        ioScope.launch {
            metadataDao.clearMetadata(packageName)
            heldPackagesMutex.withLock { heldPackages.remove(packageName) }
        }
    }

    override fun onDestroy() {
        disconnectFlushJob?.cancel()
        serviceJob.cancel()
        super.onDestroy()
    }

    companion object {
        private const val DISCONNECT_FLUSH_DELAY_MS = 5_000L
    }
}
