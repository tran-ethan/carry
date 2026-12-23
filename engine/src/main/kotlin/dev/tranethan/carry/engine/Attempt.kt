package dev.tranethan.carry.engine

/**
 * @property representative false when the question was picked to match a pattern, or came from
 * custom ranges. Training two slow patterns together would otherwise make each look usual to the other.
 */
data class Attempt(
    val problem: Problem,
    val firstDigitMillis: Long,
    val totalMillis: Long,
    val corrections: Int = 0,
    val excluded: Boolean = false,
    val representative: Boolean = true,
)
