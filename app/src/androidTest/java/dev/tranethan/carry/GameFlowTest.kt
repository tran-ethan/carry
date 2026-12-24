package dev.tranethan.carry

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.down
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.lifecycle.Lifecycle
import androidx.test.espresso.Espresso.pressBack
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.tranethan.carry.engine.Operation
import dev.tranethan.carry.engine.Problem
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GameFlowTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val questionPattern = Regex("""(\d+) ([+−×÷]) (\d+)""")
    private val question = SemanticsMatcher("shows a question") { node ->
        node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { questionPattern.matches(it.text) }
    }

    @Before
    fun startQuickPlay() = rule.onNodeWithText("Quick play").performClick().let {}

    @Test
    fun solvingQuestionsRaisesTheScore() {
        repeat(5) { solved ->
            assertScore(solved)
            currentProblem().answer.toString().forEach { key(it.toString()).performClick() }
        }
        assertScore(5)
    }

    @Test
    fun aKeyReactsBeforeTheFingerLifts() {
        val answer = currentProblem().answer.toString()
        answer.dropLast(1).forEach { key(it.toString()).performClick() }
        key(answer.takeLast(1)).performTouchInput { down(center) }
        assertScore(1)
    }

    @Test
    fun goingToTheBackgroundPausesUntilThePlayerContinues() {
        val before = currentProblem()
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        rule.onNodeWithText("Paused").assertIsDisplayed()
        rule.onNode(question).assertDoesNotExist()

        rule.onNodeWithText("Keep going").performClick()
        assertEquals(before, currentProblem())
    }

    @Test
    fun backPausesFirstAndThenLeaves() {
        pressBack()
        rule.onNodeWithText("Paused").assertIsDisplayed()
        pressBack()
        rule.onNodeWithText("Quick play").assertIsDisplayed()
    }

    private fun key(label: String) = rule.onNode(hasText(label) and hasClickAction())

    private fun assertScore(score: Int) =
        rule.onNode(hasText("solved") and hasText(score.toString())).assertExists()

    private fun currentProblem(): Problem {
        val text = rule.onNode(question).fetchSemanticsNode().config[SemanticsProperties.Text].single().text
        val (left, symbol, right) = questionPattern.matchEntire(text)!!.destructured
        return Problem(left.toInt(), Operation.entries.first { it.symbol == symbol }, right.toInt())
    }
}
