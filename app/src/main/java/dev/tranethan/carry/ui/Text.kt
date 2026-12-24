package dev.tranethan.carry.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import dev.tranethan.carry.R
import java.util.Locale
import kotlin.math.roundToLong

fun clockText(seconds: Long): String = String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60)

@Composable
fun secondsText(millis: Long) =
    stringResource(R.string.seconds, String.format(Locale.ROOT, "%.1f", millis / 1000.0))

/** Rounded as [secondsText] shows it, so the difference between two times on screen adds up. */
fun toTenths(millis: Double): Long = (millis / 100).roundToLong() * 100

@Composable
fun LimitFontScale(max: Float, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(max)),
        content = content,
    )
}
