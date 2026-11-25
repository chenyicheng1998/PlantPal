package com.example.plantpal.ui.common

import com.example.plantpal.data.LightNeed
import com.example.plantpal.domain.LightVerdict

private fun LightNeed.word(): String = when (this) {
    LightNeed.LOW -> "low"
    LightNeed.MEDIUM -> "medium"
    LightNeed.BRIGHT -> "bright"
}

/** A sentence for the user: what the measured spot means for this plant. */
fun LightVerdict.message(plantName: String, need: LightNeed, spot: LightNeed): String = when (this) {
    LightVerdict.GOOD ->
        "Good spot for $plantName. It needs ${need.word()} light and this spot has ${spot.word()} light."
    LightVerdict.TOO_DARK ->
        "Too dark for $plantName. It needs ${need.word()} light but this spot has ${spot.word()} light. " +
                "Move it closer to a window."
    LightVerdict.TOO_BRIGHT ->
        "Too bright for $plantName. It needs ${need.word()} light but this spot has ${spot.word()} light. " +
                "Move it away from the window."
}