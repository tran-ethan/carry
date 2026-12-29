package dev.tranethan.carry.history

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.tranethan.carry.R
import dev.tranethan.carry.custom.customSummary
import dev.tranethan.carry.data.GameMode
import dev.tranethan.carry.data.GameRecord
import dev.tranethan.carry.data.GameState
import dev.tranethan.carry.data.quickPlayScores
import dev.tranethan.carry.ui.PrimaryButton
import dev.tranethan.carry.ui.clockText
import dev.tranethan.carry.ui.theme.CarryShapes
import dev.tranethan.carry.ui.theme.CarryTheme
import dev.tranethan.carry.ui.theme.CarryType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** @param games newest first. */
@Composable
fun HistoryScreen(
    games: List<GameRecord>,
    today: LocalDate,
    onQuickPlay: () -> Unit,
    onOpen: (GameRecord) -> Unit,
    onDelete: (GameRecord) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    val scores = remember(games) { games.quickPlayScores() }
    val days = remember(games) { games.groupBy { it.day() }.toList() }
    var askingId by rememberSaveable { mutableStateOf<Long?>(null) }
    val insets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(
            Modifier
                .windowInsetsPadding(insets.add(WindowInsets(top = 8.dp)).union(WindowInsets(top = 52.dp)))
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(
                stringResource(R.string.tab_history),
                Modifier.semantics { heading() },
                style = CarryType.title,
            )
            if (scores.isNotEmpty()) QuickPlayScores(ScoreTrend(scores))
            if (games.isEmpty()) {
                Text(
                    stringResource(R.string.no_games_yet),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                PrimaryButton(stringResource(R.string.start_quick_play), onQuickPlay, Modifier.fillMaxWidth())
            }
        }
        if (games.isEmpty()) return@Column
        LazyColumn(
            Modifier
                .padding(top = 16.dp)
                .weight(1f)
                .fillMaxWidth()
                .clip(CarryShapes.sheet)
                .background(MaterialTheme.colorScheme.surface),
            state = listState,
            contentPadding = PaddingValues(20.dp),
        ) {
            days.forEachIndexed { index, (day, played) ->
                item(key = day.toString()) {
                    Text(
                        dayText(day, today),
                        Modifier.padding(top = if (index == 0) 0.dp else 16.dp).semantics { heading() },
                        style = CarryType.heading,
                    )
                }
                items(played, key = { it.id }) { game ->
                    SwipeToDelete(isAsking = game.id == askingId, onSwipe = { askingId = game.id }) {
                        GameRow(game, onOpen = { onOpen(game) }, onDelete = { askingId = game.id })
                    }
                }
            }
        }
    }
    games.find { it.id == askingId }?.let { game ->
        DeleteGameWarning(
            onDelete = {
                askingId = null
                onDelete(game)
            },
            onKeep = { askingId = null },
        )
    }
}

@Composable
private fun QuickPlayScores(trend: ScoreTrend) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row {
            Text(
                stringResource(R.string.quick_play_scores),
                Modifier.weight(1f).alignByBaseline().semantics { heading() },
                style = CarryType.heading,
            )
            Text(
                pluralStringResource(R.plurals.last_games, trend.shown.size, trend.shown.size),
                Modifier.alignByBaseline(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = CarryType.small,
            )
        }
        ScoreChart(trend)
    }
}

@Composable
private fun GameRow(game: GameRecord, onOpen: () -> Unit, onDelete: () -> Unit) {
    val delete = CustomAccessibilityAction(stringResource(R.string.delete_game)) {
        onDelete()
        true
    }
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .clickable(role = Role.Button, onClick = onOpen)
            .semantics { customActions = listOf(delete) }
            .heightIn(min = 58.dp)
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(modeText(game.mode))
            Text(
                summary(game),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = CarryType.small,
            )
        }
        Text(
            game.score.toString(),
            style = CarryType.heading.copy(fontSize = 24.sp, lineHeight = 32.sp),
        )
    }
}

@Composable
internal fun modeText(mode: GameMode) = stringResource(
    when (mode) {
        GameMode.QUICK_PLAY -> R.string.quick_play
        GameMode.TRAINING -> R.string.training
        GameMode.CALIBRATION -> R.string.calibration
        GameMode.CUSTOM -> R.string.custom_game
    },
)

@Composable
internal fun summary(game: GameRecord): String {
    val endedEarly = game.state != GameState.COMPLETE
    val patterns = game.patterns
    val custom = game.custom
    return when {
        custom != null -> {
            val summary = customSummary(if (patterns.isEmpty()) custom.copy(slowShare = 0) else custom)
            if (endedEarly) {
                summary + "\n" + stringResource(R.string.ended_early, clockText(game.playedMillis / 1000))
            } else {
                summary
            }
        }
        endedEarly -> stringResource(R.string.ended_early, clockText(game.playedMillis / 1000))
        game.mode == GameMode.CALIBRATION ->
            stringResource(if (game.durationMillis == 0L) R.string.every_kind_of_sum else R.string.calibration_summary)
        game.mode == GameMode.QUICK_PLAY || patterns.isEmpty() -> stringResource(R.string.quick_play_summary)
        patterns.size == 1 -> patterns.single().name
        else -> stringResource(R.string.pattern_and_more, patterns.first().name, patterns.size - 1)
    }
}

@Composable
internal fun dayText(day: LocalDate, today: LocalDate) = when (day) {
    today -> stringResource(R.string.today)
    today.minusDays(1) -> stringResource(R.string.yesterday)
    else -> olderDayText(day, today)
}

internal fun GameRecord.day(): LocalDate =
    Instant.ofEpochMilli(startedAt).atZone(ZoneId.systemDefault()).toLocalDate()

@Preview(widthDp = 412, heightDp = 915)
@Composable
private fun HistoryScreenPreview() {
    val now = 1_800_000_000_000
    val games = listOf(44, 46, 42, 43, 41, 38, 39, 36).mapIndexed { index, score ->
        GameRecord(
            id = index + 1L,
            mode = GameMode.QUICK_PLAY,
            startedAt = now - index * 40_000_000L,
            durationMillis = 120_000,
            playedMillis = 120_000,
            score = score,
            state = GameState.COMPLETE,
        )
    }
    CarryTheme { HistoryScreen(games, games.first().day(), onQuickPlay = {}, onOpen = {}, onDelete = {}) }
}
