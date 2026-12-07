package com.example.plantpal.ble

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ThermometerParserTest {

    @Test
    fun realSample1_isParsed() {
        val reading = ThermometerParser.parse(byteArrayOf(0x52, 0x0B, 0x21, 0x5A, 0x0A))
        assertNotNull(reading)
        assertEquals(28.98, reading!!.temperatureC, 0.001)
        assertEquals(33, reading.humidityPercent)
        assertEquals(2650, reading.batteryMillivolts)
    }

    @Test
    fun realSample2_isParsed() {
        val reading = ThermometerParser.parse(byteArrayOf(0x53, 0x0B, 0x21, 0x4C, 0x0A))
        assertEquals(28.99, reading!!.temperatureC, 0.001)
        assertEquals(2636, reading.batteryMillivolts)
    }

    @Test
    fun negativeTemperature_isParsed() {
        val reading = ThermometerParser.parse(
            byteArrayOf(0x9C.toByte(), 0xFF.toByte(), 0x30, 0x00, 0x0B)
        )
        assertEquals(-1.0, reading!!.temperatureC, 0.001)
        assertEquals(48, reading.humidityPercent)
    }

    @Test
    fun tooShortData_returnsNull() {
        assertNull(ThermometerParser.parse(byteArrayOf(0x52, 0x0B, 0x21)))
        assertNull(ThermometerParser.parse(byteArrayOf()))
    }
}