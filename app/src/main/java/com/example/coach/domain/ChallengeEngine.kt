package com.example.coach.domain

import com.example.coach.data.db.*
import java.util.Calendar

data class Challenge(
    val id: String,
    val title: String,
    val description: String,
    val current: Int,
    val target: Int,
    val unit: String,
    val icon: String
) {
    val progress: Float get() = (current.toFloat() / target.coerceAtLeast(1)).coerceIn(0f, 1f)
    val isCompleted: Boolean get() = current >= target
}

object ChallengeEngine {

    fun getChallenges(
        profile: ProfileEntity,
        logs: List<LogEntity>,
        waterLogs: List<WaterLogEntity>,
        foodEntries: List<FoodEntryEntity>,
        weightLogs: List<WeightLogEntity>
    ): List<Challenge> {
        val weekStart = startOfWeek()

        val workoutsThisWeek = logs.count { it.completed && it.date >= weekStart }

        val waterDays = waterLogs.filter { it.date >= weekStart }
            .count { it.totalMl >= profile.waterGoalMl }

        val proteinTarget = profile.weightKg * if (profile.goal == "FAT_LOSS") 2.0 else 1.8
        val proteinDays = foodEntries.filter { it.date >= weekStart }
            .groupBy { dayStartOf(it.date) }
            .count { (_, entries) -> entries.sumOf { it.proteins } >= proteinTarget }

        val weighInDays = weightLogs.count { it.date >= weekStart }

        return listOf(
            Challenge(
                id = "workouts_week",
                title = "5 тренировок за неделю",
                description = "Выполни 5 тренировок на этой неделе",
                current = workoutsThisWeek,
                target = 5,
                unit = "трен.",
                icon = "🏋️"
            ),
            Challenge(
                id = "water_week",
                title = "7 дней воды",
                description = "Пей дневную норму воды 7 дней подряд",
                current = waterDays,
                target = 7,
                unit = "дн.",
                icon = "💧"
            ),
            Challenge(
                id = "protein_week",
                title = "7 дней белка",
                description = "Набирай норму белка 7 дней подряд",
                current = proteinDays,
                target = 7,
                unit = "дн.",
                icon = "🥩"
            ),
            Challenge(
                id = "weighin_week",
                title = "7 дней взвешивания",
                description = "Записывай вес каждый день в течение недели",
                current = weighInDays,
                target = 7,
                unit = "дн.",
                icon = "⚖️"
            )
        )
    }

    private fun startOfWeek(): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    private fun dayStartOf(timestamp: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }
}
