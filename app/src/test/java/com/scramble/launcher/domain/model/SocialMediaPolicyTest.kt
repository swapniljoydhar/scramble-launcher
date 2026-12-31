package com.scramble.launcher.domain.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SocialMediaPolicyTest {
    @Test
    fun confirmsSocialFeedsButLeavesMessagingAppsEasyToPin() {
        assertTrue(SocialMediaPolicy.requiresPinConfirmation(app("com.instagram.android")))
        assertTrue(SocialMediaPolicy.requiresPinConfirmation(app("com.google.android.youtube")))
        assertFalse(SocialMediaPolicy.requiresPinConfirmation(app("com.whatsapp")))
        assertFalse(SocialMediaPolicy.requiresPinConfirmation(app("com.discord")))
    }

    private fun app(packageName: String) = AppInfo(
        packageName = packageName,
        label = packageName,
        icon = null,
        componentName = "$packageName/.Main"
    )
}
