package dev.habita.server.push

import dev.habita.app.shared.api.PushDevice
import dev.habita.app.shared.api.PushMessage
import dev.habita.app.shared.api.PushResult
import dev.habita.server.db.HabitaDatabase
import io.ktor.http.HttpStatusCode
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.post
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.slf4j.LoggerFactory

/**
 * The phones that get push notifications, and sending to all of them. Without a sender (no
 * Firebase key on the server), phones still register and sending reports zero.
 */
class Push(database: HabitaDatabase, private val sender: PushSender?, private val clock: () -> Long) {
    private val devices = database.pushDeviceQueries
    private val log = LoggerFactory.getLogger(Push::class.java)

    val enabled: Boolean = sender != null

    fun register(token: String) {
        devices.upsert(token, clock())
    }

    /** Sends [message] to every phone and forgets the ones Firebase no longer knows. */
    fun sendToAll(message: PushMessage): Int {
        val sender = sender ?: return 0
        return devices.all().executeAsList().count { token ->
            val outcome = runCatching { sender.send(token, message) }.getOrElse {
                log.warn("Push failed: ${it.javaClass.simpleName}")
                SendOutcome.FAILED
            }
            if (outcome == SendOutcome.GONE) devices.delete(token)
            outcome == SendOutcome.SENT
        }
    }
}

/** Needs a login. */
fun Route.pushRoutes(push: Push) {
    post("/push/devices") {
        val device = call.receive<PushDevice>()
        // Firebase tokens are about 160 characters; the limit only keeps junk out.
        if (device.token.isBlank() || device.token.length > 4096) throw BadRequestException("Invalid token")
        push.register(device.token)
        call.respond(HttpStatusCode.NoContent)
    }

    post("/push/send") {
        val message = call.receive<PushMessage>()
        if (message.title.isBlank() || message.title.length > 200 || message.body.length > 2000) {
            throw BadRequestException("A title of up to 200 characters and a body of up to 2000 are needed")
        }
        val sent = withContext(Dispatchers.IO) { push.sendToAll(message) }
        call.respond(PushResult(sent))
    }
}