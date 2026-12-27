package dev.tranethan.carry.custom

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.tranethan.carry.R
import dev.tranethan.carry.engine.Operation
import dev.tranethan.carry.engine.QuestionRules

@get:StringRes
val Operation.label: Int
    get() = when (this) {
        Operation.ADDITION -> R.string.addition
        Operation.SUBTRACTION -> R.string.subtraction
        Operation.MULTIPLICATION -> R.string.multiplication
        Operation.DIVISION -> R.string.division
    }

@Composable
fun operationsText(operations: Set<Operation>): String {
    if (operations.size == Operation.entries.size) return stringResource(R.string.all_operations)
    val names = operations.sorted().map { stringResource(it.label) }
        .mapIndexed { index, name -> if (index == 0) name else name.replaceFirstChar { it.lowercase() } }
    if (names.size == 1) return names.single()
    return stringResource(R.string.two_joined, names.dropLast(1).joinToString(), names.last())
}

/**
 * Everything that tells two custom games apart, except the operations.
 *
 * @param shareText how the share from the slowest patterns is worded.
 */
@Composable
fun customDetails(custom: CustomGame, @StringRes shareText: Int = R.string.summary_slowest): String {
    val rules = custom.simplified().rules()
    val addends = numbersWith(rules.firstAddends, rules.secondAddends).takeIf { custom.hasAddends }
    val factors = numbersWith(rules.firstFactors, rules.secondFactors).takeIf { custom.hasFactors }
    val numbers = when {
        rules == QuestionRules.QuickPlay.copy(operations = rules.operations) -> stringResource(R.string.usual_numbers)
        addends != null && factors != null -> "+ − $addends; × ÷ $factors"
        else -> addends ?: factors.orEmpty()
    }
    return listOfNotNull(
        numbers,
        lengthText(custom.minutes).replaceFirstChar { it.lowercase() },
        if (custom.slowShare == 0) null else stringResource(shareText, custom.slowShare),
    ).joinToString("; ")
}

@Composable
fun customSummary(custom: CustomGame, @StringRes shareText: Int = R.string.summary_slowest): String =
    operationsText(custom.operations) + "; " + customDetails(custom, shareText)

@Composable
fun lengthText(minutes: Int) =
    if (minutes == 0) stringResource(R.string.no_limit) else stringResource(R.string.minutes, minutes)

@Composable
private fun numbersWith(first: List<Int>, second: List<Int>) =
    stringResource(R.string.numbers_with, numbersText(first), numbersText(second))

@Composable
private fun numbersText(numbers: List<Int>): String = numbers.runs().map { run ->
    if (run.first == run.last) {
        run.first.toString()
    } else {
        stringResource(R.string.number_range, run.first.toString(), run.last.toString())
    }
}.joinToString()
