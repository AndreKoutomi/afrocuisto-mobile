package com.afrocuisto.app.voice

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.os.Process
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import org.vosk.LibVosk
import org.vosk.LogLevel
import org.vosk.Model
import org.vosk.Recognizer
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

/**
 * Listens for the commands without a break and without a sound: the microphone stays open, and the words
 * are recognised on the phone. Nothing that is heard is stored or sent.
 *
 * Callbacks arrive on the listening thread.
 */
class CommandListener(
    context: Context,
    private val language: String,
    /** Loudness of what the app is playing right now. */
    private val playingLevel: () -> Float,
    /** Commands present in what is being read: the guide must not obey itself. */
    private val readCommands: () -> Set<VoiceCommand>,
    private val callbacks: Callbacks
) {
    interface Callbacks {
        fun onListening()
        fun onLevel(level: Float)
        fun onCommand(command: VoiceCommand)
        fun onUnavailable()
    }

    private val appContext = context.applicationContext
    private val executor = Executors.newSingleThreadExecutor { task ->
        Thread({
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
            task.run()
        }, "voice-commands")
    }
    private val run = AtomicInteger()

    // Used by the listening thread only.
    private var model: Model? = null
    private var echoGain = 1.2f

    fun start() {
        val id = run.incrementAndGet()
        executor.execute {
            var failures = 0
            while (id == run.get()) {
                val startedAt = System.nanoTime()
                val result = runCatching { listen(id) }
                if (id != run.get()) return@execute
                // A library or model that cannot be loaded will not load better in a second.
                val error = result.exceptionOrNull()
                Log.w(TAG, "Listening interrupted", error)
                if (System.nanoTime() - startedAt > 30_000_000_000L) failures = 0
                if (model == null || ++failures >= 4) {
                    callbacks.onUnavailable()
                    return@execute
                }
                Thread.sleep(500L * failures)
            }
        }
    }

    fun stop() {
        run.incrementAndGet()
    }

    fun release() {
        stop()
        executor.execute {
            runCatching { model?.close() }
            model = null
        }
        executor.shutdown()
    }

    private fun listen(id: Int) {
        val speechModel = model ?: loadModel().also { model = it }
        if (id != run.get()) return
        val gate = EchoGate(echoGain)
        val detector = CommandDetector(gate, language)
        val grammar = JSONArray(VoiceCommands.recognizedWords(language) + "[unk]").toString()
        val microphone = openMicrophone()
        val echoCanceler = if (AcousticEchoCanceler.isAvailable()) {
            runCatching { AcousticEchoCanceler.create(microphone.audioSessionId)?.apply { enabled = true } }.getOrNull()
        } else {
            null
        }
        try {
            Recognizer(speechModel, SAMPLE_RATE.toFloat(), grammar).use { recognizer ->
                recognizer.setWords(true)
                recognizer.setPartialWords(true)
                microphone.startRecording()
                check(microphone.recordingState == AudioRecord.RECORDSTATE_RECORDING) { "Microphone busy" }
                callbacks.onListening()
                val buffer = ShortArray(FRAME * 2)
                var heardFrames = 0
                while (id == run.get()) {
                    var filled = 0
                    while (filled < buffer.size) {
                        val read = microphone.read(buffer, filled, buffer.size - filled)
                        check(read > 0) { "Microphone error $read" }
                        filled += read
                    }
                    val playing = playingLevel()
                    var level = 0f
                    for (frame in 0 until 2) {
                        val loudness = AudioFrames.rms(buffer, frame * FRAME, (frame + 1) * FRAME)
                        gate.add(loudness, playing)
                        level = maxOf(level, loudness)
                    }
                    heardFrames += 2
                    callbacks.onLevel(((level - 120f) / 2_400f).coerceIn(0f, 1f))

                    val isFinal = recognizer.acceptWaveForm(buffer, buffer.size)
                    val words = parse(if (isFinal) recognizer.result else recognizer.partialResult)
                    if (words.isEmpty()) continue
                    val command = detector.detect(words, isFinal, heardFrames * AudioFrames.FRAME_MS, readCommands())
                    if (command != null && id == run.get()) {
                        recognizer.reset()
                        callbacks.onCommand(command)
                    }
                }
            }
        } finally {
            echoGain = gate.currentGain()
            runCatching { echoCanceler?.release() }
            runCatching { microphone.stop() }
            microphone.release()
        }
    }

    private fun parse(json: String): List<HeardWord> {
        val root = JSONObject(json)
        val list = root.optJSONArray("result") ?: root.optJSONArray("partial_result") ?: return emptyList()
        return List(list.length()) { i ->
            val word = list.getJSONObject(i)
            HeardWord(
                text = word.getString("word"),
                confidence = word.optDouble("conf", 0.0).toFloat(),
                startMs = (word.getDouble("start") * 1000).toInt(),
                endMs = (word.getDouble("end") * 1000).toInt()
            )
        }
    }

    // The guide checks the permission before it starts listening.
    @SuppressLint("MissingPermission")
    private fun openMicrophone(): AudioRecord {
        val minimum = AudioRecord.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        // The first source removes the phone's own sound; the second one exists everywhere.
        for (source in listOf(MediaRecorder.AudioSource.VOICE_COMMUNICATION, MediaRecorder.AudioSource.VOICE_RECOGNITION)) {
            val record = runCatching {
                AudioRecord(
                    source, SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT,
                    maxOf(minimum, SAMPLE_RATE * 2)
                )
            }.getOrNull() ?: continue
            if (record.state == AudioRecord.STATE_INITIALIZED) return record
            record.release()
        }
        error("No microphone")
    }

    /** The recogniser reads real files: the model is unpacked from the app once. */
    private fun loadModel(): Model {
        LibVosk.setLogLevel(LogLevel.WARNINGS)
        val folder = File(appContext.noBackupFilesDir, "$MODEL_ASSET-$MODEL_VERSION")
        if (!folder.exists()) {
            appContext.noBackupFilesDir.listFiles { file -> file.name.startsWith("$MODEL_ASSET-") }
                ?.forEach { it.deleteRecursively() }
            val partial = File(appContext.noBackupFilesDir, "$MODEL_ASSET-partial")
            copyAsset(MODEL_ASSET, partial)
            check(partial.renameTo(folder)) { "Model not unpacked" }
        }
        return Model(folder.path)
    }

    private fun copyAsset(path: String, target: File) {
        val children = appContext.assets.list(path).orEmpty()
        if (children.isEmpty()) {
            appContext.assets.open(path).use { input -> target.outputStream().use { input.copyTo(it) } }
        } else {
            target.mkdirs()
            children.forEach { copyAsset("$path/$it", File(target, it)) }
        }
    }

    private companion object {
        const val TAG = "CommandListener"
        const val SAMPLE_RATE = 16_000
        const val FRAME = SAMPLE_RATE * AudioFrames.FRAME_MS / 1000
        const val MODEL_ASSET = "voice-fr"
        const val MODEL_VERSION = 1
    }
}
