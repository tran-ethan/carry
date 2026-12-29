package dev.tranethan.carry.engine

import kotlin.random.Random

/**
 * Asks about the patterns that cannot be ranked yet, and nothing else once there are none left.
 *
 * @param missing the patterns that could not be ranked before this round.
 * @param answered how many answers each pattern had before this round, from [answersByPattern].
 */
class Calibration(
    private val missing: Collection<Pattern>,
    private val answered: Map<Pattern, Int>,
    private val random: Random = Random.Default,
) {
    private val generator = QuestionGenerator(random)

    /** @param attempts the attempts of this round only. */
    fun next(attempts: List<Attempt>): Problem {
        val gaps = gaps(attempts)
        val previous = attempts.lastOrNull()?.problem
        if (gaps.isEmpty()) return generator.nextAfter(previous)

        val operation = Operation.entries.flatMap { List(weight(it, gaps)) { _ -> it } }.random(random)
        // Filling every gap at once would leave the whole list unranked until the last round.
        val gap = gaps.filter { it.operation == operation }.take(AT_ONCE).randomOrNull(random)
        // The patterns of a sum overlap, so some sums are left to chance or there is nothing to compare with.
        val target = gap.takeUnless { !operation.hasNumbers && random.nextBoolean() }
        fun isNew(problem: Problem) = isUsualSize(problem) && attempts.none { it.problem == problem }
        return target?.let { generator.nextMatching(it, ::isNew) }
            ?: generateSequence { generator.next(operation) }.take(TRIES).firstOrNull(::isNew)
            ?: generator.nextAfter(previous)
    }

    private fun gaps(attempts: List<Attempt>): List<Pattern> {
        val inThisRound = answersByPattern(attempts)
        return order.filter {
            it in missing && (answered[it] ?: 0) + (inThisRound[it] ?: 0) < PatternRanker.MIN_ATTEMPTS
        }
    }

    // Each number is a pattern of its own, so × and ÷ have far more to ask. The rest is for variety.
    private fun weight(operation: Operation, gaps: List<Pattern>) = when {
        gaps.none { it.operation == operation } -> 1
        operation.hasNumbers -> 7
        else -> 3
    }

    companion object {
        private const val AT_ONCE = 3
        private const val TRIES = 200

        private val Operation.hasNumbers get() = this == Operation.MULTIPLICATION || this == Operation.DIVISION

        // Likely slow numbers come first. 11 and 12 go together, since only 10 to 12 can be compared with them.
        private val numbers = listOf(7, 8, 9, 12, 11, 6, 4, 3, 5, 10, 2)
            .flatMap { listOf(Pattern.timesTwoDigits(it), Pattern.dividingBy(it)) }

        /** The patterns in the order they are asked. */
        val order: List<Pattern> = numbers + (Pattern.all - numbers.toSet())

        /** @param history every attempt before the round, oldest first. */
        fun after(history: List<Attempt>, random: Random = Random.Default) =
            Calibration(PatternRanker.rank(history).needsMore, answersByPattern(history), random)

        fun answersByPattern(attempts: List<Attempt>): Map<Pattern, Int> = attempts
            .filter { it.solved && !it.excluded && isUsualSize(it.problem) }
            .flatMap { Pattern.matching(it.problem) }
            .groupingBy { it }.eachCount()

        // Other sizes are too rare for the ranker to learn the player's usual time.
        private fun isUsualSize(problem: Problem): Boolean {
            val size = SizeGroup.of(problem)
            return size.secondDigits == 2 && (size.firstDigits == 2 || problem.operation.hasNumbers)
        }
    }
}
