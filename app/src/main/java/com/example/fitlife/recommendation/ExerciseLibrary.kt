package com.example.fitlife.recommendation

/**
 * A small curated exercise library used by [WorkoutPlanGenerator].
 *
 * This is intentionally "opinionated" and compact so it works offline and
 * doesn't require shipping a large dataset.
 */

data class ExerciseTemplate(
    val name: String,
    val pattern: MovementPattern,
    val requiredEquipment: Set<EquipmentType> = emptySet(),
    val contraindicated: Set<InjuryType> = emptySet(),
    val difficulty: Int = 1, // 1=easy ... 3=hard
    val tags: Set<String> = emptySet()
)

object ExerciseLibrary {
    /**
     * Minimal set that covers common movement patterns.
     * Add new templates here (and keep contraindications accurate).
     */
    val templates: List<ExerciseTemplate> = listOf(
        // --- SQUAT ---
        ExerciseTemplate(
            name = "Bodyweight Squat",
            pattern = MovementPattern.SQUAT,
            requiredEquipment = setOf(EquipmentType.NONE),
            contraindicated = setOf(InjuryType.KNEE),
            difficulty = 1
        ),
        ExerciseTemplate(
            name = "Goblet Squat",
            pattern = MovementPattern.SQUAT,
            requiredEquipment = setOf(EquipmentType.DUMBBELLS),
            contraindicated = setOf(InjuryType.KNEE),
            difficulty = 2
        ),
        ExerciseTemplate(
            name = "Leg Press",
            pattern = MovementPattern.SQUAT,
            requiredEquipment = setOf(EquipmentType.FULL_GYM),
            contraindicated = setOf(InjuryType.KNEE),
            difficulty = 2
        ),

        // --- HINGE ---
        ExerciseTemplate(
            name = "Glute Bridge",
            pattern = MovementPattern.HINGE,
            requiredEquipment = setOf(EquipmentType.NONE),
            contraindicated = emptySet(),
            difficulty = 1
        ),
        ExerciseTemplate(
            name = "Dumbbell Romanian Deadlift",
            pattern = MovementPattern.HINGE,
            requiredEquipment = setOf(EquipmentType.DUMBBELLS),
            contraindicated = setOf(InjuryType.LOWER_BACK),
            difficulty = 2
        ),
        ExerciseTemplate(
            name = "Hip Hinge (Band Pull-Through)",
            pattern = MovementPattern.HINGE,
            requiredEquipment = setOf(EquipmentType.RESISTANCE_BANDS),
            contraindicated = setOf(InjuryType.LOWER_BACK),
            difficulty = 1
        ),
        ExerciseTemplate(
            name = "Romanian Deadlift (Barbell)",
            pattern = MovementPattern.HINGE,
            requiredEquipment = setOf(EquipmentType.FULL_GYM),
            contraindicated = setOf(InjuryType.LOWER_BACK),
            difficulty = 3
        ),

        // --- PUSH ---
        ExerciseTemplate(
            name = "Incline Push-Up",
            pattern = MovementPattern.PUSH,
            requiredEquipment = setOf(EquipmentType.NONE),
            contraindicated = setOf(InjuryType.SHOULDER, InjuryType.WRIST),
            difficulty = 1
        ),
        ExerciseTemplate(
            name = "Push-Up",
            pattern = MovementPattern.PUSH,
            requiredEquipment = setOf(EquipmentType.NONE),
            contraindicated = setOf(InjuryType.SHOULDER, InjuryType.WRIST),
            difficulty = 2
        ),
        ExerciseTemplate(
            name = "Dumbbell Bench Press",
            pattern = MovementPattern.PUSH,
            requiredEquipment = setOf(EquipmentType.DUMBBELLS),
            contraindicated = setOf(InjuryType.SHOULDER),
            difficulty = 2
        ),
        ExerciseTemplate(
            name = "Band Chest Press",
            pattern = MovementPattern.PUSH,
            requiredEquipment = setOf(EquipmentType.RESISTANCE_BANDS),
            contraindicated = setOf(InjuryType.SHOULDER),
            difficulty = 1
        ),
        ExerciseTemplate(
            name = "Machine Chest Press",
            pattern = MovementPattern.PUSH,
            requiredEquipment = setOf(EquipmentType.FULL_GYM),
            contraindicated = setOf(InjuryType.SHOULDER),
            difficulty = 2
        ),

        // --- PULL ---
        ExerciseTemplate(
            name = "Table/Inverted Row",
            pattern = MovementPattern.PULL,
            requiredEquipment = setOf(EquipmentType.NONE),
            contraindicated = setOf(InjuryType.SHOULDER),
            difficulty = 2
        ),
        ExerciseTemplate(
            name = "Band Row",
            pattern = MovementPattern.PULL,
            requiredEquipment = setOf(EquipmentType.RESISTANCE_BANDS),
            contraindicated = setOf(InjuryType.SHOULDER),
            difficulty = 1
        ),
        ExerciseTemplate(
            name = "Dumbbell Row",
            pattern = MovementPattern.PULL,
            requiredEquipment = setOf(EquipmentType.DUMBBELLS),
            contraindicated = setOf(InjuryType.LOWER_BACK, InjuryType.SHOULDER),
            difficulty = 2
        ),
        ExerciseTemplate(
            name = "Pull-Up / Assisted Pull-Up",
            pattern = MovementPattern.PULL,
            requiredEquipment = setOf(EquipmentType.PULLUP_BAR),
            contraindicated = setOf(InjuryType.SHOULDER),
            difficulty = 3
        ),
        ExerciseTemplate(
            name = "Lat Pulldown",
            pattern = MovementPattern.PULL,
            requiredEquipment = setOf(EquipmentType.FULL_GYM),
            contraindicated = setOf(InjuryType.SHOULDER),
            difficulty = 2
        ),

        // --- CORE ---
        ExerciseTemplate(
            name = "Dead Bug",
            pattern = MovementPattern.CORE,
            requiredEquipment = setOf(EquipmentType.NONE),
            contraindicated = setOf(InjuryType.LOWER_BACK),
            difficulty = 1
        ),
        ExerciseTemplate(
            name = "Front Plank",
            pattern = MovementPattern.CORE,
            requiredEquipment = setOf(EquipmentType.NONE),
            contraindicated = setOf(InjuryType.SHOULDER, InjuryType.WRIST),
            difficulty = 1
        ),
        ExerciseTemplate(
            name = "Side Plank",
            pattern = MovementPattern.CORE,
            requiredEquipment = setOf(EquipmentType.NONE),
            contraindicated = setOf(InjuryType.SHOULDER),
            difficulty = 2
        ),

        // --- CARDIO / CONDITIONING ---
        ExerciseTemplate(
            name = "Jumping Jacks",
            pattern = MovementPattern.CARDIO,
            requiredEquipment = setOf(EquipmentType.NONE),
            contraindicated = setOf(InjuryType.KNEE),
            difficulty = 1
        ),
        ExerciseTemplate(
            name = "Mountain Climbers",
            pattern = MovementPattern.CARDIO,
            requiredEquipment = setOf(EquipmentType.NONE),
            contraindicated = setOf(InjuryType.WRIST, InjuryType.SHOULDER),
            difficulty = 2
        ),
        ExerciseTemplate(
            name = "Low-Impact March (in place)",
            pattern = MovementPattern.CARDIO,
            requiredEquipment = setOf(EquipmentType.NONE),
            contraindicated = emptySet(),
            difficulty = 1
        )
    )
}
