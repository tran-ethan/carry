package dev.tranethan.carry.results

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.tranethan.carry.R
import dev.tranethan.carry.data.GameMode
import dev.tranethan.carry.engine.Attempt
import dev.tranethan.carry.engine.Operation
import dev.tranethan.carry.engine.Pattern
import dev.tranethan.carry.engine.PatternChange
import dev.tranethan.carry.engine.Problem
import dev.tranethan.carry.patterns.progressText
import dev.tranethan.carry.ui.PrimaryButton
import dev.tranethan.carry.ui.RodRow
import dev.tranethan.carry.ui.RodTimes
import dev.tranethan.carry.ui.SecondaryButton
import dev.tranethan.carry.ui.SheetPage
import dev.tranethan.carry.ui.longestMillis
import dev.tranethan.carry.ui.secondsText
import dev.tranethan.carry.ui.theme.CarryTheme
import dev.tranethan.carry.ui.theme.CarryType
import dev.tranethan.carry.ui.toTenths

private const val EMPHASIZED = 5

@Composable
fun ResultsScreen(results: Results, onPlayAgain: () -> Unit, onDone: () -> Unit) {
    BackHandler(onBack = onDone)
    SheetPage(
        topMargin = 60.dp,
        bottomMargin = 28.dp,
        top = {
            Column(
                Modifier.padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    title(results),
                    Modifier.semantics { heading() },
                    style = CarryType.headline.copy(lineHeight = 40.sp),
                )
                results.previousBest?.let { best ->
                    Text(
                        stringResource(if (results.isBest) R.string.up_from else R.string.your_best, best),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                results.ranking?.let {
                    Text(
                        if (it.isComplete) stringResource(R.string.calibration_done) else progressText(it.after),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!results.isSaved) Text(stringResource(R.string.not_saved))
                if (results.changes.isNotEmpty()) Changes(results.changes, anyFaster = results.biggestGain != null)
            }
        },
        sheet = {
            Figures(results)
            if (results.slowestFirst.isNotEmpty()) {
                Questions(stringResource(R.string.slowest_this_round), results.slowestFirst)
            } else if (results.score == 0) {
                Text(
                    stringResource(R.string.no_answers),
                    Modifier.padding(top = 12.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        buttons = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton(stringResource(R.string.done), onDone, Modifier.weight(1f))
                PrimaryButton(
                    stringResource(
                        when {
                            results.mode == GameMode.TRAINING -> R.string.train_again
                            results.ranking?.isComplete == true -> R.string.see_your_list
                            results.ranking != null -> R.string.play_another_round
                            else -> R.string.play_again
                        },
                    ),
                    onPlayAgain,
                    Modifier.weight(2f),
                )
            }
        },
    )
}

@Composable
private fun title(results: Results): String {
    val gain = results.biggestGain
    val ranking = results.ranking
    return when {
        gain != null -> stringResource(
            R.string.faster_at,
            secondsText(gain.gainMillis),
            gain.pattern.name.replaceFirstChar { it.lowercase() },
        )
        results.mode == GameMode.TRAINING -> stringResource(R.string.training_done)
        ranking != null && ranking.isComplete -> stringResource(R.string.list_ready)
        ranking != null && ranking.after > ranking.before ->
            (ranking.after - ranking.before).let { pluralStringResource(R.plurals.more_ranked, it, it) }
        results.isBest -> stringResource(R.string.best_yet)
        results.custom?.minutes == 0 -> stringResource(R.string.all_done)
        else -> stringResource(R.string.times_up)
    }
}

@Composable
private fun Changes(changes: List<PatternChange>, anyFaster: Boolean) {
    val rods = changes.map { RodTimes(it.usualMillis, it.afterMillis, it.beforeMillis) }
    val longest = rods.longestMillis()
    Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        changes.forEachIndexed { index, change ->
            val after = secondsText(toTenths(change.afterMillis))
            val isFaster = change.gainMillis > 0
            RodRow(
                label = change.pattern.name,
                figure = if (change.gainMillis == 0L) {
                    stringResource(R.string.no_change, after)
                } else {
                    stringResource(R.string.before_to_after, secondsText(toTenths(change.beforeMillis)), after)
                },
                times = rods[index],
                longestMillis = longest,
                rodHeight = 28.dp,
                figureColor = if (isFaster) CarryTheme.colors.gain else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            stringResource(if (anyFaster) R.string.outline_legend else R.string.mixed_into_next),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = CarryType.small,
        )
    }
}

@Composable
internal fun Figures(results: Results) {
    Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
        Figure(results.score.toString(), stringResource(R.string.solved))
        results.averageMillis?.let { Figure(secondsText(it), stringResource(R.string.on_average)) }
    }
}

@Composable
private fun Figure(value: String, label: String) {
    Row(
        Modifier.semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            value,
            Modifier.alignByBaseline(),
            style = CarryType.key.copy(fontSize = 40.sp, lineHeight = 44.sp),
        )
        Text(
            label,
            Modifier.alignByBaseline(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = CarryType.small,
        )
    }
}

@Composable
internal fun Questions(title: String, attempts: List<Attempt>) {
    HorizontalDivider(Modifier.padding(vertical = 14.dp))
    Text(
        title,
        Modifier.semantics { heading() },
        style = CarryType.heading,
    )
    attempts.take(EMPHASIZED).forEach { QuestionRow(it, isEmphasized = true) }
    if (attempts.size > EMPHASIZED) {
        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        attempts.drop(EMPHASIZED).forEach { QuestionRow(it, isEmphasized = false) }
    }
}

@Composable
private fun QuestionRow(attempt: Attempt, isEmphasized: Boolean) {
    val color = with(MaterialTheme.colorScheme) { if (isEmphasized) onSurface else onSurfaceVariant }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = if (isEmphasized) 42.dp else 32.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "${attempt.problem} = ${attempt.problem.answer}",
            Modifier.weight(1f),
            color = color,
            style = if (isEmphasized) CarryType.heading else CarryType.body,
        )
        val time = secondsText(attempt.totalMillis)
        Text(
            when {
                attempt.excluded -> stringResource(R.string.paused)
                attempt.solved -> time
                else -> stringResource(R.string.not_solved, time)
            },
            color = color,
            style = if (isEmphasized) CarryType.bodyStrong else CarryType.body,
        )
    }
}

internal val sampleAttempts = listOf(
    Attempt(Problem(7, Operation.MULTIPLICATION, 68), 5_000, 7_400),
    Attempt(Problem(143, Operation.SUBTRACTION, 76), 4_000, 6_000),
    Attempt(Problem(152, Operation.DIVISION, 8), 4_000, 5_600),
    Attempt(Problem(12, Operation.ADDITION, 30), 1_000, 1_500),
    Attempt(Problem(96, Operation.DIVISION, 12), 3_000, 4_100),
    Attempt(Problem(58, Operation.ADDITION, 67), 2_000, 3_200),
    Attempt(Problem(4, Operation.MULTIPLICATION, 25), 1_500, 2_300),
)

internal val sampleTraining = Results(
    sampleAttempts,
    previousBest = null,
    mode = GameMode.TRAINING,
    changes = listOf(
        PatternChange(Pattern.timesTwoDigits(7), 4_100.0, 6_100.0, 5_200.0),
        PatternChange(Pattern.subtractingWithBorrow, 3_200.0, 4_300.0, 3_900.0),
        PatternChange(Pattern.dividingBy(8), 3_300.0, 4_000.0, 4_000.0),
    ),
)

@Preview(widthDp = 412, heightDp = 915)
@Composable
private fun ResultsScreenPreview() {
    CarryTheme { ResultsScreen(Results(sampleAttempts, previousBest = 3), onPlayAgain = {}, onDone = {}) }
}

@Preview(widthDp = 412, heightDp = 915)
@Composable
private fun TrainingResultsPreview() {
    CarryTheme { ResultsScreen(sampleTraining, onPlayAgain = {}, onDone = {}) }
}
