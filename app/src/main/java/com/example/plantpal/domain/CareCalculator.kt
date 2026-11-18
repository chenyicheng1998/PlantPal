package com.example.plantpal.domain

import com.example.plantpal.data.CareLog
import com.example.plantpal.data.CareType
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** When the next care is due, and how many days are left (negative = overdue). */
data class CareStatus(val nextDate: LocalDate, val daysLeft: Int) {
    val isOverdue: Boolean get() = daysLeft < 0
    val isDueToday: Boolean get() = daysLeft == 0
}

/** Pure Kotlin date calculations for watering (and, from Sprint 3, fertilizing). */
object CareCalculator {

    fun nextDate(lastDate: LocalDate, intervalDays: Int): LocalDate =
        lastDate.plusDays(intervalDays.toLong())

    fun daysLeft(nextDate: LocalDate, today: LocalDate = LocalDate.now()): Int =
        ChronoUnit.DAYS.between(today, nextDate).toInt()

    fun isOverdue(lastDate: LocalDate, intervalDays: Int, today: LocalDate = LocalDate.now()): Boolean =
        daysLeft(nextDate(lastDate, intervalDays), today) < 0

    fun status(lastDate: LocalDate, intervalDays: Int, today: LocalDate = LocalDate.now()): CareStatus {
        val next = nextDate(lastDate, intervalDays)
        return CareStatus(nextDate = next, daysLeft = daysLeft(next, today))
    }

    /** The newest log date of the given type, or null if there is none. */
    fun lastCareDate(logs: List<CareLog>, type: CareType): LocalDate? =
        logs.filter { it.type == type }
            .maxWithOrNull(compareBy<CareLog> { it.date })
            ?.date

    /**
     * Status for one plant. If the plant has never been cared for, the time
     * counts from the day it was added.
     */
    fun statusFor(
        type: CareType,
        createdDate: LocalDate,
        intervalDays: Int,
        logs: List<CareLog>,
        today: LocalDate = LocalDate.now()
    ): CareStatus {
        val baseDate = lastCareDate(logs, type) ?: createdDate
        return status(baseDate, intervalDays, today)
    }
}