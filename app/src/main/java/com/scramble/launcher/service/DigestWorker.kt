package com.scramble.launcher.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.scramble.launcher.R
import com.scramble.launcher.ScrambleApplication
import com.scramble.launcher.data.database.NotificationMetadataDao
import com.scramble.launcher.data.database.NotificationMetadataEntity
import com.scramble.launcher.data.database.ScrambleDatabase
import com.scramble.launcher.ui.gate.GateActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

class DigestWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    companion object {
        private val CHANNEL_ID = "scramble_digest"
        private val WORK_NAME = "digest_worker"
        private const val IMMEDIATE_WORK_NAME = "immediate_digest"
        private const val DIGEST_GROUP = "scramble_digest_group"
        private const val SUMMARY_ID = 1001
        private val DAILY_WINDOWS = arrayOf(9 * 60, 14 * 60, 20 * 60) // 9am, 2pm, 8pm in minutes

        fun scheduleDigestWorkers(context: Context) {
            val workManager = WorkManager.getInstance(context)

            DAILY_WINDOWS.forEachIndexed { index, windowMinutes ->
                val delayMinutes = calculateDelayToNextWindow(windowMinutes)
                workManager.enqueueUniqueWork(
                    "$WORK_NAME$index",
                    androidx.work.ExistingWorkPolicy.REPLACE,
                    androidx.work.OneTimeWorkRequestBuilder<DigestWorker>()
                        .setInitialDelay(delayMinutes.toLong(), TimeUnit.MINUTES)
                        .build()
                )
            }
        }

        fun cancelDigestWorkers(context: Context) {
            val workManager = WorkManager.getInstance(context)
            DAILY_WINDOWS.indices.forEach { index -> workManager.cancelUniqueWork("$WORK_NAME$index") }
            workManager.cancelUniqueWork(IMMEDIATE_WORK_NAME)
        }

        fun scheduleImmediateDigest(context: Context, deliverWhenQuietDisabled: Boolean = false) {
            val request = androidx.work.OneTimeWorkRequestBuilder<DigestWorker>()
            if (deliverWhenQuietDisabled) {
                request.setInputData(androidx.work.Data.Builder().putBoolean("deliver_when_quiet_disabled", true).build())
            }
            WorkManager.getInstance(context).enqueueUniqueWork(
                IMMEDIATE_WORK_NAME,
                androidx.work.ExistingWorkPolicy.REPLACE,
                request.build()
            )
        }

        private fun calculateDelayToNextWindow(windowMinutes: Int): Long {
            val now = java.util.Calendar.getInstance()
            val currentMinutes = now.get(java.util.Calendar.HOUR_OF_DAY) * 60 + now.get(java.util.Calendar.MINUTE)
            var delay = windowMinutes - currentMinutes
            if (delay <= 0) {
                delay += 24 * 60
            }
            return delay.toLong()
        }
    }

    private lateinit var db: ScrambleDatabase
    private lateinit var metadataDao: NotificationMetadataDao

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val app = applicationContext as? ScrambleApplication
        if (app == null) return@withContext Result.failure()

        db = app.getDatabase()
        metadataDao = db.notificationMetadataDao()

        val deliverWhenQuietDisabled = inputData.getBoolean("deliver_when_quiet_disabled", false)
        if (!app.getPreferencesRepository().quietEnabled.first() && !deliverWhenQuietDisabled) {
            return@withContext Result.success()
        }

        val metadataList = metadataDao.getAllMetadata().first().filter { it.count > 0 }
        if (metadataList.isEmpty()) {
            return@withContext if (deliverWhenQuietDisabled) Result.success() else scheduleAllDailyWindows()
        }

        return@withContext buildAndSendDigest(metadataList)
    }

    private suspend fun buildAndSendDigest(metadataList: List<NotificationMetadataEntity>): Result {
        val notificationManager = applicationContext.getSystemService(NotificationManager::class.java)
        createNotificationChannel(notificationManager)

        val notificationManagerCompat = NotificationManagerCompat.from(applicationContext)
        val hasPostPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!hasPostPermission || !notificationManagerCompat.areNotificationsEnabled()) {
            // Keep metadata until the user allows delivery; the next scheduled
            // window will retry without losing the held notifications.
            return scheduleAllDailyWindows()
        }

        val orderedMetadata = metadataList.sortedByDescending { it.count }
        val targetPackage = orderedMetadata.first().packageName
        val appNames = orderedMetadata.associate { it.packageName to appLabel(it.packageName) }
        val activeTags = orderedMetadata.mapTo(mutableSetOf()) { notificationTag(it.packageName) }
        notificationManager.activeNotifications
            .filter { DigestNotificationPolicy.isStale(
                it.groupKey, DIGEST_GROUP, it.id, SUMMARY_ID, it.tag, activeTags
            ) }
            .forEach { notificationManager.cancel(it.tag, it.id) }

        orderedMetadata.forEach { metadata ->
            val name = appNames.getValue(metadata.packageName)
            val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(name)
                .setContentText("${metadata.count} notifications held while you focused")
                .setGroup(DIGEST_GROUP)
                .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_SUMMARY)
                .setContentIntent(gatePendingIntent(metadata.packageName))
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .build()
            notificationManager.notify(notificationTag(metadata.packageName), notificationId(metadata.packageName), notification)
        }

        val total = orderedMetadata.sumOf { it.count }
        val summaryText = "${orderedMetadata.size} apps · $total notifications held"
        val summary = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Scramble Digest")
            .setContentText(summaryText)
            .setStyle(NotificationCompat.InboxStyle().setSummaryText(summaryText).also { style ->
                orderedMetadata.take(5).forEach { style.addLine("${appNames.getValue(it.packageName)} · ${it.count}") }
            })
            .setGroup(DIGEST_GROUP)
            .setGroupSummary(true)
            .setContentIntent(gatePendingIntent(targetPackage))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        notificationManager.notify(DIGEST_GROUP, SUMMARY_ID, summary)

        // Clear only after Android accepted the summary and its per-app entries.
        metadataList.forEach { metadataDao.clearMetadata(it.packageName) }

        return scheduleAllDailyWindows()
    }

    private fun gatePendingIntent(packageName: String): PendingIntent {
        val intent = Intent(applicationContext, GateActivity::class.java).apply {
            putExtra(GateActivity.EXTRA_TARGET_PACKAGE, packageName)
            data = android.net.Uri.Builder()
                .scheme("scramble")
                .authority("digest")
                .appendPath(packageName)
                .build()
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        return PendingIntent.getActivity(
            applicationContext,
            packageName.hashCode(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun notificationTag(packageName: String) = "scramble_digest:$packageName"

    private fun notificationId(packageName: String) = packageName.hashCode().and(Int.MAX_VALUE).coerceAtLeast(1)

    private fun appLabel(packageName: String): String = runCatching {
        val info = applicationContext.packageManager.getApplicationInfo(packageName, 0)
        info.loadLabel(applicationContext.packageManager).toString()
    }.getOrDefault(packageName)

    private suspend fun scheduleAllDailyWindows(): Result {
        val app = applicationContext as? ScrambleApplication ?: return Result.failure()
        if (!app.getPreferencesRepository().quietEnabled.first()) return Result.success()
        val workManager = WorkManager.getInstance(applicationContext)
        
        DAILY_WINDOWS.forEachIndexed { index, windowMinutes ->
            val delayMinutes = calculateDelayToNextWindow(windowMinutes)
            workManager.enqueueUniqueWork(
                "$WORK_NAME$index",
                androidx.work.ExistingWorkPolicy.REPLACE,
                androidx.work.OneTimeWorkRequestBuilder<DigestWorker>()
                    .setInitialDelay(delayMinutes.toLong(), TimeUnit.MINUTES)
                    .build()
            )
        }

        return Result.success()
    }

    private fun calculateDelayToNextWindow(windowMinutes: Int): Long {
        val now = java.util.Calendar.getInstance()
        val currentMinutes = now.get(java.util.Calendar.HOUR_OF_DAY) * 60 + now.get(java.util.Calendar.MINUTE)
        var delay = windowMinutes - currentMinutes
        if (delay <= 0) {
            delay += 24 * 60
        }
        return delay.toLong()
    }

    private fun createNotificationChannel(notificationManager: NotificationManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Scramble Digests",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Daily notification digests"
            }
            notificationManager.createNotificationChannel(channel)
        }
    }
}
