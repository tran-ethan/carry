package dev.tranethan.carry.custom

import dev.tranethan.carry.data.GameMode
import dev.tranethan.carry.data.GameRecord
import dev.tranethan.carry.data.toSettings
import dev.tranethan.carry.engine.Operation
import dev.tranethan.carry.engine.Pattern
import dev.tranethan.carry.engine.QuestionGenerator
import dev.tranethan.carry.engine.QuestionRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CustomGameTest {
    private val custom = CustomGame(
        operations = setOf(Operation.DIVISION, Operation.MULTIPLICATION),
        firstFactors = setOf(12, 7, 8),
        secondFactors = NumberRange(99, 12),
        minutes = 0,
        slowShare = 30,
    )

    @Test
    fun `a new custom game starts as Quick play`() {
        assertEquals(QuestionRules.QuickPlay, CustomGame().rules())
        assertEquals(120_000, CustomGame().durationMillis)
    }

    @Test
    fun `questions only use the picked operations and numbers`() {
        val generator = QuestionGenerator(Random(1), custom.rules())
        val problems = List(500) { generator.next() }
        assertEquals(custom.operations, problems.map { it.operation }.toSet())
        problems.forEach {
            val (factor, other) =
                if (it.operation == Operation.MULTIPLICATION) it.left to it.right else it.right to it.answer
            assertTrue("$it", factor in setOf(7, 8, 12) && other in 12..99)
        }
    }

    @Test
    fun `a custom game is the same after saving, even half typed`() {
        val halfTyped = custom.copy(firstAddends = NumberRange(null, 50), secondFactors = NumberRange(0, null))
        listOf(CustomGame(), custom, halfTyped).forEach { assertEquals(it, CustomGame.decode(it.encode())) }
    }

    @Test
    fun `damaged settings are ignored`() {
        val good = custom.encode()
        listOf("", "x", good.replace("DIVISION", "ROOTS"), good.replace("99-12", "12"), good.replace("7,", "0,"), "$good;1")
            .forEach { assertNull(it, CustomGame.decode(it)) }
    }

    @Test
    fun `only the numbers that will be used have to be filled in`() {
        val noAddends = CustomGame(firstAddends = NumberRange(null, 9))
        assertFalse(noAddends.isReady)
        assertTrue(noAddends.copy(operations = setOf(Operation.DIVISION)).isReady)
        noAddends.copy(operations = setOf(Operation.DIVISION)).rules()
        assertFalse(CustomGame(secondFactors = NumberRange(2, null)).isReady)
    }

    @Test
    fun `games that play the same are equal once simplified`() {
        val reordered = custom.copy(firstAddends = NumberRange(null, 9), secondFactors = NumberRange(12, 99))
        assertEquals(custom.simplified(), reordered.simplified())
        assertEquals(custom.rules().copy(firstAddends = (2..100).toList()), reordered.simplified().rules())
        assertNotEquals(custom.simplified(), custom.copy(secondFactors = NumberRange(12, 98)).simplified())

        val addition = CustomGame(operations = setOf(Operation.ADDITION))
        assertEquals(addition, addition.copy(firstFactors = setOf(7), secondFactors = NumberRange(1, null)).simplified())
        assertEquals(CustomGame(), CustomGame().simplified())
    }

    @Test
    fun `a saved game keeps its rules and its patterns`() {
        val patterns = listOf(Pattern.timesTwoDigits(7), Pattern.dividingBy(8))
        fun record(settings: String) =
            GameRecord(mode = GameMode.CUSTOM, settings = settings, startedAt = 0, durationMillis = 0)
        assertEquals(custom, record(custom.toSettings(patterns)).custom)
        assertEquals(patterns, record(custom.toSettings(patterns)).patterns)
        assertEquals(custom, record(custom.toSettings(emptyList())).custom)
        assertEquals(emptyList<Pattern>(), record(custom.toSettings(emptyList())).patterns)
    }

    @Test
    fun `numbers are grouped into runs`() {
        assertEquals(listOf(2..12), (2..12).toList().runs())
        assertEquals(listOf(7..7, 8..8, 12..12), setOf(12, 7, 8).runs())
        assertEquals(listOf(2..4, 8..8), listOf(2, 3, 4, 8).runs())
    }
}
