package com.afrocuisto.app.voice

import com.afrocuisto.app.voice.VoiceCommand.*
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CommandDetectorTest {
    private val gate = EchoGate()
    private val detector = CommandDetector(gate, "fr")
    private var now = 0

    private fun hear(ms: Int, heard: Float, playing: Float) {
        repeat(ms / 50) { gate.add(heard, playing) }
        now += ms
    }

    private fun say(word: String, isFinal: Boolean = true, confidence: Float = 0.9f, read: Set<VoiceCommand> = emptySet()) =
        detector.detect(listOf(HeardWord(word, confidence, now - 900, now - 300)), isFinal, now, read)

    @Test fun ownVoiceIsIgnoredAndTheCookIsHeard() {
        hear(4_000, heard = 400f, playing = 2_000f)
        assertNull(say("suivant"))
        hear(900, heard = 1_800f, playing = 2_000f)
        assertNull(say("suivant", read = setOf(NEXT)))
        assertNull(say("suivant", confidence = 0.3f))
        assertEquals(NEXT, say("suivant", isFinal = false))
        assertNull("obeyed once", say("suivant"))
    }

    @Test fun silenceWaitsForTheEndOfTheSentence() {
        hear(3_000, heard = 40f, playing = 0f)
        assertNull(say("arrête", isFinal = false))
        assertNull(detector.detect(listOf(HeardWord("arrête", 1f, now - 900, now - 500), HeardWord("[unk]", 1f, now - 500, now)), true, now, emptySet()))
        assertNull(say("arrête", confidence = 0.4f))
        assertEquals(STOP, say("arrête"))
    }

    @Test fun oldFramesAreForgottenSafely() {
        hear(60_000, heard = 300f, playing = 1_500f)
        assertNull(detector.detect(listOf(HeardWord("pause", 1f, 100, 700)), true, now, emptySet()))
    }

    @Test fun wavFiles() {
        fun wav(samples: Int, announced: Int) = ByteBuffer.allocate(44 + samples * 2).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray()); putInt(0); put("WAVEfmt ".toByteArray()); putInt(16)
            putShort(1); putShort(1); putInt(22_050); putInt(44_100); putShort(2); putShort(16)
            put("data".toByteArray()); putInt(announced)
            repeat(samples) { putShort(1_000) }
        }.array()
        for (announced in listOf(8_000, 0, -1)) {
            val clip = SpeechClip.fromBytes(wav(4_000, announced))!!
            assertEquals(22_050, clip.sampleRate)
            assertEquals(4_000, clip.samples.size)
            assertEquals(1_000f, clip.levels.first(), 1f)
        }
        assertEquals(16_000, SpeechClip.fromBytes(ByteArray(8_000), "audio/l16;rate=16000")!!.sampleRate)
        assertNull(SpeechClip.fromBytes(ByteArray(10)))
    }
}
