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

    fun calibrate(seed: Long, rounds: Int = 8): List<Attempt> {
        val random = kotlin.random.Random(seed)
        return (1..rounds).fold(emptyList()) { history, _ ->
            val calibration = Calibration.after(history, random)
            val round = mutableListOf<Attempt>()
            repeat(QUESTIONS_PER_ROUND) { round += answer(Question(calibration.next(round))) }
            history + round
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

    /** Whole games against the clock, each ending with a question the player had no time to solve. */
    fun quickPlayGames(seed: Long, games: Int): List<Attempt> {
        val generator = QuestionGenerator(kotlin.random.Random(seed))
        return (1..games).flatMap {
            var left = 120_000L
            generateSequence {
                if (left <= 0) return@generateSequence null
                val attempt = answer(Question(generator.next()))
                val before = left
                left -= attempt.totalMillis
                if (left >= 0) attempt else attempt.copy(firstDigitMillis = before, totalMillis = before, solved = false)
            }.toList()
        }
    }

    companion object {
        const val QUESTIONS_PER_ROUND = 38
    }
}
