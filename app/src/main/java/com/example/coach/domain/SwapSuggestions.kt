package com.example.coach.domain

import com.example.coach.data.ExerciseLibrary
import com.example.coach.data.db.ExerciseEntity
import com.example.coach.data.db.SetLogEntity

object SwapSuggestions {
    fun suggest(
        exercises: List<ExerciseEntity>,
        sets: List<SetLogEntity>,
        fourWeeksMs: Long = 28L * 24 * 3600 * 1000
    ): Map<String, List<String>> {
        val cutoff = System.currentTimeMillis() - fourWeeksMs
        val byExercise = sets.groupBy { it.exerciseName }
        val result = mutableMapOf<String, List<String>>()

        for (ex in exercises) {
            val history = byExercise[ex.name] ?: continue
            val fails = history.count { it.rpe >= 10 }
            if (fails >= 3 && ex.name !in result) {
                val alts = ExerciseLibrary.alternatives(ex.name).filter { it != ex.name }
                if (alts.isNotEmpty()) result[ex.name] = alts.take(3)
            }
        }
        return result
    }
}
