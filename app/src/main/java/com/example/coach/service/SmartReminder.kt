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
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Движок умных напоминаний.
 * Проверяет условия и возвращает список напоминаний, которые стоит показать.
 */
object SmartReminderEngine {

    const val CHANNEL_SMART = "smart_reminders"

    data class Reminder(
        val type: String,     // "water", "weighin", "checkin", "workout", "deload"
        val title: String,
        val text: String,
        val priority: Int     // 1 = high, 2 = medium, 3 = low
    )

    suspend fun check(context: Context): List<Reminder> {
        val db = AppDatabase.get(context)
        val profile = db.profile().get() ?: return emptyList()
        val now = Calendar.getInstance()
        val hour = now.get(Calendar.HOUR_OF_DAY)

        // Тихие часы: 22:00–8:00 — не беспокоим
        if (hour < 8 || hour >= 22) return emptyList()

        val result = mutableListOf<Reminder>()
        val dayStart = todayStart()
        val dayEnd = dayStart + 24 * 3600 * 1000L

        // 1. ВОДА — если после полудня выпито меньше половины нормы
        if (profile.smartWaterEnabled && hour in 12..20) {
            val water = db.waterDao().getForDay(dayStart)?.totalMl ?: 0
            if (water < profile.waterGoalMl / 2) {
                val remaining = profile.waterGoalMl - water
                result += Reminder(
                    type = "water",
                    title = "💧 Пора выпить воды",
                    text = "Выпито $water мл из ${profile.waterGoalMl}. Осталось ${remaining} мл.",
                    priority = 2
                )
            }
        }

        // 2. ВЕС — если не записан больше 7 дней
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

        // 3. ЧЕК-ИН — если утром ещё не заполнен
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

        // 4. ТРЕНИРОВКА — если вечер, а сегодня ещё не отмечена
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

        // 5. РАЗГРУЗКА — если RPE растёт 3 тренировки подряд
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

/**
 * Worker, который запускается каждые 2 часа.
 */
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

/**
 * Планировщик и канал.
 */
object SmartReminderScheduler {

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val ch = NotificationChannel(
                SmartReminderEngine.CHANNEL_SMART,
                "Умные напоминания",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Контекстные напоминания: вода, вес, сон, тренировка"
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
