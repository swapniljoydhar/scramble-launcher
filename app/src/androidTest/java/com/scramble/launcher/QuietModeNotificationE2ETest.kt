package com.scramble.launcher

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.content.pm.PackageManager
import android.content.Intent
import android.os.ParcelFileDescriptor
import android.provider.Settings
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.scramble.launcher.domain.model.AppDial
import com.scramble.launcher.service.DigestWorker
import com.scramble.launcher.service.NotificationListener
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
    fun heldNotificationProducesDigestThatOpensItsFrictionGate() {
        runBlocking {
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
            val oldTestNotificationPermission = testContext.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            val listenerComponent = ComponentName(targetContext, NotificationListener::class.java)
            val oldListenerAccess = Settings.Secure.getString(
                targetContext.contentResolver,
                "enabled_notification_listeners"
            ).orEmpty().split(':').mapNotNull(ComponentName::unflattenFromString).contains(listenerComponent)

            assumeTrue(
                "preserve any existing held-notification metadata",
                metadataDao.getPackagesWithUnreadNotifications().first().isEmpty()
            )
            assumeTrue(
                "preserve any existing Scramble digest in the notification shade",
                targetNotifications.activeNotifications.none { it.tag == "scramble_digest_group" }
            )

            try {
                setPostNotificationPermission(instrumentation, testPackage, true)
                setNotificationListenerAccess(instrumentation, listenerComponent, true)
                awaitNotificationListenerBound(instrumentation, listenerComponent)

                app.getAppRepository().refreshApps()
                assertNotNull("test notifier must be visible to LauncherApps", app.getAppRepository().getApp(testPackage))
                metadataDao.clearMetadataForPackages(listOf(testPackage))

                preferences.setDial(testPackage, AppDial.ASK)
                preferences.addQuietOptInPackage(testPackage)
                preferences.setQuietEnabled(true)

                testContext.startActivity(
                    Intent(testContext, NotificationTestLauncherActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )

                val held = withTimeout(10_000) {
                    metadataDao.getPackagesWithUnreadNotifications().first { rows ->
                        rows.any { it.packageName == testPackage && it.count == 1 }
                    }.single { it.packageName == testPackage }
                }
                assertEquals(1, held.count)
                withTimeout(5_000) {
                    while (hasActiveTestNotification(instrumentation, testPackage)) {
                        delay(100)
                    }
                }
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
                testContext.startActivity(
                    Intent(testContext, NotificationTestLauncherActivity::class.java)
                        .setAction(NotificationTestLauncherActivity.ACTION_CANCEL)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                metadataDao.clearMetadataForPackages(listOf(testPackage))
                preferences.setQuietEnabled(oldQuietEnabled)
                preferences.setQuietOptInPackages(oldOptIns)
                preferences.setDial(testPackage, oldDial ?: AppDial.MOVE)
                if (!oldQuietEnabled) DigestWorker.cancelDigestWorkers(targetContext)
                if (!oldListenerAccess) setNotificationListenerAccess(instrumentation, listenerComponent, false)
                if (!oldTestNotificationPermission) setPostNotificationPermission(instrumentation, testPackage, false)
                targetContext.startActivity(
                    Intent(targetContext, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                )
            }
        }
    }

    private suspend fun awaitNotificationListenerBound(
        instrumentation: android.app.Instrumentation,
        component: ComponentName
    ) {
        withTimeout(8_000) {
            while (true) {
                val dump = instrumentation.uiAutomation.executeShellCommand("dumpsys notification").use { descriptor ->
                    ParcelFileDescriptor.AutoCloseInputStream(descriptor).bufferedReader().use { it.readText() }
                }
                val liveListeners = dump.substringAfter("Live notification listeners (", "")
                    .substringBefore("Snoozed notification listeners", "")
                if (liveListeners.contains(component.flattenToString())) return@withTimeout
                delay(100)
            }
        }
    }

    private fun setNotificationListenerAccess(
        instrumentation: android.app.Instrumentation,
        component: ComponentName,
        enabled: Boolean
    ) {
        val action = if (enabled) "allow_listener" else "disallow_listener"
        instrumentation.uiAutomation.executeShellCommand(
            "cmd notification $action ${component.flattenToShortString()}"
        ).use { descriptor ->
            ParcelFileDescriptor.AutoCloseInputStream(descriptor).bufferedReader().use { it.readText() }
        }
    }

    private fun hasActiveTestNotification(instrumentation: android.app.Instrumentation, packageName: String): Boolean {
        val dump = instrumentation.uiAutomation.executeShellCommand("dumpsys notification").use { descriptor ->
            ParcelFileDescriptor.AutoCloseInputStream(descriptor).bufferedReader().use { it.readText() }
        }
        return dump.lineSequence().any { line ->
            line.contains("pkg=$packageName") && line.contains("id=${NotificationTestLauncherActivity.NOTIFICATION_ID}")
        }
    }

    private fun setPostNotificationPermission(
        instrumentation: android.app.Instrumentation,
        packageName: String,
        granted: Boolean
    ) {
        val action = if (granted) "grant" else "revoke"
        instrumentation.uiAutomation.executeShellCommand(
            "pm $action $packageName ${Manifest.permission.POST_NOTIFICATIONS}"
        ).use { descriptor ->
            ParcelFileDescriptor.AutoCloseInputStream(descriptor).bufferedReader().use { it.readText() }
        }
    }
}
