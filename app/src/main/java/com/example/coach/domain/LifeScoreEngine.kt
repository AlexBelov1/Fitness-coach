package com.example.coach.domain

import com.example.coach.data.db.*
import java.util.Calendar

/**
 * Оценка привычек за неделю (0–100).
 * Основана на 4 категориях: питание, движение, сон, взвешивание.
 * По мотивам WeightWatchers Weight Health Score и Google Health Readiness.
 */
object LifeScoreEngine {

    data class LifeScore(
        val total: Int,
        val nutritionScore: Int,
        val movementScore: Int,
        val sleepScore: Int,
        val weighInScore: Int,
        val label: String,
        val advice: String
    )

    fun compute(
        profile: ProfileEntity,
        foodEntries: List<FoodEntryEntity>,
        waterLogs: List<WaterLogEntity>,
        logs: List<LogEntity>,
        checkIns: List<CheckInEntity>,
        weightLogs: List<WeightLogEntity>
    ): LifeScore {
        val weekStart = WeekUtils.startOfWeek(profile.weekStartsMonday)
        val weekEnd = weekStart + 7L * 24 * 3600 * 1000

        // --- Питание ---
        val foodThisWeek = foodEntries.filter { it.date in weekStart until weekEnd }
        val daysWithFood = foodThisWeek.map { dayStartOf(it.date) }.distinct().size
        val proteinTarget = profile.weightKg * if (profile.goal == "FAT_LOSS") 2.0 else 1.8
        val proteinDays = foodThisWeek.groupBy { dayStartOf(it.date) }
            .count { (_, entries) -> entries.sumOf { it.proteins } >= proteinTarget }
        val waterGoal = profile.waterGoalMl
        val waterDays = waterLogs.filter { it.date >= weekStart }
            .count { it.totalMl >= waterGoal }

        val nutritionScore = (
            (daysWithFood / 7.0 * 40).coerceAtMost(40.0) +
                (proteinDays / 7.0 * 35).coerceAtMost(35.0) +
                (waterDays / 7.0 * 25).coerceAtMost(25.0)
            ).toInt().coerceIn(0, 100)

        // --- Движение (тренировки) ---
        val workoutsThisWeek = logs.filter {
            it.completed && it.date in weekStart until weekEnd
        }.size
        val movementScore = (workoutsThisWeek.toDouble() / profile.daysPerWeek * 100)
            .toInt().coerceIn(0, 100)

        // --- Сон ---
        val checkInsThisWeek = checkIns.filter { it.date >= weekStart }
        val sleepScore = if (checkInsThisWeek.isEmpty()) 0
        else {
            val avgHours = checkInsThisWeek.map { it.sleepHours }.average()
            when {
                avgHours >= 7.5 -> 100
                avgHours >= 7.0 -> 85
                avgHours >= 6.5 -> 70
                avgHours >= 6.0 -> 55
                avgHours >= 5.0 -> 35
                else -> 20
            }
        }

        // --- Взвешивание ---
        val weighInsThisWeek = weightLogs.filter { it.date >= weekStart }.size
        val weighInScore = when {
            weighInsThisWeek >= 5 -> 100
            weighInsThisWeek >= 3 -> 75
            weighInsThisWeek >= 1 -> 40
            else -> 0
        }

        // --- Итог ---
        val total = (nutritionScore * 0.35 + movementScore * 0.30 +
            sleepScore * 0.20 + weighInScore * 0.15).toInt().coerceIn(0, 100)

        val label = when {
            total >= 80 -> "Отлично"
            total >= 60 -> "Хорошо"
            total >= 40 -> "Средне"
            else -> "Нужно внимание"
        }

        val advice = buildAdvice(nutritionScore, movementScore, sleepScore, weighInScore)

        return LifeScore(
            total = total,
            nutritionScore = nutritionScore,
            movementScore = movementScore,
            sleepScore = sleepScore,
            weighInScore = weighInScore,
            label = label,
            advice = advice
        )
    }

    private fun buildAdvice(n: Int, m: Int, s: Int, w: Int): String {
        val issues = mutableListOf<String>()
        if (n < 50) issues += "питание"
        if (m < 50) issues += "тренировки"
        if (s < 50) issues += "сон"
        if (w < 50) issues += "взвешивание"
        return when {
            issues.isEmpty() -> "Все привычки в норме — продолжай в том же духе!"
            issues.size == 1 -> "Обрати внимание на ${issues.first()}."
            else -> "Слабое место: ${issues.joinToString(", ")}. Начни с одного пункта."
        }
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
