package io.github.isakpedersen.overtimetracker.data

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [Session::class, ActiveTimer::class, Withdrawal::class],
    version = 2,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
@TypeConverters(TimeConverters::class)
abstract class OvertidDatabase : RoomDatabase() {
    abstract fun dao(): OvertidDao
}
