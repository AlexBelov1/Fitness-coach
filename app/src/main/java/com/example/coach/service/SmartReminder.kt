package com.example.coach.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.coach.data.db.AppDatabase
import com.example.coach.domain.OneRepMax
import java.util.Calendar
import java.util.concurrent.TimeUnit

object SmartReminderEngine {

    const val CHANNEL_SMART = "smart_reminders"

    data class Reminder(
        val type: String,
        val title: String,
        val text: String,
        val priority: Int
    )

    suspend fun check(context: Context): List<Reminder> {
        val db = AppDatabase.get(context)
        val profile = db.profile().get() ?: return emptyList()
        val now = Calendar.getInstance()
        val hour = now.get(Calendar.HOUR_OF_DAY)

        if (hour < 8 || hour >= 22) return emptyList()

        val result = mutableListOf<Reminder>()
        val dayStart = todayStart()
        val dayEnd = dayStart + 24 * 3600 * 1000L

        // ===== 1. ВОДА =====
        if (profile.smartWaterEnabled && hour in 12..20) {
            val water = db.waterDao().getForDay(dayStart)?.totalMl ?: 0
            if (water < profile.waterGoalMl / 2) {
                val remaining = profile.waterGoalMl - water
                result += Reminder(
                    type = "water",
                    title = "💧 Пора выпить воды",
                    text = "Выпито $water мл из ${profile.waterGoalMl}. Осталось $remaining мл.",
                    priority = 2
                )
            }
        }

        // ===== 2. ВЕС =====
        if (profile.smartWeighinEnabled && hour in 8..11) {
            val allWeights = db.weightLog().all()
            val lastWeight = allWeights.lastOrNull()?.date
            val daysSince = if (lastWeight != null) {
                ((System.currentTimeMillis() - lastWeight) / (24 * 3600 * 1000L)).toInt()
            } else 999
            if (daysSince >= 7) {
                result += Reminder(
                    type = "weighin",
                    title = "⚖️ Запиши вес",
                    text = "Вес не записан $daysSince дн. Взвешивание раз в неделю — лучший способ следить за прогрессом.",
                    priority = 2
                )
            }
        }

        // ===== 3. ЧЕК-ИН =====
        if (profile.smartCheckInEnabled && hour in 8..12) {
            val hasCheckIn = db.checkInDao().getForDay(dayStart) != null
            if (!hasCheckIn) {
                result += Reminder(
                    type = "checkin",
                    title = "🔋 Как ты сегодня?",
                    text = "Заполни утренний чек-ин — тренер подстроит нагрузку под самочувствие.",
                    priority = 3
                )
            }
        }

        // ===== 4. ТРЕНИРОВКА =====
        if (profile.smartWorkoutEnabled && hour in 17..20) {
            val program = db.program().latest()
            if (program != null) {
                val days = db.day().forProgram(program.id)
                val logs = db.log().all()
                val hasLogToday = logs.any { it.date >= dayStart && it.completed }
                if (!hasLogToday && days.isNotEmpty()) {
                    val idx = logs.size % days.size
                    val today = days[idx]
                    result += Reminder(
                        type = "workout",
                        title = "🏋️ Тренировка ждёт",
                        text = "Сегодня по плану: ${today.name}. Не забудь отметить подходы.",
                        priority = 1
                    )
                }
            }
        }

        // ===== 5. РАЗГРУЗКА =====
        if (profile.smartDeloadEnabled) {
            val logs = db.log().all().filter { it.completed }
            if (logs.size >= 6) {
                val first3 = logs.take(3).map { it.rpe }.average()
                val last3 = logs.takeLast(3).map { it.rpe }.average()
                if (last3 > first3 + 0.8 && last3 >= 8.5) {
                    result += Reminder(
                        type = "deload",
                        title = "😴 Пора разгрузиться",
                        text = "RPE растёт (${"%.1f".format(first3)} → ${"%.1f".format(last3)}). " +
                            "Сделай разгрузочную неделю: −40% объёма.",
                        priority = 1
                    )
                }
            }
        }

        // ===== 6. БЕЛОК =====
        if (profile.smartProteinEnabled && hour in 16..20) {
            val todayFood = db.foodDao().allEntries().filter { it.date in dayStart until dayEnd }
            val proteinToday = todayFood.sumOf { it.proteins }
            val proteinTarget = profile.weightKg * if (profile.goal == "FAT_LOSS") 2.0 else 1.8
            if (todayFood.isNotEmpty() && proteinToday < proteinTarget * 0.6) {
                val remaining = (proteinTarget - proteinToday).toInt()
                result += Reminder(
                    type = "protein",
                    title = "🥩 Добавь белок",
                    text = "Съедено ${proteinToday.toInt()} г из ${proteinTarget.toInt()} г. Не хватает ~$remaining г. " +
                        "Порция творога, яиц или протеина — и ты в норме.",
                    priority = 2
                )
            }
        }

        // ===== 7. СТРИК ПОД УГРОЗОЙ =====
        if (profile.smartStreakEnabled && profile.streak >= 3 && hour in 18..21) {
            val hasLogToday = db.log().all().any { it.date >= dayStart && it.completed }
            if (!hasLogToday) {
                result += Reminder(
                    type = "streak_guard",
                    title = "🔥 Не потеряй стрик!",
                    text = "Твой стрик ${profile.streak} дн. Отметь тренировку сегодня, чтобы сохранить его.",
                    priority = 1
                )
            }
        }

        // ===== 8. ПРОПУСК ТРЕНИРОВОК =====
        if (profile.smartMissedEnabled) {
            val lastCompleted = db.log().all().filter { it.completed }.maxByOrNull { it.date }
            if (lastCompleted != null) {
                val daysSince = ((System.currentTimeMillis() - lastCompleted.date) / (24 * 3600 * 1000L)).toInt()
                if (daysSince >= 5 && daysSince < 14) {
                    result += Reminder(
                        type = "missed_workout",
                        title = "🏋️ Возвращайся!",
                        text = "Ты не тренировался $daysSince дн. Не пропускай 2 раза подряд — начни сегодня.",
                        priority = 1
                    )
                }
            }
        }

        // ===== 9. СТАГНАЦИЯ ВЕСА =====
        if (profile.smartStagnationEnabled) {
            val allSets = db.setLog().all()
            val allLogs = db.log().all()
            val threeWeeksAgo = System.currentTimeMillis() - 21L * 24 * 3600 * 1000
            val recentLogIds = allLogs.filter { it.date >= threeWeeksAgo }.map { it.id }.toSet()

            var stagnationReminder: Reminder? = null
                        allSets.filter { it.entryId in recentLogIds }
                .groupBy { it.exerciseName }
                .forEach { (name, sets) ->
                    if (stagnationReminder != null) return@forEach
                    val exerciseLogs: List<Pair<Long, List<com.example.coach.data.db.SetLogEntity>>> =
                        sets.groupBy { it.entryId }
                            .entries
                            .sortedBy { it.key }
                            .map { it.key to it.value }
                    if (exerciseLogs.size >= 4) {
                        val lastFourWeights = exerciseLogs.takeLast(4).mapNotNull { (_, group) ->
                            group.maxByOrNull { it.weightKg }?.weightKg
                        }
                        if (lastFourWeights.size == 4 &&
                            lastFourWeights.distinct().size == 1 &&
                            lastFourWeights.first() > 0
                        ) {
                            val info = com.example.coach.data.ExerciseLibrary.info(name)
                            val displayName = info?.nameRu ?: name
                            stagnationReminder = Reminder(
                                type = "stagnation",
                                title = "📊 Пора менять вес",
                                text = "$displayName: ${lastFourWeights.first()} кг не меняется 3 недели. " +
                                    "Попробуй +2.5 кг и следи за RPE.",
                                priority = 3
                            )
                        }
                    }
                }
            stagnationReminder?.let { result += it }
        }

        // ===== 10. ЦЕЛЬ БЛИЗКО =====
        if (profile.smartGoalEnabled) {
            try {
                val goals = db.goalDao().all().filter { !it.isArchived }
                goals.forEach { goal ->
                    val current = when (goal.type) {
                        "WEIGHT" -> profile.weightKg
                        "STRENGTH" -> {
                            val sets = db.setLog().forExercise(goal.exerciseName ?: "")
                            val bests = sets.groupBy { it.entryId }.values
                                .takeLast(3)
                                .mapNotNull { group ->
                                    group.maxByOrNull { it.weightKg }?.let {
                                        OneRepMax.epley(it.weightKg, it.reps)
                                    }
                                }
                            if (bests.isNotEmpty()) bests.average() else 0.0
                        }
                        else -> 0.0
                    }
                    val target = goal.targetValue
                    if (current > 0 && target > 0 && goal.type != "WEIGHT") {
                        val progress = current / target
                        if (progress in 0.85..0.99) {
                            result += Reminder(
                                type = "goal_close_${goal.id}",
                                title = "🎯 Цель близко",
                                text = "«${goal.title}» — прогресс ${(progress * 100).toInt()}%. Ещё немного!",
                                priority = 2
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("SmartReminder", "goal close check failed", e)
            }
        }

        return result.sortedBy { it.priority }
    }

    private fun todayStart(): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }
}

/**
 * Анти-спам: одно и то же напоминание — не чаще раза в 4 часа.
 */
object SmartReminderPrefs {
    private const val PREFS = "smart_reminder_prefs"
    private const val MIN_INTERVAL_HOURS = 4L

    fun canSend(context: Context, type: String): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val lastTime = prefs.getLong("last_$type", 0L)
        val elapsed = System.currentTimeMillis() - lastTime
        return elapsed > MIN_INTERVAL_HOURS * 3600 * 1000
    }

    fun markSent(context: Context, type: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putLong("last_$type", System.currentTimeMillis()).apply()
    }
}

class SmartReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val reminders = SmartReminderEngine.check(applicationContext)
            for (r in reminders) {
                if (SmartReminderPrefs.canSend(applicationContext, r.type)) {
                    sendNotification(r)
                    SmartReminderPrefs.markSent(applicationContext, r.type)
                }
            }
            Result.success()
        } catch (e: Exception) {
            Log.e("SmartReminder", "doWork failed", e)
            Result.retry()
        }
    }

    private fun sendNotification(r: SmartReminderEngine.Reminder) {
        val context = applicationContext

        val open = PendingIntent.getActivity(
            context, r.type.hashCode(),
            context.packageManager.getLaunchIntentForPackage(context.packageName),
            PendingIntent.FLAG_IMMUTABLE
        )

        val priority = when (r.priority) {
            1 -> NotificationCompat.PRIORITY_HIGH
            2 -> NotificationCompat.PRIORITY_DEFAULT
            else -> NotificationCompat.PRIORITY_LOW
        }

        val notif = NotificationCompat.Builder(context, SmartReminderEngine.CHANNEL_SMART)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(r.title)
            .setContentText(r.text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(r.text))
            .setPriority(priority)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()

        val canPost = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

        if (canPost) {
            NotificationManagerCompat.from(context).notify(r.type.hashCode(), notif)
        }
    }
}

object SmartReminderScheduler {

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val ch = NotificationChannel(
                SmartReminderEngine.CHANNEL_SMART,
                "Умные напоминания",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Контекстные напоминания: вода, вес, сон, тренировка, белок, стрик"
            }
            context.getSystemService(NotificationManager::class.java)
                .createNotificationChannel(ch)
        }
    }

    fun schedule(context: Context) {
        val req = PeriodicWorkRequestBuilder<SmartReminderWorker>(
            2, TimeUnit.HOURS
        ).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "smart_reminders",
            ExistingPeriodicWorkPolicy.KEEP,
            req
        )
    }
}
