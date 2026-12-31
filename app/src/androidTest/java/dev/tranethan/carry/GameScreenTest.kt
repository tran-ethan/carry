package dev.tranethan.carry

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.tranethan.carry.engine.Operation
import dev.tranethan.carry.engine.Problem
import dev.tranethan.carry.engine.Question
import dev.tranethan.carry.game.ANSWER_BOX_TAG
import dev.tranethan.carry.game.Game
import dev.tranethan.carry.game.GameScreen
import dev.tranethan.carry.ui.theme.CarryTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GameScreenTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun aSecondThumbCountsBeforeTheFirstLifts() {
        val game = Game(clock = { 0 }) { Question(Problem(7, Operation.MULTIPLICATION, 86)) }
        rule.setContent {
            CarryTheme { GameScreen(game, onPause = {}, onResume = {}, onLeave = {}) }
        }
        val one = rule.onNodeWithText("1").fetchSemanticsNode().boundsInRoot.center
        val three = rule.onNodeWithText("3").fetchSemanticsNode().boundsInRoot.center
        rule.onRoot().performTouchInput {
            down(0, one)
            down(1, three)
            up(0)
            down(0, three + Offset(5f, 5f))
            up(0)
            up(1)
        }
        assertEquals("133", game.typed)
    }

    @Test
    fun aTapBetweenTwoKeysCounts() {
        val game = Game(clock = { 0 }) { Question(Problem(7, Operation.MULTIPLICATION, 86)) }
        rule.setContent {
            CarryTheme { GameScreen(game, onPause = {}, onResume = {}, onLeave = {}) }
        }
        val five = rule.onNodeWithText("5").fetchSemanticsNode().boundsInRoot
        val six = rule.onNodeWithText("6").fetchSemanticsNode().boundsInRoot
        val eight = rule.onNodeWithText("8").fetchSemanticsNode().boundsInRoot
        rule.onRoot().performTouchInput {
            click(Offset(five.right + 2, five.center.y))
            click(Offset(six.left - 2, six.center.y))
            click(Offset(five.center.x, five.bottom + 2))
            click(Offset(eight.center.x, eight.top - 2))
        }
        assertEquals("5658", game.typed)
    }

    @Test
    fun theQuestionAndTheAnswerAreReadOut() {
        val game = Game(clock = { 0 }) { Question(Problem(96, Operation.DIVISION, 8)) }
        rule.setContent {
            CarryTheme { GameScreen(game, onPause = {}, onResume = {}, onLeave = {}) }
        }
        rule.onNodeWithContentDescription("96 divided by 8").assertIsDisplayed()
        rule.runOnIdle { game.digit(4) }
        rule.onNodeWithContentDescription("Your answer: 4").assertIsDisplayed()
    }

    @Test
    fun everyButtonFitsASmallScreenWithLargeTextWhilePaused() {
        val game = Game(clock = { 0 }) { Question(Problem(7, Operation.MULTIPLICATION, 86)) }
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 2f)) {
                CarryTheme {
                    Box(Modifier.size(360.dp, 640.dp)) {
                        GameScreen(game, onPause = {}, onResume = {}, onLeave = {})
                    }
                }
            }
        }
        rule.waitForIdle()
        rule.runOnIdle { game.pause() }
        rule.onNodeWithText("Keep going").assertHeightIsAtLeast(56.dp)
        rule.onNodeWithText("1").assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun theLongestQuestionFitsASmallScreenWithLargeText() {
        val game = Game(clock = { 0 }) { Question(Problem(1200, Operation.DIVISION, 12)) }
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 2f)) {
                CarryTheme {
                    Box(Modifier.size(360.dp, 640.dp)) {
                        GameScreen(game, onPause = {}, onResume = {}, onLeave = {})
                    }
                }
            }
        }
        val layouts = mutableListOf<TextLayoutResult>()
        rule.onNodeWithText("1200 ÷ 12").performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        assertFalse(layouts.single().hasVisualOverflow)
        val zero = rule.onNode(hasText("0") and hasClickAction())
        zero.assertHeightIsAtLeast(48.dp).assertIsDisplayed()

        val answerBox = rule.onNodeWithTag(ANSWER_BOX_TAG).assertHeightIsEqualTo(80.dp).getUnclippedBoundsInRoot()
        assertTrue(answerBox.bottom <= rule.onNodeWithText("1").getUnclippedBoundsInRoot().top)
        assertTrue(zero.getUnclippedBoundsInRoot().bottom <= 640.dp)
    }

    @Test
    fun whenTimeRunsOutTheQuestionIsHidden() {
        var now = 0L
        val game = Game(clock = { now }) { Question(Problem(7, Operation.MULTIPLICATION, 86)) }
        rule.setContent {
            CarryTheme { GameScreen(game, onPause = {}, onResume = {}, onLeave = {}) }
        }
        rule.onNodeWithText("2:00").assertIsDisplayed()

        now = 36_000
        rule.runOnIdle { game.tick() }
        rule.onNodeWithText("1:24").assertIsDisplayed()

        now = 120_000
        rule.runOnIdle { game.tick() }
        rule.onNodeWithText("0:00").assertIsDisplayed()
        rule.onNodeWithText("7 × 86").assertDoesNotExist()
        rule.onNodeWithText("Time’s up").assertIsDisplayed()
    }

    @Test
    fun aHiddenTimeLeftStillRunsOut() {
        var now = 0L
        val game = Game(clock = { now }) { Question(Problem(7, Operation.MULTIPLICATION, 86)) }
        rule.setContent {
            CarryTheme { GameScreen(game, onPause = {}, onResume = {}, onLeave = {}, showsTimeLeft = false) }
        }
        rule.onNodeWithText("7 × 86").assertIsDisplayed()
        rule.onNodeWithText("2:00").assertDoesNotExist()

        now = 120_000
        rule.runOnIdle { game.tick() }
        rule.onNodeWithText("0:00").assertDoesNotExist()
        rule.onNodeWithText("Time’s up").assertIsDisplayed()
    }

    @Test
    fun aGameWithNoLimitStillShowsTheTimePlayed() {
        val game = Game(clock = { 0 }, durationMillis = null) { Question(Problem(7, Operation.MULTIPLICATION, 86)) }
        rule.setContent {
            CarryTheme { GameScreen(game, onPause = {}, onResume = {}, onLeave = {}, showsTimeLeft = false) }
        }
        rule.onNodeWithText("0:00").assertIsDisplayed()
    }
}
