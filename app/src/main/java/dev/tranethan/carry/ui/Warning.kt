package dev.tranethan.carry.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import dev.tranethan.carry.ui.theme.CarryShapes
import dev.tranethan.carry.ui.theme.CarryType

/**
 * Asks before something that cannot be undone.
 *
 * @param keep the button that changes nothing.
 * @param confirm the button that goes ahead, and anything that has to come before it.
 */
@Composable
fun Warning(
    title: String,
    text: String,
    keep: String,
    onKeep: () -> Unit,
    confirm: @Composable ColumnScope.() -> Unit,
) {
    Dialog(onKeep) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(CarryShapes.key)
                .background(MaterialTheme.colorScheme.surface)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
        ) {
            Text(title, Modifier.semantics { heading() }, style = CarryType.heading)
            Text(text, Modifier.padding(top = 8.dp, bottom = 20.dp))
            confirm()
            SecondaryButton(keep, onKeep, Modifier.padding(top = 8.dp).fillMaxWidth())
        }
    }
}
