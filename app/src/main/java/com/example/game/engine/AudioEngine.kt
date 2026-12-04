package com.example.game.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class AudioEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var musicJob: Job? = null
    private var currentTheme: String = "menu"
    private val sfxSemaphore = Semaphore(2)
    @Volatile private var lastStepMs: Long = 0L

    @Volatile var musicEnabled: Boolean = true
    @Volatile var sfxEnabled: Boolean = true
    @Volatile var musicVolume: Float = 0.55f
    @Volatile var sfxVolume: Float = 0.75f

    private val sampleRate = 22050

    fun startMusic(theme: String) {
        if (currentTheme == theme && musicJob?.isActive == true) return
        currentTheme = theme
        musicJob?.cancel()
        musicJob = scope.launch {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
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
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@launch

            if (track.state != AudioTrack.STATE_INITIALIZED) {
                runCatching { track.release() }
                return@launch
            }

            val started = runCatching { track.play() }.isSuccess
            if (!started) {
                runCatching { track.release() }
                return@launch
            }

            var step = 0
            try {
                while (isActive) {
                    if (!musicEnabled || musicVolume <= 0.01f) {
                        delay(200)
                        continue
                    }
                    val notes = motifForTheme(currentTheme)
                    val freq = notes[step % notes.size]
                    val bass = notes[(step / 4) % notes.size] * 0.5
                    val durMs = if (currentTheme == "boss") 190 else if (currentTheme == "rbd") 340 else 280
                    val samples = (sampleRate * durMs) / 1000
                    val buf = ShortArray(samples)
                    val vol = musicVolume * 0.20f
                    for (i in 0 until samples) {
                        val t = i.toDouble() / sampleRate
                        val env = exp(-4.5 * t) * (1.0 - exp(-80.0 * t))
                        val lead = sin(2.0 * PI * freq * t) + 0.35 * sin(4.0 * PI * freq * t)
                        val pad = 0.45 * sin(2.0 * PI * bass * t)
                        val v = ((lead * env + pad * 0.4) * vol * Short.MAX_VALUE).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        buf[i] = v.toShort()
                    }
                    val written = runCatching { track.write(buf, 0, buf.size) }.getOrDefault(-1)
                    if (written < 0) break
                    step++
                }
            } catch (_: Throwable) {
                // Gracefully exit audio loop on device audio interruption
            } finally {
                runCatching {
                    if (track.playState == AudioTrack.PLAYSTATE_PLAYING) track.stop()
                }
                runCatching { track.release() }
            }
        }
    }

    fun playSfx(kind: String) {
        if (!sfxEnabled || sfxVolume <= 0.01f) return
        val now = System.currentTimeMillis()
        if (kind == "step" || kind == "dialogue") {
            if (now - lastStepMs < 110L) return
            lastStepMs = now
        }
        if (!sfxSemaphore.tryAcquire()) return

        scope.launch {
            var track: AudioTrack? = null
            try {
                val (fStart, fEnd, durMs, waveMix) = when (kind) {
                    "swing" -> Quad(340.0, 140.0, 95, 0.4)
                    "hit" -> Quad(170.0, 65.0, 110, 0.7)
                    "ice" -> Quad(980.0, 1480.0, 130, 0.2)
                    "water" -> Quad(440.0, 660.0, 140, 0.15)
                    "wind" -> Quad(620.0, 320.0, 130, 0.3)
                    "yin" -> Quad(220.0, 110.0, 180, 0.5)
                    "hurt" -> Quad(190.0, 80.0, 160, 0.8)
                    "heal" -> Quad(523.25, 783.99, 210, 0.1)
                    "coin" -> Quad(880.0, 1318.5, 110, 0.1)
                    "dialogue" -> Quad(540.0, 580.0, 35, 0.1)
                    "rbd" -> Quad(155.0, 58.0, 520, 0.65)
                    else -> Quad(420.0, 380.0, 70, 0.2)
                }
                val count = (sampleRate * durMs) / 1000
                val buf = ShortArray(count)
                val vol = sfxVolume * 0.32f
                for (i in 0 until count) {
                    val p = i.toDouble() / count
                    val freq = fStart + (fEnd - fStart) * p
                    val t = i.toDouble() / sampleRate
                    val env = (1.0 - p) * (1.0 - exp(-120.0 * t))
                    val tone = sin(2.0 * PI * freq * t) + waveMix * sin(6.0 * PI * freq * t)
                    buf[i] = (tone * env * vol * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(buf.size * 2)

                track = AudioTrack.Builder()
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
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                if (track.state == AudioTrack.STATE_INITIALIZED) {
                    track.write(buf, 0, buf.size)
                    track.play()
                    delay(durMs.toLong() + 45L)
                    if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        track.stop()
                    }
                }
            } catch (_: Throwable) {
                // Ignore transient emulator audio errors
            } finally {
                runCatching { track?.release() }
                sfxSemaphore.release()
            }
        }
    }

    fun release() {
        musicJob?.cancel()
    }

    private fun motifForTheme(theme: String): DoubleArray = when (theme) {
        "plaza", "menu" -> doubleArrayOf(293.66, 349.23, 440.00, 523.25, 440.00, 392.00, 349.23, 329.63)
        "alley", "slums" -> doubleArrayOf(220.00, 233.08, 261.63, 220.00, 196.00, 220.00, 246.94, 196.00)
        "cellar", "boss" -> doubleArrayOf(196.00, 293.66, 311.13, 392.00, 311.13, 293.66, 261.63, 233.08)
        "forest" -> doubleArrayOf(329.63, 392.00, 493.88, 587.33, 493.88, 440.00, 392.00, 329.63)
        "manor", "inn" -> doubleArrayOf(261.63, 329.63, 392.00, 523.25, 493.88, 392.00, 329.63, 293.66)
        "rbd" -> doubleArrayOf(146.83, 155.56, 130.81, 146.83, 116.54, 130.81)
        else -> doubleArrayOf(293.66, 349.23, 440.00, 392.00)
    }

    private data class Quad(val f1: Double, val f2: Double, val dur: Int, val mix: Double)
}
