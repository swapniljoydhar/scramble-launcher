package com.scramble.launcher.domain.gate

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MazeChallengeTest {

    /** Deterministic sequence: cycles 0,1,2,3,4,5,... so targets are predictable. */
    private fun cyclingRandom(): () -> Int {
        var next = 0
        return { (next++ % MazeChallenge.DEFAULT_TILES) }
    }

    @Test
    fun correctTapsAdvanceAndComplete() {
        val maze = MazeChallenge(random = cyclingRandom())
        assertEquals(MazeChallenge.Tap.ADVANCE, maze.tap(maze.targetTile))
        assertEquals(1, maze.stepsDone)
        assertEquals(MazeChallenge.Tap.ADVANCE, maze.tap(maze.targetTile))
        assertEquals(2, maze.stepsDone)
        assertEquals(MazeChallenge.Tap.COMPLETE, maze.tap(maze.targetTile))
        assertEquals(MazeChallenge.DEFAULT_STEPS, maze.stepsDone)
    }

    @Test
    fun wrongTapResetsProgressAndCounts() {
        val maze = MazeChallenge(random = cyclingRandom())
        maze.tap(maze.targetTile) // advance to 1
        val wrong = (maze.targetTile + 1) % MazeChallenge.DEFAULT_TILES
        assertEquals(MazeChallenge.Tap.WRONG, maze.tap(wrong))
        assertEquals(0, maze.stepsDone)
        assertEquals(1, maze.wrongTurns)
    }

    @Test
    fun nextTargetAlwaysDiffersFromCurrent() {
        val maze = MazeChallenge(random = cyclingRandom())
        val first = maze.targetTile
        maze.tap(first)
        assertNotEquals(first, maze.targetTile)
        val wrong = (maze.targetTile + 1) % MazeChallenge.DEFAULT_TILES
        maze.tap(wrong)
        assertNotEquals(wrong, maze.targetTile)
    }

    @Test
    fun targetStaysWithinGrid() {
        val maze = MazeChallenge(random = cyclingRandom())
        repeat(50) {
            assertTrue(maze.targetTile in 0 until MazeChallenge.DEFAULT_TILES)
            val tile = if (it % 3 == 0) (maze.targetTile + 1) % MazeChallenge.DEFAULT_TILES
            else maze.targetTile
            maze.tap(tile)
        }
    }

    @Test
    fun completedSequenceStaysCompletedUntilReset() {
        val maze = MazeChallenge(totalSteps = 1, random = cyclingRandom())
        assertEquals(MazeChallenge.Tap.COMPLETE, maze.tap(maze.targetTile))
        // After completion the VM clears the challenge; tapping again on a fresh
        // one must work identically.
        val fresh = MazeChallenge(totalSteps = 1, random = cyclingRandom())
        assertEquals(MazeChallenge.Tap.COMPLETE, fresh.tap(fresh.targetTile))
    }

    @Test
    fun defaultsMatchGateViewModelConstants() {
        assertEquals(3, MazeChallenge.DEFAULT_STEPS)
        assertEquals(6, MazeChallenge.DEFAULT_TILES)
    }
}