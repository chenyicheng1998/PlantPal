package com.example.plantpal.domain

import com.example.plantpal.data.CareLog
import com.example.plantpal.data.CareType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CareCalculatorTest {

    private val today = LocalDate.of(2026, 11, 18)

    private fun log(type: CareType, date: LocalDate, plantId: Long = 1) =
        CareLog(plantId = plantId, type = type, date = date)

    @Test
    fun nextDate_addsInterval() {
        val next = CareCalculator.nextDate(LocalDate.of(2026, 10, 1), intervalDays = 3)
        assertEquals(LocalDate.of(2026, 10, 4), next)
    }

    @Test
    fun nextDate_crossesMonthEnd() {
        val next = CareCalculator.nextDate(LocalDate.of(2026, 10, 30), intervalDays = 3)
        assertEquals(LocalDate.of(2026, 11, 2), next)
    }

    @Test
    fun daysLeft_isPositiveForFutureDate() {
        assertEquals(3, CareCalculator.daysLeft(LocalDate.of(2026, 11, 21), today))
    }

    @Test
    fun daysLeft_isZeroToday() {
        assertEquals(0, CareCalculator.daysLeft(today, today))
    }

    @Test
    fun daysLeft_isNegativeWhenPast() {
        assertEquals(-2, CareCalculator.daysLeft(LocalDate.of(2026, 11, 16), today))
    }

    @Test
    fun isOverdue_trueOnlyAfterDueDate() {
        // watered Nov 10, every 7 days -> due Nov 17 -> overdue on Nov 18
        assertTrue(CareCalculator.isOverdue(LocalDate.of(2026, 11, 10), 7, today))
        // watered Nov 11 -> due Nov 18 -> due today, not overdue
        assertFalse(CareCalculator.isOverdue(LocalDate.of(2026, 11, 11), 7, today))
    }

    @Test
    fun status_dueToday() {
        val status = CareCalculator.status(LocalDate.of(2026, 11, 11), 7, today)
        assertTrue(status.isDueToday)
        assertFalse(status.isOverdue)
        assertEquals(today, status.nextDate)
    }

    @Test
    fun status_overdueByTwoDays() {
        val status = CareCalculator.status(LocalDate.of(2026, 11, 9), 7, today)
        assertTrue(status.isOverdue)
        assertEquals(-2, status.daysLeft)
    }

    @Test
    fun lastCareDate_returnsNewestLogOfThatType() {
        val logs = listOf(
            log(CareType.WATER, LocalDate.of(2026, 11, 3)),
            log(CareType.WATER, LocalDate.of(2026, 11, 12)),
            log(CareType.WATER, LocalDate.of(2026, 11, 8))
        )
        assertEquals(LocalDate.of(2026, 11, 12), CareCalculator.lastCareDate(logs, CareType.WATER))
    }

    @Test
    fun lastCareDate_ignoresOtherCareTypes() {
        val logs = listOf(
            log(CareType.WATER, LocalDate.of(2026, 11, 3)),
            log(CareType.FERTILIZE, LocalDate.of(2026, 11, 15))
        )
        assertEquals(LocalDate.of(2026, 11, 3), CareCalculator.lastCareDate(logs, CareType.WATER))
    }

    @Test
    fun lastCareDate_isNullWithoutLogs() {
        assertNull(CareCalculator.lastCareDate(emptyList(), CareType.WATER))
    }

    @Test
    fun statusFor_withoutLogs_countsFromCreatedDate() {
        val status = CareCalculator.statusFor(
            type = CareType.WATER,
            createdDate = LocalDate.of(2026, 11, 16),
            intervalDays = 7,
            logs = emptyList(),
            today = today
        )
        assertEquals(LocalDate.of(2026, 11, 23), status.nextDate)
        assertEquals(5, status.daysLeft)
    }

    @Test
    fun statusFor_afterWateringToday_resetsTheCountdown() {
        val status = CareCalculator.statusFor(
            type = CareType.WATER,
            createdDate = LocalDate.of(2026, 10, 1),
            intervalDays = 7,
            logs = listOf(log(CareType.WATER, today)),
            today = today
        )
        assertEquals(7, status.daysLeft)
        assertFalse(status.isOverdue)
    }
}