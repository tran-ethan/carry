package dev.tranethan.carry.patterns

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.tranethan.carry.R
import dev.tranethan.carry.engine.Pattern
import dev.tranethan.carry.engine.PatternReport
import dev.tranethan.carry.engine.PatternScore
import dev.tranethan.carry.ui.PrimaryButton
import dev.tranethan.carry.ui.RodRow
import dev.tranethan.carry.ui.RodTimes
import dev.tranethan.carry.ui.TextLink
import dev.tranethan.carry.ui.longestMillis
import dev.tranethan.carry.ui.theme.CarryShapes
import dev.tranethan.carry.ui.theme.CarryTheme
import dev.tranethan.carry.ui.theme.CarryType
import kotlin.math.roundToInt

private val tickShape = RoundedCornerShape(7.dp)

/** @param picked the ticked patterns, all of them in the list. */
@Composable
fun PatternsScreen(
    insights: Insights,
    picked: List<Pattern>,
    onPick: (List<Pattern>) -> Unit,
    onOpen: (Pattern) -> Unit,
    onTrain: (List<Pattern>) -> Unit,
    onCalibrate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val slow = insights.report.slow
    val insets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(insets.add(WindowInsets(top = 8.dp)).union(WindowInsets(top = 52.dp))),
    ) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Column(
                Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    stringResource(R.string.slowest_patterns),
                    Modifier.semantics { heading() },
                    style = CarryType.title,
                )
                if (slow.isEmpty()) {
                    Text(
                        stringResource(if (insights.canCalibrate) R.string.no_slow_patterns_yet else R.string.all_on_pace),
                    )
                } else {
                    Text(
                        stringResource(R.string.rod_legend_size),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = CarryType.small,
                    )
                }
            }
            Column(Modifier.padding(start = 8.dp, top = 12.dp, end = 20.dp)) {
                val longest = slow.map(::RodTimes).longestMillis()
                slow.forEach { score ->
                    val pattern = score.pattern
                    PatternRow(
                        score = score,
                        longestMillis = longest,
                        isPicked = pattern in picked,
                        onPick = { onPick(if (it) picked + pattern else picked - pattern) },
                        onOpen = { onOpen(pattern) },
                    )
                }
            }
            Others(insights.report)
            if (slow.isNotEmpty() && insights.canCalibrate) {
                TextLink(stringResource(R.string.rank_the_rest), onCalibrate, Modifier.padding(horizontal = 8.dp))
            }
        }
        Box(Modifier.fillMaxWidth().padding(start = 20.dp, top = 8.dp, end = 20.dp, bottom = 16.dp)) {
            when {
                slow.isEmpty() -> if (insights.canCalibrate) {
                    PrimaryButton(stringResource(R.string.find_what_slows_you), onCalibrate, Modifier.fillMaxWidth())
                }
                picked.isEmpty() -> NothingPicked()
                else -> PrimaryButton(trainText(picked.size), { onTrain(picked) }, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
fun trainText(count: Int) =
    if (count == 1) stringResource(R.string.train_one) else stringResource(R.string.train_these, count)

@Composable
private fun PatternRow(
    score: PatternScore,
    longestMillis: Double,
    isPicked: Boolean,
    onPick: (Boolean) -> Unit,
    onOpen: () -> Unit,
) {
    Row(Modifier.heightIn(min = 62.dp), verticalAlignment = Alignment.CenterVertically) {
        val label = stringResource(R.string.train_pattern, score.pattern.name)
        Box(
            Modifier
                .size(48.dp)
                .clip(CarryShapes.key)
                .toggleable(isPicked, role = Role.Checkbox, onValueChange = onPick)
                .semantics { contentDescription = label },
            contentAlignment = Alignment.Center,
        ) { Tick(isPicked) }
        RodRow(
            label = score.pattern.name,
            figure = stringResource(R.string.percent_slower, (score.slowdown * 100).roundToInt()),
            times = RodTimes(score),
            longestMillis = longestMillis,
            rodHeight = 16.dp,
            modifier = Modifier
                .weight(1f)
                .clickable(role = Role.Button, onClick = onOpen)
                .heightIn(min = 48.dp),
            figureColor = CarryTheme.colors.slowText,
        )
    }
}

@Composable
private fun Tick(isPicked: Boolean) {
    val colors = CarryTheme.colors
    Box(
        Modifier.size(26.dp).then(
            if (isPicked) {
                Modifier.background(colors.pick, tickShape)
            } else {
                Modifier.border(2.dp, MaterialTheme.colorScheme.outline, tickShape)
            },
        ),
        contentAlignment = Alignment.Center,
    ) {
        if (isPicked) {
            Icon(painterResource(R.drawable.ic_check), null, Modifier.size(18.dp), tint = colors.onPick)
        }
    }
}

@Composable
private fun Others(report: PatternReport) {
    val onPace = report.onPace.size
    val needMore = report.needsMore.size
    val sentences = listOfNotNull(
        if (onPace == 0) {
            null
        } else {
            val text = if (report.slow.isEmpty()) R.plurals.on_pace else R.plurals.others_on_pace
            pluralStringResource(text, onPace, onPace)
        },
        if (needMore == 0) {
            null
        } else {
            val text = if (onPace == 0) R.plurals.patterns_need_more else R.plurals.need_more
            pluralStringResource(text, needMore, needMore)
        },
    )
    if (sentences.isEmpty()) return
    Column(Modifier.padding(start = 20.dp, top = 14.dp, end = 20.dp)) {
        if (report.slow.isNotEmpty()) HorizontalDivider(Modifier.padding(bottom = 12.dp))
        Text(
            sentences.joinToString(" "),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = CarryType.small,
        )
    }
}

@Composable
private fun NothingPicked() {
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant, CarryShapes.key),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            stringResource(R.string.tick_a_pattern),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = CarryType.bodyStrong,
        )
    }
}

internal val sampleReport = PatternReport(
    slow = listOf(
        PatternScore(Pattern.timesTwoDigits(7), 14, 4_100.0, 0.49),
        PatternScore(Pattern.subtractingWithBorrow, 30, 3_200.0, 0.34),
        PatternScore(Pattern.dividingBy(8), 12, 3_300.0, 0.21),
        PatternScore(Pattern.timesTwoDigits(12), 12, 5_400.0, 0.17),
        PatternScore(Pattern.addingAcross100, 25, 2_800.0, 0.11),
        PatternScore(Pattern.addingEndingIn(8), 15, 2_500.0, 0.08),
    ),
    onPace = (2..11).filter { it != 8 }.map { PatternScore(Pattern.dividingBy(it), 9, 3_000.0, 0.0) },
    needsMore = listOf(Pattern.dividingBy(12), Pattern.timesTwoDigits(11), Pattern.timesTwoDigits(10)),
)

@Preview(widthDp = 412, heightDp = 835)
@Composable
private fun PatternsScreenPreview() {
    CarryTheme {
        val insights = Insights(sampleReport)
        PatternsScreen(insights, insights.slowest.map { it.pattern }, {}, {}, {}, {})
    }
}
