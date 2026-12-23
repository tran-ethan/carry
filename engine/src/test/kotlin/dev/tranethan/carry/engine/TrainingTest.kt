package dev.tranethan.carry.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class TrainingTest {
    private val picked = listOf(
        Pattern.timesTwoDigits(7),
        Pattern.subtractingWithBorrow,
        Pattern.dividingBy(8),
    )

    private fun play(share: Double = Training.DEFAULT_SHARE, questions: Int = 60) =
        Training(picked, share, Random(1)).let { training -> List(questions) { training.next() } }

    @Test
    fun `40 percent of questions are targeted`() {
        assertEquals(24, play().count { it.target != null })
    }

    @Test
    fun `the share can be changed`() {
        assertEquals(0, play(share = 0.0).count { it.target != null })
        assertEquals(42, play(share = 0.7).count { it.target != null })
        assertEquals(60, play(share = 1.0).count { it.target != null })
    }

    @Test
    fun `targeted questions match and are shared evenly`() {
        val targeted = play().filter { it.target != null }
        assertTrue(targeted.all { it.target!!.matches(it.problem) })
        assertEquals(picked.associateWith { 8 }, targeted.groupingBy { it.target!! }.eachCount())
    }

    @Test
    fun `targeted questions do not repeat within a game`() {
        val problems = play(share = 1.0, questions = 20).map { it.problem }
        assertEquals(problems.size, problems.toSet().size)
    }
}
