package com.example.game.model

import androidx.compose.runtime.Immutable

enum class CinematicMode {
    /** Existing live gameplay world visible; wide environmental framing + animated letterbox bars. */
    WORLD,

    /** Dynamic camera zoom & speaker framing over live animated world sprites. */
    CHARACTER_FOCUS,

    /** Fade to/from black transitions, camera/scene staging while obscured, dramatic entrances & VFX. */
    TRANSITION
}

enum class CameraEase {
    LINEAR,
    EASE_IN_OUT,
    EASE_OUT_CUBIC,
    EASE_IN_CUBIC
}

sealed interface CinematicActorRef {
    data object Player : CinematicActorRef
    data class Npc(val npcId: NpcId) : CinematicActorRef
    data class Enemy(val enemyId: String) : CinematicActorRef
    data class Temp(val id: String) : CinematicActorRef
}

sealed interface CameraTarget {
    data class Point(val x: Float, val y: Float) : CameraTarget
    data class Actor(
        val actor: CinematicActorRef,
        val offsetX: Float = 0f,
        val offsetY: Float = -6f
    ) : CameraTarget
    data class Midpoint(
        val a: CinematicActorRef,
        val b: CinematicActorRef,
        val biasA: Float = 0.5f,
        val offsetY: Float = -4f
    ) : CameraTarget
}

data class TempCinematicActor(
    val id: String,
    val spriteKey: String,
    var x: Float,
    var y: Float,
    var facing: Direction8 = Direction8.S,
    var animState: AnimState = AnimState.IDLE,
    var animTime: Float = 0f,
    var tintHex: Long = 0xFFFFFFFFL,
    var alpha: Float = 1f,
    var scale: Float = 1f,
    var floating: Boolean = false,
    var emoteText: String? = null,
    var emoteTimer: Float = 0f
)

sealed interface CinematicStep {
    data class SetMode(val mode: CinematicMode) : CinematicStep
    data class SetLetterbox(val targetFraction: Float, val durationSec: Float = 0.4f) : CinematicStep
    data class Wait(val durationSec: Float) : CinematicStep
    data class Parallel(val steps: List<CinematicStep>) : CinematicStep

    data class PlaceActor(
        val actor: CinematicActorRef,
        val x: Float,
        val y: Float,
        val facing: Direction8? = null,
        val anim: AnimState? = null,
        val actorAnchor: CinematicActorRef? = null,
        val offsetX: Float = 0f,
        val offsetY: Float = 0f
    ) : CinematicStep

    data class MoveActor(
        val actor: CinematicActorRef,
        val toX: Float,
        val toY: Float,
        val speed: Float = 92f,
        val run: Boolean = false,
        val faceEnd: Direction8? = null,
        val timeoutSec: Float = 6.0f,
        val actorAnchor: CinematicActorRef? = null,
        val offsetX: Float = 0f,
        val offsetY: Float = 0f
    ) : CinematicStep

    data class FaceActor(
        val actor: CinematicActorRef,
        val facing: Direction8? = null,
        val towardsActor: CinematicActorRef? = null
    ) : CinematicStep

    data class PlayAnim(
        val actor: CinematicActorRef,
        val anim: AnimState,
        val holdSec: Float = 0.5f,
        val resetToIdle: Boolean = true
    ) : CinematicStep

    data class SetEmote(
        val actor: CinematicActorRef,
        val symbol: String,
        val durationSec: Float = 1.4f
    ) : CinematicStep

    data class SetActorAlpha(
        val actor: CinematicActorRef,
        val alpha: Float
    ) : CinematicStep

    data class SpawnTempActor(
        val id: String,
        val spriteKey: String,
        val x: Float,
        val y: Float,
        val facing: Direction8 = Direction8.S,
        val anim: AnimState = AnimState.IDLE,
        val tintHex: Long = 0xFFFFFFFFL,
        val alpha: Float = 1f,
        val scale: Float = 1f,
        val floating: Boolean = false,
        val actorAnchor: CinematicActorRef? = null,
        val offsetX: Float = 0f,
        val offsetY: Float = 0f
    ) : CinematicStep

    data class RemoveTempActor(val id: String) : CinematicStep

    data class SpawnTempProp(
        val id: String,
        val type: PropType,
        val x: Float,
        val y: Float,
        val label: String = "",
        val variant: Int = 0,
        val actorAnchor: CinematicActorRef? = null,
        val offsetX: Float = 0f,
        val offsetY: Float = 0f
    ) : CinematicStep

    data class RemoveTempProp(val id: String) : CinematicStep

    data class CameraMove(
        val toX: Float,
        val toY: Float,
        val durationSec: Float = 0.75f,
        val ease: CameraEase = CameraEase.EASE_IN_OUT
    ) : CinematicStep

    data class CameraZoom(
        val targetZoom: Float,
        val durationSec: Float = 0.55f,
        val ease: CameraEase = CameraEase.EASE_IN_OUT
    ) : CinematicStep

    data class CameraFocus(
        val target: CameraTarget,
        val zoom: Float = 1.24f,
        val durationSec: Float = 0.5f,
        val ease: CameraEase = CameraEase.EASE_IN_OUT,
        val keepFollowing: Boolean = false
    ) : CinematicStep

    data class CameraFollow(
        val target: CameraTarget,
        val smoothness: Float = 6.5f
    ) : CinematicStep

    data class CameraShake(
        val intensity: Float,
        val durationSec: Float
    ) : CinematicStep

    data class CameraReset(
        val durationSec: Float = 0.45f
    ) : CinematicStep

    data class FadeToBlack(
        val durationSec: Float = 0.45f,
        val colorHex: Long = 0xFF000000L
    ) : CinematicStep

    data class FadeFromBlack(
        val durationSec: Float = 0.45f
    ) : CinematicStep

    data class Flash(
        val colorHex: Long = 0xFFFFFFFFL,
        val durationSec: Float = 0.35f
    ) : CinematicStep

    data class ScreenTint(
        val colorHex: Long = 0L
    ) : CinematicStep

    data class SetEnvironment(
        val hour: Float? = null,
        val weather: WeatherType? = null,
        val moonlightBeam: Boolean? = null
    ) : CinematicStep

    data class Dialogue(
        val speaker: String,
        val text: String,
        val portraitNpc: NpcId? = null,
        val isSubaru: Boolean = false,
        val speakerActor: CinematicActorRef? = null,
        val autoFaceTarget: CinematicActorRef? = null,
        val focusZoom: Float? = null,
        val sfxTag: String = ""
    ) : CinematicStep

    data class TriggerVfx(
        val kind: String,
        val x: Float = 0f,
        val y: Float = 0f,
        val colorHex: Long = 0xFFFFFFFFL,
        val label: String = "",
        val radius: Float = 36f,
        val lifeSec: Float = 0.48f,
        val actorAnchor: CinematicActorRef? = null,
        val offsetY: Float = -14f
    ) : CinematicStep

    data class TriggerCombatAction(
        val attacker: CinematicActorRef,
        val target: CinematicActorRef? = null,
        val anim: AnimState = AnimState.ATTACK,
        val vfxKind: String = "slash",
        val colorHex: Long = 0xFFFFD86BL,
        val shakeMag: Float = 5.5f,
        val sfxTag: String = "hit",
        val targetReaction: AnimState? = AnimState.HURT
    ) : CinematicStep

    data class PlaySfx(val tag: String) : CinematicStep

    data class PlayMusic(val track: String) : CinematicStep

    data class WarpMap(
        val mapId: MapId,
        val playerX: Float,
        val playerY: Float,
        val facing: Direction8 = Direction8.S
    ) : CinematicStep

    data class SetPlayerState(
        val charId: PlayableCharacterId? = null,
        val anim: AnimState? = null
    ) : CinematicStep
}

@Immutable
data class CinematicSequence(
    val id: String,
    val title: String,
    val steps: List<CinematicStep>,
    val skipFinalSteps: List<CinematicStep> = emptyList(),
    val onFinishToast: String? = null,
    val onFinishMemoryFlag: String? = null,
    val onFinishWorldFlag: String? = null,
    val onFinishChainAction: String? = null
)

@Immutable
data class CinematicUiState(
    val sequenceId: String,
    val mode: CinematicMode = CinematicMode.WORLD,
    val title: String = "",
    val letterboxFraction: Float = 0.11f,
    val fadeAlpha: Float = 0f,
    val fadeColorHex: Long = 0xFF000000L,
    val flashAlpha: Float = 0f,
    val flashColorHex: Long = 0xFFFFFFFFL,
    val screenTintHex: Long = 0L,
    val speaker: String = "",
    val dialogueText: String = "",
    val revealedChars: Int = 0,
    val portraitNpc: NpcId? = null,
    val isSubaru: Boolean = false,
    val hasDialogue: Boolean = false,
    val waitingForTap: Boolean = false,
    val speedMultiplier: Int = 1,
    val stepIndex: Int = 0,
    val totalSteps: Int = 0
)
