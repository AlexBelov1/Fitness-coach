package com.example.coach.data

import android.content.Context
import org.json.JSONObject
import java.io.BufferedReader

/**
 * Сопоставляет русские названия из ExerciseLibrary с английскими названиями в датасете RepDB.
 * После загрузки exercises.json ищет упражнение по английскому названию и возвращает путь к картинке.
 */
object ExerciseImageMap {

    // Русское название -> Английское название в RepDB
    private val nameMap: Map<String, String> = mapOf(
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

    // Кэш: английское название (lowercase) -> slug
    private var slugCache: Map<String, String>? = null

    /**
     * Возвращает путь к изображению для упражнения или null, если картинка не найдена.
     * Пример пути: "file:///android_asset/images/flat/barbell-back-squat-start.webp"
     */
    fun findImagePath(context: Context, exerciseName: String): String? {
        val englishName = nameMap[exerciseName] ?: return null
        val slug = findSlug(context, englishName) ?: return null
        return "file:///android_asset/images/flat/${slug}-start.webp"
    }

    private fun findSlug(context: Context, englishName: String): String? {
        val cache = slugCache ?: loadSlugs(context).also { slugCache = it }
        return cache[englishName.lowercase()]
    }

    private fun loadSlugs(context: Context): Map<String, String> {
        val result = mutableMapOf<String, String>()
        try {
            val jsonText = context.assets.open("exercises.json").bufferedReader().use(BufferedReader::readText)
            val root = JSONObject(jsonText)
            val exercises = root.getJSONArray("exercises")
            for (i in 0 until exercises.length()) {
                val ex = exercises.getJSONObject(i)
                val id = ex.optString("id", "")
                val name = ex.optString("name", "")
                if (id.isNotEmpty() && name.isNotEmpty()) {
                    result[name.lowercase()] = id
                }
            }
        } catch (_: Exception) {
            // Если файл не найден или ошибка парсинга — возвращаем пустую карту
        }
        return result
    }
}
