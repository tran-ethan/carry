package dev.tranethan.carry

import android.app.Application
import androidx.room.Room
import androidx.room.RoomDatabase
import dev.tranethan.carry.data.CarryDatabase
import dev.tranethan.carry.data.GameStore

open class CarryApplication : Application() {
    open val games by lazy {
        val database = Room.databaseBuilder(this, CarryDatabase::class.java, "carry.db")
            // The default mode does not wait for the disk, so a dying battery could undo the last games.
            .setJournalMode(RoomDatabase.JournalMode.TRUNCATE)
            .build()
        GameStore(database.games())
    }
}
