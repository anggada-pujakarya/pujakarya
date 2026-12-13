package com.pujakarya.tracker.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.pujakarya.tracker.MainActivity
import com.pujakarya.tracker.PujakaryaApp
import com.pujakarya.tracker.R
import com.pujakarya.tracker.ui.I18n
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/** Evening nudge for anyone who hasn't reached today's idea quota. Super Admins never get it. */
object QuotaReminder {
    private const val CHANNEL = "daily_ideas"
    private const val WORK = "daily-idea-reminder"
    private const val REMIND_HOUR = 19

    fun createChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Daily ideas", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Reminds you when today's idea quota isn't met yet"
            },
        )
    }

    fun schedule(context: Context) {
        val now = LocalDateTime.now()
        var next = now.withHour(REMIND_HOUR).withMinute(0).withSecond(0).withNano(0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        val request = PeriodicWorkRequestBuilder<Worker>(24, TimeUnit.HOURS)
            .setInitialDelay(Duration.between(now, next).toMinutes(), TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    fun cancel(context: Context) = WorkManager.getInstance(context).cancelUniqueWork(WORK)

    fun notify(context: Context, ideas: Int, required: Int) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val open = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_OPEN, "ideas/new").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val left = required - ideas
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(I18n.t("{0} of {1} ideas today", ideas, required))
            .setContentText(I18n.t("{0} more ideas to go before the day ends.", left))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(1001, n)
    }

    class Worker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result {
            val app = applicationContext as PujakaryaApp
            if (app.settings.sessionToken == null) return Result.success()
            return try {
                val (_, quota) = app.backend.me()
                if (quota != null && !quota.exempt && !quota.done) notify(applicationContext, quota.ideas, quota.required)
                Result.success()
            } catch (e: Exception) {
                Result.retry()
            }
        }
    }
}
