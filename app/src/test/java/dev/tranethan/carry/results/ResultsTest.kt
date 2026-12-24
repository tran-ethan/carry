package dev.tranethan.carry.results

import dev.tranethan.carry.engine.Attempt
import dev.tranethan.carry.engine.Operation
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
        assertEquals(listOf(4_000L, 2_000L), results.slowest.map { it.totalMillis })
    }

    @Test
    fun `the three slowest are listed, slowest first`() {
        val results = Results(listOf(2L, 5, 3, 9, 1).map { attempt(it) }, null)
        assertEquals(listOf(9L, 5, 3), results.slowest.map { it.totalMillis })
    }

    @Test
    fun `there is no average without answers`() {
        assertNull(Results(emptyList(), null).averageMillis)
        assertNull(Results(listOf(attempt(5, excluded = true)), null).averageMillis)
    }

    @Test
    fun `only beating an earlier game is a best`() {
        val attempts = List(5) { attempt(2_000) }
        assertTrue(Results(attempts, previousBest = 4).isBest)
        assertFalse(Results(attempts, previousBest = 5).isBest)
        assertFalse(Results(attempts, previousBest = null).isBest)
    }
}
