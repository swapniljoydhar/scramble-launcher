package com.scramble.launcher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LauncherSmokeTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    @Test
    fun homeActivityDoesNotLockScreenOrientation() {
        val homeActivity = context.packageManager.getActivityInfo(
            ComponentName(context, MainActivity::class.java),
            0
        )
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED, homeActivity.screenOrientation)
    }

    @Test
    fun drawerListsInstalledAppsAndSystemSettingsReturnsHome() {
        val app = context.applicationContext as ScrambleApplication
        runBlocking {
            app.getPreferencesRepository().setOnboardingCompleted(true)
        }
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }

        ActivityScenario.launch<MainActivity>(intent).use {
            val width = device.displayWidth
            val height = device.displayHeight
            device.waitForIdle()
            val drawerButton = device.wait(Until.findObject(By.desc("App drawer")), 10_000)
            assertNotNull("Persistent dock should expose an accessible app drawer button", drawerButton)
            drawerButton.click()

            assertNotNull("Drawer should open", device.wait(Until.findObject(By.text("Apps")), 5_000))
            assertNotNull(
                "Installed Brave browser should appear in the drawer",
                device.wait(Until.findObject(By.text("Brave")), 10_000)
            )

            device.pressBack()
            device.waitForIdle()
            device.swipe(width / 2, (height * 0.93f).toInt(), width / 2, (height * 0.72f).toInt(), 12)
            assertNotNull("Swipe-up should also open the drawer", device.wait(Until.findObject(By.text("Apps")), 5_000))

            device.pressBack()
            device.waitForIdle()
            device.click((width * 0.83f).toInt(), (height * 0.07f).toInt())
            assertTrue(
                "Settings shortcut should open the system Settings app",
                device.wait(Until.hasObject(By.pkg("com.android.settings")), 10_000)
            )

            device.pressBack()
            assertTrue(
                "Back from system Settings should return to Scramble",
                device.wait(Until.hasObject(By.pkg("com.scramble.launcher")), 10_000)
            )
        }
    }
}
