package dev.tranethan.carry

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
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
import dev.tranethan.carry.data.toSettings
import dev.tranethan.carry.engine.Attempt
import dev.tranethan.carry.engine.Calibration
import dev.tranethan.carry.engine.Operation
import dev.tranethan.carry.engine.Pattern
import dev.tranethan.carry.engine.Problem
import dev.tranethan.carry.game.Game
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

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

    private fun game(mode: GameMode, state: GameState, settings: String? = null, playedMillis: Long = 120_000) = GameRecord(
        mode = mode,
        settings = settings,
        startedAt = System.currentTimeMillis(),
        durationMillis = if (mode == GameMode.CALIBRATION) 0 else 120_000,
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
    fun aCalibrationCanBeLeftAndContinued() {
        openApp()
        waitFor("210 questions to find what slows you down")
        rule.onNodeWithText("Start").performClick()
        waitFor("210 left")
        repeat(2) { rule.solve() }
        rule.onNodeWithText("208 left").assertIsDisplayed()
        val seen = rule.currentProblem()
        rule.onNodeWithContentDescription("End game").performClick()

        waitFor("Find what slows you down")
        rule.onNodeWithText("Find what slows you down").performClick()
        waitFor("208 more questions to find what slows you down")
        rule.onNodeWithText("Keep going").performClick()
        waitFor("208 left")
        assertEquals(seen, rule.solve())
        rule.onNodeWithText("208 left").assertIsDisplayed()
        rule.solve()
        rule.onNodeWithText("207 left").assertIsDisplayed()
        rule.onNodeWithContentDescription("End game").performClick()

        val game = endedGames(1).single()
        assertEquals(GameMode.CALIBRATION, game.mode)
        assertEquals(4, game.score)
        assertEquals(listOf(false, false, true, false), database.dao.attempts(game.id).map { it.excluded })
    }

    @Test
    fun aNewPlayerWhoReopensAndLeavesDoesNotSeeTheIntroAgain() {
        database.dao.save(
            game(GameMode.CALIBRATION, GameState.UNFINISHED, settings = "4", playedMillis = 8_000),
            times(3, 2, 4_000),
        )
        val dao = database.dao
        database.store = GameStore(
            object : GameDao by dao {
                override fun save(game: GameRecord, newAttempts: List<AttemptRecord>): Long {
                    Thread.sleep(500)
                    return dao.save(game, newAttempts)
                }
            },
        )
        openApp()
        waitFor("Paused")
        rule.onNodeWithContentDescription("End game").performClick()
        rule.onNodeWithText("Skip and just play").assertDoesNotExist()
        waitFor("Quick play")
    }

    @Test
    fun aCalibrationThatWasJustLeftIsContinued() {
        val store = database.store
        val attempts = times(3, 2, 4_000).map { it.toAttempt() }
        store.begin(GameMode.CALIBRATION, durationMillis = 0, settings = "4").save(
            Game(clock = { 0 }, durationMillis = null, length = Calibration.LENGTH, earlierAttempts = attempts) {
                Calibration(4).question(it)
            },
            leaving = true,
        )
        val continued = runBlocking { store.calibrationToContinue()!! }
        assertEquals("4", continued.settings)
        assertEquals(attempts, continued.earlierAttempts)

        database.dao.save(game(GameMode.CALIBRATION, GameState.COMPLETE, settings = "5"), times(3, 2, 4_000))
        assertNull(runBlocking { store.calibrationToContinue() })
    }

    @Test
    fun finishingACalibrationLeadsToTheRankedList() {
        val calibration = Calibration(4)
        val attempts = mutableListOf<Attempt>()
        while (attempts.size < Calibration.LENGTH - 1) {
            val problem = calibration.question(attempts)!!.problem
            val millis = if (times7.matches(problem)) 8_000L else 4_000L
            attempts += Attempt(problem, millis / 2, millis)
        }
        database.dao.save(
            game(GameMode.CALIBRATION, GameState.UNFINISHED, settings = "4"),
            attempts.map(::AttemptRecord),
        )
        openApp()
        waitFor("Paused")
        rule.onNodeWithText("Keep going").performClick()
        // The question on screen when the app closed does not count, so one more replaces it.
        rule.solve()
        rule.onNodeWithText("1 left").assertIsDisplayed()
        rule.solve()
        rule.onNodeWithText("All done").assertIsDisplayed()
        waitFor("Your list is ready")
        rule.onNodeWithText("See your list").performClick()
        waitFor("Slowest patterns")
        rule.onNodeWithContentDescription("Train 7 times two digits").assertIsOn()
        assertEquals(GameState.COMPLETE, endedGames(1).single().state)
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
