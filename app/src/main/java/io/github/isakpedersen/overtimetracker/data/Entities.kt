package io.github.isakpedersen.overtimetracker.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import java.time.Instant
import java.time.LocalDate

/** A finished overtime session. It belongs to the local day it started on. */
@Entity(tableName = "sessions", indices = [Index("start")])
data class Session(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val start: Instant,
    val end: Instant,
)

enum class WithdrawalType { TimeOff, Payout }

/** Hours taken out of the bank, either as time off or as pay. [minutes] is always positive. */
@Entity(tableName = "withdrawals")
data class Withdrawal(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: LocalDate,
    val minutes: Long,
    val type: WithdrawalType,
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

class TimeConverters {
    @TypeConverter
    fun toEpochMillis(instant: Instant): Long = instant.toEpochMilli()

    @TypeConverter
    fun fromEpochMillis(millis: Long): Instant = Instant.ofEpochMilli(millis)

    @TypeConverter
    fun toEpochDay(date: LocalDate): Long = date.toEpochDay()

    @TypeConverter
    fun fromEpochDay(day: Long): LocalDate = LocalDate.ofEpochDay(day)
}
