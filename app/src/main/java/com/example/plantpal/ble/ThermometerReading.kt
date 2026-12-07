package com.example.plantpal.ble

data class ThermometerReading(
    val temperatureC: Double,
    val humidityPercent: Int,
    val batteryMillivolts: Int
)

object ThermometerParser {

    /**
     * Notification of characteristic ebe0ccc1 (5 bytes):
     * temperature (int16, little endian, 0.01 °C), humidity (uint8, %), battery (uint16, little endian, mV).
     */
    fun parse(bytes: ByteArray): ThermometerReading? {
        if (bytes.size < 5) return null
        val rawTemperature = ((bytes[1].toInt() shl 8) or (bytes[0].toInt() and 0xFF)).toShort()
        val humidity = bytes[2].toInt() and 0xFF
        val battery = ((bytes[4].toInt() and 0xFF) shl 8) or (bytes[3].toInt() and 0xFF)
        return ThermometerReading(
            temperatureC = rawTemperature / 100.0,
            humidityPercent = humidity,
            batteryMillivolts = battery
        )
    }
}