package com.example.plantpal.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import java.time.LocalDate

/** The kind of care a log entry records. FERTILIZE is used from Sprint 3. */
enum class CareType { WATER, FERTILIZE }

/**
 * One care event for a plant (one plant has many logs).
 * Deleting a plant deletes its logs too (CASCADE).
 */
@Entity(
    tableName = "care_logs",
    foreignKeys = [
        ForeignKey(
            entity = Plant::class,
            parentColumns = ["id"],
            childColumns = ["plantId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("plantId")]
)
data class CareLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val plantId: Long,
    val type: CareType,
    val date: LocalDate
)

/** A plant together with all of its care logs (one-to-many). */
data class PlantWithCareLogs(
    @Embedded val plant: Plant,
    @Relation(parentColumn = "id", entityColumn = "plantId")
    val careLogs: List<CareLog>
)