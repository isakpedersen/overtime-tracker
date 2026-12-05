package io.github.isakpedersen.overtimetracker

import io.github.isakpedersen.overtimetracker.data.Session
import io.github.isakpedersen.overtimetracker.ui.formatClock
import io.github.isakpedersen.overtimetracker.ui.formatDate
import io.github.isakpedersen.overtimetracker.ui.formatDayNumber
import io.github.isakpedersen.overtimetracker.ui.formatDuration
import io.github.isakpedersen.overtimetracker.ui.formatMonthName
import io.github.isakpedersen.overtimetracker.ui.formatSessionRange
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId

class FormattingTest {
    @Test
    fun `clock is HH MM SS`() {
        assertEquals("00:00:00", formatClock(0))
        assertEquals("01:02:03", formatClock(3723))
        assertEquals("100:00:00", formatClock(360_000))
    }

    @Test
    fun `duration is hours and minutes spelled out`() {
        assertEquals("1 t 15 min", formatDuration(75))
        assertEquals("0 t 45 min", formatDuration(45))
        assertEquals("2 t 05 min", formatDuration(125))
        assertEquals("12 t 30 min", formatDuration(750))
        assertEquals("−0 t 30 min", formatDuration(-30))
        assertEquals("−1 t 05 min", formatDuration(-65))
    }

    @Test
    fun `session range marks an end on a later day`() {
        val oslo = ZoneId.of("Europe/Oslo")
        fun at(text: String) = LocalDateTime.parse(text).atZone(oslo).toInstant()

        assertEquals(
            "16:00 – 17:30",
            formatSessionRange(Session(start = at("2026-11-02T16:00:00"), end = at("2026-11-02T17:30:00")), oslo),
        )
        assertEquals(
            "23:30 – 01:00 +1",
            formatSessionRange(Session(start = at("2026-11-02T23:30:00"), end = at("2026-11-03T01:00:00")), oslo),
        )
    }

    @Test
    fun `day number is two digits`() {
        assertEquals("01", formatDayNumber(1))
        assertEquals("31", formatDayNumber(31))
    }

    @Test
    fun `dates are capitalized Norwegian`() {
        assertEquals("Mandag 2. november", formatDate(LocalDate.of(2026, 11, 2)))
        assertEquals("November", formatMonthName(YearMonth.of(2026, 11)))
        assertEquals("Mai", formatMonthName(YearMonth.of(2026, 5)))
    }
}
