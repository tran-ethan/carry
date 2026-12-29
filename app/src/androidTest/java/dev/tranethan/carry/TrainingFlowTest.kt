package dev.tranethan.carry

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.pressBack
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.tranethan.carry.data.AttemptRecord
import dev.tranethan.carry.data.GameMode
import dev.tranethan.carry.data.GameRecord
import dev.tranethan.carry.data.GameState
import dev.tranethan.carry.data.toSettings
import dev.tranethan.carry.engine.Attempt
import dev.tranethan.carry.engine.Operation
import dev.tranethan.carry.engine.Pattern
import dev.tranethan.carry.engine.Problem
import dev.tranethan.carry.engine.QuestionGenerator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.random.Random

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class TrainingFlowTest {
    @get:Rule(order = 0)
    val database = EmptyDatabase()

    @get:Rule(order = 1)
    val rule = createEmptyComposeRule()

    private var scenario: ActivityScenario<MainActivity>? = null
    private val times7 = Pattern.timesTwoDigits(7)

    private fun openApp() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
    }

    @After
    fun closeApp() {
        scenario?.close()
    }

    private fun waitFor(text: String) = rule.waitUntilAtLeastOneExists(hasText(text), 10_000)

    private fun times(factor: Int, count: Int, millis: Long) = List(count) {
        AttemptRecord(Attempt(Problem(factor, Operation.MULTIPLICATION, 20 + it), millis / 2, millis))
    }

    private fun game(
        mode: GameMode,
        state: GameState,
        settings: String? = null,
        playedMillis: Long = 120_000,
        durationMillis: Long = 120_000,
    ) = GameRecord(
        mode = mode,
        settings = settings,
        startedAt = System.currentTimeMillis(),
        durationMillis = durationMillis,
        playedMillis = playedMillis,
        score = 80,
        state = state,
    )

    private fun saveSlowSevens() = database.dao.save(
        game(GameMode.QUICK_PLAY, GameState.COMPLETE),
        (2..9).flatMap { times(it, 10, if (it == 7) 7_000 else 4_000) },
    )

    private fun endedGames(count: Int) =
        runBlocking { database.store.endedGames.first { it.size == count } }

    @Test
    fun aCalibrationRoundAsksForWhatIsNotRankedYet() {
        openApp()
        waitFor("Calibrate")
        rule.onNodeWithText("Calibrate").performClick()
        rule.onNodeWithText("Start a round").performClick()
        val numbers = List(12) { rule.solve() }.mapNotNull {
            when (it.operation) {
                Operation.MULTIPLICATION -> it.left
                Operation.DIVISION -> it.right
                else -> null
            }
        }
        assertTrue("$numbers", numbers.all { it in listOf(7, 8, 9) })
        rule.onNodeWithContentDescription("End game").performClick()

        val game = endedGames(1).single()
        assertEquals(GameMode.CALIBRATION, game.mode)
        assertEquals(120_000, game.durationMillis)
        waitFor("Still to rank")
        rule.onNodeWithText("Play").performClick()
        rule.onNodeWithText("Best").assertDoesNotExist()
        rule.onNodeWithText("History").performClick()
        rule.onNodeWithText("Calibration").assertIsDisplayed()
    }

    @Test
    fun calibrateGoesAwayOnceEverythingIsRanked() {
        val by12 = Pattern.dividingBy(12)
        val generator = QuestionGenerator(Random(1))
        val others = List(1_500) { generator.next() }.filterNot(by12::matches)
        val almostEnough = List(7) { Problem(12 * (20 + it), Operation.DIVISION, 12) }
        database.dao.save(
            game(GameMode.QUICK_PLAY, GameState.COMPLETE),
            (others + almostEnough).map { AttemptRecord(Attempt(it, 1_000, 3_000)) },
        )
        openApp()
        waitFor("Calibrate")
        rule.onNodeWithText("Calibrate").performClick()
        rule.onNode(hasText("Dividing by 12") and hasText("1 to go")).assertIsDisplayed()
        rule.onNodeWithText("Start a round").performClick()
        assertTrue(generateSequence { rule.solve() }.take(60).any(by12::matches))
        rule.onNodeWithContentDescription("End game").performClick()

        rule.waitUntilDoesNotExist(hasText("Calibrate") and isSelectable(), 10_000)
        rule.onNode(hasText("Patterns") and isSelectable()).assertIsSelected()
        pressBack()
        rule.onNode(hasText("Play") and isSelectable()).assertIsSelected()
    }

    @Test
    fun aCalibrationRoundContinuesAfterTheAppClosesAndLeadsToTheNext() {
        database.dao.save(
            game(GameMode.QUICK_PLAY, GameState.COMPLETE),
            (2..9).filter { it != 7 }.flatMap { times(it, 10, 4_000) },
        )
        database.dao.save(
            game(GameMode.CALIBRATION, GameState.UNFINISHED, playedMillis = 119_000),
            times(7, 10, 7_000),
        )
        openApp()
        waitFor("Paused")
        rule.onNodeWithText("Keep going").performClick()
        waitFor("1 more pattern ranked")
        rule.onNodeWithText("Play another round").performClick()
        rule.solve()
        rule.onNodeWithContentDescription("End game").performClick()
        assertEquals(listOf(GameMode.CALIBRATION, GameMode.CALIBRATION, GameMode.QUICK_PLAY), endedGames(3).map { it.mode })
    }

    @Test
    fun aCalibrationFromBeforeStillCountsAndIsNotContinued() {
        database.dao.save(
            game(GameMode.CALIBRATION, GameState.UNFINISHED, settings = "4", playedMillis = 65_000, durationMillis = 0),
            (2..9).flatMap { times(it, 10, if (it == 7) 7_000 else 4_000) },
        )
        openApp()
        waitFor("Choose different patterns")
        rule.onNodeWithText("Paused").assertDoesNotExist()
        rule.onNode(hasText("7 times two digits")).assertIsDisplayed()
        rule.onNodeWithText("History").performClick()
        rule.onNodeWithText("Calibration").assertIsDisplayed()
        rule.onNode(hasText("Ended after 1:05")).assertIsDisplayed()
    }

    @Test
    fun theSlowestPatternsCanBeOpenedPickedAndTrained() {
        saveSlowSevens()
        openApp()
        waitFor("Choose different patterns")
        rule.onNode(hasText("7 times two digits")).assertIsDisplayed()
        rule.onNodeWithText("Choose different patterns").performClick()

        rule.onNodeWithContentDescription("Train 7 times two digits").assertIsOn().performClick().assertIsOff()
        rule.onNodeWithText("7 times two digits").performClick()
        rule.onNodeWithText("Your problems").assertIsDisplayed()
        pressBack()
        rule.onNodeWithContentDescription("Train 7 times two digits").assertIsOff()

        rule.onNodeWithText("7 times two digits").performClick()
        rule.onNodeWithText("Train only this").performClick()
        val solved = List(10) { rule.solve() }
        assertTrue("$solved", solved.count { times7.matches(it) } >= 4)
        rule.onNodeWithContentDescription("End game").performClick()

        val game = endedGames(2).first()
        assertEquals(GameMode.TRAINING, game.mode)
        assertEquals(listOf(times7), game.patterns)
        assertEquals(4, database.dao.attempts(game.id).count { !it.representative })
        rule.onNodeWithText("History").performClick()
        rule.onNodeWithText("Training").assertIsDisplayed()
    }

    @Test
    fun trainingEndsWithTheTimesBeforeAndAfter() {
        saveSlowSevens()
        database.dao.save(
            game(GameMode.TRAINING, GameState.UNFINISHED, listOf(times7).toSettings(), playedMillis = 119_000),
            times(7, 10, 4_000).map { it.copy(representative = false) },
        )
        openApp()
        waitFor("Paused")
        rule.onNodeWithText("Keep going").performClick()
        waitFor("Train again")
        rule.onNode(hasText("faster at 7 times two digits", substring = true)).assertIsDisplayed()
        rule.onNode(hasText("7 times two digits") and hasText("\u00A0s to ", substring = true)).assertIsDisplayed()

        rule.onNodeWithText("Train again").performClick()
        rule.onNode(question).assertIsDisplayed()
        rule.solve()
        rule.onNodeWithContentDescription("End game").performClick()
        assertEquals(listOf(times7), endedGames(3).first().patterns)

        rule.onNodeWithText("Quick play").performClick()
        rule.solve()
        rule.onNodeWithContentDescription("End game").performClick()
        val quickPlay = endedGames(4).first()
        assertEquals(GameMode.QUICK_PLAY, quickPlay.mode)
        assertEquals("the trained pattern is checked", listOf(times7), quickPlay.patterns)
    }
}
