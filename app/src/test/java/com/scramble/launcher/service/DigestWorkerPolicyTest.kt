package com.scramble.launcher.service

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DigestWorkerPolicyTest {
    @Test
    fun recognizesPackagePrefixedDigestGroupAndOnlyStaleChildren() {
        assertTrue(DigestNotificationPolicy.isStale(
            "com.scramble.launcher:scramble_digest_group", "scramble_digest_group", 42, 1001, "old", setOf("new")
        ))
        assertFalse(DigestNotificationPolicy.isStale(
            "com.scramble.launcher:scramble_digest_group", "scramble_digest_group", 1001, 1001, "summary", emptySet()
        ))
        assertFalse(DigestNotificationPolicy.isStale(
            "com.other:scramble_digest_group", "scramble_digest_group", 42, 1001, "old", emptySet()
        ))
        assertFalse(DigestNotificationPolicy.isStale(
            "com.scramble.launcher:scramble_digest_group", "scramble_digest_group", 42, 1001, "active", setOf("active")
        ))
    }
}
