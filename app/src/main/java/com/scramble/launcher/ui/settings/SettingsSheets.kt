package com.scramble.launcher.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.scramble.launcher.data.icons.IconPackInfo
import com.scramble.launcher.data.prefs.PreferencesRepository
import com.scramble.launcher.domain.model.Anchor
import com.scramble.launcher.domain.model.AppDial
import com.scramble.launcher.domain.model.AppInfo
import com.scramble.launcher.ui.components.AppIconChip
import com.scramble.launcher.ui.components.ScrambleSheet
import com.scramble.launcher.ui.theme.ScrambleShapes

/**
 * Every settings picker is a ScrambleSheet — one sheet language for the whole app,
 * replacing the old stock AlertDialogs.
 */

@Composable
private fun SheetTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
    )
}

@Composable
private fun SheetSearchField(value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp),
        placeholder = { Text("Search") },
        singleLine = true,
        shape = RoundedCornerShape(percent = 50),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    )
}

@Composable
private fun SelectRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    leading: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ScrambleShapes.small)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (leading != null) leading()
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "Selected",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/** Per-app friction dials, with search. Anchoring is capped — see PreferencesRepository.MAX_ANCHORS. */
@Composable
fun FrictionSheet(
    apps: List<AppInfo>,
    dials: Map<String, AppDial>,
    anchors: List<Anchor>,
    iconPack: String,
    iconPackPackage: String,
    onDialChange: (String, AppDial) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val visibleApps = remember(apps, searchQuery) {
        apps.filter { it.label.contains(searchQuery, ignoreCase = true) }
    }
    val anchorsFull = anchors.size >= PreferencesRepository.MAX_ANCHORS
    ScrambleSheet(onDismiss = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            SheetTitle("Choose how this app behaves")
            SheetSearchField(searchQuery) { searchQuery = it }
            Text(
                text = "Pin stays put and opens now. Move opens now, then changes place next session. Ask adds a short pause. Maze asks you to trace a pattern.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )
            if (anchorsFull) {
                Text(
                    text = "Pinned apps are full (${anchors.size}/${PreferencesRepository.MAX_ANCHORS}). Unpin one under Home to pin another.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                )
            }
            when {
                apps.isEmpty() -> EmptySheetText("Loading launchable apps…")
                visibleApps.isEmpty() -> EmptySheetText("No matching apps")
                // Lazy: 105 eager AppDialRows (icon + four buttons each) composed at once
                // made the sheet open jank; only the visible window is composed now.
                else -> LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(visibleApps) { app ->
                        AppDialRow(
                            app = app,
                            currentDial = dials[app.packageName] ?: AppDial.MOVE,
                            anchorsFull = anchorsFull,
                            iconPack = iconPack,
                            iconPackPackage = iconPackPackage,
                            onDialChange = { dial -> onDialChange(app.packageName, dial) }
                        )
                    }
                }
            }
        }
    }
}

/** Anchor picker with search. */
@Composable
fun AnchorPickerSheet(
    availableApps: List<AppInfo>,
    iconPack: String,
    iconPackPackage: String,
    onAppSelected: (AppInfo) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredApps = remember(availableApps, searchQuery) {
        if (searchQuery.isBlank()) availableApps else availableApps.filter {
            it.label.contains(searchQuery, ignoreCase = true) ||
                it.packageName.contains(searchQuery, ignoreCase = true)
        }
    }
    ScrambleSheet(onDismiss = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
        SheetTitle("Pin an app")
            SheetSearchField(searchQuery) { searchQuery = it }
            if (filteredApps.isEmpty()) {
                EmptySheetText(if (availableApps.isEmpty()) "Loading apps…" else "No matching apps")
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(filteredApps) { app ->
                        SelectRow(
                            label = app.label,
                            selected = false,
                            onClick = { onAppSelected(app) },
                            leading = { AppIconChip(app, 36.dp, iconPackPackage, iconPack) }
                        )
                    }
                }
            }
        }
    }
}

/** Dock picker: up to five apps, checkbox rows. */
@Composable
fun DockPickerSheet(
    apps: List<AppInfo>,
    dockApps: Set<String>,
    iconPack: String,
    onToggle: (String) -> Unit,
    onDismiss: () -> Unit
) {
    ScrambleSheet(onDismiss = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            SheetTitle("Home dock")
            Text(
                text = "Choose the apps you want within easy reach.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
            if (apps.isEmpty()) {
                EmptySheetText("Loading installed apps…")
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(apps) { app ->
                        val selected = app.packageName in dockApps
                        val canSelect = selected || dockApps.size < 5
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(ScrambleShapes.small)
                                .clickable(enabled = canSelect) { onToggle(app.packageName) }
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AppIconChip(app, 36.dp, "", iconPack)
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Checkbox(
                                checked = selected,
                                onCheckedChange = { if (canSelect) onToggle(app.packageName) }
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Icon shape + installed-pack selection. */
@Composable
fun IconSheet(
    currentPack: String,
    currentPackPackage: String,
    installedPacks: List<IconPackInfo>,
    onShapeSelected: (String) -> Unit,
    onPackSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val builtInPacks = listOf(
        "Squircle (recommended)" to "squircle",
        "Round" to "round",
        "Square" to "square",
    )
    ScrambleSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
        ) {
            SheetTitle("App icons")
            Text(
                text = "Icon shape",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
            )
            Column(modifier = Modifier.padding(horizontal = 12.dp)) {
                builtInPacks.forEach { (label, pack) ->
                    SelectRow(
                        label = label,
                        selected = currentPack.ifBlank { "squircle" } == pack,
                        onClick = { onShapeSelected(pack) }
                    )
                }
            }
            Text(
                text = "Installed icon packs",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
            )
            Column(modifier = Modifier.padding(horizontal = 12.dp)) {
                SelectRow(
                    label = "System icons",
                    selected = currentPackPackage.isBlank(),
                    onClick = { onPackSelected("") }
                )
            }
            if (installedPacks.isEmpty()) {
                Text(
                    text = "No compatible icon packs are installed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
            } else {
                Column(modifier = Modifier.padding(horizontal = 12.dp)) {
                    installedPacks.forEach { pack ->
                        SelectRow(
                            label = pack.label,
                            selected = currentPackPackage == pack.packageName,
                            onClick = { onPackSelected(pack.packageName) }
                        )
                    }
                }
            }
        }
    }
}

/** This week's gate activity. */
@Composable
fun StatsSheet(
    stats: Stats,
    onDismiss: () -> Unit
) {
    ScrambleSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SheetTitle("This week's activity")
            Text(
                text = "Counts from the last 7 days",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatRow("Paused instead of opening", stats.totalAborts.toString())
                StatRow("Opened after the pause", stats.gatedOpensLast7Days.toString())
                StatRow("Skipped the pause", stats.totalBypasses.toString())
                StatRow("Pause choices", "${stats.abortRate.toInt()}%")
                StatRow("Skip choices", "${stats.bypassRate.toInt()}%")
            }
        }
    }
}

@Composable
private fun EmptySheetText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp, horizontal = 20.dp)
    )
}
