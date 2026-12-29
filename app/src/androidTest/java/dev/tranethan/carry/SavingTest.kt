package dev.tranethan.carry

import android.database.sqlite.SQLiteFullException
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.pressBack
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.tranethan.carry.data.AttemptRecord
import dev.tranethan.carry.data.GameDao
import dev.tranethan.carry.data.GameMode
import dev.tranethan.carry.data.GameRecord
import dev.tranethan.carry.data.GameState
import dev.tranethan.carry.data.GameStore
import dev.tranethan.carry.engine.Attempt
import dev.tranethan.carry.engine.Operation
import dev.tranethan.carry.engine.Problem
import dev.tranethan.carry.engine.Question
import dev.tranethan.carry.game.Game
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class SavingTest {
    @get:Rule(order = 0)
    val database = EmptyDatabase()

    @get:Rule(order = 1)
    val rule = createEmptyComposeRule()

    private var scenario: ActivityScenario<MainActivity>? = null
    private val attempt = Attempt(Problem(7, Operation.MULTIPLICATION, 68), 3_000, 7_400)

    private fun openApp() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
    }

    @After
    fun closeApp() {
        scenario?.close()
    }

    private fun waitFor(text: String) = rule.waitUntilAtLeastOneExists(hasText(text), 10_000)

    private fun game(score: Int, state: GameState, playedMillis: Long = 120_000) = GameRecord(
        mode = GameMode.QUICK_PLAY,
        startedAt = System.currentTimeMillis(),
        durationMillis = 120_000,
        playedMillis = playedMillis,
        score = score,
        state = state,
    )

    @Test
    fun aGameContinuesAfterTheAppCloses() {
        openApp()
        waitFor("Quick play")
        rule.onNodeWithText("Quick play").performClick()
        val solved = List(3) { rule.solve() }
        closeApp()

        openApp()
        waitFor("Paused")
        rule.assertScore(3)
        rule.onNodeWithText("Keep going").performClick()
        val next = rule.solve()
        rule.assertScore(4)
        rule.onNodeWithContentDescription("End game").performClick()

        val game = runBlocking { database.store.endedGames.first { it.isNotEmpty() } }.single()
        assertEquals(4, game.score)
        assertEquals(GameState.ENDED_EARLY, game.state)
        assertTrue(game.playedMillis in 1..<120_000)
        assertEquals(solved + next, database.dao.attempts(game.id).map { it.toAttempt().problem })
    }

    @Test
    fun aFinishedGameShowsItsResultsAndIsKept() {
        database.dao.save(game(1, GameState.COMPLETE), listOf(AttemptRecord(attempt)))
        database.dao.save(
            game(2, GameState.UNFINISHED, playedMillis = 118_500),
            listOf(AttemptRecord(attempt), AttemptRecord(attempt.copy(totalMillis = 2_400))),
        )
        openApp()
        waitFor("Paused")
        rule.onNodeWithText("Keep going").performClick()
        waitFor("Your best yet")
        rule.onNodeWithText("Up from 1").assertIsDisplayed()
        rule.onNodeWithText("4.9\u00A0s").assertIsDisplayed()
        rule.onNodeWithText("Done").performClick()
        rule.onNode(hasText("Quick play") and hasText("Best") and hasText("2")).assertIsDisplayed()
        val row = rule.onNodeWithText("Quick play").getUnclippedBoundsInRoot()
        val best = rule.onNodeWithText("2", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals((row.top + row.bottom).value / 2, (best.top + best.bottom).value / 2, 4f)
        closeApp()

        openApp()
        waitFor("History")
        rule.onNodeWithText("History").performClick()
        rule.onNodeWithText("Today").assertIsDisplayed()
        rule.onNodeWithContentDescription("Quick play scores over the last 2 games: 1, 2").assertIsDisplayed()
        pressBack()
        rule.onNodeWithText("How many can you solve in two minutes?").assertIsDisplayed()
    }

    @Test
    fun theQuestionOpenWhenTimeRunsOutIsKept() {
        database.dao.save(
            game(1, GameState.UNFINISHED, playedMillis = 118_500),
            listOf(AttemptRecord(attempt.copy(totalMillis = 1_000))),
        )
        openApp()
        waitFor("Paused")
        rule.onNodeWithText("Keep going").performClick()
        waitFor("Time’s up")
        waitFor("1.5\u00A0s, not solved")
        rule.assertScore(1)
        val game = runBlocking { database.store.endedGames.first { it.isNotEmpty() } }.single()
        assertEquals(1, game.score)
        assertEquals(listOf(true, false), database.dao.attempts(game.id).map { it.solved })
    }

    @Test
    fun aGameEndedEarlyIsListedButIsNotAScore() {
        database.dao.save(game(9, GameState.ENDED_EARLY, playedMillis = 45_900), listOf(AttemptRecord(attempt)))
        openApp()
        waitFor("Quick play")
        rule.onNodeWithText("Best").assertDoesNotExist()
        rule.onNodeWithText("History").performClick()
        rule.onNode(hasText("Ended after 0:45") and hasText("9")).assertIsDisplayed()
        rule.onNodeWithText("Quick play scores").assertDoesNotExist()
    }

    @Test
    fun aPastGameOpensWithItsOwnQuestions() {
        val other = attempt.copy(problem = Problem(12, Operation.ADDITION, 30))
        database.dao.save(game(1, GameState.COMPLETE), listOf(AttemptRecord(other)))
        database.dao.save(
            game(2, GameState.ENDED_EARLY, playedMillis = 45_900),
            listOf(AttemptRecord(attempt), AttemptRecord(attempt.copy(Problem(96, Operation.DIVISION, 8), excluded = true))),
        )
        openApp()
        waitFor("History")
        rule.onNodeWithText("History").performClick()
        rule.onNodeWithText("Ended after 0:45").performClick()
        waitFor("Every question, slowest first")
        rule.assertScore(2)
        rule.onNode(hasText("7 × 68 = 476") and hasText("7.4\u00A0s")).assertIsDisplayed()
        rule.onNode(hasText("96 ÷ 8 = 12") and hasText("Paused")).assertIsDisplayed()
        rule.onNodeWithText("12 + 30 = 42").assertDoesNotExist()
        pressBack()
        rule.onNodeWithText("Quick play scores").assertIsDisplayed()
    }

    @Test
    fun aGameWithoutAnswersIsNotKept() {
        openApp()
        waitFor("Quick play")
        rule.onNodeWithText("Quick play").performClick()
        rule.onNodeWithContentDescription("End game").performClick()
        rule.onNodeWithText("History").performClick()
        rule.onNodeWithText("Games you play will show up here.").assertIsDisplayed()
        assertEquals(null, runBlocking { database.store.unfinishedGame() })
    }

    @Test
    fun aFullPhoneDoesNotEndTheGameAndNothingIsLostOnceThereIsRoom() {
        var isFull = false
        val dao = object : GameDao by database.dao {
            override fun save(game: GameRecord, newAttempts: List<AttemptRecord>): Long {
                if (isFull) throw SQLiteFullException()
                return database.dao.save(game, newAttempts)
            }
        }
        val attempts = List(5) { attempt.copy(totalMillis = 5_000L + it) }
        val recording = GameStore(dao).begin(GameMode.QUICK_PLAY, 120_000)
        fun save(answers: Int, full: Boolean): Boolean {
            isFull = full
            recording.save(
                Game(clock = { 0 }, earlierAttempts = attempts.take(answers), earlierPlayedMillis = 1_000L * answers) {
                    Question(attempt.problem)
                },
            )
            return runBlocking { recording.isSaved() }
        }
        assertFalse(save(answers = 1, full = true))
        assertFalse(save(answers = 2, full = true))
        assertTrue(save(answers = 3, full = false))
        assertFalse(save(answers = 4, full = true))
        assertTrue(save(answers = 5, full = false))
        assertEquals(attempts, runBlocking { database.store.unfinishedGame()!! }.earlierAttempts)

        assertFalse("a failed save without new answers", save(answers = 5, full = true))
    }

    @Test
    fun aSlowDiskDoesNotLeaveAnswersBehind() {
        var writes = 0
        val dao = object : GameDao by database.dao {
            override fun save(game: GameRecord, newAttempts: List<AttemptRecord>): Long {
                writes++
                Thread.sleep(200)
                return database.dao.save(game, newAttempts)
            }
        }
        val attempts = List(30) { attempt.copy(totalMillis = 5_000L + it) }
        val recording = GameStore(dao).begin(GameMode.QUICK_PLAY, 120_000)
        attempts.indices.forEach { index ->
            recording.save(
                Game(
                    clock = { 0 },
                    earlierAttempts = attempts.take(index + 1),
                    earlierPlayedMillis = 1_000L * (index + 1),
                ) { Question(attempt.problem) },
            )
        }
        assertTrue(runBlocking { recording.isSaved() })
        assertTrue("$writes writes", writes <= 3)
        val saved = runBlocking { database.store.unfinishedGame()!! }
        assertEquals(attempts, saved.earlierAttempts)
        assertEquals(30_000, saved.earlierPlayedMillis)
    }

    @Test
    fun everythingAboutAnAttemptIsKeptInOrder() {
        val attempts = Operation.entries.mapIndexed { index, operation ->
            Attempt(
                problem = Problem(96, operation, 8),
                firstDigitMillis = 100L + index,
                totalMillis = 200L + index,
                corrections = index,
                excluded = index == 1,
                representative = index != 2,
                solved = index != 3,
            )
        }
        val recording = database.store.begin(GameMode.QUICK_PLAY, 120_000)
        attempts.indices.forEach { index ->
            recording.save(
                Game(
                    clock = { 0 },
                    earlierAttempts = attempts.take(index + 1),
                    earlierPlayedMillis = 1_000L * (index + 1),
                ) { Question(attempt.problem) },
            )
        }
        val saved = runBlocking { database.store.unfinishedGame()!! }
        assertEquals(attempts, saved.earlierAttempts)
        assertEquals(4_000, saved.earlierPlayedMillis)
    }
}
