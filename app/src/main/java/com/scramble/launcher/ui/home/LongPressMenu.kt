package com.scramble.launcher.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.scramble.launcher.domain.model.AppInfo
import com.scramble.launcher.ui.components.GlyphEyeOff
import com.scramble.launcher.ui.components.GlyphWidgets
import com.scramble.launcher.ui.components.rememberAppIcon
import com.scramble.launcher.ui.components.ScrambleSheet
import com.scramble.launcher.ui.components.SheetRow
import com.scramble.launcher.ui.theme.ScrambleShapes

/**
 * The long-press menu: a calm sheet, not a stock dialog. One App-info entry (the old menu
 * carried two buttons that opened the same screen), and the destructive action sits last,
 * separated, in the error tone.
 */
@Composable
fun LongPressMenu(
    app: AppInfo,
    actionLabel: String,
    onDismiss: () -> Unit,
    onAddWidget: () -> Unit,
    onAppInfo: () -> Unit,
    onRemoveOrHide: () -> Unit,
    onUninstall: () -> Unit
) {
    ScrambleSheet(onDismiss = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                LongPressMenuIcon(app)
                Column {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            )

            Column(modifier = Modifier.padding(horizontal = 8.dp)) {
                val variant = MaterialTheme.colorScheme.onSurfaceVariant
                val danger = MaterialTheme.colorScheme.error
                SheetRow(
                    label = "Add widget",
                    description = "Place this app's widget on the home screen",
                    onClick = onAddWidget
                ) {
                    GlyphWidgets(variant, Modifier.size(22.dp))
                }
                SheetRow(
                    label = "App info",
                    description = "Open it in Android settings",
                    onClick = onAppInfo
                ) {
                    Icon(Icons.Filled.Info, contentDescription = null, tint = variant, modifier = Modifier.size(22.dp))
                }
                SheetRow(
                    label = actionLabel,
                    onClick = onRemoveOrHide
                ) {
                    GlyphEyeOff(variant, Modifier.size(22.dp))
                }
                SheetRow(
                    label = "Uninstall",
                    description = "Android will ask before removing",
                    danger = true,
                    onClick = onUninstall
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null, tint = danger, modifier = Modifier.size(22.dp))
                }
            }
        }
    }
}

@Composable
private fun LongPressMenuIcon(app: AppInfo) {
    val icon = rememberAppIcon(app, "")
    Box(
        modifier = Modifier
            .size(44.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest, ScrambleShapes.small),
        contentAlignment = Alignment.Center
    ) {
        if (icon != null) {
            Image(
                bitmap = icon,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}
