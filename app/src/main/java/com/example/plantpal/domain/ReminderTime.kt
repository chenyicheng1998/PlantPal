package com.example.plantpal.domain

import java.time.Duration
import java.time.LocalDateTime

object ReminderTime {

    /** Time from [now] until the next [hour]:[minute] (today if still ahead, otherwise tomorrow). */
    fun delayUntilNext(now: LocalDateTime, hour: Int, minute: Int): Duration {
        var target = now.toLocalDate().atTime(hour, minute)
        if (target.isBefore(now)) target = target.plusDays(1)
        return Duration.between(now, target)
    }
}