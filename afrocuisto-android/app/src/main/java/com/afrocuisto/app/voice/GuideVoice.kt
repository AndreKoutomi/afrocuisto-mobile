package com.afrocuisto.app.voice

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import com.afrocuisto.app.data.repository.UserPreferencesRepository
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Turns sentences into sound with the voice of the phone: Google's online French voice, the most natural one,
 * or the one stored on the phone without network. No AI request is made.
 * Public methods are called on the main thread.
 */
class GuideVoice(context: Context, private val scope: CoroutineScope) {
    private val appContext = context.applicationContext
    private val clips = LinkedHashMap<String, Deferred<SpeechClip?>>()
    private var prepareJob: Job? = null

    suspend fun clip(text: String): SpeechClip? = request(text).await()

    /** One at a time, and only for the latest call. */
    fun prepare(texts: List<String>) {
        prepareJob?.cancel()
        prepareJob = scope.launch { texts.forEach { request(it).await() } }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun request(text: String): Deferred<SpeechClip?> {
        clips[text]?.let { known ->
            if (!known.isCompleted || known.getCompleted() != null) return known
        }
        clips.remove(text)
        while (clips.size >= 8) clips.remove(clips.keys.first())
        return scope.async(Dispatchers.IO) { runCatching { google.synthesize(text, isOnline()) }.getOrNull() }
            .also { clips[text] = it }
    }

    fun release() {
        clips.clear()
        google.release()
    }

    private fun isOnline(): Boolean {
        val manager = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        return manager.getNetworkCapabilities(manager.activeNetwork)
            ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    }

    private val google = GoogleVoice()

    private inner class GoogleVoice {
        private val oneAtATime = Mutex()
        private val waiting = ConcurrentHashMap<String, CompletableDeferred<Boolean>>()
        private var engine: TextToSpeech? = null
        /** Once the online voice has failed, the other one is kept: a voice that changes at each step disturbs. */
        private var isOnlineVoiceTrusted = true
        @Volatile private var isReleased = false

        suspend fun synthesize(text: String, online: Boolean): SpeechClip? = oneAtATime.withLock {
            val speech = engine ?: open()?.also { engine = it } ?: return@withLock null
            if (online && isOnlineVoiceTrusted) {
                val voice = best(speech, isOnlineVoice = true)
                if (voice != null) {
                    toClip(speech, voice, text, 6_000L)?.let { return@withLock it }
                    isOnlineVoiceTrusted = false
                }
            }
            toClip(speech, best(speech, isOnlineVoice = false), text, 10_000L) ?: run {
                // The engine may have been updated or killed: the next attempt starts from a new one.
                runCatching { speech.shutdown() }
                engine = null
                null
            }
        }

        fun release() {
            isReleased = true
            runCatching { engine?.shutdown() }
        }

        private suspend fun open(): TextToSpeech? {
            if (isReleased) return null
            val ready = CompletableDeferred<Int>()
            val speech = withContext(Dispatchers.Main) {
                TextToSpeech(appContext, { ready.complete(it) }, "com.google.android.tts")
            }
            val status = withTimeoutOrNull(8_000L) { ready.await() }
            val isFrench = status == TextToSpeech.SUCCESS && speech.setLanguage(Locale.FRANCE) >= TextToSpeech.LANG_AVAILABLE
            if (!isFrench || isReleased) {
                Log.w(TAG, "No French voice on the phone: status=$status")
                runCatching { speech.shutdown() }
                return null
            }
            speech.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit
                override fun onDone(utteranceId: String?) = finish(utteranceId, true)
                override fun onStop(utteranceId: String?, interrupted: Boolean) = finish(utteranceId, false)

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) = finish(utteranceId, false)
                override fun onError(utteranceId: String?, errorCode: Int) = finish(utteranceId, false)
            })
            return speech
        }

        private fun finish(id: String?, isDone: Boolean) {
            waiting.remove(id ?: return)?.complete(isDone)
        }

        private fun best(speech: TextToSpeech, isOnlineVoice: Boolean): Voice? = runCatching {
            speech.voices.orEmpty()
                .filter {
                    it.locale.language == "fr" && it.isNetworkConnectionRequired == isOnlineVoice &&
                        TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features.orEmpty()
                }
                .maxByOrNull { it.quality + if (it.locale.country == "FR") 50 else 0 }
        }.getOrNull()

        private suspend fun toClip(speech: TextToSpeech, voice: Voice?, text: String, timeoutMs: Long): SpeechClip? {
            if (voice != null) speech.voice = voice
            speech.setSpeechRate(UserPreferencesRepository.guideSpeed(appContext).rate)
            val file = File.createTempFile("voice", ".wav", appContext.cacheDir)
            val id = file.name
            val done = CompletableDeferred<Boolean>().also { waiting[id] = it }
            return try {
                val queued = speech.synthesizeToFile(text, Bundle(), file, id) == TextToSpeech.SUCCESS
                val isDone = queued && withTimeoutOrNull(timeoutMs) { done.await() } == true
                if (!isDone) speech.stop()
                Log.i(TAG, "Phone voice ${voice?.name}: done=$isDone")
                if (isDone) SpeechClip.fromBytes(file.readBytes()) else null
            } finally {
                waiting.remove(id)
                file.delete()
            }
        }
    }

    private companion object {
        const val TAG = "GuideVoice"
    }
}
