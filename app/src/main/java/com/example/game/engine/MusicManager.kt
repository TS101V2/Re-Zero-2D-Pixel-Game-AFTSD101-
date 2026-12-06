package com.example.game.engine

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Looping background music player backed by Android [MediaPlayer] with smooth 800 ms crossfades.
 *
 * Looks up optional bundled audio assets in `res/raw/` by theme key (`.mp3` or `.ogg` — Android
 * ignores extensions in resource IDs):
 * - `"boss"` -> `res/raw/music_boss_elsa` ("Cataclysmic Molten Core" by Jingle Punks, YouTube Audio Library)
 * - `"plaza"` / `"menu"` -> `res/raw/music_plaza`
 * - `"alley"` -> `res/raw/music_alley`
 * - `"slums"` -> `res/raw/music_slums`
 * - `"cellar"` -> `res/raw/music_cellar`
 * - `"inn"` / `"manor"` -> `res/raw/music_inn`
 * - `"forest"` -> `res/raw/music_forest`
 * - `"victory"` -> `res/raw/music_victory`
 * - `"rbd"` -> `res/raw/music_death`
 *
 * When a track file is not present in `res/raw/`, [playTheme] logs once and returns `false` so
 * [AudioEngine]'s procedural synthesizer seamlessly serves as the active soundtrack.
 */
class MusicManager(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var activePlayer: MediaPlayer? = null
    private var fadingOutPlayer: MediaPlayer? = null
    private var fadeJob: Job? = null
    private var currentTheme: String? = null
    private val warnedMissing = mutableSetOf<String>()

    var enabled: Boolean = true
        private set
    var volume: Float = 0.55f
        private set
    private var fadeMultiplier: Float = 1f

    fun isPlayingBundledTrack(): Boolean =
        enabled && volume > 0.01f && activePlayer?.let { runCatching { it.isPlaying }.getOrDefault(false) } == true

    /**
     * Attempts to crossfade to the `res/raw/` track mapped to [theme].
     * @return `true` if a bundled audio resource was found and started; `false` to use synth fallback.
     */
    fun playTheme(theme: String): Boolean {
        val resName = rawNameForTheme(theme)
        val resId = context.resources.getIdentifier(resName, "raw", context.packageName)
        if (resId == 0) {
            if (warnedMissing.add(resName)) {
                Log.i(TAG, "Optional res/raw/$resName not bundled; using synthesized $theme soundtrack.")
            }
            if (activePlayer != null) {
                fadeOutAndStopActive()
            }
            currentTheme = theme
            return false
        }

        if (currentTheme == theme && activePlayer != null) {
            applyVolume(activePlayer, if (enabled) volume else 0f)
            return enabled && volume > 0.01f
        }
        currentTheme = theme

        val next = createLoopingPlayer(resId) ?: return false
        val prev = activePlayer
        activePlayer = next

        fadeJob?.cancel()
        fadingOutPlayer?.let { safeRelease(it) }
        fadingOutPlayer = prev

        val targetVol = if (enabled) volume.coerceIn(0f, 1f) else 0f
        applyVolume(next, if (prev != null) 0f else targetVol)
        runCatching { next.start() }.onFailure {
            safeRelease(next)
            activePlayer = null
            return false
        }

        if (prev != null) {
            fadeJob = scope.launch {
                val steps = 16
                val stepDelay = (GameBalance.MUSIC_CROSSFADE_MS / steps).coerceAtLeast(16L)
                for (i in 1..steps) {
                    if (!isActive) break
                    val frac = i.toFloat() / steps
                    val destVol = if (enabled) volume.coerceIn(0f, 1f) else 0f
                    applyVolume(next, destVol * frac)
                    applyVolume(prev, destVol * (1f - frac))
                    delay(stepDelay)
                }
                safeRelease(prev)
                if (fadingOutPlayer === prev) fadingOutPlayer = null
                applyVolume(next, if (enabled) volume.coerceIn(0f, 1f) else 0f)
            }
        }
        return enabled && volume > 0.01f
    }

    fun updateSettings(enabled: Boolean, volume: Float) {
        this.enabled = enabled
        this.volume = volume.coerceIn(0f, 1f)
        val p = activePlayer ?: return
        if (!enabled || this.volume <= 0.01f) {
            applyVolume(p, 0f)
        } else {
            applyVolume(p, this.volume)
            runCatching { if (!p.isPlaying) p.start() }
        }
    }

    fun setFadeMultiplier(mult: Float) {
        fadeMultiplier = mult.coerceIn(0f, 1f)
        val p = activePlayer ?: return
        if (fadeJob?.isActive != true) {
            applyVolume(p, if (enabled) volume else 0f)
        }
    }

    fun pause() {
        runCatching { activePlayer?.takeIf { it.isPlaying }?.pause() }
    }

    fun resume() {
        if (enabled && volume > 0.01f) {
            runCatching { activePlayer?.takeIf { !it.isPlaying }?.start() }
        }
    }

    fun release() {
        fadeJob?.cancel()
        activePlayer?.let { safeRelease(it) }
        fadingOutPlayer?.let { safeRelease(it) }
        activePlayer = null
        fadingOutPlayer = null
    }

    private fun fadeOutAndStopActive() {
        val prev = activePlayer ?: return
        activePlayer = null
        fadeJob?.cancel()
        fadingOutPlayer?.let { safeRelease(it) }
        fadingOutPlayer = prev
        fadeJob = scope.launch {
            val steps = 10
            val stepDelay = (GameBalance.MUSIC_CROSSFADE_MS / 2 / steps).coerceAtLeast(16L)
            val startVol = if (enabled) volume.coerceIn(0f, 1f) else 0f
            for (i in 1..steps) {
                if (!isActive) break
                applyVolume(prev, startVol * (1f - i.toFloat() / steps))
                delay(stepDelay)
            }
            safeRelease(prev)
            if (fadingOutPlayer === prev) fadingOutPlayer = null
        }
    }

    private fun createLoopingPlayer(resId: Int): MediaPlayer? = runCatching {
        val mp = MediaPlayer()
        mp.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
        )
        val afd = context.resources.openRawResourceFd(resId)
        try {
            mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
        } finally {
            afd.close()
        }
        mp.isLooping = true
        mp.prepare()
        mp
    }.onFailure {
        Log.w(TAG, "Failed to prepare raw audio resId=$resId: ${it.message}")
    }.getOrNull()

    private fun applyVolume(player: MediaPlayer?, v: Float) {
        val clamped = (v * fadeMultiplier).coerceIn(0f, 1f)
        runCatching { player?.setVolume(clamped, clamped) }
    }

    private fun safeRelease(player: MediaPlayer) {
        runCatching { if (player.isPlaying) player.stop() }
        runCatching { player.release() }
    }

    companion object {
        private const val TAG = "MusicManager"

        fun rawNameForTheme(theme: String): String = when (theme) {
            "boss" -> "music_boss_elsa"
            "plaza", "menu" -> "music_plaza"
            "alley" -> "music_alley"
            "slums" -> "music_slums"
            "cellar" -> "music_cellar"
            "inn", "manor" -> "music_inn"
            "forest" -> "music_forest"
            "victory" -> "music_victory"
            "rbd" -> "music_death"
            else -> "music_plaza"
        }
    }
}
