package dev.tranethan.carry.patterns

import dev.tranethan.carry.data.AttemptRecord
import dev.tranethan.carry.data.GameMode
import dev.tranethan.carry.data.GameRecord
import dev.tranethan.carry.data.GameState
import dev.tranethan.carry.engine.Calibration
import dev.tranethan.carry.engine.Pattern
import dev.tranethan.carry.engine.PatternDetail
import dev.tranethan.carry.engine.PatternRanker
import dev.tranethan.carry.engine.PatternReport
import dev.tranethan.carry.engine.PatternScore
import dev.tranethan.carry.engine.QuestionGenerator
import dev.tranethan.carry.engine.QuestionRules

/**
 * @property calibrationLeft how many questions an unfinished calibration, or a new one, still needs.
 */
class Insights(
    val report: PatternReport,
    val details: Map<Pattern, PatternDetail> = emptyMap(),
    val calibrationLeft: Int = Calibration.LENGTH,
) {
    val slowest: List<PatternScore> = report.slow.take(SLOWEST_SHOWN)
    val isAnythingRanked = report.slow.isNotEmpty() || report.onPace.isNotEmpty()
    val canCalibrate = report.needsMore.isNotEmpty()

    fun slowestIn(rules: QuestionRules): List<Pattern> =
        report.slow.map { it.pattern }.filter { QuestionGenerator.canAsk(it, rules) }.take(SLOWEST_SHOWN)

    companion object {
        private const val SLOWEST_SHOWN = 3

        /**
         * @param games newest first.
         * @param attempts oldest first.
         */
        fun of(games: List<GameRecord>, attempts: List<AttemptRecord>): Insights {
            val history = attempts.map { it.toAttempt() }
            val report = PatternRanker.rank(history)
            val unfinished = games.firstOrNull { it.mode == GameMode.CALIBRATION }
                ?.takeIf { it.state == GameState.ENDED_EARLY }
            val answered = attempts.count { it.gameId == unfinished?.id && !it.excluded }
            return Insights(
                report = report,
                details = PatternRanker.explain(history, report.slow.map { it.pattern })
                    .associateBy { it.score.pattern },
                calibrationLeft = Calibration.LENGTH - answered,
            )
        }
    }
}
