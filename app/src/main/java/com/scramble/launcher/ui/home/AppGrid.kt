package com.scramble.launcher.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ColorMatrixColorFilter
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scramble.launcher.domain.model.AppInfo
import com.scramble.launcher.domain.model.HomeFolder
import com.scramble.launcher.domain.model.Placement
import com.scramble.launcher.domain.model.Zone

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
    onCreateFolder: (AppInfo, AppInfo) -> Unit,
    onReorderApps: (AppInfo, AppInfo) -> Unit = { _, _ -> },
    onMoveApp: (AppInfo, Int, Int, Int) -> Unit = { _, _, _, _ -> },
    onMoveAppAdjacentPage: (AppInfo, Int) -> Unit = { _, _ -> },
    onAddAppToFolder: (AppInfo, HomeFolder) -> Unit = { _, _ -> },
    folders: List<HomeFolder> = emptyList(),
    onFolderClick: (HomeFolder) -> Unit = {},
    packagesWithUnread: Set<String> = emptySet(),
    iconSizeDp: Int = 56,
    iconPack: String = "",
    iconPackPackage: String = "",
    modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier
) {
    val placementMap = placements.associateBy { it.packageName }
    val pageApps = apps.filter { app ->
        placementMap[app.packageName]?.page == currentPage
    }.sortedWith(compareBy({ placementMap[it.packageName]?.row ?: Int.MAX_VALUE }, { placementMap[it.packageName]?.col ?: Int.MAX_VALUE }))
    val gridEntries = orderHomeGridEntries(pageApps, placementMap, folders, currentPage)

    var draggedApp by remember { mutableStateOf<AppInfo?>(null) }
    var dragOffsetX by remember { mutableStateOf(0f) }
    var dragOffsetY by remember { mutableStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var targetEntry by remember { mutableStateOf<HomeGridEntry?>(null) }
    var targetEnteredAt by remember { mutableStateOf(0L) }
    var adjacentPageDirection by remember { mutableStateOf(0) }
    val itemBounds = remember { androidx.compose.runtime.mutableStateMapOf<String, androidx.compose.ui.geometry.Rect>() }

    fun updateDropTarget() {
        val app = draggedApp ?: return
        val placement = placementMap[app.packageName] ?: return
        val origin = itemBounds["${placement.row}_${placement.col}"] ?: return
        val center = origin.center + androidx.compose.ui.geometry.Offset(dragOffsetX, dragOffsetY)
        val leftEdge = itemBounds.values.minOfOrNull { it.left }
        val rightEdge = itemBounds.values.maxOfOrNull { it.right }
        adjacentPageDirection = when {
            leftEdge != null && center.x < leftEdge - 24f -> -1
            rightEdge != null && center.x > rightEdge + 24f -> 1
            else -> 0
        }
        val nextTarget = gridEntries.firstOrNull { entry ->
            (entry !is HomeGridEntry.App || entry.info.packageName != app.packageName) &&
                itemBounds["${entry.row}_${entry.col}"]?.contains(center) == true
        }
        if (nextTarget != targetEntry) {
            targetEntry = nextTarget
            targetEnteredAt = android.os.SystemClock.uptimeMillis()
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        items(gridEntries, key = {
            when (it) {
                is HomeGridEntry.App -> "app_${it.info.packageName}"
                is HomeGridEntry.Folder -> "folder_${it.info.id}"
                is HomeGridEntry.Empty -> "empty_${it.row}_${it.col}"
            }
        }) { entry ->
            when (entry) {
                is HomeGridEntry.Empty -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((iconSizeDp + 32).dp)
                        .onGloballyPositioned { itemBounds["${entry.row}_${entry.col}"] = it.boundsInRoot() }
                        .background(
                            if (isDragging && targetEntry == entry) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Color.Transparent,
                            RoundedCornerShape(16.dp)
                        )
                )
                is HomeGridEntry.Folder -> HomeFolderTile(
                    folder = entry.info,
                    apps = apps.filter { it.packageName in entry.info.packageNames },
                    iconPack = iconPack,
                    iconPackPackage = iconPackPackage,
                    onClick = { onFolderClick(entry.info) },
                    modifier = Modifier.onGloballyPositioned { itemBounds["${entry.row}_${entry.col}"] = it.boundsInRoot() }
                )
                is HomeGridEntry.App -> {
            val app = entry.info
            val placement = placementMap[app.packageName]
            val isInZone = placement?.zone == zone
            val grayscale = grayscaleEnabled &&
                zone == Zone.COLD &&
                app.frictionDial in setOf(
                    com.scramble.launcher.domain.model.AppDial.ASK,
                    com.scramble.launcher.domain.model.AppDial.MAZE
                ) &&
                isInZone

            val iconModifier = androidx.compose.ui.Modifier
                .fillMaxWidth()
                .onGloballyPositioned { coords ->
                    itemBounds["${entry.row}_${entry.col}"] = coords.boundsInRoot()
                }
            val dragModifier = iconModifier
                .combinedClickable(
                    onClick = { onAppClick(app) },
                    onLongClick = { onAppLongClick(app) }
                )
                .pointerInput(app) {
                    var moved = false
                    detectDragGesturesAfterLongPress(
                        onDragStart = {
                            draggedApp = app
                            isDragging = true
                            moved = false
                            dragOffsetX = 0f
                            dragOffsetY = 0f
                            targetEnteredAt = android.os.SystemClock.uptimeMillis()
                        },
                        onDrag = { change, dragAmount ->
                            if (kotlin.math.abs(dragAmount.x) + kotlin.math.abs(dragAmount.y) > 24f) moved = true
                            dragOffsetX += dragAmount.x
                            dragOffsetY += dragAmount.y
                            updateDropTarget()
                            change.consume()
                        },
                        onDragEnd = {
                            if (!moved) {
                                onAppLongClick(app)
                            } else {
                                when (val target = targetEntry) {
                                    is HomeGridEntry.App -> if (app.packageName != target.info.packageName) {
                                        if (android.os.SystemClock.uptimeMillis() - targetEnteredAt >= 550L) {
                                            onCreateFolder(app, target.info)
                                        } else {
                                            onReorderApps(app, target.info)
                                        }
                                    }
                                    is HomeGridEntry.Folder -> onAddAppToFolder(app, target.info)
                                    is HomeGridEntry.Empty -> onMoveApp(app, currentPage, target.row, target.col)
                                    null -> if (adjacentPageDirection != 0) onMoveAppAdjacentPage(app, adjacentPageDirection)
                                }
                            }
                            isDragging = false
                            draggedApp = null
                            dragOffsetX = 0f
                            dragOffsetY = 0f
                            targetEntry = null
                            adjacentPageDirection = 0
                            targetEnteredAt = 0L
                        },
                        onDragCancel = {
                            isDragging = false
                            draggedApp = null
                            dragOffsetX = 0f
                            dragOffsetY = 0f
                            targetEntry = null
                            adjacentPageDirection = 0
                            targetEnteredAt = 0L
                        }
                    )
                }

            Box(modifier = dragModifier) {
                // Drop target indicator
                if (isDragging && draggedApp != app && targetEntry == entry) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(16.dp))
                            .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Drop to move or hold to create folder",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = if (android.os.SystemClock.uptimeMillis() - targetEnteredAt >= 550L) "Release to create folder" else "Release to swap · hold for folder",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                AppIcon(
                    app = app,
                    size = iconSizeDp.dp,
                    label = app.label,
                    showLabel = true,
                    grayscale = grayscale,
                    labelColor = Color.White,
                    iconPack = iconPack,
                    iconPackPackage = iconPackPackage,
                    hasNotificationDot = packagesWithUnread.contains(app.packageName),
                    modifier = androidx.compose.ui.Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            if (draggedApp == app) {
                                translationX = dragOffsetX
                                translationY = dragOffsetY
                                scaleX = 1.1f
                                scaleY = 1.1f
                                alpha = 0.8f
                            } else if (targetEntry == entry) {
                                scaleX = 1.05f
                                scaleY = 1.05f
                            }
                        }
                )
            }
        }
                }
            }
        }
}

@Composable
private fun HomeFolderTile(
    folder: HomeFolder,
    apps: List<AppInfo>,
    iconPack: String,
    iconPackPackage: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                apps.take(2).forEach { AppIcon(app = it, size = 30.dp, showLabel = false, iconPack = iconPack, iconPackPackage = iconPackPackage) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                apps.drop(2).take(2).forEach { AppIcon(app = it, size = 30.dp, showLabel = false, iconPack = iconPack, iconPackPackage = iconPackPackage) }
            }
            Text(
                text = folder.name,
                maxLines = 1,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
