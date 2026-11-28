package com.scramble.launcher.data.repo

internal fun retainCachedAppsForUnavailableProfile(
    isWorkProfile: Boolean,
    isUnlocked: Boolean,
    isQuietMode: Boolean
): Boolean = isWorkProfile && (!isUnlocked || isQuietMode)
