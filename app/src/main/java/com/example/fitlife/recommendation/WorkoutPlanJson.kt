package com.example.fitlife.recommendation

import com.google.gson.Gson
import com.google.gson.GsonBuilder

object WorkoutPlanJson {
    private val gson: Gson = GsonBuilder()
        .setPrettyPrinting()
        .create()

    fun toJson(plan: WorkoutPlan): String = gson.toJson(plan)

    fun fromJson(json: String): WorkoutPlan = gson.fromJson(json, WorkoutPlan::class.java)
}
