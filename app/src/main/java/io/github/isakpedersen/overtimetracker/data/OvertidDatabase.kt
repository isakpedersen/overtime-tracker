package io.github.isakpedersen.overtimetracker.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(entities = [Session::class, ActiveTimer::class], version = 1)
@TypeConverters(InstantConverters::class)
abstract class OvertidDatabase : RoomDatabase() {
    abstract fun dao(): OvertidDao
}
