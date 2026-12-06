package dev.habita.server

import dev.habita.app.shared.api.PushMessage
import dev.habita.app.shared.api.PushResult
import dev.habita.server.data.openDatabase
import dev.habita.server.push.Push
import dev.habita.server.push.SendOutcome
import io.ktor.client.call.body
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlin.io.path.createTempFile
import kotlin.test.Test
import kotlin.test.assertEquals

class PushTest {
    private val message = PushMessage("Hello", "From the server")

    @Test
    fun `a phone registers and sending without a Firebase key reaches none`() = serverTest { client ->
        val token = client.token()
        val registered = client.post("/push/devices") {
            bearerAuth(token)
            contentType(ContentType.Application.Json)
            setBody(mapOf("token" to "phone-1"))
        }
        assertEquals(HttpStatusCode.NoContent, registered.status)

        val sent = client.post("/push/send") {
            bearerAuth(token)
            contentType(ContentType.Application.Json)
            setBody(message)
        }
        assertEquals(PushResult(0), sent.body<PushResult>())
    }

    @Test
    fun `a blank token is refused`() = serverTest { client ->
        val response = client.post("/push/devices") {
            bearerAuth(client.token())
            contentType(ContentType.Application.Json)
            setBody(mapOf("token" to " "))
        }
        assertEquals(HttpStatusCode.BadRequest, response.status)
    }

    @Test
    fun `sending reaches every phone and forgets the ones Firebase dropped`() {
        val (driver, database) = openDatabase(createTempFile("habita", ".db").toString())
        val reached = mutableListOf<String>()
        val push = Push(database, { token, _ ->
            reached += token
            if (token == "removed") SendOutcome.GONE else SendOutcome.SENT
        }, { NOW })
        push.register("phone-1")
        push.register("removed")
        push.register("phone-1")

        assertEquals(1, push.sendToAll(message))
        assertEquals(setOf("phone-1", "removed"), reached.toSet())
        assertEquals(listOf("phone-1"), database.pushDeviceQueries.all().executeAsList())
        driver.close()
    }
}