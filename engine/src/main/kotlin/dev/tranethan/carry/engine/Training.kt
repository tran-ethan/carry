package dev.tranethan.carry.engine

import kotlin.math.roundToInt
import kotlin.random.Random

class Training(
    private val patterns: List<Pattern>,
    targetedShare: Double = DEFAULT_SHARE,
    private val random: Random = Random.Default,
    rules: QuestionRules = QuestionRules.QuickPlay,
) {
    private val normal = QuestionGenerator(random, rules)
    private val targetedPerBlock = (targetedShare * BLOCK).roundToInt()
    private val block = ArrayDeque<Boolean>()
    private val rotation = ArrayDeque<Pattern>()
    private val recent = ArrayDeque<Problem>()

    init {
        require(patterns.isNotEmpty())
        require(targetedShare in 0.0..1.0)
    }

    fun next(previous: Problem? = null): Question {
        // Dealing from blocks keeps the share exact even in a short game.
        if (block.isEmpty()) block += List(BLOCK) { it < targetedPerBlock }.shuffled(random)
        return if (block.removeFirst()) targeted(previous) else Question(normal.nextAfter(previous))
    }

    private fun targeted(previous: Problem?): Question {
        if (rotation.isEmpty()) rotation += patterns.shuffled(random)
        val pattern = rotation.removeFirst()
        val problem = normal.nextMatching(pattern) { it !in recent && it != previous }
            ?: normal.nextMatching(pattern) { it != previous }
            ?: return Question(normal.nextAfter(previous))
        recent += problem
        if (recent.size > REMEMBERED) recent.removeFirst()
        return Question(problem, target = pattern)
    }

    companion object {
        const val DEFAULT_SHARE = 0.4
        private const val BLOCK = 10
        private const val REMEMBERED = 20
    }
}
