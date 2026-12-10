package com.example.coach.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import java.util.Calendar
import java.util.concurrent.TimeUnit

const val CHANNEL_ID = "coach_reminders"

object ReminderScheduler {

    fun createChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val ch = NotificationChannel(
                CHANNEL_ID, "Напоминания", NotificationManager.IMPORTANCE_DEFAULT
            )
            ctx.getSystemService(NotificationManager::class.java)
                .createNotificationChannel(ch)
        }
    }

    fun scheduleAll(ctx: Context, trainingHour: Int) {
        schedule(
            ctx, "training", trainingHour, 0,
            "Пора тренироваться 💪",
            "Открой приложение и запиши подходы."
        )
        schedule(
            ctx, "weighin", 8, 0,
            "Запиши вес",
            "Утреннее взвешивание — лучший момент для точных данных."
        )
        schedule(
            ctx, "weekly_review", 10, Calendar.MONDAY,
            "Итоги недели",
            "Проверь прогресс и скорректируй программу."
        )
    }

    private fun schedule(
        ctx: Context,
        tag: String,
        hour: Int,
        dayOfWeek: Int,
        title: String,
        text: String
    ) {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            if (dayOfWeek in 1..7) {
                val current = get(Calendar.DAY_OF_WEEK)
                var delta = dayOfWeek - current
                if (delta < 0 || (delta == 0 && before(now))) delta += 7
                add(Calendar.DAY_OF_YEAR, delta)
            } else if (before(now)) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        val period = if (dayOfWeek in 1..7) 7L else 1L
        val data = workDataOf("title" to title, "text" to text)
        val req = PeriodicWorkRequestBuilder<ReminderWorker>(period, TimeUnit.DAYS)
            .setInitialDelay(
                target.timeInMillis - now.timeInMillis,
                TimeUnit.MILLISECONDS
            )
            .setInputData(data)
            .build()
        WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(
            "reminder_$tag", ExistingPeriodicWorkPolicy.UPDATE, req
        )
    }
}

class ReminderWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {

    override fun doWork(): Result {
        val title = inputData.getString("title") ?: "Тренер"
        val text = inputData.getString("text") ?: ""

        val notif = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .build()

        val canPost = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(
                applicationContext,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

        if (canPost) {
            NotificationManagerCompat.from(applicationContext)
                .notify(title.hashCode(), notif)
        }
        return Result.success()
    }
}
