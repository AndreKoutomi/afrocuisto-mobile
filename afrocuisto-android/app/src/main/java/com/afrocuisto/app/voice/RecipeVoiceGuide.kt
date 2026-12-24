package com.afrocuisto.app.voice

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.util.Log
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class GuideReading { PREPARING, READING, PAUSED, DONE, UNAVAILABLE }
enum class GuideListening { OFF, STARTING, ON, NO_PERMISSION, UNAVAILABLE }

/**
 * Reads recipe steps aloud and obeys short voice commands while the steps page is on screen.
 * Every method and every state change happens on the main thread.
 *
 * [GuideVoice] makes the sound, [SpeechPlayer] plays it, [CommandListener] hears the commands.
 * Steps are written in French, so they are always read by a French voice.
 */
@Stable
class RecipeVoiceGuide(context: Context, private val language: String) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    var isActive by mutableStateOf(false)
        private set
    var reading by mutableStateOf(GuideReading.DONE)
        private set
    var listening by mutableStateOf(GuideListening.OFF)
        private set
    var wantsListening by mutableStateOf(true)
        private set
    var lastCommand by mutableStateOf<VoiceCommand?>(null)
        private set
    /** Sentence being read, as a range of the step's text. */
    var readingRange by mutableStateOf<IntRange?>(null)
        private set
    var level by mutableFloatStateOf(0f)
        private set

    var onCommand: (VoiceCommand) -> Unit = {}

    private var isReleased = false
    private var isInForeground = true

    // region Lifecycle

    fun start() {
        if (isActive || isReleased) return
        isActive = true
        reading = GuideReading.PREPARING
        startListening()
    }

    fun stop() {
        if (!isActive) return
        isActive = false
        stopSpeech()
        stopListening(GuideListening.OFF)
        passages = emptyList()
        reading = GuideReading.DONE
        lastCommand = null
    }

    fun setListeningEnabled(enabled: Boolean) {
        wantsListening = enabled
        if (!isActive) return
        if (enabled) startListening() else stopListening(GuideListening.OFF)
    }

    /** Android cuts the microphone of an app that is no longer visible: the reading waits too. */
    fun onHidden() {
        isInForeground = false
        if (!isActive) return
        pause()
        stopListening(GuideListening.OFF)
    }

    fun onVisible() {
        if (isInForeground) return
        isInForeground = true
        if (isActive) startListening()
    }

    fun release() {
        stop()
        isReleased = true
        listener?.release()
        listener = null
        voice.release()
        scope.cancel()
    }

    // endregion
    // region Reading

    private val speechAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()
    private val voice = GuideVoice(appContext, scope)
    private val player = SpeechPlayer(speechAttributes)
    private var passages: List<Passage> = emptyList()
    private var upcoming: List<Passage> = emptyList()
    private var passageIndex = 0
    private var sentenceIndex = 0
    private var readingJob: Job? = null

    /** Commands present in what is being read, shared with the listening thread. */
    @Volatile private var readCommands: Set<VoiceCommand> = emptySet()

    private val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        .setAudioAttributes(speechAttributes)
        .setOnAudioFocusChangeListener { change ->
            if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
                scope.launch { pause() }
            }
        }
        .build()

    /** [next] is what will probably be read afterwards: its sound is made ready in advance. */
    fun read(intro: String, text: String, next: List<Pair<String, String>> = emptyList()) {
        if (!isActive) return
        passages = SpeechText.passages(intro, text)
        upcoming = next.flatMap { SpeechText.passages(it.first, it.second) }
        readFrom(0)
    }

    fun pause() {
        if (!isActive || reading == GuideReading.PAUSED || reading == GuideReading.UNAVAILABLE) return
        val finished = reading == GuideReading.DONE
        stopSpeech()
        if (finished) {
            passageIndex = 0
            sentenceIndex = 0
        }
        reading = GuideReading.PAUSED
    }

    /** Goes on at the sentence where the reading stopped, or reads the step again if it was over. */
    fun resume() {
        if (!isActive) return
        when (reading) {
            GuideReading.PAUSED, GuideReading.UNAVAILABLE -> readFrom(passageIndex, sentenceIndex)
            GuideReading.DONE -> readFrom(0)
            else -> Unit
        }
    }

    fun repeat() {
        if (isActive) readFrom(0)
    }

    private fun readFrom(index: Int, sentence: Int = 0) {
        stopSpeech()
        if (passages.isEmpty()) return
        val toRead = passages
        passageIndex = index.coerceIn(toRead.indices)
        sentenceIndex = sentence
        reading = GuideReading.PREPARING
        voice.prepare((toRead.drop(passageIndex) + upcoming).map { it.speech })
        readingJob = scope.launch {
            try {
                for (i in passageIndex until toRead.size) {
                    val clip = voice.clip(toRead[i].speech)
                    if (clip == null) {
                        endReading(GuideReading.UNAVAILABLE)
                        return@launch
                    }
                    if (reading != GuideReading.READING) audioManager.requestAudioFocus(focusRequest)
                    if (i != passageIndex) sentenceIndex = 0
                    passageIndex = i
                    play(toRead[i], clip)
                }
                endReading(GuideReading.DONE)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Log.w(TAG, "Playback failed", t)
                endReading(GuideReading.UNAVAILABLE)
            }
        }
    }

    private suspend fun play(passage: Passage, clip: SpeechClip) = coroutineScope {
        val sentences = passage.sentences
        val starts = passage.sentenceStarts(clip.levels)
        fun show(sentence: Int) {
            sentenceIndex = sentence
            readingRange = sentences[sentence].range
            // The neighbours too: their place in the sound is an estimate.
            readCommands = (sentence - 1..sentence + 1).mapNotNull { sentences.getOrNull(it) }
                .flatMap { VoiceCommands.commandsIn(it.speech, language) }.toSet()
        }
        show(sentenceIndex.coerceIn(sentences.indices))
        val first = starts[sentenceIndex]
        reading = GuideReading.READING
        val follow = launch {
            while (true) {
                delay(80L)
                val sentence = starts.indexOfLast { it <= maxOf(first, player.frame()) }
                if (sentence > sentenceIndex) show(sentence)
            }
        }
        player.play(clip, first)
        follow.cancel()
    }

    private fun endReading(state: GuideReading) {
        readingRange = null
        runCatching { audioManager.abandonAudioFocusRequest(focusRequest) }
        reading = state
    }

    private fun stopSpeech() {
        readingJob?.cancel()
        readingJob = null
        readingRange = null
        runCatching { audioManager.abandonAudioFocusRequest(focusRequest) }
    }

    // endregion
    // region Listening

    private var listener: CommandListener? = null
    private var commandLabelJob: Job? = null

    private fun canListen() = isActive && wantsListening && isInForeground && !isReleased

    private fun startListening() {
        if (!canListen() || listening == GuideListening.ON || listening == GuideListening.STARTING) return
        val granted = ContextCompat.checkSelfPermission(appContext, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) {
            listening = GuideListening.NO_PERMISSION
            return
        }
        listening = GuideListening.STARTING
        val commands = listener ?: CommandListener(
            appContext, language, player::level, { readCommands }, ListenerCallbacks()
        ).also { listener = it }
        commands.start()
    }

    private fun stopListening(state: GuideListening) {
        listener?.stop()
        level = 0f
        listening = state
    }

    private inner class ListenerCallbacks : CommandListener.Callbacks {
        private fun onMain(block: () -> Unit) {
            scope.launch(Dispatchers.Main) { if (canListen()) block() }
        }

        override fun onListening() = onMain { listening = GuideListening.ON }
        override fun onLevel(level: Float) = onMain { this@RecipeVoiceGuide.level = level }
        override fun onUnavailable() = onMain { stopListening(GuideListening.UNAVAILABLE) }
        override fun onCommand(command: VoiceCommand) = onMain { execute(command) }
    }

    private fun execute(command: VoiceCommand) {
        lastCommand = command
        commandLabelJob?.cancel()
        commandLabelJob = scope.launch {
            delay(1_800L)
            lastCommand = null
        }
        onCommand(command)
    }

    // endregion

    private companion object {
        const val TAG = "RecipeVoiceGuide"
    }
}
