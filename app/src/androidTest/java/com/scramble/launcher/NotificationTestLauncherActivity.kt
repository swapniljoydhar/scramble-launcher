package com.scramble.launcher

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import android.os.Bundle
import android.util.Log

/** Launcher entry used only so the instrumentation APK is visible to LauncherApps. */
class NotificationTestLauncherActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val manager = getSystemService(NotificationManager::class.java)
        if (intent.action == ACTION_CANCEL) {
            Log.d("ScrambleQuietFixture", "cancel")
            manager.cancel(NOTIFICATION_ID)
            finish()
            return
        }
        Log.d("ScrambleQuietFixture", "post")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Quiet Mode test", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        manager.notify(
            NOTIFICATION_ID,
            Notification.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.stat_notify_more)
                .setContentTitle("Private test title")
                .setContentText("Private test text must not enter Scramble storage")
                .build()
        )
        finish()
    }

    companion object {
        const val ACTION_CANCEL = "com.scramble.launcher.test.CANCEL_QUIET_NOTIFICATION"
        const val CHANNEL_ID = "scramble_quiet_e2e"
        const val NOTIFICATION_ID = 731_004
    }
}
