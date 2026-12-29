package dev.tranethan.carry.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.tranethan.carry.engine.Attempt
import dev.tranethan.carry.engine.Problem
import dev.tranethan.carry.engine.Question

/**
 * Times are measured in played time, which stands still while the game is paused.
 *
 * @param durationMillis null for no time limit.
 * @param onProgress called after everything that should survive the app closing.
 * @param nextQuestion is given the attempts so far.
 */
class Game(
    private val clock: () -> Long,
    val durationMillis: Long? = QUICK_PLAY_MILLIS,
    earlierAttempts: List<Attempt> = emptyList(),
    earlierPlayedMillis: Long = 0,
    startsPaused: Boolean = earlierPlayedMillis > 0,
    private val onProgress: (Game) -> Unit = {},
    private val nextQuestion: (List<Attempt>) -> Question,
) {
    enum class Phase { PLAYING, PAUSED, FINISHED }

    private val answered = earlierAttempts.toMutableList()

    /** Ends with an unsolved one if time ran out. */
    val attempts: List<Attempt> get() = answered

    var phase by mutableStateOf(if (startsPaused) Phase.PAUSED else Phase.PLAYING)
        private set
    private var question by mutableStateOf(nextQuestion(answered))
    val problem: Problem get() = question.problem
    var typed by mutableStateOf("")
        private set
    var score by mutableStateOf(earlierAttempts.size)
        private set
    var playedMillis by mutableLongStateOf(earlierPlayedMillis)
        private set

    /** The player decides when it is over. */
    val isEndless get() = durationMillis == null

    val remainingMillis get() = if (durationMillis == null) 0 else durationMillis - playedMillis

    /** How much of the time is left. */
    val fraction get() = if (durationMillis == null) 0f else remainingMillis.toFloat() / durationMillis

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

        record(firstDigit, now, solved = true)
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

    fun finish() {
        if (phase == Phase.FINISHED) return
        tick()
        phase = Phase.FINISHED
        onProgress(this)
    }

    private fun record(firstDigit: Long, now: Long, solved: Boolean) {
        answered += Attempt(
            problem = problem,
            firstDigitMillis = firstDigit - askedAt,
            totalMillis = now - askedAt,
            corrections = corrections,
            excluded = excluded,
            representative = question.representative,
            solved = solved,
        )
    }

    private fun ask(now: Long) {
        typed = ""
        askedAt = now
        firstDigitAt = null
        corrections = 0
        correcting = false
        excluded = false
        question = nextQuestion(answered)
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
        playedMillis = played().coerceAtMost(durationMillis ?: Long.MAX_VALUE)
        if (playedMillis == durationMillis) {
            phase = Phase.FINISHED
            if (!excluded) record(firstDigitAt ?: playedMillis, playedMillis, solved = false)
            onProgress(this)
        }
        return phase == Phase.PLAYING
    }

    companion object {
        const val QUICK_PLAY_MILLIS = 120_000L
        
        // 13 × 9999 has six.
        private const val MAX_DIGITS = 6
    }
}
