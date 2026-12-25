package com.example.coach.domain

import com.example.coach.data.ExerciseLibrary
import com.example.coach.data.db.SetLogEntity
import kotlin.math.abs

data class BalanceRatio(
    val code: String,
    val name: String,
    val leftLabel: String,
    val rightLabel: String,
    val leftValue: Double,
    val rightValue: Double,
    val actualRatio: Double,
    val targetMin: Double,
    val targetMax: Double,
    val status: BalanceStatus,
    val advice: String
)

enum class BalanceStatus { OK, WARNING, CRITICAL }

object StructuralBalanceEngine {

    /** Группы мышц, которые используем для анализа. */
    private const val QUADS = "квадрицепс"
    private const val HAMSTRINGS = "бицепс бедра"
    private const val CHEST = "грудь"
    private const val BACK = "спина"
    private const val TRICEPS = "трицепс"
    private const val BICEPS = "бицепс"

    /**
     * Анализирует структурный баланс за последние [days] дней.
     */
    fun analyze(setLogs: List<SetLogEntity>, days: Int = 30): List<BalanceRatio> {
        val cutoff = System.currentTimeMillis() - days * 24L * 3600 * 1000
        val recent = setLogs.filter { it.entryId > 0 } // entryId > 0 — реальные записи

        // Считаем объём по группам мышц
        val volumeByGroup = mutableMapOf<String, Double>()
        for (sl in recent) {
            val info = ExerciseLibrary.info(sl.exerciseName) ?: continue
            val effectiveReps = if (sl.repsLeft != null && sl.repsRight != null) {
                (sl.repsLeft + sl.repsRight).toDouble()
            } else {
                sl.reps.toDouble()
            }
            val vol = sl.sets * effectiveReps * sl.weightKg
            for (muscle in info.primaryMuscles) {
                val group = mapMuscleToGroup(muscle.lowercase()) ?: continue
                volumeByGroup[group] = (volumeByGroup[group] ?: 0.0) + vol
            }
        }

        val quadsVol = volumeByGroup[QUADS] ?: 0.0
        val hamsVol = volumeByGroup[HAMSTRINGS] ?: 0.0
        val chestVol = volumeByGroup[CHEST] ?: 0.0
        val backVol = volumeByGroup[BACK] ?: 0.0
        val tricepsVol = volumeByGroup[TRICEPS] ?: 0.0
        val bicepsVol = volumeByGroup[BICEPS] ?: 0.0

        val result = mutableListOf<BalanceRatio>()

        // 1. H:Q (бицепс бедра / квадрицепс)
        if (quadsVol > 0 && hamsVol > 0) {
            val ratio = hamsVol / quadsVol
            val (status, advice) = when {
                ratio < 0.55 -> BalanceStatus.CRITICAL to
                    "Критически слабые бицепсы бедра. Добавь румынскую тягу и сгибания ног."
                ratio < 0.60 -> BalanceStatus.WARNING to
                    "Бицепс бедра слабее нормы. Увеличь объём на заднюю поверхность бедра."
                ratio > 0.85 -> BalanceStatus.WARNING to
                    "Бицепс бедра сильно доминирует. Добавь приседания и жим ногами."
                else -> BalanceStatus.OK to "Соотношение в норме — продолжай."
            }
            result += BalanceRatio(
                code = "HQ",
                name = "H:Q (бицепс бедра / квадрицепс)",
                leftLabel = "Квадрицепс",
                rightLabel = "Бицепс бедра",
                leftValue = quadsVol,
                rightValue = hamsVol,
                actualRatio = ratio,
                targetMin = 0.60,
                targetMax = 0.80,
                status = status,
                advice = advice
            )
        } else if (quadsVol > 0 && hamsVol == 0.0) {
            result += BalanceRatio(
                code = "HQ",
                name = "H:Q (бицепс бедра / квадрицепс)",
                leftLabel = "Квадрицепс",
                rightLabel = "Бицепс бедра",
                leftValue = quadsVol,
                rightValue = 0.0,
                actualRatio = 0.0,
                targetMin = 0.60,
                targetMax = 0.80,
                status = BalanceStatus.CRITICAL,
                advice = "Бицепс бедра не тренируется! Добавь румынскую тягу и сгибания ног."
            )
        }

        // 2. Push:Pull (жимы / тяги)
        val pushVol = chestVol + tricepsVol
        val pullVol = backVol + bicepsVol
        if (pushVol > 0 && pullVol > 0) {
            val ratio = pullVol / pushVol // >1 = тяги больше
            val (status, advice) = when {
                ratio < 0.8 -> BalanceStatus.CRITICAL to
                    "Тяги сильно отстают. Добавь подтягивания и тягу в наклоне."
                ratio < 1.0 -> BalanceStatus.WARNING to
                    "Тяги меньше жимов. Увеличь объём на спину и бицепс."
                ratio > 2.0 -> BalanceStatus.WARNING to
                    "Тяги сильно доминируют. Добавь жимы и отжимания."
                else -> BalanceStatus.OK to "Баланс жимов и тяг в норме."
            }
            result += BalanceRatio(
                code = "PUSH_PULL",
                name = "Жимы / Тяги",
                leftLabel = "Жимы",
                rightLabel = "Тяги",
                leftValue = pushVol,
                rightValue = pullVol,
                actualRatio = ratio,
                targetMin = 1.0,
                targetMax = 1.5,
                status = status,
                advice = advice
            )
        } else if (pushVol > 0 && pullVol == 0.0) {
            result += BalanceRatio(
                code = "PUSH_PULL",
                name = "Жимы / Тяги",
                leftLabel = "Жимы",
                rightLabel = "Тяги",
                leftValue = pushVol,
                rightValue = 0.0,
                actualRatio = 0.0,
                targetMin = 1.0,
                targetMax = 1.5,
                status = BalanceStatus.CRITICAL,
                advice = "Нет тренировок на тяги! Добавь подтягивания и тягу в наклоне."
            )
        }

        // 3. Biceps:Triceps
        if (bicepsVol > 0 && tricepsVol > 0) {
            val ratio = bicepsVol / tricepsVol
            val (status, advice) = when {
                ratio < 0.6 -> BalanceStatus.WARNING to
                    "Бицепс слабее трицепса. Добавь подъёмы на бицепс."
                ratio > 1.4 -> BalanceStatus.WARNING to
                    "Бицепс доминирует. Добавь французский жим и разгибания."
                else -> BalanceStatus.OK to "Соотношение бицепса и трицепса в норме."
            }
            result += BalanceRatio(
                code = "BICEP_TRICEP",
                name = "Бицепс / Трицепс",
                leftLabel = "Трицепс",
                rightLabel = "Бицепс",
                leftValue = tricepsVol,
                rightValue = bicepsVol,
                actualRatio = ratio,
                targetMin = 0.8,
                targetMax = 1.2,
                status = status,
                advice = advice
            )
        }

        return result
    }

    private fun mapMuscleToGroup(m: String): String? = when {
        m.contains("quadriceps") || m.contains("quads") -> QUADS
        m.contains("hamstring") -> HAMSTRINGS
        m.contains("chest") || m.contains("pectoral") -> CHEST
        m.contains("back") || m.contains("lats") || m.contains("trapezius") -> BACK
        m.contains("triceps") -> TRICEPS
        m.contains("biceps") -> BICEPS
        else -> null
    }
}
