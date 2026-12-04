package com.example

import com.example.game.data.NarrativeDatabase
import com.example.game.graphics.WorldMaps
import com.example.game.model.Direction8
import com.example.game.model.MapId
import com.example.game.model.NpcId
import com.example.game.model.PersistentMemory
import com.example.game.model.PlayableCharacterId
import com.example.game.model.TimePhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
      Triple(MapId.ROYAL_PLAZA, 512f, 448f),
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
  fun worldMaps_allNpcAndEnemySpawnsAreWalkable() {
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
  }

  @Test
  fun hdSprites_coverAllPlayableAndNpcRoles() {
    for (id in PlayableCharacterId.entries) {
      val spec = com.example.game.graphics.HdPixelCharacterSprites.specFor(id.name)
      assertEquals(id.name, spec.role.name)
    }
    for (id in NpcId.entries) {
      val spec = com.example.game.graphics.HdPixelCharacterSprites.specFor(id.name)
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
  fun introAndRevealCutscenes_arePopulated() {
    val intro = NarrativeDatabase.buildIntroTruckCutscene()
    assertEquals(4, intro.slides.size)
    assertEquals(com.example.game.model.CutsceneVisualKind.TRUCK_PANIC, intro.slides[0].visualKind)
    assertTrue(intro.slides[1].showFlashOnEnter)
    assertTrue(intro.slides[2].isComicPage)
    assertEquals(com.example.game.model.CutsceneVisualKind.PLAZA_ARRIVAL, intro.slides[3].visualKind)

    val reveal = NarrativeDatabase.buildNameRevealCutscene()
    assertEquals(1, reveal.slides.size)
    assertEquals("emilia_name_known", reveal.onFinishMemoryFlag)
  }

  @Test
  fun spriteImageLoader_coversTreesBuildingsAndAllCharacters() {
    val loader = com.example.game.graphics.SpriteImageLoader
    assertTrue(loader.hasImageProp(com.example.game.model.PropType.TREE_LUSH))
    assertTrue(loader.hasImageProp(com.example.game.model.PropType.BUILDING_RED_INN))
    assertTrue(loader.hasImageProp(com.example.game.model.PropType.BUILDING_BLUE_SHOP))
    assertTrue(loader.hasImageProp(com.example.game.model.PropType.BUILDING_MANOR))
    assertTrue(loader.hasImageProp(com.example.game.model.PropType.FOUNTAIN_PLAZA))
    assertTrue(loader.hasImageProp(com.example.game.model.PropType.STALL_ABBLE))
    assertTrue(loader.hasImageProp(com.example.game.model.PropType.STALL_POTION))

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
    for (arch in com.example.game.model.EnemyArchetype.entries) {
      val key = when (arch) {
        com.example.game.model.EnemyArchetype.ELSA_BOSS -> "ELSA"
        com.example.game.model.EnemyArchetype.SLUM_BRUTE -> "SLUM_BRUTE"
        com.example.game.model.EnemyArchetype.ALLEY_THUG -> "THUG"
        com.example.game.model.EnemyArchetype.WOLGARM_PUP -> "WOLGARM_PUP"
      }
      assertTrue("Missing image sprite for Enemy $arch", loader.hasCharacterImage(key))
      assertTrue("Missing multi-frame strip for Enemy $arch", loader.hasMultiFrameStrip(key))
    }

    for (id in PlayableCharacterId.entries) {
      assertTrue("Missing multi-frame strip for Playable $id", loader.hasMultiFrameStrip(id.name))
    }
    assertTrue(loader.hasMultiFrameStrip("REINHARD"))

    // Multi-angle buildings & stalls + variant trees
    for (angle in com.example.game.model.PropAngle.entries) {
      assertTrue(loader.hasPropAngleVariant(com.example.game.model.PropType.BUILDING_RED_INN, angle))
      assertTrue(loader.hasPropAngleVariant(com.example.game.model.PropType.BUILDING_BLUE_SHOP, angle))
      assertTrue(loader.hasPropAngleVariant(com.example.game.model.PropType.BUILDING_MANOR, angle))
      assertTrue(loader.hasPropAngleVariant(com.example.game.model.PropType.STALL_ABBLE, angle))
    }
  }

  @Test
  fun worldMaps_usesVariedBuildingAndStallAnglesAndTrees() {
    val props = WorldMaps.initialProps()
    val plazaBuildings = props.filter {
      it.mapId == MapId.ROYAL_PLAZA && (
        it.type == com.example.game.model.PropType.BUILDING_RED_INN ||
          it.type == com.example.game.model.PropType.BUILDING_BLUE_SHOP
        )
    }
    val usedAngles = plazaBuildings.map { it.angle }.toSet()
    assertTrue("Plaza buildings should use all 3 orientations", usedAngles.size == 3)

    val trees = props.filter { it.type == com.example.game.model.PropType.TREE_LUSH }
    assertTrue(trees.any { it.variant == 0 })
    assertTrue(trees.any { it.variant == 1 })
  }

  @Test
  fun combatController_stateMachineHitDetectionAndKnockbackWork() {
    val spawned = mutableListOf<com.example.game.model.CombatEffect>()
    var hitStop = 0f
    val controller = com.example.game.engine.CombatController(
      onHitStop = { hitStop = it },
      onSpawnEffect = { spawned.add(it) }
    )
    val map = WorldMaps.getMap(MapId.ROYAL_PLAZA)
    val player = com.example.game.model.PlayerRuntime(x = 512f, y = 448f, facing = Direction8.E)
    val enemy = com.example.game.model.EnemyRuntime(
      id = "test_thug",
      name = "Test Thug",
      archetype = com.example.game.model.EnemyArchetype.ALLEY_THUG,
      mapId = MapId.ROYAL_PLAZA,
      x = 536f, y = 448f, homeX = 536f, homeY = 448f,
      hp = 60, maxHp = 60, attackDamage = 12, speed = 60f
    )
    val enemies = listOf(enemy)

    assertTrue(controller.triggerAttack(player))
    assertEquals(com.example.game.model.CombatActionState.ATTACK_WINDUP, player.combatActionState)
    assertEquals(3, controller.resolvePlayerPoseIndex(player))

    // Step through windup into active strike
    controller.stepPlayer(0.09f, player, map, 0f, 0f, false, MapId.ROYAL_PLAZA, enemies, false)
    assertEquals(com.example.game.model.CombatActionState.ATTACK_STRIKE, player.combatActionState)
    assertTrue("Slash hitbox should spawn on strike phase", spawned.any { it.kind == "slash" && it.damage > 0 })

    // Hit detection + knockback against nearby enemy
    controller.tickCombatEffects(0.05f, MapId.ROYAL_PLAZA, player, enemies, spawned, false)
    assertTrue("Enemy HP should decrease on hit", enemy.hp < 60)
    assertTrue("Enemy should receive positive X knockback", enemy.knockbackX > 50f)
    assertTrue("Hit stop should trigger on impact", hitStop > 0f)

    // Recovery -> buffered combo step 1 -> step back to locomotion
    controller.stepPlayer(0.14f, player, map, 0f, 0f, false, MapId.ROYAL_PLAZA, enemies, false)
    assertEquals(com.example.game.model.CombatActionState.ATTACK_RECOVERY, player.combatActionState)
    assertTrue(controller.triggerAttack(player)) // queues combo
    controller.stepPlayer(0.12f, player, map, 0f, 0f, false, MapId.ROYAL_PLAZA, enemies, false)
    assertEquals(1, player.comboStep)
    assertEquals(com.example.game.model.CombatActionState.ATTACK_WINDUP, player.combatActionState)

    // Dodge cancels attack windup & grants invuln
    assertTrue(controller.triggerDodge(player))
    assertEquals(com.example.game.model.CombatActionState.DODGE_DASH, player.combatActionState)
    assertTrue(player.invulnTimer > 0f)
    val hpBefore = player.hp
    controller.damagePlayer(player, 20, "Test Strike", enemy.x, enemy.y)
    assertEquals("Invulnerable during dodge", hpBefore, player.hp)
  }

  @Test
  fun cutsceneManager_drivesComicPanelsAndStoryBeats() {
    val manager = com.example.game.engine.CutsceneManager()
    val intro = manager.start(com.example.game.engine.CutsceneManager.buildIntroTruckCutscene())
    assertTrue(manager.isActive())
    assertEquals(4, intro.slides.size)
    assertTrue(intro.slides[2].isComicPage)
    assertEquals(3, intro.slides[2].comicPanels.size)

    var finishedId: String? = null
    repeat(3) { manager.advance { finishedId = it.id } }
    assertTrue(manager.isActive())
    manager.advance { finishedId = it.id }
    assertFalse(manager.isActive())
    assertEquals("intro_isekai_truck", finishedId)

    val rescue = com.example.game.engine.CutsceneManager.buildAlleyRescueCutscene(emiliaKnown = false)
    assertEquals("SATELLA", rescue.slides.first().speaker)
    assertEquals(2, rescue.slides.first().comicPanels.size)

    val manor = com.example.game.engine.CutsceneManager.buildManorArrivalCutscene()
    assertEquals(2, manor.slides.first().comicPanels.size)
  }
}
