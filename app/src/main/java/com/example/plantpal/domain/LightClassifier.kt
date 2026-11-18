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
}