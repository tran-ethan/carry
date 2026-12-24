package dev.tranethan.carry.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import dev.tranethan.carry.engine.Attempt
import dev.tranethan.carry.engine.Operation
import dev.tranethan.carry.engine.Pattern
import dev.tranethan.carry.engine.Problem
import kotlinx.coroutines.flow.Flow

enum class GameMode { QUICK_PLAY, TRAINING, CALIBRATION }

enum class GameState { UNFINISHED, COMPLETE, ENDED_EARLY }

/**
 * @property settings the ids of the patterns mixed into the game, if any. For calibration, its seed.
 * @property durationMillis 0 for calibration, which has no time limit.
 */
@Entity(tableName = "game")
data class GameRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mode: GameMode,
    val settings: String? = null,
    val startedAt: Long,
    val durationMillis: Long,
    val playedMillis: Long = 0,
    val score: Int = 0,
    val state: GameState = GameState.UNFINISHED,
) {
    val patterns: List<Pattern>
        get() = if (mode == GameMode.CALIBRATION) emptyList() else settings.orEmpty().split(",").mapNotNull(Pattern::byId)
}

fun List<Pattern>.toSettings(): String? = if (isEmpty()) null else joinToString(",") { it.id }

@Entity(
    tableName = "attempt",
    foreignKeys = [
        ForeignKey(
            entity = GameRecord::class,
            parentColumns = ["id"],
            childColumns = ["gameId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("gameId")],
)
data class AttemptRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val gameId: Long = 0,
    val leftOperand: Int,
    val operation: Operation,
    val rightOperand: Int,
    val firstDigitMillis: Long,
    val totalMillis: Long,
    val corrections: Int,
    val excluded: Boolean,
    val representative: Boolean,
) {
    constructor(attempt: Attempt) : this(
        leftOperand = attempt.problem.left,
        operation = attempt.problem.operation,
        rightOperand = attempt.problem.right,
        firstDigitMillis = attempt.firstDigitMillis,
        totalMillis = attempt.totalMillis,
        corrections = attempt.corrections,
        excluded = attempt.excluded,
        representative = attempt.representative,
    )

    fun toAttempt() = Attempt(
        problem = Problem(leftOperand, operation, rightOperand),
        firstDigitMillis = firstDigitMillis,
        totalMillis = totalMillis,
        corrections = corrections,
        excluded = excluded,
        representative = representative,
    )
}

@Dao
interface GameDao {
    @Query("SELECT * FROM game WHERE state != 'UNFINISHED' ORDER BY startedAt DESC, id DESC")
    fun endedGames(): Flow<List<GameRecord>>

    @Query("SELECT * FROM game WHERE state = 'UNFINISHED' ORDER BY id DESC LIMIT 1")
    fun unfinishedGame(): GameRecord?

    @Query("SELECT * FROM game WHERE mode = 'CALIBRATION' ORDER BY startedAt DESC, id DESC LIMIT 1")
    fun lastCalibration(): GameRecord?

    @Query("SELECT * FROM attempt WHERE gameId = :gameId ORDER BY id")
    fun attempts(gameId: Long): List<AttemptRecord>

    @Query("SELECT * FROM attempt ORDER BY id")
    fun allAttempts(): List<AttemptRecord>

    @Query(
        "SELECT MAX(score) FROM game " +
            "WHERE mode = 'QUICK_PLAY' AND state = 'COMPLETE' AND id != :exceptId",
    )
    fun bestQuickPlayScore(exceptId: Long): Int?

    @Insert
    fun insert(game: GameRecord): Long

    @Update
    fun update(game: GameRecord)

    @Insert
    fun insert(attempts: List<AttemptRecord>)

    @Transaction
    fun save(game: GameRecord, newAttempts: List<AttemptRecord>): Long {
        val id = if (game.id == 0L) insert(game) else game.id.also { update(game) }
        insert(newAttempts.map { it.copy(gameId = id) })
        return id
    }
}

@Database(entities = [GameRecord::class, AttemptRecord::class], version = 1)
abstract class CarryDatabase : RoomDatabase() {
    abstract fun games(): GameDao
}
