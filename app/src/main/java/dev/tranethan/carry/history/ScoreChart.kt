package dev.tranethan.carry.history

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import dev.tranethan.carry.R
import dev.tranethan.carry.ui.LimitFontScale
import dev.tranethan.carry.ui.theme.CarryType

private const val GAMES_SHOWN = 8

// Without this, two games a point apart would look like a leap.
private const val SMALLEST_RANGE = 10

/** @param scores every score, oldest first. */
class ScoreTrend(scores: List<Int>) {
    val shown = scores.takeLast(GAMES_SHOWN)

    /** Null when the best game is too old to be shown. */
    val bestIndex = shown.indexOf(scores.maxOrNull()).takeIf { it >= 0 }

    private val range = maxOf(SMALLEST_RANGE, (shown.maxOrNull() ?: 0) - (shown.minOrNull() ?: 0))
    private val middle = ((shown.maxOrNull() ?: 0) + (shown.minOrNull() ?: 0)) / 2f

    /** From 0 at the bottom of the chart to 1 at the top. */
    fun heightOf(index: Int) = (shown[index] - middle) / range + 0.5f
}

@Composable
fun ScoreChart(trend: ScoreTrend, modifier: Modifier = Modifier) {
    LimitFontScale(1.3f) {
        val ink = MaterialTheme.colorScheme.onBackground
        val ground = MaterialTheme.colorScheme.background
        val hairline = MaterialTheme.colorScheme.outlineVariant
        val measurer = rememberTextMeasurer()
        val style = CarryType.small.copy(color = ink)
        val shown = trend.shown
        val first = measurer.measure(shown.first().toString(), style)
        val last = measurer.measure(shown.last().toString(), style)
        val best = trend.bestIndex?.let {
            measurer.measure(stringResource(R.string.best_score, shown[it]), style.copy(fontWeight = FontWeight.Bold))
        }
        val description =
            pluralStringResource(R.plurals.score_chart, shown.size, shown.size, shown.joinToString())

        Canvas(modifier.fillMaxWidth().height(136.dp).semantics { contentDescription = description }) {
            listOf(36.dp, 73.dp, 110.dp).forEach {
                drawLine(hairline, Offset(0f, it.toPx()), Offset(size.width, it.toPx()), 1.dp.toPx())
            }

            val left = 16.dp.toPx()
            val right = size.width - 16.dp.toPx()
            val points = shown.indices.map { index ->
                val across = if (shown.size == 1) 0.5f else index / shown.lastIndex.toFloat()
                Offset(left + (right - left) * across, 103.dp.toPx() - 75.dp.toPx() * trend.heightOf(index))
            }
            val line = Path().apply {
                points.forEachIndexed { index, point ->
                    if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
                }
            }
            drawPath(line, ink, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            points.forEachIndexed { index, point ->
                if (index == trend.bestIndex) {
                    drawCircle(ground, 7.dp.toPx(), point)
                    drawCircle(ink, 7.dp.toPx(), point, style = Stroke(3.dp.toPx()))
                } else {
                    drawCircle(ink, 5.dp.toPx(), point)
                }
            }

            if (best != null) drawLabel(best, points[trend.bestIndex], above = true)
            if (trend.bestIndex != 0) drawLabel(first, points.first(), above = true)
            if (shown.size > 1 && trend.bestIndex != shown.lastIndex) {
                val risesToLast = shown[shown.lastIndex - 1] < shown.last()
                drawLabel(last, points.last(), above = risesToLast)
            }
        }
    }
}

private fun DrawScope.drawLabel(label: TextLayoutResult, point: Offset, above: Boolean) {
    val gap = 8.dp.toPx()
    val left = (point.x - label.size.width / 2f).coerceIn(0f, size.width - label.size.width)
    drawText(label, topLeft = Offset(left, if (above) point.y - gap - label.size.height else point.y + gap))
}
