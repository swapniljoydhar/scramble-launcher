package com.scramble.launcher.ui.settings

import android.app.Application
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scramble.launcher.R
import com.scramble.launcher.data.prefs.PreferencesRepository
import com.scramble.launcher.data.icons.IconPackInfo
import com.scramble.launcher.data.icons.IconPackManager
import com.scramble.launcher.domain.model.AppDial
import com.scramble.launcher.domain.model.AppInfo
import com.scramble.launcher.domain.geometry.SessionManager.DrawerGesture
import com.scramble.launcher.domain.geometry.SessionManager.SessionMode
import com.scramble.launcher.ui.home.AppIcon
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.collect
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.scramble.launcher.ScrambleApplication
import com.scramble.launcher.domain.repo.AppRepository
import com.scramble.launcher.domain.model.Anchor
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ArrowBack
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
    onDismiss: () -> Unit = {}
) {
    val state = viewModel.uiState.collectAsStateWithLifecycle().value
    val appContext = LocalContext.current
    var hasDigestPermission by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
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
    var frictionSearch by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { paddingValues ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Tune your home screen", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Keep essentials close. Put a pause in front of the apps that pull you back.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // App Friction Dials
                SettingsSection(title = "App Friction") {
                    Text(
                        text = "Choose which apps stay easy to open and which ask you to pause.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = { showFrictionManager = true }) {
                        Text("Manage ${state.apps.size} apps")
                    }
                }

                // Anchors
                SettingsSection(title = "Anchors") {
                    state.anchors.forEachIndexed { index, anchor ->
                        val app = state.apps.find { it.packageName == anchor.packageName }
                        app?.let {
                            AnchorRow(
                                anchor = anchor,
                                app = it,
                                position = index,
                                iconPack = state.iconPack,
                                iconPackPackage = state.iconPackPackage,
                                onReorder = { from, to -> viewModel.reorderAnchors(from, to) },
                                onRemove = { viewModel.removeAnchor(anchor.packageName) }
                            )
                        }
                    }
                    Button(onClick = { showAnchorPicker = true }) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Add")
                            androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(end = 8.dp))
                            Text("Add Anchor")
                        }
                    }
                }

                SettingsSection(title = "Home dock") {
                    Text(
                        "Keep up to five apps beside the always available app drawer button.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val selectedDockApps = state.apps.filter { it.packageName in state.dockApps }
                    Text(
                        if (selectedDockApps.isEmpty()) "No apps selected" else selectedDockApps.joinToString(" · ") { it.label },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Button(onClick = { showDockPicker = true }) { Text("Choose dock apps") }
                }

                // Drawer Gesture
                SettingsSection(title = "App drawer") {
                    Text(
                        "Open the drawer with either swipe-up or the fixed dock button. The edge gesture is an optional extra.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Swipe up")
                            Text("Always available", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Edge swipe")
                            Text("Add an edge swipe shortcut", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = state.drawerGesture == DrawerGesture.CUSTOM_EDGE,
                            onCheckedChange = { if (it) viewModel.setDrawerGesture(DrawerGesture.CUSTOM_EDGE) }
                        )
                    }
                }

                // Session Mode
                SettingsSection(title = "Session Mode") {
                    SessionMode.values().forEach { mode ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(mode.name.replace("_", " "))
                                Text(modeDescription(mode), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = state.sessionMode == mode,
                                onCheckedChange = { if (it) viewModel.setSessionMode(mode) }
                            )
                        }
                    }
                }

                // Grayscale
                SettingsSection(title = "Grayscale Friction Apps") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Enable Grayscale")
                            Text("Grayscale friction apps (ASK/MAZE) on home screen", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = state.grayscaleEnabled,
                            onCheckedChange = { viewModel.setGrayscaleEnabled(it) }
                        )
                    }
                }

                SettingsSection(title = "Notification digests") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Quiet Mode")
                            Text("Hold notifications and deliver daily digests", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = state.quietEnabled,
                            onCheckedChange = { viewModel.setQuietEnabled(it) }
                        )
                    }
                    if (state.quietEnabled) {
                        Text(
                            text = "Note: Inline replies will be lost. Messaging apps excluded by default.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                        )
                        Text(
                            text = "Only app names and notification counts are stored. Notification text is never saved.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                        )
                        Button(onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasDigestPermission) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                    .putExtra(Settings.EXTRA_APP_PACKAGE, appContext.packageName)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                runCatching { appContext.startActivity(intent) }
                            }
                        }) {
                            Text(if (hasDigestPermission) "Manage digest notifications" else "Allow digest notifications")
                        }
                        Button(onClick = {
                            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            runCatching { appContext.startActivity(intent) }
                        }) {
                            Text("Grant notification listener access")
                        }
                    }
                }

                // Icon Pack
                SettingsSection(title = "App icons") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Icon shape")
                            val packLabel = installedIconPacks.firstOrNull {
                                it.packageName == state.iconPackPackage
                            }?.label
                            val styleLabel = state.iconPack.ifBlank { "System default shape" }
                            Text(
                                text = when {
                                    state.iconPackPackage.isBlank() -> styleLabel
                                    packLabel != null -> "$packLabel · $styleLabel"
                                    else -> "Pack unavailable · system icons"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        androidx.compose.material3.TextButton(onClick = { showIconPackPicker = true }) {
                            Text("Change")
                        }
                    }
                    Text("Home icon size: ${state.iconSizeDp} dp", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = state.iconSizeDp.toFloat(),
                        onValueChange = { viewModel.setIconSizeDp(it.toInt()) },
                        valueRange = 40f..72f,
                        steps = 7
                    )
                }

                // Per-app Quiet Opt-in (seeded from ASK/MAZE minus messaging)
                SettingsSection(title = "Quiet Opt-in (Per App)") {
                    val quietEligibleApps = state.apps.filter { app ->
                        app.frictionDial in setOf(AppDial.ASK, AppDial.MAZE) && !isMessagingApp(app)
                    }
                    if (quietEligibleApps.isEmpty()) {
                        Text("No eligible apps. Set apps to ASK or MAZE dial to enable Quiet opt-in.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        quietEligibleApps.forEach { app ->
                            val isOptedIn = state.quietOptInPackages.contains(app.packageName)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AppIcon(
                                    app = app,
                                    size = 48.dp,
                                    label = app.label,
                                    showLabel = true,
                                    iconPack = state.iconPack,
                                    iconPackPackage = state.iconPackPackage,
                                    grayscale = false,
                                    modifier = Modifier.padding(end = 16.dp)
                                )
                                Switch(
                                    checked = isOptedIn,
                                    onCheckedChange = { viewModel.setQuietOptIn(app.packageName, it) }
                                )
                            }
                        }
                    }
                }

                // Stats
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
                            Text("$pauses", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
                            Text("times you paused instead of opening", style = MaterialTheme.typography.bodyMedium)
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("This week's badge", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(pauseBadge, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    androidx.compose.material3.LinearProgressIndicator(
                        progress = { markerProgress },
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.secondary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                    Text(
                        "Last 7 days: ${state.stats.gatedOpensLast7Days} opened after pausing · ${state.stats.totalBypasses} bypassed",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text("Next badge: $nextMarker pauses", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = { showStatsDetail = true }) { Text("See this week") }
                }
            }
        }
    }

    if (showFrictionManager) {
        val visibleApps = state.apps.filter { it.label.contains(frictionSearch, ignoreCase = true) }
        AlertDialog(
            onDismissRequest = { showFrictionManager = false },
            title = { Text("App friction") },
            text = {
                Column {
                    OutlinedTextField(
                        value = frictionSearch,
                        onValueChange = { frictionSearch = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Find an app") }
                    )
                    LazyColumn(modifier = Modifier.height(420.dp)) {
                        items(visibleApps.size) { index ->
                            val app = visibleApps[index]
                            AppDialRow(
                                app = app,
                                currentDial = state.dials[app.packageName] ?: AppDial.MOVE,
                                iconPack = state.iconPack,
                                iconPackPackage = state.iconPackPackage,
                                onDialChange = { dial -> viewModel.setDial(app.packageName, dial) }
                            )
                        }
                        if (visibleApps.isEmpty()) {
                            item {
                                Text(
                                    if (state.apps.isEmpty()) "Loading launchable apps…" else "No matching apps",
                                    modifier = Modifier.padding(16.dp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFrictionManager = false }) { Text("Done") }
            }
        )
    }

    // Anchor picker dialog
    if (showAnchorPicker) {
        AnchorPickerDialog(
            onDismiss = { showAnchorPicker = false },
            onAppSelected = { app ->
                showAnchorPicker = false
                viewModel.addAnchor(app.packageName)
            },
            currentAnchors = state.anchors.map { it.packageName }.toSet(),
            availableApps = state.apps.filter { it.packageName !in state.anchors.map { it.packageName }.toSet() },
            iconPack = state.iconPack,
            iconPackPackage = state.iconPackPackage
        )
    }

    if (showDockPicker) {
        AlertDialog(
            onDismissRequest = { showDockPicker = false },
            title = { Text("Choose dock apps") },
            text = {
                Column {
                    Text("Select up to five. The drawer button stays in the dock.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyColumn(modifier = Modifier.height(420.dp)) {
                        items(state.apps.size) { index ->
                            val app = state.apps[index]
                            val selected = app.packageName in state.dockApps
                            val canSelect = selected || state.dockApps.size < 5
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = canSelect) { viewModel.toggleDockApp(app.packageName) }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AppIcon(app = app, size = 36.dp)
                                Text(app.label, modifier = Modifier.weight(1f).padding(start = 12.dp))
                                Checkbox(checked = selected, onCheckedChange = { if (canSelect) viewModel.toggleDockApp(app.packageName) })
                            }
                        }
                        if (state.apps.isEmpty()) item { Text("Loading installed apps…", modifier = Modifier.padding(16.dp)) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showDockPicker = false }) { Text("Done") } }
        )
    }

    // Icon pack picker dialog
    if (showIconPackPicker) {
        IconPackPickerDialog(
            onDismiss = { showIconPackPicker = false },
            currentPack = state.iconPack,
            currentPackPackage = state.iconPackPackage,
            installedPacks = installedIconPacks,
            onShapeSelected = viewModel::setIconPack,
            onPackSelected = viewModel::setIconPackPackage
        )
    }

    // Stats detail dialog
    if (showStatsDetail) {
        StatsDetailDialog(
            onDismiss = { showStatsDetail = false },
            stats = state.stats
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnchorPickerDialog(
    onDismiss: () -> Unit,
    onAppSelected: (AppInfo) -> Unit,
    currentAnchors: Set<String>,
    availableApps: List<AppInfo>,
    iconPack: String = "",
    iconPackPackage: String = ""
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredApps = remember(availableApps, searchQuery) {
        if (searchQuery.isBlank()) availableApps else availableApps.filter {
            it.label.contains(searchQuery, ignoreCase = true) ||
                it.packageName.contains(searchQuery, ignoreCase = true)
        }
    }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Anchor App") },
        text = {
            Column(modifier = Modifier.fillMaxWidth().height(400.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("Search apps") }
                )
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredApps) { app ->
                        val isSelected = currentAnchors.contains(app.packageName)
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isSelected) { onAppSelected(app) }
                                .padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AppIcon(
                                    app = app,
                                    size = 36.dp,
                                    label = "",
                                    showLabel = false,
                                    iconPack = iconPack,
                                    iconPackPackage = iconPackPackage
                                )
                                Text(text = app.label, style = MaterialTheme.typography.bodyLarge)
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IconPackPickerDialog(
    onDismiss: () -> Unit,
    currentPack: String,
    currentPackPackage: String,
    installedPacks: List<IconPackInfo>,
    onShapeSelected: (String) -> Unit,
    onPackSelected: (String) -> Unit
) {
    // Built-in packs
    val builtInPacks = listOf(
        "System default" to "",
        "Round" to "round",
        "Square" to "square",
        "Squircle" to "squircle"
    )

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("App icons") },
        text = {
            Column(modifier = Modifier.fillMaxWidth().height(400.dp)) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item { Text("Icon shape", style = MaterialTheme.typography.titleSmall) }
                    items(builtInPacks) { (label, pack) ->
                        val selected = currentPack == pack
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onShapeSelected(pack) }
                                .padding(16.dp),
                            colors = androidx.compose.material3.CardDefaults.cardColors(
                                containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest
                            )
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = label, style = MaterialTheme.typography.bodyLarge)
                                if (selected) {
                                    Icon(Icons.Filled.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            "Installed icon packs",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(top = 12.dp)
                        )
                    }
                    item {
                        val selected = currentPackPackage.isBlank()
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { onPackSelected("") },
                            colors = androidx.compose.material3.CardDefaults.cardColors(
                                containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest
                            )
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("System icons", style = MaterialTheme.typography.bodyLarge)
                                if (selected) Icon(Icons.Filled.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    if (installedPacks.isEmpty()) {
                        item {
                            Text(
                                "No compatible icon packs are installed.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    } else {
                        items(installedPacks, key = { it.packageName }) { pack ->
                            val selected = currentPackPackage == pack.packageName
                            Card(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    onPackSelected(pack.packageName)
                                },
                                colors = androidx.compose.material3.CardDefaults.cardColors(
                                    containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest
                                )
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(pack.label, style = MaterialTheme.typography.bodyLarge)
                                    if (selected) Icon(Icons.Filled.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsDetailDialog(
    onDismiss: () -> Unit,
    stats: Stats
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("This week's activity") },
        text = {
            Column(
                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("Counts from the last 7 days", color = MaterialTheme.colorScheme.onSurfaceVariant)
                StatRow("Paused instead of opening", stats.totalAborts.toString())
                StatRow("Opened after the pause", stats.gatedOpensLast7Days.toString())
                StatRow("Skipped the pause", stats.totalBypasses.toString())
                StatRow("Pause choices", "${stats.abortRate.toInt()}%")
                StatRow("Skip choices", "${stats.bypassRate.toInt()}%")
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 10.dp)
        )
        Column(
            modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            content()
        }
        androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
fun AppDialRow(
    app: AppInfo,
    currentDial: AppDial,
    iconPack: String = "",
    iconPackPackage: String = "",
    onDialChange: (AppDial) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AppIcon(
                app = app,
                size = 36.dp,
                label = "",
                showLabel = false,
                iconPack = iconPack,
                iconPackPackage = iconPackPackage
            )
            Text(
                text = app.label,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AppDial.values().forEach { dial ->
                val selected = currentDial == dial
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onDialChange(dial) }
                        .background(
                            if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                            androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
                        )
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = dial.name,
                        fontSize = androidx.compose.ui.unit.TextUnit(11f, androidx.compose.ui.unit.TextUnitType.Sp),
                        maxLines = 1,
                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
fun AnchorRow(
    anchor: com.scramble.launcher.domain.model.Anchor,
    app: AppInfo,
    position: Int,
    iconPack: String = "",
    iconPackPackage: String = "",
    onReorder: (Int, Int) -> Unit,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "${position + 1}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            AppIcon(
                app = app,
                size = 48.dp,
                iconPack = iconPack,
                iconPackPackage = iconPackPackage,
                label = app.label,
                showLabel = true,
                grayscale = false
            )
        }
        IconButton(onClick = onRemove) {
            Icon(
                imageVector = Icons.Filled.Delete,
                contentDescription = "Remove anchor"
            )
        }
    }
}

fun modeDescription(mode: SessionMode): String {
    return when (mode) {
        SessionMode.SCREEN_ON -> "New session on screen on"
        SessionMode.UNLOCK -> "New session on unlock"
        SessionMode.TIME_BASED -> "Time-based sessions (every 4 hours)"
    }
}

fun isMessagingApp(app: AppInfo): Boolean {
    return app.label.lowercase().contains("message") ||
           app.label.lowercase().contains("sms") ||
           app.label.lowercase().contains("chat") ||
           app.packageName.lowercase().contains("message") ||
           app.packageName.lowercase().contains("sms") ||
           app.packageName.lowercase().contains("whatsapp") ||
           app.packageName.lowercase().contains("telegram") ||
           app.packageName.lowercase().contains("signal")
}

data class SettingsUiState(
    val apps: List<AppInfo> = emptyList(),
    val dockApps: List<String> = emptyList(),
    val dials: Map<String, AppDial> = emptyMap(),
    val anchors: List<Anchor> = emptyList(),
    val drawerGesture: DrawerGesture = DrawerGesture.SWIPE_UP,
    val sessionMode: SessionMode = SessionMode.SCREEN_ON,
    val grayscaleEnabled: Boolean = false,
    val quietEnabled: Boolean = false,
    val quietOptInPackages: Set<String> = emptySet(),
    val iconPack: String = "",
    val iconPackPackage: String = "",
    val iconSizeDp: Int = 56,
    val stats: Stats = Stats()
)

data class Stats(
    val abortRate: Float = 0f,
    val bypassRate: Float = 0f,
    val gatedOpensLast7Days: Int = 0,
    val totalAborts: Long = 0,
    val totalBypasses: Long = 0
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val app: ScrambleApplication = application as ScrambleApplication
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState = _uiState.asStateFlow()

    private val prefs: PreferencesRepository = app.getPreferencesRepository()
    private val appRepository = app.getAppRepository()
    private val db = app.getDatabase()
    private val gateLogDao = db.gateLogDao()

    init {
        loadData()
        viewModelScope.launch { appRepository.refreshApps() }
        observeStats()
    }

    private fun loadData() {
        viewModelScope.launch { appRepository.allApps.collect { apps -> _uiState.value = _uiState.value.copy(apps = apps) } }
        viewModelScope.launch { prefs.dials.collect { d -> _uiState.value = _uiState.value.copy(dials = d) } }
        viewModelScope.launch { prefs.dockApps.collect { packages -> _uiState.value = _uiState.value.copy(dockApps = packages) } }
        viewModelScope.launch { prefs.anchors.collect { a -> _uiState.value = _uiState.value.copy(anchors = a) } }
        viewModelScope.launch { prefs.drawerGesture.collect { g -> _uiState.value = _uiState.value.copy(drawerGesture = g) } }
        viewModelScope.launch { prefs.sessionMode.collect { m -> _uiState.value = _uiState.value.copy(sessionMode = m) } }
        viewModelScope.launch { prefs.grayscaleEnabled.collect { e -> _uiState.value = _uiState.value.copy(grayscaleEnabled = e) } }
        viewModelScope.launch { prefs.quietEnabled.collect { e -> _uiState.value = _uiState.value.copy(quietEnabled = e) } }
        viewModelScope.launch { prefs.quietOptInPackages.collect { p -> _uiState.value = _uiState.value.copy(quietOptInPackages = p) } }
        viewModelScope.launch { prefs.iconPack.collect { p -> _uiState.value = _uiState.value.copy(iconPack = p) } }
        viewModelScope.launch { prefs.iconPackPackage.collect { p -> _uiState.value = _uiState.value.copy(iconPackPackage = p) } }
        viewModelScope.launch { prefs.iconSizeDp.collect { s -> _uiState.value = _uiState.value.copy(iconSizeDp = s) } }
    }

    private fun observeStats() {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val weekStart = now - TimeUnit.DAYS.toMillis(7)
            gateLogDao.getLogsSince(weekStart).collect { weekLogs ->
                val totalGatedOpens = weekLogs.count { it.outcome == 0 }
                val totalAborts = weekLogs.count { it.outcome == 1 }
                val totalBypasses = weekLogs.count { it.outcome == 2 }
                val totalInteractions = totalGatedOpens + totalAborts + totalBypasses

                val abortRate = if (totalInteractions > 0) totalAborts.toFloat() / totalInteractions * 100 else 0f
                val bypassRate = if (totalInteractions > 0) totalBypasses.toFloat() / totalInteractions * 100 else 0f
                _uiState.value = _uiState.value.copy(
                    stats = Stats(
                        abortRate = abortRate,
                        bypassRate = bypassRate,
                        gatedOpensLast7Days = totalGatedOpens,
                        totalAborts = totalAborts.toLong(),
                        totalBypasses = totalBypasses.toLong()
                    )
                )
            }
        }
    }

    fun setDial(packageName: String, dial: AppDial) {
        viewModelScope.launch {
            prefs.setDial(packageName, dial)
            _uiState.value = _uiState.value.copy(dials = _uiState.value.dials + (packageName to dial))
        }
    }

    fun toggleDockApp(packageName: String) {
        val selected = _uiState.value.dockApps.toMutableList()
        if (packageName in selected) selected.remove(packageName)
        else if (selected.size < 5) selected.add(packageName)
        viewModelScope.launch { prefs.setDockApps(selected) }
    }

    fun reorderAnchors(from: Int, to: Int) {
        viewModelScope.launch {
            val current = _uiState.value.anchors.toMutableList()
            val item = current.removeAt(from)
            current.add(to, item)
            val reindexed = current.mapIndexed { index, anchor -> anchor.copy(position = index) }
            prefs.setAnchors(reindexed)
            _uiState.value = _uiState.value.copy(anchors = reindexed)
        }
    }

    fun removeAnchor(packageName: String) {
        viewModelScope.launch {
            val current = _uiState.value.anchors.filter { it.packageName != packageName }
                .mapIndexed { index, anchor -> anchor.copy(position = index) }
            prefs.setAnchors(current)
            _uiState.value = _uiState.value.copy(anchors = current)
        }
    }

    fun addAnchor(packageName: String) {
        viewModelScope.launch {
            val current = _uiState.value.anchors.toMutableList()
            if (current.size < 5 && current.none { it.packageName == packageName }) {
                current.add(Anchor(packageName = packageName, position = current.size))
                prefs.setAnchors(current)
                _uiState.value = _uiState.value.copy(anchors = current)
            }
        }
    }

    fun setDrawerGesture(gesture: DrawerGesture) {
        viewModelScope.launch {
            prefs.setDrawerGesture(gesture)
            _uiState.value = _uiState.value.copy(drawerGesture = gesture)
        }
    }

    fun setSessionMode(mode: SessionMode) {
        viewModelScope.launch {
            prefs.setSessionMode(mode)
            _uiState.value = _uiState.value.copy(sessionMode = mode)
        }
    }

    fun setGrayscaleEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setGrayscaleEnabled(enabled)
            _uiState.value = _uiState.value.copy(grayscaleEnabled = enabled)
        }
    }

    fun setQuietEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setQuietEnabled(enabled)
            _uiState.value = _uiState.value.copy(quietEnabled = enabled)
            if (enabled) {
                com.scramble.launcher.service.DigestWorker.scheduleDigestWorkers(getApplication())
            } else {
                com.scramble.launcher.service.DigestWorker.cancelDigestWorkers(getApplication())
                com.scramble.launcher.service.DigestWorker.scheduleImmediateDigest(
                    getApplication(),
                    deliverWhenQuietDisabled = true
                )
            }
        }
    }

    fun setQuietOptIn(packageName: String, optedIn: Boolean) {
        viewModelScope.launch {
            if (optedIn) {
                prefs.addQuietOptInPackage(packageName)
            } else {
                prefs.removeQuietOptInPackage(packageName)
            }
            val current = _uiState.value.quietOptInPackages.toMutableSet()
            if (optedIn) current.add(packageName) else current.remove(packageName)
            _uiState.value = _uiState.value.copy(quietOptInPackages = current)
        }
    }

    fun setIconPack(pack: String) {
        viewModelScope.launch {
            prefs.setIconPack(pack)
            _uiState.value = _uiState.value.copy(iconPack = pack)
        }
    }

    fun setIconPackPackage(packageName: String) {
        viewModelScope.launch {
            prefs.setIconPackPackage(packageName)
            _uiState.value = _uiState.value.copy(iconPackPackage = packageName)
        }
    }

    fun setIconSizeDp(size: Int) {
        val safeSize = size.coerceIn(40, 72)
        _uiState.value = _uiState.value.copy(iconSizeDp = safeSize)
        viewModelScope.launch { prefs.setIconSizeDp(safeSize) }
    }
}
