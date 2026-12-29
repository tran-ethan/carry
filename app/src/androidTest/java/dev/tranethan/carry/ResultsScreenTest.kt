package dev.tranethan.carry

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.tranethan.carry.engine.Attempt
import dev.tranethan.carry.engine.Operation
import dev.tranethan.carry.engine.Problem
import dev.tranethan.carry.results.Results
import dev.tranethan.carry.results.ResultsScreen
import dev.tranethan.carry.ui.theme.CarryTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ResultsScreenTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun everythingCanBeReachedOnASmallScreenWithLargeText() {
        val actions = mutableListOf<String>()
        val attempts = listOf(1_200, 1_100, 1_000).map {
            Attempt(Problem(it, Operation.DIVISION, 10), 9_000, 10L * it, solved = it != 1_200)
        }
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 2f)) {
                CarryTheme {
                    Box(Modifier.size(360.dp, 640.dp)) {
                        ResultsScreen(
                            Results(attempts, previousBest = 46, isSaved = false),
                            onPlayAgain = { actions += "again" },
                            onDone = { actions += "done" },
                        )
                    }
                }
            }
        }
        rule.onNodeWithText("Your best is 46").assertIsDisplayed()
        rule.onNodeWithText("This game could not be saved. Your phone may be out of space.").assertIsDisplayed()
        rule.onNode(hasText("1000 ÷ 10 = 100") and hasText("10.0\u00A0s")).performScrollTo().assertIsDisplayed()
        rule.onNode(hasText("1200 ÷ 10 = 120") and hasText("12.0\u00A0s, not solved")).performScrollTo().assertIsDisplayed()
        listOf("Play again", "Done").forEach {
            val button = rule.onNodeWithText(it).assertHeightIsAtLeast(56.dp)
            assertTrue(button.getUnclippedBoundsInRoot().bottom <= 640.dp)
            button.performClick()
        }
        assertEquals(listOf("again", "done"), actions)
    }

    @Test
    fun everyQuestionIsListedSlowestFirstWithTheTopFiveLarger() {
        val attempts = (1..40).map { Attempt(Problem(it, Operation.ADDITION, 50), 500, 1_000L + 100 * it) }
        rule.setContent { CarryTheme { ResultsScreen(Results(attempts, null), onPlayAgain = {}, onDone = {}) } }
        val rows = (40 downTo 1).map {
            rule.onNodeWithText("$it + 50 = ${it + 50}", useUnmergedTree = true).getUnclippedBoundsInRoot()
        }
        assertTrue(rows.zipWithNext().all { (slower, faster) -> slower.top < faster.top })
        val heights = rows.map { (it.bottom - it.top).value }
        assertTrue("$heights", heights.take(5).min() > heights.drop(5).max())
        rule.onNodeWithText("1 + 50 = 51").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Play again").assertIsDisplayed()
    }

    @Test
    fun aGameWithoutAnswersHasNothingToAverage() {
        rule.setContent { CarryTheme { ResultsScreen(Results(emptyList(), null), onPlayAgain = {}, onDone = {}) } }
        rule.assertScore(0)
        rule.onNodeWithText("on average").assertDoesNotExist()
        rule.onNodeWithText("Slowest this round").assertDoesNotExist()
    }
}
