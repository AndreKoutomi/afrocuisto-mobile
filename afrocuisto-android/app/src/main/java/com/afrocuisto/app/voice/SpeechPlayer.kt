package com.afrocuisto.app.voice

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Plays one clip at a time and tells how loud it is, so the microphone can recognise its echo. */
class SpeechPlayer(private val attributes: AudioAttributes) {
    private class Playing(val track: AudioTrack, val clip: SpeechClip, val from: Int)

    @Volatile private var playing: Playing? = null

    fun level(): Float {
        val current = playing ?: return 0f
        val frame = frame()
        val levels = current.clip.levels
        return maxOf(levels.getOrElse(frame) { 0f }, levels.getOrElse(frame - 1) { 0f })
    }

    /** Place reached in the clip, in frames of [AudioFrames.FRAME_MS]. */
    fun frame(): Int {
        val current = playing ?: return 0
        val head = runCatching { current.track.playbackHeadPosition }.getOrDefault(0)
        return (current.from + head) / (current.clip.sampleRate * AudioFrames.FRAME_MS / 1000)
    }

    /** Returns when the last sound has been heard. Cancelling cuts the sound at once. */
    suspend fun play(clip: SpeechClip, fromFrame: Int = 0) = withContext(Dispatchers.IO) {
        val from = (fromFrame * (clip.sampleRate * AudioFrames.FRAME_MS / 1000)).coerceIn(0, clip.samples.size - 1)
        val minimum = AudioTrack.getMinBufferSize(
            clip.sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT
        )
        val track = AudioTrack.Builder()
            .setAudioAttributes(attributes)
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(clip.sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(maxOf(minimum, clip.sampleRate * 2 / 5))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        try {
            playing = Playing(track, clip, from)
            track.play()
            val step = clip.sampleRate / 50
            var position = from
            while (position < clip.samples.size) {
                ensureActive()
                val written = track.write(clip.samples, position, minOf(step, clip.samples.size - position))
                check(written > 0) { "Playback error $written" }
                position += written
            }
            // The silence pushes the last word out, and starts a clip shorter than the buffer.
            val silence = ShortArray(track.bufferSizeInFrames)
            track.write(silence, 0, silence.size)
            var waited = 0
            while (track.playbackHeadPosition < clip.samples.size - from && waited < 1_000) {
                delay(20)
                waited += 20
            }
        } finally {
            playing = null
            runCatching {
                track.pause()
                track.flush()
            }
            track.release()
        }
    }
}
