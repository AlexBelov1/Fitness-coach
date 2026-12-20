package com.example.coach.domain

import com.example.coach.data.db.*

/**
 * Движок рекомендаций на основе данных пользователя.
 * Анализирует RPE, объём, сон, белок, воду, готовность.
 */
object CoachAdvisor {

    data class Advice(val icon: String, val text: String, val priority: Priority)
    enum class Priority { HIGH, MEDIUM, LOW }

    fun getAdvice(
        profile: ProfileEntity,
        logs: List<LogEntity>,
        checkIns: List<CheckInEntity>,
        foodEntries: List<FoodEntryEntity>,
        waterLogs: List<WaterLogEntity>,
        weightLogs: List<WeightLogEntity>
    ): List<Advice> {
        val result = mutableListOf<Advice>()
        val now = System.currentTimeMillis()
        val weekAgo = now - 7L * 24 * 3600 * 1000

        // 1. RPE растёт — пора разгрузиться
        val recentCompleted = logs.filter { it.completed }.take(6)
        if (recentCompleted.size >= 4) {
            val firstHalf = recentCompleted.take(3).map { it.rpe }.average()
            val secondHalf = recentCompleted.takeLast(3).map { it.rpe }.average()
            if (secondHalf > firstHalf + 0.8 && secondHalf >= 8.5) {
                result += Advice(
                    "⚠️",
                    "RPE растёт (${"%.1f".format(firstHalf)} → ${"%.1f".format(secondHalf)}). " +
                        "Пора снизить объём на 30–40% или сделать разгрузочную неделю.",
                    Priority.HIGH
                )
            }
        }

        // 2. Сон
        val lastSleep = checkIns.firstOrNull()?.sleepHours
        if (lastSleep != null && lastSleep < 6.0) {
            result += Advice(
                "😴",
                "Ты спал ${"%.1f".format(lastSleep)} ч. Недосып снижает силу и повышает RPE. " +
                    "Постарайся лечь раньше сегодня.",
                Priority.HIGH
            )
        }

        // 3. Белок
        val todayFood = foodEntries.filter { it.date >= now - 24 * 3600 * 1000 }
        val proteinToday = todayFood.sumOf { it.proteins }
        val proteinTarget = profile.weightKg * if (profile.goal == "FAT_LOSS") 2.0 else 1.8
        if (todayFood.isNotEmpty() && proteinToday < proteinTarget * 0.7) {
            result += Advice(
                "🥩",
                "Белок за день: ${proteinToday.toInt()} г из ${proteinTarget.toInt()} г. " +
                    "Добавь порцию творога, яиц или протеина.",
                Priority.MEDIUM
            )
        }

        // 4. Вода
        val todayWater = waterLogs.firstOrNull { it.date >= now - 24 * 3600 * 1000 }?.totalMl ?: 0
        if (todayWater < profile.waterGoalMl * 0.5) {
            result += Advice(
                "💧",
                "Выпито ${todayWater} мл из ${profile.waterGoalMl} мл. " +
                    "Добавь 2–3 стакана воды в течение дня.",
                Priority.MEDIUM
            )
        }

        // 5. Вес не записан
        val lastWeight = weightLogs.firstOrNull()?.date
        if (lastWeight == null || lastWeight < weekAgo) {
            result += Advice(
                "⚖️",
                "Вес не записан более 7 дней. Взвешивание раз в неделю помогает " +
                    "отслеживать прогресс.",
                Priority.LOW
            )
        }

        // 6. Тренировок меньше плана
        val workoutsThisWeek = logs.filter { it.completed && it.date >= weekAgo }.size
        if (workoutsThisWeek < profile.daysPerWeek - 1) {
            result += Advice(
                "🏋️",
                "Тренировок за неделю: $workoutsThisWeek из ${profile.daysPerWeek}. " +
                    "Постарайся добрать недостающие.",
                Priority.MEDIUM
            )
        }

        // 7. Готовность низкая
        val lastReadiness = checkIns.firstOrNull()?.readiness
        if (lastReadiness != null && lastReadiness < 60) {
            result += Advice(
                "🔋",
                "Готовность $lastReadiness/100. Сегодня лучше снизить вес на 10–15% " +
                    "или сократить подходы.",
                Priority.HIGH
            )
        }

        // 8. Всё хорошо
        if (result.isEmpty()) {
            result += Advice(
                "✅",
                "Все показатели в норме. Продолжай в том же духе!",
                Priority.LOW
            )
        }

        return result.sortedBy { it.priority.ordinal }
    }
}
