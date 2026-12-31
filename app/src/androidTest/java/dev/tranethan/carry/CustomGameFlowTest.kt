package dev.tranethan.carry

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.pressBack
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.tranethan.carry.custom.NumberRange
import dev.tranethan.carry.data.GameMode
import dev.tranethan.carry.data.GameState
import dev.tranethan.carry.engine.Operation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class CustomGameFlowTest {
    @get:Rule(order = 0)
    val database = EmptyDatabase()

    @get:Rule(order = 1)
    val rule = createEmptyComposeRule()

    private var scenario: ActivityScenario<MainActivity>? = null

    private fun openApp() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
    }

    @Before
    fun openHome() {
        openApp()
        waitFor("Quick play")
    }

    @After
    fun closeApp() {
        scenario?.close()
    }

    private fun waitFor(text: String) = rule.waitUntilAtLeastOneExists(hasText(text), 10_000)

    private fun pickSevensWithoutLimit() {
        rule.onNodeWithText("Custom game").performClick()
        listOf("Addition", "Subtraction", "Division").forEach {
            rule.onNodeWithContentDescription(it).performClick()
        }
        (2..12).filter { it != 7 }.forEach { rule.onNode(hasText(it.toString()) and isToggleable()).performClick() }
        rule.onNodeWithContentDescription("Second number from").performTextReplacement("20")
        rule.onNodeWithContentDescription("Second number to").performTextReplacement("29")
        rule.onNodeWithText("No limit").performScrollTo().performClick()
    }

    @Test
    fun aGameWithoutALimitSurvivesClosingAndEndsWhenThePlayerSaysSo() {
        pickSevensWithoutLimit()
        rule.onNodeWithText("Play with no limit").performClick()
        val solved = List(3) { rule.solve() }
        closeApp()

        openApp()
        waitFor("Paused")
        rule.onNodeWithText("Keep going").performClick()
        val problems = solved + rule.solve()
        assertTrue("$problems", problems.all { it.left == 7 && it.operation == Operation.MULTIPLICATION && it.right in 20..29 })
        rule.onNodeWithContentDescription("End game").performClick()

        waitFor("Play again")
        rule.onNodeWithText("All done").assertIsDisplayed()
        rule.assertScore(4)
        val game = runBlocking { database.store.endedGames.first { it.isNotEmpty() } }.single()
        assertEquals(GameMode.CUSTOM, game.mode)
        assertEquals(GameState.COMPLETE, game.state)
        assertTrue(database.dao.attempts(game.id).none { it.representative })

        rule.onNodeWithText("Play again").performClick()
        assertEquals(7, rule.solve().left)
        pressBack()
        rule.onNodeWithText("Paused").assertIsDisplayed()
        pressBack()
        waitFor("Play again")
        rule.onNodeWithText("Done").performClick()

        rule.onNodeWithText("Best").assertDoesNotExist()
        rule.onNodeWithText("Custom game").performClick()
        rule.onNodeWithContentDescription("Second number to").assertExists()
        assertEquals(NumberRange(20, 29), runBlocking { database.settings.settings.first() }.custom.secondFactors)
        rule.onNodeWithText("Play with no limit").assertIsDisplayed()
        pressBack()
        rule.onNodeWithText("History").performClick()
        rule.onNode(hasText("Multiplication; 7 with 20 to 29; no limit") and hasText("4")).assertIsDisplayed()
    }

    @Test
    fun leavingAnEndlessGameWithoutAnswersGoesHome() {
        pickSevensWithoutLimit()
        rule.onNodeWithText("Play with no limit").performClick()
        rule.onNodeWithContentDescription("End game").performClick()
        rule.onNodeWithText("Quick play").assertIsDisplayed()
    }

    @Test
    fun aPresetIsKeptPickedAndDeleted() {
        pickSevensWithoutLimit()
        rule.onNodeWithText("Save as preset").performScrollTo().performClick()
        waitFor("Saved")
        closeApp()

        openApp()
        waitFor("Quick play")
        rule.onNodeWithText("Custom game").performClick()
        rule.onNodeWithText("Play for 2 min").assertIsDisplayed()
        rule.onNode(hasText("Multiplication") and isSelectable()).performClick().assertIsSelected()
        rule.onNodeWithText("Play with no limit").assertIsDisplayed()
        rule.onNode(hasContentDescription("Delete preset: Multiplication", substring = true)).performClick()
        waitFor("Save as preset")
        rule.onNodeWithText("Your presets").assertDoesNotExist()
    }

    @Test
    fun theKeypadCanStartWithSevenAndTheKeysStillMatch() {
        rule.onNodeWithContentDescription("Settings").performClick()
        rule.onNodeWithText("7 8 9 on top").performClick()
        rule.onNodeWithText("Vibrate on each key").assertIsOn().performClick()
        rule.waitUntil(5_000) { runBlocking { !database.settings.settings.first().vibrates } }
        rule.onNodeWithText("Vibrate on each key").assertIsOff()
        rule.onNodeWithText("7 8 9 on top").assertIsSelected()
        pressBack()
        rule.onNodeWithText("Quick play").performClick()
        assertTrue(rule.key("7").getUnclippedBoundsInRoot().top < rule.key("1").getUnclippedBoundsInRoot().top)
        repeat(4) { rule.solve() }
        rule.assertScore(4)
    }

    @Test
    fun theTimeLeftCanBeHidden() {
        rule.onNodeWithContentDescription("Settings").performClick()
        rule.onNodeWithText("Show time left").performScrollTo().assertIsOn().performClick()
        rule.waitUntil(5_000) { runBlocking { !database.settings.settings.first().showsTimeLeft } }
        rule.onNodeWithText("Show time left").assertIsOff()
        pressBack()
        rule.onNodeWithText("Quick play").performClick()
        rule.onNode(question).assertIsDisplayed()
        rule.onNode(hasContentDescription("Time left", substring = true)).assertDoesNotExist()
        rule.solve()
        rule.assertScore(1)
    }

    @Test
    fun anEmptyHistoryLeadsToAGame() {
        rule.onNodeWithText("Patterns").performClick()
        rule.onNodeWithText("Your slowest patterns will show up here once you have answered some questions.")
            .assertIsDisplayed()
        rule.onNodeWithText("History").performClick()
        rule.onNodeWithText("Start Quick play").performClick()
        rule.onNode(question).assertIsDisplayed()
    }
}
