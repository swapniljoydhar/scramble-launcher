package com.scramble.launcher.ui.home

import com.scramble.launcher.domain.model.AppInfo
import com.scramble.launcher.domain.model.HomeFolder
import com.scramble.launcher.domain.model.Placement

internal sealed interface HomeGridEntry {
    val row: Int
    val col: Int

    data class App(val info: AppInfo, val placement: Placement) : HomeGridEntry {
        override val row: Int get() = placement.row
        override val col: Int get() = placement.col
    }

    data class Folder(val info: HomeFolder) : HomeGridEntry {
        override val row: Int get() = info.row
        override val col: Int get() = info.col
    }
}

internal fun orderHomeGridEntries(
    apps: List<AppInfo>,
    placements: Map<String, Placement>,
    folders: List<HomeFolder>,
    currentPage: Int
): List<HomeGridEntry> {
    val folderPackages = folders.flatMapTo(mutableSetOf()) { it.packageNames }
    return buildList {
        apps.filterNot { it.packageName in folderPackages }.forEach { app ->
            placements[app.packageName]?.let { add(HomeGridEntry.App(app, it)) }
        }
        folders.filter { it.page == currentPage }.forEach { add(HomeGridEntry.Folder(it)) }
    }
        .sortedWith(compareBy({ it.row }, { it.col }, { if (it is HomeGridEntry.Folder) 0 else 1 }))
}
