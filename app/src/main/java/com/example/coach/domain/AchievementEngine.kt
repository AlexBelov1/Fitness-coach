package com.example.coach.domain

import com.example.coach.data.db.AchievementEntity
import com.example.coach.data.db.LogEntity
import com.example.coach.data.db.ProfileEntity
import com.example.coach.data.db.SetLogEntity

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
        Achievement("WEIGHT_TRACK_30", "Дисциплина", "30 замеров веса")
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
