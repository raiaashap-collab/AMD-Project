package com.example.fitlife.ui.recommendation

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.fitlife.R
import com.example.fitlife.databinding.ItemPlanDayBinding
import com.example.fitlife.recommendation.DayType
import com.example.fitlife.recommendation.PlanDay

class PlanDayAdapter(
    private val context: Context
) : RecyclerView.Adapter<PlanDayAdapter.PlanDayViewHolder>() {

    private var days: List<PlanDay> = emptyList()

    fun submit(days: List<PlanDay>) {
        this.days = days
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PlanDayViewHolder {
        val binding = ItemPlanDayBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return PlanDayViewHolder(binding)
    }

    override fun getItemCount(): Int = days.size

    override fun onBindViewHolder(holder: PlanDayViewHolder, position: Int) {
        holder.bind(days[position])
    }

    inner class PlanDayViewHolder(
        private val binding: ItemPlanDayBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(day: PlanDay) {
            binding.tvDayName.text = day.dayName
            binding.tvDayType.text = when (day.type) {
                DayType.WORKOUT -> context.getString(R.string.day_type_workout)
                DayType.REST -> context.getString(R.string.day_type_rest)
            }

            if (day.type == DayType.REST) {
                binding.tvFocus.visibility = View.GONE
                binding.tvMeta.visibility = View.GONE
                binding.llExercises.visibility = View.GONE

                binding.tvDayNotes.visibility = View.VISIBLE
                binding.tvDayNotes.text = day.notes
                    .ifEmpty { listOf(context.getString(R.string.rest_day_default)) }
                    .joinToString(separator = "\n") { "• $it" }
                return
            }

            binding.tvFocus.visibility = View.VISIBLE
            binding.tvMeta.visibility = View.VISIBLE
            binding.llExercises.visibility = View.VISIBLE
            binding.tvDayNotes.visibility = View.GONE

            binding.tvFocus.text = day.focus
            binding.tvMeta.text = context.getString(R.string.minutes_format, day.estimatedMinutes)

            // Rebuild exercise list (small lists -> simple and fast enough)
            binding.llExercises.removeAllViews()
            day.exercises.forEach { ex ->
                val tv = TextView(context).apply {
                    setTextAppearance(android.R.style.TextAppearance_Material_Body1)
                    text = context.getString(
                        R.string.plan_exercise_line,
                        ex.sets,
                        ex.reps,
                        ex.name,
                        ex.restSeconds
                    )
                    setPadding(0, 0, 0, context.resources.getDimensionPixelSize(R.dimen.space_8))
                }
                binding.llExercises.addView(tv)
            }
        }
    }
}
