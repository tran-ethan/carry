@file:OptIn(ExperimentalSerializationApi::class)

package dev.tranethan.carry.data

import dev.tranethan.carry.custom.CustomGame
import dev.tranethan.carry.engine.Operation
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream
import kotlinx.serialization.json.encodeToStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/** @property attempts in the order they were asked. */
data class SavedGame(val game: GameRecord, val attempts: List<AttemptRecord>)

/** Everything the app stores, to move it to another phone. */
data class HistoryFile(val games: List<SavedGame>, val settings: Settings) {
    fun write(output: OutputStream) = json.encodeToStream(
        FileContent(APP, FORMAT, games.map(::FileGame), FileSettings(settings)),
        output,
    )

    class FromNewerVersion : IOException()

    companion object {
        // Raise it with every change to the file, and keep reading the older formats.
        private const val FORMAT = 2
        private const val APP = "dev.tranethan.carry"

        private val json = Json
        private val headerJson = Json { ignoreUnknownKeys = true }

        /**
         * @param open called twice, because the format has to be known before the rest is read.
         * @throws IOException if any of it is not as it should be.
         */
        fun read(open: () -> InputStream): HistoryFile = try {
            val header = open().use { headerJson.decodeFromStream<FileHeader>(it) }
            require(header.app == APP)
            if (header.format > FORMAT) throw FromNewerVersion()
            val content = open().use { json.decodeFromStream<FileContent>(it) }
            HistoryFile(content.games.map { it.toSavedGame() }, content.settings.toSettings(content.format))
        } catch (e: IllegalArgumentException) {
            throw IOException(e)
        }
    }
}

@Serializable
private class FileHeader(val app: String, val format: Int)

// Only what an older format lacks has a default, so a file with something missing is refused.
@Serializable
private class FileContent(
    val app: String,
    val format: Int,
    val games: List<FileGame>,
    val settings: FileSettings,
)

@Serializable
private class FileGame(
    val mode: GameMode,
    val settings: String?,
    val startedAt: Long,
    val durationMillis: Long,
    val playedMillis: Long,
    val score: Int,
    val state: GameState,
    val answers: List<FileAnswer>,
) {
    constructor(saved: SavedGame) : this(
        mode = saved.game.mode,
        settings = saved.game.settings,
        startedAt = saved.game.startedAt,
        durationMillis = saved.game.durationMillis,
        playedMillis = saved.game.playedMillis,
        score = saved.game.score,
        state = saved.game.state,
        answers = saved.attempts.map(::FileAnswer),
    )

    fun toSavedGame(): SavedGame {
        require(startedAt >= 0 && durationMillis >= 0 && playedMillis >= 0 && score >= 0)
        val game = GameRecord(
            mode = mode,
            settings = settings,
            startedAt = startedAt,
            durationMillis = durationMillis,
            playedMillis = playedMillis,
            score = score,
            // An unfinished game would open by itself the next time the app starts.
            state = if (state == GameState.UNFINISHED) GameState.ENDED_EARLY else state,
        )
        return SavedGame(game, answers.map { it.toRecord() })
    }
}

@Serializable
private class FileAnswer(
    val left: Int,
    val operation: Operation,
    val right: Int,
    val firstDigitMillis: Long,
    val totalMillis: Long,
    val corrections: Int,
    val excluded: Boolean,
    val representative: Boolean,
    val solved: Boolean,
) {
    constructor(attempt: AttemptRecord) : this(
        left = attempt.leftOperand,
        operation = attempt.operation,
        right = attempt.rightOperand,
        firstDigitMillis = attempt.firstDigitMillis,
        totalMillis = attempt.totalMillis,
        corrections = attempt.corrections,
        excluded = attempt.excluded,
        representative = attempt.representative,
        solved = attempt.solved,
    )

    fun toRecord(): AttemptRecord {
        require(left in OPERANDS && right in OPERANDS && (operation != Operation.DIVISION || right != 0))
        require(firstDigitMillis >= 0 && totalMillis >= 0 && corrections >= 0)
        return AttemptRecord(
            leftOperand = left,
            operation = operation,
            rightOperand = right,
            firstDigitMillis = firstDigitMillis,
            totalMillis = totalMillis,
            corrections = corrections,
            excluded = excluded,
            representative = representative,
            solved = solved,
        )
    }

    private companion object {
        // The app never asks about more than 13 × 9999.
        val OPERANDS = 0..999_999
    }
}

@Serializable
private class FileSettings(
    val keypadOrder: KeypadOrder,
    val vibrates: Boolean,
    val showsTimeLeft: Boolean? = null,
    val custom: String,
    val presets: List<String>,
) {
    constructor(settings: Settings) : this(
        keypadOrder = settings.keypadOrder,
        vibrates = settings.vibrates,
        showsTimeLeft = settings.showsTimeLeft,
        custom = settings.custom.encode(),
        presets = settings.presets.map { it.encode() },
    )

    fun toSettings(format: Int) = Settings(
        keypadOrder = keypadOrder,
        vibrates = vibrates,
        showsTimeLeft = if (format < 2) true else requireNotNull(showsTimeLeft),
        custom = decode(custom),
        presets = presets.map(::decode),
    )

    private fun decode(text: String) = requireNotNull(CustomGame.decode(text))
}
