package io.github.isakpedersen.overtimetracker.data

import java.time.DateTimeException
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private const val HEADER = "Dato;Start;Slutt;Minutter"
private val TimeFormat = DateTimeFormatter.ofPattern("HH:mm")

/**
 * One row per session, using the same whole-minute lengths as the rest of the app. Semicolons are
 * what Excel expects with Norwegian settings. A session that runs past midnight stays on the date
 * it started, so its end time is earlier than its start time.
 */
fun sessionsToCsv(sessions: List<Session>, zone: ZoneId): String = buildString {
    append(HEADER).append("\r\n")
    sessions.forEach { session ->
        val start = session.start.atZone(zone)
        val end = session.end.atZone(zone)
        append(start.toLocalDate()).append(';')
        append(TimeFormat.format(start)).append(';')
        append(TimeFormat.format(end)).append(';')
        append(session.minutes).append("\r\n")
    }
}

/**
 * Reads a file written by [sessionsToCsv], or returns null if any of it is invalid, so a damaged
 * file is never partly imported. The length comes from the minutes column, as the times alone can't
 * tell how many days a session ran, and it has to agree with the end time.
 */
fun parseSessionsCsv(csv: String, zone: ZoneId): List<Session>? {
    val lines = csv.removePrefix("﻿").lines().filter { it.isNotBlank() }
    if (lines.firstOrNull()?.trim() != HEADER) return null
    return lines.drop(1).map { parseRow(it.trim(), zone) ?: return null }
}

private fun parseRow(row: String, zone: ZoneId): Session? {
    val columns = row.split(';')
    if (columns.size != 4) return null
    return try {
        val start = LocalDate.parse(columns[0]).atTime(LocalTime.parse(columns[1], TimeFormat)).atZone(zone)
        val endTime = LocalTime.parse(columns[2], TimeFormat)
        val minutes = columns[3].toLongOrNull()?.takeIf { it >= 0 } ?: return null
        val end = start.toInstant().plus(Duration.ofMinutes(minutes))
        val matchesEndTime = end.atZone(zone).toLocalTime().truncatedTo(ChronoUnit.MINUTES) == endTime
        if (matchesEndTime) Session(start = start.toInstant(), end = end) else null
    } catch (_: DateTimeException) {
        null
    } catch (_: ArithmeticException) {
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
