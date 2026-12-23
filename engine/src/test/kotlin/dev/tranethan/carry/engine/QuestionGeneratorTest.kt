package dev.tranethan.carry.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class QuestionGeneratorTest {
    private val problems = QuestionGenerator(Random(1)).let { generator -> List(40_000) { generator.next() } }

    @Test
    fun `Quick play stays inside the Zetamac ranges`() {
        for (problem in problems) with(problem) {
            when (operation) {
                Operation.ADDITION -> assertTrue("$this", left in 2..100 && right in 2..100)
                Operation.SUBTRACTION -> assertTrue("$this", right in 2..100 && answer in 2..100)
                Operation.MULTIPLICATION -> assertTrue("$this", left in 2..12 && right in 2..100)
                Operation.DIVISION -> assertTrue(
                    "$this",
                    right in 2..12 && answer in 2..100 && left % right == 0,
                )
            }
        }
    }

    @Test
    fun `Quick play uses the operations evenly`() {
        problems.groupBy { it.operation }.values.forEach {
            assertEquals(0.25, it.size / problems.size.toDouble(), 0.02)
        }
    }

    @Test
    fun `custom rules use only the chosen numbers`() {
        val rules = QuestionRules.QuickPlay.copy(
            operations = listOf(Operation.MULTIPLICATION),
            firstFactors = listOf(7, 8, 12),
            secondFactors = (12..99).toList(),
        )
        val generator = QuestionGenerator(Random(1), rules)
        val seen = List(1_000) { generator.next() }
        assertEquals(setOf(7, 8, 12), seen.map { it.left }.toSet())
        assertTrue(seen.all { it.operation == Operation.MULTIPLICATION && it.right in 12..99 })
    }

    @Test
    fun `every pattern can be generated`() {
        val random = Random(1)
        for (pattern in Pattern.all) repeat(50) {
            assertTrue(pattern.matches(QuestionGenerator.matching(pattern, random)))
        }
    }
}
