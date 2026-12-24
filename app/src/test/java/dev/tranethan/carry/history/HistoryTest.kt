package dev.tranethan.carry.history

import dev.tranethan.carry.data.GameMode
import dev.tranethan.carry.data.GameRecord
import dev.tranethan.carry.data.GameState
import dev.tranethan.carry.data.patternsToCheck
import dev.tranethan.carry.data.quickPlayScores
import dev.tranethan.carry.data.toSettings
import dev.tranethan.carry.engine.Pattern
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class HistoryTest {
    @Test
    fun `scores run oldest first and leave out games ended early`() {
        fun game(score: Int, state: GameState) = GameRecord(
            mode = GameMode.QUICK_PLAY,
            startedAt = 0,
            durationMillis = 120_000,
            score = score,
            state = state,
        )
        val newestFirst =
            listOf(game(44, GameState.COMPLETE), game(5, GameState.ENDED_EARLY), game(41, GameState.COMPLETE))
        assertEquals(listOf(41, 44), newestFirst.quickPlayScores())
    }

    private fun game(mode: GameMode, vararg patterns: Pattern) = GameRecord(
        mode = mode,
        settings = patterns.toList().toSettings(),
        startedAt = 0,
        durationMillis = 120_000,
        score = 30,
        state = GameState.COMPLETE,
    )

    @Test
    fun `training and calibration are not Quick play scores`() {
        assertEquals(
            listOf(30),
            listOf(game(GameMode.TRAINING), game(GameMode.QUICK_PLAY), game(GameMode.CALIBRATION)).quickPlayScores(),
        )
    }

    @Test
    fun `the patterns trained last are checked in the next three Quick play games`() {
        val trained = listOf(Pattern.timesTwoDigits(7), Pattern.dividingBy(8))
        val newer = game(GameMode.TRAINING, *trained.toTypedArray())
        val older = game(GameMode.TRAINING, Pattern.addingWithCarry)
        val quick = game(GameMode.QUICK_PLAY)
        assertEquals(emptyList<Pattern>(), listOf(quick).patternsToCheck())
        assertEquals(trained, listOf(newer, older).patternsToCheck())
        assertEquals(trained, listOf(quick, game(GameMode.CALIBRATION), quick, newer, older).patternsToCheck())
        assertEquals(emptyList<Pattern>(), listOf(quick, quick, quick, newer, older).patternsToCheck())
    }

    @Test
    fun `the chart shows the last eight games and marks the best`() {
        val trend = ScoreTrend(listOf(20, 36, 39, 38, 41, 43, 42, 46, 44))
        assertEquals(listOf(36, 39, 38, 41, 43, 42, 46, 44), trend.shown)
        assertEquals(6, trend.bestIndex)
        assertEquals(0f, trend.heightOf(0), 0.001f)
        assertEquals(1f, trend.heightOf(6), 0.001f)
    }

    @Test
    fun `a best that is too old to show is not marked`() {
        assertNull(ScoreTrend(listOf(50) + List(8) { 40 }).bestIndex)
    }

    @Test
    fun `equal and close scores stay near the middle`() {
        assertEquals(0.5f, ScoreTrend(listOf(40)).heightOf(0), 0.001f)
        val close = ScoreTrend(listOf(40, 42))
        assertEquals(0.4f, close.heightOf(0), 0.001f)
        assertEquals(0.6f, close.heightOf(1), 0.001f)
    }

    @Test
    fun `older days are named only while the name is unambiguous`() {
        val today = LocalDate.of(2027, 1, 7)
        assertEquals("Tuesday", olderDayText(LocalDate.of(2027, 1, 5), today))
        assertEquals("Friday", olderDayText(LocalDate.of(2027, 1, 1), today))
        assertEquals("31 December 2026", olderDayText(LocalDate.of(2026, 12, 31), today))
        assertEquals("8 January", olderDayText(LocalDate.of(2027, 1, 8), today))
    }
}
