package dev.tranethan.carry.game

import dev.tranethan.carry.engine.Attempt
import dev.tranethan.carry.engine.Operation
import dev.tranethan.carry.engine.Problem
import dev.tranethan.carry.game.Game.Phase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameTest {
    private val first = Problem(7, Operation.MULTIPLICATION, 86)
    private val second = Problem(48, Operation.ADDITION, 37)
    private var now = 5_000L
    private val problems = generateSequence(0) { it + 1 }.map { if (it % 2 == 0) first else second }.iterator()
    private val game = Game(clock = { now }, durationMillis = 120_000) { problems.next() }.apply { start() }

    private fun type(digits: String, millisEach: Long = 0) = digits.forEach {
        now += millisEach
        game.digit(it.digitToInt())
    }

    @Test
    fun `a correct answer scores and moves on as soon as it is typed`() {
        type("60")
        assertEquals(first, game.problem)
        type("2")
        assertEquals(second, game.problem)
        assertEquals("", game.typed)
        assertEquals(1, game.score)
    }

    @Test
    fun `a wrong answer stays until corrected`() {
        type("603")
        assertEquals("603", game.typed)
        assertEquals(0, game.score)
        game.delete()
        type("2")
        assertEquals(1, game.score)
    }

    @Test
    fun `an attempt records its times and corrections`() {
        now += 900
        type("6")
        type("12", millisEach = 300)
        game.delete()
        game.delete()
        type("1", millisEach = 200)
        game.clear()
        type("602", millisEach = 100)
        assertEquals(
            listOf(Attempt(first, firstDigitMillis = 900, totalMillis = 2_000, corrections = 2)),
            game.attempts,
        )

        type("85", millisEach = 500)
        assertEquals(Attempt(second, firstDigitMillis = 500, totalMillis = 1_000), game.attempts.last())
    }

    @Test
    fun `deleting nothing is not a correction`() {
        game.delete()
        game.clear()
        type("602")
        assertEquals(0, game.attempts.single().corrections)
    }

    @Test
    fun `pausing stops the clock and leaves only that question out of the statistics`() {
        now += 10_000
        type("6")
        game.pause()
        now += 600_000
        game.tick()
        assertEquals(Phase.PAUSED, game.phase)
        assertEquals(110_000, game.remainingMillis)

        game.resume()
        type("02", millisEach = 1_000)
        type("85", millisEach = 1_000)
        assertEquals(2, game.score)
        assertEquals(listOf(true, false), game.attempts.map { it.excluded })
        assertEquals(listOf(12_000L, 2_000L), game.attempts.map { it.totalMillis })
        assertEquals(106_000, game.remainingMillis)
    }

    @Test
    fun `the clock waits until the first question is on screen`() {
        val game = Game(clock = { now }) { first }
        now += 300
        game.tick()
        assertEquals(Game.QUICK_PLAY_MILLIS, game.remainingMillis)

        game.start()
        now += 1_000
        game.start()
        "602".forEach { game.digit(it.digitToInt()) }
        assertEquals(1_000, game.attempts.single().totalMillis)
    }

    @Test
    fun `leaving before the first question appears does not start the clock`() {
        val game = Game(clock = { now }) { first }
        game.pause()
        game.start()
        now += 5_000
        game.resume()
        now += 1_000
        game.tick()
        assertEquals(Game.QUICK_PLAY_MILLIS - 1_000, game.remainingMillis)
    }

    @Test
    fun `keys do nothing while paused`() {
        type("60")
        game.pause()
        type("2")
        game.clear()
        assertEquals("60", game.typed)
        assertEquals(0, game.score)
    }

    @Test
    fun `an answer after time is up does not count, even before the next tick`() {
        type("60")
        now += 120_000
        type("2")
        assertEquals(Phase.FINISHED, game.phase)
        assertEquals(0, game.score)
        assertEquals(0, game.remainingMillis)
        assertTrue(game.attempts.isEmpty())
    }

    @Test
    fun `a finished game cannot be paused or resumed`() {
        now += 120_000
        game.pause()
        game.resume()
        assertEquals(Phase.FINISHED, game.phase)
    }

    @Test
    fun `an answer in the last moment counts`() {
        now += 119_999
        type("602")
        assertEquals(1, game.score)
        assertFalse(game.phase == Phase.FINISHED)
    }

    @Test
    fun `progress is reported after an answer, a pause and the end`() {
        val reports = mutableListOf<String>()
        val game = Game(
            clock = { now },
            onProgress = { reports += "${it.phase} ${it.score} ${it.playedMillis}" },
        ) { first }
        game.start()
        now += 3_000
        "602".forEach { game.digit(it.digitToInt()) }
        now += 1_000
        game.pause()
        game.pause()
        now += 50_000
        game.resume()
        now += 500_000
        game.tick()
        game.tick()
        assertEquals(listOf("PLAYING 1 3000", "PAUSED 1 4000", "FINISHED 1 120000"), reports)
    }

    @Test
    fun `a game picked up later continues from where it stopped`() {
        val earlier = Attempt(second, firstDigitMillis = 500, totalMillis = 1_000)
        val game = Game(
            clock = { now },
            earlierAttempts = listOf(earlier),
            earlierPlayedMillis = 30_000,
        ) { first }
        game.start()
        now += 600_000
        game.tick()
        assertEquals(Phase.PAUSED, game.phase)
        assertEquals(90_000, game.remainingMillis)
        assertEquals(1, game.score)

        game.resume()
        now += 2_000
        "602".forEach { game.digit(it.digitToInt()) }
        assertEquals(listOf(earlier, Attempt(first, 2_000, 2_000)), game.attempts)
        assertEquals(88_000, game.remainingMillis)
    }

    @Test
    fun `typing stops at five digits`() {
        type("1234567")
        assertEquals("12345", game.typed)
    }
}
