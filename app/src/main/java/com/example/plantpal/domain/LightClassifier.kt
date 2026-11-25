package com.example.plantpal.domain

import com.example.plantpal.data.LightNeed

enum class LightVerdict { TOO_DARK, GOOD, TOO_BRIGHT }

/**
 * Turns a lux reading into LOW / MEDIUM / BRIGHT and compares it with a plant's need.
 * A spot uses the same three steps as a plant's light need, so LightNeed is reused.
 * The limits are starting values; tune them by measuring real spots at home.
 */
object LightClassifier {
    const val MEDIUM_MIN_LUX = 800f
    const val BRIGHT_MIN_LUX = 2700f

    /** Readings above this value all show at the right end of the gauge. */
    const val GAUGE_MAX_LUX = 10_000f

    fun classify(lux: Float): LightNeed = when {
        lux >= BRIGHT_MIN_LUX -> LightNeed.BRIGHT
        lux >= MEDIUM_MIN_LUX -> LightNeed.MEDIUM
        else -> LightNeed.LOW
    }

    fun verdict(need: LightNeed, lux: Float): LightVerdict {
        val spot = classify(lux)
        return when {
            spot.ordinal < need.ordinal -> LightVerdict.TOO_DARK
            spot.ordinal > need.ordinal -> LightVerdict.TOO_BRIGHT
            else -> LightVerdict.GOOD
        }
    }

    fun fits(need: LightNeed, lux: Float): Boolean = verdict(need, lux) == LightVerdict.GOOD

    /**
     * Position of a reading on the gauge, from 0.0 (left) to 1.0 (right).
     * The gauge has three equally wide parts (low, medium, bright), so each
     * part is stretched to one third of the bar.
     */
    fun gaugeFraction(lux: Float): Float {
        val value = lux.coerceIn(0f, GAUGE_MAX_LUX)
        val fraction = when {
            value < MEDIUM_MIN_LUX -> value / MEDIUM_MIN_LUX / 3f
            value < BRIGHT_MIN_LUX ->
                1f / 3f + (value - MEDIUM_MIN_LUX) / (BRIGHT_MIN_LUX - MEDIUM_MIN_LUX) / 3f
            else ->
                2f / 3f + (value - BRIGHT_MIN_LUX) / (GAUGE_MAX_LUX - BRIGHT_MIN_LUX) / 3f
        }
        return fraction.coerceIn(0f, 1f)
    }
}