package dev.tranethan.carry

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.down
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.lifecycle.Lifecycle
import androidx.test.espresso.Espresso.pressBack
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class GameFlowTest {
    @get:Rule(order = 0)
    val emptyDatabase = EmptyDatabase()

    @get:Rule(order = 1)
    val rule = createAndroidComposeRule<MainActivity>()

    @Before
    fun startQuickPlay() {
        rule.waitUntilAtLeastOneExists(hasText("Skip and just play"), 10_000)
        rule.skipCalibration()
        rule.onNodeWithText("Quick play").performClick()
    }

    @Test
    fun solvingQuestionsRaisesTheScore() {
        repeat(5) { solved ->
            rule.assertScore(solved)
            rule.solve()
        }
        rule.assertScore(5)
    }

    @Test
    fun aKeyReactsBeforeTheFingerLifts() {
        val answer = rule.currentProblem().answer.toString()
        answer.dropLast(1).forEach { rule.key(it.toString()).performClick() }
        rule.key(answer.takeLast(1)).performTouchInput { down(center) }
        rule.assertScore(1)
    }

    @Test
    fun goingToTheBackgroundPausesUntilThePlayerContinues() {
        val before = rule.currentProblem()
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        rule.onNodeWithText("Paused").assertIsDisplayed()
        rule.onNode(question).assertDoesNotExist()

        rule.onNodeWithText("Keep going").performClick()
        assertEquals(before, rule.currentProblem())
    }

    @Test
    fun backPausesFirstAndThenLeaves() {
        pressBack()
        rule.onNodeWithText("Paused").assertIsDisplayed()
        pressBack()
        rule.onNodeWithText("Quick play").assertIsDisplayed()
    }
}
