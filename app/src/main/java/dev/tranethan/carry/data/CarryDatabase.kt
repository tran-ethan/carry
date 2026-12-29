package dev.tranethan.carry.data

import androidx.room.AutoMigration
import androidx.room.ColumnInfo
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
import dev.tranethan.carry.custom.CustomGame
import dev.tranethan.carry.engine.Attempt
import dev.tranethan.carry.engine.Operation
import dev.tranethan.carry.engine.Pattern
import dev.tranethan.carry.engine.Problem
import kotlinx.coroutines.flow.Flow

enum class GameMode { QUICK_PLAY, TRAINING, CALIBRATION, CUSTOM }

enum class GameState { UNFINISHED, COMPLETE, ENDED_EARLY }

/**
 * @property settings the ids of the patterns mixed into the game, if any. For a custom
 * game, its rules and then the patterns.
 * @property durationMillis 0 for no time limit. A calibration without one is from before they had rounds.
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
        get() = when (mode) {
            GameMode.CALIBRATION -> ""
            GameMode.CUSTOM -> settings.orEmpty().substringAfter(CUSTOM_SEPARATOR, "")
            else -> settings.orEmpty()
        }.split(",").mapNotNull(Pattern::byId)

    /** Null for every other mode. */
    val custom: CustomGame?
        get() = if (mode != GameMode.CUSTOM) {
            null
        } else {
            CustomGame.decode(settings.orEmpty().substringBefore(CUSTOM_SEPARATOR)) ?: CustomGame()
        }
}

private const val CUSTOM_SEPARATOR = "|"

fun List<Pattern>.toSettings(): String? = if (isEmpty()) null else joinToString(",") { it.id }

fun CustomGame.toSettings(patterns: List<Pattern>): String =
    encode() + CUSTOM_SEPARATOR + patterns.toSettings().orEmpty()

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
    @ColumnInfo(defaultValue = "1") val solved: Boolean,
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
        solved = attempt.solved,
    )

    fun toAttempt() = Attempt(
        problem = Problem(leftOperand, operation, rightOperand),
        firstDigitMillis = firstDigitMillis,
        totalMillis = totalMillis,
        corrections = corrections,
        excluded = excluded,
        representative = representative,
        solved = solved,
    )
}

@Dao
interface GameDao {
    // An unfinished calibration from before they had rounds cannot be continued, so it counts as ended.
    @Query(
        "SELECT * FROM game " +
            "WHERE state != 'UNFINISHED' OR (mode = 'CALIBRATION' AND durationMillis = 0) " +
            "ORDER BY startedAt DESC, id DESC",
    )
    fun endedGames(): Flow<List<GameRecord>>

    @Query(
        "SELECT * FROM game " +
            "WHERE state = 'UNFINISHED' AND NOT (mode = 'CALIBRATION' AND durationMillis = 0) " +
            "ORDER BY id DESC LIMIT 1",
    )
    fun unfinishedGame(): GameRecord?

    @Query("SELECT * FROM attempt WHERE gameId = :gameId ORDER BY id")
    fun attempts(gameId: Long): List<AttemptRecord>

    @Query("SELECT * FROM game ORDER BY startedAt, id")
    fun allGames(): List<GameRecord>

    // Imported games are saved later than newer ones, so the ids are not in the order they were played.
    @Query(
        "SELECT attempt.* FROM attempt JOIN game ON game.id = attempt.gameId " +
            "ORDER BY game.startedAt, game.id, attempt.id",
    )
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

    /** Takes its attempts along. */
    @Query("DELETE FROM game WHERE id = :id")
    fun delete(id: Long)

    @Query("DELETE FROM game")
    fun deleteAll()

    @Transaction
    fun save(game: GameRecord, newAttempts: List<AttemptRecord>): Long {
        val id = if (game.id == 0L) insert(game) else game.id.also { update(game) }
        insert(newAttempts.map { it.copy(gameId = id) })
        return id
    }

    @Transaction
    fun saveAll(games: List<SavedGame>) = games.forEach { save(it.game, it.attempts) }
}

@Database(
    entities = [GameRecord::class, AttemptRecord::class],
    version = 2,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
abstract class CarryDatabase : RoomDatabase() {
    abstract fun games(): GameDao
}
