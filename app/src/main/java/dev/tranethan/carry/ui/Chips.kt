package dev.tranethan.carry.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import dev.tranethan.carry.ui.theme.CarryShapes
import dev.tranethan.carry.ui.theme.CarryTheme

/** @param modifier makes the chip toggleable or selectable. */
@Composable
fun Chip(isPicked: Boolean, modifier: Modifier, outerModifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val colors = CarryTheme.colors
    Box(
        outerModifier
            .clip(CarryShapes.key)
            .background(if (isPicked) colors.pick else MaterialTheme.colorScheme.surfaceVariant)
            .then(modifier)
            .heightIn(min = 48.dp)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides if (isPicked) colors.onPick else MaterialTheme.colorScheme.onSurface,
            content = content,
        )
    }
}

/** @param columns halved for large text, which would not fit otherwise. */
@Composable
fun <T> ChipGrid(
    items: List<T>,
    columns: Int,
    modifier: Modifier = Modifier,
    chip: @Composable (item: T, modifier: Modifier) -> Unit,
) {
    val fitting = if (LocalDensity.current.fontScale > 1.3f) columns / 2 else columns
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(fitting).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { chip(it, Modifier.weight(1f)) }
                repeat(fitting - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
