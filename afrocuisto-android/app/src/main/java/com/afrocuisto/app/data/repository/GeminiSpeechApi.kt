package com.afrocuisto.app.data.repository

import android.util.Base64
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.net.HttpURLConnection

/** Text to speech by Gemini, for Chef IA. The recipe voice guide uses the voice of the phone. */
object GeminiSpeechApi {
    private const val TAG = "GeminiSpeechApi"
    const val MODEL = "gemini-3.8-flash-lite-tts"

    private val json = Json { ignoreUnknownKeys = true }

    /** Audio bytes with their mime type, or null when the voice is unavailable (offline, refused…). */
    suspend fun synthesize(
        transcript: String,
        style: String,
        voice: String,
        connectTimeoutMs: Int = 9000,
        readTimeoutMs: Int = 16000
    ): Pair<ByteArray, String>? = withContext(Dispatchers.IO) {
        val annotation = buildJsonObject {
            put("type", "speech_metadata")
            put("style", style)
        }
        val content = buildJsonObject {
            put("type", "text")
            put("text", transcript)
            put("annotations", buildJsonArray { add(annotation) })
        }
        val userInput = buildJsonObject {
            put("type", "user_input")
            put("content", buildJsonArray { add(content) })
        }
        val payload = buildJsonObject {
            put("model", MODEL)
            put("input", buildJsonArray { add(userInput) })
            put("response_format", buildJsonObject {
                put("type", "audio")
                put("mime_type", "audio/wav")
            })
            put("generation_config", buildJsonObject {
                put("speech_config", buildJsonArray { add(buildJsonObject { put("voice", voice) }) })
            })
        }
        var connection: HttpURLConnection? = null
        try {
            connection = GeminiGateway.openInteraction(payload.toString(), connectTimeoutMs, readTimeoutMs)
            val code = connection.responseCode
            if (code !in 200..299) {
                val error = connection.errorStream?.bufferedReader()?.use { it.readText() }
                Log.w(TAG, "HTTP $code: ${error?.take(220)}")
                null
            } else {
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                extractAudio(json.parseToJsonElement(body).jsonObject)
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Log.w(TAG, "Call failed: ${t.message}")
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun extractAudio(root: JsonObject): Pair<ByteArray, String>? {
        val steps = root["steps"]?.jsonArray ?: return null
        for (step in steps.reversed()) {
            for (part in step.jsonObject["content"]?.jsonArray ?: continue) {
                val item = part.jsonObject
                if (item["type"]?.jsonPrimitive?.contentOrNull != "audio") continue
                val data = item["data"]?.jsonPrimitive?.contentOrNull ?: continue
                val bytes = Base64.decode(data, Base64.DEFAULT)
                if (bytes.isNotEmpty()) {
                    return bytes to (item["mime_type"]?.jsonPrimitive?.contentOrNull ?: "audio/wav")
                }
            }
        }
        return null
    }
}
