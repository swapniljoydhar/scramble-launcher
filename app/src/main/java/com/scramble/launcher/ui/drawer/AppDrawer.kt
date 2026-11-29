package com.scramble.launcher.ui.drawer

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WorkOff
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ColorMatrixColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scramble.launcher.R
import com.scramble.launcher.domain.model.AppInfo
import com.scramble.launcher.domain.model.AppDial
import com.scramble.launcher.ui.home.AppIcon
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scramble.launcher.ScrambleApplication
import com.scramble.launcher.domain.repo.AppRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun AppDrawer(
    viewModel: AppDrawerViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onDismiss: () -> Unit
) {
    val apps by viewModel.allApps.collectAsStateWithLifecycle(initialValue = emptyList())
    val workApps by viewModel.workApps.collectAsStateWithLifecycle(initialValue = emptyList())
    val isWorkTab by viewModel.isWorkTab.collectAsStateWithLifecycle(initialValue = false)
    val iconPack by viewModel.iconPack.collectAsStateWithLifecycle(initialValue = "")
    val iconPackPackage by viewModel.iconPackPackage.collectAsStateWithLifecycle(initialValue = "")
    val iconSizeDp by viewModel.iconSizeDp.collectAsStateWithLifecycle(initialValue = 56)
    var searchQuery by remember { mutableStateOf("") }

    val filteredApps = remember(apps, workApps, isWorkTab, searchQuery) {
        val list = if (isWorkTab) workApps else apps
        if (searchQuery.isBlank()) list else list.filter {
            it.label.contains(searchQuery, ignoreCase = true) ||
                it.packageName.contains(searchQuery, ignoreCase = true)
        }
    }

    val indexedApps = filteredApps.groupBy { it.label.firstOrNull()?.uppercaseChar() ?: '#' }
        .toList()
        .sortedBy { it.first }
        .flatMap { (section, appsInSection) ->
            listOf(section) + appsInSection.map { it }
        }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                title = { Text("Apps") },
                actions = {
                    if (workApps.isNotEmpty()) {
                        IconButton(onClick = { viewModel.toggleWorkTab() }) {
                            Icon(
                                imageVector = if (isWorkTab) Icons.Filled.WorkOutline else Icons.Filled.WorkOff,
                                contentDescription = if (isWorkTab) "Show personal apps" else "Show work apps"
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close drawer")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text("Search apps...") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search")
                        }
                    }
                }
            )

            // App list
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (filteredApps.isEmpty()) {
                    item {
                        Text(
                            text = if (searchQuery.isBlank()) "No launchable apps found" else "No apps match ‘$searchQuery’",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
                itemsIndexed(indexedApps) { index, item ->
                    when (item) {
                        is String -> {
                            // Section header
                            Text(
                                text = item,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                            )
                        }
                        is AppInfo -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        onClick = { onAppClick(item) },
                                        onLongClick = { onAppLongClick(item) }
                                    )
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AppIcon(
                                    app = item,
                                    size = (iconSizeDp * 0.6f).dp,
                                    label = "",
                                    showLabel = false,
                                    iconPack = iconPack,
                                    iconPackPackage = iconPackPackage
                                )
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

class AppDrawerViewModel(application: android.app.Application) : androidx.lifecycle.AndroidViewModel(application) {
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
