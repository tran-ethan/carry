package dev.tranethan.carry.game

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.tranethan.carry.custom.CustomGame
import dev.tranethan.carry.data.GameMode
import dev.tranethan.carry.data.GameRecord
import dev.tranethan.carry.data.GameStore
import dev.tranethan.carry.data.HistoryFile
import dev.tranethan.carry.data.Settings
import dev.tranethan.carry.data.SettingsStore
import dev.tranethan.carry.data.patternsToCheck
import dev.tranethan.carry.data.toSettings
import dev.tranethan.carry.engine.Attempt
import dev.tranethan.carry.engine.Calibration
import dev.tranethan.carry.engine.Pattern
import dev.tranethan.carry.engine.PatternRanker
import dev.tranethan.carry.engine.Question
import dev.tranethan.carry.engine.QuestionGenerator
import dev.tranethan.carry.engine.QuestionRules
import dev.tranethan.carry.engine.Training
import dev.tranethan.carry.patterns.Insights
import dev.tranethan.carry.results.RankingProgress
import dev.tranethan.carry.results.Results
import dev.tranethan.carry.settings.Transfer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

class GameViewModel(private val store: GameStore, val settingsStore: SettingsStore) : ViewModel() {
    var isLoading by mutableStateOf(true)
        private set
    var game by mutableStateOf<Game?>(null)
        private set
    var results by mutableStateOf<Results?>(null)
        private set

    /** Null until loaded. */
    val endedGames: StateFlow<List<GameRecord>?> =
        store.endedGames.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Null until loaded. Follows the ended games, so nothing is ranked while the player is answering. */
    val insights: StateFlow<Insights?> = endedGames.filterNotNull()
        .map { Insights.of(store.allAttempts()) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Null until loaded. */
    val settings: StateFlow<Settings?> =
        settingsStore.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Null when there is nothing to tell. */
    var transfer by mutableStateOf<Transfer?>(null)
        private set

    private var recording: GameStore.Recording? = null
    private var ticker: Job? = null

    init {
        viewModelScope.launch {
            store.unfinishedGame()?.let {
                val calibration = if (it.mode == GameMode.CALIBRATION) {
                    withContext(Dispatchers.Default) { Calibration.after(it.history()) }
                } else {
                    null
                }
                open(it, startsPaused = true, calibration)
            }
            settings.filterNotNull().first()
            isLoading = false
        }
    }

    suspend fun attempts(game: GameRecord): List<Attempt> = store.attempts(game)

    fun delete(game: GameRecord) = store.delete(game)

    fun deleteHistory() = store.deleteAll()

    fun exportHistory(open: () -> OutputStream) = transfer(Transfer.Failed.NOT_EXPORTED) {
        val file = HistoryFile(store.export(), settingsStore.settings.first())
        open().use(file::write)
        Transfer.Exported(file.games.size)
    }

    /** Only reads the file. [importHistory] saves it. */
    fun openHistory(open: () -> InputStream) = transfer(Transfer.Failed.UNREADABLE) {
        val file = HistoryFile.read(open)
        Transfer.Ready(file, store.missing(file.games).size)
    }

    fun importHistory(file: HistoryFile) = transfer(Transfer.Failed.NOT_IMPORTED) {
        val missing = store.missing(file.games)
        if (store.import(missing)) {
            settingsStore.import(file.settings)
            Transfer.Imported(missing.size)
        } else {
            Transfer.Failed.NOT_IMPORTED
        }
    }

    fun forgetTransfer() {
        if (transfer != Transfer.Working) transfer = null
    }

    private fun transfer(failure: Transfer, block: suspend () -> Transfer) {
        if (transfer == Transfer.Working) return
        transfer = Transfer.Working
        viewModelScope.launch {
            transfer = withContext(Dispatchers.IO) {
                try {
                    block()
                } catch (_: HistoryFile.FromNewerVersion) {
                    Transfer.Failed.NEWER_VERSION
                } catch (_: IOException) {
                    failure
                } catch (_: SecurityException) {
                    // The app the file belongs to can take back the permission to open it.
                    failure
                }
            }
        }
    }

    fun startQuickPlay() {
        val patterns = endedGames.value.orEmpty().patternsToCheck()
        start(store.begin(GameMode.QUICK_PLAY, Game.QUICK_PLAY_MILLIS, patterns.toSettings()))
    }

    fun startTraining(patterns: List<Pattern>) =
        start(store.begin(GameMode.TRAINING, Game.QUICK_PLAY_MILLIS, patterns.toSettings()))

    fun startCalibration() {
        val insights = insights.value ?: return
        start(
            store.begin(GameMode.CALIBRATION, Game.QUICK_PLAY_MILLIS),
            Calibration(insights.report.needsMore, insights.answered),
        )
    }

    fun startCustom(custom: CustomGame) {
        val patterns = if (custom.slowShare == 0) {
            emptyList()
        } else {
            insights.value?.slowestIn(custom.rules()).orEmpty()
        }
        settingsStore.setCustom(custom)
        start(store.begin(GameMode.CUSTOM, custom.durationMillis, custom.toSettings(patterns)))
    }

    fun pause() {
        game?.pause()
    }

    fun resume() {
        game?.resume()
        tickWhilePlaying()
    }

    fun leave() {
        ticker?.cancel()
        val game = game
        val recording = recording
        if (game != null && recording != null && game.isEndless && game.score > 0 && game.phase != Game.Phase.FINISHED) {
            game.finish()
            ticker = viewModelScope.launch { showResults(game, recording) }
            return
        }
        game?.let { recording?.save(it, leaving = true) }
        this.game = null
        results = null
    }

    private fun start(recording: GameStore.Recording, calibration: Calibration? = null) {
        open(recording, startsPaused = false, calibration)
        tickWhilePlaying()
    }

    private fun open(recording: GameStore.Recording, startsPaused: Boolean, calibration: Calibration?) {
        this.recording = recording
        results = null
        game = Game(
            clock = SystemClock::elapsedRealtime,
            durationMillis = recording.durationMillis.takeIf { it > 0 },
            earlierAttempts = recording.earlierAttempts,
            earlierPlayedMillis = recording.earlierPlayedMillis,
            startsPaused = startsPaused,
            onProgress = recording::save,
            nextQuestion = questions(recording, calibration),
        )
    }

    private fun questions(recording: GameStore.Recording, calibration: Calibration?): (List<Attempt>) -> Question {
        val patterns = recording.patterns
        val custom = recording.custom
        return when {
            calibration != null -> { attempts -> Question(calibration.next(attempts)) }
            custom != null -> {
                val next = mixed(patterns, custom.slowShare / 100.0, custom.rules());
                { next(it).copy(representative = false) }
            }
            recording.mode == GameMode.TRAINING -> mixed(patterns, Training.DEFAULT_SHARE)
            else -> mixed(patterns, CHECKING_SHARE)
        }
    }

    private fun mixed(
        patterns: List<Pattern>,
        share: Double,
        rules: QuestionRules = QuestionRules.QuickPlay,
    ): (List<Attempt>) -> Question {
        if (patterns.isEmpty()) {
            val generator = QuestionGenerator(rules = rules)
            return { Question(generator.nextAfter(it.lastOrNull()?.problem)) }
        }
        val training = Training(patterns, share, rules = rules)
        return { training.next(it.lastOrNull()?.problem) }
    }

    private fun tickWhilePlaying() {
        val game = game ?: return
        val recording = recording ?: return
        ticker?.cancel()
        ticker = viewModelScope.launch {
            while (game.phase == Game.Phase.PLAYING) {
                game.tick()
                delay(TICK_MILLIS)
            }
            if (game.phase == Game.Phase.FINISHED) {
                // The results have buttons where the keys were, so fingers get a moment to stop typing.
                delay(TIMES_UP_MILLIS)
                showResults(game, recording)
            }
        }
    }

    private suspend fun showResults(game: Game, recording: GameStore.Recording) {
        results = results(game, recording)
        this.game = null
    }

    private suspend fun results(game: Game, recording: GameStore.Recording): Results {
        val trained = if (recording.mode == GameMode.TRAINING) recording.patterns else emptyList()
        return Results(
            attempts = game.attempts,
            previousBest = if (recording.mode == GameMode.QUICK_PLAY) recording.previousBest() else null,
            isSaved = recording.isSaved(),
            mode = recording.mode,
            trained = trained,
            custom = recording.custom,
            changes = if (trained.isEmpty()) {
                emptyList()
            } else {
                withContext(Dispatchers.Default) {
                    PatternRanker.compare(recording.history(), game.attempts, trained)
                }
            },
            ranking = if (recording.mode != GameMode.CALIBRATION) {
                null
            } else {
                withContext(Dispatchers.Default) {
                    val history = recording.history()
                    RankingProgress(
                        before = PatternRanker.rank(history).rankedCount,
                        after = PatternRanker.rank(history + game.attempts).rankedCount,
                    )
                }
            },
        )
    }

    private companion object {
        const val TICK_MILLIS = 50L
        const val TIMES_UP_MILLIS = 1_200L

        // One question in ten, so the score still compares with other Quick play games.
        const val CHECKING_SHARE = 0.1
    }
}
