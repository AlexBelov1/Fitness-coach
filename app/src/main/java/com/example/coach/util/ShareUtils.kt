package com.example.coach.util

import android.content.Context
import android.content.Intent
import com.example.coach.data.ExerciseLibrary
import com.example.coach.data.db.AchievementEntity
import com.example.coach.data.db.LogEntity
import com.example.coach.data.db.ProfileEntity
import com.example.coach.data.db.SetLogEntity
import com.example.coach.data.db.WeightLogEntity
import com.example.coach.domain.AchievementEngine
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ShareUtils {

    /** Шаринг общим системным диалогом. */
    fun shareText(context: Context, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Поделиться"))
    }

    /** Текст для шаринга общего прогресса (из профиля). */
    fun buildProgressShareText(
        profile: ProfileEntity,
        weights: List<WeightLogEntity>,
        setLogs: List<SetLogEntity>,
        logs: List<LogEntity>
    ): String {
        val sb = StringBuilder()
        sb.append("💪 Мой прогресс в приложении «Тренер»\n\n")

        // Стрик
        if (profile.streak > 0) {
            sb.append("🔥 Стрик: ${profile.streak} дн. (рекорд ${profile.bestStreak})\n")
        }

        // Вес
        val sortedWeights = weights.sortedBy { it.date }
        if (sortedWeights.size >= 2) {
            val first = sortedWeights.first().weightKg
            val last = sortedWeights.last().weightKg
            val diff = last - first
            val sign = if (diff >= 0) "+" else ""
            sb.append("⚖️ Вес: ${"%.1f".format(last)} кг ($sign${"%.1f".format(diff)} кг)\n")
        }

        // Тренировки
        val completedCount = logs.count { it.completed }
        if (completedCount > 0) {
            sb.append("🏋️ Тренировок: $completedCount\n")
        }

        // Топ-3 PR
        val prs = computeTopPRs(setLogs, limit = 3)
        if (prs.isNotEmpty()) {
            sb.append("\n🏆 Личные рекорды:\n")
            prs.forEach { (name, value) ->
                val info = ExerciseLibrary.info(name)
                val displayName = info?.nameRu ?: name
                val isTime = ExerciseLibrary.isTimeBased(name)
                if (isTime) {
                    sb.append("• $displayName: ${value.toInt()} сек\n")
                } else {
                    sb.append("• $displayName: ${"%.1f".format(value)} кг\n")
                }
            }
        }

        sb.append("\n#Тренер #фитнес #прогресс")
        return sb.toString()
    }

    /** Текст для шаринга недельного отчёта. */
    fun buildWeeklyReportShareText(
        profile: ProfileEntity,
        logsThisWeek: List<LogEntity>,
        prevLogs: List<LogEntity>,
        totalVolume: Double,
        avgRpe: Double?,
        weightChange: Double?,
        newPRs: List<Pair<String, Double>>
    ): String {
        val sb = StringBuilder()
        sb.append("📊 Моя неделя в приложении «Тренер»\n\n")

        // Тренировки
        sb.append("🏋️ Тренировок: ${logsThisWeek.size} / ${profile.daysPerWeek}\n")
        if (prevLogs.isNotEmpty()) {
            val delta = logsThisWeek.size - prevLogs.size
            val sign = if (delta >= 0) "+" else ""
            sb.append("   (на прошлой неделе: ${prevLogs.size}, $sign$delta)\n")
        }

        // Объём
        if (totalVolume > 0) {
            sb.append("📈 Объём: ${totalVolume.toInt()} у.е.\n")
        }

        // RPE
        avgRpe?.let {
            sb.append("💪 Средний RPE: ${"%.1f".format(it)}\n")
        }

        // Вес
        weightChange?.let {
            val sign = if (it >= 0) "+" else ""
            sb.append("⚖️ Вес: $sign${"%.1f".format(it)} кг за неделю\n")
        }

        // Стрик
        if (profile.streak > 0) {
            sb.append("🔥 Стрик: ${profile.streak} дн.\n")
        }

        // Новые PR
        if (newPRs.isNotEmpty()) {
            sb.append("\n🏆 Новые рекорды:\n")
            newPRs.take(5).forEach { (name, value) ->
                val info = ExerciseLibrary.info(name)
                val displayName = info?.nameRu ?: name
                sb.append("• $displayName: ${"%.1f".format(value)} кг\n")
            }
        }

        sb.append("\n#Тренер #фитнес")
        return sb.toString()
    }

    /** Текст для шаринга достижения. */
    fun buildAchievementShareText(achievement: AchievementEntity): String {
        val info = AchievementEngine.all.firstOrNull { it.code == achievement.code }
        val title = info?.title ?: achievement.code
        val desc = info?.description ?: ""
        val dateFmt = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
        val date = dateFmt.format(Date(achievement.unlockedAt))

        return "🏆 Достижение разблокировано!\n\n" +
            "$title\n$desc\n\n" +
            "Получено: $date\n\n" +
            "#Тренер #достижение"
    }

    private fun computeTopPRs(setLogs: List<SetLogEntity>, limit: Int = 3): List<Pair<String, Double>> {
        val result = mutableMapOf<String, Double>()
        setLogs.groupBy { it.exerciseName }.forEach { (name, sets) ->
            val isTime = ExerciseLibrary.isTimeBased(name)
            val best = if (isTime) sets.maxOfOrNull { it.reps.toDouble() } ?: 0.0
            else sets.maxOfOrNull { it.weightKg } ?: 0.0
            if (best > 0.0) result[name] = best
        }
        return result.entries
            .sortedByDescending { it.value }
            .take(limit)
            .map { it.key to it.value }
    }
}
