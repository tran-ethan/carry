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
import dev.tranethan.carry.engine.Pattern
import dev.tranethan.carry.engine.PatternReport
import dev.tranethan.carry.engine.PatternScore
import dev.tranethan.carry.home.HomeScreen
import dev.tranethan.carry.patterns.Insights
import dev.tranethan.carry.patterns.PatternDetailScreen
import dev.tranethan.carry.patterns.PatternsScreen
import dev.tranethan.carry.patterns.sampleDetail
import dev.tranethan.carry.patterns.sampleReport
import dev.tranethan.carry.results.RankingProgress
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
    fun homeFits() {
        showSmallWithLargeText { HomeScreen(best = 46, insights, {}, {}, {}, {}, {}) }
        rule.onNodeWithText("Choose different patterns").performScrollTo().assertIsDisplayed()
        assertButtonFits("Custom game")
        rule.onNode(hasText("Quick play") and hasText("46")).assertIsDisplayed()
    }

    @Test
    fun homeShowsTheNumberItsListIsSortedBy() {
        rule.setContent { CarryTheme { HomeScreen(best = 46, insights, {}, {}, {}, {}, {}) } }
        rule.onNodeWithText("These three slow you down the most").assertIsDisplayed()
        rule.onNode(hasText("7 times two digits") and hasText("49% slower")).assertIsDisplayed()
        rule.onNode(hasText("Dividing by 8") and hasText("21% slower")).assertIsDisplayed()
    }

    @Test
    fun homeSaysHowMuchIsRanked() {
        var shown by mutableStateOf(Insights(PatternReport(emptyList(), emptyList(), Pattern.all)))
        rule.setContent { CarryTheme { HomeScreen(best = null, shown, {}, {}, {}, {}, {}) } }
        rule.onNodeWithText("Calibrate gets you there sooner.", substring = true).assertIsDisplayed()

        shown = Insights(PatternReport(emptyList(), sampleReport.onPace, sampleReport.needsMore))
        rule.onNodeWithText("9 of 31 patterns ranked so far. Nothing has slowed you down so far.").assertIsDisplayed()

        shown = insights
        rule.onNodeWithText("15 of 31 patterns ranked so far.", substring = true).assertIsDisplayed()

        shown = Insights(sampleReport.copy(needsMore = emptyList()))
        rule.onNodeWithText("ranked so far", substring = true).assertDoesNotExist()
    }

    @Test
    fun onePatternIsTrainedAsThisOne() {
        val one = insights.slowest.take(1).map { it.pattern }
        rule.setContent { CarryTheme { PatternsScreen(insights, one, {}, {}, {}) } }
        rule.onNodeWithText("Train this one").assertIsDisplayed()
    }

    @Test
    fun theListFits() {
        showSmallWithLargeText { PatternsScreen(insights, insights.slowest.map { it.pattern }, {}, {}, {}) }
        assertButtonFits("Train these 3")
        rule.onNodeWithContentDescription("Train Adding a number ending in 8")
            .performScrollTo().assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        rule.onNodeWithText("9 other patterns are on pace. 3 need more questions before they can be ranked. " +
            "Calibrate asks only about these.")
            .performScrollTo().assertIsDisplayed()
    }

    @Test
    fun patternNamesOnlyBreakBetweenWords() {
        showSmallWithLargeText { PatternsScreen(insights, emptyList(), {}, {}, {}) }
        sampleReport.slow.map { it.pattern.name }.forEach { name ->
            val lines = linesOf(name)
            assertTrue("$lines", lines.dropLast(1).all { it.endsWith(" ") })
        }
    }

    @Test
    fun calibrationFits() {
        val report = sampleReport.copy(needsMore = Pattern.all - sampleReport.onPace.map { it.pattern }.toSet())
        val answered = mapOf(Pattern.dividingBy(12) to 5, Pattern.timesTwoDigits(11) to 8)
        showSmallWithLargeText { CalibrationScreen(Insights(report, answered = answered), onStart = {}) }
        assertButtonFits("Start a round")
        rule.onNode(hasText("Dividing by 12") and hasText("3 to go")).performScrollTo().assertIsDisplayed()
        rule.onNode(hasText("11 times two digits") and hasText("1 to go")).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun calibrationIsOverOnceEverythingIsRanked() {
        val report = PatternReport(emptyList(), Pattern.all.map { PatternScore(it, 9, 3_000.0, 0.0) }, emptyList())
        rule.setContent { CarryTheme { CalibrationScreen(Insights(report), onStart = {}) } }
        rule.onNodeWithText("Every pattern is ranked.").assertIsDisplayed()
        rule.onNodeWithText("31 of 31 patterns ranked so far.").assertIsDisplayed()
        rule.onNodeWithText("Start a round").assertDoesNotExist()
    }

    @Test
    fun aRoundEndsWithWhatItRanked() {
        var ranking by mutableStateOf(RankingProgress(before = 9, after = 14))
        rule.setContent {
            val results = Results(emptyList(), previousBest = null, mode = GameMode.CALIBRATION, ranking = ranking)
            CarryTheme { ResultsScreen(results, onPlayAgain = {}, onDone = {}) }
        }
        rule.onNodeWithText("5 more patterns ranked").assertIsDisplayed()
        rule.onNodeWithText("14 of 31 patterns ranked so far.").assertIsDisplayed()
        rule.onNodeWithText("Play another round").assertIsDisplayed()

        ranking = RankingProgress(before = 14, after = 14)
        rule.onNodeWithText("Time’s up").assertIsDisplayed()

        ranking = RankingProgress(before = 30, after = 31)
        rule.onNodeWithText("Your list is ready").assertIsDisplayed()
        rule.onNodeWithText("See your list").assertIsDisplayed()
    }

    @Test
    fun everyTabFitsOnOneLine() {
        showSmallWithLargeText { Tabs(Tab.CALIBRATE, onSelect = {}) }
        listOf("Play", "Calibrate", "Patterns", "History").forEach { assertEquals(listOf(it), linesOf(it)) }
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
    fun aRodIsReadOutWithItsPattern() {
        rule.setContent { CarryTheme { ResultsScreen(sampleTraining, onPlayAgain = {}, onDone = {}) } }
        rule.onNode(
            hasText("7 times two digits") and hasContentDescription("5.2\u00A0s, usual pace 4.1\u00A0s, before 6.1\u00A0s"),
        ).assertIsDisplayed()
    }

    @Test
    fun aPlayerWithNothingSlowIsNotAskedToTrain() {
        val report = PatternReport(slow = emptyList(), onPace = sampleReport.onPace, needsMore = emptyList())
        rule.setContent { CarryTheme { PatternsScreen(Insights(report), emptyList(), {}, {}, {}) } }
        rule.onNodeWithText("You are at your usual pace on every pattern.").assertIsDisplayed()
        rule.onNodeWithText("9 patterns are on pace.").assertIsDisplayed()
        rule.onNodeWithText("Calibrate asks only about these", substring = true).assertDoesNotExist()
    }
}
