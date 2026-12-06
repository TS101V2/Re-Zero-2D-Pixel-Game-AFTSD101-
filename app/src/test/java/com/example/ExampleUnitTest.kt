package com.example

import com.example.game.data.BestiaryRepository
import com.example.game.data.NarrativeDatabase
import com.example.game.data.SkillTreeCatalog
import com.example.game.engine.CinematicDirector
import com.example.game.engine.CombatController
import com.example.game.engine.ComboTable
import com.example.game.engine.CutsceneManager
import com.example.game.engine.GameBalance
import com.example.game.graphics.HdPixelCharacterSprites
import com.example.game.graphics.SpriteImageLoader
import com.example.game.graphics.WorldMaps
import com.example.game.model.AnimState
import com.example.game.model.CameraTarget
import com.example.game.model.CinematicActorRef
import com.example.game.model.CinematicMode
import com.example.game.model.CinematicSequence
import com.example.game.model.CinematicStep
import com.example.game.model.CombatActionState
import com.example.game.model.CombatEffect
import com.example.game.model.Direction8
import com.example.game.model.EnemyArchetype
import com.example.game.model.EnemyRuntime
import com.example.game.model.EquipSlot
import com.example.game.model.EquipmentCatalog
import com.example.game.model.MapId
import com.example.game.model.NpcId
import com.example.game.model.NpcRuntime
import com.example.game.model.PersistentMemory
import com.example.game.model.PlayableCharacterId
import com.example.game.model.PlayerCombatInput
import com.example.game.model.PlayerRuntime
import com.example.game.model.PropAngle
import com.example.game.model.PropType
import com.example.game.model.TimePhase
import com.example.game.model.WeaponStyle
import com.example.game.model.WeatherType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun direction8_mapsVectorsAccurately() {
    assertEquals(Direction8.E, Direction8.fromVector(1f, 0f))
    assertEquals(Direction8.NW, Direction8.fromVector(-0.7f, -0.7f))
    assertEquals(Direction8.S, Direction8.fromVector(0f, 1f))
  }

  @Test
  fun timePhase_cyclesCorrectly() {
    assertEquals(TimePhase.MORNING, TimePhase.fromHour(9.5f))
    assertEquals(TimePhase.AFTERNOON, TimePhase.fromHour(14f))
    assertEquals(TimePhase.DUSK, TimePhase.fromHour(18f))
    assertEquals(TimePhase.NIGHT, TimePhase.fromHour(22f))
  }

  @Test
  fun worldMaps_haveValidPortalsAndNoBlockedSpawns() {
    for (mapId in MapId.entries) {
      val map = WorldMaps.getMap(mapId)
      assertTrue(map.width >= 20 && map.height >= 16)
    }
    val plaza = WorldMaps.getMap(MapId.ROYAL_PLAZA)
    assertFalse(plaza.isSolidAtWorld(512f, 448f))
    val fastTravelTargets = listOf(
      Triple(MapId.CAPITAL_INN, 320f, 432f),
      Triple(MapId.ROYAL_PLAZA, 1536f, 1184f),
      Triple(MapId.BACK_ALLEY, 816f, 288f),
      Triple(MapId.SLUMS_DISTRICT, 480f, 72f),
      Triple(MapId.LOOT_CELLAR, 320f, 428f),
      Triple(MapId.FOREST_PATH, 64f, 192f),
      Triple(MapId.ROSWALL_COURTYARD, 72f, 320f)
    )
    for ((mapId, x, y) in fastTravelTargets) {
      assertFalse("Blocked fast travel for $mapId", WorldMaps.getMap(mapId).isSolidAtWorld(x, y))
    }
    val props = WorldMaps.initialProps()
    assertTrue(props.any { it.targetMap == MapId.LOOT_CELLAR })
    assertTrue(props.any { it.targetMap == MapId.ROSWALL_COURTYARD })
    for (p in props) {
      val target = p.targetMap ?: continue
      assertFalse("Blocked portal target ${p.id}", WorldMaps.getMap(target).isSolidAtWorld(p.targetX, p.targetY))
    }
  }

  @Test
  fun narrativeDatabase_coversAllFourLoopsAndEpilogue() {
    val memL1 = PersistentMemory(loopCount = 1)
    val romL1 = NarrativeDatabase.buildDialogueForNpc(NpcId.ROM, 1, emptySet(), memL1, false)
    assertTrue("Loop 1 Rom should not force unavoidable death", romL1.onFinishTriggerDeath == null)
    assertTrue("Loop 1 Rom must offer canon fatal choice", romL1.choices.any { it.triggerDeathReason != null })
    assertTrue("Loop 1 Rom must offer Fate-Defier survival choice", romL1.choices.any { it.setWorldFlag == "loop1_elsa_defiance_started" })

    val plumNode = NarrativeDatabase.buildDialogueForNpc(NpcId.PLUM, 1, emptySet(), memL1, false)
    assertEquals("plum_reunited", plumNode.choices.first().setWorldFlag)

    val memL4 = PersistentMemory(loopCount = 4)
    val reinhardL4 = NarrativeDatabase.buildDialogueForNpc(NpcId.REINHARD, 4, emptySet(), memL4, false)
    assertEquals("reinhard_recruited", reinhardL4.onFinishWorldFlag)

    val epilogue = NarrativeDatabase.buildVictoryEpilogueNode()
    assertEquals("epilogue_completed", epilogue.onFinishMemoryFlag)
    assertEquals(PlayableCharacterId.EMILIA, epilogue.onFinishUnlockCharacter)

    val remNode = NarrativeDatabase.buildDialogueForNpc(NpcId.REM, 4, emptySet(), memL4, false)
    assertEquals(PlayableCharacterId.REM, remNode.onFinishUnlockCharacter)
  }

  @Test
  fun worldMaps_allNpcAndEnemySpawnsAreWalkable_andBossStatsMatchBalance() {
    val flagSets = listOf(emptySet(), setOf("epilogue_completed"))
    for (flags in flagSets) {
      for (loop in 1..4) {
        val npcs = WorldMaps.initialNpcs(loop, flags)
        for (npc in npcs) {
          val map = WorldMaps.getMap(npc.mapId)
          assertFalse("NPC ${npc.id} blocked on loop $loop at (${npc.x}, ${npc.y})", map.isSolidAtWorld(npc.x, npc.y))
          for (spot in npc.schedules) {
            val sMap = WorldMaps.getMap(spot.mapId)
            assertFalse("NPC ${npc.id} schedule ${spot.phase} blocked at (${spot.x}, ${spot.y})", sMap.isSolidAtWorld(spot.x, spot.y))
          }
        }
        val enemies = WorldMaps.initialEnemies(loop, flags)
        for (enemy in enemies) {
          val map = WorldMaps.getMap(enemy.mapId)
          assertFalse("Enemy ${enemy.id} blocked on loop $loop at (${enemy.x}, ${enemy.y})", map.isSolidAtWorld(enemy.x, enemy.y))
        }
      }
    }

    val loop4Enemies = WorldMaps.initialEnemies(4, emptySet())
    val elsa = loop4Enemies.firstOrNull { it.archetype == EnemyArchetype.ELSA_BOSS }
    assertNotNull("Elsa boss must spawn on Loop 4", elsa)
    assertEquals(GameBalance.ELSA_BASE_HP, elsa!!.maxHp)

    val alpha = loop4Enemies.firstOrNull { it.archetype == EnemyArchetype.WOLGARM_ALPHA }
    assertNotNull("Wolgarm Alpha mini-boss must spawn in Forest Path", alpha)
    assertFalse(WorldMaps.getMap(alpha!!.mapId).isSolidAtWorld(alpha.x, alpha.y))
  }

  @Test
  fun hdSprites_coverAllPlayableAndNpcRoles() {
    for (id in PlayableCharacterId.entries) {
      val spec = HdPixelCharacterSprites.specFor(id.name)
      assertEquals(id.name, spec.role.name)
    }
    for (id in NpcId.entries) {
      val spec = HdPixelCharacterSprites.specFor(id.name)
      val expectedRole = when (id) {
        NpcId.TON, NpcId.CHIN, NpcId.KAN -> "THUG"
        else -> id.name
      }
      assertEquals(expectedRole, spec.role.name)
    }
  }

  @Test
  fun emiliaNameRemainsSatellaUntilRevealed() {
    assertEquals("Satella", NpcId.EMILIA.effectiveDisplayName(false))
    assertEquals("Emilia", NpcId.EMILIA.effectiveDisplayName(true))
    assertEquals("Satella", PlayableCharacterId.EMILIA.effectiveDisplayName(false))
    assertEquals("Emilia", PlayableCharacterId.EMILIA.effectiveDisplayName(true))

    val hiddenMem = PersistentMemory(loopCount = 1)
    assertEquals("Satella", NarrativeDatabase.emiliaLabel(hiddenMem))
    val preRevealDialogue = NarrativeDatabase.buildDialogueForNpc(NpcId.EMILIA, 1, emptySet(), hiddenMem, false)
    assertEquals("Satella", preRevealDialogue.lines.first().speakerName)

    val revealedMem = PersistentMemory(loopCount = 4, permanentFlags = setOf("emilia_name_known"))
    assertEquals("Emilia", NarrativeDatabase.emiliaLabel(revealedMem))
    val postRevealDialogue = NarrativeDatabase.buildDialogueForNpc(NpcId.EMILIA, 4, emptySet(), revealedMem, false)
    assertEquals("Emilia", postRevealDialogue.lines.first().speakerName)
    assertTrue(hiddenMem.unlockedMechanics.isEmpty())
  }

  @Test
  fun canonKonbiniIntroAndRevealCutscenes_arePopulated() {
    val intro = NarrativeDatabase.buildIntroTruckCutscene()
    assertEquals("intro_konbini_isekai", intro.id)
    val dialogueSteps = intro.steps.filterIsInstance<CinematicStep.Dialogue>()
    assertTrue("Intro should contain >= 4 dialogue beats", dialogueSteps.size >= 4)
    assertTrue(
      "Intro should warp into KONBINI_STORE and then transition to ROYAL_PLAZA",
      intro.steps.any { it is CinematicStep.WarpMap && it.mapId == MapId.KONBINI_STORE } &&
        intro.steps.any { it is CinematicStep.WarpMap && it.mapId == MapId.ROYAL_PLAZA }
    )
    assertTrue(
      "Intro skipFinalSteps must leave Subaru cleanly in ROYAL_PLAZA",
      intro.skipFinalSteps.any { it is CinematicStep.WarpMap && it.mapId == MapId.ROYAL_PLAZA }
    )

    val reveal = NarrativeDatabase.buildNameRevealCutscene()
    assertTrue(reveal.steps.any { it is CinematicStep.Dialogue })
    assertEquals("emilia_name_known", reveal.onFinishMemoryFlag)
  }

  @Test
  fun spriteImageLoader_coversTreesBuildingsAndAllCharacters() {
    val loader = SpriteImageLoader
    assertTrue(loader.hasImageProp(PropType.TREE_LUSH))
    assertTrue(loader.hasImageProp(PropType.BUILDING_RED_INN))
    assertTrue(loader.hasImageProp(PropType.BUILDING_BLUE_SHOP))
    assertTrue(loader.hasImageProp(PropType.BUILDING_MANOR))
    assertTrue(loader.hasImageProp(PropType.FOUNTAIN_PLAZA))
    assertTrue(loader.hasImageProp(PropType.STALL_ABBLE))
    assertTrue(loader.hasImageProp(PropType.STALL_POTION))

    for (id in PlayableCharacterId.entries) {
      assertTrue("Missing image sprite for $id", loader.hasCharacterImage(id.name))
    }
    for (id in NpcId.entries) {
      val key = when (id) {
        NpcId.TON, NpcId.CHIN, NpcId.KAN -> "THUG"
        else -> id.name
      }
      assertTrue("Missing image sprite for NPC $id", loader.hasCharacterImage(key))
    }
    for (arch in EnemyArchetype.entries) {
      val key = when (arch) {
        EnemyArchetype.ELSA_BOSS -> "ELSA"
        EnemyArchetype.SLUM_BRUTE -> "SLUM_BRUTE"
        EnemyArchetype.ALLEY_THUG -> "THUG"
        EnemyArchetype.WOLGARM_PUP -> "WOLGARM_PUP"
        EnemyArchetype.WOLGARM_ALPHA -> "WOLGARM_ALPHA"
      }
      assertTrue("Missing image sprite for Enemy $arch", loader.hasCharacterImage(key))
      assertTrue("Missing multi-frame strip for Enemy $arch", loader.hasMultiFrameStrip(key))
    }

    for (id in PlayableCharacterId.entries) {
      assertTrue("Missing multi-frame strip for Playable $id", loader.hasMultiFrameStrip(id.name))
    }
    assertTrue(loader.hasMultiFrameStrip("REINHARD"))

    // Multi-angle buildings & stalls + variant trees
    for (angle in PropAngle.entries) {
      assertTrue(loader.hasPropAngleVariant(PropType.BUILDING_RED_INN, angle))
      assertTrue(loader.hasPropAngleVariant(PropType.BUILDING_BLUE_SHOP, angle))
      assertTrue(loader.hasPropAngleVariant(PropType.BUILDING_MANOR, angle))
      assertTrue(loader.hasPropAngleVariant(PropType.STALL_ABBLE, angle))
    }
  }

  @Test
  fun worldMaps_usesVariedBuildingAndStallAnglesAndTrees() {
    val props = WorldMaps.initialProps()
    val plazaBuildings = props.filter {
      it.mapId == MapId.ROYAL_PLAZA && (
        it.type == PropType.BUILDING_RED_INN ||
          it.type == PropType.BUILDING_BLUE_SHOP
        )
    }
    val usedAngles = plazaBuildings.map { it.angle }.toSet()
    assertTrue("Plaza buildings should use all 3 orientations", usedAngles.size == 3)

    val trees = props.filter { it.type == PropType.TREE_LUSH }
    assertTrue(trees.any { it.variant == 0 })
    assertTrue(trees.any { it.variant == 1 })
  }

  @Test
  fun combatController_stateMachineHitDetectionAndKnockbackWork() {
    val spawned = mutableListOf<CombatEffect>()
    var hitStop = 0f
    val controller = CombatController(
      onHitStop = { hitStop = it },
      onSpawnEffect = { spawned.add(it) }
    )
    val map = WorldMaps.getMap(MapId.ROYAL_PLAZA)
    val player = PlayerRuntime(x = 512f, y = 448f, facing = Direction8.E)
    val enemy = EnemyRuntime(
      id = "test_thug",
      name = "Test Thug",
      archetype = EnemyArchetype.ALLEY_THUG,
      mapId = MapId.ROYAL_PLAZA,
      x = 536f, y = 448f, homeX = 536f, homeY = 448f,
      hp = 60, maxHp = 60, attackDamage = 12, speed = 60f
    )
    val enemies = listOf(enemy)

    assertTrue(controller.triggerAttack(player))
    assertEquals(CombatActionState.ATTACK_WINDUP, player.combatActionState)
    assertEquals(3, controller.resolvePlayerPoseIndex(player))

    // Step through windup into active strike
    controller.stepPlayer(0.09f, player, map, 0f, 0f, false, MapId.ROYAL_PLAZA, enemies, false)
    assertEquals(CombatActionState.ATTACK_STRIKE, player.combatActionState)
    assertTrue("Slash hitbox should spawn on strike phase", spawned.any { it.kind == "slash" && it.damage > 0 })

    // Hit detection + knockback against nearby enemy
    controller.tickCombatEffects(0.05f, MapId.ROYAL_PLAZA, player, enemies, spawned, false)
    assertTrue("Enemy HP should decrease on hit", enemy.hp < 60)
    assertTrue("Enemy should receive positive X knockback", enemy.knockbackX > 40f)
    assertTrue("Hit stop should trigger on impact", hitStop > 0f)

    // Dodge cancels attack & grants invuln
    assertTrue(controller.triggerDodge(player))
    assertEquals(CombatActionState.DODGE_DASH, player.combatActionState)
    assertTrue(player.invulnTimer > 0f)
    val hpBefore = player.hp
    controller.damagePlayer(player, 20, "Test Strike", enemy.x, enemy.y)
    assertEquals("Invulnerable during dodge", hpBefore, player.hp)
  }

  @Test
  fun equipmentCatalog_convertsWeaponAtkToMpAndSpellPowerForMages() {
    val pipe = EquipmentCatalog.get("iron_pipe")
    assertNotNull(pipe)
    assertTrue(pipe!!.atkBonus > 0)

    val subaruStats = EquipmentCatalog.computeStats(
      PlayableCharacterId.SUBARU,
      mapOf(EquipSlot.WEAPON to "iron_pipe")
    )
    assertEquals(pipe.atkBonus, subaruStats.atkBonus)
    assertEquals(0, subaruStats.spellPowerBonus)
    assertEquals(WeaponStyle.PIPE, subaruStats.weaponStyle)

    val emiliaStats = EquipmentCatalog.computeStats(
      PlayableCharacterId.EMILIA,
      mapOf(EquipSlot.WEAPON to "iron_pipe")
    )
    assertEquals(0, emiliaStats.atkBonus)
    assertEquals(pipe.atkBonus * 4, emiliaStats.mpBonus)
    assertEquals(pipe.atkBonus, emiliaStats.spellPowerBonus)
  }

  @Test
  fun skillTree_enforcesSubaruArc2MagicGateAndRamHornFlag() {
    // Subaru's MAGIC button stays locked in Arc 1 without sub_spirit_contract
    assertFalse(SkillTreeCatalog.isMagicButtonUnlocked(PlayableCharacterId.SUBARU, emptySet()))
    assertTrue(SkillTreeCatalog.isMagicButtonUnlocked(PlayableCharacterId.SUBARU, setOf("sub_spirit_contract")))
    assertTrue(SkillTreeCatalog.isMagicButtonUnlocked(PlayableCharacterId.EMILIA, emptySet()))

    val contractNode = SkillTreeCatalog.byId["sub_spirit_contract"]
    assertNotNull(contractNode)
    assertEquals(2, contractNode!!.arc)
    assertFalse(
      SkillTreeCatalog.isNodeAvailable(
        node = contractNode,
        unlockedSkills = contractNode.requires.toSet(),
        currentArc = 1,
        permanentFlags = emptySet(),
        worldFlags = emptySet()
      )
    )
    assertTrue(
      SkillTreeCatalog.isNodeAvailable(
        node = contractNode,
        unlockedSkills = contractNode.requires.toSet(),
        currentArc = 2,
        permanentFlags = emptySet(),
        worldFlags = emptySet()
      )
    )

    val ramHornNode = SkillTreeCatalog.allNodes.firstOrNull { it.requiredStoryFlag == "storyFlag_horn_restored" }
    assertNotNull("Ram should have a top tier node gated by storyFlag_horn_restored", ramHornNode)
    assertFalse(
      SkillTreeCatalog.isNodeAvailable(
        node = ramHornNode!!,
        unlockedSkills = ramHornNode.requires.toSet(),
        currentArc = 2,
        permanentFlags = emptySet(),
        worldFlags = emptySet()
      )
    )
    assertTrue(
      SkillTreeCatalog.isNodeAvailable(
        node = ramHornNode,
        unlockedSkills = ramHornNode.requires.toSet(),
        currentArc = 2,
        permanentFlags = setOf("storyFlag_horn_restored"),
        worldFlags = emptySet()
      )
    )
  }

  @Test
  fun comboTable_andBestiary_coverFullRosterAndWeaponStyles() {
    assertTrue("ComboTable must contain at least 16 distinct nodes", ComboTable.nodes.size >= 16)
    val fistOpener = ComboTable.resolveNode(PlayerCombatInput.PUNCH_TAP, null, WeaponStyle.FISTS, false, false)
    val pipeOpener = ComboTable.resolveNode(PlayerCombatInput.PUNCH_TAP, null, WeaponStyle.PIPE, false, false)
    val kukriOpener = ComboTable.resolveNode(PlayerCombatInput.PUNCH_TAP, null, WeaponStyle.KUKRI, false, false)
    assertNotNull(fistOpener)
    assertNotNull(pipeOpener)
    assertNotNull(kukriOpener)

    for (arch in EnemyArchetype.entries) {
      val dossier = BestiaryRepository.getDossier(arch)
      assertNotNull("Missing Bestiary dossier for $arch", dossier)
      assertTrue(dossier!!.encounterHint.isNotBlank())
    }
  }

  @Test
  fun cutsceneManager_buildsInEngineSequencesAndCinematicDirectorLifecycleWorks() {
    val konbiniMap = WorldMaps.getMap(MapId.KONBINI_STORE)
    assertEquals(24, konbiniMap.width)
    assertEquals(18, konbiniMap.height)
    assertFalse("Konbini player spawn must be walkable", konbiniMap.isSolidAtWorld(238f, 286f))
    assertFalse("Konbini automatic doorway must be walkable", konbiniMap.isSolidAtWorld(384f, 432f))
    assertFalse("Konbini sidewalk must be walkable", konbiniMap.isSolidAtWorld(384f, 462f))

    val director = CinematicDirector()
    val player = PlayerRuntime(x = 512f, y = 448f)
    val npcs = WorldMaps.initialNpcs(1, emptySet())
    val enemies = WorldMaps.initialEnemies(1, emptySet())
    var activeMapId = MapId.ROYAL_PLAZA
    var finishedId: String? = null
    val host = object : CinematicDirector.Host {
      override val player: PlayerRuntime = player
      override val npcs: List<NpcRuntime> = npcs
      override val enemies: List<EnemyRuntime> = enemies
      override var currentMapId: MapId
        get() = activeMapId
        set(value) { activeMapId = value }
      override fun warpImmediate(mapId: MapId, x: Float, y: Float, facing: Direction8) {
        activeMapId = mapId; player.x = x; player.y = y; player.facing = facing
      }
      override fun spawnVfx(kind: String, x: Float, y: Float, colorHex: Long, label: String, radius: Float, lifeSec: Float) = Unit
      override fun playSfx(tag: String) = Unit
      override fun playMusic(track: String) = Unit
      override fun setEnvironmentWeather(weather: WeatherType) = Unit
      override fun triggerScreenShake(intensity: Float, durationSec: Float) = Unit
      override fun switchPlayerCharacter(charId: PlayableCharacterId) { player.activeCharacter = charId }
      override fun onSequenceCompleted(sequence: CinematicSequence) { finishedId = sequence.id }
    }

    val intro = CutsceneManager.buildIntroKonbiniCutscene()
    director.start(intro, host)
    assertTrue(director.isActive)
    assertEquals(MapId.KONBINI_STORE, activeMapId)
    assertTrue("Intro should spawn temp clerk inside Konbini", director.tempActors.any { it.id == "konbini_clerk" })

    // Speed toggle cycles 1x -> 2x -> 4x -> 1x
    assertEquals(2, director.toggleSpeed())
    assertEquals(4, director.toggleSpeed())
    assertEquals(1, director.toggleSpeed())

    // Skipping executes skipFinalSteps (warping to ROYAL_PLAZA) and cleans up all temp actors/camera state
    director.skip()
    assertFalse(director.isActive)
    assertEquals("intro_konbini_isekai", finishedId)
    assertEquals(MapId.ROYAL_PLAZA, activeMapId)
    assertTrue(director.tempActors.isEmpty())
    assertTrue(director.tempProps.isEmpty())
    assertFalse(director.camera.active)

    // Pre-reveal Emilia name check on alley rescue & manor arrival sequences
    val rescue = CutsceneManager.buildAlleyRescueCutscene(emiliaKnown = false)
    val rescueDlgs = rescue.steps.filterIsInstance<CinematicStep.Dialogue>()
    assertTrue(rescueDlgs.any { it.speaker == "SATELLA" })

    val thugs = CutsceneManager.buildThugsSurroundCutscene()
    assertTrue(thugs.steps.any { it is CinematicStep.SetMode && it.mode == CinematicMode.CHARACTER_FOCUS })
    assertEquals("OPEN_ALLEY_NEGOTIATE", thugs.onFinishChainAction)

    val beaten = CutsceneManager.buildSubaruBeatenCutscene()
    assertEquals("PLAY_EMILIA_RESCUE", beaten.onFinishChainAction)

    val lootApproach = CutsceneManager.buildLootHouseApproachCutscene(emiliaKnown = false)
    assertEquals("ENTER_LOOT_CELLAR", lootApproach.onFinishChainAction)

    val manor = CutsceneManager.buildManorArrivalCutscene()
    assertTrue(manor.steps.any { it is CinematicStep.FadeFromBlack })
    assertTrue(manor.steps.any { it is CinematicStep.Dialogue })
  }

  @Test
  fun cinematicDirector_runsParallelMovesCameraFocusAndSequentialDialogue() {
    val player = PlayerRuntime(x = 200f, y = 200f)
    val npcs = WorldMaps.initialNpcs(1, emptySet())
    val enemies = WorldMaps.initialEnemies(1, emptySet())
    var activeMapId = MapId.BACK_ALLEY
    var completed = false
    val vfxLog = mutableListOf<String>()
    val director = CinematicDirector()
    val host = object : CinematicDirector.Host {
      override val player: PlayerRuntime = player
      override val npcs: List<NpcRuntime> = npcs
      override val enemies: List<EnemyRuntime> = enemies
      override var currentMapId: MapId
        get() = activeMapId
        set(value) { activeMapId = value }
      override fun warpImmediate(mapId: MapId, x: Float, y: Float, facing: Direction8) {
        activeMapId = mapId; player.x = x; player.y = y
      }
      override fun spawnVfx(kind: String, x: Float, y: Float, colorHex: Long, label: String, radius: Float, lifeSec: Float) { vfxLog.add(kind) }
      override fun playSfx(tag: String) = Unit
      override fun playMusic(track: String) = Unit
      override fun setEnvironmentWeather(weather: WeatherType) = Unit
      override fun triggerScreenShake(intensity: Float, durationSec: Float) = Unit
      override fun switchPlayerCharacter(charId: PlayableCharacterId) = Unit
      override fun onSequenceCompleted(sequence: CinematicSequence) { completed = true }
    }

    val seq = CinematicSequence(
      id = "unit_test_seq",
      title = "Unit Test",
      steps = listOf(
        CinematicStep.SetMode(CinematicMode.CHARACTER_FOCUS),
        CinematicStep.SpawnTempActor("ally_test", "EMILIA", 100f, 200f),
        CinematicStep.Parallel(
          listOf(
            CinematicStep.MoveActor(CinematicActorRef.Player, 260f, 200f, speed = 120f),
            CinematicStep.CameraFocus(CameraTarget.Actor(CinematicActorRef.Player), zoom = 1.3f, durationSec = 0.25f)
          )
        ),
        CinematicStep.TriggerCombatAction(CinematicActorRef.Temp("ally_test"), CinematicActorRef.Player, vfxKind = "ice"),
        CinematicStep.Dialogue("EMILIA", "Stay behind me!", speakerActor = CinematicActorRef.Temp("ally_test"), autoFaceTarget = CinematicActorRef.Player)
      )
    )
    director.start(seq, host)
    repeat(11) { director.tick(0.05f) }
    assertTrue("Player should reach destination after parallel move", player.x >= 255f)
    assertTrue("Camera zoom should smoothly ramp up", director.camera.zoomMultiplier > 1.15f)
    assertTrue("Combat VFX should fire before dialogue", "ice" in vfxLog)
    val uiMid = director.buildUiState()!!
    assertTrue(uiMid.hasDialogue)
    assertEquals(AnimState.TALK, director.tempActors.first().animState)

    // Finish typewriter reveal and ensure speaker returns to IDLE while waiting for tap
    repeat(10) { director.tick(0.05f) }
    val uiReady = director.buildUiState()!!
    assertTrue(uiReady.waitingForTap)
    assertEquals(AnimState.IDLE, director.tempActors.first().animState)

    // Since reveal is complete, advancing closes dialogue & finishes sequence
    director.advance()
    director.tick(0.02f)
    assertTrue(completed)
    assertFalse(director.isActive)
    assertTrue(director.tempActors.isEmpty())
  }

  @Test
  fun storyMode_has13SequentialBeatsAndStrictLoop1DialogueGating() {
    val beats = NarrativeDatabase.arc1StoryBeats
    assertEquals(13, beats.size)
    assertEquals((1..13).toList(), beats.map { it.step })

    val mem = PersistentMemory()
    val emptyFlags = emptySet<String>()
    val reinhardEarly = NarrativeDatabase.buildDialogueForNpc(
      npcId = NpcId.REINHARD,
      loop = 1,
      worldFlags = emptyFlags,
      memory = mem,
      hasMetInLoop = false
    )
    val reinhardEarlyText = reinhardEarly.lines.joinToString(" ") { it.text }
    assertFalse("Reinhard should not spoil Bowel Hunter on Loop 1 Step 0", reinhardEarlyText.contains("Bowel Hunter", ignoreCase = true))
    assertFalse("Reinhard should not mention thugs before alley encounter", reinhardEarlyText.contains("thugs", ignoreCase = true))

    val kadomonEarly = NarrativeDatabase.buildDialogueForNpc(
      npcId = NpcId.KADOMON,
      loop = 1,
      worldFlags = emptyFlags,
      memory = mem,
      hasMetInLoop = false
    )
    val kadomonEarlyText = kadomonEarly.lines.joinToString(" ") { it.text }
    assertFalse("Kadomon should not spoil Felt before Emilia asks for help", kadomonEarlyText.contains("Felt", ignoreCase = true))

    // At Step 10 (searching capital together), collecting 2 clues reports loop1ClueCount == 2
    val clueFlags = setOf("story_step_10", "clue_kadomon_felt", "clue_plum_felt")
    assertEquals(2, NarrativeDatabase.loop1ClueCount(clueFlags))
  }

  @Test
  fun storyGuidance_routesCrossMapWaypointsAccurately() {
    val props = WorldMaps.initialProps()
    val mem = PersistentMemory()

    val step1FromPlaza = NarrativeDatabase.resolveObjectiveAndWaypoint(
      loop = 1,
      currentMapId = MapId.ROYAL_PLAZA,
      worldFlags = setOf("kadomon_intro"),
      memory = mem,
      props = props
    )
    assertEquals("portal_plaza_alley", step1FromPlaza.targetPortalId)
    assertNotNull(step1FromPlaza.crossMapHint)

    val step11FromPlaza = NarrativeDatabase.resolveObjectiveAndWaypoint(
      loop = 1,
      currentMapId = MapId.ROYAL_PLAZA,
      worldFlags = setOf("story_step_11"),
      memory = mem,
      props = props
    )
    assertEquals(MapId.ROYAL_PLAZA, step11FromPlaza.targetMapId)
    assertEquals("portal_plaza_alley", step11FromPlaza.targetPortalId)

    val step13InSlums = NarrativeDatabase.resolveObjectiveAndWaypoint(
      loop = 1,
      currentMapId = MapId.SLUMS_DISTRICT,
      worldFlags = setOf("story_step_13"),
      memory = mem,
      props = props
    )
    assertEquals("portal_slums_cellar", step13InSlums.targetPortalId)
  }

  @Test
  fun worldMaps_andSpriteLoader_haveRichDecorAndRegisteredHdProps() {
    val newHdProps = listOf(
      PropType.ROYAL_STATUE,
      PropType.FLOWER_CART,
      PropType.SLUM_SHACK,
      PropType.ALLEY_DEBRIS,
      PropType.LOOT_HOUSE_EXT,
      PropType.ROYAL_BANNER,
      PropType.TAVERN_COUNTER,
      PropType.ROSE_ARCH
    )
    for (pt in newHdProps) {
      assertTrue("Missing HD sprite registration for $pt", SpriteImageLoader.hasImageProp(pt))
    }

    val grouped = WorldMaps.initialProps().groupBy { it.mapId }
    assertTrue((grouped[MapId.ROYAL_PLAZA]?.size ?: 0) >= 45)
    assertTrue((grouped[MapId.BACK_ALLEY]?.size ?: 0) >= 25)
    assertTrue((grouped[MapId.SLUMS_DISTRICT]?.size ?: 0) >= 32)
    assertTrue((grouped[MapId.LOOT_CELLAR]?.size ?: 0) >= 20)
    assertTrue((grouped[MapId.CAPITAL_INN]?.size ?: 0) >= 20)
    assertTrue((grouped[MapId.FOREST_PATH]?.size ?: 0) >= 30)
    assertTrue((grouped[MapId.ROSWALL_COURTYARD]?.size ?: 0) >= 32)
  }

  @Test
  fun royalPlaza_isMassiveMazeWithFullBfsReachabilityToAllCornersStallsAndChests() {
    val plaza = WorldMaps.getMap(MapId.ROYAL_PLAZA)
    assertTrue("City width should be >= 90 tiles", plaza.width >= 90)
    assertTrue("City height should be >= 64 tiles", plaza.height >= 64)
    assertEquals(plaza.height, plaza.rows.size)
    for ((y, row) in plaza.rows.withIndex()) {
      assertEquals("Row $y length mismatch", plaza.width, row.length)
    }

    val spawnX = com.example.game.graphics.RoyalCityBuilder.SPAWN_X
    val spawnY = com.example.game.graphics.RoyalCityBuilder.SPAWN_Y
    val startTx = (spawnX / plaza.tileSize).toInt()
    val startTy = (spawnY / plaza.tileSize).toInt()
    assertFalse("Plaza spawn must be walkable", plaza.isSolidAtWorld(spawnX, spawnY))

    val visited = Array(plaza.height) { BooleanArray(plaza.width) }
    val queue = ArrayDeque<Pair<Int, Int>>()
    visited[startTy][startTx] = true
    queue.add(startTx to startTy)
    val dirs = arrayOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
    while (queue.isNotEmpty()) {
      val (cx, cy) = queue.removeFirst()
      for ((dx, dy) in dirs) {
        val nx = cx + dx
        val ny = cy + dy
        if (nx in 0 until plaza.width && ny in 0 until plaza.height && !visited[ny][nx]) {
          if (!plaza.isSolidAtWorld(nx * 32f + 16f, ny * 32f + 16f)) {
            visited[ny][nx] = true
            queue.add(nx to ny)
          }
        }
      }
    }

    fun assertReachable(label: String, wx: Float, wy: Float) {
      val tx = (wx / plaza.tileSize).toInt()
      val ty = (wy / plaza.tileSize).toInt()
      assertFalse("$label tile ($tx,$ty) is solid", plaza.isSolidAtWorld(wx, wy))
      assertTrue("$label at ($wx,$wy) tile ($tx,$ty) is NOT reachable from spawn!", visited[ty][tx])
    }

    val plazaProps = WorldMaps.initialProps().filter { it.mapId == MapId.ROYAL_PLAZA }
    assertTrue("Royal City should have >= 220 props (has ${plazaProps.size})", plazaProps.size >= 220)

    // Verify ALL 15 distinct medieval building archetypes are placed in the city
    val distinctBuildings = plazaProps.map { it.type }.filter { it.name.startsWith("BUILDING_") }.toSet()
    assertTrue(
      "Expected at least 15 distinct building types in Royal City (has ${distinctBuildings.size}: $distinctBuildings)",
      distinctBuildings.size >= 15
    )

    // Verify all 8 city district names resolve cleanly for the Mini-Map
    val districtNames = com.example.game.graphics.RoyalCityBuilder.districtLabels.map {
      com.example.game.graphics.RoyalCityBuilder.districtNameAt(it.tileX * 32f + 16f, it.tileY * 32f + 16f)
    }.toSet()
    assertTrue("Expected at least 8 distinct district names (got ${districtNames.size})", districtNames.size >= 8)

    // All portals reachable
    for (portal in plazaProps.filter { it.type == PropType.DOOR_PORTAL }) {
      assertReachable("Portal ${portal.id}", portal.x, portal.y)
    }
    // All 8 chests reachable across every neighborhood & canal park
    val chests = plazaProps.filter { it.type == PropType.CHEST }
    assertTrue("Expected at least 8 chests in Royal City (got ${chests.size})", chests.size >= 8)
    for (chest in chests) {
      assertReachable("Chest ${chest.id}", chest.x, chest.y)
    }
    // All 10 distinct market stalls reachable
    val expectedShops = setOf(
      "kadomon_stand",
      "bazaar_apothecary",
      "plaza_armory",
      "plaza_bakery",
      "plaza_curio",
      "plaza_tea",
      "plaza_caravan",
      "plaza_tailor",
      "plaza_florist",
      "plaza_provisions"
    )
    val stalls = plazaProps.filter { it.shopId != null }
    assertEquals(expectedShops, stalls.mapNotNull { it.shopId }.toSet())
    for (stall in stalls) {
      assertReachable("Stall ${stall.id} (${stall.shopId})", stall.x, stall.y)
    }
    // All plaza NPCs reachable
    for (npc in WorldMaps.initialNpcs(1, emptySet()).filter { it.mapId == MapId.ROYAL_PLAZA }) {
      assertReachable("NPC ${npc.id}", npc.x, npc.y)
    }

    // Verify canonical Royal Capital Plaza reference landmarks, staircase, carpet & bridges
    val requiredLandmarks = setOf(
      PropType.BUILDING_ROYAL_PALACE,
      PropType.BUILDING_GAZEBO_BLUE,
      PropType.STALL_APPA_WAGON,
      PropType.STALL_TEA_PINK,
      PropType.STALL_AWNING_ORANGE,
      PropType.STATUE_WINGED,
      PropType.STATUE_LION,
      PropType.ROYAL_BANNER_BLUE,
      PropType.STONE_BALUSTRADE,
      PropType.FLOWERBED_RECT,
      PropType.GATE_ARCH_PIER
    )
    for (lm in requiredLandmarks) {
      assertTrue("Missing reference landmark $lm in ROYAL_PLAZA", plazaProps.any { it.type == lm })
    }
    assertTrue("Missing Royal Selection Notice Board variant 1", plazaProps.any { it.type == PropType.NOTICE_BOARD && it.variant == 1 })
    assertTrue("Missing lakeside Rotunda variant 1", plazaProps.any { it.type == PropType.BUILDING_GAZEBO_BLUE && it.variant == 1 })

    // Verify Palace Grand Staircase, Processional Carpet, Upper Bridge, South Bridge & Waterfront reachable
    assertReachable("Palace Grand Staircase", 48f * 32f + 16f, 9f * 32f + 16f)
    assertReachable("Royal Processional Carpet", 48f * 32f + 16f, 17f * 32f + 16f)
    assertReachable("NW Palace Garden Entry", 29f * 32f + 16f, 9f * 32f + 16f)
    assertReachable("Upper Forge Canal Bridge", 70f * 32f + 16f, 10f * 32f + 16f)
    assertReachable("Grand South Bridge", 48f * 32f + 16f, 50f * 32f + 16f)
    assertReachable("Canal Wharf Park Landing", 48f * 32f + 16f, 56f * 32f + 16f)
    assertReachable("Bakery Village Waterfront", 12f * 32f + 16f, 56f * 32f + 16f)
    assertReachable("Cypress Terrace Waterfront", 80f * 32f + 16f, 56f * 32f + 16f)
    assertReachable("Silver Dragon Inn Exit", com.example.game.graphics.RoyalCityBuilder.INN_DOOR_X, com.example.game.graphics.RoyalCityBuilder.INN_EXIT_Y)
  }

  @Test
  fun cornerPlazaShops_haveDistinctInventoriesAndDisplayNames() {
    val shopIds = listOf(
      "kadomon_stand",
      "bazaar_apothecary",
      "plaza_armory",
      "plaza_bakery",
      "plaza_curio",
      "plaza_tea",
      "plaza_caravan",
      "plaza_tailor",
      "plaza_florist",
      "plaza_provisions"
    )
    val signatures = mutableSetOf<Set<String>>()
    for (shopId in shopIds) {
      val items = NarrativeDatabase.getDynamicShopItems(shopId, loop = 1, timePhase = TimePhase.MORNING, permanentFlags = emptySet())
      assertTrue("Shop $shopId should stock at least 3 items", items.size >= 3)
      val name = NarrativeDatabase.shopDisplayName(shopId)
      assertFalse("Shop $shopId needs custom display name", name == "LUGUNICA MERCHANT")
      signatures.add(items.map { it.id }.toSet())
    }
    assertEquals("Every city market shop should offer a distinct stock", shopIds.size, signatures.size)
  }

  @Test
  fun loop1AlleyThugs_areNearUnbeatableWithSecretSoloVictoryRewards() {
    val l1Thugs = WorldMaps.initialEnemies(1, emptySet()).filter {
      it.id in setOf("thug_ton", "thug_chin", "thug_kan")
    }
    assertEquals(3, l1Thugs.size)
    for (thug in l1Thugs) {
      assertTrue("Loop 1 ${thug.id} should have >= 1200 HP (was ${thug.maxHp})", thug.maxHp >= 1200)
    }

    val l2Thugs = WorldMaps.initialEnemies(2, emptySet()).filter {
      it.id in setOf("thug_ton", "thug_chin", "thug_kan")
    }
    assertEquals(3, l2Thugs.size)
    for (thug in l2Thugs) {
      assertTrue("Loop 2 ${thug.id} should return to normal HP scaling (was ${thug.maxHp})", thug.maxHp < 300)
    }

    // Secret solo-victory gear registered in both EquipmentCatalog & NarrativeDatabase.allItems
    val knuckles = EquipmentCatalog.get("alley_king_knuckles")
    val emblem = EquipmentCatalog.get("unbroken_emblem")
    assertNotNull(knuckles)
    assertNotNull(emblem)
    assertTrue(knuckles!!.atkBonus >= 12)
    assertNotNull(NarrativeDatabase.allItems["alley_king_knuckles"])
    assertNotNull(NarrativeDatabase.allItems["unbroken_emblem"])

    // Pre-reveal solo dialogue calls Emilia "Satella" and chains into emilia_l1_reveal_problem
    val soloDlg = NarrativeDatabase.buildAlleySoloVictoryDialogue(emiliaKnown = false)
    assertEquals("Satella", soloDlg.lines.first().speakerName)
    assertEquals("emilia_l1_reveal_problem", soloDlg.choices.first().nextNodeId)
  }

  @Test
  fun timePhase_fromHourHasNoBoundaryNightFlashes() {
    assertEquals(TimePhase.NIGHT, TimePhase.fromHour(5.995f))
    assertEquals(TimePhase.MORNING, TimePhase.fromHour(6.0f))
    assertEquals(TimePhase.MORNING, TimePhase.fromHour(11.995f))
    assertEquals(TimePhase.AFTERNOON, TimePhase.fromHour(12.0f))
    assertEquals(TimePhase.AFTERNOON, TimePhase.fromHour(16.995f))
    assertEquals(TimePhase.DUSK, TimePhase.fromHour(17.0f))
    assertEquals(TimePhase.DUSK, TimePhase.fromHour(19.995f))
    assertEquals(TimePhase.NIGHT, TimePhase.fromHour(20.0f))
    assertEquals(TimePhase.NIGHT, TimePhase.fromHour(23.999f))
    assertEquals(TimePhase.NIGHT, TimePhase.fromHour(24.0f))
  }

  @Test
  fun cityLife_diverseSpeciesNightSchedulesCarriagesAndPickpocketsWork() {
    val plaza = WorldMaps.getMap(MapId.ROYAL_PLAZA)
    val life = com.example.game.engine.CityLifeController(kotlin.random.Random(42))
    life.reset(initialHour = 9.5f)

    // All 5 species present and registered with bundled pixel-art image sprites
    val presentSpecies = life.citizens.map { it.species }.toSet()
    assertEquals(com.example.game.engine.CitizenSpecies.entries.toSet(), presentSpecies)
    assertTrue("Expected at least 12 living citizens", life.citizens.size >= 12)
    for (sp in com.example.game.engine.CitizenSpecies.entries) {
      assertTrue("Missing image sprite for ${sp.spriteRoleKey}", com.example.game.graphics.SpriteImageLoader.hasCharacterImage(sp.spriteRoleKey))
    }
    assertTrue("Missing image sprite for KID_THIEF", com.example.game.graphics.SpriteImageLoader.hasCharacterImage("KID_THIEF"))

    // Every citizen spawns, waypoints, and home door sit on walkable ground
    for (c in life.citizens) {
      assertFalse("${c.name} spawn (${c.x},${c.y}) is solid", plaza.isSolidAtWorld(c.x, c.y))
      assertFalse("${c.name} home door (${c.homeDoorX},${c.homeDoorY}) is solid", plaza.isSolidAtWorld(c.homeDoorX, c.homeDoorY))
      for ((wx, wy) in c.waypoints) {
        assertFalse("${c.name} waypoint ($wx,$wy) is solid", plaza.isSolidAtWorld(wx, wy))
      }
    }
    for (k in life.pickpockets) {
      assertFalse("${k.name} spawn (${k.x},${k.y}) is solid", plaza.isSolidAtWorld(k.x, k.y))
      for ((rx, ry) in k.roamPoints) {
        assertFalse("${k.name} roam ($rx,$ry) is solid", plaza.isSolidAtWorld(rx, ry))
      }
    }

    // Grand E-W Boulevard carriage track is completely clear between West & East gates
    for (tx in 2..93) {
      val wx = tx * 32f + 16f
      assertFalse("Boulevard blocked at tx=$tx (x=$wx, y=${com.example.game.engine.CityLifeController.BOULEVARD_Y})",
        plaza.isSolidAtWorld(wx, com.example.game.engine.CityLifeController.BOULEVARD_Y))
    }

    // Step Otto's carriage forward until it reaches its Central Fountain Plaza stop and opens trading
    val otto = life.carriages.first()
    var arrivedCount = 0
    repeat(120) {
      life.step(
        dt = 0.1f, currentMapId = MapId.ROYAL_PLAZA, map = plaza, gameHour = 10.0f,
        playerX = 100f, playerY = 100f, playerCoins = 50, allowTheft = false,
        onPickpocketSteal = { _, _ -> }, onPickpocketEscaped = { _, _ -> },
        onCarriageArrived = { arrivedCount++ }
      )
    }
    assertTrue("Otto's dragon carriage should stop and trade along the boulevard", otto.isTrading || arrivedCount > 0)

    // Carriage trader rotating stock and custom display name
    val morningWares = NarrativeDatabase.getDynamicShopItems("carriage_trader", 1, TimePhase.MORNING, emptySet())
    assertTrue("carriage_trader should stock >= 5 items", morningWares.size >= 5)
    assertEquals("GROUND-DRAGON TRADE CARRIAGE", NarrativeDatabase.shopDisplayName("carriage_trader"))

    // Night curfew brings non-night-owl citizens indoors & parks carriages off-route
    life.reset(initialHour = 21.5f)
    val indoorCount = life.citizens.count { it.isIndoors }
    assertTrue("Most citizens should be indoors at night (was $indoorCount/${life.citizens.size})", indoorCount >= life.citizens.size - 3)
    assertTrue("Carriages should pause off-route at deep night", life.carriages.all { it.isOffRoute })

    // Dawn re-emerges citizens back outside
    life.step(
      dt = 0.1f, currentMapId = MapId.ROYAL_PLAZA, map = plaza, gameHour = 6.5f,
      playerX = 100f, playerY = 100f, playerCoins = 50, allowTheft = false,
      onPickpocketSteal = { _, _ -> }, onPickpocketEscaped = { _, _ -> }
    )
    assertTrue("All citizens should come outside in the morning", life.citizens.none { it.isIndoors })

    // Pickpocket kid steals coins when player passes close by, then refunds + bonus when caught
    life.reset(initialHour = 11.0f)
    val pip = life.pickpockets.first()
    pip.cooldownTimer = 0f
    var coins = 40
    var stolenAmt = 0
    repeat(60) {
      life.step(
        dt = 0.08f, currentMapId = MapId.ROYAL_PLAZA, map = plaza, gameHour = 11.0f,
        playerX = pip.x + 12f, playerY = pip.y, playerCoins = coins, allowTheft = true,
        onPickpocketSteal = { _, amt ->
          stolenAmt = amt
          coins -= amt
        },
        onPickpocketEscaped = { _, _ -> }
      )
      if (stolenAmt > 0) return@repeat
    }
    assertTrue("Pickpocket kid should have stolen coins (stolen=$stolenAmt)", stolenAmt in 6..16)
    assertEquals(com.example.game.engine.ThiefState.FLEEING, pip.state)

    val caught = life.tryCatchFleeingKid(pip.x + 10f, pip.y)
    assertNotNull("Fleeing pickpocket should be catchable", caught)
    assertEquals(stolenAmt, caught!!.second)
    assertTrue("Catching should grant a small recovered bonus", caught.third >= 0)
    assertEquals(com.example.game.engine.ThiefState.COOLDOWN, pip.state)
  }

  @Test
  fun fateDefier_encountersRewardsCutscenesAndQuests_areComplete() {
    // 1. Both canon death scenes offer a playable Fate-Defier choice AND a canon death choice
    val romL1 = NarrativeDatabase.buildDialogueForNpc(NpcId.ROM, 1, emptySet(), PersistentMemory(loopCount = 1), false)
    assertTrue(romL1.onFinishTriggerDeath == null)
    assertTrue(romL1.choices.any { it.setWorldFlag == "loop1_elsa_defiance_started" })
    assertTrue(romL1.choices.any { it.triggerDeathReason != null })

    val elsaL2Ambush = NarrativeDatabase.getFollowUpNode("elsa_loop2_ambush", 2)
    assertNotNull(elsaL2Ambush)
    assertTrue(elsaL2Ambush!!.onFinishTriggerDeath == null)
    assertTrue(elsaL2Ambush.choices.any { it.setWorldFlag == "loop2_elsa_defiance_started" })
    assertTrue(elsaL2Ambush.choices.any { it.triggerDeathReason != null })

    // Mid-fight Rom lines prevent death dialogue re-trigger during Loop 1 & Loop 2 duels
    val romL1Fighting = NarrativeDatabase.buildDialogueForNpc(
      NpcId.ROM, 1, setOf("loop1_elsa_defiance_started"), PersistentMemory(loopCount = 1), false
    )
    assertEquals("rom_loop1_fighting", romL1Fighting.id)
    val romL2Fighting = NarrativeDatabase.buildDialogueForNpc(
      NpcId.ROM, 2, setOf("loop2_elsa_defiance_started"), PersistentMemory(loopCount = 2), false
    )
    assertEquals("rom_loop2_fighting", romL2Fighting.id)

    // 2. Extreme boss scaling for Loop 1 Nightmare, Loop 2 Ambush, and Loop 3 Solo Elsa + walkable spawns
    val l1Elsa = WorldMaps.createLoop1NightmareElsa()
    assertEquals(GameBalance.ELSA_LOOP1_NIGHTMARE_HP, l1Elsa.maxHp)
    assertEquals(GameBalance.ELSA_LOOP1_SHIELD_CHARGES, l1Elsa.magicShieldCharges)
    assertTrue(l1Elsa.isHostile)
    assertFalse(WorldMaps.getMap(MapId.LOOT_CELLAR).isSolidAtWorld(l1Elsa.x, l1Elsa.y))

    val l2Elsa = WorldMaps.initialEnemies(2, emptySet()).first { it.archetype == EnemyArchetype.ELSA_BOSS }
    assertEquals(GameBalance.ELSA_LOOP2_AMBUSH_HP, l2Elsa.maxHp)
    assertEquals(GameBalance.ELSA_LOOP2_SHIELD_CHARGES, l2Elsa.magicShieldCharges)
    assertFalse("Loop 2 Elsa should wait until negotiation/challenge", l2Elsa.isHostile)

    val l3Elsa = WorldMaps.initialEnemies(3, emptySet()).first { it.archetype == EnemyArchetype.ELSA_BOSS }
    assertEquals(GameBalance.ELSA_LOOP3_SOLO_HP, l3Elsa.maxHp)
    assertEquals(GameBalance.ELSA_LOOP3_SHIELD_CHARGES, l3Elsa.magicShieldCharges)

    // 3. All 6 new secret legendary items exist in both EquipmentCatalog & NarrativeDatabase.allItems
    val secretIds = listOf(
      "fatebreaker_cloak",
      "crimson_kukri_fang",
      "roms_giant_maul",
      "felt_wind_scarf",
      "witch_defier_signet",
      "zero_death_crown"
    )
    for (id in secretIds) {
      assertNotNull("Missing EquipmentCatalog item: $id", EquipmentCatalog.get(id))
      assertNotNull("Missing NarrativeDatabase item: $id", NarrativeDatabase.allItems[id])
    }

    // 4. All 4 exception cutscenes respect pre-reveal "Satella" naming and chain actions
    val alleyCs = CutsceneManager.buildAlleySoloMiracleCutscene(emiliaKnown = false)
    assertEquals("OPEN_ALLEY_SOLO_DIALOGUE", alleyCs.onFinishChainAction)
    assertEquals("SATELLA", alleyCs.steps.filterIsInstance<CinematicStep.Dialogue>().last().speaker)

    val l1Cs = CutsceneManager.buildLoop1CellarMiracleCutscene(emiliaKnown = false)
    assertEquals("OPEN_LOOP1_ELSA_MIRACLE_DIALOGUE", l1Cs.onFinishChainAction)
    assertEquals("SATELLA", l1Cs.steps.filterIsInstance<CinematicStep.Dialogue>().last().speaker)
    assertTrue(l1Cs.steps.any { it is CinematicStep.TriggerCombatAction || it is CinematicStep.CameraFocus })

    val l2Cs = CutsceneManager.buildLoop2AmbushSurvivalCutscene(emiliaKnown = false)
    assertEquals("OPEN_LOOP2_ELSA_MIRACLE_DIALOGUE", l2Cs.onFinishChainAction)

    val soloCs = CutsceneManager.buildElsaSoloNoReinhardCutscene(emiliaKnown = true)
    assertEquals("OPEN_ELSA_SOLO_MIRACLE_DIALOGUE", soloCs.onFinishChainAction)

    // 5. All 3 exception victory dialogues unlock Emilia & complete Arc 1
    val l1Dlg = NarrativeDatabase.buildLoop1CellarMiracleDialogue(zeroDeaths = true)
    assertEquals("epilogue_completed", l1Dlg.onFinishMemoryFlag)
    assertEquals(PlayableCharacterId.EMILIA, l1Dlg.onFinishUnlockCharacter)
    assertTrue(l1Dlg.lines.last().text.contains("ZERO DEATHS"))

    val l2Dlg = NarrativeDatabase.buildLoop2AmbushSurvivalDialogue()
    assertEquals("epilogue_completed", l2Dlg.onFinishMemoryFlag)
    val soloDlg = NarrativeDatabase.buildElsaSoloNoReinhardDialogue(loop = 3)
    assertEquals("epilogue_completed", soloDlg.onFinishMemoryFlag)
    assertTrue(soloDlg.lines.any { it.text.contains("Loop 3") })

    // 6. Quest Log reflects alternate main_vol1 completion & permanent [FATE DEFIED] cards
    val allMiraclesMem = PersistentMemory(
      loopCount = 1,
      totalDeaths = 0,
      permanentFlags = setOf(
        "epilogue_completed",
        "secret_beat_alley_thugs_solo",
        "secret_loop1_elsa_clear",
        "secret_loop2_elsa_clear",
        "secret_elsa_without_reinhard",
        "secret_zero_death_arc1"
      )
    )
    val quests = NarrativeDatabase.initialQuests(1, allMiraclesMem)
    val mainQuest = quests.first { it.id == "main_vol1" }
    assertTrue(mainQuest.title.contains("Night One Miracle"))
    assertEquals(5, NarrativeDatabase.buildFateDefierQuests(allMiraclesMem).size)
    assertTrue(quests.any { it.id == "secret_zero_death_crown" })
    assertTrue(quests.any { it.id == "secret_fate_defier_alley" })
    assertTrue(quests.any { it.id == "secret_fate_defier_l1" })
    assertTrue(quests.any { it.id == "secret_fate_defier_l2" })
    assertTrue(quests.any { it.id == "secret_fate_defier_solo_elsa" })

    // Reinhard & Rom post-epilogue reactions recognize Fate-Defier clears
    val reinhardPost = NarrativeDatabase.buildDialogueForNpc(NpcId.REINHARD, 1, emptySet(), allMiraclesMem, false)
    assertEquals("reinhard_post_epilogue", reinhardPost.id)
    val romPost = NarrativeDatabase.buildDialogueForNpc(NpcId.ROM, 1, emptySet(), allMiraclesMem, false)
    assertEquals("rom_post_epilogue", romPost.id)
  }

  @Test
  fun bossDifficultyAndCooldowns_guardRecoveryAndParryRewardWork() {
    // Higher boss difficulty tiers & strict L1 > L2 > L3 > L4 HP ordering
    assertTrue("Base Elsa HP should be >= 900", GameBalance.ELSA_BASE_HP >= 900)
    assertTrue("Wolgarm Alpha HP should be >= 500", GameBalance.WOLGARM_ALPHA_HP >= 500)
    assertTrue(GameBalance.ELSA_LOOP1_NIGHTMARE_HP > GameBalance.ELSA_LOOP2_AMBUSH_HP)
    assertTrue(GameBalance.ELSA_LOOP2_AMBUSH_HP > GameBalance.ELSA_LOOP3_SOLO_HP)
    assertTrue(GameBalance.ELSA_LOOP3_SOLO_HP > GameBalance.ELSA_BASE_HP)
    assertTrue("Potion cooldown must be positive", GameBalance.POTION_COOLDOWN_SEC > 0f)
    assertTrue("Guard success cooldown must be positive", GameBalance.GUARD_SUCCESS_COOLDOWN_SEC > 0f)

    val loop4Elsa = WorldMaps.initialEnemies(4, emptySet()).first { it.archetype == EnemyArchetype.ELSA_BOSS }
    assertEquals(GameBalance.ELSA_BASE_HP, loop4Elsa.maxHp)
    assertEquals(GameBalance.ELSA_BASE_ATK, loop4Elsa.attackDamage)
    assertEquals(GameBalance.ELSA_BASE_SHIELD_CHARGES, loop4Elsa.magicShieldCharges)

    val loop4Alpha = WorldMaps.initialEnemies(4, emptySet()).first { it.archetype == EnemyArchetype.WOLGARM_ALPHA }
    assertEquals(GameBalance.WOLGARM_ALPHA_HP, loop4Alpha.maxHp)

    val controller = CombatController()
    val map = WorldMaps.getMap(MapId.ROYAL_PLAZA)

    // 1. Successful regular guard triggers guardCooldownTimer & blocks re-guard / parry until recovered
    val guardPlayer = PlayerRuntime(x = 512f, y = 448f, facing = Direction8.E)
    controller.setBlocking(guardPlayer, true)
    assertTrue(guardPlayer.isBlocking)
    // Advance past any initial parry frames into regular steady guard
    controller.stepPlayer(0.35f, guardPlayer, map, 0f, 0f, false, MapId.ROYAL_PLAZA, emptyList(), false)
    controller.damagePlayer(guardPlayer, 20, "Kukri Slash", guardPlayer.x + 28f, guardPlayer.y)
    assertFalse("Regular guard drops after absorbing a hit", guardPlayer.isBlocking)
    assertTrue(
      "Guard cooldown should engage after successful block (was ${guardPlayer.guardCooldownTimer})",
      guardPlayer.guardCooldownTimer >= GameBalance.GUARD_SUCCESS_COOLDOWN_SEC - 0.01f
    )
    controller.setBlocking(guardPlayer, true)
    assertFalse("Cannot re-guard while guard cooldown active", guardPlayer.isBlocking)
    assertFalse("Cannot parry while guard cooldown active", controller.triggerParry(guardPlayer))

    // Stepping past cooldown duration restores guard & parry
    var remaining = GameBalance.GUARD_SUCCESS_COOLDOWN_SEC + 0.25f
    while (remaining > 0f) {
      val step = minOf(0.05f, remaining)
      controller.stepPlayer(step, guardPlayer, map, 0f, 0f, false, MapId.ROYAL_PLAZA, emptyList(), false)
      remaining -= step
    }
    assertEquals(0f, guardPlayer.guardCooldownTimer, 0.001f)
    controller.setBlocking(guardPlayer, true)
    assertTrue("Guard works again once cooldown expires", guardPlayer.isBlocking)

    // 2. Timed PARRY does NOT incur guardCooldownTimer
    val parryPlayer = PlayerRuntime(x = 512f, y = 448f, facing = Direction8.E)
    assertTrue(controller.triggerParry(parryPlayer))
    controller.damagePlayer(parryPlayer, 20, "Timed Strike", parryPlayer.x + 28f, parryPlayer.y)
    assertEquals("Timed parry keeps 0 guard cooldown", 0f, parryPlayer.guardCooldownTimer, 0.001f)
  }

  @Test
  fun vol1Cutscenes_andArc1FinaleDialogue_coverRequestedCanonBeats() {
    val l1Tragedy = CutsceneManager.buildLoop1CellarTragedyCutscene(emiliaKnown = false)
    assertTrue(l1Tragedy.steps.any { it is CinematicStep.TriggerCombatAction })
    assertEquals("OPEN_LOOP1_ROM_DILEMMA", l1Tragedy.onFinishChainAction)
    assertTrue(
      l1Tragedy.steps.filterIsInstance<CinematicStep.Dialogue>()
        .any { it.text.contains("Satella", ignoreCase = true) }
    )

    val l2Wake = CutsceneManager.buildLoop2AwakeningCutscene()
    assertEquals("loop2_awakening_seen", l2Wake.onFinishWorldFlag)

    val l2Bid = CutsceneManager.buildLoop2BiddingWarCutscene()
    assertEquals("OPEN_LOOP2_AMBUSH_DILEMMA", l2Bid.onFinishChainAction)
    assertTrue(l2Bid.steps.filterIsInstance<CinematicStep.Dialogue>().size >= 3)

    val l3Wake = CutsceneManager.buildLoop3AwakeningCutscene()
    assertEquals("loop3_awakening_seen", l3Wake.onFinishWorldFlag)

    val l3Taboo = CutsceneManager.buildLoop3SatellaTabooCutscene(emiliaKnown = false)
    assertEquals("loop3_taboo_cutscene_seen", l3Taboo.onFinishWorldFlag)
    assertEquals("SATELLA", l3Taboo.steps.filterIsInstance<CinematicStep.Dialogue>().last().speaker)

    val l3Chips = CutsceneManager.buildLoop3ChipsRealizationCutscene()
    assertEquals("OPEN_LOOP3_ALLEY_DILEMMA", l3Chips.onFinishChainAction)

    val l4Wake = CutsceneManager.buildLoop4AwakeningCutscene()
    assertEquals("loop4_awakening_seen", l4Wake.onFinishWorldFlag)

    val l4Reinhard = CutsceneManager.buildLoop4ReinhardAlleyCutscene()
    assertEquals("reinhard_recruited", l4Reinhard.onFinishWorldFlag)
    assertEquals("met_reinhard", l4Reinhard.onFinishMemoryFlag)

    val l4NearMiss = CutsceneManager.buildLoop4ElsaSlumsNearMissCutscene()
    assertEquals("loop4_elsa_nearmiss_seen", l4NearMiss.onFinishWorldFlag)

    val ch5Puck = CutsceneManager.buildChapter5PuckBlockCutscene(emiliaKnown = false)
    assertEquals("OPEN_ELSA_LOOP4_INTRO", ch5Puck.onFinishChainAction)
    assertEquals("SATELLA", ch5Puck.steps.filterIsInstance<CinematicStep.Dialogue>().first().speaker)

    val reinhardSaves = CutsceneManager.buildReinhardSavesTheDayCutscene(emiliaKnown = false)
    assertEquals("OPEN_ARC1_FINALE_DIALOGUE", reinhardSaves.onFinishChainAction)
    val saveText = reinhardSaves.steps.filterIsInstance<CinematicStep.Dialogue>().joinToString(" ") { it.speaker + " " + it.text }
    assertTrue(saveText.contains("Felt", ignoreCase = true))
    assertTrue(saveText.contains("retreat", ignoreCase = true))

    val finaleDlg = NarrativeDatabase.buildVictoryEpilogueNode()
    val finaleText = finaleDlg.lines.joinToString(" ") { it.text }
    assertTrue(finaleText.contains("Royal Selection"))
    assertTrue(finaleText.contains("I want to know your name."))
    assertTrue(finaleText.contains("My name is Emilia. Just Emilia."))
    assertTrue(finaleText.contains("unequal compensation"))

    val moonEpilogue = CutsceneManager.buildMoonIsWatchingEpilogueCutscene()
    assertEquals("emilia_name_known", moonEpilogue.onFinishMemoryFlag)
    assertTrue(moonEpilogue.steps.any { it is CinematicStep.SetEnvironment && it.moonlightBeam == true })
    val moonText = moonEpilogue.steps.filterIsInstance<CinematicStep.Dialogue>().joinToString(" ") { it.text }
    assertTrue(moonText.contains("Royal Selection"))
    assertTrue(moonText.contains("taking care of Subaru"))
    assertTrue(moonText.contains("This may be the last time I can look up at the moon and feel at ease"))
  }

  @Test
  fun guidedQuestsAcrossLoops2To4_actII_cellarPasswordAndLoop3AlleyDilemma() {
    val props = WorldMaps.initialProps()

    // Loop 2 guided steps (1..5)
    val l2Step1 = NarrativeDatabase.resolveObjectiveAndWaypoint(
      loop = 2, currentMapId = MapId.ROYAL_PLAZA, worldFlags = emptySet(), memory = PersistentMemory(loopCount = 2), props = props
    )
    assertEquals(1, l2Step1.step)
    assertEquals(5, l2Step1.total)
    assertEquals(NpcId.KADOMON, l2Step1.targetNpcId)

    val l2Step4 = NarrativeDatabase.resolveObjectiveAndWaypoint(
      loop = 2, currentMapId = MapId.LOOT_CELLAR, worldFlags = setOf("kadomon_loop2_talked"), memory = PersistentMemory(loopCount = 2), props = props
    )
    assertEquals(4, l2Step4.step)
    assertEquals(NpcId.ROM, l2Step4.targetNpcId)

    // Loop 3 guided steps (1..4) + Fate-Defier Back Alley dilemma
    val l3Step2 = NarrativeDatabase.resolveObjectiveAndWaypoint(
      loop = 3, currentMapId = MapId.ROYAL_PLAZA, worldFlags = setOf("emilia_offended_loop3"), memory = PersistentMemory(loopCount = 3), props = props
    )
    assertEquals(2, l3Step2.step)
    assertEquals("portal_plaza_alley", l3Step2.targetPortalId)

    val l3Dilemma = NarrativeDatabase.buildLoop3AlleyAmbushDialogue()
    assertTrue(l3Dilemma.choices.any { it.setWorldFlag == "loop3_alley_defiance" })
    assertTrue(l3Dilemma.choices.any { it.triggerDeathReason != null })

    // Loop 4 guided steps (1..6)
    val l4Mem = PersistentMemory(loopCount = 4)
    val l4Step1 = NarrativeDatabase.resolveObjectiveAndWaypoint(4, MapId.ROYAL_PLAZA, emptySet(), l4Mem, props = props)
    assertEquals(1, l4Step1.step)
    assertEquals(6, l4Step1.total)
    val l4Step3 = NarrativeDatabase.resolveObjectiveAndWaypoint(
      4, MapId.SLUMS_DISTRICT, setOf("kadomon_loop4_tip", "reinhard_recruited"), l4Mem, props = props
    )
    assertEquals(3, l4Step3.step)
    assertEquals(NpcId.FELT, l4Step3.targetNpcId)
    val l4Step6 = NarrativeDatabase.resolveObjectiveAndWaypoint(
      4, MapId.LOOT_CELLAR, setOf("reinhard_recruited", "elsa_boss_started"), l4Mem, props = props
    )
    assertEquals(6, l4Step6.step)

    // 3-part Loot Cellar password follow-up nodes (Loop 2 & Loop 4 jokes)
    val pw1L2 = NarrativeDatabase.getFollowUpNode("cellar_pw_1", 2)
    val pw2L4 = NarrativeDatabase.getFollowUpNode("cellar_pw_2", 4)
    val pw3L2 = NarrativeDatabase.getFollowUpNode("cellar_pw_3", 2)
    assertNotNull(pw1L2)
    assertNotNull(pw2L4)
    assertNotNull(pw3L2)
    assertEquals("cellar_pw_2", pw1L2!!.choices.first().nextNodeId)
    assertTrue(pw2L4!!.choices.first().text.contains("Ahab"))
    assertEquals("loop2_password_passed", pw3L2!!.choices.first().setWorldFlag)

    // Act II guided progression advances through Rem -> Ram -> Beatrice -> Forest Trail & includes side_where_is_felt
    val act2Mem = PersistentMemory(loopCount = 4, permanentFlags = setOf("epilogue_completed"))
    val act2Quests = NarrativeDatabase.initialQuests(4, act2Mem)
    assertTrue(act2Quests.any { it.id == "side_where_is_felt" })
    assertEquals(1, NarrativeDatabase.resolveObjectiveAndWaypoint(4, MapId.ROSWALL_COURTYARD, emptySet(), act2Mem, props = props).step)
    assertEquals(2, NarrativeDatabase.resolveObjectiveAndWaypoint(4, MapId.ROSWALL_COURTYARD, setOf("met_rem_act2"), act2Mem, props = props).step)
    assertEquals(3, NarrativeDatabase.resolveObjectiveAndWaypoint(4, MapId.ROSWALL_COURTYARD, setOf("met_rem_act2", "met_ram_act2"), act2Mem, props = props).step)
    assertEquals(4, NarrativeDatabase.resolveObjectiveAndWaypoint(4, MapId.ROSWALL_COURTYARD, setOf("met_rem_act2", "met_ram_act2", "met_beatrice_act2"), act2Mem, props = props).step)
  }

  @Test
  fun all23Cutscenes_completeWithoutFreezes_andLawsonKonbiniSpritesResolveCleanly() {
    // 1. Konbini store layout, staff roles, and automatic sliding door exist
    val cashierSpec = HdPixelCharacterSprites.specFor("KONBINI_CASHIER")
    val staffSpec = HdPixelCharacterSprites.specFor("KONBINI_STAFF")
    assertEquals(HdPixelCharacterSprites.RoleKind.KONBINI_CASHIER, cashierSpec.role)
    assertEquals(HdPixelCharacterSprites.RoleKind.KONBINI_STAFF, staffSpec.role)

    val konbiniProps = WorldMaps.initialProps().filter { it.mapId == MapId.KONBINI_STORE }
    assertTrue(konbiniProps.any { it.type == PropType.KONBINI_SLIDING_DOOR })
    assertTrue(konbiniProps.any { it.type == PropType.KONBINI_COUNTER })
    assertTrue(konbiniProps.any { it.type == PropType.KONBINI_FRIDGE })
    assertTrue(konbiniProps.any { it.type == PropType.KONBINI_FREEZER })
    assertTrue(konbiniProps.any { it.type == PropType.KONBINI_MAGAZINE_RACK })
    assertTrue(konbiniProps.any { it.type == PropType.KONBINI_COFFEE_TRASH })
    assertTrue(konbiniProps.any { it.type == PropType.KONBINI_EAT_IN })
    assertTrue(konbiniProps.count { it.type == PropType.KONBINI_SHELF } >= 3)

    // 2. CopyOnWriteArrayList CombatEffect removal safety (root cause of prior freezes)
    val effects = java.util.concurrent.CopyOnWriteArrayList<CombatEffect>()
    effects.add(CombatEffect(id = 1L, kind = "spark", x = 100f, y = 100f, life = 0.05f, maxLife = 0.05f))
    for (ef in effects) {
      ef.life -= 0.1f
    }
    if (effects.any { it.life <= 0f }) {
      effects.removeAll { it.life <= 0f }
    }
    assertTrue(effects.isEmpty())

    // 3. Play every single cutscene end-to-end via CinematicDirector ticks + dialogue advances
    val sequences = listOf(
      CutsceneManager.buildIntroKonbiniCutscene(),
      CutsceneManager.buildThugsSurroundCutscene(),
      CutsceneManager.buildSubaruBeatenCutscene(),
      CutsceneManager.buildAlleyRescueCutscene(false),
      CutsceneManager.buildLootHouseApproachCutscene(false),
      CutsceneManager.buildManorArrivalCutscene(),
      CutsceneManager.buildNameRevealCutscene(),
      CutsceneManager.buildAlleySoloMiracleCutscene(false),
      CutsceneManager.buildLoop1CellarMiracleCutscene(false),
      CutsceneManager.buildLoop2AmbushSurvivalCutscene(false),
      CutsceneManager.buildElsaSoloNoReinhardCutscene(true),
      CutsceneManager.buildLoop1CellarTragedyCutscene(false),
      CutsceneManager.buildLoop2AwakeningCutscene(),
      CutsceneManager.buildLoop2BiddingWarCutscene(),
      CutsceneManager.buildLoop3AwakeningCutscene(),
      CutsceneManager.buildLoop3SatellaTabooCutscene(false),
      CutsceneManager.buildLoop3ChipsRealizationCutscene(),
      CutsceneManager.buildLoop4AwakeningCutscene(),
      CutsceneManager.buildLoop4ReinhardAlleyCutscene(),
      CutsceneManager.buildLoop4ElsaSlumsNearMissCutscene(),
      CutsceneManager.buildChapter5PuckBlockCutscene(false),
      CutsceneManager.buildReinhardSavesTheDayCutscene(false),
      CutsceneManager.buildMoonIsWatchingEpilogueCutscene()
    )
    assertEquals(23, sequences.size)

    for (seq in sequences) {
      val director = CinematicDirector()
      val player = PlayerRuntime(x = 520f, y = 288f)
      val npcs = WorldMaps.initialNpcs(4, emptySet())
      val enemies = WorldMaps.initialEnemies(4, emptySet())
      var currentMap = when {
        seq.id.contains("alley") || seq.id.contains("thugs") || seq.id.contains("beaten") || seq.id.contains("reinhard_alley") || seq.id.contains("chips") -> MapId.BACK_ALLEY
        seq.id.contains("nearmiss") || seq.id.contains("loot_house_approach") -> MapId.SLUMS_DISTRICT
        seq.id.contains("cellar") || seq.id.contains("bidding") || seq.id.contains("ambush") || seq.id.contains("puck_block") || seq.id.contains("reinhard_saves") || seq.id.contains("epilogue") || seq.id.contains("solo_miracle") -> MapId.LOOT_CELLAR
        seq.id.contains("manor") -> MapId.ROSWALL_COURTYARD
        else -> MapId.ROYAL_PLAZA
      }
      var completed = false
      val host = object : CinematicDirector.Host {
        override val player: PlayerRuntime = player
        override val npcs: List<NpcRuntime> = npcs
        override val enemies: List<EnemyRuntime> = enemies
        override var currentMapId: MapId
          get() = currentMap
          set(value) { currentMap = value }
        override fun warpImmediate(mapId: MapId, x: Float, y: Float, facing: Direction8) {
          currentMap = mapId; player.x = x; player.y = y; player.facing = facing
        }
        override fun spawnVfx(kind: String, x: Float, y: Float, colorHex: Long, label: String, radius: Float, lifeSec: Float) = Unit
        override fun playSfx(tag: String) = Unit
        override fun playMusic(track: String) = Unit
        override fun setEnvironmentWeather(weather: WeatherType) = Unit
        override fun triggerScreenShake(intensity: Float, durationSec: Float) = Unit
        override fun switchPlayerCharacter(charId: PlayableCharacterId) { player.activeCharacter = charId }
        override fun onSequenceCompleted(sequence: CinematicSequence) { completed = true }
      }

      director.start(seq, host)
      var safetyTicks = 0
      while (director.isActive && safetyTicks < 1800) {
        safetyTicks++
        director.tick(0.05f)
        val ui = director.buildUiState()
        if (ui != null && ui.hasDialogue) {
          director.advance()
        }
      }
      assertTrue("Cutscene ${seq.id} hung or failed to finish within 90s simulated time", completed && !director.isActive)
      assertTrue("Cutscene ${seq.id} leaked tempActors", director.tempActors.isEmpty())
      assertTrue("Cutscene ${seq.id} leaked tempProps", director.tempProps.isEmpty())
      assertFalse("Cutscene ${seq.id} left camera locked", director.camera.active)
    }
  }

  @Test
  fun bootupPixelAssets_coversAllHandStagesLeftAndRight_andDeterministicTimeline() {
    assertEquals(com.example.game.model.ScreenRoute.BOOTUP, com.example.game.model.ScreenRoute.entries.first())

    // All 7 dark-purple shadow hand stages render crisp non-empty pixel buffers for both sides
    for (stage in com.example.game.graphics.HandStage.entries) {
      val left = com.example.game.graphics.BootupPixelAssets.buildHandPixelBuffer(isRight = false, stage = stage)
      val right = com.example.game.graphics.BootupPixelAssets.buildHandPixelBuffer(isRight = true, stage = stage)
      assertEquals(64, left.width)
      assertEquals(64, left.height)
      val leftOpaque = left.pixels.count { (it ushr 24) > 0 }
      val rightOpaque = right.pixels.count { (it ushr 24) > 0 }
      assertTrue("Left hand stage $stage should have visible pixels (got $leftOpaque)", leftOpaque > 120)
      assertEquals("Right hand stage $stage must mirror left opaque count", leftOpaque, rightOpaque)
    }

    val sparkle = com.example.game.graphics.BootupPixelAssets.buildSparklePixelBuffer()
    assertTrue(sparkle.pixels.count { (it ushr 24) > 0 } > 20)

    // Deterministic timeline progression & physical tear expansion
    assertEquals(com.example.game.graphics.BootupPhase.SILENCE, com.example.game.graphics.BootupPixelAssets.phaseAt(0.1f))
    assertEquals(com.example.game.graphics.BootupPhase.BRAND_TEXT, com.example.game.graphics.BootupPixelAssets.phaseAt(1.0f))
    assertEquals(com.example.game.graphics.BootupPhase.LOGO_MATERIALIZE, com.example.game.graphics.BootupPixelAssets.phaseAt(2.5f))
    assertEquals(com.example.game.graphics.BootupPhase.LOGO_BURST, com.example.game.graphics.BootupPixelAssets.phaseAt(3.5f))
    assertEquals(com.example.game.graphics.BootupPhase.SLASH, com.example.game.graphics.BootupPixelAssets.phaseAt(4.6f))
    assertEquals(com.example.game.graphics.HandStage.PAUSE_TENSE, com.example.game.graphics.BootupPixelAssets.handStageAt(6.6f))
    assertEquals(0f, com.example.game.graphics.BootupPixelAssets.tearOpenProgressAt(6.6f), 0.0001f)
    assertTrue(com.example.game.graphics.BootupPixelAssets.tearOpenProgressAt(8.0f) > 0.2f)
    assertTrue(com.example.game.graphics.BootupPixelAssets.tearOpenProgressAt(10.0f) >= 1.0f)
  }

  @Test
  fun gameSettings_includesAmbientAudioControls_andSkyWildlifeSwitchesDayToNight() {
    val settings = com.example.game.model.GameSettings()
    assertTrue(settings.ambientEnabled)
    assertEquals(0.45f, settings.ambientVolume, 0.001f)
    assertEquals(com.example.game.model.ScreenRoute.BOOTUP, com.example.game.model.HudUiState().screen)

    // White doves fly overhead during daytime, dark bats fly at night
    val plaza = WorldMaps.getMap(MapId.ROYAL_PLAZA)
    val life = com.example.game.engine.CityLifeController(kotlin.random.Random(99))
    life.reset(initialHour = 10.0f)
    assertTrue("Royal Plaza should spawn ambient sky birds", life.skyCreatures.size >= 10)
    assertTrue("Daytime sky creatures must be doves (isBat == false)", life.skyCreatures.none { it.isBat })

    val prevX = life.skyCreatures.first().x
    life.step(
      dt = 0.5f, currentMapId = MapId.ROYAL_PLAZA, map = plaza, gameHour = 10.5f,
      playerX = 1536f, playerY = 1184f, playerCoins = 25, allowTheft = false,
      onPickpocketSteal = { _, _ -> }, onPickpocketEscaped = { _, _ -> }
    )
    assertTrue("Sky dove should move smoothly across the plaza sky", life.skyCreatures.first().x != prevX)

    // Transition to night -> doves switch to nocturnal bats
    life.stepSkyCreatures(0.25f, 22.0f)
    assertTrue("Nighttime sky creatures must switch to bats (isBat == true)", life.skyCreatures.all { it.isBat })

    // Verify crisp pixel-art buffers for all 3 wing frames of both doves & bats
    for (f in 0..2) {
      val dove = com.example.game.graphics.PixelArtSprites.buildSkyCreatureBuffer(isBat = false, flapFrame = f)
      val bat = com.example.game.graphics.PixelArtSprites.buildSkyCreatureBuffer(isBat = true, flapFrame = f)
      assertTrue(dove.pixels.count { (it ushr 24) > 0 } > 40)
      assertTrue(bat.pixels.count { (it ushr 24) > 0 } > 35)
    }
  }
}

