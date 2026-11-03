package io.github.isakpedersen.overtimetracker

import android.app.Application
import androidx.room.Room
import io.github.isakpedersen.overtimetracker.data.OvertidDatabase

class OvertidApplication : Application() {
    val database: OvertidDatabase by lazy {
        Room.databaseBuilder(this, OvertidDatabase::class.java, "overtid.db").build()
    }
}
