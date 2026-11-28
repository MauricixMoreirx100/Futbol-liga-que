package bo.futbol.app.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import bo.futbol.app.MainActivity
import bo.futbol.app.R
import bo.futbol.app.data.MatchRepository
import java.util.Calendar
import java.util.concurrent.TimeUnit

class DailyMatchNotificationWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val matches = MatchRepository.getTodayTopThreeForWidget(applicationContext)
        if (matches.isEmpty()) return Result.success()

        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "daily_matches_1pm"
        val channel = NotificationChannel(
            channelId,
            "Partidos de hoy (1:00 PM)",
            NotificationManager.IMPORTANCE_DEFAULT
        )
        manager.createNotificationChannel(channel)

        val inbox = NotificationCompat.InboxStyle()
            .setBigContentTitle("⚽ Partidos de hoy en Bolivia")
        matches.forEach { m ->
            inbox.addLine("• ${m.time} — ${m.home} vs ${m.away}")
        }

        val openIntent = PendingIntent.getActivity(
            applicationContext,
            100,
            Intent(applicationContext, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle("⚽ Partidos de hoy en Bolivia")
            .setContentText(matches.joinToString(" · ") { "${it.home} vs ${it.away}" })
            .setStyle(inbox)
            .setContentIntent(openIntent)
            .setAutoCancel(true)
            .build()

        manager.notify(1300, notification)
        return Result.success()
    }

    companion object {
        fun scheduleDaily1Pm(context: Context) {
            val now = Calendar.getInstance()
            val target = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 13)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                if (before(now)) add(Calendar.DAY_OF_YEAR, 1)
            }
            val initialDelay = target.timeInMillis - now.timeInMillis

            val request = PeriodicWorkRequestBuilder<DailyMatchNotificationWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(initialDelay, TimeUnit.MILLISECONDS)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "futbol_bolivia_daily_1pm",
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
