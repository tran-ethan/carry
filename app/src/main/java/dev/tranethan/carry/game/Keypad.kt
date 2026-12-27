package dev.tranethan.carry.game

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputScope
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
import dev.tranethan.carry.data.KeypadOrder
import dev.tranethan.carry.ui.theme.CarryShapes
import dev.tranethan.carry.ui.theme.CarryType

private val keySpacing = 8.dp

// Keys are numbered in reading order from the top left.
private const val COLUMNS = 3
private const val ROWS = 4
private const val CLEAR = 9
private const val ZERO = 10
private const val DELETE = 11

/** The digits of the first three rows, in reading order. */
val KeypadOrder.digits: List<Int>
    get() = when (this) {
        KeypadOrder.ONE_ON_TOP -> (1..9).toList()
        KeypadOrder.SEVEN_ON_TOP -> listOf(7, 8, 9, 4, 5, 6, 1, 2, 3)
    }

@Composable
fun Keypad(
    keyHeight: Dp,
    order: KeypadOrder,
    vibrates: Boolean,
    onDigit: (Int) -> Unit,
    onClear: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val pressed = remember { mutableStateMapOf<PointerId, Int>() }
    val vibratesNow by rememberUpdatedState(vibrates)
    val presses by rememberUpdatedState(
        order.digits.map { { onDigit(it) } } + onClear + { onDigit(0) } + onDelete,
    )

    Column(
        modifier
            .systemGestureExclusion()
            // One handler for the whole pad, so a tap in the gap between two keys still counts. clickable
            // would also wait for the finger to lift, and ignore a second thumb that lands before then.
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        for (change in awaitPointerEvent().changes) {
                            if (change.changedToDown()) {
                                change.consume()
                                val key = keyAt(change.position)
                                pressed[change.id] = key
                                presses[key]()
                                if (vibratesNow) haptics.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                            } else if (!change.pressed) {
                                pressed -= change.id
                            }
                        }
                    }
                }
            },
        verticalArrangement = Arrangement.spacedBy(keySpacing),
    ) {
        for (row in 0 until ROWS) {
            Row(
                Modifier.fillMaxWidth().height(keyHeight),
                horizontalArrangement = Arrangement.spacedBy(keySpacing),
            ) {
                for (key in row * COLUMNS until (row + 1) * COLUMNS) {
                    Key(
                        key = key,
                        digit = if (key == ZERO) 0 else order.digits.getOrNull(key),
                        isPressed = key in pressed.values,
                        onPress = { presses[key]() },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

private fun PointerInputScope.keyAt(position: Offset): Int {
    val column = (position.x * COLUMNS / size.width).toInt().coerceIn(0, COLUMNS - 1)
    val row = (position.y * ROWS / size.height).toInt().coerceIn(0, ROWS - 1)
    return row * COLUMNS + column
}

@Composable
private fun Key(key: Int, digit: Int?, isPressed: Boolean, onPress: () -> Unit, modifier: Modifier) {
    val delete = stringResource(R.string.delete_last_digit)

    Box(
        modifier
            .fillMaxHeight()
            .clip(CarryShapes.key)
            .background(if (digit != null) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
            .background(if (isPressed) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f) else Color.Transparent)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                if (key == DELETE) contentDescription = delete
                onClick { onPress(); true }
            },
        contentAlignment = Alignment.Center,
    ) {
        when (key) {
            CLEAR -> Text(stringResource(R.string.clear), style = CarryType.bodyStrong)
            DELETE -> Icon(painterResource(R.drawable.ic_backspace), contentDescription = null, Modifier.size(30.dp))
            else -> Text(digit.toString(), style = CarryType.key)
        }
    }
}
