package com.afrocuisto.app.data.repository

import com.afrocuisto.app.BuildConfig
import java.util.Base64
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener

/** The account was opened on another device, whose name is empty when unknown. */
data class ReplacedSession(val device: String)

/** What the server says on the channel of this session. */
internal sealed interface SessionSignal {
    data object Joined : SessionSignal
    data object Refused : SessionSignal
    data class Replaced(val device: String) : SessionSignal
}

internal object SessionProtocol {
    private const val JOIN_REF = "1"

    fun topic(sessionId: String) = "realtime:session:$sessionId"

    /** The session a token belongs to. It stays the same when the token is renewed. */
    fun sessionIdOf(accessToken: String): String? = runCatching {
        val claims = String(Base64.getUrlDecoder().decode(accessToken.split('.')[1]), Charsets.UTF_8)
        Json.parseToJsonElement(claims).text("session_id")
    }.getOrNull()?.takeIf { it.isNotBlank() }

    /** "Pixel 8", "Samsung SM-A546B": what the other device shows. Headers only carry ASCII. */
    fun deviceName(manufacturer: String, model: String): String {
        val maker = manufacturer.trim().replaceFirstChar { it.uppercase() }
        val full = if (maker.equals("Google", true) || model.startsWith(maker, true)) model else "$maker $model"
        return full.filter { it in ' '..'~' && it != '(' && it != ')' }.trim().take(60).ifBlank { "Android" }
    }

    /** The database recognises the app, and names the device, from this header. */
    fun userAgent(version: String, device: String): String =
        "Kokot/${version.filter { it in '!'..'~' }.ifBlank { "0" }} ($device)"

    fun join(sessionId: String, accessToken: String): String = message(sessionId, "phx_join", JOIN_REF) {
        put("access_token", accessToken)
        putJsonObject("config") { put("private", true) }
    }

    fun renew(sessionId: String, accessToken: String): String = message(sessionId, "access_token", "2") {
        put("access_token", accessToken)
    }

    fun heartbeat(): String = buildJsonObject {
        put("topic", "phoenix"); put("event", "heartbeat"); put("ref", "0"); putJsonObject("payload") {}
    }.toString()

    fun read(raw: String): SessionSignal? = runCatching {
        val root = Json.parseToJsonElement(raw).jsonObject
        val payload = root["payload"] as? JsonObject
        when (root.text("event")) {
            "phx_reply" -> when {
                root.text("ref") != JOIN_REF -> null
                payload?.text("status") == "ok" -> SessionSignal.Joined
                else -> SessionSignal.Refused
            }
            "phx_error", "phx_close" -> SessionSignal.Refused
            "broadcast" -> if (payload?.text("event") == "replaced") {
                SessionSignal.Replaced((payload["payload"] as? JsonObject)?.text("device").orEmpty())
            } else {
                null
            }
            else -> null
        }
    }.getOrNull()

    private fun message(
        sessionId: String,
        event: String,
        ref: String,
        payload: kotlinx.serialization.json.JsonObjectBuilder.() -> Unit
    ): String = buildJsonObject {
        put("topic", topic(sessionId)); put("event", event); put("ref", ref); put("join_ref", JOIN_REF)
        putJsonObject("payload", payload)
    }.toString()

    private fun kotlinx.serialization.json.JsonElement.text(key: String): String? =
        jsonObject[key]?.jsonPrimitive?.contentOrNull
}

/**
 * An account is open on one device at a time. While Kokot is on screen, listens to the channel of
 * this session and signs out the moment the account is opened elsewhere. Whatever happened while
 * the app was away, offline or not yet listening is asked for each time it starts to listen.
 */
class SessionWatcher(private val auth: AuthRepository) {

    /** Runs until the session is replaced, or until it is cancelled. */
    suspend fun watch() {
        var failures = 0
        while (true) {
            if (auth.signOutIfReplaced()) return
            when (listen()) {
                Outcome.REPLACED -> return
                Outcome.LOST -> failures = 0
                Outcome.NEVER_JOINED -> failures++
            }
            // The live service sleeps when nobody uses it: its first answer can be a refusal.
            delay((RETRY_MS shl failures.coerceAtMost(3)).coerceAtMost(MAX_RETRY_MS))
        }
    }

    private enum class Outcome { REPLACED, LOST, NEVER_JOINED }

    private suspend fun listen(): Outcome {
        var token = auth.validAccessToken() ?: return Outcome.NEVER_JOINED
        val sessionId = SessionProtocol.sessionIdOf(token) ?: return Outcome.NEVER_JOINED
        val base = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
        if (!base.startsWith("https://")) return Outcome.NEVER_JOINED

        val inbox = Channel<String>(Channel.UNLIMITED)
        val socket = client.newWebSocket(
            Request.Builder()
                .url("$base/realtime/v1/websocket?vsn=1.0.0&apikey=${BuildConfig.SUPABASE_ANON_KEY}")
                .build(),
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    webSocket.send(SessionProtocol.join(sessionId, token))
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    inbox.trySend(text)
                }

                override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                    inbox.close()
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    inbox.close()
                }
            }
        )
        var outcome = Outcome.NEVER_JOINED
        try {
            coroutineScope {
                val upkeep = launch {
                    while (true) {
                        delay(HEARTBEAT_MS)
                        socket.send(SessionProtocol.heartbeat())
                        // The channel closes with the token it was given.
                        val current = auth.validAccessToken() ?: continue
                        if (current != token) {
                            token = current
                            socket.send(SessionProtocol.renew(sessionId, current))
                        }
                    }
                }
                for (raw in inbox) {
                    when (val signal = SessionProtocol.read(raw)) {
                        SessionSignal.Joined -> {
                            outcome = Outcome.LOST
                            // Replaced between the last question and now: the signal was missed.
                            if (auth.signOutIfReplaced()) {
                                outcome = Outcome.REPLACED
                                break
                            }
                        }
                        is SessionSignal.Replaced -> {
                            auth.signOutReplaced(sessionId, signal.device)
                            outcome = Outcome.REPLACED
                            break
                        }
                        SessionSignal.Refused -> break
                        null -> Unit
                    }
                }
                upkeep.cancel()
            }
        } finally {
            socket.cancel()
        }
        return outcome
    }

    private companion object {
        const val HEARTBEAT_MS = 25_000L
        const val RETRY_MS = 2_000L
        const val MAX_RETRY_MS = 15_000L

        val client: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(0, TimeUnit.MILLISECONDS)
                .pingInterval(15, TimeUnit.SECONDS)
                .build()
        }
    }
}
