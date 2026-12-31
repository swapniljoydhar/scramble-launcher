package com.scramble.launcher.ui.home

import android.os.SystemClock
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scramble.launcher.domain.model.AppDial
import com.scramble.launcher.domain.model.AppInfo
import com.scramble.launcher.domain.model.HomeFolder
import com.scramble.launcher.domain.model.Placement
import com.scramble.launcher.domain.model.Zone
import com.scramble.launcher.ui.components.ScrambleTile
import com.scramble.launcher.ui.components.rememberAppIcon
import com.scramble.launcher.ui.theme.LocalScrambleGlass
import com.scramble.launcher.ui.theme.ScrambleMotion
import com.scramble.launcher.ui.theme.ScrambleShapes
import com.scramble.launcher.ui.theme.TileSquircle
import com.scramble.launcher.ui.theme.appIconShape
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

// Grid-edit constants — named once, used everywhere.
private const val FOLDER_HOLD_MS = 550L
private const val DRAG_SLOP_PX = 24f
private const val PAGE_PEEK_PX = 24f
private const val DRAG_LIFT_SCALE = 1.08f
private const val DROP_TARGET_SCALE = 1.02f
private const val GRID_COLUMNS = 4

private fun cellKey(row: Int, col: Int) = "${row}_${col}"

/** All mutable drag state in one place, with a single reset path. */
private class GridDragState {
    var draggedApp by mutableStateOf<AppInfo?>(null)
    var dragOffset by mutableStateOf(Offset.Zero)
    var target by mutableStateOf<HomeGridEntry?>(null)
    var targetEnteredAt by mutableStateOf(0L)
    var adjacentPageDirection by mutableStateOf(0)
    var gridWidth by mutableStateOf(0f)
    // Bounds are read only while handling drag events. Keeping these in Compose state
    // made every HorizontalPager position update publish a snapshot change for each tile.
    val itemBounds = mutableMapOf<String, Rect>()

    /**
     * 9. KNOCKBACK: per-package displacement (px) applied to neighbor tiles while a
     * Move icon is dragged across the grid. Anchored tiles are never displaced —
     * they stay rooted until dropped directly on top to form a folder.
     */
    val knockbacks = mutableStateMapOf<String, Offset>()

    val isDragging: Boolean get() = draggedApp != null

    fun reset() {
        draggedApp = null
        dragOffset = Offset.Zero
        target = null
        targetEnteredAt = 0L
        adjacentPageDirection = 0
        knockbacks.clear()
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun AppGrid(
    apps: List<AppInfo>,
    placements: List<Placement>,
    currentPage: Int,
    zone: Zone,
    grayscaleEnabled: Boolean,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onEmptyLongClick: () -> Unit = {},
    onCreateFolder: (AppInfo, AppInfo) -> Unit,
    onReorderApps: (AppInfo, AppInfo) -> Unit = { _, _ -> },
    onMoveApp: (AppInfo, Int, Int, Int) -> Unit = { _, _, _, _ -> },
    onMoveAppAdjacentPage: (AppInfo, Int) -> Unit = { _, _ -> },
    onAddAppToFolder: (AppInfo, HomeFolder) -> Unit = { _, _ -> },
    folders: List<HomeFolder> = emptyList(),
    onFolderClick: (HomeFolder) -> Unit = {},
    packagesWithUnread: Set<String> = emptySet(),
    iconSizeDp: Int = 48,
    iconPack: String = "",
    iconPackPackage: String = "",
    /**
     * 2. ANTICIPATION: the package whose tile scales inward (0.92x, ~80ms) while the
     * friction gate is about to open. Anchored/Move apps never enter this state —
     * their launches are instant.
     */
    anticipatingPackage: String? = null,
    modifier: Modifier = Modifier
) {
    val placementMap = placements.associateBy { it.packageName }
    val pageApps = apps.filter { placementMap[it.packageName]?.page == currentPage }
        .sortedWith(
            compareBy(
                { placementMap[it.packageName]?.row ?: Int.MAX_VALUE },
                { placementMap[it.packageName]?.col ?: Int.MAX_VALUE }
            )
        )
    val gridEntries = orderHomeGridEntries(pageApps, placementMap, folders, currentPage)

    val dragState = remember { GridDragState() }

    // The folder-merge hint flips exactly once after the hold dwell — read live, never stale.
    var folderHintReady by remember { mutableStateOf(false) }
    LaunchedEffect(dragState.target, dragState.targetEnteredAt) {
        folderHintReady = false
        if (dragState.target != null) {
            delay(FOLDER_HOLD_MS)
            folderHintReady = true
        }
    }

    val density = androidx.compose.ui.platform.LocalDensity.current
    val animatorScale = ScrambleMotion.animatorScale()
    val knockPx = with(density) { ScrambleMotion.KNOCKBACK_DP.toPx() }
    val dragScope = rememberCoroutineScope()

    fun updateDropTarget() {
        val app = dragState.draggedApp ?: return
        val placement = placementMap[app.packageName] ?: return
        val origin = dragState.itemBounds[cellKey(placement.row, placement.col)] ?: return
        val center = origin.center + dragState.dragOffset
        // Screen-edge thresholds, NOT min/max of itemBounds: offscreen pager pages
        // register cell bounds shifted off-window, which poisoned leftEdge with a huge
        // negative value and made cross-page drags unreachable.
        dragState.adjacentPageDirection = when {
            dragState.gridWidth > 0f && center.x < PAGE_PEEK_PX -> -1
            center.x > dragState.gridWidth - PAGE_PEEK_PX -> 1
            else -> 0
        }

        // 9. KNOCKBACK: neighbors within ~1 cell of the drag center ease away from it,
        // up to KNOCKBACK_DP. Anchored (HOT-zone) tiles are exempt — they stay rooted.
        val cellSpan = if (dragState.gridWidth > 0f) dragState.gridWidth / GRID_COLUMNS else 0f
        if (cellSpan > 0f) {
            val range = cellSpan * 1.15f
            gridEntries.forEach { entry ->
                if (entry !is HomeGridEntry.App || entry.info.packageName == app.packageName) return@forEach
                val bounds = dragState.itemBounds[cellKey(entry.row, entry.col)] ?: return@forEach
                val delta = bounds.center - center
                val dist = delta.getDistance()
                val magnitude = if (dist in 0.001f..range && entry.placement.zone != Zone.HOT) {
                    knockPx * (1f - dist / range)
                } else 0f
                val offset = if (magnitude > 0f) (delta / dist) * magnitude else Offset.Zero
                dragState.knockbacks[entry.info.packageName] = offset
            }
        }

        val nextTarget = gridEntries.firstOrNull { entry ->
            (entry !is HomeGridEntry.App || entry.info.packageName != app.packageName) &&
                dragState.itemBounds[cellKey(entry.row, entry.col)]?.contains(center) == true
        }
        if (nextTarget != dragState.target) {
            dragState.target = nextTarget
            dragState.targetEnteredAt = SystemClock.uptimeMillis()
        }
    }

    fun finishDrag() {
        val dragged = dragState.draggedApp
        if (dragged == null) {
            dragState.reset()
            return
        }
        val moved = abs(dragState.dragOffset.x) + abs(dragState.dragOffset.y) > DRAG_SLOP_PX
        if (!moved) {
            dragState.reset()
            onAppLongClick(dragged)
            return
        }
        val action: () -> Unit = when (val target = dragState.target) {
            is HomeGridEntry.App -> if (dragged.packageName != target.info.packageName) {
                if (SystemClock.uptimeMillis() - dragState.targetEnteredAt >= FOLDER_HOLD_MS) {
                    { onCreateFolder(dragged, target.info) }
                } else {
                    { onReorderApps(dragged, target.info) }
                }
            } else {
                {}
            }
            is HomeGridEntry.Folder -> { { onAddAppToFolder(dragged, target.info) } }
            is HomeGridEntry.Empty -> { { onMoveApp(dragged, currentPage, target.row, target.col) } }
            null -> if (dragState.adjacentPageDirection != 0) {
                { onMoveAppAdjacentPage(dragged, dragState.adjacentPageDirection) }
            } else {
                {}
            }
        }
        // 1. HITSTOP: hold the dropped tile frozen for 2–3 frames (40ms) so the snap
        // lands with a mechanical click, then release the grid to re-layout.
        dragScope.launch {
            delay(ScrambleMotion.duration(ScrambleMotion.HITSTOP_MS, animatorScale).toLong())
            dragState.reset()
            action()
        }
    }

    val cellHeight = (iconSizeDp + 32).dp

    LazyVerticalGrid(
        columns = GridCells.Fixed(GRID_COLUMNS),
        // A page is exactly CELLS_PER_PAGE cells - the grid never scrolls, and an active
        // scrollable would swallow the vertical swipes that open the drawer from anywhere.
        userScrollEnabled = false,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { dragState.gridWidth = it.width.toFloat() }
    ) {
        items(gridEntries, key = { entry ->
            when (entry) {
                is HomeGridEntry.App -> "app_${entry.info.packageName}"
                is HomeGridEntry.Folder -> "folder_${entry.info.id}"
                is HomeGridEntry.Empty -> "empty_${entry.row}_${entry.col}"
            }
        }) { entry ->
            when (entry) {
                is HomeGridEntry.Empty -> Box(
                    modifier = Modifier
                        .animateItem(
                            fadeInSpec = null,
                            placementSpec = spring(dampingRatio = 0.78f, stiffness = 620f),
                            fadeOutSpec = null
                        )
                        .fillMaxWidth()
                        .height(cellHeight)
                        .combinedClickable(
                            onClick = {},
                            onLongClick = onEmptyLongClick
                        )
                        .semantics {
                            contentDescription = "Empty home space. Long press for Settings."
                        }
                        .onGloballyPositioned {
                            dragState.itemBounds[cellKey(entry.row, entry.col)] = it.boundsInRoot()
                        }
                        .background(
                            if (dragState.isDragging && dragState.target == entry) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            } else {
                                androidx.compose.ui.graphics.Color.Transparent
                            },
                            TileSquircle
                        )
                )

                is HomeGridEntry.Folder -> HomeFolderTile(
                    folder = entry.info,
                    apps = apps.filter { it.packageName in entry.info.packageNames },
                    iconPack = iconPack,
                    iconPackPackage = iconPackPackage,
                    cellHeight = cellHeight,
                    onClick = { onFolderClick(entry.info) },
                    modifier = Modifier
                        .animateItem(
                            fadeInSpec = null,
                            placementSpec = spring(dampingRatio = 0.78f, stiffness = 620f),
                            fadeOutSpec = null
                        )
                        .onGloballyPositioned {
                        dragState.itemBounds[cellKey(entry.row, entry.col)] = it.boundsInRoot()
                    }
                )

                is HomeGridEntry.App -> AppGridTile(
                    entry = entry,
                    dragState = dragState,
                    folderHintReady = folderHintReady,
                    grayscaleEnabled = grayscaleEnabled,
                    zone = zone,
                    packagesWithUnread = packagesWithUnread,
                    iconSizeDp = iconSizeDp,
                    iconPack = iconPack,
                    iconPackPackage = iconPackPackage,
                    animatorScale = animatorScale,
                    onAppClick = onAppClick,
                    onAppLongClick = onAppLongClick,
                    onCreateFolder = onCreateFolder,
                    onReorderApps = onReorderApps,
                    onMoveApp = onMoveApp,
                    onAddAppToFolder = onAddAppToFolder,
                    updateDropTarget = ::updateDropTarget,
                    finishDrag = ::finishDrag,
                    anticipatingPackage = anticipatingPackage,
                    modifier = Modifier.animateItem(
                        fadeInSpec = null,
                        placementSpec = spring(dampingRatio = 0.78f, stiffness = 620f),
                        fadeOutSpec = null
                    )
                )
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun AppGridTile(
    entry: HomeGridEntry.App,
    dragState: GridDragState,
    folderHintReady: Boolean,
    grayscaleEnabled: Boolean,
    zone: Zone,
    packagesWithUnread: Set<String>,
    iconSizeDp: Int,
    iconPack: String,
    iconPackPackage: String,
    animatorScale: Float,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onCreateFolder: (AppInfo, AppInfo) -> Unit,
    onReorderApps: (AppInfo, AppInfo) -> Unit,
    onMoveApp: (AppInfo, Int, Int, Int) -> Unit,
    onAddAppToFolder: (AppInfo, HomeFolder) -> Unit,
    updateDropTarget: () -> Unit,
    finishDrag: () -> Unit,
    anticipatingPackage: String?,
    modifier: Modifier = Modifier
) {
    val app = entry.info
    val isPinned = entry.placement.zone == Zone.HOT
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var impactFlash by remember(app.packageName) { mutableStateOf(false) }
    var impactFlashId by remember(app.packageName) { mutableStateOf(0) }
    val isDragged = dragState.draggedApp == app
    val isTarget = !isDragged && dragState.target == entry
    val isGated = app.frictionDial == AppDial.ASK || app.frictionDial == AppDial.MAZE
    // 2. ANTICIPATION: this tile is winding up (0.92x, ~80ms) before its gate opens.
    val isAnticipating = anticipatingPackage == app.packageName

    LaunchedEffect(impactFlashId) {
        if (impactFlashId > 0) {
            impactFlash = true
            delay(ScrambleMotion.duration(ScrambleMotion.FLASH_MS, animatorScale).toLong())
            impactFlash = false
        }
    }

    val scale by animateFloatAsState(
        targetValue = when {
            isDragged -> DRAG_LIFT_SCALE
            isTarget -> DROP_TARGET_SCALE
            isAnticipating -> ScrambleMotion.ANTICIPATION_SCALE
            isPressed -> ScrambleMotion.PRESS_SCALE
            else -> 1f
        },
        animationSpec = tween(
            ScrambleMotion.duration(
                if (isAnticipating) ScrambleMotion.ANTICIPATION_MS else ScrambleMotion.FAST_MS,
                animatorScale
            ),
            easing = ScrambleMotion.Easing
        ),
        label = "tileScale"
    )
    // 9. KNOCKBACK: this tile's displacement away from the dragged icon, if any.
    val knock = dragState.knockbacks[app.packageName] ?: Offset.Zero

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned {
                dragState.itemBounds[cellKey(entry.row, entry.col)] = it.boundsInRoot()
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                if (isDragged) {
                    translationX = dragState.dragOffset.x
                    translationY = dragState.dragOffset.y
                    alpha = 0.85f
                } else {
                    translationX = knock.x
                    translationY = knock.y
                }
            }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null, // the scale step is the feedback; no stock ripple on glass
                onClick = {
                    if (app.frictionDial == AppDial.MOVE) impactFlashId++
                    onAppClick(app)
                },
                onLongClick = { onAppLongClick(app) }
            )
            .pointerInput(app, isPinned) {
                // Pins stay rooted during a session. A Move app can still be dropped
                // directly on one to make a folder at the pin's existing cell.
                if (!isPinned) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = {
                            dragState.draggedApp = app
                            dragState.dragOffset = Offset.Zero
                            dragState.target = null
                            dragState.targetEnteredAt = SystemClock.uptimeMillis()
                        },
                        onDrag = { change, dragAmount ->
                            dragState.dragOffset += dragAmount
                            updateDropTarget()
                            change.consume()
                        },
                        onDragEnd = { finishDrag() },
                        onDragCancel = { dragState.reset() }
                    )
                }
            }
    ) {
        ScrambleTile(
            app = app,
            iconSize = iconSizeDp.dp,
            iconPack = iconPack,
            iconPackPackage = iconPackPackage,
            isAnchor = entry.placement.zone == Zone.HOT,
            grayscale = grayscaleEnabled && zone == Zone.COLD && isGated && entry.placement.zone == zone,
            // The lock marks apps whose gate is armed — anchors are exempt (their taps skip the gate).
            showLockBadge = isGated && entry.placement.zone != Zone.HOT,
            hasNotificationDot = packagesWithUnread.contains(app.packageName),
            isDropTarget = isTarget,
            impactFlash = impactFlash,
            dropHint = if (isTarget) {
                if (folderHintReady) "Release for folder" else "Swap · hold for folder"
            } else null
        )
    }
}

@Composable
private fun HomeFolderTile(
    folder: HomeFolder,
    apps: List<AppInfo>,
    iconPack: String,
    iconPackPackage: String,
    cellHeight: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalScrambleGlass.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(cellHeight)
            .clip(TileSquircle)
            .background(
                Brush.verticalGradient(
                    listOf(glass.fill, glass.fill.copy(alpha = glass.fill.alpha * 0.82f))
                ),
                TileSquircle
            )
            .border(1.dp, glass.hairline, TileSquircle)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                apps.take(2).forEach { MiniAppIcon(it, 26.dp, iconPack, iconPackPackage) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                apps.drop(2).take(2).forEach { MiniAppIcon(it, 26.dp, iconPack, iconPackPackage) }
            }
            Text(
                text = folder.name,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun MiniAppIcon(app: AppInfo, size: Dp, iconPack: String, iconPackPackage: String) {
    val icon = rememberAppIcon(app, iconPackPackage)
    val shape = appIconShape(iconPack)
    if (icon != null) {
        Image(
            bitmap = icon,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(size).clip(shape)
        )
    } else {
        Box(
            Modifier
                .size(size)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest, shape)
        )
    }
}
