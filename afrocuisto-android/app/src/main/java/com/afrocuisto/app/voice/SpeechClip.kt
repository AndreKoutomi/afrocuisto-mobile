package com.afrocuisto.app.voice

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

/** Mono 16-bit sound, with its loudness every 50 ms. No Android dependency: covered by unit tests. */
class SpeechClip(val samples: ShortArray, val sampleRate: Int) {
    val levels: FloatArray = loudness(samples, sampleRate * AudioFrames.FRAME_MS / 1000)

    companion object {
        private fun loudness(samples: ShortArray, frame: Int) = FloatArray((samples.size + frame - 1) / frame) { i ->
            AudioFrames.rms(samples, i * frame, minOf(samples.size, (i + 1) * frame))
        }

        /** Reads a WAV file, or raw PCM when there is no header. Null if it is not mono or stereo 16-bit sound. */
        fun fromBytes(bytes: ByteArray, mimeType: String = ""): SpeechClip? {
            val data = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            var rate = Regex("rate=(\\d+)").find(mimeType)?.groupValues?.get(1)?.toIntOrNull() ?: 24_000
            var channels = 1
            var from = 0
            var to = bytes.size
            if (bytes.size >= 12 && String(bytes, 0, 4, Charsets.ISO_8859_1) == "RIFF") {
                var position = 12
                from = -1
                while (position + 8 <= bytes.size && from < 0) {
                    val name = String(bytes, position, 4, Charsets.ISO_8859_1)
                    val size = data.getInt(position + 4)
                    val body = position + 8
                    if (name == "fmt " && body + 16 <= bytes.size) {
                        channels = data.getShort(body + 2).toInt()
                        rate = data.getInt(body + 4)
                        if (data.getShort(body + 14).toInt() != 16) return null
                    } else if (name == "data") {
                        from = body
                        // A streamed file announces no size, or an impossible one.
                        if (size > 0 && size <= bytes.size - body) to = body + size
                    }
                    if (size < 0) break
                    position = body + size + (size and 1)
                }
            }
            if (from < 0 || channels !in 1..2 || rate !in 8_000..48_000) return null
            val count = (to - from) / (2 * channels)
            if (count < rate / 20) return null
            return SpeechClip(ShortArray(count) { data.getShort(from + it * 2 * channels) }, rate)
        }
    }
}

object AudioFrames {
    const val FRAME_MS = 50

    fun rms(samples: ShortArray, from: Int, to: Int): Float {
        if (to <= from) return 0f
        var sum = 0.0
        for (i in from until to) sum += samples[i].toDouble() * samples[i]
        return sqrt(sum / (to - from)).toFloat()
    }
}
