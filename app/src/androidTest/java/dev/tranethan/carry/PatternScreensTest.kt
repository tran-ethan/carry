package dev.tranethan.carry

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.tranethan.carry.calibration.CalibrationScreen
import dev.tranethan.carry.data.GameMode
import dev.tranethan.carry.engine.Calibration
import dev.tranethan.carry.engine.PatternReport
import dev.tranethan.carry.home.HomeScreen
import dev.tranethan.carry.patterns.Insights
import dev.tranethan.carry.patterns.PatternDetailScreen
import dev.tranethan.carry.patterns.PatternsScreen
import dev.tranethan.carry.patterns.sampleDetail
import dev.tranethan.carry.patterns.sampleReport
import dev.tranethan.carry.results.Results
import dev.tranethan.carry.results.ResultsScreen
import dev.tranethan.carry.results.sampleTraining
import dev.tranethan.carry.ui.Tab
import dev.tranethan.carry.ui.Tabs
import dev.tranethan.carry.ui.theme.CarryTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PatternScreensTest {
    @get:Rule
    val rule = createComposeRule()

    private val insights = Insights(sampleReport)

    private fun showSmallWithLargeText(content: @Composable () -> Unit) = rule.setContent {
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 2f)) {
            CarryTheme { Box(Modifier.size(360.dp, 640.dp)) { content() } }
        }
    }

    private fun assertButtonFits(text: String) {
        val button = rule.onNodeWithText(text).assertHeightIsAtLeast(48.dp).assertIsDisplayed()
        assertTrue(button.getUnclippedBoundsInRoot().bottom <= 640.dp)
    }

    private fun linesOf(text: String): List<String> {
        val layouts = mutableListOf<TextLayoutResult>()
        rule.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult].action!!(layouts)
        val layout = layouts.single()
        return List(layout.lineCount) { text.substring(layout.getLineStart(it), layout.getLineEnd(it)) }
    }

    @Test
    fun calibrationFits() {
        showSmallWithLargeText { CalibrationScreen(Calibration.LENGTH, onStart = {}, onSkip = {}) }
        assertButtonFits("Start")
        assertButtonFits("Skip and just play")
        rule.onNodeWithText("About 13 minutes", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun homeFits() {
        showSmallWithLargeText { HomeScreen(best = 46, insights, {}, {}, {}, {}, {}, {}) }
        rule.onNodeWithText("Choose different patterns").performScrollTo().assertIsDisplayed()
        assertButtonFits("Custom game")
        rule.onNode(hasText("Quick play") and hasText("46")).assertIsDisplayed()
    }

    @Test
    fun homeShowsTheNumberItsListIsSortedBy() {
        rule.setContent { CarryTheme { HomeScreen(best = 46, insights, {}, {}, {}, {}, {}, {}) } }
        rule.onNodeWithText("These three slow you down the most").assertIsDisplayed()
        rule.onNode(hasText("7 times two digits") and hasText("49% slower")).assertIsDisplayed()
        rule.onNode(hasText("Dividing by 8") and hasText("21% slower")).assertIsDisplayed()
    }

    @Test
    fun onePatternIsTrainedAsThisOne() {
        val one = insights.slowest.take(1).map { it.pattern }
        rule.setContent { CarryTheme { PatternsScreen(insights, one, {}, {}, {}, {}) } }
        rule.onNodeWithText("Train this one").assertIsDisplayed()
    }

    @Test
    fun theListFits() {
        showSmallWithLargeText { PatternsScreen(insights, insights.slowest.map { it.pattern }, {}, {}, {}, {}) }
        assertButtonFits("Train these 3")
        rule.onNodeWithContentDescription("Train Adding a number ending in 8")
            .performScrollTo().assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        rule.onNodeWithText("9 other patterns are on pace. 3 need more questions before they can be ranked.")
            .performScrollTo().assertIsDisplayed()
    }

    @Test
    fun patternNamesOnlyBreakBetweenWords() {
        showSmallWithLargeText { PatternsScreen(insights, emptyList(), {}, {}, {}, {}) }
        sampleReport.slow.map { it.pattern.name }.forEach { name ->
            val lines = linesOf(name)
            assertTrue("$lines", lines.dropLast(1).all { it.endsWith(" ") })
        }
    }

    @Test
    fun everyTabFitsOnOneLine() {
        showSmallWithLargeText { Tabs(Tab.PATTERNS, onSelect = {}) }
        listOf("Play", "Patterns", "History").forEach { assertEquals(listOf(it), linesOf(it)) }
    }

    @Test
    fun theDetailFits() {
        showSmallWithLargeText { PatternDetailScreen(sampleDetail, onTrain = {}, onBack = {}) }
        assertButtonFits("Train only this")
        rule.onNode(hasText("7 × 21") and hasText("3.2\u00A0s")).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun trainingResultsFit() {
        showSmallWithLargeText { ResultsScreen(sampleTraining, onPlayAgain = {}, onDone = {}) }
        assertButtonFits("Train again")
        rule.onNode(hasText("Dividing by 8") and hasText("4.0\u00A0s, no change")).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("152 ÷ 8 = 19").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun theButtonsAfterACalibrationAreTheSameHeight() {
        val results = Results(emptyList(), previousBest = null, mode = GameMode.CALIBRATION)
        rule.setContent {
            CarryTheme { Box(Modifier.size(360.dp, 640.dp)) { ResultsScreen(results, onPlayAgain = {}, onDone = {}) } }
        }
        val done = rule.onNodeWithText("Done").getUnclippedBoundsInRoot()
        val list = rule.onNodeWithText("See your list").getUnclippedBoundsInRoot()
        assertEquals(done.bottom - done.top, list.bottom - list.top)
    }

    @Test
    fun oneQuestionLeftIsNotPlural() {
        rule.setContent { CarryTheme { CalibrationScreen(questionsLeft = 1, onStart = {}, onSkip = {}) } }
        rule.onNodeWithText("1 more question to find what slows you down").assertIsDisplayed()
    }

    @Test
    fun aRodIsReadOutWithItsPattern() {
        rule.setContent { CarryTheme { ResultsScreen(sampleTraining, onPlayAgain = {}, onDone = {}) } }
        rule.onNode(
            hasText("7 times two digits") and hasContentDescription("5.2\u00A0s, usual pace 4.1\u00A0s, before 6.1\u00A0s"),
        ).assertIsDisplayed()
    }

    @Test
    fun aPlayerWithNothingSlowIsNotAskedToTrain() {
        val report = PatternReport(slow = emptyList(), onPace = sampleReport.onPace, needsMore = emptyList())
        rule.setContent { CarryTheme { PatternsScreen(Insights(report), emptyList(), {}, {}, {}, {}) } }
        rule.onNodeWithText("You are at your usual pace on every pattern.").assertIsDisplayed()
        rule.onNodeWithText("9 patterns are on pace.").assertIsDisplayed()
        rule.onNodeWithText("Find what slows you down").assertDoesNotExist()
    }
}
