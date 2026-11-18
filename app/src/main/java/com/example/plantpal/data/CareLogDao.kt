package com.example.plantpal.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface CareLogDao {

    @Transaction
    @Query("SELECT * FROM plants ORDER BY name COLLATE NOCASE ASC")
    fun observePlantsWithLogs(): Flow<List<PlantWithCareLogs>>

    @Query("SELECT * FROM care_logs WHERE plantId = :plantId ORDER BY date DESC, id DESC")
    fun observeForPlant(plantId: Long): Flow<List<CareLog>>

    @Insert
    suspend fun insert(log: CareLog): Long
}