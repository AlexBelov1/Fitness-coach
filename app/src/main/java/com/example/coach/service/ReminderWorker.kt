package com.example.coach.service

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.coach.ui.MainActivity
import java.util.Calendar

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
        schedule(ctx, "training", trainingHour, 0,
            "Пора тренироваться 💪", "Открой приложение и запиши подходы.", 1001)
        schedule(ctx, "weighin", 8, 0,
            "Запиши вес", "Утреннее взвешивание — лучший момент для точных данных.", 1002)
        schedule(ctx, "weekly_review", 10, Calendar.MONDAY,
            "Итоги недели", "Проверь прогресс и скорректируй программу.", 1003)
    }

    fun scheduleInternal(
        ctx: Context, tag: String, hour: Int, dayOfWeek: Int,
        title: String, text: String, requestCode: Int
    ) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(ctx, ReminderReceiver::class.java).apply {
            putExtra("title", title)
            putExtra("text", text)
            putExtra("tag", tag)
            putExtra("hour", hour)
            putExtra("dayOfWeek", dayOfWeek)
            putExtra("requestCode", requestCode)
            action = "coach.reminder.$tag"
        }
        val pi = PendingIntent.getBroadcast(
            ctx, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val target = computeNextTime(hour, dayOfWeek)

        try {
            if (Build.VERSION.SDK_INT >= 31 && am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, target, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, target, pi)
            }
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, target, pi)
        }
    }

    private fun schedule(
        ctx: Context, tag: String, hour: Int, dayOfWeek: Int,
        title: String, text: String, requestCode: Int
    ) {
        scheduleInternal(ctx, tag, hour, dayOfWeek, title, text, requestCode)
    }

    private fun computeNextTime(hour: Int, dayOfWeek: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (dayOfWeek in 1..7) {
                val current = get(Calendar.DAY_OF_WEEK)
                var delta = dayOfWeek - current
                if (delta < 0 || (delta == 0 && before(now))) delta += 7
                add(Calendar.DAY_OF_YEAR, delta)
            } else if (before(now)) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return target.timeInMillis
    }
}

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("title") ?: "Тренер"
        val text = intent.getStringExtra("text") ?: ""

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context, 0, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        val canPost = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

        if (canPost) {
            NotificationManagerCompat.from(context)
                .notify(title.hashCode(), notif)
        }

        // Перепланировать следующее срабатывание
        val tag = intent.getStringExtra("tag") ?: return
        val hour = intent.getIntExtra("hour", 19)
        val dayOfWeek = intent.getIntExtra("dayOfWeek", 0)
        val requestCode = intent.getIntExtra("requestCode", tag.hashCode())
        ReminderScheduler.scheduleInternal(
            context, tag, hour, dayOfWeek, title, text, requestCode
        )
    }
}
