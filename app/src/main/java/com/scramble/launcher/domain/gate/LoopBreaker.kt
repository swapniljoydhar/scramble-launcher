package com.scramble.launcher.domain.gate

/**
 * Pure loop-breaker predicate. Kept free of Android/Room so it is unit-testable on the JVM.
 */
object LoopBreaker {
    const val SINGLE_APP_THRESHOLD = 4
    const val TOTAL_THRESHOLD = 8
    const val SINGLE_APP_WINDOW_MS = 20L * 60 * 1000
    const val TOTAL_WINDOW_MS = 30L * 60 * 1000

    /** Triggers when any single app is opened >=4 times in 20 min, or >=8 total opens in 30 min. */
    fun shouldTrigger(singleAppOpens: Int, totalOpens: Int): Boolean =
        singleAppOpens >= SINGLE_APP_THRESHOLD || totalOpens >= TOTAL_THRESHOLD
}
