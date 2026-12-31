package com.scramble.launcher.ui.home

import com.scramble.launcher.domain.model.AppInfo
import com.scramble.launcher.domain.model.HomeFolder
import com.scramble.launcher.domain.model.Placement
import com.scramble.launcher.domain.model.Zone
import com.scramble.launcher.domain.placement.PlacementOps
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeGridOrderTest {
    @Test
    fun folderUsesSavedSlotAndItsAppsAreNotAlsoRendered() {
        val first = app("first")
        val folded = app("folded")
        val last = app("last")
        val folder = HomeFolder("folder", "Folder", listOf("folded"), page = 1, row = 0, col = 1)
        val entries = orderHomeGridEntries(
            apps = listOf(last, folded, first),
            placements = mapOf(
                "first" to placement("first", row = 0, col = 0),
                "folded" to placement("folded", row = 0, col = 1),
                "last" to placement("last", row = 0, col = 2)
            ),
            folders = listOf(folder),
            currentPage = 1
        )

        assertEquals(HomeGridEntry.App(first, placement("first", 0, 0)), entries[0])
        assertEquals(HomeGridEntry.Folder(folder), entries[1])
        assertEquals(HomeGridEntry.App(last, placement("last", 0, 2)), entries[2])
        assertEquals(HomeGridEntry.Empty(row = 0, col = 3), entries[3])
        assertEquals(20, entries.size)
    }

    @Test
    fun folderKeepsItsCellWhenTheSessionShuffleReusesThatSlot() {
        val folded = placement("folded", 0, 1)
        val collision = placement("collision", 0, 1)
        val folder = HomeFolder("folder", "Folder", listOf("folded"), page = 1, row = 0, col = 1)

        val reserved = PlacementOps.reserveFolderCells(listOf(folded, collision), listOf(folder))
        val collisionAfter = reserved.single { it.packageName == "collision" }
        val entries = orderHomeGridEntries(
            apps = listOf(app("folded"), app("collision")),
            placements = reserved.associateBy { it.packageName },
            folders = listOf(folder),
            currentPage = 1
        )

        assertEquals(0, collisionAfter.row)
        assertEquals(0, collisionAfter.col)
        assertEquals(HomeGridEntry.Folder(folder), entries[1])
        assertEquals(HomeGridEntry.App(app("collision"), collisionAfter), entries[0])
    }

    @Test
    fun hiddenAppsStayOutOfHomeAndUninstalledPackagesArePruned() {
        val first = app("first")
        val hidden = app("hidden")

        assertEquals(listOf(first), visibleHomeApps(listOf(first, hidden), setOf("hidden")))
        assertEquals(setOf("hidden"), retainInstalledHiddenPackages(setOf("hidden", "removed"), setOf("hidden", "first")))
    }

    @Test
    fun movingFolderUsesFirstFreeCellAndIgnoresItsOwnMembers() {
        val folder = HomeFolder("folder", "Folder", listOf("member"), page = 0, row = 0, col = 0)
        val placements = listOf(
            placement("member", 0, 0).copy(page = 2),
            placement("occupied", 0, 0).copy(page = 2)
        )

        assertEquals(0 to 1, firstFreeFolderCell(2, placements, emptyList(), folder))
    }

    private fun app(packageName: String) = AppInfo(packageName, packageName, null, null)

    private fun placement(packageName: String, row: Int, col: Int) =
        Placement(packageName, page = 1, row = row, col = col, zone = Zone.COLD, sessionSeed = 1L)
}
