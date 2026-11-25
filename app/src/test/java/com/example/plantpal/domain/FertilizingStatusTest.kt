package com.example.plantpal.domain

import com.example.plantpal.data.CareLog
import com.example.plantpal.data.CareType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FertilizingStatusTest {

    private val today = LocalDate.of(2026, 11, 25)

    private fun log(type: CareType, date: LocalDate) = CareLog(plantId = 1, type = type, date = date)

    @Test
    fun fertilizerStatus_usesOnlyFertilizeLogs() {
        val logs = listOf(
            log(CareType.WATER, today),
            log(CareType.FERTILIZE, LocalDate.of(2026, 11, 1))
        )
        val status = CareCalculator.statusFor(CareType.FERTILIZE, LocalDate.of(2026, 10, 1), 30, logs, today)
        assertEquals(LocalDate.of(2026, 12, 1), status.nextDate)
        assertEquals(6, status.daysLeft)
    }

    @Test
    fun fertilizerStatus_withoutFertilizeLog_countsFromCreatedDate() {
        val status = CareCalculator.statusFor(CareType.FERTILIZE, LocalDate.of(2026, 11, 20), 30, emptyList(), today)
        assertEquals(LocalDate.of(2026, 12, 20), status.nextDate)
        assertEquals(25, status.daysLeft)
    }

    @Test
    fun fertilizerStatus_isOverdueAfterTheInterval() {
        val logs = listOf(log(CareType.FERTILIZE, LocalDate.of(2026, 10, 1)))
        val status = CareCalculator.statusFor(CareType.FERTILIZE, LocalDate.of(2026, 9, 1), 30, logs, today)
        assertTrue(status.isOverdue)
        assertEquals(-25, status.daysLeft)
    }

    @Test
    fun waterAndFertilizerStatus_areIndependent() {
        val logs = listOf(log(CareType.WATER, today))
        val water = CareCalculator.statusFor(CareType.WATER, LocalDate.of(2026, 10, 1), 7, logs, today)
        val fertilizer = CareCalculator.statusFor(CareType.FERTILIZE, LocalDate.of(2026, 10, 1), 30, logs, today)
        assertEquals(7, water.daysLeft)
        assertFalse(water.isOverdue)
        assertTrue(fertilizer.isOverdue)
    }
}