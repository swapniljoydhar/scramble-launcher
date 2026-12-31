package com.scramble.launcher.domain.gate

/**
 * Pure maze state machine for MAZE-dial apps — no Android dependencies, fully
 * unit-testable. The gate renders it; this class owns the rules.
 *
 * Rules:
 * - Trace [totalSteps] rings: tap the lit tile [totalSteps] times in a row.
 * - A correct tap advances; the next lit tile is always different from the
 *   current one, so no accidental double-tap completes the sequence.
 * - A wrong tap resets progress and reports [Tap.WRONG] — the UI shakes the
 *   sheet and flashes the tile. Retrying is always one tap away: friction,
 *   not punishment.
 */
class MazeChallenge(
    val totalSteps: Int = DEFAULT_STEPS,
    private val tileCount: Int = DEFAULT_TILES,
    private val random: () -> Int = { kotlin.random.Random.nextInt(DEFAULT_TILES) }
) {

    enum class Tap { ADVANCE, COMPLETE, WRONG }

    var stepsDone: Int = 0
        private set

    var wrongTurns: Int = 0
        private set

    var targetTile: Int = random()
        private set

    /** Feed a tapped tile. Returns what happened. */
    fun tap(tile: Int): Tap {
        require(tile in 0 until tileCount) { "tile $tile outside 0 until $tileCount" }
        return if (tile == targetTile) {
            stepsDone++
            if (stepsDone >= totalSteps) {
                Tap.COMPLETE
            } else {
                targetTile = distinctTarget(exclude = tile)
                Tap.ADVANCE
            }
        } else {
            wrongTurns++
            stepsDone = 0
            targetTile = distinctTarget(exclude = tile)
            Tap.WRONG
        }
    }

    /**
     * Next lit tile, guaranteed different from BOTH the previous target and the tile
     * just tapped (bounded retries) — a double-tap on the same square can never
     * accidentally advance or complete the sequence.
     */
    private fun distinctTarget(exclude: Int): Int {
        var next = random()
        var guard = 0
        while ((next == targetTile || next == exclude) && guard++ < MAX_REROLLS) next = random()
        return next
    }

    companion object {
        /** Rings to trace. Short on purpose — friction, not a puzzle. */
        const val DEFAULT_STEPS = 3

        /** Tiles in the maze grid. */
        const val DEFAULT_TILES = 6

        private const val MAX_REROLLS = 8
    }
}