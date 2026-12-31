package dev.tranethan.carry.custom

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.tranethan.carry.R
import dev.tranethan.carry.engine.Operation
import dev.tranethan.carry.engine.Pattern
import dev.tranethan.carry.patterns.Insights
import dev.tranethan.carry.patterns.sampleReport
import dev.tranethan.carry.ui.ButtonNote
import dev.tranethan.carry.ui.Chip
import dev.tranethan.carry.ui.ChipGrid
import dev.tranethan.carry.ui.FormPage
import dev.tranethan.carry.ui.PrimaryButton
import dev.tranethan.carry.ui.TextLink
import dev.tranethan.carry.ui.theme.CarryShapes
import dev.tranethan.carry.ui.theme.CarryTheme
import dev.tranethan.carry.ui.theme.CarryType
import kotlin.math.roundToInt

private val thumbSize = 16.dp

private val customGameSaver = Saver<CustomGame, String>(save = { it.encode() }, restore = { CustomGame.decode(it) })

/** @param initial what the form starts with. */
@Composable
fun CustomGameScreen(
    initial: CustomGame,
    presets: List<CustomGame>,
    insights: Insights,
    onPlay: (CustomGame) -> Unit,
    onSavePreset: (CustomGame) -> Unit,
    onDeletePreset: (CustomGame) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    var custom by rememberSaveable(stateSaver = customGameSaver) { mutableStateOf(initial) }
    val simplified = custom.simplified()
    FormPage(
        title = stringResource(R.string.custom_game),
        onBack = onBack,
        action = {
            when {
                simplified in presets -> Text(
                    stringResource(R.string.saved),
                    Modifier.padding(horizontal = 12.dp).semantics { liveRegion = LiveRegionMode.Polite },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                custom.isReady -> TextLink(stringResource(R.string.save_as_preset), { onSavePreset(simplified) })
            }
        },
        button = {
            if (custom.isReady) {
                PrimaryButton(
                    if (custom.minutes == 0) {
                        stringResource(R.string.play_no_limit)
                    } else {
                        stringResource(R.string.play_for, custom.minutes)
                    },
                    { onPlay(custom) },
                    Modifier.fillMaxWidth(),
                )
            } else {
                ButtonNote(stringResource(R.string.fill_in_numbers))
            }
        },
    ) {
        if (presets.isNotEmpty()) {
            Presets(presets, insights, picked = simplified, onPick = { custom = it }, onDelete = onDeletePreset)
        }
        Operations(custom.operations, onPick = { custom = custom.copy(operations = it) })
        Column(
            Modifier.padding(top = 20.dp).fillMaxWidth().background(MaterialTheme.colorScheme.surface),
        ) {
            if (custom.hasAddends) Addends(custom, onChange = { custom = it })
            if (custom.hasFactors) Factors(custom, onChange = { custom = it })
        }
        Length(custom.minutes, onPick = { custom = custom.copy(minutes = it) })
        SlowShare(
            share = custom.slowShare,
            patterns = remember(insights, simplified) { insights.slowestIn(simplified.rules()) },
            isAnythingSlow = insights.slowest.isNotEmpty(),
            onChange = { custom = custom.copy(slowShare = it) },
        )
    }
}

@Composable
private fun Presets(
    presets: List<CustomGame>,
    insights: Insights,
    picked: CustomGame,
    onPick: (CustomGame) -> Unit,
    onDelete: (CustomGame) -> Unit,
) {
    Column(
        Modifier.padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.your_presets), Modifier.semantics { heading() }, style = CarryType.heading)
        presets.forEach { preset ->
            val isPicked = preset == picked
            val shareText = remember(insights, preset) {
                when {
                    insights.slowest.isEmpty() -> R.string.summary_slowest_none_yet
                    insights.slowestIn(preset.rules()).isEmpty() -> R.string.summary_slowest_none_fit
                    else -> R.string.summary_slowest
                }
            }
            Chip(isPicked, Modifier) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(CarryShapes.key)
                            .selectable(isPicked, role = Role.RadioButton) { onPick(preset) }
                            .heightIn(min = 56.dp)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(operationsText(preset.operations), style = CarryType.bodyStrong)
                        Text(customDetails(preset, shareText), style = CarryType.small)
                    }
                    IconButton({ onDelete(preset) }, Modifier.size(48.dp)) {
                        Icon(
                            painterResource(R.drawable.ic_close),
                            stringResource(R.string.delete_preset, customSummary(preset, shareText)),
                            Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Operations(picked: Set<Operation>, onPick: (Set<Operation>) -> Unit) {
    ChipGrid(Operation.entries, columns = 4, Modifier.padding(horizontal = 20.dp)) { operation, modifier ->
        val label = stringResource(operation.label)
        val isPicked = operation in picked
        Chip(
            isPicked,
            Modifier
                .toggleable(isPicked, role = Role.Checkbox) { onPick(picked.toggled(operation)) }
                .semantics { contentDescription = label },
            modifier,
        ) { Text(operation.symbol, style = CarryType.key.copy(fontSize = 28.sp)) }
    }
}

/** At least one stays picked, or there would be nothing to ask. */
private fun <T> Set<T>.toggled(item: T): Set<T> = if (item in this) (this - item).ifEmpty { this } else this + item

@Composable
private fun Addends(custom: CustomGame, onChange: (CustomGame) -> Unit) {
    val adds = Operation.ADDITION in custom.operations
    val subtracts = Operation.SUBTRACTION in custom.operations
    Section(
        title = operationsText(custom.operations.filter { it <= Operation.SUBTRACTION }.toSet()),
        note = stringResource(R.string.subtraction_reversed).takeIf { adds && subtracts },
    ) {
        RangeFields(
            stringResource(if (adds) R.string.first_number else R.string.taken_away),
            custom.firstAddends,
            onChange = { onChange(custom.copy(firstAddends = it)) },
        )
        RangeFields(
            stringResource(if (adds) R.string.second_number else R.string.answer),
            custom.secondAddends,
            onChange = { onChange(custom.copy(secondAddends = it)) },
        )
    }
}

@Composable
private fun Factors(custom: CustomGame, onChange: (CustomGame) -> Unit) {
    val multiplies = Operation.MULTIPLICATION in custom.operations
    val divides = Operation.DIVISION in custom.operations
    Section(
        title = operationsText(custom.operations.filter { it >= Operation.MULTIPLICATION }.toSet()),
        note = listOfNotNull(
            stringResource(R.string.division_reversed).takeIf { multiplies && divides },
            stringResource(if (multiplies) R.string.tap_first_numbers else R.string.tap_divisors),
        ).joinToString("\n"),
    ) {
        ChipGrid(CustomGame.FACTORS.toList(), columns = 6) { factor, modifier ->
            val isPicked = factor in custom.firstFactors
            Chip(
                isPicked,
                Modifier.toggleable(isPicked, role = Role.Checkbox) {
                    onChange(custom.copy(firstFactors = custom.firstFactors.toggled(factor)))
                },
                modifier,
            ) { Text(factor.toString(), style = CarryType.heading) }
        }
        RangeFields(
            stringResource(if (multiplies) R.string.second_number else R.string.answer),
            custom.secondFactors,
            onChange = { onChange(custom.copy(secondFactors = it)) },
        )
    }
}

@Composable
private fun Section(title: String, note: String?, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.padding(start = 20.dp, top = 18.dp, end = 20.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column {
            Text(title, Modifier.semantics { heading() }, style = CarryType.heading)
            if (note != null) {
                Text(note, color = MaterialTheme.colorScheme.onSurfaceVariant, style = CarryType.small)
            }
        }
        content()
    }
}

@Composable
private fun RangeFields(name: String, range: NumberRange, onChange: (NumberRange) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Bottom) {
        val from = stringResource(R.string.range_from, name)
        NumberField(range.from, label = from, spoken = from, Modifier.weight(1f)) { onChange(range.copy(from = it)) }
        NumberField(
            range.to,
            label = stringResource(R.string.range_to),
            spoken = stringResource(R.string.range_to_spoken, name),
            Modifier.weight(1f),
        ) { onChange(range.copy(to = it)) }
    }
}

@Composable
private fun NumberField(number: Int?, label: String, spoken: String, modifier: Modifier, onChange: (Int?) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val interactions = remember { MutableInteractionSource() }
    val isFocused by interactions.collectIsFocusedAsState()
    BasicTextField(
        value = number?.toString().orEmpty(),
        onValueChange = { text ->
            val digits = text.filter { it.isDigit() }
            // Cutting it short instead would drop the last digit when one is typed in front of it.
            if (digits.length <= CustomGame.MAX_NUMBER.toString().length) onChange(digits.toIntOrNull())
        },
        modifier = modifier.semantics { contentDescription = spoken },
        textStyle = CarryType.heading.copy(color = colors.onSurface),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        singleLine = true,
        interactionSource = interactions,
        cursorBrush = SolidColor(colors.onSurface),
    ) { input ->
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, color = colors.onSurfaceVariant, style = CarryType.small)
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .border(2.dp, if (isFocused) colors.onSurface else colors.outline, CarryShapes.key)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.CenterStart,
            ) { input() }
        }
    }
}

@Composable
private fun Length(picked: Int, onPick: (Int) -> Unit) {
    Column(
        Modifier.padding(start = 20.dp, top = 20.dp, end = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(stringResource(R.string.length), Modifier.semantics { heading() }, style = CarryType.heading)
        ChipGrid(CustomGame.LENGTHS, columns = 4, Modifier.selectableGroup()) { minutes, modifier ->
            Chip(
                isPicked = minutes == picked,
                Modifier.selectable(minutes == picked, role = Role.RadioButton) { onPick(minutes) },
                modifier,
            ) { Text(lengthText(minutes), style = CarryType.bodyStrong) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SlowShare(share: Int, patterns: List<Pattern>, isAnythingSlow: Boolean, onChange: (Int) -> Unit) {
    val title = stringResource(R.string.from_slowest)
    Column(Modifier.padding(20.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, Modifier.weight(1f).semantics { heading() }, style = CarryType.heading)
            if (patterns.isNotEmpty()) Text(stringResource(R.string.percent, share), style = CarryType.bodyStrong)
        }
        if (patterns.isNotEmpty()) {
            Slider(
                value = share.toFloat(),
                onValueChange = { onChange((it / 10).roundToInt() * 10) },
                modifier = Modifier.height(48.dp).semantics { contentDescription = title },
                valueRange = 0f..100f,
                steps = 9,
                thumb = { Box(Modifier.size(thumbSize).background(CarryTheme.colors.pick, CircleShape)) },
                track = { Track(share / 100f) },
            )
        }
        Text(
            when {
                patterns.isNotEmpty() -> patterns.joinToString { it.name }
                isAnythingSlow -> stringResource(R.string.no_slowest_for_these)
                else -> stringResource(R.string.no_slow_patterns_yet)
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = CarryType.small,
        )
    }
}

@Composable
private fun Track(fraction: Float) {
    val pick = CarryTheme.colors.pick
    val empty = MaterialTheme.colorScheme.surfaceVariant
    val outline = MaterialTheme.colorScheme.outline
    Canvas(Modifier.fillMaxWidth().height(8.dp)) {
        // The slider leaves room for half a thumb at both ends. The track fills it, to reach the margins.
        val overhang = thumbSize.toPx() / 2
        val start = Offset(-overhang, 0f)
        val whole = Size(size.width + 2 * overhang, size.height)
        val corner = CornerRadius(size.height / 2)
        val line = 1.dp.toPx()
        drawRoundRect(empty, start, whole, corner)
        drawRoundRect(
            outline,
            start + Offset(line / 2, line / 2),
            Size(whole.width - line, whole.height - line),
            corner,
            Stroke(line),
        )
        drawRoundRect(pick, start, Size(overhang + size.width * fraction, size.height), corner)
    }
}

internal val sampleCustomGame = CustomGame(
    operations = setOf(Operation.MULTIPLICATION),
    firstFactors = setOf(7, 8, 12),
    secondFactors = NumberRange(12, 99),
)

@Preview(widthDp = 412, heightDp = 915)
@Composable
private fun CustomGameScreenPreview() {
    CarryTheme { CustomGameScreen(sampleCustomGame, emptyList(), Insights(sampleReport), {}, {}, {}, {}) }
}
