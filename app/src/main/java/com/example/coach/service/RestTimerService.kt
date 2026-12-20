package com.example.coach.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class RestTimerService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var job: Job? = null
    private var remaining = 0
    private var total = 0
    private var paused = false

    companion object {
        private const val CHANNEL_RUNNING = "rest_timer"
        private const val CHANNEL_FINISHED = "rest_timer_finished"
        private const val NOTIF_ID = 42
        private const val FINISHED_NOTIF_ID = 43
        private val stateListeners = mutableListOf<(Int, Int, Boolean) -> Unit>()

        fun start(ctx: Context, seconds: Int) {
            val i = Intent(ctx, RestTimerService::class.java).putExtra("seconds", seconds)
            if (Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(i)
            else ctx.startService(i)
        }

        fun cancel(ctx: Context) {
            ctx.stopService(Intent(ctx, RestTimerService::class.java))
        }

        fun observe(l: (Int, Int, Boolean) -> Unit) { stateListeners += l }
        fun unobserve(l: (Int, Int, Boolean) -> Unit) { stateListeners -= l }

        private fun emit(rem: Int, tot: Int, paused: Boolean) {
            stateListeners.toList().forEach { it(rem, tot, paused) }
        }
    }

    override fun onCreate() {
        super.onCreate()
        createChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.getBooleanExtra("stop", false) == true) {
            stopSelf()
            return START_NOT_STICKY
        }
        total = intent?.getIntExtra("seconds", 60) ?: 60
        remaining = total
        paused = false
        startForeground(NOTIF_ID, buildRunningNotification())
        scope.launch { tick() }
        return START_NOT_STICKY
    }

    private suspend fun tick() {
        job?.cancel()
        job = scope.launch {
            while (remaining > 0) {
                if (!paused) {
                    remaining--
                    emit(remaining, total, paused)
                    updateRunningNotification()
                }
                delay(1000)
            }
            // Таймер завершён
            playBeep()
            showFinishedNotification()
            emit(0, total, false)
            stopSelf()
        }
    }

    private fun updateRunningNotification() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTIF_ID, buildRunningNotification())
    }

    private fun buildRunningNotification(): Notification {
        val open = PendingIntent.getActivity(
            this, 0, packageManager.getLaunchIntentForPackage(packageName),
            PendingIntent.FLAG_IMMUTABLE
        )
        val stop = PendingIntent.getService(
            this, 1,
            Intent(this, RestTimerService::class.java).putExtra("stop", true),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_RUNNING)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Отдых: ${formatTime(remaining)}")
            .setContentText("Следующий подход")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, "Стоп", stop)
            .setContentIntent(open)
            .build()
    }

    private fun showFinishedNotification() {
        val open = PendingIntent.getActivity(
            this, 2, packageManager.getLaunchIntentForPackage(packageName),
            PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_FINISHED)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("⏰ Время подхода!")
            .setContentText("Отдых окончен — можно делать следующий подход")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(open)
            .build()

        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(FINISHED_NOTIF_ID, notification)
    }

    private fun formatTime(s: Int) = "%02d:%02d".format(s / 60, s % 60)

    private fun playBeep() {
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            RingtoneManager.getRingtone(this, uri)?.play()
        } catch (_: Exception) {}
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = getSystemService(NotificationManager::class.java)

            // Канал для активного таймера (тихий)
            val running = NotificationChannel(
                CHANNEL_RUNNING, "Таймер отдыха", NotificationManager.IMPORTANCE_LOW
            )
            nm.createNotificationChannel(running)

            // Канал для завершения таймера (важный, всплывает в шторке)
            val finished = NotificationChannel(
                CHANNEL_FINISHED, "Таймер отдыха завершён",
                NotificationManager.IMPORTANCE_HIGH
            )
            finished.description = "Уведомление о завершении отдыха между подходами"
            nm.createNotificationChannel(finished)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        job?.cancel()
        scope.cancel()
        super.onDestroy()
    }
}
