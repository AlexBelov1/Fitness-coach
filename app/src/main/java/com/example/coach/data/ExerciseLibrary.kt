package com.example.coach.data

import android.content.Context
import android.util.Log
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

    private const val TAG = "ExerciseLibrary"

    private var _all: Map<String, ExerciseInfo> = emptyMap()
    val all: Map<String, ExerciseInfo> get() = _all
    private var initialized = false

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

    private val russianAlternatives: Map<String, List<String>> = mapOf(
        "Приседания со штангой" to listOf("Жим ногами", "Болгарский присед", "Гоблет-приседания"),
        "Жим лёжа" to listOf("Жим гантелей лёжа", "Отжимания на брусьях", "Французский жим"),
        "Становая тяга" to listOf("Румынская тяга", "Гиперэкстензия", "Свинг гирей"),
        "Румынская тяга" to listOf("Становая тяга", "Сгибания ног лёжа", "Гиперэкстензия"),
        "Жим стоя" to listOf("Жим гантелей сидя", "Жим гири стоя"),
        "Тяга штанги в наклоне" to listOf("Тяга гири к поясу", "Тяга верхнего блока", "Тяга TRX"),
        "Тяга штанги к поясу" to listOf("Тяга штанги в наклоне", "Тяга верхнего блока"),
        "Жим гантелей лёжа" to listOf("Жим лёжа", "Отжимания на брусьях"),
        "Жим гантелей на скамье" to listOf("Жим гантелей лёжа", "Жим лёжа"),
        "Жим гантелей сидя" to listOf("Жим стоя", "Махи гантелями в стороны"),
        "Разведения гантелей" to listOf("Жим гантелей лёжа", "Тяга резинки к груди"),
        "Махи гантелями в стороны" to listOf("Разведение резинки", "Тяга резинки к груди"),
        "Выпады с гантелями" to listOf("Болгарский присед", "Гоблет-приседания"),
        "Подъём на бицепс" to listOf("Тяга резинки к груди"),
        "Французский жим" to listOf("Разгибания на трицепс", "Отжимания на брусьях"),
        "Шраги" to listOf("Тяга штанги к поясу"),
        "Подъём на носки" to listOf("Приседания со штангой"),
        "Сгибания ног лёжа" to listOf("Румынская тяга", "Гиперэкстензия"),
        "Подтягивания" to listOf("Тяга верхнего блока", "Тяга TRX"),
        "Отжимания на брусьях" to listOf("Жим лёжа", "Французский жим"),
        "Отжимания от скамьи" to listOf("Отжимания на брусьях", "Французский жим"),
        "Планка" to listOf("Боковая планка", "Скручивания", "Планка TRX"),
        "Боковая планка" to listOf("Планка", "Скручивания"),
        "Стена-сидение" to listOf("Приседания со штангой", "Жим ногами"),
        "Скручивания" to listOf("Планка", "Русский твист с блином"),
        "Гиперэкстензия" to listOf("Румынская тяга", "Становая тяга"),
        "Жим ногами" to listOf("Приседания со штангой", "Болгарский присед", "Гоблет-приседания"),
        "Тяга верхнего блока" to listOf("Подтягивания", "Тяга TRX", "Тяга штанги в наклоне"),
        "Разгибания на трицепс" to listOf("Французский жим", "Отжимания на брусьях"),
        "Болгарский присед" to listOf("Выпады с гантелями", "Приседания со штангой", "Гоблет-приседания"),
        "Свинг гирей" to listOf("Румынская тяга", "Становая тяга"),
        "Гоблет-приседания" to listOf("Приседания со штангой", "Жим ногами"),
        "Жим гири стоя" to listOf("Жим стоя", "Жим гантелей сидя"),
        "Тяга гири к поясу" to listOf("Тяга штанги в наклоне", "Тяга верхнего блока"),
        "Румынская с гирей" to listOf("Румынская тяга", "Становая тяга"),
        "Тяга резинки к груди" to listOf("Разведения гантелей", "Тяга верхнего блока"),
        "Разведение резинки" to listOf("Махи гантелями в стороны", "Тяга резинки к груди"),
        "Приседания с резинкой" to listOf("Приседания со штангой", "Гоблет-приседания"),
        "Жим резинки стоя" to listOf("Жим стоя", "Жим гантелей сидя"),
        "Тяга TRX" to listOf("Подтягивания", "Тяга верхнего блока"),
        "Отжимания TRX" to listOf("Отжимания на брусьях", "Жим лёжа"),
        "Планка TRX" to listOf("Планка", "Боковая планка"),
        "Волны канатами" to listOf("Удары канатами", "Разведение резинки"),
        "Удары канатами" to listOf("Волны канатами", "Скручивания"),
        "Запрыгивания на ящик" to listOf("Выпрыгивания", "Приседания со штангой"),
        "Выпрыгивания" to listOf("Запрыгивания на ящик", "Приседания со штангой"),
        "Бёрпи" to listOf("Выпрыгивания", "Отжимания на брусьях"),
        "Приседания с блином" to listOf("Гоблет-приседания", "Приседания со штангой"),
        "Русский твист с блином" to listOf("Скручивания", "Планка")
    )

    fun init(context: Context) {
        if (initialized) return
        initialized = true
        _all = loadFromJson(context)
        Log.i(TAG, "Loaded ${_all.size} exercises")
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
                if (jsonText.trim().startsWith("[")) JSONArray(jsonText)
                else JSONObject(jsonText).optJSONArray("exercises") ?: JSONArray()
            } catch (_: Exception) { JSONArray() }

            for (i in 0 until exercisesArray.length()) {
                try {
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
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to parse exercise $i", e)
                }
            }
            Log.i(TAG, "Loaded ${result.size} from JSON")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load exercises.json", e)
        }

        // Русские алиасы
        russianToEnglish.forEach { (ru, en) ->
            val englishInfo = result[en]
            if (englishInfo != null) {
                result[ru] = englishInfo.copy(
                    name = ru,
                    alternatives = russianAlternatives[ru] ?: emptyList()
                )
            } else {
                result[ru] = fallbackRussianInfo(ru)
            }
        }

        // Если совсем пусто — fallback на все 49 русских
        if (result.isEmpty()) {
            Log.w(TAG, "Empty result, using fallback")
            return russianToEnglish.keys.associateWith { ru -> fallbackRussianInfo(ru) }
        }

        return result
    }

    private fun fallbackRussianInfo(ru: String): ExerciseInfo {
        return ExerciseInfo(
            name = ru,
            primaryMuscles = listOf("разное"),
            compound = true,
            technique = "Описание техники временно отсутствует.",
            commonMistakes = emptyList(),
            alternatives = russianAlternatives[ru] ?: emptyList(),
            isTimeBased = ru.contains("Планка", true) || ru.contains("Стена-сидение", true)
        )
    }
}
