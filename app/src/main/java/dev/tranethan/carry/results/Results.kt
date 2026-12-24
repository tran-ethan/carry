package dev.tranethan.carry.results

import dev.tranethan.carry.engine.Attempt

/** @property previousBest null when this was the first complete game. */
class Results(attempts: List<Attempt>, val previousBest: Int?, val isSaved: Boolean = true) {
    private val timed = attempts.filter { !it.excluded }

    val score = attempts.size
    val averageMillis: Long? = if (timed.isEmpty()) null else timed.sumOf { it.totalMillis } / timed.size
    val slowest: List<Attempt> = timed.sortedByDescending { it.totalMillis }.take(SLOWEST_SHOWN)
    val isBest = previousBest != null && score > previousBest

    private companion object {
        const val SLOWEST_SHOWN = 3
    }
}
