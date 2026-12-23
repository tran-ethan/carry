package dev.tranethan.carry.engine

class Pattern private constructor(
    val id: String,
    val name: String,
    val operation: Operation,
    private val rule: (Problem) -> Boolean,
) {
    fun matches(problem: Problem) = problem.operation == operation && rule(problem)

    override fun toString() = name

    companion object {
        private val factors = 2..12
        private val twoDigits = 10..99

        val addingWithCarry = Pattern("add_carry", "Adding with a carry", Operation.ADDITION) {
            it.left % 10 + it.right % 10 >= 10
        }

        val addingAcross100 = Pattern("add_across_100", "Adding across 100", Operation.ADDITION) {
            it.left < 100 && it.right < 100 && it.answer >= 100
        }

        private val addingEndings = (7..9).associateWith { digit ->
            Pattern("add_ending_$digit", "Adding a number ending in $digit", Operation.ADDITION) {
                it.left % 10 == digit || it.right % 10 == digit
            }
        }

        val subtractingWithBorrow =
            Pattern("subtract_borrow", "Subtracting with a borrow", Operation.SUBTRACTION) {
                it.left % 10 < it.right % 10
            }

        val subtractingAcross100 =
            Pattern("subtract_across_100", "Subtracting across 100", Operation.SUBTRACTION) {
                it.left >= 100 && it.right < 100 && it.answer < 100
            }

        private val timesTwoDigits = factors.associateWith { factor ->
            Pattern("times_$factor", "$factor times two digits", Operation.MULTIPLICATION) {
                it.left == factor && it.right in twoDigits
            }
        }

        val multiplyingWithCarry =
            Pattern("multiply_carry", "Multiplying with a carry", Operation.MULTIPLICATION) {
                hasCarry(it.left, it.right)
            }

        private val dividingBy = factors.associateWith { divisor ->
            Pattern("divide_by_$divisor", "Dividing by $divisor", Operation.DIVISION) {
                it.right == divisor
            }
        }

        val dividingToLargeAnswer =
            Pattern("divide_large_answer", "Dividing with an answer over 50", Operation.DIVISION) {
                it.answer in 51..99
            }

        fun addingEndingIn(digit: Int) = addingEndings.getValue(digit)
        fun timesTwoDigits(factor: Int) = timesTwoDigits.getValue(factor)
        fun dividingBy(divisor: Int) = dividingBy.getValue(divisor)

        val all: List<Pattern> = buildList {
            add(addingWithCarry)
            add(addingAcross100)
            addAll(addingEndings.values)
            add(subtractingWithBorrow)
            add(subtractingAcross100)
            addAll(timesTwoDigits.values)
            add(multiplyingWithCarry)
            addAll(dividingBy.values)
            add(dividingToLargeAnswer)
        }

        private val byId = all.associateBy { it.id }

        fun byId(id: String): Pattern? = byId[id]

        fun matching(problem: Problem): List<Pattern> = all.filter { it.matches(problem) }

        // The top column is written out in full, so 7 × 51 = 357 has no carry.
        private fun hasCarry(first: Int, second: Int): Boolean {
            val a = first.toString().reversed().map { it.digitToInt() }
            val b = second.toString().reversed().map { it.digitToInt() }
            val columns = IntArray(a.size + b.size - 1)
            for (i in a.indices) for (j in b.indices) columns[i + j] += a[i] * b[j]
            return columns.dropLast(1).any { it >= 10 }
        }
    }
}
