package com.scramble.launcher.ui.theme

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Motion primitives for Scramble Launcher. Every duration here honors the system
 * ANIMATOR_DURATION_SCALE via [scaled], so reduced-motion users get near-instant UI.
 *
 * The ten techniques, and where each one lives:
 *
 *  1. HITSTOP            — AppGrid drag-snap freeze ([HITSTOP_MS])
 *  2. ANTICIPATION       — gated-tile inward scale before the gate opens ([ANTICIPATION_SCALE], [ANTICIPATION_MS])
 *  3. FOLLOW-THROUGH     — spring settle with slight overshoot on release ([RELEASE_SPRING])
 *  4. IMPACT FLASH       — 30ms high-contrast tint on taps/toggles ([FLASH_MS])
 *  5. SQUASH & STRETCH   — pressed dock icons ([PRESS_SCALE_X], [PRESS_SCALE_Y])
 *  6. SCREEN SHAKE       — decaying ±4dp jiggle on wrong maze turns ([shakeSpec])
 *  7. CAMERA KICK        — grid nudge at page moves ([CAMERA_KICK_DP])
 *  8. HIT SPARKS         — radial ripple at tap coordinates (HomeScreen ripple overlay)
 *  9. KNOCKBACK          — neighbor displacement while dragging ([KNOCKBACK_DP])
 * 10. FINISHER SLOW-MO   — final maze ring decelerates 150ms before launch (Gate/HomeScreen)
 */
object ScrambleMotion {

    // ---------------------------------------------------------------- curves

    /** The primary curve: fast start, long calm settle. */
    val Easing: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val FINISHER_EASING: Easing = CubicBezierEasing(0.15f, 0.72f, 0.18f, 1f)

    /** Release settle: slight overshoot then calm — the follow-through spring. */
    val RELEASE_SPRING: SpringSpec<Float> = spring(dampingRatio = 0.78f, stiffness = 900f)

    /** Press-in: quick, no bounce. */
    val PRESS_SPRING: SpringSpec<Float> = spring(dampingRatio = 1f, stiffness = 2000f)

    // ------------------------------------------------------------ durations

    const val FAST_MS = 120
    const val MEDIUM_MS = 250
    const val SLOW_MS = 350

    /** 1. Hitstop: 2–3 frames of freeze on drag snap. */
    const val HITSTOP_MS = 40

    /** 2. Anticipation: inward scale dwell before the friction gate opens. */
    const val ANTICIPATION_MS = 80
    const val ANTICIPATION_SCALE = 0.92f

    /** 4. Impact flash: 1–2 frames of high-contrast tint. */
    const val FLASH_MS = 30

    /** 6. Screen shake total duration. */
    const val SHAKE_MS = 150

    /** 10. Finisher slow motion: deceleration window before launch. */
    const val FINISHER_MS = 150

    // --------------------------------------------------------------- scales

    /** 5. Squash & stretch: pressed dock icon. Fixed hitbox — only the art scales. */
    const val PRESS_SCALE_X = 1.04f
    const val PRESS_SCALE_Y = 0.94f

    /** Legacy uniform press scale (tiles). */
    const val PRESS_SCALE = 0.96f

    // ------------------------------------------------------------- distances

    /** 6. Screen shake amplitude. */
    val SHAKE_AMPLITUDE_DP = 4.dp

    /** 7. Camera kick at page boundaries / reshuffle vectors. */
    val CAMERA_KICK_DP = 6.dp

    /** 9. Knockback displacement of neighbor tiles while dragging. */
    val KNOCKBACK_DP = 3.dp

    // ------------------------------------------------------------- reduced motion

    @Composable
    fun animatorScale(): Float {
        val context = LocalContext.current
        val scale = remember(context) { mutableFloatStateOf(readAnimatorScale(context)) }
        DisposableEffect(context) {
            val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    scale.floatValue = readAnimatorScale(context)
                }
            }
            context.contentResolver.registerContentObserver(
                Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
                false,
                observer
            )
            scale.floatValue = readAnimatorScale(context)
            onDispose { context.contentResolver.unregisterContentObserver(observer) }
        }
        return scale.floatValue
    }

    private fun readAnimatorScale(context: android.content.Context): Float = runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ).coerceIn(0f, 10f)
    }.getOrDefault(1f)

    @Composable
    fun scaled(ms: Int): Int = duration(ms, animatorScale())

    fun duration(ms: Int, scale: Float): Int = (ms.coerceAtLeast(0) * scale).roundToInt()

    fun releaseSpring(scale: Float): SpringSpec<Float> = spring(
        dampingRatio = 0.78f,
        stiffness = if (scale <= 0f) 1_000_000f else 900f / (scale * scale).coerceAtLeast(0.01f)
    )

    fun pressSpring(scale: Float): SpringSpec<Float> = spring(
        dampingRatio = 1f,
        stiffness = if (scale <= 0f) 1_000_000f else 2_000f / (scale * scale).coerceAtLeast(0.01f)
    )

    // ------------------------------------------------------------- 6. shake

    /**
     * 6. SCREEN SHAKE — normalized offsets of the decaying horizontal jiggle
     * (peak +1 ≈ +4dp, decaying to rest over [SHAKE_MS]). Callers animate through
     * these samples with short tweens; multiply by [SHAKE_AMPLITUDE_DP] at draw time.
     */
    val SHAKE_SAMPLES = floatArrayOf(1f, -0.8f, 0.5f, -0.25f, 0f)
}
