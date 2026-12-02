package com.example.plantpal.domain

import com.example.plantpal.data.CareLog
import com.example.plantpal.data.CareType
import com.example.plantpal.data.LightNeed
import com.example.plantpal.data.Plant
import com.example.plantpal.data.PlantWithCareLogs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ReminderPlannerTest {

    private val today = LocalDate.of(2026, 12, 2)

    private fun entry(
        id: Long,
        name: String,
        created: LocalDate,
        logs: List<CareLog> = emptyList()
    ) = PlantWithCareLogs(
        Plant(
            id = id,
            name = name,
            wateringIntervalDays = 7,
            lightNeed = LightNeed.MEDIUM,
            createdDate = created,
            fertilizingIntervalDays = 30
        ),
        logs
    )

    @Test
    fun plantThatIsNotDue_hasNoReminder() {
        val result = ReminderPlanner.dueReminders(listOf(entry(1, "Basil", today)), today)
        assertTrue(result.isEmpty())
    }

    @Test
    fun overdueWatering_remindsToWaterOnly() {
        val result = ReminderPlanner.dueReminders(
            listOf(entry(1, "Basil", LocalDate.of(2026, 11, 20))),
            today
        )
        assertEquals(1, result.size)
        assertEquals(listOf(CareType.WATER), result[0].types)
        assertEquals("Time to water Basil", result[0].message)
    }

    @Test
    fun waterAndFertilizerDue_giveOneCombinedReminder() {
        val result = ReminderPlanner.dueReminders(
            listOf(entry(1, "Mint", LocalDate.of(2026, 10, 1))),
            today
        )
        assertEquals(1, result.size)
        assertEquals(listOf(CareType.WATER, CareType.FERTILIZE), result[0].types)
        assertEquals("Time to water and fertilize Mint", result[0].message)
    }

    @Test
    fun wateringToday_removesTheWaterReminder() {
        val logs = listOf(CareLog(plantId = 1, type = CareType.WATER, date = today))
        val result = ReminderPlanner.dueReminders(
            listOf(entry(1, "Mint", LocalDate.of(2026, 10, 1), logs)),
            today
        )
        assertEquals(listOf(CareType.FERTILIZE), result[0].types)
        assertEquals("Time to fertilize Mint", result[0].message)
    }

    @Test
    fun remindersAreSortedByPlantName() {
        val result = ReminderPlanner.dueReminders(
            listOf(
                entry(1, "Zebra plant", LocalDate.of(2026, 11, 1)),
                entry(2, "aloe", LocalDate.of(2026, 11, 1))
            ),
            today
        )
        assertEquals(listOf("aloe", "Zebra plant"), result.map { it.plantName })
    }
}