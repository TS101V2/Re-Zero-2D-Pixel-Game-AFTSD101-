package com.example.game.model

import androidx.compose.runtime.Immutable

@Immutable
data class InventoryItem(
    val id: String,
    val name: String,
    val description: String,
    val category: ItemCategory,
    val quantity: Int = 1,
    val isPersistentMemory: Boolean = false,
    val healHp: Int = 0,
    val healMp: Int = 0,
    val priceCopper: Int = 0
)

@Immutable
data class QuestState(
    val id: String,
    val title: String,
    val isMain: Boolean,
    val description: String,
    val objectiveText: String,
    val loopHint: String = "",
    val status: QuestStatus = QuestStatus.ACTIVE,
    val progress: Int = 0,
    val maxProgress: Int = 1
)

@Immutable
data class RelationshipState(
    val npcId: NpcId,
    val affinity: Int = 0,
    val metInCurrentLoop: Boolean = false,
    val rememberedFromPastLoop: Boolean = false,
    val note: String = ""
)

@Immutable
data class DialogueChoice(
    val id: String,
    val text: String,
    val nextNodeId: String? = null,
    val requiredFlag: String? = null,
    val requiredMemoryFlag: String? = null,
    val requiresLoopAtLeast: Int = 0,
    val affinityDelta: Int = 0,
    val setWorldFlag: String? = null,
    val setMemoryFlag: String? = null,
    val giveItemId: String? = null,
    val consumeItemId: String? = null,
    val triggerCombatEnemyId: String? = null,
    val triggerDeathReason: String? = null,
    val advanceQuestId: String? = null,
    val completeQuestId: String? = null,
    val startQuestId: String? = null,
    val healPlayerFull: Boolean = false,
    val openShopId: String? = null,
    val advanceTimeTo: Float? = null,
    val unlockCharacter: PlayableCharacterId? = null
)

@Immutable
data class DialogueLine(
    val speakerName: String,
    val speakerNpc: NpcId? = null,
    val isSubaruSpeaking: Boolean = false,
    val emotion: String = "Normal",
    val text: String
)

@Immutable
data class DialogueNode(
    val id: String,
    val lines: List<DialogueLine>,
    val choices: List<DialogueChoice> = emptyList(),
    val onFinishWorldFlag: String? = null,
    val onFinishMemoryFlag: String? = null,
    val onFinishTriggerDeath: String? = null,
    val onFinishStartQuest: String? = null,
    val onFinishCompleteQuest: String? = null,
    val onFinishUnlockCharacter: PlayableCharacterId? = null,
    val onFinishGiveItem: String? = null,
    val onFinishAdvanceTime: Float? = null,
    val onFinishWarpMap: MapId? = null
)

@Immutable
data class ActiveDialogueState(
    val currentNode: DialogueNode,
    val lineIndex: Int = 0,
    val revealedChars: Int = 0,
    val history: List<DialogueLine> = emptyList()
)

data class PlayerRuntime(
    var x: Float = 420f,
    var y: Float = 360f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var facing: Direction8 = Direction8.S,
    var animState: AnimState = AnimState.IDLE,
    var animTime: Float = 0f,
    var activeCharacter: PlayableCharacterId = PlayableCharacterId.SUBARU,
    var hp: Int = 100,
    var maxHp: Int = 100,
    var mp: Int = 40,
    var maxMp: Int = 40,
    var stamina: Float = 100f,
    var attackCooldown: Float = 0f,
    var attackAnimTimer: Float = 0f,
    var specialCooldown: Float = 0f,
    var dodgeTimer: Float = 0f,
    var dodgeCooldown: Float = 0f,
    var invulnTimer: Float = 0f,
    var isBlocking: Boolean = false,
    var hurtTimer: Float = 0f,
    var deadTimer: Float = 0f,
    var equippedWeaponBonus: Int = 0,
    var combatActionState: CombatActionState = CombatActionState.LOCOMOTION,
    var combatStateTimer: Float = 0f,
    var combatStateDuration: Float = 0f,
    var comboStep: Int = 0,
    var comboWindowTimer: Float = 0f,
    var comboQueued: Boolean = false,
    var activeHitFired: Boolean = false,
    var pendingAttackIsSpecial: Boolean = false,
    var knockbackX: Float = 0f,
    var knockbackY: Float = 0f
)

data class NpcScheduleSpot(
    val phase: TimePhase,
    val mapId: MapId,
    val x: Float,
    val y: Float,
    val facing: Direction8 = Direction8.S
)

data class NpcRuntime(
    val id: NpcId,
    var mapId: MapId,
    var x: Float,
    var y: Float,
    var homeX: Float,
    var homeY: Float,
    var facing: Direction8 = Direction8.S,
    var animTime: Float = 0f,
    var isMoving: Boolean = false,
    var patrolRadius: Float = 32f,
    var patrolPhase: Float = 0f,
    val schedules: List<NpcScheduleSpot> = emptyList()
)

data class EnemyRuntime(
    val id: String,
    val name: String,
    val archetype: EnemyArchetype,
    var mapId: MapId,
    var x: Float,
    var y: Float,
    var homeX: Float,
    var homeY: Float,
    var hp: Int,
    var maxHp: Int,
    var attackDamage: Int,
    var speed: Float,
    var facing: Direction8 = Direction8.S,
    var animTime: Float = 0f,
    var isHostile: Boolean = true,
    var defeated: Boolean = false,
    var aggroRange: Float = 210f,
    var attackRange: Float = 38f,
    var stateTimer: Float = 0f,
    var attackWindup: Float = 0f,
    var attackCooldown: Float = 0f,
    var hurtTimer: Float = 0f,
    var knockbackX: Float = 0f,
    var knockbackY: Float = 0f,
    var phase: Int = 1,
    var magicShieldCharges: Int = 0
)

data class WorldProp(
    val id: String,
    val type: PropType,
    val mapId: MapId,
    val x: Float,
    val y: Float,
    val label: String,
    val targetMap: MapId? = null,
    val targetX: Float = 0f,
    val targetY: Float = 0f,
    var opened: Boolean = false,
    val rewardItemId: String? = null,
    val rewardCoins: Int = 0,
    val infoText: String? = null,
    val angle: PropAngle = PropAngle.ISO_SW,
    val variant: Int = 0
)

data class CombatEffect(
    val id: Long,
    val kind: String, // "slash", "ice", "water", "wind", "yin", "spark", "text", "ring", "blood"
    var x: Float,
    var y: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val angle: Float = 0f,
    val radius: Float = 28f,
    val damage: Int = 0,
    val fromPlayer: Boolean = true,
    val isMagic: Boolean = false,
    val colorHex: Long = 0xFFFFFFFF,
    val label: String = "",
    var life: Float = 0.35f,
    val maxLife: Float = 0.35f,
    val hitIds: MutableSet<String> = mutableSetOf()
)

data class WeatherParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var size: Float,
    var alpha: Float,
    var life: Float
)

@Immutable
data class PersistentMemory(
    val loopCount: Int = 1,
    val totalDeaths: Int = 0,
    val knownNames: Set<String> = emptySet(),
    val discoveredLore: List<String> = emptyList(),
    val bossPatternsLearned: Set<String> = emptySet(),
    val permanentFlags: Set<String> = emptySet(),
    val unlockedCharacters: Set<PlayableCharacterId> = setOf(PlayableCharacterId.SUBARU),
    val pastLoopDeathCauses: List<String> = emptyList(),
    val unlockedMechanics: Set<String> = emptySet()
)

enum class CutsceneVisualKind {
    TRUCK_PANIC,
    TRUCK_IMPACT,
    COMIC_AFTER_HIT,
    PLAZA_ARRIVAL,
    ALLEY_RESCUE,
    MANOR_ARRIVAL,
    NAME_REVEAL
}

@Immutable
data class ComicPanelItem(
    val visualKind: CutsceneVisualKind,
    val sfxBurst: String = "",
    val borderHex: Long = 0xFFFFFFFF,
    val portraitNpc: NpcId? = null,
    val isSubaru: Boolean = false
)

@Immutable
data class CutsceneSlide(
    val title: String,
    val speaker: String,
    val caption: String,
    val visualKind: CutsceneVisualKind,
    val isComicPage: Boolean = false,
    val showFlashOnEnter: Boolean = false,
    val portraitNpc: NpcId? = null,
    val isSubaru: Boolean = false,
    val sfxBurst: String = "",
    val comicPanels: List<ComicPanelItem> = emptyList()
)

@Immutable
data class CutsceneSequence(
    val id: String,
    val slides: List<CutsceneSlide>,
    val slideIndex: Int = 0,
    val onFinishToast: String? = null,
    val onFinishMemoryFlag: String? = null
)

@Immutable
data class WorldSnapshot(
    val currentMapId: MapId = MapId.ROYAL_PLAZA,
    val checkpointMapId: MapId = MapId.ROYAL_PLAZA,
    val checkpointX: Float = 384f,
    val checkpointY: Float = 352f,
    val gameHour: Float = 9.5f,
    val weather: WeatherType = WeatherType.CLEAR,
    val copperCoins: Int = 0,
    val worldFlags: Set<String> = emptySet(),
    val inventory: List<InventoryItem> = emptyList(),
    val quests: List<QuestState> = emptyList(),
    val relationships: Map<NpcId, RelationshipState> = emptyMap(),
    val openedChestIds: Set<String> = emptySet(),
    val defeatedEnemyIds: Set<String> = emptySet()
)

@Immutable
data class GameSettings(
    val musicEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val musicVolume: Float = 0.65f,
    val sfxVolume: Float = 0.8f,
    val autoTargetAssist: Boolean = true,
    val showMiniHints: Boolean = true
)

@Immutable
data class HudUiState(
    val screen: ScreenRoute = ScreenRoute.MAIN_MENU,
    val mapId: MapId = MapId.ROYAL_PLAZA,
    val mapDisplayName: String = MapId.ROYAL_PLAZA.displayName,
    val activeCharacter: PlayableCharacterId = PlayableCharacterId.SUBARU,
    val unlockedCharacters: List<PlayableCharacterId> = listOf(PlayableCharacterId.SUBARU),
    val hp: Int = 100,
    val maxHp: Int = 100,
    val mp: Int = 40,
    val maxMp: Int = 40,
    val stamina: Float = 100f,
    val specialCooldownRatio: Float = 0f,
    val copperCoins: Int = 0,
    val loopCount: Int = 1,
    val totalDeaths: Int = 0,
    val gameHour: Float = 9.5f,
    val timePhase: TimePhase = TimePhase.MORNING,
    val weather: WeatherType = WeatherType.CLEAR,
    val interactionPrompt: String? = null,
    val activeQuestTitle: String = "",
    val activeQuestObjective: String = "",
    val bossName: String? = null,
    val bossHp: Int = 0,
    val bossMaxHp: Int = 0,
    val bossCoatActive: Boolean = false,
    val toastMessage: String? = null,
    val deathCause: String = "",
    val dialogue: ActiveDialogueState? = null,
    val activeCutscene: CutsceneSequence? = null,
    val openMenuTab: String? = null, // null, "INVENTORY", "QUESTS", "RELATIONS", "MAP", "SHOP", "PAUSE", "SAVES"
    val activeShopId: String? = null,
    val quests: List<QuestState> = emptyList(),
    val inventory: List<InventoryItem> = emptyList(),
    val relationships: List<RelationshipState> = emptyList(),
    val persistentMemory: PersistentMemory = PersistentMemory(),
    val worldFlags: Set<String> = emptySet(),
    val playerWorldX: Float = 384f,
    val playerWorldY: Float = 352f,
    val isBlocking: Boolean = false,
    val menuUnlocked: Boolean = false,
    val combatUnlocked: Boolean = false,
    val dodgeUnlocked: Boolean = false,
    val magicUnlocked: Boolean = false,
    val partySwitchUnlocked: Boolean = false,
    val emiliaNameKnown: Boolean = false
)
