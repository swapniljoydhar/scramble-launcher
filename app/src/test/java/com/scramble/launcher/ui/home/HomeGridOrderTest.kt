package com.scramble.launcher.ui.home

import com.scramble.launcher.domain.model.AppInfo
import com.scramble.launcher.domain.model.HomeFolder
import com.scramble.launcher.domain.model.Placement
import com.scramble.launcher.domain.model.Zone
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

        assertEquals(
            listOf(HomeGridEntry.App(first, placement("first", 0, 0)), HomeGridEntry.Folder(folder), HomeGridEntry.App(last, placement("last", 0, 2))),
            entries
        )
    }

    private fun app(packageName: String) = AppInfo(packageName, packageName, null, null)

    private fun placement(packageName: String, row: Int, col: Int) =
        Placement(packageName, page = 1, row = row, col = col, zone = Zone.COLD, sessionSeed = 1L)
}
