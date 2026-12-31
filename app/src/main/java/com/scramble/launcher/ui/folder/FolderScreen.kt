package com.scramble.launcher.ui.folder

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.scramble.launcher.domain.model.AppDial
import com.scramble.launcher.domain.model.AppInfo
import com.scramble.launcher.ui.components.ScrambleSheet
import com.scramble.launcher.ui.components.ScrambleTile
import com.scramble.launcher.ui.theme.ScrambleShapes
import java.util.Random

/**
 * Folder view: the same glass tiles as home, two columns, seeded shuffle unchanged.
 * Rename and delete are now ScrambleSheets — one sheet language for the whole app —
 * with identical outcomes (rename trims, blank falls back to "Folder"; delete returns
 * the member apps to the grid).
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun FolderScreen(
    apps: List<AppInfo>,
    onDismiss: () -> Unit,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit = {},
    sessionSeed: Long = System.currentTimeMillis(),
    globalGrayscaleEnabled: Boolean = false,
    folderGrayscaleEnabled: Boolean? = null,
    onGrayscaleEnabledChange: (Boolean) -> Unit = {},
    folderName: String = "Folder",
    folderPage: Int = 0,
    pageCount: Int = 1,
    onMoveToPage: (Int) -> Unit = {},
    onRename: (String) -> Unit = {},
    onDelete: () -> Unit = {},
    iconPack: String = "",
    iconPackPackage: String = ""
) {
    val shuffledApps = remember(apps, sessionSeed) {
        val random = Random(sessionSeed)
        apps.shuffled(random)
    }
    val grayscaleEnabled = folderGrayscaleEnabled ?: globalGrayscaleEnabled
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameText by remember { mutableStateOf(folderName) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showPageMenu by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Folder actions stay inside the safe area, on one row.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = folderName,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = grayscaleEnabled,
                    onCheckedChange = onGrayscaleEnabledChange,
                    modifier = Modifier.semantics { contentDescription = "Grayscale app icons" }
                )
                IconButton(
                    onClick = {
                        renameText = folderName
                        showRenameDialog = true
                    }
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Rename folder",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { showDeleteDialog = true }) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Delete folder",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close folder",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Home page",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Box {
                    TextButton(onClick = { showPageMenu = true }) {
                        Text("Page ${folderPage + 1}")
                    }
                    DropdownMenu(
                        expanded = showPageMenu,
                        onDismissRequest = { showPageMenu = false }
                    ) {
                        (0 until pageCount.coerceAtLeast(1)).forEach { targetPage ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (targetPage == folderPage) "Page ${targetPage + 1} · Current"
                                        else "Page ${targetPage + 1}"
                                    )
                                },
                                onClick = {
                                    showPageMenu = false
                                    onMoveToPage(targetPage)
                                }
                            )
                        }
                    }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(0.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                items(shuffledApps) { app ->
                    ScrambleTile(
                        app = app,
                        iconSize = 64.dp,
                        iconPack = iconPack,
                        iconPackPackage = iconPackPackage,
                        grayscale = grayscaleEnabled && app.frictionDial != AppDial.ANCHOR,
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = { onAppClick(app) },
                                onLongClick = { onAppLongClick(app) }
                            )
                    )
                }
            }
        }
    }

    if (showRenameDialog) {
        ScrambleSheet(onDismiss = { showRenameDialog = false }) {
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                Text(
                    text = "Rename folder",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    label = { Text("Folder name") },
                    singleLine = true,
                    shape = RoundedCornerShape(percent = 50)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            onRename(renameText)
                            showRenameDialog = false
                        },
                        shape = ScrambleShapes.small
                    ) { Text("Save") }
                    TextButton(onClick = { showRenameDialog = false }) { Text("Cancel") }
                }
            }
        }
    }

    if (showDeleteDialog) {
        ScrambleSheet(onDismiss = { showDeleteDialog = false }) {
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                Text(
                    text = "Delete folder?",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                Text(
                    text = "The apps in this folder will return to the home screen.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            showDeleteDialog = false
                            onDelete()
                        },
                        shape = ScrambleShapes.small,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    ) { Text("Delete folder") }
                    TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
                }
            }
        }
    }
}
