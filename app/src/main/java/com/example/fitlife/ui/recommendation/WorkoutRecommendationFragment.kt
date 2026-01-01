package com.example.fitlife.ui.recommendation

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.fitlife.FitLifeApplication
import com.example.fitlife.R
import com.example.fitlife.data.model.Exercise
import com.example.fitlife.data.model.WorkoutRoutine
import com.example.fitlife.databinding.FragmentWorkoutRecommendationBinding
import com.example.fitlife.recommendation.EquipmentType
import com.example.fitlife.recommendation.FitnessLevel
import com.example.fitlife.recommendation.InjuryType
import com.example.fitlife.recommendation.RecommendationInput
import com.example.fitlife.recommendation.WorkoutGoal
import com.example.fitlife.recommendation.WorkoutPlan
import com.example.fitlife.recommendation.WorkoutPlanGenerator
import com.example.fitlife.recommendation.WorkoutPlanJson
import com.example.fitlife.utils.SessionManager
import kotlinx.coroutines.launch

class WorkoutRecommendationFragment : Fragment() {

    private var _binding: FragmentWorkoutRecommendationBinding? = null
    private val binding get() = _binding!!

    private lateinit var sessionManager: SessionManager
    private lateinit var adapter: PlanDayAdapter

    private var currentPlan: WorkoutPlan? = null
    private var selectedWeekIndex: Int = 0 // 0-based

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentWorkoutRecommendationBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        sessionManager = SessionManager(requireContext())
        adapter = PlanDayAdapter(requireContext())

        binding.rvPlanDays.layoutManager = LinearLayoutManager(requireContext())
        binding.rvPlanDays.adapter = adapter

        updateDaysLabel(binding.sliderDays.value.toInt())
        updateTimeLabel(binding.sliderTime.value.toInt())

        binding.sliderDays.addOnChangeListener { _, value, _ ->
            updateDaysLabel(value.toInt())
        }
        binding.sliderTime.addOnChangeListener { _, value, _ ->
            updateTimeLabel(value.toInt())
        }

        setupExclusiveChip(binding.chipEqNone) {
            // If "None" is selected, clear the other equipment
            binding.chipEqDumbbells.isChecked = false
            binding.chipEqBands.isChecked = false
            binding.chipEqPullup.isChecked = false
            binding.chipEqGym.isChecked = false
        }
        setupNonEmptyMultiSelect(
            noneChip = binding.chipEqNone,
            others = listOf(binding.chipEqDumbbells, binding.chipEqBands, binding.chipEqPullup, binding.chipEqGym)
        )

        setupExclusiveChip(binding.chipInjuryNone) {
            binding.chipInjuryKnee.isChecked = false
            binding.chipInjuryShoulder.isChecked = false
            binding.chipInjuryBack.isChecked = false
            binding.chipInjuryWrist.isChecked = false
        }
        setupNonEmptyMultiSelect(
            noneChip = binding.chipInjuryNone,
            others = listOf(binding.chipInjuryKnee, binding.chipInjuryShoulder, binding.chipInjuryBack, binding.chipInjuryWrist)
        )

        binding.btnGenerate.setOnClickListener { generatePlan() }
        binding.btnCopyJson.setOnClickListener { copyPlanJson() }
        binding.btnSaveToWorkouts.setOnClickListener { savePlanToWorkouts() }

        // Week switching
        listOf(binding.chipWeek1, binding.chipWeek2, binding.chipWeek3, binding.chipWeek4).forEachIndexed { idx, chip ->
            chip.setOnClickListener {
                selectedWeekIndex = idx
                renderSelectedWeek()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun updateDaysLabel(days: Int) {
        binding.tvDaysPerWeek.text = getString(R.string.days_per_week_format, days)
    }

    private fun updateTimeLabel(minutes: Int) {
        binding.tvTimePerSession.text = getString(R.string.time_per_session_format, minutes)
    }

    private fun generatePlan() {
        val goal = if (binding.chipGoalFatLoss.isChecked) WorkoutGoal.FAT_LOSS else WorkoutGoal.MUSCLE_GAIN
        val level = when {
            binding.chipLevelIntermediate.isChecked -> FitnessLevel.INTERMEDIATE
            binding.chipLevelAdvanced.isChecked -> FitnessLevel.ADVANCED
            else -> FitnessLevel.BEGINNER
        }

        val equipment = mutableSetOf<EquipmentType>()
        if (binding.chipEqGym.isChecked) equipment += EquipmentType.FULL_GYM
        if (binding.chipEqDumbbells.isChecked) equipment += EquipmentType.DUMBBELLS
        if (binding.chipEqBands.isChecked) equipment += EquipmentType.RESISTANCE_BANDS
        if (binding.chipEqPullup.isChecked) equipment += EquipmentType.PULLUP_BAR
        if (binding.chipEqNone.isChecked || equipment.isEmpty()) equipment += EquipmentType.NONE

        val injuries = mutableSetOf<InjuryType>()
        if (binding.chipInjuryKnee.isChecked) injuries += InjuryType.KNEE
        if (binding.chipInjuryShoulder.isChecked) injuries += InjuryType.SHOULDER
        if (binding.chipInjuryBack.isChecked) injuries += InjuryType.LOWER_BACK
        if (binding.chipInjuryWrist.isChecked) injuries += InjuryType.WRIST
        if (binding.chipInjuryNone.isChecked || injuries.isEmpty()) injuries += InjuryType.NONE

        val input = RecommendationInput(
            goal = goal,
            level = level,
            availableEquipment = equipment,
            timePerSessionMinutes = binding.sliderTime.value.toInt(),
            daysPerWeek = binding.sliderDays.value.toInt(),
            injuries = injuries
        )

        currentPlan = WorkoutPlanGenerator.generate(input)
        selectedWeekIndex = 0
        binding.chipWeek1.isChecked = true

        binding.cardOutput.visibility = View.VISIBLE
        binding.tvPlanSummary.text = getString(
            R.string.plan_summary_format,
            input.goal.name.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() },
            input.level.name.lowercase().replaceFirstChar { it.uppercase() },
            input.daysPerWeek,
            input.timePerSessionMinutes
        )

        binding.tvPlanNotes.text = currentPlan?.globalNotes
            ?.joinToString(separator = "\n") { "• $it" }
            .orEmpty()

        renderSelectedWeek()
    }

    private fun renderSelectedWeek() {
        val plan = currentPlan ?: return
        val week = plan.weeks.getOrNull(selectedWeekIndex) ?: return
        adapter.submit(week.days)
    }

    private fun copyPlanJson() {
        val plan = currentPlan ?: run {
            Toast.makeText(requireContext(), R.string.generate_first, Toast.LENGTH_SHORT).show()
            return
        }
        val json = WorkoutPlanJson.toJson(plan)

        val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("workout_plan", json))
        Toast.makeText(requireContext(), R.string.copied_to_clipboard, Toast.LENGTH_SHORT).show()
    }

    private fun savePlanToWorkouts() {
        val plan = currentPlan ?: run {
            Toast.makeText(requireContext(), R.string.generate_first, Toast.LENGTH_SHORT).show()
            return
        }

        val userId = sessionManager.getUserId()
        if (userId == -1L) {
            Toast.makeText(requireContext(), R.string.login_required, Toast.LENGTH_SHORT).show()
            return
        }

        val app = requireActivity().application as FitLifeApplication
        val week1 = plan.weeks.firstOrNull() ?: return

        lifecycleScope.launch {
            try {
                week1.days
                    .filter { it.type == com.example.fitlife.recommendation.DayType.WORKOUT }
                    .forEach { day ->
                        val routine = WorkoutRoutine(
                            userId = userId,
                            name = "Plan: ${day.focus}",
                            description = "Auto-generated 4-week plan (Week 1 baseline).",
                            dayOfWeek = day.dayIndex,
                            daysOfWeek = WorkoutRoutine.daysListToString(listOf(day.dayIndex))
                        )
                        val routineId = app.workoutRepository.insertRoutine(routine)

                        val exercises = day.exercises.mapIndexed { idx, ex ->
                            Exercise(
                                routineId = routineId,
                                name = ex.name,
                                sets = ex.sets,
                                reps = repsToInt(ex.reps),
                                instructions = "Reps: ${ex.reps}. Rest: ${ex.restSeconds}s. ${ex.notes}",
                                orderIndex = idx
                            )
                        }
                        app.workoutRepository.insertExercises(exercises)
                    }

                Toast.makeText(requireContext(), R.string.plan_saved, Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(requireContext(), getString(R.string.plan_save_failed, e.message), Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun repsToInt(reps: String): Int {
        // Supports: "8-12", "12", "30s", "30-40s"
        val cleaned = reps.trim().lowercase()
        val range = cleaned.split("-")
        if (range.size == 2) {
            val a = range[0].filter { it.isDigit() }.toIntOrNull()
            val b = range[1].filter { it.isDigit() }.toIntOrNull()
            if (a != null && b != null) return ((a + b) / 2).coerceAtLeast(1)
        }
        return cleaned.filter { it.isDigit() }.toIntOrNull()?.coerceAtLeast(1) ?: 10
    }

    private fun setupExclusiveChip(chip: com.google.android.material.chip.Chip, onChecked: () -> Unit) {
        chip.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) onChecked()
        }
    }

    private fun setupNonEmptyMultiSelect(
        noneChip: com.google.android.material.chip.Chip,
        others: List<com.google.android.material.chip.Chip>
    ) {
        others.forEach { c ->
            c.setOnCheckedChangeListener { _, _ ->
                val anyOtherChecked = others.any { it.isChecked }
                if (anyOtherChecked) {
                    noneChip.isChecked = false
                } else {
                    noneChip.isChecked = true
                }
            }
        }
    }
}
