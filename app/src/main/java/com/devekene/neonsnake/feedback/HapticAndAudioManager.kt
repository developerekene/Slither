package com.devekene.neonsnake.feedback

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

class HapticAndAudioManager(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val vibrator: Vibrator? by lazy {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (_: Throwable) {
            null
        }
    }

    fun onTurn(hapticsEnabled: Boolean) {
        if (!hapticsEnabled) return
        vibrateOneShot(durationMs = 10L, amplitude = 55)
    }

    fun onEatNormal(hapticsEnabled: Boolean, soundEnabled: Boolean) {
        if (hapticsEnabled) {
            vibrateOneShot(durationMs = 22L, amplitude = 135)
        }
        if (soundEnabled) {
            playRetroChirp(startHz = 520.0, endHz = 880.0, durationMs = 65)
        }
    }

    fun onEatBonus(hapticsEnabled: Boolean, soundEnabled: Boolean) {
        if (hapticsEnabled) {
            vibratePattern(longArrayOf(0L, 22L, 35L, 36L), intArrayOf(0, 170, 0, 230))
        }
        if (soundEnabled) {
            playRetroChirp(startHz = 660.0, endHz = 1320.0, durationMs = 115)
        }
    }

    fun onCrash(hapticsEnabled: Boolean, soundEnabled: Boolean) {
        if (hapticsEnabled) {
            vibratePattern(longArrayOf(0L, 45L, 30L, 70L), intArrayOf(0, 220, 0, 180))
        }
        if (soundEnabled) {
            playRetroChirp(startHz = 320.0, endHz = 110.0, durationMs = 210)
        }
    }

    fun onButtonTap(hapticsEnabled: Boolean) {
        if (!hapticsEnabled) return
        vibrateOneShot(durationMs = 12L, amplitude = 70)
    }

    private fun vibrateOneShot(durationMs: Long, amplitude: Int) {
        val vib = vibrator ?: return
        try {
            if (!vib.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(durationMs)
            }
        } catch (_: Throwable) {
            // Safe no-op on devices without vibrator hardware
        }
    }

    private fun vibratePattern(timings: LongArray, amplitudes: IntArray) {
        val vib = vibrator ?: return
        try {
            if (!vib.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(timings, -1)
            }
        } catch (_: Throwable) {
            // Safe no-op
        }
    }

    private fun playRetroChirp(startHz: Double, endHz: Double, durationMs: Int) {
        scope.launch {
            var track: AudioTrack? = null
            try {
                val sampleRate = 22050
                val numSamples = (sampleRate * durationMs) / 1000
                val buffer = ShortArray(numSamples)
                var phase = 0.0
                for (i in 0 until numSamples) {
                    val progress = i.toDouble() / numSamples.toDouble()
                    val freq = startHz + (endHz - startHz) * progress
                    phase += 2.0 * PI * freq / sampleRate
                    val envelope = (1.0 - progress * 0.65)
                    // 8-bit square wave synth feel
                    val wave = if (sin(phase) >= 0.0) 1.0 else -1.0
                    buffer[i] = (wave * envelope * 3600.0).toInt().toShort()
                }

                val attributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val format = AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()

                track = AudioTrack.Builder()
                    .setAudioAttributes(attributes)
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(buffer.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(buffer, 0, buffer.size)
                track.play()
                Thread.sleep(durationMs.toLong() + 20L)
            } catch (_: Throwable) {
                // Ignore audio hardware limitations cleanly
            } finally {
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Throwable) {
                }
            }
        }
    }
}
