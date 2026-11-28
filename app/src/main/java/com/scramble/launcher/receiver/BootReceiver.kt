package com.scramble.launcher.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.WorkManager
import com.scramble.launcher.service.DigestWorker

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            // WorkManager automatically reschedules persisted work
            // But we can ensure digest workers are scheduled
            DigestWorker.scheduleDigestWorkers(context)
        }
    }
}