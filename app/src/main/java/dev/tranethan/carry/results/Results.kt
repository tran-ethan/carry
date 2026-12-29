package dev.tranethan.carry.results

import dev.tranethan.carry.custom.CustomGame
import dev.tranethan.carry.data.GameMode
import dev.tranethan.carry.engine.Attempt
import dev.tranethan.carry.engine.Pattern
import dev.tranethan.carry.engine.PatternChange
import dev.tranethan.carry.ui.toTenths

/**
 * @property previousBest null when this was the first complete game, or not Quick play.
 * @property trained the patterns the player picked, empty unless this was training.
 * @property custom what was played, if it was a custom game.
 * @property changes one for each trained pattern that came up.
 * @property ranking null unless this was calibration.
 */
class Results(
    attempts: List<Attempt>,
    val previousBest: Int?,
    val isSaved: Boolean = true,
    val mode: GameMode = GameMode.QUICK_PLAY,
    val trained: List<Pattern> = emptyList(),
    val custom: CustomGame? = null,
    val changes: List<PatternChange> = emptyList(),
    val ranking: RankingProgress? = null,
) {
    private val timed = attempts.filter { it.solved && !it.excluded }

    val score = attempts.count { it.solved }
    val averageMillis: Long? = if (timed.isEmpty()) null else timed.sumOf { it.totalMillis } / timed.size

    /** Can include the question that was open when time ran out, if the player was stuck on it. */
    val slowestFirst: List<Attempt> = attempts
        .filter { if (it.solved) !it.excluded else it.totalMillis > (averageMillis ?: 0) }
        .sortedByDescending { it.totalMillis }

    /** Questions that were paused come last, because their time means nothing. */
    val everyQuestion: List<Attempt> =
        attempts.sortedWith(compareBy<Attempt> { it.excluded }.thenByDescending { it.totalMillis })
    val isBest = previousBest != null && score > previousBest

    /** Null when no pattern got faster. */
    val biggestGain: PatternChange? = changes.maxByOrNull { it.gainMillis }?.takeIf { it.gainMillis > 0 }
}

/** How many patterns were ranked before and after the round. */
data class RankingProgress(val before: Int, val after: Int) {
    val isComplete get() = after == Pattern.all.size
}

val PatternChange.gainMillis: Long get() = toTenths(beforeMillis) - toTenths(afterMillis)
