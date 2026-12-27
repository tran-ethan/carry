package dev.tranethan.carry.engine

import kotlin.random.Random

data class QuestionRules(
    val operations: List<Operation>,
    val firstAddends: List<Int>,
    val secondAddends: List<Int>,
    val firstFactors: List<Int>,
    val secondFactors: List<Int>,
) {
    init {
        require(operations.isNotEmpty())
        require(firstAddends.isNotEmpty() && secondAddends.isNotEmpty())
        require(firstFactors.isNotEmpty() && secondFactors.isNotEmpty())
        require(firstFactors.none { it == 0 }) { "Division would divide by zero" }
    }

    companion object {
        val QuickPlay = QuestionRules(
            operations = Operation.entries,
            firstAddends = (2..100).toList(),
            secondAddends = (2..100).toList(),
            firstFactors = (2..12).toList(),
            secondFactors = (2..100).toList(),
        )
    }
}

class QuestionGenerator(
    private val random: Random = Random.Default,
    private val rules: QuestionRules = QuestionRules.QuickPlay,
) {
    fun next(operation: Operation = rules.operations.random(random)): Problem {
        val addend = rules.firstAddends.random(random)
        val otherAddend = rules.secondAddends.random(random)
        val factor = rules.firstFactors.random(random)
        val otherFactor = rules.secondFactors.random(random)
        return when (operation) {
            Operation.ADDITION -> Problem(addend, operation, otherAddend)
            Operation.SUBTRACTION -> Problem(addend + otherAddend, operation, addend)
            Operation.MULTIPLICATION -> Problem(factor, operation, otherFactor)
            Operation.DIVISION -> Problem(factor * otherFactor, operation, factor)
        }
    }

    /**
     * A new question appears at once, so the same one twice in a row would look like an answer that did
     * not count. It is only allowed when the rules leave hardly anything else.
     */
    fun nextAfter(previous: Problem?): Problem =
        generateSequence { next() }.take(TRIES).run { firstOrNull { it != previous } ?: next() }

    /** Null when the rules leave no such problem, or so few that looking for one would hold up the game. */
    fun nextMatching(pattern: Pattern, accept: (Problem) -> Boolean = { true }): Problem? {
        if (pattern.operation !in rules.operations) return null
        return generateSequence { next(pattern.operation) }.take(MATCHING_TRIES)
            .firstOrNull { pattern.matches(it) && accept(it) }
    }

    companion object {
        private const val TRIES = 20
        private const val MATCHING_TRIES = 2_000

        fun canAsk(pattern: Pattern, rules: QuestionRules): Boolean =
            QuestionGenerator(Random(0), rules).nextMatching(pattern) != null

        /** Always draws from Quick play ranges, where every pattern has matching problems. */
        fun matching(
            pattern: Pattern,
            random: Random = Random.Default,
            accept: (Problem) -> Boolean = { true },
        ): Problem {
            val generator = QuestionGenerator(random)
            return generateSequence { generator.next(pattern.operation) }
                .first { pattern.matches(it) && accept(it) }
        }
    }
}
