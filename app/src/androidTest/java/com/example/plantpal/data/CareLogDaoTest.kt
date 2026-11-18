package com.example.plantpal.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class CareLogDaoTest {

    private lateinit var database: PlantDatabase
    private lateinit var plantDao: PlantDao
    private lateinit var careLogDao: CareLogDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, PlantDatabase::class.java).build()
        plantDao = database.plantDao()
        careLogDao = database.careLogDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    private suspend fun insertPlant(name: String): Long = plantDao.insert(
        Plant(
            name = name,
            wateringIntervalDays = 7,
            lightNeed = LightNeed.MEDIUM,
            createdDate = LocalDate.of(2026, 11, 1)
        )
    )

    @Test
    fun insertedLog_isLinkedToItsPlant() = runBlocking<Unit> {
        val plantId = insertPlant("Basil")
        careLogDao.insert(CareLog(plantId = plantId, type = CareType.WATER, date = LocalDate.of(2026, 11, 10)))

        val result = careLogDao.observePlantsWithLogs().first()

        assertEquals(1, result.size)
        assertEquals(1, result[0].careLogs.size)
        assertEquals(CareType.WATER, result[0].careLogs[0].type)
        // Checks that the LocalDate TypeConverter works for logs too.
        assertEquals(LocalDate.of(2026, 11, 10), result[0].careLogs[0].date)
    }

    @Test
    fun logsOfOnePlant_doNotAppearUnderAnotherPlant() = runBlocking<Unit> {
        val basil = insertPlant("Basil")
        val mint = insertPlant("Mint")
        careLogDao.insert(CareLog(plantId = basil, type = CareType.WATER, date = LocalDate.of(2026, 11, 10)))

        val result = careLogDao.observePlantsWithLogs().first()

        assertEquals(1, result.first { it.plant.id == basil }.careLogs.size)
        assertTrue(result.first { it.plant.id == mint }.careLogs.isEmpty())
    }

    @Test
    fun deletingPlant_deletesItsLogs() = runBlocking<Unit> {
        val plantId = insertPlant("Basil")
        careLogDao.insert(CareLog(plantId = plantId, type = CareType.WATER, date = LocalDate.of(2026, 11, 10)))

        plantDao.delete(plantDao.getById(plantId)!!)

        assertTrue(careLogDao.observeForPlant(plantId).first().isEmpty())
    }
}