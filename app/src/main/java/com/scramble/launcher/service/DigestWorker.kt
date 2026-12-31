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
import com.scramble.launcher.data.database.AppDao
import com.scramble.launcher.data.database.NotificationMetadataDao
import com.scramble.launcher.data.database.NotificationMetadataEntity
import com.scramble.launcher.data.database.ScrambleDatabase
import com.scramble.launcher.ui.gate.GateActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit

internal fun formatDigestTimestamp(
    timestamp: Long,
    use24Hour: Boolean,
    zoneId: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault()
): String {
    val pattern = if (use24Hour) "HH:mm" else "h:mm a"
    return DateTimeFormatter.ofPattern(pattern, locale)
        .format(Instant.ofEpochMilli(timestamp).atZone(zoneId))
}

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

        fun scheduleDigestWorkers(context: Context) = enqueueDailyWindows(context)

        private fun enqueueDailyWindows(context: Context) {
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
    private lateinit var appDao: AppDao

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val app = applicationContext as? ScrambleApplication
        if (app == null) return@withContext Result.failure()

        db = app.getDatabase()
        metadataDao = db.notificationMetadataDao()
        appDao = db.appDao()

        val deliverWhenQuietDisabled = inputData.getBoolean("deliver_when_quiet_disabled", false)
        if (!app.getPreferencesRepository().quietEnabled.first() && !deliverWhenQuietDisabled) {
            return@withContext Result.success()
        }

        // The "count > 0" filter runs in SQL instead of fetching every row and filtering in memory.
        val metadataList = metadataDao.getPackagesWithUnreadNotifications().first()
        if (metadataList.isEmpty()) {
            return@withContext if (deliverWhenQuietDisabled) Result.success() else scheduleAllDailyWindows()
        }

        val use24Hour = app.getPreferencesRepository().timeUse24h.first()
        return@withContext buildAndSendDigest(metadataList, use24Hour)
    }

    private suspend fun buildAndSendDigest(
        metadataList: List<NotificationMetadataEntity>,
        use24Hour: Boolean
    ): Result {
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
        // One batched label query; PackageManager only for packages missing from the apps table.
        val storedLabels = appDao.getLabelsForPackages(orderedMetadata.map { it.packageName })
            .associate { it.packageName to it.label }
        val appNames = orderedMetadata.associate {
            it.packageName to (storedLabels[it.packageName] ?: appLabel(it.packageName))
        }
        val activeTags = orderedMetadata.mapTo(mutableSetOf()) { notificationTag(it.packageName) }
        notificationManager.activeNotifications
            .filter { DigestNotificationPolicy.isStale(
                it.groupKey, DIGEST_GROUP, it.id, SUMMARY_ID, it.tag, activeTags
            ) }
            .forEach { notificationManager.cancel(it.tag, it.id) }

        orderedMetadata.forEach { metadata ->
            val name = appNames.getValue(metadata.packageName)
            val lastHeldAt = formatDigestTimestamp(metadata.lastTimestamp, use24Hour)
            val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(name)
                .setContentText("${metadata.count} held · last at $lastHeldAt")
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
                orderedMetadata.take(5).forEach {
                    val lastHeldAt = formatDigestTimestamp(it.lastTimestamp, use24Hour)
                    style.addLine("${appNames.getValue(it.packageName)} · ${it.count} · $lastHeldAt")
                }
            })
            .setGroup(DIGEST_GROUP)
            .setGroupSummary(true)
            .setContentIntent(gatePendingIntent(targetPackage))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        notificationManager.notify(DIGEST_GROUP, SUMMARY_ID, summary)

        // Clear only after Android accepted the summary and its per-app entries — one batched DELETE.
        metadataDao.clearMetadataForPackages(metadataList.map { it.packageName })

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
        enqueueDailyWindows(applicationContext)
        return Result.success()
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
