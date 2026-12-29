package dev.tranethan.carry.results

import dev.tranethan.carry.data.GameMode
import dev.tranethan.carry.engine.Attempt
import dev.tranethan.carry.engine.Operation
import dev.tranethan.carry.engine.Pattern
import dev.tranethan.carry.engine.PatternChange
import dev.tranethan.carry.engine.Problem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ResultsTest {
    private fun attempt(millis: Long, excluded: Boolean = false) =
        Attempt(Problem(7, Operation.MULTIPLICATION, 86), 500, millis, excluded = excluded)

    @Test
    fun `an excluded question scores but does not count towards the times`() {
        val results = Results(listOf(attempt(2_000), attempt(90_000, excluded = true), attempt(4_000)), null)
        assertEquals(3, results.score)
        assertEquals(3_000L, results.averageMillis)
        assertEquals(listOf(4_000L, 2_000L), results.slowestFirst.map { it.totalMillis })
    }

    @Test
    fun `a question the player was stuck on is listed, but is not solved`() {
        fun results(millis: Long) =
            Results(listOf(attempt(2_000), attempt(4_000), attempt(millis).copy(solved = false)), previousBest = 2)
        val stuck = results(9_000)
        assertEquals(2, stuck.score)
        assertFalse(stuck.isBest)
        assertEquals(3_000L, stuck.averageMillis)
        assertEquals(listOf(9_000L, 4_000L, 2_000L), stuck.slowestFirst.map { it.totalMillis })
        assertEquals(listOf(4_000L, 2_000L), results(2_500).slowestFirst.map { it.totalMillis })
    }

    @Test
    fun `every question is listed, slowest first`() {
        val results = Results(listOf(2L, 5, 3, 9, 1).map { attempt(it) }, null)
        assertEquals(listOf(9L, 5, 3, 2, 1), results.slowestFirst.map { it.totalMillis })
    }

    @Test
    fun `a past game leaves no question out, and puts paused ones last`() {
        val paused = attempt(90_000, excluded = true)
        val unsolved = attempt(300).copy(solved = false)
        val results = Results(listOf(attempt(2_000), paused, attempt(4_000), unsolved), null)
        assertEquals(listOf(attempt(4_000), attempt(2_000), unsolved, paused), results.everyQuestion)
    }

    @Test
    fun `there is no average without answers`() {
        assertNull(Results(emptyList(), null).averageMillis)
        assertNull(Results(listOf(attempt(5, excluded = true)), null).averageMillis)
    }

    @Test
    fun `the biggest gain is named, as it reads on screen`() {
        fun change(factor: Int, before: Double, after: Double) =
            PatternChange(Pattern.timesTwoDigits(factor), 4_000.0, before, after)
        fun gain(vararg changes: PatternChange) =
            Results(emptyList(), null, mode = GameMode.TRAINING, changes = changes.toList()).biggestGain
        val small = change(7, 6_100.0, 5_800.0)
        val big = change(8, 6_149.0, 5_151.0)
        assertEquals(big, gain(small, big, change(9, 5_000.0, 5_000.0)))
        assertEquals("6.1 s to 5.2 s", 900, big.gainMillis)
        assertNull(gain(change(7, 5_000.0, 5_000.0), change(8, 5_000.0, 5_600.0)))
        assertNull(gain())
    }

    @Test
    fun `only beating an earlier game is a best`() {
        val attempts = List(5) { attempt(2_000) }
        assertTrue(Results(attempts, previousBest = 4).isBest)
        assertFalse(Results(attempts, previousBest = 5).isBest)
        assertFalse(Results(attempts, previousBest = null).isBest)
    }
}
