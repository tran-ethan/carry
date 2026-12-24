package dev.tranethan.carry.game

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.tranethan.carry.engine.QuestionGenerator
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class GameViewModel : ViewModel() {
    var game by mutableStateOf<Game?>(null)
        private set

    private var ticker: Job? = null

    fun startQuickPlay() {
        val generator = QuestionGenerator()
        game = Game(clock = SystemClock::elapsedRealtime) { generator.next() }.also(::tickWhilePlaying)
    }

    fun pause() {
        game?.pause()
    }

    fun resume() {
        game?.let {
            it.resume()
            tickWhilePlaying(it)
        }
    }

    fun leave() {
        ticker?.cancel()
        game = null
    }

    private fun tickWhilePlaying(game: Game) {
        ticker?.cancel()
        ticker = viewModelScope.launch {
            while (game.phase == Game.Phase.PLAYING) {
                game.tick()
                delay(TICK_MILLIS)
            }
        }
    }

    private companion object {
        const val TICK_MILLIS = 50L
    }
}
