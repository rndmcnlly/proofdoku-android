package org.designreasoning.proofdoku.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class ProofSoundEngine(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val executor = Executors.newSingleThreadExecutor()

    private val _soundEnabled = MutableStateFlow(prefs.getBoolean(KEY_SOUND_ENABLED, true))
    val soundEnabled: StateFlow<Boolean> = _soundEnabled.asStateFlow()

    fun toggleSound() {
        val next = !_soundEnabled.value
        _soundEnabled.value = next
        prefs.edit().putBoolean(KEY_SOUND_ENABLED, next).apply()
        if (next) {
            playSelectTarget()
        }
    }

    fun playSelectTarget() {
        enqueue {
            val samples = renderPluck(freqHz = 440.0, durationMs = 55, gain = 0.22, harmonic2 = 0.20)
            playPcm(samples)
        }
    }

    fun playToggleEvidence(added: Boolean, remainingCandidates: Int) {
        enqueue {
            if (!added) {
                val samples = renderGlide(startHz = 392.0, endHz = 293.66, durationMs = 60, gain = 0.20)
                playPcm(samples)
            } else {
                // Warm C-major pentatonic climb as ambiguity shrinks from 9 down to 1
                val scale = doubleArrayOf(
                    523.25, // C5 (9)
                    523.25, // C5 (8)
                    587.33, // D5 (7)
                    659.25, // E5 (6)
                    783.99, // G5 (5)
                    880.00, // A5 (4)
                    1046.50, // C6 (3)
                    1174.66, // D6 (2)
                    1318.51  // E6 (1)
                )
                val idx = (9 - remainingCandidates.coerceIn(1, 9)).coerceIn(0, scale.lastIndex)
                val samples = renderPluck(freqHz = scale[idx], durationMs = 85, gain = 0.24, harmonic2 = 0.28)
                playPcm(samples)
            }
        }
    }

    fun playUniqueReached() {
        enqueue {
            val note1 = renderPluck(freqHz = 783.99, durationMs = 70, gain = 0.22, harmonic2 = 0.25)
            val note2 = renderPluck(freqHz = 987.77, durationMs = 130, gain = 0.25, harmonic2 = 0.20)
            playPcm(concatenateWithOffset(note1, note2, offsetMs = 48))
        }
    }

    fun playCommitProof(isOptimalPar: Boolean) {
        enqueue {
            if (isOptimalPar) {
                val n1 = renderPluck(523.25, 90, 0.24, 0.25)
                val n2 = renderPluck(659.25, 95, 0.24, 0.25)
                val n3 = renderPluck(1046.50, 180, 0.28, 0.18)
                val mix12 = concatenateWithOffset(n1, n2, offsetMs = 45)
                playPcm(concatenateWithOffset(mix12, n3, offsetMs = 95))
            } else {
                val n1 = renderPluck(523.25, 85, 0.23, 0.22)
                val n2 = renderPluck(783.99, 150, 0.26, 0.18)
                playPcm(concatenateWithOffset(n1, n2, offsetMs = 55))
            }
        }
    }

    fun playHint() {
        enqueue {
            val bell = renderPluck(freqHz = 880.0, durationMs = 135, gain = 0.20, harmonic2 = 0.35)
            playPcm(bell)
        }
    }

    fun playUndo() {
        enqueue {
            val glide = renderGlide(startHz = 349.23, endHz = 246.94, durationMs = 75, gain = 0.20)
            playPcm(glide)
        }
    }

    fun playVictory() {
        enqueue {
            val notes = doubleArrayOf(523.25, 659.25, 783.99, 1174.66) // C5 E5 G5 D6
            var acc = renderPluck(notes[0], 140, 0.24, 0.22)
            acc = concatenateWithOffset(acc, renderPluck(notes[1], 140, 0.24, 0.22), offsetMs = 85)
            acc = concatenateWithOffset(acc, renderPluck(notes[2], 160, 0.25, 0.20), offsetMs = 170)
            acc = concatenateWithOffset(acc, renderPluck(notes[3], 300, 0.28, 0.15), offsetMs = 255)
            playPcm(acc)
        }
    }

    private fun enqueue(block: () -> Unit) {
        if (!_soundEnabled.value) return
        executor.execute {
            runCatching { block() }
        }
    }

    private fun renderPluck(
        freqHz: Double,
        durationMs: Int,
        gain: Double,
        harmonic2: Double
    ): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        val attackSamples = (SAMPLE_RATE * 6) / 1000 // 6ms smooth attack
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val attackEnv = if (i < attackSamples) i.toDouble() / attackSamples else 1.0
            val decayEnv = exp(-5.5 * (i.toDouble() / count))
            val wave = sin(2.0 * PI * freqHz * t) +
                harmonic2 * sin(2.0 * PI * (freqHz * 2.0) * t) * exp(-8.0 * t)
            val sample = (wave * attackEnv * decayEnv * gain * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = sample.toShort()
        }
        return out
    }

    private fun renderGlide(
        startHz: Double,
        endHz: Double,
        durationMs: Int,
        gain: Double
    ): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        val attackSamples = (SAMPLE_RATE * 5) / 1000
        var phase = 0.0
        for (i in 0 until count) {
            val progress = i.toDouble() / count
            val freq = startHz + (endHz - startHz) * progress
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val attackEnv = if (i < attackSamples) i.toDouble() / attackSamples else 1.0
            val decayEnv = exp(-5.0 * progress)
            val sample = (sin(phase) * attackEnv * decayEnv * gain * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = sample.toShort()
        }
        return out
    }

    private fun concatenateWithOffset(first: ShortArray, second: ShortArray, offsetMs: Int): ShortArray {
        val offsetSamples = (SAMPLE_RATE * offsetMs) / 1000
        val total = maxOf(first.size, offsetSamples + second.size)
        val mix = ShortArray(total)
        for (i in first.indices) {
            mix[i] = first[i]
        }
        for (i in second.indices) {
            val idx = offsetSamples + i
            val summed = (mix[idx].toInt() + second[i].toInt())
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            mix[idx] = summed.toShort()
        }
        return mix
    }

    private fun playPcm(samples: ShortArray) {
        if (samples.isEmpty()) return
        val minBufBytes = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(samples.size * 2)

        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val format = AudioFormat.Builder()
            .setSampleRate(SAMPLE_RATE)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()

        val track = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(format)
                .setBufferSizeInBytes(maxOf(minBufBytes, samples.size * 2))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
        } else {
            @Suppress("DEPRECATION")
            AudioTrack(
                android.media.AudioManager.STREAM_MUSIC,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                samples.size * 2,
                AudioTrack.MODE_STATIC
            )
        }

        try {
            track.write(samples, 0, samples.size)
            track.play()
            val sleepMs = (samples.size * 1000L) / SAMPLE_RATE + 25L
            Thread.sleep(sleepMs)
        } finally {
            runCatching {
                track.stop()
                track.release()
            }
        }
    }

    companion object {
        private const val SAMPLE_RATE = 24_000
        private const val PREFS_NAME = "proofdoku_audio_prefs"
        private const val KEY_SOUND_ENABLED = "sound_enabled"
    }
}
