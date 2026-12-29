package dev.tranethan.carry.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class PatternRankerTest {
    private val times7 = Pattern.timesTwoDigits(7)

    private fun attempt(problem: Problem, millis: Long, excluded: Boolean = false) =
        Attempt(problem, firstDigitMillis = millis, totalMillis = millis, excluded = excluded)

    private fun times(factor: Int, count: Int, millis: Long, excluded: Boolean = false) =
        List(count) { attempt(Problem(factor, Operation.MULTIPLICATION, 20 + it), millis, excluded) }

    private val steady = (2..9).filter { it != 7 }.flatMap { times(it, 8, 4_000) }

    private fun PatternReport.score(pattern: Pattern) = (slow + onPace).single { it.pattern == pattern }

    @Test
    fun `empty history ranks nothing`() {
        val report = PatternRanker.rank(emptyList())
        assertTrue(report.slow.isEmpty() && report.onPace.isEmpty())
        assertEquals(Pattern.all, report.needsMore)
    }

    @Test
    fun `slowdown follows the formula`() {
        val score = PatternRanker.rank(steady + times(7, 8, 6_000)).score(times7)
        assertEquals(4_000.0, score.usualMillis, 1.0)
        // Slightly under 1.5^(8/13) - 1 = 0.283, because older attempts weigh less.
        assertEquals(0.275, score.slowdown, 0.01)
    }

    @Test
    fun `common and rare patterns that are equally slow score alike`() {
        fun shown(pattern: Pattern) = (1L..50L).map { seed ->
            val history = SimulatedPlayer(seed, mapOf(pattern to 0.5)).quickPlay(seed, 50 * 38)
            PatternRanker.rank(history).score(pattern).slowdown
        }.average()
        assertEquals(0.40, shown(times7), 0.04)
        assertEquals(0.40, shown(Pattern.subtractingWithBorrow), 0.04)
        assertEquals(0.40, shown(Pattern.addingWithCarry), 0.04)
    }

    @Test
    fun `a pattern with nothing to compare it with is not ranked`() {
        assertTrue(times7 in PatternRanker.rank(times(7, 30, 9_000)).needsMore)
    }

    @Test
    fun `a pattern needs 8 attempts that count`() {
        assertTrue(times7 in PatternRanker.rank(steady + times(7, 7, 9_000)).needsMore)
        val withExcluded = steady + times(7, 7, 9_000) + times(7, 5, 9_000, excluded = true)
        assertTrue(times7 in PatternRanker.rank(withExcluded).needsMore)
        assertEquals(times7, PatternRanker.rank(steady + times(7, 8, 9_000)).slow.first().pattern)
    }

    private fun outOfTime(factor: Int, millis: Long, count: Int = 1) =
        times(factor, count, millis).map { it.copy(solved = false) }

    @Test
    fun `being stuck when time runs out makes a pattern slower, up to a limit`() {
        val history = steady + times(7, 8, 6_000)
        fun slowdown(millis: Long) = PatternRanker.rank(history + outOfTime(7, millis)).score(times7).slowdown
        val before = PatternRanker.rank(history).score(times7).slowdown
        assertTrue(slowdown(12_000) > before + 0.03)
        assertTrue(slowdown(18_000) > slowdown(12_000))
        assertEquals(slowdown(18_000), slowdown(100_000), 0.001)
    }

    @Test
    fun `time running out early says nothing about a pattern`() {
        val history = steady + times(7, 8, 6_000)
        val report = PatternRanker.rank(history)
        assertEquals(report, PatternRanker.rank(history + outOfTime(7, 500)))
        assertEquals("slower than usual, but not for this pattern", report, PatternRanker.rank(history + outOfTime(7, 5_000)))
    }

    @Test
    fun `an unsolved question is not an answer and does not change the usual time`() {
        assertTrue(times7 in PatternRanker.rank(steady + times(7, 7, 9_000) + outOfTime(7, 9_000, count = 5)).needsMore)
        val stuckElsewhere = steady + times(7, 8, 6_000) + outOfTime(8, 11_000, count = 5)
        assertEquals(4_000.0, PatternRanker.rank(stuckElsewhere).score(times7).usualMillis, 1.0)
    }

    @Test
    fun `one long distraction does not make a pattern slow`() {
        val report = PatternRanker.rank(steady + times(7, 9, 4_000) + times(7, 1, 90_000))
        assertTrue(report.slow.isEmpty())
        assertEquals(0.0, report.score(times7).slowdown, 0.001)
    }

    @Test
    fun `a consistently very slow pattern is not mistaken for outliers`() {
        assertEquals(times7, PatternRanker.rank(steady + times(7, 10, 16_000)).slow.first().pattern)
    }

    @Test
    fun `a pattern split between very fast and very slow keeps a score`() {
        val score = PatternRanker.rank(steady + times(7, 4, 2_000) + times(7, 4, 30_000)).score(times7)
        assertEquals(4_000.0, score.usualMillis, 1.0)
        assertTrue("${score.slowdown}", score.slowdown.isFinite())
    }

    @Test
    fun `a usual time split between very fast and very slow keeps a score`() {
        val others = times(3, 4, 2_000) + times(4, 4, 30_000)
        val score = PatternRanker.rank(others + times(7, 8, 4_000)).score(times7)
        assertEquals(2_000.0, score.usualMillis, 1.0)
        assertTrue("${score.slowdown}", score.slowdown.isFinite())
    }

    @Test
    fun `recent attempts count for more`() {
        val mixed = times(7, 20, 6_000) to times(7, 20, 4_200)
        val improved = PatternRanker.rank(steady + mixed.first + mixed.second).score(times7)
        val worsened = PatternRanker.rank(steady + mixed.second + mixed.first).score(times7)
        assertTrue(improved.slowdown < worsened.slowdown)
    }

    @Test
    fun `large numbers are not ranked slow for being large`() {
        val history = SimulatedPlayer(seed = 3).quickPlay(seed = 3, questions = 800)
        val report = PatternRanker.rank(history)
        val slowestByTime = (report.slow + report.onPace).maxBy { it.usualMillis }
        assertTrue(slowestByTime.usualMillis > 2 * (report.slow + report.onPace).minOf { it.usualMillis })
        assertFalse(slowestByTime.pattern in report.slow.map { it.pattern })
    }

    @Test
    fun `getting faster overall does not make old attempts look slow`() {
        val flagged = (1L..100L).sumOf { seed ->
            val player = SimulatedPlayer(seed, improvementPerQuestion = 0.0004)
            PatternRanker.rank(player.quickPlay(seed, 2_000)).slow.size
        }
        assertTrue("$flagged patterns invented over 100 players", flagged <= 20)
    }

    @Test
    fun `heavy training on a pattern does not hide it`() {
        val slowdowns = (1L..50L).map { seed ->
            val player = SimulatedPlayer(seed, mapOf(times7 to 0.5))
            val history = player.quickPlay(seed, 400) + player.train(seed, listOf(times7), 400)
            PatternRanker.rank(history).score(times7).slowdown
        }
        assertEquals(0.42, slowdowns.average(), 0.08)
    }

    @Test
    fun `a trained pattern stops being slow once it is fixed`() {
        val stillSlow = (1L..50L).count { seed ->
            val before = SimulatedPlayer(seed, mapOf(times7 to 0.5)).quickPlay(seed, 600)
            val after = SimulatedPlayer(seed + 1000).train(seed, listOf(times7), 200)
            PatternRanker.rank(before + after).slow.any { it.pattern == times7 }
        }
        assertTrue("$stillSlow of 50 still slow", stillSlow <= 5)
    }

    @Test
    fun `player time and usual time agree with the slowdown`() {
        val history = SimulatedPlayer(5, mapOf(times7 to 0.5)).calibrate(5)
        val report = PatternRanker.rank(history)
        for (score in report.slow + report.onPace) {
            assertTrue(abs(score.playerMillis / score.usualMillis - 1 - score.slowdown) < 1e-9)
        }
        assertEquals(Pattern.all.size, report.slow.size + report.onPace.size + report.needsMore.size)
    }
}
