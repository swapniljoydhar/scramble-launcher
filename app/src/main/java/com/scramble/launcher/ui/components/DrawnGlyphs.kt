package com.scramble.launcher.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * Scramble's own glyph family, drawn with Canvas — one stroke weight, one size scale,
 * tinted by the caller's text role. These replace the handful of extended-only Material
 * icons the app used (drawer grid, widgets, wallpaper, tune, pan), which lets the build
 * drop material-icons-extended entirely.
 */

private fun stroke(side: Float) = Stroke(
    width = side * 0.075f,
    cap = StrokeCap.Round,
    join = StrokeJoin.Round
)

/** The 3×3 drawer mark — nine dots. */
@Composable
fun GlyphDrawer(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val side = size.minDimension
        val margin = side * 0.16f
        val step = (side - 2 * margin) / 2
        val radius = side * 0.10f
        for (row in 0..2) {
            for (col in 0..2) {
                drawCircle(color = color, radius = radius, center = Offset(margin + col * step, margin + row * step))
            }
        }
    }
}

/** Widget mark — three rounded squares plus a smaller offset one being placed. */
@Composable
fun GlyphWidgets(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val side = size.minDimension
        val s = stroke(side)
        val big = side * 0.30f
        val small = side * 0.20f
        val left = side * 0.13f
        val right = left + big + side * 0.11f
        val top = side * 0.13f
        val bottom = top + big + side * 0.11f
        drawRoundRect(color = color, topLeft = Offset(left, top), size = androidx.compose.ui.geometry.Size(big, big), cornerRadius = androidx.compose.ui.geometry.CornerRadius(side * 0.06f, side * 0.06f), style = s)
        drawRoundRect(color = color, topLeft = Offset(left, bottom), size = androidx.compose.ui.geometry.Size(big, big), cornerRadius = androidx.compose.ui.geometry.CornerRadius(side * 0.06f, side * 0.06f), style = s)
        drawRoundRect(color = color, topLeft = Offset(right, bottom), size = androidx.compose.ui.geometry.Size(big, big), cornerRadius = androidx.compose.ui.geometry.CornerRadius(side * 0.06f, side * 0.06f), style = s)
        // The smaller square tucks into the top-right slot, slightly inward: "being placed".
        drawRoundRect(color = color, topLeft = Offset(right + (big - small) / 2, top + (big - small) / 2), size = androidx.compose.ui.geometry.Size(small, small), cornerRadius = androidx.compose.ui.geometry.CornerRadius(side * 0.05f, side * 0.05f), style = s)
    }
}

/** Wallpaper mark — a frame with a ridge line and a sun. */
@Composable
fun GlyphWallpaper(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val side = size.minDimension
        val s = stroke(side)
        val inset = side * 0.10f
        drawRoundRect(
            color = color,
            topLeft = Offset(inset, inset),
            size = androidx.compose.ui.geometry.Size(side - 2 * inset, side - 2 * inset),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(side * 0.16f, side * 0.16f),
            style = s
        )
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(inset + side * 0.08f, side * 0.70f)
            lineTo(side * 0.40f, side * 0.42f)
            lineTo(side * 0.55f, side * 0.56f)
            lineTo(side * 0.68f, side * 0.44f)
            lineTo(side - inset - side * 0.06f, side * 0.70f)
        }
        drawPath(path = path, color = color, style = s)
        drawCircle(color = color, radius = side * 0.07f, center = Offset(side * 0.68f, side * 0.30f), style = s)
    }
}

/** Chevron mark — points right; rotate 180° for back navigation, ±90° for reorder. */
@Composable
fun GlyphChevron(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val side = size.minDimension
        val s = stroke(side)
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(side * 0.40f, side * 0.22f)
            lineTo(side * 0.62f, side * 0.50f)
            lineTo(side * 0.40f, side * 0.78f)
        }
        drawPath(path = path, color = color, style = s)
    }
}

/** Eye-with-slash mark — "hide from home". */
@Composable
fun GlyphEyeOff(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val side = size.minDimension
        val s = stroke(side)
        val cx = side * 0.5f
        val cy = side * 0.5f
        val eye = androidx.compose.ui.graphics.Path().apply {
            moveTo(side * 0.12f, cy)
            quadraticTo(cx, side * 0.18f, side * 0.88f, cy)
            quadraticTo(cx, side * 0.82f, side * 0.12f, cy)
        }
        drawPath(path = eye, color = color, style = s)
        drawCircle(color = color, radius = side * 0.10f, center = Offset(cx, cy), style = s)
        drawLine(
            color = color,
            start = Offset(side * 0.16f, side * 0.84f),
            end = Offset(side * 0.84f, side * 0.16f),
            strokeWidth = s.width,
            cap = StrokeCap.Round
        )
    }
}

/** Swipe mark — a direction arrow with a trail dot. Mirror horizontally for left-handed. */
@Composable
fun GlyphSwipe(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val side = size.minDimension
        val s = stroke(side)
        val y = side * 0.5f
        drawLine(color = color, start = Offset(side * 0.20f, y), end = Offset(side * 0.78f, y), strokeWidth = s.width, cap = StrokeCap.Round)
        drawLine(color = color, start = Offset(side * 0.78f, y), end = Offset(side * 0.60f, side * 0.32f), strokeWidth = s.width, cap = StrokeCap.Round)
        drawLine(color = color, start = Offset(side * 0.78f, y), end = Offset(side * 0.60f, side * 0.68f), strokeWidth = s.width, cap = StrokeCap.Round)
        drawCircle(color = color, radius = side * 0.06f, center = Offset(side * 0.16f, y))
    }
}

/**
 * Gear mark — Scramble's settings button. The one gear in the quick-action row is the
 * universal "settings" cue; a toothed ring with eight round-capped teeth, drawn in the
 * family's single stroke weight.
 */
@Composable
fun GlyphGear(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val side = size.minDimension
        val s = stroke(side)
        val cx = side * 0.5f
        val cy = side * 0.5f
        drawCircle(color = color, radius = side * 0.25f, center = Offset(cx, cy), style = s)
        val inner = side * 0.30f
        val outer = side * 0.44f
        for (i in 0 until 8) {
            val angle = i * kotlin.math.PI / 4.0
            val cos = kotlin.math.cos(angle).toFloat()
            val sin = kotlin.math.sin(angle).toFloat()
            drawLine(
                color = color,
                start = Offset(cx + inner * cos, cy + inner * sin),
                end = Offset(cx + outer * cos, cy + outer * sin),
                strokeWidth = s.width * 1.2f,
                cap = StrokeCap.Round
            )
        }
    }
}

/** External-open mark — a square with an arrow leaving through the top-right corner. */
@Composable
fun GlyphExternal(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val side = size.minDimension
        val s = stroke(side)
        val inset = side * 0.20f
        drawRoundRect(
            color = color,
            topLeft = Offset(inset, inset),
            size = androidx.compose.ui.geometry.Size(side - 2 * inset, side - 2 * inset),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(side * 0.14f, side * 0.14f),
            style = s
        )
        val tip = side * 0.88f
        drawLine(color = color, start = Offset(side * 0.44f, side * 0.56f), end = Offset(tip, side * 0.12f), strokeWidth = s.width, cap = StrokeCap.Round)
        drawLine(color = color, start = Offset(tip, side * 0.12f), end = Offset(side * 0.62f, side * 0.12f), strokeWidth = s.width, cap = StrokeCap.Round)
        drawLine(color = color, start = Offset(tip, side * 0.12f), end = Offset(tip, side * 0.38f), strokeWidth = s.width, cap = StrokeCap.Round)
    }
}

/** Bookmark ribbon — the anchor mark: a pinned app's signature on its tile. */
@Composable
fun GlyphBookmark(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val side = size.minDimension
        val s = stroke(side)
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(side * 0.30f, side * 0.14f)
            lineTo(side * 0.70f, side * 0.14f)
            lineTo(side * 0.70f, side * 0.86f)
            lineTo(side * 0.50f, side * 0.68f)
            lineTo(side * 0.30f, side * 0.86f)
            close()
        }
        drawPath(path = path, color = color, style = s)
    }
}

/** Dock mark — three app squares resting on the dock shelf. */
@Composable
fun GlyphDock(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val side = size.minDimension
        val s = stroke(side)
        val sq = side * 0.17f
        val gap = side * 0.115f
        val left = (side - (3 * sq + 2 * gap)) / 2
        val top = side * 0.22f
        for (i in 0 until 3) {
            drawRoundRect(
                color = color,
                topLeft = Offset(left + i * (sq + gap), top),
                size = androidx.compose.ui.geometry.Size(sq, sq),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(side * 0.05f, side * 0.05f),
                style = s
            )
        }
        drawLine(
            color = color,
            start = Offset(side * 0.16f, side * 0.74f),
            end = Offset(side * 0.84f, side * 0.74f),
            strokeWidth = s.width,
            cap = StrokeCap.Round
        )
    }
}

/** Pause mark — two filled bars: the pause Scramble puts in front of apps. */
@Composable
fun GlyphPause(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val side = size.minDimension
        val barW = side * 0.13f
        val barH = side * 0.56f
        val top = (side - barH) / 2
        val radius = androidx.compose.ui.geometry.CornerRadius(barW / 2, barW / 2)
        drawRoundRect(
            color = color,
            topLeft = Offset(side * 0.27f, top),
            size = androidx.compose.ui.geometry.Size(barW, barH),
            cornerRadius = radius
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(side * 0.60f, top),
            size = androidx.compose.ui.geometry.Size(barW, barH),
            cornerRadius = radius
        )
    }
}

/** Contrast mark — a ring with its left half filled: dimming, in one glyph. */
@Composable
fun GlyphContrast(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val side = size.minDimension
        val s = stroke(side)
        val cx = side * 0.5f
        val cy = side * 0.5f
        val r = side * 0.34f
        drawArc(
            color = color,
            startAngle = 90f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(cx - r, cy - r),
            size = androidx.compose.ui.geometry.Size(r * 2, r * 2)
        )
        drawCircle(color = color, radius = r, center = Offset(cx, cy), style = s)
    }
}

/** Bell with a slash — quiet mode: notifications held, not lost. */
@Composable
fun GlyphBellOff(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val side = size.minDimension
        val s = stroke(side)
        val bell = androidx.compose.ui.graphics.Path().apply {
            moveTo(side * 0.26f, side * 0.62f)
            quadraticTo(side * 0.26f, side * 0.20f, side * 0.50f, side * 0.20f)
            quadraticTo(side * 0.74f, side * 0.20f, side * 0.74f, side * 0.62f)
        }
        drawPath(path = bell, color = color, style = s)
        drawLine(color = color, start = Offset(side * 0.18f, side * 0.62f), end = Offset(side * 0.82f, side * 0.62f), strokeWidth = s.width, cap = StrokeCap.Round)
        drawLine(color = color, start = Offset(side * 0.42f, side * 0.76f), end = Offset(side * 0.58f, side * 0.76f), strokeWidth = s.width, cap = StrokeCap.Round)
        drawLine(color = color, start = Offset(side * 0.16f, side * 0.88f), end = Offset(side * 0.84f, side * 0.12f), strokeWidth = s.width, cap = StrokeCap.Round)
    }
}

/** Icon-grid mark — four rounded squares: icon shapes and packs. */
@Composable
fun GlyphIcons(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val side = size.minDimension
        val s = stroke(side)
        val sq = side * 0.27f
        val radius = androidx.compose.ui.geometry.CornerRadius(side * 0.07f, side * 0.07f)
        val positions = listOf(
            Offset(side * 0.16f, side * 0.16f),
            Offset(side * 0.57f, side * 0.16f),
            Offset(side * 0.16f, side * 0.57f),
            Offset(side * 0.57f, side * 0.57f)
        )
        positions.forEach { p ->
            drawRoundRect(
                color = color,
                topLeft = p,
                size = androidx.compose.ui.geometry.Size(sq, sq),
                cornerRadius = radius,
                style = s
            )
        }
    }
}

/** Clock mark — a ring with hour and minute hands, for the time-format setting. */
@Composable
fun GlyphClock(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val side = size.minDimension
        val s = stroke(side)
        val cx = side * 0.5f
        val cy = side * 0.5f
        drawCircle(color = color, radius = side * 0.36f, center = Offset(cx, cy), style = s)
        drawLine(color = color, start = Offset(cx, cy), end = Offset(cx, cy - side * 0.22f), strokeWidth = s.width, cap = StrokeCap.Round)
        drawLine(color = color, start = Offset(cx, cy), end = Offset(cx + side * 0.16f, cy + side * 0.10f), strokeWidth = s.width, cap = StrokeCap.Round)
    }
}
