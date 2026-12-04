package com.example.game.engine

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.data.FullSavePayload
import com.example.game.data.NarrativeDatabase
import com.example.game.data.SaveRepository
import com.example.game.data.SaveSlotEntity
import com.example.game.graphics.WorldMaps
import com.example.game.model.ActiveDialogueState
import com.example.game.model.AnimState
import com.example.game.model.CombatEffect
import com.example.game.model.DialogueChoice
import com.example.game.model.DialogueNode
import com.example.game.model.Direction8
import com.example.game.model.EnemyArchetype
import com.example.game.model.EnemyRuntime
import com.example.game.model.GameSettings
import com.example.game.model.HudUiState
import com.example.game.model.InventoryItem
import com.example.game.model.ItemCategory
import com.example.game.model.MapId
import com.example.game.model.NpcId
import com.example.game.model.NpcRuntime
import com.example.game.model.PersistentMemory
import com.example.game.model.PlayerRuntime
import com.example.game.model.PlayableCharacterId
import com.example.game.model.PropType
import com.example.game.model.QuestState
import com.example.game.model.QuestStatus
import com.example.game.model.RelationshipState
import com.example.game.model.ScreenRoute
import com.example.game.model.TimePhase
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
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

class GameEngine(application: Application) : AndroidViewModel(application) {

    private val repository = SaveRepository(application)
    val audio = AudioEngine()

    val saveSlots: StateFlow<List<SaveSlotEntity>> = repository.saveSlots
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
    private var stepAudioTimer: Float = 0f
    private var dialogueCharAccum: Float = 0f

    private var hasAnySaveCache: Boolean = false

    init {
        com.example.game.graphics.PixelArtSprites.init(application.resources)
        viewModelScope.launch {
            settings.collect { s ->
                audio.musicEnabled = s.musicEnabled
                audio.sfxEnabled = s.sfxEnabled
                audio.musicVolume = s.musicVolume
                audio.sfxVolume = s.sfxVolume
            }
        }
        viewModelScope.launch {
            saveSlots.collect { slots ->
                hasAnySaveCache = slots.isNotEmpty()
            }
        }
        audio.startMusic("menu")
        startGameLoop()
    }

    fun hasSavedGame(): Boolean = hasAnySaveCache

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

    fun startNewGame() {
        memory = PersistentMemory(unlockedMechanics = emptySet())
        playTimeSeconds = 0L
        initWorldForLoop(loop = 1, isReset = false)
        _hudState.value = _hudState.value.copy(
            screen = ScreenRoute.PLAYING,
            activeCutscene = NarrativeDatabase.buildIntroTruckCutscene()
        )
        audio.startMusic(currentMapId.ambientTheme)
    }

    fun advanceCutscene() {
        val seq = _hudState.value.activeCutscene ?: return
        if (seq.slideIndex + 1 < seq.slides.size) {
            _hudState.value = _hudState.value.copy(
                activeCutscene = seq.copy(slideIndex = seq.slideIndex + 1)
            )
        } else {
            completeCutscene(seq)
        }
    }

    fun skipCutscene() {
        val seq = _hudState.value.activeCutscene ?: return
        completeCutscene(seq)
    }

    private fun completeCutscene(seq: com.example.game.model.CutsceneSequence) {
        seq.onFinishMemoryFlag?.let { flag ->
            memory = memory.copy(permanentFlags = memory.permanentFlags + flag)
        }
        _hudState.value = _hudState.value.copy(activeCutscene = null)
        if (seq.onFinishMemoryFlag == "emilia_name_known") {
            quests = NarrativeDatabase.initialQuests(memory.loopCount, memory).toMutableList()
            relationships = NarrativeDatabase.initialRelationships(memory).toMutableMap()
        }
        seq.onFinishToast?.let { showToast(it) }
        syncHud()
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
        _hudState.value = _hudState.value.copy(
            screen = ScreenRoute.MAIN_MENU,
            openMenuTab = null,
            dialogue = null,
            activeCutscene = null
        )
        audio.startMusic("menu")
    }

    private fun initWorldForLoop(loop: Int, isReset: Boolean) {
        currentMapId = if ("epilogue_completed" in memory.permanentFlags) {
            checkpointMapId
        } else {
            MapId.ROYAL_PLAZA
        }
        player.x = if (currentMapId == MapId.ROYAL_PLAZA) 512f else checkpointX
        player.y = if (currentMapId == MapId.ROYAL_PLAZA) 448f else checkpointY
        player.activeCharacter = PlayableCharacterId.SUBARU
        applyCharacterStats(PlayableCharacterId.SUBARU, restoreFull = true)
        player.animState = AnimState.IDLE
        player.facing = Direction8.S
        player.deadTimer = 0f
        player.hurtTimer = 0f
        player.invulnTimer = 0f

        worldFlags.clear()
        if (!isReset) {
            copperCoins = 25
            inventory = NarrativeDatabase.initialInventory().toMutableList()
        } else {
            // Preserve persistent memory relics across Return by Death!
            val persistentItems = inventory.filter { it.isPersistentMemory }
            inventory = NarrativeDatabase.initialInventory().toMutableList()
            persistentItems.forEach { pItem ->
                if (inventory.none { it.id == pItem.id }) {
                    inventory.add(pItem)
                }
            }
            copperCoins = copperCoins.coerceAtLeast(25)
        }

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
        npcs.clear()
        npcs.addAll(WorldMaps.initialNpcs(loop, memory.permanentFlags))
        enemies.clear()
        enemies.addAll(WorldMaps.initialEnemies(loop, memory.permanentFlags))
        effects.clear()
        seedWeatherParticles()
        syncHud()
    }

    private fun applyCharacterStats(charId: PlayableCharacterId, restoreFull: Boolean = false) {
        val hpRatio = if (player.maxHp > 0) player.hp.toFloat() / player.maxHp else 1f
        val mpRatio = if (player.maxMp > 0) player.mp.toFloat() / player.maxMp else 1f
        player.activeCharacter = charId
        player.maxHp = charId.maxHp
        player.maxMp = charId.maxMp
        player.hp = if (restoreFull) charId.maxHp else (charId.maxHp * hpRatio).toInt().coerceIn(1, charId.maxHp)
        player.mp = if (restoreFull) charId.maxMp else (charId.maxMp * mpRatio).toInt().coerceIn(0, charId.maxMp)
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
                        if (ui.activeCutscene != null) {
                            // Pause world simulation during fullscreen cutscenes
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
                    }
                }
                _frameTick.value = _frameTick.value + 1L
                delay(16L)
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

        // Advance clock slowly (1 game hour per ~50 real seconds)
        val prevPhase = TimePhase.fromHour(gameHour)
        gameHour = (gameHour + dt * 0.02f) % 24f
        val newPhase = TimePhase.fromHour(gameHour)
        if (prevPhase != newPhase) {
            applyNpcSchedules(newPhase)
            if (newPhase == TimePhase.DUSK && weather == WeatherType.CLEAR && currentMapId != MapId.ROSWALL_COURTYARD) {
                weather = WeatherType.LIGHT_RAIN
            } else if (currentMapId == MapId.ROSWALL_COURTYARD && newPhase == TimePhase.NIGHT) {
                weather = WeatherType.MANA_SNOW
            }
        }

        // Player death animation countdown -> Return by Death!
        if (player.animState == AnimState.DEAD) {
            player.deadTimer -= dt
            if (player.deadTimer <= 0f) {
                val cause = _hudState.value.deathCause.ifBlank { "Defeated in Lugunica" }
                triggerReturnByDeath(cause)
            }
            return
        }

        // Cooldowns & timers
        if (player.attackCooldown > 0f) player.attackCooldown = (player.attackCooldown - dt).coerceAtLeast(0f)
        if (player.attackAnimTimer > 0f) player.attackAnimTimer = (player.attackAnimTimer - dt).coerceAtLeast(0f)
        if (player.specialCooldown > 0f) player.specialCooldown = (player.specialCooldown - dt).coerceAtLeast(0f)
        if (player.dodgeTimer > 0f) player.dodgeTimer = (player.dodgeTimer - dt).coerceAtLeast(0f)
        if (player.dodgeCooldown > 0f) player.dodgeCooldown = (player.dodgeCooldown - dt).coerceAtLeast(0f)
        if (player.invulnTimer > 0f) player.invulnTimer = (player.invulnTimer - dt).coerceAtLeast(0f)
        if (player.hurtTimer > 0f) player.hurtTimer = (player.hurtTimer - dt).coerceAtLeast(0f)

        // Passive MP & Stamina regeneration
        if (!isSprinting) {
            player.stamina = (player.stamina + dt * 24f).coerceAtMost(100f)
        }
        if (player.mp < player.maxMp) {
            // Subtle slow mana recovery
            if ((worldAnimTime * 10).toInt() % 15 == 0 && Random.nextFloat() < dt * 2f) {
                player.mp = (player.mp + 1).coerceAtMost(player.maxMp)
            }
        }

        // Player movement
        val map = WorldMaps.getMap(currentMapId)
        val rawMx = (joyX + keyMoveX).coerceIn(-1f, 1f)
        val rawMy = (joyY + keyMoveY).coerceIn(-1f, 1f)
        val mag = hypot(rawMx, rawMy)
        val nx = if (mag > 1f) rawMx / mag else rawMx
        val ny = if (mag > 1f) rawMy / mag else rawMy

        if (player.dodgeTimer > 0f) {
            val dashSpeed = player.activeCharacter.speed * 2.35f
            moveEntityWithCollision(map, player.facing.dx * dashSpeed * dt, player.facing.dy * dashSpeed * dt)
            player.animState = AnimState.DODGE
        } else if (mag > 0.12f) {
            val sprintActive = isSprinting && player.stamina > 4f && !player.isBlocking
            if (sprintActive) player.stamina = (player.stamina - dt * 28f).coerceAtLeast(0f)
            val speedMult = when {
                player.isBlocking -> 0.45f
                sprintActive -> 1.55f
                else -> 1.0f
            }
            val moveSpeed = player.activeCharacter.speed * speedMult
            moveEntityWithCollision(map, nx * moveSpeed * dt, ny * moveSpeed * dt)
            player.facing = Direction8.fromVector(nx, ny, player.facing)
            if (player.hurtTimer <= 0f && player.attackAnimTimer <= 0f) {
                player.animState = if (sprintActive) AnimState.RUN else AnimState.WALK
            }
            stepAudioTimer -= dt
            if (stepAudioTimer <= 0f) {
                stepAudioTimer = if (sprintActive) 0.22f else 0.34f
                audio.playSfx("step")
            }
        } else {
            if (player.hurtTimer <= 0f && player.attackAnimTimer <= 0f) {
                player.animState = AnimState.IDLE
            }
        }
        if (player.hurtTimer > 0f) player.animState = AnimState.HURT
        else if (player.attackAnimTimer > 0f) player.animState = AnimState.ATTACK
        player.animTime += dt

        // Update NPCs (gentle patrol)
        for (npc in npcs) {
            if (npc.mapId != currentMapId) continue
            npc.animTime += dt
            if (npc.patrolRadius > 0f) {
                npc.patrolPhase += dt * 0.65f
                val targetX = npc.homeX + cos(npc.patrolPhase) * npc.patrolRadius * 0.6f
                val targetY = npc.homeY + sin(npc.patrolPhase * 0.7f) * npc.patrolRadius * 0.4f
                val dx = targetX - npc.x
                val dy = targetY - npc.y
                val d = hypot(dx, dy)
                if (d > 2f && !map.isSolidAtWorld(targetX, targetY)) {
                    npc.x += dx * dt * 0.9f
                    npc.y += dy * dt * 0.9f
                    npc.facing = Direction8.fromVector(dx, dy, npc.facing)
                    npc.isMoving = true
                } else {
                    npc.isMoving = false
                }
            }
        }

        // Update Enemies & Boss AI
        tickEnemies(dt, map)

        // Update Combat Effects & Hit Detection
        tickCombatEffects(dt, map)

        // Update Weather Particles
        tickWeather(dt, map)

        // Check nearby portals / interactables
        syncHud()
    }

    private fun moveEntityWithCollision(map: com.example.game.graphics.GameMapData, dx: Float, dy: Float) {
        val half = 7f
        val nextX = player.x + dx
        val blockedX = map.isSolidAtWorld(nextX - half, player.y - 3f) ||
            map.isSolidAtWorld(nextX + half, player.y - 3f) ||
            map.isSolidAtWorld(nextX - half, player.y + 8f) ||
            map.isSolidAtWorld(nextX + half, player.y + 8f)
        if (!blockedX) player.x = nextX.coerceIn(16f, map.worldWidth - 16f)

        val nextY = player.y + dy
        val blockedY = map.isSolidAtWorld(player.x - half, nextY - 3f) ||
            map.isSolidAtWorld(player.x + half, nextY - 3f) ||
            map.isSolidAtWorld(player.x - half, nextY + 8f) ||
            map.isSolidAtWorld(player.x + half, nextY + 8f)
        if (!blockedY) player.y = nextY.coerceIn(16f, map.worldHeight - 16f)
    }

    private fun tickEnemies(dt: Float, map: com.example.game.graphics.GameMapData) {
        val activeEnemies = enemies.filter { it.mapId == currentMapId && !it.defeated }
        for (enemy in activeEnemies) {
            enemy.animTime += dt
            if (enemy.hurtTimer > 0f) enemy.hurtTimer = (enemy.hurtTimer - dt).coerceAtLeast(0f)
            if (enemy.attackCooldown > 0f) enemy.attackCooldown = (enemy.attackCooldown - dt).coerceAtLeast(0f)

            // Knockback decay
            if (hypot(enemy.knockbackX, enemy.knockbackY) > 4f) {
                val kx = enemy.x + enemy.knockbackX * dt
                val ky = enemy.y + enemy.knockbackY * dt
                if (!map.isSolidAtWorld(kx, ky)) {
                    enemy.x = kx
                    enemy.y = ky
                }
                enemy.knockbackX *= 0.84f
                enemy.knockbackY *= 0.84f
            }

            // Boss phase 2 transition
            if (enemy.archetype == EnemyArchetype.ELSA_BOSS && enemy.phase == 1 && enemy.hp < enemy.maxHp * 0.55f) {
                enemy.phase = 2
                enemy.speed *= 1.25f
                spawnEffect("text", enemy.x, enemy.y - 26f, label = "PHASE 2: COAT SHED!", colorHex = 0xFFE0485A, life = 1.2f)
                showToast("Elsa shed her cloak—her speed surged!")
            }

            val dx = player.x - enemy.x
            val dy = player.y - enemy.y
            val dist = hypot(dx, dy)

            if (enemy.attackWindup > 0f) {
                enemy.attackWindup -= dt
                if (enemy.attackWindup <= 0f) {
                    // Strike!
                    val strikeReach = enemy.attackRange + 14f
                    if (dist <= strikeReach) {
                        damagePlayer(enemy.attackDamage, "${enemy.name} in ${map.id.displayName}")
                    }
                    // Boss lunge spark
                    if (enemy.archetype == EnemyArchetype.ELSA_BOSS) {
                        spawnEffect("slash", enemy.x + enemy.facing.dx * 22f, enemy.y + enemy.facing.dy * 22f,
                            angle = atan2(dy, dx), colorHex = 0xFFA855F7, radius = 34f, fromPlayer = false, life = 0.25f)
                        audio.playSfx("swing")
                    }
                    enemy.attackCooldown = if (enemy.archetype == EnemyArchetype.ELSA_BOSS) 1.05f else 1.45f
                }
                continue
            }

            if (dist < enemy.aggroRange && dist > enemy.attackRange) {
                val vx = (dx / dist) * enemy.speed * dt
                val vy = (dy / dist) * enemy.speed * dt
                if (!map.isSolidAtWorld(enemy.x + vx, enemy.y)) enemy.x += vx
                if (!map.isSolidAtWorld(enemy.x, enemy.y + vy)) enemy.y += vy
                enemy.facing = Direction8.fromVector(dx, dy, enemy.facing)
            } else if (dist <= enemy.attackRange && enemy.attackCooldown <= 0f) {
                enemy.facing = Direction8.fromVector(dx, dy, enemy.facing)
                enemy.attackWindup = if (enemy.archetype == EnemyArchetype.ELSA_BOSS) 0.34f else 0.45f
                spawnEffect("ring", enemy.x, enemy.y, colorHex = 0xFFE0485A, radius = enemy.attackRange, life = enemy.attackWindup)
            }
        }
    }

    private fun tickCombatEffects(dt: Float, map: com.example.game.graphics.GameMapData) {
        val expired = mutableListOf<CombatEffect>()
        for (ef in effects) {
            ef.life -= dt
            if (ef.life <= 0f) {
                expired.add(ef)
                continue
            }
            ef.x += ef.vx * dt
            ef.y += ef.vy * dt
            if (ef.fromPlayer && ef.damage > 0) {
                for (enemy in enemies) {
                    if (enemy.mapId != currentMapId || enemy.defeated || enemy.id in ef.hitIds) continue
                    val dist = hypot(enemy.x - ef.x, enemy.y - ef.y)
                    if (dist <= ef.radius + 18f) {
                        ef.hitIds.add(enemy.id)
                        applyDamageToEnemy(enemy, ef)
                    }
                }
            }
        }
        if (expired.isNotEmpty()) {
            effects.removeAll(expired.toSet())
        }
    }

    private fun applyDamageToEnemy(enemy: EnemyRuntime, ef: CombatEffect) {
        // Elsa's canon magic-warding coat absorbs ONE magic strike cleanly!
        if (enemy.archetype == EnemyArchetype.ELSA_BOSS && ef.isMagic && enemy.magicShieldCharges > 0) {
            enemy.magicShieldCharges--
            memory = memory.copy(
                bossPatternsLearned = memory.bossPatternsLearned + "elsa_coat_blocks_one_magic"
            )
            spawnEffect("text", enemy.x, enemy.y - 24f, label = "COAT WARDED MAGIC!", colorHex = 0xFFA06BFF, life = 1.0f)
            showToast("Elsa's coat nullified 1 magic attack! Now her magic ward is broken!")
            audio.playSfx("yin")
            return
        }

        enemy.hp = (enemy.hp - ef.damage).coerceAtLeast(0)
        enemy.hurtTimer = 0.22f
        val kAngle = atan2(enemy.y - player.y, enemy.x - player.x)
        enemy.knockbackX = cos(kAngle) * 140f
        enemy.knockbackY = sin(kAngle) * 140f
        hitStopTimer = 0.035f
        screenShakeTimer = 0.14f
        screenShakeMag = 4f
        audio.playSfx("hit")
        spawnEffect("spark", enemy.x, enemy.y, colorHex = ef.colorHex, radius = 16f, life = 0.22f)
        spawnEffect("text", enemy.x, enemy.y - 20f, vx = 0f, vy = -28f, label = "-${ef.damage}", colorHex = 0xFFFFE58F, life = 0.6f)

        if (enemy.hp <= 0) {
            onEnemyDefeated(enemy)
        } else if (enemy.archetype == EnemyArchetype.ELSA_BOSS && enemy.hp <= enemy.maxHp * 0.2f && "reinhard_recruited" in worldFlags) {
            // Loop 4 Canon Climax: Felt brings Reinhard!
            enemy.defeated = true
            audio.playSfx("heal")
            openDialogue(NarrativeDatabase.buildVictoryEpilogueNode())
        }
    }

    private fun onEnemyDefeated(enemy: EnemyRuntime) {
        enemy.defeated = true
        copperCoins += when (enemy.archetype) {
            EnemyArchetype.ELSA_BOSS -> 150
            EnemyArchetype.WOLGARM_PUP -> 35
            else -> 18
        }
        audio.playSfx("coin")

        if (enemy.archetype == EnemyArchetype.ALLEY_THUG || enemy.id == "thug_kan") {
            updateQuestProgress("side_alley_brawl", 1, 3, "Back Alley thugs driven off!")
        } else if (enemy.archetype == EnemyArchetype.WOLGARM_PUP) {
            addItem("mabeast_fang", 1)
            updateQuestProgress("side_mabeast_hunt", 1, 2, "Wolgarm pack cleared from Forest Trail!")
        }
        syncHud()
    }

    fun triggerPlayerAttack() {
        val ui = _hudState.value
        if (ui.screen != ScreenRoute.PLAYING || ui.activeCutscene != null || ui.dialogue != null || ui.openMenuTab != null) return
        if ("COMBAT" !in memory.unlockedMechanics) return
        if (player.attackCooldown > 0f || player.animState == AnimState.DEAD) return

        val char = player.activeCharacter
        player.attackCooldown = if (char == PlayableCharacterId.RAM) 0.28f else 0.36f
        player.attackAnimTimer = 0.28f

        // Optional auto-target assist toward nearest enemy in front
        var dirX = player.facing.dx
        var dirY = player.facing.dy
        if (settings.value.autoTargetAssist) {
            val nearest = enemies.filter { it.mapId == currentMapId && !it.defeated }
                .minByOrNull { hypot(it.x - player.x, it.y - player.y) }
            if (nearest != null && hypot(nearest.x - player.x, nearest.y - player.y) < 140f) {
                val d = hypot(nearest.x - player.x, nearest.y - player.y).coerceAtLeast(1f)
                dirX = (nearest.x - player.x) / d
                dirY = (nearest.y - player.y) / d
                player.facing = Direction8.fromVector(dirX, dirY, player.facing)
            }
        }

        val angle = atan2(dirY, dirX)
        val dmg = char.attackPower + if (char == PlayableCharacterId.SUBARU) player.equippedWeaponBonus else 0

        when (char) {
            PlayableCharacterId.SUBARU -> {
                spawnEffect("slash", player.x + dirX * 24f, player.y + dirY * 24f,
                    angle = angle, damage = dmg, colorHex = 0xFFF57C2A, radius = 28f, isMagic = false, life = 0.22f)
                audio.playSfx("swing")
            }
            PlayableCharacterId.EMILIA -> {
                spawnEffect("ice", player.x + dirX * 16f, player.y + dirY * 16f,
                    vx = dirX * 260f, vy = dirY * 260f, angle = angle,
                    damage = dmg, colorHex = 0xFF7BE3FF, radius = 18f, isMagic = true, life = 0.55f)
                audio.playSfx("ice")
            }
            PlayableCharacterId.REM -> {
                spawnEffect("slash", player.x + dirX * 28f, player.y + dirY * 28f,
                    angle = angle, damage = dmg, colorHex = 0xFF5FA8FF, radius = 38f, isMagic = false, life = 0.26f)
                audio.playSfx("swing")
            }
            PlayableCharacterId.RAM -> {
                spawnEffect("wind", player.x + dirX * 16f, player.y + dirY * 16f,
                    vx = dirX * 290f, vy = dirY * 290f, angle = angle,
                    damage = dmg, colorHex = 0xFFFF82B2, radius = 20f, isMagic = true, life = 0.45f)
                audio.playSfx("wind")
            }
            PlayableCharacterId.BEATRICE -> {
                spawnEffect("yin", player.x + dirX * 16f, player.y + dirY * 16f,
                    vx = dirX * 230f, vy = dirY * 230f, angle = angle,
                    damage = dmg, colorHex = 0xFFD06BFF, radius = 22f, isMagic = true, life = 0.65f)
                audio.playSfx("yin")
            }
        }
    }

    fun triggerPlayerSpecial() {
        val ui = _hudState.value
        if (ui.screen != ScreenRoute.PLAYING || ui.activeCutscene != null || ui.dialogue != null || ui.openMenuTab != null) return
        if ("MAGIC" !in memory.unlockedMechanics) return
        if (player.specialCooldown > 0f || player.animState == AnimState.DEAD) return

        val char = player.activeCharacter
        if (player.mp < char.specialCost) {
            showToast("Not enough MP for ${char.specialName}!")
            return
        }
        player.mp -= char.specialCost
        player.specialCooldown = 2.6f
        player.attackAnimTimer = 0.32f

        when (char) {
            PlayableCharacterId.SUBARU -> {
                // Shamac smoke field: stuns/knocks back & small Yin damage
                spawnEffect("yin", player.x, player.y, damage = 18, colorHex = 0xFF7B3FE4, radius = 64f, isMagic = true, life = 0.6f)
                showToast("Subaru cast Shamac!")
                audio.playSfx("yin")
            }
            PlayableCharacterId.EMILIA -> {
                // Icicle Barrage: 5-way fan!
                val baseAngle = atan2(player.facing.dy, player.facing.dx)
                for (offset in listOf(-0.45f, -0.22f, 0f, 0.22f, 0.45f)) {
                    val a = baseAngle + offset
                    spawnEffect("ice", player.x, player.y, vx = cos(a) * 250f, vy = sin(a) * 250f,
                        angle = a, damage = 26, colorHex = 0xFF7BE3FF, radius = 20f, isMagic = true, life = 0.65f)
                }
                audio.playSfx("ice")
            }
            PlayableCharacterId.REM -> {
                // Huma Surge: heals self + water burst!
                player.hp = (player.hp + 35).coerceAtMost(player.maxHp)
                spawnEffect("water", player.x, player.y, damage = 42, colorHex = 0xFF5FA8FF, radius = 68f, isMagic = true, life = 0.55f)
                audio.playSfx("water")
            }
            PlayableCharacterId.RAM -> {
                // El Fura Cyclone: 8-way wind blades!
                for (i in 0 until 8) {
                    val a = (i * Math.PI / 4.0).toFloat()
                    spawnEffect("wind", player.x, player.y, vx = cos(a) * 240f, vy = sin(a) * 240f,
                        angle = a, damage = 28, colorHex = 0xFFFF82B2, radius = 22f, isMagic = true, life = 0.55f)
                }
                audio.playSfx("wind")
            }
            PlayableCharacterId.BEATRICE -> {
                // Minya Crystal Burst
                spawnEffect("yin", player.x, player.y, damage = 58, colorHex = 0xFFD06BFF, radius = 84f, isMagic = true, life = 0.7f)
                screenShakeTimer = 0.25f
                screenShakeMag = 6f
                audio.playSfx("yin")
            }
        }
        syncHud()
    }

    fun triggerDodge() {
        val ui = _hudState.value
        if (ui.screen != ScreenRoute.PLAYING || ui.activeCutscene != null || ui.dialogue != null || ui.openMenuTab != null) return
        if ("DODGE" !in memory.unlockedMechanics) return
        if (player.dodgeCooldown > 0f || player.stamina < 18f) return
        player.stamina -= 18f
        player.dodgeTimer = 0.20f
        player.dodgeCooldown = 0.55f
        player.invulnTimer = 0.28f
        spawnEffect("spark", player.x, player.y, colorHex = 0xFFE8E4F5, radius = 14f, life = 0.2f)
        audio.playSfx("wind")
    }

    fun setBlocking(blocking: Boolean) {
        if (blocking && "COMBAT" !in memory.unlockedMechanics) return
        player.isBlocking = blocking
        syncHud()
    }

    private fun damagePlayer(amount: Int, sourceDescription: String) {
        if (player.invulnTimer > 0f || player.animState == AnimState.DEAD) return
        val finalDmg = if (player.isBlocking) (amount * 0.3f).toInt().coerceAtLeast(2) else amount
        player.hp = (player.hp - finalDmg).coerceAtLeast(0)
        player.hurtTimer = 0.28f
        player.invulnTimer = 0.55f
        screenShakeTimer = 0.20f
        screenShakeMag = 6f
        audio.playSfx("hurt")
        spawnEffect("text", player.x, player.y - 24f, vy = -25f, label = "-$finalDmg", colorHex = 0xFFE0485A, life = 0.65f)

        if (player.hp <= 0) {
            player.animState = AnimState.DEAD
            player.deadTimer = 1.15f
            _hudState.value = _hudState.value.copy(deathCause = sourceDescription)
            audio.playSfx("rbd")
        }
        syncHud()
    }

    fun triggerReturnByDeath(cause: String) {
        val nextLoop = memory.loopCount + 1
        memory = memory.copy(
            loopCount = nextLoop,
            totalDeaths = memory.totalDeaths + 1,
            pastLoopDeathCauses = (memory.pastLoopDeathCauses + "Loop ${memory.loopCount}: $cause").takeLast(12),
            discoveredLore = (memory.discoveredLore + "Return by Death activates upon death, rewinding time to a saved checkpoint while preserving Subaru's memories.").distinct()
        )
        _hudState.value = _hudState.value.copy(
            screen = ScreenRoute.RETURN_BY_DEATH,
            deathCause = cause,
            dialogue = null,
            openMenuTab = null,
            loopCount = nextLoop,
            totalDeaths = memory.totalDeaths,
            persistentMemory = memory
        )
        audio.startMusic("rbd")
    }

    fun completeReturnByDeathRewind() {
        initWorldForLoop(loop = memory.loopCount, isReset = true)
        _hudState.value = _hudState.value.copy(screen = ScreenRoute.PLAYING)
        audio.startMusic(currentMapId.ambientTheme)
        showToast("Loop ${memory.loopCount} began. Only you remember what happened.")
        autoSaveQuick()
    }

    fun interactNearest() {
        val ui = _hudState.value
        if (ui.dialogue != null) {
            advanceDialogue()
            return
        }
        if (ui.openMenuTab != null) return

        // Check nearby NPC first
        val nearNpc = npcs.filter { it.mapId == currentMapId }
            .minByOrNull { hypot(it.x - player.x, it.y - player.y) }
        if (nearNpc != null && hypot(nearNpc.x - player.x, nearNpc.y - player.y) <= 48f) {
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

        // Check nearby Boss/Hostile for story dialogue if Elsa
        val nearElsa = enemies.firstOrNull {
            it.mapId == currentMapId && !it.defeated && it.archetype == EnemyArchetype.ELSA_BOSS &&
                hypot(it.x - player.x, it.y - player.y) <= 64f && "elsa_boss_started" !in worldFlags
        }
        if (nearElsa != null) {
            val node = NarrativeDatabase.buildDialogueForNpc(NpcId.ELSA, memory.loopCount, worldFlags, memory, false)
            openDialogue(node)
            return
        }

        // Check nearby Interactive Props (Portals, Chests, Save Crystals, Notice Boards, Stalls)
        val nearProp = props.filter { it.mapId == currentMapId && isInteractiveProp(it.type) }
            .minByOrNull { hypot(it.x - player.x, it.y - player.y) }
        if (nearProp != null && hypot(nearProp.x - player.x, nearProp.y - player.y) <= 56f) {
            handlePropInteraction(nearProp)
        }
    }

    private fun isInteractiveProp(type: PropType): Boolean = when (type) {
        PropType.DOOR_PORTAL, PropType.CHEST, PropType.SAVE_CRYSTAL, PropType.NOTICE_BOARD, PropType.STALL_ABBLE, PropType.STALL_POTION -> true
        else -> false
    }

    private fun handlePropInteraction(prop: WorldProp) {
        when (prop.type) {
            PropType.DOOR_PORTAL -> {
                val target = prop.targetMap ?: return
                warpToMap(target, prop.targetX, prop.targetY)
            }
            PropType.STALL_ABBLE -> {
                unlockMechanics(setOf("MENU"))
                _hudState.value = _hudState.value.copy(openMenuTab = "SHOP", activeShopId = "kadomon_stand")
            }
            PropType.STALL_POTION -> {
                unlockMechanics(setOf("MENU"))
                _hudState.value = _hudState.value.copy(openMenuTab = "SHOP", activeShopId = "bazaar_apothecary")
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
                    showToast("Opened ${prop.label}: +$rewardName & +${prop.rewardCoins} Copper!")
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
                audio.playSfx("heal")
                autoSaveQuick()
                showToast("Checkpoint updated & game saved! HP/MP restored.")
                syncHud()
            }
            PropType.NOTICE_BOARD -> {
                unlockMechanics(setOf("MENU"), "Satchel Bag, Map & Quests unlocked!")
                showToast(prop.infoText ?: prop.label)
            }
            else -> {}
        }
    }

    fun warpToMap(target: MapId, x: Float, y: Float) {
        currentMapId = target
        player.x = x
        player.y = y
        effects.clear()
        seedWeatherParticles()
        audio.startMusic(target.ambientTheme)

        when (target) {
            MapId.BACK_ALLEY -> unlockMechanics(setOf("MENU", "COMBAT", "DODGE"), "Combat Unlocked: Attack, Block, Dodge & Sprint!")
            MapId.SLUMS_DISTRICT, MapId.LOOT_CELLAR, MapId.FOREST_PATH, MapId.ROSWALL_COURTYARD ->
                unlockMechanics(setOf("MENU", "COMBAT", "DODGE", "MAGIC", "PARTY"), "Spirit Arts & Party Switch unlocked!")
            else -> {}
        }

        // Story auto-trigger: Loop 1 entering Loot Cellar at any time triggers Loop 1 Rom discovery & Death 1
        if (target == MapId.LOOT_CELLAR && memory.loopCount == 1 && "loop1_cellar_death" !in worldFlags) {
            openDialogue(NarrativeDatabase.buildDialogueForNpc(NpcId.ROM, 1, worldFlags, memory, false))
        } else if (target == MapId.LOOT_CELLAR && memory.loopCount >= 4 && "elsa_boss_started" !in worldFlags && "epilogue_completed" !in memory.permanentFlags) {
            openDialogue(NarrativeDatabase.buildDialogueForNpc(NpcId.ELSA, memory.loopCount, worldFlags, memory, false))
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
        // End of lines: if choices exist, wait for choice click; otherwise finish node
        if (dlg.currentNode.choices.isEmpty()) {
            finishDialogueNode(dlg.currentNode)
        }
    }

    fun selectDialogueChoice(choice: DialogueChoice) {
        choice.setWorldFlag?.let { worldFlags.add(it) }
        choice.setMemoryFlag?.let {
            memory = memory.copy(permanentFlags = memory.permanentFlags + it)
        }
        choice.giveItemId?.let { addItem(it, 1) }
        if (choice.healPlayerFull) {
            player.hp = player.maxHp
            player.mp = player.maxMp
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
            _hudState.value = _hudState.value.copy(
                dialogue = null,
                openMenuTab = "SHOP",
                activeShopId = choice.openShopId
            )
            syncHud()
            return
        }

        if (choice.triggerDeathReason != null) {
            _hudState.value = _hudState.value.copy(dialogue = null)
            triggerReturnByDeath(choice.triggerDeathReason)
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
        if ("alley_rescued" in worldFlags) {
            unlockMechanics(setOf("MENU", "COMBAT", "DODGE", "MAGIC", "PARTY"), "Spirit Arts & Party Switch unlocked!")
        }

        if (node.onFinishTriggerDeath != null) {
            triggerReturnByDeath(node.onFinishTriggerDeath)
            return
        }
        if (node.id == "reinhard_victory_epilogue" && "epilogue_completed" in memory.permanentFlags) {
            memory = memory.copy(
                permanentFlags = memory.permanentFlags + "emilia_name_known",
                unlockedMechanics = memory.unlockedMechanics + setOf("MENU", "COMBAT", "DODGE", "MAGIC", "PARTY")
            )
            npcs.clear()
            npcs.addAll(WorldMaps.initialNpcs(memory.loopCount, memory.permanentFlags))
            quests = NarrativeDatabase.initialQuests(memory.loopCount, memory).toMutableList()
            relationships = NarrativeDatabase.initialRelationships(memory).toMutableMap()
            _hudState.value = _hudState.value.copy(
                activeCutscene = NarrativeDatabase.buildNameRevealCutscene()
            )
            autoSaveQuick()
        }
        syncHud()
    }

    private fun unlockChar(charId: PlayableCharacterId) {
        unlockMechanics(setOf("MENU", "COMBAT", "DODGE", "MAGIC", "PARTY"))
        if (charId !in memory.unlockedCharacters) {
            memory = memory.copy(unlockedCharacters = memory.unlockedCharacters + charId)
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
            val nextProg = (q.progress + add).coerceAtMost(q.maxProgress.coerceAtLeast(maxVal))
            val done = nextProg >= q.maxProgress
            quests[idx] = q.copy(
                progress = nextProg,
                status = if (done) QuestStatus.COMPLETED else QuestStatus.ACTIVE
            )
            if (done) showToast(toast)
        }
    }

    fun addItem(itemId: String, count: Int) {
        val def = NarrativeDatabase.allItems[itemId] ?: return
        if (itemId == "wooden_club") {
            player.equippedWeaponBonus = 8
        }
        val idx = inventory.indexOfFirst { it.id == itemId }
        if (idx >= 0) {
            inventory[idx] = inventory[idx].copy(quantity = inventory[idx].quantity + count)
        } else {
            inventory.add(def.copy(quantity = count))
        }
        syncHud()
    }

    fun useInventoryItem(itemId: String) {
        val idx = inventory.indexOfFirst { it.id == itemId }
        if (idx < 0) return
        val item = inventory[idx]
        if (item.category != ItemCategory.CONSUMABLE) {
            showToast(item.description)
            return
        }
        if (item.healHp > 0) player.hp = (player.hp + item.healHp).coerceAtMost(player.maxHp)
        if (item.healMp > 0) player.mp = (player.mp + item.healMp).coerceAtMost(player.maxMp)
        audio.playSfx("heal")
        if (item.quantity <= 1) inventory.removeAt(idx) else inventory[idx] = item.copy(quantity = item.quantity - 1)
        showToast("Used ${item.name}!")
        syncHud()
    }

    fun buyShopItem(item: InventoryItem) {
        if (copperCoins < item.priceCopper) {
            showToast("Not enough Copper Coins!")
            return
        }
        copperCoins -= item.priceCopper
        addItem(item.id, 1)
        audio.playSfx("coin")
        showToast("Purchased ${item.name}!")
        syncHud()
    }

    fun openMenu(tab: String?) {
        _hudState.value = _hudState.value.copy(openMenuTab = tab, activeShopId = if (tab == "SHOP") _hudState.value.activeShopId else null)
    }

    fun saveToSlot(slotId: Int, label: String) {
        viewModelScope.launch {
            val payload = FullSavePayload(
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
                    defeatedEnemyIds = enemies.filter { it.defeated }.map { it.id }.toSet()
                ),
                memory = memory,
                playerX = player.x,
                playerY = player.y,
                hp = player.hp,
                mp = player.mp,
                activeCharacter = player.activeCharacter,
                playTimeSeconds = playTimeSeconds
            )
            repository.saveToSlot(slotId, label, payload)
            if (slotId != 0) showToast("Saved to $label!")
        }
    }

    fun loadFromSlot(slotId: Int) {
        viewModelScope.launch {
            val p = repository.loadFromSlot(slotId) ?: return@launch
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

            if (memory.unlockedMechanics.isEmpty() && (memory.loopCount > 1 || worldFlags.isNotEmpty() || currentMapId != MapId.ROYAL_PLAZA)) {
                memory = memory.copy(unlockedMechanics = setOf("MENU", "COMBAT", "DODGE", "MAGIC", "PARTY"))
            }

            props.clear()
            props.addAll(WorldMaps.initialProps().map { prop ->
                if (prop.id in p.world.openedChestIds) prop.copy(opened = true) else prop
            })
            npcs.clear()
            npcs.addAll(WorldMaps.initialNpcs(memory.loopCount, memory.permanentFlags))
            enemies.clear()
            enemies.addAll(WorldMaps.initialEnemies(memory.loopCount, memory.permanentFlags).map { e ->
                if (e.id in p.world.defeatedEnemyIds) e.copy(defeated = true, hp = 0) else e
            })

            player.x = p.playerX
            player.y = p.playerY
            applyCharacterStats(p.activeCharacter, restoreFull = false)
            player.hp = p.hp
            player.mp = p.mp
            seedWeatherParticles()
            _hudState.value = _hudState.value.copy(
                screen = ScreenRoute.PLAYING,
                openMenuTab = null,
                dialogue = null,
                activeCutscene = null
            )
            audio.startMusic(currentMapId.ambientTheme)
            syncHud()
            showToast("Loaded Loop ${memory.loopCount} — ${currentMapId.displayName}")
        }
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
                    // Ambient drifting fireflies / leaves / dust motes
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
        val nearNpc = npcs.filter { it.mapId == currentMapId }
            .minByOrNull { hypot(it.x - player.x, it.y - player.y) }
        if (nearNpc != null && hypot(nearNpc.x - player.x, nearNpc.y - player.y) <= 58f) {
            return "Talk: ${nearNpc.id.effectiveDisplayName(isEmiliaNameKnown())}"
        }
        val nearProp = props.filter { it.mapId == currentMapId && isInteractiveProp(it.type) }
            .minByOrNull { hypot(it.x - player.x, it.y - player.y) }
        if (nearProp != null && hypot(nearProp.x - player.x, nearProp.y - player.y) <= 56f) {
            return when (nearProp.type) {
                PropType.CHEST -> if (nearProp.opened) "Opened Chest" else "Open ${nearProp.label}"
                PropType.DOOR_PORTAL -> nearProp.label
                PropType.SAVE_CRYSTAL -> "Save & Heal"
                PropType.NOTICE_BOARD -> "Read Notice Board"
                PropType.STALL_ABBLE -> "Browse Abble Stall"
                PropType.STALL_POTION -> "Browse Apothecary"
                else -> null
            }
        }
        return null
    }

    private fun syncHud() {
        val activeMain = quests.firstOrNull { it.isMain && it.status == QuestStatus.ACTIVE }
            ?: quests.firstOrNull { it.status == QuestStatus.ACTIVE }
            ?: quests.firstOrNull()
        val boss = enemies.firstOrNull { it.mapId == currentMapId && !it.defeated && it.archetype == EnemyArchetype.ELSA_BOSS }
        val unlockedMech = memory.unlockedMechanics

        _hudState.value = _hudState.value.copy(
            mapId = currentMapId,
            mapDisplayName = currentMapId.displayName,
            activeCharacter = player.activeCharacter,
            unlockedCharacters = memory.unlockedCharacters.toList(),
            hp = player.hp,
            maxHp = player.maxHp,
            mp = player.mp,
            maxMp = player.maxMp,
            stamina = player.stamina,
            specialCooldownRatio = (player.specialCooldown / 2.6f).coerceIn(0f, 1f),
            copperCoins = copperCoins,
            loopCount = memory.loopCount,
            totalDeaths = memory.totalDeaths,
            gameHour = gameHour,
            timePhase = TimePhase.fromHour(gameHour),
            weather = weather,
            interactionPrompt = computeInteractionPrompt(),
            activeQuestTitle = activeMain?.title ?: "Explore Lugunica",
            activeQuestObjective = activeMain?.objectiveText ?: "Speak to citizens or travel east.",
            bossName = boss?.name,
            bossHp = boss?.hp ?: 0,
            bossMaxHp = boss?.maxHp ?: 0,
            bossCoatActive = (boss?.magicShieldCharges ?: 0) > 0,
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
            emiliaNameKnown = isEmiliaNameKnown()
        )
    }

    override fun onCleared() {
        super.onCleared()
        audio.release()
    }
}
