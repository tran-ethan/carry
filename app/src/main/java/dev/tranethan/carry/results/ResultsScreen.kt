package dev.tranethan.carry.results

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.tranethan.carry.R
import dev.tranethan.carry.engine.Attempt
import dev.tranethan.carry.engine.Operation
import dev.tranethan.carry.engine.Problem
import dev.tranethan.carry.ui.PrimaryButton
import dev.tranethan.carry.ui.SecondaryButton
import dev.tranethan.carry.ui.secondsText
import dev.tranethan.carry.ui.theme.CarryShapes
import dev.tranethan.carry.ui.theme.CarryTheme
import dev.tranethan.carry.ui.theme.CarryType

@Composable
fun ResultsScreen(results: Results, onPlayAgain: () -> Unit, onDone: () -> Unit) {
    BackHandler(onBack = onDone)
    val insets = WindowInsets.safeDrawing
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(
            Modifier
                .windowInsetsPadding(
                    insets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                        .add(WindowInsets(top = 8.dp))
                        .union(WindowInsets(top = 60.dp)),
                )
                .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                stringResource(if (results.isBest) R.string.best_yet else R.string.times_up),
                Modifier.semantics { heading() },
                style = CarryType.headline,
            )
            results.previousBest?.let { best ->
                Text(
                    stringResource(if (results.isBest) R.string.up_from else R.string.your_best, best),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!results.isSaved) Text(stringResource(R.string.not_saved))
        }
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface, CarryShapes.sheet)
                .windowInsetsPadding(
                    insets.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
                        .add(WindowInsets(bottom = 8.dp))
                        .union(WindowInsets(bottom = 28.dp)),
                )
                .padding(start = 20.dp, top = 20.dp, end = 20.dp),
        ) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                    Figure(results.score.toString(), stringResource(R.string.solved))
                    results.averageMillis?.let { Figure(secondsText(it), stringResource(R.string.on_average)) }
                }
                if (results.slowest.isNotEmpty()) Slowest(results.slowest)
            }
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton(stringResource(R.string.done), onDone, Modifier.weight(1f))
                PrimaryButton(stringResource(R.string.play_again), onPlayAgain, Modifier.weight(2f))
            }
        }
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
private fun Slowest(attempts: List<Attempt>) {
    HorizontalDivider(Modifier.padding(vertical = 14.dp))
    Text(
        stringResource(R.string.slowest_this_round),
        Modifier.semantics { heading() },
        style = CarryType.heading,
    )
    attempts.forEach { attempt ->
        Row(
            Modifier.fillMaxWidth().heightIn(min = 42.dp).semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "${attempt.problem} = ${attempt.problem.answer}",
                Modifier.weight(1f),
                style = CarryType.heading,
            )
            Text(secondsText(attempt.totalMillis))
        }
    }
}

@Preview(widthDp = 412, heightDp = 915)
@Composable
private fun ResultsScreenPreview() {
    val attempts = listOf(
        Attempt(Problem(7, Operation.MULTIPLICATION, 68), 5_000, 7_400),
        Attempt(Problem(143, Operation.SUBTRACTION, 76), 4_000, 6_000),
        Attempt(Problem(152, Operation.DIVISION, 8), 4_000, 5_600),
        Attempt(Problem(12, Operation.ADDITION, 30), 1_000, 1_500),
    )
    CarryTheme { ResultsScreen(Results(attempts, previousBest = 3), onPlayAgain = {}, onDone = {}) }
}
