package com.scramble.launcher.service

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

class DigestTimestampTest {
    @Test
    fun formatsDigestTimestampsUsingTheSelectedClockMode() {
        val timestamp = Instant.parse("2026-12-31T13:05:00Z").toEpochMilli()

        assertEquals("13:05", formatDigestTimestamp(timestamp, true, ZoneId.of("UTC"), Locale.US))
        assertEquals("1:05 PM", formatDigestTimestamp(timestamp, false, ZoneId.of("UTC"), Locale.US))
    }
}
