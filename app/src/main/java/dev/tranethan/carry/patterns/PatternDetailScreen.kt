package dev.tranethan.carry.patterns

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.tranethan.carry.R
import dev.tranethan.carry.engine.Operation
import dev.tranethan.carry.engine.Pattern
import dev.tranethan.carry.engine.PatternCause
import dev.tranethan.carry.engine.PatternDetail
import dev.tranethan.carry.engine.Problem
import dev.tranethan.carry.engine.ProblemTime
import dev.tranethan.carry.ui.PaceRod
import dev.tranethan.carry.ui.PrimaryButton
import dev.tranethan.carry.ui.RodRow
import dev.tranethan.carry.ui.RodTimes
import dev.tranethan.carry.ui.SheetPage
import dev.tranethan.carry.ui.longestMillis
import dev.tranethan.carry.ui.secondsText
import dev.tranethan.carry.ui.theme.CarryTheme
import dev.tranethan.carry.ui.theme.CarryType
import dev.tranethan.carry.ui.toTenths

private const val PROBLEMS_SHOWN = 6

@Composable
fun PatternDetailScreen(detail: PatternDetail, onTrain: () -> Unit, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    SheetPage(
        topMargin = 40.dp,
        bottomMargin = 24.dp,
        top = {
            IconButton(onBack, Modifier.padding(start = 8.dp).size(48.dp)) {
                Icon(
                    painterResource(R.drawable.ic_back),
                    stringResource(R.string.back_to_patterns),
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Column(Modifier.padding(start = 20.dp, top = 4.dp, end = 20.dp, bottom = 24.dp)) {
                Text(
                    detail.score.pattern.name,
                    Modifier.semantics { heading() },
                    style = CarryType.title,
                )
                Text(paceText(detail), Modifier.padding(top = 6.dp, bottom = 24.dp))
                WhatSlowsYou(detail)
            }
        },
        sheet = { Problems(detail.problems) },
        buttons = { PrimaryButton(stringResource(R.string.train_only_this), onTrain, Modifier.fillMaxWidth()) },
    )
}

@Composable
private fun paceText(detail: PatternDetail) = buildAnnotatedString {
    val time = secondsText(toTenths(detail.score.playerMillis))
    val text = stringResource(R.string.you_take, time, secondsText(toTenths(detail.score.usualMillis)))
    val start = text.indexOf(time)
    append(text)
    addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, start + time.length)
}

@Composable
private fun WhatSlowsYou(detail: PatternDetail) {
    val usual = detail.score.usualMillis
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val cause = detail.cause
        val rows = if (cause == null) {
            listOf(stringResource(R.string.your_time) to RodTimes(detail.score))
        } else {
            val words = wordsFor(cause.pattern)
            Text(words.text(words.cause), Modifier.semantics { heading() }, style = CarryType.heading)
            listOf(
                words.text(words.with) to RodTimes(usual, cause.withMillis),
                words.text(words.without) to RodTimes(usual, cause.withoutMillis),
            )
        }
        val longest = rows.map { it.second }.longestMillis()
        rows.forEach { (label, times) ->
            RodRow(label, secondsText(toTenths(times.millis)), times, longest, rodHeight = 24.dp)
        }

        val thinking = toTenths(detail.firstDigitMillis)
        val typing = toTenths(detail.score.playerMillis) - thinking
        Text(
            stringResource(
                if (thinking > typing) R.string.mostly_thinking else R.string.thinking_and_typing,
                secondsText(thinking),
                secondsText(typing),
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = CarryType.small,
        )
    }
}

private class CauseWords(
    @param:StringRes val cause: Int,
    @param:StringRes val with: Int,
    @param:StringRes val without: Int,
    val number: String = "",
) {
    @Composable
    fun text(@StringRes id: Int) = stringResource(id, number)
}

private fun wordsFor(pattern: Pattern): CauseWords {
    val number = pattern.id.substringAfterLast('_')
    return when (pattern) {
        Pattern.addingWithCarry, Pattern.multiplyingWithCarry ->
            CauseWords(R.string.carry_cause, R.string.carry_with, R.string.when_you_do_not)
        Pattern.subtractingWithBorrow ->
            CauseWords(R.string.borrow_cause, R.string.borrow_with, R.string.when_you_do_not)
        Pattern.addingAcross100, Pattern.subtractingAcross100 ->
            CauseWords(R.string.across_100_cause, R.string.across_100_with, R.string.when_you_do_not)
        Pattern.dividingToLargeAnswer ->
            CauseWords(R.string.large_answer_cause, R.string.large_answer_with, R.string.when_it_is_not)
        else -> when (pattern.operation) {
            Operation.MULTIPLICATION ->
                CauseWords(R.string.times_cause, R.string.times_with, R.string.when_you_do_not, number)
            Operation.DIVISION ->
                CauseWords(R.string.divide_cause, R.string.divide_with, R.string.when_you_do_not, number)
            else -> CauseWords(R.string.ending_cause, R.string.ending_with, R.string.when_it_does_not, number)
        }
    }
}

@Composable
private fun Problems(problems: List<ProblemTime>) {
    val shown = problems.take(PROBLEMS_SHOWN)
    Row(Modifier.padding(bottom = 4.dp)) {
        Text(
            stringResource(R.string.your_problems),
            Modifier.weight(1f).alignByBaseline().semantics { heading() },
            style = CarryType.heading,
        )
        if (problems.size > shown.size) {
            Text(
                stringResource(R.string.shown_of_total, shown.size, problems.size),
                Modifier.alignByBaseline(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = CarryType.small,
            )
        }
    }
    val times = shown.map { secondsText(toTenths(it.millis)) }
    val longest = shown.map { RodTimes(it.usualMillis, it.millis) }.longestMillis()
    // Both columns are as wide as their longest text, or the rods would start and scale differently.
    val problemWidth = widthOf(shown.map { it.problem.toString() }, CarryType.heading, atLeast = 66.dp)
    val timeWidth = widthOf(times, CarryType.body, atLeast = 32.dp)
    shown.forEachIndexed { index, item ->
        Row(
            Modifier.fillMaxWidth().heightIn(min = 42.dp).semantics(mergeDescendants = true) {},
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(item.problem.toString(), Modifier.width(problemWidth), style = CarryType.heading, maxLines = 1)
            PaceRod(RodTimes(item.usualMillis, item.millis), longest, 16.dp, Modifier.weight(1f))
            Text(times[index], Modifier.width(timeWidth), textAlign = TextAlign.End, maxLines = 1)
        }
    }
}

@Composable
private fun widthOf(texts: List<String>, style: TextStyle, atLeast: Dp): Dp {
    val measurer = rememberTextMeasurer()
    val widest = texts.maxOfOrNull { measurer.measure(it, style, maxLines = 1).size.width } ?: 0
    return with(LocalDensity.current) { widest.toDp() + 1.dp }.coerceAtLeast(atLeast)
}

internal val sampleDetail = PatternDetail(
    score = sampleReport.slow.first(),
    cause = PatternCause(Pattern.multiplyingWithCarry, 7_100.0, 3_600.0),
    firstDigitMillis = 5_000.0,
    problems = listOf(86 to 8_400, 68 to 7_100, 47 to 6_600, 59 to 6_200, 51 to 4_000, 21 to 3_200, 31 to 3_100)
        .map { (other, millis) -> ProblemTime(Problem(7, Operation.MULTIPLICATION, other), 4_100.0, millis.toDouble()) },
)

@Preview(widthDp = 412, heightDp = 915)
@Composable
private fun PatternDetailScreenPreview() {
    CarryTheme { PatternDetailScreen(sampleDetail, onTrain = {}, onBack = {}) }
}
