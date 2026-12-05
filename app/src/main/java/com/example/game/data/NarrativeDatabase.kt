package com.example.game.data

import com.example.game.model.CutsceneSequence
import com.example.game.model.CutsceneSlide
import com.example.game.model.CutsceneVisualKind
import com.example.game.model.DialogueChoice
import com.example.game.model.DialogueLine
import com.example.game.model.DialogueNode
import com.example.game.model.EquipmentCatalog
import com.example.game.model.InventoryItem
import com.example.game.model.ItemCategory
import com.example.game.model.MapId
import com.example.game.model.NpcId
import com.example.game.model.PersistentMemory
import com.example.game.model.PlayableCharacterId
import com.example.game.model.QuestState
import com.example.game.model.QuestStatus
import com.example.game.model.RelationshipState
import com.example.game.model.TimePhase

import com.example.game.model.NpcRuntime
import com.example.game.model.WorldProp

data class StoryBeat(
    val step: Int,
    val title: String,
    val shortObjective: String,
    val mapHint: MapId
)

data class StoryGuidance(
    val step: Int,
    val total: Int,
    val chapterLabel: String,
    val objectiveText: String,
    val targetMapId: MapId,
    val targetX: Float,
    val targetY: Float,
    val targetLabel: String,
    val targetNpcId: NpcId? = null,
    val targetPortalId: String? = null,
    val crossMapHint: String? = null
)

object NarrativeDatabase {

    fun emiliaLabel(memory: PersistentMemory): String =
        if ("emilia_name_known" in memory.permanentFlags || "epilogue_completed" in memory.permanentFlags) "Emilia" else "Satella"

    /** The 13 canonical Chapter 1 (Loop 1) Story Mode beats requested by the player. */
    val arc1StoryBeats: List<StoryBeat> = listOf(
        StoryBeat(1, "Encounter the Thugs", "Head west from the Plaza into the Back Alley.", MapId.BACK_ALLEY),
        StoryBeat(2, "Surrounded in the Alley", "Ton, Chin, and Kan block the exits around Subaru.", MapId.BACK_ALLEY),
        StoryBeat(3, "Try to Negotiate", "Attempt to talk your way out of the confrontation.", MapId.BACK_ALLEY),
        StoryBeat(4, "Confrontation Escalates", "The thugs turn aggressive — defend yourself!", MapId.BACK_ALLEY),
        StoryBeat(5, "Subaru Gets Beaten", "Overpowered three-to-one in the shadowed alley.", MapId.BACK_ALLEY),
        StoryBeat(6, "Silver Spirit Arrives", "A silver-haired half-elf rescues Subaru with ice magic.", MapId.BACK_ALLEY),
        StoryBeat(7, "Meet Your Rescuer", "Speak with the silver-haired girl and introduce yourself.", MapId.BACK_ALLEY),
        StoryBeat(8, "The Stolen Insignia", "Learn that her royal Dragon Insignia was stolen.", MapId.BACK_ALLEY),
        StoryBeat(9, "Offer to Help", "Promise to help her recover the stolen insignia.", MapId.BACK_ALLEY),
        StoryBeat(10, "Search the Capital", "Ask Kadomon, Plum, or vendors in the Plaza for clues.", MapId.ROYAL_PLAZA),
        StoryBeat(11, "Identify the Thief", "Discover a blonde girl named Felt stole the insignia.", MapId.BACK_ALLEY),
        StoryBeat(12, "Track Down Felt", "Follow the trail across the Slums canal to confront Felt.", MapId.SLUMS_DISTRICT),
        StoryBeat(13, "Head to the Loot House", "Follow Felt to Old Man Rom's Loot House.", MapId.SLUMS_DISTRICT)
    )

    fun currentLoop1StoryStep(worldFlags: Set<String>): Int {
        for (s in 13 downTo 1) {
            if ("story_step_$s" in worldFlags) return s
        }
        return if ("kadomon_intro" in worldFlags) 1 else 0
    }

    fun loop1ClueCount(worldFlags: Set<String>): Int {
        var count = 0
        if ("clue_kadomon_felt" in worldFlags) count++
        if ("clue_plum_felt" in worldFlags) count++
        if ("clue_merchant_felt" in worldFlags) count++
        if ("clue_guard_felt" in worldFlags) count++
        return count
    }

    /** Graph BFS returning the next hop map on the shortest route from [from] to [to]. */
    fun nextHopMap(from: MapId, to: MapId): MapId? {
        if (from == to) return null
        val edges = mapOf(
            MapId.CAPITAL_INN to listOf(MapId.ROYAL_PLAZA),
            MapId.ROYAL_PLAZA to listOf(MapId.CAPITAL_INN, MapId.BACK_ALLEY, MapId.FOREST_PATH),
            MapId.BACK_ALLEY to listOf(MapId.ROYAL_PLAZA, MapId.SLUMS_DISTRICT),
            MapId.SLUMS_DISTRICT to listOf(MapId.BACK_ALLEY, MapId.LOOT_CELLAR),
            MapId.LOOT_CELLAR to listOf(MapId.SLUMS_DISTRICT),
            MapId.FOREST_PATH to listOf(MapId.ROYAL_PLAZA, MapId.ROSWALL_COURTYARD),
            MapId.ROSWALL_COURTYARD to listOf(MapId.FOREST_PATH)
        )
        val visited = mutableSetOf(from)
        val queue = ArrayDeque<Pair<MapId, MapId>>()
        for (nb in edges[from].orEmpty()) {
            if (nb == to) return nb
            visited.add(nb)
            queue.add(nb to nb)
        }
        while (queue.isNotEmpty()) {
            val (cur, firstHop) = queue.removeFirst()
            for (nb in edges[cur].orEmpty()) {
                if (nb == to) return firstHop
                if (visited.add(nb)) queue.add(nb to firstHop)
            }
        }
        return null
    }

    /**
     * Resolves the live guided quest objective, step counter, and exact in-world compass waypoint.
     * Automatically directs the arrow to the connecting portal whenever the goal lies on another map.
     */
    fun resolveObjectiveAndWaypoint(
        loop: Int,
        currentMapId: MapId,
        worldFlags: Set<String>,
        memory: PersistentMemory,
        npcs: List<NpcRuntime> = emptyList(),
        props: List<WorldProp> = emptyList()
    ): StoryGuidance {
        val silverName = emiliaLabel(memory)
        val epilogueDone = "epilogue_completed" in memory.permanentFlags

        fun npcPos(id: NpcId, fallbackMap: MapId, fx: Float, fy: Float): Triple<MapId, Float, Float> {
            val live = npcs.firstOrNull { it.id == id }
            return if (live != null) Triple(live.mapId, live.x, live.y) else Triple(fallbackMap, fx, fy)
        }

        fun portalTo(from: MapId, nextMap: MapId): WorldProp? =
            props.firstOrNull { it.mapId == from && it.targetMap == nextMap }

        fun routeTo(
            step: Int,
            total: Int,
            chapter: String,
            objective: String,
            destMap: MapId,
            destX: Float,
            destY: Float,
            destLabel: String,
            destNpc: NpcId? = null,
            destPortalId: String? = null
        ): StoryGuidance {
            if (currentMapId == destMap) {
                return StoryGuidance(
                    step = step,
                    total = total,
                    chapterLabel = chapter,
                    objectiveText = objective,
                    targetMapId = destMap,
                    targetX = destX,
                    targetY = destY,
                    targetLabel = destLabel,
                    targetNpcId = destNpc,
                    targetPortalId = destPortalId,
                    crossMapHint = null
                )
            }
            val nextMap = nextHopMap(currentMapId, destMap) ?: destMap
            val p = portalTo(currentMapId, nextMap)
            val fallbackPos = when (currentMapId to nextMap) {
                MapId.ROYAL_PLAZA to MapId.BACK_ALLEY -> 48f to 1136f
                MapId.ROYAL_PLAZA to MapId.FOREST_PATH -> 3024f to 1136f
                MapId.ROYAL_PLAZA to MapId.CAPITAL_INN -> 816f to 912f
                MapId.CAPITAL_INN to MapId.ROYAL_PLAZA -> 320f to 464f
                MapId.BACK_ALLEY to MapId.ROYAL_PLAZA -> 864f to 288f
                MapId.BACK_ALLEY to MapId.SLUMS_DISTRICT -> 480f to 592f
                MapId.SLUMS_DISTRICT to MapId.BACK_ALLEY -> 480f to 36f
                MapId.SLUMS_DISTRICT to MapId.LOOT_CELLAR -> 544f to 420f
                MapId.LOOT_CELLAR to MapId.SLUMS_DISTRICT -> 320f to 464f
                MapId.FOREST_PATH to MapId.ROYAL_PLAZA -> 32f to 192f
                MapId.FOREST_PATH to MapId.ROSWALL_COURTYARD -> 984f to 192f
                MapId.ROSWALL_COURTYARD to MapId.FOREST_PATH -> 32f to 320f
                else -> destX to destY
            }
            val px = p?.x ?: fallbackPos.first
            val py = p?.y ?: fallbackPos.second
            val portalLabel = when (nextMap) {
                MapId.BACK_ALLEY -> "BACK ALLEY"
                MapId.ROYAL_PLAZA -> "ROYAL PLAZA"
                MapId.SLUMS_DISTRICT -> "SLUMS"
                MapId.LOOT_CELLAR -> "LOOT HOUSE"
                MapId.FOREST_PATH -> "FOREST TRAIL"
                MapId.ROSWALL_COURTYARD -> "MANOR GATE"
                MapId.CAPITAL_INN -> "SILVER INN"
            }
            return StoryGuidance(
                step = step,
                total = total,
                chapterLabel = chapter,
                objectiveText = objective,
                targetMapId = currentMapId,
                targetX = px,
                targetY = py,
                targetLabel = portalLabel,
                targetNpcId = null,
                targetPortalId = p?.id,
                crossMapHint = "HEAD TO: ${p?.label?.uppercase() ?: portalLabel}"
            )
        }

        if (epilogueDone) {
            val (remM, remX, remY) = npcPos(NpcId.REM, MapId.ROSWALL_COURTYARD, 320f, 340f)
            return routeTo(
                step = 1,
                total = 3,
                chapter = "ACT II",
                objective = "Speak to Rem, Ram & Beatrice at Roswaal Manor Courtyard.",
                destMap = remM, destX = remX, destY = remY,
                destLabel = "REM", destNpc = NpcId.REM
            )
        }

        if (loop == 1) {
            val step = currentLoop1StoryStep(worldFlags)
            return when {
                step == 0 -> {
                    val (km, kx, ky) = npcPos(NpcId.KADOMON, MapId.ROYAL_PLAZA, 916f, 886f)
                    routeTo(
                        step = 0, total = 13, chapter = "CH.1",
                        objective = "Talk to Kadomon at the Abble Stall to get your bearings.",
                        destMap = km, destX = kx, destY = ky,
                        destLabel = "KADOMON", destNpc = NpcId.KADOMON
                    )
                }
                step in 1..2 -> routeTo(
                    step = step.coerceAtLeast(1), total = 13, chapter = "CH.1",
                    objective = "Explore the Back Alley west of the Plaza.",
                    destMap = MapId.BACK_ALLEY, destX = 432f, destY = 296f,
                    destLabel = "ALLEY THUGS"
                )
                step == 3 -> routeTo(
                    step = 3, total = 13, chapter = "CH.1",
                    objective = "Try to negotiate with Ton, Chin & Kan.",
                    destMap = MapId.BACK_ALLEY, destX = 400f, destY = 296f,
                    destLabel = "NEGOTIATE"
                )
                step == 4 -> routeTo(
                    step = 4, total = 13, chapter = "CH.1",
                    objective = "Defend yourself against the three Back Alley thugs!",
                    destMap = MapId.BACK_ALLEY, destX = 380f, destY = 304f,
                    destLabel = "DEFEND!"
                )
                step == 5 -> routeTo(
                    step = 5, total = 13, chapter = "CH.1",
                    objective = "Hold on — someone is arriving in the alley!",
                    destMap = MapId.BACK_ALLEY, destX = 400f, destY = 296f,
                    destLabel = "BACK ALLEY"
                )
                step in 6..9 -> {
                    val (em, ex, ey) = npcPos(NpcId.EMILIA, MapId.BACK_ALLEY, 460f, 296f)
                    routeTo(
                        step = step, total = 13, chapter = "CH.1",
                        objective = "Speak to the silver-haired girl who rescued you!",
                        destMap = em, destX = ex, destY = ey,
                        destLabel = silverName.uppercase(), destNpc = NpcId.EMILIA
                    )
                }
                step == 10 -> {
                    val clues = loop1ClueCount(worldFlags)
                    val targetNpc = when {
                        "clue_kadomon_felt" !in worldFlags -> NpcId.KADOMON
                        "clue_plum_felt" !in worldFlags -> NpcId.PLUM
                        else -> NpcId.MERCHANT
                    }
                    val (tm, tx, ty) = when (targetNpc) {
                        NpcId.KADOMON -> npcPos(NpcId.KADOMON, MapId.ROYAL_PLAZA, 448f, 456f)
                        NpcId.PLUM -> npcPos(NpcId.PLUM, MapId.ROYAL_PLAZA, 584f, 392f)
                        else -> npcPos(NpcId.MERCHANT, MapId.ROYAL_PLAZA, 712f, 440f)
                    }
                    val who = when (targetNpc) {
                        NpcId.KADOMON -> "Kadomon"
                        NpcId.PLUM -> "Plum"
                        else -> "the Merchant"
                    }
                    routeTo(
                        step = 10, total = 13, chapter = "CH.1",
                        objective = "Search Plaza with $silverName: ask $who about the thief ($clues/2 clues).",
                        destMap = tm, destX = tx, destY = ty,
                        destLabel = who.uppercase(), destNpc = targetNpc
                    )
                }
                step == 11 -> routeTo(
                    step = 11, total = 13, chapter = "CH.1",
                    objective = "Felt is the thief! Travel through the Back Alley to the Slums.",
                    destMap = MapId.SLUMS_DISTRICT, destX = 480f, destY = 250f,
                    destLabel = "FIND FELT"
                )
                step == 12 -> {
                    val (fm, fx, fy) = npcPos(NpcId.FELT, MapId.SLUMS_DISTRICT, 480f, 280f)
                    routeTo(
                        step = 12, total = 13, chapter = "CH.1",
                        objective = "Cross the Slums canal bridge and confront Felt!",
                        destMap = fm, destX = fx, destY = fy,
                        destLabel = "FELT", destNpc = NpcId.FELT
                    )
                }
                else -> routeTo(
                    step = 13, total = 13, chapter = "CH.1",
                    objective = "Enter Old Man Rom's Loot House to recover the insignia!",
                    destMap = MapId.SLUMS_DISTRICT, destX = 544f, destY = 420f,
                    destLabel = "LOOT HOUSE", destPortalId = "portal_slums_cellar"
                )
            }
        }

        if (loop == 2) {
            return if (currentMapId == MapId.LOOT_CELLAR) {
                routeTo(2, 4, "LOOP 2", "Negotiate with Old Man Rom using your Flip Phone!", MapId.LOOT_CELLAR, 320f, 196f, "ROM", destNpc = NpcId.ROM)
            } else {
                routeTo(1, 4, "LOOP 2", "Beat $silverName to the Slums Loot House and talk to Rom.", MapId.LOOT_CELLAR, 320f, 196f, "LOOT HOUSE")
            }
        }

        if (loop == 3) {
            return if ("emilia_offended_loop3" !in worldFlags) {
                val (em, ex, ey) = npcPos(NpcId.EMILIA, MapId.ROYAL_PLAZA, 576f, 360f)
                routeTo(1, 4, "LOOP 3", "Speak with $silverName in the Plaza (watch what you call her!).", em, ex, ey, silverName.uppercase(), destNpc = NpcId.EMILIA)
            } else {
                routeTo(2, 4, "LOOP 3", "Head toward the Slums Loot House before dusk falls.", MapId.LOOT_CELLAR, 320f, 196f, "LOOT HOUSE")
            }
        }

        // Loop 4+: Final heroic loop!
        return when {
            "reinhard_recruited" !in worldFlags -> {
                val (rm, rx, ry) = npcPos(NpcId.REINHARD, MapId.ROYAL_PLAZA, 176f, 296f)
                routeTo(1, 4, "LOOP $loop", "Recruit Sword Saint Reinhard near the west plaza entrance!", rm, rx, ry, "REINHARD", destNpc = NpcId.REINHARD)
            }
            "emilia_allied_loop4" !in worldFlags -> {
                val (em, ex, ey) = npcPos(NpcId.EMILIA, MapId.ROYAL_PLAZA, 576f, 360f)
                routeTo(2, 4, "LOOP $loop", "Warn $silverName about Elsa in the Royal Plaza.", em, ex, ey, silverName.uppercase(), destNpc = NpcId.EMILIA)
            }
            currentMapId != MapId.LOOT_CELLAR -> routeTo(
                3, 4, "LOOP $loop", "Enter Rom's Loot House and survive Elsa until Reinhard arrives!",
                MapId.LOOT_CELLAR, 320f, 280f, "LOOT HOUSE"
            )
            else -> routeTo(
                4, 4, "LOOP $loop", "Defeat or survive Elsa Granhiert in the Loot Cellar!",
                MapId.LOOT_CELLAR, 320f, 280f, "ELSA BOSS"
            )
        }
    }

    val allItems: Map<String, InventoryItem> = listOf(
        InventoryItem(
            id = "convenience_bag",
            name = "Convenience Store Bag",
            description = "Contains corn soup chips, cup ramen, and a notched 10-yen coin. Proof you just left Earth.",
            category = ItemCategory.QUEST,
            isPersistentMemory = true
        ),
        InventoryItem(
            id = "flip_phone",
            name = "Silver Flip Phone (Metia)",
            description = "Subaru's Earth cell phone. No signal in Lugunica, yet Rom mistakes it for a priceless photographic metia.",
            category = ItemCategory.QUEST,
            isPersistentMemory = true
        ),
        InventoryItem(
            id = "abble_fruit",
            name = "Red Abble",
            description = "A crisp crimson fruit sold by Kadomon. Restores 35 HP when eaten.",
            category = ItemCategory.CONSUMABLE,
            healHp = 35,
            priceCopper = 12
        ),
        InventoryItem(
            id = "healing_herb",
            name = "Lugunica Healing Salve",
            description = "Puck-approved herbal poultice that mends cuts quickly. Restores 65 HP.",
            category = ItemCategory.CONSUMABLE,
            healHp = 65,
            priceCopper = 28
        ),
        InventoryItem(
            id = "mana_crystal",
            name = "Lesser Mana Shard",
            description = "Restores 50 MP for spirit arts and magic skills.",
            category = ItemCategory.CONSUMABLE,
            healMp = 50,
            priceCopper = 32
        ),
        InventoryItem(
            id = "butter_brioche",
            name = "Lugunica Butter Brioche",
            description = "Warm golden loaf fresh from the SW Morning Bakery. Restores 50 HP.",
            category = ItemCategory.CONSUMABLE,
            healHp = 50,
            priceCopper = 18
        ),
        InventoryItem(
            id = "meat_skewer",
            name = "Charred Capital Skewer",
            description = "Hearty spiced street skewer favored by royal guards. Restores 85 HP.",
            category = ItemCategory.CONSUMABLE,
            healHp = 85,
            priceCopper = 34
        ),
        InventoryItem(
            id = "royal_milk_tea",
            name = "Royal Spiced Milk Tea",
            description = "Fragrant amber tea brewed with highland cloves. Restores 30 HP & 40 MP.",
            category = ItemCategory.CONSUMABLE,
            healHp = 30,
            healMp = 40,
            priceCopper = 26
        ),
        InventoryItem(
            id = "stamina_tonic",
            name = "Alchemist Stamina Tonic",
            description = "Bright emerald draught distilled in the NW Quarter. Restores 45 HP & 35 MP.",
            category = ItemCategory.CONSUMABLE,
            healHp = 45,
            healMp = 35,
            priceCopper = 38
        ),
        InventoryItem(
            id = "wooden_club",
            name = "Rom's Spare Club",
            description = "A heavy notched oak club from the Loot Cellar. +8 Attack Power for Subaru.",
            category = ItemCategory.WEAPON,
            priceCopper = 45
        ),
        InventoryItem(
            id = "dragon_badge",
            name = "Royal Dragon Insignia",
            description = "A jewel-encrusted Royal Selection badge stolen by Felt from the silver-haired girl.",
            category = ItemCategory.QUEST
        ),
        InventoryItem(
            id = "emilia_light_crystal",
            name = "White Lagmite Crystal",
            description = "A glowing white stone given by Satella so Subaru wouldn't walk alone in the dark.",
            category = ItemCategory.QUEST
        ),
        InventoryItem(
            id = "elsa_coat_scrap",
            name = "Memory: Magic-Warding Coat",
            description = "Persistent loop knowledge: Elsa's dark cloak absorbs one spell cleanly before shattering.",
            category = ItemCategory.MEMORY_RELIC,
            isPersistentMemory = true
        ),
        InventoryItem(
            id = "mabeast_fang",
            name = "Wolgarm Fang",
            description = "Sharp fang dropped by a forest mabeast. Kadomon pays a hefty 180% side-income premium for these!",
            category = ItemCategory.TRADE,
            priceCopper = 30
        ),
        InventoryItem(
            id = "forbidden_page",
            name = "Torn Library Folio",
            description = "A glowing Yin-ink parchment sought by Beatrice of the Forbidden Library.",
            category = ItemCategory.QUEST
        )
    ).let { core ->
        val equipItems = EquipmentCatalog.all.values
            .filter { it.id != "fists_placeholder" && core.none { c -> c.id == it.id } }
            .map { EquipmentCatalog.toInventoryItem(it, qty = 1) }
        (core + equipItems).associateBy { it.id }
    }

    fun initialInventory(): List<InventoryItem> = listOf(
        allItems.getValue("convenience_bag").copy(quantity = 1),
        allItems.getValue("flip_phone").copy(quantity = 1),
        allItems.getValue("abble_fruit").copy(quantity = 1)
    )

    fun initialQuests(loop: Int, memory: PersistentMemory): List<QuestState> {
        val list = mutableListOf<QuestState>()
        val silverName = emiliaLabel(memory)
        if ("epilogue_completed" !in memory.permanentFlags) {
            val mainDesc = when (loop) {
                1 -> "You were suddenly summoned to Lugunica's Royal Capital with zero local currency. Explore the Plaza, check the Back Alley, and find out what awaits."
                2 -> "You died in the Loot Cellar—yet woke up right back at Kadomon's Abble stand! Beat the silver-haired girl to the Slums Loot Cellar and negotiate for the badge."
                3 -> "Dead twice in half a day. Time has rewound again. Be careful who you call 'Satella', and watch the shadows around the Slums at dusk."
                else -> "Fourth time's the charm! You understand Return by Death now. Seek help from the red-haired knight Reinhard near the Alley, reunite with $silverName, and survive Elsa in the Loot Cellar!"
            }
            val obj = when (loop) {
                1 -> "Talk to Kadomon at the Abble Stall to get your bearings."
                2 -> "Go to the Slums Loot House and speak to Old Man Rom & Felt."
                3 -> "Speak with $silverName in the Plaza or explore the Back Alley."
                else -> "Recruit Reinhard's aid near the west plaza, then confront Elsa at the Loot House."
            }
            list.add(
                QuestState(
                    id = "main_vol1",
                    title = if (loop == 1) "Chapter 1: Story Mode — The Stolen Insignia" else "Act I: The Returning World (Loop $loop)",
                    isMain = true,
                    description = mainDesc,
                    objectiveText = obj,
                    loopHint = if (loop >= 2) "Persistent Knowledge: Rom's Loot House is across the Slums canal." else "Follow the golden quest compass arrow and pulsing ! markers.",
                    status = QuestStatus.ACTIVE,
                    progress = 0,
                    maxProgress = if (loop == 1) 13 else 4
                )
            )
        } else {
            list.add(
                QuestState(
                    id = "main_vol1",
                    title = "Act I: The Moon is Watching",
                    isMain = true,
                    description = "With Reinhard's aid, you survived Elsa Granhiert and learned Emilia's true name.",
                    objectiveText = "Journey east past the Forest Trail to Roswaal Manor Courtyard.",
                    status = QuestStatus.COMPLETED,
                    progress = 4,
                    maxProgress = 4
                )
            )
            list.add(
                QuestState(
                    id = "main_mansion",
                    title = "Act II: Starting Life at Roswaal Manor",
                    isMain = true,
                    description = "Emilia brought you to Roswaal's estate. Meet Rem, Ram, and Beatrice, and keep watch over the Forest Trail.",
                    objectiveText = "Speak to Rem, Ram, and Beatrice in Roswaal Manor Courtyard.",
                    status = QuestStatus.ACTIVE,
                    progress = 0,
                    maxProgress = 3
                )
            )
        }

        list.add(
            QuestState(
                id = "side_alley_brawl",
                title = "Back Alley Hazing",
                isMain = false,
                description = "Ton, Chin, and Kan extort newcomers in the Lugunica Back Alley.",
                objectiveText = "Defeat or fend off the three Back Alley thugs.",
                status = QuestStatus.ACTIVE,
                progress = 0,
                maxProgress = 3
            )
        )
        return list
    }

    fun initialRelationships(memory: PersistentMemory): Map<NpcId, RelationshipState> {
        val revealed = "emilia_name_known" in memory.permanentFlags || "epilogue_completed" in memory.permanentFlags
        val base = NpcId.entries.associateWith { npc ->
            val remembered = when (npc) {
                NpcId.EMILIA -> revealed || memory.loopCount > 1
                NpcId.FELT -> memory.loopCount > 1
                NpcId.ROM -> memory.loopCount > 1
                NpcId.ELSA -> memory.totalDeaths > 0
                NpcId.REINHARD -> "met_reinhard" in memory.permanentFlags
                else -> false
            }
            RelationshipState(
                npcId = npc,
                affinity = if (npc == NpcId.EMILIA && revealed) 55 else 10,
                metInCurrentLoop = false,
                rememberedFromPastLoop = remembered,
                note = when {
                    npc == NpcId.EMILIA && revealed -> "Her real name is Emilia, not Satella."
                    npc == NpcId.EMILIA -> "Introduced herself as 'Satella', though something feels strange about that name."
                    npc == NpcId.ELSA && memory.totalDeaths > 0 -> "Deadly assassin 'Bowel Hunter'. Wears a magic-warding coat."
                    else -> ""
                }
            )
        }
        return base
    }

    fun getShopItems(shopId: String): List<InventoryItem> =
        getDynamicShopItems(shopId, loop = 1, timePhase = TimePhase.MORNING, permanentFlags = emptySet())

    fun getDynamicShopItems(
        shopId: String,
        loop: Int,
        timePhase: TimePhase,
        permanentFlags: Set<String>
    ): List<InventoryItem> = when (shopId) {
        "kadomon_stand" -> buildList {
            add(allItems.getValue("abble_fruit"))
            add(allItems.getValue("healing_herb"))
            add(allItems.getValue("appa_charm"))
            if (timePhase == TimePhase.MORNING || timePhase == TimePhase.AFTERNOON) {
                add(allItems.getValue("innkeeper_apron"))
            }
        }
        "bazaar_apothecary" -> buildList {
            // In Loop 1 afternoon/dusk, Felt steals the top healing salve shelf!
            val feltDrained = loop == 1 && (timePhase == TimePhase.AFTERNOON || timePhase == TimePhase.DUSK)
            if (!feltDrained) {
                add(allItems.getValue("healing_herb"))
            }
            add(allItems.getValue("mana_crystal"))
            add(allItems.getValue("cellphone_talisman"))
            if (timePhase == TimePhase.DUSK || timePhase == TimePhase.NIGHT || "epilogue_completed" in permanentFlags) {
                add(allItems.getValue("library_flower"))
            }
            add(allItems.getValue("wooden_club"))
        }
        "plaza_armory" -> buildList {
            add(allItems.getValue("steel_baton"))
            add(allItems.getValue("knight_buckler_coat"))
            add(allItems.getValue("worn_leather_jacket"))
            add(allItems.getValue("iron_pipe"))
            add(allItems.getValue("wooden_club"))
            if ("epilogue_completed" in permanentFlags || loop >= 3) {
                add(allItems.getValue("dragon_sword_replica"))
            }
        }
        "plaza_bakery" -> buildList {
            add(allItems.getValue("butter_brioche"))
            add(allItems.getValue("meat_skewer"))
            add(allItems.getValue("royal_milk_tea"))
            add(allItems.getValue("abble_fruit"))
            if (timePhase == TimePhase.MORNING) {
                add(allItems.getValue("innkeeper_apron"))
            }
        }
        "plaza_curio" -> buildList {
            add(allItems.getValue("lucky_dragon_coin"))
            add(allItems.getValue("lugunica_rose_brooch"))
            add(allItems.getValue("library_flower"))
            add(allItems.getValue("appa_charm"))
            add(allItems.getValue("cellphone_talisman"))
            add(allItems.getValue("stamina_tonic"))
        }
        "plaza_tea" -> buildList {
            add(allItems.getValue("royal_milk_tea"))
            add(allItems.getValue("stamina_tonic"))
            add(allItems.getValue("butter_brioche"))
            add(allItems.getValue("mana_crystal"))
            add(allItems.getValue("lugunica_rose_brooch"))
        }
        "plaza_caravan" -> buildList {
            add(allItems.getValue("meat_skewer"))
            add(allItems.getValue("stamina_tonic"))
            add(allItems.getValue("lucky_dragon_coin"))
            add(allItems.getValue("steel_baton"))
            add(allItems.getValue("mana_crystal"))
        }
        "plaza_tailor" -> buildList {
            add(allItems.getValue("knight_buckler_coat"))
            add(allItems.getValue("worn_leather_jacket"))
            add(allItems.getValue("innkeeper_apron"))
            add(allItems.getValue("lugunica_rose_brooch"))
        }
        "plaza_florist" -> buildList {
            add(allItems.getValue("library_flower"))
            add(allItems.getValue("lugunica_rose_brooch"))
            add(allItems.getValue("healing_herb"))
            add(allItems.getValue("royal_milk_tea"))
            add(allItems.getValue("appa_charm"))
        }
        "plaza_provisions" -> buildList {
            add(allItems.getValue("meat_skewer"))
            add(allItems.getValue("butter_brioche"))
            add(allItems.getValue("abble_fruit"))
            add(allItems.getValue("healing_herb"))
            add(allItems.getValue("mana_crystal"))
        }
        "rom_fence" -> buildList {
            add(allItems.getValue("wooden_club"))
            add(allItems.getValue("worn_leather_jacket"))
            if (loop >= 2 || timePhase == TimePhase.DUSK || timePhase == TimePhase.NIGHT) {
                add(allItems.getValue("iron_pipe"))
            }
            add(allItems.getValue("healing_herb"))
            if ("epilogue_completed" in permanentFlags) {
                add(allItems.getValue("dragon_sword_replica"))
            }
        }
        "carriage_trader" -> buildList {
            add(allItems.getValue("stamina_tonic"))
            add(allItems.getValue("royal_milk_tea"))
            add(allItems.getValue("lucky_dragon_coin"))
            add(allItems.getValue("mana_crystal"))
            add(allItems.getValue("meat_skewer"))
            if (timePhase == TimePhase.AFTERNOON || timePhase == TimePhase.DUSK) {
                add(allItems.getValue("steel_baton"))
                add(allItems.getValue("lugunica_rose_brooch"))
            } else {
                add(allItems.getValue("butter_brioche"))
                add(allItems.getValue("appa_charm"))
            }
            if (loop >= 2 || "epilogue_completed" in permanentFlags) {
                add(allItems.getValue("knight_buckler_coat"))
            }
        }
        else -> listOf(allItems.getValue("abble_fruit"))
    }

    fun isApothecaryDrainedByFelt(shopId: String, loop: Int, timePhase: TimePhase): Boolean =
        shopId == "bazaar_apothecary" && loop == 1 &&
            (timePhase == TimePhase.AFTERNOON || timePhase == TimePhase.DUSK)

    fun shopDisplayName(shopId: String): String = when (shopId) {
        "kadomon_stand" -> "KADOMON'S ABBLE STAND"
        "bazaar_apothecary" -> "NW APOTHECARY & ALCHEMY"
        "plaza_armory" -> "NE ROYAL ARMORY & FORGE"
        "plaza_bakery" -> "SW LUGUNICA MORNING BAKERY"
        "plaza_curio" -> "SE ROYAL CURIO & RELICS"
        "plaza_tea" -> "PLAZA SPICE & TEA STALL"
        "plaza_caravan" -> "CRIMSON CARAVAN WAGON"
        "plaza_tailor" -> "ROYAL TAILOR & CLOTHIER"
        "plaza_florist" -> "CYPRESS GARDEN FLORIST"
        "plaza_provisions" -> "CANAL WHARF PROVISIONS"
        "carriage_trader" -> "GROUND-DRAGON TRADE CARRIAGE"
        "rom_fence" -> "ROM'S LOOT CELLAR FENCE (+5% SELL)"
        else -> "LUGUNICA MERCHANT"
    }

    fun buildDialogueForNpc(
        npcId: NpcId,
        loop: Int,
        worldFlags: Set<String>,
        memory: PersistentMemory,
        hasMetInLoop: Boolean
    ): DialogueNode {
        return when (npcId) {
            NpcId.KADOMON -> kadomonDialogue(loop, worldFlags, memory)
            NpcId.PLUM -> plumDialogue(loop, worldFlags)
            NpcId.EMILIA -> emiliaDialogue(loop, worldFlags, memory)
            NpcId.PUCK -> puckDialogue(loop, worldFlags, memory)
            NpcId.FELT -> feltDialogue(loop, worldFlags, memory)
            NpcId.ROM -> romDialogue(loop, worldFlags, memory)
            NpcId.REINHARD -> reinhardDialogue(loop, worldFlags, memory)
            NpcId.ELSA -> elsaDialogue(loop, worldFlags, memory)
            NpcId.TON, NpcId.CHIN, NpcId.KAN -> thugsDialogue(loop, worldFlags)
            NpcId.REM -> remDialogue(worldFlags, memory)
            NpcId.RAM -> ramDialogue(worldFlags, memory)
            NpcId.BEATRICE -> beatriceDialogue(worldFlags, memory)
            NpcId.INNKEEPER -> innkeeperDialogue(worldFlags)
            NpcId.MERCHANT -> merchantDialogue(loop, worldFlags)
            NpcId.GUARD -> guardDialogue(loop, worldFlags, memory)
        }
    }

    /** Beats 2, 3 & 4: Ton, Chin & Kan surround Subaru in the Back Alley and he tries to negotiate. */
    fun buildAlleySurroundDialogue(): DialogueNode = DialogueNode(
        id = "alley_surround_negotiate",
        lines = listOf(
            DialogueLine("Ton", NpcId.TON, emotion = "Smug", text = "Heheh... ain't you a clueless tourist? Walking straight down our side street wearing silk like that!"),
            DialogueLine("Chin", NpcId.CHIN, emotion = "Greedy", text = "Look at his weird shoes and plastic pouch, boss. Bet he's got shiny copper—or even silver—tucked inside!"),
            DialogueLine("Kan", NpcId.KAN, emotion = "Intimidating", text = "Hand over everything you've got, tracksuit. Nobody hears you scream back here."),
            DialogueLine("Subaru Natsuki", isSubaruSpeaking = true, emotion = "Nervous", text = "(They've got me totally surrounded! Think fast, Subaru—try to talk your way out before punches fly!)")
        ),
        choices = listOf(
            DialogueChoice(
                id = "neg_yen",
                text = "Offer 10-yen Earth coins: 'Look, I'm totally broke!'",
                nextNodeId = "alley_escalate_yen",
                setWorldFlag = "story_step_3"
            ),
            DialogueChoice(
                id = "neg_snacks",
                text = "Offer corn soup chips from the convenience bag",
                nextNodeId = "alley_escalate_snacks",
                setWorldFlag = "story_step_3"
            ),
            DialogueChoice(
                id = "neg_bluff",
                text = "Bluff: 'Back off! My friend is a Royal Knight!'",
                nextNodeId = "alley_escalate_bluff",
                setWorldFlag = "story_step_3"
            )
        )
    )

    private fun kadomonDialogue(loop: Int, worldFlags: Set<String>, memory: PersistentMemory): DialogueNode {
        val step = currentLoop1StoryStep(worldFlags)
        // Loop 1 strict gating: BEFORE Step 10 (haven't teamed up with Satella yet), Kadomon does NOT spoil Felt or the silver-haired girl!
        if (loop == 1 && "epilogue_completed" !in memory.permanentFlags) {
            if (step == 0) {
                return DialogueNode(
                    id = "kadomon_l1_intro",
                    lines = listOf(
                        DialogueLine("Kadomon Risch", NpcId.KADOMON, emotion = "Gruff", text = "Hey, kid! Don't just freeze in front of my fruit stand like a statue. You buying a fresh Red Abble or what?"),
                        DialogueLine("Subaru Natsuki", isSubaruSpeaking = true, emotion = "Amazed", text = "Whoa—Abbles?! Giant ground dragons pulling carriages?! I really got transported straight out of the convenience store into a fantasy capital!"),
                        DialogueLine("Kadomon Risch", NpcId.KADOMON, emotion = "Amused", text = "Speak clearly, strange boy! If you're broke and just exploring Lugunica, stop blocking my stall and take a walk around the plaza—or check out the side street to the west.")
                    ),
                    onFinishWorldFlag = "story_step_1",
                    choices = listOf(
                        DialogueChoice(
                            id = "kadomon_l1_explore",
                            text = "Thanks! I'll go explore the side street to the west.",
                            setWorldFlag = "kadomon_intro"
                        ),
                        DialogueChoice(
                            id = "kadomon_l1_buy",
                            text = "Browse Abble Stand Shop first",
                            openShopId = "kadomon_stand",
                            setWorldFlag = "kadomon_intro"
                        )
                    )
                )
            }
            if (step in 1..9) {
                return DialogueNode(
                    id = "kadomon_l1_early",
                    lines = listOf(
                        DialogueLine("Kadomon Risch", NpcId.KADOMON, emotion = "Gruff", text = "Still wandering the capital? Twelve copper for a Red Abble. Watch yourself near the west Back Alley—rough crowd hangs around there.")
                    ),
                    choices = listOf(
                        DialogueChoice(id = "kadomon_buy_e", text = "Browse Abble Stand Shop", openShopId = "kadomon_stand"),
                        DialogueChoice(id = "kadomon_leave_e", text = "Head back toward the Back Alley")
                    )
                )
            }
            if (step == 10) {
                val silverName = emiliaLabel(memory)
                val alreadyAsked = "clue_kadomon_felt" in worldFlags
                return DialogueNode(
                    id = "kadomon_l1_search",
                    lines = listOf(
                        DialogueLine("Kadomon Risch", NpcId.KADOMON, emotion = "Surprised", text = if (alreadyAsked) "Like I said, the little blonde pickpocket bolted west toward the Back Alley and the Slums! Ask my daughter Plum or the apothecary if they caught her name!" else "Back again—and with a silver-haired companion? Need abbles, or did somebody swipe something from you?"),
                        DialogueLine(silverName, NpcId.EMILIA, emotion = "Urgent", text = "Excuse me, sir! Have you seen a short blonde girl running past here carrying a shiny red-and-gold insignia?")
                    ),
                    choices = listOf(
                        DialogueChoice(
                            id = "kadomon_ask_thief",
                            text = "Ask Kadomon where the blonde thief ran!",
                            nextNodeId = "kadomon_thief_clue",
                            setWorldFlag = "clue_kadomon_felt"
                        ),
                        DialogueChoice(id = "kadomon_buy_s", text = "Browse Abble Stand Shop", openShopId = "kadomon_stand")
                    )
                )
            }
            return DialogueNode(
                id = "kadomon_l1_post_clue",
                lines = listOf(
                    DialogueLine("Kadomon Risch", NpcId.KADOMON, emotion = "Serious", text = "So that little speedster Felt lives down in the Slums, huh? Go west through the Back Alley and across the canal bridge. Stay safe, kid!")
                ),
                choices = listOf(
                    DialogueChoice(id = "kadomon_buy_p", text = "Stock up on Abbles & Salves", openShopId = "kadomon_stand"),
                    DialogueChoice(id = "kadomon_leave_p", text = "We'll bring the insignia back!")
                )
            )
        }

        // Loop 2+ & Post-Epilogue dialogue (retains Return by Death dramatic memory!)
        val greeting = when {
            loop == 2 ->
                "Whoa, easy there! You look like you just saw a ghost! You want an abble, kid?"
            loop >= 3 ->
                "Hey, kiddo! Still broke as the sky is blue? Come on, don't block the customers unless you're buying!"
            else ->
                "Need fresh Lugunica abbles or travel supplies? Twelve copper each!"
        }
        return DialogueNode(
            id = "kadomon_main",
            lines = listOf(
                DialogueLine("Kadomon Risch", NpcId.KADOMON, emotion = "Gruff", text = greeting),
                DialogueLine(
                    "Subaru Natsuki",
                    isSubaruSpeaking = true,
                    emotion = "Determined",
                    text = "(Right back in front of the fruit stand... My wounds are completely gone. Return by Death really rewound everything!)"
                )
            ),
            choices = listOf(
                DialogueChoice(
                    id = "kadomon_buy",
                    text = "Browse Abble Stand Shop",
                    openShopId = "kadomon_stand",
                    setWorldFlag = "kadomon_intro"
                ),
                DialogueChoice(
                    id = "kadomon_ask_silver",
                    text = "Ask about a silver-haired girl",
                    nextNodeId = "kadomon_silver_reply",
                    setWorldFlag = "kadomon_intro"
                ),
                DialogueChoice(
                    id = "kadomon_ask_slums",
                    text = "Ask the way to the Slums District",
                    nextNodeId = "kadomon_slums_reply",
                    setWorldFlag = "kadomon_intro"
                ),
                DialogueChoice(
                    id = "kadomon_leave",
                    text = "Head out into the Plaza",
                    setWorldFlag = "kadomon_intro"
                )
            )
        )
    }

    private fun plumDialogue(loop: Int, worldFlags: Set<String>): DialogueNode {
        val step = currentLoop1StoryStep(worldFlags)
        // At Step 10 during the search, Plum reveals the thief's name: Felt!
        if (loop == 1 && step == 10 && "clue_plum_felt" !in worldFlags) {
            return if ("plum_reunited" in worldFlags) {
                DialogueNode(
                    id = "plum_clue_felt",
                    lines = listOf(
                        DialogueLine("Plum Risch", NpcId.PLUM, emotion = "Excited", text = "Oh! Big brother and the pretty silver-haired lady! Are you looking for the shiny red jewel badge?"),
                        DialogueLine("Plum Risch", NpcId.PLUM, emotion = "Happy", text = "I saw a fast blonde big sister run past the fountain holding it! The merchant shouted her name—'FELT'! She ran down toward the Slums!")
                    ),
                    onFinishWorldFlag = "clue_plum_felt"
                )
            } else {
                DialogueNode(
                    id = "plum_lost_with_clue",
                    lines = listOf(
                        DialogueLine("Plum Risch", NpcId.PLUM, emotion = "Teary", text = "Sniff... I let go of Papa's hand when a fast blonde big sister named Felt bumped past me holding a shiny red jewel badge!"),
                        DialogueLine("Subaru Natsuki", isSubaruSpeaking = true, emotion = "Gentle", text = "Whoa—hold on, first let's get you safely back to your dad Kadomon's Abble stand! And thanks for that huge clue!")
                    ),
                    onFinishWorldFlag = "clue_plum_felt",
                    choices = listOf(
                        DialogueChoice(
                            id = "plum_reassure_clue",
                            text = "Point Plum to Kadomon's stand & thank her for the tip!",
                            affinityDelta = 15,
                            setWorldFlag = "plum_reunited",
                            giveItemId = "abble_fruit"
                        )
                    )
                )
            }
        }
        if ("plum_reunited" in worldFlags) {
            return DialogueNode(
                id = "plum_happy",
                lines = listOf(
                    DialogueLine("Plum Risch", NpcId.PLUM, emotion = "Happy", text = "Papa gave me a shiny red abble! Thank you, big brother in the funny black-and-orange coat!")
                )
            )
        }
        return DialogueNode(
            id = "plum_lost",
            lines = listOf(
                DialogueLine("Plum Risch", NpcId.PLUM, emotion = "Teary", text = "Sniff... I let go of Papa's hand near the fountain plaza, and now I can't see his green hair anywhere..."),
                DialogueLine("Subaru Natsuki", isSubaruSpeaking = true, emotion = "Gentle", text = if (loop >= 2) "Hey, don't cry, Plum! Your dad's right over at the Abble stand south-west of the fountain. Let's get you back!" else "Whoa, easy there, kiddo! Wait—aren't you the fruit vendor's daughter? Come on, Kadomon's stand is just over by the plaza!")
            ),
            choices = listOf(
                DialogueChoice(
                    id = "plum_reassure",
                    text = "Point Plum back to Kadomon's Abble Stand",
                    affinityDelta = 15,
                    setWorldFlag = "plum_reunited",
                    giveItemId = "abble_fruit"
                )
            )
        )
    }

    /** Secret dialogue when the player beats Ton, Chin & Kan solo in Loop 1 without waiting for rescue! */
    fun buildAlleySoloVictoryDialogue(emiliaKnown: Boolean): DialogueNode {
        val speaker = if (emiliaKnown) "Emilia" else "Satella"
        return DialogueNode(
            id = "emilia_loop1_solo_victory",
            lines = listOf(
                DialogueLine(
                    speaker, NpcId.EMILIA, emotion = "Astonished",
                    text = "W-wait... I rushed in to freeze those three thugs, and you already knocked every single one of them out cold by yourself?!"
                ),
                DialogueLine(
                    "Puck", NpcId.PUCK, emotion = "Impressed",
                    text = "Whoa, Lia! No magic, no sword—just sheer stubborn willpower and a ridiculous tracksuit! You even looted their secret Alley King stash!"
                ),
                DialogueLine(
                    "Subaru Natsuki", isSubaruSpeaking = true, emotion = "Grinning",
                    text = "Heh... *huff, puff*... Never underestimate seventy-kilo grip strength and pure protagonist grit! I'm Subaru Natsuki. And you are...?"
                ),
                DialogueLine(
                    speaker, NpcId.EMILIA, emotion = "Wary",
                    text = "...My name is $speaker. Still, let me mend those bruised knuckles—I can't linger long, I'm searching for something desperately important."
                )
            ),
            onFinishWorldFlag = "story_step_7",
            choices = listOf(
                DialogueChoice(
                    id = "e_l1_solo_ask_problem",
                    text = "Ask what she's searching for (+Secret Respect)",
                    nextNodeId = "emilia_l1_reveal_problem",
                    affinityDelta = 15,
                    healPlayerFull = true,
                    setWorldFlag = "story_step_7"
                )
            )
        )
    }

    private fun emiliaDialogue(loop: Int, worldFlags: Set<String>, memory: PersistentMemory): DialogueNode {
        val speaker = emiliaLabel(memory)
        if ("epilogue_completed" in memory.permanentFlags || "emilia_name_known" in memory.permanentFlags) {
            return DialogueNode(
                id = "emilia_epilogue",
                lines = listOf(
                    DialogueLine("Emilia", NpcId.EMILIA, emotion = "Warm", text = "Subaru, thank you again for saving me—and Felt and Rom too. Calling myself 'Satella' earlier was awful of me."),
                    DialogueLine("Emilia", NpcId.EMILIA, emotion = "Smiling", text = "My name is Emilia. Just Emilia. Whenever you're ready, let's head east along the Forest Trail toward Lord Roswaal's estate!"),
                    DialogueLine("Subaru Natsuki", isSubaruSpeaking = true, emotion = "Grinning", text = "Emilia-tan! That name suits you a million times better! I'll guard your back all the way!")
                ),
                choices = listOf(
                    DialogueChoice(
                        id = "emilia_heal",
                        text = "Let Emilia heal your wounds with spirit arts",
                        nextNodeId = "emilia_healed",
                        healPlayerFull = true,
                        affinityDelta = 5
                    ),
                    DialogueChoice(id = "emilia_bye", text = "Let's keep moving!")
                )
            )
        }

        if (loop == 3 && "emilia_offended_loop3" !in worldFlags) {
            return DialogueNode(
                id = "emilia_loop3",
                lines = listOf(
                    DialogueLine("Subaru Natsuki", isSubaruSpeaking = true, emotion = "Relieved", text = "Satella!! You're okay! Thank goodness—Wait, why are you looking at me like that?"),
                    DialogueLine(speaker, NpcId.EMILIA, emotion = "Cold", text = "...Who are you? And how dare you use that name so casually? I don't know you."),
                    DialogueLine("Subaru Natsuki", isSubaruSpeaking = true, emotion = "Shocked", text = "(Wait... she doesn't remember Loop 1 at all! Calling her 'Satella' hurt her—because I didn't earn her trust first!)")
                ),
                onFinishWorldFlag = "emilia_offended_loop3",
                choices = listOf(
                    DialogueChoice(
                        id = "emilia_l3_apologize",
                        text = "Apologize sincerely and offer to help find her stolen badge",
                        nextNodeId = "emilia_l3_apology_reply",
                        affinityDelta = 5
                    ),
                    DialogueChoice(
                        id = "emilia_l3_walk",
                        text = "Step back quietly and head toward the Slums alone",
                        setWorldFlag = "emilia_parted_loop3"
                    )
                )
            )
        }

        if (loop >= 4 && "reinhard_recruited" in worldFlags && "loot_cellar_entered" !in worldFlags) {
            return DialogueNode(
                id = "emilia_loop4_ready",
                lines = listOf(
                    DialogueLine(speaker, NpcId.EMILIA, emotion = "Determined", text = "You know where the thief took my royal insignia? The Loot Cellar in the Slums..."),
                    DialogueLine("Subaru Natsuki", isSubaruSpeaking = true, emotion = "Serious", text = "Yes! And listen—the buyer hiring that thief is a monster called the Bowel Hunter. Don't go in alone, okay? Let's stick together!")
                ),
                onFinishWorldFlag = "emilia_allied_loop4",
                onFinishUnlockCharacter = PlayableCharacterId.EMILIA
            )
        }

        // Loop 1 Beats 7, 8 & 9: Subaru meets Emilia ('Satella'), learns about the stolen insignia, offers to help!
        if ("alley_rescued" !in worldFlags && loop == 1) {
            if ("thugs_beaten_solo" in worldFlags) {
                return buildAlleySoloVictoryDialogue(
                    emiliaKnown = "emilia_name_known" in memory.permanentFlags || "epilogue_completed" in memory.permanentFlags
                )
            }
            return DialogueNode(
                id = "emilia_loop1_meet",
                lines = listOf(
                    DialogueLine(speaker, NpcId.EMILIA, emotion = "Concerned", text = "Are you alright? Those bruises look nasty—hold still, Puck and I healed the worst of your cuts."),
                    DialogueLine("Subaru Natsuki", isSubaruSpeaking = true, emotion = "Awed", text = "Silver hair... amethyst eyes... You saved my life! I'm Subaru Natsuki—clueless, broke, and totally indebted to you! May I ask your name?"),
                    DialogueLine(speaker, NpcId.EMILIA, emotion = "Wary", text = "...My name is Satella. I really shouldn't linger here—I'm in the middle of searching for something desperately important.")
                ),
                onFinishWorldFlag = "story_step_7",
                choices = listOf(
                    DialogueChoice(
                        id = "e_l1_ask_problem",
                        text = "Ask what she's searching for",
                        nextNodeId = "emilia_l1_reveal_problem",
                        affinityDelta = 6,
                        setWorldFlag = "story_step_7"
                    )
                )
            )
        }

        if (loop == 1) {
            val step = currentLoop1StoryStep(worldFlags)
            val line = when {
                step == 10 -> "Let's walk back into the Royal Plaza together and ask Kadomon, Plum, or the vendors if anyone spotted the thief!"
                step == 11 -> "A young blonde girl named Felt took my insignia toward the Slums... Hurry back through the Back Alley south exit!"
                step == 12 -> "We're in the Slums District now. Cross the canal bridge—Felt can't have gotten far!"
                else -> "Felt ducked straight toward Old Man Rom's Loot House! Let's stay close and head inside!"
            }
            return DialogueNode(
                id = "emilia_l1_companion",
                lines = listOf(
                    DialogueLine(speaker, NpcId.EMILIA, emotion = "Focused", text = line),
                    DialogueLine("Puck", NpcId.PUCK, emotion = "Cheery", text = "Follow the golden quest compass, Subaru! We're right behind you.")
                ),
                onFinishUnlockCharacter = PlayableCharacterId.EMILIA
            )
        }

        return DialogueNode(
            id = "emilia_general",
            lines = listOf(
                DialogueLine(speaker, NpcId.EMILIA, emotion = "Focused", text = if (loop >= 4) "My insignia is all that matters right now. If I don't recover it before nightfall, I'll lose my chance at the Royal Selection." else "Let's search carefully around the Slums District. A blond girl in ragged clothes was running toward the canal."),
                DialogueLine("Puck", NpcId.PUCK, emotion = "Cheery", text = "Stay sharp, Subaru! You can switch between me and Lia's ice arts in combat using the character badge!")
            ),
            onFinishUnlockCharacter = PlayableCharacterId.EMILIA
        )
    }

    private fun puckDialogue(loop: Int, worldFlags: Set<String>, memory: PersistentMemory): DialogueNode {
        return DialogueNode(
            id = "puck_talk",
            lines = listOf(
                DialogueLine("Puck", NpcId.PUCK, emotion = "Playful", text = "Mornin'! I'm Puck, Lia's contracted fire spirit! Keep an eye on the clock—I run out of mana after 5:00 PM (Dusk) and return to my crystal!"),
                DialogueLine("Subaru Natsuki", isSubaruSpeaking = true, emotion = "Amazed", text = "A tiny floating gray cat talking like a chill big brother... My otaku heart can't handle this fluffiness!")
            )
        )
    }

    private fun feltDialogue(loop: Int, worldFlags: Set<String>, memory: PersistentMemory): DialogueNode {
        val silverName = emiliaLabel(memory)
        if (loop == 1 && "epilogue_completed" !in memory.permanentFlags) {
            val step = currentLoop1StoryStep(worldFlags)
            if (step < 11) {
                return DialogueNode(
                    id = "felt_l1_early",
                    lines = listOf(
                        DialogueLine("Felt", NpcId.FELT, emotion = "Cocky", text = "Huh? Beat it, tourist! I'm busy and I don't talk to outsiders.")
                    )
                )
            }
            return DialogueNode(
                id = "felt_l1_tracked",
                lines = listOf(
                    DialogueLine("Felt", NpcId.FELT, emotion = "Shocked", text = "Tch—how'd the silver-haired noble lady and a weird tracksuit guy track me all the way across the canal?!"),
                    DialogueLine(silverName, NpcId.EMILIA, emotion = "Urgent", text = "You're Felt, aren't you? Please give back my Dragon Insignia! You don't realize how vital it is!"),
                    DialogueLine("Felt", NpcId.FELT, emotion = "Defiant", text = "Finder's keepers! My buyer's already offering a fortune at Old Man Rom's Loot House! Try catching me if you dare!"),
                    DialogueLine("Subaru Natsuki", isSubaruSpeaking = true, emotion = "Determined", text = "Wait—Felt!! She sprinted straight for Old Man Rom's Loot House south-east of the canal! Come on, $silverName!")
                ),
                onFinishWorldFlag = "story_step_13"
            )
        }
        if (loop == 2 && "met_rom_loop2" in worldFlags) {
            return DialogueNode(
                id = "felt_loop2",
                lines = listOf(
                    DialogueLine("Felt", NpcId.FELT, emotion = "Surprised", text = "Huh? You're offering a magic metia that freezes your own portrait in light?! Rom, is this thing actually worth twenty gold?!"),
                    DialogueLine("Subaru Natsuki", isSubaruSpeaking = true, emotion = "Urgent", text = "Listen to me, Felt—don't sell that badge to the dark-haired woman! She's going to kill everyone in this cellar!")
                ),
                onFinishWorldFlag = "felt_warned_loop2"
            )
        }
        return DialogueNode(
            id = "felt_default",
            lines = listOf(
                DialogueLine("Felt", NpcId.FELT, emotion = "Cocky", text = "Outta my way, tracksuit! If someone's dumb enough to get their shiny badge swiped in broad daylight, finder's keepers!"),
                DialogueLine("Subaru Natsuki", isSubaruSpeaking = true, emotion = "Serious", text = if (loop >= 2) "(Felt... I remember her speed saved me briefly in Loop 2. I have to keep her alive this time!)" else "Hey! Wait up, you little blonde wind-sprint thief!")
            )
        )
    }

    private fun romDialogue(loop: Int, worldFlags: Set<String>, memory: PersistentMemory): DialogueNode {
        val silverName = emiliaLabel(memory)
        if (loop == 1 && "loop1_cellar_death" !in worldFlags) {
            return DialogueNode(
                id = "rom_loop1_death",
                lines = listOf(
                    DialogueLine("Subaru Natsuki", isSubaruSpeaking = true, emotion = "Horrified", text = "W-what is this metallic smell...? The floor is soaked in blood... That giant old man—his chest is sliced wide open!"),
                    DialogueLine("Elsa Granhiert", NpcId.ELSA, emotion = "Sinister", text = "Oh my... another little moth wandered into the cellar before closing time. Let's see the color of your insides."),
                    DialogueLine(silverName, NpcId.EMILIA, emotion = "Shocked", text = "—baru?! No!!"),
                    DialogueLine("Subaru Natsuki", isSubaruSpeaking = true, emotion = "Fading", text = "(It's burning... hot... I can't let $silverName die like this... Just you wait... I'm going to find a way to save you...)")
                ),
                onFinishWorldFlag = "loop1_cellar_death",
                onFinishTriggerDeath = "Slain in the darkened Loot Cellar by Elsa Granhiert (Loop 1)"
            )
        }

        if (loop == 2 && "loop2_negotiated" !in worldFlags) {
            return DialogueNode(
                id = "rom_loop2",
                lines = listOf(
                    DialogueLine("Old Man Rom", NpcId.ROM, emotion = "Suspicious", text = "Who told you where this cellar is?! Wait... you're the guy offering to outbid our client for that silver-haired girl's badge?"),
                    DialogueLine("Subaru Natsuki", isSubaruSpeaking = true, emotion = "Bold", text = "I'll trade this rare Silver Flip Phone metia! But whatever happens next—when that cloaked woman walks through that door, DO NOT trust her!")
                ),
                onFinishWorldFlag = "loop2_negotiated",
                onFinishMemoryFlag = "know_elsa_bowel_hunter",
                choices = listOf(
                    DialogueChoice(
                        id = "rom_l2_show_phone",
                        text = "Show Flip Phone camera & wait for Elsa",
                        nextNodeId = "elsa_loop2_ambush",
                        setWorldFlag = "elsa_arrived_loop2"
                    ),
                    DialogueChoice(
                        id = "rom_l2_fence",
                        text = "Browse Rom's Fence & Gear (+5% sell rate)",
                        openShopId = "rom_fence"
                    )
                )
            )
        }

        return DialogueNode(
            id = "rom_loop4",
            lines = listOf(
                DialogueLine("Old Man Rom", NpcId.ROM, emotion = "Grim", text = "That crazy assassin's already at the door! Grab that spare oak club behind the counter if you've got the nerve to swing it, kid!"),
                DialogueLine("Subaru Natsuki", isSubaruSpeaking = true, emotion = "Determined", text = "Got it! $silverName, Puck, Felt—stick to the plan! Felt, the second you see an opening, sprint to the main street and bring Reinhard!")
            ),
            onFinishGiveItem = "wooden_club",
            onFinishWorldFlag = "rom_gave_club",
            choices = listOf(
                DialogueChoice(
                    id = "rom_l4_fight",
                    text = "Grab the oak club & hold the line!",
                    giveItemId = "wooden_club",
                    setWorldFlag = "rom_gave_club"
                ),
                DialogueChoice(
                    id = "rom_l4_fence",
                    text = "Trade gear at Rom's Fence first (+5% sell)",
                    openShopId = "rom_fence"
                )
            )
        )
    }

    private fun reinhardDialogue(loop: Int, worldFlags: Set<String>, memory: PersistentMemory): DialogueNode {
        // Strict Loop 1 gating: Subaru hasn't met Elsa or died yet, so NEVER reference Bowel Hunter or thugs prematurely!
        if (loop == 1 && "epilogue_completed" !in memory.permanentFlags) {
            val step = currentLoop1StoryStep(worldFlags)
            if (step < 6) {
                return DialogueNode(
                    id = "reinhard_l1_patrol",
                    lines = listOf(
                        DialogueLine("Reinhard van Astrea", NpcId.REINHARD, emotion = "Warm", text = "Good day, traveler. Fine weather in the Royal Capital, isn't it? I'm simply enjoying my day off."),
                        DialogueLine("Reinhard van Astrea", NpcId.REINHARD, emotion = "Calm", text = "Your garments are quite unusual—if you're new to Lugunica, be cautious near the shadowed Back Alley to the west.")
                    ),
                    onFinishMemoryFlag = "met_reinhard"
                )
            }
            return DialogueNode(
                id = "reinhard_l1_help",
                lines = listOf(
                    DialogueLine("Reinhard van Astrea", NpcId.REINHARD, emotion = "Warm", text = "Searching for a stolen keepsake with your silver-haired friend? Good luck—people around the fruit stand and apothecary notice everything passing through the square."),
                    DialogueLine("Reinhard van Astrea", NpcId.REINHARD, emotion = "Noble", text = "Should trouble ever spill out of the Slums district, call out loudly. A knight never truly rests on his day off.")
                ),
                onFinishMemoryFlag = "met_reinhard"
            )
        }
        if ("reinhard_recruited" in worldFlags) {
            return DialogueNode(
                id = "reinhard_waiting",
                lines = listOf(
                    DialogueLine("Reinhard van Astrea", NpcId.REINHARD, emotion = "Noble", text = "Remember, Subaru—if you face danger in the Slums Loot House, cry out or send someone toward the main street. I will be there.")
                )
            )
        }
        return DialogueNode(
            id = "reinhard_intro",
            lines = listOf(
                DialogueLine("Reinhard van Astrea", NpcId.REINHARD, emotion = "Calm", text = "You have a remarkably intense gaze, my friend. Is something troubling you in the capital today?"),
                DialogueLine("Subaru Natsuki", isSubaruSpeaking = true, emotion = "Urgent", text = "Reinhard! Listen—you're a Royal Knight, right?! There's an assassin called the Bowel Hunter heading to the Slums Loot House tonight!"),
                DialogueLine("Reinhard van Astrea", NpcId.REINHARD, emotion = "Serious", text = "Today happens to be my day off... yet I cannot ignore a citizen in peril. If someone calls for me near the Slums, I will come immediately. My word as Reinhard van Astrea.")
            ),
            onFinishWorldFlag = "reinhard_recruited",
            onFinishMemoryFlag = "met_reinhard",
            choices = listOf(
                DialogueChoice(
                    id = "reinhard_vow",
                    text = "Thank Reinhard and rush to the Loot House!",
                    affinityDelta = 15,
                    advanceQuestId = "main_vol1"
                )
            )
        )
    }

    private fun elsaDialogue(loop: Int, worldFlags: Set<String>, memory: PersistentMemory): DialogueNode {
        if (loop <= 2) {
            return DialogueNode(
                id = "elsa_loop2_deadly",
                lines = listOf(
                    DialogueLine("Elsa Granhiert", NpcId.ELSA, emotion = "Ecstatic", text = "Negotiations are off, I'm afraid. Let me taste the warmth of your belly before the night grows cold!"),
                    DialogueLine("Subaru Natsuki", isSubaruSpeaking = true, emotion = "Panicked", text = "(She's too fast—I can't even track her kukri without backup!!)")
                )
            )
        }
        return DialogueNode(
            id = "elsa_loop4_boss",
            lines = listOf(
                DialogueLine("Elsa Granhiert", NpcId.ELSA, emotion = "Smiling", text = "A curious little boy who seems to know my name and my blade... How delightfully thrilling! Let us dance!"),
                DialogueLine("Subaru Natsuki", isSubaruSpeaking = true, emotion = "Resolute", text = "(Her dark coat blocks ONE magic strike—we have to break that ward, dodge her kukri lunges, and hold out until Reinhard arrives!)")
            ),
            onFinishWorldFlag = "elsa_boss_started",
            onFinishMemoryFlag = "elsa_coat_learned",
            onFinishGiveItem = "elsa_coat_scrap"
        )
    }

    private fun thugsDialogue(loop: Int, worldFlags: Set<String>): DialogueNode {
        return DialogueNode(
            id = "thugs_alley",
            lines = listOf(
                DialogueLine("Ton", NpcId.TON, emotion = "Smug", text = "Hold up! Empty your pockets, weirdo. Let's see what that fancy orange-and-black outfit is hiding!"),
                DialogueLine("Subaru Natsuki", isSubaruSpeaking = true, emotion = "Defiant", text = if (loop >= 2) "(Not this time, Ton, Chin, and Kan! I've danced this rodeo already!)" else "I'm gonna mow you all down and pull experience points off of you, you scum!")
            ),
            choices = listOf(
                DialogueChoice(
                    id = "thugs_fight",
                    text = "Stand your ground and fight!",
                    setWorldFlag = "thugs_engaged"
                ),
                DialogueChoice(
                    id = "thugs_shout_guard",
                    text = "Call out loudly toward the Main Street!",
                    nextNodeId = "thugs_shout_reply",
                    setWorldFlag = "called_reinhard_alley"
                )
            )
        )
    }

    private fun remDialogue(worldFlags: Set<String>, memory: PersistentMemory): DialogueNode {
        return DialogueNode(
            id = "rem_courtyard",
            lines = listOf(
                DialogueLine("Rem", NpcId.REM, emotion = "Polite", text = "Welcome to Lord Roswaal's estate, Subaru-kun. Rem has prepared fresh tea and swept the cobblestone courtyard."),
                DialogueLine("Rem", NpcId.REM, emotion = "Focused", text = "However, Wolgarm mabeasts have been spotted prowling the Forest Trail nearby. Please allow Rem to accompany you with her morningstar flail!"),
                DialogueLine("Subaru Natsuki", isSubaruSpeaking = true, emotion = "Cheery", text = "With Rem's morningstar and Huma water magic on our side, no mabeast stands a chance!")
            ),
            onFinishUnlockCharacter = PlayableCharacterId.REM,
            onFinishStartQuest = "side_mabeast_hunt",
            choices = listOf(
                DialogueChoice(
                    id = "rem_heal",
                    text = "Share tea with Rem (Full HP & MP Restore)",
                    healPlayerFull = true,
                    affinityDelta = 10
                ),
                DialogueChoice(id = "rem_ok", text = "Let's patrol the Forest Trail together!")
            )
        )
    }

    private fun ramDialogue(worldFlags: Set<String>, memory: PersistentMemory): DialogueNode {
        return DialogueNode(
            id = "ram_courtyard",
            lines = listOf(
                DialogueLine("Ram", NpcId.RAM, emotion = "Deadpan", text = "Ha. Barusu actually survived the capital without embarrassing Lady Emilia completely? Miracles never cease."),
                DialogueLine("Ram", NpcId.RAM, emotion = "Sharp", text = "If you must wander into the woods, take Ram's Fura wind blades with you—only because Rem would fret if you collapsed.")
            ),
            onFinishUnlockCharacter = PlayableCharacterId.RAM,
            choices = listOf(
                DialogueChoice(
                    id = "ram_banter",
                    text = "'My name is Subaru! Wait, watch out for your sarcasm, Nee-sama!'",
                    nextNodeId = "ram_banter_reply",
                    affinityDelta = 8
                ),
                DialogueChoice(id = "ram_bye", text = "Accept Ram's wind support")
            )
        )
    }

    private fun beatriceDialogue(worldFlags: Set<String>, memory: PersistentMemory): DialogueNode {
        return DialogueNode(
            id = "beatrice_courtyard",
            lines = listOf(
                DialogueLine("Beatrice", NpcId.BEATRICE, emotion = "Haughty", text = "Hmph! So you're the peculiar boy reeking of the Witch's miasma, I suppose! Stay out of Betty's Forbidden Library unless you're invited!"),
                DialogueLine("Subaru Natsuki", isSubaruSpeaking = true, emotion = "Curious", text = "Beako! Wait—did you just say I smell like a witch?! Wait... is that why Return by Death feels like dark shadow hands?!"),
                DialogueLine("Beatrice", NpcId.BEATRICE, emotion = "Guarded", text = "...Do not speak carelessly of things you do not grasp, in fact. Bring Betty a Torn Library Folio from the forest ruins if you want Yin magic assistance.")
            ),
            onFinishUnlockCharacter = PlayableCharacterId.BEATRICE,
            onFinishStartQuest = "side_beatrice_folio"
        )
    }

    private fun innkeeperDialogue(worldFlags: Set<String>): DialogueNode {
        return DialogueNode(
            id = "inn_main",
            lines = listOf(
                DialogueLine("Martha", NpcId.INNKEEPER, emotion = "Warm", text = "Welcome to the Silver Dragon Inn! Warm stew, soft beds, and shelter from Lugunica's evening rain.")
            ),
            choices = listOf(
                DialogueChoice(
                    id = "inn_rest",
                    text = "Rest by the hearth (Restore HP/MP & advance to Morning)",
                    healPlayerFull = true,
                    advanceTimeTo = 8.0f
                ),
                DialogueChoice(
                    id = "inn_dusk",
                    text = "Wait until Dusk (18:00) for evening events",
                    advanceTimeTo = 18.0f
                ),
                DialogueChoice(id = "inn_bye", text = "Leave counter")
            )
        )
    }

    private fun merchantDialogue(loop: Int, worldFlags: Set<String>): DialogueNode {
        val step = currentLoop1StoryStep(worldFlags)
        val canAskClue = loop == 1 && step == 10 && "clue_merchant_felt" !in worldFlags
        val choices = buildList {
            if (canAskClue) {
                add(
                    DialogueChoice(
                        id = "merchant_ask_thief",
                        text = "Ask if he saw a thief with a red-and-gold badge",
                        nextNodeId = "merchant_thief_clue",
                        setWorldFlag = "clue_merchant_felt"
                    )
                )
            }
            add(
                DialogueChoice(
                    id = "merchant_open",
                    text = "Open Apothecary Shop",
                    openShopId = "bazaar_apothecary"
                )
            )
            add(DialogueChoice(id = "merchant_bye", text = "Maybe later"))
        }
        return DialogueNode(
            id = "merchant_main",
            lines = listOf(
                DialogueLine("Bazaar Merchant", NpcId.MERCHANT, emotion = "Cheerful", text = "Finest healing salves, mana crystals, and sturdy oak clubs in the Royal Capital!")
            ),
            choices = choices
        )
    }

    private fun guardDialogue(loop: Int, worldFlags: Set<String>, memory: PersistentMemory): DialogueNode {
        val step = currentLoop1StoryStep(worldFlags)
        if (loop == 1 && step == 10 && "clue_guard_felt" !in worldFlags) {
            return DialogueNode(
                id = "guard_l1_clue",
                lines = listOf(
                    DialogueLine("Royal Guard", NpcId.GUARD, emotion = "Stern", text = "A stolen royal insignia? Wait—that nimble blonde street rat, Felt, slipped past the plaza minutes ago heading west into the Slums!"),
                    DialogueLine("Subaru Natsuki", isSubaruSpeaking = true, emotion = "Determined", text = "Felt from the Slums! Thanks, officer!")
                ),
                onFinishWorldFlag = "clue_guard_felt"
            )
        }
        val text = if ("epilogue_completed" in memory.permanentFlags) {
            "Road east through the Forest Trail to Lord Roswaal's Domain is open! Watch out for Wolgarm mabeasts off the path."
        } else {
            "Royal Selection preparations have the Capital on edge. Keep out of the Slums District after sundown unless you're armed!"
        }
        return DialogueNode(
            id = "guard_main",
            lines = listOf(
                DialogueLine("Royal Guard", NpcId.GUARD, emotion = "Stern", text = text)
            )
        )
    }

    fun getFollowUpNode(nodeId: String, loop: Int): DialogueNode? = when (nodeId) {
        "alley_escalate_yen" -> DialogueNode(
            id = "alley_escalate_yen",
            lines = listOf(
                DialogueLine("Ton", NpcId.TON, emotion = "Angry", text = "What kind of fake stamped bronze junk is this?! You mocking us, brat?!"),
                DialogueLine("Kan", NpcId.KAN, emotion = "Furious", text = "Enough talking! Beat him down and check his coat ourselves!"),
                DialogueLine("Subaru Natsuki", isSubaruSpeaking = true, emotion = "Defiant", text = "W-whoa, negotiation failed! Fine—bring it on, I'll defend myself!")
            ),
            onFinishWorldFlag = "thugs_escalated"
        )
        "alley_escalate_snacks" -> DialogueNode(
            id = "alley_escalate_snacks",
            lines = listOf(
                DialogueLine("Chin", NpcId.CHIN, emotion = "Angry", text = "Crinkly mystery bags?! Quit wasting our time with cheap street food!"),
                DialogueLine("Ton", NpcId.TON, emotion = "Smug", text = "Teach this clown some manners, boys!"),
                DialogueLine("Subaru Natsuki", isSubaruSpeaking = true, emotion = "Defiant", text = "Nobody disrespects corn soup chips! Put 'em up!")
            ),
            onFinishWorldFlag = "thugs_escalated"
        )
        "alley_escalate_bluff" -> DialogueNode(
            id = "alley_escalate_bluff",
            lines = listOf(
                DialogueLine("Ton", NpcId.TON, emotion = "Laughing", text = "Bwahaha! A guy in pyjamas knows a Royal Knight? Nobody's walking down this alley!"),
                DialogueLine("Kan", NpcId.KAN, emotion = "Furious", text = "Shut him up before he actually yells!"),
                DialogueLine("Subaru Natsuki", isSubaruSpeaking = true, emotion = "Defiant", text = "Crap, my bluff tanked! Gotta hold them off!")
            ),
            onFinishWorldFlag = "thugs_escalated"
        )
        "emilia_l1_reveal_problem" -> DialogueNode(
            id = "emilia_l1_reveal_problem",
            lines = listOf(
                DialogueLine("Satella", NpcId.EMILIA, emotion = "Troubled", text = "Earlier today, a nimble thief bumped right into me in the market and stole my insignia—a jeweled dragon badge."),
                DialogueLine("Satella", NpcId.EMILIA, emotion = "Serious", text = "It isn't just gold... Without it before nightfall, I lose everything I've worked toward. I have to find it myself."),
                DialogueLine("Subaru Natsuki", isSubaruSpeaking = true, emotion = "Determined", text = "(She stopped to save a total stranger even while panicked about something so precious... No way I'm letting her search alone!)")
            ),
            onFinishWorldFlag = "story_step_8",
            choices = listOf(
                DialogueChoice(
                    id = "e_l1_offer_help",
                    text = "Offer to help Satella find her stolen insignia!",
                    nextNodeId = "emilia_l1_thanks",
                    affinityDelta = 15,
                    setWorldFlag = "emilia_companion_l1",
                    giveItemId = "emilia_light_crystal",
                    unlockCharacter = PlayableCharacterId.EMILIA,
                    startQuestId = "quest_find_badge"
                )
            )
        )
        "emilia_l1_thanks" -> DialogueNode(
            id = "emilia_l1_thanks",
            lines = listOf(
                DialogueLine("Satella", NpcId.EMILIA, emotion = "Warm", text = "You really mean that? You're a strangely kind person, Subaru... Here, take this White Lagmite Crystal so we won't lose our way."),
                DialogueLine("Puck", NpcId.PUCK, emotion = "Happy", text = "Two sets of eyes beat one! Let's head back into the Royal Plaza and question Kadomon and the locals for leads on the thief!")
            ),
            onFinishWorldFlag = "alley_rescued",
            onFinishUnlockCharacter = PlayableCharacterId.EMILIA
        )
        "kadomon_thief_clue" -> DialogueNode(
            id = "kadomon_thief_clue",
            lines = listOf(
                DialogueLine("Kadomon Risch", NpcId.KADOMON, emotion = "Thinking", text = "A fast little blonde girl? Yeah, saw her bolt straight past my stand clutching something bright red! Everyone in the Slums knows a wind-footed thief named Felt."),
                DialogueLine("Kadomon Risch", NpcId.KADOMON, emotion = "Serious", text = "She headed west toward the Back Alley and the canal. Double-check with my daughter Plum or the apothecary to confirm which way she went!")
            ),
            onFinishWorldFlag = "clue_kadomon_felt"
        )
        "merchant_thief_clue" -> DialogueNode(
            id = "merchant_thief_clue",
            lines = listOf(
                DialogueLine("Bazaar Merchant", NpcId.MERCHANT, emotion = "Annoyed", text = "That blonde menace FELT?! She nearly knocked over my salve shelves sprinting toward the Back Alley with a sparkling royal badge! Try checking the Slums district!")
            ),
            onFinishWorldFlag = "clue_merchant_felt"
        )
        "kadomon_silver_reply" -> DialogueNode(
            id = "kadomon_silver_reply",
            lines = listOf(
                DialogueLine("Kadomon Risch", NpcId.KADOMON, emotion = "Thinking", text = "Silver hair? Yeah, saw a young girl sprinting past here earlier—Wait, no, the silver-haired one was chasing a blonde kid toward the Back Alley!")
            )
        )
        "kadomon_slums_reply" -> DialogueNode(
            id = "kadomon_slums_reply",
            lines = listOf(
                DialogueLine("Kadomon Risch", NpcId.KADOMON, emotion = "Serious", text = "Go west through the Back Alley and down across the canal bridge. Don't linger in the Slums past dusk if you value your skin.")
            )
        )
        "emilia_healed" -> DialogueNode(
            id = "emilia_healed",
            lines = listOf(
                DialogueLine("Emilia", NpcId.EMILIA, emotion = "Gentle", text = "There—warm blue water light, just like Puck taught me. All better now, Subaru!")
            )
        )
        "emilia_l3_apology_reply" -> DialogueNode(
            id = "emilia_l3_apology_reply",
            lines = listOf(
                DialogueLine("Satella", NpcId.EMILIA, emotion = "Softening", text = "...You're strange, apologizing so earnestly. Very well. Keep your distance, and don't call me that name again.")
            )
        )
        "elsa_loop2_ambush" -> DialogueNode(
            id = "elsa_loop2_ambush",
            lines = listOf(
                DialogueLine("Elsa Granhiert", NpcId.ELSA, emotion = "Sinister", text = "What a fascinating little box... Yet I'm afraid my true client didn't ask for witnesses. Farewell, brave boy."),
                DialogueLine("Old Man Rom", NpcId.ROM, emotion = "Urgent", text = "Gah—!! Run, kid!! She cut through my club like paper!!")
            ),
            onFinishTriggerDeath = "Cut down by Elsa Granhiert while protecting Felt and Rom (Loop 2)"
        )
        "thugs_shout_reply" -> DialogueNode(
            id = "thugs_shout_reply",
            lines = listOf(
                DialogueLine("Reinhard van Astrea", NpcId.REINHARD, emotion = "Calm", text = "Excuse me—are these gentlemen troubling you? Perhaps you three should find a more honorable pastime."),
                DialogueLine("Ton", NpcId.TON, emotion = "Terrified", text = "Tch—a red-haired knight?! Screw this, boys, run!!")
            ),
            onFinishCompleteQuest = "side_alley_brawl",
            onFinishWorldFlag = "reinhard_recruited",
            onFinishMemoryFlag = "met_reinhard"
        )
        "ram_banter_reply" -> DialogueNode(
            id = "ram_banter_reply",
            lines = listOf(
                DialogueLine("Ram", NpcId.RAM, emotion = "Amused", text = "Hmph. At least Barusu has spirit, I suppose. Don't die in the bushes, Barusu.")
            )
        )
        else -> null
    }

    fun buildVictoryEpilogueNode(): DialogueNode = DialogueNode(
        id = "reinhard_victory_epilogue",
        lines = listOf(
            DialogueLine("Reinhard van Astrea", NpcId.REINHARD, emotion = "Resolute", text = "That's enough, Bowel Hunter. Step away from them—Astrea Sword Technique!"),
            DialogueLine("Elsa Granhiert", NpcId.ELSA, emotion = "Shocked", text = "Ghh—a Sword Saint?! How deliciously terrifying... Next time, I will carve your insides, boy."),
            DialogueLine("Satella", NpcId.EMILIA, emotion = "Relieved", text = "Subaru!! Hold still—let me heal that cut! You saved Felt, Rom, and me... Thank you!"),
            DialogueLine("Emilia", NpcId.EMILIA, emotion = "Warm", text = "I lied earlier when I called myself 'Satella'. My real name is Emilia. Just Emilia."),
            DialogueLine("Subaru Natsuki", isSubaruSpeaking = true, emotion = "Triumphant", text = "Emilia...! We broke the death loop! Let's head east through the Forest Trail to Roswaal Manor!")
        ),
        onFinishMemoryFlag = "epilogue_completed",
        onFinishWorldFlag = "elsa_defeated",
        onFinishCompleteQuest = "main_vol1",
        onFinishUnlockCharacter = PlayableCharacterId.EMILIA
    )

    fun buildIntroTruckCutscene(): CutsceneSequence =
        com.example.game.engine.CutsceneManager.buildIntroTruckCutscene()

    fun buildNameRevealCutscene(): CutsceneSequence =
        com.example.game.engine.CutsceneManager.buildNameRevealCutscene()
}
