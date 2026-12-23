package dev.tranethan.carry.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class PatternTest {
    private fun add(a: Int, b: Int) = Problem(a, Operation.ADDITION, b)
    private fun subtract(a: Int, b: Int) = Problem(a, Operation.SUBTRACTION, b)
    private fun multiply(a: Int, b: Int) = Problem(a, Operation.MULTIPLICATION, b)
    private fun divide(a: Int, b: Int) = Problem(a, Operation.DIVISION, b)

    private fun assertPatterns(problem: Problem, vararg expected: Pattern) =
        assertEquals("$problem", expected.toSet(), Pattern.matching(problem).toSet())

    @Test
    fun `tags addition`() {
        assertPatterns(add(21, 34))
        assertPatterns(add(24, 36), Pattern.addingWithCarry)
        assertPatterns(add(60, 40), Pattern.addingAcross100)
        assertPatterns(add(100, 40))
        assertPatterns(
            add(48, 67),
            Pattern.addingWithCarry,
            Pattern.addingAcross100,
            Pattern.addingEndingIn(7),
            Pattern.addingEndingIn(8),
        )
    }

    @Test
    fun `tags subtraction`() {
        assertPatterns(subtract(87, 34))
        assertPatterns(subtract(43, 7), Pattern.subtractingWithBorrow)
        assertPatterns(subtract(132, 50), Pattern.subtractingAcross100)
        assertPatterns(subtract(143, 76), Pattern.subtractingWithBorrow, Pattern.subtractingAcross100)
        assertPatterns(subtract(150, 100))
    }

    @Test
    fun `tags multiplication`() {
        assertPatterns(multiply(7, 51), Pattern.timesTwoDigits(7))
        assertPatterns(multiply(7, 86), Pattern.timesTwoDigits(7), Pattern.multiplyingWithCarry)
        assertPatterns(multiply(10, 99), Pattern.timesTwoDigits(10))
        assertPatterns(multiply(11, 45), Pattern.timesTwoDigits(11))
        assertPatterns(multiply(11, 75), Pattern.timesTwoDigits(11), Pattern.multiplyingWithCarry)
        assertPatterns(multiply(12, 18), Pattern.timesTwoDigits(12), Pattern.multiplyingWithCarry)
        assertPatterns(multiply(7, 100))
    }

    @Test
    fun `tags division`() {
        assertPatterns(divide(152, 8), Pattern.dividingBy(8))
        assertPatterns(divide(602, 7), Pattern.dividingBy(7), Pattern.dividingToLargeAnswer)
    }

    @Test
    fun `ids are unique and can be looked up`() {
        assertEquals(Pattern.all.size, Pattern.all.map { it.id }.toSet().size)
        Pattern.all.forEach { assertSame(it, Pattern.byId(it.id)) }
    }

    @Test
    fun `no pattern fills its size group in Quick play`() {
        val generator = QuestionGenerator(kotlin.random.Random(1))
        val problems = List(50_000) { generator.next() }
        val groups = problems.groupBy { SizeGroup.of(it) }.filterValues { it.size > 500 }
        assertTrue(groups.isNotEmpty())
        for ((group, members) in groups) for (pattern in Pattern.all) {
            val share = members.count { pattern.matches(it) } / members.size.toDouble()
            assertFalse("$pattern is $share of $group", share > 0.75)
        }
    }
}
