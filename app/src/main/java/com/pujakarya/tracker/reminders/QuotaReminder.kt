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
import androidx.work.workDataOf
import com.pujakarya.tracker.MainActivity
import com.pujakarya.tracker.PujakaryaApp
import com.pujakarya.tracker.R
import com.pujakarya.tracker.ui.I18n
import java.time.DayOfWeek
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters
import java.util.concurrent.TimeUnit

/**
 * Idea quota reminders, always on Jakarta time whatever the phone's time zone:
 *  - daily at 19:00 WIB if today's ideas are below the daily quota;
 *  - Fridays at 16:00 WIB for anyone with 25 or fewer ideas this week (threshold set in the backend; deadline Friday 19:00 WIB).
 * Super Admins never get them.
 */
object QuotaReminder {
    private const val CHANNEL = "daily_ideas"
    private const val DAILY = "daily-idea-reminder"
    private const val WEEKLY = "weekly-idea-reminder"
    private const val KIND = "kind"
    val JAKARTA: ZoneId = ZoneId.of("Asia/Jakarta")

    fun createChannel(context: Context) {
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "Idea reminders", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Daily and weekly idea quota reminders"
            },
        )
    }

    /** Delay from now until the next [hour]:00 in Jakarta, optionally on a given weekday. */
    private fun delayUntil(hour: Int, day: DayOfWeek? = null): Long {
        val now = ZonedDateTime.now(JAKARTA)
        var next = now.withHour(hour).withMinute(0).withSecond(0).withNano(0)
        if (day != null) next = next.with(TemporalAdjusters.nextOrSame(day))
        if (!next.isAfter(now)) next = if (day != null) next.plusWeeks(1) else next.plusDays(1)
        return Duration.between(now, next).toMinutes()
    }

    fun schedule(context: Context) {
        val wm = WorkManager.getInstance(context)
        val net = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        wm.enqueueUniquePeriodicWork(
            DAILY, ExistingPeriodicWorkPolicy.UPDATE,
            PeriodicWorkRequestBuilder<Worker>(24, TimeUnit.HOURS)
                .setInitialDelay(delayUntil(19), TimeUnit.MINUTES)
                .setInputData(workDataOf(KIND to "daily"))
                .setConstraints(net).build(),
        )
        wm.enqueueUniquePeriodicWork(
            WEEKLY, ExistingPeriodicWorkPolicy.UPDATE,
            PeriodicWorkRequestBuilder<Worker>(7, TimeUnit.DAYS)
                .setInitialDelay(delayUntil(16, DayOfWeek.FRIDAY), TimeUnit.MINUTES)
                .setInputData(workDataOf(KIND to "weekly"))
                .setConstraints(net).build(),
        )
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(DAILY)
        WorkManager.getInstance(context).cancelUniqueWork(WEEKLY)
    }

    private fun post(context: Context, id: Int, title: String, text: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val open = PendingIntent.getActivity(
            context, id,
            Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_OPEN, "ideas/new").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(id, n)
    }

    class Worker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result {
            val app = applicationContext as PujakaryaApp
            if (app.settings.sessionToken == null) return Result.success()
            return try {
                val (_, q) = app.backend.me()
                if (q == null || q.exempt) return Result.success()
                if (inputData.getString(KIND) == "weekly") {
                    if (q.weekRemind) post(
                        applicationContext, 1002,
                        I18n.t("{0} of {1} ideas this week", q.weekIdeas, q.weekRequired),
                        I18n.t("Submit {0} more ideas before Friday 19:00 WIB to complete this week.", q.weekRequired - q.weekIdeas),
                    )
                } else if (!q.done) {
                    post(
                        applicationContext, 1001,
                        I18n.t("{0} of {1} ideas today", q.ideas, q.required),
                        I18n.t("{0} more ideas to go before the day ends.", q.required - q.ideas),
                    )
                }
                Result.success()
            } catch (e: Exception) {
                Result.retry()
            }
        }
    }
}
