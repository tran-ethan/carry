package dev.tranethan.carry.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.tranethan.carry.engine.Attempt
import dev.tranethan.carry.engine.Problem

/**
 * Times are measured in played time, which stands still while the game is paused.
 *
 * @param earlierPlayedMillis more than zero for a game the app closed in the middle of. It opens paused.
 * @param onProgress called after everything that should survive the app closing.
 */
class Game(
    private val clock: () -> Long,
    private val durationMillis: Long = QUICK_PLAY_MILLIS,
    earlierAttempts: List<Attempt> = emptyList(),
    earlierPlayedMillis: Long = 0,
    private val onProgress: (Game) -> Unit = {},
    private val nextProblem: () -> Problem,
) {
    enum class Phase { PLAYING, PAUSED, FINISHED }

    var phase by mutableStateOf(if (earlierPlayedMillis > 0) Phase.PAUSED else Phase.PLAYING)
        private set
    var problem by mutableStateOf(nextProblem())
        private set
    var typed by mutableStateOf("")
        private set
    var score by mutableStateOf(earlierAttempts.size)
        private set
    var remainingMillis by mutableLongStateOf(durationMillis - earlierPlayedMillis)
        private set

    val fractionLeft get() = remainingMillis.toFloat() / durationMillis
    val playedMillis get() = durationMillis - remainingMillis

    private val answered = earlierAttempts.toMutableList()
    val attempts: List<Attempt> get() = answered

    private var playedBeforeResume = earlierPlayedMillis
    private var resumedAt: Long? = null

    private var askedAt = earlierPlayedMillis
    private var firstDigitAt: Long? = null
    private var corrections = 0
    private var correcting = false
    private var excluded = false

    // Called once the first question is on screen, so opening the game is not timed as thinking.
    fun start() {
        if (resumedAt == null) resumedAt = clock()
    }

    fun digit(digit: Int) {
        if (!isRunning() || typed.length == MAX_DIGITS) return
        val now = played()
        val firstDigit = firstDigitAt ?: now.also { firstDigitAt = it }
        correcting = false
        typed += digit
        if (typed != problem.answer.toString()) return

        answered += Attempt(
            problem = problem,
            firstDigitMillis = firstDigit - askedAt,
            totalMillis = now - askedAt,
            corrections = corrections,
            excluded = excluded,
        )
        score++
        ask(now)
        onProgress(this)
    }

    fun delete() = correct { it.dropLast(1) }

    fun clear() = correct { "" }

    fun tick() {
        isRunning()
    }

    fun pause() {
        if (!isRunning()) return
        playedBeforeResume = played()
        phase = Phase.PAUSED
        excluded = true
        onProgress(this)
    }

    fun resume() {
        if (phase != Phase.PAUSED) return
        resumedAt = clock()
        phase = Phase.PLAYING
    }

    private fun ask(now: Long) {
        problem = nextProblem()
        typed = ""
        askedAt = now
        firstDigitAt = null
        corrections = 0
        correcting = false
        excluded = false
    }

    // Deleting three digits in a row to fix one mistake counts as one correction.
    private fun correct(edit: (String) -> String) {
        if (!isRunning() || typed.isEmpty()) return
        typed = edit(typed)
        if (!correcting) corrections++
        correcting = true
    }

    private fun played() = playedBeforeResume + (resumedAt?.let { clock() - it } ?: 0)

    // Checked on every key press too, so an answer typed between ticks cannot score after time is up.
    private fun isRunning(): Boolean {
        if (phase != Phase.PLAYING) return false
        remainingMillis = (durationMillis - played()).coerceAtLeast(0)
        if (remainingMillis == 0L) {
            phase = Phase.FINISHED
            onProgress(this)
        }
        return phase == Phase.PLAYING
    }

    companion object {
        const val QUICK_PLAY_MILLIS = 120_000L
        private const val MAX_DIGITS = 5
    }
}
