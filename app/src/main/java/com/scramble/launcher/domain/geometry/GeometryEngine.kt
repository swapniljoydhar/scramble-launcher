package com.scramble.launcher.domain.geometry

import com.scramble.launcher.domain.model.Placement
import com.scramble.launcher.domain.model.Zone
import java.util.Random

object GeometryEngine {

    private const val HOT_HEIGHT_RATIO = 0.15f
    private const val WARM_HEIGHT_RATIO = 0.35f
    private const val ANCHOR_ROWS = 1
    private const val GRID_COLS = 4
    private const val GRID_ROWS = 5
    private const val CELLS_PER_PAGE = GRID_COLS * GRID_ROWS

    data class ZoneRects(
        val hot: Rect,
        val warm: Rect,
        val cold: Rect,
        val cellWidth: Int,
        val cellHeight: Int,
        val gridCols: Int,
        val gridRows: Int
    )

    data class Rect(
        val left: Int,
        val top: Int,
        val right: Int,
        val bottom: Int
    ) {
        fun contains(x: Int, y: Int): Boolean {
            return x >= left && x < right && y >= top && y < bottom
        }
    }

    data class ScreenMetrics(
        val width: Int,
        val height: Int,
        val density: Float,
        val handedness: Handedness,
        val insets: Insets = Insets()
    )

    data class Insets(
        val top: Int = 0,
        val bottom: Int = 0,
        val left: Int = 0,
        val right: Int = 0
    )

    enum class Handedness {
        LEFT, RIGHT
    }

    fun computeZones(metrics: ScreenMetrics): ZoneRects {
        val screenWidth = metrics.width
        val screenHeight = metrics.height
        val isLeftHanded = metrics.handedness == Handedness.LEFT

        // Account for insets
        val usableWidth = screenWidth - metrics.insets.left - metrics.insets.right
        val usableHeight = screenHeight - metrics.insets.top - metrics.insets.bottom
        val contentLeft = metrics.insets.left
        val contentTop = metrics.insets.top

        val hotHeight = (usableHeight * HOT_HEIGHT_RATIO).toInt()
        val warmHeight = (usableHeight * WARM_HEIGHT_RATIO).toInt()
        val coldHeight = usableHeight - hotHeight - warmHeight

        val cellWidth = usableWidth / GRID_COLS
        val cellHeight = coldHeight / GRID_ROWS

        // HOT zone: bottom strip, thumb side (half width)
        val hotLeft = if (isLeftHanded) contentLeft else contentLeft + usableWidth / 2
        val hotRight = if (isLeftHanded) contentLeft + usableWidth / 2 else contentLeft + usableWidth

        val hot = Rect(
            left = hotLeft,
            top = contentTop + usableHeight - hotHeight,
            right = hotRight,
            bottom = contentTop + usableHeight
        )

        // WARM zone: middle strip, full width
        val warm = Rect(
            left = contentLeft,
            top = contentTop + usableHeight - hotHeight - warmHeight,
            right = contentLeft + usableWidth,
            bottom = contentTop + usableHeight - hotHeight
        )

        // COLD zone: top strip + opposite side (thumb-unfriendly area)
        val coldLeft = if (isLeftHanded) contentLeft + usableWidth / 2 else contentLeft
        val coldRight = if (isLeftHanded) contentLeft + usableWidth else contentLeft + usableWidth / 2

        val cold = Rect(
            left = coldLeft,
            top = contentTop,
            right = coldRight,
            bottom = contentTop + coldHeight
        )

        return ZoneRects(hot, warm, cold, cellWidth, cellHeight, GRID_COLS, GRID_ROWS)
    }

    fun generatePlacements(
        apps: List<String>,
        anchors: List<String>,
        zones: ZoneRects,
        seed: Long
    ): List<Placement> {
        val random = Random(seed)
        val placements = mutableListOf<Placement>()
        val anchorPackages = anchors.toSet()

        // Place anchors in HOT zone
        val anchorApps = apps.filter { it in anchorPackages }
        val anchorPositions = generateAnchorPositions(zones.hot, anchorApps.size)
        for (i in anchorApps.indices) {
            val pos = anchorPositions[i]
            placements.add(Placement(
                packageName = anchorApps[i],
                page = 0,
                row = pos.row,
                col = pos.col,
                zone = Zone.HOT,
                sessionSeed = seed
            ))
        }

        // Remaining apps: filter out anchors
        val frictionApps = apps.filter { it !in anchorPackages }.shuffled(random)

        // Page 0 is the protected anchor/widget page. Give every other app a
        // real slot on pages 1..N; the old fixed cell lists silently discarded
        // everything after roughly 28 friction apps.
        val cells = (0 until GRID_ROWS).flatMap { row ->
            (0 until GRID_COLS).map { col -> GridCell(row, col) }
        }.shuffled(random)
        frictionApps.forEachIndexed { index, app ->
            val page = 1 + index / CELLS_PER_PAGE
            val cell = cells[index % CELLS_PER_PAGE]
            val zone = if (random.nextFloat() < 0.3f) Zone.WARM else Zone.COLD
            placements.add(Placement(
                packageName = app,
                page = page,
                row = cell.row,
                col = cell.col,
                zone = zone,
                sessionSeed = seed
            ))
        }

        return placements
    }

    /**
     * First-run home: show every installed app in a familiar alphabetical grid, with the
     * user's pinned apps in the first row. Later sessions use [generatePlacements] and
     * introduce the deliberate reshuffle.
     */
    fun generateFamiliarPlacements(
        apps: List<String>,
        anchors: List<String>,
        seed: Long
    ): List<Placement> {
        val installed = apps.toSet()
        val pinned = anchors.filter { it in installed }.distinct()
        val otherApps = apps.filterNot { it in pinned }
        val placements = mutableListOf<Placement>()

        pinned.forEachIndexed { index, packageName ->
            placements += Placement(
                packageName = packageName,
                page = 0,
                row = index / GRID_COLS,
                col = index % GRID_COLS,
                zone = Zone.HOT,
                sessionSeed = seed
            )
        }

        val pageZeroApps = otherApps.take((CELLS_PER_PAGE - pinned.size).coerceAtLeast(0))
        val occupied = pinned.indices.mapTo(mutableSetOf()) { it }
        val freePageZeroCells = (0 until CELLS_PER_PAGE).filterNot { it in occupied }
        pageZeroApps.forEachIndexed { index, packageName ->
            val cell = freePageZeroCells[index]
            placements += Placement(
                packageName = packageName,
                page = 0,
                row = cell / GRID_COLS,
                col = cell % GRID_COLS,
                zone = Zone.WARM,
                sessionSeed = seed
            )
        }

        otherApps.drop(pageZeroApps.size).forEachIndexed { index, packageName ->
            val pageIndex = index / CELLS_PER_PAGE
            val cell = index % CELLS_PER_PAGE
            placements += Placement(
                packageName = packageName,
                page = pageIndex + 1,
                row = cell / GRID_COLS,
                col = cell % GRID_COLS,
                zone = Zone.COLD,
                sessionSeed = seed
            )
        }
        return placements
    }

    private data class GridCell(val row: Int, val col: Int)

    private fun generateAnchorPositions(hotRect: Rect, count: Int): List<GridCell> {
        val cells = mutableListOf<GridCell>()
        if (count == 0) return cells

        // Spread anchors evenly across the available columns without integer-division collisions.
        for (i in 0 until count) {
            val col = i % GRID_COLS
            val row = i / GRID_COLS
            cells.add(GridCell(row = row, col = col))
        }
        return cells
    }

    fun getZoneForPosition(x: Int, y: Int, zones: ZoneRects): Zone {
        return when {
            zones.hot.contains(x, y) -> Zone.HOT
            zones.warm.contains(x, y) -> Zone.WARM
            else -> Zone.COLD
        }
    }
}
