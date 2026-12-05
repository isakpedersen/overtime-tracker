package io.github.isakpedersen.overtimetracker

import io.github.isakpedersen.overtimetracker.data.CsvEntries
import io.github.isakpedersen.overtimetracker.data.Session
import io.github.isakpedersen.overtimetracker.data.Withdrawal
import io.github.isakpedersen.overtimetracker.data.WithdrawalType
import io.github.isakpedersen.overtimetracker.data.entriesToCsv
import io.github.isakpedersen.overtimetracker.data.minutes
import io.github.isakpedersen.overtimetracker.data.newSessions
import io.github.isakpedersen.overtimetracker.data.newWithdrawals
import io.github.isakpedersen.overtimetracker.data.parseCsv
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class CsvTest {
    private val zone = ZoneId.of("Europe/Oslo")

    private fun session(start: String, end: String) = Session(
        start = LocalDateTime.parse(start).atZone(zone).toInstant(),
        end = LocalDateTime.parse(end).atZone(zone).toInstant(),
    )

    private fun sessionsToCsv(sessions: List<Session>, zone: ZoneId) = entriesToCsv(CsvEntries(sessions), zone)

    private fun parseSessionsCsv(csv: String, zone: ZoneId) = parseCsv(csv, zone)?.sessions

    private val dayOff = Withdrawal(
        date = LocalDate.of(2026, 11, 6),
        minutes = 450,
        type = WithdrawalType.TimeOff,
    )

    @Test
    fun `no sessions gives only the header`() {
        assertEquals("Dato;Start;Slutt;Minutter;Type\r\n", sessionsToCsv(emptyList(), zone))
    }

    @Test
    fun `lengths ignore seconds like the rest of the app`() {
        val csv = sessionsToCsv(listOf(session("2026-11-03T22:06:59", "2026-11-03T23:06:00")), zone)
        assertEquals("Dato;Start;Slutt;Minutter;Type\r\n2026-11-03;22:06;23:06;60;Overtid\r\n", csv)
    }

    @Test
    fun `a session past midnight stays on the date it started`() {
        val csv = sessionsToCsv(listOf(session("2026-11-03T23:30:00", "2026-11-04T00:15:00")), zone)
        assertEquals("Dato;Start;Slutt;Minutter;Type\r\n2026-11-03;23:30;00:15;45;Overtid\r\n", csv)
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

    @Test
    fun `withdrawals have negative minutes and read back the same`() {
        val entries = CsvEntries(
            sessions = listOf(session("2026-11-03T16:00:00", "2026-11-03T17:00:00")),
            withdrawals = listOf(dayOff, dayOff.copy(minutes = 1800, type = WithdrawalType.Payout)),
        )
        val csv = entriesToCsv(entries, zone)
        assertEquals(
            "Dato;Start;Slutt;Minutter;Type\r\n" +
                "2026-11-03;16:00;17:00;60;Overtid\r\n" +
                "2026-11-06;;;-450;Avspasering\r\n" +
                "2026-11-06;;;-1800;Utbetaling\r\n",
            csv,
        )
        assertEquals(entries, parseCsv(csv, zone))
    }

    @Test
    fun `one invalid withdrawal rejects the whole file`() {
        listOf(
            "2026-11-06;;;450;Avspasering",
            "2026-11-06;;;0;Avspasering",
            "2026-11-06;;;-450;Ferie",
            "2026-11-06;;;-450",
            "2026-11-06;08:00;;-450;Avspasering",
            "2026-13-06;;;-450;Avspasering",
        ).forEach { bad ->
            assertNull(bad, parseCsv("Dato;Start;Slutt;Minutter;Type\n$bad\n", zone))
        }
    }

    @Test
    fun `importing again adds no withdrawals, but identical ones are all kept`() {
        val file = listOf(dayOff, dayOff)
        assertEquals(file, newWithdrawals(file, emptyList()))
        assertEquals(listOf(dayOff), newWithdrawals(file, listOf(dayOff.copy(id = 1))))
        assertEquals(emptyList<Withdrawal>(), newWithdrawals(file, listOf(dayOff.copy(id = 1), dayOff.copy(id = 2))))
    }
}
