package dev.tranethan.carry.calibration

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.tranethan.carry.R
import dev.tranethan.carry.engine.Calibration
import dev.tranethan.carry.ui.PrimaryButton
import dev.tranethan.carry.ui.TextLink
import dev.tranethan.carry.ui.drawRod
import dev.tranethan.carry.ui.theme.CarryTheme
import dev.tranethan.carry.ui.theme.CarryType
import kotlin.math.roundToInt

private const val SECONDS_PER_QUESTION = 3.6

// Decoration, in seconds of usual pace and extra time.
private val rods = listOf(4 to 1, 2 to 3, 5 to 0, 3 to 2, 6 to 2, 2 to 0, 4 to 3, 1 to 1, 5 to 1, 3 to 0)

/** @param questionsLeft fewer than [Calibration.LENGTH] when an earlier calibration can be continued. */
@Composable
fun CalibrationScreen(questionsLeft: Int, onStart: () -> Unit, onSkip: () -> Unit) {
    BackHandler(onBack = onSkip)
    val isStarted = questionsLeft < Calibration.LENGTH
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(
                WindowInsets.safeDrawing
                    .add(WindowInsets(top = 8.dp, bottom = 8.dp))
                    .union(WindowInsets(top = 60.dp, bottom = 32.dp)),
            )
            .padding(horizontal = 20.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Rods(Modifier.weight(1f))
            Column(
                Modifier.padding(top = 16.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    if (isStarted) {
                        pluralStringResource(R.plurals.calibration_title_left, questionsLeft, questionsLeft)
                    } else {
                        stringResource(R.string.calibration_title, questionsLeft)
                    },
                    Modifier.semantics { heading() },
                    style = CarryType.headline.copy(lineHeight = 40.sp),
                )
                Text(stringResource(R.string.calibration_why))
                val minutes = (questionsLeft * SECONDS_PER_QUESTION / 60).roundToInt().coerceAtLeast(1)
                Text(
                    pluralStringResource(R.plurals.calibration_time, minutes, minutes),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Column(
            Modifier.padding(top = 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PrimaryButton(
                stringResource(if (isStarted) R.string.keep_going else R.string.start),
                onStart,
                Modifier.fillMaxWidth(),
            )
            TextLink(stringResource(R.string.skip), onSkip)
        }
    }
}

@Composable
private fun Rods(modifier: Modifier) {
    val colors = CarryTheme.colors
    Canvas(modifier.fillMaxWidth()) {
        val height = 28.dp.toPx()
        val second = 44.dp.toPx()
        rods.forEachIndexed { index, (pace, slow) ->
            val top = index * 36.dp.toPx()
            if (top + height <= size.height) drawRod(colors, top, height, pace * second, slow * second)
        }
    }
}

@Preview(widthDp = 412, heightDp = 915)
@Composable
private fun CalibrationScreenPreview() {
    CarryTheme { CalibrationScreen(Calibration.LENGTH, onStart = {}, onSkip = {}) }
}
