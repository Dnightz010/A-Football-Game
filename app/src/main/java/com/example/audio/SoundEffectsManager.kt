package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.model.MatchEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SoundEffectsManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    @Volatile
    var enabled: Boolean = true

    fun play(event: MatchEvent) {
        if (!enabled) return
        scope.launch {
            when (event) {
                MatchEvent.KICK -> playTone(freqStart = 180f, freqEnd = 70f, durationMs = 75, volume = 0.4f)
                MatchEvent.POWER_SHOT -> playTone(freqStart = 240f, freqEnd = 55f, durationMs = 120, volume = 0.55f)
                MatchEvent.POST_HIT -> playTone(freqStart = 980f, freqEnd = 740f, durationMs = 180, volume = 0.45f)
                MatchEvent.SAVE -> playTone(freqStart = 320f, freqEnd = 120f, durationMs = 95, volume = 0.42f)
                MatchEvent.TACKLE -> playTone(freqStart = 140f, freqEnd = 65f, durationMs = 65, volume = 0.3f)
                MatchEvent.WHISTLE -> playWhistle()
                MatchEvent.GOAL -> playGoalFanfare()
            }
        }
    }

    private fun playWhistle() {
        playTone(freqStart = 2850f, freqEnd = 2950f, durationMs = 240, volume = 0.25f)
    }

    private fun playGoalFanfare() {
        playTone(freqStart = 523.25f, freqEnd = 523.25f, durationMs = 110, volume = 0.32f)
        Thread.sleep(95)
        playTone(freqStart = 659.25f, freqEnd = 659.25f, durationMs = 110, volume = 0.32f)
        Thread.sleep(95)
        playTone(freqStart = 783.99f, freqEnd = 1046.5f, durationMs = 280, volume = 0.38f)
    }

    private fun playTone(freqStart: Float, freqEnd: Float, durationMs: Int, volume: Float) {
        try {
            val sampleRate = 22050
            val numSamples = (sampleRate * (durationMs / 1000f)).toInt().coerceAtLeast(1)
            val buffer = ShortArray(numSamples)
            var phase = 0.0
            for (i in 0 until numSamples) {
                val t = i.toFloat() / numSamples
                val freq = freqStart + (freqEnd - freqStart) * t
                val envelope = exp(-4.5f * t)
                phase += 2.0 * PI * freq / sampleRate
                val sample = (sin(phase) * envelope * volume * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                buffer[i] = sample.toShort()
            }

            val minBufSize = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(buffer.size * 2)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBufSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(buffer, 0, buffer.size)
            track.play()
            Thread.sleep(durationMs.toLong() + 40L)
            track.stop()
            track.release()
        } catch (_: Throwable) {
            // Safely ignore audio device unavailability on headless or muted systems
        }
    }
}
