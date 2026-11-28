package com.scramble.launcher.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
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
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

class DigestWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    companion object {
        private val CHANNEL_ID = "scramble_digest"
        private val WORK_NAME = "digest_worker"
        private val DAILY_WINDOWS = arrayOf(9 * 60, 14 * 60, 20 * 60) // 9am, 2pm, 8pm in minutes

        fun scheduleDigestWorkers(context: Context) {
            val workManager = WorkManager.getInstance(context)
            workManager.cancelUniqueWork(WORK_NAME)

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

        fun scheduleImmediateDigest(context: Context, metadataList: List<NotificationMetadataEntity>) {
            val workManager = WorkManager.getInstance(context)
            val inputData = androidx.work.Data.Builder()
                .putString("metadata", metadataList.map { "${it.packageName}:${it.count}:${it.firstTimestamp}:${it.lastTimestamp}" }.joinToString("|"))
                .build()

            workManager.enqueueUniqueWork(
                "immediate_digest",
                androidx.work.ExistingWorkPolicy.REPLACE,
                androidx.work.OneTimeWorkRequestBuilder<DigestWorker>()
                    .setInputData(inputData)
                    .build()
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

        val inputMetadata = inputData.getString("metadata")
        if (inputMetadata != null && inputMetadata.isNotBlank()) {
            return@withContext buildAndSendDigest(inputMetadata)
        }

        val allMetadata = metadataDao.getAllMetadata().firstOrNull() ?: emptyList()
        if (allMetadata.isEmpty()) {
            return@withContext scheduleAllDailyWindows()
        }

        val metadataString = allMetadata.map { "${it.packageName}:${it.count}:${it.firstTimestamp}:${it.lastTimestamp}" }.joinToString("|")
        return@withContext buildAndSendDigest(metadataString)
    }

    private suspend fun buildAndSendDigest(metadataString: String): Result {
        val metadataList = metadataString.split("|").mapNotNull { part ->
            val parts = part.split(":")
            if (parts.size == 4) {
                NotificationMetadataEntity(
                    packageName = parts[0],
                    count = parts[1].toIntOrNull() ?: 0,
                    firstTimestamp = parts[2].toLongOrNull() ?: 0,
                    lastTimestamp = parts[3].toLongOrNull() ?: 0
                )
            } else null
        }.filter { it.count > 0 }

        if (metadataList.isEmpty()) return Result.success()

        val notificationManager = applicationContext.getSystemService(NotificationManager::class.java)
        createNotificationChannel(notificationManager)

        val contentText = metadataList.joinToString("\n") { "${it.packageName}: ${it.count} notifications" }
        val summaryText = "${metadataList.size} apps, ${metadataList.sumOf { it.count }} notifications"

        val intent = Intent(applicationContext, GateActivity::class.java).apply {
            putExtra("digest_metadata", metadataString)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Scramble Digest")
            .setContentText(summaryText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        notificationManager.notify(1001, notification)

        // Clear metadata after sending digest
        metadataList.forEach { metadataDao.clearMetadata(it.packageName) }

        // Schedule all daily windows after sending digest
        return scheduleAllDailyWindows()
    }

    private suspend fun scheduleAllDailyWindows(): Result {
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