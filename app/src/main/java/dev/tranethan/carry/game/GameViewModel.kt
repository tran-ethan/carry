package dev.tranethan.carry.game

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.tranethan.carry.data.GameMode
import dev.tranethan.carry.data.GameRecord
import dev.tranethan.carry.data.GameStore
import dev.tranethan.carry.engine.QuestionGenerator
import dev.tranethan.carry.results.Results
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GameViewModel(private val store: GameStore) : ViewModel() {
    var isLoading by mutableStateOf(true)
        private set
    var game by mutableStateOf<Game?>(null)
        private set
    var results by mutableStateOf<Results?>(null)
        private set

    /** Null until loaded. */
    val endedGames: StateFlow<List<GameRecord>?> =
        store.endedGames.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private var recording: GameStore.Recording? = null
    private var ticker: Job? = null

    init {
        viewModelScope.launch {
            store.unfinishedGame()?.let(::open)
            isLoading = false
        }
    }

    fun startQuickPlay() {
        open(store.begin(GameMode.QUICK_PLAY, Game.QUICK_PLAY_MILLIS))
        tickWhilePlaying()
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
        game?.let { recording?.save(it, leaving = true) }
        game = null
        results = null
    }

    private fun open(recording: GameStore.Recording) {
        val generator = QuestionGenerator()
        this.recording = recording
        results = null
        game = Game(
            clock = SystemClock::elapsedRealtime,
            durationMillis = recording.durationMillis,
            earlierAttempts = recording.earlierAttempts,
            earlierPlayedMillis = recording.earlierPlayedMillis,
            onProgress = recording::save,
        ) { generator.next() }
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
                results = Results(game.attempts, recording.previousBest(), recording.isSaved())
                this@GameViewModel.game = null
            }
        }
    }

    private companion object {
        const val TICK_MILLIS = 50L
        const val TIMES_UP_MILLIS = 1_200L
    }
}
