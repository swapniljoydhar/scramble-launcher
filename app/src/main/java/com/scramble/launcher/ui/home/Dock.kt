package com.scramble.launcher.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.scramble.launcher.domain.model.AppInfo
import com.scramble.launcher.domain.model.AppDial
import com.scramble.launcher.ui.components.rememberAppIcon
import com.scramble.launcher.ui.theme.LocalScrambleGlass
import com.scramble.launcher.ui.theme.ScrambleMotion
import com.scramble.launcher.ui.theme.ScrambleShapes
import com.scramble.launcher.ui.theme.SquircleShape
import com.scramble.launcher.ui.theme.appIconShape
import kotlinx.coroutines.delay

/**
 * The dock: one glass tray for familiar app shortcuts. Swipe up anywhere to open the drawer.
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
    iconPackPackage: String
) {
    val glass = LocalScrambleGlass.current
    val animatorScale = ScrambleMotion.animatorScale()
    val trayShape = SquircleShape(28.dp)
    // One size for the same icon everywhere: the dock used to render icons at 72% of
    // the home tile's, so the same app showed in two sizes on one screen. Both now
    // follow the icon-size setting exactly.
    val iconSize = iconSizeDp.dp
    val hitSize = (iconSizeDp + 8).coerceAtLeast(48)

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
                DockIconSlot(
                    app = app,
                    iconSize = iconSize,
                    hitSize = hitSize.dp,
                    animatorScale = animatorScale,
                    iconPack = iconPack,
                    iconPackPackage = iconPackPackage,
                    hasNotificationDot = packagesWithUnread.contains(app.packageName),
                    onAppClick = { onAppClick(app) },
                    onAppLongClick = { onAppLongClick(app) }
                )
            }
        }
    }
}

/**
 * One dock slot. 5. SQUASH & STRETCH: the icon compresses (scaleY 0.94, scaleX 1.04)
 * on touch-down and springs back with a touch of overshoot on release (3.
 * FOLLOW-THROUGH). The hitbox is the fixed outer Box — the art scales, the target
 * never moves, so fat-finger taps land exactly where they looked.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DockIconSlot(
    app: AppInfo,
    iconSize: Dp,
    hitSize: Dp,
    animatorScale: Float,
    iconPack: String,
    iconPackPackage: String,
    hasNotificationDot: Boolean,
    onAppClick: () -> Unit,
    onAppLongClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var impactFlash by remember(app.packageName) { mutableStateOf(false) }
    var impactFlashId by remember(app.packageName) { mutableStateOf(0) }
    LaunchedEffect(impactFlashId) {
        if (impactFlashId > 0) {
            impactFlash = true
            delay(ScrambleMotion.duration(ScrambleMotion.FLASH_MS, animatorScale).toLong())
            impactFlash = false
        }
    }
    val dockScaleX by animateFloatAsState(
        targetValue = if (isPressed) ScrambleMotion.PRESS_SCALE_X else 1f,
        animationSpec = if (animatorScale == 0f) androidx.compose.animation.core.tween(0)
        else if (isPressed) ScrambleMotion.pressSpring(animatorScale)
        else ScrambleMotion.releaseSpring(animatorScale),
        label = "dockScaleX"
    )
    val dockScaleY by animateFloatAsState(
        targetValue = if (isPressed) ScrambleMotion.PRESS_SCALE_Y else 1f,
        animationSpec = if (animatorScale == 0f) androidx.compose.animation.core.tween(0)
        else if (isPressed) ScrambleMotion.pressSpring(animatorScale)
        else ScrambleMotion.releaseSpring(animatorScale),
        label = "dockScaleY"
    )
    Box(
        modifier = Modifier
            .size(hitSize)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null, // the squash IS the feedback; no stock ripple on glass
                onClick = {
                    if (app.frictionDial == AppDial.MOVE) impactFlashId++
                    onAppClick()
                },
                onLongClick = onAppLongClick
            ),
        contentAlignment = Alignment.Center
    ) {
        val sx = dockScaleX
        val sy = dockScaleY
        Box(
            modifier = Modifier.graphicsLayer {
                scaleX = sx
                scaleY = sy
            }
        ) {
            DockIcon(
                app = app,
                size = iconSize,
                iconPack = iconPack,
                iconPackPackage = iconPackPackage,
                hasNotificationDot = hasNotificationDot,
                impactFlash = impactFlash
            )
        }
    }
}

@Composable
private fun DockIcon(
    app: AppInfo,
    size: Dp,
    iconPack: String,
    iconPackPackage: String,
    hasNotificationDot: Boolean,
    impactFlash: Boolean
) {
    val glass = LocalScrambleGlass.current
    val icon = rememberAppIcon(app, iconPackPackage)
    val iconShape = appIconShape(iconPack)
    Box(modifier = Modifier.size(size)) {
        if (icon != null) {
            Image(
                bitmap = icon,
                contentDescription = app.label,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(iconShape)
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
        if (impactFlash) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.32f), iconShape)
            )
        }
    }
}


