package com.example.plantpal.ui.common

import com.example.plantpal.data.CareType
import com.example.plantpal.domain.CareStatus

/** "Water in 3 days", "Fertilize today", "Water overdue by 2 days", ... */
fun CareStatus.careText(type: CareType): String {
    val verb = if (type == CareType.WATER) "Water" else "Fertilize"
    return when {
        daysLeft < 0 -> {
            val days = -daysLeft
            "$verb overdue by $days ${if (days == 1) "day" else "days"}"
        }
        daysLeft == 0 -> "$verb today"
        daysLeft == 1 -> "$verb tomorrow"
        else -> "$verb in $daysLeft days"
    }
}