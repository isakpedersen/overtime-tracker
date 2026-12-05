package io.github.isakpedersen.overtimetracker.data

import java.time.DateTimeException
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private const val HEADER = "Dato;Start;Slutt;Minutter;Type"

/** Written before hours could be taken out, when every row was a session. */
private const val SESSIONS_ONLY_HEADER = "Dato;Start;Slutt;Minutter"
private const val SESSION_TYPE = "Overtid"
private val TimeFormat = DateTimeFormatter.ofPattern("HH:mm")

/** Everything a CSV file holds. */
data class CsvEntries(
    val sessions: List<Session> = emptyList(),
    val withdrawals: List<Withdrawal> = emptyList(),
) {
    val size: Int get() = sessions.size + withdrawals.size
}

private val WithdrawalType.csvName: String
    get() = when (this) {
        WithdrawalType.TimeOff -> "Avspasering"
        WithdrawalType.Payout -> "Utbetaling"
    }

/**
 * One row per session, then one per withdrawal, using the same whole-minute lengths as the rest of
 * the app. Semicolons are what Excel expects with Norwegian settings. A session that runs past
 * midnight stays on the date it started, so its end time is earlier than its start time.
 *
 * Withdrawals have no times and negative minutes, so the minutes column adds up to the balance.
 */
fun entriesToCsv(entries: CsvEntries, zone: ZoneId): String = buildString {
    append(HEADER).append("\r\n")
    entries.sessions.forEach { session ->
        val start = session.start.atZone(zone)
        val end = session.end.atZone(zone)
        append(start.toLocalDate()).append(';')
        append(TimeFormat.format(start)).append(';')
        append(TimeFormat.format(end)).append(';')
        append(session.minutes).append(';')
        append(SESSION_TYPE).append("\r\n")
    }
    entries.withdrawals.forEach { withdrawal ->
        append(withdrawal.date).append(";;;")
        append(-withdrawal.minutes).append(';')
        append(withdrawal.type.csvName).append("\r\n")
    }
}

/**
 * Reads a file written by [entriesToCsv], or returns null if any of it is invalid, so a damaged
 * file is never partly imported. Files from before withdrawals existed are read too.
 */
fun parseCsv(csv: String, zone: ZoneId): CsvEntries? {
    val lines = csv.removePrefix("﻿").lines().filter { it.isNotBlank() }
    val hasType = when (lines.firstOrNull()?.trim()) {
        HEADER -> true
        SESSIONS_ONLY_HEADER -> false
        else -> return null
    }
    val sessions = mutableListOf<Session>()
    val withdrawals = mutableListOf<Withdrawal>()
    lines.drop(1).forEach { line ->
        val columns = line.trim().split(';')
        if (columns.size != if (hasType) 5 else 4) return null
        val type = if (hasType) columns[4] else SESSION_TYPE
        if (type == SESSION_TYPE) {
            sessions += parseSession(columns, zone) ?: return null
        } else {
            withdrawals += parseWithdrawal(columns, type) ?: return null
        }
    }
    return CsvEntries(sessions, withdrawals)
}

/**
 * The length comes from the minutes column, as the times alone can't tell how many days a session
 * ran, and it has to agree with the end time.
 */
private fun parseSession(columns: List<String>, zone: ZoneId): Session? = try {
    val start = LocalDate.parse(columns[0]).atTime(LocalTime.parse(columns[1], TimeFormat)).atZone(zone)
    val endTime = LocalTime.parse(columns[2], TimeFormat)
    columns[3].toLongOrNull()?.takeIf { it >= 0 }?.let { minutes ->
        val end = start.toInstant().plus(Duration.ofMinutes(minutes))
        val matchesEndTime = end.atZone(zone).toLocalTime().truncatedTo(ChronoUnit.MINUTES) == endTime
        if (matchesEndTime) Session(start = start.toInstant(), end = end) else null
    }
} catch (_: DateTimeException) {
    null
} catch (_: ArithmeticException) {
    null
}

private fun parseWithdrawal(columns: List<String>, typeName: String): Withdrawal? {
    val type = WithdrawalType.entries.find { it.csvName == typeName } ?: return null
    if (columns[1].isNotEmpty() || columns[2].isNotEmpty()) return null
    val minutes = columns[3].toIntOrNull()?.takeIf { it < 0 } ?: return null
    return try {
        Withdrawal(date = LocalDate.parse(columns[0]), minutes = -minutes.toLong(), type = type)
    } catch (_: DateTimeException) {
        null
    }
}

/**
 * The sessions in [incoming] that aren't already in [existing] or earlier in [incoming]. They are
 * compared in whole minutes, as the file has no seconds, so importing the same file twice adds nothing.
 */
fun newSessions(incoming: List<Session>, existing: List<Session>): List<Session> {
    val seen = existing.mapTo(HashSet()) { it.wholeMinutes() }
    return incoming.filter { seen.add(it.wholeMinutes()) }
}

private fun Session.wholeMinutes(): Pair<Instant, Instant> =
    start.truncatedTo(ChronoUnit.MINUTES) to end.truncatedTo(ChronoUnit.MINUTES)

/**
 * The withdrawals in [incoming] that aren't already in [existing]. Two on the same day can be
 * identical, so each saved one only accounts for one in the file.
 */
fun newWithdrawals(incoming: List<Withdrawal>, existing: List<Withdrawal>): List<Withdrawal> {
    val unmatched = existing.mapTo(mutableListOf()) { it.copy(id = 0) }
    return incoming.filterNot { unmatched.remove(it.copy(id = 0)) }
}
