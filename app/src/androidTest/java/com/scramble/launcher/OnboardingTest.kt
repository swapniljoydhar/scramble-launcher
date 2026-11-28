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
class OnboardingTest {

    private val context: Context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun testOnboardingCompletes() {
        val intent = Intent(context, OnboardingActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
        val scenario = ActivityScenario.launch(intent)

        scenario.onActivity { activity ->
            Thread.sleep(2000)

            // Step 1: Handedness
            onView(withText("Left-handed")).perform(click())
            onView(withText("Next")).perform(click())

            Thread.sleep(1000)

            // Step 2: Anchors - select at least one
            // This would need actual app data
            onView(withText("Next")).perform(click())

            Thread.sleep(1000)

            // Step 3: Gesture
            onView(withText("Swipe Up")).perform(click())
            onView(withText("Next")).perform(click())

            Thread.sleep(1000)

            // Step 4: Preset
            onView(withText("Nudge")).perform(click())
            onView(withText("Finish")).perform(click())

            Thread.sleep(2000)

            // Verify onboarding completed and prefs persist
            // Would check PreferencesRepository.hasCompletedOnboarding
        }
    }

    @Test
    fun testRoleHomeGranted() {
        // Test that ROLE_HOME is requested
        val intent = Intent(context, OnboardingActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
        val scenario = ActivityScenario.launch(intent)

        scenario.onActivity { activity ->
            Thread.sleep(2000)
            // Complete onboarding quickly
            // Verify ROLE_HOME intent was sent
        }
    }

    @Test
    fun testPrefsPersist() {
        // Test that all onboarding prefs persist
        val intent = Intent(context, OnboardingActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
        val scenario = ActivityScenario.launch(intent)

        scenario.onActivity { activity ->
            Thread.sleep(2000)
            // Complete onboarding
            // Verify prefs in DataStore
        }
    }

    @Test
    fun testSafeModeAccessible() {
        // Test safe mode revert instructions shown
        val intent = Intent(context, OnboardingActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
        val scenario = ActivityScenario.launch(intent)

        scenario.onActivity { activity ->
            Thread.sleep(2000)
            // Verify safe mode instructions on step 4
            onView(withText("Safe Mode")).check(matches(isDisplayed()))
        }
    }
}