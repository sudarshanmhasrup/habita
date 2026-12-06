package dev.habita.server.push

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import dev.habita.app.shared.api.PushMessage
import java.io.File
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.PKCS8EncodedKeySpec
import java.time.Duration
import java.util.Base64

/** What happened to one notification. */
enum class SendOutcome {
    SENT,

    /** Firebase no longer knows the token: the app was removed or its data cleared. */
    GONE,
    FAILED,
}

/** Delivers one notification to one app install. */
fun interface PushSender {
    fun send(token: String, message: PushMessage): SendOutcome
}

/**
 * Sends through Firebase Cloud Messaging's HTTP v1 API, signed in with a service account key file
 * from the Firebase console. Uses only the JDK, so no Google SDK is needed.
 */
class FirebaseSender(credentials: File, private val clock: () -> Long = System::currentTimeMillis) : PushSender {
    private val json = Json { ignoreUnknownKeys = true }
    private val log = org.slf4j.LoggerFactory.getLogger(FirebaseSender::class.java)
    private val account = json.parseToJsonElement(credentials.readText()) as JsonObject
    private val projectId = account.string("project_id")
    private val clientEmail = account.string("client_email")
    private val tokenUri = account.string("token_uri")
    private val privateKey = KeyFactory.getInstance("RSA").generatePrivate(
        PKCS8EncodedKeySpec(
            Base64.getMimeDecoder().decode(
                account.string("private_key")
                    .replace("-----BEGIN PRIVATE KEY-----", "")
                    .replace("-----END PRIVATE KEY-----", ""),
            ),
        ),
    )
    private val http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()
    private val lock = Any()
    private var accessToken: String? = null
    private var expiresAt = 0L

    override fun send(token: String, message: PushMessage): SendOutcome {
        // Data only, so the app always builds the notification itself, with its own icon and
        // channel, whether it is open or not. High priority wakes a sleeping phone.
        val body = buildJsonObject {
            putJsonObject("message") {
                put("token", token)
                putJsonObject("data") {
                    put("title", message.title)
                    put("body", message.body)
                }
                putJsonObject("android") { put("priority", "high") }
            }
        }
        val request = HttpRequest.newBuilder(URI("https://fcm.googleapis.com/v1/projects/$projectId/messages:send"))
            .timeout(Duration.ofSeconds(20))
            .header("Authorization", "Bearer ${accessToken()}")
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
            .build()
        val response = http.send(request, HttpResponse.BodyHandlers.ofString())
        return when {
            response.statusCode() == 200 -> SendOutcome.SENT
            response.statusCode() == 404 || "UNREGISTERED" in response.body() -> SendOutcome.GONE
            else -> SendOutcome.FAILED.also {
                // The status and Google's error code only; never the token or the message.
                val reason = Regex("\"status\": \"([A-Z_]+)\"").find(response.body())?.groupValues?.get(1)
                log.warn("Firebase refused a push: ${response.statusCode()} $reason")
            }
        }
    }

    /** A Google access token, reused until a minute before it runs out. */
    private fun accessToken(): String = synchronized(lock) {
        val now = clock()
        accessToken?.takeIf { now < expiresAt - 60_000 }?.let { return it }
        val form = "grant_type=" + URLEncoder.encode("urn:ietf:params:oauth:grant-type:jwt-bearer", Charsets.UTF_8) +
            "&assertion=" + signedAssertion(now / 1000)
        val response = http.send(
            HttpRequest.newBuilder(URI(tokenUri))
                .timeout(Duration.ofSeconds(20))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build(),
            HttpResponse.BodyHandlers.ofString(),
        )
        check(response.statusCode() == 200) { "Firebase sign-in failed with status ${response.statusCode()}" }
        val answer = json.parseToJsonElement(response.body()) as JsonObject
        val token = answer.string("access_token")
        accessToken = token
        expiresAt = now + (answer["expires_in"]?.jsonPrimitive?.content?.toLongOrNull() ?: 3600) * 1000
        token
    }

    private fun signedAssertion(nowSeconds: Long): String {
        val encoder = Base64.getUrlEncoder().withoutPadding()
        val header = encoder.encodeToString("""{"alg":"RS256","typ":"JWT"}""".toByteArray())
        val claims = buildJsonObject {
            put("iss", clientEmail)
            put("scope", "https://www.googleapis.com/auth/firebase.messaging")
            put("aud", tokenUri)
            put("iat", nowSeconds)
            put("exp", nowSeconds + 3600)
        }
        val payload = encoder.encodeToString(claims.toString().toByteArray())
        val signature = Signature.getInstance("SHA256withRSA").run {
            initSign(privateKey)
            update("$header.$payload".toByteArray())
            sign()
        }
        return "$header.$payload.${encoder.encodeToString(signature)}"
    }

    private fun JsonObject.string(name: String): String =
        this[name]?.jsonPrimitive?.content ?: error("The Firebase key file has no $name")
}