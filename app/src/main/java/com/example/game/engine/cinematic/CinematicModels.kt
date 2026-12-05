package com.example.game.engine.cinematic

import androidx.compose.runtime.Immutable

enum class CinematicMode {
    WORLD,
    CHARACTER_FOCUSED,
    TRANSITION
}

enum class CameraEasing {
    LINEAR,
    EASE_IN,
    EASE_OUT,
    EASE_IN_OUT,
    OVERSHOOT
}

enum class TransitionKind {
    NONE,
    FADE_BLACK,
    FADE_WHITE,
    FLASH_COLOR,
    PIXEL_DITHER,
    CROSSFADE,
    WARP_DISTORTION
}

enum class CinematicPose {
    IDLE,
    WALK,
    RUN,
    TURN,
    JUMP,
    FALL,
    TALK,
    GESTURE,
    ATTACK,
    DODGE,
    BLOCK,
    HURT,
    DEATH,
    GET_UP,
    INTERACT,
    PICK_UP,
    OPEN_DOOR,
    CAST,
    SPECIAL
}

enum class EmoteKind {
    NONE,
    EXCLAMATION,
    QUESTION,
    SWEAT,
    HEART,
    ANGER,
    ELLIPSIS,
    SPARKLE,
    MUSIC,
    SHOCK
}

sealed interface ActorTarget {
    data object Player : ActorTarget
    data class Npc(val npcId: String) : ActorTarget
    data class Enemy(val enemyId: String) : ActorTarget
    data class Temp(val tempId: String) : ActorTarget
}

data class CinematicActor(
    val id: String,
    val name: String,
    var x: Float,
    var y: Float,
    var facing: String = "DOWN",
    var pose: CinematicPose = CinematicPose.IDLE,
    var animTime: Float = 0f,
    var airborneZ: Float = 0f,
    var alpha: Float = 1f,
    var tintHex: String? = null,
    var scale: Float = 1f,
    val spriteRoleKey: String = "subaru",
    val targetHeight: Float = 48f,
    var emote: EmoteKind = EmoteKind.NONE,
    var emoteTimer: Float = 0f,
    var label: String? = null,
    var heldItemId: String? = null,
    var isGhost: Boolean = false,
    val patrolWaypoints: List<Pair<Float, Float>> = emptyList(),
    var currentWaypointIndex: Int = 0,
    var patrolSpeed: Float = 60f
)

data class CinematicProp(
    val id: String,
    val propType: String,
    var x: Float,
    var y: Float,
    var scale: Float = 1f,
    var alpha: Float = 1f,
    var rotationDeg: Float = 0f,
    var openProgress: Float = 0f, // e.g. sliding door 0..1
    var offsetX: Float = 0f,
    var offsetY: Float = 0f,
    var customLabel: String? = null
)

data class CinematicChoice(
    val id: String,
    val text: String,
    val setWorldFlag: String? = null,
    val memoryFlag: String? = null,
    val branchActions: List<CinematicAction> = emptyList()
)

sealed interface CinematicAction {
    data class SetMode(val mode: CinematicMode, val letterboxRatio: Float = 0.15f) : CinematicAction
    data class SetLetterbox(val visible: Boolean, val ratio: Float = 0.15f, val durationSec: Float = 0.4f) : CinematicAction
    data class SwitchMap(
        val mapId: String,
        val playerX: Float,
        val playerY: Float,
        val playerFacing: String = "DOWN",
        val gameHourOverride: Int? = null,
        val weatherOverride: String? = null
    ) : CinematicAction

    data class SpawnTempActor(val actor: CinematicActor) : CinematicAction
    data class RemoveTempActor(val tempId: String) : CinematicAction
    data class HideWorldNpc(val npcId: String, val hidden: Boolean) : CinematicAction
    data class HideWorldEnemy(val enemyId: String, val hidden: Boolean) : CinematicAction

    data class SpawnTempProp(val prop: CinematicProp) : CinematicAction
    data class RemoveTempProp(val propId: String) : CinematicAction
    data class AnimateProp(
        val propId: String,
        val targetOpenProgress: Float,
        val targetScale: Float = 1f,
        val targetAlpha: Float = 1f,
        val offsetX: Float = 0f,
        val offsetY: Float = 0f,
        val durationSec: Float = 0.5f
    ) : CinematicAction

    data class MoveActor(
        val target: ActorTarget,
        val toX: Float,
        val toY: Float,
        val speed: Float = 90f,
        val run: Boolean = false,
        val faceOnArrive: String? = null,
        val jumpArcHeight: Float = 0f
    ) : CinematicAction

    data class TeleportActor(val target: ActorTarget, val x: Float, val y: Float, val facing: String? = null) : CinematicAction
    data class FaceActor(val target: ActorTarget, val direction: String) : CinematicAction
    data class FaceToward(val target: ActorTarget, val lookAtTarget: ActorTarget) : CinematicAction
    data class PlayPose(val target: ActorTarget, val pose: CinematicPose, val durationSec: Float = 0.8f, val holdPose: Boolean = false) : CinematicAction
    data class ShowEmote(val target: ActorTarget, val emote: EmoteKind, val durationSec: Float = 1.5f) : CinematicAction

    data class Speak(
        val speakerName: String,
        val text: String,
        val speakerNpcId: String? = null,
        val isSubaru: Boolean = false,
        val emotion: String = "NORMAL",
        val accentColorHex: String = "#3B82F6",
        val portraitRoleKey: String? = null,
        val focusTarget: ActorTarget? = null,
        val zoom: Float = 1.35f,
        val sfxBurst: String? = null,
        val titleBanner: String? = null,
        val textSpeedCps: Float = 42f,
        val autoAdvanceSec: Float = 0f,
        val choices: List<CinematicChoice> = emptyList(),
        val waitForInput: Boolean = true
    ) : CinematicAction

    data class ScriptedCombat(
        val attacker: ActorTarget,
        val defender: ActorTarget,
        val effectKind: String = "SLASH",
        val effectColorHex: String = "#EF4444",
        val damageLabel: String = "150",
        val defenderReaction: CinematicPose = CinematicPose.HURT,
        val knockbackDist: Float = 24f,
        val shakeMag: Float = 6f,
        val hitStopSec: Float = 0.12f,
        val sfx: String = "HIT"
    ) : CinematicAction

    data class TriggerVfx(
        val kind: String,
        val x: Float,
        val y: Float,
        val colorHex: String = "#FFFFFF",
        val radius: Float = 48f,
        val lifeSec: Float = 0.6f
    ) : CinematicAction

    data class CameraMove(
        val x: Float,
        val y: Float,
        val zoom: Float = 1.35f,
        val offsetX: Float = 0f,
        val offsetY: Float = 0f,
        val durationSec: Float = 0.8f,
        val easing: CameraEasing = CameraEasing.EASE_IN_OUT
    ) : CinematicAction

    data class CameraFocus(
        val target: ActorTarget,
        val zoom: Float = 1.45f,
        val offsetX: Float = 0f,
        val offsetY: Float = 0f,
        val durationSec: Float = 0.7f,
        val easing: CameraEasing = CameraEasing.EASE_IN_OUT,
        val follow: Boolean = true
    ) : CinematicAction

    data class CameraWide(val durationSec: Float = 0.6f, val easing: CameraEasing = CameraEasing.EASE_OUT, val targetZoom: Float = 1.0f) : CinematicAction
    data class CameraShake(val durationSec: Float = 0.5f, val magnitude: Float = 8f) : CinematicAction
    data class CameraRelease(val durationSec: Float = 0.5f) : CinematicAction

    data class FadeOut(val durationSec: Float = 0.6f, val kind: TransitionKind = TransitionKind.FADE_BLACK, val colorHex: String = "#000000") : CinematicAction
    data class FadeIn(val durationSec: Float = 0.6f, val kind: TransitionKind = TransitionKind.FADE_BLACK, val colorHex: String = "#000000") : CinematicAction
    data class Flash(val colorHex: String = "#FFFFFF", val peakAlpha: Float = 0.9f, val durationSec: Float = 0.35f) : CinematicAction

    data class SetEnvironment(
        val tintHex: String? = null,
        val tintAlpha: Float = 0f,
        val timeHourOverride: Int? = null,
        val flickerStrength: Float = 0f,
        val vignetteExtra: Float = 0f,
        val moonlightGlow: Boolean = false,
        val durationSec: Float = 0.5f
    ) : CinematicAction

    data class PlaySfx(val sfxId: String) : CinematicAction
    data class PlayMusic(val themeId: String) : CinematicAction

    data class SetWorldFlag(val flagName: String) : CinematicAction
    data class SetMemoryFlag(val flagName: String) : CinematicAction
    data class ShowToast(val message: String) : CinematicAction
    data class EmitEvent(val eventName: String) : CinematicAction
    data class WaitForEvent(val eventName: String) : CinematicAction

    data class Wait(val seconds: Float) : CinematicAction
    data class Parallel(val actions: List<CinematicAction>) : CinematicAction
    data class Sequence(val actions: List<CinematicAction>) : CinematicAction
    data class Conditional(
        val flagName: String,
        val requireMemory: Boolean = false,
        val thenActions: List<CinematicAction>,
        val elseActions: List<CinematicAction> = emptyList()
    ) : CinematicAction

    data object RestorePlayerPose : CinematicAction
}

data class CinematicTimeline(
    val id: String,
    val title: String,
    val initialMode: CinematicMode = CinematicMode.WORLD,
    val steps: List<CinematicAction>,
    val onFinishToast: String? = null,
    val onFinishMemoryFlag: String? = null,
    val onFinishWorldFlag: String? = null,
    val onFinishChainAction: (() -> Unit)? = null,
    val restorePlayerTransformOnEnd: Boolean = true,
    val finalMapId: String? = null,
    val finalPlayerX: Float? = null,
    val finalPlayerY: Float? = null,
    val finalPlayerFacing: String? = null,
    val finalGameHour: Int? = null
)

@Immutable
data class CinematicHudSnapshot(
    val id: String,
    val title: String,
    val mode: CinematicMode,
    val stepIndex: Int,
    val totalSteps: Int,
    val letterboxProgress: Float,
    val letterboxHeightRatio: Float,
    val speaker: String?,
    val text: String?,
    val revealedChars: Int,
    val emotion: String,
    val speakerNpc: String?,
    val isSubaru: Boolean,
    val portraitRoleKey: String?,
    val accentColorHex: String,
    val sfxBurst: String?,
    val waitingForInput: Boolean,
    val choices: List<CinematicChoice>,
    val fastForward: Boolean,
    val textSpeedMultiplier: Float,
    val transitionKind: TransitionKind,
    val transitionAlpha: Float,
    val transitionColorHex: String,
    val flashColorHex: String,
    val flashAlpha: Float,
    val envTintHex: String?,
    val envTintAlpha: Float,
    val flickerAlpha: Float,
    val vignetteExtra: Float,
    val moonlightGlow: Boolean
)
