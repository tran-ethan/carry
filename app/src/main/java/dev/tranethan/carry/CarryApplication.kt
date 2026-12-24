package dev.tranethan.carry

import android.app.Application
import androidx.room.Room
import dev.tranethan.carry.data.CarryDatabase
import dev.tranethan.carry.data.GameStore

open class CarryApplication : Application() {
    open val games by lazy {
        GameStore(Room.databaseBuilder(this, CarryDatabase::class.java, "carry.db").build().games())
    }
}
