package dev.tranethan.carry.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.tranethan.carry.R
import dev.tranethan.carry.engine.Pattern
import dev.tranethan.carry.engine.PatternScore
import dev.tranethan.carry.patterns.Insights
import dev.tranethan.carry.patterns.sampleReport
import dev.tranethan.carry.patterns.trainText
import dev.tranethan.carry.ui.PrimaryButton
import dev.tranethan.carry.ui.RodRow
import dev.tranethan.carry.ui.RodTimes
import dev.tranethan.carry.ui.TextLink
import dev.tranethan.carry.ui.longestMillis
import dev.tranethan.carry.ui.secondsText
import dev.tranethan.carry.ui.theme.CarryShapes
import dev.tranethan.carry.ui.theme.CarryTheme
import dev.tranethan.carry.ui.theme.CarryType
import dev.tranethan.carry.ui.toTenths

/** @param best null before the first complete game. */
@Composable
fun HomeScreen(
    best: Int?,
    insights: Insights,
    onQuickPlay: () -> Unit,
    onTrain: (List<Pattern>) -> Unit,
    onChoosePatterns: () -> Unit,
    onCalibrate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val insets = WindowInsets.safeDrawing
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(
                    insets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                        .union(WindowInsets(top = 40.dp)),
                )
                .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
        ) {
            Text(
                stringResource(R.string.app_name),
                Modifier.padding(vertical = 8.dp),
                style = CarryType.title.copy(fontSize = 24.sp, lineHeight = 32.sp),
            )
            when {
                insights.slowest.isNotEmpty() -> Slowest(insights.slowest, onTrain, onChoosePatterns)
                insights.canCalibrate -> {
                    Headline(stringResource(R.string.home_title))
                    PrimaryButton(
                        stringResource(R.string.find_what_slows_you),
                        onCalibrate,
                        Modifier.padding(top = 28.dp).fillMaxWidth(),
                    )
                }
                else -> {
                    Headline(stringResource(R.string.nothing_slows_you))
                    Text(stringResource(R.string.all_on_pace), Modifier.padding(top = 12.dp))
                }
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .clip(CarryShapes.sheet)
                .background(MaterialTheme.colorScheme.surface)
                .clickable(role = Role.Button, onClick = onQuickPlay)
                .windowInsetsPadding(insets.only(WindowInsetsSides.Horizontal))
                .heightIn(min = 112.dp)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.quick_play), style = CarryType.heading)
                Text(
                    stringResource(R.string.quick_play_summary),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = CarryType.small,
                )
            }
            if (best == null) {
                Icon(painterResource(R.drawable.ic_chevron), contentDescription = null)
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        stringResource(R.string.best),
                        Modifier.alignByBaseline(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = CarryType.small,
                    )
                    Text(
                        best.toString(),
                        Modifier.alignByBaseline(),
                        style = CarryType.heading.copy(fontSize = 24.sp, lineHeight = 32.sp),
                    )
                }
            }
        }
    }
}

@Composable
private fun Headline(text: String) {
    Text(text, Modifier.padding(top = 20.dp).semantics { heading() }, style = CarryType.headline)
}

@Composable
private fun Slowest(slowest: List<PatternScore>, onTrain: (List<Pattern>) -> Unit, onChoosePatterns: () -> Unit) {
    Headline(
        stringResource(
            when (slowest.size) {
                1 -> R.string.one_costs_most
                2 -> R.string.two_cost_most
                else -> R.string.three_cost_most
            },
        ),
    )
    Column(Modifier.padding(vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        val longest = slowest.map(::RodTimes).longestMillis()
        slowest.forEach { score ->
            val extra = (toTenths(score.playerMillis) - toTenths(score.usualMillis)).coerceAtLeast(100)
            RodRow(
                label = score.pattern.name,
                figure = stringResource(R.string.extra_time, secondsText(extra)),
                times = RodTimes(score),
                longestMillis = longest,
                rodHeight = 28.dp,
                figureColor = CarryTheme.colors.slowText,
            )
        }
        Text(
            stringResource(R.string.rod_legend),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = CarryType.small,
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        PrimaryButton(trainText(slowest.size), { onTrain(slowest.map { it.pattern }) }, Modifier.fillMaxWidth())
        TextLink(stringResource(R.string.choose_different), onChoosePatterns)
    }
}

@Preview(widthDp = 412, heightDp = 835)
@Composable
private fun HomeScreenPreview() {
    CarryTheme { HomeScreen(best = 46, Insights(sampleReport), {}, {}, {}, {}) }
}
