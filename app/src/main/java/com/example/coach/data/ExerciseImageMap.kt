package com.example.coach.data

object ExerciseImageMap {
    // Русское название из ExerciseLibrary -> slug в RepDB
    val map: Map<String, String> = mapOf(
        "Приседания со штангой" to "barbell-squat",
        "Жим лёжа" to "barbell-bench-press",
        "Становая тяга" to "barbell-deadlift",
        "Румынская тяга" to "barbell-romanian-deadlift",
        "Жим стоя" to "barbell-overhead-press",
        "Тяга штанги в наклоне" to "barbell-bent-over-row",
        "Подтягивания" to "pull-up",
        "Отжимания на брусьях" to "dip",
        "Жим ногами" to "leg-press",
        "Тяга верхнего блока" to "lat-pulldown",
        // ... остальные 49 упражнений
    )

    fun imageName(exerciseName: String): String? = map[exerciseName]
}
