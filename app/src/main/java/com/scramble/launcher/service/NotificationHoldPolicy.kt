package com.scramble.launcher.service

/** Pure eligibility rules for notifications the user explicitly opted to hold. */
internal object NotificationHoldPolicy {
    private val excludedCategories = setOf("call", "navigation", "media", "transport")

    fun shouldHold(
        quietEnabled: Boolean,
        isOptedIn: Boolean,
        isPersonalProfile: Boolean,
        isOngoing: Boolean,
        isForegroundService: Boolean,
        category: String?,
        isGroupSummary: Boolean,
        hasBubble: Boolean
    ): Boolean {
        if (!quietEnabled || !isOptedIn || !isPersonalProfile) return false
        if (isOngoing || isForegroundService || isGroupSummary || hasBubble) return false
        if (category?.lowercase() in excludedCategories) return false
        return true
    }
}
