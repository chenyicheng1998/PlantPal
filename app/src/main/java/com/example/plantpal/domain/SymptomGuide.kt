package com.example.plantpal.domain

enum class Symptom { BROWN_TIPS, YELLOW_LEAVES, DROOPING, SPOTS }

/** Which part of plant care a cause is about. */
enum class CauseKind { WATERING, FERTILIZING, LIGHT, OTHER }

/** Is the cause "too little" or "too much" of its kind? Used with the care history. */
enum class Direction { TOO_LITTLE, TOO_MUCH, NONE }

data class SymptomCause(
    val kind: CauseKind,
    val cause: String,
    val fix: String,
    val direction: Direction = Direction.NONE
)

data class SymptomInfo(
    val symptom: Symptom,
    val title: String,
    val summary: String,
    val causes: List<SymptomCause>
)

/** Local guide for common plant problems. Works offline and is not a professional diagnosis. */
object SymptomGuide {

    val all: List<SymptomInfo> = listOf(
        SymptomInfo(
            symptom = Symptom.BROWN_TIPS,
            title = "Brown leaf tips",
            summary = "The ends of the leaves turn brown and dry.",
            causes = listOf(
                SymptomCause(
                    CauseKind.WATERING,
                    "The soil dries out completely between waterings.",
                    "Water earlier: when the top 2-3 cm of soil is dry, water thoroughly.",
                    Direction.TOO_LITTLE
                ),
                SymptomCause(
                    CauseKind.OTHER,
                    "The air is too dry, for example near a radiator in winter.",
                    "Move the plant away from heaters and put it on a tray with wet pebbles."
                ),
                SymptomCause(
                    CauseKind.FERTILIZING,
                    "Fertilizer salts have built up in the soil.",
                    "Flush the soil with plain water and fertilize less often.",
                    Direction.TOO_MUCH
                )
            )
        ),
        SymptomInfo(
            symptom = Symptom.YELLOW_LEAVES,
            title = "Yellow leaves",
            summary = "Leaves turn pale or yellow, often the lower ones first.",
            causes = listOf(
                SymptomCause(
                    CauseKind.WATERING,
                    "Too much water: the roots cannot get enough air.",
                    "Let the soil dry out, check the drainage holes and water less often.",
                    Direction.TOO_MUCH
                ),
                SymptomCause(
                    CauseKind.LIGHT,
                    "Too little light.",
                    "Move the plant closer to a window.",
                    Direction.TOO_LITTLE
                ),
                SymptomCause(
                    CauseKind.FERTILIZING,
                    "Not enough nutrients, especially in the growing season.",
                    "Fertilize on schedule with a diluted plant fertilizer.",
                    Direction.TOO_LITTLE
                )
            )
        ),
        SymptomInfo(
            symptom = Symptom.DROOPING,
            title = "Drooping plant",
            summary = "Stems and leaves hang down and look tired.",
            causes = listOf(
                SymptomCause(
                    CauseKind.WATERING,
                    "The soil is dry and the plant is thirsty.",
                    "Water thoroughly. The plant should recover within hours.",
                    Direction.TOO_LITTLE
                ),
                SymptomCause(
                    CauseKind.WATERING,
                    "The soil is wet and the roots are rotting.",
                    "Check the roots, repot into fresh soil and water less.",
                    Direction.TOO_MUCH
                ),
                SymptomCause(
                    CauseKind.LIGHT,
                    "Too much hot, direct sun.",
                    "Move the plant out of the midday sun.",
                    Direction.TOO_MUCH
                )
            )
        ),
        SymptomInfo(
            symptom = Symptom.SPOTS,
            title = "Spots on leaves",
            summary = "Brown, black or pale spots appear on the leaves.",
            causes = listOf(
                SymptomCause(
                    CauseKind.LIGHT,
                    "Sunburn from strong direct sun.",
                    "Move the plant to a spot with bright but indirect light.",
                    Direction.TOO_MUCH
                ),
                SymptomCause(
                    CauseKind.WATERING,
                    "Water staying on the leaves can cause fungal spots.",
                    "Water the soil, not the leaves. Remove damaged leaves and give the plant fresh air."
                ),
                SymptomCause(
                    CauseKind.OTHER,
                    "Pests such as spider mites or scale insects.",
                    "Check the underside of the leaves, wipe them with a damp cloth and keep the plant apart from others."
                )
            )
        )
    )

    fun infoFor(symptom: Symptom): SymptomInfo = all.first { it.symptom == symptom }
}