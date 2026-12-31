package com.scramble.launcher.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * A true superellipse (squircle) silhouette — the tile shape that keeps Scramble from
 * looking stock. RoundedCornerShape draws circular arcs; a squircle (n=4) has continuously
 * varying curvature, which is what reads as calm, machined hardware. Each corner is sampled
 * as a quarter of |x/r|^n + |y/r|^n = 1; equals/hashCode keep lazy grids from re-keying.
 */
class SquircleShape(
    private val cornerRadius: Dp = 18.dp,
    private val exponent: Float = 4f
) : Shape {

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val width = size.width
        val height = size.height
        val r = with(density) { cornerRadius.toPx() }.coerceAtMost(min(width, height) / 2f)
        if (r <= 0.5f) {
            return Outline.Rectangle(Rect(0f, 0f, width, height))
        }

        val axisExponent = 2.0 / exponent // superellipse parametrization: |cos|^2/n
        val steps = 10
        val path = Path()
        path.moveTo(r, 0f)
        path.lineTo(width - r, 0f)
        addCorner(path, width - r, r, startAngleDeg = 270f, r = r, axisExponent = axisExponent, steps = steps)
        path.lineTo(width, height - r)
        addCorner(path, width - r, height - r, startAngleDeg = 0f, r = r, axisExponent = axisExponent, steps = steps)
        path.lineTo(r, height)
        addCorner(path, r, height - r, startAngleDeg = 90f, r = r, axisExponent = axisExponent, steps = steps)
        path.lineTo(0f, r)
        addCorner(path, r, r, startAngleDeg = 180f, r = r, axisExponent = axisExponent, steps = steps)
        path.close()
        return Outline.Generic(path)
    }

    private fun addCorner(
        path: Path,
        cx: Float,
        cy: Float,
        startAngleDeg: Float,
        r: Float,
        axisExponent: Double,
        steps: Int
    ) {
        for (i in 1..steps) {
            val angleDeg = startAngleDeg + 90f * i / steps
            val t = Math.toRadians(angleDeg.toDouble())
            val c = cos(t)
            val s = sin(t)
            val x = cx + r * (if (c >= 0) 1f else -1f) * abs(c).pow(axisExponent).toFloat()
            val y = cy + r * (if (s >= 0) 1f else -1f) * abs(s).pow(axisExponent).toFloat()
            path.lineTo(x, y)
        }
    }

    override fun equals(other: Any?): Boolean =
        other is SquircleShape && other.cornerRadius == cornerRadius && other.exponent == exponent

    override fun hashCode(): Int = 31 * cornerRadius.hashCode() + exponent.hashCode()
}

/** Sheet/panel/control radii. Nested radii rule: inner = outer − padding, never less than 4. */
val ScrambleShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

/** The signature tile silhouette. */
val TileSquircle: Shape = SquircleShape(18.dp)

/** One icon silhouette across the grid, dock, drawer, and settings previews. */
fun appIconShape(iconPack: String): Shape = when (iconPack) {
    "round" -> CircleShape
    "square" -> RectangleShape
    else -> SquircleShape(14.dp)
}
