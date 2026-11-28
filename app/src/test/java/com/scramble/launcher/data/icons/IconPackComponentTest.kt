package com.scramble.launcher.data.icons

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IconPackComponentTest {
    @Test
    fun normalizesComponentInfoWithRelativeActivity() {
        assertEquals(
            "com.example.clock/com.example.clock.MainActivity",
            normalizeIconPackComponent("ComponentInfo{com.example.clock/.MainActivity}")
        )
    }

    @Test
    fun normalizesFullyQualifiedActivity() {
        assertEquals(
            "com.example.clock/com.example.clock.MainActivity",
            normalizeIconPackComponent("com.example.clock/com.example.clock.MainActivity")
        )
    }

    @Test
    fun rejectsIncompleteComponent() {
        assertNull(normalizeIconPackComponent("com.example.clock"))
        assertNull(normalizeIconPackComponent(null))
    }
}
