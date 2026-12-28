package dev.tranethan.carry.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GapFillerTest {
    private val everythingRanked = Pattern.all.associateWith { PatternRanker.MIN_ATTEMPTS }

    private fun attempt(problem: Problem, excluded: Boolean = false) =
        Attempt(problem, 1_000, 2_000, excluded = excluded)

    private fun play(filler: GapFiller, questions: Int, excluded: Boolean = false): List<Problem> {
        val attempts = mutableListOf<Attempt>()
        repeat(questions) { attempts += attempt(filler.next(attempts), excluded) }
        return attempts.map { it.problem }
    }

    private fun List<Problem>.smallNumbers() = mapNotNull {
        when (it.operation) {
            Operation.MULTIPLICATION -> it.left
            Operation.DIVISION -> it.right
            else -> null
        }
    }

    @Test
    fun `a new player starts with the numbers most likely to be slow`() {
        for (seed in 1L..50L) {
            val problems = play(GapFiller(emptyMap(), Random(seed)), 15)
            assertTrue("$problems", problems.smallNumbers().all { it in listOf(7, 8, 12) })
        }
    }

    @Test
    fun `a pattern makes room for the next one after 8 answers`() {
        val answered = mapOf(Pattern.timesTwoDigits(7) to 8, Pattern.dividingBy(7) to 7)
        val problems = List(300) { GapFiller(answered, Random(it)).next(emptyList()) }
        assertEquals(setOf(8, 12, 9), problems.filter { it.operation == Operation.MULTIPLICATION }.smallNumbers().toSet())
        assertEquals(setOf(7, 8, 12), problems.filter { it.operation == Operation.DIVISION }.smallNumbers().toSet())
    }

    @Test
    fun `answers from this game count, but interrupted ones do not`() {
        val seven = List(8) { Problem(7, Operation.MULTIPLICATION, 20 + it) }
        fun asksForSeven(excluded: Boolean) = (1..300).any {
            val next = GapFiller(emptyMap(), Random(it)).next(seven.map { problem -> attempt(problem, excluded) })
            Pattern.timesTwoDigits(7).matches(next)
        }
        assertEquals(false, asksForSeven(excluded = false))
        assertEquals(true, asksForSeven(excluded = true))
    }

    @Test
    fun `once everything is ranked the questions are ordinary Quick play`() {
        val numbers = (1L..100L).flatMap { play(GapFiller(everythingRanked, Random(it)), 40) }.smallNumbers()
        val counts = numbers.groupingBy { it }.eachCount()
        assertEquals((2..12).toSet(), counts.keys)
        assertTrue("$counts", counts.values.all { it in 120..250 })
    }

    @Test
    fun `filling gaps does not change the mix of operations`() {
        val counts = (1L..100L).flatMap { play(GapFiller(emptyMap(), Random(it)), 40) }
            .groupingBy { it.operation }.eachCount()
        assertTrue("$counts", Operation.entries.all { counts.getValue(it) in 850..1_150 })
    }

    @Test
    fun `a question picked to fill a gap is not repeated within a game`() {
        for (seed in 1L..100L) {
            val problems = play(GapFiller(emptyMap(), Random(seed)), 40)
                .filter { it.operation == Operation.MULTIPLICATION || it.operation == Operation.DIVISION }
            assertEquals(problems.size, problems.toSet().size)
        }
    }

    @Test
    fun `the list fills up steadily and much sooner than by chance`() {
        fun ranked(play: (SimulatedPlayer, Long) -> List<Attempt>) = (1L..100L).map { seed ->
            Pattern.all.size - PatternRanker.rank(play(SimulatedPlayer(seed), seed)).needsMore.size
        }.average()

        val afterFive = ranked { player, seed -> player.firstGames(seed, games = 5) }
        val afterTwelve = ranked { player, seed -> player.firstGames(seed, games = 12) }
        val byChance = ranked { player, seed -> player.quickPlay(seed, 12 * SimulatedPlayer.QUESTIONS_PER_GAME) }
        assertTrue("$afterFive after five games", afterFive >= 12)
        assertTrue("$afterTwelve after twelve games", afterTwelve >= 30)
        assertTrue("$byChance by chance", afterTwelve >= byChance + 4)
    }
}
