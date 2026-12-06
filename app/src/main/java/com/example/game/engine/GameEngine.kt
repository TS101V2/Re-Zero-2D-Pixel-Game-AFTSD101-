package com.example.game.engine

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.data.BestiaryRepository
import com.example.game.data.FullSavePayload
import com.example.game.data.ImportValidationResult
import com.example.game.data.NarrativeDatabase
import com.example.game.data.SaveBackupEntity
import com.example.game.data.SaveRepository
import com.example.game.data.SaveSlotEntity
import com.example.game.data.SkillTreeCatalog
import com.example.game.graphics.WorldMaps
import com.example.game.model.ActiveDialogueState
import com.example.game.model.AnimState
import com.example.game.model.CombatActionState
import com.example.game.model.CombatEffect
import com.example.game.model.ComboGrade
import com.example.game.model.DialogueChoice
import com.example.game.model.DialogueNode
import com.example.game.model.Direction8
import com.example.game.model.EnemyArchetype
import com.example.game.model.EnemyRuntime
import com.example.game.model.EquipSlot
import com.example.game.model.EquipmentCatalog
import com.example.game.model.GameSettings
import com.example.game.model.HudUiState
import com.example.game.model.InventoryItem
import com.example.game.model.ItemCategory
import com.example.game.model.MapId
import com.example.game.model.NpcId
import com.example.game.model.NpcRuntime
import com.example.game.model.PersistentMemory
import com.example.game.model.PlayableCharacterId
import com.example.game.model.PlayerCombatInput
import com.example.game.model.PlayerRuntime
import com.example.game.model.PropType
import com.example.game.model.QuestState
import com.example.game.model.QuestStatus
import com.example.game.model.RelationshipState
import com.example.game.model.ScreenRoute
import com.example.game.model.ShopStockEntry
import com.example.game.model.TimePhase
import com.example.game.model.TradeResult
import com.example.game.model.WeatherParticle
import com.example.game.model.WeatherType
import com.example.game.model.WorldProp
import com.example.game.model.WorldSnapshot
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

class GameEngine(application: Application) : AndroidViewModel(application) {

    private val repository = SaveRepository(application)
    val audio = AudioEngine()
    val musicManager = MusicManager(application)

    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = application.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            application.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    val saveSlots: StateFlow<List<SaveSlotEntity>> = repository.saveSlots
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val saveBackups: StateFlow<List<SaveBackupEntity>> = repository.saveBackups
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<GameSettings> = repository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GameSettings())

    private val _hudState = MutableStateFlow(HudUiState())
    val hudState: StateFlow<HudUiState> = _hudState.asStateFlow()

    // Live simulation frame tick counter for Compose Canvas redraw
    private val _frameTick = MutableStateFlow(0L)
    val frameTick: StateFlow<Long> = _frameTick.asStateFlow()

    // Thread-safe simulation state (read by Canvas renderer at 60fps)
    val player = PlayerRuntime(x = 512f, y = 448f)
    var currentMapId: MapId = MapId.ROYAL_PLAZA
    val npcs: CopyOnWriteArrayList<NpcRuntime> = CopyOnWriteArrayList()
    val enemies: CopyOnWriteArrayList<EnemyRuntime> = CopyOnWriteArrayList()
    val props: CopyOnWriteArrayList<WorldProp> = CopyOnWriteArrayList()
    val effects: CopyOnWriteArrayList<CombatEffect> = CopyOnWriteArrayList()
    val weatherParticles: CopyOnWriteArrayList<WeatherParticle> = CopyOnWriteArrayList()
    val cityLifeController = CityLifeController()

    var screenShakeTimer: Float = 0f
    var screenShakeMag: Float = 0f
    var hitStopTimer: Float = 0f
    var worldAnimTime: Float = 0f

    // Input state
    var joyX: Float = 0f
    var joyY: Float = 0f
    var keyMoveX: Float = 0f
    var keyMoveY: Float = 0f
    var isSprinting: Boolean = false

    private var memory = PersistentMemory()
    private var worldFlags = mutableSetOf<String>()
    private var inventory = mutableListOf<InventoryItem>()
    private var quests = mutableListOf<QuestState>()
    private var relationships = mutableMapOf<NpcId, RelationshipState>()
    private var copperCoins: Int = 25
    private var gameHour: Float = 9.5f
    private var weather: WeatherType = WeatherType.CLEAR
    private var checkpointMapId: MapId = MapId.ROYAL_PLAZA
    private var checkpointX: Float = 512f
    private var checkpointY: Float = 448f
    private var playTimeSeconds: Long = 0L
    private var playSecondAccum: Float = 0f
    private var effectSeq: Long = 1L
    private var toastTimer: Float = 0f
    private var tradePopupTimer: Float = 0f
    private var stepAudioTimer: Float = 0f
    private var heartbeatTimer: Float = 0f
    private var passiveRegenTimer: Float = 0f
    private var magicFlashTimer: Float = 0f
    private var dialogueCharAccum: Float = 0f
    private var activeMusicTheme: String = ""
    private var hasAnySaveCache: Boolean = false
    private var alleyFightTimer: Float = 0f

    // Per-loop merchant haggle state: shopId -> multiplier delta (-0.15 success, +0.05 fail)
    private val haggleDeltaByShop = mutableMapOf<String, Float>()
    private val haggleNoteByShop = mutableMapOf<String, String>()

    val cinematicDirector = CinematicDirector()
    private val cinematicHost = object : CinematicDirector.Host {
        override val player: PlayerRuntime get() = this@GameEngine.player
        override val npcs: List<NpcRuntime> get() = this@GameEngine.npcs
        override val enemies: List<EnemyRuntime> get() = this@GameEngine.enemies
        override var currentMapId: MapId
            get() = this@GameEngine.currentMapId
            set(value) { this@GameEngine.currentMapId = value }

        override fun warpImmediate(mapId: MapId, x: Float, y: Float, facing: Direction8) {
            this@GameEngine.currentMapId = mapId
            this@GameEngine.player.x = x
            this@GameEngine.player.y = y
            this@GameEngine.player.facing = facing
            this@GameEngine.player.vx = 0f
            this@GameEngine.player.vy = 0f
            this@GameEngine.effects.clear()
            this@GameEngine.seedWeatherParticles()
            this@GameEngine.syncMusicTheme()
        }

        override fun spawnVfx(
            kind: String,
            x: Float,
            y: Float,
            colorHex: Long,
            label: String,
            radius: Float,
            lifeSec: Float
        ) {
            spawnEffect(
                kind = kind,
                x = x,
                y = y,
                colorHex = colorHex,
                label = label,
                radius = radius,
                life = lifeSec
            )
        }

        override fun playSfx(tag: String) {
            audio.playSfx(tag)
        }

        override fun playMusic(track: String) {
            switchMusicTheme(track)
        }

        override fun setEnvironmentWeather(weather: WeatherType) {
            this@GameEngine.weather = weather
            seedWeatherParticles()
        }

        override fun triggerScreenShake(intensity: Float, durationSec: Float) {
            screenShakeTimer = maxOf(screenShakeTimer, durationSec)
            screenShakeMag = maxOf(screenShakeMag, intensity)
        }

        override fun switchPlayerCharacter(charId: PlayableCharacterId) {
            applyCharacterStats(charId, restoreFull = false)
        }

        override fun onSequenceCompleted(sequence: com.example.game.model.CinematicSequence) {
            completeCutscene(sequence)
        }
    }
    val combatController: CombatController = CombatController(
        onPlaySfx = { audio.playSfx(it) },
        onShowToast = { showToast(it) },
        onScreenShake = { dur, mag ->
            screenShakeTimer = dur
            screenShakeMag = mag
        },
        onHitStop = { hitStopTimer = it },
        onHaptic = { ms -> vibrateMs(ms) },
        onSpawnEffect = { ef -> effects.add(ef) },
        onLearnBossPattern = { pat ->
            memory = memory.copy(bossPatternsLearned = memory.bossPatternsLearned + pat)
        },
        onEnemyDefeated = { enemy -> onEnemyDefeated(enemy) },
        onElsaReinhardFinale = { enemy ->
            enemy.defeated = true
            awardSkillPoints(player.activeCharacter, GameBalance.SP_BOSS_CLEAR, "Boss survived!")
            if (!memory.elsaKukriDropped) {
                memory = memory.copy(elsaKukriDropped = true)
                addItem("thief_kukri", 1)
                showToast("Obtained Bowel Hunter's Kukri!")
            }
            triggerCanonicalReinhardVictory()
        },
        onPlayerFatalBlow = { sourceDesc, attackerArch ->
            if (isLoop1ScriptedAlleyFight()) {
                triggerLoop1AlleyBeaten()
            } else {
                if (attackerArch != null) {
                    recordDeathKnowledge(attackerArch)
                }
                player.deadTimer = 0.45f
                screenShakeTimer = 0.45f
                screenShakeMag = 10f
                audio.playSfx("heartbeat_low")
                vibrateMs(GameBalance.HAPTIC_PARRY_MS)
                _hudState.value = _hudState.value.copy(deathCause = sourceDesc)
            }
        }
    )

    init {
        com.example.game.graphics.PixelArtSprites.init(application.resources)
        viewModelScope.launch {
            settings.collect { s ->
                audio.musicEnabled = s.musicEnabled
                audio.sfxEnabled = s.sfxEnabled
                audio.ambientEnabled = s.ambientEnabled
                audio.musicVolume = s.musicVolume
                audio.sfxVolume = s.sfxVolume
                audio.ambientVolume = s.ambientVolume
                musicManager.updateSettings(s.musicEnabled, s.musicVolume)
                audio.externalMusicActive = musicManager.isPlayingBundledTrack()
            }
        }
        viewModelScope.launch {
            saveSlots.collect { slots ->
                hasAnySaveCache = slots.isNotEmpty()
            }
        }
        audio.menuFadeGain = 0f
        musicManager.setFadeMultiplier(0f)
        startGameLoop()
    }

    private fun vibrateMs(durationMs: Long) {
        if (!settings.value.hapticsEnabled) return
        val v = vibrator ?: return
        runCatching {
            if (!v.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(durationMs.coerceIn(5L, 120L), VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(durationMs.coerceIn(5L, 120L))
            }
        }
    }

    private fun switchMusicTheme(theme: String) {
        if (activeMusicTheme == theme && (musicManager.isPlayingBundledTrack() || !audio.externalMusicActive)) {
            return
        }
        activeMusicTheme = theme
        val bundledPlaying = musicManager.playTheme(theme)
        audio.externalMusicActive = bundledPlaying
        audio.startMusic(theme)
    }

    private fun syncAmbientTheme() {
        when (_hudState.value.screen) {
            ScreenRoute.BOOTUP -> {
                if (audio.menuFadeGain > 0.01f) {
                    audio.startAmbient("wind_night")
                } else {
                    audio.startAmbient("silence")
                }
            }
            ScreenRoute.MAIN_MENU, ScreenRoute.RETURN_BY_DEATH -> audio.startAmbient("wind_night")
            ScreenRoute.PLAYING -> {
                val map = WorldMaps.getMap(currentMapId)
                val phase = TimePhase.fromHour(cinematicDirector.hourOverride ?: gameHour)
                when {
                    map.isInterior -> audio.startAmbient("silence")
                    phase == TimePhase.NIGHT -> audio.startAmbient("wind_night")
                    else -> audio.startAmbient("plaza_breeze")
                }
            }
        }
    }

    fun triggerBootupSfx(tag: String) {
        audio.playSfx(tag)
    }

    fun updateBootupAudioFade(fraction: Float) {
        val f = fraction.coerceIn(0f, 1f)
        audio.menuFadeGain = f
        musicManager.setFadeMultiplier(f)
        if (f > 0.01f && _hudState.value.screen == ScreenRoute.BOOTUP) {
            if (activeMusicTheme != "menu") {
                switchMusicTheme("menu")
            }
            audio.startAmbient("wind_night")
        }
    }

    fun completeBootupCinematic() {
        audio.menuFadeGain = 1f
        musicManager.setFadeMultiplier(1f)
        _hudState.value = _hudState.value.copy(screen = ScreenRoute.MAIN_MENU)
        syncMusicTheme()
    }

    private fun syncMusicTheme() {
        val screen = _hudState.value.screen
        when (screen) {
            ScreenRoute.BOOTUP -> Unit
            ScreenRoute.MAIN_MENU -> {
                audio.menuFadeGain = 1f
                musicManager.setFadeMultiplier(1f)
                switchMusicTheme("menu")
            }
            ScreenRoute.RETURN_BY_DEATH -> {
                audio.menuFadeGain = 1f
                musicManager.setFadeMultiplier(1f)
                switchMusicTheme("rbd")
            }
            ScreenRoute.PLAYING -> {
                audio.menuFadeGain = 1f
                musicManager.setFadeMultiplier(1f)
                val liveElsa = enemies.firstOrNull {
                    it.mapId == currentMapId && !it.defeated && it.archetype == EnemyArchetype.ELSA_BOSS
                }
                if (liveElsa != null) {
                    audio.bossPhase = liveElsa.phase.coerceIn(1, 3)
                    switchMusicTheme("boss")
                } else {
                    audio.bossPhase = 1
                    switchMusicTheme(currentMapId.ambientTheme)
                }
            }
        }
        syncAmbientTheme()
    }

    fun hasSavedGame(): Boolean = hasAnySaveCache

    private fun currentArc(): Int =
        if ("epilogue_completed" in memory.permanentFlags) 2 else 1

    private fun isEmiliaNameKnown(): Boolean =
        "emilia_name_known" in memory.permanentFlags || "epilogue_completed" in memory.permanentFlags

    private fun unlockMechanics(keys: Set<String>, toast: String? = null) {
        val added = keys - memory.unlockedMechanics
        if (added.isNotEmpty()) {
            memory = memory.copy(unlockedMechanics = memory.unlockedMechanics + keys)
            if (toast != null) showToast(toast)
            syncHud()
        }
    }

    private fun refreshSkillAndEquipModifiers(restoreVitals: Boolean = false) {
        val mods = SkillTreeCatalog.computeModifiers(memory.unlockedSkills)
        combatController.skillModifiers = mods
        val eqStats = EquipmentCatalog.computeStats(player.activeCharacter, player.equipped)
        player.equippedWeaponBonus = eqStats.atkBonus

        val baseHp = player.activeCharacter.maxHp
        val baseMp = player.activeCharacter.maxMp + eqStats.mpBonus
        val hpRatio = if (player.maxHp > 0) player.hp.toFloat() / player.maxHp else 1f
        val mpRatio = if (player.maxMp > 0) player.mp.toFloat() / player.maxMp else 1f
        player.maxHp = baseHp
        player.maxMp = baseMp
        player.maxStamina = GameBalance.BASE_MAX_STAMINA * mods.maxStaminaMult
        player.maxGuardMeter = GameBalance.BASE_MAX_GUARD_METER * mods.maxGuardMult
        if (restoreVitals) {
            player.hp = player.maxHp
            player.mp = player.maxMp
            player.stamina = player.maxStamina
            player.guardMeter = player.maxGuardMeter
        } else {
            player.hp = (player.maxHp * hpRatio).toInt().coerceIn(1, player.maxHp)
            player.mp = (player.maxMp * mpRatio).toInt().coerceIn(0, player.maxMp)
            player.stamina = player.stamina.coerceIn(0f, player.maxStamina)
            player.guardMeter = player.guardMeter.coerceIn(0f, player.maxGuardMeter)
        }
    }

    private fun awardSkillPoints(charId: PlayableCharacterId, amount: Int, reason: String? = null) {
        if (amount <= 0) return
        val cur = memory.skillPoints[charId.name] ?: 0
        val updated = memory.skillPoints.toMutableMap().apply { put(charId.name, cur + amount) }
        memory = memory.copy(skillPoints = updated)
        audio.playSfx("skill_unlock")
        if (reason != null) {
            showToast("+$amount SP (${charId.effectiveDisplayName(isEmiliaNameKnown())}): $reason")
        }
    }

    private fun recordDeathKnowledge(arch: EnemyArchetype) {
        val newlyDiscovered = arch.name !in memory.bestiaryUnlocked
        val bestiary = memory.bestiaryUnlocked + arch.name
        val claimed = memory.deathSpClaimedArchetypes
        var pendingAdd = 0
        val nextSp = memory.skillPoints.toMutableMap()
        if (arch.name !in claimed) {
            val key = player.activeCharacter.name
            nextSp[key] = (nextSp[key] ?: 0) + GameBalance.SP_FIRST_DEATH_ARCHETYPE
            pendingAdd = GameBalance.SP_FIRST_DEATH_ARCHETYPE
        }
        memory = memory.copy(
            bestiaryUnlocked = bestiary,
            skillPoints = nextSp,
            pendingSkillPoints = memory.pendingSkillPoints + pendingAdd,
            deathSpClaimedArchetypes = claimed + arch.name
        )
        if (newlyDiscovered) {
            val title = BestiaryRepository.getDossier(arch)?.title ?: arch.name
            showToast("Bestiary updated: $title (+${pendingAdd} SP)")
        }
    }

    fun startNewGame() {
        memory = PersistentMemory(
            unlockedMechanics = emptySet(),
            skillPoints = mapOf(PlayableCharacterId.SUBARU.name to 1)
        )
        playTimeSeconds = 0L
        haggleDeltaByShop.clear()
        haggleNoteByShop.clear()
        player.equipped.clear()
        player.equipped[EquipSlot.WEAPON] = "fists_placeholder"
        initWorldForLoop(loop = 1, isReset = false)
        val intro = startCinematic(CutsceneManager.buildIntroKonbiniCutscene())
        _hudState.value = _hudState.value.copy(
            screen = ScreenRoute.PLAYING,
            activeCinematic = intro
        )
        syncMusicTheme()
    }

    private fun startCinematic(seq: com.example.game.model.CinematicSequence): com.example.game.model.CinematicUiState? {
        joyX = 0f; joyY = 0f; keyMoveX = 0f; keyMoveY = 0f
        effects.clear()
        screenShakeTimer = 0f
        screenShakeMag = 0f
        cinematicDirector.start(seq, cinematicHost)
        return cinematicDirector.buildUiState()
    }

    fun advanceCutscene() {
        if (cinematicDirector.advance()) {
            audio.playSfx("ui_confirm")
            _hudState.value = _hudState.value.copy(activeCinematic = cinematicDirector.buildUiState())
        }
    }

    fun toggleCinematicSpeed() {
        cinematicDirector.toggleSpeed()
        audio.playSfx("ui_move")
        _hudState.value = _hudState.value.copy(activeCinematic = cinematicDirector.buildUiState())
    }

    fun skipCutscene() {
        audio.playSfx("ui_move")
        cinematicDirector.skip()
    }

    private fun completeCutscene(seq: com.example.game.model.CinematicSequence) {
        seq.onFinishWorldFlag?.let { flag ->
            worldFlags.add(flag)
        }
        seq.onFinishMemoryFlag?.let { flag ->
            memory = memory.copy(permanentFlags = memory.permanentFlags + flag)
        }
        _hudState.value = _hudState.value.copy(activeCinematic = null)
        if (seq.onFinishMemoryFlag == "emilia_name_known") {
            quests = NarrativeDatabase.initialQuests(memory.loopCount, memory).toMutableList()
            relationships = NarrativeDatabase.initialRelationships(memory).toMutableMap()
        }

        when (seq.onFinishChainAction) {
            "OPEN_ALLEY_NEGOTIATE" -> {
                worldFlags.addAll(listOf("story_step_1", "story_step_2"))
                openDialogue(NarrativeDatabase.buildAlleySurroundDialogue())
            }
            "PLAY_EMILIA_RESCUE" -> {
                worldFlags.add("story_step_5")
                memory = memory.copy(permanentFlags = memory.permanentFlags + "alley_rescue_cutscene_seen")
                val rescue = startCinematic(CutsceneManager.buildAlleyRescueCutscene(isEmiliaNameKnown()))
                _hudState.value = _hudState.value.copy(activeCinematic = rescue)
            }
            "SPAWN_EMILIA_ALLEY" -> {
                worldFlags.add("story_step_6")
                // Scatter Ton, Chin & Kan out of the alley after Puck's ice burst
                enemies.forEach { e ->
                    if (e.id in setOf("thug_ton", "thug_chin", "thug_kan")) {
                        e.defeated = true
                    }
                }
                updateQuestProgress("side_alley_brawl", 3, 3, "Ice magic scattered the alley thugs!")
                // Position Emilia & Puck beside Subaru on walkable cobblestones in Back Alley
                val map = WorldMaps.getMap(MapId.BACK_ALLEY)
                val candPositions = listOf(
                    (player.x + 42f) to player.y,
                    (player.x - 42f) to player.y,
                    player.x to (player.y - 38f),
                    480f to 288f
                )
                val (ex, ey) = candPositions.firstOrNull { (cx, cy) -> !map.isSolidAtWorld(cx, cy) } ?: (480f to 288f)
                npcs.firstOrNull { it.id == NpcId.EMILIA }?.apply {
                    mapId = MapId.BACK_ALLEY
                    x = ex; y = ey; homeX = ex; homeY = ey
                    facing = Direction8.fromVector(player.x - ex, player.y - ey, Direction8.W)
                    isMoving = false
                }
                npcs.firstOrNull { it.id == NpcId.PUCK }?.apply {
                    mapId = MapId.BACK_ALLEY
                    x = ex + 24f; y = ey - 14f; homeX = ex + 24f; homeY = ey - 14f
                    facing = Direction8.W
                    isMoving = false
                }
                player.hp = player.maxHp
                player.mp = player.maxMp
                player.stamina = player.maxStamina
                combatController.resetPlayerCombatState(player)
                spawnEffect("ice", ex, ey, colorHex = 0xFF7BE3FF, radius = 48f, life = 0.7f)
                audio.playSfx("heal")
                unlockMechanics(setOf("MENU", "COMBAT", "DODGE", "MAGIC", "PARTY"))
            }
            "ENTER_LOOT_CELLAR" -> {
                worldFlags.add("loot_house_cutscene_seen")
                warpToMap(MapId.LOOT_CELLAR, 320f, 428f)
                return
            }
            "OPEN_ALLEY_SOLO_DIALOGUE" -> {
                openDialogue(NarrativeDatabase.buildAlleySoloVictoryDialogue(isEmiliaNameKnown()))
            }
            "OPEN_LOOP1_ELSA_MIRACLE_DIALOGUE" -> {
                openDialogue(NarrativeDatabase.buildLoop1CellarMiracleDialogue(memory.totalDeaths == 0))
            }
            "OPEN_LOOP2_ELSA_MIRACLE_DIALOGUE" -> {
                openDialogue(NarrativeDatabase.buildLoop2AmbushSurvivalDialogue())
            }
            "OPEN_ELSA_SOLO_MIRACLE_DIALOGUE" -> {
                openDialogue(NarrativeDatabase.buildElsaSoloNoReinhardDialogue(memory.loopCount))
            }
            "OPEN_LOOP1_ROM_DILEMMA" -> {
                openDialogue(NarrativeDatabase.buildDialogueForNpc(NpcId.ROM, 1, worldFlags, memory, false))
            }
            "OPEN_LOOP2_AMBUSH_DILEMMA" -> {
                NarrativeDatabase.getFollowUpNode("elsa_loop2_ambush", 2)?.let { openDialogue(it) }
            }
            "OPEN_LOOP3_ALLEY_DILEMMA" -> {
                openDialogue(NarrativeDatabase.buildLoop3AlleyAmbushDialogue())
            }
            "OPEN_ELSA_LOOP4_INTRO" -> {
                openDialogue(NarrativeDatabase.buildDialogueForNpc(NpcId.ELSA, memory.loopCount, worldFlags, memory, false))
            }
            "OPEN_ARC1_FINALE_DIALOGUE" -> {
                openDialogue(NarrativeDatabase.buildVictoryEpilogueNode())
            }
        }
        if (seq.id == "vol1_loop4_reinhard_alley") {
            enemies.forEach { e ->
                if (e.id in setOf("thug_ton", "thug_chin", "thug_kan")) {
                    e.defeated = true
                }
            }
            updateQuestProgress("side_alley_brawl", 3, 3, "Reinhard scattered the Back Alley thugs!")
        }

        checkLoop1StoryAutoAdvance()
        seq.onFinishToast?.let { showToast(it) }
        syncHud()
    }

    /** Canonical Arc 1 climax: Reinhard arrives, battles Elsa, forces her to retreat, then triggers epilogue dialogue. */
    private fun triggerCanonicalReinhardVictory() {
        if ("reinhard_finale_triggered" in worldFlags) return
        worldFlags.add("reinhard_finale_triggered")
        worldFlags.add("elsa_defeated")
        enemies.forEach { e ->
            if (e.archetype == EnemyArchetype.ELSA_BOSS) {
                e.defeated = true
            }
        }
        checkAndGrantZeroDeathCrown()
        val seq = startCinematic(CutsceneManager.buildReinhardSavesTheDayCutscene(isEmiliaNameKnown()))
        _hudState.value = _hudState.value.copy(
            dialogue = null,
            activeCinematic = seq
        )
        syncMusicTheme()
        syncHud()
    }

    private fun isLoop1StoryMode(): Boolean =
        memory.loopCount == 1 && "epilogue_completed" !in memory.permanentFlags

    private fun isLoop1ScriptedAlleyFight(): Boolean =
        isLoop1StoryMode() &&
            currentMapId == MapId.BACK_ALLEY &&
            "thugs_escalated" in worldFlags &&
            "story_step_5" !in worldFlags

    private fun isNpcHiddenByStory(npcId: NpcId): Boolean {
        if (!isLoop1StoryMode()) return false
        val step = NarrativeDatabase.currentLoop1StoryStep(worldFlags)
        return (npcId == NpcId.EMILIA || npcId == NpcId.PUCK) && step < 6
    }

    private fun triggerLoop1AlleyBeaten() {
        if ("story_step_5" in worldFlags) return
        worldFlags.add("story_step_5")
        alleyFightTimer = 0f
        joyX = 0f; joyY = 0f; keyMoveX = 0f; keyMoveY = 0f
        combatController.resetPlayerCombatState(player)
        player.hp = (player.maxHp * 0.26f).toInt().coerceAtLeast(18)
        player.animState = AnimState.HURT
        player.hurtTimer = 0.6f
        screenShakeTimer = 0.35f
        screenShakeMag = 8f
        audio.playSfx("hurt")
        vibrateMs(GameBalance.HAPTIC_PARRY_MS)
        val seq = startCinematic(CutsceneManager.buildSubaruBeatenCutscene())
        _hudState.value = _hudState.value.copy(activeCinematic = seq)
        syncHud()
    }

    private fun triggerLoop1AlleySoloVictory() {
        if ("story_step_5" in worldFlags) return
        worldFlags.addAll(listOf("story_step_5", "story_step_6", "thugs_beaten_solo"))
        val firstTimeAlleySecret = "secret_beat_alley_thugs_solo" !in memory.permanentFlags
        memory = memory.copy(
            permanentFlags = memory.permanentFlags + "secret_beat_alley_thugs_solo",
            discoveredLore = (memory.discoveredLore +
                "Fate Defied — Unbroken in the Alley: Subaru defeated Ton, Chin, and Kan completely solo on Loop 1 without magic rescue."
            ).distinct()
        )
        alleyFightTimer = 0f
        joyX = 0f; joyY = 0f; keyMoveX = 0f; keyMoveY = 0f
        combatController.resetPlayerCombatState(player)

        // Secret Solo-Victory Rewards (persistent legendary gear + huge coin & SP haul!)
        if (firstTimeAlleySecret) {
            addItem("alley_king_knuckles", 1)
            addItem("unbroken_emblem", 1)
            copperCoins += GameBalance.SECRET_ALLEY_SOLO_COINS
            awardSkillPoints(
                PlayableCharacterId.SUBARU,
                GameBalance.SECRET_ALLEY_SOLO_SP,
                "Secret: Solo'd the Alley Trio!"
            )
        }
        unlockMechanics(
            setOf("MENU", "COMBAT", "DODGE", "MAGIC", "PARTY"),
            "SECRET CLEAR! Unlocked all core systems!"
        )
        updateQuestProgress("side_alley_brawl", 3, 3, "Defeated Ton, Chin & Kan completely solo!")
        syncFateDefierQuests()

        // Restore Subaru & burst golden celebration shockwave
        player.hp = player.maxHp
        player.mp = player.maxMp
        player.stamina = player.maxStamina
        player.guardMeter = player.maxGuardMeter
        effects.add(
            CombatEffect(
                id = System.nanoTime(),
                kind = "shockwave",
                x = player.x,
                y = player.y - 12f,
                radius = 78f,
                life = 0.65f,
                maxLife = 0.65f,
                colorHex = 0xFFFFD84DL
            )
        )
        screenShakeTimer = 0.28f
        screenShakeMag = 6f
        audio.playSfx("skill_unlock")
        audio.playSfx("coin_sell")
        vibrateMs(GameBalance.HAPTIC_PARRY_MS)

        // Position astonished Emilia ('Satella') & Puck beside Subaru
        val map = WorldMaps.getMap(MapId.BACK_ALLEY)
        val candPositions = listOf(
            (player.x + 42f) to player.y,
            (player.x - 42f) to player.y,
            player.x to (player.y - 38f),
            480f to 288f
        )
        val (ex, ey) = candPositions.firstOrNull { (cx, cy) -> !map.isSolidAtWorld(cx, cy) } ?: (480f to 288f)
        npcs.firstOrNull { it.id == NpcId.EMILIA }?.apply {
            mapId = MapId.BACK_ALLEY
            x = ex; y = ey; homeX = ex; homeY = ey
            facing = Direction8.fromVector(player.x - ex, player.y - ey, Direction8.W)
            isMoving = false
        }
        npcs.firstOrNull { it.id == NpcId.PUCK }?.apply {
            mapId = MapId.BACK_ALLEY
            x = ex + 24f; y = ey - 14f; homeX = ex + 24f; homeY = ey - 14f
            facing = Direction8.W
            isMoving = false
        }

        showToast("★ SECRET REWARD! Solo'd the Alley Trio! +Knuckles, +Emblem, +${GameBalance.SECRET_ALLEY_SOLO_COINS}c, +${GameBalance.SECRET_ALLEY_SOLO_SP} SP!")
        val miracleSeq = startCinematic(CutsceneManager.buildAlleySoloMiracleCutscene(isEmiliaNameKnown()))
        _hudState.value = _hudState.value.copy(activeCinematic = miracleSeq)
        syncHud()
    }

    /** Ensures all unlocked [FATE DEFIED] secret quest cards are present in the live Quest Log. */
    private fun syncFateDefierQuests() {
        val secretCards = NarrativeDatabase.buildFateDefierQuests(memory)
        for (card in secretCards) {
            if (quests.none { it.id == card.id }) {
                quests.add(card)
            }
        }
    }

    /** Awards the legendary Unbroken Timeline Crown if Arc 1 is cleared with zero deaths. */
    private fun checkAndGrantZeroDeathCrown(): Boolean {
        if (memory.totalDeaths != 0) return false
        val firstTime = "secret_zero_death_arc1" !in memory.permanentFlags
        memory = memory.copy(
            permanentFlags = memory.permanentFlags + "secret_zero_death_arc1",
            discoveredLore = (memory.discoveredLore +
                "Legendary Miracle — Unbroken Timeline: Cleared Arc 1 with ZERO deaths. Return by Death remained slumbering."
            ).distinct()
        )
        if (firstTime) {
            addItem("zero_death_crown", 1)
            copperCoins += GameBalance.SECRET_ZERO_DEATH_COINS
            awardSkillPoints(PlayableCharacterId.SUBARU, GameBalance.SECRET_ZERO_DEATH_SP, "Zero-Death Miracle!")
            showToast("★ ZERO-DEATH MIRACLE! Obtained Unbroken Timeline Crown, +${GameBalance.SECRET_ZERO_DEATH_COINS}c & +${GameBalance.SECRET_ZERO_DEATH_SP} SP!")
        }
        syncFateDefierQuests()
        return true
    }

    /** Spawns Nightmare-tier Elsa inside Loop 1's darkened Loot Cellar when the player defies death. */
    private fun startLoop1ElsaDefiance() {
        enemies.removeAll { it.id == "elsa_boss" }
        enemies.add(WorldMaps.createLoop1NightmareElsa())
        worldFlags.addAll(listOf("loop1_elsa_defiance_started", "elsa_boss_started"))
        unlockMechanics(setOf("MENU", "COMBAT", "DODGE", "MAGIC", "PARTY"))
        player.stamina = player.maxStamina
        player.guardMeter = player.maxGuardMeter
        spawnEffect("shockwave", 320f, 248f, colorHex = 0xFFE63946L, radius = 90f, life = 0.65f)
        screenShakeTimer = 0.35f
        screenShakeMag = 8f
        audio.playSfx("skill_unlock")
        vibrateMs(GameBalance.HAPTIC_PARRY_MS)
        syncMusicTheme()
        showToast("★ FATE DEFIER DUEL! Defeat Nightmare Elsa (${GameBalance.ELSA_LOOP1_NIGHTMARE_HP} HP) for secret rewards!")
    }

    /** Activates Overdriven Loop 2 Elsa inside the Loot Cellar so the player can protect Rom & Felt solo. */
    private fun startLoop2ElsaDefiance() {
        val existing = enemies.firstOrNull { it.id == "elsa_boss" }
        if (existing != null) {
            existing.defeated = false
            existing.isHostile = true
            existing.mapId = MapId.LOOT_CELLAR
            existing.maxHp = GameBalance.ELSA_LOOP2_AMBUSH_HP
            existing.hp = GameBalance.ELSA_LOOP2_AMBUSH_HP
            existing.attackDamage = GameBalance.ELSA_LOOP2_AMBUSH_ATK
            existing.speed = GameBalance.ELSA_LOOP2_AMBUSH_SPEED
            existing.magicShieldCharges = GameBalance.ELSA_LOOP2_SHIELD_CHARGES
        } else {
            enemies.add(
                EnemyRuntime(
                    id = "elsa_boss",
                    name = "Elsa Granhiert — The Bloodied Buyer ★",
                    archetype = EnemyArchetype.ELSA_BOSS,
                    mapId = MapId.LOOT_CELLAR,
                    x = 320f, y = 264f, homeX = 320f, homeY = 264f,
                    hp = GameBalance.ELSA_LOOP2_AMBUSH_HP,
                    maxHp = GameBalance.ELSA_LOOP2_AMBUSH_HP,
                    attackDamage = GameBalance.ELSA_LOOP2_AMBUSH_ATK,
                    speed = GameBalance.ELSA_LOOP2_AMBUSH_SPEED,
                    aggroRange = 360f,
                    attackRange = 50f,
                    magicShieldCharges = GameBalance.ELSA_LOOP2_SHIELD_CHARGES,
                    isHostile = true
                )
            )
        }
        worldFlags.addAll(listOf("loop2_elsa_defiance_started", "loop2_negotiated", "elsa_boss_started"))
        unlockMechanics(setOf("MENU", "COMBAT", "DODGE", "MAGIC", "PARTY"))
        player.stamina = player.maxStamina
        player.guardMeter = player.maxGuardMeter
        spawnEffect("shockwave", 320f, 264f, colorHex = 0xFFF4A261L, radius = 84f, life = 0.6f)
        screenShakeTimer = 0.30f
        screenShakeMag = 7f
        audio.playSfx("skill_unlock")
        vibrateMs(GameBalance.HAPTIC_PARRY_MS)
        syncMusicTheme()
        showToast("★ FATE DEFIER DUEL! Hold off Overdriven Elsa (${GameBalance.ELSA_LOOP2_AMBUSH_HP} HP) alone!")
    }

    private fun celebrateMiracleVictory() {
        joyX = 0f; joyY = 0f; keyMoveX = 0f; keyMoveY = 0f
        combatController.resetPlayerCombatState(player)
        player.hp = player.maxHp
        player.mp = player.maxMp
        player.stamina = player.maxStamina
        player.guardMeter = player.maxGuardMeter
        spawnEffect("shockwave", player.x, player.y - 12f, colorHex = 0xFFFFD84DL, radius = 96f, life = 0.75f)
        screenShakeTimer = 0.32f
        screenShakeMag = 7f
        audio.playSfx("skill_unlock")
        audio.playSfx("coin_sell")
        vibrateMs(GameBalance.HAPTIC_PARRY_MS)
    }

    private fun triggerLoop1ElsaMiracleVictory() {
        if ("elsa_defeated" in worldFlags) return
        worldFlags.add("elsa_defeated")
        val firstTime = "secret_loop1_elsa_clear" !in memory.permanentFlags
        memory = memory.copy(
            permanentFlags = memory.permanentFlags + "secret_loop1_elsa_clear",
            discoveredLore = (memory.discoveredLore +
                "Fate Defied — First-Night Miracle: Subaru refused to freeze in Loop 1's darkened Loot Cellar and repelled Nightmare Elsa Granhiert on Night One."
            ).distinct()
        )
        if (firstTime) {
            addItem("fatebreaker_cloak", 1)
            addItem("crimson_kukri_fang", 1)
            copperCoins += GameBalance.SECRET_LOOP1_ELSA_COINS
            awardSkillPoints(PlayableCharacterId.SUBARU, GameBalance.SECRET_LOOP1_ELSA_SP, "First-Night Miracle!")
        }
        checkAndGrantZeroDeathCrown()
        syncFateDefierQuests()
        celebrateMiracleVictory()
        showToast("★ NIGHT ONE MIRACLE! +Fatebreaker Cloak, +Crimson Kukri Fang, +${GameBalance.SECRET_LOOP1_ELSA_COINS}c, +${GameBalance.SECRET_LOOP1_ELSA_SP} SP!")
        val seq = startCinematic(CutsceneManager.buildLoop1CellarMiracleCutscene(isEmiliaNameKnown()))
        _hudState.value = _hudState.value.copy(activeCinematic = seq)
        syncMusicTheme()
    }

    private fun triggerLoop2ElsaMiracleVictory() {
        if ("elsa_defeated" in worldFlags) return
        worldFlags.add("elsa_defeated")
        val firstTime = "secret_loop2_elsa_clear" !in memory.permanentFlags
        memory = memory.copy(
            permanentFlags = memory.permanentFlags + "secret_loop2_elsa_clear",
            discoveredLore = (memory.discoveredLore +
                "Fate Defied — Guardian of the Cellar: Subaru stood alone against Elsa in Loop 2, saving both Old Man Rom and Felt without a single casualty."
            ).distinct()
        )
        if (firstTime) {
            addItem("roms_giant_maul", 1)
            addItem("felt_wind_scarf", 1)
            copperCoins += GameBalance.SECRET_LOOP2_ELSA_COINS
            awardSkillPoints(PlayableCharacterId.SUBARU, GameBalance.SECRET_LOOP2_ELSA_SP, "Guardian of the Cellar!")
            listOf(NpcId.ROM, NpcId.FELT).forEach { npcId ->
                val cur = relationships[npcId] ?: RelationshipState(npcId)
                relationships[npcId] = cur.copy(
                    affinity = (cur.affinity + 35).coerceIn(0, 100),
                    note = "Forever grateful Subaru survived Elsa's Loop 2 ambush to protect them."
                )
            }
        }
        checkAndGrantZeroDeathCrown()
        syncFateDefierQuests()
        celebrateMiracleVictory()
        showToast("★ CELLAR GUARDIAN! +Rom's War Club, +Felt's Gale Scarf, +${GameBalance.SECRET_LOOP2_ELSA_COINS}c, +${GameBalance.SECRET_LOOP2_ELSA_SP} SP!")
        val seq = startCinematic(CutsceneManager.buildLoop2AmbushSurvivalCutscene(isEmiliaNameKnown()))
        _hudState.value = _hudState.value.copy(activeCinematic = seq)
        syncMusicTheme()
    }

    private fun triggerElsaSoloNoReinhardVictory() {
        if ("elsa_defeated" in worldFlags) return
        worldFlags.add("elsa_defeated")
        val firstTime = "secret_elsa_without_reinhard" !in memory.permanentFlags
        memory = memory.copy(
            permanentFlags = memory.permanentFlags + "secret_elsa_without_reinhard",
            discoveredLore = (memory.discoveredLore +
                "Fate Defied — Beyond the Sword Saint: Subaru defeated Elsa Granhiert in the Loot Cellar without calling on Reinhard van Astrea."
            ).distinct()
        )
        if (firstTime) {
            addItem("witch_defier_signet", 1)
            copperCoins += GameBalance.SECRET_SOLO_ELSA_COINS
            awardSkillPoints(PlayableCharacterId.SUBARU, GameBalance.SECRET_SOLO_ELSA_SP, "Beyond the Sword Saint!")
        }
        checkAndGrantZeroDeathCrown()
        syncFateDefierQuests()
        celebrateMiracleVictory()
        showToast("★ BEYOND THE SWORD SAINT! +Signet of the Defied Loop, +${GameBalance.SECRET_SOLO_ELSA_COINS}c, +${GameBalance.SECRET_SOLO_ELSA_SP} SP!")
        val seq = startCinematic(CutsceneManager.buildElsaSoloNoReinhardCutscene(isEmiliaNameKnown()))
        _hudState.value = _hudState.value.copy(activeCinematic = seq)
        syncMusicTheme()
    }

    private fun checkLoop1StoryAutoAdvance() {
        if (!isLoop1StoryMode()) return
        if ("kadomon_intro" in worldFlags) {
            worldFlags.add("story_step_1")
        }
        if ("thugs_escalated" in worldFlags) {
            val wasEscalated = "story_step_4" in worldFlags
            worldFlags.addAll(listOf("story_step_1", "story_step_2", "story_step_3", "story_step_4"))
            unlockMechanics(setOf("MENU", "COMBAT", "DODGE"), "Combat Unlocked: Defend yourself with the Action Ring!")
            enemies.forEach { e ->
                if (e.id in setOf("thug_ton", "thug_chin", "thug_kan")) {
                    e.isHostile = true
                }
            }
            if (!wasEscalated) alleyFightTimer = 0f
        }
        if ("emilia_companion_l1" in worldFlags || "alley_rescued" in worldFlags) {
            worldFlags.addAll(
                listOf("story_step_7", "story_step_8", "story_step_9", "story_step_10", "alley_rescued")
            )
            unlockChar(PlayableCharacterId.EMILIA)
            startSideQuest("quest_find_badge")
        }
        if ("story_step_10" in worldFlags && "story_step_11" !in worldFlags) {
            if (NarrativeDatabase.loop1ClueCount(worldFlags) >= 2) {
                worldFlags.add("story_step_11")
                audio.playSfx("skill_unlock")
                showToast("Thief identified: Felt! Track her through the Back Alley to the Slums!")
            }
        }
        if ("story_step_11" in worldFlags && "story_step_12" !in worldFlags && currentMapId == MapId.SLUMS_DISTRICT) {
            worldFlags.add("story_step_12")
        }
        if ("story_step_13" in worldFlags) {
            // Felt sprints ahead into Old Man Rom's Loot House!
            npcs.firstOrNull { it.id == NpcId.FELT }?.apply {
                if (mapId == MapId.SLUMS_DISTRICT) {
                    mapId = MapId.LOOT_CELLAR
                    x = 256f; y = 240f; homeX = 256f; homeY = 240f
                }
            }
        }
    }

    fun continueMostRecent() {
        viewModelScope.launch {
            val recent = repository.getMostRecentSlot()
            if (recent != null) {
                loadFromSlot(recent.slotId)
            } else {
                startNewGame()
            }
        }
    }

    fun returnToMainMenu() {
        autoSaveQuick()
        cinematicDirector.cancelWithoutCallbacks()
        _hudState.value = _hudState.value.copy(
            screen = ScreenRoute.MAIN_MENU,
            openMenuTab = null,
            dialogue = null,
            activeCinematic = null
        )
        syncMusicTheme()
    }

    private fun initWorldForLoop(loop: Int, isReset: Boolean) {
        currentMapId = if ("epilogue_completed" in memory.permanentFlags) {
            checkpointMapId
        } else {
            MapId.ROYAL_PLAZA
        }
        player.x = if (currentMapId == MapId.ROYAL_PLAZA) 1536f else checkpointX
        player.y = if (currentMapId == MapId.ROYAL_PLAZA) 1184f else checkpointY
        player.activeCharacter = PlayableCharacterId.SUBARU
        if (EquipSlot.WEAPON !in player.equipped) {
            player.equipped[EquipSlot.WEAPON] = "fists_placeholder"
        }

        haggleDeltaByShop.clear()
        haggleNoteByShop.clear()
        worldFlags.clear()
        alleyFightTimer = 0f

        if (!isReset) {
            copperCoins = 25
            inventory = NarrativeDatabase.initialInventory().toMutableList()
        } else {
            // Preserve persistent memory relics & reset per-loop death SP claim tracking
            val persistentItems = inventory.filter { it.isPersistentMemory }
            val keptGear = inventory.filter {
                it.category == ItemCategory.WEAPON ||
                    it.category == ItemCategory.ARMOR ||
                    it.category == ItemCategory.ACCESSORY
            }
            inventory = NarrativeDatabase.initialInventory().toMutableList()
            (persistentItems + keptGear).forEach { pItem ->
                if (inventory.none { it.id == pItem.id }) {
                    inventory.add(pItem)
                }
            }
            copperCoins = copperCoins.coerceAtLeast(25)
            memory = memory.copy(deathSpClaimedArchetypes = emptySet())
        }

        refreshSkillAndEquipModifiers(restoreVitals = true)
        combatController.resetPlayerCombatState(player)
        player.guardCooldownTimer = 0f
        player.potionCooldownTimer = 0f
        player.facing = Direction8.S

        gameHour = if (loop == 4) 14.0f else 9.5f
        weather = when (loop) {
            2 -> WeatherType.FOG
            3 -> WeatherType.LIGHT_RAIN
            else -> WeatherType.CLEAR
        }

        if (loop >= 2 || "epilogue_completed" in memory.permanentFlags) {
            memory = memory.copy(
                unlockedMechanics = memory.unlockedMechanics + setOf("MENU", "COMBAT", "DODGE", "MAGIC", "PARTY")
            )
        }

        quests = NarrativeDatabase.initialQuests(loop, memory).toMutableList()
        relationships = NarrativeDatabase.initialRelationships(memory).toMutableMap()
        props.clear()
        props.addAll(WorldMaps.initialProps())
        cityLifeController.reset(gameHour)
        npcs.clear()
        npcs.addAll(WorldMaps.initialNpcs(loop, memory.permanentFlags).onEach {
            it.patrolPauseTimer = Random.nextFloat() * 3.0f + 1.2f
        })
        enemies.clear()
        enemies.addAll(WorldMaps.initialEnemies(loop, memory.permanentFlags))
        effects.clear()
        seedWeatherParticles()
        syncHud()
    }

    private fun applyCharacterStats(charId: PlayableCharacterId, restoreFull: Boolean = false) {
        player.activeCharacter = charId
        refreshSkillAndEquipModifiers(restoreVitals = restoreFull)
    }

    fun switchPlayableCharacter(charId: PlayableCharacterId) {
        if (charId !in memory.unlockedCharacters) return
        applyCharacterStats(charId, restoreFull = false)
        spawnEffect("ring", player.x, player.y, colorHex = charId.accentColorHex, radius = 32f, life = 0.4f)
        audio.playSfx("heal")
        showToast("Switched to ${charId.effectiveDisplayName(isEmiliaNameKnown())}!")
        syncHud()
    }

    private fun startGameLoop() {
        viewModelScope.launch {
            var lastNs = System.nanoTime()
            while (true) {
                val now = System.nanoTime()
                val dt = ((now - lastNs) / 1_000_000_000.0f).coerceIn(0.001f, 0.05f)
                lastNs = now

                val ui = _hudState.value
                if (ui.screen == ScreenRoute.PLAYING) {
                    runCatching {
                        if (ui.activeCinematic != null || cinematicDirector.isActive) {
                            tickCinematic(dt)
                        } else if (ui.dialogue != null) {
                            tickDialogueReveal(dt)
                        } else if (ui.openMenuTab == null) {
                            tickGameplay(dt)
                        }
                        if (toastTimer > 0f) {
                            toastTimer -= dt
                            if (toastTimer <= 0f) {
                                _hudState.value = _hudState.value.copy(toastMessage = null)
                            }
                        }
                        if (tradePopupTimer > 0f) {
                            tradePopupTimer -= dt
                            if (tradePopupTimer <= 0f) {
                                _hudState.value = _hudState.value.copy(tradePopup = null)
                            }
                        }
                        if (magicFlashTimer > 0f) {
                            magicFlashTimer = (magicFlashTimer - dt).coerceAtLeast(0f)
                        }
                    }.onFailure { err ->
                        System.err.println("GameEngine loop error: ${err.message}")
                    }
                }
                _frameTick.value = _frameTick.value + 1L
                delay(16L)
            }
        }
    }

    private fun tickCinematic(dt: Float) {
        worldAnimTime += dt
        if (screenShakeTimer > 0f) screenShakeTimer = (screenShakeTimer - dt).coerceAtLeast(0f)
        for (ef in effects) {
            ef.x += ef.vx * dt
            ef.y += ef.vy * dt
            ef.life -= dt
        }
        if (effects.any { it.life <= 0f }) {
            effects.removeAll { it.life <= 0f }
        }
        updateKonbiniAutomaticDoors()
        tickWeather(dt, WorldMaps.getMap(currentMapId))
        for (npc in npcs) {
            if (npc.mapId == currentMapId) npc.animTime += dt
        }
        player.animTime += dt
        cinematicDirector.tick(dt)
        val effectiveHour = cinematicDirector.hourOverride ?: gameHour
        if (currentMapId == MapId.ROYAL_PLAZA) {
            cityLifeController.stepSkyCreatures(dt, effectiveHour)
        }
        _hudState.value = _hudState.value.copy(
            activeCinematic = cinematicDirector.buildUiState(),
            mapId = currentMapId,
            mapDisplayName = currentMapId.displayName,
            gameHour = effectiveHour,
            timePhase = TimePhase.fromHour(effectiveHour),
            weather = weather,
            playerWorldX = player.x,
            playerWorldY = player.y
        )
    }

    private fun updateKonbiniAutomaticDoors() {
        if (currentMapId != MapId.KONBINI_STORE) return
        val actors = buildList {
            add(player.x to player.y)
            for (t in cinematicDirector.tempActors) {
                add(t.x to t.y)
            }
            for (n in npcs) {
                if (n.mapId == MapId.KONBINI_STORE) add(n.x to n.y)
            }
        }
        for (prop in props) {
            if (prop.mapId == MapId.KONBINI_STORE && prop.type == PropType.KONBINI_SLIDING_DOOR) {
                val shouldOpen = actors.any { (ax, ay) -> hypot(ax - prop.x, ay - prop.y) <= 84f }
                if (shouldOpen != prop.opened) {
                    prop.opened = shouldOpen
                    if (shouldOpen) audio.playSfx("ui_move")
                }
            }
        }
    }

    private fun tickDialogueReveal(dt: Float) {
        val dlg = _hudState.value.dialogue ?: return
        val currentLine = dlg.currentNode.lines.getOrNull(dlg.lineIndex) ?: return
        if (dlg.revealedChars < currentLine.text.length) {
            dialogueCharAccum += dt * 55f
            if (dialogueCharAccum >= 1f) {
                val add = dialogueCharAccum.toInt()
                dialogueCharAccum -= add
                val nextChars = (dlg.revealedChars + add).coerceAtMost(currentLine.text.length)
                if (nextChars % 4 == 0) audio.playSfx("dialogue")
                _hudState.value = _hudState.value.copy(
                    dialogue = dlg.copy(revealedChars = nextChars)
                )
            }
        }
    }

    private fun tickGameplay(dt: Float) {
        worldAnimTime += dt
        playSecondAccum += dt
        if (playSecondAccum >= 1f) {
            playSecondAccum -= 1f
            playTimeSeconds++
        }

        if (hitStopTimer > 0f) {
            hitStopTimer -= dt
            return
        }

        if (screenShakeTimer > 0f) screenShakeTimer = (screenShakeTimer - dt).coerceAtLeast(0f)
        if (player.potionCooldownTimer > 0f) {
            player.potionCooldownTimer = (player.potionCooldownTimer - dt).coerceAtLeast(0f)
        }

        // Advance clock smoothly (~11.8 real seconds per game hour -> ~4.7 min full 24h day-night cycle)
        val prevPhase = TimePhase.fromHour(gameHour)
        gameHour = (gameHour + dt * 0.085f) % 24f
        val newPhase = TimePhase.fromHour(gameHour)
        if (prevPhase != newPhase) {
            applyNpcSchedules(newPhase)
            syncAmbientTheme()
            when (newPhase) {
                TimePhase.MORNING -> {
                    if (weather == WeatherType.LIGHT_RAIN || weather == WeatherType.MANA_SNOW) {
                        weather = WeatherType.CLEAR
                    }
                    if (currentMapId == MapId.ROYAL_PLAZA) {
                        showToast("Dawn breaks over Lugunica — townsfolk and trade carriages are out!")
                    }
                }
                TimePhase.DUSK -> {
                    if (weather == WeatherType.CLEAR && currentMapId != MapId.ROSWALL_COURTYARD && Random.nextFloat() < 0.45f) {
                        weather = WeatherType.LIGHT_RAIN
                    }
                    if (currentMapId == MapId.ROYAL_PLAZA) {
                        showToast("Sunset glows over the capital — citizens are heading home.")
                    }
                }
                TimePhase.NIGHT -> {
                    if (currentMapId == MapId.ROSWALL_COURTYARD) {
                        weather = WeatherType.MANA_SNOW
                    } else if (currentMapId == MapId.ROYAL_PLAZA) {
                        showToast("Night falls over Lugunica. Most citizens have turned in for the night.")
                    }
                }
                else -> Unit
            }
        }

        // Player death animation countdown -> Return by Death! (Intercepted during Loop 1 scripted alley fight)
        if (player.animState == AnimState.DEAD) {
            if (isLoop1ScriptedAlleyFight()) {
                triggerLoop1AlleyBeaten()
                return
            }
            combatController.stepPlayer(
                dt = dt,
                player = player,
                map = WorldMaps.getMap(currentMapId),
                rawMoveX = 0f,
                rawMoveY = 0f,
                isSprinting = false,
                currentMapId = currentMapId,
                enemies = enemies,
                autoTargetAssist = settings.value.autoTargetAssist
            )
            if (player.deadTimer <= 0f) {
                val cause = _hudState.value.deathCause.ifBlank { "Defeated in Lugunica" }
                triggerReturnByDeath(cause)
            }
            return
        }

        // Low-HP heartbeat pulse under 25% HP
        if (player.hp > 0 && player.hp <= (player.maxHp * 0.25f).toInt()) {
            heartbeatTimer -= dt
            if (heartbeatTimer <= 0f) {
                heartbeatTimer = 1.45f
                audio.playSfx("heartbeat_low")
            }
        } else {
            heartbeatTimer = 0.2f
        }

        // Passive MP regen + Rem Oni Regen / Beatrice Forbidden Library mana regen
        passiveRegenTimer += dt
        if (passiveRegenTimer >= 1.5f) {
            passiveRegenTimer -= 1.5f
            val mods = combatController.skillModifiers
            if (player.mp < player.maxMp) {
                val mpGain = if (mods.libraryManaRegen && player.activeCharacter == PlayableCharacterId.BEATRICE) 4 else 1
                player.mp = (player.mp + mpGain).coerceAtMost(player.maxMp)
            }
            if (mods.oniRegen && player.activeCharacter == PlayableCharacterId.REM && player.hp < player.maxHp) {
                player.hp = (player.hp + 2).coerceAtMost(player.maxHp)
            }
        }

        val map = WorldMaps.getMap(currentMapId)
        val rawMx = (joyX + keyMoveX).coerceIn(-1f, 1f)
        val rawMy = (joyY + keyMoveY).coerceIn(-1f, 1f)
        val movedInLocomotion = combatController.stepPlayer(
            dt = dt,
            player = player,
            map = map,
            rawMoveX = rawMx,
            rawMoveY = rawMy,
            isSprinting = isSprinting,
            currentMapId = currentMapId,
            enemies = enemies,
            autoTargetAssist = settings.value.autoTargetAssist
        )
        if (movedInLocomotion) {
            val sprintActive = isSprinting && player.stamina > 4f && !player.isBlocking
            stepAudioTimer -= dt
            if (stepAudioTimer <= 0f) {
                stepAudioTimer = if (sprintActive) 0.23f else 0.38f
                audio.playSfx("step")
            }
        }

        // Loop 1 Beat 1 -> 2: Auto-trigger Back Alley thugs surround cutscene when player walks in
        if (isLoop1StoryMode() && currentMapId == MapId.BACK_ALLEY && "story_step_2" !in worldFlags) {
            val nearAnyThug = enemies.any {
                it.id in setOf("thug_ton", "thug_chin", "thug_kan") && !it.defeated &&
                    hypot(it.x - player.x, it.y - player.y) <= 165f
            }
            if (player.x <= 560f || nearAnyThug) {
                worldFlags.addAll(listOf("story_step_1", "story_step_2"))
                joyX = 0f; joyY = 0f; keyMoveX = 0f; keyMoveY = 0f
                player.vx = 0f; player.vy = 0f; player.animState = AnimState.IDLE
                // Surround Subaru in a dramatic triangle
                val offsets = mapOf(
                    "thug_ton" to (-48f to -14f),
                    "thug_chin" to (48f to -12f),
                    "thug_kan" to (-10f to 44f)
                )
                for (e in enemies) {
                    val off = offsets[e.id] ?: continue
                    val tx = player.x + off.first
                    val ty = player.y + off.second
                    if (!map.isSolidAtWorld(tx, ty)) {
                        e.x = tx; e.y = ty
                    }
                    e.facing = Direction8.fromVector(player.x - e.x, player.y - e.y, e.facing)
                    e.isMoving = false
                }
                val seq = startCinematic(CutsceneManager.buildThugsSurroundCutscene())
                _hudState.value = _hudState.value.copy(activeCinematic = seq)
                syncHud()
                return
            }
        }

        val loop1Step = if (isLoop1StoryMode()) NarrativeDatabase.currentLoop1StoryStep(worldFlags) else 99
        val emiliaFollowing = isLoop1StoryMode() && loop1Step in 10..13 && currentMapId != MapId.LOOT_CELLAR

        // Living Royal Capital simulation: strolling humans/dwarves/elves/lizardmen, trading carriages, pickpocket kids
        if (currentMapId == MapId.ROYAL_PLAZA) {
            val nearbyHostile = enemies.any {
                it.mapId == currentMapId && !it.defeated && hypot(it.x - player.x, it.y - player.y) < 180f
            }
            val allowTheft = !(isLoop1StoryMode() && loop1Step < 5) && !nearbyHostile
            cityLifeController.step(
                dt = dt,
                currentMapId = currentMapId,
                map = map,
                gameHour = gameHour,
                playerX = player.x,
                playerY = player.y,
                playerCoins = copperCoins,
                allowTheft = allowTheft,
                onPickpocketSteal = { kid, amount ->
                    copperCoins = (copperCoins - amount).coerceAtLeast(0)
                    audio.playSfx("enemy_hurt")
                    vibrateMs(GameBalance.HAPTIC_TAP_MS)
                    effects.add(
                        CombatEffect(
                            id = System.nanoTime(),
                            kind = "text",
                            x = player.x,
                            y = player.y - 34f,
                            vy = -30f,
                            label = "-${amount}c! PICKPOCKET!",
                            colorHex = 0xFFFF5252,
                            life = 1.45f,
                            maxLife = 1.45f
                        )
                    )
                    showToast("${kid.name} swiped ${amount}c! Chase & tap TALK (or run them down) to recover it!")
                },
                onPickpocketEscaped = { kid, lost ->
                    showToast("${kid.name} slipped into the crowd with ${lost}c!")
                },
                onCarriageArrived = { w ->
                    if (hypot(w.x - player.x, w.y - player.y) <= 420f) {
                        showToast("${w.name} halted on the Grand Boulevard to trade!")
                    }
                }
            )
            // Bump-catch if Subaru sprints right onto a fleeing pickpocket kid (after 1.1s grace window)
            val bumpKid = cityLifeController.pickpockets.firstOrNull {
                !it.isHiddenAtNight && it.state == ThiefState.FLEEING && it.stateTimer < 22.9f &&
                    hypot(it.x - player.x, it.y - player.y) <= 24f
            }
            if (bumpKid != null) {
                cityLifeController.tryCatchFleeingKid(player.x, player.y, radius = 32f)?.let { (k, refund, bonus) ->
                    handlePickpocketCaught(k, refund, bonus)
                }
            }
        }

        // Update NPCs with calm upright strolls and natural idle pauses (plus Emilia/Puck companion follow!)
        for (npc in npcs) {
            if (npc.mapId != currentMapId) continue
            npc.animTime += dt
            if (emiliaFollowing && npc.id == NpcId.EMILIA) {
                val followDist = 46f
                val dx = player.x - npc.x
                val dy = player.y - npc.y
                val d = hypot(dx, dy)
                if (d > followDist) {
                    val speed = if (d > 110f) 108f else 78f
                    val step = (speed * dt).coerceAtMost(d - followDist + 2f)
                    val nx = npc.x + (dx / d) * step
                    val ny = npc.y + (dy / d) * step
                    if (!map.isSolidAtWorld(nx, ny)) {
                        npc.x = nx; npc.y = ny
                    }
                    npc.homeX = npc.x; npc.homeY = npc.y
                    npc.facing = Direction8.fromVector(dx, dy, npc.facing)
                    npc.isMoving = step > 0.35f
                } else {
                    npc.isMoving = false
                }
                continue
            }
            if (emiliaFollowing && npc.id == NpcId.PUCK) {
                val em = npcs.firstOrNull { it.id == NpcId.EMILIA && it.mapId == currentMapId }
                if (em != null) {
                    val tx = em.x + 22f
                    val ty = em.y - 16f + sin(worldAnimTime * 3.2f) * 3f
                    npc.x += (tx - npc.x) * (dt * 6f).coerceAtMost(1f)
                    npc.y += (ty - npc.y) * (dt * 6f).coerceAtMost(1f)
                    npc.homeX = npc.x; npc.homeY = npc.y
                    npc.facing = em.facing
                    npc.isMoving = false
                }
                continue
            }
            if (npc.patrolRadius <= 0f) {
                npc.isMoving = false
                continue
            }
            if (npc.patrolPauseTimer > 0f) {
                npc.patrolPauseTimer -= dt
                npc.isMoving = false
                continue
            }
            npc.patrolPhase += dt * 0.42f
            val targetX = npc.homeX + cos(npc.patrolPhase) * npc.patrolRadius * 0.55f
            val targetY = npc.homeY + sin(npc.patrolPhase * 0.7f) * npc.patrolRadius * 0.35f
            val dx = targetX - npc.x
            val dy = targetY - npc.y
            val d = hypot(dx, dy)
            if (d > 2.4f && !map.isSolidAtWorld(targetX, targetY)) {
                val stepSpeed = 24f // gentle town walk pace
                val move = (stepSpeed * dt).coerceAtMost(d)
                npc.x += (dx / d) * move
                npc.y += (dy / d) * move
                npc.facing = Direction8.fromVector(dx, dy, npc.facing)
                npc.isMoving = true
                if (Random.nextFloat() < dt * 0.28f) {
                    npc.patrolPauseTimer = 2.4f + Random.nextFloat() * 2.4f
                    npc.isMoving = false
                }
            } else {
                npc.isMoving = false
                npc.patrolPauseTimer = 2.6f + Random.nextFloat() * 2.2f
            }
        }

        // Update Enemies, pausing Loop 1 Back Alley thugs until Beat 4 escalation completes
        val activeEnemies = if (isLoop1StoryMode() && currentMapId == MapId.BACK_ALLEY && "thugs_escalated" !in worldFlags) {
            enemies.filter { it.id !in setOf("thug_ton", "thug_chin", "thug_kan") }
        } else {
            enemies
        }
        combatController.tickEnemies(dt, map, player, currentMapId, activeEnemies)
        combatController.tickCombatEffects(
            dt = dt,
            currentMapId = currentMapId,
            player = player,
            enemies = activeEnemies,
            effects = effects,
            reinhardRecruited = "reinhard_recruited" in worldFlags
        )

        // Loop 1 Beat 4: Fight Ton, Chin & Kan all the way to 0 HP (Emilia rescues) OR win solo for secret rewards!
        if (isLoop1ScriptedAlleyFight()) {
            alleyFightTimer += dt
            val allThugsDown = enemies
                .filter { it.id in setOf("thug_ton", "thug_chin", "thug_kan") }
                .all { it.defeated }
            if (allThugsDown) {
                triggerLoop1AlleySoloVictory()
                return
            }
        }

        // Update Elsa boss music escalation dynamically during her 3-phase battle
        val liveElsa = enemies.firstOrNull {
            it.mapId == currentMapId && !it.defeated && it.archetype == EnemyArchetype.ELSA_BOSS
        }
        if (liveElsa != null) {
            audio.bossPhase = liveElsa.phase.coerceIn(1, 3)
            if (activeMusicTheme != "boss") switchMusicTheme("boss")
        } else if (activeMusicTheme == "boss") {
            syncMusicTheme()
        }

        updateKonbiniAutomaticDoors()
        tickWeather(dt, map)
        syncHud()
    }

    private fun onEnemyDefeated(enemy: EnemyRuntime) {
        enemy.defeated = true
        val coins = when (enemy.archetype) {
            EnemyArchetype.ELSA_BOSS -> 180
            EnemyArchetype.WOLGARM_ALPHA -> 95
            EnemyArchetype.WOLGARM_PUP -> 35
            EnemyArchetype.SLUM_BRUTE -> 26
            EnemyArchetype.ALLEY_THUG -> 18
        }
        copperCoins += coins
        audio.playSfx("enemy_die")
        audio.playSfx("coin")

        // Unlock bestiary entry on kill too
        memory = memory.copy(bestiaryUnlocked = memory.bestiaryUnlocked + enemy.archetype.name)

        // Track kills per active character -> +1 SP every 5 kills
        val charKey = player.activeCharacter.name
        val prevKills = memory.totalKillsByChar[charKey] ?: 0
        val nextKills = prevKills + 1
        memory = memory.copy(
            totalKillsByChar = memory.totalKillsByChar.toMutableMap().apply { put(charKey, nextKills) }
        )
        if (nextKills % GameBalance.KILLS_PER_SKILL_POINT == 0) {
            awardSkillPoints(player.activeCharacter, 1, "$nextKills victories")
        }

        when (enemy.archetype) {
            EnemyArchetype.ALLEY_THUG, EnemyArchetype.SLUM_BRUTE -> {
                if (enemy.id in setOf("thug_ton", "thug_chin", "thug_kan")) {
                    updateQuestProgress("side_alley_brawl", 1, 3, "Back Alley thugs driven off!")
                    if ("loop3_alley_defiance" in worldFlags && "loop3_alley_survived" !in worldFlags) {
                        val allAlleyDown = enemies
                            .filter { it.id in setOf("thug_ton", "thug_chin", "thug_kan") }
                            .all { it.defeated }
                        if (allAlleyDown) {
                            worldFlags.add("loop3_alley_survived")
                            copperCoins += 250
                            awardSkillPoints(PlayableCharacterId.SUBARU, 3, "Loop 3 Alley Ambush!")
                            showToast("★ FATE DEFIED! Survived the Loop 3 Alley Ambush! (+250c, +3 SP)")
                        }
                    }
                }
                if (memory.loopCount >= 2 &&
                    inventory.none { it.id == "iron_pipe" } &&
                    Random.nextFloat() < GameBalance.DROP_CHANCE_IRON_PIPE
                ) {
                    addItem("iron_pipe", 1)
                    showToast("Drop: Back-Alley Iron Pipe!")
                }
            }
            EnemyArchetype.WOLGARM_PUP -> {
                addItem("mabeast_fang", 1)
                updateQuestProgress("side_mabeast_hunt", 1, 2, "Wolgarm pack cleared from Forest Trail!")
            }
            EnemyArchetype.WOLGARM_ALPHA -> {
                addItem("mabeast_fang", 2)
                awardSkillPoints(player.activeCharacter, GameBalance.SP_BOSS_CLEAR, "Wolgarm Alpha slain!")
                showToast("Wolgarm Alpha defeated! +2 Wolgarm Fangs & +${coins}c")
            }
            EnemyArchetype.ELSA_BOSS -> {
                awardSkillPoints(player.activeCharacter, GameBalance.SP_BOSS_CLEAR, "Elsa repelled!")
                if (!memory.elsaKukriDropped) {
                    memory = memory.copy(elsaKukriDropped = true)
                    addItem("thief_kukri", 1)
                    showToast("Drop: Bowel Hunter's Kukri!")
                }
                when {
                    memory.loopCount == 1 -> triggerLoop1ElsaMiracleVictory()
                    memory.loopCount == 2 -> triggerLoop2ElsaMiracleVictory()
                    memory.loopCount >= 3 && "reinhard_recruited" !in worldFlags ->
                        triggerElsaSoloNoReinhardVictory()
                    else -> triggerCanonicalReinhardVictory()
                }
                syncMusicTheme()
            }
        }
        syncHud()
    }

    // ── UNIFIED COMBAT INPUTS (Phase 1 Circular Action Ring + Keyboard) ─────────────

    fun handleCombatInput(input: PlayerCombatInput) {
        val ui = _hudState.value
        if (ui.screen != ScreenRoute.PLAYING || ui.activeCinematic != null || ui.dialogue != null || ui.openMenuTab != null) {
            if (input == PlayerCombatInput.GUARD_HOLD_RELEASE) {
                combatController.setBlocking(player, false)
            }
            return
        }
        if ("COMBAT" !in memory.unlockedMechanics && input != PlayerCombatInput.GUARD_HOLD_RELEASE) return

        if (currentMapId == MapId.ROYAL_PLAZA && input in setOf(
                PlayerCombatInput.PUNCH_TAP,
                PlayerCombatInput.PUNCH_CHARGED,
                PlayerCombatInput.KICK,
                PlayerCombatInput.PUSH
            )
        ) {
            cityLifeController.tryCatchFleeingKid(player.x, player.y, radius = 64f)?.let { (k, refund, bonus) ->
                handlePickpocketCaught(k, refund, bonus)
                syncHud()
                return
            }
        }

        when (input) {
            PlayerCombatInput.MAGIC -> {
                triggerPlayerSpecial()
                return
            }
            else -> {
                combatController.handleCombatInput(player, input, currentMapId, enemies)
            }
        }
        syncHud()
    }

    private fun handlePickpocketCaught(kid: PickpocketKid, refund: Int, bonus: Int) {
        val total = refund + bonus
        copperCoins += total
        audio.playSfx("coin")
        vibrateMs(GameBalance.HAPTIC_TAP_MS)
        effects.add(
            CombatEffect(
                id = System.nanoTime(),
                kind = "text",
                x = kid.x,
                y = kid.y - 30f,
                vy = -28f,
                label = "+${total}c RECOVERED!",
                colorHex = 0xFFFFD84D,
                life = 1.35f,
                maxLife = 1.35f
            )
        )
        val bonusText = if (bonus > 0) " (+${bonus}c dropped bonus!)" else ""
        showToast("Caught ${kid.name}! Recovered ${refund}c$bonusText")
    }

    fun triggerPlayerAttack() = handleCombatInput(PlayerCombatInput.PUNCH_TAP)

    fun triggerPlayerSpecial() {
        val ui = _hudState.value
        if (ui.screen != ScreenRoute.PLAYING || ui.activeCinematic != null || ui.dialogue != null || ui.openMenuTab != null) return

        val unlocked = SkillTreeCatalog.isMagicButtonUnlocked(player.activeCharacter, memory.unlockedSkills)
        if (!unlocked) {
            magicFlashTimer = 0.45f
            vibrateMs(GameBalance.HAPTIC_TAP_MS)
            audio.playSfx("ui_move")
            showToast("Unlocks in Arc 2 — Spirit Contract")
            syncHud()
            return
        }
        val spellId = memory.boundSpells[player.activeCharacter.name]
            ?: SkillTreeCatalog.unlockedSpellsFor(player.activeCharacter, memory.unlockedSkills).firstOrNull()?.id
        val spell = spellId?.let { SkillTreeCatalog.allSpells[it] }
        val customCost = spell?.mpCost
        if (!combatController.triggerSpecial(player, customCost)) {
            magicFlashTimer = 0.35f
        }
        syncHud()
    }

    fun triggerDodge() {
        val ui = _hudState.value
        if (ui.screen != ScreenRoute.PLAYING || ui.activeCinematic != null || ui.dialogue != null || ui.openMenuTab != null) return
        if ("DODGE" in memory.unlockedMechanics) {
            combatController.triggerDodge(player)
            syncHud()
        }
    }

    fun setBlocking(blocking: Boolean) {
        if (blocking && "COMBAT" !in memory.unlockedMechanics) return
        combatController.setBlocking(player, blocking)
        syncHud()
    }

    // ── RETURN BY DEATH & PRE-DEATH SNAPSHOT ────────────────────────────────────────

    fun triggerReturnByDeath(cause: String) {
        val label = "RBD: ${cause.take(36)} (${currentMapId.displayName})"
        val preDeathPayload = buildCurrentPayload()
        viewModelScope.launch {
            repository.createRbdAutosave(label = label, deathCause = cause, payload = preDeathPayload)
        }

        val nextLoop = memory.loopCount + 1
        memory = memory.copy(
            loopCount = nextLoop,
            totalDeaths = memory.totalDeaths + 1,
            pastLoopDeathCauses = (memory.pastLoopDeathCauses + "Loop ${memory.loopCount}: $cause").takeLast(12),
            discoveredLore = (memory.discoveredLore + "Return by Death activates upon death, rewinding time to a saved checkpoint while preserving Subaru's memories.").distinct()
        )
        audio.playSfx("rbd_sting")
        vibrateMs(GameBalance.HAPTIC_PARRY_MS)
        cinematicDirector.cancelWithoutCallbacks()
        _hudState.value = _hudState.value.copy(
            screen = ScreenRoute.RETURN_BY_DEATH,
            deathCause = cause,
            lastRbdLabel = label,
            dialogue = null,
            activeCinematic = null,
            openMenuTab = null,
            loopCount = nextLoop,
            totalDeaths = memory.totalDeaths,
            persistentMemory = memory
        )
        switchMusicTheme("rbd")
    }

    fun completeReturnByDeathRewind() {
        val gainedSp = memory.pendingSkillPoints
        memory = memory.copy(pendingSkillPoints = 0)
        initWorldForLoop(loop = memory.loopCount, isReset = true)
        val wakeCutscene = if ("epilogue_completed" !in memory.permanentFlags) {
            when (memory.loopCount) {
                2 -> startCinematic(CutsceneManager.buildLoop2AwakeningCutscene())
                3 -> startCinematic(CutsceneManager.buildLoop3AwakeningCutscene())
                4 -> startCinematic(CutsceneManager.buildLoop4AwakeningCutscene())
                else -> null
            }
        } else null
        _hudState.value = _hudState.value.copy(
            screen = ScreenRoute.PLAYING,
            activeCinematic = wakeCutscene
        )
        syncMusicTheme()
        val spNote = if (gainedSp > 0) " (+$gainedSp SP retained from death!)" else ""
        showToast("Loop ${memory.loopCount} began. Only you remember what happened.$spNote")
        autoSaveQuick()
    }

    // ── INTERACTIONS & DIALOGUE ─────────────────────────────────────────────────────

    fun interactNearest() {
        val ui = _hudState.value
        if (ui.dialogue != null) {
            advanceDialogue()
            return
        }
        if (ui.openMenuTab != null) return

        // Priority 1: Catch a fleeing street-urchin pickpocket kid to recover stolen coins!
        if (currentMapId == MapId.ROYAL_PLAZA) {
            cityLifeController.tryCatchFleeingKid(player.x, player.y)?.let { (k, refund, bonus) ->
                handlePickpocketCaught(k, refund, bonus)
                syncHud()
                return
            }
        }

        val nearNpc = npcs.filter { it.mapId == currentMapId && !isNpcHiddenByStory(it.id) }
            .minByOrNull { hypot(it.x - player.x, it.y - player.y) }
        if (nearNpc != null && hypot(nearNpc.x - player.x, nearNpc.y - player.y) <= 52f) {
            when (nearNpc.id) {
                NpcId.KADOMON, NpcId.INNKEEPER, NpcId.MERCHANT, NpcId.PLUM, NpcId.PUCK ->
                    unlockMechanics(setOf("MENU"))
                NpcId.TON, NpcId.CHIN, NpcId.KAN, NpcId.GUARD, NpcId.REINHARD ->
                    unlockMechanics(setOf("MENU", "COMBAT", "DODGE"))
                NpcId.EMILIA, NpcId.BEATRICE, NpcId.REM, NpcId.RAM, NpcId.FELT, NpcId.ROM, NpcId.ELSA ->
                    unlockMechanics(setOf("MENU", "COMBAT", "DODGE", "MAGIC", "PARTY"))
            }
            val rel = relationships[nearNpc.id]
            val node = NarrativeDatabase.buildDialogueForNpc(
                npcId = nearNpc.id,
                loop = memory.loopCount,
                worldFlags = worldFlags,
                memory = memory,
                hasMetInLoop = rel?.metInCurrentLoop == true
            )
            relationships[nearNpc.id] = (rel ?: RelationshipState(nearNpc.id)).copy(metInCurrentLoop = true)
            openDialogue(node)
            return
        }

        val nearElsa = enemies.firstOrNull {
            it.mapId == currentMapId && !it.defeated && it.archetype == EnemyArchetype.ELSA_BOSS &&
                hypot(it.x - player.x, it.y - player.y) <= 68f && "elsa_boss_started" !in worldFlags
        }
        if (nearElsa != null) {
            val node = NarrativeDatabase.buildDialogueForNpc(NpcId.ELSA, memory.loopCount, worldFlags, memory, false)
            openDialogue(node)
            return
        }

        // Halted Ground-Dragon trading carriage along the Grand Boulevard
        if (currentMapId == MapId.ROYAL_PLAZA) {
            val nearCarriage = cityLifeController.nearestTradingCarriage(player.x, player.y)
            if (nearCarriage != null) {
                unlockMechanics(setOf("MENU"))
                nearCarriage.tradeTimer = nearCarriage.tradeTimer.coerceAtLeast(18f)
                openShop(nearCarriage.shopId)
                return
            }
        }

        val nearProp = props.filter { it.mapId == currentMapId && isInteractiveProp(it.type) }
            .minByOrNull { hypot(it.x - player.x, it.y - player.y) }
        if (nearProp != null && hypot(nearProp.x - player.x, nearProp.y - player.y) <= 58f) {
            handlePropInteraction(nearProp)
            return
        }

        // Ambient living city citizens (Humans, Dwarves, Elves, Lizardmen)
        if (currentMapId == MapId.ROYAL_PLAZA) {
            val nearCit = cityLifeController.nearestOutdoorCitizen(player.x, player.y)
            if (nearCit != null) {
                val node = cityLifeController.buildCitizenDialogue(nearCit, TimePhase.fromHour(gameHour))
                openDialogue(node)
            }
        }
    }

    private fun isInteractiveProp(type: PropType): Boolean = when (type) {
        PropType.DOOR_PORTAL, PropType.CHEST, PropType.SAVE_CRYSTAL, PropType.NOTICE_BOARD,
        PropType.STALL_ABBLE, PropType.STALL_POTION,
        PropType.STALL_CARAVAN_WAGON, PropType.STALL_CANVAS_BOOTH,
        PropType.STALL_ARMORY_TENT, PropType.STALL_FLORIST_CANOPY -> true
        else -> false
    }

    private fun handlePropInteraction(prop: WorldProp) {
        when (prop.type) {
            PropType.DOOR_PORTAL -> {
                val target = prop.targetMap ?: return
                if (isLoop1StoryMode()) {
                    val step = NarrativeDatabase.currentLoop1StoryStep(worldFlags)
                    when (prop.id) {
                        "portal_alley_slums" -> {
                            if (step < 6) {
                                showToast("Wait—check out the voices deeper in the Back Alley first!")
                                return
                            }
                            if (step in 6..9) {
                                showToast("Speak to the silver-haired girl who rescued you first!")
                                return
                            }
                            if (step == 10) {
                                showToast("Search the Royal Plaza with ${NarrativeDatabase.emiliaLabel(memory)} to identify the thief first!")
                                return
                            }
                        }
                        "portal_plaza_forest" -> {
                            if (step < 11) {
                                showToast("Follow the golden quest arrow in the Royal Capital first!")
                                return
                            }
                        }
                        "portal_slums_cellar" -> {
                            if (step < 13) {
                                showToast("Cross the canal bridge and confront Felt before entering!")
                                return
                            }
                            if ("loot_house_cutscene_seen" !in worldFlags) {
                                val seq = startCinematic(
                                    CutsceneManager.buildLootHouseApproachCutscene(isEmiliaNameKnown())
                                )
                                _hudState.value = _hudState.value.copy(activeCinematic = seq)
                                syncHud()
                                return
                            }
                        }
                    }
                }
                warpToMap(target, prop.targetX, prop.targetY)
            }
            PropType.STALL_ABBLE,
            PropType.STALL_CARAVAN_WAGON,
            PropType.STALL_CANVAS_BOOTH,
            PropType.STALL_ARMORY_TENT,
            PropType.STALL_FLORIST_CANOPY -> {
                unlockMechanics(setOf("MENU"))
                openShop(prop.shopId ?: "kadomon_stand")
            }
            PropType.STALL_POTION -> {
                unlockMechanics(setOf("MENU"))
                openShop(prop.shopId ?: "bazaar_apothecary")
            }
            PropType.CHEST -> {
                unlockMechanics(setOf("MENU"), "Satchel Inventory & Quests unlocked!")
                if (prop.opened) {
                    showToast("This chest is already empty.")
                } else {
                    prop.opened = true
                    if (prop.rewardCoins > 0) copperCoins += prop.rewardCoins
                    prop.rewardItemId?.let { addItem(it, 1) }
                    audio.playSfx("coin")
                    val rewardName = prop.rewardItemId?.let { NarrativeDatabase.allItems[it]?.name } ?: "Coins"
                    showToast("Opened ${prop.label}: +$rewardName & +${prop.rewardCoins}c!")
                    if (prop.rewardItemId == "forbidden_page") {
                        updateQuestProgress("side_beatrice_folio", 1, 1, "Found Torn Library Folio for Beatrice!")
                    }
                    syncHud()
                }
            }
            PropType.SAVE_CRYSTAL -> {
                unlockMechanics(setOf("MENU"))
                checkpointMapId = currentMapId
                checkpointX = player.x
                checkpointY = player.y
                player.hp = player.maxHp
                player.mp = player.maxMp
                player.stamina = player.maxStamina
                player.guardMeter = player.maxGuardMeter
                audio.playSfx("save_crystal")
                autoSaveQuick()
                showToast("Checkpoint updated & game saved! Vitals restored.")
                syncHud()
            }
            PropType.NOTICE_BOARD -> {
                unlockMechanics(setOf("MENU"), "Satchel Bag, Map & Quests unlocked!")
                showToast(prop.infoText ?: prop.label)
            }
            else -> {}
        }
    }

    fun openShop(shopId: String) {
        audio.playSfx("ui_confirm")
        _hudState.value = _hudState.value.copy(
            dialogue = null,
            openMenuTab = "SHOP",
            activeShopId = shopId
        )
        syncHud()
    }

    fun warpToMap(target: MapId, x: Float, y: Float) {
        currentMapId = target
        player.x = x
        player.y = y
        effects.clear()
        seedWeatherParticles()
        syncMusicTheme()

        when (target) {
            MapId.BACK_ALLEY -> unlockMechanics(setOf("MENU", "COMBAT", "DODGE"), "Combat Unlocked: Action Ring, Parry & Dodge!")
            MapId.SLUMS_DISTRICT, MapId.LOOT_CELLAR, MapId.FOREST_PATH, MapId.ROSWALL_COURTYARD ->
                unlockMechanics(setOf("MENU", "COMBAT", "DODGE", "MAGIC", "PARTY"), "Party Switch & Combat Skills unlocked!")
            else -> {}
        }

        // Keep Emilia & Puck trailing beside Subaru when travelling together in Loop 1 (Steps 10-13)
        if (isLoop1StoryMode()) {
            val step = NarrativeDatabase.currentLoop1StoryStep(worldFlags)
            if (target == MapId.BACK_ALLEY && step == 0) {
                worldFlags.add("story_step_1")
            }
            if (target == MapId.SLUMS_DISTRICT && step == 11) {
                worldFlags.add("story_step_12")
                showToast("We're in the Slums! Cross the canal bridge to confront Felt.")
            }
            val updatedStep = NarrativeDatabase.currentLoop1StoryStep(worldFlags)
            if (updatedStep in 10..13 && target != MapId.LOOT_CELLAR) {
                val destMap = WorldMaps.getMap(target)
                val cand = listOf((x + 34f) to y, (x - 34f) to y, x to (y + 34f), x to y)
                val (ex, ey) = cand.firstOrNull { (cx, cy) -> !destMap.isSolidAtWorld(cx, cy) } ?: (x to y)
                npcs.firstOrNull { it.id == NpcId.EMILIA }?.apply {
                    mapId = target; this.x = ex; this.y = ey; homeX = ex; homeY = ey; isMoving = false
                }
                npcs.firstOrNull { it.id == NpcId.PUCK }?.apply {
                    mapId = target; this.x = ex + 20f; this.y = ey - 14f; homeX = ex + 20f; homeY = ey - 14f; isMoving = false
                }
            }
        }

        if (target == MapId.LOOT_CELLAR &&
            memory.loopCount == 1 &&
            "loop1_cellar_death" !in worldFlags &&
            "loop1_elsa_defiance_started" !in worldFlags &&
            "epilogue_completed" !in memory.permanentFlags
        ) {
            if ("loop1_cellar_tragedy_seen" !in worldFlags) {
                val seq = startCinematic(CutsceneManager.buildLoop1CellarTragedyCutscene(isEmiliaNameKnown()))
                _hudState.value = _hudState.value.copy(activeCinematic = seq)
            } else {
                openDialogue(NarrativeDatabase.buildDialogueForNpc(NpcId.ROM, 1, worldFlags, memory, false))
            }
        } else if (target == MapId.BACK_ALLEY &&
            memory.loopCount == 3 &&
            "emilia_offended_loop3" in worldFlags &&
            "loop3_chips_seen" !in worldFlags &&
            "epilogue_completed" !in memory.permanentFlags
        ) {
            val seq = startCinematic(CutsceneManager.buildLoop3ChipsRealizationCutscene())
            _hudState.value = _hudState.value.copy(activeCinematic = seq)
        } else if (target == MapId.SLUMS_DISTRICT &&
            memory.loopCount >= 4 &&
            "loop4_elsa_nearmiss_seen" !in worldFlags &&
            "epilogue_completed" !in memory.permanentFlags
        ) {
            val seq = startCinematic(CutsceneManager.buildLoop4ElsaSlumsNearMissCutscene())
            _hudState.value = _hudState.value.copy(activeCinematic = seq)
        } else if (target == MapId.LOOT_CELLAR &&
            memory.loopCount >= 3 &&
            "elsa_boss_started" !in worldFlags &&
            "epilogue_completed" !in memory.permanentFlags
        ) {
            if (memory.loopCount >= 4 && "reinhard_recruited" in worldFlags && "ch5_puck_block_seen" !in worldFlags) {
                val seq = startCinematic(CutsceneManager.buildChapter5PuckBlockCutscene(isEmiliaNameKnown()))
                _hudState.value = _hudState.value.copy(activeCinematic = seq)
            } else {
                openDialogue(NarrativeDatabase.buildDialogueForNpc(NpcId.ELSA, memory.loopCount, worldFlags, memory, false))
            }
        } else if (target == MapId.ROSWALL_COURTYARD && "manor_cutscene_seen" !in memory.permanentFlags) {
            memory = memory.copy(permanentFlags = memory.permanentFlags + "manor_cutscene_seen")
            val seq = startCinematic(CutsceneManager.buildManorArrivalCutscene())
            _hudState.value = _hudState.value.copy(activeCinematic = seq)
        }
        syncHud()
    }

    private fun openDialogue(node: DialogueNode) {
        dialogueCharAccum = 0f
        _hudState.value = _hudState.value.copy(
            dialogue = ActiveDialogueState(
                currentNode = node,
                lineIndex = 0,
                revealedChars = 0,
                history = listOfNotNull(node.lines.firstOrNull())
            )
        )
    }

    fun advanceDialogue() {
        val dlg = _hudState.value.dialogue ?: return
        val currentLine = dlg.currentNode.lines.getOrNull(dlg.lineIndex)
        if (currentLine != null && dlg.revealedChars < currentLine.text.length) {
            _hudState.value = _hudState.value.copy(
                dialogue = dlg.copy(revealedChars = currentLine.text.length)
            )
            return
        }
        if (dlg.lineIndex + 1 < dlg.currentNode.lines.size) {
            val nextIdx = dlg.lineIndex + 1
            val nextLine = dlg.currentNode.lines[nextIdx]
            _hudState.value = _hudState.value.copy(
                dialogue = dlg.copy(
                    lineIndex = nextIdx,
                    revealedChars = 0,
                    history = dlg.history + nextLine
                )
            )
            return
        }
        if (dlg.currentNode.choices.isEmpty()) {
            finishDialogueNode(dlg.currentNode)
        }
    }

    fun selectDialogueChoice(choice: DialogueChoice) {
        audio.playSfx("ui_confirm")
        choice.setWorldFlag?.let { worldFlags.add(it) }
        choice.setMemoryFlag?.let {
            memory = memory.copy(permanentFlags = memory.permanentFlags + it)
        }
        choice.giveItemId?.let { addItem(it, 1) }
        if (choice.healPlayerFull) {
            player.hp = player.maxHp
            player.mp = player.maxMp
            player.stamina = player.maxStamina
            audio.playSfx("heal")
        }
        choice.advanceTimeTo?.let {
            gameHour = it
            applyNpcSchedules(TimePhase.fromHour(gameHour))
        }
        choice.unlockCharacter?.let { unlockChar(it) }
        choice.startQuestId?.let { startSideQuest(it) }
        choice.completeQuestId?.let { updateQuestProgress(it, 99, 1, "Quest Completed!") }
        choice.advanceQuestId?.let { updateQuestProgress(it, 1, 4, "Objective updated!") }

        if (choice.affinityDelta != 0) {
            val speakerNpc = _hudState.value.dialogue?.currentNode?.lines?.firstOrNull { it.speakerNpc != null }?.speakerNpc
            if (speakerNpc != null) {
                val cur = relationships[speakerNpc] ?: RelationshipState(speakerNpc)
                relationships[speakerNpc] = cur.copy(affinity = (cur.affinity + choice.affinityDelta).coerceIn(0, 100))
            }
        }

        if (choice.openShopId != null) {
            openShop(choice.openShopId)
            return
        }

        if (choice.triggerDeathReason != null) {
            _hudState.value = _hudState.value.copy(dialogue = null)
            val killerArch = if (choice.triggerDeathReason.contains("thug", ignoreCase = true) ||
                choice.triggerDeathReason.contains("Alley", ignoreCase = true)
            ) EnemyArchetype.ALLEY_THUG else EnemyArchetype.ELSA_BOSS
            recordDeathKnowledge(killerArch)
            triggerReturnByDeath(choice.triggerDeathReason)
            return
        }

        if (choice.setWorldFlag == "trigger_loop2_bidding_cutscene") {
            worldFlags.addAll(listOf("loop2_negotiated", "elsa_arrived_loop2"))
            memory = memory.copy(permanentFlags = memory.permanentFlags + "know_elsa_bowel_hunter")
            val seq = startCinematic(CutsceneManager.buildLoop2BiddingWarCutscene())
            _hudState.value = _hudState.value.copy(dialogue = null, activeCinematic = seq)
            syncHud()
            return
        }
        if (choice.setWorldFlag == "loop3_alley_defiance") {
            worldFlags.add("loop3_alley_defiance")
            enemies.forEach { e ->
                if (e.id in setOf("thug_ton", "thug_chin", "thug_kan")) {
                    e.defeated = false
                    e.maxHp = (e.maxHp * 1.8f).roundToInt().coerceAtLeast(220)
                    e.hp = e.maxHp
                    e.isHostile = true
                }
            }
            _hudState.value = _hudState.value.copy(dialogue = null)
            showToast("★ FATE DEFIER! Survive the Loop 3 Back Alley ambush!")
            syncHud()
            return
        }
        if (choice.setWorldFlag == "loop1_elsa_defiance_started") {
            _hudState.value = _hudState.value.copy(dialogue = null)
            startLoop1ElsaDefiance()
            syncHud()
            return
        }
        if (choice.setWorldFlag == "loop2_elsa_defiance_started") {
            _hudState.value = _hudState.value.copy(dialogue = null)
            startLoop2ElsaDefiance()
            syncHud()
            return
        }

        val followUp = choice.nextNodeId?.let { NarrativeDatabase.getFollowUpNode(it, memory.loopCount) }
        if (followUp != null) {
            openDialogue(followUp)
        } else {
            val curNode = _hudState.value.dialogue?.currentNode
            if (curNode != null) finishDialogueNode(curNode)
            else _hudState.value = _hudState.value.copy(dialogue = null)
        }
        syncHud()
    }

    private fun finishDialogueNode(node: DialogueNode) {
        node.onFinishWorldFlag?.let { worldFlags.add(it) }
        node.onFinishMemoryFlag?.let {
            memory = memory.copy(permanentFlags = memory.permanentFlags + it)
        }
        node.onFinishUnlockCharacter?.let { unlockChar(it) }
        node.onFinishGiveItem?.let { addItem(it, 1) }
        node.onFinishStartQuest?.let { startSideQuest(it) }
        node.onFinishCompleteQuest?.let { updateQuestProgress(it, 99, 1, "Quest Completed!") }
        node.onFinishAdvanceTime?.let { gameHour = it }

        _hudState.value = _hudState.value.copy(dialogue = null)

        if (node.id.startsWith("kadomon")) {
            unlockMechanics(setOf("MENU"), "Satchel Bag, Map & Quests unlocked!")
        }
        checkLoop1StoryAutoAdvance()
        if ("alley_rescued" in worldFlags) {
            unlockMechanics(setOf("MENU", "COMBAT", "DODGE", "MAGIC", "PARTY"), "Party Switch & Combat Skills unlocked!")
            if ("story_step_6" !in worldFlags && "alley_rescue_cutscene_seen" !in memory.permanentFlags) {
                memory = memory.copy(permanentFlags = memory.permanentFlags + "alley_rescue_cutscene_seen")
                val rescueSeq = startCinematic(CutsceneManager.buildAlleyRescueCutscene(isEmiliaNameKnown()))
                _hudState.value = _hudState.value.copy(activeCinematic = rescueSeq)
            }
        }

        if (node.id == "ram_banter_reply") {
            worldFlags.add("met_ram_act2")
            memory = memory.copy(permanentFlags = memory.permanentFlags + "met_ram_act2")
            unlockChar(PlayableCharacterId.RAM)
        }
        if ((node.id == "emilia_loop3" || node.id == "emilia_l3_apology_reply") &&
            memory.loopCount == 3 &&
            "loop3_taboo_cutscene_seen" !in worldFlags
        ) {
            worldFlags.add("emilia_offended_loop3")
            val tabooSeq = startCinematic(CutsceneManager.buildLoop3SatellaTabooCutscene(isEmiliaNameKnown()))
            _hudState.value = _hudState.value.copy(activeCinematic = tabooSeq)
        }
        if (node.id == "thugs_shout_reply" &&
            memory.loopCount >= 4 &&
            "reinhard_alley_cs_seen" !in worldFlags
        ) {
            worldFlags.add("reinhard_alley_cs_seen")
            enemies.forEach { e ->
                if (e.id in setOf("thug_ton", "thug_chin", "thug_kan")) {
                    e.defeated = true
                }
            }
            val alleyReinSeq = startCinematic(CutsceneManager.buildLoop4ReinhardAlleyCutscene())
            _hudState.value = _hudState.value.copy(activeCinematic = alleyReinSeq)
        }

        if (node.onFinishTriggerDeath != null) {
            if (node.id == "rom_loop1_death" || node.onFinishTriggerDeath.contains("Elsa", ignoreCase = true)) {
                recordDeathKnowledge(EnemyArchetype.ELSA_BOSS)
            }
            triggerReturnByDeath(node.onFinishTriggerDeath)
            return
        }
        val isEpilogueNode = node.id in setOf(
            "reinhard_victory_epilogue",
            "secret_loop1_elsa_epilogue",
            "secret_loop2_elsa_epilogue",
            "secret_solo_elsa_epilogue"
        )
        if (isEpilogueNode && "epilogue_completed" in memory.permanentFlags) {
            updateQuestProgress("quest_find_badge", 1, 1, "Royal Dragon Insignia returned to Emilia!")
            val alreadyCelebrated = "emilia_name_known" in memory.permanentFlags
            memory = memory.copy(
                permanentFlags = memory.permanentFlags + "emilia_name_known",
                unlockedMechanics = memory.unlockedMechanics + setOf("MENU", "COMBAT", "DODGE", "MAGIC", "PARTY")
            )
            if (!alreadyCelebrated) {
                awardSkillPoints(PlayableCharacterId.SUBARU, GameBalance.SP_STORY_MILESTONE, "Arc 2 unlocked!")
            }
            val prevRelationships = relationships.toMap()
            npcs.clear()
            npcs.addAll(WorldMaps.initialNpcs(memory.loopCount, memory.permanentFlags))
            quests = NarrativeDatabase.initialQuests(memory.loopCount, memory).toMutableList()
            relationships = NarrativeDatabase.initialRelationships(memory).mapValues { (npcId, fresh) ->
                val prev = prevRelationships[npcId]
                if (prev != null && prev.affinity > fresh.affinity) {
                    fresh.copy(
                        affinity = prev.affinity,
                        note = prev.note.ifBlank { fresh.note }
                    )
                } else fresh
            }.toMutableMap()
            val moonSeq = startCinematic(CutsceneManager.buildMoonIsWatchingEpilogueCutscene())
            _hudState.value = _hudState.value.copy(activeCinematic = moonSeq)
            autoSaveQuick()
        }
        syncHud()
    }

    private fun unlockChar(charId: PlayableCharacterId) {
        unlockMechanics(setOf("MENU", "COMBAT", "DODGE", "MAGIC", "PARTY"))
        if (charId !in memory.unlockedCharacters) {
            val nextSp = memory.skillPoints.toMutableMap().apply {
                if (charId.name !in this) put(charId.name, 2)
            }
            memory = memory.copy(
                unlockedCharacters = memory.unlockedCharacters + charId,
                skillPoints = nextSp
            )
            showToast("${charId.effectiveDisplayName(isEmiliaNameKnown())} joined your playable party!")
        }
    }

    private fun startSideQuest(questId: String) {
        if (quests.any { it.id == questId }) return
        val silverName = NarrativeDatabase.emiliaLabel(memory)
        val q = when (questId) {
            "quest_find_badge" -> QuestState(
                id = questId,
                title = "Recover the Royal Insignia",
                isMain = false,
                description = "Track Felt through the Slums District to recover ${silverName}'s stolen dragon badge.",
                objectiveText = "Search the Slums District & Loot Cellar.",
                maxProgress = 1
            )
            "side_mabeast_hunt" -> QuestState(
                id = questId,
                title = "Forest Trail Mabeast Patrol",
                isMain = false,
                description = "Rem asked for aid clearing Wolgarm mabeasts along the Lugunica Forest Trail.",
                objectiveText = "Defeat 2 Wolgarm Mabeasts on the Forest Trail.",
                maxProgress = 2
            )
            "side_beatrice_folio" -> QuestState(
                id = questId,
                title = "Beatrice's Forbidden Folio",
                isMain = false,
                description = "Find the Torn Library Folio hidden inside a stone chest along the Forest Trail.",
                objectiveText = "Search the eastern Forest Trail chest.",
                maxProgress = 1
            )
            else -> return
        }
        quests.add(q)
    }

    private fun updateQuestProgress(questId: String, add: Int, maxVal: Int, toast: String) {
        val idx = quests.indexOfFirst { it.id == questId }
        if (idx >= 0) {
            val q = quests[idx]
            val wasDone = q.status == QuestStatus.COMPLETED
            val nextProg = (q.progress + add).coerceAtMost(q.maxProgress.coerceAtLeast(maxVal))
            val done = nextProg >= q.maxProgress
            quests[idx] = q.copy(
                progress = nextProg,
                status = if (done) QuestStatus.COMPLETED else QuestStatus.ACTIVE
            )
            if (done && !wasDone) {
                awardSkillPoints(player.activeCharacter, GameBalance.SP_STORY_MILESTONE, q.title)
                showToast(toast)
            }
        }
    }

    // ── INVENTORY & EQUIPMENT (Phase 3) ─────────────────────────────────────────────

    fun addItem(itemId: String, count: Int) {
        val def = NarrativeDatabase.allItems[itemId]
            ?: EquipmentCatalog.get(itemId)?.let { EquipmentCatalog.toInventoryItem(it, count) }
            ?: return
        val idx = inventory.indexOfFirst { it.id == itemId }
        if (idx >= 0) {
            inventory[idx] = inventory[idx].copy(quantity = inventory[idx].quantity + count)
        } else {
            inventory.add(def.copy(quantity = count))
        }
        // Auto-equip first real weapon if Subaru is still bare-handed on pickup of wooden_club
        val eqDef = EquipmentCatalog.get(itemId)
        if (eqDef != null && eqDef.slot == EquipSlot.WEAPON && player.equipped[EquipSlot.WEAPON] in setOf(null, "fists_placeholder")) {
            player.equipped[EquipSlot.WEAPON] = itemId
            refreshSkillAndEquipModifiers()
        }
        syncHud()
    }

    fun equipItem(itemId: String) {
        val def = EquipmentCatalog.get(itemId) ?: return
        if (itemId != "fists_placeholder" && inventory.none { it.id == itemId && it.quantity > 0 }) {
            showToast("You don't own ${def.name}.")
            return
        }
        player.equipped[def.slot] = itemId
        refreshSkillAndEquipModifiers()
        audio.playSfx("ui_confirm")
        showToast("Equipped ${def.name}!")
        syncHud()
    }

    fun unequipSlot(slot: EquipSlot) {
        if (slot == EquipSlot.WEAPON) {
            player.equipped[EquipSlot.WEAPON] = "fists_placeholder"
        } else {
            player.equipped.remove(slot)
        }
        refreshSkillAndEquipModifiers()
        audio.playSfx("ui_move")
        syncHud()
    }

    fun useInventoryItem(itemId: String) {
        val idx = inventory.indexOfFirst { it.id == itemId }
        if (idx < 0) return
        val item = inventory[idx]
        if (EquipmentCatalog.get(itemId) != null) {
            equipItem(itemId)
            return
        }
        if (item.category != ItemCategory.CONSUMABLE) {
            showToast(item.description)
            return
        }
        if (player.potionCooldownTimer > 0f) {
            val sec = kotlin.math.ceil(player.potionCooldownTimer).toInt().coerceAtLeast(1)
            showToast("Potion on cooldown (${sec}s)!")
            audio.playSfx("ui_move")
            return
        }
        if (item.healHp > 0) player.hp = (player.hp + item.healHp).coerceAtMost(player.maxHp)
        if (item.healMp > 0) player.mp = (player.mp + item.healMp).coerceAtMost(player.maxMp)
        player.potionCooldownTimer = GameBalance.POTION_COOLDOWN_SEC
        audio.playSfx("heal")
        if (item.quantity <= 1) inventory.removeAt(idx) else inventory[idx] = item.copy(quantity = item.quantity - 1)
        showToast("Used ${item.name}!")
        syncHud()
    }

    /** Consumes the best available HP-restoring consumable from the quick Action Ring potion flask. */
    fun quickUseHealingItem(): Boolean {
        if (player.potionCooldownTimer > 0f) {
            val sec = kotlin.math.ceil(player.potionCooldownTimer).toInt().coerceAtLeast(1)
            showToast("Potion on cooldown (${sec}s)!")
            audio.playSfx("ui_move")
            return false
        }
        val healingItems = inventory.filter { it.category == ItemCategory.CONSUMABLE && it.healHp > 0 && it.quantity > 0 }
        if (healingItems.isEmpty()) {
            showToast("No healing items left! Visit Bakery, Abble Stall, or Apothecary.")
            audio.playSfx("ui_move")
            return false
        }
        val missingHp = (player.maxHp - player.hp).coerceAtLeast(0)
        if (missingHp <= 0) {
            showToast("HP is already full!")
            audio.playSfx("ui_move")
            return false
        }
        // Pick the smallest item that covers missing HP, otherwise the strongest healing item
        val chosen = healingItems
            .filter { it.healHp >= missingHp }
            .minByOrNull { it.healHp }
            ?: healingItems.maxBy { it.healHp }
        useInventoryItem(chosen.id)
        effects.add(
            CombatEffect(
                id = System.nanoTime(),
                kind = "text",
                x = player.x,
                y = player.y - 36f,
                vy = -22f,
                life = 0.9f,
                maxLife = 0.9f,
                label = "+${chosen.healHp} HP",
                colorHex = 0xFF52F296L
            )
        )
        return true
    }

    // ── SKILL TREE & SPELL LOADOUT (Phase 4) ────────────────────────────────────────

    fun unlockSkillNode(nodeId: String) {
        val node = SkillTreeCatalog.byId[nodeId] ?: return
        val owner = node.branch.owner
        val arc = currentArc()
        if (node.id in memory.unlockedSkills) return
        if (!SkillTreeCatalog.isNodeAvailable(node, memory.unlockedSkills, arc, memory.permanentFlags, worldFlags)) {
            val note = node.gateNote.ifBlank {
                if (node.arc > arc) "Locked until Arc ${node.arc}." else "Unlock prerequisite skill first."
            }
            showToast(note)
            audio.playSfx("ui_move")
            return
        }
        val availSp = memory.skillPoints[owner.name] ?: 0
        if (availSp < node.costSp) {
            showToast("Need ${node.costSp} SP (have $availSp SP).")
            audio.playSfx("ui_move")
            return
        }
        val nextSp = memory.skillPoints.toMutableMap().apply { put(owner.name, availSp - node.costSp) }
        val nextBound = memory.boundSpells.toMutableMap()
        if (node.id == "sub_spirit_contract") {
            nextBound[PlayableCharacterId.SUBARU.name] = "shamak"
        }
        memory = memory.copy(
            skillPoints = nextSp,
            unlockedSkills = memory.unlockedSkills + node.id,
            boundSpells = nextBound
        )
        refreshSkillAndEquipModifiers()
        audio.playSfx("skill_unlock")
        vibrateMs(GameBalance.HAPTIC_HIT_MS)
        showToast("Unlocked ${node.title}: ${node.effectSummary}")
        syncHud()
    }

    fun bindSpell(charId: PlayableCharacterId, spellId: String) {
        val allowed = SkillTreeCatalog.unlockedSpellsFor(charId, memory.unlockedSkills)
        if (allowed.none { it.id == spellId }) {
            showToast("Spell not unlocked yet.")
            return
        }
        val next = memory.boundSpells.toMutableMap().apply { put(charId.name, spellId) }
        memory = memory.copy(boundSpells = next)
        audio.playSfx("ui_confirm")
        val spName = SkillTreeCatalog.allSpells[spellId]?.name ?: spellId
        showToast("Bound $spName to MAGIC button!")
        syncHud()
    }

    // ── TRADING, SELLING & HAGGLING (Phase 5) ───────────────────────────────────────

    private fun effectiveBuyPrice(shopId: String, basePrice: Int): Int {
        val eqStats = EquipmentCatalog.computeStats(player.activeCharacter, player.equipped)
        val charmDisc = if (eqStats.hasShopDiscount) -GameBalance.APPA_CHARM_DISCOUNT else 0f
        val haggle = haggleDeltaByShop[shopId] ?: 0f
        val mult = (1f + charmDisc + haggle).coerceIn(0.65f, 1.25f)
        return (basePrice * mult).roundToInt().coerceAtLeast(1)
    }

    fun computeSellPrice(shopId: String, item: InventoryItem): Int {
        if (item.category == ItemCategory.QUEST || item.category == ItemCategory.MEMORY_RELIC || item.priceCopper <= 0) {
            return 0
        }
        if (shopId == "kadomon_stand" && item.id == "mabeast_fang") {
            val haggleBonus = if ((haggleDeltaByShop[shopId] ?: 0f) < 0f) GameBalance.HAGGLE_SUCCESS_DISCOUNT else 0f
            return (item.priceCopper * (GameBalance.KADOMON_FANG_PREMIUM_PCT + haggleBonus)).roundToInt().coerceAtLeast(1)
        }
        var rate = GameBalance.SELL_REFUND_PCT
        if (shopId == "rom_fence") rate += GameBalance.ROM_FENCE_BONUS_PCT
        val haggle = haggleDeltaByShop[shopId] ?: 0f
        if (haggle < 0f) rate += GameBalance.HAGGLE_SUCCESS_DISCOUNT
        else if (haggle > 0f) rate -= GameBalance.HAGGLE_FAIL_PENALTY
        return (item.priceCopper * rate.coerceIn(0.30f, 0.85f)).roundToInt().coerceAtLeast(1)
    }

    fun isItemEquipped(itemId: String): Boolean = itemId in player.equipped.values

    private fun merchantNpcForShop(shopId: String): NpcId? = when (shopId) {
        "kadomon_stand" -> NpcId.KADOMON
        "rom_fence" -> NpcId.ROM
        "bazaar_apothecary", "plaza_armory", "plaza_bakery", "plaza_curio", "plaza_tea",
        "plaza_caravan", "plaza_tailor", "plaza_florist", "plaza_provisions",
        "carriage_trader" -> NpcId.MERCHANT
        else -> null
    }

    private fun haggleMinAffinity(shopId: String): Int = when (shopId) {
        "kadomon_stand" -> GameBalance.HAGGLE_AFFINITY_KADOMON
        "rom_fence" -> GameBalance.HAGGLE_AFFINITY_ROM
        else -> 50
    }

    fun canHaggleAtShop(shopId: String): Boolean {
        if (shopId in haggleDeltaByShop) return false
        val npc = merchantNpcForShop(shopId) ?: return false
        val aff = relationships[npc]?.affinity ?: 0
        return aff >= haggleMinAffinity(shopId)
    }

    fun attemptHaggle(shopId: String): TradeResult {
        if (shopId in haggleDeltaByShop) {
            return TradeResult(false, "Already haggled with this merchant in Loop ${memory.loopCount}.")
        }
        val npc = merchantNpcForShop(shopId)
            ?: return TradeResult(false, "Cannot haggle here.")
        val aff = relationships[npc]?.affinity ?: 0
        val minAff = haggleMinAffinity(shopId)
        if (aff < minAff) {
            val msg = "Requires $minAff affinity with ${npc.displayName} (currently $aff)."
            showToast(msg)
            return TradeResult(false, msg)
        }
        val modernBonus = if (combatController.skillModifiers.modernKnowledge) 0.25f else 0f
        val chance = (0.48f + (aff - minAff) * 0.008f + modernBonus).coerceIn(0.35f, 0.92f)
        val success = Random.nextFloat() < chance
        return if (success) {
            haggleDeltaByShop[shopId] = -GameBalance.HAGGLE_SUCCESS_DISCOUNT
            val note = "Haggle won! -15% buy / +15% sell this loop."
            haggleNoteByShop[shopId] = note
            audio.playSfx("coin_sell")
            showTradePopup("HAGGLE -15%!")
            showToast(note)
            syncHud()
            TradeResult(true, note)
        } else {
            haggleDeltaByShop[shopId] = GameBalance.HAGGLE_FAIL_PENALTY
            val note = "Haggle backfired! Prices +5% this loop."
            haggleNoteByShop[shopId] = note
            audio.playSfx("ui_move")
            showTradePopup("PRICES +5%")
            showToast(note)
            syncHud()
            TradeResult(false, note)
        }
    }

    fun buyShopItem(item: InventoryItem) {
        val shopId = _hudState.value.activeShopId ?: "kadomon_stand"
        val price = effectiveBuyPrice(shopId, item.priceCopper)
        if (copperCoins < price) {
            audio.playSfx("ui_move")
            showToast("Not enough Copper Coins! Need ${price}c.")
            return
        }
        copperCoins -= price
        addItem(item.id, 1)
        audio.playSfx("coin_buy")
        showTradePopup("-${price}c")
        showToast("Purchased ${item.name} for ${price}c!")
        syncHud()
    }

    fun sellInventoryItem(itemId: String): TradeResult {
        val shopId = _hudState.value.activeShopId ?: return TradeResult(false, "No shop open.")
        val idx = inventory.indexOfFirst { it.id == itemId }
        if (idx < 0) return TradeResult(false, "Item not in satchel.")
        val item = inventory[idx]
        if (item.category == ItemCategory.QUEST || item.category == ItemCategory.MEMORY_RELIC) {
            showToast("Cannot sell quest or memory items!")
            return TradeResult(false, "Protected item.")
        }
        if (isItemEquipped(itemId) && item.quantity <= 1) {
            showToast("Unequip ${item.name} before selling your only copy!")
            return TradeResult(false, "Item equipped.")
        }
        val payout = computeSellPrice(shopId, item)
        if (payout <= 0) {
            showToast("Merchant won't buy ${item.name}.")
            return TradeResult(false, "Zero value.")
        }
        copperCoins += payout
        if (item.quantity <= 1) inventory.removeAt(idx)
        else inventory[idx] = item.copy(quantity = item.quantity - 1)
        audio.playSfx("coin_sell")
        showTradePopup("+${payout}c")
        val note = if (shopId == "kadomon_stand" && item.id == "mabeast_fang") {
            "Kadomon: \"Heh, keep quiet about this fang—here's +${payout}c!\""
        } else {
            "Sold ${item.name} for +${payout}c!"
        }
        showToast(note)
        syncHud()
        return TradeResult(true, note, payout)
    }

    private fun buildShopStock(shopId: String?): List<ShopStockEntry> {
        if (shopId == null) return emptyList()
        val phase = TimePhase.fromHour(gameHour)
        val raw = NarrativeDatabase.getDynamicShopItems(shopId, memory.loopCount, phase, memory.permanentFlags)
        val knowsDeals = combatController.skillModifiers.modernKnowledge
        return raw.map { item ->
            val eff = effectiveBuyPrice(shopId, item.priceCopper)
            val goodDeal = knowsDeals && (
                eff < item.priceCopper ||
                    (shopId == "rom_fence" && item.id in setOf("iron_pipe", "worn_leather_jacket")) ||
                    (shopId == "kadomon_stand" && item.id == "appa_charm")
                )
            val tag = when {
                goodDeal -> "GOOD DEAL"
                shopId == "rom_fence" && item.id == "iron_pipe" -> "FENCED"
                item.category == ItemCategory.WEAPON || item.category == ItemCategory.ARMOR || item.category == ItemCategory.ACCESSORY -> "GEAR"
                else -> ""
            }
            ShopStockEntry(item = item, effectivePrice = eff, isGoodDeal = goodDeal, tag = tag)
        }
    }

    private fun showTradePopup(text: String) {
        tradePopupTimer = 1.6f
        _hudState.value = _hudState.value.copy(tradePopup = text)
    }

    fun openMenu(tab: String?) {
        audio.playSfx(if (tab != null) "ui_confirm" else "ui_move")
        _hudState.value = _hudState.value.copy(
            openMenuTab = tab,
            activeShopId = if (tab == "SHOP") _hudState.value.activeShopId else null
        )
        syncHud()
    }

    // ── SAVES, ROTATING BACKUPS, EXPORT & IMPORT (Phase 6) ──────────────────────────

    private fun buildCurrentPayload(): FullSavePayload = FullSavePayload(
        world = WorldSnapshot(
            currentMapId = currentMapId,
            checkpointMapId = checkpointMapId,
            checkpointX = checkpointX,
            checkpointY = checkpointY,
            gameHour = gameHour,
            weather = weather,
            copperCoins = copperCoins,
            worldFlags = worldFlags.toSet(),
            inventory = inventory.toList(),
            quests = quests.toList(),
            relationships = relationships.toMap(),
            openedChestIds = props.filter { it.opened }.map { it.id }.toSet(),
            defeatedEnemyIds = enemies.filter { it.defeated }.map { it.id }.toSet(),
            equipped = player.equipped.entries.associate { it.key.name to it.value }
        ),
        memory = memory,
        playerX = player.x,
        playerY = player.y,
        hp = player.hp,
        mp = player.mp,
        activeCharacter = player.activeCharacter,
        playTimeSeconds = playTimeSeconds
    )

    private fun applyLoadedPayload(p: FullSavePayload, banner: String) {
        memory = p.memory
        currentMapId = p.world.currentMapId
        checkpointMapId = p.world.checkpointMapId
        checkpointX = p.world.checkpointX
        checkpointY = p.world.checkpointY
        gameHour = p.world.gameHour
        weather = p.world.weather
        copperCoins = p.world.copperCoins
        worldFlags = p.world.worldFlags.toMutableSet()
        inventory = p.world.inventory.toMutableList()
        quests = p.world.quests.toMutableList()
        relationships = p.world.relationships.toMutableMap()
        playTimeSeconds = p.playTimeSeconds

        player.equipped.clear()
        p.world.equipped.forEach { (slotName, itemId) ->
            val slot = runCatching { EquipSlot.valueOf(slotName) }.getOrNull() ?: return@forEach
            if (itemId in EquipmentCatalog.all) {
                player.equipped[slot] = itemId
            }
        }
        if (EquipSlot.WEAPON !in player.equipped) {
            player.equipped[EquipSlot.WEAPON] = "fists_placeholder"
        }

        if (memory.unlockedMechanics.isEmpty() && (memory.loopCount > 1 || worldFlags.isNotEmpty() || currentMapId != MapId.ROYAL_PLAZA)) {
            memory = memory.copy(unlockedMechanics = setOf("MENU", "COMBAT", "DODGE", "MAGIC", "PARTY"))
        }

        props.clear()
        props.addAll(WorldMaps.initialProps().map { prop ->
            if (prop.id in p.world.openedChestIds) prop.copy(opened = true) else prop
        })
        npcs.clear()
        npcs.addAll(WorldMaps.initialNpcs(memory.loopCount, memory.permanentFlags).onEach {
            it.patrolPauseTimer = Random.nextFloat() * 2.6f + 1.0f
        })
        cityLifeController.reset(gameHour)
        enemies.clear()
        enemies.addAll(WorldMaps.initialEnemies(memory.loopCount, memory.permanentFlags).map { e ->
            if (e.id in p.world.defeatedEnemyIds) e.copy(defeated = true, hp = 0) else e
        })

        player.x = p.playerX
        player.y = p.playerY
        applyCharacterStats(p.activeCharacter, restoreFull = false)
        combatController.resetPlayerCombatState(player)
        player.hp = p.hp.coerceIn(1, player.maxHp)
        player.mp = p.mp.coerceIn(0, player.maxMp)
        seedWeatherParticles()
        cinematicDirector.cancelWithoutCallbacks()
        _hudState.value = _hudState.value.copy(
            screen = ScreenRoute.PLAYING,
            openMenuTab = null,
            dialogue = null,
            activeCinematic = null
        )
        syncMusicTheme()
        syncHud()
        showToast(banner)
    }

    fun saveToSlot(slotId: Int, label: String) {
        viewModelScope.launch {
            repository.saveToSlot(slotId, label, buildCurrentPayload(), rotateBackup = slotId in 1..3)
            if (slotId != 0) {
                audio.playSfx("save_crystal")
                showToast("Saved to $label! (Previous copy rotated to backups)")
            }
        }
    }

    fun loadFromSlot(slotId: Int) {
        viewModelScope.launch {
            val p = repository.loadFromSlot(slotId) ?: return@launch
            audio.playSfx("ui_confirm")
            applyLoadedPayload(p, "Loaded Loop ${p.memory.loopCount} — ${p.world.currentMapId.displayName}")
        }
    }

    fun restoreBackup(backupId: Long) {
        viewModelScope.launch {
            val p = repository.loadBackup(backupId) ?: run {
                showToast("Backup snapshot could not be read.")
                return@launch
            }
            audio.playSfx("save_crystal")
            applyLoadedPayload(p, "Restored backup: Loop ${p.memory.loopCount} — ${p.world.currentMapId.displayName}")
        }
    }

    fun deleteBackup(backupId: Long) {
        viewModelScope.launch {
            repository.deleteBackup(backupId)
            audio.playSfx("ui_move")
            showToast("Backup snapshot deleted.")
        }
    }

    fun exportCurrentSaveJson(): String = repository.exportPayloadJson(buildCurrentPayload())

    fun importSaveJson(raw: String): ImportValidationResult {
        val result = SaveRepository.validateAndImportJson(raw)
        if (result.payload != null) {
            audio.playSfx("save_crystal")
            val warnNote = if (result.warnings.isNotEmpty()) " (${result.warnings.size} warning(s))" else ""
            applyLoadedPayload(result.payload, "Imported save: Loop ${result.payload.memory.loopCount}$warnNote")
            autoSaveQuick()
        } else {
            audio.playSfx("ui_move")
        }
        return result
    }

    private fun autoSaveQuick() {
        saveToSlot(0, "Auto-Save (Loop ${memory.loopCount})")
    }

    fun updateSettings(newSettings: GameSettings) {
        viewModelScope.launch { repository.updateSettings(newSettings) }
    }

    private fun applyNpcSchedules(phase: TimePhase) {
        for (npc in npcs) {
            val spot = npc.schedules.firstOrNull { it.phase == phase } ?: continue
            npc.mapId = spot.mapId
            npc.homeX = spot.x
            npc.homeY = spot.y
            npc.x = spot.x
            npc.y = spot.y
            npc.facing = spot.facing
            npc.isMoving = false
            npc.patrolPauseTimer = 2.0f
        }
    }

    private fun seedWeatherParticles() {
        weatherParticles.clear()
        val map = WorldMaps.getMap(currentMapId)
        val count = if (map.isInterior) 12 else 45
        for (i in 0 until count) {
            weatherParticles.add(
                WeatherParticle(
                    x = Random.nextFloat() * map.worldWidth,
                    y = Random.nextFloat() * map.worldHeight,
                    vx = Random.nextFloat() * 14f - 7f,
                    vy = Random.nextFloat() * 25f + 15f,
                    size = Random.nextFloat() * 2f + 1.5f,
                    alpha = Random.nextFloat() * 0.6f + 0.25f,
                    life = Random.nextFloat() * 4f + 1f
                )
            )
        }
    }

    private fun tickWeather(dt: Float, map: com.example.game.graphics.GameMapData) {
        for (p in weatherParticles) {
            when (weather) {
                WeatherType.LIGHT_RAIN, WeatherType.HEAVY_RAIN -> {
                    p.x -= 40f * dt
                    p.y += 220f * dt
                }
                WeatherType.MANA_SNOW -> {
                    p.x += sin(worldAnimTime + p.y * 0.04f) * 14f * dt
                    p.y += 28f * dt
                }
                else -> {
                    p.x += sin(worldAnimTime * 1.3f + p.y * 0.05f) * 10f * dt
                    p.y -= 10f * dt
                }
            }
            if (p.x < 0f) p.x += map.worldWidth
            if (p.x > map.worldWidth) p.x -= map.worldWidth
            if (p.y < 0f) p.y += map.worldHeight
            if (p.y > map.worldHeight) p.y -= map.worldHeight
        }
    }

    private fun spawnEffect(
        kind: String,
        x: Float,
        y: Float,
        vx: Float = 0f,
        vy: Float = 0f,
        angle: Float = 0f,
        radius: Float = 24f,
        damage: Int = 0,
        fromPlayer: Boolean = true,
        isMagic: Boolean = false,
        colorHex: Long = 0xFFFFFFFF,
        label: String = "",
        life: Float = 0.35f
    ) {
        effects.add(
            CombatEffect(
                id = effectSeq++,
                kind = kind,
                x = x,
                y = y,
                vx = vx,
                vy = vy,
                angle = angle,
                radius = radius,
                damage = damage,
                fromPlayer = fromPlayer,
                isMagic = isMagic,
                colorHex = colorHex,
                label = label,
                life = life,
                maxLife = life
            )
        )
    }

    fun showToast(msg: String) {
        toastTimer = 3.2f
        _hudState.value = _hudState.value.copy(toastMessage = msg)
    }

    private fun computeInteractionPrompt(): String? {
        if (currentMapId == MapId.ROYAL_PLAZA) {
            val fleeKid = cityLifeController.nearestFleeingKid(player.x, player.y)
            if (fleeKid != null) {
                return "Catch ${fleeKid.name}! (+${fleeKid.stolenCoins}c)"
            }
        }
        val nearNpc = npcs.filter { it.mapId == currentMapId && !isNpcHiddenByStory(it.id) }
            .minByOrNull { hypot(it.x - player.x, it.y - player.y) }
        if (nearNpc != null && hypot(nearNpc.x - player.x, nearNpc.y - player.y) <= 58f) {
            return "Talk: ${nearNpc.id.effectiveDisplayName(isEmiliaNameKnown())}"
        }
        if (currentMapId == MapId.ROYAL_PLAZA) {
            val nearCarriage = cityLifeController.nearestTradingCarriage(player.x, player.y)
            if (nearCarriage != null) {
                return "Trade: ${nearCarriage.name}"
            }
        }
        val nearProp = props.filter { it.mapId == currentMapId && isInteractiveProp(it.type) }
            .minByOrNull { hypot(it.x - player.x, it.y - player.y) }
        if (nearProp != null && hypot(nearProp.x - player.x, nearProp.y - player.y) <= 58f) {
            return when (nearProp.type) {
                PropType.CHEST -> if (nearProp.opened) "Opened Chest" else "Open ${nearProp.label}"
                PropType.DOOR_PORTAL -> nearProp.label
                PropType.SAVE_CRYSTAL -> "Save & Heal"
                PropType.NOTICE_BOARD -> "Read Notice Board"
                PropType.STALL_ABBLE, PropType.STALL_POTION,
                PropType.STALL_CARAVAN_WAGON, PropType.STALL_CANVAS_BOOTH,
                PropType.STALL_ARMORY_TENT, PropType.STALL_FLORIST_CANOPY -> "Browse ${nearProp.label}"
                else -> null
            }
        }
        if (currentMapId == MapId.ROYAL_PLAZA) {
            val nearCit = cityLifeController.nearestOutdoorCitizen(player.x, player.y)
            if (nearCit != null) {
                return "Talk: ${nearCit.name} (${nearCit.species.label})"
            }
        }
        return null
    }

    private fun computeEncounterHint(): String? {
        val nearestHostile = enemies.filter { it.mapId == currentMapId && !it.defeated }
            .minByOrNull { hypot(it.x - player.x, it.y - player.y) } ?: return null
        if (hypot(nearestHostile.x - player.x, nearestHostile.y - player.y) > 210f) return null
        return BestiaryRepository.getEncounterHint(nearestHostile.archetype, memory.bestiaryUnlocked)
    }

    private fun syncHud() {
        val activeMain = quests.firstOrNull { it.isMain && it.status == QuestStatus.ACTIVE }
            ?: quests.firstOrNull { it.status == QuestStatus.ACTIVE }
            ?: quests.firstOrNull()
        val boss = enemies.firstOrNull {
            it.mapId == currentMapId && !it.defeated &&
                (it.archetype == EnemyArchetype.ELSA_BOSS || it.archetype == EnemyArchetype.WOLGARM_ALPHA)
        }
        val unlockedMech = memory.unlockedMechanics
        val phase = TimePhase.fromHour(gameHour)
        val activeShop = _hudState.value.activeShopId
        val magicUnlockedForChar = SkillTreeCatalog.isMagicButtonUnlocked(player.activeCharacter, memory.unlockedSkills)
        val boundSpellId = memory.boundSpells[player.activeCharacter.name]
            ?: SkillTreeCatalog.unlockedSpellsFor(player.activeCharacter, memory.unlockedSkills).firstOrNull()?.id
        val spellLabel = if (magicUnlockedForChar) {
            boundSpellId?.let { SkillTreeCatalog.allSpells[it]?.shortLabel } ?: "MAGIC"
        } else {
            "LOCKED"
        }
        val activeNodeLabel = player.activeMoveId?.let { ComboTable.nodes[it]?.displayName } ?: ""
        val rateMult = activeShop?.let {
            val eq = EquipmentCatalog.computeStats(player.activeCharacter, player.equipped)
            val d = (if (eq.hasShopDiscount) -GameBalance.APPA_CHARM_DISCOUNT else 0f) + (haggleDeltaByShop[it] ?: 0f)
            "${((1f + d) * 100f).roundToInt()}%"
        } ?: "100%"

        val guidance = NarrativeDatabase.resolveObjectiveAndWaypoint(
            loop = memory.loopCount,
            currentMapId = currentMapId,
            worldFlags = worldFlags,
            memory = memory,
            npcs = npcs,
            props = props
        )
        // Keep main quest card progress & objective synced in real time
        val mainIdx = quests.indexOfFirst { it.id == "main_vol1" && it.status == QuestStatus.ACTIVE }
        if (mainIdx >= 0 && "epilogue_completed" !in memory.permanentFlags) {
            val mq = quests[mainIdx]
            if (mq.progress != guidance.step || mq.objectiveText != guidance.objectiveText || mq.maxProgress != guidance.total) {
                quests[mainIdx] = mq.copy(
                    progress = guidance.step.coerceIn(0, guidance.total),
                    maxProgress = guidance.total,
                    objectiveText = guidance.objectiveText
                )
            }
        }
        val mansionIdx = quests.indexOfFirst { it.id == "main_mansion" }
        if (mansionIdx >= 0 && "epilogue_completed" in memory.permanentFlags) {
            val metCount = listOf("met_rem_act2", "met_ram_act2", "met_beatrice_act2")
                .count { it in worldFlags || it in memory.permanentFlags }
            val mq = quests[mansionIdx]
            val targetStatus = if (metCount >= 3) QuestStatus.COMPLETED else QuestStatus.ACTIVE
            val targetObj = if (metCount >= 3) {
                "Greeted Rem, Ram & Beatrice! Patrol the Forest Trail."
            } else guidance.objectiveText
            if (mq.progress != metCount || mq.status != targetStatus || mq.objectiveText != targetObj) {
                quests[mansionIdx] = mq.copy(
                    progress = metCount,
                    status = targetStatus,
                    objectiveText = targetObj
                )
            }
        }

        val effectiveHour = cinematicDirector.hourOverride ?: gameHour
        val effectivePhase = TimePhase.fromHour(effectiveHour)
        _hudState.value = _hudState.value.copy(
            activeCinematic = cinematicDirector.buildUiState(),
            mapId = currentMapId,
            mapDisplayName = currentMapId.displayName,
            activeCharacter = player.activeCharacter,
            unlockedCharacters = memory.unlockedCharacters.toList(),
            hp = player.hp,
            maxHp = player.maxHp,
            mp = player.mp,
            maxMp = player.maxMp,
            stamina = player.stamina,
            maxStamina = player.maxStamina,
            staminaRatio = (player.stamina / player.maxStamina.coerceAtLeast(1f)).coerceIn(0f, 1f),
            guardRatio = (player.guardMeter / player.maxGuardMeter.coerceAtLeast(1f)).coerceIn(0f, 1f),
            guardCooldownSec = player.guardCooldownTimer,
            guardCooldownMax = GameBalance.GUARD_SUCCESS_COOLDOWN_SEC,
            potionCooldownSec = player.potionCooldownTimer,
            potionCooldownMax = GameBalance.POTION_COOLDOWN_SEC,
            staminaLowFlash = player.staminaFlashTimer > 0f,
            magicLowFlash = magicFlashTimer > 0f,
            isGrabbed = player.combatActionState == CombatActionState.GRABBED,
            grabEscapeRatio = (player.grabMashCount.toFloat() / GameBalance.GRAB_MASH_REQUIRED).coerceIn(0f, 1f),
            riposteActive = player.riposteTimer > 0f,
            comboCount = player.comboCount,
            comboDamage = player.comboDamage,
            comboGrade = ComboGrade.fromHits(player.comboCount),
            activeMoveLabel = activeNodeLabel,
            magicLocked = !magicUnlockedForChar,
            magicSpellLabel = spellLabel,
            specialCooldownRatio = (player.specialCooldown / 2.6f).coerceIn(0f, 1f),
            copperCoins = copperCoins,
            loopCount = memory.loopCount,
            totalDeaths = memory.totalDeaths,
            currentArc = currentArc(),
            gameHour = effectiveHour,
            timePhase = effectivePhase,
            weather = weather,
            interactionPrompt = computeInteractionPrompt(),
            encounterHint = computeEncounterHint(),
            activeQuestTitle = activeMain?.title ?: "Explore Lugunica",
            activeQuestObjective = guidance.objectiveText,
            bossName = boss?.name,
            bossHp = boss?.hp ?: 0,
            bossMaxHp = boss?.maxHp ?: 0,
            bossPhase = boss?.phase ?: 1,
            bossCoatActive = (boss?.magicShieldCharges ?: 0) > 0,
            bossWinded = (boss?.windedTimer ?: 0f) > 0f,
            shopStock = buildShopStock(activeShop),
            shopCanSell = activeShop != null,
            shopRateLabel = rateMult,
            shopHaggleAvailable = activeShop != null && canHaggleAtShop(activeShop),
            shopHaggleNote = activeShop?.let { haggleNoteByShop[it] },
            shopApothecaryDrained = activeShop != null && NarrativeDatabase.isApothecaryDrainedByFelt(activeShop, memory.loopCount, phase),
            equipped = player.equipped.toMap(),
            quests = quests.toList(),
            inventory = inventory.toList(),
            relationships = relationships.values.toList(),
            persistentMemory = memory,
            worldFlags = worldFlags.toSet(),
            playerWorldX = player.x,
            playerWorldY = player.y,
            isBlocking = player.isBlocking,
            menuUnlocked = "MENU" in unlockedMech,
            combatUnlocked = "COMBAT" in unlockedMech,
            dodgeUnlocked = "DODGE" in unlockedMech,
            magicUnlocked = "MAGIC" in unlockedMech,
            partySwitchUnlocked = "PARTY" in unlockedMech,
            emiliaNameKnown = isEmiliaNameKnown(),
            storyStep = guidance.step,
            storyStepTotal = guidance.total,
            storyChapterLabel = guidance.chapterLabel,
            waypointMapId = guidance.targetMapId,
            waypointX = guidance.targetX,
            waypointY = guidance.targetY,
            waypointLabel = guidance.targetLabel,
            waypointNpcId = guidance.targetNpcId,
            waypointPortalId = guidance.targetPortalId,
            waypointCrossMapHint = guidance.crossMapHint
        )
    }

    override fun onCleared() {
        super.onCleared()
        audio.release()
        musicManager.release()
    }
}
