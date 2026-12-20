package com.example.coach.domain

import com.example.coach.data.db.AchievementEntity
import com.example.coach.data.db.FoodEntryEntity
import com.example.coach.data.db.LogEntity
import com.example.coach.data.db.ProfileEntity
import com.example.coach.data.db.SetLogEntity
import com.example.coach.data.db.WaterLogEntity
import java.util.Calendar

object AchievementEngine {
    data class Achievement(val code: String, val title: String, val description: String)

    val all = listOf(
        Achievement("FIRST_WORKOUT", "Первый шаг", "Первая завершённая тренировка"),
        Achievement("STREAK_3", "Три подряд", "3 тренировки подряд"),
        Achievement("STREAK_7", "Неделя без пропусков", "7 тренировок подряд"),
        Achievement("TOTAL_10", "10 тренировок", "10 завершённых тренировок"),
        Achievement("TOTAL_50", "50 тренировок", "50 завершённых тренировок"),
        Achievement("TOTAL_100", "100 тренировок", "100 завершённых тренировок"),
        Achievement("SQUAT_100", "Сотня в приседе", "Присед 100 кг рабочим весом"),
        Achievement("DEAD_150", "Полторы сотни", "Становая 150 кг"),
        Achievement("BENCH_80", "80 в жиме", "Жим лёжа 80 кг"),
        Achievement("PULLUP_5", "5 подтягиваний", "5 подтягиваний подряд"),
        Achievement("WEIGHT_TRACK_30", "Дисциплина", "30 замеров веса"),

        // --- Питание и вода ---
        Achievement("FOOD_STREAK_7", "🥗 Неделя питания", "7 дней подряд записывал еду"),
        Achievement("FOOD_STREAK_30", "🍽 Месяц питания", "30 дней подряд записывал еду"),
        Achievement("WATER_GOAL_DAY", "💧 Норма воды", "Выпил дневную норму воды"),
        Achievement("PROTEIN_GOAL_DAY", "🥩 Норма белка", "Набрал белок за день по норме")
    )

    fun evaluate(
        profile: ProfileEntity,
        logs: List<LogEntity>,
        sets: List<SetLogEntity>,
        unlocked: Set<String>
    ): List<Achievement> {
        val result = mutableListOf<Achievement>()
        val completed = logs.filter { it.completed }

        fun check(code: String, cond: Boolean) {
            if (cond && code !in unlocked)
                all.firstOrNull { it.code == code }?.let { result += it }
        }

        check("FIRST_WORKOUT", completed.isNotEmpty())
        check("STREAK_3", profile.streak >= 3)
        check("STREAK_7", profile.streak >= 7)
        check("TOTAL_10", completed.size >= 10)
        check("TOTAL_50", completed.size >= 50)
        check("TOTAL_100", completed.size >= 100)
        check("SQUAT_100", sets.any { it.exerciseName == "Приседания со штангой" && it.weightKg >= 100 })
        check("DEAD_150", sets.any { it.exerciseName == "Становая тяга" && it.weightKg >= 150 })
        check("BENCH_80", sets.any { it.exerciseName == "Жим лёжа" && it.weightKg >= 80 })
        check("PULLUP_5", sets.any { it.exerciseName == "Подтягивания" && it.reps >= 5 })

        return result
    }

    /**
     * Проверка ачивок, связанных с питанием и водой.
     * Вызывается после добавления записи еды или воды.
     */
    fun evaluateNutrition(
        profile: ProfileEntity,
        foodEntries: List<FoodEntryEntity>,
        waterLogs: List<WaterLogEntity>,
        unlocked: Set<String>
    ): List<Achievement> {
        val result = mutableListOf<Achievement>()

        fun check(code: String, cond: Boolean) {
            if (cond && code !in unlocked)
                all.firstOrNull { it.code == code }?.let { result += it }
        }

        // --- Стрик питания (дни подряд) ---
        val foodStreak = foodStreakDays(foodEntries)
        check("FOOD_STREAK_7", foodStreak >= 7)
        check("FOOD_STREAK_30", foodStreak >= 30)

        // --- Вода ---
        val waterGoal = profile.waterGoalMl
        val waterMet = waterLogs.any { it.totalMl >= waterGoal }
        check("WATER_GOAL_DAY", waterMet)

        // --- Белок ---
        val proteinTarget = (profile.weightKg * if (profile.goal == "FAT_LOSS") 2.0 else 1.8)
        val proteinMet = foodEntries.groupBy { dayStartOf(it.date) }
            .any { (_, entries) -> entries.sumOf { it.proteins } >= proteinTarget }
        check("PROTEIN_GOAL_DAY", proteinMet)

        return result
    }

    /** Максимальный стрик по дням с записями еды. */
    private fun foodStreakDays(entries: List<FoodEntryEntity>): Int {
        if (entries.isEmpty()) return 0
        val days = entries.map { dayStartOf(it.date) }.distinct().sorted()
        if (days.isEmpty()) return 0
        var streak = 1
        var maxStreak = 1
        for (i in 1 until days.size) {
            val diff = days[i] - days[i - 1]
            if (diff <= 25 * 3600 * 1000L) {
                streak++
                if (streak > maxStreak) maxStreak = streak
            } else {
                streak = 1
            }
        }
        return maxStreak
    }

    private fun dayStartOf(timestamp: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun nextStreak(profile: ProfileEntity, now: Long): Triple<Int, Int, Long> {
        val last = profile.lastTrainingAt
        val dayMs = 24 * 3600 * 1000L
        val newStreak = when {
            last == null -> 1
            now - last < 2 * dayMs -> profile.streak + 1
            now - last < 3 * dayMs -> profile.streak + 1
            else -> 1
        }
        val best = maxOf(profile.bestStreak, newStreak)
        return Triple(newStreak, best, now)
    }

    fun toEntity(a: Achievement, now: Long) = AchievementEntity(a.code, now)
}
