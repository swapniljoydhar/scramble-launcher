package com.scramble.launcher.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ColorMatrixColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scramble.launcher.domain.model.AppInfo
import com.scramble.launcher.domain.model.AppDial

@Composable
fun AnchorRow(
    anchors: List<AppInfo>,
    onAnchorClick: (AppInfo) -> Unit,
    onAnchorLongClick: (AppInfo) -> Unit,
    onReorder: (Int, Int) -> Unit,
    packagesWithUnread: Set<String> = emptySet(),
    modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier
) {
    var draggedIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffsetX by remember { mutableStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var targetIndex by remember { mutableStateOf<Int?>(null) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(104.dp)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        anchors.forEachIndexed { index, app ->
            val iconModifier = androidx.compose.ui.Modifier
                .width(60.dp)
                .fillMaxHeight()
                .pointerInput(app) {
                    detectTapGestures(
                        onLongPress = {
                            onAnchorLongClick(app)
                        },
                        onTap = {
                            onAnchorClick(app)
                        }
                    )
                }

            val dragModifier = iconModifier
                .pointerInput(app) {
                    detectDragGestures(
                        onDragStart = {
                            draggedIndex = index
                            isDragging = true
                        },
                        onDrag = { change, dragAmount ->
                            dragOffsetX += dragAmount.x
                            change.consume()
                        },
                        onDragEnd = {
                            isDragging = false
                            draggedIndex?.let { from ->
                                targetIndex?.let { to ->
                                    if (from != to) {
                                        onReorder(from, to)
                                    }
                                }
                            }
                            draggedIndex = null
                            dragOffsetX = 0f
                            targetIndex = null
                        }
                    )
                }

            Box(
                modifier = if (draggedIndex == index) dragModifier else iconModifier
            ) {
                AppIcon(
                    app = app,
                    size = 60.dp,
                    label = app.label,
                    showLabel = true,
                    grayscale = false,
                    hasNotificationDot = packagesWithUnread.contains(app.packageName),
                    modifier = androidx.compose.ui.Modifier
                        .width(60.dp)
                        .fillMaxHeight()
                        .graphicsLayer {
                            if (draggedIndex == index) {
                                translationX = dragOffsetX
                                scaleX = 1.1f
                                scaleY = 1.1f
                                alpha = 0.8f
                            }
                        }
                )
            }

            // Drop target indicator
            if (isDragging && draggedIndex != index && targetIndex == index) {
                Box(
                    modifier = androidx.compose.ui.Modifier
                        .width(4.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp))
                )
            }
        }
    }
}
