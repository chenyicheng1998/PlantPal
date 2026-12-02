package com.example.plantpal.domain

import com.example.plantpal.data.CareType
import com.example.plantpal.data.PlantWithCareLogs
import java.time.LocalDate

/** One notification: a plant that needs water, fertilizer or both. */
data class PlantReminder(
    val plantId: Long,
    val plantName: String,
    val types: List<CareType>
) {
    val message: String
        get() {
            val water = CareType.WATER in types
            val fertilize = CareType.FERTILIZE in types
            return when {
                water && fertilize -> "Time to water and fertilize $plantName"
                water -> "Time to water $plantName"
                else -> "Time to fertilize $plantName"
            }
        }
}

object ReminderPlanner {

    /** Plants whose watering or fertilizing is due today or overdue. */
    fun dueReminders(items: List<PlantWithCareLogs>, today: LocalDate): List<PlantReminder> =
        items.mapNotNull { entry ->
            val plant = entry.plant
            val water = CareCalculator.statusFor(
                type = CareType.WATER,
                createdDate = plant.createdDate,
                intervalDays = plant.wateringIntervalDays,
                logs = entry.careLogs,
                today = today
            )
            val fertilize = CareCalculator.statusFor(
                type = CareType.FERTILIZE,
                createdDate = plant.createdDate,
                intervalDays = plant.fertilizingIntervalDays,
                logs = entry.careLogs,
                today = today
            )

            val due = buildList {
                if (water.isOverdue || water.isDueToday) add(CareType.WATER)
                if (fertilize.isOverdue || fertilize.isDueToday) add(CareType.FERTILIZE)
            }
            if (due.isEmpty()) null else PlantReminder(plant.id, plant.name, due)
        }.sortedBy { it.plantName.lowercase() }
}