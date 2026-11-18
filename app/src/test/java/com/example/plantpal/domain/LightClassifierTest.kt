package com.example.plantpal.domain

import com.example.plantpal.data.LightNeed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LightClassifierTest {

    @Test
    fun darkCorner_isLow() {
        assertEquals(LightNeed.LOW, LightClassifier.classify(300f))
    }

    @Test
    fun zeroAndNegativeLux_areLow() {
        assertEquals(LightNeed.LOW, LightClassifier.classify(0f))
        assertEquals(LightNeed.LOW, LightClassifier.classify(-5f))
    }

    @Test
    fun justBelowMediumLimit_isLow() {
        assertEquals(LightNeed.LOW, LightClassifier.classify(LightClassifier.MEDIUM_MIN_LUX - 0.1f))
    }

    @Test
    fun atMediumLimit_isMedium() {
        assertEquals(LightNeed.MEDIUM, LightClassifier.classify(LightClassifier.MEDIUM_MIN_LUX))
    }

    @Test
    fun justBelowBrightLimit_isMedium() {
        assertEquals(LightNeed.MEDIUM, LightClassifier.classify(LightClassifier.BRIGHT_MIN_LUX - 0.1f))
    }

    @Test
    fun atBrightLimit_isBright() {
        assertEquals(LightNeed.BRIGHT, LightClassifier.classify(LightClassifier.BRIGHT_MIN_LUX))
    }

    @Test
    fun sunnyWindow_isBright() {
        assertEquals(LightNeed.BRIGHT, LightClassifier.classify(5000f))
    }

    @Test
    fun mediumPlantInDarkCorner_isTooDark() {
        assertEquals(LightVerdict.TOO_DARK, LightClassifier.verdict(LightNeed.MEDIUM, 300f))
    }

    @Test
    fun lowLightPlantInSunnyWindow_isTooBright() {
        assertEquals(LightVerdict.TOO_BRIGHT, LightClassifier.verdict(LightNeed.LOW, 5000f))
    }

    @Test
    fun matchingLevel_isGood() {
        assertEquals(LightVerdict.GOOD, LightClassifier.verdict(LightNeed.LOW, 300f))
        assertEquals(LightVerdict.GOOD, LightClassifier.verdict(LightNeed.MEDIUM, 1500f))
        assertEquals(LightVerdict.GOOD, LightClassifier.verdict(LightNeed.BRIGHT, 5000f))
    }

    @Test
    fun fits_isTrueOnlyForGood() {
        assertTrue(LightClassifier.fits(LightNeed.MEDIUM, 1500f))
        assertFalse(LightClassifier.fits(LightNeed.MEDIUM, 300f))
        assertFalse(LightClassifier.fits(LightNeed.MEDIUM, 5000f))
    }
}