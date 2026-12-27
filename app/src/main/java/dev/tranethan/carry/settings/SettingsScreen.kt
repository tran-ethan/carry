package dev.tranethan.carry.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.tranethan.carry.R
import dev.tranethan.carry.data.KeypadOrder
import dev.tranethan.carry.data.Settings
import dev.tranethan.carry.game.digits
import dev.tranethan.carry.ui.Chip
import dev.tranethan.carry.ui.ChipGrid
import dev.tranethan.carry.ui.FormPage
import dev.tranethan.carry.ui.theme.CarryTheme
import dev.tranethan.carry.ui.theme.CarryType

@Composable
fun SettingsScreen(
    settings: Settings,
    onKeypadOrder: (KeypadOrder) -> Unit,
    onVibrates: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    FormPage(stringResource(R.string.settings), onBack) {
        Text(
            stringResource(R.string.keypad),
            Modifier.padding(horizontal = 20.dp).semantics { heading() },
            style = CarryType.heading,
        )
        ChipGrid(
            KeypadOrder.entries,
            columns = 2,
            Modifier.padding(start = 20.dp, top = 12.dp, end = 20.dp).selectableGroup(),
        ) { order, modifier ->
            val isPicked = order == settings.keypadOrder
            Chip(
                isPicked,
                Modifier.selectable(isPicked, role = Role.RadioButton) { onKeypadOrder(order) },
                modifier,
            ) { KeypadPicture(order) }
        }
        Row(
            Modifier
                .padding(top = 12.dp)
                .fillMaxWidth()
                .toggleable(settings.vibrates, role = Role.Switch, onValueChange = onVibrates)
                .heightIn(min = 56.dp)
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.vibrate), Modifier.weight(1f))
            Switch(settings.vibrates, onCheckedChange = null)
        }
    }
}

@Composable
private fun KeypadPicture(order: KeypadOrder) {
    Column(
        Modifier.padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.clearAndSetSemantics {}, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            order.digits.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    row.forEach { Text(it.toString(), style = CarryType.heading) }
                }
            }
        }
        Text(
            stringResource(
                when (order) {
                    KeypadOrder.ONE_ON_TOP -> R.string.one_on_top
                    KeypadOrder.SEVEN_ON_TOP -> R.string.seven_on_top
                },
            ),
            style = CarryType.bodyStrong,
        )
    }
}

@Preview(widthDp = 412, heightDp = 915)
@Composable
private fun SettingsScreenPreview() {
    CarryTheme { SettingsScreen(Settings(), {}, {}, {}) }
}
