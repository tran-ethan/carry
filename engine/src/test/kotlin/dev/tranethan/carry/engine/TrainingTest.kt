package dev.tranethan.carry.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class TrainingTest {
    private val picked = listOf(
        Pattern.timesTwoDigits(7),
        Pattern.subtractingWithBorrow,
        Pattern.dividingBy(8),
    )

    private fun play(share: Double = Training.DEFAULT_SHARE, questions: Int = 60) =
        Training(picked, share, Random(1)).let { training -> List(questions) { training.next() } }

    @Test
    fun `40 percent of questions are targeted`() {
        assertEquals(24, play().count { it.target != null })
    }

    @Test
    fun `the share can be changed`() {
        assertEquals(0, play(share = 0.0).count { it.target != null })
        assertEquals(42, play(share = 0.7).count { it.target != null })
        assertEquals(60, play(share = 1.0).count { it.target != null })
    }

    @Test
    fun `targeted questions match and are shared evenly`() {
        val targeted = play().filter { it.target != null }
        assertTrue(targeted.all { it.target!!.matches(it.problem) })
        assertEquals(picked.associateWith { 8 }, targeted.groupingBy { it.target!! }.eachCount())
    }

    @Test
    fun `the same question never comes twice in a row, even from few numbers`() {
        val rules = QuestionRules.QuickPlay.copy(
            operations = listOf(Operation.MULTIPLICATION),
            firstFactors = listOf(7),
            secondFactors = listOf(12, 13),
        )
        val training = Training(listOf(Pattern.timesTwoDigits(7)), random = Random(1), rules = rules)
        val problems = generateSequence(training.next()) { training.next(previous = it.problem) }
            .take(200).map { it.problem }.toList()
        assertTrue(problems.zipWithNext().none { (first, second) -> first == second })
    }

    @Test
    fun `targeted questions stay within the rules`() {
        val rules = QuestionRules.QuickPlay.copy(
            operations = listOf(Operation.MULTIPLICATION, Operation.ADDITION),
            firstAddends = (2..5).toList(),
            secondAddends = (2..5).toList(),
            firstFactors = listOf(7, 9),
            secondFactors = (10..15).toList(),
        )
        val patterns = listOf(
            Pattern.timesTwoDigits(7),
            Pattern.timesTwoDigits(8),
            Pattern.addingAcross100,
            Pattern.dividingBy(7),
        )
        assertEquals(patterns.take(1), patterns.filter { QuestionGenerator.canAsk(it, rules) })

        val training = Training(patterns, 1.0, Random(1), rules)
        val questions = List(100) { training.next() }
        questions.map { it.problem }.forEach {
            val allowed = if (it.operation == Operation.ADDITION) {
                it.left in 2..5 && it.right in 2..5
            } else {
                it.operation == Operation.MULTIPLICATION && it.left in listOf(7, 9) && it.right in 10..15
            }
            assertTrue("$it", allowed)
        }
        assertEquals(setOf(Pattern.timesTwoDigits(7)), questions.mapNotNull { it.target }.toSet())
    }

    @Test
    fun `every pattern can be asked in Quick play`() {
        assertTrue(Pattern.all.all { QuestionGenerator.canAsk(it, QuestionRules.QuickPlay) })
    }

    @Test
    fun `a single possible question is still asked`() {
        val rules = QuestionRules.QuickPlay.copy(
            operations = listOf(Operation.MULTIPLICATION),
            firstFactors = listOf(7),
            secondFactors = listOf(12),
        )
        val only = Problem(7, Operation.MULTIPLICATION, 12)
        assertEquals(only, QuestionGenerator(Random(1), rules).nextAfter(only))
    }

    @Test
    fun `targeted questions do not repeat within a game`() {
        val problems = play(share = 1.0, questions = 20).map { it.problem }
        assertEquals(problems.size, problems.toSet().size)
    }
}
