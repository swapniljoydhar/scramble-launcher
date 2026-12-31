package com.scramble.launcher.ui.drawer

import android.app.Application
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Velocity
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.scramble.launcher.ScrambleApplication
import com.scramble.launcher.domain.model.AppInfo
import com.scramble.launcher.domain.repo.AppRepository
import com.scramble.launcher.ui.components.AppIconChip
import com.scramble.launcher.ui.theme.ScrambleShapes
import com.scramble.launcher.ui.theme.ScrambleMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The app drawer, in tiffin's language: a pill search, A–Z letters as quiet shelf headers
 * with hairlines, and work profile as a text chip instead of a stock icon toggle.
 * Behavior is unchanged — contains-search, letter sections, work tab, click to launch,
 * long-press for the menu. Scroll position survives close/reopen (the state is hoisted
 * to HomeScreen; tiffin fixed this same bug and so do we).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawer(
    viewModel: AppDrawerViewModel = viewModel(),
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onDismiss: () -> Unit,
    scrollState: LazyListState = rememberLazyListState()
) {
    val apps by viewModel.allApps.collectAsStateWithLifecycle(initialValue = emptyList())
    val workApps by viewModel.workApps.collectAsStateWithLifecycle(initialValue = emptyList())
    val isWorkTab by viewModel.isWorkTab.collectAsStateWithLifecycle(initialValue = false)
    val iconPack by viewModel.iconPack.collectAsStateWithLifecycle(initialValue = "")
    val iconPackPackage by viewModel.iconPackPackage.collectAsStateWithLifecycle(initialValue = "")
    val iconSizeDp by viewModel.iconSizeDp.collectAsStateWithLifecycle(initialValue = 56)
    val animatorScale = ScrambleMotion.animatorScale()
    var searchQuery by remember { mutableStateOf("") }
    var overscrollAmount by remember { mutableFloatStateOf(0f) }
    val squashX by animateFloatAsState(
        targetValue = if (overscrollAmount == 0f) 1f else ScrambleMotion.PRESS_SCALE_X,
        animationSpec = if (animatorScale == 0f) androidx.compose.animation.core.tween(0)
        else ScrambleMotion.pressSpring(animatorScale),
        label = "drawerOverscrollX"
    )
    val squashY by animateFloatAsState(
        targetValue = if (overscrollAmount == 0f) 1f else ScrambleMotion.PRESS_SCALE_Y,
        animationSpec = if (animatorScale == 0f) androidx.compose.animation.core.tween(0)
        else ScrambleMotion.pressSpring(animatorScale),
        label = "drawerOverscrollY"
    )
    val drawerOverscrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y != 0f) overscrollAmount = available.y
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                overscrollAmount = 0f
                return Velocity.Zero
            }
        }
    }

    val filteredApps = remember(apps, workApps, isWorkTab, searchQuery) {
        val list = if (isWorkTab) workApps else apps
        if (searchQuery.isBlank()) list else list.filter {
            it.label.contains(searchQuery, ignoreCase = true) ||
                it.packageName.contains(searchQuery, ignoreCase = true)
        }
    }

    val sections = remember(filteredApps) {
        filteredApps
            .groupBy { it.label.firstOrNull()?.uppercaseChar() ?: '#' }
            .toList()
            .sortedBy { it.first }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
        ) {
            // Header: title, work-profile chip, close.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, top = 10.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Apps",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                if (workApps.isNotEmpty()) {
                    WorkProfileChip(
                        isWorkTab = isWorkTab,
                        onToggle = viewModel::toggleWorkTab
                    )
                    Spacer(Modifier.width(4.dp))
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close drawer",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Pill search.
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                placeholder = { Text("Search") },
                singleLine = true,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(percent = 50),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            )

            if (filteredApps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (searchQuery.isBlank()) "No launchable apps found"
                        else "No apps match “$searchQuery”",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    state = scrollState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp)
                        .nestedScroll(drawerOverscrollConnection)
                        .graphicsLayer { scaleX = squashX; scaleY = squashY },
                    contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    sections.forEach { (letter, sectionApps) ->
                        item(key = "header_$letter") {
                            ShelfHeader(letter.toString())
                        }
                        items(sectionApps, key = { "app_${it.packageName}_${it.isWorkProfile}" }) { app ->
                            DrawerRow(
                                app = app,
                                iconSizeDp = iconSizeDp,
                                iconPack = iconPack,
                                iconPackPackage = iconPackPackage,
                                animatorScale = animatorScale,
                                onClick = { onAppClick(app) },
                                onLongClick = { onAppLongClick(app) }
                            )
                        }
                    }
                }
            }
        }
    }
}

/** A letter as a quiet shelf header: glyph, then a hairline running to the edge. */
@Composable
private fun ShelfHeader(letter: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, end = 8.dp, top = 14.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = letter,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Box(
            Modifier
                .weight(1f)
                .height(1.dp)
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerRow(
    app: AppInfo,
    iconSizeDp: Int,
    iconPack: String,
    iconPackPackage: String,
    animatorScale: Float,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    var flash by remember(app.packageName) { mutableStateOf(false) }
    var flashId by remember(app.packageName) { mutableStateOf(0) }
    LaunchedEffect(flashId) {
        if (flashId > 0) {
            flash = true
            delay(ScrambleMotion.duration(ScrambleMotion.FLASH_MS, animatorScale).toLong())
            flash = false
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ScrambleShapes.small)
            .combinedClickable(
                onClick = {
                    if (app.frictionDial == com.scramble.launcher.domain.model.AppDial.MOVE) flashId++
                    onClick()
                },
                onLongClick = onLongClick
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        AppIconChip(
            app = app,
            size = ((iconSizeDp * 0.72f).coerceAtMost(40f)).dp,
            iconPackPackage = iconPackPackage,
            iconPack = iconPack,
            impactFlash = flash
        )
        Text(
            text = app.label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

/** Text chip replacing the old stock work-icon toggle; same behavior, clearer label. */
@Composable
private fun WorkProfileChip(isWorkTab: Boolean, onToggle: () -> Unit) {
    val chipShape = RoundedCornerShape(percent = 50)
    Row(
        modifier = Modifier
            .clip(chipShape)
            .background(
                if (isWorkTab) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
            )
            .border(
                width = 1.dp,
                color = if (isWorkTab) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                shape = chipShape
            )
            .clickable(onClick = onToggle)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            Modifier
                .size(7.dp)
                .background(
                    if (isWorkTab) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    CircleShape
                )
        )
        Text(
            text = if (isWorkTab) "Work" else "Personal",
            style = MaterialTheme.typography.labelMedium,
            color = if (isWorkTab) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

class AppDrawerViewModel(application: Application) : AndroidViewModel(application) {
    private val _isWorkTab = MutableStateFlow(false)
    val isWorkTab = _isWorkTab.asStateFlow()

    private val appRepository: AppRepository =
        (application as ScrambleApplication).getAppRepository()
    private val preferences = (application as ScrambleApplication).getPreferencesRepository()

    val allApps = appRepository.personalApps
    val workApps = appRepository.workProfileApps
    val iconPack = preferences.iconPack
    val iconPackPackage = preferences.iconPackPackage
    val iconSizeDp = preferences.iconSizeDp

    fun toggleWorkTab() {
        _isWorkTab.value = !_isWorkTab.value
    }
}
