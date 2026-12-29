package com.scramble.launcher.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.scramble.launcher.domain.model.AppInfo
import com.scramble.launcher.ui.home.rememberAppIcon
import com.scramble.launcher.ui.theme.ScrambleShapes

/**
 * Compact app icon on a quiet rounded container, using the shared async icon loader.
 * [iconPack] applies the user's chosen icon shape (round / square / squircle) so the
 * setting reads consistently everywhere an icon appears.
 */
@Composable
fun AppIconChip(
    app: AppInfo,
    size: Dp,
    iconPackPackage: String,
    iconPack: String = ""
) {
    val icon = rememberAppIcon(app, iconPackPackage)
    val shape: Shape = when (iconPack) {
        "round" -> CircleShape
        "squircle" -> RoundedCornerShape(28.dp)
        else -> ScrambleShapes.small
    }
    Box(
        modifier = Modifier
            .size(size)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest, shape),
        contentAlignment = Alignment.Center
    ) {
        if (icon != null) {
            Image(
                bitmap = icon,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(size * 0.78f)
                    .clip(shape)
            )
        }
    }
}
