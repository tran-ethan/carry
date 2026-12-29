package dev.tranethan.carry.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CalibrationTest {
    private fun attempt(problem: Problem, excluded: Boolean = false) =
        Attempt(problem, 1_000, 2_000, excluded = excluded)

    private fun play(calibration: Calibration, questions: Int = 38): List<Problem> {
        val attempts = mutableListOf<Attempt>()
        repeat(questions) { attempts += attempt(calibration.next(attempts)) }
        return attempts.map { it.problem }
    }

    private fun ranked(rounds: Int) = (1L..200L).map { seed ->
        Pattern.all.size - PatternRanker.rank(SimulatedPlayer(seed).calibrate(seed, rounds)).needsMore.size
    }

    @Test
    fun `every round ranks more, and seven or eight rank everything`() {
        val averages = (2..7).map { ranked(it).average() }
        println("ranked after 2 to 7 rounds: $averages, all after 7: ${ranked(7).count { it == 31 }}, after 8: ${ranked(8).count { it == 31 }} of 200")
        assertTrue("$averages", averages.zipWithNext().all { (before, after) -> after > before })
        assertTrue("$averages", averages[1] >= 10)
        assertTrue("$averages", averages.last() >= 30)
        assertTrue(ranked(8).count { it == Pattern.all.size } >= 190)
    }

    @Test
    fun `only what is missing is asked`() {
        val missing = listOf(Pattern.timesTwoDigits(6), Pattern.dividingBy(4))
        val answered = Pattern.all.associateWith { 8 } - missing.toSet()
        for (seed in 1L..50L) {
            val problems = play(Calibration(missing, answered, Random(seed)), 12)
            assertTrue("$problems", problems.count { problem -> missing.any { it.matches(problem) } } >= 6)
            assertTrue("$problems", problems.all { problem ->
                problem.operation == Operation.ADDITION || problem.operation == Operation.SUBTRACTION ||
                    missing.any { it.matches(problem) }
            })
        }
    }

    @Test
    fun `a gap that fills up during the round is not asked again`() {
        val times6 = Pattern.timesTwoDigits(6)
        val answered = Pattern.all.associateWith { 8 } + (times6 to 7)
        val six = Problem(6, Operation.MULTIPLICATION, 34)
        fun share(vararg attempts: Attempt) = (1..400).count {
            times6.matches(Calibration(listOf(times6), answered, Random(it)).next(attempts.toList()))
        } / 400.0
        assertTrue(share() > 0.5)
        assertTrue("an interrupted answer does not count", share(attempt(six, excluded = true)) > 0.5)
        assertTrue(share(attempt(six)) < 0.1)
    }

    @Test
    fun `a question is not repeated within a round`() {
        for (seed in 1L..100L) {
            val problems = play(Calibration(Pattern.all, emptyMap(), Random(seed)))
            assertEquals(problems.size, problems.toSet().size)
        }
    }

    @Test
    fun `every operation comes up in a round`() {
        for (seed in 1L..100L) {
            val operations = play(Calibration(Pattern.all, emptyMap(), Random(seed))).map { it.operation }.toSet()
            assertEquals("seed $seed", Operation.entries.toSet(), operations)
        }
    }

    @Test
    fun `earlier games count, so a round only asks for the rest`() {
        val history = SimulatedPlayer(3).quickPlay(3, 400)
        val missing = PatternRanker.rank(history).needsMore
        assertFalse(missing.isEmpty())
        val asked = play(Calibration.after(history, Random(3)), 10)
            .filter { it.operation == Operation.MULTIPLICATION || it.operation == Operation.DIVISION }
        assertTrue("$asked of $missing", asked.all { problem -> missing.any { it.matches(problem) } })
    }
}
