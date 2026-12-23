package dev.tranethan.carry.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalibrationTest {
    private fun assertCoversEveryPattern(attempts: List<Attempt>, seed: Long) {
        for (pattern in Pattern.all) {
            val count = attempts.count { !it.excluded && pattern.matches(it.problem) }
            assertTrue("$pattern has $count, seed $seed", count >= 8)
        }
    }

    @Test
    fun `every pattern gets at least 8 questions`() {
        for (seed in 1L..300L) {
            val attempts = SimulatedPlayer(seed).calibrate(seed)
            assertEquals(Calibration.LENGTH, attempts.size)
            assertCoversEveryPattern(attempts, seed)
        }
    }

    @Test
    fun `every pattern is ranked at the end`() {
        for (seed in 1L..100L) {
            val report = PatternRanker.rank(SimulatedPlayer(seed).calibrate(seed))
            assertEquals("seed $seed", emptyList<Pattern>(), report.needsMore)
        }
    }

    @Test
    fun `excluded questions are replaced at the end`() {
        for (seed in 1L..100L) {
            val calibration = Calibration(seed)
            val player = SimulatedPlayer(seed)
            val attempts = mutableListOf<Attempt>()
            while (true) {
                val question = calibration.question(attempts) ?: break
                val interrupted = attempts.size % 9 == 0
                attempts += player.answer(question).copy(excluded = interrupted)
            }
            assertEquals(Calibration.LENGTH, attempts.count { !it.excluded })
            assertCoversEveryPattern(attempts, seed)
        }
    }

    @Test
    fun `a paused calibration resumes with the same questions`() {
        val attempts = SimulatedPlayer(4).calibrate(4)
        val resumed = Calibration(4)
        for (answered in attempts.indices) {
            assertEquals(attempts[answered].problem, resumed.question(attempts.take(answered))!!.problem)
        }
        assertNull(resumed.question(attempts))
    }
}
