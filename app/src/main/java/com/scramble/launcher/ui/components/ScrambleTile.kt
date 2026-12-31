package com.scramble.launcher.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ColorMatrixColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scramble.launcher.domain.model.AppInfo
import com.scramble.launcher.ui.theme.LocalScrambleGlass
import com.scramble.launcher.ui.theme.ScrambleShapes
import com.scramble.launcher.ui.theme.TileSquircle
import com.scramble.launcher.ui.theme.appIconShape

private val GrayscaleFilter: ColorFilter = ColorMatrixColorFilter(
    ColorMatrix(
        floatArrayOf(
            0.3f, 0.59f, 0.11f, 0f, 0f,
            0.3f, 0.59f, 0.11f, 0f, 0f,
            0.3f, 0.59f, 0.11f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    )
)

/**
 * The signature app tile: a frosted squircle over the wallpaper with a faint diagonal sheen
 * and a hairline edge. The glass supplies its own contrast, so labels use theme colors —
 * no hardcoded white, no black shadows, any wallpaper, any theme.
 *
 * Markers, in order of rarity:
 * - anchor: a short terracotta "bookmark" hairline at the bottom (the product's signature)
 * - gated: a small lock badge, shown only while the gate is armed for that app
 * - unread: a terracotta dot, top right
 *
 * Gesture ownership stays with the caller: pass click/drag/layer modifiers through [modifier]
 * so a single node handles taps, long-press and drags without double-firing.
 */
@Composable
fun ScrambleTile(
    app: AppInfo,
    iconSize: Dp,
    iconPack: String = "",
    iconPackPackage: String = "",
    modifier: Modifier = Modifier,
    isAnchor: Boolean = false,
    grayscale: Boolean = false,
    showLockBadge: Boolean = false,
    hasNotificationDot: Boolean = false,
    showLabel: Boolean = true,
    isDropTarget: Boolean = false,
    dropHint: String? = null,
    impactFlash: Boolean = false,
) {
    val glass = LocalScrambleGlass.current
    val icon = rememberAppIcon(app, iconPackPackage)
    val shape: Shape = TileSquircle
    val iconShape = appIconShape(iconPack)
    val borderColor = if (isDropTarget) MaterialTheme.colorScheme.primary else glass.hairline

    Box(
        modifier = modifier
            .background(
                Brush.verticalGradient(
                    listOf(glass.fill, glass.fill.copy(alpha = glass.fill.alpha * 0.82f))
                ),
                shape
            )
            .border(if (isDropTarget) 1.5.dp else 1.dp, borderColor, shape)
    ) {
        // Faint diagonal sheen — the one decorative layer, kept at whisper alpha.
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(listOf(glass.sheenTop, glass.sheenBottom)),
                    shape
                )
        )

        if (isDropTarget) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f), shape)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (showLabel) 8.dp else 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(modifier = Modifier.size(iconSize)) {
                if (icon != null) {
                    Image(
                        bitmap = icon,
                        contentDescription = app.label,
                        contentScale = ContentScale.Fit,
                        colorFilter = if (grayscale) GrayscaleFilter else null,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(iconShape)
                    )
                } else {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                MaterialTheme.colorScheme.surfaceContainerHighest,
                                ScrambleShapes.small
                            )
                    )
                }
            }

            if (showLabel) {
                val label = dropHint ?: app.label
                Text(
                    text = label,
                    fontSize = if (dropHint != null) 10.sp else 11.sp,
                    color = if (dropHint != null) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = if (dropHint != null) 2.dp else 0.dp)
                )
            }
        }

        if (isAnchor) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 4.dp)
                    .size(width = 18.dp, height = 3.dp)
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(1.5.dp))
            )
        }

        if (showLockBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(5.dp)
                    .size(16.dp)
                    .background(
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Gated app",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(10.dp)
                )
            }
        }

        if (hasNotificationDot) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(8.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                    .border(1.dp, glass.hairline, CircleShape)
            )
        }

        if (impactFlash) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), shape)
            )
        }
    }
}
