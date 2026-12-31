package dev.tranethan.carry

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.tranethan.carry.custom.CustomGame
import dev.tranethan.carry.custom.CustomGameScreen
import dev.tranethan.carry.custom.NumberRange
import dev.tranethan.carry.custom.sampleCustomGame
import dev.tranethan.carry.data.GameMode
import dev.tranethan.carry.data.GameRecord
import dev.tranethan.carry.data.HistoryFile
import dev.tranethan.carry.data.SavedGame
import dev.tranethan.carry.data.Settings
import dev.tranethan.carry.engine.Operation
import dev.tranethan.carry.engine.PatternReport
import dev.tranethan.carry.patterns.Insights
import dev.tranethan.carry.patterns.sampleReport
import dev.tranethan.carry.settings.SettingsScreen
import dev.tranethan.carry.settings.Transfer
import dev.tranethan.carry.ui.theme.CarryTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CustomGameScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private var played: CustomGame? = null

    @Composable
    private fun Screen(
        initial: CustomGame = sampleCustomGame,
        presets: List<CustomGame> = emptyList(),
        insights: Insights = Insights(sampleReport),
    ) = CarryTheme { CustomGameScreen(initial, presets, insights, { played = it }, {}, {}, {}) }

    private fun showSmallWithLargeText(content: @Composable () -> Unit) = rule.setContent {
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 2f)) {
            Box(Modifier.size(360.dp, 640.dp)) { content() }
        }
    }

    @Test
    fun everyChoiceReachesTheGame() {
        rule.setContent { Screen() }
        rule.onNodeWithContentDescription("Division").performClick()
        rule.onNodeWithText("7").performClick()
        rule.onNodeWithText("9").performClick()
        rule.onNodeWithContentDescription("Second number from").performTextReplacement("20")
        rule.onNodeWithContentDescription("Second number to").performTextReplacement("3x0")
        rule.onNodeWithText("5\u00A0min").performScrollTo().performClick()
        rule.onNodeWithText("Play for 5 min").performClick()
        assertEquals(
            CustomGame(
                operations = setOf(Operation.MULTIPLICATION, Operation.DIVISION),
                firstFactors = setOf(8, 9, 12),
                secondFactors = NumberRange(20, 30),
                minutes = 5,
            ),
            played,
        )
    }

    @Test
    fun theLastOperationAndTheLastNumberStayPicked() {
        rule.setContent { Screen(sampleCustomGame.copy(firstFactors = setOf(7))) }
        rule.onNodeWithContentDescription("Multiplication").performClick().assertIsOn()
        rule.onNodeWithText("7").performClick().assertIsOn()
    }

    @Test
    fun aMissingNumberIsAskedFor() {
        rule.setContent { Screen() }
        rule.onNodeWithContentDescription("Second number to").performTextReplacement("")
        rule.onNodeWithText("Play for 2 min").assertDoesNotExist()
        rule.onNodeWithText("Save as preset").assertDoesNotExist()
        rule.onNodeWithText("Fill in every number to play").assertIsDisplayed()
    }

    @Test
    fun aDigitTypedIntoAFullFieldDoesNotPushOutTheLastOne() {
        rule.setContent { Screen(sampleCustomGame.copy(secondFactors = NumberRange(12, 9_876))) }
        val field = rule.onNodeWithContentDescription("Second number to")
        field.performTextInputSelection(TextRange(0))
        field.performTextInput("5")
        rule.onNodeWithText("Play for 2 min").performClick()
        assertEquals(NumberRange(12, 9_876), played?.secondFactors)
    }

    @Test
    fun digitsFromAnotherKeyboardLanguageCount() {
        rule.setContent { Screen() }
        rule.onNodeWithContentDescription("Second number to").performTextReplacement("٣٤")
        rule.onNodeWithText("Play for 2 min").performClick()
        assertEquals(NumberRange(12, 34), played?.secondFactors)
    }

    @Test
    fun onlySlowPatternsThatFitTheNumbersAreMixedIn() {
        rule.setContent { Screen() }
        rule.onNodeWithText("7 times two digits, 12 times two digits").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("7").performScrollTo().performClick().assertIsOff()
        rule.onNodeWithText("12 times two digits").performScrollTo().assertIsDisplayed()
        rule.onNode(hasText("12") and isToggleable()).performScrollTo().performClick().assertIsOff()
        rule.onNodeWithText("None of your slowest patterns fit these numbers.").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun numbersThatAreNotShownDoNotMakeANewPreset() {
        val addition = CustomGame(operations = setOf(Operation.ADDITION))
        rule.setContent { Screen(addition.copy(firstFactors = setOf(7)), presets = listOf(addition)) }
        rule.onNodeWithText("Saved").assertIsDisplayed()
        rule.onNodeWithText("Quick play numbers; 2\u00A0min; 40% slowest patterns").assertIsSelected()
    }

    @Test
    fun withoutSlowPatternsTheShareIsExplained() {
        rule.setContent { Screen(insights = Insights(PatternReport(emptyList(), emptyList(), emptyList()))) }
        rule.onNodeWithText("Once some patterns are ranked as slow, you can mix them in here.")
            .performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("40%").assertDoesNotExist()
    }

    @Test
    fun aPresetSaysWhenThereAreNoSlowPatternsYet() {
        val nothingSlow = Insights(PatternReport(emptyList(), emptyList(), emptyList()))
        rule.setContent { Screen(presets = listOf(sampleCustomGame), insights = nothingSlow) }
        rule.onNodeWithText("7, 8, 12 with 12 to 99; 2\u00A0min; 40% slowest patterns (none yet)").assertIsSelected()
    }

    @Test
    fun aPresetSaysWhenNoSlowPatternFitsItsNumbers() {
        val threes = sampleCustomGame.copy(firstFactors = setOf(3))
        rule.setContent { Screen(presets = listOf(threes)) }
        rule.onNodeWithText("3 with 12 to 99; 2\u00A0min; 40% slowest patterns (none fit these numbers)").assertIsDisplayed()
    }

    @Test
    fun aPresetIsDescribed() {
        rule.setContent { Screen(presets = listOf(sampleCustomGame, CustomGame(minutes = 0, slowShare = 0))) }
        rule.onNodeWithText("7, 8, 12 with 12 to 99; 2\u00A0min; 40% slowest patterns").assertIsSelected()
        rule.onNodeWithText("Quick play numbers; no limit").performClick().assertIsSelected()
        rule.onNodeWithText("Play with no limit").performClick()
        assertEquals(CustomGame(minutes = 0, slowShare = 0), played)
    }

    @Test
    fun theFormFitsASmallScreenWithLargeText() {
        showSmallWithLargeText { Screen(CustomGame()) }
        val play = rule.onNodeWithText("Play for 2 min").assertIsDisplayed().assertHeightIsAtLeast(56.dp)
        assertTrue(play.getUnclippedBoundsInRoot().bottom <= 640.dp)
        rule.onNodeWithText("No limit").performScrollTo().assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(100.dp)
        rule.onNodeWithText("13").performScrollTo().assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        rule.onNodeWithContentDescription("From your slowest patterns").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun settingsFitASmallScreenWithLargeText() {
        var transfer by mutableStateOf<Transfer?>(Transfer.Failed.NOT_IMPORTED)
        showSmallWithLargeText {
            CarryTheme {
                SettingsScreen(Settings(), {}, {}, {}, gameCount = 1, transfer, {}, {}, {}, { transfer = null }, {}, {})
            }
        }
        rule.onNodeWithText("1 2 3 on top").assertIsSelected()
        rule.onNodeWithText("7 8 9 on top").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Vibrate on each key").performScrollTo().assertIsDisplayed().assertIsOn()
        rule.onNodeWithText("Show time left").performScrollTo().assertIsDisplayed().assertIsOn()
        rule.onNodeWithText("Export history").performScrollTo().assertIsDisplayed().assertHeightIsAtLeast(56.dp)
        rule.onNodeWithText("Import history").performScrollTo().assertIsDisplayed().assertHeightIsAtLeast(56.dp)
        rule.onNodeWithText("The games could not be saved.", substring = true).performScrollTo().assertIsDisplayed()

        transfer = null
        rule.onNodeWithText("1 2 3 on top").performScrollTo()
        transfer = Transfer.Exported(5)
        rule.onNodeWithText("5 games exported.").assertIsDisplayed()

        rule.onNodeWithText("Delete all history").performScrollTo().assertIsDisplayed().assertHeightIsAtLeast(56.dp)

        transfer = Transfer.Ready(HistoryFile(List(5) { SavedGame(GameRecord(mode = GameMode.QUICK_PLAY, startedAt = 0, durationMillis = 0), emptyList()) }, Settings()), missing = 3)
        rule.onNodeWithText("Import 3 games?").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Import").performScrollTo().assertIsDisplayed().assertHeightIsAtLeast(56.dp)
        rule.onNodeWithText("Not now").performScrollTo().assertIsDisplayed().performClick()
        rule.onNodeWithText("Import 3 games?").assertDoesNotExist()
    }
}
