package com.scramble.launcher.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * One easing curve and a few durations across the whole app. Every duration passes through
 * [scaled], which multiplies by the system animator scale — Android's reduced-motion
 * equivalent — so users who slowed their device down get instant, non-animated UI.
 */
object ScrambleMotion {

    /** The single curve: fast start, long calm settle (tiffin's interpolator, independently derived). */
    val Easing: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    const val FAST_MS = 150
    const val MEDIUM_MS = 250
    const val SLOW_MS = 350

    /** Press feedback: a small shrink, never a bounce. */
    const val PRESS_SCALE = 0.96f

    @Composable
    fun animatorScale(): Float {
        val context = LocalContext.current
        return remember(context) {
            runCatching {
                Settings.Global.getFloat(
                    context.contentResolver,
                    Settings.Global.ANIMATOR_DURATION_SCALE,
                    1f
                ).coerceIn(0f, 2f)
            }.getOrDefault(1f)
        }
    }

    @Composable
    fun scaled(ms: Int): Int = (ms * animatorScale()).toInt().coerceAtLeast(1)
}
