package dev.tranethan.carry.engine

import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.stream.LongStream

class PlantedWeaknessTest {
    private val players = 100L

    private fun reports(
        weaknesses: Map<Pattern, Double> = emptyMap(),
        play: (SimulatedPlayer, Long) -> List<Attempt>,
    ): List<PatternReport> = LongStream.rangeClosed(1, players).parallel().mapToObj { seed ->
        PatternRanker.rank(play(SimulatedPlayer(seed, weaknesses), seed))
    }.toList()

    private fun PatternReport.top(count: Int) =
        (slow + onPace).sortedByDescending { it.slowdown }.take(count).map { it.pattern }

    @Test
    fun `the first games put a planted weakness in the top three`() {
        val rates = Pattern.all.associateWith { weak ->
            reports(mapOf(weak to 0.6)) { player, seed -> player.firstGames(seed) }
                .count { weak in it.top(3) } / players.toDouble()
        }
        assertTrue("$rates", rates.values.average() >= 0.95)
        assertTrue("$rates", rates.values.min() >= 0.85)
    }

    @Test
    fun `ten more games flag a planted weakness as slow`() {
        val rates = Pattern.all.associateWith { weak ->
            reports(mapOf(weak to 0.6)) { player, seed -> player.firstGames(seed) + player.quickPlay(seed, 380) }
                .count { report -> report.slow.any { it.pattern == weak } } / players.toDouble()
        }
        assertTrue("$rates", rates.values.average() >= 0.95)
        assertTrue("$rates", rates.values.min() >= 0.85)
    }

    @Test
    fun `an evenly paced player is rarely given a weakness`() {
        val firstGames = reports { player, seed -> player.firstGames(seed) }
        val regular = reports { player, seed -> player.quickPlay(seed, 50 * 38) }
        assertTrue(firstGames.count { it.slow.isEmpty() } >= 0.85 * players)
        assertTrue(regular.count { it.slow.isEmpty() } >= 0.9 * players)
    }
}
