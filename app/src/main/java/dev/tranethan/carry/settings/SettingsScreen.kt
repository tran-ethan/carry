package dev.tranethan.carry.settings

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.tranethan.carry.R
import dev.tranethan.carry.data.HistoryFile
import dev.tranethan.carry.data.KeypadOrder
import dev.tranethan.carry.data.Settings
import dev.tranethan.carry.game.digits
import dev.tranethan.carry.ui.ButtonNote
import dev.tranethan.carry.ui.Chip
import dev.tranethan.carry.ui.ChipGrid
import dev.tranethan.carry.ui.FormPage
import dev.tranethan.carry.ui.PrimaryButton
import dev.tranethan.carry.ui.SecondaryButton
import dev.tranethan.carry.ui.Tick
import dev.tranethan.carry.ui.Warning
import dev.tranethan.carry.ui.theme.CarryTheme
import dev.tranethan.carry.ui.theme.CarryType
import java.time.LocalDate

@Composable
fun SettingsScreen(
    settings: Settings,
    onKeypadOrder: (KeypadOrder) -> Unit,
    onVibrates: (Boolean) -> Unit,
    onShowsTimeLeft: (Boolean) -> Unit,
    gameCount: Int,
    transfer: Transfer?,
    onExport: (Uri) -> Unit,
    onOpenFile: (Uri) -> Unit,
    onImport: (HistoryFile) -> Unit,
    onForgetTransfer: () -> Unit,
    onDeleteHistory: () -> Unit,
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
        SwitchRow(stringResource(R.string.vibrate), settings.vibrates, onVibrates, Modifier.padding(top = 12.dp))
        Text(
            stringResource(R.string.during_a_game),
            Modifier.padding(start = 20.dp, top = 28.dp, end = 20.dp).semantics { heading() },
            style = CarryType.heading,
        )
        SwitchRow(stringResource(R.string.show_time_left), settings.showsTimeLeft, onShowsTimeLeft)
        Column(Modifier.padding(start = 20.dp, top = 28.dp, end = 20.dp)) {
            Text(stringResource(R.string.tab_history), Modifier.semantics { heading() }, style = CarryType.heading)
            MoveHistory(gameCount > 0, transfer, onExport, onOpenFile)
            if (gameCount > 0) DeleteHistory(gameCount, onDeleteHistory)
        }
        if (transfer is Transfer.Ready) {
            ImportWarning(transfer, onImport = { onImport(transfer.file) }, onKeep = onForgetTransfer)
        }
    }
}

@Composable
private fun SwitchRow(text: String, isOn: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .toggleable(isOn, role = Role.Switch, onValueChange = onChange)
            .heightIn(min = 56.dp)
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, Modifier.weight(1f))
        Switch(isOn, onCheckedChange = null)
    }
}

@Composable
private fun MoveHistory(
    hasGames: Boolean,
    transfer: Transfer?,
    onExport: (Uri) -> Unit,
    onOpenFile: (Uri) -> Unit,
) {
    val export = rememberLauncherForActivityResult(CreateDocument("application/json")) { it?.let(onExport) }
    // Some apps do not know the type of a .json file, and would show it greyed out.
    val open = rememberLauncherForActivityResult(OpenDocument()) { it?.let(onOpenFile) }
    Text(
        stringResource(R.string.move_history_about),
        Modifier.padding(top = 4.dp, bottom = 12.dp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (hasGames) {
        SecondaryButton(
            stringResource(R.string.export_history),
            { export.launch("carry-history-${LocalDate.now()}.json") },
            Modifier.padding(bottom = 8.dp).fillMaxWidth(),
        )
    }
    SecondaryButton(
        stringResource(R.string.import_history),
        { open.launch(arrayOf("*/*")) },
        Modifier.fillMaxWidth(),
    )
    transfer?.text()?.let {
        val intoView = remember { BringIntoViewRequester() }
        LaunchedEffect(it) {
            withFrameNanos {}
            intoView.bringIntoView()
        }
        Text(
            it,
            Modifier
                .bringIntoViewRequester(intoView)
                .padding(vertical = 12.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            style = CarryType.bodyStrong,
        )
    }
}

@Composable
private fun Transfer.text(): String? = when (this) {
    Transfer.Working -> stringResource(R.string.transfer_working)
    is Transfer.Exported -> pluralStringResource(R.plurals.exported, games, games)
    is Transfer.Ready -> null
    is Transfer.Imported ->
        if (games == 0) stringResource(R.string.imported_settings) else pluralStringResource(R.plurals.imported, games, games)
    Transfer.Failed.NOT_EXPORTED -> stringResource(R.string.not_exported)
    Transfer.Failed.UNREADABLE -> stringResource(R.string.unreadable_file)
    Transfer.Failed.NEWER_VERSION -> stringResource(R.string.newer_file)
    Transfer.Failed.NOT_IMPORTED -> stringResource(R.string.not_imported)
}

@Composable
private fun ImportWarning(ready: Transfer.Ready, onImport: () -> Unit, onKeep: () -> Unit) {
    val known = if (ready.known == 0) {
        ""
    } else {
        pluralStringResource(R.plurals.import_known, ready.known, ready.known) + " "
    }
    Warning(
        title = if (ready.missing == 0) {
            stringResource(R.string.import_settings_title)
        } else {
            pluralStringResource(R.plurals.import_title, ready.missing, ready.missing)
        },
        text = known + stringResource(R.string.import_warning),
        keep = stringResource(R.string.not_now),
        onKeep = onKeep,
    ) {
        PrimaryButton(stringResource(R.string.import_confirm), onImport, Modifier.fillMaxWidth())
    }
}

@Composable
private fun DeleteHistory(gameCount: Int, onDelete: () -> Unit) {
    var isAsking by rememberSaveable { mutableStateOf(false) }
    if (isAsking) DeleteHistoryWarning(gameCount, onDelete, onKeep = { isAsking = false })
    Text(
        stringResource(R.string.delete_history_about),
        Modifier.padding(top = 28.dp, bottom = 12.dp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    SecondaryButton(stringResource(R.string.delete_history), { isAsking = true }, Modifier.fillMaxWidth())
}

@Composable
private fun DeleteHistoryWarning(gameCount: Int, onDelete: () -> Unit, onKeep: () -> Unit) {
    var isSure by rememberSaveable { mutableStateOf(false) }
    Warning(
        title = stringResource(R.string.delete_history_title),
        text = pluralStringResource(R.plurals.delete_history_warning, gameCount, gameCount),
        keep = stringResource(R.string.keep_history),
        onKeep = onKeep,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .toggleable(isSure, role = Role.Checkbox, onValueChange = { isSure = it })
                .heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Tick(isSure)
            Text(stringResource(R.string.cannot_be_undone), Modifier.weight(1f))
        }
        val button = Modifier.padding(top = 12.dp).fillMaxWidth()
        if (isSure) {
            PrimaryButton(stringResource(R.string.delete_history), onDelete, button)
        } else {
            ButtonNote(stringResource(R.string.tick_to_delete), button)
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
    CarryTheme { SettingsScreen(Settings(), {}, {}, {}, gameCount = 42, Transfer.Exported(42), {}, {}, {}, {}, {}, {}) }
}
