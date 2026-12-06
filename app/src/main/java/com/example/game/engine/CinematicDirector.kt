package com.example.game.engine

import com.example.game.model.AnimState
import com.example.game.model.CameraTarget
import com.example.game.model.CinematicActorRef
import com.example.game.model.CinematicMode
import com.example.game.model.CinematicSequence
import com.example.game.model.CinematicStep
import com.example.game.model.CinematicUiState
import com.example.game.model.Direction8
import com.example.game.model.EnemyRuntime
import com.example.game.model.MapId
import com.example.game.model.NpcId
import com.example.game.model.NpcRuntime
import com.example.game.model.PlayableCharacterId
import com.example.game.model.PlayerRuntime
import com.example.game.model.PropType
import com.example.game.model.TempCinematicActor
import com.example.game.model.WeatherType
import com.example.game.graphics.WorldMaps
import com.example.game.model.WorldProp
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.math.hypot

/**
 * Executes hybrid in-engine CinematicSequence timelines directly against the live
 * world state (player, NPCs, enemies, temporary cinematic actors/props, camera, and HUD).
 * Ensures zero leaks and clean restoration on completion or skip.
 */
class CinematicDirector {

    interface Host {
        val player: PlayerRuntime
        val npcs: List<NpcRuntime>
        val enemies: List<EnemyRuntime>
        var currentMapId: MapId
        fun warpImmediate(mapId: MapId, x: Float, y: Float, facing: Direction8)
        fun spawnVfx(
            kind: String,
            x: Float,
            y: Float,
            colorHex: Long,
            label: String,
            radius: Float,
            lifeSec: Float
        )
        fun playSfx(tag: String)
        fun playMusic(track: String)
        fun setEnvironmentWeather(weather: WeatherType)
        fun triggerScreenShake(intensity: Float, durationSec: Float)
        fun switchPlayerCharacter(charId: PlayableCharacterId)
        fun onSequenceCompleted(sequence: CinematicSequence)
    }

    data class ActorVisualOverride(
        var animOverride: AnimState? = null,
        var alpha: Float = 1f,
        var emoteText: String? = null,
        var emoteTimer: Float = 0f
    )

    val camera = CinematicCameraController()
    val tempActors = CopyOnWriteArrayList<TempCinematicActor>()
    val tempProps = CopyOnWriteArrayList<WorldProp>()
    val actorOverrides = ConcurrentHashMap<CinematicActorRef, ActorVisualOverride>()

    var activeSequence: CinematicSequence? = null
        private set
    var mode: CinematicMode = CinematicMode.WORLD
        private set
    var letterboxFraction: Float = 0f
        private set
    var fadeAlpha: Float = 0f
        private set
    var fadeColorHex: Long = 0xFF000000L
        private set
    var flashAlpha: Float = 0f
        private set
    var flashColorHex: Long = 0xFFFFFFFFL
        private set
    var screenTintHex: Long = 0L
        private set
    var hourOverride: Float? = null
        private set
    var moonlightBeamActive: Boolean = false
        private set
    var speedMultiplier: Int = 1
        private set

    private var stepIndex: Int = 0
    private var runners = CopyOnWriteArrayList<StepRunner>()
    private var hostRef: Host? = null

    private var letterboxStart: Float = 0f
    private var letterboxTarget: Float = 0f
    private var letterboxDuration: Float = 0f
    private var letterboxElapsed: Float = 0f

    private var fadeStart: Float = 0f
    private var fadeTarget: Float = 0f
    private var fadeDuration: Float = 0f
    private var fadeElapsed: Float = 0f

    private var flashDuration: Float = 0f
    private var flashElapsed: Float = 0f

    // Active dialogue line state
    private var currentSpeaker: String = ""
    private var currentDialogueText: String = ""
    private var currentPortraitNpc: NpcId? = null
    private var currentIsSubaru: Boolean = false
    private var currentSpeakerActor: CinematicActorRef? = null
    private var currentRevealedChars: Float = 0f
    private var dialogueActive: Boolean = false
    private var dialogueWaitingForTap: Boolean = false

    val isActive: Boolean get() = activeSequence != null

    fun start(sequence: CinematicSequence, host: Host) {
        cleanupRuntimeState()
        hostRef = host
        activeSequence = sequence
        mode = CinematicMode.WORLD
        letterboxFraction = 0f
        letterboxStart = 0f
        letterboxTarget = 0.12f
        letterboxDuration = 0.42f
        letterboxElapsed = 0f
        fadeAlpha = 0f
        fadeTarget = 0f
        flashAlpha = 0f
        screenTintHex = 0L
        hourOverride = null
        moonlightBeamActive = false
        speedMultiplier = 1
        stepIndex = 0
        runners.clear()

        // Clear any leftover movement velocity on player
        host.player.vx = 0f
        host.player.vy = 0f
        host.player.isBlocking = false
        host.player.isGuardHeld = false
        if (host.player.animState != AnimState.DEAD) {
            host.player.animState = AnimState.IDLE
        }

        camera.beginAt(host.player.x, host.player.y - 6f, zoom = 1f)
        launchNextTopLevelStep()
    }

    fun toggleSpeed(): Int {
        speedMultiplier = when (speedMultiplier) {
            1 -> 2
            2 -> 4
            else -> 1
        }
        return speedMultiplier
    }

    fun advance(): Boolean {
        if (!isActive) return false
        if (dialogueActive) {
            val fullLen = currentDialogueText.length
            if (currentRevealedChars < fullLen) {
                currentRevealedChars = fullLen.toFloat()
                dialogueWaitingForTap = true
                return true
            }
            // Complete dialogue runner(s)
            dialogueActive = false
            dialogueWaitingForTap = false
            currentSpeakerActor?.let { restoreSpeakerAnim(it) }
            runners.forEach { if (it is DialogueRunner) it.finished = true }
            return true
        }
        // Fast-forward non-dialogue wait/move if user taps aggressively during transitionless waits?
        // Only reveal text or finish dialogue on tap so choreographed moves/fades play cleanly.
        return false
    }

    fun skip() {
        val seq = activeSequence ?: return
        val host = hostRef ?: return
        // Execute deterministic final placement/warp steps so post-cutscene world state matches canon
        for (step in seq.skipFinalSteps) {
            executeImmediateStep(step, host)
        }
        finishSequence()
    }

    fun cancelWithoutCallbacks() {
        cleanupRuntimeState()
        activeSequence = null
        hostRef = null
    }

    fun tick(rawDt: Float) {
        val host = hostRef ?: return
        if (!isActive) return

        val dt = (rawDt * speedMultiplier).coerceAtMost(0.12f)

        // Update temp actor clocks and emotes
        for (t in tempActors) {
            t.animTime += dt
            if (t.emoteTimer > 0f) {
                t.emoteTimer -= dt
                if (t.emoteTimer <= 0f) t.emoteText = null
            }
        }
        // Tick actor emote timers
        actorOverrides.values.forEach { ov ->
            if (ov.emoteTimer > 0f) {
                ov.emoteTimer -= dt
                if (ov.emoteTimer <= 0f) ov.emoteText = null
            }
        }

        // Interpolate letterbox bars
        if (letterboxElapsed < letterboxDuration && letterboxDuration > 0f) {
            letterboxElapsed += dt
            val t = (letterboxElapsed / letterboxDuration).coerceIn(0f, 1f)
            letterboxFraction = letterboxStart + (letterboxTarget - letterboxStart) * t
        } else {
            letterboxFraction = letterboxTarget
        }

        // Interpolate fade veil
        if (fadeElapsed < fadeDuration && fadeDuration > 0f) {
            fadeElapsed += dt
            val t = (fadeElapsed / fadeDuration).coerceIn(0f, 1f)
            fadeAlpha = fadeStart + (fadeTarget - fadeStart) * t
        } else {
            fadeAlpha = fadeTarget
        }

        // Decay screen flash
        if (flashDuration > 0f && flashElapsed < flashDuration) {
            flashElapsed += dt
            val t = (flashElapsed / flashDuration).coerceIn(0f, 1f)
            flashAlpha = (1f - t).coerceIn(0f, 1f)
        } else {
            flashAlpha = 0f
        }

        // Tick typewriter dialogue reveal
        if (dialogueActive) {
            val fullLen = currentDialogueText.length
            if (currentRevealedChars < fullLen) {
                currentRevealedChars = (currentRevealedChars + dt * 52f).coerceAtMost(fullLen.toFloat())
                if (currentRevealedChars >= fullLen.toFloat()) {
                    dialogueWaitingForTap = true
                    currentSpeakerActor?.let { restoreSpeakerAnim(it) }
                }
            } else {
                dialogueWaitingForTap = true
            }
        }

        // Tick active runners
        if (runners.isNotEmpty()) {
            runners.forEach { it.tick(dt, host) }
            runners.removeAll { it.finished }
        }

        // Advance sequentially while step runners finish immediately
        var safety = 0
        while (runners.isEmpty() && activeSequence != null && safety < 48) {
            safety++
            if (!launchNextTopLevelStep()) {
                finishSequence()
                break
            }
        }

        camera.tick(dt, dialogueActive) { target -> resolveCameraTarget(target) }
    }

    fun buildUiState(): CinematicUiState? {
        val seq = activeSequence ?: return null
        return CinematicUiState(
            sequenceId = seq.id,
            mode = mode,
            title = seq.title,
            letterboxFraction = letterboxFraction,
            fadeAlpha = fadeAlpha,
            fadeColorHex = fadeColorHex,
            flashAlpha = flashAlpha,
            flashColorHex = flashColorHex,
            screenTintHex = screenTintHex,
            speaker = currentSpeaker,
            dialogueText = currentDialogueText,
            revealedChars = currentRevealedChars.toInt().coerceIn(0, currentDialogueText.length),
            portraitNpc = currentPortraitNpc,
            isSubaru = currentIsSubaru,
            hasDialogue = dialogueActive,
            waitingForTap = dialogueWaitingForTap,
            speedMultiplier = speedMultiplier,
            stepIndex = stepIndex.coerceAtMost(seq.steps.size),
            totalSteps = seq.steps.size
        )
    }

    fun overrideFor(ref: CinematicActorRef): ActorVisualOverride? = actorOverrides[ref]

    fun resolveCameraTarget(target: CameraTarget): Pair<Float, Float>? {
        return when (target) {
            is CameraTarget.Point -> target.x to target.y
            is CameraTarget.Actor -> {
                val pos = resolveActorPos(target.actor) ?: return null
                (pos.first + target.offsetX) to (pos.second + target.offsetY)
            }
            is CameraTarget.Midpoint -> {
                val p1 = resolveActorPos(target.a) ?: return null
                val p2 = resolveActorPos(target.b) ?: return p1
                val w1 = target.biasA.coerceIn(0f, 1f)
                val w2 = 1f - w1
                (p1.first * w1 + p2.first * w2) to (p1.second * w1 + p2.second * w2 + target.offsetY)
            }
        }
    }

    fun resolveActorPos(ref: CinematicActorRef): Pair<Float, Float>? {
        val host = hostRef ?: return null
        return when (ref) {
            is CinematicActorRef.Player -> host.player.x to host.player.y
            is CinematicActorRef.Npc -> host.npcs.firstOrNull { it.id == ref.npcId }?.let { it.x to it.y }
            is CinematicActorRef.Enemy -> host.enemies.firstOrNull { it.id == ref.enemyId }?.let { it.x to it.y }
            is CinematicActorRef.Temp -> tempActors.firstOrNull { it.id == ref.id }?.let { it.x to it.y }
        }
    }

    private fun launchNextTopLevelStep(): Boolean {
        val seq = activeSequence ?: return false
        val host = hostRef ?: return false
        while (stepIndex < seq.steps.size) {
            val step = seq.steps[stepIndex++]
            val created = createRunner(step, host)
            if (created.isNotEmpty()) {
                runners.addAll(created)
                return true
            }
        }
        return false
    }

    private fun createRunner(step: CinematicStep, host: Host): List<StepRunner> {
        return when (step) {
            is CinematicStep.Parallel -> step.steps.flatMap { createRunner(it, host) }
            is CinematicStep.Wait -> listOf(TimerRunner(step.durationSec.coerceAtLeast(0.01f)))
            is CinematicStep.MoveActor -> listOf(MoveActorRunner(step, host))
            is CinematicStep.PlayAnim -> {
                setActorAnim(step.actor, step.anim, host)
                listOf(PlayAnimRunner(step.actor, step.holdSec.coerceAtLeast(0.05f), step.resetToIdle))
            }
            is CinematicStep.CameraMove -> {
                camera.moveTo(step.toX, step.toY, step.durationSec, step.ease)
                if (step.durationSec > 0.02f) listOf(CameraWaitRunner(step.durationSec)) else emptyList()
            }
            is CinematicStep.CameraZoom -> {
                camera.zoomTo(step.targetZoom, step.durationSec, step.ease)
                if (step.durationSec > 0.02f) listOf(CameraWaitRunner(step.durationSec)) else emptyList()
            }
            is CinematicStep.CameraFocus -> {
                val resolved = resolveCameraTarget(step.target) ?: (host.player.x to host.player.y)
                camera.focusOn(
                    target = step.target,
                    resolvedX = resolved.first,
                    resolvedY = resolved.second,
                    zoom = step.zoom,
                    durationSec = step.durationSec,
                    ease = step.ease,
                    keepFollowing = step.keepFollowing
                )
                if (step.durationSec > 0.02f) listOf(CameraWaitRunner(step.durationSec)) else emptyList()
            }
            is CinematicStep.CameraReset -> {
                camera.resetToGameplay(host.player.x, host.player.y, step.durationSec)
                if (step.durationSec > 0.02f) listOf(CameraWaitRunner(step.durationSec)) else emptyList()
            }
            is CinematicStep.FadeToBlack -> {
                if (step.durationSec <= 0.015f) {
                    executeImmediateStep(step, host)
                    emptyList()
                } else {
                    fadeStart = fadeAlpha
                    fadeTarget = 1f
                    fadeColorHex = step.colorHex
                    fadeDuration = step.durationSec
                    fadeElapsed = 0f
                    listOf(TimerRunner(fadeDuration))
                }
            }
            is CinematicStep.FadeFromBlack -> {
                if (step.durationSec <= 0.015f) {
                    executeImmediateStep(step, host)
                    emptyList()
                } else {
                    fadeStart = fadeAlpha
                    fadeTarget = 0f
                    fadeDuration = step.durationSec
                    fadeElapsed = 0f
                    listOf(TimerRunner(fadeDuration))
                }
            }
            is CinematicStep.Dialogue -> {
                startDialogueStep(step, host)
                listOf(DialogueRunner())
            }
            else -> {
                executeImmediateStep(step, host)
                emptyList()
            }
        }
    }

    private fun executeImmediateStep(step: CinematicStep, host: Host) {
        when (step) {
            is CinematicStep.SetMode -> {
                mode = step.mode
                if (step.mode == CinematicMode.WORLD && letterboxTarget < 0.08f) {
                    letterboxStart = letterboxFraction
                    letterboxTarget = 0.12f
                    letterboxDuration = 0.35f
                    letterboxElapsed = 0f
                }
            }
            is CinematicStep.SetLetterbox -> {
                letterboxStart = letterboxFraction
                letterboxTarget = step.targetFraction.coerceIn(0f, 0.24f)
                letterboxDuration = step.durationSec.coerceAtLeast(0.01f)
                letterboxElapsed = 0f
            }
            is CinematicStep.PlaceActor -> placeActor(step, host)
            is CinematicStep.MoveActor -> {
                val (tx, ty) = resolveStepTarget(
                    anchor = step.actorAnchor,
                    offsetX = step.offsetX,
                    offsetY = step.offsetY,
                    fallbackX = step.toX,
                    fallbackY = step.toY,
                    host = host,
                    clampWalkable = true
                )
                placeActor(
                    CinematicStep.PlaceActor(
                        actor = step.actor,
                        x = tx,
                        y = ty,
                        facing = step.faceEnd,
                        anim = AnimState.IDLE
                    ),
                    host
                )
            }
            is CinematicStep.FaceActor -> faceActor(step.actor, step.facing, step.towardsActor, host)
            is CinematicStep.SetEmote -> setActorEmote(step.actor, step.symbol, step.durationSec)
            is CinematicStep.SetActorAlpha -> setActorAlpha(step.actor, step.alpha)
            is CinematicStep.SpawnTempActor -> {
                val (sx, sy) = resolveStepTarget(
                    anchor = step.actorAnchor,
                    offsetX = step.offsetX,
                    offsetY = step.offsetY,
                    fallbackX = step.x,
                    fallbackY = step.y,
                    host = host,
                    clampWalkable = true
                )
                tempActors.removeAll { it.id == step.id }
                tempActors.add(
                    TempCinematicActor(
                        id = step.id,
                        spriteKey = step.spriteKey,
                        x = sx,
                        y = sy,
                        facing = step.facing,
                        animState = step.anim,
                        tintHex = step.tintHex,
                        alpha = step.alpha,
                        scale = step.scale,
                        floating = step.floating
                    )
                )
            }
            is CinematicStep.RemoveTempActor -> tempActors.removeAll { it.id == step.id }
            is CinematicStep.SpawnTempProp -> {
                val (px, py) = resolveStepTarget(
                    anchor = step.actorAnchor,
                    offsetX = step.offsetX,
                    offsetY = step.offsetY,
                    fallbackX = step.x,
                    fallbackY = step.y,
                    host = host,
                    clampWalkable = false
                )
                tempProps.removeAll { it.id == step.id }
                tempProps.add(
                    WorldProp(
                        id = step.id,
                        type = step.type,
                        mapId = host.currentMapId,
                        x = px,
                        y = py,
                        label = step.label,
                        variant = step.variant
                    )
                )
            }
            is CinematicStep.RemoveTempProp -> tempProps.removeAll { it.id == step.id }
            is CinematicStep.CameraFollow -> camera.follow(step.target, step.smoothness)
            is CinematicStep.CameraShake -> {
                camera.shake(step.intensity, step.durationSec)
                host.triggerScreenShake(step.intensity, step.durationSec)
            }
            is CinematicStep.CameraMove -> camera.snapTo(step.toX, step.toY)
            is CinematicStep.CameraZoom -> camera.zoomTo(step.targetZoom, 0f)
            is CinematicStep.CameraFocus -> {
                val p = resolveCameraTarget(step.target) ?: (host.player.x to host.player.y)
                camera.snapTo(p.first, p.second, step.zoom)
            }
            is CinematicStep.CameraReset -> camera.stop()
            is CinematicStep.FadeToBlack -> {
                fadeColorHex = step.colorHex
                fadeAlpha = 1f
                fadeTarget = 1f
                fadeDuration = 0f
            }
            is CinematicStep.FadeFromBlack -> {
                fadeAlpha = 0f
                fadeTarget = 0f
                fadeDuration = 0f
            }
            is CinematicStep.Flash -> {
                flashColorHex = step.colorHex
                flashDuration = step.durationSec.coerceAtLeast(0.05f)
                flashElapsed = 0f
                flashAlpha = 1f
            }
            is CinematicStep.ScreenTint -> screenTintHex = step.colorHex
            is CinematicStep.SetEnvironment -> {
                step.hour?.let { hourOverride = it }
                step.weather?.let { host.setEnvironmentWeather(it) }
                step.moonlightBeam?.let { moonlightBeamActive = it }
            }
            is CinematicStep.TriggerVfx -> {
                val pos = step.actorAnchor?.let { resolveActorPos(it) }
                val vx = pos?.first ?: step.x
                val vy = (pos?.second ?: step.y) + step.offsetY
                host.spawnVfx(step.kind, vx, vy, step.colorHex, step.label, step.radius, step.lifeSec)
            }
            is CinematicStep.TriggerCombatAction -> {
                step.target?.let { tgt ->
                    faceActor(step.attacker, null, tgt, host)
                }
                setActorAnim(step.attacker, step.anim, host)
                val targetPos = step.target?.let { resolveActorPos(it) } ?: resolveActorPos(step.attacker)
                if (targetPos != null) {
                    host.spawnVfx(
                        kind = step.vfxKind,
                        x = targetPos.first,
                        y = targetPos.second - 16f,
                        colorHex = step.colorHex,
                        label = "",
                        radius = 44f,
                        lifeSec = 0.45f
                    )
                }
                if (step.target != null && step.targetReaction != null) {
                    setActorAnim(step.target, step.targetReaction, host)
                }
                if (step.shakeMag > 0f) {
                    camera.shake(step.shakeMag, 0.28f)
                    host.triggerScreenShake(step.shakeMag, 0.28f)
                }
                if (step.sfxTag.isNotBlank()) host.playSfx(step.sfxTag)
            }
            is CinematicStep.PlaySfx -> host.playSfx(step.tag)
            is CinematicStep.PlayMusic -> host.playMusic(step.track)
            is CinematicStep.WarpMap -> {
                host.warpImmediate(step.mapId, step.playerX, step.playerY, step.facing)
                camera.snapTo(step.playerX, step.playerY - 6f)
            }
            is CinematicStep.SetPlayerState -> {
                step.charId?.let { host.switchPlayerCharacter(it) }
                step.anim?.let { setActorAnim(CinematicActorRef.Player, it, host) }
            }
            is CinematicStep.PlayAnim -> setActorAnim(step.actor, step.anim, host)
            is CinematicStep.Parallel, is CinematicStep.Wait, is CinematicStep.Dialogue -> Unit
        }
    }

    private fun startDialogueStep(step: CinematicStep.Dialogue, host: Host) {
        dialogueActive = true
        dialogueWaitingForTap = false
        currentSpeaker = step.speaker
        currentDialogueText = step.text
        currentPortraitNpc = step.portraitNpc
        currentIsSubaru = step.isSubaru
        currentSpeakerActor = step.speakerActor
        currentRevealedChars = 0f

        if (step.sfxTag.isNotBlank()) {
            host.playSfx(step.sfxTag)
        }

        val speakerRef = step.speakerActor
        if (speakerRef != null) {
            if (step.autoFaceTarget != null) {
                faceActor(speakerRef, null, step.autoFaceTarget, host)
                faceActor(step.autoFaceTarget, null, speakerRef, host)
            }
            setActorAnim(speakerRef, AnimState.TALK, host)
            val shouldFocus = mode == CinematicMode.CHARACTER_FOCUS || step.focusZoom != null
            if (shouldFocus) {
                val targetZoom = step.focusZoom ?: 1.24f
                val target = CameraTarget.Actor(speakerRef, offsetY = -10f)
                val pos = resolveCameraTarget(target)
                if (pos != null) {
                    camera.focusOn(
                        target = target,
                        resolvedX = pos.first,
                        resolvedY = pos.second,
                        zoom = targetZoom,
                        durationSec = 0.42f,
                        ease = com.example.game.model.CameraEase.EASE_OUT_CUBIC,
                        keepFollowing = true
                    )
                }
            }
        } else if (step.focusZoom != null) {
            camera.zoomTo(step.focusZoom, 0.42f)
        }
    }

    private fun restoreSpeakerAnim(ref: CinematicActorRef) {
        val host = hostRef ?: return
        val ov = actorOverrides[ref]
        if (ov != null && ov.animOverride == AnimState.TALK) {
            ov.animOverride = AnimState.IDLE
        }
        if (ref is CinematicActorRef.Player && host.player.animState == AnimState.TALK) {
            host.player.animState = AnimState.IDLE
        } else if (ref is CinematicActorRef.Temp) {
            tempActors.firstOrNull { it.id == ref.id }?.let {
                if (it.animState == AnimState.TALK) it.animState = AnimState.IDLE
            }
        }
    }

    private fun resolveStepTarget(
        anchor: CinematicActorRef?,
        offsetX: Float,
        offsetY: Float,
        fallbackX: Float,
        fallbackY: Float,
        host: Host,
        clampWalkable: Boolean
    ): Pair<Float, Float> {
        if (anchor == null) return fallbackX to fallbackY
        val base = resolveActorPos(anchor) ?: return fallbackX to fallbackY
        val map = WorldMaps.getMap(host.currentMapId)
        val rawX = base.first + offsetX
        val rawY = base.second + offsetY
        if (!clampWalkable || !map.isSolidAtWorld(rawX, rawY)) {
            return rawX to rawY
        }
        for (scale in floatArrayOf(0.7f, 0.45f, 0.25f, 0f)) {
            val tx = base.first + offsetX * scale
            val ty = base.second + offsetY * scale
            if (!map.isSolidAtWorld(tx, ty)) return tx to ty
        }
        return base
    }

    private fun placeActor(step: CinematicStep.PlaceActor, host: Host) {
        val (tx, ty) = resolveStepTarget(
            anchor = step.actorAnchor,
            offsetX = step.offsetX,
            offsetY = step.offsetY,
            fallbackX = step.x,
            fallbackY = step.y,
            host = host,
            clampWalkable = step.actorAnchor != null
        )
        when (val ref = step.actor) {
            is CinematicActorRef.Player -> {
                host.player.x = tx
                host.player.y = ty
                host.player.vx = 0f
                host.player.vy = 0f
                step.facing?.let { host.player.facing = it }
                step.anim?.let { host.player.animState = it }
            }
            is CinematicActorRef.Npc -> {
                actorOverrides.getOrPut(ref) { ActorVisualOverride() }
                host.npcs.firstOrNull { it.id == ref.npcId }?.let { npc ->
                    npc.mapId = host.currentMapId
                    npc.x = tx
                    npc.y = ty
                    npc.isMoving = false
                    step.facing?.let { npc.facing = it }
                }
                step.anim?.let { setActorAnim(ref, it, host) }
            }
            is CinematicActorRef.Enemy -> {
                actorOverrides.getOrPut(ref) { ActorVisualOverride() }
                host.enemies.firstOrNull { it.id == ref.enemyId }?.let { enemy ->
                    enemy.mapId = host.currentMapId
                    enemy.x = tx
                    enemy.y = ty
                    enemy.isMoving = false
                    step.facing?.let { enemy.facing = it }
                }
                step.anim?.let { setActorAnim(ref, it, host) }
            }
            is CinematicActorRef.Temp -> {
                tempActors.firstOrNull { it.id == ref.id }?.let { t ->
                    t.x = tx
                    t.y = ty
                    step.facing?.let { t.facing = it }
                    step.anim?.let { t.animState = it }
                }
            }
        }
    }

    private fun faceActor(
        ref: CinematicActorRef,
        explicitFacing: Direction8?,
        towards: CinematicActorRef?,
        host: Host
    ) {
        val dir = explicitFacing ?: run {
            val from = resolveActorPos(ref) ?: return
            val to = towards?.let { resolveActorPos(it) } ?: return
            Direction8.fromVector(to.first - from.first, to.second - from.second)
        }
        when (ref) {
            is CinematicActorRef.Player -> host.player.facing = dir
            is CinematicActorRef.Npc -> {
                actorOverrides.getOrPut(ref) { ActorVisualOverride() }
                host.npcs.firstOrNull { it.id == ref.npcId }?.facing = dir
            }
            is CinematicActorRef.Enemy -> host.enemies.firstOrNull { it.id == ref.enemyId }?.facing = dir
            is CinematicActorRef.Temp -> tempActors.firstOrNull { it.id == ref.id }?.facing = dir
        }
    }

    private fun setActorAnim(ref: CinematicActorRef, anim: AnimState, host: Host) {
        when (ref) {
            is CinematicActorRef.Player -> host.player.animState = anim
            is CinematicActorRef.Temp -> tempActors.firstOrNull { it.id == ref.id }?.animState = anim
            else -> {
                val ov = actorOverrides.getOrPut(ref) { ActorVisualOverride() }
                ov.animOverride = anim
            }
        }
    }

    private fun setActorAlpha(ref: CinematicActorRef, alpha: Float) {
        val clamped = alpha.coerceIn(0f, 1f)
        if (ref is CinematicActorRef.Temp) {
            tempActors.firstOrNull { it.id == ref.id }?.alpha = clamped
        } else {
            val ov = actorOverrides.getOrPut(ref) { ActorVisualOverride() }
            ov.alpha = clamped
        }
    }

    private fun setActorEmote(ref: CinematicActorRef, symbol: String, durationSec: Float) {
        if (ref is CinematicActorRef.Temp) {
            tempActors.firstOrNull { it.id == ref.id }?.let {
                it.emoteText = symbol
                it.emoteTimer = durationSec
            }
        } else {
            val ov = actorOverrides.getOrPut(ref) { ActorVisualOverride() }
            ov.emoteText = symbol
            ov.emoteTimer = durationSec
        }
    }

    private fun finishSequence() {
        val finished = activeSequence ?: return
        val host = hostRef
        cleanupRuntimeState()
        activeSequence = null
        host?.onSequenceCompleted(finished)
    }

    private fun cleanupRuntimeState() {
        camera.stop()
        tempActors.clear()
        tempProps.clear()
        actorOverrides.clear()
        runners.clear()
        mode = CinematicMode.WORLD
        letterboxFraction = 0f
        letterboxTarget = 0f
        fadeAlpha = 0f
        fadeTarget = 0f
        flashAlpha = 0f
        screenTintHex = 0L
        hourOverride = null
        moonlightBeamActive = false
        dialogueActive = false
        dialogueWaitingForTap = false
        currentSpeaker = ""
        currentDialogueText = ""
        currentPortraitNpc = null
        currentSpeakerActor = null
        hostRef?.let { host ->
            if (host.player.animState != AnimState.DEAD) {
                host.player.animState = AnimState.IDLE
            }
            host.npcs.forEach { it.isMoving = false }
            host.enemies.forEach { it.isMoving = false; it.isSprinting = false }
        }
    }

    private interface StepRunner {
        var finished: Boolean
        fun tick(dt: Float, host: Host)
    }

    private class TimerRunner(private val duration: Float) : StepRunner {
        private var elapsed = 0f
        override var finished: Boolean = false
        override fun tick(dt: Float, host: Host) {
            elapsed += dt
            if (elapsed >= duration) finished = true
        }
    }

    private class CameraWaitRunner(private val duration: Float) : StepRunner {
        private var elapsed = 0f
        override var finished: Boolean = false
        override fun tick(dt: Float, host: Host) {
            elapsed += dt
            if (elapsed >= duration) finished = true
        }
    }

    private class DialogueRunner : StepRunner {
        override var finished: Boolean = false
        override fun tick(dt: Float, host: Host) = Unit
    }

    private inner class PlayAnimRunner(
        private val actor: CinematicActorRef,
        private val holdSec: Float,
        private val resetToIdle: Boolean
    ) : StepRunner {
        private var elapsed = 0f
        override var finished: Boolean = false
        override fun tick(dt: Float, host: Host) {
            elapsed += dt
            if (elapsed >= holdSec) {
                if (resetToIdle) {
                    setActorAnim(actor, AnimState.IDLE, host)
                }
                finished = true
            }
        }
    }

    private inner class MoveActorRunner(
        private val step: CinematicStep.MoveActor,
        host: Host
    ) : StepRunner {
        private var elapsed = 0f
        private val dest: Pair<Float, Float> = resolveStepTarget(
            anchor = step.actorAnchor,
            offsetX = step.offsetX,
            offsetY = step.offsetY,
            fallbackX = step.toX,
            fallbackY = step.toY,
            host = host,
            clampWalkable = step.actorAnchor != null
        )
        override var finished: Boolean = false

        override fun tick(dt: Float, host: Host) {
            elapsed += dt
            val pos = resolveActorPos(step.actor)
            if (pos == null) {
                finished = true
                return
            }
            val destX = dest.first
            val destY = dest.second
            val dx = destX - pos.first
            val dy = destY - pos.second
            val dist = hypot(dx, dy)
            val maxMove = step.speed * dt
            val arrived = dist <= maxMove || dist <= 2.2f || elapsed >= step.timeoutSec
            val nx = if (arrived) destX else pos.first + (dx / dist) * maxMove
            val ny = if (arrived) destY else pos.second + (dy / dist) * maxMove
            val moveDir = if (arrived && step.faceEnd != null) {
                step.faceEnd
            } else {
                Direction8.fromVector(dx, dy)
            }
            val anim = if (arrived) AnimState.IDLE else if (step.run) AnimState.RUN else AnimState.WALK

            when (val ref = step.actor) {
                is CinematicActorRef.Player -> {
                    host.player.x = nx
                    host.player.y = ny
                    host.player.facing = moveDir
                    host.player.animState = anim
                    host.player.animTime += dt
                }
                is CinematicActorRef.Npc -> {
                    host.npcs.firstOrNull { it.id == ref.npcId }?.let { npc ->
                        npc.x = nx
                        npc.y = ny
                        npc.facing = moveDir
                        npc.isMoving = !arrived
                        npc.animTime += dt
                        if (arrived) actorOverrides[ref]?.animOverride = null
                    }
                }
                is CinematicActorRef.Enemy -> {
                    host.enemies.firstOrNull { it.id == ref.enemyId }?.let { enemy ->
                        enemy.x = nx
                        enemy.y = ny
                        enemy.facing = moveDir
                        enemy.isMoving = !arrived
                        enemy.isSprinting = !arrived && step.run
                        enemy.animTime += dt
                        if (arrived) actorOverrides[ref]?.animOverride = null
                    }
                }
                is CinematicActorRef.Temp -> {
                    tempActors.firstOrNull { it.id == ref.id }?.let { t ->
                        t.x = nx
                        t.y = ny
                        t.facing = moveDir
                        t.animState = anim
                    }
                }
            }
            if (arrived) {
                finished = true
            }
        }
    }
}
