package dev.tranethan.carry.engine

import java.util.Random as JavaRandom
import kotlin.math.exp

class SimulatedPlayer(
    seed: Long,
    private val weaknesses: Map<Pattern, Double> = emptyMap(),
    private val noise: Double = 0.25,
    private val distractionRate: Double = 0.02,
    private val typingMillis: Double = 0.0,
    private val improvementPerQuestion: Double = 0.0,
) {
    private val random = JavaRandom(seed)
    private var answered = 0

    fun answer(question: Question): Attempt {
        val problem = question.problem
        val size = SizeGroup.of(problem)
        val usual = when (problem.operation) {
            Operation.ADDITION -> 1200.0
            Operation.SUBTRACTION -> 1500.0
            Operation.MULTIPLICATION -> 2000.0
            Operation.DIVISION -> 1800.0
        } * size.firstDigits * size.secondDigits.coerceAtMost(2) / 1.5
        val weakness = weaknesses.entries.fold(1.0) { slow, (pattern, extra) ->
            if (pattern.matches(problem)) slow * (1 + extra) else slow
        }
        val distraction = if (random.nextDouble() < distractionRate) 5.0 else 1.0
        val pace = exp(-improvementPerQuestion * answered++)
        val thinking = usual * weakness * pace * distraction * exp(noise * random.nextGaussian())
        val typing = typingMillis * problem.answer.toString().length
        return Attempt(
            problem = problem,
            firstDigitMillis = thinking.toLong(),
            totalMillis = (thinking + typing).toLong(),
            representative = question.target == null,
        )
    }

    /** Quick play as a new player gets it. */
    fun firstGames(seed: Long, games: Int = 14): List<Attempt> {
        val random = kotlin.random.Random(seed)
        return (1..games).fold(emptyList()) { history, _ ->
            val filler = GapFiller(GapFiller.answersByPattern(history), random)
            val game = mutableListOf<Attempt>()
            repeat(QUESTIONS_PER_GAME) { game += answer(Question(filler.next(game))) }
            history + game
        }
    }

    fun train(seed: Long, patterns: List<Pattern>, questions: Int): List<Attempt> {
        val training = Training(patterns, random = kotlin.random.Random(seed))
        return List(questions) { answer(training.next()) }
    }

    fun quickPlay(seed: Long, questions: Int): List<Attempt> {
        val generator = QuestionGenerator(kotlin.random.Random(seed))
        return List(questions) { answer(Question(generator.next())) }
    }

    companion object {
        const val QUESTIONS_PER_GAME = 38
    }
}
