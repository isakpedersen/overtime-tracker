package io.github.isakpedersen.overtimetracker

import io.github.isakpedersen.overtimetracker.data.Session
import io.github.isakpedersen.overtimetracker.data.buildMonthLog
import io.github.isakpedersen.overtimetracker.data.canAddSessionOn
import io.github.isakpedersen.overtimetracker.data.defaultAddDate
import io.github.isakpedersen.overtimetracker.data.edited
import io.github.isakpedersen.overtimetracker.data.minutes
import io.github.isakpedersen.overtimetracker.data.newSessionDraft
import io.github.isakpedersen.overtimetracker.data.overlapping
import io.github.isakpedersen.overtimetracker.ui.timerUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId

class TotalsTest {
    private val oslo = ZoneId.of("Europe/Oslo")

    private fun at(text: String): Instant = LocalDateTime.parse(text).atZone(oslo).toInstant()

    private fun session(start: String, end: String) = Session(start = at(start), end = at(end))

    @Test
    fun `month log has one row per day and leaves unregistered days empty`() {
        val log = buildMonthLog(YearMonth.of(2026, 2), emptyList(), oslo)

        assertEquals(28, log.days.size)
        assertNull(log.days.first().minutes)
        assertEquals(0L, log.totalMinutes)
        assertEquals(0, log.registeredDays)
    }

    @Test
    fun `sessions on the same day are added together`() {
        val log = buildMonthLog(
            YearMonth.of(2026, 11),
            listOf(
                session("2026-11-02T16:00:00", "2026-11-02T17:00:00"),
                session("2026-11-02T20:00:00", "2026-11-02T20:30:00"),
                session("2026-11-03T16:00:00", "2026-11-03T16:15:00"),
            ),
            oslo,
        )

        assertEquals(90L, log.days[1].minutes)
        assertEquals(15L, log.days[2].minutes)
        assertEquals(105L, log.totalMinutes)
        assertEquals(2, log.registeredDays)
    }

    @Test
    fun `session past midnight counts entirely on the day it started`() {
        val log = buildMonthLog(
            YearMonth.of(2026, 11),
            listOf(session("2026-11-02T23:30:00", "2026-11-03T01:00:00")),
            oslo,
        )

        assertEquals(90L, log.days[1].minutes)
        assertNull(log.days[2].minutes)
    }

    @Test
    fun `length comes from the times shown and ignores seconds`() {
        assertEquals(60L, session("2026-11-02T22:06:40", "2026-11-02T23:06:00").minutes)
        assertEquals(61L, session("2026-11-02T22:06:40", "2026-11-02T23:07:00").minutes)
        assertEquals(0L, session("2026-11-02T22:06:05", "2026-11-02T22:06:55").minutes)
        assertEquals(1L, session("2026-11-02T22:06:50", "2026-11-02T22:07:30").minutes)
    }

    @Test
    fun `day total is the sum of its session lengths`() {
        val log = buildMonthLog(
            YearMonth.of(2026, 11),
            listOf(
                session("2026-11-02T22:06:40", "2026-11-02T23:06:00"),
                session("2026-11-02T23:30:50", "2026-11-02T23:45:10"),
            ),
            oslo,
        )

        assertEquals(75L, log.days[1].minutes)
    }

    @Test
    fun `month total equals the sum of the displayed day rows`() {
        val log = buildMonthLog(
            YearMonth.of(2026, 11),
            listOf(
                session("2026-11-02T16:00:00", "2026-11-02T16:30:40"),
                session("2026-11-03T16:00:00", "2026-11-03T16:30:40"),
            ),
            oslo,
        )

        assertEquals(30L, log.days[1].minutes)
        assertEquals(60L, log.totalMinutes)
    }

    @Test
    fun `day is taken from the local time zone rather than UTC`() {
        // 00:30 on the 1st in Oslo is still the previous month in UTC.
        val log = buildMonthLog(
            YearMonth.of(2026, 11),
            listOf(session("2026-11-01T00:30:00", "2026-11-01T01:00:00")),
            oslo,
        )

        assertEquals(30L, log.days[0].minutes)
    }

    @Test
    fun `month log keeps each day's sessions`() {
        val first = session("2026-11-02T16:00:00", "2026-11-02T17:00:00")
        val second = session("2026-11-02T20:00:00", "2026-11-02T20:30:00")

        val log = buildMonthLog(YearMonth.of(2026, 11), listOf(first, second), oslo)

        assertEquals(listOf(first, second), log.days[1].sessions)
        assertEquals(emptyList<Session>(), log.days[2].sessions)
    }

    @Test
    fun `editing sets the new times on the same day`() {
        val edited = session("2026-11-02T16:00:00", "2026-11-02T17:00:00")
            .edited(LocalTime.of(15, 30), LocalTime.of(18, 15), oslo)

        assertEquals(at("2026-11-02T15:30:00"), edited.start)
        assertEquals(at("2026-11-02T18:15:00"), edited.end)
    }

    @Test
    fun `editing without changes keeps the session exactly as it was`() {
        val original = session("2026-11-02T16:00:12", "2026-11-02T17:00:45")

        assertEquals(original, original.edited(LocalTime.of(16, 0), LocalTime.of(17, 0), oslo))
    }

    @Test
    fun `editing gives the length the new times show`() {
        val edited = session("2026-11-02T22:06:40", "2026-11-02T23:30:45")
            .edited(LocalTime.of(22, 6), LocalTime.of(23, 6), oslo)

        assertEquals(60L, edited.minutes)
    }

    @Test
    fun `setting the end to the start minute is empty rather than almost a whole day`() {
        val edited = session("2026-11-02T16:30:40", "2026-11-02T17:00:00")
            .edited(LocalTime.of(16, 30), LocalTime.of(16, 30), oslo)

        assertEquals(0L, edited.minutes)
    }

    @Test
    fun `end time before start time means the next day`() {
        val edited = session("2026-11-02T22:00:00", "2026-11-02T23:00:00")
            .edited(LocalTime.of(22, 0), LocalTime.of(1, 30), oslo)

        assertEquals(at("2026-11-03T01:30:00"), edited.end)
    }

    @Test
    fun `editing a session past midnight can bring it back to one day`() {
        val edited = session("2026-11-02T23:30:00", "2026-11-03T01:00:00")
            .edited(LocalTime.of(23, 30), LocalTime.of(23, 45), oslo)

        assertEquals(at("2026-11-02T23:45:00"), edited.end)
    }

    @Test
    fun `equal start and end times give an empty session`() {
        val edited = session("2026-11-02T16:00:00", "2026-11-02T17:00:00")
            .edited(LocalTime.of(16, 30), LocalTime.of(16, 30), oslo)

        assertEquals(0L, edited.minutes)
    }

    @Test
    fun `sessions sharing time overlap`() {
        val existing = session("2026-11-02T16:00:00", "2026-11-02T17:00:00").copy(id = 1)

        val partly = session("2026-11-02T16:30:00", "2026-11-02T17:30:00")
        val inside = session("2026-11-02T16:15:00", "2026-11-02T16:45:00")
        val around = session("2026-11-02T15:00:00", "2026-11-02T18:00:00")

        assertEquals(listOf(existing), partly.overlapping(listOf(existing)))
        assertEquals(listOf(existing), inside.overlapping(listOf(existing)))
        assertEquals(listOf(existing), around.overlapping(listOf(existing)))
    }

    @Test
    fun `sessions that only touch do not overlap`() {
        val existing = session("2026-11-02T16:00:00", "2026-11-02T17:00:00").copy(id = 1)

        val after = session("2026-11-02T17:00:00", "2026-11-02T18:00:00")
        val before = session("2026-11-02T15:00:00", "2026-11-02T16:00:00")

        assertEquals(emptyList<Session>(), after.overlapping(listOf(existing)))
        assertEquals(emptyList<Session>(), before.overlapping(listOf(existing)))
    }

    @Test
    fun `seconds don't create an overlap the times on screen don't show`() {
        val existing = session("2026-11-02T16:00:00", "2026-11-02T17:00:40").copy(id = 1)
        val next = session("2026-11-02T17:00:10", "2026-11-02T18:00:00")

        assertEquals(emptyList<Session>(), next.overlapping(listOf(existing)))
    }

    @Test
    fun `a session doesn't overlap itself`() {
        val existing = session("2026-11-02T16:00:00", "2026-11-02T17:00:00").copy(id = 1)

        assertEquals(emptyList<Session>(), existing.overlapping(listOf(existing)))
    }

    @Test
    fun `a session past midnight overlaps one early the next day`() {
        val lateNight = session("2026-11-02T23:00:00", "2026-11-03T01:00:00").copy(id = 1)
        val earlyMorning = session("2026-11-03T00:30:00", "2026-11-03T02:00:00")

        assertEquals(listOf(lateNight), earlyMorning.overlapping(listOf(lateNight)))
    }

    @Test
    fun `sessions can be added within the viewed month up to today`() {
        val today = LocalDate.of(2026, 11, 2)
        val november = YearMonth.of(2026, 11)

        assertEquals(true, canAddSessionOn(today, november, today))
        assertEquals(true, canAddSessionOn(LocalDate.of(2026, 11, 1), november, today))
        assertEquals(false, canAddSessionOn(LocalDate.of(2026, 11, 3), november, today))
        assertEquals(false, canAddSessionOn(LocalDate.of(2026, 10, 31), november, today))
    }

    @Test
    fun `add date starts on today or the first of an earlier month`() {
        val today = LocalDate.of(2026, 11, 2)

        assertEquals(today, defaultAddDate(YearMonth.of(2026, 11), today))
        assertEquals(LocalDate.of(2026, 10, 1), defaultAddDate(YearMonth.of(2026, 10), today))
    }

    @Test
    fun `new session on an empty day is suggested from 16 to 17`() {
        val draft = newSessionDraft(LocalDate.of(2026, 11, 2), emptyList(), oslo)

        assertEquals(at("2026-11-02T16:00:00"), draft.start)
        assertEquals(at("2026-11-02T17:00:00"), draft.end)
    }

    @Test
    fun `new session is suggested from when the day's last session ended`() {
        val draft = newSessionDraft(
            LocalDate.of(2026, 11, 2),
            listOf(
                session("2026-11-02T16:00:00", "2026-11-02T17:00:00"),
                session("2026-11-02T18:00:00", "2026-11-02T19:30:40"),
            ),
            oslo,
        )

        assertEquals(at("2026-11-02T19:30:00"), draft.start)
        assertEquals(at("2026-11-02T20:30:00"), draft.end)
    }

    @Test
    fun `new session suggestion stays within the day`() {
        val draft = newSessionDraft(
            LocalDate.of(2026, 11, 2),
            listOf(session("2026-11-02T22:00:00", "2026-11-02T23:30:00")),
            oslo,
        )

        assertEquals(at("2026-11-02T23:30:00"), draft.start)
        assertEquals(at("2026-11-02T23:59:00"), draft.end)
    }

    @Test
    fun `new session ignores a last session that ended the next day`() {
        val draft = newSessionDraft(
            LocalDate.of(2026, 11, 2),
            listOf(session("2026-11-02T23:00:00", "2026-11-03T01:00:00")),
            oslo,
        )

        assertEquals(at("2026-11-02T16:00:00"), draft.start)
    }

    @Test
    fun `stopped timer shows zero and today's finished sessions`() {
        val state = timerUiState(
            now = at("2026-11-02T21:00:00"),
            zone = oslo,
            activeStart = null,
            todaySessions = listOf(session("2026-11-02T16:00:00", "2026-11-02T17:00:00")),
        )

        assertEquals(false, state.isRunning)
        assertEquals(0L, state.elapsedSeconds)
        assertEquals(60L, state.registeredTodayMinutes)
        assertEquals(LocalDate.of(2026, 11, 2), state.today)
    }

    @Test
    fun `running timer is computed from the clock and counts towards today`() {
        val state = timerUiState(
            now = at("2026-11-02T21:25:00"),
            zone = oslo,
            activeStart = at("2026-11-02T21:24:50"),
            todaySessions = listOf(session("2026-11-02T16:00:00", "2026-11-02T17:00:00")),
        )

        assertEquals(10L, state.elapsedSeconds)
        assertEquals(61L, state.registeredTodayMinutes)
        assertEquals("21:24:50", state.runningSince?.toString())
    }

    @Test
    fun `timer started yesterday keeps running but does not count towards today`() {
        val state = timerUiState(
            now = at("2026-11-03T00:30:00"),
            zone = oslo,
            activeStart = at("2026-11-02T23:30:00"),
            todaySessions = emptyList(),
        )

        assertEquals(3600L, state.elapsedSeconds)
        assertEquals(0L, state.registeredTodayMinutes)
    }

    @Test
    fun `clock set back before the start time does not give negative elapsed time`() {
        val state = timerUiState(
            now = at("2026-11-02T21:00:00"),
            zone = oslo,
            activeStart = at("2026-11-02T21:05:00"),
            todaySessions = emptyList(),
        )

        assertEquals(0L, state.elapsedSeconds)
    }
}
