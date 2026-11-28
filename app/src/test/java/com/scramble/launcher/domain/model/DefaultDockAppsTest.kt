package com.scramble.launcher.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class DefaultDockAppsTest {
    @Test
    fun selectsAvailableEssentialsInStableOrder() {
        val apps = listOf(
            app("com.android.camera", "Camera"),
            app("com.android.mms", "Messaging"),
            app("com.android.dialer", "Phone"),
            app("com.google.android.apps.photos", "Photos"),
            app("com.android.chrome", "Chrome")
        )

        assertEquals(
            listOf("com.android.dialer", "com.android.mms", "com.android.camera", "com.google.android.apps.photos"),
            DefaultDockApps.select(apps)
        )
    }

    @Test
    fun allowsMissingEssentialsAndDoesNotGuessBrowser() {
        val apps = listOf(app("com.brave.browser", "Brave"), app("com.android.camera", "Camera"))

        assertEquals(listOf("com.android.camera"), DefaultDockApps.select(apps))
    }

    private fun app(packageName: String, label: String) =
        AppInfo(packageName = packageName, label = label, icon = null, componentName = null)
}
