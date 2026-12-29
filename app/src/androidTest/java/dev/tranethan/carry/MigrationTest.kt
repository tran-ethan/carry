package dev.tranethan.carry

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.tranethan.carry.data.CarryDatabase
import dev.tranethan.carry.engine.Attempt
import dev.tranethan.carry.engine.Operation
import dev.tranethan.carry.engine.Problem
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MigrationTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val name = "migration-test.db"

    @After
    fun deleteDatabase() {
        context.deleteDatabase(name)
    }

    @Test
    fun answersSavedByTheFirstVersionAreKeptAsSolved() {
        context.deleteDatabase(name)
        context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { it.createFirstVersion() }

        val database = Room.databaseBuilder(context, CarryDatabase::class.java, name).build()
        try {
            val attempt = database.games().allAttempts().single()
            assertEquals(Attempt(Problem(7, Operation.MULTIPLICATION, 68), 3_000, 7_400, corrections = 2), attempt.toAttempt())
            assertEquals(12, database.games().bestQuickPlayScore(exceptId = 0))
        } finally {
            database.close()
        }
    }

    // Copied from schemas/1.json.
    private fun SQLiteDatabase.createFirstVersion() {
        execSQL(
            "CREATE TABLE `game` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `mode` TEXT NOT NULL, " +
                "`settings` TEXT, `startedAt` INTEGER NOT NULL, `durationMillis` INTEGER NOT NULL, " +
                "`playedMillis` INTEGER NOT NULL, `score` INTEGER NOT NULL, `state` TEXT NOT NULL)",
        )
        execSQL(
            "CREATE TABLE `attempt` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `gameId` INTEGER NOT NULL, " +
                "`leftOperand` INTEGER NOT NULL, `operation` TEXT NOT NULL, `rightOperand` INTEGER NOT NULL, " +
                "`firstDigitMillis` INTEGER NOT NULL, `totalMillis` INTEGER NOT NULL, `corrections` INTEGER NOT NULL, " +
                "`excluded` INTEGER NOT NULL, `representative` INTEGER NOT NULL, " +
                "FOREIGN KEY(`gameId`) REFERENCES `game`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        )
        execSQL("CREATE INDEX `index_attempt_gameId` ON `attempt` (`gameId`)")
        execSQL("CREATE TABLE room_master_table (id INTEGER PRIMARY KEY, identity_hash TEXT)")
        execSQL("INSERT INTO room_master_table VALUES (42, 'da2bb68ccb9365a9ef3a2611408a7c78')")
        execSQL("INSERT INTO game VALUES (1, 'QUICK_PLAY', NULL, 1000, 120000, 120000, 12, 'COMPLETE')")
        execSQL("INSERT INTO attempt VALUES (1, 1, 7, 'MULTIPLICATION', 68, 3000, 7400, 2, 0, 1)")
        version = 1
    }
}
