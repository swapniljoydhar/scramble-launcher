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
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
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
import com.scramble.launcher.domain.geometry.SessionManager.DrawerGesture
import com.scramble.launcher.domain.geometry.SessionManager.SessionMode
import com.scramble.launcher.domain.model.AppDial
import com.scramble.launcher.ui.components.GlyphChevron
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Settings as a calm table of contents: sections are title + quiet description + hairline,
 * every control is a row, and every picker opens as a ScrambleSheet. No card boxes, no
 * stock dialogs, no jargon.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = viewModel(),
    onDismiss: () -> Unit = {}
) {
    val state = viewModel.uiState.collectAsStateWithLifecycle().value
    val appContext = LocalContext.current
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
                    .padding(horizontal = 20.dp)
            ) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Tune your home screen",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Keep essentials close. Put a pause in front of the apps that pull you back.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp, bottom = 20.dp)
                )

                SettingsSection(
                    title = "App friction",
                    description = "Choose which apps stay easy to open and which ask you to pause."
                ) {
                    ValueRow(
                        title = "Friction dials",
                        value = "${state.apps.size} apps managed",
                        onClick = { showFrictionManager = true }
                    )
                }

                SettingsSection(title = "Anchors") {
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
                    ValueRow(
                        title = "Add anchor",
                        value = if (state.anchors.size >= 5) "All five slots are full" else null,
                        onClick = { showAnchorPicker = true }
                    )
                }

                SettingsSection(
                    title = "Home dock",
                    description = "Keep up to five apps beside the always-available drawer button."
                ) {
                    val selectedDockApps = state.apps.filter { it.packageName in state.dockApps }
                    ValueRow(
                        title = "Dock apps",
                        value = if (selectedDockApps.isEmpty()) "No apps selected"
                        else selectedDockApps.joinToString(" · ") { it.label },
                        onClick = { showDockPicker = true }
                    )
                }

                SettingsSection(
                    title = "App drawer",
                    description = "Open the drawer with either swipe-up or the fixed dock button. The edge gesture is an optional extra."
                ) {
                    SwitchRow(
                        title = "Edge swipe",
                        checked = state.drawerGesture == DrawerGesture.CUSTOM_EDGE,
                        // The old switch could only ever turn on; off restores swipe-up.
                        onCheckedChange = {
                            viewModel.setDrawerGesture(
                                if (it) DrawerGesture.CUSTOM_EDGE else DrawerGesture.SWIPE_UP
                            )
                        }
                    )
                }

                SettingsSection(
                    title = "Session mode",
                    description = "When a new session reshuffles the grid."
                ) {
                    SessionMode.values().forEach { mode ->
                        ChoiceRow(
                            title = modeDisplayName(mode),
                            description = modeDescription(mode),
                            selected = state.sessionMode == mode,
                            onSelect = { viewModel.setSessionMode(mode) }
                        )
                    }
                }

                SettingsSection(title = "Grayscale") {
                    SwitchRow(
                        title = "Grayscale gated apps",
                        description = "Dim Ask and Maze apps on the home screen",
                        checked = state.grayscaleEnabled,
                        onCheckedChange = viewModel::setGrayscaleEnabled
                    )
                }

                SettingsSection(
                    title = "Quiet mode",
                    description = "Hold notifications and deliver daily digests."
                ) {
                    SwitchRow(
                        title = "Quiet mode",
                        checked = state.quietEnabled,
                        onCheckedChange = viewModel::setQuietEnabled
                    )
                    if (state.quietEnabled) {
                        Text(
                            text = "Inline replies will be lost. Messaging apps are excluded by default.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        Text(
                            text = "Only app names and notification counts are stored. Notification text is never saved.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        ValueRow(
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
                        ValueRow(
                            title = "Notification listener",
                            value = "Grant access",
                            onClick = {
                                val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                runCatching { appContext.startActivity(intent) }
                            }
                        )
                    }
                }

                SettingsSection(title = "App icons") {
                    val packLabel = installedIconPacks.firstOrNull {
                        it.packageName == state.iconPackPackage
                    }?.label
                    val styleLabel = state.iconPack.ifBlank { "System default shape" }
                    val summary = when {
                        state.iconPackPackage.isBlank() -> styleLabel
                        packLabel != null -> "$packLabel · $styleLabel"
                        else -> "Pack unavailable · system icons"
                    }
                    ValueRow(
                        title = "Icon shape and packs",
                        value = summary,
                        onClick = { showIconPackPicker = true }
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Home icon size",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${state.iconSizeDp} dp",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Slider(
                        value = state.iconSizeDp.toFloat(),
                        onValueChange = { viewModel.setIconSizeDp(it.toInt()) },
                        valueRange = 40f..72f,
                        steps = 7
                    )
                }

                val quietEligibleApps = state.apps.filter { app ->
                    app.frictionDial in setOf(AppDial.ASK, AppDial.MAZE) && !isMessagingApp(app)
                }
                // The Maximum-friction preset makes every non-anchor app eligible, and the
                // settings body is one eager scroll — 100+ icon rows jank the whole screen.
                // Show 24 and let the user opt into the full wall; every row stays reachable.
                var quietExpanded by remember { mutableStateOf(false) }
                val quietVisible =
                    if (quietExpanded) quietEligibleApps else quietEligibleApps.take(24)
                SettingsSection(
                    title = "Quiet opt-in",
                    description = "Per app — seeded from your Ask and Maze apps."
                ) {
                    if (quietEligibleApps.isEmpty()) {
                        Text(
                            text = "No eligible apps. Set apps to Ask or Maze to enable quiet opt-in.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        quietVisible.forEach { app ->
                            AppQuietRow(
                                app = app,
                                iconPack = state.iconPack,
                                iconPackPackage = state.iconPackPackage,
                                checked = state.quietOptInPackages.contains(app.packageName),
                                onCheckedChange = { optedIn ->
                                    viewModel.setQuietOptIn(app.packageName, optedIn)
                                }
                            )
                        }
                        if (quietEligibleApps.size > 24) {
                            TextButton(
                                onClick = { quietExpanded = !quietExpanded },
                                modifier = Modifier.padding(top = 4.dp)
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

                SettingsSection(title = "Your progress") {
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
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
                    ValueRow(
                        title = "See this week",
                        value = null,
                        onClick = { showStatsDetail = true }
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
            iconPack = state.iconPack,
            iconPackPackage = state.iconPackPackage,
            onDialChange = viewModel::setDial,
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
                viewModel.addAnchor(app.packageName)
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
}
