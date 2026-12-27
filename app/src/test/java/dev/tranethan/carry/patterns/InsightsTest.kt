package dev.tranethan.carry.patterns

import dev.tranethan.carry.data.AttemptRecord
import dev.tranethan.carry.data.GameMode
import dev.tranethan.carry.data.GameRecord
import dev.tranethan.carry.data.GameState
import dev.tranethan.carry.engine.Attempt
import dev.tranethan.carry.engine.Calibration
import dev.tranethan.carry.engine.Operation
import dev.tranethan.carry.engine.Pattern
import dev.tranethan.carry.engine.Problem
import dev.tranethan.carry.engine.QuestionRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InsightsTest {
    private fun calibration(id: Long, state: GameState) =
        GameRecord(id = id, mode = GameMode.CALIBRATION, settings = "4", startedAt = id, durationMillis = 0, state = state)

    private fun attempt(gameId: Long, factor: Int = 3, other: Int = 20, millis: Long = 4_000, excluded: Boolean = false) =
        AttemptRecord(
            Attempt(Problem(factor, Operation.MULTIPLICATION, other), millis / 2, millis, excluded = excluded),
        ).copy(gameId = gameId)

    @Test
    fun `a calibration left early can be continued, and interrupted questions still have to be asked`() {
        val unfinished = calibration(2, GameState.ENDED_EARLY)
        val attempts = List(10) { attempt(1) } + List(5) { attempt(2) } + attempt(2, excluded = true)
        val insights = Insights.of(listOf(unfinished, calibration(1, GameState.COMPLETE)), attempts)
        assertEquals(Calibration.LENGTH - 5, insights.calibrationLeft)
    }

    @Test
    fun `a finished calibration is not continued`() {
        val insights = Insights.of(
            listOf(calibration(2, GameState.COMPLETE), calibration(1, GameState.ENDED_EARLY)),
            List(5) { attempt(1) },
        )
        assertEquals(Calibration.LENGTH, insights.calibrationLeft)
    }

    @Test
    fun `every slow pattern can be opened`() {
        val attempts = (2..9).flatMap { factor ->
            List(10) { attempt(1, factor, 20 + it, if (factor == 7) 7_000 else 4_000) }
        }
        val insights = Insights.of(emptyList(), attempts)
        assertEquals(Pattern.timesTwoDigits(7), insights.slowest.first().pattern)
        assertEquals(insights.report.slow.map { it.pattern }.toSet(), insights.details.keys)
        assertTrue(insights.canCalibrate)
        assertTrue(insights.isAnythingRanked)

        val rules = QuestionRules.QuickPlay
        assertEquals(Pattern.timesTwoDigits(7), insights.slowestIn(rules).first())
        assertEquals(emptyList<Pattern>(), insights.slowestIn(rules.copy(operations = listOf(Operation.DIVISION))))
        assertFalse(Pattern.timesTwoDigits(7) in insights.slowestIn(rules.copy(firstFactors = listOf(6, 8))))
        assertEquals(emptyList<Pattern>(), insights.slowestIn(rules.copy(secondFactors = (2..9).toList())))
    }
}
