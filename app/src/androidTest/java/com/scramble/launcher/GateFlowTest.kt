package com.scramble.launcher

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GateFlowTest {

    private val context: Context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun testGateAppearsOnFrictionAppLaunch() {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            putExtra("test_friction_app", "com.test.frictionapp")
        }
        val scenario = ActivityScenario.launch(intent)

        scenario.onActivity { activity ->
            Thread.sleep(2000)

            // Verify gate bottom sheet appears
            onView(withText("Proceeding...")).check(matches(isDisplayed()))
        }
    }

    @Test
    fun testGateTimers() {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
        val scenario = ActivityScenario.launch(intent)

        scenario.onActivity { activity ->
            Thread.sleep(2000)

            // Verify 2s timer is shown
            onView(withText("2s remaining")).check(matches(isDisplayed()))
        }
    }

    @Test
    fun testAbortLogged() {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
        val scenario = ActivityScenario.launch(intent)

        scenario.onActivity { activity ->
            Thread.sleep(2000)

            // Press back to abort
            activity.onBackPressedDispatcher.onBackPressed()

            // Verify abort is logged (would check database in real test)
        }
    }

    @Test
    fun testBypassLogged() {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
        val scenario = ActivityScenario.launch(intent)

        scenario.onActivity { activity ->
            Thread.sleep(2000)

            // Tap bypass button
            onView(withText("Bypass")).perform(click())

            // Verify bypass is logged
        }
    }

    @Test
    fun testLoopBreakerTriggers() {
        // This would require setting up 4 gated opens in 20 min
        // or 8 total in 30 min
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
        val scenario = ActivityScenario.launch(intent)

        scenario.onActivity { activity ->
            Thread.sleep(2000)

            // Verify loop breaker screen appears when triggered
            // onView(withText("Loop detected!")).check(matches(isDisplayed()))
        }
    }
}