package com.example.plantpal.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.LocalDateTime

class ReminderTimeTest {

    @Test
    fun timeLaterToday_waitsUntilToday() {
        val now = LocalDateTime.of(2026, 12, 2, 8, 0)
        assertEquals(Duration.ofHours(1), ReminderTime.delayUntilNext(now, 9, 0))
    }

    @Test
    fun timeAlreadyPassed_waitsUntilTomorrow() {
        val now = LocalDateTime.of(2026, 12, 2, 10, 0)
        assertEquals(Duration.ofHours(23), ReminderTime.delayUntilNext(now, 9, 0))
    }

    @Test
    fun exactlyAtReminderTime_hasNoDelay() {
        val now = LocalDateTime.of(2026, 12, 2, 9, 0)
        assertEquals(Duration.ZERO, ReminderTime.delayUntilNext(now, 9, 0))
    }

    @Test
    fun minutesAreRespected() {
        val now = LocalDateTime.of(2026, 12, 2, 8, 45)
        assertEquals(Duration.ofMinutes(45), ReminderTime.delayUntilNext(now, 9, 30))
    }
}