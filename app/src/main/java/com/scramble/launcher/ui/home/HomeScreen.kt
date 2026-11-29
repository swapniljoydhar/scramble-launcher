package com.scramble.launcher.ui.home

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ColorMatrixColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.view.WindowCompat
import com.scramble.launcher.R
import com.scramble.launcher.domain.model.Anchor
import com.scramble.launcher.domain.model.AppDial
import com.scramble.launcher.domain.model.AppInfo
import com.scramble.launcher.domain.model.DefaultDockApps
import com.scramble.launcher.domain.model.HomeFolder
import com.scramble.launcher.domain.model.Placement
import com.scramble.launcher.domain.model.Zone
import com.scramble.launcher.ui.gate.GateBottomSheet
import com.scramble.launcher.ui.gate.GateViewModel
import com.scramble.launcher.ui.gate.LoopBreakerScreen
import com.scramble.launcher.ui.widget.WidgetHost
import com.scramble.launcher.ui.widget.WidgetHostController
import com.scramble.launcher.domain.geometry.GeometryEngine
import com.scramble.launcher.domain.geometry.rememberScreenMetrics
import com.scramble.launcher.domain.geometry.SessionManager
import com.scramble.launcher.data.prefs.PreferencesRepository
import com.scramble.launcher.data.prefs.HomeFolderStore
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Spacer

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel = viewModel(),
    gateViewModel: GateViewModel = viewModel()
) {
    var showDrawer by remember { mutableStateOf(false) }
    var showFolder by remember { mutableStateOf(false) }
    var selectedFolderApps by remember { mutableStateOf<List<AppInfo>?>(null) }
    var selectedFolder by remember { mutableStateOf<HomeFolder?>(null) }
    var showGate by remember { mutableStateOf(false) }
    var showLoopBreaker by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var longPressApp by remember { mutableStateOf<AppInfo?>(null) }
    var showWidgetPicker by remember { mutableStateOf(false) }
    var pendingWidgetPackage by remember { mutableStateOf<String?>(null) }

    var apps by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
    var placements by remember { mutableStateOf<List<Placement>>(emptyList()) }
    var anchors by remember { mutableStateOf<List<Anchor>>(emptyList()) }
    var grayscaleEnabled by remember { mutableStateOf(false) }
    var sessionSeed by remember { mutableStateOf(viewModel.sessionSeed.value) }
    var manualPlacementOverrides by remember { mutableStateOf<Map<String, Placement>>(emptyMap()) }
    var appsLoaded by remember { mutableStateOf(false) }
    var placementsLoaded by remember { mutableStateOf(false) }
    var anchorsLoaded by remember { mutableStateOf(false) }
    var generatedPlacements by remember { mutableStateOf<List<Placement>>(emptyList()) }
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    SideEffect {
        WindowCompat.getInsetsController((context as Activity).window, (context as Activity).window.decorView).apply {
            val lightSurfaceVisible = showSettings || showFolder || showDrawer || showWidgetPicker
            isAppearanceLightStatusBars = lightSurfaceVisible
            isAppearanceLightNavigationBars = lightSurfaceVisible
        }
    }
    val folderStore = remember { HomeFolderStore(context) }
    var folders by remember { mutableStateOf(folderStore.load()) }
    var hiddenHomePackages by remember { mutableStateOf(folderStore.loadHiddenHomePackages()) }
    val homeApps = remember(apps, hiddenHomePackages) { visibleHomeApps(apps, hiddenHomePackages) }
    var pendingLaunchApp by remember { mutableStateOf<AppInfo?>(null) }
    val anchorPackageNames = remember(anchors) { anchors.mapTo(mutableSetOf()) { it.packageName } }
    
    // Widget host controller - persists across recompositions
    val widgetController = remember { WidgetHostController(context) }
    var widgetIds by remember { mutableStateOf<Set<Int>>(widgetController.getAllocatedIds()) }
    var widgetProviders by remember { mutableStateOf<Map<Int, AppWidgetProviderInfo>>(emptyMap()) }
    var widgetPages by remember { mutableStateOf(widgetIds.associateWith(widgetController::getWidgetPage)) }
    var pendingWidgetPage by remember { mutableStateOf(0) }
    val visibleAnchorCount = anchors.count { it.packageName !in hiddenHomePackages }
    val appPageCount = if (visibleAnchorCount == 0) 1 else
        1 + ((homeApps.size - visibleAnchorCount).coerceAtLeast(0) + 19) / 20
    val savedPageCount = maxOf(
        placements.maxOfOrNull { it.page + 1 } ?: 1,
        generatedPlacements.maxOfOrNull { it.page + 1 } ?: 1,
        manualPlacementOverrides.values.maxOfOrNull { it.page + 1 } ?: 1
    ).coerceAtLeast(1)
    val lastFolderPageCount = (folders.maxOfOrNull { it.page + 1 } ?: 1).coerceAtLeast(1)
    val lastWidgetPageCount = (widgetPages.values.maxOrNull()?.plus(1) ?: 1).coerceAtLeast(1)
    val pageCount = maxOf(appPageCount, savedPageCount, lastFolderPageCount, lastWidgetPageCount)
    val pagerState = rememberPagerState(pageCount = { pageCount })
    val pagerFlingBehavior = PagerDefaults.flingBehavior(
        state = pagerState,
        pagerSnapDistance = PagerSnapDistance.atMost(3)
    )
    val removeWidget: (Int) -> Unit = { widgetId ->
        widgetController.deleteWidgetId(widgetId)
        widgetIds = widgetIds - widgetId
        widgetPages = widgetPages - widgetId
        widgetProviders = widgetProviders - widgetId
    }

    val launchOrGate: (AppInfo) -> Unit = { app ->
        if (app.packageName !in anchorPackageNames &&
            app.frictionDial in setOf(AppDial.ASK, AppDial.MAZE)
        ) {
            pendingLaunchApp = app
            gateViewModel.openGate(app.packageName)
        } else {
            launchApp(context, app)
        }
    }

    LaunchedEffect(Unit) {
        launch { viewModel.apps.collect { apps = it; appsLoaded = true } }
        launch { viewModel.placements.collect { placements = it; placementsLoaded = true } }
        launch { viewModel.anchors.collect { anchors = it; anchorsLoaded = true } }
        launch { viewModel.grayscaleEnabled.collect { grayscaleEnabled = it } }
        launch { viewModel.sessionSeed.collect { sessionSeed = it } }
        
        // Start widget host listening
        widgetController.startListening()
        
        // Load existing widgets
        val allocated = widgetController.getAllocatedIds()
        widgetIds = allocated
        widgetPages = allocated.associateWith(widgetController::getWidgetPage)
        val providersMap = mutableMapOf<Int, AppWidgetProviderInfo>()
        val appWidgetManager = AppWidgetManager.getInstance(context)
        allocated.forEach { id ->
            val provider = appWidgetManager.getAppWidgetInfo(id)
            if (provider != null) {
                providersMap[id] = provider
            } else {
                widgetController.deleteWidgetId(id)
            }
        }
        widgetIds = providersMap.keys
        widgetPages = providersMap.keys.associateWith(widgetController::getWidgetPage)
        widgetProviders = providersMap
    }

    LaunchedEffect(apps) {
        val installedPackages = apps.mapTo(mutableSetOf()) { it.packageName }
        val retainedHiddenPackages = retainInstalledHiddenPackages(hiddenHomePackages, installedPackages)
        if (retainedHiddenPackages != hiddenHomePackages) {
            hiddenHomePackages = retainedHiddenPackages
            folderStore.saveHiddenHomePackages(retainedHiddenPackages)
        }
    }

    // Get screen metrics for GeometryEngine
    val screenMetrics = rememberScreenMetrics(
        handedness = viewModel.prefs.handedness.collectAsStateWithLifecycle(initialValue = GeometryEngine.Handedness.RIGHT).value
    )

    // Generate placements using GeometryEngine when session seed changes
    LaunchedEffect(sessionSeed, apps, anchors, placements, folders, screenMetrics, appsLoaded, placementsLoaded, anchorsLoaded) {
        if (!appsLoaded || !placementsLoaded || !anchorsLoaded || apps.isEmpty()) return@LaunchedEffect
        if (placements.isNotEmpty()) {
            generatedPlacements = emptyList()
            return@LaunchedEffect
        }
        val geometryEngine = (context.applicationContext as com.scramble.launcher.ScrambleApplication)
            .getGeometryEngine()
        val anchorPackages = anchors.map { it.packageName }.toSet()
        val oldAnchorPositions = anchors.mapNotNull { anchor ->
            viewModel.appRepository.getPlacement(anchor.packageName)?.let { anchor.packageName to it }
        }.toMap()
        val generated = reserveFolderCells(geometryEngine.generatePlacements(
            apps.map { it.packageName },
            anchors.map { it.packageName },
            geometryEngine.computeZones(screenMetrics),
            sessionSeed
        ).map { placement ->
            val oldPosition = oldAnchorPositions[placement.packageName]
            if (placement.packageName in anchorPackages && oldPosition != null) {
                oldPosition.copy(sessionSeed = sessionSeed)
            } else placement
        }, folders)
        generatedPlacements = generated
        if (generated.isNotEmpty()) viewModel.appRepository.savePlacements(generated, sessionSeed)
    }

    // Clean up widget host on dispose
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            widgetController.stopListening()
        }
    }

    val frictionApps = homeApps

    // Use generated placements from GeometryEngine, fall back to database placements
    val effectivePlacements = remember(placements, generatedPlacements, apps) {
        if (placements.isNotEmpty()) {
            val currentPackages = apps.mapTo(mutableSetOf()) { it.packageName }
            placements.filter { it.packageName in currentPackages }
        } else generatedPlacements
    }.map { placement -> manualPlacementOverrides[placement.packageName] ?: placement }

    LaunchedEffect(placements, folders, placementsLoaded, sessionSeed) {
        if (!placementsLoaded || placements.isEmpty()) return@LaunchedEffect
        val reserved = reserveFolderCells(placements, folders)
        if (reserved != placements) {
            manualPlacementOverrides = reserved.associateBy { it.packageName }
            viewModel.appRepository.savePlacements(reserved, sessionSeed)
        }
    }

    LaunchedEffect(apps, placements, placementsLoaded, sessionSeed, folders) {
        if (!placementsLoaded || placements.isEmpty() || apps.isEmpty()) return@LaunchedEffect
        val missingApps = apps.filterNot { app -> placements.any { it.packageName == app.packageName } }
        if (missingApps.isEmpty()) return@LaunchedEffect

        val occupied = placements.groupBy { it.page }.mapValues { (_, entries) ->
            entries.mapTo(mutableSetOf()) { it.row.coerceIn(0, 4) * 4 + it.col.coerceIn(0, 3) }
        }.toMutableMap()
        folders.forEach { folder ->
            occupied.getOrPut(folder.page) { mutableSetOf() }.add(folder.row.coerceIn(0, 4) * 4 + folder.col.coerceIn(0, 3))
        }
        val lastPage = maxOf(1, placements.maxOfOrNull { it.page } ?: 1, folders.maxOfOrNull { it.page } ?: 1)
        val additions = missingApps.sortedBy { it.label.lowercase() }.map { app ->
            val page = (1..lastPage).firstOrNull { page -> occupied[page].orEmpty().size < 20 } ?: lastPage + 1
            val cells = occupied.getOrPut(page) { mutableSetOf() }
            val cell = (0 until 20).firstOrNull { it !in cells } ?: 0
            cells += cell
            Placement(app.packageName, page, cell / 4, cell % 4, Zone.COLD, sessionSeed)
        }
        placements = (placements + additions).distinctBy { it.packageName }
        viewModel.appRepository.savePlacements(additions, sessionSeed)
    }

    LaunchedEffect(sessionSeed) { manualPlacementOverrides = emptyMap() }

    val reorderApps: (AppInfo, AppInfo) -> Unit = { first, second ->
        val firstPlacement = effectivePlacements.firstOrNull { it.packageName == first.packageName }
        val secondPlacement = effectivePlacements.firstOrNull { it.packageName == second.packageName }
        if (firstPlacement != null && secondPlacement != null && firstPlacement.page == secondPlacement.page) {
            val updated = effectivePlacements.map { placement ->
                when (placement.packageName) {
                    first.packageName -> placement.copy(row = secondPlacement.row, col = secondPlacement.col)
                    second.packageName -> placement.copy(row = firstPlacement.row, col = firstPlacement.col)
                    else -> placement
                }
            }
            manualPlacementOverrides = updated.associateBy { it.packageName }
            scope.launch { viewModel.appRepository.savePlacements(updated, sessionSeed) }
        }
    }

    val moveAppToCell: (AppInfo, Int, Int, Int) -> Unit = { app, page, row, col ->
        val targetOccupied = effectivePlacements.any {
            it.packageName != app.packageName && it.page == page && it.row == row && it.col == col
        } || folders.any { it.page == page && it.row == row && it.col == col }
        val current = effectivePlacements.firstOrNull { it.packageName == app.packageName }
        if (!targetOccupied && current != null &&
            (current.page != page || current.row != row || current.col != col)
        ) {
            val moved = current.copy(page = page, row = row, col = col)
            val updated = effectivePlacements.map { if (it.packageName == app.packageName) moved else it }
            manualPlacementOverrides = updated.associateBy { it.packageName }
            scope.launch { viewModel.appRepository.savePlacements(updated, sessionSeed) }
        }
    }

    val addAppToFolder: (AppInfo, HomeFolder) -> Unit = { app, folder ->
        if (app.packageName !in folder.packageNames) {
            folders = folders.mapNotNull { existing ->
                when {
                    existing.id == folder.id -> existing.copy(packageNames = existing.packageNames + app.packageName)
                    app.packageName in existing.packageNames -> {
                        val remaining = existing.packageNames - app.packageName
                        if (remaining.size > 1) existing.copy(packageNames = remaining) else null
                    }
                    else -> existing
                }
            }
            folderStore.save(folders)
        }
    }

    val deleteFolder: () -> Unit = {
        val folder = selectedFolder
        if (folder != null) {
            val members = apps.filter { it.packageName in folder.packageNames }
            val memberPackages = folder.packageNames.toSet()
            val occupiedByPage = mutableMapOf<Int, MutableSet<Int>>()
            effectivePlacements.filter { it.packageName !in memberPackages }.forEach { placement ->
                occupiedByPage.getOrPut(placement.page) { mutableSetOf() }
                    .add(placement.row.coerceIn(0, 4) * 4 + placement.col.coerceIn(0, 3))
            }
            folders.filterNot { it.id == folder.id }.forEach { other ->
                occupiedByPage.getOrPut(other.page) { mutableSetOf() }
                    .add(other.row.coerceIn(0, 4) * 4 + other.col.coerceIn(0, 3))
            }
            var nextPage = maxOf(1, folder.page)
            val released = members.map { app ->
                while ((occupiedByPage[nextPage]?.size ?: 0) >= 20) nextPage++
                val occupied = occupiedByPage.getOrPut(nextPage) { mutableSetOf() }
                val cell = (0 until 20).first { it !in occupied }
                occupied += cell
                val old = effectivePlacements.firstOrNull { it.packageName == app.packageName }
                Placement(
                    packageName = app.packageName,
                    page = nextPage,
                    row = cell / 4,
                    col = cell % 4,
                    zone = old?.zone ?: Zone.COLD,
                    sessionSeed = sessionSeed
                )
            }
            val updated = (effectivePlacements.filterNot { it.packageName in memberPackages } + released)
                .distinctBy { it.packageName }
            manualPlacementOverrides = updated.associateBy { it.packageName }
            scope.launch { viewModel.appRepository.savePlacements(released, sessionSeed) }
            folders = folders.filterNot { it.id == folder.id }
            folderStore.save(folders)
            showFolder = false
            selectedFolderApps = null
            selectedFolder = null
        }
    }

    val moveAppAcrossPages: (AppInfo, Int) -> Unit = { app, direction ->
        val current = effectivePlacements.firstOrNull { it.packageName == app.packageName }
        if (current != null) {
            val lastPage = maxOf(
                effectivePlacements.maxOfOrNull { it.page } ?: 0,
                folders.maxOfOrNull { it.page } ?: 0
            )
            val page = (current.page + direction).coerceIn(0, lastPage + 1)
            if (page != current.page) {
                val occupied = effectivePlacements
                    .filter { it.packageName != app.packageName && it.page == page }
                    .mapTo(mutableSetOf()) { it.row.coerceIn(0, 4) * 4 + it.col.coerceIn(0, 3) }
                folders.filter { it.page == page }.forEach { occupied += it.row.coerceIn(0, 4) * 4 + it.col.coerceIn(0, 3) }
                val cell = (0 until 20).firstOrNull { it !in occupied }
                if (cell != null) {
                    moveAppToCell(app, page, cell / 4, cell % 4)
                    scope.launch { pagerState.animateScrollToPage(page) }
                }
            }
        }
    }

    // Observe gate state
    val gateState = gateViewModel.state.collectAsStateWithLifecycle()

    // Collect packages with unread notifications for notification dots
    val packagesWithUnread = viewModel.packagesWithUnreadNotifications.collectAsStateWithLifecycle(initialValue = emptySet()).value

    // Collect drawer gesture preference
    val drawerGesture = viewModel.prefs.drawerGesture.collectAsStateWithLifecycle(initialValue = SessionManager.DrawerGesture.SWIPE_UP).value

    // Collect handedness preference
    val handedness = viewModel.prefs.handedness.collectAsStateWithLifecycle(initialValue = GeometryEngine.Handedness.RIGHT).value
    val iconSizeDp = viewModel.prefs.iconSizeDp.collectAsStateWithLifecycle(initialValue = 56).value
    val iconPack = viewModel.prefs.iconPack.collectAsStateWithLifecycle(initialValue = "").value
    val iconPackPackage = viewModel.prefs.iconPackPackage.collectAsStateWithLifecycle(initialValue = "").value
    val dockPackageNames = viewModel.prefs.dockApps.collectAsStateWithLifecycle(initialValue = emptyList()).value
    val dockApps = remember(apps, dockPackageNames) {
        dockPackageNames.mapNotNull { packageName -> apps.firstOrNull { it.packageName == packageName } }
    }

    LaunchedEffect(apps) {
        if (apps.isNotEmpty()) {
            viewModel.prefs.initializeDockAppsIfMissing(DefaultDockApps.select(apps))
        }
    }

    // Variables for folder drag-out handling
    val currentPlacementsForDialog = viewModel.placements.collectAsStateWithLifecycle(initialValue = emptyList()).value
    val currentSeedForDialog = viewModel.sessionSeed.collectAsStateWithLifecycle(initialValue = System.currentTimeMillis()).value

    val createFolder: (AppInfo, AppInfo) -> Unit = { first, second ->
        val targetPlacement = effectivePlacements.find { it.packageName == second.packageName }
        val folder = HomeFolder(
            id = java.util.UUID.randomUUID().toString(),
            name = "Folder",
            packageNames = listOf(first.packageName, second.packageName).distinct(),
            page = targetPlacement?.page ?: pagerState.currentPage.coerceAtLeast(1),
            row = targetPlacement?.row ?: 0,
            col = targetPlacement?.col ?: 0
        )
        folders = (folders.filterNot { existing -> existing.packageNames.any(folder.packageNames::contains) } + folder)
        folderStore.save(folders)
        selectedFolder = folder
        selectedFolderApps = apps.filter { it.packageName in folder.packageNames }
        showFolder = true
    }

    androidx.activity.compose.BackHandler(enabled = showDrawer) { showDrawer = false }
    androidx.activity.compose.BackHandler(enabled = showSettings) { showSettings = false }
    androidx.activity.compose.BackHandler(enabled = showWidgetPicker) { showWidgetPicker = false }
    androidx.activity.compose.BackHandler(enabled = showFolder) { 
        showFolder = false
        selectedFolderApps = null
    }
    androidx.activity.compose.BackHandler(
        enabled = !showDrawer && !showSettings && !showWidgetPicker && !showFolder &&
            !showGate && !showLoopBreaker
    ) {
        // Home is the root destination; Back has nowhere further to navigate.
    }

    LaunchedEffect(gateState.value.status) {
        when (gateState.value.status) {
            GateViewModel.GateStatus.Active -> {
                showGate = true
            }
            GateViewModel.GateStatus.LoopDetected -> {
                showLoopBreaker = true
            }
            GateViewModel.GateStatus.Aborted, GateViewModel.GateStatus.Bypassed -> {
                pendingLaunchApp = null
                kotlinx.coroutines.delay(1_200)
                showGate = false
                gateViewModel.reset()
            }
            GateViewModel.GateStatus.Cooldown -> {
                pendingLaunchApp = null
                showGate = true
                kotlinx.coroutines.delay(2_500)
                showGate = false
                gateViewModel.reset()
            }
            GateViewModel.GateStatus.Idle -> {
                showGate = false
                showLoopBreaker = false
                pendingLaunchApp?.let { launchApp(context, it) }
                pendingLaunchApp = null
            }
        }
    }

    // Widget picker launcher
    var pendingWidgetId by remember { mutableStateOf(-1) }
    fun commitWidget(widgetId: Int, provider: AppWidgetProviderInfo) {
        widgetController.setWidgetPage(widgetId, pendingWidgetPage)
        widgetIds = widgetIds + widgetId
        widgetPages = widgetPages + (widgetId to pendingWidgetPage)
        widgetProviders = widgetProviders + (widgetId to provider)
        pendingWidgetId = -1
    }
    val configureWidgetLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
        onResult = { result ->
            val id = result.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingWidgetId)
                ?: pendingWidgetId
            val provider = if (id != -1) AppWidgetManager.getInstance(context).getAppWidgetInfo(id) else null
            if (result.resultCode == Activity.RESULT_OK && id != -1 && provider != null) {
                commitWidget(id, provider)
            } else if (pendingWidgetId != -1) {
                removeWidget(pendingWidgetId)
                pendingWidgetId = -1
            }
        }
    )
    val bindWidgetLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
        onResult = { result ->
            val id = result.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingWidgetId)
                ?: pendingWidgetId
            val provider = if (result.resultCode == Activity.RESULT_OK && id != -1)
                AppWidgetManager.getInstance(context).getAppWidgetInfo(id) else null
            if (provider == null) {
                if (pendingWidgetId != -1) removeWidget(pendingWidgetId)
                pendingWidgetId = -1
            } else if (provider.configure != null) {
                configureWidgetLauncher.launch(widgetController.requestConfigure(id, provider))
            } else {
                commitWidget(id, provider)
            }
        }
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {

                // Quick actions strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    androidx.compose.material3.IconButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_SET_WALLPAPER))
                            }
                        },
                        modifier = Modifier.size(40.dp)
                    ) {
                        androidx.compose.material3.Icon(
                            Icons.Filled.Wallpaper,
                            contentDescription = "Change wallpaper",
                            tint = Color.White.copy(alpha = 0.82f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    androidx.compose.material3.IconButton(
                        onClick = { showWidgetPicker = true },
                        modifier = Modifier.size(40.dp)
                    ) {
                        androidx.compose.material3.Icon(
                            Icons.Filled.Widgets,
                            contentDescription = "Add widget",
                            tint = Color.White.copy(alpha = 0.82f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    androidx.compose.material3.IconButton(
                        onClick = {
                            runCatching {
                                context.startActivity(android.content.Intent(android.provider.Settings.ACTION_SETTINGS))
                            }
                        },
                        modifier = Modifier.size(40.dp)
                    ) {
                        androidx.compose.material3.Icon(
                            Icons.Filled.Settings,
                            contentDescription = "System settings",
                            tint = Color.White.copy(alpha = 0.82f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    androidx.compose.material3.IconButton(
                        onClick = { showSettings = true },
                        modifier = Modifier.size(40.dp)
                    ) {
                        androidx.compose.material3.Icon(
                            Icons.Filled.Tune,
                            contentDescription = "Launcher settings",
                            tint = Color.White.copy(alpha = 0.82f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Page content
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                        flingBehavior = pagerFlingBehavior
                    ) { currentPage ->
                        if (currentPage == 0) PageOneContent(
                            apps = homeApps,
                            folders = folders,
                            placements = effectivePlacements,
                            grayscaleEnabled = grayscaleEnabled,
                            onAppClick = { app ->
                                launchOrGate(app)
                            },
                            onAppLongClick = { app -> longPressApp = app },
                            onCreateFolder = { app1, app2 ->
                                createFolder(app1, app2)
                            },
                            onReorderApps = reorderApps,
                            onMoveApp = moveAppToCell,
                            onMoveAppAdjacentPage = moveAppAcrossPages,
                            onAddAppToFolder = addAppToFolder,
                            onFolderClick = { folder ->
                                selectedFolder = folder
                                selectedFolderApps = apps.filter { it.packageName in folder.packageNames }
                                showFolder = true
                            },
                            onChooseHomeApps = { showSettings = true },
                            widgetIds = widgetIds,
                            widgetPages = widgetPages,
                            widgetProviders = widgetProviders,
                            widgetController = widgetController,
                            onRemoveWidget = removeWidget,
                            packagesWithUnread = packagesWithUnread
                        )
                        else PageContent(
                            page = currentPage,
                            apps = frictionApps,
                            placements = effectivePlacements,
                            zone = Zone.COLD,
                            grayscaleEnabled = grayscaleEnabled,
                            onAppClick = { app ->
                                launchOrGate(app)
                            },
                            onAppLongClick = { app -> longPressApp = app },
                            onCreateFolder = { app1, app2 ->
                                createFolder(app1, app2)
                            },
                            onReorderApps = reorderApps,
                            onMoveApp = moveAppToCell,
                            onMoveAppAdjacentPage = moveAppAcrossPages,
                            onAddAppToFolder = addAppToFolder,
                            folders = folders,
                            onFolderClick = { folder ->
                                selectedFolder = folder
                                selectedFolderApps = apps.filter { it.packageName in folder.packageNames }
                                showFolder = true
                            },
                            widgetIds = widgetIds,
                            widgetPages = widgetPages,
                            widgetProviders = widgetProviders,
                            widgetController = widgetController,
                            onRemoveWidget = removeWidget,
                            packagesWithUnread = packagesWithUnread,
                            iconSizeDp = iconSizeDp,
                            iconPack = iconPack,
                            iconPackPackage = iconPackPackage
                        )
                    }
                }

            // Page indicator
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                (0 until pageCount).forEach { page ->
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clickable { scope.launch { pagerState.animateScrollToPage(page) } },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (page == pagerState.currentPage) 8.dp else 6.dp)
                                .background(
                                    if (page == pagerState.currentPage) Color.White
                                    else Color.White.copy(alpha = 0.55f),
                                    CircleShape
                                )
                        )
                    }
                }
            }

            // Dock
            Dock(
                apps = dockApps,
                onAppClick = { launchOrGate(it) },
                onAppLongClick = { longPressApp = it },
                packagesWithUnread = packagesWithUnread,
                iconSizeDp = iconSizeDp,
                iconPack = iconPack,
                iconPackPackage = iconPackPackage,
                onOpenDrawer = { showDrawer = true }
            )
            }

            // Drawer swipe gestures overlay (bottom strip / thumb-side edge)
            CustomEdgeSwipeDetector(
                drawerGesture = drawerGesture,
                showDrawer = { showDrawer = true },
                handedness = handedness
            )

            // Gate bottom sheet (full-screen scrim blocks taps behind it)
            if (showGate) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.5f))
                        .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { },
                    contentAlignment = Alignment.TopCenter
                ) {
                    GateBottomSheet(
                        viewModel = gateViewModel,
                        onDismiss = {
                            showGate = false
                            gateViewModel.reset()
                        }
                    )
                }
            }

            // Loop breaker screen
            if (showLoopBreaker) {
                LoopBreakerScreen(
                    viewModel = gateViewModel,
                    onDismiss = {
                        showLoopBreaker = false
                    }
                )
            }

            // App drawer
            if (showDrawer) {
                com.scramble.launcher.ui.drawer.AppDrawer(
                    onAppClick = { app ->
                        showDrawer = false
                        launchOrGate(app)
                    },
                    onAppLongClick = { app -> longPressApp = app },
                    onDismiss = { showDrawer = false }
                )
            }

            // Settings
            if (showSettings) {
                com.scramble.launcher.ui.settings.SettingsScreen(onDismiss = { showSettings = false })
            }

            // Folder screen
            if (showFolder && selectedFolderApps != null) {
                com.scramble.launcher.ui.folder.FolderScreen(
                    apps = selectedFolderApps!!,
                    onDismiss = {
                        showFolder = false
                        selectedFolderApps = null
                        selectedFolder = null
                    },
                    onAppClick = { app ->
                        launchOrGate(app)
                    },
                    onAppLongClick = { app -> longPressApp = app },
                    sessionSeed = sessionSeed,
                    globalGrayscaleEnabled = grayscaleEnabled,
                    folderGrayscaleEnabled = selectedFolder?.grayscaleEnabled,
                    onGrayscaleEnabledChange = { enabled ->
                        selectedFolder?.let { current ->
                            val updated = current.copy(grayscaleEnabled = enabled)
                            selectedFolder = updated
                            folders = folders.map { if (it.id == updated.id) updated else it }
                            folderStore.save(folders)
                        }
                    },
                    folderName = selectedFolder?.name ?: "Folder",
                    onRename = { name ->
                        selectedFolder?.let { current ->
                            val renamed = current.copy(name = name.trim().ifBlank { "Folder" })
                            folders = folders.map { if (it.id == current.id) renamed else it }
                            selectedFolder = renamed
                            folderStore.save(folders)
                        }
                    },
                    onDelete = deleteFolder,
                    iconPack = iconPack,
                    iconPackPackage = iconPackPackage
                )
            }

            // Long-press app menu
            longPressApp?.let { app ->
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { longPressApp = null },
                    title = { Text(app.label) },
                    text = {
                        Column(
                            modifier = Modifier.padding(top = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(app.packageName)
                            androidx.compose.material3.TextButton(onClick = {
                                pendingWidgetPackage = app.packageName
                                longPressApp = null
                                showWidgetPicker = true
                            }) {
                                Text("Add this app's widget")
                            }
                            androidx.compose.material3.TextButton(onClick = {
                                longPressApp = null
                                runCatching {
                                    context.startActivity(
                                        Intent(
                                            android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            android.net.Uri.parse("package:${app.packageName}")
                                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            }) {
                                Text("Clear storage in Android settings")
                            }
                            androidx.compose.material3.TextButton(onClick = {
                                val folder = selectedFolder?.takeIf { app.packageName in it.packageNames }
                                longPressApp = null
                                if (folder != null) {
                                    val remainingPackages = folder.packageNames - app.packageName
                                    val updatedFolders = if (remainingPackages.size >= 2) {
                                        folders.map { existing ->
                                            if (existing.id == folder.id) existing.copy(packageNames = remainingPackages)
                                            else existing
                                        }
                                    } else {
                                        folders.filterNot { it.id == folder.id }
                                    }
                                    folders = updatedFolders
                                    folderStore.save(updatedFolders)
                                    val restoredPlacements = reserveFolderCells(currentPlacementsForDialog, updatedFolders)
                                    manualPlacementOverrides = restoredPlacements.associateBy { it.packageName }
                                    scope.launch {
                                        viewModel.appRepository.savePlacements(restoredPlacements, currentSeedForDialog)
                                    }
                                    if (remainingPackages.size < 2) {
                                        showFolder = false
                                        selectedFolderApps = null
                                        selectedFolder = null
                                    } else {
                                        selectedFolder = folder.copy(packageNames = remainingPackages)
                                        selectedFolderApps = apps.filter { it.packageName in remainingPackages }
                                    }
                                } else {
                                    hiddenHomePackages = if (app.packageName in hiddenHomePackages) {
                                        hiddenHomePackages - app.packageName
                                    } else {
                                        hiddenHomePackages + app.packageName
                                    }
                                    folderStore.saveHiddenHomePackages(hiddenHomePackages)
                                }
                            }) {
                                val label = when {
                                    selectedFolder?.packageNames?.contains(app.packageName) == true -> "Remove from folder"
                                    app.packageName in hiddenHomePackages -> "Add to home"
                                    else -> "Remove from home"
                                }
                                Text(label, color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    },
                    confirmButton = {
                        androidx.compose.material3.TextButton(onClick = {
                            longPressApp = null
                            runCatching {
                                context.startActivity(
                                    android.content.Intent(
                                        android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        android.net.Uri.parse("package:${app.packageName}")
                                    ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }) { Text("App info") }
                    },
                    dismissButton = {
                        androidx.compose.material3.TextButton(onClick = {
                            longPressApp = null
                            runCatching {
                                context.startActivity(
                                    android.content.Intent(
                                        android.content.Intent.ACTION_DELETE,
                                        android.net.Uri.parse("package:${app.packageName}")
                                    ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }) { Text("Uninstall") }
                    }
                )
            }

            // Widget picker
            if (showWidgetPicker) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.5f))
                        .clickable { showWidgetPicker = false },
                    contentAlignment = Alignment.BottomCenter
                ) {
                    WidgetPickerSheet(
                        providerPackage = pendingWidgetPackage,
                        onDismiss = { showWidgetPicker = false; pendingWidgetPackage = null },
                        onWidgetSelected = { provider ->
                            showWidgetPicker = false
                            pendingWidgetPackage = null
                            pendingWidgetPage = pagerState.currentPage
                            val widgetId = widgetController.allocateWidgetId()
                            pendingWidgetId = widgetId
                            val bound = widgetController.bindWidget(widgetId, provider)
                            if (bound) {
                                if (provider.configure != null) {
                                    configureWidgetLauncher.launch(
                                        widgetController.requestConfigure(widgetId, provider)
                                    )
                                } else {
                                    commitWidget(widgetId, provider)
                                }
                            } else {
                                // Ask the system for bind permission
                                bindWidgetLauncher.launch(
                                    widgetController.requestBindPermission(widgetId, provider.provider)
                                )
                            }
                        }
                    )
                }
            }
        }
    }

@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
fun Dock(
    apps: List<AppInfo>,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    packagesWithUnread: Set<String>,
    iconSizeDp: Int = 56,
    iconPack: String = "",
    iconPackPackage: String = "",
    onOpenDrawer: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        apps.take(5).forEach { app ->
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .combinedClickable(
                        onClick = { onAppClick(app) },
                        onLongClick = { onAppLongClick(app) }
                    ),
                contentAlignment = Alignment.Center
            ) {
                AppIcon(
                    app = app,
                    size = (iconSizeDp * 0.72f).coerceAtMost(44f).dp,
                    iconPack = iconPack,
                    iconPackPackage = iconPackPackage,
                    hasNotificationDot = packagesWithUnread.contains(app.packageName)
                )
            }
        }
        Box(
            modifier = Modifier
                .size(56.dp)
                .clickable { onOpenDrawer() }
                .semantics(mergeDescendants = true) {
                    contentDescription = "App drawer"
                    role = Role.Button
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Apps,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
fun PageOneContent(
    apps: List<AppInfo>,
    folders: List<HomeFolder>,
    placements: List<Placement>,
    grayscaleEnabled: Boolean,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onCreateFolder: (AppInfo, AppInfo) -> Unit,
    onReorderApps: (AppInfo, AppInfo) -> Unit = { _, _ -> },
    onMoveApp: (AppInfo, Int, Int, Int) -> Unit = { _, _, _, _ -> },
    onMoveAppAdjacentPage: (AppInfo, Int) -> Unit = { _, _ -> },
    onAddAppToFolder: (AppInfo, HomeFolder) -> Unit = { _, _ -> },
    onFolderClick: (HomeFolder) -> Unit,
    onChooseHomeApps: () -> Unit,
    widgetIds: Set<Int>,
    widgetPages: Map<Int, Int>,
    widgetProviders: Map<Int, AppWidgetProviderInfo>,
    widgetController: WidgetHostController,
    onRemoveWidget: (Int) -> Unit,
    packagesWithUnread: Set<String>
) {
    Column(modifier = Modifier.fillMaxSize()) {
        val pageWidgetIds = widgetIds.filter { widgetPages[it] == 0 }
        if (pageWidgetIds.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pageWidgetIds.forEach { widgetId ->
                    val provider = widgetProviders[widgetId]
                    provider?.let {
                        val weight = if (pageWidgetIds.size == 1) 1f else 0.5f
                        WidgetHost(
                            widgetId = widgetId,
                            controller = widgetController,
                            modifier = Modifier
                                .weight(weight)
                                .height(180.dp),
                            onRemove = { onRemoveWidget(widgetId) }
                        )
                    }
                }
            }
        }

        if (apps.isNotEmpty() && placements.none { it.page == 0 && it.zone == Zone.HOT }) {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("Choose your anchors", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Keep your essentials in the HOT zone. Other apps stay in the drawer and follow their friction settings.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(18.dp))
                androidx.compose.material3.Button(onClick = onChooseHomeApps) {
                    Text("Choose anchors")
                }
            }
        } else {
            AppGrid(
                apps = apps,
                placements = placements,
                currentPage = 0,
                zone = Zone.HOT,
                grayscaleEnabled = grayscaleEnabled,
                onAppClick = onAppClick,
                onAppLongClick = onAppLongClick,
                onCreateFolder = onCreateFolder,
                onReorderApps = onReorderApps,
                onMoveApp = onMoveApp,
                onMoveAppAdjacentPage = onMoveAppAdjacentPage,
                onAddAppToFolder = onAddAppToFolder,
                folders = folders,
                onFolderClick = onFolderClick,
                packagesWithUnread = packagesWithUnread,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun WidgetPickerSheet(
    onDismiss: () -> Unit,
    onWidgetSelected: (AppWidgetProviderInfo) -> Unit,
    providerPackage: String? = null
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val appWidgetManager = AppWidgetManager.getInstance(context)
    val providers = remember(providerPackage) {
        appWidgetManager.getInstalledProviders()
            .filter { providerPackage == null || it.provider.packageName == providerPackage }
            .sortedBy { it.loadLabel(context.packageManager).toString().lowercase() }
    }

    androidx.compose.material3.Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(400.dp)
            .padding(16.dp),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (providerPackage == null) "Select widget" else "Widgets from this app",
                    style = MaterialTheme.typography.titleLarge
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close")
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (providers.isEmpty()) item {
                    Text(
                        text = "This app does not provide a launcher widget.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                        textAlign = TextAlign.Center
                    )
                }
                items(providers.size) { index ->
                    val provider = providers[index]
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onWidgetSelected(provider) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            val iconBitmap = remember(provider.provider) {
                                runCatching {
                                    val drawable = context.packageManager.getApplicationIcon(provider.provider.packageName)
                                    val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: 96
                                    val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: 96
                                    val bitmap = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888)
                                    drawable.setBounds(0, 0, width, height)
                                    drawable.draw(android.graphics.Canvas(bitmap))
                                    bitmap.asImageBitmap()
                                }.getOrNull()
                            }
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (iconBitmap != null) {
                                    Image(
                                        bitmap = iconBitmap,
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(40.dp)
                                    )
                                } else {
                                    Icon(Icons.Filled.Widgets, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = provider.loadLabel(context.packageManager),
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${provider.minWidth} × ${provider.minHeight} dp",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PageContent(
    page: Int,
    apps: List<AppInfo>,
    placements: List<Placement>,
    zone: Zone,
    grayscaleEnabled: Boolean,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onCreateFolder: (AppInfo, AppInfo) -> Unit,
    onReorderApps: (AppInfo, AppInfo) -> Unit = { _, _ -> },
    onMoveApp: (AppInfo, Int, Int, Int) -> Unit = { _, _, _, _ -> },
    onMoveAppAdjacentPage: (AppInfo, Int) -> Unit = { _, _ -> },
    onAddAppToFolder: (AppInfo, HomeFolder) -> Unit = { _, _ -> },
    folders: List<HomeFolder>,
    onFolderClick: (HomeFolder) -> Unit,
    widgetIds: Set<Int>,
    widgetPages: Map<Int, Int>,
    widgetProviders: Map<Int, AppWidgetProviderInfo>,
    widgetController: WidgetHostController,
    onRemoveWidget: (Int) -> Unit,
    packagesWithUnread: Set<String>,
    iconSizeDp: Int = 56,
    iconPack: String = "",
    iconPackPackage: String = ""
) {
    Column(modifier = Modifier.fillMaxSize()) {
        val pageWidgetIds = widgetIds.filter { widgetPages[it] == page }
        if (pageWidgetIds.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pageWidgetIds.forEach { widgetId ->
                    widgetProviders[widgetId]?.let {
                        WidgetHost(
                            widgetId = widgetId,
                            controller = widgetController,
                            modifier = Modifier.weight(1f).height(180.dp),
                            onRemove = { onRemoveWidget(widgetId) }
                        )
                    }
                }
            }
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AppGrid(
                apps = apps,
                placements = placements,
                currentPage = page,
                zone = zone,
                grayscaleEnabled = grayscaleEnabled,
                onAppClick = onAppClick,
                onAppLongClick = onAppLongClick,
                onCreateFolder = onCreateFolder,
                onReorderApps = onReorderApps,
                onMoveApp = onMoveApp,
                onMoveAppAdjacentPage = onMoveAppAdjacentPage,
                onAddAppToFolder = onAddAppToFolder,
                folders = folders,
                onFolderClick = onFolderClick,
                packagesWithUnread = packagesWithUnread,
                iconSizeDp = iconSizeDp,
                iconPack = iconPack,
                iconPackPackage = iconPackPackage
            )
        }
    }
}

fun launchApp(context: android.content.Context, app: AppInfo) {
    val component = app.componentName?.let { runCatching { ComponentName.unflattenFromString(it) }.getOrNull() }
    val launcherApps = context.getSystemService(android.content.pm.LauncherApps::class.java)
    if (component != null && launcherApps != null) {
        val userManager = context.getSystemService(android.os.UserManager::class.java)
        val currentUser = android.os.Process.myUserHandle()
        val targetUser = if (app.isWorkProfile) {
            userManager?.userProfiles?.firstOrNull { it != currentUser }
        } else currentUser
        if (targetUser != null) {
            val started = runCatching {
                launcherApps.startMainActivity(component, targetUser, null, null)
            }.isSuccess
            if (started) {
                clearNotificationMetadata(context, app.packageName)
                return
            }
        }
    }
    val launch = context.packageManager.getLaunchIntentForPackage(app.packageName)
        ?: component?.let {
            android.content.Intent(android.content.Intent.ACTION_MAIN).apply {
                addCategory(android.content.Intent.CATEGORY_LAUNCHER)
                setComponent(it)
            }
        }
    val started = launch?.let {
        it.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(it) }.isSuccess
    } ?: false
    if (started) clearNotificationMetadata(context, app.packageName)
}

private fun clearNotificationMetadata(context: android.content.Context, packageName: String) {
    val app = context.applicationContext as? com.scramble.launcher.ScrambleApplication ?: return
    app.getIoScope().launch {
        app.getDatabase().notificationMetadataDao().clearMetadata(packageName)
    }
}

@Composable
fun CustomEdgeSwipeDetector(
    drawerGesture: SessionManager.DrawerGesture,
    showDrawer: () -> Unit,
    handedness: GeometryEngine.Handedness
) {
    val swipeThreshold = 56.dp
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(32.dp)
                .align(Alignment.BottomCenter)
                .pointerInput(showDrawer) {
                    var totalDy = 0f
                    detectVerticalDragGestures(
                        onDragStart = { totalDy = 0f },
                        onVerticalDrag = { change, dragAmount ->
                            totalDy += dragAmount
                            change.consume()
                        },
                        onDragEnd = { if (totalDy < -swipeThreshold.toPx()) showDrawer() },
                        onDragCancel = { totalDy = 0f }
                    )
                }
        )
        if (drawerGesture == SessionManager.DrawerGesture.CUSTOM_EDGE) {
        val isLeftHanded = handedness == GeometryEngine.Handedness.LEFT
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = if (isLeftHanded) Alignment.CenterStart else Alignment.CenterEnd
        ) {
            Box(
                modifier = Modifier
                    .width(24.dp)
                    .fillMaxHeight()
                    .pointerInput(Unit) {
                        var totalDx = 0f
                        detectDragGestures(
                            onDragStart = { totalDx = 0f },
                            onDrag = { change, dragAmount ->
                                totalDx += dragAmount.x
                                change.consume()
                            },
                            onDragEnd = {
                                val swipedIn = if (isLeftHanded) totalDx > swipeThreshold.toPx()
                                else totalDx < -swipeThreshold.toPx()
                                if (swipedIn) showDrawer()
                            }
                        )
                    }
            )
        }
        }
    }
}
