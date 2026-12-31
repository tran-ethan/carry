package dev.tranethan.carry.data

import dev.tranethan.carry.custom.CustomGame
import dev.tranethan.carry.custom.NumberRange
import dev.tranethan.carry.engine.Operation
import dev.tranethan.carry.engine.Pattern
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.IOException

class HistoryFileTest {
    private val sample = sample(2)

    private fun sample(format: Int) = javaClass.getResource("/history-format-$format.json")!!.readText().trim()

    private fun read(text: String) = HistoryFile.read { text.byteInputStream() }

    private fun HistoryFile.text() = ByteArrayOutputStream().also(::write).toString("UTF-8")

    private val sevens = CustomGame(operations = setOf(Operation.DIVISION), firstFactors = setOf(7), minutes = 5)

    private val expected = HistoryFile(
        games = listOf(
            SavedGame(
                GameRecord(
                    mode = GameMode.CALIBRATION,
                    startedAt = 1_767_000_000_000,
                    durationMillis = 0,
                    playedMillis = 9_000,
                    score = 1,
                    state = GameState.ENDED_EARLY,
                ),
                listOf(AttemptRecord(0, 0, 7, Operation.MULTIPLICATION, 68, 3_000, 7_400, 2, false, true, true)),
            ),
            SavedGame(
                GameRecord(
                    mode = GameMode.CUSTOM,
                    settings = sevens.toSettings(listOf(Pattern.dividingBy(7))),
                    startedAt = 1_767_100_000_000,
                    durationMillis = 300_000,
                    playedMillis = 300_000,
                    score = 1,
                    state = GameState.COMPLETE,
                ),
                listOf(
                    AttemptRecord(0, 0, 84, Operation.DIVISION, 7, 1_500, 2_100, 0, true, false, true),
                    AttemptRecord(0, 0, 98, Operation.DIVISION, 7, 900, 900, 0, false, false, false),
                ),
            ),
        ),
        settings = Settings(
            keypadOrder = KeypadOrder.SEVEN_ON_TOP,
            vibrates = false,
            showsTimeLeft = false,
            custom = sevens,
            presets = listOf(
                CustomGame(
                    operations = setOf(Operation.ADDITION),
                    firstAddends = NumberRange(2, 50),
                    secondAddends = NumberRange(2, 50),
                    minutes = 1,
                    slowShare = 0,
                ),
            ),
        ),
    )

    /** Players keep their files, so these have to open in every later version. */
    @Test
    fun `a file in the first format opens`() =
        assertEquals(expected.copy(settings = expected.settings.copy(showsTimeLeft = true)), read(sample(1)))

    @Test
    fun `a file in the second format opens`() = assertEquals(expected, read(sample))

    @Test
    fun `everything written can be read back`() {
        assertEquals(expected, read(expected.text()))
        assertEquals(sample.replace("UNFINISHED", "ENDED_EARLY"), expected.text())
    }

    @Test
    fun `a file that is cut short is refused`() {
        for (length in sample.indices) assertThrows(IOException::class.java) { read(sample.take(length)) }
    }

    @Test
    fun `a file with something wrong or missing is refused`() {
        listOf(
            "dev.tranethan.carry" to "another.app",
            "\"score\":1," to "",
            "\"showsTimeLeft\":false," to "",
            "\"presets\"" to "\"other\"",
            "\"operation\":\"DIVISION\",\"right\":7" to "\"operation\":\"DIVISION\",\"right\":0",
            "\"left\":84" to "\"left\":-84",
            "\"totalMillis\":2100" to "\"totalMillis\":-1",
            "\"mode\":\"CUSTOM\"" to "\"mode\":\"OTHER\"",
            "7;2-100;5;40\",\"presets" to "7;2-100;3;40\",\"presets",
        ).forEach { (from, to) ->
            assertEquals(from, true, from in sample)
            assertThrows(from, IOException::class.java) { read(sample.replace(from, to)) }
        }
        listOf("", "{}", "[]", "\u0000\u0001", "carry").forEach { text ->
            assertThrows(text, IOException::class.java) { read(text) }
        }
    }

    @Test
    fun `a file from a newer version says so, whatever else is in it`() {
        val newer = sample.replace("\"format\":2", "\"format\":3").replace("\"vibrates\"", "\"sounds\"")
        assertThrows(HistoryFile.FromNewerVersion::class.java) { read(newer) }
    }
}
