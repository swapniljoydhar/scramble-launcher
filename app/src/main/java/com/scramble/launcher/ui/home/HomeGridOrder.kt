package com.scramble.launcher.ui.home

import com.scramble.launcher.domain.model.AppInfo
import com.scramble.launcher.domain.model.HomeFolder
import com.scramble.launcher.domain.model.Placement

internal fun visibleHomeApps(apps: List<AppInfo>, hiddenPackages: Set<String>): List<AppInfo> =
    apps.filterNot { it.packageName in hiddenPackages }

internal fun retainInstalledHiddenPackages(hiddenPackages: Set<String>, installedPackages: Set<String>): Set<String> =
    hiddenPackages.intersect(installedPackages)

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

internal fun reserveFolderCells(
    placements: List<Placement>,
    folders: List<HomeFolder>
): List<Placement> {
    val folderPackages = folders.flatMapTo(mutableSetOf()) { it.packageNames }
    val occupiedByPage = mutableMapOf<Int, MutableSet<Int>>()
    folders.forEach { folder ->
        occupiedByPage.getOrPut(folder.page.coerceAtLeast(0)) { mutableSetOf() }
            .add(folder.row.coerceIn(0, 4) * 4 + folder.col.coerceIn(0, 3))
    }

    return placements.map { placement ->
        if (placement.packageName in folderPackages) return@map placement

        var page = placement.page.coerceAtLeast(0)
        var occupied = occupiedByPage.getOrPut(page) { mutableSetOf() }
        val preferredCell = placement.row.coerceIn(0, 4) * 4 + placement.col.coerceIn(0, 3)
        var cell = if (preferredCell !in occupied) preferredCell else -1
        while (cell == -1) {
            cell = (0 until 20).firstOrNull { it !in occupied } ?: -1
            if (cell == -1) {
                page++
                occupied = occupiedByPage.getOrPut(page) { mutableSetOf() }
            }
        }
        occupied += cell
        placement.copy(page = page, row = cell / 4, col = cell % 4)
    }
}
