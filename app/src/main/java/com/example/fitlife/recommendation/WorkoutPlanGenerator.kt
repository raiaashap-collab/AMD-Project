package com.example.fitlife.recommendation

import java.util.UUID

/**
 * Generates a 4-week workout plan from a small ruleset and the [ExerciseLibrary].
 *
 * This generator is designed to be:
 * - deterministic enough to feel consistent for the same inputs
 * - resilient (fallback exercises) if the user has injuries or minimal equipment
 */
object WorkoutPlanGenerator {

    private val dayNames = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

    fun generate(input: RecommendationInput): WorkoutPlan {
        val equipment = normalizeEquipment(input.availableEquipment)
        val injuries = input.injuries - InjuryType.NONE

        val trainingDays = pickTrainingDays(input.daysPerWeek)
        val focuses = pickSessionFocuses(input.goal, input.daysPerWeek)

        val baseWeekDays = buildBaseWeekDays(
            goal = input.goal,
            level = input.level,
            equipment = equipment,
            injuries = injuries,
            timePerSessionMinutes = input.timePerSessionMinutes,
            trainingDays = trainingDays,
            focuses = focuses
        )

        val weeks = (1..4).map { weekNumber ->
            val progression = progressionNote(input.goal, weekNumber)
            val weekDays = baseWeekDays.map { day ->
                if (day.type == DayType.REST) return@map day

                val adjustedExercises = day.exercises.mapIndexed { idx, ex ->
                    adjustForWeek(
                        goal = input.goal,
                        level = input.level,
                        weekNumber = weekNumber,
                        exerciseIndexInDay = idx,
                        base = ex
                    )
                }

                day.copy(
                    exercises = adjustedExercises,
                    notes = day.notes + listOf(progression)
                )
            }

            PlanWeek(
                weekNumber = weekNumber,
                progressionNote = progression,
                days = weekDays
            )
        }

        val globalNotes = mutableListOf(
            "Warm up 5–8 min before each session and keep movements pain-free.",
            "If you have an injury flare-up, reduce range of motion and swap exercises.",
            "Stop a set with ~2 reps in reserve (RIR) for most sets; avoid failure as a default."
        )

        if (input.level == FitnessLevel.BEGINNER) {
            globalNotes += "Beginner tip: prioritize form. Add reps before adding sets or load."
        }

        if (equipment == setOf(EquipmentType.NONE)) {
            globalNotes += "No-equipment progression: slow tempo (3s down), add reps, then add sets."
        }

        return WorkoutPlan(
            id = UUID.randomUUID().toString(),
            createdAtEpochMs = System.currentTimeMillis(),
            goal = input.goal,
            level = input.level,
            daysPerWeek = input.daysPerWeek,
            timePerSessionMinutes = input.timePerSessionMinutes,
            equipment = equipment.toList().sortedBy { it.name },
            injuries = injuries.toList().sortedBy { it.name },
            weeks = weeks,
            globalNotes = globalNotes
        )
    }

    private fun normalizeEquipment(input: Set<EquipmentType>): Set<EquipmentType> {
        val out = input.toMutableSet()
        if (out.isEmpty()) out.add(EquipmentType.NONE)
        out.add(EquipmentType.NONE)

        // FULL_GYM implies access to dumbbells at minimum.
        if (EquipmentType.FULL_GYM in out) {
            out.add(EquipmentType.DUMBBELLS)
        }
        return out
    }

    private fun pickTrainingDays(daysPerWeek: Int): List<Int> {
        return when (daysPerWeek.coerceIn(2, 6)) {
            2 -> listOf(1, 4) // Mon, Thu
            3 -> listOf(1, 3, 5) // Mon, Wed, Fri
            4 -> listOf(1, 2, 4, 5) // Mon, Tue, Thu, Fri
            5 -> listOf(1, 2, 3, 5, 6) // Mon, Tue, Wed, Fri, Sat
            else -> listOf(1, 2, 3, 4, 5, 6) // Mon-Sat
        }
    }

    private fun pickSessionFocuses(goal: WorkoutGoal, daysPerWeek: Int): List<String> {
        val d = daysPerWeek.coerceIn(2, 6)
        return when (goal) {
            WorkoutGoal.MUSCLE_GAIN -> when (d) {
                2 -> listOf("Full Body A", "Full Body B")
                3 -> listOf("Full Body A", "Full Body B", "Full Body C")
                4 -> listOf("Upper A", "Lower A", "Upper B", "Lower B")
                5 -> listOf("Push", "Pull", "Legs", "Upper", "Lower")
                else -> listOf("Push", "Pull", "Legs", "Push", "Pull", "Legs")
            }
            WorkoutGoal.FAT_LOSS -> when (d) {
                2 -> listOf("Full Body Circuit", "Conditioning + Core")
                3 -> listOf("Full Body Circuit", "Strength + Cardio", "Full Body Circuit")
                4 -> listOf("Upper Circuit", "Lower Circuit", "HIIT + Core", "Full Body Circuit")
                5 -> listOf("Full Body Circuit", "Upper Circuit", "Lower Circuit", "HIIT + Core", "Full Body Circuit")
                else -> listOf("Circuit A", "Circuit B", "HIIT", "Circuit A", "Circuit B", "HIIT")
            }
        }
    }

    private fun buildBaseWeekDays(
        goal: WorkoutGoal,
        level: FitnessLevel,
        equipment: Set<EquipmentType>,
        injuries: Set<InjuryType>,
        timePerSessionMinutes: Int,
        trainingDays: List<Int>,
        focuses: List<String>
    ): List<PlanDay> {
        val baseWarmup = listOf(
            "2 min easy cardio or marching",
            "Hip + shoulder mobility (1 min)",
            "2 lighter warm-up sets for the first movement"
        )
        val baseCooldown = listOf(
            "Easy breathing (1 min)",
            "Light stretching (3–5 min)"
        )

        val restDayNotes = listOf(
            "Optional: 20–30 min walk",
            "Mobility work (5–10 min)"
        )

        val days = (0..6).map { dayIndex ->
            val dayName = dayNames.getOrElse(dayIndex) { "Day" }
            if (dayIndex !in trainingDays) {
                return@map PlanDay(
                    dayIndex = dayIndex,
                    dayName = dayName,
                    type = DayType.REST,
                    focus = "Rest",
                    estimatedMinutes = 0,
                    notes = restDayNotes
                )
            }

            val focus = focuses.getOrElse(trainingDays.indexOf(dayIndex)) { "Workout" }
            val patterns = patternsForFocus(goal, focus, timePerSessionMinutes)
            val exercises = patterns.map { pattern ->
                val template = pickExercise(pattern, equipment, injuries, level)
                toPlanExercise(goal, level, pattern, template)
            }

            PlanDay(
                dayIndex = dayIndex,
                dayName = dayName,
                type = DayType.WORKOUT,
                focus = focus,
                estimatedMinutes = timePerSessionMinutes,
                warmup = baseWarmup,
                exercises = exercises,
                cooldown = baseCooldown
            )
        }

        return days
    }

    private fun patternsForFocus(goal: WorkoutGoal, focus: String, timeMinutes: Int): List<MovementPattern> {
        val targetExercises = when {
            timeMinutes <= 25 -> 4
            timeMinutes <= 40 -> 5
            timeMinutes <= 55 -> 6
            else -> 7
        }

        val base = when (goal) {
            WorkoutGoal.MUSCLE_GAIN -> when {
                focus.startsWith("Upper") -> listOf(MovementPattern.PUSH, MovementPattern.PULL, MovementPattern.PUSH, MovementPattern.PULL, MovementPattern.CORE)
                focus.startsWith("Lower") -> listOf(MovementPattern.SQUAT, MovementPattern.HINGE, MovementPattern.SQUAT, MovementPattern.CORE)
                focus == "Push" -> listOf(MovementPattern.PUSH, MovementPattern.PUSH, MovementPattern.CORE)
                focus == "Pull" -> listOf(MovementPattern.PULL, MovementPattern.PULL, MovementPattern.CORE)
                focus == "Legs" -> listOf(MovementPattern.SQUAT, MovementPattern.HINGE, MovementPattern.SQUAT, MovementPattern.CORE)
                else -> listOf(MovementPattern.SQUAT, MovementPattern.HINGE, MovementPattern.PUSH, MovementPattern.PULL, MovementPattern.CORE)
            }
            WorkoutGoal.FAT_LOSS -> when {
                focus.contains("HIIT") -> listOf(MovementPattern.CARDIO, MovementPattern.SQUAT, MovementPattern.PUSH, MovementPattern.PULL, MovementPattern.CORE, MovementPattern.CARDIO)
                focus.contains("Core") -> listOf(MovementPattern.CORE, MovementPattern.CARDIO, MovementPattern.CORE, MovementPattern.SQUAT, MovementPattern.PULL)
                else -> listOf(MovementPattern.SQUAT, MovementPattern.PUSH, MovementPattern.PULL, MovementPattern.CORE, MovementPattern.CARDIO)
            }
        }

        // Expand pattern list to meet the target count
        val expanded = base.toMutableList()
        while (expanded.size < targetExercises) {
            expanded += when (goal) {
                WorkoutGoal.MUSCLE_GAIN -> MovementPattern.CORE
                WorkoutGoal.FAT_LOSS -> MovementPattern.CARDIO
            }
        }
        return expanded.take(targetExercises)
    }

    private fun pickExercise(
        pattern: MovementPattern,
        equipment: Set<EquipmentType>,
        injuries: Set<InjuryType>,
        level: FitnessLevel
    ): ExerciseTemplate {
        val candidates = ExerciseLibrary.templates
            .asSequence()
            .filter { it.pattern == pattern }
            .filter { t -> injuries.none { it in t.contraindicated } }
            .filter { t -> equipmentSatisfies(t.requiredEquipment, equipment) }
            .toList()

        val maxDifficulty = when (level) {
            FitnessLevel.BEGINNER -> 2
            FitnessLevel.INTERMEDIATE -> 3
            FitnessLevel.ADVANCED -> 3
        }

        val preferred = candidates
            .filter { it.difficulty <= maxDifficulty }
            .ifEmpty { candidates }

        return preferred
            .sortedWith(
                compareByDescending<ExerciseTemplate> {
                    // Prefer using the user's equipment when possible.
                    it.requiredEquipment.isNotEmpty() && it.requiredEquipment != setOf(EquipmentType.NONE)
                }.thenBy { it.difficulty }
            )
            .firstOrNull()
            // As a last resort, return something safe-ish
            ?: ExerciseTemplate(name = "Mobility / Stretching", pattern = pattern)
    }

    private fun equipmentSatisfies(required: Set<EquipmentType>, available: Set<EquipmentType>): Boolean {
        if (required.isEmpty()) return true
        if (required == setOf(EquipmentType.NONE)) return true
        return required.all { it in available || it == EquipmentType.NONE }
    }

    private fun toPlanExercise(
        goal: WorkoutGoal,
        level: FitnessLevel,
        pattern: MovementPattern,
        template: ExerciseTemplate
    ): PlanExercise {
        val baseSets = when (goal) {
            WorkoutGoal.MUSCLE_GAIN -> when (pattern) {
                MovementPattern.CORE, MovementPattern.CARDIO -> 2
                else -> when (level) {
                    FitnessLevel.BEGINNER -> 3
                    FitnessLevel.INTERMEDIATE -> 4
                    FitnessLevel.ADVANCED -> 4
                }
            }
            WorkoutGoal.FAT_LOSS -> when (level) {
                FitnessLevel.BEGINNER -> 3
                FitnessLevel.INTERMEDIATE -> 4
                FitnessLevel.ADVANCED -> 4
            }
        }

        val reps = when (goal) {
            WorkoutGoal.MUSCLE_GAIN -> when (pattern) {
                MovementPattern.CORE -> "30-45s"
                MovementPattern.CARDIO -> "30-45s"
                else -> "8-12"
            }
            WorkoutGoal.FAT_LOSS -> when (pattern) {
                MovementPattern.CORE -> "30-40s"
                MovementPattern.CARDIO -> "40s"
                else -> "12-15"
            }
        }

        val rest = when (goal) {
            WorkoutGoal.MUSCLE_GAIN -> when (pattern) {
                MovementPattern.SQUAT, MovementPattern.HINGE -> 90
                MovementPattern.PUSH, MovementPattern.PULL -> 75
                MovementPattern.CORE, MovementPattern.CARDIO -> 30
            }
            WorkoutGoal.FAT_LOSS -> when (pattern) {
                MovementPattern.CARDIO -> 20
                MovementPattern.CORE -> 20
                else -> 45
            }
        }

        val note = when (goal) {
            WorkoutGoal.MUSCLE_GAIN -> "Controlled tempo; stop ~2 reps before failure."
            WorkoutGoal.FAT_LOSS -> "Move briskly; keep technique clean."
        }

        return PlanExercise(
            name = template.name,
            sets = baseSets,
            reps = reps,
            restSeconds = rest,
            notes = note,
            pattern = pattern
        )
    }

    private fun progressionNote(goal: WorkoutGoal, weekNumber: Int): String {
        return when (goal) {
            WorkoutGoal.MUSCLE_GAIN -> when (weekNumber) {
                1 -> "Week 1: establish technique and baseline volume."
                2 -> "Week 2: add ~1 rep per set where you can."
                3 -> "Week 3: add 1 set for the first 2 main movements."
                else -> "Week 4: deload (reduce sets) and focus on perfect reps."
            }
            WorkoutGoal.FAT_LOSS -> when (weekNumber) {
                1 -> "Week 1: baseline effort."
                2 -> "Week 2: reduce rest by ~10s on most movements."
                3 -> "Week 3: add 1 round (set) per exercise if recovery is good."
                else -> "Week 4: deload (drop a round) and keep intensity moderate."
            }
        }
    }

    private fun adjustForWeek(
        goal: WorkoutGoal,
        level: FitnessLevel,
        weekNumber: Int,
        exerciseIndexInDay: Int,
        base: PlanExercise
    ): PlanExercise {
        // Default: no change
        var sets = base.sets
        var reps = base.reps
        var rest = base.restSeconds

        when (goal) {
            WorkoutGoal.MUSCLE_GAIN -> {
                when (weekNumber) {
                    2 -> reps = bumpRepsRange(reps, +1)
                    3 -> if (exerciseIndexInDay < 2 && base.pattern !in setOf(MovementPattern.CORE, MovementPattern.CARDIO)) {
                        sets = (sets + 1).coerceAtMost(6)
                    }
                    4 -> sets = (sets - 1).coerceAtLeast(2)
                }
            }
            WorkoutGoal.FAT_LOSS -> {
                when (weekNumber) {
                    2 -> rest = (rest - 10).coerceAtLeast(15)
                    3 -> sets = (sets + 1).coerceAtMost(6)
                    4 -> {
                        sets = (sets - 1).coerceAtLeast(2)
                        rest = base.restSeconds
                    }
                }
            }
        }

        // Beginner onboarding: keep week 1 intentionally lighter
        if (level == FitnessLevel.BEGINNER && weekNumber == 1) {
            sets = (sets - 1).coerceAtLeast(2)
        }

        return base.copy(sets = sets, reps = reps, restSeconds = rest)
    }

    private fun bumpRepsRange(reps: String, delta: Int): String {
        val parts = reps.split("-").map { it.trim() }
        if (parts.size != 2) {
            val asInt = parts.firstOrNull()?.filter { it.isDigit() }?.toIntOrNull()
            return if (asInt != null) (asInt + delta).toString() else reps
        }

        val a = parts[0].toIntOrNull()
        val b = parts[1].filter { it.isDigit() }.toIntOrNull()
        if (a == null || b == null) return reps
        return "${a + delta}-${b + delta}"
    }
}
