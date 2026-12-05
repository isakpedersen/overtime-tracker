package io.github.isakpedersen.overtimetracker.data

import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit

data class LogDay(
    val date: LocalDate,
    val sessions: List<Session>,
) {
    /** Null when nothing is registered on this day, which is shown as an empty cell. */
    val minutes: Long?
        get() = if (sessions.isEmpty()) null else sessions.sumOf { it.minutes }
}

data class MonthLog(
    val month: YearMonth,
    val days: List<LogDay>,
    val totalMinutes: Long,
    val registeredDays: Int,
)

/**
 * The session's length as worked out from the times shown on screen, ignoring seconds, so that
 * 22:06 – 23:06 is always exactly one hour. Every total in the app is built from this.
 */
val Session.minutes: Long
    get() = Duration.between(
        start.truncatedTo(ChronoUnit.MINUTES),
        end.truncatedTo(ChronoUnit.MINUTES),
    ).toMinutes()

/** Every hour ever logged, less what has been taken out. Negative if more was taken out than logged. */
data class Bank(
    val earnedMinutes: Long,
    val withdrawals: List<Withdrawal>,
) {
    val withdrawnMinutes: Long = withdrawals.sumOf { it.minutes }
    val balanceMinutes: Long = earnedMinutes - withdrawnMinutes

    /** What would be left if [withdrawal] were saved, replacing its old version if it has one. */
    fun balanceAfter(withdrawal: Withdrawal): Long {
        val replaced = withdrawals.find { it.id == withdrawal.id }?.minutes ?: 0L
        return balanceMinutes + replaced - withdrawal.minutes
    }
}

fun buildBank(sessions: List<Session>, withdrawals: List<Withdrawal>): Bank =
    Bank(earnedMinutes = sessions.sumOf { it.minutes }, withdrawals = withdrawals)

/**
 * The length typed as hours and minutes, or null if it isn't a valid length above zero. An empty
 * field counts as zero.
 */
fun parseLength(hours: String, minutes: String): Long? {
    val h = hours.ifEmpty { "0" }.toIntOrNull() ?: return null
    val m = minutes.ifEmpty { "0" }.toIntOrNull() ?: return null
    if (h < 0 || m !in 0..59) return null
    return (h * 60L + m).takeIf { it > 0 }
}

/**
 * The other sessions that share time with this one, compared in whole minutes like [minutes], so
 * one session ending at 17:00 and another starting at 17:00 don't overlap.
 */
fun Session.overlapping(others: List<Session>): List<Session> {
    val thisStart = start.truncatedTo(ChronoUnit.MINUTES)
    val thisEnd = end.truncatedTo(ChronoUnit.MINUTES)
    return others.filter { other ->
        other.id != id &&
            thisStart < other.end.truncatedTo(ChronoUnit.MINUTES) &&
            other.start.truncatedTo(ChronoUnit.MINUTES) < thisEnd
    }
}

/** Sessions count towards the local day they start on, even if they run past midnight. */
fun buildMonthLog(month: YearMonth, sessions: List<Session>, zone: ZoneId): MonthLog {
    val sessionsByDay = sessions.groupBy { it.start.atZone(zone).toLocalDate() }
    val days = (1..month.lengthOfMonth()).map { day ->
        val date = month.atDay(day)
        LogDay(date, sessionsByDay[date].orEmpty())
    }
    return MonthLog(
        month = month,
        days = days,
        totalMinutes = days.sumOf { it.minutes ?: 0L },
        registeredDays = days.count { it.sessions.isNotEmpty() },
    )
}

/** Sessions are added within the month being viewed, so they appear in the list on screen. */
fun canAddSessionOn(date: LocalDate, month: YearMonth, today: LocalDate): Boolean =
    YearMonth.from(date) == month && !date.isAfter(today)

/** Today when viewing the current month, otherwise the first day of the month being viewed. */
fun defaultAddDate(month: YearMonth, today: LocalDate): LocalDate =
    if (YearMonth.from(today) == month) today else month.atDay(1)

/**
 * Suggested times for a session added by hand: one hour from when the day's last session ended, or
 * from 16:00 if nothing ended that day. It stays within the day, so the suggestion never looks like
 * a mistyped end time.
 */
fun newSessionDraft(date: LocalDate, existing: List<Session>, zone: ZoneId): Session {
    val startTime = existing.maxOfOrNull { it.end }
        ?.atZone(zone)
        ?.takeIf { it.toLocalDate() == date }
        ?.toLocalTime()
        ?.truncatedTo(ChronoUnit.MINUTES)
        ?: LocalTime.of(16, 0)
    val endTime = if (startTime.hour == 23) LocalTime.of(23, 59) else startTime.plusHours(1)
    return Session(
        start = date.atTime(startTime).atZone(zone).toInstant(),
        end = date.atTime(endTime).atZone(zone).toInstant(),
    )
}

/**
 * Returns this session with new start and end times, picked in whole minutes.
 *
 * It stays on the day it started on. An end time before the start time means the next day. Saving
 * without changing either time returns the session as it was.
 */
fun Session.edited(startTime: LocalTime, endTime: LocalTime, zone: ZoneId): Session {
    val oldStart = start.atZone(zone)
    val oldEnd = end.atZone(zone)
    val unchanged = oldStart.toLocalTime().truncatedTo(ChronoUnit.MINUTES) == startTime &&
        oldEnd.toLocalTime().truncatedTo(ChronoUnit.MINUTES) == endTime
    if (unchanged) return this

    val day = oldStart.toLocalDate()
    val endDay = if (endTime < startTime) day.plusDays(1) else day
    return copy(
        start = day.atTime(startTime).atZone(zone).toInstant(),
        end = endDay.atTime(endTime).atZone(zone).toInstant(),
    )
}
