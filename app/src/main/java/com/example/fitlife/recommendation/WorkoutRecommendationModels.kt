package com.example.fitlife.recommendation

/**
 * Data models for the on-device workout recommendation feature.
 *
 * Notes:
 * - We keep reps as a String to support ranges ("8-12") and time-based work ("30s").
 * - The plan is generated as 4 distinct weeks to make progressive overload explicit.
 */

enum class WorkoutGoal {
    FAT_LOSS,
    MUSCLE_GAIN
}

enum class FitnessLevel {
    BEGINNER,
    INTERMEDIATE,
    ADVANCED
}

enum class EquipmentType {
    NONE,
    DUMBBELLS,
    RESISTANCE_BANDS,
    PULLUP_BAR,
    FULL_GYM
}

enum class InjuryType {
    NONE,
    KNEE,
    SHOULDER,
    LOWER_BACK,
    WRIST
}

enum class DayType {
    WORKOUT,
    REST
}

enum class MovementPattern {
    SQUAT,
    HINGE,
    PUSH,
    PULL,
    CORE,
    CARDIO
}

data class RecommendationInput(
    val goal: WorkoutGoal,
    val level: FitnessLevel,
    val availableEquipment: Set<EquipmentType>,
    val timePerSessionMinutes: Int,
    val daysPerWeek: Int,
    val injuries: Set<InjuryType>
)

data class PlanExercise(
    val name: String,
    val sets: Int,
    val reps: String,
    val restSeconds: Int,
    val notes: String = "",
    val pattern: MovementPattern? = null
)

data class PlanDay(
    val dayIndex: Int, // 0=Sun ... 6=Sat
    val dayName: String,
    val type: DayType,
    val focus: String = "",
    val estimatedMinutes: Int = 0,
    val warmup: List<String> = emptyList(),
    val exercises: List<PlanExercise> = emptyList(),
    val cooldown: List<String> = emptyList(),
    val notes: List<String> = emptyList()
)

data class PlanWeek(
    val weekNumber: Int,
    val progressionNote: String,
    val days: List<PlanDay>
)

data class WorkoutPlan(
    val id: String,
    val createdAtEpochMs: Long,
    val goal: WorkoutGoal,
    val level: FitnessLevel,
    val daysPerWeek: Int,
    val timePerSessionMinutes: Int,
    val equipment: List<EquipmentType>,
    val injuries: List<InjuryType>,
    val weeks: List<PlanWeek>,
    val globalNotes: List<String>
)
