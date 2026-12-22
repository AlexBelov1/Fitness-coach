package com.example.coach.domain

import com.example.coach.data.ExerciseLibrary
import com.example.coach.data.db.GoalEntity
import com.example.coach.data.db.LogEntity
import com.example.coach.data.db.MeasurementEntity
import com.example.coach.data.db.ProfileEntity
import com.example.coach.data.db.SetLogEntity
import com.example.coach.data.db.WeightLogEntity
import kotlin.math.abs

data class GoalProgress(
    val goal: GoalEntity,
    val currentValue: Double,
    val targetValue: Double,
    val percent: Float,            // 0..1
    val isAchieved: Boolean,
    val weeksRemaining: Int?,      // null = нет дедлайна
    val requiredPerWeek: Double?,  // сколько нужно добавлять/убирать в неделю
    val isRealistic: Boolean,      // реалистичен ли темп
    val forecastDate: Long?,       // прогноз даты достижения
    val plan: List<String>         // шаги плана
)

object GoalEngine {

    /** Реалистичный темп для разных типов целей. */
    private const val STRENGTH_REALISTIC_KG_PER_WEEK = 2.5
    private const val WEIGHT_REALISTIC_KG_PER_WEEK = 0.7
    private const val MEASURE_REALISTIC_CM_PER_WEEK = 0.5
    private const val DAYS_PER_WEEK = 7L

    fun calculate(
        goal: GoalEntity,
        profile: ProfileEntity,
        setLogs: List<SetLogEntity>,
        weightLogs: List<WeightLogEntity>,
        measurements: List<MeasurementEntity>,
        logs: List<LogEntity>
    ): GoalProgress {
        val current = when (goal.type) {
            "STRENGTH" -> currentOneRm(goal.exerciseName ?: "", setLogs)
            "WEIGHT" -> profile.weightKg
            "MEASURE" -> currentMeasure(goal.measureField ?: "", measurements)
            "HABIT" -> currentHabit(goal.title, logs)
            else -> 0.0
        }

        val target = goal.targetValue
        val isAchieved = when {
            goal.type == "WEIGHT" && target < current -> current <= target
            goal.type == "MEASURE" && target < current -> current <= target
            goal.type == "STRENGTH" -> current >= target
            else -> current >= target
        }

        val percent = if (isAchieved) 1f else {
            val start = when (goal.type) {
                "STRENGTH" -> current.coerceAtLeast(1.0)
                "WEIGHT" -> current
                "MEASURE" -> current
                "HABIT" -> current
                else -> current
            }
            // прогресс — от текущего к целевому
            if (start == target) 1f else {
                val numerator = if (goal.type == "WEIGHT" || goal.type == "MEASURE") {
                    // для уменьшения: чем ближе к цели, тем больше %
                    (start - current + 0.001) / (start - target + 0.001)
                } else {
                    (current - start * 0.0) / (target - start * 0.0).coerceAtLeast(0.001)
                }
                0f
            }
        }

        // Упрощённый расчёт прогресса: для силовых и привычек — current/target;
        // для веса и замеров — от стартового к целевому (стартовое = первое значение в истории)
        val percentFinal: Float = when (goal.type) {
            "STRENGTH", "HABIT" -> {
                if (current >= target) 1f
                else (current / target.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
            }
            "WEIGHT" -> weightProgressPercent(current, target, weightLogs, goal.createdAt)
            "MEASURE" -> measureProgressPercent(current, target, measurements, goal.createdAt)
            else -> 0f
        }

        // Сколько недель до дедлайна
        val now = System.currentTimeMillis()
        val weeksRemaining = goal.targetDate?.let {
            ((it - now) / (DAYS_PER_WEEK * 24 * 3600 * 1000L)).toInt().coerceAtLeast(0)
        }

        // Необходимый темп в неделю
        val requiredPerWeek = weeksRemaining?.takeIf { it > 0 }?.let {
            (target - current) / it
        }

        // Реалистичность
        val realisticThreshold = when (goal.type) {
            "STRENGTH" -> STRENGTH_REALISTIC_KG_PER_WEEK
            "WEIGHT" -> WEIGHT_REALISTIC_KG_PER_WEEK
            "MEASURE" -> MEASURE_REALISTIC_CM_PER_WEEK
            "HABIT" -> 10.0 // привычки — почти всегда реалистичны
            else -> 999.0
        }
        val isRealistic = requiredPerWeek?.let { abs(it) <= realisticThreshold } ?: true

        // Прогноз даты (по текущему темпу)
        val forecastDate = forecastDateFor(goal, current, target, weightLogs, setLogs)

        // План
        val plan = buildPlan(goal, current, target, weeksRemaining, requiredPerWeek, isRealistic)

        return GoalProgress(
            goal = goal,
            currentValue = current,
            targetValue = target,
            percent = percentFinal,
            isAchieved = isAchieved,
            weeksRemaining = weeksRemaining,
            requiredPerWeek = requiredPerWeek,
            isRealistic = isRealistic,
            forecastDate = forecastDate,
            plan = plan
        )
    }

    // ============================ ТЕКУЩИЕ ЗНАЧЕНИЯ ============================

    private fun currentOneRm(exerciseName: String, setLogs: List<SetLogEntity>): Double {
        val sets = setLogs.filter { it.exerciseName == exerciseName }
        if (sets.isEmpty()) return 0.0
        val byEntry = sets.groupBy { it.entryId }
        val bests = byEntry.values.toList().takeLast(5).mapNotNull { group ->
            group.maxByOrNull { OneRepMax.epley(it.weightKg, it.reps) }
        }
        if (bests.isEmpty()) return 0.0
        return OneRepMax.estimate(bests.map { it.weightKg to it.reps })
    }

    private fun currentMeasure(field: String, measurements: List<MeasurementEntity>): Double {
        val sorted = measurements.sortedByDescending { it.date }
        for (m in sorted) {
            val value = when (field) {
                "waist" -> m.waistCm
                "chest" -> m.chestCm
                "hip" -> m.hipCm
                "arm" -> m.leftArmCm?.let { l ->
                    m.rightArmCm?.let { r -> (l + r) / 2.0 } ?: l
                }
                "thigh" -> m.leftThighCm?.let { l ->
                    m.rightThighCm?.let { r -> (l + r) / 2.0 } ?: l
                }
                else -> null
            }
            if (value != null) return value
        }
        return 0.0
    }

    private fun currentHabit(title: String, logs: List<LogEntity>): Double {
        val weekStart = startOfWeek()
        return when {
            title.contains("трениров", true) ->
                logs.count { it.completed && it.date >= weekStart }.toDouble()
            else -> 0.0
        }
    }

    // ============================ ПРОЦЕНТ ============================

    private fun weightProgressPercent(
        current: Double, target: Double,
        logs: List<WeightLogEntity>, createdAt: Long
    ): Float {
        val relevant = logs.filter { it.date >= createdAt }.sortedBy { it.date }
        val start = relevant.firstOrNull()?.weightKg ?: return if (current == target) 1f else 0f
        if (start == target) return 1f
        val total = start - target
        val done = start - current
        return (done / total).toFloat().coerceIn(0f, 1f)
    }

    private fun measureProgressPercent(
        current: Double, target: Double,
        measurements: List<MeasurementEntity>, createdAt: Long
    ): Float {
        if (current == target) return 1f
        return if (target < current) {
            // например, талия с 90 до 80: прогресс = (90 - current) / (90 - 80)
            val start = current + abs(target - current) * 0.2 // примерное стартовое
            val done = start - current
            val total = start - target
            (done / total.coerceAtLeast(0.01)).toFloat().coerceIn(0f, 1f)
        } else {
            (current / target.coerceAtLeast(0.01)).toFloat().coerceIn(0f, 1f)
        }
    }

    // ============================ ПРОГНОЗ ============================

    private fun forecastDateFor(
        goal: GoalEntity, current: Double, target: Double,
        weightLogs: List<WeightLogEntity>, setLogs: List<SetLogEntity>
    ): Long? {
        val now = System.currentTimeMillis()
        if (current == target) return now

        return when (goal.type) {
            "WEIGHT" -> {
                val sorted = weightLogs.sortedBy { it.date }
                if (sorted.size < 3) return null
                val firstDate = sorted.first().date
                val xs = sorted.map { (it.date - firstDate) / 86_400_000.0 }
                val ys = sorted.map { it.weightKg }
                val n = xs.size
                val sumX = xs.sum()
                val sumY = ys.sum()
                val sumXY = xs.zip(ys).sumOf { (x, y) -> x * y }
                val sumX2 = xs.sumOf { it * it }
                val denom = n * sumX2 - sumX * sumX
                if (denom == 0.0) return null
                val slope = (n * sumXY - sumX * sumY) / denom
                if (slope == 0.0) return null
                val daysNeeded = (target - current) / slope
                if (daysNeeded < 0) null
                else now + (daysNeeded * 86_400_000.0).toLong()
            }
            "STRENGTH" -> {
                // Оценка: +2.5 кг/нед (compound) или +1 кг/нед (isolation)
                val info = ExerciseLibrary.info(goal.exerciseName ?: "")
                val perWeek = if (info?.compound == true) 2.5 else 1.0
                val weeksNeeded = abs(target - current) / perWeek
                if (weeksNeeded <= 0) now else now + (weeksNeeded * 7 * 86_400_000.0).toLong()
            }
            else -> null
        }
    }

    // ============================ ПЛАН ============================

    private fun buildPlan(
        goal: GoalEntity,
        current: Double,
        target: Double,
        weeksRemaining: Int?,
        requiredPerWeek: Double?,
        isRealistic: Boolean
    ): List<String> {
        val plan = mutableListOf<String>()

        if (abs(current - target) < 0.01) {
            plan += "🎉 Цель достигнута! Можно архивировать или поставить новую."
            return plan
        }

        when (goal.type) {
            "STRENGTH" -> {
                val info = ExerciseLibrary.info(goal.exerciseName ?: "")
                val compound = info?.compound == true
                val step = if (compound) 2.5 else 1.0
                plan += "Текущий 1RM: ${"%.1f".format(current)} кг → цель: ${"%.1f".format(target)} кг"
                if (requiredPerWeek != null) {
                    plan += "Нужно: ${"%+.2f".format(requiredPerWeek)} кг/нед"
                } else {
                    plan += "Оптимальный темп: +$step кг в неделю (${if (compound) "базовое" else "изоляция"})"
                }
                if (!isRealistic && requiredPerWeek != null) {
                    plan += "⚠️ Темп слишком быстрый — увеличь срок или снизь цель"
                }
                plan += "Тренируйся 3 раза в неделю, RPE 7–8 в рабочих подходах"
                plan += "Добавляй +$step кг каждую неделю, когда все подходы выполнены в верхней границе повторений"
                plan += "При RPE ≥ 9 — оставь вес на неделю или сделай разгрузку"
            }
            "WEIGHT" -> {
                val diff = target - current
                val direction = if (diff < 0) "похудение" else "набор"
                plan += "Сейчас: ${"%.1f".format(current)} кг → цель: ${"%.1f".format(target)} кг"
                if (requiredPerWeek != null) {
                    plan += "Нужно: ${"%+.2f".format(requiredPerWeek)} кг/нед"
                }
                if (!isRealistic && requiredPerWeek != null) {
                    plan += "⚠️ Слишком быстрый темп — это опасно для здоровья. Расширь срок."
                                } else if (direction == "похудение") {
                    val kcalPerDay = ((requiredPerWeek ?: 0.5) * 7700 / 7).toInt()
                    plan += "Дефицит ~$kcalPerDay ккал/сутки"
                    plan += "Белок 2.0 г/кг — ${(current * 2).toInt()} г/день"
                    plan += "Кардио 2–3 раза в неделю по 20–30 минут"
                } else {
                    val kcalPerDay = ((requiredPerWeek ?: 0.25) * 7700 / 7).toInt()
                    plan += "Профицит ~$kcalPerDay ккал/сутки"
                    plan += "Белок 1.8 г/кг — ${(current * 1.8).toInt()} г/день"
                    plan += "4–5 приёмов пищи, не пропускай завтрак"
                }
                plan += "Взвешивайся утром натощак, 3–7 раз в неделю — так динамика точнее"
            }
            "MEASURE" -> {
                val fieldLabel = when (goal.measureField) {
                    "waist" -> "Талия"
                    "chest" -> "Грудь"
                    "hip" -> "Бёдра"
                    "arm" -> "Бицепс"
                    "thigh" -> "Бедро"
                    else -> "Замер"
                }
                plan += "$fieldLabel: ${"%.1f".format(current)} → ${"%.1f".format(target)} см"
                if (requiredPerWeek != null) {
                    plan += "Нужно: ${"%+.2f".format(requiredPerWeek)} см/нед"
                }
                if (!isRealistic && requiredPerWeek != null) {
                    plan += "⚠️ Темп слишком быстрый — замеры меняются медленнее, чем вес"
                }
                plan += "Замеряй один раз в неделю, утром, в одинаковых условиях"
                plan += "Работай над общей целью: тренировки + питание + сон"
            }
            "HABIT" -> {
                plan += "Сейчас: ${current.toInt()} → цель: ${target.toInt()}"
                if (goal.title.contains("трениров", true)) {
                    plan += "Спланируй тренировки на неделю заранее — в календаре или в заметках"
                    plan += "Напоминания в приложении помогут не забыть"
                    plan += "Начни с коротких тренировок, если тяжело — 20–30 минут уже хорошо"
                    plan += "Не пропускай 2 раза подряд — это главное правило привычки"
                }
            }
        }
        return plan
    }

    private fun startOfWeek(): Long {
        val cal = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.DAY_OF_WEEK, java.util.Calendar.MONDAY)
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    /** Список доступных упражнений для силовых целей (из библиотеки). */
    fun availableStrengthExercises(): List<String> =
        ExerciseLibrary.all.keys.filter { ExerciseLibrary.info(it)?.compound == true }
            .sorted()

    /** Список доступных полей для целей-замеров. */
    fun availableMeasureFields(): List<Pair<String, String>> = listOf(
        "waist" to "Талия, см",
        "chest" to "Грудь, см",
        "hip" to "Бёдра (обхват), см",
        "arm" to "Бицепс (среднее), см",
        "thigh" to "Бедро (среднее), см"
    )
}
