package com.scramble.launcher.ui.home

import com.scramble.launcher.domain.model.AppInfo
import com.scramble.launcher.domain.model.HomeFolder
import com.scramble.launcher.domain.model.Placement

internal fun visibleHomeApps(apps: List<AppInfo>, hiddenPackages: Set<String>): List<AppInfo> =
    apps.filterNot { it.packageName in hiddenPackages }

internal fun retainInstalledHiddenPackages(hiddenPackages: Set<String>, installedPackages: Set<String>): Set<String> =
    hiddenPackages.intersect(installedPackages)

internal fun firstFreeFolderCell(
    page: Int,
    placements: List<Placement>,
    folders: List<HomeFolder>,
    movingFolder: HomeFolder
): Pair<Int, Int>? {
    val memberPackages = movingFolder.packageNames.toSet()
    val occupied = mutableSetOf<Int>()
    placements.asSequence()
        .filter { it.page == page && it.packageName !in memberPackages }
        .forEach { occupied += it.row.coerceIn(0, 4) * 4 + it.col.coerceIn(0, 3) }
    folders.asSequence()
        .filter { it.id != movingFolder.id && it.page == page }
        .forEach { occupied += it.row.coerceIn(0, 4) * 4 + it.col.coerceIn(0, 3) }

    return (0 until 20).firstOrNull { it !in occupied }?.let { it / 4 to it % 4 }
}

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

    data class Empty(override val row: Int, override val col: Int) : HomeGridEntry
}

internal fun orderHomeGridEntries(
    apps: List<AppInfo>,
    placements: Map<String, Placement>,
    folders: List<HomeFolder>,
    currentPage: Int
): List<HomeGridEntry> {
    val folderPackages = folders.flatMapTo(mutableSetOf()) { it.packageNames }
    val occupied = buildList {
        apps.filterNot { it.packageName in folderPackages }.forEach { app ->
            placements[app.packageName]?.let { add(HomeGridEntry.App(app, it)) }
        }
        folders.filter { it.page == currentPage }.forEach { add(HomeGridEntry.Folder(it)) }
    }.sortedWith(compareBy({ it.row }, { it.col }, { if (it is HomeGridEntry.Folder) 0 else 1 }))
    val entriesByCell = mutableMapOf<Int, HomeGridEntry>()
    occupied.forEach { entry ->
        val cell = entry.row.coerceIn(0, 4) * 4 + entry.col.coerceIn(0, 3)
        entriesByCell.putIfAbsent(cell, entry)
    }
    return (0 until 20).map { cell ->
        entriesByCell[cell] ?: HomeGridEntry.Empty(row = cell / 4, col = cell % 4)
    }
}

// reserveFolderCells moved to domain/placement/PlacementOps — grid math belongs to the domain.
