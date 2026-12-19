package dev.habita.app.feature.expense.android

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Calendar

/** Set on the launch intent when the money reminder is tapped: opens bills and lent money. */
const val OPEN_MONEY_EXTRA = "dev.habita.app.open_money"

/**
 * Says once a day, at 9:00, which bills are due today or tomorrow, when a loan has just ended,
 * and who to ask for money back. Silent on days with nothing to say. Like the refill question, it
 * runs on the phone's alarm, with no server or push service, and may come a few minutes late so
 * Android can save battery.
 */
object MoneyReminder {
    private const val CHANNEL = "money"
    private const val NOTIFICATION_ID = 12
    private const val HOUR = 9
    private const val WINDOW_MILLIS = 30L * 60 * 1000

    /** Sets the alarm for the next 9:00. Safe to call again: it replaces the last one. */
    fun schedule(context: Context) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        alarms.setWindow(AlarmManager.RTC_WAKEUP, nextMorning(System.currentTimeMillis()), WINDOW_MILLIS, alarm(context))
    }

    /** The next 9:00 after [now], in the phone's time zone. */
    internal fun nextMorning(now: Long): Long {
        val at = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, HOUR)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (at.timeInMillis <= now) at.add(Calendar.DAY_OF_YEAR, 1)
        return at.timeInMillis
    }

    internal fun show(context: Context, host: ExpenseHost, text: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val manager = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL, "Bills and money lent", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "Bills due soon and money to ask back"
                },
            )
        }
        val open = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            host.launchIntent(context).putExtra(OPEN_MONEY_EXTRA, true),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val lines = text.lines()
        @Suppress("DEPRECATION")
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Notification.Builder(context, CHANNEL) else Notification.Builder(context)
        manager.notify(
            NOTIFICATION_ID,
            builder
                .setSmallIcon(host.notificationIcon)
                .setContentTitle(if (lines.size == 1) "Money today" else "Money today: ${lines.size} things")
                .setContentText(lines.first())
                .setStyle(Notification.BigTextStyle().bigText(text))
                .setContentIntent(open)
                .setAutoCancel(true)
                .setCategory(Notification.CATEGORY_REMINDER)
                .build(),
        )
    }

    private fun alarm(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context,
        NOTIFICATION_ID,
        Intent(context, MoneyReminderReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}

private val moneyScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

/** The 9:00 alarm: tells what is due when something is, then sets tomorrow's. */
class MoneyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val host = context.applicationContext as? ExpenseHost ?: return
        val pending = goAsync()
        moneyScope.launch {
            try {
                host.expense.moneyReminderNow()?.let { MoneyReminder.show(context, host, it) }
            } finally {
                MoneyReminder.schedule(context)
                pending.finish()
            }
        }
    }
}