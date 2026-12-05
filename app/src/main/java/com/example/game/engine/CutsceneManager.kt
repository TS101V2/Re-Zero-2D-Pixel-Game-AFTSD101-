package com.example.game.engine

import com.example.game.model.ComicPanelItem
import com.example.game.model.CutsceneSequence
import com.example.game.model.CutsceneSlide
import com.example.game.model.CutsceneVisualKind
import com.example.game.model.NpcId

/**
 * Image-based cutscene & multi-panel comic sequence controller for key Re:Zero story beats.
 * Drives the canon late-night Japanese convenience store opening (everyday shopping, eerie
 * foreshadowing flashes, sudden sensory-distortion transport to Lugunica), plus alley rescue,
 * manor arrival, and Emilia's true-name reveal.
 */
class CutsceneManager {

    var activeCutscene: CutsceneSequence? = null
        private set

    fun isActive(): Boolean = activeCutscene != null

    fun start(sequence: CutsceneSequence): CutsceneSequence {
        val started = sequence.copy(slideIndex = 0)
        activeCutscene = started
        return started
    }

    fun restore(sequence: CutsceneSequence?) {
        activeCutscene = sequence
    }

    fun clear() {
        activeCutscene = null
    }

    /**
     * Advances to the next cutscene slide or panel; completes and invokes [onFinished] when done.
     */
    fun advance(onFinished: (CutsceneSequence) -> Unit): CutsceneSequence? {
        val seq = activeCutscene ?: return null
        return if (seq.slideIndex + 1 < seq.slides.size) {
            val next = seq.copy(slideIndex = seq.slideIndex + 1)
            activeCutscene = next
            next
        } else {
            activeCutscene = null
            onFinished(seq)
            null
        }
    }

    fun skip(onFinished: (CutsceneSequence) -> Unit) {
        val seq = activeCutscene ?: return
        activeCutscene = null
        onFinished(seq)
    }

    companion object {
        /** Backwards-compatible alias that now launches the canon convenience store intro. */
        fun buildIntroTruckCutscene(): CutsceneSequence = buildIntroKonbiniCutscene()

        fun buildIntroKonbiniCutscene(): CutsceneSequence = CutsceneSequence(
            id = "intro_konbini_isekai",
            slides = listOf(
                CutsceneSlide(
                    title = "EVERYDAY SHOPPING — LATE-NIGHT KONBINI",
                    speaker = "SUBARU NATSUKI",
                    caption = "Cup ramen, corn soup chips, and a cold drink... Just a quiet late-night convenience store run under buzzing fluorescent lights.",
                    visualKind = CutsceneVisualKind.KONBINI_SHOP,
                    sfxBurst = "DING-DONG",
                    isSubaru = true
                ),
                CutsceneSlide(
                    title = "EERIE FORESHADOWING — FLEETING FLASH",
                    speaker = "SUBARU NATSUKI",
                    caption = "...W-wait, what was that just now?! Cold blood, a silver-haired girl reaching through shadow, the glint of curved blades—my chest hurts... Did I imagine it?",
                    visualKind = CutsceneVisualKind.KONBINI_FORESHADOW,
                    isComicPage = true,
                    showFlashOnEnter = true,
                    sfxBurst = "THUMP...!",
                    isSubaru = true,
                    comicPanels = listOf(
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.KONBINI_SHOP,
                            sfxBurst = "FLICKER...",
                            borderHex = 0xFF7BE3FF
                        ),
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.KONBINI_FORESHADOW,
                            sfxBurst = "GLINT!!",
                            borderHex = 0xFF9C4DFF
                        ),
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.KONBINI_FORESHADOW,
                            sfxBurst = "DON'T DIE",
                            borderHex = 0xFFE0485A,
                            portraitNpc = NpcId.EMILIA
                        )
                    )
                ),
                CutsceneSlide(
                    title = "SUDDEN TRANSPORT — STEPPING OUTSIDE",
                    speaker = "SUBARU NATSUKI",
                    caption = "I grip my plastic grocery bag and step past the sliding doors... Wait—my eyes blink dry, the street noise warps, and neon night splits open into sunlight—?!",
                    visualKind = CutsceneVisualKind.KONBINI_WARP,
                    showFlashOnEnter = true,
                    sfxBurst = "WARP!!",
                    isSubaru = true
                ),
                CutsceneSlide(
                    title = "ROYAL CAPITAL OF LUGUNICA",
                    speaker = "SUBARU NATSUKI",
                    caption = "...Whoa!! No convenience store, no asphalt—cobblestone plazas, market stalls, and giant ground dragons?! I actually got summoned to another world! Let's ask around!",
                    visualKind = CutsceneVisualKind.PLAZA_ARRIVAL,
                    isSubaru = true
                )
            ),
            onFinishToast = "Welcome to Lugunica! Move with the stick and talk to Kadomon."
        )

        /** Beats 1 & 2: Subaru encounters Ton, Chin & Kan in the Back Alley and gets surrounded. */
        fun buildThugsSurroundCutscene(): CutsceneSequence = CutsceneSequence(
            id = "story_thugs_surround",
            slides = listOf(
                CutsceneSlide(
                    title = "BACK ALLEY AMBUSH — STEP 2/13",
                    speaker = "TON, CHIN & KAN",
                    caption = "Well, well... look at that strange black-and-orange getup, boys! He's totally lost in the capital. Step right inside—let's see what you've got in those pockets!",
                    visualKind = CutsceneVisualKind.THUGS_SURROUND,
                    showFlashOnEnter = true,
                    sfxBurst = "CORNERED!!",
                    isSubaru = false
                ),
                CutsceneSlide(
                    title = "SURROUNDED! — STEP 3/13",
                    speaker = "SUBARU NATSUKI",
                    caption = "Gah—three of 'em blocking both exits! Stay cool, Subaru... I'm broke in Lugunica currency, maybe I can talk my way out of this!",
                    visualKind = CutsceneVisualKind.THUGS_SURROUND,
                    sfxBurst = "GULP...",
                    isSubaru = true
                )
            ),
            onFinishWorldFlag = "story_step_2",
            onFinishChainAction = "OPEN_ALLEY_NEGOTIATE"
        )

        /** Beat 5: The three thugs overpower Subaru and leave him bruised in the alley. */
        fun buildSubaruBeatenCutscene(): CutsceneSequence = CutsceneSequence(
            id = "story_subaru_beaten",
            slides = listOf(
                CutsceneSlide(
                    title = "OVERPOWERED — STEP 5/13",
                    speaker = "SUBARU NATSUKI",
                    caption = "Ugh—!! Three against one isn't fair... My ribs feel cracked, my convenience store snacks are everywhere... Damn it, is this really how my fantasy adventure ends?!",
                    visualKind = CutsceneVisualKind.SUBARU_BEATEN,
                    showFlashOnEnter = true,
                    sfxBurst = "THUD!!",
                    isSubaru = true
                )
            ),
            onFinishWorldFlag = "story_step_5",
            onFinishChainAction = "PLAY_EMILIA_RESCUE"
        )

        /** Beat 6: Silver-haired half-elf & Puck arrive and scatter the thugs with radiant ice magic. */
        fun buildAlleyRescueCutscene(emiliaKnown: Boolean): CutsceneSequence = CutsceneSequence(
            id = "alley_spirit_rescue",
            slides = listOf(
                CutsceneSlide(
                    title = "SILVER SPIRIT ARRIVES — STEP 6/13",
                    speaker = if (emiliaKnown) "EMILIA" else "SATELLA",
                    caption = "Stop right there! Three grown men ganging up on an injured stranger—how shameful! Puck, drive them back!",
                    visualKind = CutsceneVisualKind.EMILIA_RESCUE,
                    showFlashOnEnter = true,
                    sfxBurst = "FREEZE!!",
                    portraitNpc = NpcId.EMILIA
                ),
                CutsceneSlide(
                    title = "THUGS SCATTERED! — STEP 6/13",
                    speaker = "PUCK",
                    caption = "Ice shards coming right up! Better run along, boys, before Lia gets genuinely upset!",
                    visualKind = CutsceneVisualKind.EMILIA_RESCUE,
                    sfxBurst = "SHATTER!!",
                    portraitNpc = NpcId.PUCK
                )
            ),
            onFinishWorldFlag = "story_step_6",
            onFinishChainAction = "SPAWN_EMILIA_ALLEY",
            onFinishToast = "The thugs fled! Speak to the silver-haired girl who rescued you."
        )

        /** Beat 13: Subaru & Emilia arrive outside Old Man Rom's Loot House at dusk chasing Felt. */
        fun buildLootHouseApproachCutscene(emiliaKnown: Boolean): CutsceneSequence = CutsceneSequence(
            id = "story_loot_house_approach",
            slides = listOf(
                CutsceneSlide(
                    title = "ROM'S LOOT HOUSE — STEP 13/13",
                    speaker = if (emiliaKnown) "EMILIA" else "SATELLA",
                    caption = "That's her—Felt! She's carrying my Dragon Insignia into that weathered cabin... Wait, Puck is silent, and the air around the cellar feels strangely cold.",
                    visualKind = CutsceneVisualKind.LOOT_HOUSE_APPROACH,
                    showFlashOnEnter = true,
                    sfxBurst = "CREAK...",
                    portraitNpc = NpcId.EMILIA
                ),
                CutsceneSlide(
                    title = "INTO THE SHADOWS — STEP 13/13",
                    speaker = "SUBARU NATSUKI",
                    caption = "Stay right behind me! We traced Felt all the way here—let's step inside Old Man Rom's Loot House and get your insignia back!",
                    visualKind = CutsceneVisualKind.LOOT_HOUSE_APPROACH,
                    sfxBurst = "STEP IN!",
                    isSubaru = true
                )
            ),
            onFinishWorldFlag = "loot_house_cutscene_seen",
            onFinishChainAction = "ENTER_LOOT_CELLAR"
        )

        fun buildManorArrivalCutscene(): CutsceneSequence = CutsceneSequence(
            id = "roswaal_manor_arrival",
            slides = listOf(
                CutsceneSlide(
                    title = "ROSWAAL ESTATE COURTYARD",
                    speaker = "REM & RAM",
                    caption = "Welcome to Margrave Roswaal's Domain, honored guest. Sister, observe his atrocious posture—still, Lord Roswaal expects you inside.",
                    visualKind = CutsceneVisualKind.MANOR_ARRIVAL,
                    isComicPage = true,
                    sfxBurst = "WELCOME!",
                    portraitNpc = NpcId.REM,
                    comicPanels = listOf(
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.MANOR_ARRIVAL,
                            sfxBurst = "MANOR!",
                            borderHex = 0xFFFF82B2,
                            portraitNpc = NpcId.RAM
                        ),
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.MANOR_ARRIVAL,
                            sfxBurst = "TEA?",
                            borderHex = 0xFF5FA8FF,
                            portraitNpc = NpcId.REM
                        )
                    )
                )
            ),
            onFinishToast = "Arrived at Roswaal Manor Courtyard! Speak to Rem, Ram & Beatrice."
        )

        fun buildNameRevealCutscene(): CutsceneSequence = CutsceneSequence(
            id = "emilia_name_reveal",
            slides = listOf(
                CutsceneSlide(
                    title = "TRUE NAME REVEALED",
                    speaker = "EMILIA",
                    caption = "I owe you everything, Subaru. Calling myself 'Satella' was unfair—my true name is Emilia. Let's walk together toward Roswaal Manor!",
                    visualKind = CutsceneVisualKind.NAME_REVEAL,
                    portraitNpc = NpcId.EMILIA
                )
            ),
            onFinishMemoryFlag = "emilia_name_known",
            onFinishToast = "Emilia's true name revealed! Travel east to Roswaal Manor."
        )

        // ── SECRET FATE-DEFIER EXCEPTION CUTSCENES ──────────────────────────────────────

        /** Exception Cutscene 1: Subaru defeats Ton, Chin & Kan completely solo in Loop 1 Back Alley. */
        fun buildAlleySoloMiracleCutscene(emiliaKnown: Boolean): CutsceneSequence = CutsceneSequence(
            id = "secret_alley_solo_miracle",
            slides = listOf(
                CutsceneSlide(
                    title = "FATE DEFIED — UNBROKEN IN THE ALLEY!",
                    speaker = "TON, CHIN & KAN",
                    caption = "H-hold on! This tracksuit kid just knocked Kan flat on his back?! Run for it—he's a monster!!",
                    visualKind = CutsceneVisualKind.THUGS_SURROUND,
                    isComicPage = true,
                    showFlashOnEnter = true,
                    sfxBurst = "K.O.!!",
                    isSubaru = true,
                    comicPanels = listOf(
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.THUGS_SURROUND,
                            sfxBurst = "CRACK!!",
                            borderHex = 0xFFFFC145
                        ),
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.PLAZA_ARRIVAL,
                            sfxBurst = "SCATTER!",
                            borderHex = 0xFFF57C2A
                        ),
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.EMILIA_RESCUE,
                            sfxBurst = "HUH?!",
                            borderHex = 0xFF9AD5FF,
                            portraitNpc = NpcId.EMILIA
                        )
                    )
                ),
                CutsceneSlide(
                    title = "SECRET OUTCOME — NO RESCUE NEEDED",
                    speaker = if (emiliaKnown) "EMILIA" else "SATELLA",
                    caption = "I rushed in ready to freeze them... yet you drove all three street thugs off by yourself?! Even Puck is speechless!",
                    visualKind = CutsceneVisualKind.EMILIA_RESCUE,
                    sfxBurst = "MIRACLE!",
                    portraitNpc = NpcId.EMILIA
                )
            ),
            onFinishChainAction = "OPEN_ALLEY_SOLO_DIALOGUE",
            onFinishToast = "★ FATE DEFIED! Alley King's Knuckles & Unbroken Emblem unlocked!"
        )

        /** Exception Cutscene 2: Subaru defies Loop 1's darkened Loot Cellar death and defeats Nightmare Elsa! */
        fun buildLoop1CellarMiracleCutscene(emiliaKnown: Boolean): CutsceneSequence = CutsceneSequence(
            id = "secret_loop1_cellar_miracle",
            slides = listOf(
                CutsceneSlide(
                    title = "FATE SHATTERED — NIGHT ONE MIRACLE!",
                    speaker = "ELSA GRANHIERT",
                    caption = "Impossible... The dark cellar was mine! A nameless boy read every slash of my kukri in the pitch black?! ...Magnificent. Remember my warmth until next time!",
                    visualKind = CutsceneVisualKind.LOOT_HOUSE_APPROACH,
                    isComicPage = true,
                    showFlashOnEnter = true,
                    sfxBurst = "SHATTER!!",
                    portraitNpc = NpcId.ELSA,
                    comicPanels = listOf(
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.KONBINI_FORESHADOW,
                            sfxBurst = "PARRY!!",
                            borderHex = 0xFFFFD166
                        ),
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.LOOT_HOUSE_APPROACH,
                            sfxBurst = "CRACK!",
                            borderHex = 0xFFE63946,
                            portraitNpc = NpcId.ELSA
                        ),
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.EMILIA_RESCUE,
                            sfxBurst = "ICE BLAST!",
                            borderHex = 0xFF9C4DFF,
                            portraitNpc = NpcId.PUCK
                        )
                    )
                ),
                CutsceneSlide(
                    title = "FIRST TIMELINE SAVED — DAWN BREAKS",
                    speaker = if (emiliaKnown) "EMILIA" else "SATELLA",
                    caption = "She fled through the shattered window, leaving her blade and cloak behind! Old Man Rom is still breathing—Puck, channel healing light right now!",
                    visualKind = CutsceneVisualKind.NAME_REVEAL,
                    showFlashOnEnter = true,
                    sfxBurst = "REWRITTEN!",
                    portraitNpc = NpcId.EMILIA
                )
            ),
            onFinishChainAction = "OPEN_LOOP1_ELSA_MIRACLE_DIALOGUE",
            onFinishToast = "★ NIGHT ONE MIRACLE! You shattered Loop 1's fatal destiny!"
        )

        /** Exception Cutscene 3: Subaru holds off Elsa alone in Loop 2, keeping both Rom and Felt alive! */
        fun buildLoop2AmbushSurvivalCutscene(emiliaKnown: Boolean): CutsceneSequence = CutsceneSequence(
            id = "secret_loop2_ambush_miracle",
            slides = listOf(
                CutsceneSlide(
                    title = "FATE DEFIED — GUARDIAN OF THE CELLAR!",
                    speaker = "OLD MAN ROM",
                    caption = "He stood right in front of Felt and parried the Bowel Hunter's ambush blow for blow! That kid really is crazy—and he just sent her packing!",
                    visualKind = CutsceneVisualKind.LOOT_HOUSE_APPROACH,
                    isComicPage = true,
                    showFlashOnEnter = true,
                    sfxBurst = "CLANG!!",
                    portraitNpc = NpcId.ROM,
                    comicPanels = listOf(
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.LOOT_HOUSE_APPROACH,
                            sfxBurst = "DEFLECT!",
                            borderHex = 0xFFF4A261,
                            portraitNpc = NpcId.ROM
                        ),
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.KONBINI_FORESHADOW,
                            sfxBurst = "RETREAT!",
                            borderHex = 0xFFE63946,
                            portraitNpc = NpcId.ELSA
                        ),
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.PLAZA_ARRIVAL,
                            sfxBurst = "SAFE!!",
                            borderHex = 0xFFFFD166,
                            portraitNpc = NpcId.FELT
                        )
                    )
                ),
                CutsceneSlide(
                    title = "NOT A SINGLE CASUALTY",
                    speaker = "FELT",
                    caption = "Y-you idiot! Why jump in front of a lunatic assassin for a thief like me?! ...Tch. Take the shiny badge back—and wear my scarf, big bro!",
                    visualKind = CutsceneVisualKind.EMILIA_RESCUE,
                    sfxBurst = "SAVED!",
                    portraitNpc = NpcId.FELT
                )
            ),
            onFinishChainAction = "OPEN_LOOP2_ELSA_MIRACLE_DIALOGUE",
            onFinishToast = "★ CELLAR GUARDIAN! Rom & Felt both survived Loop 2!"
        )

        /** Exception Cutscene 4: Subaru defeats Elsa on Loop 3+ without recruiting Reinhard! */
        fun buildElsaSoloNoReinhardCutscene(emiliaKnown: Boolean): CutsceneSequence = CutsceneSequence(
            id = "secret_elsa_solo_miracle",
            slides = listOf(
                CutsceneSlide(
                    title = "FATE DEFIED — BEYOND THE SWORD SAINT!",
                    speaker = "ELSA GRANHIERT",
                    caption = "Haa... haa... No Sword Saint came bursting through that door—only you! Bleeding, defiant, and grinning through every loop's terror... Until we dance again, Subaru!",
                    visualKind = CutsceneVisualKind.LOOT_HOUSE_APPROACH,
                    isComicPage = true,
                    showFlashOnEnter = true,
                    sfxBurst = "BREAK!!",
                    portraitNpc = NpcId.ELSA,
                    comicPanels = listOf(
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.KONBINI_FORESHADOW,
                            sfxBurst = "CLASH!!",
                            borderHex = 0xFF9C4DFF,
                            portraitNpc = NpcId.ELSA
                        ),
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.EMILIA_RESCUE,
                            sfxBurst = "SHATTER!",
                            borderHex = 0xFF60A5FA,
                            portraitNpc = NpcId.EMILIA
                        ),
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.PLAZA_ARRIVAL,
                            sfxBurst = "TOO LATE?!",
                            borderHex = 0xFFF4C44E,
                            portraitNpc = NpcId.REINHARD
                        )
                    )
                ),
                CutsceneSlide(
                    title = "THE SWORD SAINT ARRIVES LATE",
                    speaker = "REINHARD VAN ASTREA",
                    caption = "I hurried as fast as my legs could carry me... yet the Bowel Hunter is already gone?! Subaru, you accomplished what even seasoned knights dread—without my blade.",
                    visualKind = CutsceneVisualKind.NAME_REVEAL,
                    showFlashOnEnter = true,
                    sfxBurst = "RESPECT!",
                    portraitNpc = NpcId.REINHARD
                )
            ),
            onFinishChainAction = "OPEN_ELSA_SOLO_MIRACLE_DIALOGUE",
            onFinishToast = "★ BEYOND THE SWORD SAINT! Elsa defeated without Reinhard!"
        )

        // ── RE:ZERO VOLUME 1 CANON STORY CUTSCENES (POST-STEP 13, LOOPS 2–4 & EPILOGUE) ──

        fun buildLoop1CellarTragedyCutscene(emiliaKnown: Boolean): CutsceneSequence =
            Vol1Cutscenes.buildLoop1CellarTragedyCutscene(emiliaKnown)

        fun buildLoop2AwakeningCutscene(): CutsceneSequence =
            Vol1Cutscenes.buildLoop2AwakeningCutscene()

        fun buildLoop2BiddingWarCutscene(): CutsceneSequence =
            Vol1Cutscenes.buildLoop2BiddingWarCutscene()

        fun buildLoop3AwakeningCutscene(): CutsceneSequence =
            Vol1Cutscenes.buildLoop3AwakeningCutscene()

        fun buildLoop3SatellaTabooCutscene(emiliaKnown: Boolean): CutsceneSequence =
            Vol1Cutscenes.buildLoop3SatellaTabooCutscene(emiliaKnown)

        fun buildLoop3ChipsRealizationCutscene(): CutsceneSequence =
            Vol1Cutscenes.buildLoop3ChipsRealizationCutscene()

        fun buildLoop4AwakeningCutscene(): CutsceneSequence =
            Vol1Cutscenes.buildLoop4AwakeningCutscene()

        fun buildLoop4ReinhardAlleyCutscene(): CutsceneSequence =
            Vol1Cutscenes.buildLoop4ReinhardAlleyCutscene()

        fun buildLoop4ElsaSlumsNearMissCutscene(): CutsceneSequence =
            Vol1Cutscenes.buildLoop4ElsaSlumsNearMissCutscene()

        fun buildChapter5PuckBlockCutscene(emiliaKnown: Boolean): CutsceneSequence =
            Vol1Cutscenes.buildChapter5PuckBlockCutscene(emiliaKnown)

        fun buildReinhardSavesTheDayCutscene(emiliaKnown: Boolean): CutsceneSequence =
            Vol1Cutscenes.buildReinhardSavesTheDayCutscene(emiliaKnown)

        fun buildMoonIsWatchingEpilogueCutscene(): CutsceneSequence =
            Vol1Cutscenes.buildMoonIsWatchingEpilogueCutscene()
    }
}
