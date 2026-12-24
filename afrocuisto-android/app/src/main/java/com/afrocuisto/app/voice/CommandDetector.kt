package com.afrocuisto.app.voice

/** A word written by the recogniser, timed from the opening of the microphone. */
data class HeardWord(val text: String, val confidence: Float, val startMs: Int, val endMs: Int)

/**
 * Tells the voice of the cook from the guide's own voice coming back through the microphone.
 *
 * The app knows how loud it is playing at every moment. It learns how much of that sound the microphone
 * picks up; whatever is clearly louder comes from someone in the room.
 * Tuned on recorded recipe steps mixed with commands. No Android dependency: covered by unit tests.
 */
class EchoGate(private var gain: Float = 1.2f) {
    private val microphone = FloatArray(CAPACITY)
    private val played = FloatArray(CAPACITY)
    private var count = 0

    /** One frame of [AudioFrames.FRAME_MS]: loudness heard, and loudness played at that moment. */
    fun add(heard: Float, playing: Float) {
        microphone[count % CAPACITY] = heard
        played[count % CAPACITY] = playing
        count++
        if (count % 20 == 0) learn(count)
    }

    fun currentGain() = gain

    private val oldest get() = (count - CAPACITY).coerceAtLeast(0)

    /** The sound reaches the microphone late, by an amount that depends on the phone. */
    private fun recentlyPlayed(frame: Int): Float {
        var loudest = 0f
        for (i in maxOf(oldest, frame - ECHO_FRAMES + 1)..frame) loudest = maxOf(loudest, played[i % CAPACITY])
        return loudest
    }

    private fun learn(until: Int) {
        val ratios = (oldest until until).mapNotNull { frame ->
            recentlyPlayed(frame).takeIf { it > AUDIBLE }?.let { microphone[frame % CAPACITY] / it }
        }
        if (ratios.size >= 15) gain = ratios.sorted()[(ratios.size - 1) * 85 / 100]
    }

    private fun frames(startMs: Int, endMs: Int): IntRange {
        val first = (startMs / AudioFrames.FRAME_MS).coerceIn(oldest, count)
        val last = (endMs / AudioFrames.FRAME_MS - 1).coerceAtLeast(first).coerceAtMost(count - 1)
        return first..last
    }

    fun overlapsReading(startMs: Int, endMs: Int) = frames(startMs, endMs).any { recentlyPlayed(it) > AUDIBLE }

    fun isSomeoneSpeaking(startMs: Int, endMs: Int): Boolean {
        val frames = frames(startMs, endMs)
        if (frames.isEmpty()) return false
        // Learnt on what came before, so that the word itself does not raise the bar.
        learn((frames.first - 4).coerceAtLeast(oldest))
        val sorted = (oldest..frames.last).map { microphone[it % CAPACITY] }.sorted()
        val noise = sorted[(sorted.size - 1) / 10]
        val louder = frames.count { microphone[it % CAPACITY] > 1.3f * gain * recentlyPlayed(it) + 2f * noise + 60f }
        return louder >= 0.4f * frames.count()
    }

    private companion object {
        const val CAPACITY = 400
        const val ECHO_FRAMES = 10
        const val AUDIBLE = 300f
    }
}

/** Decides whether what the recogniser wrote is an order given to the guide. */
class CommandDetector(private val gate: EchoGate, private val language: String) {
    private var ignoreBeforeMs = 0

    /**
     * [isFinal] is false while the sentence goes on. Over the reading a command counts at once; in silence
     * the end is awaited, since « arrête » may be the start of « arrête de crier ».
     */
    fun detect(words: List<HeardWord>, isFinal: Boolean, nowMs: Int, readCommands: Set<VoiceCommand>): VoiceCommand? {
        val (over, alone) = words.filter { it.startMs >= ignoreBeforeMs }
            .partition { gate.overlapsReading(it.startMs, it.endMs) }
        val shouted = over.firstOrNull { word ->
            val command = VoiceCommands.exact(word.text, language)
            command != null && command !in readCommands && word.confidence >= 0.5f &&
                word.endMs - word.startMs >= 180 && (isFinal || nowMs - word.endMs >= 250) &&
                gate.isSomeoneSpeaking(word.startMs, word.endMs)
        }
        if (shouted != null) return obey(VoiceCommands.exact(shouted.text, language), nowMs)
        if (!isFinal || alone.isEmpty()) return null
        if (alone.any { VoiceCommands.exact(it.text, language) != null && it.confidence < 0.6f }) return null
        return obey(VoiceCommands.parseAlone(alone.joinToString(" ") { it.text }, language), nowMs)
    }

    /** The same word is never obeyed twice. */
    private fun obey(command: VoiceCommand?, nowMs: Int): VoiceCommand? {
        if (command != null) ignoreBeforeMs = nowMs
        return command
    }
}
