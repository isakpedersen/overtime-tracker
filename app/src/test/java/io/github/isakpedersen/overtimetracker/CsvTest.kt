package io.github.isakpedersen.overtimetracker

import io.github.isakpedersen.overtimetracker.data.Session
import io.github.isakpedersen.overtimetracker.data.minutes
import io.github.isakpedersen.overtimetracker.data.newSessions
import io.github.isakpedersen.overtimetracker.data.parseSessionsCsv
import io.github.isakpedersen.overtimetracker.data.sessionsToCsv
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class CsvTest {
    private val zone = ZoneId.of("Europe/Oslo")

    private fun session(start: String, end: String) = Session(
        start = LocalDateTime.parse(start).atZone(zone).toInstant(),
        end = LocalDateTime.parse(end).atZone(zone).toInstant(),
    )

    @Test
    fun `no sessions gives only the header`() {
        assertEquals("Dato;Start;Slutt;Minutter\r\n", sessionsToCsv(emptyList(), zone))
    }

    @Test
    fun `lengths ignore seconds like the rest of the app`() {
        val csv = sessionsToCsv(listOf(session("2026-11-03T22:06:59", "2026-11-03T23:06:00")), zone)
        assertEquals("Dato;Start;Slutt;Minutter\r\n2026-11-03;22:06;23:06;60\r\n", csv)
    }

    @Test
    fun `a session past midnight stays on the date it started`() {
        val csv = sessionsToCsv(listOf(session("2026-11-03T23:30:00", "2026-11-04T00:15:00")), zone)
        assertEquals("Dato;Start;Slutt;Minutter\r\n2026-11-03;23:30;00:15;45\r\n", csv)
    }

    @Test
    fun `an exported file reads back as the same sessions`() {
        val sessions = listOf(
            session("2026-11-03T16:00:00", "2026-11-03T17:30:00"),
            session("2026-11-03T23:30:00", "2026-11-04T00:15:00"),
            session("2026-11-05T16:00:00", "2026-11-07T18:00:00"),
            session("2026-11-08T12:00:00", "2026-11-08T12:00:00"),
        )
        assertEquals(sessions, parseSessionsCsv(sessionsToCsv(sessions, zone), zone))
    }

    @Test
    fun `a session across a clock change keeps its length`() {
        val session = session("2026-10-25T01:30:00", "2026-10-25T03:30:00")
        val imported = parseSessionsCsv(sessionsToCsv(listOf(session), zone), zone)
        assertEquals(listOf(session), imported)
        assertEquals(180L, imported?.single()?.minutes)
    }

    @Test
    fun `a byte order mark, Unix line endings and blank lines are accepted`() {
        val csv = "﻿Dato;Start;Slutt;Minutter\n2026-11-03;16:00;17:00;60\n\n"
        assertEquals(listOf(session("2026-11-03T16:00:00", "2026-11-03T17:00:00")), parseSessionsCsv(csv, zone))
    }

    @Test
    fun `a file with only the header has no sessions`() {
        assertEquals(emptyList<Session>(), parseSessionsCsv("Dato;Start;Slutt;Minutter\r\n", zone))
    }

    @Test
    fun `one invalid row rejects the whole file`() {
        val good = "2026-11-03;16:00;17:00;60"
        listOf(
            "2026-13-03;16:00;17:00;60",
            "03.11.2026;16:00;17:00;60",
            "2026-11-03;25:00;17:00;60",
            "2026-11-03;16:00;17:00;abc",
            "2026-11-03;16:00;17:00;-60",
            "2026-11-03;16:00;17:00;999999999999999999",
            "2026-11-03;16:00;17:00",
            "2026-11-03;16:00;18:00;60",
        ).forEach { bad ->
            assertNull(bad, parseSessionsCsv("Dato;Start;Slutt;Minutter\n$good\n$bad\n", zone))
        }
    }

    @Test
    fun `a file without the header is rejected`() {
        assertNull(parseSessionsCsv("", zone))
        assertNull(parseSessionsCsv("2026-11-03;16:00;17:00;60\n", zone))
    }

    @Test
    fun `sessions already saved are skipped, ignoring seconds`() {
        val saved = session("2026-11-03T16:00:42", "2026-11-03T17:00:10")
        val same = session("2026-11-03T16:00:00", "2026-11-03T17:00:00")
        val other = session("2026-11-03T16:00:00", "2026-11-03T17:01:00")
        assertEquals(listOf(other), newSessions(listOf(same, other, other), listOf(saved)))
    }
}
