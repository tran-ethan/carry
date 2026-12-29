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

/** @property afterMillis the same as [beforeMillis] unless the difference is more than chance. */
data class PatternChange(
    val pattern: Pattern,
    val usualMillis: Double,
    val beforeMillis: Double,
    val afterMillis: Double,
)

/** The slow pattern's time when a problem also matches [pattern], and when it does not. */
data class PatternCause(val pattern: Pattern, val withMillis: Double, val withoutMillis: Double)

data class ProblemTime(val problem: Problem, val usualMillis: Double, val millis: Double)

/**
 * @property cause null when nothing stands out.
 * @property firstDigitMillis the part of the player's time spent before typing.
 * @property problems slowest first, each problem once.
 */
data class PatternDetail(
    val score: PatternScore,
    val cause: PatternCause?,
    val firstDigitMillis: Double,
    val problems: List<ProblemTime>,
)

data class PatternReport(
    val slow: List<PatternScore>,
    val onPace: List<PatternScore>,
    val needsMore: List<Pattern>,
) {
    val rankedCount: Int get() = slow.size + onPace.size
}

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
    private const val MIN_CHANGE_CONFIDENCE = 2.0
    private const val MIN_CHANGE_MILLIS = 100
    private const val MIN_CAUSE_ATTEMPTS = 3
    private const val MIN_CAUSE_CONFIDENCE = 2.0
    private val outlierLimit = ln(3.0)

    /** @param history every attempt, oldest first. */
    fun rank(history: List<Attempt>): PatternReport {
        val samples = samples(groups(history))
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

    /**
     * How [game] changed the player's time for each pattern. A pattern is left out if the game never
     * asked it, or if it could not be ranked before.
     *
     * @param history every attempt before the game, oldest first.
     */
    fun compare(history: List<Attempt>, game: List<Attempt>, patterns: List<Pattern>): List<PatternChange> {
        val groups = groups(history + game)
        val spread = spread(samples(groups))
        return patterns.mapNotNull { pattern ->
            val ratios = ratios(pattern, groups)
            val (earlier, later) = ratios.partition { it.index < history.size }
            val all = Sample(pattern, ratios)
            val before = Sample(pattern, earlier)
            if (before.attempts < MIN_ATTEMPTS || later.isEmpty()) return@mapNotNull null

            // Both sides are shrunk alike. Otherwise more attempts alone would make a slow pattern slower.
            val beforeMillis = all.usualMillis * exp(before.mean * all.shrinkage)
            val afterMillis = all.usualMillis * exp(all.mean * all.shrinkage)
            val isChange = abs(Sample(pattern, later).confidenceAbove(before, spread)) >= MIN_CHANGE_CONFIDENCE &&
                abs(afterMillis - beforeMillis) >= MIN_CHANGE_MILLIS
            PatternChange(pattern, all.usualMillis, if (isChange) beforeMillis else afterMillis, afterMillis)
        }
    }

    /** Leaves out patterns that cannot be ranked yet. */
    fun explain(history: List<Attempt>, patterns: List<Pattern>): List<PatternDetail> {
        val samples = samples(groups(history))
        val spread = spread(samples)
        return samples.filter { it.pattern in patterns && it.attempts >= MIN_ATTEMPTS }.map { detail(it, spread) }
    }

    private fun detail(sample: Sample, spread: Double) = PatternDetail(
        score = sample.toScore(),
        cause = cause(sample, spread),
        firstDigitMillis = sample.toScore().playerMillis * sample.firstDigitShare,
        problems = sample.kept.filter { it.attempt.solved }.groupBy { it.attempt.problem }
            .map { (problem, asked) ->
                ProblemTime(
                    problem = problem,
                    usualMillis = exp(asked.map { it.logUsual }.average()),
                    millis = asked.map { it.attempt.totalMillis }.average(),
                )
            }
            .sortedByDescending { it.millis },
    )

    private fun cause(sample: Sample, spread: Double): PatternCause? {
        fun millis(part: Sample) = sample.usualMillis * exp(part.mean * sample.shrinkage)
        return Pattern.all
            .filter { it.operation == sample.pattern.operation && it != sample.pattern }
            .mapNotNull { other ->
                val (matching, rest) = sample.kept.partition { other.matches(it.attempt.problem) }
                if (minOf(matching.size, rest.size) < MIN_CAUSE_ATTEMPTS) return@mapNotNull null
                val with = Sample(sample.pattern, matching)
                val without = Sample(sample.pattern, rest)
                PatternCause(other, millis(with), millis(without)) to with.confidenceAbove(without, spread)
            }
            .filter { (_, confidence) -> confidence >= MIN_CAUSE_CONFIDENCE }
            .maxByOrNull { (_, confidence) -> confidence }
            ?.first
    }

    private class Timed(val index: Int, val attempt: Attempt) {
        val logTime = ln(attempt.totalMillis.toDouble())
    }

    private class Ratio(
        private val timed: Timed,
        val logUsual: Double,
        val referenceSize: Int,
        limit: Double = Double.MAX_VALUE,
    ) {
        val index get() = timed.index
        val attempt get() = timed.attempt
        val value = minOf(timed.logTime - logUsual, limit)

        fun cappedAt(limit: Double) = Ratio(timed, logUsual, referenceSize, limit)
    }

    /** @property attempts includes outliers, which count as practice but not towards the time. */
    private class Sample(val pattern: Pattern, ratios: List<Ratio>) {
        val attempts = ratios.count { it.attempt.solved }
        val kept = withoutOutliers(ratios) { it.value }
        private val weights = kept.indices.map { 0.5.pow((kept.lastIndex - it) / HALF_LIFE) }
        private val totalWeight = weights.sum()
        private val weightedSum = kept.indices.sumOf { weights[it] * kept[it].value }
        private val effectiveCount = totalWeight * totalWeight / weights.sumOf { it * it }
        val mean = if (kept.isEmpty()) 0.0 else weightedSum / totalWeight
        val shrinkage = totalWeight / (totalWeight + SHRINKAGE)

        val slowdown = exp(mean * shrinkage) - 1
        val usualMillis get() = exp(kept.indices.sumOf { weights[it] * kept[it].logUsual } / totalWeight)
        val firstDigitShare
            get() = kept.indices.sumOf {
                weights[it] * kept[it].attempt.firstDigitMillis / kept[it].attempt.totalMillis
            } / totalWeight
        val deviations = kept.map { abs(it.value - mean) }

        fun confidence(spread: Double): Double {
            val referenceSize = kept.map { it.referenceSize }.average()
            return mean / (spread * sqrt(1 / effectiveCount + 1 / referenceSize))
        }

        fun confidenceAbove(other: Sample, spread: Double) =
            (mean - other.mean) / (spread * sqrt(1 / effectiveCount + 1 / other.effectiveCount))

        fun toScore() = PatternScore(pattern, attempts, usualMillis, slowdown)
    }

    private fun groups(history: List<Attempt>): Map<SizeGroup, List<Timed>> = history
        .mapIndexedNotNull { index, attempt ->
            if (attempt.excluded || attempt.totalMillis <= 0) null else Timed(index, attempt)
        }
        .groupBy { SizeGroup.of(it.attempt.problem) }

    private fun samples(groups: Map<SizeGroup, List<Timed>>) = Pattern.all.map { Sample(it, ratios(it, groups)) }

    private fun ratios(pattern: Pattern, groups: Map<SizeGroup, List<Timed>>): List<Ratio> {
        val ratios = groups.filterKeys { it.operation == pattern.operation }.values
            .flatMap { ratios(pattern, it) }
            .sortedBy { it.index }
            .takeLast(MAX_ATTEMPTS_USED)
        val solved = ratios.filter { it.attempt.solved }
        val mean = Sample(pattern, solved).mean
        val limit = centre(solved.map { it.value }) + outlierLimit
        // Running out of time only shows that the answer takes longer than this. A short time says nothing,
        // and a very long one is capped, or the questions the player was most stuck on would be outliers.
        return ratios.filter { it.attempt.solved || it.value > mean }
            .map { if (it.attempt.solved) it else it.cappedAt(limit) }
    }

    // A pattern left in its own reference hides itself. Borrowing is half of all subtractions, so a
    // player 50% slower at it would look only 20% slower.
    private fun ratios(pattern: Pattern, group: List<Timed>): List<Ratio> {
        val (matching, others) = group.partition { pattern.matches(it.attempt.problem) }
        val reference = Reference.of(others.filter { it.attempt.solved }) ?: return emptyList()
        return matching.takeLast(MAX_ATTEMPTS_USED).map { Ratio(it, reference.logUsualAt(it.index), reference.windowSize) }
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
        val centre = centre(items.map(value))
        return items.filter { abs(value(it) - centre) <= outlierLimit }
    }

    private fun centre(values: List<Double>) = if (values.isEmpty()) 0.0 else values.sorted()[(values.size - 1) / 2]

    private fun median(values: List<Double>): Double {
        if (values.isEmpty()) return 0.0
        val sorted = values.sorted()
        val middle = sorted.size / 2
        return if (sorted.size % 2 == 1) sorted[middle] else (sorted[middle - 1] + sorted[middle]) / 2
    }
}
