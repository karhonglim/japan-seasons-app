package io.github.karhonglim.japanseasons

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
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Looks once a day whether a season is about to start at a saved place. */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val store = Store(applicationContext)
        val trip = store.trip.first()
        if (trip.remind && Reminders.allowed(applicationContext)) {
            val due = dueReminders(Catalog.get(applicationContext), trip.saved, trip.lead, trip.sent, LocalDate.now())
            due.forEach { Reminders.show(applicationContext, it, LocalDate.now()) }
            if (due.isNotEmpty()) store.markSent(due.map { it.sentKey })
        }
        return Result.success()
    }
}

object Reminders {
    const val OPEN_TRIP = "open_trip"
    private const val CHANNEL = "seasons"
    private const val WORK = "season-reminders"

    fun allowed(c: Context) = (Build.VERSION.SDK_INT < 33 ||
        c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
        NotificationManagerCompat.from(c).areNotificationsEnabled()

    fun schedule(c: Context) {
        val now = LocalDateTime.now()
        val nine = now.toLocalDate().atTime(9, 0).let { if (it > now) it else it.plusDays(1) }
        val work = PeriodicWorkRequestBuilder<ReminderWorker>(Duration.ofDays(1)).setInitialDelay(Duration.between(now, nine)).build()
        WorkManager.getInstance(c).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.UPDATE, work)
    }

    fun cancel(c: Context) { WorkManager.getInstance(c).cancelUniqueWork(WORK) }

    fun title(r: Reminder, today: LocalDate) = "${r.moment.name} usually starts ${inDays(r.moment.window.daysUntilStart(today))}"

    fun text(r: Reminder): String {
        val names = r.places.map { it.short }
        val list = if (names.size > 3) names.take(2).joinToString() + " and ${names.size - 2} more" else names.joinToString()
        return "Around ${r.start.format(DateTimeFormatter.ofPattern("d MMMM", Locale.ENGLISH))}. On your trip list: $list. Check this year's forecast before you go."
    }

    fun show(c: Context, r: Reminder, today: LocalDate) {
        val nm = c.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Season reminders", NotificationManager.IMPORTANCE_DEFAULT))
        val open = Intent(c, MainActivity::class.java).putExtra(OPEN_TRIP, true).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        nm.notify(r.moment.key.hashCode(), NotificationCompat.Builder(c, CHANNEL)
            .setSmallIcon(R.drawable.ic_notify).setContentTitle(title(r, today)).setContentText(text(r))
            .setStyle(NotificationCompat.BigTextStyle().bigText(text(r))).setAutoCancel(true)
            .setContentIntent(PendingIntent.getActivity(c, 0, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)).build())
    }
}
