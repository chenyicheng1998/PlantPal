package com.example.plantpal.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SymptomGuideTest {

    @Test
    fun everySymptom_hasExactlyOneGuideEntry() {
        Symptom.entries.forEach { symptom ->
            assertEquals(1, SymptomGuide.all.count { it.symptom == symptom })
        }
    }

    @Test
    fun infoFor_returnsTheMatchingEntry() {
        assertEquals(Symptom.DROOPING, SymptomGuide.infoFor(Symptom.DROOPING).symptom)
    }

    @Test
    fun everyEntry_hasAtLeastTwoCausesWithFixes() {
        SymptomGuide.all.forEach { info ->
            assertTrue("${info.symptom} needs 2+ causes", info.causes.size >= 2)
            info.causes.forEach { cause ->
                assertTrue(cause.cause.isNotBlank())
                assertTrue(cause.fix.isNotBlank())
            }
        }
    }

    @Test
    fun everyEntry_hasTitleAndSummary_andTitlesAreUnique() {
        SymptomGuide.all.forEach { info ->
            assertTrue(info.title.isNotBlank())
            assertTrue(info.summary.isNotBlank())
        }
        assertEquals(SymptomGuide.all.size, SymptomGuide.all.map { it.title }.toSet().size)
    }

    @Test
    fun guide_coversWateringAndLightCauses() {
        val kinds = SymptomGuide.all.flatMap { it.causes }.map { it.kind }.toSet()
        assertTrue(CauseKind.WATERING in kinds)
        assertTrue(CauseKind.LIGHT in kinds)
    }
}