package com.example.game.engine.cinematic

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class CinematicDirector(
    val timeline: CinematicTimeline,
    val onFinish: () -> Unit,
    val onFlagSet: (String) -> Unit,
    val onMemoryFlagSet: (String) -> Unit,
    val onToast: (String) -> Unit,
    val onPlaySfx: (String) -> Unit,
    val onPlayMusic: (String) -> Unit,
    val onEmitEvent: (String) -> Unit
) {
    var currentMode: CinematicMode = timeline.initialMode
    var letterboxRatio: Float = 0.15f
    var letterboxVisible: Boolean = true
    var letterboxProgress: Float = 1.0f

    val camera: CinematicCameraDirector = CinematicCameraDirector()

    val tempActors: MutableMap<String, CinematicActor> = mutableMapOf()
    val tempProps: MutableMap<String, CinematicProp> = mutableMapOf()
    val hiddenWorldNpcs: MutableSet<String> = mutableSetOf()
    val hiddenWorldEnemies: MutableSet<String> = mutableSetOf()

    var activeSpeaker: String? = null
    var activeDialogueText: String? = null
    var revealedChars: Int = 0
    var textRevealTimer: Float = 0f
    var textSpeedCps: Float = 42f
    var activeEmotion: String = "NORMAL"
    var activeSpeakerNpcId: String? = null
    var activeIsSubaru: Boolean = false
    var activePortraitRoleKey: String? = null
    var activeAccentColorHex: String = "#3B82F6"
    var activeSfxBurst: String? = null
    var activeTitleBanner: String? = null
    var waitingForInput: Boolean = false
    var activeChoices: List<CinematicChoice> = emptyList()

    var transitionKind: TransitionKind = TransitionKind.NONE
    var transitionAlpha: Float = 0f
    var transitionDuration: Float = 0.6f
    var transitionElapsed: Float = 0f
    var transitionTargetAlpha: Float = 0f

    var flashColorHex: String = "#FFFFFF"
    var flashAlpha: Float = 0f
    var flashTimer: Float = 0f
    var flashDuration: Float = 0.35f

    var envTintHex: String? = null
    var envTintAlpha: Float = 0f
    var envFlickerStrength: Float = 0f
    var vignetteExtra: Float = 0f
    var moonlightGlow: Boolean = false

    var isFastForward: Boolean = false
    var textSpeedMultiplier: Float = 1.0f

    private val actionQueue: ArrayDeque<CinematicAction> = ArrayDeque()
    private var currentAction: CinematicAction? = null
    private var actionElapsed: Float = 0f
    private var actionDuration: Float = 0f
    private var isCompleted: Boolean = false
    private var stepCounter: Int = 0
    private val totalStepsEstimate: Int = timeline.steps.size

    init {
        actionQueue.addAll(timeline.steps)
        advanceQueue()
    }

    fun getActor(target: ActorTarget, getPlayerPos: () -> Pair<Float, Float>, getNpcPos: (String) -> Pair<Float, Float>?, getEnemyPos: (String) -> Pair<Float, Float>?): Pair<Float, Float>? {
        return when (target) {
            is ActorTarget.Player -> getPlayerPos()
            is ActorTarget.Npc -> getNpcPos(target.npcId)
            is ActorTarget.Enemy -> getEnemyPos(target.enemyId)
            is ActorTarget.Temp -> tempActors[target.tempId]?.let { it.x to it.y }
        }
    }

    fun tick(dt: Float, getPlayerPos: () -> Pair<Float, Float>, getNpcPos: (String) -> Pair<Float, Float>?, getEnemyPos: (String) -> Pair<Float, Float>?) {
        if (isCompleted) return

        val speedScale = if (isFastForward) 3.5f else 1.0f

        // Tick camera
        camera.tick(dt * speedScale) { target -> getActor(target, getPlayerPos, getNpcPos, getEnemyPos) }

        // Tick letterbox
        val targetLboxProg = if (letterboxVisible) 1.0f else 0f
        letterboxProgress += (targetLboxProg - letterboxProgress) * (10f * dt * speedScale)

        // Tick transition
        if (transitionAlpha != transitionTargetAlpha) {
            val step = (dt * speedScale) / maxOf(0.01f, transitionDuration)
            transitionAlpha += (transitionTargetAlpha - transitionAlpha) * (8f * dt * speedScale)
            if (abs(transitionAlpha - transitionTargetAlpha) < 0.01f) {
                transitionAlpha = transitionTargetAlpha
            }
        }

        // Tick flash
        if (flashTimer > 0f) {
            flashTimer -= dt * speedScale
            flashAlpha = (flashTimer / flashDuration).coerceIn(0f, 1f)
        } else {
            flashAlpha = 0f
        }

        // Tick temporary actors and patrol waypoints
        for (actor in tempActors.values) {
            actor.animTime += dt * speedScale
            if (actor.emoteTimer > 0f) {
                actor.emoteTimer -= dt * speedScale
                if (actor.emoteTimer <= 0f) actor.emote = EmoteKind.NONE
            }
            if (actor.patrolWaypoints.isNotEmpty()) {
                val wp = actor.patrolWaypoints[actor.currentWaypointIndex]
                val dx = wp.first - actor.x
                val dy = wp.second - actor.y
                val dist = sqrt(dx * dx + dy * dy)
                if (dist < 4f) {
                    actor.currentWaypointIndex = (actor.currentWaypointIndex + 1) % actor.patrolWaypoints.size
                } else {
                    val nx = dx / dist
                    val ny = dy / dist
                    actor.x += nx * actor.patrolSpeed * dt * speedScale
                    actor.y += ny * actor.patrolSpeed * dt * speedScale
                    actor.pose = CinematicPose.WALK
                    actor.facing = if (abs(dx) > abs(dy)) {
                        if (dx > 0) "RIGHT" else "LEFT"
                    } else {
                        if (dy > 0) "DOWN" else "UP"
                    }
                }
            }
        }

        // Typewriter text
        if (activeDialogueText != null && !waitingForInput) {
            textRevealTimer += dt * speedScale * textSpeedCps * textSpeedMultiplier
            val targetLen = activeDialogueText!!.length
            if (textRevealTimer >= 1f) {
                val add = textRevealTimer.toInt()
                revealedChars = minOf(targetLen, revealedChars + add)
                textRevealTimer %= 1f
                if (revealedChars >= targetLen) {
                    // text fully revealed
                }
            }
        }

        // Current Action execution
        if (currentAction != null) {
            actionElapsed += dt * speedScale
            if (actionElapsed >= actionDuration) {
                advanceQueue()
            }
        }
    }

    private fun advanceQueue() {
        if (actionQueue.isEmpty()) {
            finishCinematic()
            return
        }

        val action = actionQueue.removeFirst()
        currentAction = action
        actionElapsed = 0f
        stepCounter++

        when (action) {
            is CinematicAction.SetMode -> {
                currentMode = action.mode
                letterboxRatio = action.letterboxRatio
                actionDuration = 0.05f
            }
            is CinematicAction.SetLetterbox -> {
                letterboxVisible = action.visible
                letterboxRatio = action.ratio
                actionDuration = action.durationSec
            }
            is CinematicAction.SwitchMap -> {
                // Emitted to GameEngine to swap active map
                onEmitEvent("SWITCH_MAP:${action.mapId}:${action.playerX}:${action.playerY}:${action.playerFacing}")
                actionDuration = 0.2f
            }
            is CinematicAction.SpawnTempActor -> {
                tempActors[action.actor.id] = action.actor
                actionDuration = 0.05f
            }
            is CinematicAction.RemoveTempActor -> {
                tempActors.remove(action.tempId)
                actionDuration = 0.05f
            }
            is CinematicAction.HideWorldNpc -> {
                if (action.hidden) hiddenWorldNpcs.add(action.npcId) else hiddenWorldNpcs.remove(action.npcId)
                actionDuration = 0.05f
            }
            is CinematicAction.HideWorldEnemy -> {
                if (action.hidden) hiddenWorldEnemies.add(action.enemyId) else hiddenWorldEnemies.remove(action.enemyId)
                actionDuration = 0.05f
            }
            is CinematicAction.SpawnTempProp -> {
                tempProps[action.prop.id] = action.prop
                actionDuration = 0.05f
            }
            is CinematicAction.RemoveTempProp -> {
                tempProps.remove(action.propId)
                actionDuration = 0.05f
            }
            is CinematicAction.AnimateProp -> {
                val prop = tempProps[action.propId]
                if (prop != null) {
                    prop.openProgress = action.targetOpenProgress
                    prop.scale = action.targetScale
                    prop.alpha = action.targetAlpha
                }
                actionDuration = action.durationSec
            }
            is CinematicAction.MoveActor -> {
                actionDuration = 0.8f
            }
            is CinematicAction.TeleportActor -> {
                actionDuration = 0.05f
            }
            is CinematicAction.FaceActor -> {
                actionDuration = 0.05f
            }
            is CinematicAction.FaceToward -> {
                actionDuration = 0.05f
            }
            is CinematicAction.PlayPose -> {
                actionDuration = action.durationSec
            }
            is CinematicAction.ShowEmote -> {
                actionDuration = action.durationSec
            }
            is CinematicAction.Speak -> {
                activeSpeaker = action.speakerName
                activeDialogueText = action.text
                revealedChars = if (isFastForward) action.text.length else 0
                textRevealTimer = 0f
                textSpeedCps = action.textSpeedCps
                activeEmotion = action.emotion
                activeSpeakerNpcId = action.speakerNpcId
                activeIsSubaru = action.isSubaru
                activePortraitRoleKey = action.portraitRoleKey
                activeAccentColorHex = action.accentColorHex
                activeSfxBurst = action.sfxBurst
                activeTitleBanner = action.titleBanner
                activeChoices = action.choices
                waitingForInput = action.waitForInput

                if (action.sfxBurst != null) {
                    onPlaySfx(action.sfxBurst)
                }

                if (action.autoAdvanceSec > 0f && action.choices.isEmpty()) {
                    actionDuration = action.autoAdvanceSec
                } else {
                    // Wait for user click / advance
                    actionDuration = 9999f
                }
            }
            is CinematicAction.ScriptedCombat -> {
                if (action.sfx.isNotEmpty()) onPlaySfx(action.sfx)
                camera.shake(0.35f, action.shakeMag)
                actionDuration = action.hitStopSec + 0.3f
            }
            is CinematicAction.TriggerVfx -> {
                actionDuration = action.lifeSec
            }
            is CinematicAction.CameraMove -> {
                camera.moveTo(action.x, action.y, action.zoom, action.offsetX, action.offsetY, action.durationSec, action.easing)
                actionDuration = action.durationSec
            }
            is CinematicAction.CameraFocus -> {
                camera.follow(action.target, action.zoom, action.offsetX, action.offsetY, action.durationSec, action.easing)
                actionDuration = action.durationSec
            }
            is CinematicAction.CameraWide -> {
                camera.moveTo(0f, 0f, action.targetZoom, 0f, 0f, action.durationSec, action.easing)
                actionDuration = action.durationSec
            }
            is CinematicAction.CameraShake -> {
                camera.shake(action.durationSec, action.magnitude)
                actionDuration = action.durationSec
            }
            is CinematicAction.CameraRelease -> {
                camera.release(action.durationSec)
                actionDuration = action.durationSec
            }
            is CinematicAction.FadeOut -> {
                transitionKind = action.kind
                transitionDuration = action.durationSec
                transitionTargetAlpha = 1.0f
                actionDuration = action.durationSec
            }
            is CinematicAction.FadeIn -> {
                transitionKind = action.kind
                transitionDuration = action.durationSec
                transitionTargetAlpha = 0.0f
                actionDuration = action.durationSec
            }
            is CinematicAction.Flash -> {
                flashColorHex = action.colorHex
                flashDuration = action.durationSec
                flashTimer = action.durationSec
                flashAlpha = action.peakAlpha
                actionDuration = action.durationSec
            }
            is CinematicAction.SetEnvironment -> {
                envTintHex = action.tintHex
                envTintAlpha = action.tintAlpha
                envFlickerStrength = action.flickerStrength
                vignetteExtra = action.vignetteExtra
                moonlightGlow = action.moonlightGlow
                if (action.timeHourOverride != null) {
                    onEmitEvent("SET_TIME:${action.timeHourOverride}")
                }
                actionDuration = action.durationSec
            }
            is CinematicAction.PlaySfx -> {
                onPlaySfx(action.sfxId)
                actionDuration = 0.05f
            }
            is CinematicAction.PlayMusic -> {
                onPlayMusic(action.themeId)
                actionDuration = 0.05f
            }
            is CinematicAction.SetWorldFlag -> {
                onFlagSet(action.flagName)
                actionDuration = 0.05f
            }
            is CinematicAction.SetMemoryFlag -> {
                onMemoryFlagSet(action.flagName)
                actionDuration = 0.05f
            }
            is CinematicAction.ShowToast -> {
                onToast(action.message)
                actionDuration = 0.05f
            }
            is CinematicAction.EmitEvent -> {
                onEmitEvent(action.eventName)
                actionDuration = 0.05f
            }
            is CinematicAction.WaitForEvent -> {
                // If event already emitted, advance immediately, otherwise wait
                actionDuration = 0.1f
            }
            is CinematicAction.Wait -> {
                actionDuration = action.seconds
            }
            is CinematicAction.Parallel -> {
                // Prepend actions in parallel
                actionQueue.addAll(0, action.actions)
                actionDuration = 0.05f
            }
            is CinematicAction.Sequence -> {
                actionQueue.addAll(0, action.actions)
                actionDuration = 0.05f
            }
            is CinematicAction.Conditional -> {
                // evaluated in timeline builder or runtime
                actionDuration = 0.05f
            }
            is CinematicAction.RestorePlayerPose -> {
                actionDuration = 0.05f
            }
        }
    }

    fun userAdvance() {
        if (isCompleted) return
        if (activeDialogueText != null) {
            if (revealedChars < activeDialogueText!!.length) {
                revealedChars = activeDialogueText!!.length
                return
            }
        }
        if (waitingForInput && activeChoices.isEmpty()) {
            activeSpeaker = null
            activeDialogueText = null
            waitingForInput = false
            advanceQueue()
        }
    }

    fun selectChoice(choice: CinematicChoice) {
        if (!waitingForInput) return
        if (choice.setWorldFlag != null) onFlagSet(choice.setWorldFlag)
        if (choice.memoryFlag != null) onMemoryFlagSet(choice.memoryFlag)
        if (choice.branchActions.isNotEmpty()) {
            actionQueue.addAll(0, choice.branchActions)
        }
        activeSpeaker = null
        activeDialogueText = null
        activeChoices = emptyList()
        waitingForInput = false
        advanceQueue()
    }

    fun skip() {
        if (isCompleted) return
        // Apply final timeline state
        if (timeline.onFinishWorldFlag != null) onFlagSet(timeline.onFinishWorldFlag)
        if (timeline.onFinishMemoryFlag != null) onMemoryFlagSet(timeline.onFinishMemoryFlag)
        if (timeline.onFinishToast != null) onToast(timeline.onFinishToast)
        if (timeline.onFinishChainAction != null) timeline.onFinishChainAction?.invoke()

        cleanup()
        isCompleted = true
        onFinish()
    }

    private fun finishCinematic() {
        if (isCompleted) return
        if (timeline.onFinishWorldFlag != null) onFlagSet(timeline.onFinishWorldFlag)
        if (timeline.onFinishMemoryFlag != null) onMemoryFlagSet(timeline.onFinishMemoryFlag)
        if (timeline.onFinishToast != null) onToast(timeline.onFinishToast)
        if (timeline.onFinishChainAction != null) timeline.onFinishChainAction?.invoke()

        cleanup()
        isCompleted = true
        onFinish()
    }

    private fun cleanup() {
        tempActors.clear()
        tempProps.clear()
        hiddenWorldNpcs.clear()
        hiddenWorldEnemies.clear()
    }

    fun createSnapshot(): CinematicHudSnapshot {
        return CinematicHudSnapshot(
            id = timeline.id,
            title = timeline.title,
            mode = currentMode,
            stepIndex = stepCounter,
            totalSteps = totalStepsEstimate,
            letterboxProgress = letterboxProgress,
            letterboxHeightRatio = letterboxRatio,
            speaker = activeSpeaker,
            text = activeDialogueText,
            revealedChars = revealedChars,
            emotion = activeEmotion,
            speakerNpc = activeSpeakerNpcId,
            isSubaru = activeIsSubaru,
            portraitRoleKey = activePortraitRoleKey,
            accentColorHex = activeAccentColorHex,
            sfxBurst = activeSfxBurst,
            waitingForInput = waitingForInput,
            choices = activeChoices,
            fastForward = isFastForward,
            textSpeedMultiplier = textSpeedMultiplier,
            transitionKind = transitionKind,
            transitionAlpha = transitionAlpha,
            transitionColorHex = if (transitionKind == TransitionKind.FADE_WHITE) "#FFFFFF" else "#000000",
            flashColorHex = flashColorHex,
            flashAlpha = flashAlpha,
            envTintHex = envTintHex,
            envTintAlpha = envTintAlpha,
            flickerAlpha = if (envFlickerStrength > 0f) (sin(System.currentTimeMillis() * 0.025) * 0.15f * envFlickerStrength).toFloat() else 0f,
            vignetteExtra = vignetteExtra,
            moonlightGlow = moonlightGlow
        )
    }
}
