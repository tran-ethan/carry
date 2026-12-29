package dev.tranethan.carry

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.tranethan.carry.custom.CustomGame
import dev.tranethan.carry.data.AttemptRecord
import dev.tranethan.carry.data.GameMode
import dev.tranethan.carry.data.GameRecord
import dev.tranethan.carry.data.GameState
import dev.tranethan.carry.engine.Attempt
import dev.tranethan.carry.engine.QuestionGenerator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.random.Random

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class DeletingTest {
    @get:Rule(order = 0)
    val database = EmptyDatabase()

    @get:Rule(order = 1)
    val rule = createEmptyComposeRule()

    private var scenario: ActivityScenario<MainActivity>? = null

    @After
    fun closeApp() {
        scenario?.close()
    }

    private fun save(score: Int, answers: Int = 3) {
        val generator = QuestionGenerator(Random(1))
        database.dao.save(
            GameRecord(
                mode = GameMode.QUICK_PLAY,
                startedAt = System.currentTimeMillis(),
                durationMillis = 120_000,
                playedMillis = 120_000,
                score = score,
                state = GameState.COMPLETE,
            ),
            List(answers) { AttemptRecord(Attempt(generator.next(), 1_000, 3_000)) },
        )
    }

    private fun openTab(name: String) {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        rule.waitUntilAtLeastOneExists(hasText(name), 10_000)
        rule.onNodeWithText(name).performClick()
    }

    private fun row(score: Int) = rule.onNode(hasText("Quick play") and hasText(score.toString()))

    private fun waitForScores(vararg scores: Int) {
        rule.waitUntil(10_000) {
            runBlocking { database.store.endedGames.first() }.map { it.score } == scores.toList()
        }
        rule.waitForIdle()
    }

    @Test
    fun aGameIsDeletedBySwipingEitherWayButOnlyAfterAWarning() {
        listOf(31, 32, 33).forEach { save(it) }
        openTab("History")
        row(32).performTouchInput { swipeLeft() }
        rule.onNodeWithText("Delete this game?").assertIsDisplayed()
        rule.onNodeWithText("Keep it").performClick()
        rule.onNodeWithText("Delete this game?").assertDoesNotExist()
        row(32).assertIsDisplayed()
        waitForScores(33, 32, 31)

        row(32).performTouchInput { swipeLeft() }
        rule.onNodeWithText("Delete game").performClick()
        waitForScores(33, 31)
        row(32).assertDoesNotExist()

        row(33).performTouchInput { swipeRight() }
        rule.onNodeWithText("Delete game").performClick()
        waitForScores(31)
        row(31).assertIsDisplayed()
        assertEquals("its questions go too", 3, database.dao.allAttempts().size)
    }

    @Test
    fun anOpenGameCanBeDeleted() {
        listOf(31, 32).forEach { save(it) }
        openTab("History")
        row(32).performClick()
        rule.waitUntilAtLeastOneExists(hasText("Delete game"), 10_000)
        rule.onNodeWithText("Delete game").performClick()
        rule.onNodeWithText("Keep it").performClick()
        rule.onNodeWithText("Every question, slowest first").assertIsDisplayed()

        rule.onNodeWithText("Delete game").performClick()
        // The page behind the warning has a link with the same words.
        rule.onNode(hasText("Delete game") and inWarning).performClick()
        waitForScores(31)
        rule.onNodeWithText("Quick play scores").assertIsDisplayed()
    }

    @Test
    fun deletingAllHistoryNeedsATickAndBringsCalibrationBack() {
        save(score = 40, answers = 1_500)
        database.settings.addPreset(CustomGame(minutes = 5))
        openTab("Play")
        rule.waitUntilDoesNotExist(hasText("Calibrate") and isSelectable(), 10_000)
        rule.onNodeWithContentDescription("Settings").performClick()
        rule.onNodeWithText("Delete all history").performScrollTo().performClick()
        rule.onNodeWithText("Tick the box to delete").assertIsDisplayed().performClick()
        rule.onNodeWithText("Keep my history").performClick()
        waitForScores(40)

        rule.onNodeWithText("Delete all history").performClick()
        rule.onNodeWithText("I understand this can’t be undone").performClick()
        rule.onNode(hasText("Delete all history") and inWarning).performClick()
        waitForScores()
        rule.waitUntilAtLeastOneExists(hasText("Calibrate") and isSelectable(), 10_000)
        assertEquals(0, database.dao.allAttempts().size)
        assertEquals(1, runBlocking { database.settings.settings.first() }.presets.size)

        rule.onNodeWithContentDescription("Settings").performClick()
        rule.onNodeWithText("Delete all history").assertDoesNotExist()
    }

    private companion object {
        val inWarning = hasAnyAncestor(isDialog())
    }
}
