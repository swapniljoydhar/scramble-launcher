package com.scramble.launcher.ui.home

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeGreetingTest {
    @Test
    fun greetingUsesTheIntendedBoundaryForEveryHour() {
        val expected = listOf(
            "Good night", "Good night", "Good night", "Good night", "Good night",
            "Good morning", "Good morning", "Good morning", "Good morning", "Good morning",
            "Good morning", "Good morning", "Good afternoon", "Good afternoon", "Good afternoon",
            "Good afternoon", "Good afternoon", "Good evening", "Good evening", "Good evening",
            "Good evening", "Good night", "Good night", "Good night"
        )

        expected.forEachIndexed { hour, greeting ->
            assertEquals("hour $hour", greeting, greetingForHour(hour))
        }
    }
}
