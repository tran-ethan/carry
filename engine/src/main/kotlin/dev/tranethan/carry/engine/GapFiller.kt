package dev.tranethan.carry.engine

import kotlin.random.Random

/**
 * Quick play questions whose factor or divisor still needs answers before it can be ranked. The
 * operation stays random, so scores can be compared with games played once everything is ranked.
 *
 * @param answered how many answers each pattern had before this game.
 */
class GapFiller(private val answered: Map<Pattern, Int>, private val random: Random = Random.Default) {
    private val generator = QuestionGenerator(random)

    /** @param attempts the attempts of this game only. */
    fun next(attempts: List<Attempt>): Problem {
        val problem = generator.nextAfter(attempts.lastOrNull()?.problem)
        val gap = gaps(problem.operation, attempts).randomOrNull(random) ?: return problem
        return generator.nextMatching(gap) { new -> attempts.none { it.problem == new } } ?: problem
    }

    // Filling every gap at once would leave the whole list unranked until the last few games.
    private fun gaps(operation: Operation, attempts: List<Attempt>): List<Pattern> {
        val inThisGame = answersByPattern(attempts)
        return order
            .filter { it.operation == operation }
            .filter { (answered[it] ?: 0) + (inThisGame[it] ?: 0) < PatternRanker.MIN_ATTEMPTS }
            .take(AT_ONCE)
    }

    companion object {
        private const val AT_ONCE = 3

        // The numbers most likely to be slow come first, so there is something to train early on.
        private val order = listOf(7, 8, 12, 9, 6, 11, 4, 3, 5, 10, 2)
            .flatMap { listOf(Pattern.timesTwoDigits(it), Pattern.dividingBy(it)) }

        fun answersByPattern(attempts: List<Attempt>): Map<Pattern, Int> =
            attempts.filter { !it.excluded }.flatMap { Pattern.matching(it.problem) }.groupingBy { it }.eachCount()
    }
}
