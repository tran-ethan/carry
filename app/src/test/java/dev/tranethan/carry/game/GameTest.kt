package dev.tranethan.carry.game

import dev.tranethan.carry.engine.Attempt
import dev.tranethan.carry.engine.Operation
import dev.tranethan.carry.engine.Pattern
import dev.tranethan.carry.engine.Problem
import dev.tranethan.carry.engine.Question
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
    private val game = Game(clock = { now }, durationMillis = 120_000) { Question(problems.next()) }.apply { start() }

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
        val game = Game(clock = { now }) { Question(first) }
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
        val game = Game(clock = { now }) { Question(first) }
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
        ) { Question(first) }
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
        ) { Question(first) }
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
    fun `a question picked to match a pattern is marked as such`() {
        val questions = listOf(Question(first, Pattern.timesTwoDigits(7)), Question(second), Question(first)).iterator()
        val game = Game(clock = { now }) { questions.next() }
        game.start()
        "60285".forEach { game.digit(it.digitToInt()) }
        assertEquals(listOf(false, true), game.attempts.map { it.representative })
    }

    @Test
    fun `a game with a length has no time limit and replaces interrupted questions`() {
        val phases = mutableListOf<Phase>()
        val game = Game(
            clock = { now },
            durationMillis = null,
            length = 2,
            onProgress = { phases += it.phase },
        ) { attempts -> Question(first).takeIf { attempts.count { !it.excluded } < 2 } }
        fun answer() = "602".forEach { game.digit(it.digitToInt()) }
        game.start()
        now += 3_600_000
        answer()
        assertEquals(1, game.questionsLeft)
        assertEquals(0.5f, game.fraction, 0.001f)
        game.pause()
        game.resume()
        answer()
        assertEquals(1, game.questionsLeft)
        assertEquals(Phase.PLAYING, game.phase)
        answer()
        assertEquals(0, game.questionsLeft)
        assertEquals(Phase.FINISHED, game.phase)
        assertEquals(3, game.score)
        assertEquals(listOf(Phase.PLAYING, Phase.PAUSED, Phase.PLAYING, Phase.FINISHED), phases)
    }

    @Test
    fun `a question seen before the player left does not count towards the statistics`() {
        val earlier = Attempt(second, firstDigitMillis = 500, totalMillis = 1_000)
        val game = Game(
            clock = { now },
            durationMillis = null,
            length = 5,
            earlierAttempts = listOf(earlier),
            earlierPlayedMillis = 1_000,
            startsPaused = false,
            firstWasSeen = true,
        ) { Question(first) }
        assertEquals(Phase.PLAYING, game.phase)
        game.start()
        repeat(2) { "602".forEach { game.digit(it.digitToInt()) } }
        assertEquals(listOf(false, true, false), game.attempts.map { it.excluded })
        assertEquals(3, game.questionsLeft)
    }

    @Test
    fun `typing stops at six digits`() {
        type("12345678")
        assertEquals("123456", game.typed)
    }

    @Test
    fun `an endless game runs until the player finishes it`() {
        var saves = 0
        val game = Game(clock = { now }, durationMillis = null, onProgress = { saves++ }) { Question(first) }
        game.start()
        assertTrue(game.isEndless)
        now += 3_600_000
        game.tick()
        assertEquals(Phase.PLAYING, game.phase)
        now += 1_000
        game.finish()
        assertEquals(Phase.FINISHED, game.phase)
        assertEquals(3_601_000, game.playedMillis)
        game.finish()
        assertEquals(1, saves)
    }

    @Test
    fun `finishing while paused does not count the pause`() {
        val game = Game(clock = { now }, durationMillis = null) { Question(first) }
        game.start()
        now += 2_000
        game.pause()
        now += 50_000
        game.finish()
        assertEquals(2_000, game.playedMillis)
    }

    @Test
    fun `the longest custom answer can be typed`() {
        val longest = Problem(13, Operation.MULTIPLICATION, 9_999)
        val game = Game(clock = { now }) { Question(longest, representative = false) }
        game.start()
        "129987".forEach { game.digit(it.digitToInt()) }
        assertEquals(1, game.score)
        assertFalse(game.attempts.single().representative)
    }
}
