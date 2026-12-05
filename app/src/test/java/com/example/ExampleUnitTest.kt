package com.example

import com.example.game.data.BestiaryRepository
import com.example.game.data.NarrativeDatabase
import com.example.game.data.SkillTreeCatalog
import com.example.game.engine.CombatController
import com.example.game.engine.ComboTable
import com.example.game.engine.CutsceneManager
import com.example.game.engine.GameBalance
import com.example.game.graphics.HdPixelCharacterSprites
import com.example.game.graphics.SpriteImageLoader
import com.example.game.graphics.WorldMaps
import com.example.game.model.CombatActionState
import com.example.game.model.CombatEffect
import com.example.game.model.CutsceneVisualKind
import com.example.game.model.Direction8
import com.example.game.model.EnemyArchetype
import com.example.game.model.EnemyRuntime
import com.example.game.model.EquipSlot
import com.example.game.model.EquipmentCatalog
import com.example.game.model.MapId
import com.example.game.model.NpcId
import com.example.game.model.PersistentMemory
import com.example.game.model.PlayableCharacterId
import com.example.game.model.PlayerCombatInput
import com.example.game.model.PlayerRuntime
import com.example.game.model.PropAngle
import com.example.game.model.PropType
import com.example.game.model.TimePhase
import com.example.game.model.WeaponStyle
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
    assertTrue(romL1.onFinishTriggerDeath != null)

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
    assertEquals(4, intro.slides.size)
    assertEquals(CutsceneVisualKind.KONBINI_SHOP, intro.slides[0].visualKind)
    assertEquals(CutsceneVisualKind.KONBINI_FORESHADOW, intro.slides[1].visualKind)
    assertTrue(intro.slides[1].isComicPage)
    assertTrue(intro.slides[1].showFlashOnEnter)
    assertEquals(CutsceneVisualKind.KONBINI_WARP, intro.slides[2].visualKind)
    assertEquals(CutsceneVisualKind.PLAZA_ARRIVAL, intro.slides[3].visualKind)

    val reveal = NarrativeDatabase.buildNameRevealCutscene()
    assertEquals(1, reveal.slides.size)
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
  fun cutsceneManager_drivesKonbiniIntroComicPanelsAndStoryBeats() {
    val manager = CutsceneManager()
    val intro = manager.start(CutsceneManager.buildIntroKonbiniCutscene())
    assertTrue(manager.isActive())
    assertEquals(4, intro.slides.size)
    assertTrue(intro.slides[1].isComicPage)
    assertEquals(3, intro.slides[1].comicPanels.size)

    var finishedId: String? = null
    repeat(3) { manager.advance { finishedId = it.id } }
    assertTrue(manager.isActive())
    manager.advance { finishedId = it.id }
    assertFalse(manager.isActive())
    assertEquals("intro_konbini_isekai", finishedId)

    val rescue = CutsceneManager.buildAlleyRescueCutscene(emiliaKnown = false)
    assertEquals("SATELLA", rescue.slides.first().speaker)
    assertEquals(2, rescue.slides.size)
    assertEquals(CutsceneVisualKind.EMILIA_RESCUE, rescue.slides.first().visualKind)

    val thugs = CutsceneManager.buildThugsSurroundCutscene()
    assertTrue(thugs.slides.isNotEmpty())
    assertEquals(CutsceneVisualKind.THUGS_SURROUND, thugs.slides.first().visualKind)

    val beaten = CutsceneManager.buildSubaruBeatenCutscene()
    assertTrue(beaten.slides.isNotEmpty())
    assertEquals(CutsceneVisualKind.SUBARU_BEATEN, beaten.slides.first().visualKind)

    val lootApproach = CutsceneManager.buildLootHouseApproachCutscene(emiliaKnown = false)
    assertTrue(lootApproach.slides.isNotEmpty())
    assertEquals(CutsceneVisualKind.LOOT_HOUSE_APPROACH, lootApproach.slides.first().visualKind)

    val manor = CutsceneManager.buildManorArrivalCutscene()
    assertEquals(2, manor.slides.first().comicPanels.size)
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

    // Every citizen spawns and has a home door on walkable ground
    for (c in life.citizens) {
      assertFalse("${c.name} spawn (${c.x},${c.y}) is solid", plaza.isSolidAtWorld(c.x, c.y))
      assertFalse("${c.name} home door (${c.homeDoorX},${c.homeDoorY}) is solid", plaza.isSolidAtWorld(c.homeDoorX, c.homeDoorY))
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
}

