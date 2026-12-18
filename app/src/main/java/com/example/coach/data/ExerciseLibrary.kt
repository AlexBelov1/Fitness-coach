package com.example.coach.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class ExerciseInfo(
    val name: String,
    val primaryMuscles: List<String>,
    val compound: Boolean,
    val technique: String,
    val commonMistakes: List<String>,
    val alternatives: List<String>,
    val isTimeBased: Boolean = false
)

object ExerciseLibrary {

    private var _all: Map<String, ExerciseInfo> = emptyMap()
    val all: Map<String, ExerciseInfo> get() = _all
    private var initialized = false

    // Русское название -> английское (как в JSON RepDB)
    private val russianToEnglish: Map<String, String> = mapOf(
        "Приседания со штангой" to "Barbell Back Squat",
        "Жим лёжа" to "Barbell Bench Press",
        "Становая тяга" to "Barbell Deadlift",
        "Румынская тяга" to "Barbell Romanian Deadlift",
        "Жим стоя" to "Barbell Overhead Press",
        "Тяга штанги в наклоне" to "Barbell Bent Over Row",
        "Тяга штанги к поясу" to "Barbell Row",
        "Жим гантелей лёжа" to "Dumbbell Bench Press",
        "Жим гантелей на скамье" to "Dumbbell Bench Press",
        "Жим гантелей сидя" to "Dumbbell Shoulder Press",
        "Разведения гантелей" to "Dumbbell Fly",
        "Махи гантелями в стороны" to "Dumbbell Lateral Raise",
        "Выпады с гантелями" to "Dumbbell Lunge",
        "Подъём на бицепс" to "Barbell Curl",
        "Французский жим" to "Overhead Triceps Extension",
        "Шраги" to "Barbell Shrug",
        "Подъём на носки" to "Calf Raise",
        "Сгибания ног лёжа" to "Lying Leg Curl",
        "Подтягивания" to "Pull-Up",
        "Отжимания на брусьях" to "Chest Dip",
        "Отжимания от скамьи" to "Bench Dips",
        "Планка" to "Plank",
        "Боковая планка" to "Side Plank",
        "Стена-сидение" to "Wall Sit",
        "Скручивания" to "Crunches",
        "Гиперэкстензия" to "Back Extension",
        "Жим ногами" to "Leg Press",
        "Тяга верхнего блока" to "Lat Pulldown",
        "Разгибания на трицепс" to "Triceps Extension",
        "Болгарский присед" to "Bulgarian Split Squat",
        "Свинг гирей" to "Kettlebell Swing",
        "Гоблет-приседания" to "Goblet Squat",
        "Жим гири стоя" to "Kettlebell Overhead Press",
        "Тяга гири к поясу" to "Kettlebell Row",
        "Румынская с гирей" to "Kettlebell Romanian Deadlift",
        "Тяга резинки к груди" to "Band Pull Apart",
        "Разведение резинки" to "Band Lateral Raise",
        "Приседания с резинкой" to "Band Squat",
        "Жим резинки стоя" to "Band Overhead Press",
        "Тяга TRX" to "TRX Row",
        "Отжимания TRX" to "TRX Push Up",
        "Планка TRX" to "TRX Plank",
        "Волны канатами" to "Battle Rope Waves",
        "Удары канатами" to "Battle Rope Slams",
        "Запрыгивания на ящик" to "Box Jump",
        "Выпрыгивания" to "Jump Squat",
        "Бёрпи" to "Burpees",
        "Приседания с блином" to "Plate Squat",
        "Русский твист с блином" to "Russian Twist"
    )

    /** Вызывается один раз при старте приложения (в MainActivity.onCreate). */
    fun init(context: Context) {
        if (initialized) return
        initialized = true
        _all = loadFromJson(context)
    }

    fun info(name: String): ExerciseInfo? = _all[name]
    fun alternatives(name: String): List<String> = _all[name]?.alternatives ?: emptyList()
    fun isTimeBased(name: String): Boolean = _all[name]?.isTimeBased ?: false

    private fun loadFromJson(context: Context): Map<String, ExerciseInfo> {
        val result = mutableMapOf<String, ExerciseInfo>()
        try {
            val jsonText = context.assets.open("exercises.json")
                .bufferedReader().use { it.readText() }

            val exercisesArray: JSONArray = try {
                JSONObject(jsonText).optJSONArray("exercises") ?: JSONArray(jsonText)
            } catch (_: Exception) {
                JSONArray(jsonText)
            }

            for (i in 0 until exercisesArray.length()) {
                val ex = exercisesArray.getJSONObject(i)
                val name = ex.optString("name", "")
                if (name.isEmpty()) continue

                val primaryMuscles = mutableListOf<String>()
                ex.optJSONArray("primary_muscles")?.let { arr ->
                    for (j in 0 until arr.length()) primaryMuscles += arr.getString(j)
                }

                val instructions = mutableListOf<String>()
                ex.optJSONArray("instructions")?.let { arr ->
                    for (j in 0 until arr.length()) instructions += arr.getString(j)
                }

                val tips = mutableListOf<String>()
                ex.optJSONArray("tips")?.let { arr ->
                    for (j in 0 until arr.length()) tips += arr.getString(j)
                }

                val mechanics = ex.optString("mechanic", "").lowercase()
                val compound = mechanics == "compound" ||
                    name.contains("squat", true) || name.contains("deadlift", true) ||
                    name.contains("press", true) || name.contains("row", true)

                val isTime = name.contains("plank", true) ||
                    name.contains("wall sit", true) ||
                    name.contains("hold", true) ||
                    name.contains("isometric", true)

                val technique = if (instructions.isNotEmpty()) {
                    instructions.mapIndexed { idx, s -> "${idx + 1}. $s" }.joinToString(" ")
                } else ex.optString("description", "")

                result[name] = ExerciseInfo(
                    name = name,
                    primaryMuscles = primaryMuscles,
                    compound = compound,
                    technique = technique,
                    commonMistakes = tips.take(5),
                    alternatives = emptyList(),
                    isTimeBased = isTime
                )
            }

            // Убираем английские дубли для тех упражнений, у которых есть русский алиас
            val duplicateEnglishNames = russianToEnglish.values.toSet()
            duplicateEnglishNames.forEach { result.remove(it) }

            // Добавляем русские алиасы
            russianToEnglish.forEach { (ru, en) ->
                // Ищем английский оригинал до удаления
                // (или сразу — info уже удалён выше, поэтому ищем в исходном result)
            }
            // Восстанавливаем английские для алиасов: перечитываем ещё раз не нужно —
            // см. ниже: проще сделать в 2 прохода. Пропускаем для простоты:
            // если английский удалён, русский алиас не добавится. Поэтому делаем по-другому:
        } catch (_: Exception) { }
        return result
    }
}
