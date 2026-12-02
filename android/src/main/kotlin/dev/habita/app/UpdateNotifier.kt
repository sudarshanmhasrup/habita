package dev.habita.app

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
import dev.habita.app.core.update.UpdateState
import dev.habita.app.shared.api.AppRelease
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Tells the user a newer build is on the Habita server, also when the app is in the background or
 * closed. It runs on the phone's alarm, with no push service: the alarm wakes the app every few
 * hours to ask the server, and while the app is running the server's own "new build" message
 * reaches it at once. Each build is announced once; tapping the notification opens the app, whose
 * update card does the install. Each merge to main that touches the app publishes a new build, so
 * merging any app change is how to see it.
 */
object UpdateNotifier {
    private const val CHANNEL = "updates"
    private const val NOTIFICATION_ID = 9
    private const val PREFS = "update_notifier"
    private const val LAST_ANNOUNCED = "last_announced"
    private const val INTERVAL_MILLIS = 6L * 60 * 60 * 1000

    /** Sets the next check about six hours from now. Safe to call again: it replaces the last one. */
    fun schedule(context: Context) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        alarms.setWindow(
            AlarmManager.RTC,
            System.currentTimeMillis() + INTERVAL_MILLIS,
            INTERVAL_MILLIS / 6,
            alarm(context),
        )
    }

    /** Shows the notification for [release] unless that build was announced before. */
    fun announce(context: Context, release: AppRelease) {
        if (!isNew(lastAnnounced(context), release.versionCode)) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL, "App updates", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "A new version of Habita is ready to install"
                },
            )
        }
        val host = context.applicationContext as HabitaApplication
        val open = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            host.launchIntent(context),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val text = "Version ${release.versionName} is ready. Open Habita to install it."
        @Suppress("DEPRECATION")
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Notification.Builder(context, CHANNEL) else Notification.Builder(context)
        manager.notify(
            NOTIFICATION_ID,
            builder
                .setSmallIcon(host.notificationIcon)
                .setContentTitle("Habita update")
                .setContentText(text)
                .setStyle(Notification.BigTextStyle().bigText(text))
                .setContentIntent(open)
                .setAutoCancel(true)
                .setCategory(Notification.CATEGORY_STATUS)
                .build(),
        )
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(LAST_ANNOUNCED, release.versionCode).apply()
    }

    /** Takes the notification away, for when the app is open and its update card shows the same. */
    fun dismiss(context: Context) {
        context.getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
    }

    /** True when [versionCode] is a build that was not announced yet. */
    internal fun isNew(lastAnnounced: Int, versionCode: Int): Boolean = versionCode > lastAnnounced

    private fun lastAnnounced(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(LAST_ANNOUNCED, 0)

    private fun alarm(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context,
        NOTIFICATION_ID,
        Intent(context, UpdateCheckReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}

private val checkScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

/** The update alarm: asks the server for a newer build, announces it, then sets the next check. */
class UpdateCheckReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val host = context.applicationContext as? HabitaApplication ?: return
        val pending = goAsync()
        checkScope.launch {
            try {
                val updates = host.app.updates
                if (updates != null) {
                    updates.check()
                    (updates.state.value as? UpdateState.Available)?.let { UpdateNotifier.announce(context, it.release) }
                }
            } finally {
                UpdateNotifier.schedule(context)
                pending.finish()
            }
        }
    }
}