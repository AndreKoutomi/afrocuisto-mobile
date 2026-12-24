package com.afrocuisto.app.data.repository

import android.util.Log
import com.afrocuisto.app.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Accès à Gemini par la fonction Supabase « gemini ». La clé Google reste sur le serveur :
 * l'app n'envoie que la session de l'utilisateur connecté.
 */
object GeminiGateway {
    private const val TAG = "GeminiGateway"

    @Volatile private var auth: AuthRepository? = null

    fun init(authRepository: AuthRepository) {
        auth = authRepository
    }

    /** Envoie une requête Interactions. L'appelant lit la réponse puis ferme la connexion. */
    suspend fun openInteraction(payload: String, connectTimeoutMs: Int, readTimeoutMs: Int): HttpURLConnection =
        post("interactions", payload, connectTimeoutMs, readTimeoutMs)

    /** Jeton à usage unique pour ouvrir une conversation en direct, ou null si indisponible. */
    suspend fun liveToken(): String? = try {
        val connection = post("live-token", "{}", connectTimeoutMs = 5000, readTimeoutMs = 8000)
        withContext(Dispatchers.IO) {
            try {
                if (connection.responseCode in 200..299) {
                    val body = connection.inputStream.bufferedReader().use { it.readText() }
                    Json.parseToJsonElement(body).jsonObject["token"]?.jsonPrimitive?.contentOrNull
                } else {
                    Log.w(TAG, "live-token HTTP ${connection.responseCode}")
                    null
                }
            } finally {
                connection.disconnect()
            }
        }
    } catch (ce: CancellationException) {
        throw ce
    } catch (t: Throwable) {
        Log.w(TAG, "live-token failed: ${t.message}")
        null
    }

    private suspend fun post(
        route: String,
        payload: String,
        connectTimeoutMs: Int,
        readTimeoutMs: Int
    ): HttpURLConnection = withContext(Dispatchers.IO) {
        suspend fun send(forceRefresh: Boolean): HttpURLConnection {
            val token = auth?.validAccessToken(forceRefresh) ?: throw IOException("Not signed in")
            val connection = URL("${BuildConfig.SUPABASE_URL.trimEnd('/')}/functions/v1/gemini/$route")
                .openConnection() as HttpURLConnection
            try {
                connection.requestMethod = "POST"
                connection.connectTimeout = connectTimeoutMs
                connection.readTimeout = readTimeoutMs
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                connection.setRequestProperty("apikey", BuildConfig.SUPABASE_ANON_KEY)
                connection.setRequestProperty("Authorization", "Bearer $token")
                connection.outputStream.use { it.write(payload.toByteArray()) }
                connection.responseCode
                return connection
            } catch (t: Throwable) {
                connection.disconnect()
                throw t
            }
        }

        val first = send(forceRefresh = false)
        if (first.responseCode != HttpURLConnection.HTTP_UNAUTHORIZED) {
            first
        } else {
            first.disconnect()
            send(forceRefresh = true)
        }
    }
}
