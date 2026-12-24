package dev.tranethan.carry.engine

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * @property usualMillis the player's time for problems of the same size that do not match the pattern.
 * @property slowdown 0.49 means 49% slower than that.
 */
data class PatternScore(
    val pattern: Pattern,
    val attempts: Int,
    val usualMillis: Double,
    val slowdown: Double,
) {
    val playerMillis: Double get() = usualMillis * (1 + slowdown)
}

data class PatternReport(
    val slow: List<PatternScore>,
    val onPace: List<PatternScore>,
    val needsMore: List<Pattern>,
)

object PatternRanker {
    const val MIN_ATTEMPTS = 8

    private const val SHRINKAGE = 5
    private const val HALF_LIFE = 20.0
    private const val MAX_ATTEMPTS_USED = 100
    private const val MIN_REFERENCE_SIZE = 5
    private const val REFERENCE_WINDOW = 60
    private const val MIN_SLOWDOWN = 0.05
    private const val MIN_CONFIDENCE = 3.0
    private const val MIN_SPREAD = 0.1
    private val outlierLimit = ln(3.0)

    /** @param history every attempt, oldest first. */
    fun rank(history: List<Attempt>): PatternReport {
        val samples = samples(history)
        val spread = spread(samples)
        val (ranked, unranked) = samples.partition { it.attempts >= MIN_ATTEMPTS }
        val (slow, onPace) = ranked.sortedByDescending { it.slowdown }.partition {
            it.slowdown >= MIN_SLOWDOWN && it.confidence(spread) >= MIN_CONFIDENCE
        }
        return PatternReport(
            slow = slow.map { it.toScore() },
            onPace = onPace.map { it.toScore() },
            needsMore = unranked.map { it.pattern },
        )
    }

    private class Timed(val index: Int, val attempt: Attempt) {
        val logTime = ln(attempt.totalMillis.toDouble())
    }

    private class Ratio(val logTime: Double, val logUsual: Double, val referenceSize: Int) {
        val value = logTime - logUsual
    }

    /** @property attempts includes outliers, which count as practice but not towards the time. */
    private class Sample(val pattern: Pattern, val attempts: Int, private val kept: List<Ratio>) {
        private val weights = kept.indices.map { 0.5.pow((kept.lastIndex - it) / HALF_LIFE) }
        private val totalWeight = weights.sum()
        private val weightedSum = kept.indices.sumOf { weights[it] * kept[it].value }
        private val mean = if (kept.isEmpty()) 0.0 else weightedSum / totalWeight

        val slowdown = exp(weightedSum / (totalWeight + SHRINKAGE)) - 1
        val deviations = kept.map { abs(it.value - mean) }

        fun confidence(spread: Double): Double {
            val effectiveCount = totalWeight * totalWeight / weights.sumOf { it * it }
            val referenceSize = kept.map { it.referenceSize }.average()
            return mean / (spread * sqrt(1 / effectiveCount + 1 / referenceSize))
        }

        fun toScore() = PatternScore(
            pattern = pattern,
            attempts = attempts,
            usualMillis = exp(kept.indices.sumOf { weights[it] * kept[it].logUsual } / totalWeight),
            slowdown = slowdown,
        )
    }

    private fun samples(history: List<Attempt>): List<Sample> {
        val groups = history
            .mapIndexedNotNull { index, attempt ->
                if (attempt.excluded || attempt.totalMillis <= 0) null else Timed(index, attempt)
            }
            .groupBy { SizeGroup.of(it.attempt.problem) }
        return Pattern.all.map { pattern ->
            val recent = groups.filterKeys { it.operation == pattern.operation }.values
                .flatMap { ratios(pattern, it) }
                .sortedBy { (index, _) -> index }
                .takeLast(MAX_ATTEMPTS_USED)
                .map { (_, ratio) -> ratio }
            Sample(pattern, recent.size, withoutOutliers(recent) { it.value })
        }
    }

    // A pattern left in its own reference hides itself. Borrowing is half of all subtractions, so a
    // player 50% slower at it would look only 20% slower.
    private fun ratios(pattern: Pattern, group: List<Timed>): List<Pair<Int, Ratio>> {
        val (matching, others) = group.partition { pattern.matches(it.attempt.problem) }
        val reference = Reference.of(others) ?: return emptyList()
        return matching.map {
            it.index to Ratio(it.logTime, reference.logUsualAt(it.index), reference.windowSize)
        }
    }

    private fun spread(samples: List<Sample>) =
        maxOf(MIN_SPREAD, 1.4826 * median(samples.flatMap { it.deviations }))

    /**
     * Compares each attempt with games played around the same time. Against today's pace, a pattern
     * the player has not seen for months would look slow just because they have improved since.
     */
    private class Reference(private val attempts: List<Timed>) {
        val windowSize = minOf(REFERENCE_WINDOW, attempts.size)
        private val usual = HashMap<Int, Double>()

        fun logUsualAt(index: Int): Double {
            val position = attempts.binarySearchBy(index) { it.index }.let { if (it < 0) -it - 1 else it }
            val start = (position - windowSize / 2).coerceIn(0, attempts.size - windowSize)
            return usual.getOrPut(start) {
                val window = attempts.subList(start, start + windowSize).map { it.logTime }
                withoutOutliers(window) { it }.average()
            }
        }

        companion object {
            fun of(others: List<Timed>): Reference? =
                listOf(others.filter { it.attempt.representative }, others)
                    .firstOrNull { it.size >= MIN_REFERENCE_SIZE }
                    ?.let(::Reference)
        }
    }

    // Measured from the middle of the list itself, so a very slow pattern keeps its attempts. The
    // centre is a real value: halfway between two distant ones, it could be too far from them all.
    private fun <T> withoutOutliers(items: List<T>, value: (T) -> Double): List<T> {
        if (items.isEmpty()) return items
        val centre = items.map(value).sorted()[(items.size - 1) / 2]
        return items.filter { abs(value(it) - centre) <= outlierLimit }
    }

    private fun median(values: List<Double>): Double {
        if (values.isEmpty()) return 0.0
        val sorted = values.sorted()
        val middle = sorted.size / 2
        return if (sorted.size % 2 == 1) sorted[middle] else (sorted[middle - 1] + sorted[middle]) / 2
    }
}
