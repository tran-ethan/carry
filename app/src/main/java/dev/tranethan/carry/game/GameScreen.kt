package dev.tranethan.carry.game

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.tranethan.carry.R
import dev.tranethan.carry.data.KeypadOrder
import dev.tranethan.carry.engine.Operation
import dev.tranethan.carry.engine.Problem
import dev.tranethan.carry.engine.Question
import dev.tranethan.carry.ui.LimitFontScale
import dev.tranethan.carry.ui.PrimaryButton
import dev.tranethan.carry.ui.clockText
import dev.tranethan.carry.ui.theme.CarryShapes
import dev.tranethan.carry.ui.theme.CarryTheme
import dev.tranethan.carry.ui.theme.CarryType

internal const val ANSWER_BOX_TAG = "answer"

// The header, the question with its answer box, and the gaps between keys, at the largest font scale.
private val heightBesideKeys = 312.dp

@Composable
fun GameScreen(
    game: Game,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onLeave: () -> Unit,
    keypadOrder: KeypadOrder = KeypadOrder.ONE_ON_TOP,
    vibrates: Boolean = true,
) {
    LaunchedEffect(game) {
        withFrameNanos {}
        game.start()
    }

    // Keys sit close to the edges, so a stray back swipe pauses instead of ending the game.
    BackHandler { if (game.phase == Game.Phase.PLAYING) onPause() else onLeave() }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(
                WindowInsets.safeDrawing
                    .add(WindowInsets(bottom = 8.dp))
                    .union(WindowInsets(top = 40.dp, bottom = 32.dp)),
            )
            .then(if (game.phase == Game.Phase.PLAYING) Modifier.keepScreenOn() else Modifier),
        contentAlignment = Alignment.TopCenter,
    ) {
        val keyHeight = ((maxHeight - heightBesideKeys) / 4).coerceIn(48.dp, 72.dp)

        // The numerals are already far larger than reading text, and the keypad has to fit below them.
        LimitFontScale(1.3f) {
            Column(Modifier.widthIn(max = 480.dp).fillMaxSize()) {
                Header(game.score, onLeave)
                when {
                    game.isEndless -> TimePlayed(game)
                    game.length == null -> TimeLeft(game)
                    else -> QuestionsLeft(game)
                }
                Column(
                    Modifier.weight(1f).fillMaxWidth().padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    when (game.phase) {
                        Game.Phase.PLAYING -> LimitFontScale(1f) {
                            QuestionText(game.problem)
                            AnswerBox(game.typed)
                        }

                        Game.Phase.PAUSED -> {
                            StoppedTitle(stringResource(R.string.paused))
                            PrimaryButton(stringResource(R.string.keep_going), onResume, Modifier.width(240.dp))
                        }

                        Game.Phase.FINISHED -> StoppedTitle(
                            stringResource(if (game.durationMillis != null) R.string.times_up else R.string.all_done),
                        )
                    }
                }
                Keypad(
                    keyHeight = keyHeight,
                    order = keypadOrder,
                    vibrates = vibrates,
                    onDigit = game::digit,
                    onClear = game::clear,
                    onDelete = game::delete,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
        }
    }
}

@Composable
private fun Header(score: Int, onLeave: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 8.dp, end = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onLeave, Modifier.size(48.dp)) {
            Icon(
                painterResource(R.drawable.ic_close),
                stringResource(R.string.end_game),
                tint = MaterialTheme.colorScheme.onBackground,
            )
        }
        Spacer(Modifier.weight(1f))
        Row(
            Modifier.semantics(mergeDescendants = true) {},
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                score.toString(),
                Modifier.alignByBaseline(),
                style = CarryType.key.copy(fontSize = 28.sp, lineHeight = 36.sp),
            )
            Text(
                stringResource(R.string.solved),
                Modifier.alignByBaseline(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = CarryType.small,
            )
        }
    }
}

@Composable
private fun TimeLeft(game: Game) {
    val secondsLeft by remember(game) { derivedStateOf { (game.remainingMillis + 999) / 1000 } }
    val clock = clockText(secondsLeft)
    ProgressBar(game, clock, spoken = stringResource(R.string.time_left, clock))
}

@Composable
private fun TimePlayed(game: Game) {
    val seconds by remember(game) { derivedStateOf { game.playedMillis / 1000 } }
    val clock = clockText(seconds)
    ProgressBar(game, clock, spoken = stringResource(R.string.time_played, clock))
}

@Composable
private fun QuestionsLeft(game: Game) {
    val text = stringResource(R.string.questions_left, game.questionsLeft)
    ProgressBar(game, text, spoken = text)
}

@Composable
private fun ProgressBar(game: Game, text: String, spoken: String) {
    val fill = MaterialTheme.colorScheme.onBackground

    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, top = 8.dp, end = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .weight(1f)
                .height(16.dp)
                .clip(CarryShapes.rod)
                .background(if (game.isEndless) Color.Transparent else MaterialTheme.colorScheme.surfaceVariant)
                .drawBehind {
                    drawRoundRect(
                        fill,
                        size = Size(size.width * game.fraction, size.height),
                        cornerRadius = CornerRadius(3.dp.toPx()),
                    )
                },
        )
        Text(
            text,
            Modifier.widthIn(min = 44.dp).semantics { contentDescription = spoken },
            style = CarryType.bodyStrong,
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun QuestionText(problem: Problem) {
    val spoken = stringResource(
        when (problem.operation) {
            Operation.ADDITION -> R.string.spoken_addition
            Operation.SUBTRACTION -> R.string.spoken_subtraction
            Operation.MULTIPLICATION -> R.string.spoken_multiplication
            Operation.DIVISION -> R.string.spoken_division
        },
        problem.left,
        problem.right,
    )
    BasicText(
        problem.toString(),
        Modifier
            .height(80.dp)
            .wrapContentHeight(unbounded = true)
            .semantics {
                contentDescription = spoken
                liveRegion = LiveRegionMode.Polite
            },
        style = CarryType.question.copy(color = MaterialTheme.colorScheme.onBackground),
        softWrap = false,
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = 32.sp, maxFontSize = CarryType.question.fontSize),
    )
}

@Composable
private fun AnswerBox(typed: String) {
    val spoken =
        if (typed.isEmpty()) stringResource(R.string.no_answer_yet) else stringResource(R.string.your_answer, typed)
    Row(
        Modifier
            .testTag(ANSWER_BOX_TAG)
            .semantics(mergeDescendants = true) {
                contentDescription = spoken
                // Emptied by a correct answer, when the next question is what needs reading out.
                if (typed.isNotEmpty()) liveRegion = LiveRegionMode.Polite
            }
            .widthIn(min = 168.dp)
            .height(80.dp)
            .background(MaterialTheme.colorScheme.surface, CarryShapes.key)
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(typed, style = CarryType.answer, maxLines = 1)
        Box(Modifier.size(width = 3.dp, height = 48.dp).background(MaterialTheme.colorScheme.onSurface))
    }
}

@Composable
private fun StoppedTitle(title: String) {
    Text(
        title,
        Modifier.semantics {
            heading()
            liveRegion = LiveRegionMode.Polite
        },
        style = CarryType.answer.copy(lineHeight = 60.sp),
        maxLines = 1,
    )
}

@Preview(widthDp = 412, heightDp = 915)
@Composable
private fun GameScreenPreview() {
    CarryTheme {
        GameScreen(
            game = Game(clock = { 0 }) { Question(Problem(7, Operation.MULTIPLICATION, 86)) },
            onPause = {},
            onResume = {},
            onLeave = {},
        )
    }
}
