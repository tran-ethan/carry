package dev.tranethan.carry.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.tranethan.carry.R
import dev.tranethan.carry.ui.PrimaryButton
import dev.tranethan.carry.ui.Warning
import dev.tranethan.carry.ui.theme.CarryShapes
import dev.tranethan.carry.ui.theme.CarryType

@Composable
internal fun DeleteGameWarning(onDelete: () -> Unit, onKeep: () -> Unit) {
    Warning(
        title = stringResource(R.string.delete_game_title),
        text = stringResource(R.string.delete_game_warning),
        keep = stringResource(R.string.keep_game),
        onKeep = onKeep,
    ) { PrimaryButton(stringResource(R.string.delete_game), onDelete, Modifier.fillMaxWidth()) }
}

/** @param isAsking whether the warning is open. The row stays aside until it is answered. */
@Composable
internal fun SwipeToDelete(isAsking: Boolean, onSwipe: () -> Unit, content: @Composable () -> Unit) {
    val state = rememberSwipeToDismissBoxState(positionalThreshold = { it / 2 })
    LaunchedEffect(isAsking) { if (!isAsking) state.reset() }
    SwipeToDismissBox(
        state = state,
        backgroundContent = {
            Row(
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceVariant, CarryShapes.key)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = if (state.dismissDirection == SwipeToDismissBoxValue.EndToStart) {
                    Arrangement.End
                } else {
                    Arrangement.Start
                },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (state.dismissDirection != SwipeToDismissBoxValue.Settled) {
                    Text(stringResource(R.string.delete), style = CarryType.bodyStrong)
                }
            }
        },
        onDismiss = { onSwipe() },
    ) { content() }
}
