package com.scramble.launcher.ui.home

import android.appwidget.AppWidgetProviderInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.scramble.launcher.domain.model.AppInfo
import com.scramble.launcher.domain.model.HomeFolder
import com.scramble.launcher.domain.model.Zone
import com.scramble.launcher.ui.theme.LocalScrambleGlass
import com.scramble.launcher.ui.theme.ScrambleShapes
import com.scramble.launcher.ui.theme.SquircleShape
import com.scramble.launcher.ui.widget.WidgetHost
import com.scramble.launcher.ui.widget.WidgetHostController

/**
 * One page of the home grid — the anchor page and every other page share this composable;
 * only the zone and the empty-state differ. The old build carried two near-identical page
 * composables; this is the one.
 */
@Composable
fun HomePage(
    page: Int,
    state: HomeViewModel.HomeUiState,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onSettingsLongPress: () -> Unit,
    onCreateFolder: (AppInfo, AppInfo) -> Unit,
    onReorderApps: (AppInfo, AppInfo) -> Unit,
    onMoveApp: (AppInfo, Int, Int, Int) -> Unit,
    onMoveAppAdjacentPage: (AppInfo, Int) -> Unit,
    onAddAppToFolder: (AppInfo, HomeFolder) -> Unit,
    onFolderClick: (HomeFolder) -> Unit,
    onChooseAnchors: () -> Unit,
    anticipatingPackage: String? = null,
    widgetIds: Set<Int>,
    widgetPages: Map<Int, Int>,
    widgetProviders: Map<Int, AppWidgetProviderInfo>,
    widgetController: WidgetHostController,
    onRemoveWidget: (Int) -> Unit,
    onMoveWidget: (Int, Int) -> Unit
) {
    val isAnchorPage = page == 0
    val zone = if (isAnchorPage) Zone.HOT else Zone.COLD
    val pageWidgetIds = widgetIds.filter { widgetPages[it] == page }
    val showAnchorEmptyState = isAnchorPage &&
        state.homeApps.isNotEmpty() &&
        state.effectivePlacements.none { it.page == 0 && it.zone == Zone.HOT }

    Column(modifier = Modifier.fillMaxSize()) {
        if (pageWidgetIds.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pageWidgetIds.forEach { widgetId ->
                    widgetProviders[widgetId]?.let {
                        WidgetHost(
                            widgetId = widgetId,
                            controller = widgetController,
                            page = widgetPages[widgetId] ?: page,
                            modifier = Modifier
                                .weight(1f)
                                .height(180.dp),
                            onRemove = { onRemoveWidget(widgetId) },
                            onMoveToPage = { targetPage -> onMoveWidget(widgetId, targetPage) }
                        )
                    }
                }
            }
        }

        if (showAnchorEmptyState) {
            AnchorEmptyState(
                onChooseAnchors = onChooseAnchors,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
        } else {
            AppGrid(
                apps = state.homeApps,
                placements = state.effectivePlacements,
                currentPage = page,
                zone = zone,
                grayscaleEnabled = state.grayscaleEnabled,
                onAppClick = onAppClick,
                onAppLongClick = onAppLongClick,
                onEmptyLongClick = onSettingsLongPress,
                onCreateFolder = onCreateFolder,
                onReorderApps = onReorderApps,
                onMoveApp = onMoveApp,
                onMoveAppAdjacentPage = onMoveAppAdjacentPage,
                onAddAppToFolder = onAddAppToFolder,
                folders = state.folders,
                onFolderClick = onFolderClick,
                packagesWithUnread = state.packagesWithUnread,
                iconSizeDp = state.iconSizeDp,
                iconPack = state.iconPack,
                iconPackPackage = state.iconPackPackage,
                anticipatingPackage = anticipatingPackage,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/** First-run state of the anchor page: a quiet glass card, plain words, one action. */
@Composable
private fun AnchorEmptyState(
    onChooseAnchors: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalScrambleGlass.current
    val cardShape = SquircleShape(24.dp)
    Column(
        modifier = modifier.padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(glass.fill, glass.fill.copy(alpha = glass.fill.alpha * 0.82f))
                    ),
                    cardShape
                )
                .border(1.dp, glass.hairline, cardShape)
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Keep your essentials close",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Anchors stay on this page, within thumb reach. Everything else lives in the drawer and follows its friction dial.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onChooseAnchors,
                shape = ScrambleShapes.small
            ) {
                Text("Choose anchors")
            }
        }
    }
}
