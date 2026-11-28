package com.scramble.launcher.ui.gate

import com.scramble.launcher.domain.gate.LoopBreaker
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GateLogicTest {

    @Test
    fun singleAppFourOpensTriggers() {
        assertFalse(LoopBreaker.shouldTrigger(singleAppOpens = 3, totalOpens = 3))
        assertTrue(LoopBreaker.shouldTrigger(singleAppOpens = 4, totalOpens = 4))
    }

    @Test
    fun totalEightOpensTriggers() {
        assertFalse(LoopBreaker.shouldTrigger(singleAppOpens = 1, totalOpens = 7))
        assertTrue(LoopBreaker.shouldTrigger(singleAppOpens = 1, totalOpens = 8))
    }

    @Test
    fun noTriggerBelowBothThresholds() {
        assertFalse(LoopBreaker.shouldTrigger(singleAppOpens = 0, totalOpens = 0))
        assertFalse(LoopBreaker.shouldTrigger(singleAppOpens = 3, totalOpens = 7))
    }

    @Test
    fun exactThresholdBoundaries() {
        assertTrue(LoopBreaker.shouldTrigger(LoopBreaker.SINGLE_APP_THRESHOLD, 0))
        assertTrue(LoopBreaker.shouldTrigger(0, LoopBreaker.TOTAL_THRESHOLD))
        assertFalse(LoopBreaker.shouldTrigger(LoopBreaker.SINGLE_APP_THRESHOLD - 1, LoopBreaker.TOTAL_THRESHOLD - 1))
    }

    @Test
    fun windowsAreTwentyAndThirtyMinutes() {
        assertTrue(LoopBreaker.SINGLE_APP_WINDOW_MS == 20L * 60 * 1000)
        assertTrue(LoopBreaker.TOTAL_WINDOW_MS == 30L * 60 * 1000)
    }
}
