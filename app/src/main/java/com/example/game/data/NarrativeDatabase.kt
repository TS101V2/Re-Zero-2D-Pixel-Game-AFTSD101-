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

object NarrativeDatabase {

    fun emiliaLabel(memory: PersistentMemory): String =
        if ("emilia_name_known" in memory.permanentFlags || "epilogue_completed" in memory.permanentFlags) "Emilia" else "Satella"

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
                1 -> "Talk to Kadomon, then inspect the Back Alley."
                2 -> "Go to the Slums Loot Cellar and speak to Old Man Rom & Felt."
                3 -> "Speak with $silverName in the Plaza or explore the Back Alley."
                else -> "Recruit Reinhard's aid near the Back Alley, then confront Elsa at the Loot Cellar."
            }
            list.add(
                QuestState(
                    id = "main_vol1",
                    title = "Act I: The Returning World (Loop $loop)",
                    isMain = true,
                    description = mainDesc,
                    objectiveText = obj,
                    loopHint = if (loop >= 2) "Persistent Knowledge: Loot Cellar is in the Slums District." else "",
                    status = QuestStatus.ACTIVE,
                    progress = 0,
                    maxProgress = 4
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
        else -> listOf(allItems.getValue("abble_fruit"))
    }

    fun isApothecaryDrainedByFelt(shopId: String, loop: Int, timePhase: TimePhase): Boolean =
        shopId == "bazaar_apothecary" && loop == 1 &&
            (timePhase == TimePhase.AFTERNOON || timePhase == TimePhase.DUSK)

    fun shopDisplayName(shopId: String): String = when (shopId) {
        "kadomon_stand" -> "KADOMON'S ABBLE STAND"
        "bazaar_apothecary" -> "ROYAL BAZAAR APOTHECARY"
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
            NpcId.MERCHANT -> merchantDialogue()
            NpcId.GUARD -> guardDialogue(worldFlags, memory)
        }
    }

    private fun kadomonDialogue(loop: Int, worldFlags: Set<String>, memory: PersistentMemory): DialogueNode {
        val greeting = when {
            loop == 1 && "kadomon_intro" !in worldFlags ->
                "Hey, man, don't just stare off into space like that! You want an abble or what?"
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
                    text = if (loop >= 2) "(Right back in front of the fruit stand... My wounds are completely gone. Return by Death really rewound everything!)" else "Wait—you mean apple? And hold on... are those giant lizards pulling carriages?! I actually got summoned to another world!"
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

        if ("alley_rescued" !in worldFlags && loop == 1) {
            return DialogueNode(
                id = "emilia_loop1_alley",
                lines = listOf(
                    DialogueLine(speaker, NpcId.EMILIA, emotion = "Urgent", text = "Hold it right there! Give back what you took—wait, are you being cornered by those thugs?!"),
                    DialogueLine("Subaru Natsuki", isSubaruSpeaking = true, emotion = "Awed", text = "Silver hair... amethyst eyes... A silver-haired half-elf hero straight out of a fantasy!"),
                    DialogueLine(speaker, NpcId.EMILIA, emotion = "Wary", text = "If you want to know my name... it's Satella. Now stay back while Puck freezes these cobblestones!")
                ),
                onFinishWorldFlag = "alley_rescued",
                onFinishUnlockCharacter = PlayableCharacterId.EMILIA,
                onFinishStartQuest = "quest_find_badge",
                choices = listOf(
                    DialogueChoice(
                        id = "e_l1_help",
                        text = "Promise to help Satella recover her stolen Dragon Badge!",
                        nextNodeId = "emilia_l1_thanks",
                        affinityDelta = 12,
                        setWorldFlag = "emilia_companion_l1",
                        giveItemId = "emilia_light_crystal"
                    )
                )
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
        if ("reinhard_recruited" in worldFlags) {
            return DialogueNode(
                id = "reinhard_waiting",
                lines = listOf(
                    DialogueLine("Reinhard van Astrea", NpcId.REINHARD, emotion = "Noble", text = "Remember, Subaru—if you face danger in the Slums Loot Cellar, cry out or send someone toward the main street. I will be there.")
                )
            )
        }
        return DialogueNode(
            id = "reinhard_intro",
            lines = listOf(
                DialogueLine("Reinhard van Astrea", NpcId.REINHARD, emotion = "Calm", text = "You handled yourself bravely against those alley thugs, my friend. Are you alright?"),
                DialogueLine("Subaru Natsuki", isSubaruSpeaking = true, emotion = "Urgent", text = "Reinhard! Listen—you're a Royal Knight, right?! There's an assassin called the Bowel Hunter heading to the Slums Loot Cellar tonight!"),
                DialogueLine("Reinhard van Astrea", NpcId.REINHARD, emotion = "Serious", text = "Today happens to be my day off... yet I cannot ignore a citizen in peril. If someone calls for me near the Slums, I will come immediately. My word as Reinhard van Astrea.")
            ),
            onFinishWorldFlag = "reinhard_recruited",
            onFinishMemoryFlag = "met_reinhard",
            choices = listOf(
                DialogueChoice(
                    id = "reinhard_vow",
                    text = "Thank Reinhard and rush to the Loot Cellar!",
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

    private fun merchantDialogue(): DialogueNode {
        return DialogueNode(
            id = "merchant_main",
            lines = listOf(
                DialogueLine("Bazaar Merchant", NpcId.MERCHANT, emotion = "Cheerful", text = "Finest healing salves, mana crystals, and sturdy oak clubs in the Royal Capital!")
            ),
            choices = listOf(
                DialogueChoice(
                    id = "merchant_open",
                    text = "Open Apothecary Shop",
                    openShopId = "bazaar_apothecary"
                ),
                DialogueChoice(id = "merchant_bye", text = "Maybe later")
            )
        )
    }

    private fun guardDialogue(worldFlags: Set<String>, memory: PersistentMemory): DialogueNode {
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
        "emilia_l1_thanks" -> DialogueNode(
            id = "emilia_l1_thanks",
            lines = listOf(
                DialogueLine("Satella", NpcId.EMILIA, emotion = "Warm", text = "Here, take this White Lagmite Crystal. Keep it lit in dark alleys. Let's check the Slums District for the Loot Cellar!")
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
