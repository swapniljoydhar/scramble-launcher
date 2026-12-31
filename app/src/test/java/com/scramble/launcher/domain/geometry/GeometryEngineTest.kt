package com.scramble.launcher.domain.geometry

import com.scramble.launcher.domain.model.Placement
import com.scramble.launcher.domain.model.Zone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeometryEngineTest {

    @Test
    fun testComputeZonesRightHanded() {
        val metrics = GeometryEngine.ScreenMetrics(
            width = 1080,
            height = 2400,
            density = 3.0f,
            handedness = GeometryEngine.Handedness.RIGHT
        )

        val zones = GeometryEngine.computeZones(metrics)

        // HOT zone: bottom right
        assertEquals(540, zones.hot.left)
        assertEquals(2040, zones.hot.top)
        assertEquals(1080, zones.hot.right)
        assertEquals(2400, zones.hot.bottom)

        // WARM zone: middle
        assertEquals(0, zones.warm.left)
        assertEquals(1200, zones.warm.top)
        assertEquals(1080, zones.warm.right)
        assertEquals(2040, zones.warm.bottom)

        // COLD zone: top left
        assertEquals(0, zones.cold.left)
        assertEquals(0, zones.cold.top)
        assertEquals(540, zones.cold.right)
        assertEquals(1200, zones.cold.bottom)

        // Cell dimensions
        assertEquals(270, zones.cellWidth)
        assertEquals(240, zones.cellHeight)
    }

    @Test
    fun testComputeZonesLeftHanded() {
        val metrics = GeometryEngine.ScreenMetrics(
            width = 1080,
            height = 2400,
            density = 3.0f,
            handedness = GeometryEngine.Handedness.LEFT
        )

        val zones = GeometryEngine.computeZones(metrics)

        // HOT zone: bottom left
        assertEquals(0, zones.hot.left)
        assertEquals(2040, zones.hot.top)
        assertEquals(540, zones.hot.right)
        assertEquals(2400, zones.hot.bottom)

        // WARM zone: middle
        assertEquals(0, zones.warm.left)
        assertEquals(1200, zones.warm.top)
        assertEquals(1080, zones.warm.right)
        assertEquals(2040, zones.warm.bottom)

        // COLD zone: top right
        assertEquals(540, zones.cold.left)
        assertEquals(0, zones.cold.top)
        assertEquals(1080, zones.cold.right)
        assertEquals(1200, zones.cold.bottom)
    }

    @Test
    fun testGetZoneForPosition() {
        val metrics = GeometryEngine.ScreenMetrics(
            width = 1080,
            height = 2400,
            density = 3.0f,
            handedness = GeometryEngine.Handedness.RIGHT
        )
        val zones = GeometryEngine.computeZones(metrics)

        // Test HOT zone
        assertEquals(Zone.HOT, GeometryEngine.getZoneForPosition(800, 2200, zones))

        // Test WARM zone
        assertEquals(Zone.WARM, GeometryEngine.getZoneForPosition(500, 1500, zones))

        // Test COLD zone
        assertEquals(Zone.COLD, GeometryEngine.getZoneForPosition(200, 500, zones))
    }

    @Test
    fun testGeneratePlacements() {
        val apps = List(20) { "app$it" }
        val anchors = listOf("app0", "app1", "app2")
        val metrics = GeometryEngine.ScreenMetrics(
            width = 1080,
            height = 2400,
            density = 3.0f,
            handedness = GeometryEngine.Handedness.RIGHT
        )
        val zones = GeometryEngine.computeZones(metrics)
        val seed = 12345L

        val placements = GeometryEngine.generatePlacements(apps, anchors, zones, seed)

        // Should have placements for all apps
        assertEquals(20, placements.size)

        // Anchors should be in HOT zone on page 0
        anchors.forEach { anchor ->
            val placement = placements.find { it.packageName == anchor }
            assertTrue(placement != null)
            assertEquals(Zone.HOT, placement!!.zone)
            assertEquals(0, placement.page)
        }

        // Non-anchors should be in WARM or COLD
        apps.filter { it !in anchors }.forEach { app ->
            val placement = placements.find { it.packageName == app }
            assertTrue(placement != null)
            assertTrue(placement!!.zone == Zone.WARM || placement.zone == Zone.COLD)
        }

        // All placements should have the same session seed
        placements.forEach { assertEquals(seed, it.sessionSeed) }
    }

    @Test
    fun testFourAndFiveAnchorsHaveDistinctHotZoneCells() {
        val zones = GeometryEngine.computeZones(
            GeometryEngine.ScreenMetrics(1080, 2400, 3f, GeometryEngine.Handedness.RIGHT)
        )

        listOf(4, 5).forEach { count ->
            val anchors = List(count) { "anchor$it" }
            val placements = GeometryEngine.generatePlacements(anchors, anchors, zones, 7L)

            assertEquals(count, placements.map { it.row to it.col }.distinct().size)
            assertTrue(placements.all { it.page == 0 && it.zone == Zone.HOT })
        }
    }

    @Test
    fun testEveryFrictionAppGetsAHomePageSlot() {
        val apps = List(74) { "app$it" }
        val anchors = listOf("app0", "app1", "app2")
        val zones = GeometryEngine.computeZones(
            GeometryEngine.ScreenMetrics(1080, 2400, 3f, GeometryEngine.Handedness.RIGHT)
        )

        val placements = GeometryEngine.generatePlacements(apps, anchors, zones, 42L)

        assertEquals(apps.size, placements.map { it.packageName }.distinct().size)
        assertTrue(placements.filter { it.packageName !in anchors }.all { it.page >= 1 })
        assertTrue(placements.maxOf { it.page } >= 4)
    }

    @Test
    fun firstRunPlacesPinnedAppsFirstAndTheRestInFamiliarOrder() {
        val apps = List(45) { "app%02d".format(it) }
        val anchors = listOf("app05", "app02")

        val placements = GeometryEngine.generateFamiliarPlacements(apps, anchors, 99L)

        assertEquals(apps.size, placements.size)
        assertEquals(Placement("app05", 0, 0, 0, Zone.HOT, 99L), placements.first { it.packageName == "app05" })
        assertEquals(Placement("app02", 0, 0, 1, Zone.HOT, 99L), placements.first { it.packageName == "app02" })
        assertEquals(20, placements.count { it.page == 0 })
        assertEquals(20, placements.count { it.page == 1 })
        assertEquals(5, placements.count { it.page == 2 })

        val familiarFirstPage = placements.filter { it.page == 0 && it.zone != Zone.HOT }
            .sortedWith(compareBy({ it.row }, { it.col }))
            .map { it.packageName }
        assertEquals(apps.filterNot { it in anchors }.take(18), familiarFirstPage)
    }

    @Test
    fun testDeterministicPlacements() {
        val apps = List(20) { "app$it" }
        val anchors = listOf("app0", "app1", "app2")
        val metrics = GeometryEngine.ScreenMetrics(
            width = 1080,
            height = 2400,
            density = 3.0f,
            handedness = GeometryEngine.Handedness.RIGHT
        )
        val zones = GeometryEngine.computeZones(metrics)
        val seed = 12345L

        val placements1 = GeometryEngine.generatePlacements(apps, anchors, zones, seed)
        val placements2 = GeometryEngine.generatePlacements(apps, anchors, zones, seed)

        // Same seed should produce identical placements
        placements1.zip(placements2).forEach { (p1, p2) ->
            assertEquals(p1.packageName, p2.packageName)
            assertEquals(p1.page, p2.page)
            assertEquals(p1.row, p2.row)
            assertEquals(p1.col, p2.col)
            assertEquals(p1.zone, p2.zone)
        }
    }

    @Test
    fun testDifferentSeedsProduceDifferentPlacements() {
        val apps = List(20) { "app$it" }
        val anchors = listOf("app0", "app1", "app2")
        val metrics = GeometryEngine.ScreenMetrics(
            width = 1080,
            height = 2400,
            density = 3.0f,
            handedness = GeometryEngine.Handedness.RIGHT
        )
        val zones = GeometryEngine.computeZones(metrics)

        val placements1 = GeometryEngine.generatePlacements(apps, anchors, zones, 11111L)
        val placements2 = GeometryEngine.generatePlacements(apps, anchors, zones, 22222L)

        // Different seeds should produce different placements (with high probability)
        val different = placements1.zip(placements2).any { (p1, p2) ->
            p1.page != p2.page || p1.row != p2.row || p1.col != p2.col
        }
        assertTrue(different)
    }
}
