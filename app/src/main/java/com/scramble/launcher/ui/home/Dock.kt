package com.scramble.launcher.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.scramble.launcher.domain.model.AppInfo
import com.scramble.launcher.ui.theme.LocalScrambleGlass
import com.scramble.launcher.ui.theme.ScrambleShapes
import com.scramble.launcher.ui.theme.SquircleShape

/**
 * The dock: one glass tray holding the five pinned apps and the drawer button. The drawer
 * glyph is a drawn 3×3 dot grid — the product's own mark, not a stock grid icon.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Dock(
    apps: List<AppInfo>,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    packagesWithUnread: Set<String>,
    iconSizeDp: Int,
    iconPack: String,
    iconPackPackage: String,
    onOpenDrawer: () -> Unit
) {
    val glass = LocalScrambleGlass.current
    val trayShape = SquircleShape(28.dp)
    val iconSize = ((iconSizeDp * 0.72f).coerceAtMost(40f)).dp

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp)
            .padding(bottom = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(glass.fill, glass.fill.copy(alpha = glass.fill.alpha * 0.82f))
                    ),
                    trayShape
                )
                .border(1.dp, glass.hairline, trayShape)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            apps.take(5).forEach { app ->
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .combinedClickable(
                            onClick = { onAppClick(app) },
                            onLongClick = { onAppLongClick(app) }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    DockIcon(
                        app = app,
                        size = iconSize,
                        iconPack = iconPack,
                        iconPackPackage = iconPackPackage,
                        hasNotificationDot = packagesWithUnread.contains(app.packageName)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .semantics(mergeDescendants = true) {
                        contentDescription = "App drawer"
                        role = Role.Button
                    }
                    .clickable(onClick = onOpenDrawer),
                contentAlignment = Alignment.Center
            ) {
                DrawerGlyph(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun DockIcon(
    app: AppInfo,
    size: Dp,
    iconPack: String,
    iconPackPackage: String,
    hasNotificationDot: Boolean
) {
    val glass = LocalScrambleGlass.current
    val icon = rememberAppIcon(app, iconPackPackage)
    val iconShape: Shape? = when (iconPack) {
        "round" -> CircleShape
        "squircle" -> androidx.compose.foundation.shape.RoundedCornerShape(28.dp)
        else -> null
    }
    Box(modifier = Modifier.size(size)) {
        if (icon != null) {
            Image(
                bitmap = icon,
                contentDescription = app.label,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (iconShape == null) Modifier else Modifier.clip(iconShape))
            )
        } else {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest, ScrambleShapes.small)
            )
        }
        if (hasNotificationDot) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .size(7.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                    .border(1.dp, glass.hairline, CircleShape)
            )
        }
    }
}

/** The 3×3 drawer mark, drawn — no icon-library dependency. */
@Composable
private fun DrawerGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val side = size.minDimension
        val margin = side * 0.14f
        val step = (side - 2 * margin) / 2
        val radius = side * 0.105f
        for (row in 0..2) {
            for (col in 0..2) {
                drawCircle(
                    color = color,
                    radius = radius,
                    center = Offset(margin + col * step, margin + row * step)
                )
            }
        }
    }
}
