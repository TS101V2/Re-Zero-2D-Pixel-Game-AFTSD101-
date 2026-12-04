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
    }
  }
}
