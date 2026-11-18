package com.example.plantpal.data

import android.content.Context
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/** The only place the rest of the app talks to when it needs plant data. */
class PlantRepository(
    private val plantDao: PlantDao,
    private val careLogDao: CareLogDao
) {

    val plants: Flow<List<Plant>> = plantDao.observeAll()
    val plantsWithLogs: Flow<List<PlantWithCareLogs>> = careLogDao.observePlantsWithLogs()

    suspend fun getPlant(id: Long): Plant? = plantDao.getById(id)

    suspend fun addPlant(plant: Plant): Long = plantDao.insert(plant)

    suspend fun updatePlant(plant: Plant) = plantDao.update(plant)

    suspend fun deletePlant(plant: Plant) = plantDao.delete(plant)

    fun observeCareLogs(plantId: Long): Flow<List<CareLog>> = careLogDao.observeForPlant(plantId)

    suspend fun logCare(plantId: Long, type: CareType, date: LocalDate = LocalDate.now()): Long =
        careLogDao.insert(CareLog(plantId = plantId, type = type, date = date))

    companion object {
        fun create(context: Context): PlantRepository {
            val database = PlantDatabase.getInstance(context)
            return PlantRepository(database.plantDao(), database.careLogDao())
        }
    }
}