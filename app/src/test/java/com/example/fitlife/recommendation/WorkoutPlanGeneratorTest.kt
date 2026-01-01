package com.example.fitlife.recommendation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutPlanGeneratorTest {
    private val generator = WorkoutPlanGenerator()

    @Test
    fun `generates 4 weeks and 7 days each week`() {
        val plan = generator.generate(
            RecommendationInput(
                goal = WorkoutGoal.FAT_LOSS,
                level = FitnessLevel.BEGINNER,
                availableEquipment = setOf(EquipmentType.NONE),
                timePerSessionMinutes = 45,
                daysPerWeek = 3,
                injuries = emptySet()
            )
        )

        assertEquals(4, plan.weeks.size)
        plan.weeks.forEach { week ->
            assertEquals(7, week.days.size)
        }
    }

    @Test
    fun `respects days per week`() {
        val daysPerWeek = 4
        val plan = generator.generate(
            RecommendationInput(
                goal = WorkoutGoal.MUSCLE_GAIN,
                level = FitnessLevel.INTERMEDIATE,
                availableEquipment = setOf(EquipmentType.DUMBBELLS),
                timePerSessionMinutes = 60,
                daysPerWeek = daysPerWeek,
                injuries = emptySet()
            )
        )

        val workoutDays = plan.weeks.first().days.count { it.type == PlanDayType.WORKOUT }
        assertEquals(daysPerWeek, workoutDays)
    }

    @Test
    fun `no equipment plan does not require equipment`() {
        val plan = generator.generate(
            RecommendationInput(
                goal = WorkoutGoal.MUSCLE_GAIN,
                level = FitnessLevel.BEGINNER,
                availableEquipment = setOf(EquipmentType.NONE),
                timePerSessionMinutes = 30,
                daysPerWeek = 2,
                injuries = emptySet()
            )
        )

        val allExercises = plan.weeks.first().days.flatMap { it.exercises }
        assertTrue(
            allExercises.all { ex ->
                ex.equipmentUsed.isEmpty() || ex.equipmentUsed == listOf(EquipmentType.NONE)
            }
        )
    }

    @Test
    fun `injury filtering avoids contraindicated movements when possible`() {
        val plan = generator.generate(
            RecommendationInput(
                goal = WorkoutGoal.FAT_LOSS,
                level = FitnessLevel.BEGINNER,
                availableEquipment = setOf(EquipmentType.NONE, EquipmentType.DUMBBELLS),
                timePerSessionMinutes = 45,
                daysPerWeek = 3,
                injuries = setOf(InjuryType.SHOULDER)
            )
        )

        val week1 = plan.weeks.first()
        val names = week1.days.flatMap { it.exercises }.map { it.name.lowercase() }

        // Not exhaustive, but catches accidental obvious overhead/shoulder-heavy picks.
        assertTrue(names.none { it.contains("overhead press") })
    }
}
