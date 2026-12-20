package com.example.coach.data

import android.content.Context
import android.util.Log
import org.json.JSONObject

object AssetMaps {

    private const val TAG = "AssetMaps"

    private val exerciseNameMap: Map<String, String> = mapOf(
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

    private val muscleCandidates: Map<String, List<String>> = mapOf(
        "Квадрицепс" to listOf("quadriceps", "quads", "quad"),
        "Ягодицы" to listOf("glutes", "gluteus", "glute"),
        "Спина" to listOf("back", "lats", "upper-back", "lower-back"),
        "Бицепс" to listOf("biceps"),
        "Бицепс бедра" to listOf("hamstrings", "hams", "hamstring"),
        "Грудь" to listOf("chest", "pectorals", "pecs", "pectoralis"),
        "Трицепс" to listOf("triceps"),
        "Плечи" to listOf("shoulders", "deltoids", "delts"),
        "Пресс" to listOf("abs", "abdominals", "ab"),
        "Кор" to listOf("core", "abs"),
        "Косые" to listOf("obliques", "abs"),
        "Голень" to listOf("calves", "calf"),
        "Поясница" to listOf("lower-back", "back"),
        "Трапеции" to listOf("trapezius", "traps", "back"),
        "Средняя дельта" to listOf("side-deltoid", "shoulders", "delts"),
        "Задняя дельта" to listOf("rear-deltoid", "shoulders", "delts"),
        "Предплечье" to listOf("forearms", "forearm"),
        "Руки" to listOf("arms"),
        "Всё тело" to listOf("full-body")
    )

    private val equipmentCandidates: Map<String, List<String>> = mapOf(
        "barbell" to listOf("barbell"),
        "dumbbells" to listOf("dumbbell", "dumbbells"),
        "kettlebell" to listOf("kettlebell"),
        "bench" to listOf("bench"),
        "squatRack" to listOf("squat-rack", "squat_rack", "squatRack", "squat-stand"),
        "pullupBar" to listOf("pull-up-bar", "pull_up_bar", "pullup-bar", "pullupBar", "pullup"),
        "dipBar" to listOf("dip-bar", "dip_bar", "dipBar", "dip-station", "dips"),
        "cableMachine" to listOf("cable-machine", "cable_machine", "cable", "crossover"),
        "latPulldown" to listOf("lat-pulldown", "lat_pulldown", "lat-pulldown-machine", "pulldown"),
        "legPress" to listOf("leg-press", "leg_press", "leg-press-machine"),
        "smithMachine" to listOf("smith-machine", "smith_machine", "smith"),
        "hackSquat" to listOf("hack-squat", "hack_squat", "hack-squat-machine"),
        "cardioMachine" to listOf("cardio-machine", "cardio", "treadmill"),
        "resistanceBands" to listOf("resistance-band", "resistance_band", "bands", "band"),
        "mat" to listOf("mat", "yoga-mat", "yoga_mat", "exercise-mat"),
        "foamRoller" to listOf("foam-roller", "foam_roller", "roller"),
        "medicineBall" to listOf("medicine-ball", "medicine_ball", "med-ball"),
        "battleRopes" to listOf("battle-ropes", "battle_ropes", "battle-rope"),
        "plyoBox" to listOf("plyo-box", "plyo_box", "plyo", "box"),
        "weightVest" to listOf("weight-vest", "weight_vest", "vest"),
        "trx" to listOf("trx", "trx-suspension", "suspension-trainer"),
        "weightPlates" to listOf("weight-plate", "weight_plate", "weight-plates", "plates", "bumper-plate"),
        "ezBar" to listOf("ez-bar", "ez_bar", "ez-curl-bar", "ez-curl")
    )

    private var exerciseSlugCache: Map<String, String>? = null
    private var muscleFilesCache: Set<String>? = null
    private var equipmentFilesCache: Set<String>? = null
    private var flatFilesCache: Set<String>? = null

    fun findExerciseImagePath(context: Context, exerciseName: String): String? {
        val englishName = exerciseNameMap[exerciseName] ?: exerciseName
        val slug = findExerciseSlug(context, englishName) ?: generateSlug(englishName)

        val flatFiles = flatFilesCache ?: scan(context, "images/flat").also { flatFilesCache = it }
        if (flatFiles.isEmpty()) {
            Log.w(TAG, "images/flat is empty or not accessible")
            return null
        }

        // Пробуем несколько вариантов имени
        val candidates = listOf("$slug-start.webp", "$slug-start.png", "$slug.webp", "$slug.png")
        val found = candidates.firstOrNull { it in flatFiles }
        if (found == null) {
            Log.w(TAG, "No image file for slug=$slug (tried ${candidates.joinToString()})")
            return null
        }
        return "file:///android_asset/images/flat/$found"
    }

    private fun generateSlug(name: String): String =
        name.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')

    private fun findExerciseSlug(context: Context, englishName: String): String? {
        val cache = exerciseSlugCache ?: loadExerciseSlugs(context).also { exerciseSlugCache = it }
        return cache[englishName.lowercase()]
    }

    private fun loadExerciseSlugs(context: Context): Map<String, String> {
        val result = mutableMapOf<String, String>()
        try {
            val jsonText = context.assets.open("exercises.json")
                .bufferedReader().use { it.readText() }
            val root = JSONObject(jsonText)
            val exercises = root.optJSONArray("exercises") ?: return result
            for (i in 0 until exercises.length()) {
                val ex = exercises.getJSONObject(i)
                val id = ex.optString("id", "")
                val name = ex.optString("name", "")
                if (id.isNotEmpty() && name.isNotEmpty()) {
                    result[name.lowercase()] = id
                } else if (name.isNotEmpty()) {
                    result[name.lowercase()] = generateSlug(name)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load exercises.json for slug mapping", e)
        }
        return result
    }

    fun findMuscleIconPath(context: Context, muscleName: String): String? {
        val candidates = muscleCandidates[muscleName] ?: listOf(muscleName.lowercase())
        val files = muscleFilesCache ?: scan(context, "images/muscles").also { muscleFilesCache = it }
        return findInFiles(files, candidates, "images/muscles")
    }

    fun findEquipmentIconPath(context: Context, flagName: String): String? {
        val candidates = equipmentCandidates[flagName] ?: listOf(flagName.lowercase())
        val files = equipmentFilesCache ?: scan(context, "images/equipment").also { equipmentFilesCache = it }
        return findInFiles(files, candidates, "images/equipment")
    }

    private fun findInFiles(files: Set<String>, candidates: List<String>, folder: String): String? {
        for (c in candidates) {
            for (ext in listOf("webp", "png", "jpg", "jpeg")) {
                val fileName = "$c.$ext"
                if (files.contains(fileName)) return "file:///android_asset/$folder/$fileName"
            }
        }
        return null
    }

    private fun scan(context: Context, folder: String): Set<String> = try {
        context.assets.list(folder)?.toSet() ?: emptySet()
    } catch (e: Exception) {
        Log.e(TAG, "Failed to scan $folder", e)
        emptySet()
    }
}
