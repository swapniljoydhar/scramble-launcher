package com.scramble.launcher.data.repo

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileAppRefreshPolicyTest {
    @Test
    fun preservesCachedAppsOnlyWhileWorkProfileIsUnavailable() {
        assertTrue(retainCachedAppsForUnavailableProfile(true, isUnlocked = false, isQuietMode = false))
        assertTrue(retainCachedAppsForUnavailableProfile(true, isUnlocked = true, isQuietMode = true))
        assertFalse(retainCachedAppsForUnavailableProfile(true, isUnlocked = true, isQuietMode = false))
        assertFalse(retainCachedAppsForUnavailableProfile(false, isUnlocked = false, isQuietMode = false))
    }
}
