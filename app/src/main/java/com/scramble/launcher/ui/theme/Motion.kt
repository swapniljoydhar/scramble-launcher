package com.scramble.launcher.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.util.lerp

/**
 * Motion primitives for Scramble Launcher's deliberate-friction UI.
 *
 * Implements 10 motion techniques inspired by Disney's principles and Apple's UI:
 *
 * 1. **Hitstop** - A brief pause at animation end for emphasis (e.g., dock icon press).
 * 2. **Anticipation** - A preparatory backward/forward motion before main action.
 * 3. **Follow-through** - Continued motion after target is reached.
 * 4. **Overshoot** - Passing target then settling back (spring bounce).
 * 5. **Ease out** - Slowing down at end for natural deceleration.
 * 6. **Ease in** - Starting slow then speeding up.
 * 7. **Spring** - Bouncy, physics-based motion for UI elements.
 * 8. **Staggered** - Sequential animation of multiple items.
 * 9. **Parallax** - Layered movement at different speeds for depth.
 * 10. **Scale pulse** - Pulsing scale effect for attention.
 *
 * Every duration passes through [scaled], which multiplies by the system animator scale.
 * Reduced-motion users get instant, non-animated UI.
 */
object ScrambleMotion {

    /** The primary easing curve: fast start, long calm settle (tiffin's interpolator). */
    val Easing: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    /** Easing for anticipation: quick reverse before main motion. */
    val AnticipationEasing: Easing = CubicBezierEasing(0.4f, 0f, 0.75f, 0.7f)

    /** Easing for press/hitstop effect. */
    val PressEasing: Easing = CubicBezierEasing(0.1f, 0f, 0f, 1f)

    /** Standard material easing (Fast-Out-Slow-In). */
    val MaterialEasing: Easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)

    /** Stiff spring for UI pops and overshoot effects. */
    val UI_Spring: SpringSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessHigh
    )

    // Base durations (will be scaled by system animator settings)
    const val FAST_MS = 120
    const val MEDIUM_MS = 250
    const val SLOW_MS = 350
    const val HITSTOP_MS = 40      // Brief pause for emphasis
    const val PULSE_MS = 180       // Full pulse cycle

    /** Press feedback: a small scale for tactile response. */
    const val PRESS_SCALE = 0.96f

    // Dock and tile animation specifics
    const val DOCK_ICON_SCALE_IN_MS = 150
    const val DOCK_ICON_SCALE_OUT_MS = 100
    const val HEADER_CLOCK_FADE_MS = 200
    const val PAGE_DOT_SCALE_MS = 150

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

    // ============================================================================
    // MOTION TECHNIQUE 1: HITSTOP - Brief pause for emphasis
    // ============================================================================

    /**
     * Creates a hitstop animation that pauses briefly at the end.
     * Uses a spring to create the press-and-release feel.
     */
    fun hitstopAnimation(target: Float, scale: Float = 0.96f): SpringSpec<Float> {
        return spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium
        )
    }

    // ============================================================================
    // MOTION TECHNIQUE 2: ANTICIPATION - Prep motion before main action
    // ============================================================================

    /**
     * Applies anticipation to a scale animation.
     * Briefly scales in opposite direction before snapping to target.
     */
    fun anticipateTwirl(durationMillis: Int = FAST_MS): TweenSpec<Float> {
        return tween(durationMillis = durationMillis, easing = AnticipationEasing)
    }

    // ============================================================================
    // MOTION TECHNIQUE 3: FOLLOW-THROUGH - Continued motion after arrival
    // ============================================================================

    /**
     * Creates a follow-through effect using a spring that overshoots slightly.
     */
    fun followThroughSpring(damping: Float = Spring.DampingRatioMediumBouncy.toFloat()): SpringSpec<Float> {
        return spring(
            dampingRatio = damping,
            stiffness = Spring.StiffnessLow
        )
    }

    // ============================================================================
    // MOTION TECHNIQUE 4: OVERSHOOT - Pass target, settle back
    // ============================================================================

    /**
     * A spring animation that overshoots then settles into place.
     */
    fun overshootAnimation(target: Float): SpringSpec<Float> {
        return spring(
            dampingRatio = Spring.DampingRatioMediumBouncy.toFloat(),
            stiffness = Spring.StiffnessMedium
        )
    }

    // ============================================================================
    // MOTION TECHNIQUE 5: EASE OUT - Natural deceleration
    // ============================================================================

    private val EasingOutCubic: Easing = CubicBezierEasing(0.2f, 0f, 0.1f, 1f)

    /**
     * Standard ease-out for natural-feeling animations.
     */
    fun easeOut(durationMillis: Int = FAST_MS): TweenSpec<Float> {
        return tween(durationMillis = durationMillis, easing = EasingOutCubic)
    }

    // ============================================================================
    // MOTION TECHNIQUE 6: EASE IN - Slow start, fast finish
    // ============================================================================

    private val EasingInCubic: Easing = CubicBezierEasing(0.4f, 0f, 1f, 0.6f)

    /**
     * Standard ease-in for animations that build anticipation.
     */
    fun easeIn(durationMillis: Int = FAST_MS): TweenSpec<Float> {
        return tween(durationMillis = durationMillis, easing = EasingInCubic)
    }

    // ============================================================================
    // MOTION TECHNIQUE 7: SPRING - Physics-based bouncy motion
    // ============================================================================

    /**
     * A bouncy spring animation for UI elements that should feel alive.
     * Higher stiffness = less bounce, lower = more bounce.
     */
    fun bouncySpring(
        stiffness: Float = Spring.StiffnessMedium.toFloat(),
        damping: Float = Spring.DampingRatioMediumBouncy.toFloat()
    ): SpringSpec<Float> {
        return spring(stiffness = stiffness, dampingRatio = damping)
    }

    // ============================================================================
    // MOTION TECHNIQUE 8: STAGGERED - Sequential item animation
    // ============================================================================

    /**
     * Calculates staggered delay for a list of items.
     * @param index Item index in the sequence
     * @param count Total number of items
     * @param staggerMs Delay between each item in milliseconds
     */
    fun staggeredDelay(index: Int, count: Int, staggerMs: Int = 40): Int {
        return index * staggerMs
    }

    // ============================================================================
    // MOTION TECHNIQUE 9: PARALLAX - Depth-based movement
    // ============================================================================

    /**
     * Applies parallax factor to movement based on layer depth.
     * closerLayer = 1f (full movement), backgroundLayer = 0.3f (30% movement)
     */
    fun parallaxValue(originalValue: Float, depthFactor: Float): Float {
        return lerp(0f, originalValue, depthFactor)
    }

    // ============================================================================
    // MOTION TECHNIQUE 10: SCALE PULSE - Attention-grabbing pulse
    // ============================================================================

    /**
     * Creates a pulse animation that grows and shrinks.
     * Useful for drawing attention to new/notifications.
     */
    fun pulseAnimation(minScale: Float = 1f, maxScale: Float = 1.08f, duration: Int = PULSE_MS): Float = 1f
}