package dev.tranethan.carry.engine

/**
 * Subtraction and division are sized by the sum or product they reverse. Sizing 143 − 76 by its
 * visible digits would put every subtraction across 100 in a group of its own and hide the pattern.
 */
data class SizeGroup(val operation: Operation, val firstDigits: Int, val secondDigits: Int) {
    companion object {
        fun of(problem: Problem): SizeGroup = with(problem) {
            when (operation) {
                Operation.ADDITION -> unordered(operation, left, right)
                Operation.SUBTRACTION -> unordered(operation, right, answer)
                Operation.MULTIPLICATION -> SizeGroup(operation, sizeOf(left), sizeOf(right))
                Operation.DIVISION -> SizeGroup(operation, sizeOf(right), sizeOf(answer))
            }
        }

        private fun unordered(operation: Operation, a: Int, b: Int) =
            SizeGroup(operation, sizeOf(minOf(a, b)), sizeOf(maxOf(a, b)))

        // 100 is the top of the default range. On its own it would be a group that never fills.
        private fun sizeOf(number: Int) = if (number == 100) 2 else number.toString().length
    }
}
