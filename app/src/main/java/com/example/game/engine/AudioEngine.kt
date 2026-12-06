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
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Procedural 16-bit PCM audio synthesizer supporting:
 * - 6 concurrent SFX voices with noise bursts, saw/square/sine sweeps, and sub-bass thuds
 * - Multi-layered theme music fallback when a bundled `res/raw/music_*.mp3/.ogg` track isn't present
 * - High-energy ~152 BPM D-minor boss synth (inspired by "Cataclysmic Molten Core" by Jingle Punks)
 *   that dynamically escalates across Elsa Granhiert's 3 combat phases.
 */
class AudioEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var musicJob: Job? = null
    private var ambientJob: Job? = null
    private var currentTheme: String = "menu"
    @Volatile private var currentAmbientMode: String = "silence"
    private val sfxSemaphore = Semaphore(GameBalance.SFX_MAX_CONCURRENT_VOICES)

    @Volatile private var lastStepMs: Long = 0L
    @Volatile private var lastUiMs: Long = 0L

    @Volatile var musicEnabled: Boolean = true
    @Volatile var sfxEnabled: Boolean = true
    @Volatile var ambientEnabled: Boolean = true
    @Volatile var musicVolume: Float = 0.55f
    @Volatile var sfxVolume: Float = 0.75f
    @Volatile var ambientVolume: Float = 0.45f
    @Volatile var menuFadeGain: Float = 1.0f

    /** True while [MusicManager] is streaming an actual bundled file from res/raw/. */
    @Volatile var externalMusicActive: Boolean = false

    /** 1 = Phase 1, 2 = Phase 2 (Relentless), 3 = Phase 3 (Bloodlust). */
    @Volatile var bossPhase: Int = 1

    private val sampleRate = 22050

    fun startAmbient(mode: String) {
        if (currentAmbientMode == mode && ambientJob?.isActive == true) return
        currentAmbientMode = mode
        if (mode == "silence") {
            ambientJob?.cancel()
            ambientJob = null
            return
        }
        ambientJob?.cancel()
        ambientJob = scope.launch {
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
            if (runCatching { track.play() }.isFailure) {
                runCatching { track.release() }
                return@launch
            }

            val chunkSamples = (sampleRate * 320) / 1000
            val buf = ShortArray(chunkSamples)
            val rng = Random(9187)
            var lpA = 0.0
            var lpB = 0.0
            var phaseSec = 0.0
            try {
                while (isActive) {
                    if (!ambientEnabled || ambientVolume <= 0.01f || currentAmbientMode == "silence") {
                        delay(180)
                        continue
                    }
                    val modeNow = currentAmbientMode
                    val baseVol = ambientVolume * when (modeNow) {
                        "wind_night" -> 0.14f
                        "plaza_breeze" -> 0.10f
                        else -> 0.06f
                    }
                    for (i in 0 until chunkSamples) {
                        val t = phaseSec + i.toDouble() / sampleRate
                        val rawN = rng.nextDouble() * 2.0 - 1.0
                        // Dual-stage low-pass brownian wind noise
                        lpA = lpA * 0.965 + rawN * 0.035
                        lpB = lpB * 0.92 + lpA * 0.08
                        val gust = 0.55 + 0.45 * sin(2.0 * PI * 0.14 * t + 0.6 * sin(2.0 * PI * 0.05 * t))
                        val whistle = if (modeNow == "wind_night") {
                            0.12 * sin(2.0 * PI * (185.0 + 18.0 * sin(2.0 * PI * 0.19 * t)) * t) * gust
                        } else 0.0
                        val s = (lpB * 4.2 * gust + whistle)
                        buf[i] = (s * baseVol * Short.MAX_VALUE).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                            .toShort()
                    }
                    phaseSec += chunkSamples.toDouble() / sampleRate
                    val written = runCatching { track.write(buf, 0, buf.size) }.getOrDefault(-1)
                    if (written < 0) break
                }
            } catch (_: Throwable) {
                // Gracefully exit ambient stream
            } finally {
                runCatching {
                    if (track.playState == AudioTrack.PLAYSTATE_PLAYING) track.stop()
                }
                runCatching { track.release() }
            }
        }
    }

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

            if (runCatching { track.play() }.isFailure) {
                runCatching { track.release() }
                return@launch
            }

            var step = 0
            val noiseRng = Random(4207)
            try {
                while (isActive) {
                    if (!musicEnabled || musicVolume <= 0.01f || externalMusicActive) {
                        delay(180)
                        continue
                    }
                    val themeNow = currentTheme
                    val buf = when (themeNow) {
                        "boss" -> renderBossStep(step, bossPhase.coerceIn(1, 3), noiseRng)
                        "menu" -> renderMenuOstStep(step)
                        else -> renderStandardStep(themeNow, step)
                    }
                    val written = runCatching { track.write(buf, 0, buf.size) }.getOrDefault(-1)
                    if (written < 0) break
                    step++
                }
            } catch (_: Throwable) {
                // Gracefully exit audio loop on device interruption
            } finally {
                runCatching {
                    if (track.playState == AudioTrack.PLAYSTATE_PLAYING) track.stop()
                }
                runCatching { track.release() }
            }
        }
    }

    /**
     * Driving ~152 BPM D-minor industrial/orchestral rock loop (fallback for
     * "Cataclysmic Molten Core" — Jingle Punks, https://www.youtube.com/watch?v=Ue9ItPhn75M).
     * Escalates tempo, distortion harmonics, and percussion in Elsa's Phases 2 & 3.
     */
    private fun renderBossStep(step: Int, phase: Int, rng: Random): ShortArray {
        val durMs = when (phase) {
            3 -> 165
            2 -> 180
            else -> 197 // ~152 BPM eighth-note drive
        }
        val samples = (sampleRate * durMs) / 1000
        val buf = ShortArray(samples)
        val vol = musicVolume * (0.23f + (phase - 1) * 0.03f)

        // D-minor Phrygian/harmonic minor riff (D, Eb, F, G, A, Bb, C#)
        val bassRiff = doubleArrayOf(
            73.42, 73.42, 87.31, 73.42, 77.78, 73.42, 110.00, 103.83,
            73.42, 73.42, 98.00, 87.31, 77.78, 87.31, 69.30, 73.42
        )
        val leadRiff = doubleArrayOf(
            293.66, 0.0, 349.23, 311.13, 440.00, 0.0, 466.16, 440.00,
            587.33, 554.37, 440.00, 349.23, 311.13, 349.23, 277.18, 293.66
        )
        val arpHigh = doubleArrayOf(
            587.33, 698.46, 880.00, 622.25, 587.33, 880.00, 932.33, 880.00
        )

        val idx = step % bassRiff.size
        val bassFreq = bassRiff[idx]
        val leadFreq = leadRiff[idx] * if (phase == 3 && (step / 16) % 2 == 1) 1.0 else 1.0
        val arpFreq = arpHigh[step % arpHigh.size]
        val isKick = (step % 4 == 0) || (phase >= 2 && step % 8 == 6) || (phase == 3 && step % 4 == 2)
        val isSnare = (step % 4 == 2)
        val isHat = (step % 2 == 1) || phase >= 2

        val drive = 1.6 + phase * 0.55
        for (i in 0 until samples) {
            val t = i.toDouble() / sampleRate
            // Distorted chug bass (saw-ish sum shaped with tanh)
            val bassEnv = exp(-7.5 * t) * (1.0 - exp(-180.0 * t))
            val rawBass = sin(2.0 * PI * bassFreq * t) +
                0.55 * sin(4.0 * PI * bassFreq * t) +
                0.30 * sin(6.0 * PI * bassFreq * t)
            val bass = tanh(rawBass * drive) * bassEnv * 0.52

            // Brass/saw lead stab
            val lead = if (leadFreq > 0.0) {
                val lEnv = exp(-5.0 * t) * (1.0 - exp(-95.0 * t))
                val saw = (sin(2.0 * PI * leadFreq * t) +
                    0.5 * sin(4.0 * PI * leadFreq * t) +
                    0.33 * sin(6.0 * PI * leadFreq * t) +
                    0.2 * sin(8.0 * PI * leadFreq * t))
                tanh(saw * (1.1 + phase * 0.25)) * lEnv * 0.36
            } else 0.0

            // Phase 2/3 frantic high ostinato
            val arp = if (phase >= 2) {
                val aEnv = exp(-14.0 * t)
                sin(2.0 * PI * arpFreq * t) * aEnv * (if (phase == 3) 0.20 else 0.12)
            } else 0.0

            // Punchy kick drum sweep
            val kick = if (isKick) {
                val kf = 135.0 * exp(-28.0 * t) + 42.0
                sin(2.0 * PI * kf * t) * exp(-16.0 * t) * 0.60
            } else 0.0

            // Crisp snare / hi-hat noise burst
            val n = rng.nextDouble() * 2.0 - 1.0
            val snare = if (isSnare) n * exp(-24.0 * t) * 0.28 else 0.0
            val hat = if (isHat) n * exp(-58.0 * t) * 0.09 else 0.0

            val mixed = tanh((bass + lead + arp + kick + snare + hat) * 0.95)
            buf[i] = (mixed * vol * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return buf
    }

    private fun renderStandardStep(theme: String, step: Int): ShortArray {
        val notes = motifForTheme(theme)
        val freq = notes[step % notes.size]
        val bass = notes[(step / 4) % notes.size] * 0.5
        val durMs = when (theme) {
            "rbd" -> 360
            "victory" -> 210
            "cellar", "alley" -> 260
            else -> 285
        }
        val samples = (sampleRate * durMs) / 1000
        val buf = ShortArray(samples)
        val vol = musicVolume * 0.19f
        for (i in 0 until samples) {
            val t = i.toDouble() / sampleRate
            val env = exp(-4.4 * t) * (1.0 - exp(-80.0 * t))
            val lead = sin(2.0 * PI * freq * t) + 0.35 * sin(4.0 * PI * freq * t)
            val pad = 0.45 * sin(2.0 * PI * bass * t)
            val fifth = if (theme == "plaza" || theme == "manor" || theme == "victory") {
                0.14 * sin(3.0 * PI * bass * t)
            } else 0.0
            val v = ((lead * env + (pad + fifth) * 0.42) * vol * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            buf[i] = v.toShort()
        }
        return buf
    }

    /**
     * Emotional, melancholic dark-fantasy anime OST loop for the Re:Zero main menu:
     * delicate crystalline piano arpeggio over sustained nocturnal minor strings.
     */
    private fun renderMenuOstStep(step: Int): ShortArray {
        // Am9 -> Fmaj7 -> Cadd9 -> G6/E minor dark-fantasy progression
        val melody = doubleArrayOf(
            440.00, 523.25, 659.25, 493.88, 440.00, 392.00, 440.00, 523.25,
            349.23, 440.00, 523.25, 659.25, 587.33, 523.25, 440.00, 392.00,
            523.25, 659.25, 783.99, 659.25, 587.33, 523.25, 493.88, 392.00,
            329.63, 440.00, 493.88, 587.33, 523.25, 493.88, 440.00, 329.63
        )
        val bassRoots = doubleArrayOf(110.00, 87.31, 130.81, 98.00)
        val chordIdx = (step / 8) % bassRoots.size
        val freq = melody[step % melody.size]
        val bassFreq = bassRoots[chordIdx]
        val fifthFreq = bassFreq * 1.498
        val durMs = 340
        val samples = (sampleRate * durMs) / 1000
        val buf = ShortArray(samples)
        val vol = musicVolume * menuFadeGain.coerceIn(0f, 1f) * 0.21f
        for (i in 0 until samples) {
            val t = i.toDouble() / sampleRate
            // Piano-like bell attack & soft exponential decay
            val pianoEnv = exp(-3.4 * t) * (1.0 - exp(-120.0 * t))
            val piano = sin(2.0 * PI * freq * t) +
                0.38 * sin(4.0 * PI * freq * t) * exp(-2.2 * t) +
                0.15 * sin(6.0 * PI * freq * t) * exp(-4.5 * t)
            // Warm slow strings pad
            val pad = 0.42 * sin(2.0 * PI * bassFreq * t) +
                0.24 * sin(2.0 * PI * fifthFreq * t) +
                0.16 * sin(4.0 * PI * bassFreq * t)
            val mixed = (piano * pianoEnv * 0.72 + pad * 0.34)
            buf[i] = (mixed * vol * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return buf
    }

    fun playSfx(kind: String) {
        if (!sfxEnabled || sfxVolume <= 0.01f) return
        when (kind) {
            "rbd_sting", "rbd" -> {
                playReturnByDeathCue()
                return
            }
            "ts101_ting" -> {
                playCrystallineTingCue()
                return
            }
            "dim_slash" -> {
                playDimensionalSlashCue()
                return
            }
            "dim_tear" -> {
                playDimensionalTearCue()
                return
            }
        }
        val now = System.currentTimeMillis()
        when (kind) {
            "step", "dialogue" -> {
                if (now - lastStepMs < 105L) return
                lastStepMs = now
            }
            "ui_move" -> {
                if (now - lastUiMs < 55L) return
                lastUiMs = now
            }
        }
        if (!sfxSemaphore.tryAcquire()) return

        scope.launch {
            var track: AudioTrack? = null
            try {
                val spec = specForSfx(kind)
                val count = ((sampleRate * spec.durMs) / 1000).coerceAtLeast(128)
                val buf = ShortArray(count)
                val vol = sfxVolume * spec.gain
                val rng = Random(now.toInt() xor kind.hashCode())
                var lpNoise = 0.0

                for (i in 0 until count) {
                    val p = i.toDouble() / count
                    val t = i.toDouble() / sampleRate
                    val freq = if (spec.expSweep && spec.fStart > 0 && spec.fEnd > 0) {
                        spec.fStart * exp(kotlin.math.ln(spec.fEnd / spec.fStart) * p)
                    } else {
                        spec.fStart + (spec.fEnd - spec.fStart) * p
                    }

                    val env = if (spec.doublePulse) {
                        val pulseA = if (p < 0.36) sin(PI * (p / 0.36)) else 0.0
                        val pulseB = if (p in 0.46..0.90) sin(PI * ((p - 0.46) / 0.44)) * 0.85 else 0.0
                        pulseA + pulseB
                    } else {
                        exp(-spec.decay * p) * (1.0 - p * 0.35) * (1.0 - exp(-150.0 * t))
                    }

                    val phase = 2.0 * PI * freq * t
                    val wave = when (spec.wave) {
                        Wave.SINE -> sin(phase)
                        Wave.SQUARE -> if (sin(phase) >= 0.0) 0.78 else -0.78
                        Wave.SAW -> {
                            val cyc = (freq * t) % 1.0
                            (cyc * 2.0 - 1.0) * 0.72
                        }
                        Wave.BELL -> sin(phase) + 0.55 * sin(phase * 2.756) + 0.30 * sin(phase * 5.404)
                        Wave.THUD -> sin(phase) + 0.45 * sin(phase * 0.5)
                    }

                    val rawN = rng.nextDouble() * 2.0 - 1.0
                    lpNoise = lpNoise * spec.noiseSmooth + rawN * (1.0 - spec.noiseSmooth)
                    val sample = tanh((wave * (1.0 - spec.noiseMix) + lpNoise * spec.noiseMix) * spec.drive)
                    buf[i] = (sample * env * vol * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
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
                    delay(spec.durMs.toLong() + 35L)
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

    /**
     * Synthesizes a distinctive ~2.35s "Return by Death" audio cue combining:
     * 1. Heart-clutch sub-bass double-thump ("lub-DUB") + sharp glass/reality crack
     * 2. Eerie Re:Zero-inspired dissonant descending choral trill ("Call of the Witch" vibe)
     * 3. Reverse-time gated tape-rewind pitch sweep fading into hollow silence.
     */
    fun playReturnByDeathCue() {
        if (!sfxEnabled || sfxVolume <= 0.01f) return
        if (!sfxSemaphore.tryAcquire()) return

        scope.launch {
            var track: AudioTrack? = null
            try {
                val durMs = 2350
                val count = (sampleRate * durMs) / 1000
                val buf = ShortArray(count)
                val vol = (sfxVolume * 0.56f).coerceIn(0f, 0.85f)
                val rng = Random(0x5A7E11A)
                var lpNoise = 0.0
                var hpPrev = 0.0
                var choirPhaseA = 0.0
                var choirPhaseB = 0.0
                var choirPhaseC = 0.0
                var rewindPhase = 0.0

                for (i in 0 until count) {
                    val t = i.toDouble() / sampleRate
                    val rawN = rng.nextDouble() * 2.0 - 1.0
                    lpNoise = lpNoise * 0.84 + rawN * 0.16
                    val hpNoise = rawN - hpPrev * 0.92
                    hpPrev = rawN

                    // 1. Sub-bass heart-clutch double thump (0.00s & 0.24s) + reality drop
                    val thump1 = if (t < 0.22) {
                        val f = 78.0 * exp(-12.0 * t) + 32.0
                        sin(2.0 * PI * f * t) * exp(-11.0 * t) * 0.95
                    } else 0.0
                    val thump2 = if (t in 0.24..0.68) {
                        val lt = t - 0.24
                        val f = 92.0 * exp(-9.5 * lt) + 28.0
                        sin(2.0 * PI * f * lt) * exp(-7.2 * lt) * 1.15
                    } else 0.0
                    // Sharp fracture crack at 0.24s
                    val crack = if (t in 0.24..0.44) {
                        val lt = t - 0.24
                        hpNoise * exp(-26.0 * lt) * 0.52 +
                            sin(2.0 * PI * 2180.0 * lt) * exp(-34.0 * lt) * 0.22
                    } else 0.0

                    // 2. Haunting dissonant vocal-formant trill (0.32s .. 1.92s)
                    val choir = if (t in 0.32..1.98) {
                        val lt = t - 0.32
                        val stepEnv = (1.0 - exp(-22.0 * lt)) * exp(-1.15 * lt)
                        // Signature 3-pulse eerie haunting pitch steps (Eb5 -> D5 -> Bb4 -> A4 micro-dip)
                        val baseNote = when {
                            lt < 0.36 -> 622.25 // Eb5
                            lt < 0.72 -> 587.33 // D5
                            lt < 1.08 -> 554.37 // C#5 dissonant squeeze
                            else -> 466.16 * exp(-0.18 * (lt - 1.08)) // sagging Bb4 drop
                        }
                        val pulseGate = 0.62 + 0.38 * sin(2.0 * PI * 7.8 * lt)
                        val vibrato = 1.0 + 0.022 * sin(2.0 * PI * 6.4 * lt)
                        val fA = baseNote * vibrato
                        val fB = baseNote * 1.009 * (1.0 - 0.015 * sin(2.0 * PI * 5.3 * lt)) // eerie chorus detune
                        val fC = baseNote * 0.5 * 0.996 // hollow octave-below moan
                        choirPhaseA += 2.0 * PI * fA / sampleRate
                        choirPhaseB += 2.0 * PI * fB / sampleRate
                        choirPhaseC += 2.0 * PI * fC / sampleRate
                        // Formant-ish "eee/ahh" timbre via harmonic weighting
                        val voiceA = sin(choirPhaseA) + 0.42 * sin(choirPhaseA * 2.0) + 0.28 * sin(choirPhaseA * 3.0)
                        val voiceB = sin(choirPhaseB) + 0.36 * sin(choirPhaseB * 2.0) + 0.18 * sin(choirPhaseB * 5.0)
                        val voiceC = sin(choirPhaseC) + 0.25 * sin(choirPhaseC * 3.0)
                        tanh((voiceA * 0.44 + voiceB * 0.38 + voiceC * 0.42) * 1.15) * stepEnv * pulseGate * 0.48
                    } else 0.0

                    // 3. Reverse-time gated whoosh & snap (1.35s .. 2.32s)
                    val rewind = if (t in 1.35..2.32) {
                        val rp = (t - 1.35) / 0.97
                        val revEnv = (rp * rp) * (if (rp > 0.90) (1.0 - rp) * 10.0 else 1.0)
                        val fRev = 160.0 * exp(2.35 * rp)
                        rewindPhase += 2.0 * PI * fRev / sampleRate
                        val stutter = if (((t * 28.0).toInt() and 1) == 0) 1.0 else 0.45
                        (sin(rewindPhase) * 0.55 + lpNoise * 0.65) * revEnv * stutter * 0.44
                    } else 0.0

                    // Dark ambient miasma drone underneath entire cue
                    val droneEnv = (1.0 - exp(-8.0 * t)) * exp(-0.85 * t)
                    val drone = (sin(2.0 * PI * 55.0 * t) + 0.5 * sin(2.0 * PI * 58.27 * t) + lpNoise * 0.35) * droneEnv * 0.26

                    val mixed = tanh((thump1 + thump2 + crack + choir + rewind + drone) * 0.92)
                    buf[i] = (mixed * vol * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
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
                    delay(durMs.toLong() + 80L)
                    if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        track.stop()
                    }
                }
            } catch (_: Throwable) {
                // Gracefully ignore transient audio errors
            } finally {
                runCatching { track?.release() }
                sfxSemaphore.release()
            }
        }
    }

    private fun playStaticBuffer(buf: ShortArray, durMs: Int) {
        var track: AudioTrack? = null
        try {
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
                kotlinx.coroutines.runBlocking { delay(durMs.toLong() + 60L) }
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) track.stop()
            }
        } catch (_: Throwable) {
            // Gracefully ignore transient audio errors
        } finally {
            runCatching { track?.release() }
        }
    }

    /** Crisp crystalline star-sparkle chime ("TING!") for the TS101 logo explosion cue. */
    private fun playCrystallineTingCue() {
        if (!sfxSemaphore.tryAcquire()) return
        scope.launch {
            try {
                val durMs = 920
                val count = (sampleRate * durMs) / 1000
                val buf = ShortArray(count)
                val vol = (sfxVolume * 0.48f).coerceIn(0f, 0.85f)
                for (i in 0 until count) {
                    val t = i.toDouble() / sampleRate
                    val env = (1.0 - exp(-360.0 * t)) * exp(-3.4 * t)
                    // Crisp E6 + B6 + high bell harmonics + crystal sparkle
                    val bell = sin(2.0 * PI * 1318.51 * t) * 0.52 +
                        sin(2.0 * PI * 2637.02 * t) * exp(-2.2 * t) * 0.42 +
                        sin(2.0 * PI * 3951.07 * t) * exp(-4.8 * t) * 0.25 +
                        sin(2.0 * PI * 5480.0 * t) * exp(-7.5 * t) * 0.14
                    buf[i] = (tanh(bell * 1.1) * env * vol * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
                }
                playStaticBuffer(buf, durMs)
            } finally {
                sfxSemaphore.release()
            }
        }
    }

    /** Razor-sharp high-velocity diagonal reality slash swish for Bootup Phase 2. */
    private fun playDimensionalSlashCue() {
        if (!sfxSemaphore.tryAcquire()) return
        scope.launch {
            try {
                val durMs = 460
                val count = (sampleRate * durMs) / 1000
                val buf = ShortArray(count)
                val vol = (sfxVolume * 0.56f).coerceIn(0f, 0.88f)
                val rng = Random(0x51A54)
                var lp = 0.0
                var hpPrev = 0.0
                var swishPhase = 0.0
                for (i in 0 until count) {
                    val t = i.toDouble() / sampleRate
                    val rawN = rng.nextDouble() * 2.0 - 1.0
                    lp = lp * 0.62 + rawN * 0.38
                    val hp = rawN - hpPrev * 0.90
                    hpPrev = rawN

                    // Initial razor blade impact + fast whoosh sweep
                    val cutEnv = (1.0 - exp(-420.0 * t)) * exp(-10.5 * t)
                    val fSweep = 2600.0 * exp(-9.5 * t) + 190.0
                    swishPhase += 2.0 * PI * fSweep / sampleRate
                    val metallic = (sin(swishPhase) * 0.55 + sin(swishPhase * 2.41) * 0.28) * cutEnv
                    val wind = (hp * 0.58 + lp * 0.42) * cutEnv
                    val sub = sin(2.0 * PI * (120.0 * exp(-18.0 * t) + 45.0) * t) * exp(-14.0 * t) * 0.55
                    val mixed = tanh((metallic + wind * 0.85 + sub) * 1.35)
                    buf[i] = (mixed * vol * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
                }
                playStaticBuffer(buf, durMs)
            } finally {
                sfxSemaphore.release()
            }
        }
    }

    /** Deep stretching/ripping dimensional tear cue when the pixel hands pull reality apart. */
    private fun playDimensionalTearCue() {
        if (!sfxSemaphore.tryAcquire()) return
        scope.launch {
            try {
                val durMs = 1150
                val count = (sampleRate * durMs) / 1000
                val buf = ShortArray(count)
                val vol = (sfxVolume * 0.54f).coerceIn(0f, 0.85f)
                val rng = Random(0x7EA2101)
                var lp = 0.0
                var tearPhase = 0.0
                for (i in 0 until count) {
                    val t = i.toDouble() / sampleRate
                    val p = t / (durMs / 1000.0)
                    val rawN = rng.nextDouble() * 2.0 - 1.0
                    lp = lp * 0.78 + rawN * 0.22
                    val env = (1.0 - exp(-18.0 * t)) * (1.0 - p * 0.55) * exp(-1.1 * t)
                    // Tension-strained fabric/space frequency + crackling micro-snaps
                    val fTear = 95.0 + 380.0 * (p * p)
                    tearPhase += 2.0 * PI * fTear / sampleRate
                    val strain = tanh((sin(tearPhase) + 0.5 * sin(tearPhase * 1.52)) * 1.8) * 0.45
                    val crackle = if (rng.nextDouble() > 0.94) rawN * 0.75 else lp * 0.48
                    val sub = sin(2.0 * PI * (56.0 - 16.0 * p) * t) * 0.52
                    val mixed = tanh((strain + crackle + sub) * env * 1.35)
                    buf[i] = (mixed * vol * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
                }
                playStaticBuffer(buf, durMs)
            } finally {
                sfxSemaphore.release()
            }
        }
    }

    fun release() {
        musicJob?.cancel()
        ambientJob?.cancel()
    }

    private fun specForSfx(kind: String): SfxSpec = when (kind) {
        // Phase 7 full combat & UI SFX bank
        "punch_whiff", "swing" -> SfxSpec(390.0, 125.0, 82, Wave.SINE, noiseMix = 0.58, noiseSmooth = 0.55, decay = 3.2, gain = 0.24f)
        "punch_hit", "hit" -> SfxSpec(190.0, 58.0, 95, Wave.THUD, noiseMix = 0.42, noiseSmooth = 0.65, decay = 4.2, drive = 1.6, gain = 0.36f)
        "punch_heavy" -> SfxSpec(160.0, 42.0, 145, Wave.THUD, noiseMix = 0.48, noiseSmooth = 0.72, decay = 3.4, drive = 2.1, gain = 0.42f)
        "punch_charged" -> SfxSpec(240.0, 38.0, 210, Wave.SAW, noiseMix = 0.40, noiseSmooth = 0.65, decay = 2.8, drive = 2.4, gain = 0.45f)
        "kick_hit" -> SfxSpec(220.0, 52.0, 125, Wave.THUD, noiseMix = 0.46, noiseSmooth = 0.50, decay = 3.6, drive = 1.9, gain = 0.39f)
        "kick_launch" -> SfxSpec(170.0, 540.0, 165, Wave.SAW, noiseMix = 0.30, noiseSmooth = 0.45, decay = 2.5, drive = 1.6, gain = 0.38f)
        "push_shove" -> SfxSpec(150.0, 75.0, 120, Wave.THUD, noiseMix = 0.62, noiseSmooth = 0.78, decay = 3.8, drive = 1.5, gain = 0.35f)
        "wall_splat" -> SfxSpec(110.0, 34.0, 195, Wave.THUD, noiseMix = 0.65, noiseSmooth = 0.80, decay = 3.0, drive = 2.3, gain = 0.44f)
        "parry_flash" -> SfxSpec(1240.0, 1860.0, 190, Wave.BELL, noiseMix = 0.12, noiseSmooth = 0.20, decay = 3.2, drive = 1.4, gain = 0.42f)
        "guard_block" -> SfxSpec(420.0, 190.0, 95, Wave.SQUARE, noiseMix = 0.35, noiseSmooth = 0.45, decay = 4.6, drive = 1.4, gain = 0.32f)
        "guard_break" -> SfxSpec(680.0, 92.0, 260, Wave.SAW, noiseMix = 0.55, noiseSmooth = 0.30, decay = 2.6, drive = 2.2, gain = 0.44f)
        "enemy_hurt" -> SfxSpec(260.0, 115.0, 90, Wave.SQUARE, noiseMix = 0.32, noiseSmooth = 0.55, decay = 4.0, drive = 1.4, gain = 0.28f)
        "enemy_die" -> SfxSpec(280.0, 56.0, 270, Wave.SAW, noiseMix = 0.38, noiseSmooth = 0.60, decay = 2.4, drive = 1.7, gain = 0.36f)
        "telegraph_warn" -> SfxSpec(520.0, 760.0, 95, Wave.SINE, noiseMix = 0.05, decay = 3.4, gain = 0.24f)
        "unblockable_warn" -> SfxSpec(780.0, 1180.0, 175, Wave.SAW, noiseMix = 0.08, decay = 2.2, drive = 1.5, doublePulse = true, gain = 0.34f)
        "grab_warn" -> SfxSpec(360.0, 620.0, 165, Wave.SQUARE, noiseMix = 0.12, decay = 2.6, drive = 1.4, doublePulse = true, gain = 0.32f)
        "boss_roar" -> SfxSpec(165.0, 54.0, 420, Wave.SAW, noiseMix = 0.45, noiseSmooth = 0.72, decay = 1.8, drive = 2.4, gain = 0.45f)
        "combo_up" -> SfxSpec(660.0, 990.0, 110, Wave.BELL, noiseMix = 0.0, decay = 3.6, gain = 0.26f)
        "combo_drop" -> SfxSpec(310.0, 165.0, 140, Wave.SINE, noiseMix = 0.08, decay = 3.0, gain = 0.20f)
        "skill_unlock" -> SfxSpec(523.25, 1046.5, 290, Wave.BELL, noiseMix = 0.0, decay = 2.2, doublePulse = true, gain = 0.36f)
        "coin_buy", "coin" -> SfxSpec(987.77, 1318.5, 115, Wave.BELL, noiseMix = 0.0, decay = 4.0, gain = 0.28f)
        "coin_sell" -> SfxSpec(783.99, 1567.98, 155, Wave.BELL, noiseMix = 0.0, decay = 3.4, doublePulse = true, gain = 0.30f)
        "ui_move" -> SfxSpec(520.0, 590.0, 36, Wave.SINE, noiseMix = 0.0, decay = 4.5, gain = 0.15f)
        "ui_confirm" -> SfxSpec(620.0, 880.0, 72, Wave.SINE, noiseMix = 0.0, decay = 3.8, gain = 0.22f)
        "save_crystal" -> SfxSpec(587.33, 1174.66, 320, Wave.BELL, noiseMix = 0.04, decay = 2.0, gain = 0.34f)
        "rbd_sting", "rbd" -> SfxSpec(155.56, 46.25, 580, Wave.SAW, noiseMix = 0.36, noiseSmooth = 0.62, decay = 1.5, drive = 2.3, gain = 0.46f)
        "heartbeat_low" -> SfxSpec(78.0, 42.0, 310, Wave.THUD, noiseMix = 0.08, noiseSmooth = 0.85, decay = 2.5, doublePulse = true, gain = 0.30f)
        // Bootup cinematic atmospheric cues
        "dim_rumble" -> SfxSpec(58.0, 36.0, 880, Wave.THUD, noiseMix = 0.34, noiseSmooth = 0.88, decay = 1.15, drive = 1.8, gain = 0.40f)
        "dim_shimmer" -> SfxSpec(880.0, 1760.0, 480, Wave.BELL, noiseMix = 0.14, noiseSmooth = 0.35, decay = 2.2, gain = 0.30f)
        // Legacy magic & ambient aliases
        "ice" -> SfxSpec(980.0, 1580.0, 145, Wave.BELL, noiseMix = 0.16, noiseSmooth = 0.22, decay = 3.0, gain = 0.30f)
        "water" -> SfxSpec(420.0, 690.0, 150, Wave.SINE, noiseMix = 0.28, noiseSmooth = 0.65, decay = 2.8, gain = 0.28f)
        "wind" -> SfxSpec(640.0, 290.0, 155, Wave.SINE, noiseMix = 0.55, noiseSmooth = 0.52, decay = 2.6, gain = 0.29f)
        "yin" -> SfxSpec(220.0, 96.0, 210, Wave.SAW, noiseMix = 0.30, noiseSmooth = 0.68, decay = 2.2, drive = 1.7, gain = 0.34f)
        "hurt" -> SfxSpec(195.0, 72.0, 165, Wave.SQUARE, noiseMix = 0.45, noiseSmooth = 0.60, decay = 3.2, drive = 1.9, gain = 0.36f)
        "heal" -> SfxSpec(523.25, 783.99, 220, Wave.BELL, noiseMix = 0.0, decay = 2.4, gain = 0.30f)
        "dialogue" -> SfxSpec(540.0, 585.0, 32, Wave.SINE, noiseMix = 0.0, decay = 4.6, gain = 0.16f)
        "step" -> SfxSpec(110.0, 68.0, 40, Wave.THUD, noiseMix = 0.72, noiseSmooth = 0.80, decay = 5.0, gain = 0.12f)
        else -> SfxSpec(440.0, 380.0, 65, Wave.SINE, decay = 4.0, gain = 0.20f)
    }

    private fun motifForTheme(theme: String): DoubleArray = when (theme) {
        "plaza", "menu" -> doubleArrayOf(293.66, 349.23, 440.00, 523.25, 440.00, 392.00, 349.23, 329.63)
        "alley", "slums" -> doubleArrayOf(220.00, 233.08, 261.63, 220.00, 196.00, 220.00, 246.94, 196.00)
        "cellar" -> doubleArrayOf(196.00, 293.66, 311.13, 392.00, 311.13, 293.66, 261.63, 233.08)
        "forest" -> doubleArrayOf(329.63, 392.00, 493.88, 587.33, 493.88, 440.00, 392.00, 329.63)
        "manor", "inn" -> doubleArrayOf(261.63, 329.63, 392.00, 523.25, 493.88, 392.00, 329.63, 293.66)
        "victory" -> doubleArrayOf(392.00, 493.88, 587.33, 783.99, 659.25, 783.99, 880.00, 1046.50)
        "rbd" -> doubleArrayOf(146.83, 155.56, 130.81, 146.83, 116.54, 130.81)
        else -> doubleArrayOf(293.66, 349.23, 440.00, 392.00)
    }

    private enum class Wave { SINE, SQUARE, SAW, BELL, THUD }

    private data class SfxSpec(
        val fStart: Double,
        val fEnd: Double,
        val durMs: Int,
        val wave: Wave,
        val noiseMix: Double = 0.0,
        val noiseSmooth: Double = 0.5,
        val decay: Double = 3.2,
        val drive: Double = 1.0,
        val expSweep: Boolean = true,
        val doublePulse: Boolean = false,
        val gain: Float = 0.28f
    )
}
