package io.github.isakpedersen.overtimetracker

import io.github.isakpedersen.overtimetracker.data.Session
import io.github.isakpedersen.overtimetracker.data.Withdrawal
import io.github.isakpedersen.overtimetracker.data.WithdrawalType
import io.github.isakpedersen.overtimetracker.data.buildBank
import io.github.isakpedersen.overtimetracker.data.parseLength
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

class BankTest {
    private val start = Instant.parse("2026-11-02T15:00:00Z")
    private val twentyHours = listOf(
        Session(id = 1, start = start, end = start.plus(Duration.ofHours(12))),
        Session(id = 2, start = start.plus(Duration.ofDays(40)), end = start.plus(Duration.ofDays(40).plusHours(8))),
    )

    private fun withdrawal(minutes: Long, id: Long = 0) =
        Withdrawal(id = id, date = LocalDate.of(2026, 11, 6), minutes = minutes, type = WithdrawalType.TimeOff)

    @Test
    fun `a day off leaves twelve and a half of twenty hours`() {
        val bank = buildBank(twentyHours, listOf(withdrawal(450, id = 1)))
        assertEquals(1200L, bank.earnedMinutes)
        assertEquals(450L, bank.withdrawnMinutes)
        assertEquals(750L, bank.balanceMinutes)
    }

    @Test
    fun `balance can go below zero`() {
        assertEquals(-60L, buildBank(emptyList(), listOf(withdrawal(60, id = 1))).balanceMinutes)
    }

    @Test
    fun `balance after a change replaces the old length`() {
        val bank = buildBank(twentyHours, listOf(withdrawal(450, id = 1)))
        assertEquals(690L, bank.balanceAfter(withdrawal(60)))
        assertEquals(1140L, bank.balanceAfter(withdrawal(60, id = 1)))
    }

    @Test
    fun `length is read from hours and minutes`() {
        assertEquals(450L, parseLength("7", "30"))
        assertEquals(2400L, parseLength("40", ""))
        assertEquals(45L, parseLength("", "45"))
        assertNull(parseLength("", ""))
        assertNull(parseLength("0", "0"))
        assertNull(parseLength("1", "60"))
        assertNull(parseLength("x", "0"))
    }
}
