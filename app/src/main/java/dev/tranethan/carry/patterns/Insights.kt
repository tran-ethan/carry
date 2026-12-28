package dev.tranethan.carry.patterns

import dev.tranethan.carry.data.AttemptRecord
import dev.tranethan.carry.engine.GapFiller
import dev.tranethan.carry.engine.Pattern
import dev.tranethan.carry.engine.PatternDetail
import dev.tranethan.carry.engine.PatternRanker
import dev.tranethan.carry.engine.PatternReport
import dev.tranethan.carry.engine.PatternScore
import dev.tranethan.carry.engine.QuestionGenerator
import dev.tranethan.carry.engine.QuestionRules

/** @property answered how many answers each pattern has. */
class Insights(
    val report: PatternReport,
    val details: Map<Pattern, PatternDetail> = emptyMap(),
    val answered: Map<Pattern, Int> = emptyMap(),
) {
    val slowest: List<PatternScore> = report.slow.take(SLOWEST_SHOWN)
    val rankedCount = report.slow.size + report.onPace.size
    val isAnythingRanked = rankedCount > 0
    val isEverythingRanked = report.needsMore.isEmpty()

    fun slowestIn(rules: QuestionRules): List<Pattern> =
        report.slow.map { it.pattern }.filter { QuestionGenerator.canAsk(it, rules) }.take(SLOWEST_SHOWN)

    companion object {
        private const val SLOWEST_SHOWN = 3

        /** @param attempts oldest first. */
        fun of(attempts: List<AttemptRecord>): Insights {
            val history = attempts.map { it.toAttempt() }
            val report = PatternRanker.rank(history)
            return Insights(
                report = report,
                details = PatternRanker.explain(history, report.slow.map { it.pattern })
                    .associateBy { it.score.pattern },
                answered = GapFiller.answersByPattern(history),
            )
        }
    }
}
