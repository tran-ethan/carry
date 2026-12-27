package dev.tranethan.carry

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.AndroidJUnitRunner
import dev.tranethan.carry.data.CarryDatabase
import dev.tranethan.carry.data.GameStore
import dev.tranethan.carry.data.SettingsStore
import org.junit.rules.ExternalResource
import java.io.File
import java.util.UUID

class CarryTestRunner : AndroidJUnitRunner() {
    override fun newApplication(loader: ClassLoader, className: String, context: Context): Application =
        super.newApplication(loader, TestApplication::class.java.name, context)
}

// Keeps the tests away from the games saved on the phone they run on.
class TestApplication : CarryApplication() {
    lateinit var database: CarryDatabase
    override lateinit var games: GameStore
    override lateinit var settings: SettingsStore
}

class EmptyDatabase : ExternalResource() {
    private val app get() = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as TestApplication

    val dao get() = app.database.games()
    var store
        get() = app.games
        set(value) { app.games = value }

    val settings get() = app.settings

    override fun before() {
        app.database = Room.inMemoryDatabaseBuilder(app, CarryDatabase::class.java).build()
        app.games = GameStore(app.database.games())
        val file = File(app.cacheDir, "settings-${UUID.randomUUID()}.preferences_pb").apply { deleteOnExit() }
        app.settings = SettingsStore(PreferenceDataStoreFactory.create { file })
    }
}
