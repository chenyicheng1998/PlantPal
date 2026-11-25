package com.example.plantpal.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlantExtraFieldsTest {

    private lateinit var database: PlantDatabase
    private lateinit var dao: PlantDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, PlantDatabase::class.java).build()
        dao = database.plantDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun newPlant_hasDefaultFertilizingIntervalAndNoPhoto() = runBlocking<Unit> {
        val id = dao.insert(Plant(name = "Basil", wateringIntervalDays = 7, lightNeed = LightNeed.MEDIUM))

        val saved = dao.getById(id)

        assertEquals(30, saved?.fertilizingIntervalDays)
        assertNull(saved?.photoPath)
    }

    @Test
    fun fertilizingIntervalAndPhotoPath_areSavedAndReadBack() = runBlocking<Unit> {
        val id = dao.insert(
            Plant(
                name = "Mint",
                wateringIntervalDays = 3,
                lightNeed = LightNeed.LOW,
                fertilizingIntervalDays = 14,
                photoPath = "/data/user/0/com.example.plantpal/files/photos/plant_1.jpg"
            )
        )

        val saved = dao.getById(id)

        assertEquals(14, saved?.fertilizingIntervalDays)
        assertEquals("/data/user/0/com.example.plantpal/files/photos/plant_1.jpg", saved?.photoPath)
    }
}