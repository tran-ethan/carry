package dev.tranethan.carry

import android.app.Application
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import androidx.room.RoomDatabase
import dev.tranethan.carry.data.CarryDatabase
import dev.tranethan.carry.data.GameStore
import dev.tranethan.carry.data.SettingsStore

open class CarryApplication : Application() {
    open val games by lazy {
        val database = Room.databaseBuilder(this, CarryDatabase::class.java, "carry.db")
            // The default mode does not wait for the disk, so a dying battery could undo the last games.
            .setJournalMode(RoomDatabase.JournalMode.TRUNCATE)
            .build()
        GameStore(database.games())
    }

    open val settings by lazy {
        SettingsStore(
            PreferenceDataStoreFactory.create(ReplaceFileCorruptionHandler { emptyPreferences() }) {
                preferencesDataStoreFile("settings")
            },
        )
    }
}
