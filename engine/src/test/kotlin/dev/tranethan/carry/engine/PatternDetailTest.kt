package dev.tranethan.carry.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PatternDetailTest {
    private val times7 = Pattern.timesTwoDigits(7)
    private val carry = Pattern.multiplyingWithCarry

    private fun attempt(factor: Int, other: Int, millis: Long) =
        Attempt(Problem(factor, Operation.MULTIPLICATION, other), millis * 3 / 4, millis)

    private val others = (2..9).filter { it != 7 }.flatMap { factor -> (20..27).map { attempt(factor, it, 4_000) } }
    private val withCarry = listOf(86, 68, 47, 59, 86, 78)
    private val withoutCarry = listOf(51, 21, 31, 41, 61, 71)

    private fun explain(history: List<Attempt>, pattern: Pattern) =
        PatternRanker.explain(history, listOf(pattern)).singleOrNull()

    @Test
    fun `carrying is named when only the problems with a carry are slow`() {
        val history = others + withCarry.map { attempt(7, it, 8_000) } + withoutCarry.map { attempt(7, it, 4_000) }
        val detail = explain(history, times7)!!
        val cause = detail.cause!!
        assertEquals(carry, cause.pattern)
        assertEquals(4_000.0, cause.withoutMillis, 1.0)
        assertTrue(detail.score.playerMillis in cause.withoutMillis..cause.withMillis)
        assertEquals(PatternRanker.rank(history).slow.first(), detail.score)
        assertEquals(0.75, detail.firstDigitMillis / detail.score.playerMillis, 0.001)
    }

    @Test
    fun `no cause is named when all its problems are equally slow`() {
        val history = others + (withCarry + withoutCarry).map { attempt(7, it, 7_000) }
        assertNull(explain(history, times7)!!.cause)
    }

    @Test
    fun `each problem is listed once, slowest first`() {
        val history = others + attempt(7, 86, 9_000) + attempt(7, 86, 7_000) +
            withoutCarry.mapIndexed { index, other -> attempt(7, other, 5_000L + index) } + attempt(7, 47, 6_000)
        val problems = explain(history, times7)!!.problems
        assertEquals(listOf(86, 47) + withoutCarry.reversed(), problems.map { it.problem.right })
        assertEquals(8_000.0, problems.first().millis, 0.001)
        assertEquals(4_000.0, problems.first().usualMillis, 1.0)
    }

    @Test
    fun `a pattern that cannot be ranked has no detail`() {
        assertNull(explain(others + List(7) { attempt(7, 86, 6_000) }, times7))
    }

    private fun causesNamed(vararg extra: Pair<Pattern, Double>): List<Pattern?> = (1L..150L).map { seed ->
        val weak = Pattern.timesTwoDigits(3 + (seed % 7).toInt())
        val player = SimulatedPlayer(seed, mapOf(weak to 0.4, *extra))
        explain(player.firstGames(seed) + player.quickPlay(seed, 400), weak)!!.cause?.pattern
    }

    @Test
    fun `a cause is found when there is one and rarely invented`() {
        val invented = causesNamed().count { it != null }
        assertTrue("$invented of 150 invented", invented <= 8)
        val found = causesNamed(carry to 0.6).count { it == carry }
        assertTrue("$found of 150 found", found >= 75)
    }
}
