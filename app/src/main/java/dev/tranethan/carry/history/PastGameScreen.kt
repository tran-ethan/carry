package dev.tranethan.carry.history

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.tranethan.carry.R
import dev.tranethan.carry.data.GameMode
import dev.tranethan.carry.data.GameRecord
import dev.tranethan.carry.data.GameState
import dev.tranethan.carry.engine.Attempt
import dev.tranethan.carry.results.Figures
import dev.tranethan.carry.results.Questions
import dev.tranethan.carry.results.Results
import dev.tranethan.carry.results.sampleAttempts
import dev.tranethan.carry.ui.SheetPage
import dev.tranethan.carry.ui.theme.CarryTheme
import dev.tranethan.carry.ui.theme.CarryType
import java.time.LocalDate

@Composable
fun PastGameScreen(game: GameRecord, attempts: List<Attempt>, today: LocalDate, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val results = remember(attempts) { Results(attempts, previousBest = null) }
    SheetPage(
        topMargin = 40.dp,
        bottomMargin = 28.dp,
        top = {
            IconButton(onBack, Modifier.padding(start = 8.dp).size(48.dp)) {
                Icon(
                    painterResource(R.drawable.ic_back),
                    stringResource(R.string.back_to_history),
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Column(Modifier.padding(start = 20.dp, top = 4.dp, end = 20.dp, bottom = 20.dp)) {
                Text(modeText(game.mode), Modifier.semantics { heading() }, style = CarryType.title)
                Text(dayText(game.day(), today), Modifier.padding(top = 4.dp))
                Text(
                    summary(game),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = CarryType.small,
                )
            }
        },
        sheet = {
            Figures(results)
            Questions(stringResource(R.string.every_question), results.everyQuestion)
        },
    )
}

@Preview(widthDp = 412, heightDp = 915)
@Composable
private fun PastGameScreenPreview() {
    val game = GameRecord(
        mode = GameMode.QUICK_PLAY,
        startedAt = 1_800_000_000_000,
        durationMillis = 120_000,
        playedMillis = 120_000,
        score = sampleAttempts.size,
        state = GameState.COMPLETE,
    )
    CarryTheme { PastGameScreen(game, sampleAttempts, game.day(), onBack = {}) }
}
