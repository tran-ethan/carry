package dev.tranethan.carry.engine

enum class Operation(val symbol: String) {
    ADDITION("+"),
    SUBTRACTION("−"),
    MULTIPLICATION("×"),
    DIVISION("÷"),
}

data class Problem(val left: Int, val operation: Operation, val right: Int) {
    val answer: Int
        get() = when (operation) {
            Operation.ADDITION -> left + right
            Operation.SUBTRACTION -> left - right
            Operation.MULTIPLICATION -> left * right
            Operation.DIVISION -> left / right
        }

    override fun toString() = "$left ${operation.symbol} $right"
}

/** @property representative see [Attempt.representative]. */
data class Question(
    val problem: Problem,
    val target: Pattern? = null,
    val representative: Boolean = target == null,
)
