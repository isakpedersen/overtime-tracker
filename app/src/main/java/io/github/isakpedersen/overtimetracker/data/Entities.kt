package io.github.isakpedersen.overtimetracker.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import java.time.Instant

/** A finished overtime session. It belongs to the local day it started on. */
@Entity(tableName = "sessions", indices = [Index("start")])
data class Session(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val start: Instant,
    val end: Instant,
)

/**
 * The running timer, if any. It holds at most one row. Only the start time is stored, and elapsed
 * time is worked out from the clock, so the timer survives the app being killed.
 */
@Entity(tableName = "active_timer")
data class ActiveTimer(
    @PrimaryKey val id: Int = SINGLE_ROW_ID,
    val start: Instant,
) {
    companion object {
        const val SINGLE_ROW_ID = 0
    }
}

class InstantConverters {
    @TypeConverter
    fun toEpochMillis(instant: Instant): Long = instant.toEpochMilli()

    @TypeConverter
    fun fromEpochMillis(millis: Long): Instant = Instant.ofEpochMilli(millis)
}
