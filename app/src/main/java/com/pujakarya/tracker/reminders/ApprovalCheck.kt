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
import com.pujakarya.tracker.data.Backend
import com.pujakarya.tracker.data.SettingsStore
import com.pujakarya.tracker.ui.I18n
import java.util.concurrent.TimeUnit

/**
 * "Your idea is good!" notifications. Free and without Firebase: the phone asks the backend every ~30 minutes
 * (and whenever the app opens) whether any of its owner's ideas were approved since the last check.
 */
object ApprovalCheck {
    private const val CHANNEL = "idea_approvals"
    private const val WORK = "idea-approval-check"

    fun createChannel(context: Context) {
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "Idea approvals", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "When a Super Admin approves one of your ideas"
            },
        )
    }

    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<Worker>(30, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    fun cancel(context: Context) = WorkManager.getInstance(context).cancelUniqueWork(WORK)

    /** Checks once and posts a notification per newly approved idea. */
    suspend fun check(context: Context, backend: Backend, settings: SettingsStore) {
        if (settings.sessionToken == null) return
        val first = settings.approvalsSince == null
        val (approvals, now) = backend.myApprovals(settings.approvalsSince)
        if (now.isNotBlank()) settings.approvalsSince = now
        val seen = settings.notifiedApprovals
        val fresh = approvals.filter { it.id !in seen }
        settings.notifiedApprovals = (seen + approvals.map { it.id }).toList().takeLast(300).toSet()
        if (first) return // don't replay old approvals on a fresh sign-in
        fresh.forEach { notify(context, it.id, it.title) }
    }

    private fun notify(context: Context, id: String, ideaTitle: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val open = PendingIntent.getActivity(
            context, id.hashCode(),
            Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_OPEN, "ideas").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val body = I18n.t("Let's see if we can make it~")
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(I18n.t("Your idea is good!"))
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(if (ideaTitle.isBlank()) body else "$body\n“$ideaTitle”"))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(id.hashCode(), n)
    }

    class Worker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result {
            val app = applicationContext as PujakaryaApp
            return try {
                check(applicationContext, app.backend, app.settings)
                Result.success()
            } catch (e: Exception) {
                Result.retry()
            }
        }
    }
}
