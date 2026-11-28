package com.scramble.launcher.service

import android.app.Notification
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.os.UserHandle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.work.WorkManager
import com.scramble.launcher.ScrambleApplication
import com.scramble.launcher.data.database.NotificationMetadataDao
import com.scramble.launcher.data.database.NotificationMetadataEntity
import com.scramble.launcher.data.database.ScrambleDatabase
import com.scramble.launcher.data.prefs.PreferencesRepository
import com.scramble.launcher.ui.gate.GateActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class NotificationListener : NotificationListenerService() {

    private lateinit var db: ScrambleDatabase
    private lateinit var metadataDao: NotificationMetadataDao
    private lateinit var prefs: PreferencesRepository
    private val ioScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val heldPackages = mutableSetOf<String>()
    private var disconnectFlushPending = false
    private var quietOptInPackagesCache = emptySet<String>()
    private var packageManager: PackageManager? = null

    override fun onCreate() {
        super.onCreate()
        val app = application as ScrambleApplication
        db = app.getDatabase()
        metadataDao = db.notificationMetadataDao()
        prefs = app.getPreferencesRepository()
        packageManager = application.packageManager
        updateQuietOptInCache()
    }

    private fun updateQuietOptInCache() {
        ioScope.launch {
            quietOptInPackagesCache = prefs.quietOptInPackages.first()
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val pkg = sbn.packageName
        val notification = sbn.notification

        if (!shouldHoldNotification(pkg, notification)) {
            return
        }

        cancelNotification(sbn.key)

        ioScope.launch {
            val existing = metadataDao.getMetadata(pkg)
            val now = System.currentTimeMillis()
            val updated = if (existing != null) {
                existing.copy(
                    count = existing.count + 1,
                    lastTimestamp = now,
                    firstTimestamp = if (existing.firstTimestamp == 0L) now else existing.firstTimestamp
                )
            } else {
                NotificationMetadataEntity(
                    packageName = pkg,
                    count = 1,
                    firstTimestamp = now,
                    lastTimestamp = now
                )
            }
            metadataDao.upsert(updated)
            heldPackages.add(pkg)
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        val pkg = sbn.packageName
        ioScope.launch {
            val existing = metadataDao.getMetadata(pkg)
            if (existing != null && existing.count > 0) {
                metadataDao.upsert(existing.copy(count = existing.count - 1))
            }
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        disconnectFlushPending = false
        updateQuietOptInCache()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        ioScope.launch {
            disconnectFlushPending = true
            delay(5000)
            if (disconnectFlushPending) {
                flushHeldNotifications()
                requestRebind(ComponentName(this@NotificationListener, NotificationListener::class.java))
            }
        }
    }

    private fun shouldHoldNotification(pkg: String, notification: Notification): Boolean {
        if (pkg !in quietOptInPackagesCache) return false

        // Exclude ongoing/foreground service notifications
        if (notification.flags and Notification.FLAG_ONGOING_EVENT != 0) return false
        if (notification.flags and Notification.FLAG_FOREGROUND_SERVICE != 0) return false

        // Exclude specific categories
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (notification.category == Notification.CATEGORY_CALL) return false
            if (notification.category == Notification.CATEGORY_NAVIGATION) return false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            if (notification.category == "media") return false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return false
            if (notification.bubbleMetadata != null) return false
        }

        // Exclude work profile by default (check if package is from work profile)
        if (isWorkProfilePackage(pkg)) return false

        return true
    }

    private fun isWorkProfilePackage(packageName: String): Boolean {
        val pm = packageManager
        if (pm == null) return false
        try {
            val appInfo = pm.getApplicationInfo(packageName, 0)
            // Check if the app is from a different user (work profile)
            // Use UserHandle to compare user IDs
            val currentUser = Process.myUserHandle()
            val appUser = UserHandle.getUserHandleForUid(appInfo.uid)
            return !currentUser.equals(appUser)
        } catch (e: PackageManager.NameNotFoundException) {
            return false
        }
    }

    private fun flushHeldNotifications() {
        if (heldPackages.isEmpty()) return

        ioScope.launch {
            val metadataList = heldPackages.mapNotNull { metadataDao.getMetadata(it) }
            if (metadataList.isNotEmpty()) {
                val workManager = WorkManager.getInstance(this@NotificationListener)
                DigestWorker.scheduleImmediateDigest(this@NotificationListener, metadataList)
            }
            heldPackages.clear()
        }
    }

    fun clearPackageMetadata(packageName: String) {
        ioScope.launch {
            metadataDao.clearMetadata(packageName)
            heldPackages.remove(packageName)
        }
    }
}