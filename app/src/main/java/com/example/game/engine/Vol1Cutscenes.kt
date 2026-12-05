package com.example.game.engine

import com.example.game.model.ComicPanelItem
import com.example.game.model.CutsceneSequence
import com.example.game.model.CutsceneSlide
import com.example.game.model.CutsceneVisualKind
import com.example.game.model.NpcId

/**
 * Multi-panel comic cutscenes covering Re:Zero Volume 1 (Loops 1–4, Reinhard's arrival,
 * Elsa's retreat, Royal Selection reveal, Emilia's true name, and the Epilogue "The Moon is Watching").
 * Reuses existing bundled high-resolution cutscene artwork with comic-panel borders, SFX bursts & portraits.
 */
object Vol1Cutscenes {

    /** End of Ch. 1 (Loop 1): Entering the darkened Loot Cellar at dusk with the white lagmite crystal. */
    fun buildLoop1CellarTragedyCutscene(emiliaKnown: Boolean): CutsceneSequence {
        val silver = if (emiliaKnown) "EMILIA" else "SATELLA"
        return CutsceneSequence(
            id = "vol1_loop1_cellar_tragedy",
            slides = listOf(
                CutsceneSlide(
                    title = "CH.1 CLIMAX — THE DARKENED CELLAR",
                    speaker = "SUBARU NATSUKI",
                    caption = "Sunset hit and Puck slipped back into his crystal. Holding $silver's glowing white lagmite ore, I step through the open cellar door alone... Wait—my sneakers are slipping in something warm and wet.",
                    visualKind = CutsceneVisualKind.LOOT_HOUSE_APPROACH,
                    isComicPage = true,
                    showFlashOnEnter = true,
                    sfxBurst = "DRIP...",
                    isSubaru = true,
                    comicPanels = listOf(
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.LOOT_HOUSE_APPROACH,
                            sfxBurst = "CREAK...",
                            borderHex = 0xFF7BE3FF
                        ),
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.KONBINI_FORESHADOW,
                            sfxBurst = "BLOOD?!",
                            borderHex = 0xFFE0485A,
                            portraitNpc = NpcId.ROM
                        ),
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.KONBINI_FORESHADOW,
                            sfxBurst = "SHING!!",
                            borderHex = 0xFF9C4DFF,
                            portraitNpc = NpcId.ELSA
                        )
                    )
                ),
                CutsceneSlide(
                    title = "VOICE IN THE DARK — ELSA",
                    speaker = "ELSA GRANHIERT",
                    caption = "A towering giant lies collapsed on the floorboards. From the shadows glides a pale smile and a curved blade: \"Oh my... another warm moth flew right in before closing time.\"",
                    visualKind = CutsceneVisualKind.KONBINI_FORESHADOW,
                    showFlashOnEnter = true,
                    sfxBurst = "GLINT!!",
                    portraitNpc = NpcId.ELSA
                )
            ),
            onFinishWorldFlag = "loop1_cellar_tragedy_seen",
            onFinishChainAction = "OPEN_LOOP1_ROM_DILEMMA"
        )
    }

    /** Ch. 2 Opening (Loop 2): "A Struggle Too Late" — noon reset at Kadomon's Abble Stand. */
    fun buildLoop2AwakeningCutscene(): CutsceneSequence = CutsceneSequence(
        id = "vol1_loop2_awakening",
        slides = listOf(
            CutsceneSlide(
                title = "CH.2 — A STRUGGLE TOO LATE (LOOP 2)",
                speaker = "KADOMON RISCH",
                caption = "\"Hey! You staring at my abbles or actually buying, kid?!\" ...Bright noon sunlight slams my eyes. My tracksuit is spotless. Zero blood. Zero slash across my belly. My convenience bag is full again.",
                visualKind = CutsceneVisualKind.PLAZA_ARRIVAL,
                showFlashOnEnter = true,
                sfxBurst = "GASP!!",
                isSubaru = true,
                portraitNpc = NpcId.KADOMON
            ),
            CutsceneSlide(
                title = "A PROMISE TO KEEP",
                speaker = "SUBARU NATSUKI",
                caption = "Wait—no, that wasn't a dream. I still remember holding her cold hand in the dark and swearing I'd save her! If time somehow started over, I'll beat her straight to Old Man Rom's Loot Cellar and buy that badge myself!",
                visualKind = CutsceneVisualKind.KONBINI_WARP,
                sfxBurst = "REWIND!",
                isSubaru = true
            )
        ),
        onFinishWorldFlag = "loop2_awakening_seen",
        onFinishToast = "Chapter 2 (Loop 2): Beat her to the Slums Loot Cellar!"
    )

    /** Ch. 2 Climax (Loop 2): Corn soup chips, flip phone appraisal, Elsa enters drinking milk & bids 20 gold! */
    fun buildLoop2BiddingWarCutscene(): CutsceneSequence = CutsceneSequence(
        id = "vol1_loop2_bidding_war",
        slides = listOf(
            CutsceneSlide(
                title = "CH.2 — THE METIA APPRAISAL",
                speaker = "OLD MAN ROM",
                caption = "Rom crunches through my entire bag of corn soup chips before peering at my silver flip phone camera. \"Hoh! A metia that freezes time as a painted portrait?! Easily worth twenty blessed gold coins!\"",
                visualKind = CutsceneVisualKind.LOOT_HOUSE_APPROACH,
                isComicPage = true,
                sfxBurst = "CLICK!!",
                portraitNpc = NpcId.ROM,
                comicPanels = listOf(
                    ComicPanelItem(
                        visualKind = CutsceneVisualKind.LOOT_HOUSE_APPROACH,
                        sfxBurst = "CRUNCH!",
                        borderHex = 0xFFF4A261,
                        portraitNpc = NpcId.ROM
                    ),
                    ComicPanelItem(
                        visualKind = CutsceneVisualKind.PLAZA_ARRIVAL,
                        sfxBurst = "20 GOLD?!",
                        borderHex = 0xFFFFD166,
                        portraitNpc = NpcId.FELT
                    ),
                    ComicPanelItem(
                        visualKind = CutsceneVisualKind.KONBINI_FORESHADOW,
                        sfxBurst = "KNOCK...",
                        borderHex = 0xFF9C4DFF,
                        portraitNpc = NpcId.ELSA
                    )
                )
            ),
            CutsceneSlide(
                title = "THE BUYER ARRIVES AT SUNSET",
                speaker = "ELSA GRANHIERT",
                caption = "As sunset stains the window, the dark-haired woman glides inside, casually ordering a glass of milk. She matches twenty blessed gold coins for Felt's Dragon Insignia—then turns her smiling eyes to me.",
                visualKind = CutsceneVisualKind.KONBINI_FORESHADOW,
                showFlashOnEnter = true,
                sfxBurst = "CHILL...",
                portraitNpc = NpcId.ELSA
            ),
            CutsceneSlide(
                title = "ONE FATAL SLIP OF THE TONGUE",
                speaker = "SUBARU NATSUKI",
                caption = "\"What do you want with the insignia?\" she asks softly. \"To return it to its rightful owner,\" I answer. Her smile blooms razor-sharp—her glass drops—and a curved kukri flashes toward my ribs!!",
                visualKind = CutsceneVisualKind.KONBINI_FORESHADOW,
                showFlashOnEnter = true,
                sfxBurst = "SLASH!!",
                isSubaru = true
            )
        ),
        onFinishWorldFlag = "loop2_bidding_seen",
        onFinishChainAction = "OPEN_LOOP2_AMBUSH_DILEMMA"
    )

    /** Ch. 3 Opening (Loop 3): "Ending and Beginning" — Subaru collapses & Kadomon splashes cold water. */
    fun buildLoop3AwakeningCutscene(): CutsceneSequence = CutsceneSequence(
        id = "vol1_loop3_awakening",
        slides = listOf(
            CutsceneSlide(
                title = "CH.3 — ENDING AND BEGINNING (LOOP 3)",
                speaker = "KADOMON RISCH",
                caption = "My knees give out straight onto the hot cobblestones! Cold water splashes across my face as Kadomon scowls overhead: \"Oi, kid! Don't pass out right in front of my fruit stand—you pale as a ghost!\"",
                visualKind = CutsceneVisualKind.PLAZA_ARRIVAL,
                showFlashOnEnter = true,
                sfxBurst = "SPLASH!!",
                isSubaru = true,
                portraitNpc = NpcId.KADOMON
            ),
            CutsceneSlide(
                title = "TWICE KILLED IN HALF A DAY",
                speaker = "SUBARU NATSUKI",
                caption = "Rom fell... Felt threw herself off the walls and fell... and Elsa pulled a hidden second blade right through my gut. Wait—there in the plaza crowd! Silver hair shining in the sun!!",
                visualKind = CutsceneVisualKind.EMILIA_RESCUE,
                sfxBurst = "THERE!!",
                isSubaru = true
            )
        ),
        onFinishWorldFlag = "loop3_awakening_seen",
        onFinishToast = "Chapter 3 (Loop 3): Speak with the silver-haired girl in the Royal Plaza."
    )

    /** Ch. 3 Plaza Incident (Loop 3): Calling her "Satella" freezes the crowd & Felt steals the badge! */
    fun buildLoop3SatellaTabooCutscene(emiliaKnown: Boolean): CutsceneSequence {
        val silver = if (emiliaKnown) "EMILIA" else "SATELLA"
        return CutsceneSequence(
            id = "vol1_loop3_satella_taboo",
            slides = listOf(
                CutsceneSlide(
                    title = "CH.3 — THE FORBIDDEN NAME",
                    speaker = "SUBARU NATSUKI",
                    caption = "I grab her shoulder shouting \"Satella!!\"—and the ENTIRE square goes dead silent. Pedestrians stumble back in cold dread. Her amethyst eyes widen with hurt and fury: \"Why... would you call me the Witch of Jealousy's name?!\"",
                    visualKind = CutsceneVisualKind.EMILIA_RESCUE,
                    isComicPage = true,
                    showFlashOnEnter = true,
                    sfxBurst = "SILENCE!!",
                    portraitNpc = NpcId.EMILIA,
                    comicPanels = listOf(
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.PLAZA_ARRIVAL,
                            sfxBurst = "GASP...",
                            borderHex = 0xFF9C4DFF,
                            isSubaru = true
                        ),
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.EMILIA_RESCUE,
                            sfxBurst = "TABOO!!",
                            borderHex = 0xFFE0485A,
                            portraitNpc = NpcId.EMILIA
                        ),
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.THUGS_SURROUND,
                            sfxBurst = "SWIPE!!",
                            borderHex = 0xFFFFD166,
                            portraitNpc = NpcId.FELT
                        )
                    )
                ),
                CutsceneSlide(
                    title = "FELT'S MID-STRIDE PICKPOCKET!",
                    speaker = silver,
                    caption = "While she's distracted by me, a blonde blur leaps off a merchant cart canopy and snatches the Dragon Insignia straight from her coat! \"FELT!!\" I yell—making her glare like we're accomplices as both bolt toward the Back Alley!",
                    visualKind = CutsceneVisualKind.PLAZA_ARRIVAL,
                    showFlashOnEnter = true,
                    sfxBurst = "WHOOSH!!",
                    portraitNpc = NpcId.FELT
                )
            ),
            onFinishWorldFlag = "loop3_taboo_cutscene_seen",
            onFinishToast = "Chase Felt into the Back Alley west of the Plaza!"
        )
    }

    /** Ch. 3 Back Alley Realization (Loop 3): Unopened corn soup chips prove time rewound -> ambush! */
    fun buildLoop3ChipsRealizationCutscene(): CutsceneSequence = CutsceneSequence(
        id = "vol1_loop3_chips_realization",
        slides = listOf(
            CutsceneSlide(
                title = "CH.3 — THE UNOPENED BAG OF CHIPS",
                speaker = "SUBARU NATSUKI",
                caption = "Ton, Chin, and Kan block the alley a THIRD time. Reaching into my bag to toss them something, my fingers freeze on my corn soup chips—completely sealed and unopened! Old Man Rom ate every single crumb of these yesterday... No. Time REALLY rewound!",
                visualKind = CutsceneVisualKind.THUGS_SURROUND,
                isComicPage = true,
                showFlashOnEnter = true,
                sfxBurst = "CRINKLE...",
                isSubaru = true,
                comicPanels = listOf(
                    ComicPanelItem(
                        visualKind = CutsceneVisualKind.KONBINI_SHOP,
                        sfxBurst = "SEALED?!",
                        borderHex = 0xFF7BE3FF
                    ),
                    ComicPanelItem(
                        visualKind = CutsceneVisualKind.KONBINI_WARP,
                        sfxBurst = "LOOPED!!",
                        borderHex = 0xFF9C4DFF,
                        isSubaru = true
                    ),
                    ComicPanelItem(
                        visualKind = CutsceneVisualKind.THUGS_SURROUND,
                        sfxBurst = "BEHIND YOU!",
                        borderHex = 0xFFE0485A
                    )
                )
            ),
            CutsceneSlide(
                title = "BLADE IN THE BACK",
                speaker = "CHIN",
                caption = "Startled by my rambling, the skinny thug pulls a jagged knife as I try shoving past! He panics when shadows move near the main street—\"Crap, the guards!\"—just as steel rushes toward my spine!",
                visualKind = CutsceneVisualKind.SUBARU_BEATEN,
                showFlashOnEnter = true,
                sfxBurst = "SHING!!",
                isSubaru = false
            )
        ),
        onFinishWorldFlag = "loop3_chips_seen",
        onFinishChainAction = "OPEN_LOOP3_ALLEY_DILEMMA"
    )

    /** Ch. 4 Opening (Loop 4): "Fourth Time's the Charm" — Tammuz 14th, naming Return by Death! */
    fun buildLoop4AwakeningCutscene(): CutsceneSequence = CutsceneSequence(
        id = "vol1_loop4_awakening",
        slides = listOf(
            CutsceneSlide(
                title = "CH.4 — FOURTH TIME'S THE CHARM (LOOP 4)",
                speaker = "SUBARU NATSUKI",
                caption = "Tammuz 14th. Noon again at Kadomon's fruit stand. Every time I die, my life resets back here—I'll call it \"Return by Death.\" And \"Satella\" was never her real name... She only gave me the Witch's name to push me away!",
                visualKind = CutsceneVisualKind.PLAZA_ARRIVAL,
                showFlashOnEnter = true,
                sfxBurst = "RESOLVED!!",
                isSubaru = true
            ),
            CutsceneSlide(
                title = "SAVE EVERY SINGLE ONE OF THEM",
                speaker = "SUBARU NATSUKI",
                caption = "No more fumbling in the dark! First, remember how those alley thugs panicked at the word \"guards\"? Next, intercept Felt before she stalls the silver-haired girl—and keep Rom, Felt, and her ALL alive tonight!",
                visualKind = CutsceneVisualKind.PLAZA_ARRIVAL,
                sfxBurst = "LET'S GO!",
                isSubaru = true
            )
        ),
        onFinishWorldFlag = "loop4_awakening_seen",
        onFinishToast = "Chapter 4 (Loop 4): Check with Kadomon or call 'GUARDS!' in the Back Alley!"
    )

    /** Ch. 4 Back Alley (Loop 4): Subaru shouts "Guards!!" and meets Sword Saint Reinhard van Astrea! */
    fun buildLoop4ReinhardAlleyCutscene(): CutsceneSequence = CutsceneSequence(
        id = "vol1_loop4_reinhard_alley",
        slides = listOf(
            CutsceneSlide(
                title = "CH.4 — \"GUARDS!! POLICE!!\"",
                speaker = "SUBARU NATSUKI",
                caption = "I take one massive breath in the Back Alley and roar: \"GUARDS!! CALL THE KNIGHTS!!\" Calm footsteps echo around the corner—and flame-red hair shines brighter than the noon sun!",
                visualKind = CutsceneVisualKind.THUGS_SURROUND,
                isComicPage = true,
                showFlashOnEnter = true,
                sfxBurst = "GUARDS!!",
                isSubaru = true,
                comicPanels = listOf(
                    ComicPanelItem(
                        visualKind = CutsceneVisualKind.THUGS_SURROUND,
                        sfxBurst = "SHUT UP!",
                        borderHex = 0xFFFF7043
                    ),
                    ComicPanelItem(
                        visualKind = CutsceneVisualKind.PLAZA_ARRIVAL,
                        sfxBurst = "STEP...",
                        borderHex = 0xFFFFD166,
                        portraitNpc = NpcId.REINHARD
                    ),
                    ComicPanelItem(
                        visualKind = CutsceneVisualKind.PLAZA_ARRIVAL,
                        sfxBurst = "RUN AWAY!",
                        borderHex = 0xFF7BE3FF
                    )
                )
            ),
            CutsceneSlide(
                title = "THE MASTER SWORDSMAN ON HIS DAY OFF",
                speaker = "REINHARD VAN ASTREA",
                caption = "With one effortless disarm, the thugs bolt in sheer terror. \"I am Reinhard van Astrea—just off duty today.\" When I mention searching for a silver-haired girl near a \"loot cellar,\" his blue eyes sharpen and he swears to remember it!",
                visualKind = CutsceneVisualKind.PLAZA_ARRIVAL,
                sfxBurst = "SWORN!",
                portraitNpc = NpcId.REINHARD
            )
        ),
        onFinishWorldFlag = "reinhard_recruited",
        onFinishMemoryFlag = "met_reinhard",
        onFinishToast = "Reinhard van Astrea will answer if called near the Slums!"
    )

    /** Ch. 4 Slums (Loop 4): Mud-smeared disguise & chilling near-miss bumping into Elsa in the dark! */
    fun buildLoop4ElsaSlumsNearMissCutscene(): CutsceneSequence = CutsceneSequence(
        id = "vol1_loop4_elsa_nearmiss",
        slides = listOf(
            CutsceneSlide(
                title = "CH.4 — SHADOW IN THE SLUMS",
                speaker = "SUBARU NATSUKI",
                caption = "I smeared mud across my bright tracksuit so the slum locals wouldn't jump me and got directions to Felt's shack. Rounding a narrow corner—THUMP! My shoulder brushes a tall woman in a flowing black coat...",
                visualKind = CutsceneVisualKind.LOOT_HOUSE_APPROACH,
                showFlashOnEnter = true,
                sfxBurst = "BUMP...",
                isSubaru = true
            ),
            CutsceneSlide(
                title = "SCENT OF FEAR AND ANGER",
                speaker = "ELSA GRANHIERT",
                caption = "My heart stops dead. ELSA! She leans in close, inhaling gently. \"Oh my... what a wonderfully intense mix of terror and rage for someone we've never met.\" She lightly flicks my forehead—and melts back into the shadows!",
                visualKind = CutsceneVisualKind.KONBINI_FORESHADOW,
                showFlashOnEnter = true,
                sfxBurst = "FLICK!",
                portraitNpc = NpcId.ELSA
            )
        ),
        onFinishWorldFlag = "loop4_elsa_nearmiss_seen",
        onFinishToast = "Close call with Elsa! Find Felt in the Slums before she stalls the silver-haired girl."
    )

    /** Ch. 5 Pre-Boss Climax: "Puck! Block!!" — Not-Satella enters early before sunset wearing Plum's red flower! */
    fun buildChapter5PuckBlockCutscene(emiliaKnown: Boolean): CutsceneSequence {
        val silver = if (emiliaKnown) "EMILIA" else "SATELLA"
        return CutsceneSequence(
            id = "vol1_ch5_puck_block",
            slides = listOf(
                CutsceneSlide(
                    title = "CH.5 — EARLY ARRIVAL BEFORE SUNSET",
                    speaker = silver,
                    caption = "Because I stopped Felt from hiring slum ruffians, the door swings open BEFORE sunset! Wearing little Plum's red flower in her silver hair, $silver steps inside—and behind her, Elsa's curved blade flashes out of the dark!!",
                    visualKind = CutsceneVisualKind.EMILIA_RESCUE,
                    isComicPage = true,
                    showFlashOnEnter = true,
                    sfxBurst = "PUCK! BLOCK!!",
                    portraitNpc = NpcId.EMILIA,
                    comicPanels = listOf(
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.EMILIA_RESCUE,
                            sfxBurst = "CLANG!!",
                            borderHex = 0xFF7BE3FF,
                            portraitNpc = NpcId.PUCK
                        ),
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.KONBINI_FORESHADOW,
                            sfxBurst = "20 ICICLES!",
                            borderHex = 0xFF9C4DFF,
                            portraitNpc = NpcId.ELSA
                        ),
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.LOOT_HOUSE_APPROACH,
                            sfxBurst = "ICE SHOE!",
                            borderHex = 0xFFE0485A
                        )
                    )
                ),
                CutsceneSlide(
                    title = "COAT SHATTERED — PUCK FADES AT DUSK",
                    speaker = "PUCK",
                    caption = "\"Nice call, kid!\" Twenty icicles force Elsa to burn her magic-warding black coat! She even slices off her own frozen shoe-sole to dodge Puck's beam—then five o'clock hits and Puck fades back into his green crystal!",
                    visualKind = CutsceneVisualKind.EMILIA_RESCUE,
                    sfxBurst = "SHATTER!",
                    portraitNpc = NpcId.PUCK
                ),
                CutsceneSlide(
                    title = "\"NOW, FELT! RUN FOR HELP!!\"",
                    speaker = "SUBARU NATSUKI",
                    caption = "Rom charges in and takes a brutal slash! I tackle Felt clear—\"Now we're even!\"—kick the wooden table upward to block Elsa's thrown knife, and grab Rom's club! \"Run to the main street, Felt! Bring Reinhard!!\"",
                    visualKind = CutsceneVisualKind.LOOT_HOUSE_APPROACH,
                    showFlashOnEnter = true,
                    sfxBurst = "CRASH!!",
                    isSubaru = true,
                    portraitNpc = NpcId.FELT
                )
            ),
            onFinishWorldFlag = "ch5_puck_block_seen",
            onFinishChainAction = "OPEN_ELSA_LOOP4_INTRO"
        )
    }

    /**
     * HERO FINALE CUTSCENE (User Sections 1 & 2):
     * Felt finds Reinhard -> Reinhard arrives at the Loot House -> confronts & battles Elsa ->
     * demonstrates overwhelming strength (rusted sword + House of Astrea's Sword) ->
     * Subaru blocks Elsa's final lunge -> Elsa runs away across the rooftops!
     */
    fun buildReinhardSavesTheDayCutscene(emiliaKnown: Boolean): CutsceneSequence {
        val silver = if (emiliaKnown) "EMILIA" else "SATELLA"
        return CutsceneSequence(
            id = "vol1_reinhard_saves_the_day",
            slides = listOf(
                CutsceneSlide(
                    title = "REINHARD ARRIVES AT THE LOOT HOUSE!",
                    speaker = "REINHARD VAN ASTREA",
                    caption = "Felt's desperate sprint pays off! With a thunderous crash, Reinhard drops straight through the doorway! Seeing Old Man Rom seriously wounded and Elsa closing in on Subaru, $silver, and Felt, he steps forward: \"That's enough!\"",
                    visualKind = CutsceneVisualKind.LOOT_HOUSE_APPROACH,
                    showFlashOnEnter = true,
                    sfxBurst = "BOOM!!",
                    portraitNpc = NpcId.REINHARD
                ),
                CutsceneSlide(
                    title = "SWORD SAINT VS. BOWEL HUNTER",
                    speaker = "REINHARD VAN ASTREA",
                    caption = "A single shockwave kick blasts Elsa across the room! His Dragon Sword Reid refuses to draw, so Reinhard lifts an old rusted two-handed sword and SNAPS Elsa's kukri blade clean off! \"She's got another blade!!\" Subaru warns!",
                    visualKind = CutsceneVisualKind.EMILIA_RESCUE,
                    isComicPage = true,
                    showFlashOnEnter = true,
                    sfxBurst = "SNAP!!",
                    portraitNpc = NpcId.REINHARD,
                    comicPanels = listOf(
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.LOOT_HOUSE_APPROACH,
                            sfxBurst = "KICK!!",
                            borderHex = 0xFFFFD166,
                            portraitNpc = NpcId.REINHARD
                        ),
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.KONBINI_FORESHADOW,
                            sfxBurst = "CRACK!!",
                            borderHex = 0xFFE0485A,
                            portraitNpc = NpcId.ELSA
                        ),
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.EMILIA_RESCUE,
                            sfxBurst = "HEAL ROM!",
                            borderHex = 0xFF7BE3FF,
                            portraitNpc = NpcId.EMILIA
                        )
                    )
                ),
                CutsceneSlide(
                    title = "THE HOUSE OF ASTREA'S SWORD!",
                    speaker = "REINHARD VAN ASTREA",
                    caption = "Reinhard holds back until $silver stabilizes Rom's wounds. On Subaru's signal, he draws in EVERY shred of ambient mana—space shimmers and bends! \"Witness the sword of House Astrea.\" One colossal blue-white flash blows the entire roof into the night sky!",
                    visualKind = CutsceneVisualKind.KONBINI_WARP,
                    showFlashOnEnter = true,
                    sfxBurst = "KABOOM!!",
                    portraitNpc = NpcId.REINHARD
                ),
                CutsceneSlide(
                    title = "FINAL LUNGE — ELSA RETREATS!",
                    speaker = "ELSA GRANHIERT",
                    caption = "Shredded yet smiling, Elsa leaps from the rubble straight for $silver's stomach—Subaru shoves her aside and blocks with Rom's oak club! As Reinhard closes in, Elsa hurls her bent kukri as a distraction and retreats across the rooftops: \"One day, I will open the stomachs of everyone here!\"",
                    visualKind = CutsceneVisualKind.KONBINI_FORESHADOW,
                    isComicPage = true,
                    showFlashOnEnter = true,
                    sfxBurst = "FLEE!!",
                    portraitNpc = NpcId.ELSA,
                    comicPanels = listOf(
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.SUBARU_BEATEN,
                            sfxBurst = "BLOCK!!",
                            borderHex = 0xFFF57C2A,
                            isSubaru = true
                        ),
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.PLAZA_ARRIVAL,
                            sfxBurst = "BACK OFF!",
                            borderHex = 0xFFFFD166,
                            portraitNpc = NpcId.REINHARD
                        ),
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.LOOT_HOUSE_APPROACH,
                            sfxBurst = "VANISHED!",
                            borderHex = 0xFF9C4DFF,
                            portraitNpc = NpcId.ELSA
                        )
                    )
                )
            ),
            onFinishWorldFlag = "reinhard_saved_loot_house",
            onFinishChainAction = "OPEN_ARC1_FINALE_DIALOGUE",
            onFinishToast = "Reinhard drove Elsa away! Speak with the survivors."
        )
    }

    /**
     * ARC 1 CONCLUSION & EPILOGUE CUTSCENE ("The Moon is Watching" — User Sections 2, 3, 4 & 5):
     * Delayed chest/stomach slash & collapse -> Emilia heals Subaru -> Insignia flashes in Felt's hand ->
     * Royal Selection introduced (Emilia & Felt candidates) -> Emilia tells Reinhard she will take care of Subaru ->
     * Reinhard takes Felt away and gazes at the moon: "This may be the last time I can look up at the moon and feel at ease..."
     */
    fun buildMoonIsWatchingEpilogueCutscene(): CutsceneSequence = CutsceneSequence(
        id = "vol1_epilogue_moon_is_watching",
        slides = listOf(
            CutsceneSlide(
                title = "THE DELAYED SLASH",
                speaker = "SUBARU NATSUKI",
                caption = "Reinhard lifts Rom's oak club—and it slides cleanly apart in two! Wait... warm crimson runs down my shirt. I look down at the slit across my chest and stomach as blood pours out, my knees buckle, and the world goes dark...",
                visualKind = CutsceneVisualKind.SUBARU_BEATEN,
                showFlashOnEnter = true,
                sfxBurst = "SLUMP...",
                isSubaru = true
            ),
            CutsceneSlide(
                title = "THE ROYAL SELECTION REVEALED",
                speaker = "REINHARD VAN ASTREA",
                caption = "Emilia mends Subaru's wound with blue water magic and forgives Felt. As Felt hands back the Dragon Insignia—FLASH!! The red jewel blazes brightly in Felt's palm! It isn't merely a personal trinket: it marks candidates for Lugunica's Royal Selection! Both Emilia and Felt are linked to the throne!",
                visualKind = CutsceneVisualKind.NAME_REVEAL,
                isComicPage = true,
                showFlashOnEnter = true,
                sfxBurst = "FLASH!!",
                portraitNpc = NpcId.REINHARD,
                comicPanels = listOf(
                    ComicPanelItem(
                        visualKind = CutsceneVisualKind.EMILIA_RESCUE,
                        sfxBurst = "HEAL...",
                        borderHex = 0xFF7BE3FF,
                        portraitNpc = NpcId.EMILIA
                    ),
                    ComicPanelItem(
                        visualKind = CutsceneVisualKind.KONBINI_WARP,
                        sfxBurst = "GLOW!!",
                        borderHex = 0xFFFF5252,
                        portraitNpc = NpcId.FELT
                    ),
                    ComicPanelItem(
                        visualKind = CutsceneVisualKind.PLAZA_ARRIVAL,
                        sfxBurst = "CANDIDATE!",
                        borderHex = 0xFFFFD166,
                        portraitNpc = NpcId.REINHARD
                    )
                )
            ),
            CutsceneSlide(
                title = "TAKING CARE OF SUBARU",
                speaker = "EMILIA",
                caption = "Reinhard gently puts the shocked Felt to sleep so he can escort her into protective custody and returns the glowing insignia to Emilia. Emilia smiles softly over the unconscious boy: \"I'll be taking care of Subaru—bringing him to Roswaal Manor.\" Reinhard bows and complies.",
                visualKind = CutsceneVisualKind.NAME_REVEAL,
                sfxBurst = "PROMISE",
                portraitNpc = NpcId.EMILIA
            ),
            CutsceneSlide(
                title = "ARC 1 CONCLUDES — THE MOON IS WATCHING",
                speaker = "REINHARD VAN ASTREA",
                caption = "Carrying Felt across the quiet capital streets, the Sword Saint pauses under the pale full moon and whispers: \"This may be the last time I can look up at the moon and feel at ease…\"  — END OF ARC I —",
                visualKind = CutsceneVisualKind.MANOR_ARRIVAL,
                showFlashOnEnter = true,
                sfxBurst = "FIN — ARC I",
                portraitNpc = NpcId.REINHARD
            )
        ),
        onFinishMemoryFlag = "emilia_name_known",
        onFinishWorldFlag = "moon_epilogue_seen",
        onFinishToast = "★ ARC I COMPLETE! Emilia joined permanently — travel east to Roswaal Manor!"
    )
}
