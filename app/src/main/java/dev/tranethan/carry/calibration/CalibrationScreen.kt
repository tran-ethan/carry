package dev.tranethan.carry.calibration

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.tranethan.carry.R
import dev.tranethan.carry.engine.Calibration
import dev.tranethan.carry.engine.Pattern
import dev.tranethan.carry.engine.PatternRanker
import dev.tranethan.carry.patterns.Insights
import dev.tranethan.carry.patterns.progressText
import dev.tranethan.carry.patterns.sampleReport
import dev.tranethan.carry.ui.PrimaryButton
import dev.tranethan.carry.ui.theme.CarryShapes
import dev.tranethan.carry.ui.theme.CarryTheme
import dev.tranethan.carry.ui.theme.CarryType

@Composable
fun CalibrationScreen(insights: Insights, onStart: () -> Unit, modifier: Modifier = Modifier) {
    val insets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(insets.add(WindowInsets(top = 8.dp)).union(WindowInsets(top = 52.dp)))
            .padding(horizontal = 20.dp),
    ) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(R.string.calibration_title),
                Modifier.semantics { heading() },
                style = CarryType.title,
            )
            if (insights.isEverythingRanked) {
                Text(stringResource(R.string.calibration_done))
            } else {
                Text(stringResource(R.string.calibration_about))
                if (!insights.isAnythingRanked) Text(stringResource(R.string.calibration_rounds))
            }
            Progress(insights)
            if (insights.answered.isNotEmpty() && !insights.isEverythingRanked) Missing(insights)
        }
        if (!insights.isEverythingRanked) {
            PrimaryButton(
                stringResource(R.string.start_round),
                onStart,
                Modifier.padding(top = 8.dp, bottom = 16.dp).fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun Progress(insights: Insights) {
    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(16.dp)
                .clip(CarryShapes.rod)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(insights.report.rankedCount.toFloat() / Pattern.all.size)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.onBackground, CarryShapes.rod),
            )
        }
        Text(progressText(insights.report.rankedCount), style = CarryType.bodyStrong)
    }
}

@Composable
private fun Missing(insights: Insights) {
    Column(Modifier.padding(top = 12.dp)) {
        Text(stringResource(R.string.still_to_rank), Modifier.semantics { heading() }, style = CarryType.heading)
        Calibration.order.filter { it in insights.report.needsMore }.forEach { pattern ->
            // A pattern can have all its answers and still wait for others to be compared with.
            val more = (PatternRanker.MIN_ATTEMPTS - (insights.answered[pattern] ?: 0)).coerceAtLeast(1)
            Row(
                Modifier.fillMaxWidth().heightIn(min = 40.dp).semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(pattern.name, Modifier.weight(1f))
                Text(
                    stringResource(R.string.answers_to_go, more),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = CarryType.small,
                )
            }
        }
    }
}

@Preview(widthDp = 412, heightDp = 835)
@Composable
private fun CalibrationScreenPreview() {
    CarryTheme { CalibrationScreen(Insights(sampleReport, answered = mapOf(Pattern.dividingBy(12) to 5)), onStart = {}) }
}
