package dev.habita.app.shared.api

import kotlinx.serialization.Serializable

/** An app install that wants push notifications, by the token Firebase gave it. */
@Serializable
data class PushDevice(
    val token: String,
)

/** A notification for every registered phone. */
@Serializable
data class PushMessage(
    val title: String,
    val body: String,
)

/** How many phones Firebase accepted the notification for. */
@Serializable
data class PushResult(
    val sent: Int,
)