package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Random
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class ZenAudioEngine(private val scope: CoroutineScope) {

    private val sampleRate = 44100
    private var ambientTrack: AudioTrack? = null
    private var ambientJob: Job? = null
    private var currentAmbientType: String = "OFF"
    private var currentVolume: Float = 0.5f

    fun playSingingBowlChime(enabled: Boolean = true) {
        if (!enabled) return
        scope.launch(Dispatchers.Default) {
            val durationSeconds = 3.0
            val numSamples = (durationSeconds * sampleRate).toInt()
            val samples = ShortArray(numSamples)

            val f0 = 528.0 // Solfeggio frequency for peaceful focus
            val f1 = 1056.0
            val f2 = 1584.0
            val f3 = 2112.0
            val fSub = 264.0

            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                // Exponential decay envelope
                val envMain = exp(-1.2 * t)
                val envHarmonic = exp(-2.5 * t)
                val envFast = exp(-4.5 * t)
                val attack = if (t < 0.02) t / 0.02 else 1.0

                // Additive synthesis with subtle frequency beating (shimmer)
                val wave0 = sin(2.0 * PI * f0 * t) + 0.3 * sin(2.0 * PI * (f0 + 1.2) * t)
                val wave1 = 0.5 * sin(2.0 * PI * f1 * t)
                val wave2 = 0.25 * sin(2.0 * PI * f2 * t)
                val wave3 = 0.12 * sin(2.0 * PI * f3 * t)
                val waveSub = 0.4 * sin(2.0 * PI * fSub * t)

                val signal = attack * (wave0 * envMain + waveSub * envMain + wave1 * envHarmonic + wave2 * envFast + wave3 * envFast) * 0.35
                val clamped = (signal.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
                samples[i] = clamped
            }

            playBuffer(samples)
        }
    }

    /**
     * Subtle warm harmonic chime when Flip to Still locks into focus
     */
    fun playFocusStartCue(enabled: Boolean = true) {
        if (!enabled) return
        scope.launch(Dispatchers.Default) {
            val durationSeconds = 1.2
            val numSamples = (durationSeconds * sampleRate).toInt()
            val samples = ShortArray(numSamples)

            val notes = listOf(Pair(0.0, 440.0), Pair(0.18, 554.37)) // A4 -> C#5 peaceful rise
            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                var sum = 0.0
                for ((startTime, freq) in notes) {
                    if (t >= startTime) {
                        val localT = t - startTime
                        val attack = if (localT < 0.012) localT / 0.012 else 1.0
                        val env = exp(-2.8 * localT)
                        val w = sin(2.0 * PI * freq * localT) + 0.25 * sin(2.0 * PI * (freq * 2) * localT)
                        sum += attack * w * env * 0.22
                    }
                }
                samples[i] = (sum.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
            }
            playBuffer(samples)
        }
    }

    /**
     * Gentle milestone chime (25%, 50%, 75%)
     */
    fun playMilestoneCue(percentage: Int, enabled: Boolean = true) {
        if (!enabled) return
        scope.launch(Dispatchers.Default) {
            val durationSeconds = 1.5
            val numSamples = (durationSeconds * sampleRate).toInt()
            val samples = ShortArray(numSamples)

            val freq = when (percentage) {
                25 -> 587.33 // D5
                50 -> 659.25 // E5
                75 -> 783.99 // G5
                else -> 523.25
            }

            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                val attack = if (t < 0.01) t / 0.01 else 1.0
                val env = exp(-2.2 * t)
                val signal = attack * (sin(2.0 * PI * freq * t) + 0.3 * sin(2.0 * PI * (freq * 2) * t)) * env * 0.2
                samples[i] = (signal.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
            }
            playBuffer(samples)
        }
    }

    /**
     * Soft descending peaceful tone for intentional pauses
     */
    fun playIntentionalPauseCue(enabled: Boolean = true) {
        if (!enabled) return
        scope.launch(Dispatchers.Default) {
            val durationSeconds = 1.0
            val numSamples = (durationSeconds * sampleRate).toInt()
            val samples = ShortArray(numSamples)

            val notes = listOf(Pair(0.0, 523.25), Pair(0.15, 392.0)) // C5 -> G4
            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                var sum = 0.0
                for ((startTime, freq) in notes) {
                    if (t >= startTime) {
                        val localT = t - startTime
                        val attack = if (localT < 0.015) localT / 0.015 else 1.0
                        val env = exp(-3.0 * localT)
                        sum += attack * sin(2.0 * PI * freq * localT) * env * 0.2
                    }
                }
                samples[i] = (sum.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
            }
            playBuffer(samples)
        }
    }

    fun playSessionCompleteChime(enabled: Boolean = true) {
        if (!enabled) return
        scope.launch(Dispatchers.Default) {
            val durationSeconds = 3.5
            val numSamples = (durationSeconds * sampleRate).toInt()
            val samples = ShortArray(numSamples)

            // Ascending Zen chords: C5 (523Hz) -> E5 (659Hz) -> G5 (784Hz)
            val notes = listOf(Pair(0.0, 523.25), Pair(0.4, 659.25), Pair(0.8, 783.99))

            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                var sum = 0.0

                for ((startTime, freq) in notes) {
                    if (t >= startTime) {
                        val localT = t - startTime
                        val attack = if (localT < 0.015) localT / 0.015 else 1.0
                        val env = exp(-1.5 * localT)
                        val overtone = exp(-3.0 * localT)
                        val w = sin(2.0 * PI * freq * localT) + 0.35 * sin(2.0 * PI * (freq * 2) * localT) * overtone
                        sum += attack * w * env * 0.28
                    }
                }

                val clamped = (sum.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
                samples[i] = clamped
            }

            playBuffer(samples)
        }
    }

    fun playSoftClick(enabled: Boolean = true) {
        if (!enabled) return
        scope.launch(Dispatchers.Default) {
            val durationSeconds = 0.05
            val numSamples = (durationSeconds * sampleRate).toInt()
            val samples = ShortArray(numSamples)
            val freq = 800.0

            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                val env = exp(-40.0 * t)
                val signal = sin(2.0 * PI * freq * t) * env * 0.25
                samples[i] = (signal.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
            }
            playBuffer(samples)
        }
    }

    private fun playBuffer(samples: ShortArray) {
        try {
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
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
                .setBufferSizeInBytes(samples.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(samples, 0, samples.size)
            track.play()
            scope.launch(Dispatchers.Default) {
                val durationMs = (samples.size.toDouble() / sampleRate * 1000).toLong() + 500
                delay(durationMs)
                try {
                    track.stop()
                    track.release()
                } catch (_: Exception) {}
            }
        } catch (_: Exception) {}
    }

    fun setAmbientSound(type: String, volume: Float, isRunning: Boolean) {
        currentAmbientType = type
        currentVolume = volume

        if (!isRunning || type == "OFF") {
            stopAmbient()
            return
        }

        if (ambientJob == null || !ambientJob!!.isActive) {
            startAmbient(type)
        } else {
            ambientTrack?.setVolume(currentVolume)
        }
    }

    private fun startAmbient(type: String) {
        stopAmbient()
        if (type == "OFF") return

        ambientJob = scope.launch(Dispatchers.Default) {
            val bufferSize = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(sampleRate / 4)

            try {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferSize * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                ambientTrack = track
                track.setVolume(currentVolume)
                track.play()

                val random = Random()
                val chunk = ShortArray(bufferSize)
                var lastVal = 0.0
                var phase = 0.0
                var phaseLfo = 0.0

                while (isActive) {
                    for (i in 0 until bufferSize) {
                        val sample = when (currentAmbientType) {
                            "RAIN" -> {
                                // Filtered pink noise + occasional soft raindrop impulses
                                val white = random.nextDouble() * 2.0 - 1.0
                                lastVal = 0.95 * lastVal + 0.05 * white
                                var s = lastVal * 0.4
                                if (random.nextDouble() < 0.003) {
                                    s += (random.nextDouble() * 0.6 - 0.3)
                                }
                                s
                            }
                            "STREAM" -> {
                                // Flowing gentle bubbling stream
                                phase += 2.0 * PI * 220.0 / sampleRate
                                phaseLfo += 2.0 * PI * 0.8 / sampleRate
                                val lfo = 0.5 + 0.5 * sin(phaseLfo)
                                val white = random.nextDouble() * 2.0 - 1.0
                                lastVal = 0.92 * lastVal + 0.08 * white
                                (lastVal * 0.3 + sin(phase) * 0.05 * lfo)
                            }
                            "ALPHA_WAVES" -> {
                                // 432 Hz drone with 10 Hz binaural beat sensation
                                phase += 2.0 * PI * 432.0 / sampleRate
                                phaseLfo += 2.0 * PI * 10.0 / sampleRate
                                val mod = 0.7 + 0.3 * sin(phaseLfo)
                                sin(phase) * 0.25 * mod
                            }
                            "WHITE_NOISE" -> {
                                // Soft low-pass filtered noise
                                val white = random.nextDouble() * 2.0 - 1.0
                                lastVal = 0.9 * lastVal + 0.1 * white
                                lastVal * 0.35
                            }
                            else -> 0.0
                        }
                        chunk[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
                    }
                    track.write(chunk, 0, chunk.size)
                }
            } catch (_: Exception) {}
        }
    }

    fun stopAmbient() {
        ambientJob?.cancel()
        ambientJob = null
        try {
            ambientTrack?.stop()
            ambientTrack?.release()
        } catch (_: Exception) {}
        ambientTrack = null
    }
}
