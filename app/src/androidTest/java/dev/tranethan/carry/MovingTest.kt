package dev.tranethan.carry

import android.app.Activity
import android.app.Instrumentation.ActivityMonitor
import android.app.Instrumentation.ActivityResult
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.tranethan.carry.custom.CustomGame
import dev.tranethan.carry.data.AttemptRecord
import dev.tranethan.carry.data.GameMode
import dev.tranethan.carry.data.GameRecord
import dev.tranethan.carry.data.GameState
import dev.tranethan.carry.data.KeypadOrder
import dev.tranethan.carry.data.SavedGame
import dev.tranethan.carry.data.toSettings
import dev.tranethan.carry.engine.Attempt
import dev.tranethan.carry.engine.Pattern
import dev.tranethan.carry.engine.QuestionGenerator
import dev.tranethan.carry.patterns.Insights
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.random.Random

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class MovingTest {
    @get:Rule(order = 0)
    val database = EmptyDatabase()

    @get:Rule(order = 1)
    val rule = createEmptyComposeRule()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val file = File(instrumentation.targetContext.cacheDir, "moving-test.json")
    private var scenario: ActivityScenario<MainActivity>? = null

    // Stands in for the file picker, which belongs to another app.
    private val picker = object : ActivityMonitor() {
        override fun onStartActivity(intent: Intent): ActivityResult? =
            if (intent.action == Intent.ACTION_CREATE_DOCUMENT || intent.action == Intent.ACTION_OPEN_DOCUMENT) {
                ActivityResult(Activity.RESULT_OK, Intent().setData(Uri.fromFile(file)))
            } else {
                null
            }
    }

    @Before
    fun addPicker() = instrumentation.addMonitor(picker)

    @After
    fun cleanUp() {
        scenario?.close()
        instrumentation.removeMonitor(picker)
        file.delete()
    }

    private fun save(startedAt: Long, mode: GameMode, settings: String? = null, answers: Int = 3, millis: Long = 3_000) {
        val generator = QuestionGenerator(Random(startedAt))
        database.dao.save(
            GameRecord(
                mode = mode,
                settings = settings,
                startedAt = startedAt,
                durationMillis = 120_000,
                playedMillis = 120_000,
                score = answers,
                state = GameState.COMPLETE,
            ),
            List(answers) {
                val problem = generator.next()
                val slow = if (Pattern.timesTwoDigits(7).matches(problem)) 2 else 1
                AttemptRecord(Attempt(problem, 1_000, millis * slow + it % 7 * 50, corrections = it % 2))
            },
        )
    }

    private fun openSettings() {
        scenario?.close()
        scenario = ActivityScenario.launch(MainActivity::class.java)
        rule.waitUntilAtLeastOneExists(hasText("Quick play"), 10_000)
        rule.onNodeWithContentDescription("Settings").performClick()
    }

    private fun waitFor(text: String) {
        rule.waitUntilAtLeastOneExists(hasText(text, substring = true), 10_000)
    }

    private fun games() = runBlocking { database.store.export() }.withoutIds()

    private fun List<SavedGame>.withoutIds() =
        map { saved -> SavedGame(saved.game.copy(id = 0), saved.attempts.map { it.copy(id = 0, gameId = 0) }) }

    private fun settings() = runBlocking { database.settings.settings.first() }

    private fun ranking() = Insights.of(database.dao.allAttempts()).report

    @Test
    fun everythingComesBackOnAnotherPhone() {
        save(1_000, GameMode.QUICK_PLAY, answers = 1_500)
        save(2_000, GameMode.TRAINING, listOf(Pattern.timesTwoDigits(7)).toSettings(), answers = 40)
        val custom = CustomGame(minutes = 5)
        save(3_000, GameMode.CUSTOM, custom.toSettings(emptyList()), answers = 20)
        database.settings.setKeypadOrder(KeypadOrder.SEVEN_ON_TOP)
        database.settings.setVibrates(false)
        database.settings.setShowsTimeLeft(false)
        database.settings.setCustom(custom)
        database.settings.addPreset(custom)
        rule.waitUntil(10_000) { settings().presets.isNotEmpty() }
        val games = games()
        val settings = settings()
        val ranking = ranking()
        assertTrue(ranking.slow.isNotEmpty())

        openSettings()
        rule.onNodeWithText("Export history").performScrollTo().performClick()
        waitFor("3 games exported.")

        database.dao.deleteAll()
        database.settings.setKeypadOrder(KeypadOrder.ONE_ON_TOP)
        database.settings.setVibrates(true)
        database.settings.setShowsTimeLeft(true)
        database.settings.setCustom(CustomGame())
        database.settings.removePreset(custom)
        rule.waitUntil(10_000) { settings().presets.isEmpty() }
        assertNotEquals(settings, settings())

        openSettings()
        rule.onNodeWithText("Export history").assertDoesNotExist()
        rule.onNodeWithText("Import history").performScrollTo().performClick()
        waitFor("Import 3 games?")
        assertEquals("nothing is saved before asking", 0, games().size)
        rule.onNodeWithText("Import").performClick()
        waitFor("3 games imported.")
        rule.waitUntil(10_000) { settings() == settings }
        assertEquals(games, games())
        assertEquals(ranking, ranking())
        rule.onNodeWithContentDescription("Back").performClick()
        rule.waitUntilDoesNotExist(hasText("Calibrate") and isSelectable(), 10_000)

        rule.onNodeWithContentDescription("Settings").performClick()
        rule.onNodeWithText("3 games imported.").assertDoesNotExist()
        rule.onNodeWithText("Import history").performScrollTo().performClick()
        waitFor("Import settings only?")
        rule.onNodeWithText("Import").performClick()
        waitFor("Settings and presets imported.")
        assertEquals("nothing is added twice", games, games())
        assertEquals(1, settings().presets.size)
    }

    @Test
    fun importedGamesJoinTheOnesAlreadyThereInTheOrderTheyWerePlayed() {
        save(1_000, GameMode.QUICK_PLAY, millis = 5_000)
        save(3_000, GameMode.QUICK_PLAY, millis = 4_000)
        openSettings()
        rule.onNodeWithText("Export history").performScrollTo().performClick()
        waitFor("2 games exported.")

        database.dao.delete(database.dao.allGames().first().id)
        save(4_000, GameMode.QUICK_PLAY, millis = 3_000)
        database.settings.addPreset(CustomGame(minutes = 1))
        rule.onNodeWithText("Import history").performScrollTo().performClick()
        waitFor("Import 1 game?")
        rule.onNodeWithText("1 game in the file is already on this phone", substring = true).assertIsDisplayed()
        rule.onNodeWithText("Not now").performClick()
        assertEquals(listOf(3_000L, 4_000L), games().map { it.game.startedAt })

        rule.onNodeWithText("Import history").performClick()
        waitFor("Import 1 game?")
        rule.onNodeWithText("Import").performClick()
        waitFor("1 game imported.")
        assertEquals(listOf(1_000L, 3_000L, 4_000L), games().map { it.game.startedAt })
        assertEquals(listOf(5L, 4L, 3L), database.dao.allAttempts().map { it.totalMillis / 1_000 }.filter { it < 6 }.distinct())
        assertEquals("presets already here stay", 1, settings().presets.size)
    }

    @Test
    fun aBadFileChangesNothing() {
        save(1_000, GameMode.QUICK_PLAY)
        val games = games()
        openSettings()
        file.writeText("not a history")
        rule.onNodeWithText("Import history").performScrollTo().performClick()
        waitFor("This file could not be read.")

        file.writeText("""{"app":"dev.tranethan.carry","format":99,"games":{}}""")
        rule.onNodeWithText("Import history").performScrollTo().performClick()
        waitFor("newer version of Carry")

        file.delete()
        rule.onNodeWithText("Import history").performScrollTo().performClick()
        waitFor("This file could not be read.")
        assertEquals(games, games())
    }

    @Test
    fun anExportThatFailsSaysSo() {
        save(1_000, GameMode.QUICK_PLAY)
        openSettings()
        file.mkdir()
        rule.onNodeWithText("Export history").performScrollTo().performClick()
        waitFor("The file could not be saved.")
    }
}
