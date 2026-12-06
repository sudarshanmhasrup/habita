package dev.habita.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dev.habita.app.core.Core
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Push notifications through Firebase. The phone tells the server its Firebase token after every
 * login and whenever Firebase changes it; the server sends to every phone it knows.
 */
object PushRegistration {
    /** Registers once a login exists, and again after each new login. */
    fun start(core: Core) {
        core.scope.launch {
            core.settings.token.filterNotNull().collect {
                currentToken()?.let { register(core, it) }
            }
        }
    }

    suspend fun register(core: Core, firebaseToken: String) {
        if (!core.api.isConfigured || core.settings.token.value == null) return
        try {
            core.api.registerPushDevice(firebaseToken)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Offline or logged out: the next login or app start tries again.
        }
    }

    private suspend fun currentToken(): String? = suspendCancellableCoroutine { continuation ->
        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            continuation.resume(if (task.isSuccessful) task.result else null)
        }
    }
}

/** Receives pushes from Firebase, open or not, and shows each as a notification. */
class HabitaMessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        val core = (application as HabitaApplication).app.core
        core.scope.launch { PushRegistration.register(core, token) }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val title = message.data["title"] ?: message.notification?.title ?: return
        val body = message.data["body"] ?: message.notification?.body.orEmpty()
        show(this, title, body)
    }

    private fun show(context: Context, title: String, body: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL, "Messages", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Notifications sent from your Habita server"
                },
            )
        }
        val host = context.applicationContext as HabitaApplication
        val id = (System.currentTimeMillis() % Int.MAX_VALUE).toInt()
        val open = PendingIntent.getActivity(
            context,
            id,
            host.launchIntent(context),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        @Suppress("DEPRECATION")
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Notification.Builder(context, CHANNEL) else Notification.Builder(context)
        manager.notify(
            id,
            builder
                .setSmallIcon(host.notificationIcon)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(Notification.BigTextStyle().bigText(body))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build(),
        )
    }

    private companion object {
        const val CHANNEL = "push"
    }
}