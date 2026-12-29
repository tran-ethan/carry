package dev.tranethan.carry.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import dev.tranethan.carry.patterns.Insights
import dev.tranethan.carry.patterns.progressText
import dev.tranethan.carry.patterns.sampleReport
import dev.tranethan.carry.patterns.slowerText
import dev.tranethan.carry.patterns.trainText
import dev.tranethan.carry.ui.PrimaryButton
import dev.tranethan.carry.ui.RodRow
import dev.tranethan.carry.ui.RodTimes
import dev.tranethan.carry.ui.TextLink
import dev.tranethan.carry.ui.longestMillis
import dev.tranethan.carry.ui.theme.CarryShapes
import dev.tranethan.carry.ui.theme.CarryTheme
import dev.tranethan.carry.ui.theme.CarryType

// Everything above the two rows when three patterns are shown, with a second line below them for progress.
private val heightAboveRows = 626.dp

/** @param best null before the first complete game. */
@Composable
fun HomeScreen(
    best: Int?,
    insights: Insights,
    onQuickPlay: () -> Unit,
    onCustomGame: () -> Unit,
    onTrain: (List<Pattern>) -> Unit,
    onChoosePatterns: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val insets = WindowInsets.safeDrawing
    BoxWithConstraints(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val rowHeight = ((maxHeight - heightAboveRows) / 2).coerceIn(72.dp, 114.dp)
        val pageHeight = maxHeight - insets.asPaddingValues().calculateTopPadding()
        // Everything scrolls together. If the rows stayed put, large text would leave no room for the patterns.
        Column(
            Modifier
                .windowInsetsPadding(insets.only(WindowInsetsSides.Top))
                .verticalScroll(rememberScrollState())
                .heightIn(min = pageHeight),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                Modifier
                    .windowInsetsPadding(
                        insets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                            .union(WindowInsets(top = 40.dp)),
                    )
                    .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
            ) {
                Header(onSettings)
                when {
                    insights.slowest.isNotEmpty() -> Slowest(insights, onTrain, onChoosePatterns)
                    !insights.isEverythingRanked -> {
                        Headline(stringResource(R.string.home_title))
                        Text(
                            if (insights.isAnythingRanked) {
                                progressText(insights.report.rankedCount) + " " + stringResource(R.string.no_slow_patterns_yet)
                            } else {
                                stringResource(R.string.how_ranking_works)
                            },
                            Modifier.padding(top = 12.dp),
                        )
                    }
                    else -> {
                        Headline(stringResource(R.string.nothing_slows_you))
                        Text(stringResource(R.string.all_on_pace), Modifier.padding(top = 12.dp))
                    }
                }
            }
            Column(
                Modifier
                    .clip(CarryShapes.sheet)
                    .background(MaterialTheme.colorScheme.surface)
                    .windowInsetsPadding(insets.only(WindowInsetsSides.Horizontal)),
            ) {
                GameRow(
                    stringResource(R.string.quick_play),
                    stringResource(R.string.quick_play_summary),
                    onQuickPlay,
                    Modifier.heightIn(min = rowHeight),
                ) { if (best == null) Chevron() else Best(best) }
                HorizontalDivider(Modifier.padding(horizontal = 20.dp))
                GameRow(
                    stringResource(R.string.custom_game),
                    stringResource(R.string.custom_game_about),
                    onCustomGame,
                    Modifier.heightIn(min = rowHeight),
                ) { Chevron() }
            }
        }
    }
}

@Composable
private fun Header(onSettings: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.app_name),
            Modifier.weight(1f),
            style = CarryType.title.copy(fontSize = 24.sp, lineHeight = 32.sp),
        )
        IconButton(onSettings, Modifier.offset(x = 12.dp).size(48.dp)) {
            Icon(
                painterResource(R.drawable.ic_settings),
                stringResource(R.string.settings),
                tint = MaterialTheme.colorScheme.onBackground,
            )
        }
    }
}

@Composable
private fun GameRow(
    name: String,
    about: String,
    onClick: () -> Unit,
    modifier: Modifier,
    end: @Composable () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .then(modifier)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(name, style = CarryType.heading)
            Text(about, color = MaterialTheme.colorScheme.onSurfaceVariant, style = CarryType.small)
        }
        end()
    }
}

@Composable
private fun Chevron() = Icon(painterResource(R.drawable.ic_chevron), contentDescription = null)

@Composable
private fun Best(score: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            stringResource(R.string.best),
            Modifier.alignByBaseline(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = CarryType.small,
        )
        Text(
            score.toString(),
            Modifier.alignByBaseline(),
            style = CarryType.heading.copy(fontSize = 24.sp, lineHeight = 32.sp),
        )
    }
}

@Composable
private fun Headline(text: String) {
    Text(text, Modifier.padding(top = 20.dp).semantics { heading() }, style = CarryType.headline)
}

@Composable
private fun Slowest(insights: Insights, onTrain: (List<Pattern>) -> Unit, onChoosePatterns: () -> Unit) {
    val slowest = insights.slowest
    Headline(
        stringResource(
            when (slowest.size) {
                1 -> R.string.one_slows_most
                2 -> R.string.two_slow_most
                else -> R.string.three_slow_most
            },
        ),
    )
    Column(Modifier.padding(vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        val longest = slowest.map(::RodTimes).longestMillis()
        slowest.forEach { score ->
            RodRow(
                label = score.pattern.name,
                figure = slowerText(score),
                times = RodTimes(score),
                longestMillis = longest,
                rodHeight = 28.dp,
                figureColor = CarryTheme.colors.slowText,
            )
        }
        Text(
            if (insights.isEverythingRanked) {
                stringResource(R.string.rod_legend)
            } else {
                stringResource(R.string.rod_legend) + " " + progressText(insights.report.rankedCount)
            },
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
    CarryTheme { HomeScreen(best = 46, Insights(sampleReport), {}, {}, {}, {}, {}) }
}
