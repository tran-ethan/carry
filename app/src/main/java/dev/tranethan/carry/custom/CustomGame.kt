package dev.tranethan.carry.custom

import dev.tranethan.carry.engine.Operation
import dev.tranethan.carry.engine.QuestionRules

/** Null while the player is still typing that end. The two ends work in either order. */
data class NumberRange(val from: Int?, val to: Int?) {
    val isReady get() = from != null && to != null

    fun numbers(): List<Int> =
        if (from == null || to == null) emptyList() else (minOf(from, to)..maxOf(from, to)).toList()

    fun inOrder() = if (from != null && to != null && from > to) NumberRange(to, from) else this
}

/**
 * @property minutes 0 for no limit.
 * @property slowShare how many questions in a hundred come from the player's slowest patterns.
 */
data class CustomGame(
    val operations: Set<Operation> = Operation.entries.toSet(),
    val firstAddends: NumberRange = usualRange,
    val secondAddends: NumberRange = usualRange,
    val firstFactors: Set<Int> = usual.firstFactors.toSet(),
    val secondFactors: NumberRange = usualRange,
    val minutes: Int = 2,
    val slowShare: Int = 40,
) {
    init {
        require(operations.isNotEmpty())
        require(firstFactors.isNotEmpty() && firstFactors.all { it in FACTORS })
        require(minutes in LENGTHS)
        require(slowShare in 0..100)
    }

    val hasAddends get() = Operation.ADDITION in operations || Operation.SUBTRACTION in operations
    val hasFactors get() = Operation.MULTIPLICATION in operations || Operation.DIVISION in operations

    val isReady
        get() = (!hasAddends || firstAddends.isReady && secondAddends.isReady) &&
            (!hasFactors || secondFactors.isReady)

    val durationMillis get() = minutes * 60_000L

    /** The form remembers numbers it is not showing. Without them, games that play the same are equal. */
    fun simplified() = copy(
        firstAddends = if (hasAddends) firstAddends.inOrder() else usualRange,
        secondAddends = if (hasAddends) secondAddends.inOrder() else usualRange,
        firstFactors = if (hasFactors) firstFactors else usual.firstFactors.toSet(),
        secondFactors = if (hasFactors) secondFactors.inOrder() else usualRange,
    )

    fun rules() = QuestionRules(
        operations = operations.sorted(),
        firstAddends = firstAddends.numbers().ifEmpty { usual.firstAddends },
        secondAddends = secondAddends.numbers().ifEmpty { usual.secondAddends },
        firstFactors = firstFactors.sorted(),
        secondFactors = secondFactors.numbers().ifEmpty { usual.secondFactors },
    )

    fun encode(): String = listOf(
        operations.sorted().joinToString(","),
        firstAddends.encode(),
        secondAddends.encode(),
        firstFactors.sorted().joinToString(","),
        secondFactors.encode(),
        minutes,
        slowShare,
    ).joinToString(";")

    companion object {
        val FACTORS = 2..13
        val LENGTHS = listOf(1, 2, 5, 0)
        const val MAX_NUMBER = 9_999

        private val usual = QuestionRules.QuickPlay
        private val usualRange = NumberRange(2, 100)

        /** Null when [text] is damaged. */
        fun decode(text: String): CustomGame? {
            val parts = text.split(";")
            if (parts.size != 7) return null
            return try {
                CustomGame(
                    operations = parts[0].split(",").map(Operation::valueOf).toSet(),
                    firstAddends = decodeRange(parts[1]),
                    secondAddends = decodeRange(parts[2]),
                    firstFactors = parts[3].split(",").map(String::toInt).toSet(),
                    secondFactors = decodeRange(parts[4]),
                    minutes = parts[5].toInt(),
                    slowShare = parts[6].toInt(),
                )
            } catch (_: IllegalArgumentException) {
                null
            }
        }

        private fun NumberRange.encode() = "${from ?: ""}-${to ?: ""}"

        private fun decodeRange(text: String): NumberRange {
            val ends = text.split("-")
            require(ends.size == 2)
            val (from, to) = ends.map { end -> if (end.isEmpty()) null else end.toInt().also { require(it <= MAX_NUMBER) } }
            return NumberRange(from, to)
        }
    }
}

/** 2, 3, 4 and 8 become 2..4 and 8..8. Two neighbours stay apart, because "7 to 8" is no shorter. */
fun Collection<Int>.runs(): List<IntRange> {
    val runs = mutableListOf<IntRange>()
    for (number in sorted()) {
        val last = runs.lastOrNull()
        if (last != null && last.last == number - 1) runs[runs.lastIndex] = last.first..number else runs += number..number
    }
    return runs.flatMap { run -> if (run.last - run.first == 1) run.map { it..it } else listOf(run) }
}
