package com.scramble.launcher.service

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationHoldPolicyTest {

    @Test
    fun holdsOnlyEnabledPersonalProfileOptIns() {
        assertTrue(eligible())
        assertFalse(eligible(quietEnabled = false))
        assertFalse(eligible(isOptedIn = false))
        assertFalse(eligible(isPersonalProfile = false))
    }

    @Test
    fun neverHoldsOngoingOrForegroundServiceNotifications() {
        assertFalse(eligible(isOngoing = true))
        assertFalse(eligible(isForegroundService = true))
    }

    @Test
    fun leavesCallsNavigationMediaAndTransportAlone() {
        listOf("call", "navigation", "media", "transport").forEach { category ->
            assertFalse("$category must stay in the notification shade", eligible(category = category))
        }
    }

    @Test
    fun neverHoldsGroupSummariesOrBubbles() {
        assertFalse(eligible(isGroupSummary = true))
        assertFalse(eligible(hasBubble = true))
    }

    private fun eligible(
        quietEnabled: Boolean = true,
        isOptedIn: Boolean = true,
        isPersonalProfile: Boolean = true,
        isOngoing: Boolean = false,
        isForegroundService: Boolean = false,
        category: String? = null,
        isGroupSummary: Boolean = false,
        hasBubble: Boolean = false
    ) = NotificationHoldPolicy.shouldHold(
        quietEnabled = quietEnabled,
        isOptedIn = isOptedIn,
        isPersonalProfile = isPersonalProfile,
        isOngoing = isOngoing,
        isForegroundService = isForegroundService,
        category = category,
        isGroupSummary = isGroupSummary,
        hasBubble = hasBubble
    )
}
