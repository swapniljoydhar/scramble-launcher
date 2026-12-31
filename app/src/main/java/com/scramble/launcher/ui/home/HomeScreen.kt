package com.scramble.launcher.ui.home

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import com.scramble.launcher.ui.theme.ScrambleMotion
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.scramble.launcher.domain.geometry.GeometryEngine
import com.scramble.launcher.domain.geometry.rememberScreenMetrics
import com.scramble.launcher.domain.model.AppDial
import com.scramble.launcher.domain.model.AppInfo
import com.scramble.launcher.domain.model.HomeFolder
import com.scramble.launcher.ui.components.GlyphExternal
import com.scramble.launcher.ui.components.GlyphGear
import com.scramble.launcher.ui.components.GlyphWallpaper
import com.scramble.launcher.ui.components.GlyphWidgets
import com.scramble.launcher.ui.components.prefetchAppIcons
import com.scramble.launcher.ui.drawer.AppDrawer
import com.scramble.launcher.ui.folder.FolderScreen
import com.scramble.launcher.ui.gate.GateBottomSheet
import com.scramble.launcher.ui.gate.GateViewModel
import com.scramble.launcher.ui.gate.LoopBreakerScreen
import com.scramble.launcher.ui.settings.SettingsScreen
import com.scramble.launcher.ui.theme.LocalScrambleGlass
import com.scramble.launcher.ui.theme.ScrambleShapes
import com.scramble.launcher.ui.widget.WidgetHostController
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The home screen as a thin orchestrator: it collects [HomeViewModel] state, owns the
 * overlay visibility (drawer, folder, settings, gate, menus, widget picker) and the
 * AppWidgetManager integration, and renders pages, header bar, dots and dock.
 *
 * Every grid edit, folder operation and placement decision lives in the ViewModel via
 * [com.scramble.launcher.domain.placement.PlacementOps]; this file no longer computes layout.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel = viewModel(),
    gateViewModel: GateViewModel = viewModel()
) {
    val context = LocalContext.current
    val animatorScale = ScrambleMotion.animatorScale()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val saveError by viewModel.saveError.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    // Overlay visibility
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
    var pendingLaunchApp by remember { mutableStateOf<AppInfo?>(null) }

    // 2. ANTICIPATION: the gated tile winds inward (0.92x, ~80ms) before the gate
    // opens. Anchored/Move apps skip this entirely — instant launch.
    var anticipatingPackage by remember { mutableStateOf<String?>(null) }

    // 8. HIT SPARKS: a radial ripple at the exact tap coordinates.
    var sparkAt by remember { mutableStateOf<androidx.compose.ui.geometry.Offset?>(null) }
    var sparkId by remember { mutableStateOf(0) }
    val sparkProgress = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(sparkId) {
        if (sparkId > 0) {
            sparkProgress.snapTo(0f)
            sparkProgress.animateTo(
                1f,
                tween(ScrambleMotion.duration(320, animatorScale), easing = ScrambleMotion.Easing)
            )
        }
    }

    // 7. CAMERA KICK: the grid nudges along the move vector when an icon crosses pages.
    val cameraKickX = remember { androidx.compose.animation.core.Animatable(0f) }
    val cameraKickPx = with(LocalDensity.current) { ScrambleMotion.CAMERA_KICK_DP.toPx() }

    // Widget host integration (view-layer AppWidgetManager state)
    val widgetController = remember { WidgetHostController(context) }
    var widgetIds by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var widgetProviders by remember { mutableStateOf<Map<Int, AppWidgetProviderInfo>>(emptyMap()) }
    var widgetPages by remember { mutableStateOf<Map<Int, Int>>(emptyMap()) }
    var pendingWidgetPage by remember { mutableStateOf(0) }
    var pendingWidgetId by remember { mutableStateOf(-1) }

    // Screen metrics feed the placement pipeline in the view model.
    val screenMetrics = rememberScreenMetrics(state.handedness)
    LaunchedEffect(screenMetrics) { viewModel.onScreenMetrics(screenMetrics) }

    // Drawer scroll position survives close/reopen (hoisted so it outlives the overlay).
    val drawerScrollState = rememberLazyListState()

    // Bar icon contrast: theme-aware over opaque surfaces; over the wallpaper it keeps the
    // launcher convention of light icons.
    val darkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    SideEffect {
        val activity = context as? Activity ?: return@SideEffect
        val window = activity.window
        WindowCompat.getInsetsController(window, window.decorView).apply {
            val opaqueSurfaceVisible = showSettings || showFolder || showDrawer || showWidgetPicker
            val lightBars = if (opaqueSurfaceVisible) !darkTheme else false
            isAppearanceLightStatusBars = lightBars
            isAppearanceLightNavigationBars = lightBars
        }
    }

    // Widget startup: start listening, load allocated widgets, drop dead ids.
    LaunchedEffect(Unit) {
        widgetController.startListening()
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val providersMap = mutableMapOf<Int, AppWidgetProviderInfo>()
        widgetController.getAllocatedIds().forEach { id ->
            val provider = appWidgetManager.getAppWidgetInfo(id)
            if (provider != null) providersMap[id] = provider else widgetController.deleteWidgetId(id)
        }
        widgetIds = providersMap.keys
        widgetPages = providersMap.keys.associateWith(widgetController::getWidgetPage)
        widgetProviders = providersMap
    }
    DisposableEffect(Unit) {
        onDispose { widgetController.stopListening() }
    }

    val removeWidget: (Int) -> Unit = { widgetId ->
        widgetController.deleteWidgetId(widgetId)
        widgetIds = widgetIds - widgetId
        widgetPages = widgetPages - widgetId
        widgetProviders = widgetProviders - widgetId
    }

    fun commitWidget(widgetId: Int, provider: AppWidgetProviderInfo) {
        widgetController.setWidgetPage(widgetId, pendingWidgetPage)
        widgetIds = widgetIds + widgetId
        widgetPages = widgetPages + (widgetId to pendingWidgetPage)
        widgetProviders = widgetProviders + (widgetId to provider)
        pendingWidgetId = -1
    }

    val configureWidgetLauncher = rememberLauncherForActivityResult(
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
    val bindWidgetLauncher = rememberLauncherForActivityResult(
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

    // Gated launches: ASK/MAZE apps that aren't anchors go through the gate.
    // 2. ANTICIPATION: the tile scales inward for ~80ms first, so the pause reads as
    // a deliberate beat rather than a dropped tap.
    val launchOrGate: (AppInfo) -> Unit = { app ->
        val anchorPackages = state.anchors.mapTo(mutableSetOf()) { it.packageName }
        if (app.packageName !in anchorPackages &&
            (app.frictionDial == AppDial.ASK || app.frictionDial == AppDial.MAZE)
        ) {
            pendingLaunchApp = app
            anticipatingPackage = app.packageName
            scope.launch {
                delay(ScrambleMotion.duration(ScrambleMotion.ANTICIPATION_MS, animatorScale).toLong())
                anticipatingPackage = null
                gateViewModel.openGate(app.packageName)
            }
        } else {
            launchApp(context, app)
        }
    }

    // Gate state machine (timings unchanged from the behavior contract).
    val gateState by gateViewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(gateState.status) {
        when (gateState.status) {
            GateViewModel.GateStatus.Active -> showGate = true
            GateViewModel.GateStatus.LoopDetected -> showLoopBreaker = true
            GateViewModel.GateStatus.MazeUnlock -> {
                // Maze unlock: decelerate over 150ms before launching (Finisher Slow Motion)
                showGate = true
                delay(ScrambleMotion.duration(ScrambleMotion.FINISHER_MS, animatorScale).toLong())
                showGate = false
                gateViewModel.reset()
                pendingLaunchApp?.let { launchApp(context, it) }
                pendingLaunchApp = null
            }
            GateViewModel.GateStatus.Aborted, GateViewModel.GateStatus.Bypassed -> {
                pendingLaunchApp = null
                delay(1_200)
                showGate = false
                gateViewModel.reset()
            }
            GateViewModel.GateStatus.Cooldown -> {
                pendingLaunchApp = null
                showGate = true
                delay(2_500)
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

    // A rolled-back layout save says so, then clears itself.
    LaunchedEffect(saveError) {
        if (saveError != null) {
            delay(3_000)
            viewModel.consumeSaveError()
        }
    }

    // Pager
    val widgetPageCount = (widgetPages.values.maxOrNull()?.plus(1) ?: 1).coerceAtLeast(1)
    val pageCount = maxOf(state.pageCount, widgetPageCount)
    val pagerState = rememberPagerState(pageCount = { pageCount })
    val moveWidget: (Int, Int) -> Unit = { widgetId, targetPage ->
        val destination = targetPage.coerceAtLeast(0)
        val direction = (destination - (widgetPages[widgetId] ?: 0)).compareTo(0)
        scope.launch {
            delay(ScrambleMotion.duration(ScrambleMotion.HITSTOP_MS, animatorScale).toLong())
            widgetController.setWidgetPage(widgetId, destination)
            widgetPages = widgetPages + (widgetId to destination)
            if (direction != 0) {
                cameraKickX.snapTo(direction * cameraKickPx)
                cameraKickX.animateTo(0f, ScrambleMotion.releaseSpring(animatorScale))
            }
            androidx.compose.runtime.withFrameNanos { }
            pagerState.animateScrollToPage(destination)
        }
    }
    // One page per flick, the way every stock launcher trains the muscle: a hard swipe
    // no longer glides three pages by, which read as slippery and slow. Dots jump pages.
    val pagerFlingBehavior = PagerDefaults.flingBehavior(
        state = pagerState,
        pagerSnapDistance = PagerSnapDistance.atMost(1),
        snapAnimationSpec = spring(dampingRatio = 0.76f, stiffness = 620f)
    )

    // Warm the icon cache for the whole grid immediately after the first frame so swiping
    // never waits on a bitmap load. Icons are loaded off the UI thread via Dispatchers.IO.
    var iconsWarmed by remember { mutableStateOf(false) }
    LaunchedEffect(state.homeApps, state.dockApps, state.iconPackPackage) {
        if (!iconsWarmed && state.homeApps.isNotEmpty()) {
            prefetchAppIcons(context, state.homeApps + state.dockApps, state.iconPackPackage)
            iconsWarmed = true
        }
    }

    BackHandler(showDrawer) { showDrawer = false }
    BackHandler(showSettings) { showSettings = false }
    BackHandler(showWidgetPicker) { showWidgetPicker = false }
    BackHandler(showFolder) {
        showFolder = false
        selectedFolderApps = null
    }
    BackHandler(
        enabled = !showDrawer && !showSettings && !showWidgetPicker && !showFolder &&
            !showGate && !showLoopBreaker
    ) {
        // Home is the root destination; Back has nowhere further to navigate.
    }

    // Swipe up from anywhere on open home space: the drawer. This lives on the root box's
    // INITIAL pass - a Main-pass detector never fires when the gesture starts on a tile,
    // because the tile's long-press detector cancels the movement first (a freshly filled
    // grid has few empty cells, and that made the gesture feel broken). A FAST upward drag
    // (under 400ms) claims the pointer; a still press keeps long-press working, a slow
    // hold never claims, and horizontal pager swipes are untouched.
    //
    // The layer only exists while no overlay is open: an always-on layer would claim the
    // settings page's own upward scrolls (they are also fast upward drags) and freeze it.
    val swipeUpThresholdPx = with(LocalDensity.current) { 56.dp.toPx() }
    val kickAtBoundary: (Int) -> Unit = { direction ->
        scope.launch {
            cameraKickX.snapTo(direction * cameraKickPx)
            cameraKickX.animateTo(0f, ScrambleMotion.releaseSpring(animatorScale))
        }
    }
    val overlaysOpen = showSettings || showDrawer || showGate || showFolder ||
        showWidgetPicker || showLoopBreaker || longPressApp != null
    // 8. HIT SPARKS: record tap coordinates without consuming anything — the tap
    // still travels on to the tile underneath. Initial pass, same as the drawer claim.
    val sparkCaptureModifier = if (overlaysOpen) {
        Modifier
    } else {
        Modifier.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                sparkAt = down.position
                sparkId++
            }
        }
    }
    val homeGestureModifier = if (overlaysOpen) {
        Modifier
    } else {
        Modifier.pointerInput(pagerState.currentPage, pageCount) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val downAt = android.os.SystemClock.uptimeMillis()
                var totalDy = 0f
                var totalDx = 0f
                var claimed = false
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull() ?: break
                    if (!change.pressed) {
                        // UP: the gesture is over. End this pass so the NEXT gesture
                        // starts fresh - a tap's up must not poison downAt, or every
                        // later swipe-up is judged "too slow" and never claims.
                        if (claimed) {
                            showDrawer = true
                        } else if (pagerState.currentPage == 0 && totalDx > swipeUpThresholdPx) {
                            kickAtBoundary(1)
                        } else if (pagerState.currentPage == pageCount - 1 && totalDx < -swipeUpThresholdPx) {
                            kickAtBoundary(-1)
                        }
                        break
                    }
                    totalDy += change.positionChange().y
                    totalDx += change.positionChange().x
                    if (!claimed) {
                        val fast = android.os.SystemClock.uptimeMillis() - downAt < 400L
                        if (totalDy < -swipeUpThresholdPx && fast) claimed = true
                        else if (totalDy > swipeUpThresholdPx) break // downward: not ours
                    }
                    if (claimed) event.changes.forEach { it.consume() }
                }
            }
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(homeGestureModifier)
            .then(sparkCaptureModifier)
    ) {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            AnimatedVisibility(
                visible = pagerState.currentPage == 0,
                enter = fadeIn(tween(ScrambleMotion.scaled(ScrambleMotion.MEDIUM_MS))) +
                    expandVertically(tween(ScrambleMotion.scaled(ScrambleMotion.MEDIUM_MS))),
                exit = fadeOut(tween(ScrambleMotion.scaled(ScrambleMotion.FAST_MS))) +
                    shrinkVertically(tween(ScrambleMotion.scaled(ScrambleMotion.FAST_MS)))
            ) {
                HomeHeaderBar(
                    showClock = true,
                    use24h = state.timeUse24h,
                    actions = {
                        val glyphTint = MaterialTheme.colorScheme.onSurfaceVariant
                        QuickActionIcon(description = "Change wallpaper", onClick = {
                            runCatching { context.startActivity(Intent(Intent.ACTION_SET_WALLPAPER)) }
                        }) {
                            GlyphWallpaper(glyphTint, Modifier.size(20.dp))
                        }
                        QuickActionIcon(description = "Add widget", onClick = { showWidgetPicker = true }) {
                            GlyphWidgets(glyphTint, Modifier.size(20.dp))
                        }
                        QuickActionIcon(description = "Open Android system settings", onClick = {
                            runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
                        }) {
                            GlyphExternal(glyphTint, Modifier.size(20.dp))
                        }
                        QuickActionIcon(description = "Scramble settings", onClick = { showSettings = true }) {
                            GlyphGear(glyphTint, Modifier.size(20.dp))
                        }
                    }
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
                    // 7. CAMERA KICK: read inside the draw scope — the nudge repaints
                    // without recomposing the grid.
                    .graphicsLayer { translationX = cameraKickX.value }
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    flingBehavior = pagerFlingBehavior
                ) { currentPage ->
                    HomePage(
                        page = currentPage,
                        state = state,
                        onAppClick = launchOrGate,
                        onAppLongClick = { longPressApp = it },
                        onSettingsLongPress = { showSettings = true },
                        onCreateFolder = { first, second ->
                            val folder = viewModel.createFolder(first, second, pagerState.currentPage)
                            selectedFolder = folder
                            selectedFolderApps =
                                state.apps.filter { it.packageName in folder.packageNames }
                            showFolder = true
                        },
                        onReorderApps = viewModel::swapApps,
                        onMoveApp = viewModel::moveAppToCell,
                        onMoveAppAdjacentPage = { app, direction ->
                            viewModel.moveAppAcrossPages(app, direction)?.let { page ->
                                // 7. CAMERA KICK: nudge the grid along the move vector,
                                // then let the spring settle it back.
                                scope.launch {
                                    cameraKickX.snapTo(direction * cameraKickPx)
                                    cameraKickX.animateTo(0f, ScrambleMotion.releaseSpring(animatorScale))
                                }
                                scope.launch { pagerState.animateScrollToPage(page) }
                            }
                        },
                        onAddAppToFolder = viewModel::addAppToFolder,
                        onFolderClick = { folder ->
                            selectedFolder = folder
                            selectedFolderApps =
                                state.apps.filter { it.packageName in folder.packageNames }
                            showFolder = true
                        },
                        onChooseAnchors = { showSettings = true },
                        anticipatingPackage = anticipatingPackage,
                        widgetIds = widgetIds,
                        widgetPages = widgetPages,
                        widgetProviders = widgetProviders,
                        widgetController = widgetController,
                        onRemoveWidget = removeWidget,
                        onMoveWidget = moveWidget
                    )
                }
            }

            PageDots(
                pageCount = pageCount,
                currentPage = pagerState.currentPage,
                onPageClick = { page -> scope.launch { pagerState.animateScrollToPage(page) } }
            )

            Dock(
                apps = state.dockApps,
                onAppClick = launchOrGate,
                onAppLongClick = { longPressApp = it },
                packagesWithUnread = state.packagesWithUnread,
                iconSizeDp = state.iconSizeDp,
                iconPack = state.iconPack,
                iconPackPackage = state.iconPackPackage
            )
        }

        // Gate bottom sheet (the full-screen scrim blocks taps behind it).
        if (showGate) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.5f))
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    ) { },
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

        if (showLoopBreaker) {
            LoopBreakerScreen(viewModel = gateViewModel, onDismiss = { showLoopBreaker = false })
        }

        if (showDrawer) {
            AppDrawer(
                onAppClick = {
                    showDrawer = false
                    launchOrGate(it)
                },
                onAppLongClick = { longPressApp = it },
                onDismiss = { showDrawer = false },
                scrollState = drawerScrollState
            )
        }

        if (showSettings) {
            SettingsScreen(onDismiss = { showSettings = false })
        }

        if (showFolder && selectedFolderApps != null) {
            FolderScreen(
                apps = selectedFolderApps!!,
                onDismiss = {
                    showFolder = false
                    selectedFolderApps = null
                    selectedFolder = null
                },
                onAppClick = launchOrGate,
                onAppLongClick = { longPressApp = it },
                sessionSeed = state.sessionSeed,
                globalGrayscaleEnabled = state.grayscaleEnabled,
                folderGrayscaleEnabled = selectedFolder?.grayscaleEnabled,
                onGrayscaleEnabledChange = { enabled ->
                    selectedFolder?.let { current ->
                        viewModel.setFolderGrayscale(current, enabled)
                        selectedFolder = current.copy(grayscaleEnabled = enabled)
                    }
                },
                folderName = selectedFolder?.name ?: "Folder",
                folderPage = selectedFolder?.page ?: 0,
                pageCount = pageCount + 1,
                onMoveToPage = { targetPage ->
                    scope.launch {
                        delay(ScrambleMotion.duration(ScrambleMotion.HITSTOP_MS, animatorScale).toLong())
                        selectedFolder?.let { current ->
                            viewModel.moveFolderToPage(current.id, targetPage)?.let { moved ->
                                selectedFolder = moved
                                androidx.compose.runtime.withFrameNanos { }
                                pagerState.animateScrollToPage(moved.page)
                            }
                        }
                    }
                },
                onRename = { name ->
                    selectedFolder?.let { current ->
                        viewModel.renameFolder(current, name)
                        selectedFolder = current.copy(name = name.trim().ifBlank { "Folder" })
                    }
                },
                onDelete = {
                    selectedFolder?.let { folder ->
                        viewModel.deleteFolder(folder)
                        showFolder = false
                        selectedFolderApps = null
                        selectedFolder = null
                    }
                },
                iconPack = state.iconPack,
                iconPackPackage = state.iconPackPackage
            )
        }

        longPressApp?.let { app ->
            val inOpenFolder = selectedFolder?.takeIf { app.packageName in it.packageNames }
            val actionLabel = when {
                inOpenFolder != null -> "Remove from folder"
                app.packageName in state.hiddenHomePackages -> "Add to home"
                else -> "Hide from home"
            }
            LongPressMenu(
                app = app,
                actionLabel = actionLabel,
                onDismiss = { longPressApp = null },
                onAddWidget = {
                    pendingWidgetPackage = app.packageName
                    longPressApp = null
                    showWidgetPicker = true
                },
                onAppInfo = {
                    longPressApp = null
                    runCatching {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:${app.packageName}")
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                },
                onRemoveOrHide = {
                    val result = viewModel.removeFromFolderOrToggleHome(app, selectedFolder)
                    longPressApp = null
                    when (result) {
                        is HomeEditResult.FolderClosed -> {
                            showFolder = false
                            selectedFolderApps = null
                            selectedFolder = null
                        }
                        is HomeEditResult.FolderUpdated -> {
                            selectedFolder = result.folder
                            selectedFolderApps =
                                state.apps.filter { it.packageName in result.folder.packageNames }
                        }
                        HomeEditResult.HiddenToggled -> Unit
                    }
                },
                onUninstall = {
                    longPressApp = null
                    runCatching {
                        context.startActivity(
                            Intent(
                                Intent.ACTION_DELETE,
                                Uri.parse("package:${app.packageName}")
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }
            )
        }

        if (showWidgetPicker) {
            WidgetPickerSheet(
                onDismiss = {
                    showWidgetPicker = false
                    pendingWidgetPackage = null
                },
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
                        // Ask the system for bind permission.
                        bindWidgetLauncher.launch(
                            widgetController.requestBindPermission(widgetId, provider.provider)
                        )
                    }
                },
                providerPackage = pendingWidgetPackage
            )
        }

        // Rolled-back layout save feedback — a quiet surface pill, not a dialog.
        saveError?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 100.dp)
                    .background(MaterialTheme.colorScheme.surface, ScrambleShapes.small)
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                        ScrambleShapes.small
                    )
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )
        }

        // 8. HIT SPARKS: radial ripple expanding from the exact tap coordinates.
        sparkAt?.let { pos ->
            val rippleSize = 90.dp
            val ripplePx = with(LocalDensity.current) { rippleSize.toPx() }
            val p = sparkProgress.value
            Box(
                modifier = Modifier
                    .size(rippleSize)
                    .graphicsLayer {
                        translationX = pos.x - ripplePx / 2f
                        translationY = pos.y - ripplePx / 2f
                        alpha = (1f - p) * 0.28f
                        val s = 0.25f + p * 0.95f
                        scaleX = s
                        scaleY = s
                    }
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
            )
        }
    }
}
/** Page indicator: tiny glass capsules, theme-contrast dots, full-size tap targets. */
@Composable
private fun PageDots(pageCount: Int, currentPage: Int, onPageClick: (Int) -> Unit) {
    val glass = LocalScrambleGlass.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        (0 until pageCount).forEach { page ->
            val active = page == currentPage
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .semantics { contentDescription = "Page ${page + 1} of $pageCount" }
                    .clickable { onPageClick(page) },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(13.dp)
                        .background(glass.fill.copy(alpha = glass.fill.alpha * 0.8f), CircleShape)
                        .border(1.dp, glass.hairline, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (active) 6.dp else 4.dp)
                            .background(
                                if (active) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                CircleShape
                            )
                    )
                }
            }
        }
    }
}
