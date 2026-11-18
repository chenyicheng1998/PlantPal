package com.example.plantpal.ui.common

import com.example.plantpal.domain.CareStatus

fun CareStatus.waterText(): String = when {
    daysLeft < 0 -> {
        val days = -daysLeft
        "Overdue by $days ${if (days == 1) "day" else "days"}"
    }
    daysLeft == 0 -> "Water today"
    daysLeft == 1 -> "Water tomorrow"
    else -> "Water in $daysLeft days"
}