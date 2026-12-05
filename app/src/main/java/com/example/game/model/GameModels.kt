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
    var maxStamina: Float = 100f,
    var guardMeter: Float = 100f,
    var maxGuardMeter: Float = 100f,
    var isGuardHeld: Boolean = false,
    var continuousGuardSec: Float = 0f,
    var parryWindowTimer: Float = 0f,
    var parryWindowUntilMs: Long = 0L,
    var riposteTimer: Float = 0f,
    var grabEscapeTimer: Float = 0f,
    var grabMashCount: Int = 0,
    var grabElapsedSec: Float = 0f,
    var grabbedByEnemyId: String? = null,
    var bleedTimer: Float = 0f,
    var bleedTickAccum: Float = 0f,
    var blindTimer: Float = 0f,
    var staminaFlashTimer: Float = 0f,
    var magicFlashTimer: Float = 0f,
    var attackCooldown: Float = 0f,
    var attackAnimTimer: Float = 0f,
    var specialCooldown: Float = 0f,
    var dodgeTimer: Float = 0f,
    var dodgeCooldown: Float = 0f,
    var guardCooldownTimer: Float = 0f,
    var potionCooldownTimer: Float = 0f,
    var invulnTimer: Float = 0f,
    var isBlocking: Boolean = false,
    var hurtTimer: Float = 0f,
    var deadTimer: Float = 0f,
    var equippedWeaponBonus: Int = 0,
    var equipped: MutableMap<EquipSlot, String> = mutableMapOf(EquipSlot.WEAPON to "fists_placeholder"),
    var combatActionState: CombatActionState = CombatActionState.LOCOMOTION,
    var combatStateTimer: Float = 0f,
    var combatStateDuration: Float = 0f,
    var activeMoveId: String? = null,
    var lastAttackId: String = "",
    var queuedInput: PlayerCombatInput? = null,
    var comboStep: Int = 0,
    var comboWindowTimer: Float = 0f,
    var comboQueued: Boolean = false,
    var comboCount: Int = 0,
    var comboDamage: Int = 0,
    var comboTimerSec: Float = 0f,
    var comboTimerUntilMs: Long = 0L,
    var activeHitFired: Boolean = false,
    var activeHitCancelled: Boolean = false,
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
    var patrolPauseTimer: Float = 0f,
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
    var isMoving: Boolean = false,
    var isSprinting: Boolean = false,
    var isHostile: Boolean = true,
    var defeated: Boolean = false,
    var aggroRange: Float = 210f,
    var attackRange: Float = 38f,
    var stateTimer: Float = 0f,
    var attackWindup: Float = 0f,
    var attackWindupMax: Float = 0.45f,
    var attackCooldown: Float = 0f,
    var hurtTimer: Float = 0f,
    var staggerTimer: Float = 0f,
    var airborneZ: Float = 0f,
    var airborneVz: Float = 0f,
    var knockbackX: Float = 0f,
    var knockbackY: Float = 0f,
    var phase: Int = 1,
    var magicShieldCharges: Int = 0,
    // Phase 2 Adaptive AI runtime state
    var aiSeed: Int = 1,
    var intent: EnemyIntent = EnemyIntent.IDLE,
    var currentMoveId: String = "",
    var currentAttackClass: AttackClass = AttackClass.NORMAL,
    var currentAttackParryable: Boolean = true,
    var telegraphLevel: TelegraphLevel = TelegraphLevel.NONE,
    var pounceTargetX: Float = 0f,
    var pounceTargetY: Float = 0f,
    var hasPounceShadow: Boolean = false,
    var timeSinceDamaged: Float = 0f,
    var fleeChaseTimer: Float = 0f,
    var dodgeReadCooldown: Float = 0f,
    var dodgeReadUsedThisSwing: Boolean = false,
    var gapCloserCooldown: Float = 0f,
    var usedBottleSmash: Boolean = false,
    var howlBuffTimer: Float = 0f,
    var windedTimer: Float = 0f,
    var woundCount: Int = 0,
    var chainRemaining: Int = 0,
    var chainPendingMove: String = "",
    var feintDelayed: Boolean = false,
    var tauntText: String? = null,
    var tauntTimer: Float = 0f,
    var tintHex: Long = 0L,
    var lastMoveName: String = "Strike",
    var moveUsageMemory: MutableMap<String, Int> = mutableMapOf()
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
    val variant: Int = 0,
    val shopId: String? = null
)

data class CombatEffect(
    val id: Long,
    val kind: String, // "slash", "ice", "water", "wind", "yin", "spark", "dust", "text", "ring", "kukri", "shockwave"
    var x: Float,
    var y: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val angle: Float = 0f,
    val radius: Float = 28f,
    val damage: Int = 0,
    val fromPlayer: Boolean = true,
    val isMagic: Boolean = false,
    val isCrit: Boolean = false,
    val moveId: String = "",
    val moveEffects: Set<MoveEffect> = emptySet(),
    val attackClass: AttackClass = AttackClass.NORMAL,
    val parryable: Boolean = true,
    val sourceLabel: String = "",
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

/** Shop item entry reflecting dynamic time/loop stock & haggle/deal indicators (Phase 5). */
@Immutable
data class ShopStockEntry(
    val item: InventoryItem,
    val effectivePrice: Int,
    val isGoodDeal: Boolean = false,
    val tag: String = ""
)

/** Result of a buy/sell/haggle action for HUD feedback popups. */
@Immutable
data class TradeResult(
    val success: Boolean,
    val message: String,
    val coinDelta: Int = 0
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
    val unlockedMechanics: Set<String> = emptySet(),
    // Phase 2 & 4 persistent Return-by-Death knowledge progression
    val bestiaryUnlocked: Set<String> = emptySet(),
    val skillPoints: Map<String, Int> = emptyMap(), // PlayableCharacterId.name -> SP
    val unlockedSkills: Set<String> = emptySet(),
    val boundSpells: Map<String, String> = emptyMap(), // PlayableCharacterId.name -> spellId
    val totalKillsByChar: Map<String, Int> = emptyMap(),
    val pendingSkillPoints: Int = 0,
    val deathSpClaimedArchetypes: Set<String> = emptySet(), // reset each loop
    val elsaKukriDropped: Boolean = false
)

enum class CutsceneVisualKind {
    KONBINI_SHOP,
    KONBINI_FORESHADOW,
    KONBINI_WARP,
    TRUCK_PANIC,
    TRUCK_IMPACT,
    COMIC_AFTER_HIT,
    PLAZA_ARRIVAL,
    THUGS_SURROUND,
    SUBARU_BEATEN,
    EMILIA_RESCUE,
    LOOT_HOUSE_APPROACH,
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
    val onFinishMemoryFlag: String? = null,
    val onFinishWorldFlag: String? = null,
    val onFinishChainAction: String? = null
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
    val defeatedEnemyIds: Set<String> = emptySet(),
    val equipped: Map<String, String> = emptyMap() // EquipSlot.name -> itemId
)

@Immutable
data class GameSettings(
    val musicEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val musicVolume: Float = 0.65f,
    val sfxVolume: Float = 0.8f,
    val autoTargetAssist: Boolean = true,
    val showMiniHints: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val leftHandedMode: Boolean = false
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
    val maxStamina: Float = 100f,
    val staminaRatio: Float = 1f,
    val guardRatio: Float = 1f,
    val staminaLowFlash: Boolean = false,
    val magicLowFlash: Boolean = false,
    val isGrabbed: Boolean = false,
    val grabEscapeRatio: Float = 0f,
    val riposteActive: Boolean = false,
    val comboCount: Int = 0,
    val comboDamage: Int = 0,
    val comboGrade: ComboGrade = ComboGrade.D,
    val activeMoveLabel: String = "",
    val magicLocked: Boolean = true,
    val magicSpellLabel: String = "LOCKED",
    val specialCooldownRatio: Float = 0f,
    val guardCooldownSec: Float = 0f,
    val guardCooldownMax: Float = 1.15f,
    val potionCooldownSec: Float = 0f,
    val potionCooldownMax: Float = 8.50f,
    val copperCoins: Int = 0,
    val loopCount: Int = 1,
    val totalDeaths: Int = 0,
    val currentArc: Int = 1,
    val gameHour: Float = 9.5f,
    val timePhase: TimePhase = TimePhase.MORNING,
    val weather: WeatherType = WeatherType.CLEAR,
    val interactionPrompt: String? = null,
    val encounterHint: String? = null,
    val activeQuestTitle: String = "",
    val activeQuestObjective: String = "",
    val bossName: String? = null,
    val bossHp: Int = 0,
    val bossMaxHp: Int = 0,
    val bossPhase: Int = 1,
    val bossCoatActive: Boolean = false,
    val bossWinded: Boolean = false,
    val toastMessage: String? = null,
    val tradePopup: String? = null,
    val deathCause: String = "",
    val lastRbdLabel: String = "",
    val dialogue: ActiveDialogueState? = null,
    val activeCutscene: CutsceneSequence? = null,
    val openMenuTab: String? = null, // INVENTORY, EQUIP, SKILLS, QUESTS, BESTIARY, RELATIONS, MAP, SHOP, SAVES, PAUSE
    val activeShopId: String? = null,
    val shopStock: List<ShopStockEntry> = emptyList(),
    val shopCanSell: Boolean = false,
    val shopRateLabel: String = "100%",
    val shopHaggleAvailable: Boolean = false,
    val shopHaggleNote: String? = null,
    val shopApothecaryDrained: Boolean = false,
    val equipped: Map<EquipSlot, String> = mapOf(EquipSlot.WEAPON to "fists_placeholder"),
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
    val emiliaNameKnown: Boolean = false,
    val storyStep: Int = 0,
    val storyStepTotal: Int = 13,
    val storyChapterLabel: String = "CH.1",
    val waypointMapId: MapId? = null,
    val waypointX: Float = 0f,
    val waypointY: Float = 0f,
    val waypointLabel: String = "",
    val waypointNpcId: NpcId? = null,
    val waypointPortalId: String? = null,
    val waypointCrossMapHint: String? = null
)
