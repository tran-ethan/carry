package dev.tranethan.carry

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.tranethan.carry.engine.Operation
import dev.tranethan.carry.engine.Problem

private val questionPattern = Regex("""(\d+) ([+−×÷]) (\d+)""")

val question = SemanticsMatcher("shows a question") { node ->
    node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { questionPattern.matches(it.text) }
}

fun ComposeTestRule.skipCalibration() = onNodeWithText("Skip and just play").performClick()

fun ComposeTestRule.key(label: String) = onNode(hasText(label) and hasClickAction())

fun ComposeTestRule.assertScore(score: Int) =
    onNode(hasText("solved") and hasText(score.toString())).assertExists()

fun ComposeTestRule.currentProblem(): Problem {
    val text = onNode(question).fetchSemanticsNode().config[SemanticsProperties.Text].single().text
    val (left, symbol, right) = questionPattern.matchEntire(text)!!.destructured
    return Problem(left.toInt(), Operation.entries.first { it.symbol == symbol }, right.toInt())
}

fun ComposeTestRule.solve(): Problem =
    currentProblem().also { problem -> problem.answer.toString().forEach { key(it.toString()).performClick() } }
