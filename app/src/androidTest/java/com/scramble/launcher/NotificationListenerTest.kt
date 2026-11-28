package com.scramble.launcher

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.scramble.launcher.service.NotificationListener
import com.scramble.launcher.service.DigestWorker
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NotificationListenerTest {

    private val context: Context = ApplicationProvider.getApplicationContext<Context>()
    private val device = UiDevice.getInstance(androidx.test.InstrumentationRegistry.getInstrumentation())

    @Test
    fun testNotificationHold() {
        // Grant notification listener permission via shell
        // adb shell cmd notification allow_listener com.scramble.launcher/.service.NotificationListener

        // Post a test notification
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "test_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "Test", NotificationManager.IMPORTANCE_DEFAULT)
            notificationManager.createNotificationChannel(channel)
        }

        val notification = Notification.Builder(context, channelId)
            .setContentTitle("Test Notification")
            .setContentText("Test content")
            .setSmallIcon(R.drawable.ic_notification)
            .build()

        notificationManager.notify(1, notification)

        // Verify metadata is stored in database
        // This would check NotificationMetadataDao
    }

    @Test
    fun testDigestDelivery() {
        // Grant notification listener permission
        // Post multiple notifications
        // Trigger DigestWorker
        // Verify digest notification appears
        // Tap digest and verify it routes through GateActivity
    }

    @Test
    fun testMetadataStoredNoContent() {
        // Verify only metadata (pkg, count, timestamps) stored, no notification text
    }

    @Test
    fun testExcludedNotifications() {
        // Test that ongoing, call, media, navigation, foreground service,
        // group summaries, bubbles, work profile notifications are excluded
    }
}