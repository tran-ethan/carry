package dev.tranethan.carry.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.tranethan.carry.R
import dev.tranethan.carry.engine.PatternScore
import dev.tranethan.carry.ui.theme.CarryColors
import dev.tranethan.carry.ui.theme.CarryTheme
import dev.tranethan.carry.ui.theme.CarryType

private val secondWidth = 44.dp
private val gap = 2.dp

/** @property beforeMillis more than [millis] when time was won back. */
class RodTimes(val usualMillis: Double, val millis: Double, val beforeMillis: Double = millis) {
    constructor(score: PatternScore) : this(score.usualMillis, score.playerMillis)

    val longestMillis = maxOf(millis, beforeMillis)
}

fun List<RodTimes>.longestMillis(): Double = maxOfOrNull { it.longestMillis } ?: 0.0

/** @param longestMillis the longest time in the whole list, so every rod in it gets the same scale. */
@Composable
fun PaceRod(times: RodTimes, longestMillis: Double, height: Dp, modifier: Modifier = Modifier) {
    val colors = CarryTheme.colors
    val time = secondsText(toTenths(times.millis))
    val usual = secondsText(toTenths(times.usualMillis))
    val spoken = if (times.beforeMillis > times.millis) {
        stringResource(R.string.rod_spoken_before, time, usual, secondsText(toTenths(times.beforeMillis)))
    } else {
        stringResource(R.string.rod_spoken, time, usual)
    }
    Canvas(modifier.fillMaxWidth().height(height).semantics { contentDescription = spoken }) {
        val fitting = (size.width - 2 * gap.toPx()) / longestMillis
        val perMilli = minOf(secondWidth.toPx() / 1000.0, fitting)
        val pace = minOf(times.usualMillis, times.millis)
        drawRod(
            colors = colors,
            top = 0f,
            height = size.height,
            pace = (pace * perMilli).toFloat(),
            slow = ((times.millis - pace) * perMilli).toFloat(),
            gain = ((times.beforeMillis - times.millis) * perMilli).toFloat(),
        )
    }
}

fun DrawScope.drawRod(colors: CarryColors, top: Float, height: Float, pace: Float, slow: Float, gain: Float = 0f) {
    val corner = CornerRadius(3.dp.toPx())
    var left = 0f
    for ((width, color) in listOf(pace to colors.pace, slow to colors.slow)) {
        if (width < 1) continue
        drawRoundRect(color, Offset(left, top), Size(width, height), corner)
        left += width + gap.toPx()
    }
    val line = 2.dp.toPx()
    if (gain > 0) {
        drawRoundRect(
            colors.gain,
            Offset(left + line / 2, top + line / 2),
            Size((gain - line).coerceAtLeast(line), height - line),
            corner,
            Stroke(line),
        )
    }
}

@Composable
fun RodRow(
    label: String,
    figure: String,
    times: RodTimes,
    longestMillis: Double,
    rodHeight: Dp,
    modifier: Modifier = Modifier,
    figureColor: Color = MaterialTheme.colorScheme.onBackground,
) {
    Column(
        modifier.semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // Side by side, large text would leave too little room for the longest word of the label.
        if (LocalDensity.current.fontScale > 1.3f) {
            Text(label)
            Text(figure, color = figureColor, style = CarryType.bodyStrong)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(label, Modifier.weight(1f))
                Text(figure, color = figureColor, style = CarryType.bodyStrong)
            }
        }
        PaceRod(times, longestMillis, rodHeight)
    }
}
