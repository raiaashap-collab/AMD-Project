package com.example.fitlife.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.fitlife.FitLifeApplication
import com.example.fitlife.R
import com.example.fitlife.data.model.RoutineWithExercises
import com.example.fitlife.databinding.FragmentHomeBinding
import com.example.fitlife.ui.adapters.RoutineAdapter
import com.example.fitlife.utils.DateUtils
import com.example.fitlife.utils.SessionManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class HomeFragment : Fragment() {

    private var _viewBinding: FragmentHomeBinding? = null
    private val viewBinding get() = _viewBinding!!

    private lateinit var authSession: SessionManager
    private lateinit var workoutListAdapter: RoutineAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _viewBinding = FragmentHomeBinding.inflate(inflater, container, false)
        return viewBinding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        authSession = SessionManager(requireContext())

        // Check authentication
        if (!authSession.isLoggedIn()) {
            findNavController().navigate(R.id.LoginFragment)
            return
        }

        initializeViews()
        configureRecyclerView()
        setupInteractionHandlers()
        fetchWorkoutData()
    }

    private fun initializeViews() {
        // Set greeting based on time of day
        viewBinding.tvGreeting.text = DateUtils.getGreeting()
        viewBinding.tvUserName.text = authSession.getUserName() ?: "User"
    }

    private fun configureRecyclerView() {
        workoutListAdapter = RoutineAdapter(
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

        viewBinding.rvUpcomingRoutines.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = workoutListAdapter
        }
    }

    private fun setupInteractionHandlers() {
        viewBinding.btnAddWorkout.setOnClickListener {
            findNavController().navigate(R.id.AddRoutineFragment)
        }

        viewBinding.btnStartWorkout.setOnClickListener {
            // Navigate to routines or start workout
            findNavController().navigate(R.id.RoutinesFragment)
        }

        viewBinding.cardQuickRoutines.setOnClickListener {
            findNavController().navigate(R.id.RoutinesFragment)
        }

        viewBinding.cardQuickChecklist.setOnClickListener {
            findNavController().navigate(R.id.ChecklistFragment)
        }

        viewBinding.cardQuickLocations.setOnClickListener {
            findNavController().navigate(R.id.MapFragment)
        }

        viewBinding.tvViewAll.setOnClickListener {
            findNavController().navigate(R.id.RoutinesFragment)
        }
    }

    private fun fetchWorkoutData() {
        val app = requireActivity().application as FitLifeApplication
        val currentUserId = authSession.getUserId()

        if (currentUserId == -1L) return

        viewLifecycleOwner.lifecycleScope.launch {
            // Observe routines
            app.workoutRepository.getRoutinesWithExercises(currentUserId).collect { workoutList ->
                refreshUpcomingWorkouts(workoutList)
                refreshTodayWorkout(workoutList)
            }
        }

        // Observe progress
        viewLifecycleOwner.lifecycleScope.launch {
            combine(
                app.workoutRepository.getCompletedRoutineCount(currentUserId),
                app.workoutRepository.getTotalScheduledRoutineCount(currentUserId)
            ) { completedCount, totalCount ->
                Pair(completedCount, totalCount)
            }.collect { (completedCount, totalCount) ->
                refreshProgressDisplay(completedCount, totalCount)
            }
        }
    }

    private fun refreshUpcomingWorkouts(workoutList: List<RoutineWithExercises>) {
        val upcomingWorkouts = workoutList
            .filter { it.routine.getDaysAsList().isNotEmpty() && !it.routine.isCompleted }
            .take(5)

        workoutListAdapter.submitList(upcomingWorkouts)

        viewBinding.tvNoUpcoming.visibility = if (upcomingWorkouts.isEmpty()) View.VISIBLE else View.GONE
        viewBinding.rvUpcomingRoutines.visibility = if (upcomingWorkouts.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun refreshTodayWorkout(workoutList: List<RoutineWithExercises>) {
        val currentDay = DateUtils.getCurrentDayOfWeek()
        val todayWorkout = workoutList.find { it.routine.containsDay(currentDay) && !it.routine.isCompleted }

        if (todayWorkout != null) {
            viewBinding.llTodayContent.visibility = View.VISIBLE
            viewBinding.llNoWorkout.visibility = View.GONE
            viewBinding.tvTodayRoutineName.text = todayWorkout.routine.name
            viewBinding.tvTodayExerciseCount.text = getString(R.string.exercises_count_format, todayWorkout.exercises.size)
        } else {
            viewBinding.llTodayContent.visibility = View.GONE
            viewBinding.llNoWorkout.visibility = View.VISIBLE
        }
    }

    private fun refreshProgressDisplay(completedCount: Int, totalCount: Int) {
        viewBinding.tvProgressCount.text = getString(R.string.progress_count_format, completedCount, totalCount)

        val progressPercentage = if (totalCount > 0) (completedCount * 100) / totalCount else 0
        viewBinding.progressIndicator.progress = progressPercentage
    }

    private fun openWorkoutDetails(workoutRoutine: RoutineWithExercises) {
        val bundle = Bundle().apply {
            putLong("routineId", workoutRoutine.routine.id)
        }
        findNavController().navigate(R.id.RoutinesFragment, bundle)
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
