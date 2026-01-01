package com.example.fitlife.ui.routines

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.fitlife.FitLifeApplication
import com.example.fitlife.R
import com.example.fitlife.data.model.RoutineWithExercises
import com.example.fitlife.databinding.FragmentRoutinesBinding
import com.example.fitlife.ui.adapters.RoutineAdapter
import com.example.fitlife.utils.SessionManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class RoutinesFragment : Fragment() {

    private var _viewBinding: FragmentRoutinesBinding? = null
    private val viewBinding get() = _viewBinding!!

    private lateinit var authSession: SessionManager
    private lateinit var workoutAdapter: RoutineAdapter

    private var workoutList: List<RoutineWithExercises> = emptyList()
    private var activeDayFilter: Int = -2 // -2 = All, -1 = Unscheduled, 0-6 = Days

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _viewBinding = FragmentRoutinesBinding.inflate(inflater, container, false)
        return viewBinding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        authSession = SessionManager(requireContext())

        configureRecyclerView()
        initializeDayFilters()
        setupInteractionHandlers()
        fetchWorkoutRoutines()
    }

    private fun configureRecyclerView() {
        workoutAdapter = RoutineAdapter(
            onRoutineClick = { workoutRoutine ->
                openWorkoutDetails(workoutRoutine)
            },
            onEditClick = { workoutRoutine ->
                editWorkoutRoutine(workoutRoutine)
            },
            onDeleteClick = { workoutRoutine ->
                confirmDeleteWorkout(workoutRoutine)
            },
            onToggleComplete = { workoutRoutine ->
                updateWorkoutCompletion(workoutRoutine)
            }
        )

        viewBinding.rvRoutines.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = workoutAdapter
        }
    }

    private fun initializeDayFilters() {
        val dayFilterChips = listOf(
            viewBinding.chipAll to -2,
            viewBinding.chipSun to 0,
            viewBinding.chipMon to 1,
            viewBinding.chipTue to 2,
            viewBinding.chipWed to 3,
            viewBinding.chipThu to 4,
            viewBinding.chipFri to 5,
            viewBinding.chipSat to 6
        )

        dayFilterChips.forEach { (chip, dayValue) ->
            chip.setOnClickListener {
                activeDayFilter = dayValue
                applyDayFilter()
            }
        }
    }

    private fun setupInteractionHandlers() {
        viewBinding.btnAddFirstRoutine.setOnClickListener {
            findNavController().navigate(R.id.AddRoutineFragment)
        }

        viewBinding.btnGeneratePlan.setOnClickListener {
            findNavController().navigate(R.id.action_routines_to_workoutRecommendation)
        }
    }

    private fun fetchWorkoutRoutines() {
        val app = requireActivity().application as FitLifeApplication
        val currentUserId = authSession.getUserId()

        if (currentUserId == -1L) return

        lifecycleScope.launch {
            app.workoutRepository.getRoutinesWithExercises(currentUserId).collect { routines ->
                workoutList = routines
                // Check if view is still available before accessing binding
                if (_viewBinding != null) {
                    applyDayFilter()
                }
            }
        }
    }

    private fun applyDayFilter() {
        val filteredWorkouts = when (activeDayFilter) {
            -2 -> workoutList // All
            else -> workoutList.filter { it.routine.containsDay(activeDayFilter) }
        }

        workoutAdapter.submitList(filteredWorkouts)

        // Update empty state
        viewBinding.llEmptyState.visibility = if (filteredWorkouts.isEmpty()) View.VISIBLE else View.GONE
        viewBinding.rvRoutines.visibility = if (filteredWorkouts.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun openWorkoutDetails(workoutRoutine: RoutineWithExercises) {
        val bundle = Bundle().apply {
            putLong("routineId", workoutRoutine.routine.id)
        }
        findNavController().navigate(R.id.AddRoutineFragment, bundle)
    }

    private fun editWorkoutRoutine(workoutRoutine: RoutineWithExercises) {
        val bundle = Bundle().apply {
            putLong("routineId", workoutRoutine.routine.id)
        }
        findNavController().navigate(R.id.AddRoutineFragment, bundle)
    }

    private fun confirmDeleteWorkout(workoutRoutine: RoutineWithExercises) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.delete_routine)
            .setMessage(R.string.confirm_delete_routine)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete) { _, _ ->
                removeWorkoutRoutine(workoutRoutine)
            }
            .show()
    }

    private fun removeWorkoutRoutine(workoutRoutine: RoutineWithExercises) {
        val app = requireActivity().application as FitLifeApplication
        lifecycleScope.launch {
            app.workoutRepository.deleteRoutine(workoutRoutine.routine)
            Toast.makeText(context, R.string.routine_deleted, Toast.LENGTH_SHORT).show()
        }
    }

    private fun updateWorkoutCompletion(workoutRoutine: RoutineWithExercises) {
        val app = requireActivity().application as FitLifeApplication
        lifecycleScope.launch {
            app.workoutRepository.updateRoutineCompletionStatus(
                workoutRoutine.routine.id,
                !workoutRoutine.routine.isCompleted
            )
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _viewBinding = null
    }
}
