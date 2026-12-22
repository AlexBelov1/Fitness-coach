package com.example.coach.data

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject

data class ExerciseInfo(
    val name: String,
    val nameRu: String? = null,   // ← ДОБАВИТЬ
    val primaryMuscles: List<String>,
    val secondaryMuscles: List<String>,
    val equipment: String,
    val compound: Boolean,
    val technique: String,          // Русские инструкции
    val commonMistakes: List<String>, // Пока пусто, можно заполнить позже
    val alternatives: List<String>,   // Пока пусто
    val isTimeBased: Boolean = false,
    val gifUrl: String? = null,       // Путь к GIF (например, "videos/0001-xxx.gif")
    val imageUrl: String? = null      // Путь к миниатюре
)

object ExerciseLibrary {

    private const val TAG = "ExerciseLibrary"
    private var _all: Map<String, ExerciseInfo> = emptyMap()
    val all: Map<String, ExerciseInfo> get() = _all
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        initialized = true
        _all = loadFromJson(context)
        Log.i(TAG, "Loaded ${_all.size} exercises from new dataset")
    }

    fun info(name: String): ExerciseInfo? = _all[name]
    fun alternatives(name: String): List<String> = _all[name]?.alternatives ?: emptyList()
    fun isTimeBased(name: String): Boolean = _all[name]?.isTimeBased ?: false

    private fun loadFromJson(context: Context): Map<String, ExerciseInfo> {
        val result = mutableMapOf<String, ExerciseInfo>()
        try {
            val jsonText = context.assets.open("exercises.json")
                .bufferedReader().use { it.readText() }
            val array = JSONArray(jsonText)

            for (i in 0 until array.length()) {
                try {
                    val ex = array.getJSONObject(i)
                    val name = ex.optString("name", "")
                    if (name.isEmpty()) continue

                    // --- Мышцы ---
                    val primaryMuscles = mutableListOf<String>()
                    ex.optString("target", "").takeIf { it.isNotBlank() }?.let { primaryMuscles += it }
                    ex.optString("muscle_group", "").takeIf { it.isNotBlank() }?.let { primaryMuscles += it }

                    val secondaryMuscles = mutableListOf<String>()
                    ex.optJSONArray("secondary_muscles")?.let { arr ->
                        for (j in 0 until arr.length()) secondaryMuscles += arr.getString(j)
                    }

                    // --- Инструкции на русском ---
                    val instructionsObj = ex.optJSONObject("instructions")
                    val technique = instructionsObj?.optString("ru", "") ?: ""
                    // Если пошаговые шаги есть, можно склеить их:
                    val stepsArray = ex.optJSONObject("instruction_steps")?.optJSONArray("ru")
                    val techniqueFromSteps = if (stepsArray != null) {
                        (0 until stepsArray.length()).joinToString(" ") { idx ->
                            "${idx + 1}. ${stepsArray.getString(idx)}"
                        }
                    } else technique

                    // --- Оборудование ---
                    val equipment = ex.optString("equipment", "")

                    // --- Определяем compound (базовое) по эвристике ---
                    val compound = equipment.contains("barbell", true) ||
                        equipment.contains("dumbbell", true) ||
                        name.contains("squat", true) ||
                        name.contains("deadlift", true) ||
                        name.contains("press", true) ||
                        name.contains("row", true)

                    // --- Time-based (планка и т.п.) ---
                    val isTime = name.contains("plank", true) ||
                        name.contains("hold", true) ||
                        name.contains("wall sit", true)

                    // --- Пути к медиа ---
                    val gifUrl = ex.optString("gif_url", "").takeIf { it.isNotBlank() }
                    val imageUrl = ex.optString("image", "").takeIf { it.isNotBlank() }

                    val nameRuFromJson = ex.optString("name_ru", "").takeIf { it.isNotBlank() }
result[name] = ExerciseInfo(
    name = name,
    nameRu = nameRuFromJson ?: com.example.coach.data.ExerciseTranslator.russianName(name),
                        primaryMuscles = primaryMuscles,
                        secondaryMuscles = secondaryMuscles,
                        equipment = equipment,
                        compound = compound,
                        technique = techniqueFromSteps.ifBlank { technique },
                        commonMistakes = emptyList(),
                        alternatives = emptyList(),
                        isTimeBased = isTime,
                        gifUrl = gifUrl,
                        imageUrl = imageUrl
                    )
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to parse exercise $i", e)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load exercises.json", e)
        }
        return result
    }
}
