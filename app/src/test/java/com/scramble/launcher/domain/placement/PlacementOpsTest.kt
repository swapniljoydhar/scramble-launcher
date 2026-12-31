package com.scramble.launcher.domain.placement

import com.scramble.launcher.domain.model.HomeFolder
import com.scramble.launcher.domain.model.Placement
import com.scramble.launcher.domain.model.Zone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class PlacementOpsTest {

    private fun placement(
        pkg: String,
        page: Int = 1,
        row: Int = 0,
        col: Int = 0,
        zone: Zone = Zone.COLD,
        seed: Long = 7L
    ) = Placement(pkg, page, row, col, zone, seed)

    private fun folder(
        id: String = "f1",
        page: Int = 1,
        row: Int = 0,
        col: Int = 0,
        pkgs: List<String> = emptyList()
    ) = HomeFolder(id = id, name = "Folder", packageNames = pkgs, page = page, row = row, col = col)

    // --- swap ---

    @Test
    fun swapExchangesPositionsOnSamePage() {
        val a = placement("a", row = 0, col = 1)
        val b = placement("b", row = 2, col = 3)
        val result = PlacementOps.swap(listOf(a, b), "a", "b")
        assertEquals(placement("a", row = 2, col = 3), result.first { it.packageName == "a" })
        assertEquals(placement("b", row = 0, col = 1), result.first { it.packageName == "b" })
    }

    @Test
    fun swapAcrossPagesIsANoOp() {
        val list = listOf(placement("a", page = 1), placement("b", page = 2))
        assertSame(list, PlacementOps.swap(list, "a", "b"))
    }

    @Test
    fun swapWithMissingAppIsANoOp() {
        val list = listOf(placement("a"))
        assertSame(list, PlacementOps.swap(list, "a", "ghost"))
    }

    // --- moveToCell ---

    @Test
    fun moveToEmptyCellUpdatesPlacement() {
        val a = placement("a", page = 1, row = 0, col = 0)
        val result = PlacementOps.moveToCell(listOf(a), emptyList(), "a", 1, 3, 2)
        assertEquals(listOf(placement("a", page = 1, row = 3, col = 2)), result)
    }

    @Test
    fun moveToCellOnAnotherPageIsAllowed() {
        val a = placement("a", page = 1, row = 0, col = 0)
        val result = PlacementOps.moveToCell(listOf(a), emptyList(), "a", 2, 1, 1)
        assertEquals(listOf(placement("a", page = 2, row = 1, col = 1)), result)
    }

    @Test
    fun moveToCellTakenByAnotherAppReturnsNull() {
        val a = placement("a", row = 0, col = 0)
        val b = placement("b", row = 1, col = 1)
        assertNull(PlacementOps.moveToCell(listOf(a, b), emptyList(), "a", 1, 1, 1))
    }

    @Test
    fun moveToCellTakenByFolderReturnsNull() {
        val a = placement("a", row = 0, col = 0)
        assertNull(
            PlacementOps.moveToCell(
                listOf(a), listOf(folder(row = 1, col = 1, pkgs = listOf("x", "y"))), "a", 1, 1, 1
            )
        )
    }

    @Test
    fun moveToSameCellReturnsNull() {
        val a = placement("a", row = 2, col = 2)
        assertNull(PlacementOps.moveToCell(listOf(a), emptyList(), "a", 1, 2, 2))
    }

    @Test
    fun moveToCellWithMissingAppReturnsNull() {
        assertNull(PlacementOps.moveToCell(emptyList(), emptyList(), "ghost", 1, 0, 0))
    }

    // --- releaseFolderMembers ---

    @Test
    fun releaseFolderMembersClaimFreeCellsOnFolderPage() {
        val f = folder(id = "f1", page = 1, row = 0, col = 0, pkgs = listOf("a", "b"))
        val a = placement("a", page = 1, row = 0, col = 0, zone = Zone.WARM)
        val b = placement("b", page = 1, row = 0, col = 1)
        val other = placement("other", page = 1, row = 4, col = 3)
        val released = PlacementOps.releaseFolderMembers(
            listOf(a, b, other), listOf(f), f, listOf("a", "b"), sessionSeed = 9L
        )
        // "other" keeps its cell (19). The deleted folder's own cell is free, so members claim
        // the lowest free cells in home-list order: a -> 0 (keeping WARM), b -> 1.
        assertEquals(
            listOf(
                placement("a", page = 1, row = 0, col = 0, zone = Zone.WARM, seed = 9L),
                placement("b", page = 1, row = 0, col = 1, zone = Zone.COLD, seed = 9L)
            ),
            released
        )
    }

    @Test
    fun releaseFolderMembersReturnToPageZero() {
        // The regression test: a folder on the FIRST page (page 0) must release its
        // members back onto page 0. The old scan started at max(1, page), which sent
        // them to a later page and stranded anchors there permanently.
        val f = folder(id = "f1", page = 0, row = 0, col = 1, pkgs = listOf("a", "b"))
        val a = placement("a", page = 0, row = 0, col = 0, zone = Zone.HOT)
        val b = placement("b", page = 0, row = 0, col = 1, zone = Zone.HOT)
        val other = placement("other", page = 0, row = 4, col = 0)
        val released = PlacementOps.releaseFolderMembers(
            listOf(a, b, other), listOf(f), f, listOf("a", "b"), sessionSeed = 7L
        )
        // Page 0's members rows and the deleted folder's cell are free: a -> cell 0,
        // b -> cell 1, both keeping their HOT anchor zone. "other" is untouched.
        assertEquals(
            listOf(
                placement("a", page = 0, row = 0, col = 0, zone = Zone.HOT, seed = 7L),
                placement("b", page = 0, row = 0, col = 1, zone = Zone.HOT, seed = 7L)
            ),
            released
        )
    }

    @Test
    fun releaseFolderMembersSkipFullPages() {
        val f = folder(id = "f1", page = 1, row = 0, col = 0, pkgs = listOf("a"))
        // Page 1 is completely filled with non-member apps, so the member must spill to page 2.
        val filled = (0 until 20).map { cell -> placement("p$cell", page = 1, row = cell / 4, col = cell % 4) }
        val member = placement("a", page = 1, row = 3, col = 3)
        val released = PlacementOps.releaseFolderMembers(
            filled + member, listOf(f), f, listOf("a"), sessionSeed = 3L
        )
        assertEquals(placement("a", page = 2, row = 0, col = 0, seed = 3L), released.single())
    }

    @Test
    fun releaseFolderMembersRespectOtherFolderCells() {
        val f = folder(id = "f1", page = 1, row = 0, col = 0, pkgs = listOf("a"))
        val g = folder(id = "g1", page = 1, row = 0, col = 1, pkgs = listOf("c", "d"))
        val occupiedCell = placement("other", page = 1, row = 0, col = 0)
        val member = placement("a", page = 1, row = 2, col = 2)
        val released = PlacementOps.releaseFolderMembers(
            listOf(occupiedCell, member), listOf(f, g), f, listOf("a"), sessionSeed = 1L
        )
        // Cells 0 (a non-member app) and 1 (folder g) are taken; the member claims cell 2.
        assertEquals(placement("a", page = 1, row = 0, col = 2, seed = 1L), released.single())
    }

    // --- repinStrandedAnchors ---

    @Test
    fun repinStrandedAnchorsMoveThemToFirstFreeCellsOnPageZero() {
        val strandedA = placement("a", page = 6, row = 0, col = 0, zone = Zone.HOT)
        val strandedB = placement("b", page = 6, row = 0, col = 1, zone = Zone.HOT)
        val other = placement("other", page = 0, row = 0, col = 0)
        val folder = folder(id = "f1", page = 0, row = 4, col = 3, pkgs = listOf("x"))
        val result = PlacementOps.repinStrandedAnchors(
            listOf(other, strandedA, strandedB), listOf(folder), listOf("a", "b"), sessionSeed = 11L
        )
        // Page 0: cell 0 is "other", cell 19 is the folder -> anchors take 1 and 2 in HOT.
        assertEquals(
            placement("a", page = 0, row = 0, col = 1, zone = Zone.HOT, seed = 11L),
            result.first { it.packageName == "a" }
        )
        assertEquals(
            placement("b", page = 0, row = 0, col = 2, zone = Zone.HOT, seed = 11L),
            result.first { it.packageName == "b" }
        )
        assertEquals(other, result.first { it.packageName == "other" })
    }

    @Test
    fun repinStrandedAnchorsNoOpWhenAnchorsAlreadyOnPageZero() {
        val a = placement("a", page = 0, row = 0, col = 0, zone = Zone.HOT)
        val result = PlacementOps.repinStrandedAnchors(
            listOf(a), emptyList(), listOf("a"), sessionSeed = 1L
        )
        assertEquals(listOf(a), result)
    }

    @Test
    fun repinAnchorAlreadyOnPageZeroIntoHotZone() {
        val other = placement("other", page = 0, row = 0, col = 0, zone = Zone.WARM)
        val anchor = placement("anchor", page = 0, row = 0, col = 1, zone = Zone.WARM)

        val result = PlacementOps.repinStrandedAnchors(
            listOf(other, anchor), emptyList(), listOf("anchor"), sessionSeed = 7L
        )

        assertEquals(other, result.first { it.packageName == "other" })
        assertEquals(
            placement("anchor", page = 0, row = 0, col = 1, zone = Zone.HOT, seed = 7L),
            result.first { it.packageName == "anchor" }
        )
    }

    // --- fillMissingPlacements ---

    @Test
    fun fillMissingPlacesSortedMissingIntoFirstFreeCells() {
        val existing = listOf(placement("a", page = 1, row = 0, col = 0))
        val added = PlacementOps.fillMissingPlacements(listOf("b", "c"), existing, emptyList(), sessionSeed = 5L)
        assertEquals(2, added.size)
        assertEquals(placement("b", page = 1, row = 0, col = 1, seed = 5L), added[0])
        assertEquals(placement("c", page = 1, row = 0, col = 2, seed = 5L), added[1])
    }

    @Test
    fun fillMissingSpawnsNewPageWhenExistingPagesFull() {
        val full = (0 until 20).map { cell -> placement("p$cell", page = 1, row = cell / 4, col = cell % 4) }
        val added = PlacementOps.fillMissingPlacements(listOf("new"), full, emptyList(), sessionSeed = 2L)
        assertEquals(1, added.size)
        assertEquals(2, added.single().page)
    }

    @Test
    fun fillMissingAvoidsFolderCells() {
        val f = folder(id = "f1", page = 1, row = 0, col = 1, pkgs = listOf("x", "y"))
        val added = PlacementOps.fillMissingPlacements(listOf("new"), emptyList(), listOf(f), sessionSeed = 2L)
        // Cell 0 is free; cell 1 belongs to the folder. First free cell must be 0.
        assertEquals(0, added.single().col)
    }

    @Test
    fun fillMissingReturnsEmptyWhenNothingMissing() {
        val result = PlacementOps.fillMissingPlacements(
            emptyList(), listOf(placement("a")), emptyList(), sessionSeed = 1L
        )
        assertTrue(result.isEmpty())
    }

    // --- preserveAnchorPositions ---

    @Test
    fun anchorsKeepPreviousCellWithNewSeed() {
        val generated = listOf(placement("anchor", page = 1, row = 3, col = 2, seed = 99L))
        val previous = mapOf("anchor" to placement("anchor", page = 1, row = 0, col = 1, zone = Zone.HOT, seed = 1L))
        val result = PlacementOps.preserveAnchorPositions(generated, setOf("anchor"), previous, sessionSeed = 99L)
        assertEquals(placement("anchor", page = 1, row = 0, col = 1, zone = Zone.HOT, seed = 99L), result.single())
    }

    @Test
    fun nonAnchorsTakeGeneratedPosition() {
        val generated = listOf(placement("free", page = 2, row = 1, col = 1, seed = 99L))
        val previous = mapOf("free" to placement("free", page = 1, row = 0, col = 0, seed = 1L))
        val result = PlacementOps.preserveAnchorPositions(generated, emptySet(), previous, sessionSeed = 99L)
        assertEquals(generated, result)
    }
}
