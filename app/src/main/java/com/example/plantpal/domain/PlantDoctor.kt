package com.example.plantpal.domain

import com.example.plantpal.data.CareLog
import com.example.plantpal.data.CareType
import com.example.plantpal.data.Plant
import java.time.LocalDate

/** What the care history says about one plant. */
data class CareFacts(
    val waterDaysOverdue: Int,
    val fertilizeDaysOverdue: Int,
    val waterIntervalDays: Int,
    val fertilizeIntervalDays: Int,
    /** Average days between the last few waterings, or null with fewer than two entries. */
    val averageWaterGapDays: Int?,
    val averageFertilizeGapDays: Int?
) {
    val wateredTooOften: Boolean
        get() = isTooOften(averageWaterGapDays, waterIntervalDays)
    val fertilizedTooOften: Boolean
        get() = isTooOften(averageFertilizeGapDays, fertilizeIntervalDays)

    // "Too often" = the average gap is shorter than 60% of the planned interval.
    private fun isTooOften(gap: Int?, interval: Int): Boolean = gap != null && gap * 5 < interval * 3
}

/** One possible cause with a score. Score 3 = supported by the care history ("likely"). */
data class DiagnosedCause(
    val source: SymptomCause,
    val score: Int,
    val evidence: String?
) {
    val isLikely: Boolean get() = score >= 3
}

data class SymptomDiagnosis(
    val info: SymptomInfo,
    val causes: List<DiagnosedCause>
)

object PlantDoctor {

    fun careFacts(plant: Plant, logs: List<CareLog>, today: LocalDate): CareFacts {
        val water = CareCalculator.statusFor(
            type = CareType.WATER,
            createdDate = plant.createdDate,
            intervalDays = plant.wateringIntervalDays,
            logs = logs,
            today = today
        )
        val fertilize = CareCalculator.statusFor(
            type = CareType.FERTILIZE,
            createdDate = plant.createdDate,
            intervalDays = plant.fertilizingIntervalDays,
            logs = logs,
            today = today
        )
        return CareFacts(
            waterDaysOverdue = maxOf(0, -water.daysLeft),
            fertilizeDaysOverdue = maxOf(0, -fertilize.daysLeft),
            waterIntervalDays = plant.wateringIntervalDays,
            fertilizeIntervalDays = plant.fertilizingIntervalDays,
            averageWaterGapDays = averageGapDays(logs, CareType.WATER),
            averageFertilizeGapDays = averageGapDays(logs, CareType.FERTILIZE)
        )
    }

    /** For each selected symptom: its causes, the best supported ones first. */
    fun diagnose(symptoms: Set<Symptom>, facts: CareFacts): List<SymptomDiagnosis> =
        SymptomGuide.all
            .filter { it.symptom in symptoms }
            .map { info ->
                SymptomDiagnosis(
                    info = info,
                    // sortedByDescending is stable: causes with the same score keep the guide's order.
                    causes = info.causes.map { scoreCause(it, facts) }.sortedByDescending { it.score }
                )
            }

    private fun scoreCause(cause: SymptomCause, facts: CareFacts): DiagnosedCause {
        val result: Pair<Int, String?> = when (cause.kind) {
            CauseKind.WATERING -> judge(
                activity = "Watering",
                doneWord = "watered",
                direction = cause.direction,
                daysOverdue = facts.waterDaysOverdue,
                tooOften = facts.wateredTooOften,
                averageGap = facts.averageWaterGapDays,
                interval = facts.waterIntervalDays
            )
            CauseKind.FERTILIZING -> judge(
                activity = "Fertilizing",
                doneWord = "fertilized",
                direction = cause.direction,
                daysOverdue = facts.fertilizeDaysOverdue,
                tooOften = facts.fertilizedTooOften,
                averageGap = facts.averageFertilizeGapDays,
                interval = facts.fertilizeIntervalDays
            )
            // Light and other causes cannot be checked with the care history.
            else -> 1 to null
        }
        return DiagnosedCause(cause, result.first, result.second)
    }

    private fun judge(
        activity: String,
        doneWord: String,
        direction: Direction,
        daysOverdue: Int,
        tooOften: Boolean,
        averageGap: Int?,
        interval: Int
    ): Pair<Int, String?> = when (direction) {
        Direction.TOO_LITTLE ->
            if (daysOverdue > 0) {
                3 to "$activity is $daysOverdue ${dayWord(daysOverdue)} overdue."
            } else {
                0 to "$activity is on schedule, so this is less likely."
            }

        Direction.TOO_MUCH -> when {
            tooOften -> {
                val gap = averageGap ?: 0
                3 to "You $doneWord about every $gap ${dayWord(gap)}, but the plan is every $interval ${dayWord(interval)}."
            }
            daysOverdue > 0 -> 0 to "$activity is overdue, so this is less likely."
            else -> 1 to null
        }

        Direction.NONE -> 1 to null
    }

    private fun averageGapDays(logs: List<CareLog>, type: CareType): Int? {
        val days = logs
            .filter { it.type == type }
            .map { it.date.toEpochDay() }
            .distinct()
            .sorted()
            .takeLast(5)
        if (days.size < 2) return null
        val gaps = days.zipWithNext { a, b -> b - a }
        return (gaps.sum() / gaps.size).toInt()
    }

    private fun dayWord(days: Int): String = if (days == 1) "day" else "days"
}