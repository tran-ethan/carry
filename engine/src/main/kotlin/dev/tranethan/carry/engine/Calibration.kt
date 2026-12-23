package dev.tranethan.carry.engine

import kotlin.random.Random

/**
 * Every pattern gets at least [PatternRanker.MIN_ATTEMPTS] questions, so the whole list can be ranked
 * at the end. The factors and divisors never overlap and need 176 questions by themselves.
 *
 * The same seed and attempts always give the same question, so a paused calibration can resume.
 */
class Calibration(private val seed: Long) {
    private val planned: List<Problem> = Random(seed).let { random ->
        val factors = (2..12).flatMap { listOf(Pattern.timesTwoDigits(it), Pattern.dividingBy(it)) }
        val factorProblems = factors.flatMap { pattern ->
            List(PatternRanker.MIN_ATTEMPTS) { QuestionGenerator.matching(pattern, random, ::isUsualSize) }
        }
        val problems = factorProblems +
            balanced(Operation.ADDITION, ADDITIONS, random) +
            balanced(Operation.SUBTRACTION, SUBTRACTIONS, random)
        problems.shuffled(random)
    }

    /**
     * @param attempts the attempts of this calibration only, oldest first.
     * @return null once the calibration is complete.
     */
    fun question(attempts: List<Attempt>): Question? {
        planned.getOrNull(attempts.size)?.let { return Question(it) }
        val replacement = attempts.size - planned.size
        val excluded = attempts.filter { it.excluded }.getOrNull(replacement) ?: return null
        return Question(similarTo(excluded.problem, Random(seed + attempts.size)))
    }

    private fun similarTo(problem: Problem, random: Random): Problem {
        val patterns = Pattern.matching(problem)
        val generator = QuestionGenerator(random)
        return generateSequence { generator.next(problem.operation) }
            .first { it != problem && isUsualSize(it) && Pattern.matching(it).containsAll(patterns) }
    }

    /** Each pattern also needs problems that do not match it, or there is nothing to compare it with. */
    private fun balanced(operation: Operation, count: Int, random: Random): List<Problem> {
        val patterns = Pattern.all.filter { it.operation == operation }
        val generator = QuestionGenerator(random)

        fun attempt(): List<Problem>? {
            val matching = patterns.associateWithTo(HashMap()) { PatternRanker.MIN_ATTEMPTS }
            val others = patterns.associateWithTo(HashMap()) { MIN_NOT_MATCHING }
            fun needsFor(pattern: Pattern, problem: Problem) = if (pattern.matches(problem)) matching else others

            val chosen = List(count) {
                val best = generateSequence { generator.next(operation) }
                    .filter(::isUsualSize)
                    .take(CHOICES)
                    .maxBy { problem -> patterns.sumOf { maxOf(0, needsFor(it, problem).getValue(it)) } }
                patterns.forEach { needsFor(it, best).merge(it, -1, Int::plus) }
                best
            }
            return chosen.takeIf { (matching.values + others.values).all { it <= 0 } }
        }
        return generateSequence { attempt() ?: emptyList() }.first { it.isNotEmpty() }
    }

    // Other sizes are too rare for the ranker to learn the player's usual time.
    private fun isUsualSize(problem: Problem): Boolean {
        val size = SizeGroup.of(problem)
        val reversible = problem.operation == Operation.ADDITION || problem.operation == Operation.SUBTRACTION
        return size.secondDigits == 2 && (size.firstDigits == 2 || !reversible)
    }

    companion object {
        const val LENGTH = 210
        private const val ADDITIONS = 20
        private const val SUBTRACTIONS = LENGTH - 176 - ADDITIONS
        private const val MIN_NOT_MATCHING = 6
        private const val CHOICES = 20
    }
}
