package com.example.coach.data

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject

data class ExerciseInfo(
    val name: String,
    val nameRu: String? = null,
    val primaryMuscles: List<String>,
    val secondaryMuscles: List<String>,
    val equipment: String,
    val compound: Boolean,
    val technique: String,
    val commonMistakes: List<String>,
    val alternatives: List<String>,
    val isTimeBased: Boolean = false,
    val gifUrl: String? = null,
    val imageUrl: String? = null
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
        Log.i(TAG, "Loaded ${_all.size} exercises")
    }

    fun info(name: String): ExerciseInfo? = _all[name]

    fun alternatives(name: String): List<String> {
        val info = _all[name] ?: return emptyList()
        if (info.alternatives.isNotEmpty()) return info.alternatives

        val muscles = info.primaryMuscles.map { it.lowercase() }.toSet()
        if (muscles.isEmpty()) return emptyList()
        return _all.values
            .filter { it.name != name }
            .filter { other ->
                val otherMuscles = other.primaryMuscles.map { it.lowercase() }.toSet()
                muscles.intersect(otherMuscles).isNotEmpty()
            }
            .sortedBy { if (it.compound == info.compound) 0 else 1 }
            .take(5)
            .map { it.name }
    }

    fun isTimeBased(name: String): Boolean = _all[name]?.isTimeBased ?: false

    private fun loadFromJson(context: Context): Map<String, ExerciseInfo> {
        val result = mutableMapOf<String, ExerciseInfo>()
        val namesRu = loadNamesRu(context)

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

                    // --- Мышцы ---
                    val primaryMuscles = mutableListOf<String>()
                    ex.optJSONArray("primary_muscles")?.let { arr ->
                        for (j in 0 until arr.length()) primaryMuscles += arr.getString(j)
                    }
                    ex.optString("target", "").takeIf { it.isNotBlank() }?.let { t ->
                        if (primaryMuscles.none { it.equals(t, true) }) primaryMuscles += t
                    }
                    ex.optString("muscle_group", "").takeIf { it.isNotBlank() }?.let { t ->
                        if (primaryMuscles.none { it.equals(t, true) }) primaryMuscles += t
                    }

                    val secondaryMuscles = mutableListOf<String>()
                    ex.optJSONArray("secondary_muscles")?.let { arr ->
                        for (j in 0 until arr.length()) secondaryMuscles += arr.getString(j)
                    }

                    val equipment = ex.optString("equipment", "")
                    val mechanics = ex.optString("mechanic", "").lowercase()
                    val compound = mechanics == "compound" ||
                        equipment.contains("barbell", true) ||
                        equipment.contains("dumbbell", true) ||
                        name.contains("squat", true) ||
                        name.contains("deadlift", true) ||
                        name.contains("press", true) ||
                        name.contains("row", true)

                    val isTime = name.contains("plank", true) ||
                        name.contains("hold", true) ||
                        name.contains("wall sit", true) ||
                        name.contains("isometric", true)

                    val techniqueParsed = parseTechnique(ex)

                    val tips = mutableListOf<String>()
                    ex.optJSONArray("tips")?.let { arr ->
                        for (j in 0 until arr.length()) tips += arr.getString(j)
                    }

                    val relations = parseRelations(ex)

                    val gifUrl = ex.optString("gif_url", "").takeIf { it.isNotBlank() }
                    val imageUrl = ex.optString("image_url", "").takeIf { it.isNotBlank() }
                        ?: ex.optString("image", "").takeIf { it.isNotBlank() }

                    // --- Русское название: маппинг → name_ru → fallback ---
                    val fallback = ExerciseFallback.map[name]
                    val nameRu = namesRu[name.lowercase()]
                        ?: ex.optString("name_ru", "").takeIf { it.isNotBlank() }
                        ?: fallback?.nameRu

                    // --- Техника: из JSON → fallback ---
                    val techniqueFinal = techniqueParsed.ifBlank { fallback?.technique ?: "" }

                    // ============ ПОЛНЫЙ конструктор (все параметры) ============
                    result[name] = ExerciseInfo(
                        name = name,
                        nameRu = nameRu,
                        primaryMuscles = primaryMuscles,
                        secondaryMuscles = secondaryMuscles,
                        equipment = equipment,
                        compound = compound,
                        technique = techniqueFinal,
                        commonMistakes = tips.take(5),
                        alternatives = relations,
                        isTimeBased = isTime,
                        gifUrl = gifUrl,
                        imageUrl = imageUrl
                    )
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to parse exercise $i", e)
                }
            }
            Log.i(TAG, "Loaded ${result.size} from JSON")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load exercises.json", e)
        }
        return result
    }

    private fun loadNamesRu(context: Context): Map<String, String> {
        return try {
            val text = context.assets.open("exercise_names_ru.json")
                .bufferedReader().use { it.readText() }
            val obj = JSONObject(text)
            val map = mutableMapOf<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                map[key.lowercase()] = obj.getString(key)
            }
            map
        } catch (e: Exception) {
            Log.w(TAG, "exercise_names_ru.json not found, using English names", e)
            emptyMap()
        }
    }

    private fun parseTechnique(ex: JSONObject): String {
        val instrObj = ex.optJSONObject("instructions")
        if (instrObj != null) {
            for (key in listOf("ru", "rus", "russian", "en", "eng", "english")) {
                val s = instrObj.optString(key, "")
                if (s.isNotBlank()) return s
            }
        }

        val instrStr = ex.optString("instructions", "")
        if (instrStr.isNotBlank() && instrStr.length > 10) return instrStr

        val stepsObj = ex.optJSONObject("instruction_steps")
        if (stepsObj != null) {
            for (key in listOf("ru", "rus", "russian", "en", "eng", "english")) {
                val arr = stepsObj.optJSONArray(key)
                if (arr != null && arr.length() > 0) {
                    return (0 until arr.length()).joinToString("\n") { idx ->
                        "${idx + 1}. ${arr.getString(idx)}"
                    }
                }
            }
        }

        val stepsArr = ex.optJSONArray("instruction_steps")
        if (stepsArr != null && stepsArr.length() > 0) {
            return (0 until stepsArr.length()).joinToString("\n") { idx ->
                "${idx + 1}. ${stepsArr.getString(idx)}"
            }
        }

        val desc = ex.optString("description", "")
        if (desc.isNotBlank()) return desc

        return ""
    }

    private fun parseRelations(ex: JSONObject): List<String> {
        val result = mutableListOf<String>()
        val rel = ex.optJSONArray("relations")
        if (rel != null) {
            for (i in 0 until rel.length()) {
                val obj = rel.optJSONObject(i) ?: continue
                val type = obj.optString("type", "").lowercase()
                if (type == "alternative" || type == "variant" || type == "regression") {
                    val name = obj.optString("name", "")
                        .ifBlank { obj.optString("to", "") }
                        .ifBlank { obj.optString("id", "") }
                    if (name.isNotBlank()) result += name
                }
            }
        }
        return result.distinct().take(5)
    }
}
