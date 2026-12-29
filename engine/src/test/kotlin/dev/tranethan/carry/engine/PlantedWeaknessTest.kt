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
    fun `calibration puts a planted weakness in the top three`() {
        val rates = Pattern.all.associateWith { weak ->
            reports(mapOf(weak to 0.6)) { player, seed -> player.calibrate(seed) }
                .count { weak in it.top(3) } / players.toDouble()
        }
        assertTrue("$rates", rates.values.average() >= 0.95)
        assertTrue("$rates", rates.values.min() >= 0.85)
    }

    @Test
    fun `calibration plus ten games flags a planted weakness as slow`() {
        val rates = Pattern.all.associateWith { weak ->
            reports(mapOf(weak to 0.6)) { player, seed -> player.calibrate(seed) + player.quickPlay(seed, 380) }
                .count { report -> report.slow.any { it.pattern == weak } } / players.toDouble()
        }
        assertTrue("$rates", rates.values.average() >= 0.95)
        assertTrue("$rates", rates.values.min() >= 0.85)
    }

    @Test
    fun `an evenly paced player is rarely given a weakness`() {
        val calibrated = reports { player, seed -> player.calibrate(seed) }
        val regular = reports { player, seed -> player.quickPlay(seed, 50 * 38) }
        assertTrue(calibrated.count { it.slow.isEmpty() } >= 0.85 * players)
        val againstTheClock = reports { player, seed -> player.quickPlayGames(seed, 25) }
        assertTrue(regular.count { it.slow.isEmpty() } >= 0.9 * players)
        assertTrue(againstTheClock.count { it.slow.isEmpty() } >= 0.9 * players)
    }
}
