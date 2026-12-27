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
import dev.tranethan.carry.results.Results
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
import kotlin.random.Random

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
        .map { Insights.of(it, store.allAttempts()) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Null until loaded. */
    val settings: StateFlow<Settings?> =
        settingsStore.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private var recording: GameStore.Recording? = null
    private var ticker: Job? = null

    init {
        viewModelScope.launch {
            store.unfinishedGame()?.let { open(it, startsPaused = true) }
            settings.filterNotNull().first()
            isLoading = false
        }
    }

    fun startQuickPlay() {
        val patterns = endedGames.value.orEmpty().patternsToCheck()
        start(store.begin(GameMode.QUICK_PLAY, Game.QUICK_PLAY_MILLIS, patterns.toSettings()))
    }

    fun startTraining(patterns: List<Pattern>) =
        start(store.begin(GameMode.TRAINING, Game.QUICK_PLAY_MILLIS, patterns.toSettings()))

    fun startCustom(custom: CustomGame) {
        val patterns = if (custom.slowShare == 0) {
            emptyList()
        } else {
            insights.value?.slowestIn(custom.operations).orEmpty()
        }
        settingsStore.setCustom(custom)
        start(store.begin(GameMode.CUSTOM, custom.durationMillis, custom.toSettings(patterns)))
    }

    /** Continues an unfinished calibration if there is one. */
    fun startCalibration() {
        if (isLoading) return
        isLoading = true
        viewModelScope.launch {
            // Read from the store, because insights can lag behind a calibration that was just left.
            start(
                store.calibrationToContinue()
                    ?: store.begin(GameMode.CALIBRATION, durationMillis = 0, settings = Random.nextLong().toString()),
            )
            isLoading = false
        }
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

    private fun start(recording: GameStore.Recording) {
        open(recording, startsPaused = false)
        tickWhilePlaying()
    }

    private fun open(recording: GameStore.Recording, startsPaused: Boolean) {
        val isCalibration = recording.mode == GameMode.CALIBRATION
        this.recording = recording
        results = null
        game = Game(
            clock = SystemClock::elapsedRealtime,
            durationMillis = recording.durationMillis.takeIf { it > 0 },
            length = Calibration.LENGTH.takeIf { isCalibration },
            earlierAttempts = recording.earlierAttempts,
            earlierPlayedMillis = recording.earlierPlayedMillis,
            startsPaused = startsPaused,
            // A calibration asks the same question again. Other games ask a new one.
            firstWasSeen = isCalibration && recording.earlierAttempts.isNotEmpty(),
            onProgress = recording::save,
            nextQuestion = questions(recording),
        )
    }

    private fun questions(recording: GameStore.Recording): (List<Attempt>) -> Question? {
        val patterns = recording.patterns
        val custom = recording.custom
        return when {
            recording.mode == GameMode.CALIBRATION -> Calibration(recording.settings?.toLongOrNull() ?: 0)::question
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
        )
    }

    private companion object {
        const val TICK_MILLIS = 50L
        const val TIMES_UP_MILLIS = 1_200L

        // One question in ten, so the score still compares with other Quick play games.
        const val CHECKING_SHARE = 0.1
    }
}
