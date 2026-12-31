package com.scramble.launcher.ui.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.scramble.launcher.data.icons.IconPackInfo
import com.scramble.launcher.data.icons.IconPackManager
import com.scramble.launcher.domain.geometry.SessionManager.SessionMode
import com.scramble.launcher.domain.model.AppDial
import com.scramble.launcher.domain.model.AppInfo
import com.scramble.launcher.domain.model.SocialMediaPolicy
import com.scramble.launcher.data.prefs.PreferencesRepository
import com.scramble.launcher.domain.quiet.QuietEligibility
import com.scramble.launcher.ui.components.GlyphBellOff
import com.scramble.launcher.ui.components.GlyphClock
import com.scramble.launcher.ui.components.GlyphBookmark
import com.scramble.launcher.ui.components.GlyphChevron
import com.scramble.launcher.ui.components.GlyphContrast
import com.scramble.launcher.ui.components.GlyphDock
import com.scramble.launcher.ui.components.GlyphIcons
import com.scramble.launcher.ui.components.GlyphPause
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Settings as an iOS-style table: one title, grouped squircle cards, plain-language rows,
 * and every picker opening as a ScrambleSheet. Jargon lives in the group footers, next to
 * the row that needs explaining — "Pauses" carries the dial legend, "Reshuffle" says when.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = viewModel(),
    onDismiss: () -> Unit = {}
) {
    val state = viewModel.uiState.collectAsStateWithLifecycle().value
    val appContext = LocalContext.current
    val chipTint = MaterialTheme.colorScheme.onSurfaceVariant
    var hasDigestPermission by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    appContext,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
        )
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasDigestPermission = granted }
    var installedIconPacks by remember { mutableStateOf(emptyList<IconPackInfo>()) }
    LaunchedEffect(appContext) {
        installedIconPacks = withContext(Dispatchers.IO) {
            IconPackManager.getInstance(appContext).installedPacks()
        }
    }
    var showAnchorPicker by remember { mutableStateOf(false) }
    var showDockPicker by remember { mutableStateOf(false) }
    var showIconPackPicker by remember { mutableStateOf(false) }
    var showStatsDetail by remember { mutableStateOf(false) }
    var showFrictionManager by remember { mutableStateOf(false) }
    var frictionPreviewDial by remember { mutableStateOf(AppDial.ASK) }
    var socialPinApp by remember { mutableStateOf<AppInfo?>(null) }
    var socialPinStep by remember { mutableStateOf(0) }
    var socialPinAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    fun requestPin(app: AppInfo, action: () -> Unit) {
        if (SocialMediaPolicy.requiresPinConfirmation(app)) {
            socialPinApp = app
            socialPinStep = 1
            socialPinAction = action
        } else {
            action()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.semantics { contentDescription = "Back" }
                    ) {
                        GlyphChevron(
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer { rotationZ = 180f }
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.surface
    ) { paddingValues ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Keep essentials close. Put a pause in front of the apps that pull you back.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 18.dp)
                )

                SettingsGroup(
                    title = "Home",
                    footer = "Pinned apps stay in place and open right away. Your dock keeps the apps you use most."
                ) {
                    state.anchors.forEachIndexed { index, anchor ->
                        val app = state.apps.find { it.packageName == anchor.packageName }
                        app?.let {
                            AnchorRow(
                                anchor = anchor,
                                app = it,
                                position = index,
                                totalCount = state.anchors.size,
                                iconPack = state.iconPack,
                                iconPackPackage = state.iconPackPackage,
                                onReorder = viewModel::reorderAnchors,
                                onRemove = { viewModel.removeAnchor(anchor.packageName) }
                            )
                        }
                    }
                    SettingsNavRow(
                        title = "Add pinned app",
                        value = if (state.anchors.size >= PreferencesRepository.MAX_ANCHORS) "Slots full" else null,
                        leading = { GlyphBookmark(chipTint, Modifier.size(18.dp)) },
                        onClick = { showAnchorPicker = true }
                    )
                    val selectedDockApps = state.apps.filter { it.packageName in state.dockApps }
                    SettingsNavRow(
                        title = "Dock apps",
                        value = if (selectedDockApps.isEmpty()) "No apps selected"
                        else selectedDockApps.joinToString(" · ") { it.label },
                        leading = { GlyphDock(chipTint, Modifier.size(18.dp)) },
                        divider = false,
                        onClick = { showDockPicker = true }
                    )
                }

                SettingsGroup(
                    title = "Pauses",
                    footer = "Pin stays put and opens now. Move opens now and changes place next session. Ask adds a short pause. Maze adds a pattern to trace."
                ) {
                    SettingsNavRow(
                        title = "Choose what each app does",
                        value = "${state.apps.size} apps",
                        leading = { GlyphPause(chipTint, Modifier.size(18.dp)) },
                        onClick = { showFrictionManager = true }
                    )
                    FrictionPreview(
                        selected = frictionPreviewDial,
                        onSelect = { frictionPreviewDial = it }
                    )
                    SettingsSwitchRow(
                        title = "Dim paused apps",
                        checked = state.grayscaleEnabled,
                        onCheckedChange = viewModel::setGrayscaleEnabled,
                        leading = { GlyphContrast(chipTint, Modifier.size(18.dp)) },
                        divider = false
                    )
                }

                SettingsGroup(
                    title = "Reshuffle",
                    footer = "When a new session reshuffles the grid."
                ) {
                    SessionMode.values().forEachIndexed { index, mode ->
                        SettingsCheckRow(
                            title = modeDisplayName(mode),
                            subtitle = modeDescription(mode),
                            selected = state.sessionMode == mode,
                            onSelect = { viewModel.setSessionMode(mode) },
                            divider = index < SessionMode.values().size - 1
                        )
                    }
                }

                SettingsGroup(
                    title = "Quiet mode",
                    footer = "Hold notifications and deliver daily digests."
                ) {
                    SettingsSwitchRow(
                        title = "Quiet mode",
                        checked = state.quietEnabled,
                        onCheckedChange = viewModel::setQuietEnabled,
                        leading = { GlyphBellOff(chipTint, Modifier.size(18.dp)) },
                        divider = state.quietEnabled
                    )
                    if (state.quietEnabled) {
                        SettingsNavRow(
                            title = "Digest notifications",
                            value = if (hasDigestPermission) "Allowed" else "Permission needed",
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasDigestPermission) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                        .putExtra(Settings.EXTRA_APP_PACKAGE, appContext.packageName)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    runCatching { appContext.startActivity(intent) }
                                }
                            }
                        )
                        SettingsNavRow(
                            title = "Notification listener",
                            value = "Grant access",
                            onClick = {
                                val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                runCatching { appContext.startActivity(intent) }
                            },
                            divider = false
                        )
                        Text(
                            text = "Inline replies will be lost. Messaging apps are excluded by default.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp)
                        )
                        Text(
                            text = "Only app names and notification counts are stored. Notification text is never saved.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp)
                        )
                        DigestPreviewCard(use24Hour = state.timeUse24h)
                    }
                }

                val quietEligibleApps = state.apps.filter(QuietEligibility::isQuietEligible)
                // The Maximum-friction preset makes every non-anchor app eligible, and the
                // settings body is one eager scroll — 100+ icon rows jank the whole screen.
                // Show 24 and let the user opt into the full wall; every row stays reachable.
                var quietExpanded by remember { mutableStateOf(false) }
                val quietVisible =
                    if (quietExpanded) quietEligibleApps else quietEligibleApps.take(24)
                SettingsGroup(
                    title = "Held apps",
                    footer = "Which paused apps get a digest instead of a buzz."
                ) {
                    if (quietEligibleApps.isEmpty()) {
                        Text(
                            text = "No eligible apps yet. Set apps to Ask or Maze under Pauses.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    } else {
                        quietVisible.forEachIndexed { index, app ->
                            AppQuietRow(
                                app = app,
                                iconPack = state.iconPack,
                                iconPackPackage = state.iconPackPackage,
                                checked = state.quietOptInPackages.contains(app.packageName),
                                onCheckedChange = { optedIn ->
                                    viewModel.setQuietOptIn(app.packageName, optedIn)
                                },
                                divider = index < quietVisible.size - 1
                            )
                        }
                        if (quietEligibleApps.size > 24) {
                            TextButton(
                                onClick = { quietExpanded = !quietExpanded },
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = if (quietExpanded) "Show fewer"
                                    else "Show all ${quietEligibleApps.size} apps",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }

                SettingsGroup(title = "Display") {
                    val packLabel = installedIconPacks.firstOrNull {
                        it.packageName == state.iconPackPackage
                    }?.label
                    val styleLabel = state.iconPack.ifBlank { "Squircle" }
                    val summary = when {
                        state.iconPackPackage.isBlank() -> styleLabel
                        packLabel != null -> "$packLabel · $styleLabel"
                        else -> "Pack unavailable · system icons"
                    }
                    SettingsNavRow(
                        title = "Icon shape and packs",
                        value = summary,
                        leading = { GlyphIcons(chipTint, Modifier.size(18.dp)) },
                        onClick = { showIconPackPicker = true }
                    )
                    SettingsSliderRow(
                        title = "Home icon size",
                        value = state.iconSizeDp.toFloat(),
                        valueLabel = "${state.iconSizeDp} dp",
                        valueRange = 40f..72f,
                        steps = 7,
                        onValueChange = { viewModel.setIconSizeDp(it.toInt()) }
                    )
                    SettingsSwitchRow(
                        title = "24-hour time",
                        checked = state.timeUse24h,
                        onCheckedChange = viewModel::setTimeUse24h,
                        leading = { GlyphClock(chipTint, Modifier.size(18.dp)) },
                        divider = false
                    )
                }

                SettingsGroup(title = "Activity") {
                    val pauses = state.stats.totalAborts.toInt()
                    val markers = listOf(1, 3, 5, 10, 20, 50, 100)
                    val nextMarker = markers.firstOrNull { it > pauses } ?: ((pauses / 100) + 1) * 100
                    val previousMarker = markers.lastOrNull { it <= pauses } ?: 0
                    val markerProgress = ((pauses - previousMarker).toFloat() /
                        (nextMarker - previousMarker).coerceAtLeast(1)).coerceIn(0f, 1f)
                    val pauseBadge = when {
                        pauses >= 100 -> "100 pauses"
                        pauses >= 50 -> "50 pauses"
                        pauses >= 20 -> "20 pauses"
                        pauses >= 10 -> "10 pauses"
                        pauses >= 5 -> "5 pauses"
                        pauses >= 3 -> "3 pauses"
                        pauses >= 1 -> "First pause"
                        else -> "First pause is waiting"
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "$pauses",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "times you paused instead of opening",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "This week's badge",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = pauseBadge,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        LinearProgressIndicator(
                            progress = { markerProgress },
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                        )
                        Text(
                            text = "Last 7 days: ${state.stats.gatedOpensLast7Days} opened after pausing · ${state.stats.totalBypasses} bypassed",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Next badge: $nextMarker pauses",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    SettingsNavRow(
                        title = "See this week",
                        value = null,
                        onClick = { showStatsDetail = true },
                        divider = false
                    )
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showFrictionManager) {
        FrictionSheet(
            apps = state.apps,
            dials = state.dials,
            anchors = state.anchors,
            iconPack = state.iconPack,
            iconPackPackage = state.iconPackPackage,
            onDialChange = { packageName, dial ->
                val app = state.apps.firstOrNull { it.packageName == packageName }
                if (dial == AppDial.ANCHOR && app != null && app.frictionDial != AppDial.ANCHOR) {
                    requestPin(app) { viewModel.setDial(packageName, dial) }
                } else {
                    viewModel.setDial(packageName, dial)
                }
            },
            onDismiss = { showFrictionManager = false }
        )
    }

    if (showAnchorPicker) {
        AnchorPickerSheet(
            availableApps = state.apps.filter {
                it.packageName !in state.anchors.map { anchor -> anchor.packageName }.toSet()
            },
            iconPack = state.iconPack,
            iconPackPackage = state.iconPackPackage,
            onAppSelected = { app ->
                showAnchorPicker = false
                requestPin(app) { viewModel.addAnchor(app.packageName) }
            },
            onDismiss = { showAnchorPicker = false }
        )
    }

    if (showDockPicker) {
        DockPickerSheet(
            apps = state.apps,
            dockApps = state.dockApps.toSet(),
            iconPack = state.iconPack,
            onToggle = viewModel::toggleDockApp,
            onDismiss = { showDockPicker = false }
        )
    }

    if (showIconPackPicker) {
        IconSheet(
            currentPack = state.iconPack,
            currentPackPackage = state.iconPackPackage,
            installedPacks = installedIconPacks,
            onShapeSelected = viewModel::setIconPack,
            onPackSelected = viewModel::setIconPackPackage,
            onDismiss = { showIconPackPicker = false }
        )
    }

    if (showStatsDetail) {
        StatsSheet(
            stats = state.stats,
            onDismiss = { showStatsDetail = false }
        )
    }

    socialPinApp?.let { app ->
        val explanation = when (socialPinStep) {
            1 -> "Pinning skips Scramble's pause and keeps ${app.label} on your home screen."
            2 -> "It will open in one tap, even when you meant to avoid a scroll."
            else -> "This is the last check. Pin ${app.label} and remove its pause?"
        }
        AlertDialog(
            onDismissRequest = {
                socialPinApp = null
                socialPinAction = null
                socialPinStep = 0
            },
            title = { Text("Pin ${app.label}?") },
            text = { Text("Check $socialPinStep of 3. $explanation") },
            confirmButton = {
                TextButton(onClick = {
                    if (socialPinStep >= 3) {
                        socialPinAction?.invoke()
                        socialPinApp = null
                        socialPinAction = null
                        socialPinStep = 0
                    } else {
                        socialPinStep += 1
                    }
                }) {
                    Text(if (socialPinStep >= 3) "Pin anyway" else "Continue")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    socialPinApp = null
                    socialPinAction = null
                    socialPinStep = 0
                }) { Text("Keep the pause") }
            }
        )
    }
}
