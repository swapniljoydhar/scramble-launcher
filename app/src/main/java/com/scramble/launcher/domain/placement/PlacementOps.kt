package com.scramble.launcher.domain.placement

import com.scramble.launcher.domain.model.HomeFolder
import com.scramble.launcher.domain.model.Placement
import com.scramble.launcher.domain.model.Zone

/**
 * Pure grid-edit operations, extracted verbatim from the home screen's inline logic so every
 * edit is unit-testable on the JVM and the screen stays a thin renderer. Behavior is the
 * contract: each function reproduces the original inline code path exactly.
 */
object PlacementOps {

    const val CELLS_PER_PAGE = 20
    const val GRID_COLS = 4

    private fun Placement.cellIndex(): Int = row.coerceIn(0, 4) * GRID_COLS + col.coerceIn(0, 3)

    private fun HomeFolder.cellIndex(): Int = row.coerceIn(0, 4) * GRID_COLS + col.coerceIn(0, 3)

    /**
     * Swap two apps. Only valid on the same page; returns the input list unchanged when the
     * pages differ or either app has no placement.
     */
    fun swap(
        placements: List<Placement>,
        firstPackage: String,
        secondPackage: String
    ): List<Placement> {
        val first = placements.firstOrNull { it.packageName == firstPackage } ?: return placements
        val second = placements.firstOrNull { it.packageName == secondPackage } ?: return placements
        if (first.page != second.page) return placements
        return placements.map { placement ->
            when (placement.packageName) {
                firstPackage -> placement.copy(row = second.row, col = second.col)
                secondPackage -> placement.copy(row = first.row, col = first.col)
                else -> placement
            }
        }
    }

    /**
     * Move an app to a cell on any page. Returns null when the move changes nothing or the
     * target cell is taken by another app or a folder; the caller treats null as "save nothing".
     */
    fun moveToCell(
        placements: List<Placement>,
        folders: List<HomeFolder>,
        packageName: String,
        page: Int,
        row: Int,
        col: Int
    ): List<Placement>? {
        val targetOccupied = placements.any {
            it.packageName != packageName && it.page == page && it.row == row && it.col == col
        } || folders.any { it.page == page && it.row == row && it.col == col }
        val current = placements.firstOrNull { it.packageName == packageName } ?: return null
        if (targetOccupied) return null
        if (current.page == page && current.row == row && current.col == col) return null
        return placements.map {
            if (it.packageName == packageName) it.copy(page = page, row = row, col = col) else it
        }
    }

    /**
     * Release a folder's members back onto the grid. Members keep their previous zone when they
     * had one. [memberPackages] must arrive in home-list order (installed apps filtered by
     * folder membership) because members claim free cells in that order, exactly as the original
     * inline logic did. Returns the re-placed members; the caller splices them over the old
     * placements and drops the folder.
     */
    fun releaseFolderMembers(
        placements: List<Placement>,
        folders: List<HomeFolder>,
        folder: HomeFolder,
        memberPackages: List<String>,
        sessionSeed: Long
    ): List<Placement> {
        val memberSet = memberPackages.toSet()
        val occupiedByPage = mutableMapOf<Int, MutableSet<Int>>()
        placements.filter { it.packageName !in memberSet }.forEach { placement ->
            occupiedByPage.getOrPut(placement.page) { mutableSetOf() }.add(placement.cellIndex())
        }
        folders.filter { it.id != folder.id }.forEach { other ->
            occupiedByPage.getOrPut(other.page) { mutableSetOf() }.add(other.cellIndex())
        }
        // Members return to the folder's own page — page 0 included — and only spill
        // forward when it is full. The old scan started at max(1, page), so deleting a
        // folder on the first page sent its members to a later page; anchors got
        // stranded there, and preserveAnchorPositions then kept them stranded forever.
        var nextPage = folder.page.coerceAtLeast(0)
        return memberPackages.map { packageName ->
            while ((occupiedByPage[nextPage]?.size ?: 0) >= CELLS_PER_PAGE) nextPage++
            val occupied = occupiedByPage.getOrPut(nextPage) { mutableSetOf() }
            val cell = (0 until CELLS_PER_PAGE).first { it !in occupied }
            occupied += cell
            val previous = placements.firstOrNull { it.packageName == packageName }
            Placement(
                packageName = packageName,
                page = nextPage,
                row = cell / GRID_COLS,
                col = cell % GRID_COLS,
                zone = previous?.zone ?: Zone.COLD,
                sessionSeed = sessionSeed
            )
        }
    }

    /**
     * Give every installed app a home cell when its placement went missing (fresh install of an
     * app, restored database). [missingPackagesSorted] arrives label-sorted from the caller.
     * Returns only the additions; the caller splices, dedupes and saves.
     */
    fun fillMissingPlacements(
        missingPackagesSorted: List<String>,
        placements: List<Placement>,
        folders: List<HomeFolder>,
        sessionSeed: Long
    ): List<Placement> {
        if (missingPackagesSorted.isEmpty()) return emptyList()
        val occupied = placements.groupBy { it.page }.mapValues { (_, entries) ->
            entries.mapTo(mutableSetOf()) { it.cellIndex() }
        }.toMutableMap()
        folders.forEach { folder ->
            occupied.getOrPut(folder.page) { mutableSetOf() }.add(folder.cellIndex())
        }
        val lastPage = maxOf(
            1,
            placements.maxOfOrNull { it.page } ?: 1,
            folders.maxOfOrNull { it.page } ?: 1
        )
        return missingPackagesSorted.map { packageName ->
            val page = (1..lastPage).firstOrNull { candidate ->
                occupied[candidate].orEmpty().size < CELLS_PER_PAGE
            } ?: lastPage + 1
            val cells = occupied.getOrPut(page) { mutableSetOf() }
            val cell = (0 until CELLS_PER_PAGE).firstOrNull { it !in cells } ?: 0
            cells += cell
            Placement(packageName, page, cell / GRID_COLS, cell % GRID_COLS, Zone.COLD, sessionSeed)
        }
    }

    /**
     * Keep every folder's cell reserved when a session shuffle or any placement edit would
     * otherwise reuse it: folder-member apps keep their placements untouched, and any other
     * app landing on a taken cell migrates to the lowest free one, spilling to the next page
     * when a page fills. Moved verbatim from the home-grid helpers so all grid math lives here.
     */
    fun reserveFolderCells(
        placements: List<Placement>,
        folders: List<HomeFolder>
    ): List<Placement> {
        val folderPackages = folders.flatMapTo(mutableSetOf()) { it.packageNames }
        val occupiedByPage = mutableMapOf<Int, MutableSet<Int>>()
        folders.forEach { folder ->
            occupiedByPage.getOrPut(folder.page.coerceAtLeast(0)) { mutableSetOf() }
                .add(folder.cellIndex())
        }
        return placements.map { placement ->
            if (placement.packageName in folderPackages) return@map placement
            var page = placement.page.coerceAtLeast(0)
            var occupied = occupiedByPage.getOrPut(page) { mutableSetOf() }
            val preferredCell = placement.cellIndex()
            var cell = if (preferredCell !in occupied) preferredCell else -1
            while (cell == -1) {
                cell = (0 until CELLS_PER_PAGE).firstOrNull { it !in occupied } ?: -1
                if (cell == -1) {
                    page++
                    occupied = occupiedByPage.getOrPut(page) { mutableSetOf() }
                }
            }
            occupied += cell
            placement.copy(page = page, row = cell / GRID_COLS, col = cell % GRID_COLS)
        }
    }

    /**
     * Re-pin anchor apps that ended up on the wrong page back to the anchor page (page 0),
     * taking the first free cells in anchor order. The product promise is "anchors stay on
     * this page"; folder deletion used to strand them on later pages, and any future edit
     * path that does the same is repaired here. Anchors keep their zone. A stranded anchor
     * is left untouched only when page 0 has no free cell left.
     */
    fun repinStrandedAnchors(
        placements: List<Placement>,
        folders: List<HomeFolder>,
        anchorPackagesInOrder: List<String>,
        sessionSeed: Long
    ): List<Placement> {
        val anchorSet = anchorPackagesInOrder.toSet()
        val stranded = placements
            .filter { it.packageName in anchorSet && it.page != 0 }
            .mapTo(mutableSetOf()) { it.packageName }
        if (stranded.isEmpty()) return placements
        val occupied = mutableSetOf<Int>()
        placements.filter { it.page == 0 && it.packageName !in stranded }
            .forEach { occupied += it.cellIndex() }
        folders.filter { it.page == 0 }.forEach { occupied += it.cellIndex() }
        val rePinned = mutableMapOf<String, Placement>()
        var next = 0
        for (pkg in anchorPackagesInOrder) {
            if (pkg !in stranded) continue
            while (occupied.contains(next)) next++
            if (next >= CELLS_PER_PAGE) break // page 0 full: leave this one untouched
            occupied += next
            val previous = placements.first { it.packageName == pkg }
            rePinned[pkg] = previous.copy(
                page = 0,
                row = next / GRID_COLS,
                col = next % GRID_COLS,
                sessionSeed = sessionSeed
            )
        }
        if (rePinned.isEmpty()) return placements
        return placements.map { rePinned[it.packageName] ?: it }
    }

    /**
     * Keep anchors at their previous cells when a new session regenerates the grid; everything
     * else takes the generated position. The re-seeded copy matches the original inline logic.
     */
    fun preserveAnchorPositions(
        generated: List<Placement>,
        anchorPackages: Set<String>,
        previousPositions: Map<String, Placement>,
        sessionSeed: Long
    ): List<Placement> = generated.map { placement ->
        val previous = previousPositions[placement.packageName]
        if (placement.packageName in anchorPackages && previous != null) {
            previous.copy(sessionSeed = sessionSeed)
        } else {
            placement
        }
    }
}
