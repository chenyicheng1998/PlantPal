package com.example.plantpal.domain

import com.example.plantpal.data.CareLog
import com.example.plantpal.data.CareType
import com.example.plantpal.data.LightNeed
import com.example.plantpal.data.Plant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PlantDoctorTest {

    private fun plant(created: LocalDate) = Plant(
        id = 1,
        name = "Mint",
        wateringIntervalDays = 7,
        lightNeed = LightNeed.MEDIUM,
        createdDate = created,
        fertilizingIntervalDays = 30
    )

    private fun water(date: LocalDate) = CareLog(plantId = 1, type = CareType.WATER, date = date)

    @Test
    fun overdueWatering_makesDryCauseTheMostLikely() {
        val facts = PlantDoctor.careFacts(plant(LocalDate.of(2026, 11, 1)), emptyList(), LocalDate.of(2026, 12, 7))

        val causes = PlantDoctor.diagnose(setOf(Symptom.BROWN_TIPS), facts).single().causes

        assertEquals(CauseKind.WATERING, causes[0].source.kind)
        assertEquals(3, causes[0].score)
        assertTrue(causes[0].evidence!!.contains("29"))
    }

    @Test
    fun frequentWatering_makesOverwateringTheMostLikely() {
        val logs = listOf(
            water(LocalDate.of(2026, 12, 1)),
            water(LocalDate.of(2026, 12, 3)),
            water(LocalDate.of(2026, 12, 5))
        )
        val facts = PlantDoctor.careFacts(plant(LocalDate.of(2026, 11, 20)), logs, LocalDate.of(2026, 12, 6))

        val causes = PlantDoctor.diagnose(setOf(Symptom.YELLOW_LEAVES), facts).single().causes

        assertEquals(Direction.TOO_MUCH, causes[0].source.direction)
        assertEquals(CauseKind.WATERING, causes[0].source.kind)
        assertEquals(3, causes[0].score)
        assertTrue(causes[0].evidence!!.contains("every 2"))
    }

    @Test
    fun wateringOnSchedule_hasNoLikelyCause_andDryCauseScoresZero() {
        val logs = listOf(
            water(LocalDate.of(2026, 11, 23)),
            water(LocalDate.of(2026, 11, 30)),
            water(LocalDate.of(2026, 12, 7))
        )
        val facts = PlantDoctor.careFacts(plant(LocalDate.of(2026, 11, 1)), logs, LocalDate.of(2026, 12, 7))

        val causes = PlantDoctor.diagnose(setOf(Symptom.DROOPING), facts).single().causes

        assertTrue(causes.none { it.isLikely })
        val dry = causes.first { it.source.kind == CauseKind.WATERING && it.source.direction == Direction.TOO_LITTLE }
        assertEquals(0, dry.score)
    }

    @Test
    fun noSymptomsSelected_givesNoDiagnosis() {
        val facts = PlantDoctor.careFacts(plant(LocalDate.of(2026, 12, 1)), emptyList(), LocalDate.of(2026, 12, 2))
        assertTrue(PlantDoctor.diagnose(emptySet(), facts).isEmpty())
    }

    @Test
    fun singleWateringLog_hasNoAverageGap() {
        val facts = PlantDoctor.careFacts(
            plant(LocalDate.of(2026, 12, 1)),
            listOf(water(LocalDate.of(2026, 12, 3))),
            LocalDate.of(2026, 12, 4)
        )
        assertNull(facts.averageWaterGapDays)
        assertEquals(0, facts.waterDaysOverdue)
    }

    @Test
    fun averageGap_usesTheDaysBetweenWaterings() {
        val logs = listOf(
            water(LocalDate.of(2026, 12, 1)),
            water(LocalDate.of(2026, 12, 4)),
            water(LocalDate.of(2026, 12, 10))
        )
        val facts = PlantDoctor.careFacts(plant(LocalDate.of(2026, 11, 1)), logs, LocalDate.of(2026, 12, 10))
        assertEquals(4, facts.averageWaterGapDays) // gaps 3 and 6 -> 9 / 2
    }
}