package dev.tranethan.carry.game

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.tranethan.carry.R
import dev.tranethan.carry.ui.theme.CarryShapes
import dev.tranethan.carry.ui.theme.CarryType

private val keySpacing = 8.dp

@Composable
fun Keypad(
    keyHeight: Dp,
    onDigit: (Int) -> Unit,
    onClear: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.systemGestureExclusion(),
        verticalArrangement = Arrangement.spacedBy(keySpacing),
    ) {
        for (row in listOf(1..3, 4..6, 7..9)) {
            KeyRow(keyHeight) {
                for (digit in row) DigitKey(digit, onDigit, Modifier.weight(1f))
            }
        }
        KeyRow(keyHeight) {
            Key(onClear, Modifier.weight(1f)) {
                Text(stringResource(R.string.clear), style = CarryType.bodyStrong)
            }
            DigitKey(0, onDigit, Modifier.weight(1f))
            val delete = stringResource(R.string.delete_last_digit)
            Key(onDelete, Modifier.weight(1f).semantics { contentDescription = delete }) {
                Icon(painterResource(R.drawable.ic_backspace), contentDescription = null, Modifier.size(30.dp))
            }
        }
    }
}

@Composable
private fun KeyRow(height: Dp, keys: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(height),
        horizontalArrangement = Arrangement.spacedBy(keySpacing),
        content = keys,
    )
}

@Composable
private fun DigitKey(digit: Int, onDigit: (Int) -> Unit, modifier: Modifier) {
    Key({ onDigit(digit) }, modifier, MaterialTheme.colorScheme.surfaceVariant) {
        Text(digit.toString(), style = CarryType.key)
    }
}

@Composable
private fun Key(
    onPress: () -> Unit,
    modifier: Modifier = Modifier,
    background: Color = Color.Transparent,
    content: @Composable () -> Unit,
) {
    val currentOnPress by rememberUpdatedState(onPress)
    val haptics = LocalHapticFeedback.current
    var pressed by remember { mutableStateOf(false) }
    val pressedTint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)

    Box(
        modifier
            .fillMaxHeight()
            .clip(CarryShapes.key)
            .background(background)
            .background(if (pressed) pressedTint else Color.Transparent)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                onClick { currentOnPress(); true }
            }
            // clickable waits for the finger to lift, and ignores a second thumb that lands before then.
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val changes = awaitPointerEvent().changes
                        for (change in changes) {
                            if (change.changedToDown()) {
                                change.consume()
                                currentOnPress()
                                haptics.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                            }
                        }
                        pressed = changes.any { it.pressed }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
