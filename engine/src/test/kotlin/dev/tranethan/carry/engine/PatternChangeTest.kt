package dev.tranethan.carry.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PatternChangeTest {
    private val times7 = Pattern.timesTwoDigits(7)

    private fun times(factor: Int, count: Int, millis: Long) = List(count) {
        Attempt(Problem(factor, Operation.MULTIPLICATION, 20 + it), millis / 2, millis)
    }

    private val history = (2..9).filter { it != 7 }.flatMap { times(it, 8, 4_000) } + times(7, 10, 6_000)

    private fun changes(before: Double, after: Double, games: Int): List<PatternChange> =
        (1L..150L).flatMap { seed ->
            val weak = Pattern.all.shuffled(Random(seed)).take(3)
            val player = SimulatedPlayer(seed, weak.associateWith { before })
            val history = player.firstGames(seed) + player.quickPlay(seed, games * 38)
            val picked = PatternRanker.rank(history).slow.take(3).map { it.pattern }
            if (picked.isEmpty()) return@flatMap emptyList()
            val game = SimulatedPlayer(seed + 5_000, weak.associateWith { after }).train(seed, picked, 38)
            PatternRanker.compare(history, game, picked)
        }

    private fun List<PatternChange>.shareFaster() = count { it.afterMillis < it.beforeMillis } / size.toDouble()
    private fun List<PatternChange>.shareSlower() = count { it.afterMillis > it.beforeMillis } / size.toDouble()

    @Test
    fun `a player who stays the same is rarely told they changed`() {
        for (slowness in listOf(0.3, 0.6)) for (games in listOf(0, 9)) {
            val changes = changes(slowness, slowness, games)
            val label = "$slowness after $games games"
            assertTrue("$label: ${changes.shareFaster()} faster", changes.shareFaster() <= 0.1)
            assertTrue("$label: ${changes.shareSlower()} slower", changes.shareSlower() <= 0.1)
        }
    }

    @Test
    fun `a player who fixes a weakness is usually told they are faster`() {
        for (games in listOf(0, 9)) {
            val share = changes(before = 0.6, after = 0.0, games).shareFaster()
            assertTrue("$share after $games games", share >= 0.9)
        }
    }

    @Test
    fun `the time after training is the time shown in the list from then on`() {
        val game = times(7, 6, 4_000)
        val change = PatternRanker.compare(history, game, listOf(times7)).single()
        val listed = PatternRanker.rank(history + game).let { it.slow + it.onPace }.single { it.pattern == times7 }
        assertEquals(listed.playerMillis, change.afterMillis, 0.001)
        assertEquals(listed.usualMillis, change.usualMillis, 0.001)
        assertTrue(change.afterMillis < change.beforeMillis)
    }

    @Test
    fun `without a change both times are the same`() {
        val change = PatternRanker.compare(history, times(7, 6, 6_000), listOf(times7)).single()
        assertEquals(change.beforeMillis, change.afterMillis, 0.0)
    }

    @Test
    fun `a pattern is left out when there is nothing to compare`() {
        assertTrue(PatternRanker.compare(history, times(3, 5, 4_000), listOf(times7)).isEmpty())
        assertTrue(PatternRanker.compare(emptyList(), history, listOf(times7)).isEmpty())
    }
}
