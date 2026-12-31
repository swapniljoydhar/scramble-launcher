package com.scramble.launcher

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.scramble.launcher.domain.model.AppDial
import com.scramble.launcher.service.DigestWorker
import com.scramble.launcher.ui.gate.GateActivity
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class QuietModeNotificationE2ETest {

    @Test
    fun heldNotificationProducesDigestThatOpensItsFrictionGate() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val targetContext = instrumentation.targetContext
        val testContext = instrumentation.context
        val testPackage = testContext.packageName
        val app = targetContext.applicationContext as ScrambleApplication
        val preferences = app.getPreferencesRepository()
        val database = app.getDatabase()
        val metadataDao = database.notificationMetadataDao()
        val oldQuietEnabled = preferences.quietEnabled.first()
        val oldOptIns = preferences.quietOptInPackages.first()
        val oldDial = preferences.dials.first()[testPackage]
        val targetNotifications = targetContext.getSystemService(NotificationManager::class.java)
        val testNotifications = testContext.getSystemService(NotificationManager::class.java)
        val testNotificationId = 731_004

        assumeTrue(
            "preserve any existing held-notification metadata",
            metadataDao.getPackagesWithUnreadNotifications().first().isEmpty()
        )
        assumeTrue(
            "preserve any existing Scramble digest in the notification shade",
            targetNotifications.activeNotifications.none { it.tag == "scramble_digest_group" }
        )

        try {
            app.getAppRepository().refreshApps()
            assertNotNull("test notifier must be visible to LauncherApps", app.getAppRepository().getApp(testPackage))
            metadataDao.clearMetadataForPackages(listOf(testPackage))

            preferences.setDial(testPackage, AppDial.ASK)
            preferences.addQuietOptInPackage(testPackage)
            preferences.setQuietEnabled(true)

            val channelId = "scramble_quiet_e2e"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                testNotifications.createNotificationChannel(
                    NotificationChannel(channelId, "Quiet Mode test", NotificationManager.IMPORTANCE_DEFAULT)
                )
            }
            testNotifications.notify(
                testNotificationId,
                Notification.Builder(testContext, channelId)
                    .setSmallIcon(android.R.drawable.stat_notify_more)
                    .setContentTitle("Private test title")
                    .setContentText("Private test text must not enter Scramble storage")
                    .build()
            )

            val held = withTimeout(10_000) {
                metadataDao.getPackagesWithUnreadNotifications().first { rows ->
                    rows.any { it.packageName == testPackage && it.count == 1 }
                }.single { it.packageName == testPackage }
            }
            assertEquals(1, held.count)
            assertTrue(
                "the held notification should be cancelled after metadata is stored",
                withTimeout(5_000) {
                    while (testNotifications.activeNotifications.any { it.id == testNotificationId }) delay(50)
                    true
                }
            )

            DigestWorker.scheduleImmediateDigest(targetContext)
            val digest = withTimeout(15_000) {
                while (true) {
                    targetNotifications.activeNotifications.firstOrNull {
                        it.notification.extras.getString(Notification.EXTRA_TITLE) == "Scramble Digest"
                    }?.let { return@withTimeout it.notification }
                    delay(100)
                }
                error("unreachable")
            }
            assertNotNull(digest.contentIntent)
            assertTrue(digest.extras.getString(Notification.EXTRA_TEXT).orEmpty().contains("1 notifications held"))

            val gateMonitor = instrumentation.addMonitor(GateActivity::class.java.name, null, false)
            digest.contentIntent?.send()
            val gate = gateMonitor.waitForActivityWithTimeout(8_000)
            instrumentation.removeMonitor(gateMonitor)
            assertNotNull("digest tap must open Scramble's friction gate", gate)
            assertEquals(testPackage, gate?.intent?.getStringExtra(GateActivity.EXTRA_TARGET_PACKAGE))
            gate?.finish()
        } finally {
            targetNotifications.cancel(
                "scramble_digest:$testPackage",
                testPackage.hashCode().and(Int.MAX_VALUE).coerceAtLeast(1)
            )
            targetNotifications.cancel("scramble_digest_group", 1_001)
            testNotifications.cancel(testNotificationId)
            metadataDao.clearMetadataForPackages(listOf(testPackage))
            preferences.setQuietEnabled(oldQuietEnabled)
            preferences.setQuietOptInPackages(oldOptIns)
            preferences.setDial(testPackage, oldDial ?: AppDial.MOVE)
            if (!oldQuietEnabled) DigestWorker.cancelDigestWorkers(targetContext)
        }
    }
}
