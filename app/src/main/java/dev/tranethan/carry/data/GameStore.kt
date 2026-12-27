package dev.tranethan.carry.data

import android.database.sqlite.SQLiteException
import dev.tranethan.carry.engine.Attempt
import dev.tranethan.carry.engine.Pattern
import dev.tranethan.carry.game.Game
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class GameStore(private val dao: GameDao) {
    // Saves run one at a time and in order, and finish even if the screen that asked for them is gone.
    private val oneAtATime = Dispatchers.IO.limitedParallelism(1)
    private val scope = CoroutineScope(SupervisorJob() + oneAtATime)

    /** Newest first, without a game still being played. */
    val endedGames: Flow<List<GameRecord>> = dao.endedGames()

    fun begin(mode: GameMode, durationMillis: Long, settings: String? = null) = Recording(
        GameRecord(
            mode = mode,
            settings = settings,
            startedAt = System.currentTimeMillis(),
            durationMillis = durationMillis,
        ),
        emptyList(),
    )

    suspend fun unfinishedGame(): Recording? = withContext(oneAtATime) { dao.unfinishedGame()?.let(::reopen) }

    /** Null when the last calibration was finished, or there was none. */
    suspend fun calibrationToContinue(): Recording? = withContext(oneAtATime) {
        dao.lastCalibration()?.takeIf { it.state != GameState.COMPLETE }?.let(::reopen)
    }

    /** Oldest first. */
    suspend fun allAttempts(): List<AttemptRecord> = withContext(oneAtATime) { dao.allAttempts() }

    private fun reopen(game: GameRecord) = Recording(game, dao.attempts(game.id).map { it.toAttempt() })

    inner class Recording internal constructor(
        private var record: GameRecord,
        val earlierAttempts: List<Attempt>,
    ) {
        val mode = record.mode
        val settings = record.settings
        val patterns = record.patterns
        val custom = record.custom
        val durationMillis = record.durationMillis
        val earlierPlayedMillis = record.playedMillis
        private var handedOver = earlierAttempts.size
        private val unsaved = mutableListOf<AttemptRecord>()
        private var lastSaveWorked = true

        /** A game with no answers is not worth keeping, so nothing is written before the first one. */
        fun save(game: Game, leaving: Boolean = false) {
            if (game.attempts.isEmpty()) return
            val state = when {
                game.phase == Game.Phase.FINISHED -> GameState.COMPLETE
                leaving -> GameState.ENDED_EARLY
                else -> GameState.UNFINISHED
            }
            val playedMillis = game.playedMillis
            val score = game.score
            val newAttempts = game.attempts.drop(handedOver).map(::AttemptRecord)
            handedOver = game.attempts.size
            scope.launch {
                record = record.copy(playedMillis = playedMillis, score = score, state = state)
                unsaved += newAttempts
                // A full phone must not end the game. The next save tries again with everything missing.
                lastSaveWorked = try {
                    record = record.copy(id = dao.save(record, unsaved))
                    unsaved.clear()
                    true
                } catch (_: SQLiteException) {
                    false
                }
            }
        }

        suspend fun isSaved(): Boolean = withContext(oneAtATime) { lastSaveWorked }

        /** Every attempt from other games, oldest first. */
        suspend fun history(): List<Attempt> = withContext(oneAtATime) {
            dao.allAttempts().filter { it.gameId != record.id }.map { it.toAttempt() }
        }

        suspend fun previousBest(): Int? = withContext(oneAtATime) { dao.bestQuickPlayScore(exceptId = record.id) }
    }
}

/** Oldest first. A game ended early would look like a bad score. */
fun List<GameRecord>.quickPlayScores(): List<Int> =
    filter { it.mode == GameMode.QUICK_PLAY && it.state == GameState.COMPLETE }.map { it.score }.asReversed()

private const val GAMES_THAT_CHECK = 3

/**
 * The patterns trained last, until enough Quick play games have checked that the improvement lasts.
 * Expects the newest game first.
 */
fun List<GameRecord>.patternsToCheck(): List<Pattern> {
    val sinceTraining = takeWhile { it.mode != GameMode.TRAINING }
    if (sinceTraining.count { it.mode == GameMode.QUICK_PLAY } >= GAMES_THAT_CHECK) return emptyList()
    return getOrNull(sinceTraining.size)?.patterns.orEmpty()
}
