package dev.tranethan.carry.patterns

import dev.tranethan.carry.data.AttemptRecord
import dev.tranethan.carry.engine.Attempt
import dev.tranethan.carry.engine.Operation
import dev.tranethan.carry.engine.Pattern
import dev.tranethan.carry.engine.Problem
import dev.tranethan.carry.engine.QuestionRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InsightsTest {
    private fun attempt(factor: Int, other: Int, millis: Long, excluded: Boolean = false) = AttemptRecord(
        Attempt(Problem(factor, Operation.MULTIPLICATION, other), millis / 2, millis, excluded = excluded),
    )

    @Test
    fun `every slow pattern can be opened`() {
        val attempts = (2..9).flatMap { factor ->
            List(10) { attempt(factor, 20 + it, if (factor == 7) 7_000 else 4_000) }
        }
        val insights = Insights.of(attempts + attempt(3, 40, 4_000, excluded = true))
        assertEquals(Pattern.timesTwoDigits(7), insights.slowest.first().pattern)
        assertEquals(insights.report.slow.map { it.pattern }.toSet(), insights.details.keys)
        assertTrue(insights.isAnythingRanked)
        assertFalse(insights.isEverythingRanked)
        assertEquals(10, insights.answered[Pattern.timesTwoDigits(3)])

        val rules = QuestionRules.QuickPlay
        assertEquals(Pattern.timesTwoDigits(7), insights.slowestIn(rules).first())
        assertEquals(emptyList<Pattern>(), insights.slowestIn(rules.copy(operations = listOf(Operation.DIVISION))))
        assertFalse(Pattern.timesTwoDigits(7) in insights.slowestIn(rules.copy(firstFactors = listOf(6, 8))))
        assertEquals(emptyList<Pattern>(), insights.slowestIn(rules.copy(secondFactors = (2..9).toList())))
    }
}
