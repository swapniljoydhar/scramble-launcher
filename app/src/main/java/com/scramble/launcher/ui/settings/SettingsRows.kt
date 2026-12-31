package com.scramble.launcher.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scramble.launcher.domain.model.Anchor
import com.scramble.launcher.domain.model.AppDial
import com.scramble.launcher.domain.model.AppInfo
import com.scramble.launcher.ui.components.AppIconChip
import com.scramble.launcher.ui.components.GlyphChevron
import com.scramble.launcher.ui.theme.ScrambleMotion
import com.scramble.launcher.ui.theme.SquircleShape
import com.scramble.launcher.ui.theme.ScrambleShapes
import kotlinx.coroutines.delay

/**
 * The settings row vocabulary — iOS-style grouped lists in Scramble's materials: a quiet
 * header, a squircle card of rows, an optional footer. Every row is chip + label +
 * trailing control; hairlines inset to the label column, the way iOS insets them.
 */

private val CardShape = SquircleShape(20.dp)
private val ChipShape = SquircleShape(9.dp)

@Composable
private fun CardHairline(startDp: Int) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = startDp.dp)
            .height(1.dp)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f))
    )
}

/** A group: quiet header, squircle card, optional footer. */
@Composable
fun SettingsGroup(
    title: String? = null,
    footer: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp)) {
        if (title != null) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp, bottom = 6.dp)
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CardShape)
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f), CardShape),
            content = content
        )
        if (footer != null) {
            Text(
                text = footer,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 6.dp)
            )
        }
    }
}

@Composable
fun FrictionPreview(selected: AppDial, onSelect: (AppDial) -> Unit) {
    val description = when (selected) {
        AppDial.ANCHOR -> "Pinned on your home screen. Opens right away."
        AppDial.MOVE -> "Opens right away. Its home-screen spot changes next session."
        AppDial.ASK -> "A short pause asks what you came to do before the app opens."
        AppDial.MAZE -> "Trace a small pattern to pause and choose before the app opens."
    }
    Column(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Try each pause",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AppDial.values().forEach { dial ->
                val active = selected == dial
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(ChipShape)
                        .background(
                            if (active) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHighest
                        )
                        .semantics {
                            role = Role.RadioButton
                            this.selected = active
                            contentDescription = "${dial.displayName()} preview"
                        }
                        .clickable { onSelect(dial) }
                        .padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = dial.displayName(),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (active) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun DigestPreviewCard(use24Hour: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .clip(ChipShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "Example digest",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Example app", style = MaterialTheme.typography.bodyLarge)
            Text(
                text = if (use24Hour) "3 held · last at 21:41" else "3 held · last at 9:41 PM",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** The base row: optional icon chip, title + optional subtitle, trailing slot. */
@Composable
fun SettingsRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: @Composable () -> Unit = {},
    divider: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(horizontal = 16.dp, vertical = if (subtitle != null) 10.dp else 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (leading != null) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(ChipShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center
                ) { leading() }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            trailing()
        }
        if (divider) CardHairline(if (leading != null) 60 else 16)
    }
}

/** Navigation row: chip + title + quiet value + chevron; opens a sheet. */
@Composable
fun SettingsNavRow(
    title: String,
    value: String? = null,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    divider: Boolean = true,
    onClick: () -> Unit
) {
    SettingsRow(
        title = title,
        subtitle = subtitle,
        leading = leading,
        divider = divider,
        onClick = onClick,
        trailing = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (value != null) {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 170.dp)
                    )
                }
                GlyphChevron(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    )
}

/**
 * Toggle row: chip + title + switch.
 * 4. IMPACT FLASH: the row washes with a 30ms high-contrast tint the moment the
 * switch flips, so the change lands visually on the same frame as the state change.
 */
@Composable
fun SettingsSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    divider: Boolean = true
) {
    val animatorScale = ScrambleMotion.animatorScale()
    var flash by remember { mutableStateOf(false) }
    var firstComposition by remember { mutableStateOf(true) }
    LaunchedEffect(checked) {
        if (firstComposition) {
            firstComposition = false
            return@LaunchedEffect
        }
        flash = true
        delay(ScrambleMotion.duration(ScrambleMotion.FLASH_MS, animatorScale).toLong())
        flash = false
    }
    SettingsRow(
        title = title,
        subtitle = subtitle,
        leading = leading,
        divider = divider,
        modifier = Modifier.background(
            if (flash) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
            else androidx.compose.ui.graphics.Color.Transparent
        ),
        trailing = { Switch(checked = checked, onCheckedChange = onCheckedChange) }
    )
}

/** Choice row (checkmark group): title + description + accent check when selected. */
@Composable
fun SettingsCheckRow(
    title: String,
    subtitle: String?,
    selected: Boolean,
    onSelect: () -> Unit,
    divider: Boolean = true
) {
    SettingsRow(
        title = title,
        subtitle = subtitle,
        divider = divider,
        onClick = onSelect,
        trailing = {
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    )
}

/** Slider row: title + value above the slider, inside the card. */
@Composable
fun SettingsSliderRow(
    title: String,
    value: Float,
    valueLabel: String,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps
        )
    }
}

/** One pinned app: order number, icon, label, reorder chevrons, remove. */
@Composable
fun AnchorRow(
    anchor: Anchor,
    app: AppInfo,
    position: Int,
    totalCount: Int,
    iconPack: String,
    iconPackPackage: String,
    onReorder: (Int, Int) -> Unit,
    onRemove: () -> Unit,
    divider: Boolean = true
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "${position + 1}",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.width(14.dp)
            )
            AppIconChip(app, 32.dp, iconPackPackage, iconPack)
            Text(
                text = app.label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            ReorderChevron(
                rotationDeg = -90f,
                enabled = position > 0,
                onClick = { onReorder(position, position - 1) },
                contentDescription = "Move ${app.label} up"
            )
            ReorderChevron(
                rotationDeg = 90f,
                enabled = position < totalCount - 1,
                onClick = { onReorder(position, position + 1) },
                contentDescription = "Move ${app.label} down"
            )
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(ScrambleShapes.extraSmall)
                    .clickable(onClick = onRemove),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Remove ${app.label} from pinned apps",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        if (divider) CardHairline(16)
    }
}

@Composable
private fun ReorderChevron(
    rotationDeg: Float,
    enabled: Boolean,
    onClick: () -> Unit,
    contentDescription: String,
    tint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(ScrambleShapes.extraSmall)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        GlyphChevron(
            color = if (enabled) tint else tint.copy(alpha = 0.3f),
            modifier = Modifier
                .size(16.dp)
                .graphicsLayer { rotationZ = rotationDeg }
        )
    }
}

/** Per-app quiet opt-in row: icon, label, switch. */
@Composable
fun AppQuietRow(
    app: AppInfo,
    iconPack: String,
    iconPackPackage: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    divider: Boolean = true
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AppIconChip(app, 32.dp, iconPackPackage, iconPack)
            Text(
                text = app.label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
        if (divider) CardHairline(16)
    }
}

fun AppDial.displayName(): String = when (this) {
    AppDial.ANCHOR -> "Pin"
    AppDial.MOVE -> "Move"
    AppDial.ASK -> "Ask"
    AppDial.MAZE -> "Maze"
}

/** One app with its four-dial selector. Anchor is disabled at slot capacity. */
@Composable
fun AppDialRow(
    app: AppInfo,
    currentDial: AppDial,
    anchorsFull: Boolean,
    iconPack: String,
    iconPackPackage: String,
    onDialChange: (AppDial) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AppIconChip(app, 36.dp, iconPackPackage, iconPack)
            Text(
                text = app.label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AppDial.values().forEach { dial ->
                val selected = currentDial == dial
                val anchorDisabled = dial == AppDial.ANCHOR && !selected && anchorsFull
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(ScrambleShapes.extraSmall)
                        .background(
                            when {
                                anchorDisabled -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f)
                                selected -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surfaceContainerHighest
                            }
                        )
                        .clickable(enabled = !anchorDisabled) { onDialChange(dial) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = dial.displayName(),
                        fontSize = 12.sp,
                        color = when {
                            anchorDisabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                            selected -> MaterialTheme.colorScheme.onPrimaryContainer
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
