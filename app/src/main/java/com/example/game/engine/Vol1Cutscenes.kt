package com.example.game.engine

import com.example.game.model.AnimState
import com.example.game.model.CameraEase
import com.example.game.model.CameraTarget
import com.example.game.model.CinematicActorRef
import com.example.game.model.CinematicMode
import com.example.game.model.CinematicSequence
import com.example.game.model.CinematicStep
import com.example.game.model.Direction8
import com.example.game.model.MapId
import com.example.game.model.NpcId
import com.example.game.model.PropType

/**
 * In-engine hybrid cinematic timelines covering Re:Zero Volume 1 (Loops 1–4,
 * Reinhard's Loot House battle choreography, Elsa's rooftop retreat, Royal Selection reveal,
 * and the moonlit Arc I epilogue "The Moon is Watching").
 */
object Vol1Cutscenes {

    /** End of Ch. 1 (Loop 1): Entering the darkened Loot Cellar at dusk with the white lagmite crystal. */
    fun buildLoop1CellarTragedyCutscene(emiliaKnown: Boolean): CinematicSequence {
        val silver = if (emiliaKnown) "EMILIA" else "SATELLA"
        return CinematicSequence(
            id = "vol1_loop1_cellar_tragedy",
            title = "CH.1 CLIMAX — THE DARKENED CELLAR",
            steps = listOf(
                CinematicStep.SetMode(CinematicMode.WORLD),
                CinematicStep.SetEnvironment(hour = 21.8f),
                CinematicStep.ScreenTint(0x440D0514L),
                CinematicStep.PlaceActor(CinematicActorRef.Npc(NpcId.ROM), 318f, 224f, Direction8.S, AnimState.DEAD),
                CinematicStep.SpawnTempActor("cine_elsa", "ELSA", 232f, 184f, Direction8.SE, AnimState.IDLE),
                CinematicStep.CameraFocus(CameraTarget.Point(320f, 290f), zoom = 1.08f, durationSec = 0.5f),
                CinematicStep.MoveActor(CinematicActorRef.Player, 320f, 344f, speed = 64f, faceEnd = Direction8.N),
                CinematicStep.SetEmote(CinematicActorRef.Player, "!", 1.2f),
                CinematicStep.SetMode(CinematicMode.CHARACTER_FOCUS),
                CinematicStep.Dialogue(
                    speaker = "SUBARU NATSUKI",
                    text = "Sunset hit and Puck slipped back into his crystal. Holding $silver's glowing white lagmite ore, I step through the open cellar door alone... Wait—my sneakers are slipping in something warm and wet.",
                    isSubaru = true,
                    speakerActor = CinematicActorRef.Player,
                    focusZoom = 1.24f
                ),
                CinematicStep.Flash(0xAA9C4DFFL, durationSec = 0.25f),
                CinematicStep.MoveActor(CinematicActorRef.Temp("cine_elsa"), 294f, 240f, speed = 82f, faceEnd = Direction8.S),
                CinematicStep.TriggerCombatAction(
                    attacker = CinematicActorRef.Temp("cine_elsa"),
                    target = CinematicActorRef.Player,
                    anim = AnimState.ATTACK,
                    vfxKind = "kukri",
                    colorHex = 0xFFE63946L,
                    shakeMag = 6.0f,
                    sfxTag = "parry"
                ),
                CinematicStep.PlaySfx("parry"),
                CinematicStep.Dialogue(
                    speaker = "ELSA GRANHIERT",
                    text = "A towering giant lies collapsed on the floorboards. From the shadows glides a pale smile and a curved blade: \"Oh my... another warm moth flew right in before closing time.\"",
                    portraitNpc = NpcId.ELSA,
                    speakerActor = CinematicActorRef.Temp("cine_elsa"),
                    autoFaceTarget = CinematicActorRef.Player,
                    focusZoom = 1.32f
                ),
                CinematicStep.CameraReset(0.35f)
            ),
            onFinishWorldFlag = "loop1_cellar_tragedy_seen",
            onFinishChainAction = "OPEN_LOOP1_ROM_DILEMMA"
        )
    }

    /** Ch. 2 Opening (Loop 2): "A Struggle Too Late" — noon reset at Kadomon's Abble Stand. */
    fun buildLoop2AwakeningCutscene(): CinematicSequence = CinematicSequence(
        id = "vol1_loop2_awakening",
        title = "CH.2 — A STRUGGLE TOO LATE (LOOP 2)",
        steps = listOf(
            CinematicStep.SetMode(CinematicMode.TRANSITION),
            CinematicStep.Flash(0xFFFFFFFFL, durationSec = 0.45f),
            CinematicStep.SetEnvironment(hour = 12.0f),
            CinematicStep.PlaceActor(CinematicActorRef.Player, 1438f, 1268f, Direction8.W, AnimState.HURT),
            CinematicStep.PlaceActor(CinematicActorRef.Npc(NpcId.KADOMON), 1392f, 1272f, Direction8.E),
            CinematicStep.CameraFocus(CameraTarget.Midpoint(CinematicActorRef.Player, CinematicActorRef.Npc(NpcId.KADOMON)), zoom = 1.24f, durationSec = 0.4f),
            CinematicStep.PlaySfx("rbd"),
            CinematicStep.SetEmote(CinematicActorRef.Player, "?!", 1.3f),
            CinematicStep.PlayAnim(CinematicActorRef.Player, AnimState.IDLE, holdSec = 0.25f),
            CinematicStep.SetMode(CinematicMode.CHARACTER_FOCUS),
            CinematicStep.Dialogue(
                speaker = "KADOMON RISCH",
                text = "\"Hey! You staring at my abbles or actually buying, kid?!\" ...Bright noon sunlight slams my eyes. My tracksuit is spotless. Zero blood. Zero slash across my belly. My convenience bag is full again.",
                isSubaru = true,
                portraitNpc = NpcId.KADOMON,
                speakerActor = CinematicActorRef.Npc(NpcId.KADOMON),
                autoFaceTarget = CinematicActorRef.Player,
                focusZoom = 1.26f
            ),
            CinematicStep.PlayAnim(CinematicActorRef.Player, AnimState.GESTURE, holdSec = 0.45f),
            CinematicStep.Dialogue(
                speaker = "SUBARU NATSUKI",
                text = "Wait—no, that wasn't a dream. I still remember holding her cold hand in the dark and swearing I'd save her! If time somehow started over, I'll beat her straight to Old Man Rom's Loot Cellar and buy that badge myself!",
                isSubaru = true,
                speakerActor = CinematicActorRef.Player,
                autoFaceTarget = CinematicActorRef.Npc(NpcId.KADOMON),
                focusZoom = 1.28f
            ),
            CinematicStep.CameraReset(0.4f)
        ),
        onFinishWorldFlag = "loop2_awakening_seen",
        onFinishToast = "Chapter 2 (Loop 2): Beat her to the Slums Loot Cellar!"
    )

    /** Ch. 2 Climax (Loop 2): Corn soup chips, flip phone appraisal, Elsa enters drinking milk & bids 20 gold! */
    fun buildLoop2BiddingWarCutscene(): CinematicSequence = CinematicSequence(
        id = "vol1_loop2_bidding_war",
        title = "CH.2 — THE METIA APPRAISAL",
        steps = listOf(
            CinematicStep.SetMode(CinematicMode.CHARACTER_FOCUS),
            CinematicStep.PlaceActor(CinematicActorRef.Npc(NpcId.ROM), 320f, 198f, Direction8.S),
            CinematicStep.PlaceActor(CinematicActorRef.Npc(NpcId.FELT), 268f, 232f, Direction8.SE),
            CinematicStep.PlaceActor(CinematicActorRef.Player, 320f, 260f, Direction8.N),
            CinematicStep.Dialogue(
                speaker = "OLD MAN ROM",
                text = "Rom crunches through my entire bag of corn soup chips before peering at my silver flip phone camera. \"Hoh! A metia that freezes time as a painted portrait?! Easily worth twenty blessed gold coins!\"",
                portraitNpc = NpcId.ROM,
                speakerActor = CinematicActorRef.Npc(NpcId.ROM),
                autoFaceTarget = CinematicActorRef.Player,
                focusZoom = 1.26f
            ),
            CinematicStep.SetMode(CinematicMode.WORLD),
            CinematicStep.SetEnvironment(hour = 18.2f),
            CinematicStep.PlaySfx("ui_move"),
            CinematicStep.SpawnTempActor("cine_elsa", "ELSA", 320f, 412f, Direction8.N, AnimState.WALK),
            CinematicStep.MoveActor(CinematicActorRef.Temp("cine_elsa"), 320f, 320f, speed = 78f, faceEnd = Direction8.N),
            CinematicStep.SetMode(CinematicMode.CHARACTER_FOCUS),
            CinematicStep.Dialogue(
                speaker = "ELSA GRANHIERT",
                text = "As sunset stains the window, the dark-haired woman glides inside, casually ordering a glass of milk. She matches twenty blessed gold coins for Felt's Dragon Insignia—then turns her smiling eyes to me.",
                portraitNpc = NpcId.ELSA,
                speakerActor = CinematicActorRef.Temp("cine_elsa"),
                autoFaceTarget = CinematicActorRef.Player,
                focusZoom = 1.3f
            ),
            CinematicStep.Flash(0x99E63946L, durationSec = 0.3f),
            CinematicStep.TriggerVfx("kukri", colorHex = 0xFFE63946L, radius = 48f, lifeSec = 0.45f, actorAnchor = CinematicActorRef.Temp("cine_elsa")),
            CinematicStep.PlaySfx("parry"),
            CinematicStep.Dialogue(
                speaker = "SUBARU NATSUKI",
                text = "\"What do you want with the insignia?\" she asks softly. \"To return it to its rightful owner,\" I answer. Her smile blooms razor-sharp—her glass drops—and a curved kukri flashes toward my ribs!!",
                isSubaru = true,
                speakerActor = CinematicActorRef.Player,
                autoFaceTarget = CinematicActorRef.Temp("cine_elsa"),
                focusZoom = 1.32f
            ),
            CinematicStep.CameraReset(0.35f)
        ),
        onFinishWorldFlag = "loop2_bidding_seen",
        onFinishChainAction = "OPEN_LOOP2_AMBUSH_DILEMMA"
    )

    /** Ch. 3 Opening (Loop 3): "Ending and Beginning" — Subaru collapses & Kadomon splashes cold water. */
    fun buildLoop3AwakeningCutscene(): CinematicSequence = CinematicSequence(
        id = "vol1_loop3_awakening",
        title = "CH.3 — ENDING AND BEGINNING (LOOP 3)",
        steps = listOf(
            CinematicStep.SetMode(CinematicMode.TRANSITION),
            CinematicStep.Flash(0xFFFFFFFFL, durationSec = 0.4f),
            CinematicStep.SetEnvironment(hour = 12.2f),
            CinematicStep.PlaceActor(CinematicActorRef.Player, 1438f, 1268f, Direction8.S, AnimState.FALL),
            CinematicStep.PlaceActor(CinematicActorRef.Npc(NpcId.KADOMON), 1392f, 1272f, Direction8.E),
            CinematicStep.CameraFocus(CameraTarget.Actor(CinematicActorRef.Player), zoom = 1.28f, durationSec = 0.35f),
            CinematicStep.TriggerVfx("water", colorHex = 0xFF7BE3FFL, radius = 40f, lifeSec = 0.55f, actorAnchor = CinematicActorRef.Player),
            CinematicStep.PlaySfx("water"),
            CinematicStep.SetMode(CinematicMode.CHARACTER_FOCUS),
            CinematicStep.Dialogue(
                speaker = "KADOMON RISCH",
                text = "My knees give out straight onto the hot cobblestones! Cold water splashes across my face as Kadomon scowls overhead: \"Oi, kid! Don't pass out right in front of my fruit stand—you pale as a ghost!\"",
                isSubaru = true,
                portraitNpc = NpcId.KADOMON,
                speakerActor = CinematicActorRef.Npc(NpcId.KADOMON),
                autoFaceTarget = CinematicActorRef.Player,
                focusZoom = 1.24f
            ),
            CinematicStep.PlayAnim(CinematicActorRef.Player, AnimState.GET_UP, holdSec = 0.45f),
            CinematicStep.SetMode(CinematicMode.WORLD),
            CinematicStep.CameraMove(1584f, 1140f, durationSec = 0.85f, ease = CameraEase.EASE_IN_OUT),
            CinematicStep.CameraZoom(1.16f, durationSec = 0.4f),
            CinematicStep.SetEmote(CinematicActorRef.Player, "!!", 1.3f),
            CinematicStep.SetMode(CinematicMode.CHARACTER_FOCUS),
            CinematicStep.Dialogue(
                speaker = "SUBARU NATSUKI",
                text = "Rom fell... Felt threw herself off the walls and fell... and Elsa pulled a hidden second blade right through my gut. Wait—there in the plaza crowd! Silver hair shining in the sun!!",
                isSubaru = true,
                speakerActor = CinematicActorRef.Player,
                autoFaceTarget = CinematicActorRef.Npc(NpcId.EMILIA),
                focusZoom = 1.24f
            ),
            CinematicStep.CameraReset(0.45f)
        ),
        onFinishWorldFlag = "loop3_awakening_seen",
        onFinishToast = "Chapter 3 (Loop 3): Speak with the silver-haired girl in the Royal Plaza."
    )

    /** Ch. 3 Plaza Incident (Loop 3): Calling her "Satella" freezes the crowd & Felt steals the badge! */
    fun buildLoop3SatellaTabooCutscene(emiliaKnown: Boolean): CinematicSequence {
        val silver = if (emiliaKnown) "EMILIA" else "SATELLA"
        return CinematicSequence(
            id = "vol1_loop3_satella_taboo",
            title = "CH.3 — THE FORBIDDEN NAME",
            steps = listOf(
                CinematicStep.SetMode(CinematicMode.CHARACTER_FOCUS),
                CinematicStep.FaceActor(CinematicActorRef.Player, towardsActor = CinematicActorRef.Npc(NpcId.EMILIA)),
                CinematicStep.FaceActor(CinematicActorRef.Npc(NpcId.EMILIA), towardsActor = CinematicActorRef.Player),
                CinematicStep.Flash(0xAA9C4DFFL, durationSec = 0.35f),
                CinematicStep.ScreenTint(0x40210838L),
                CinematicStep.PlaySfx("parry"),
                CinematicStep.SetEmote(CinematicActorRef.Npc(NpcId.EMILIA), "!", 1.4f),
                CinematicStep.Dialogue(
                    speaker = "SUBARU NATSUKI",
                    text = "I grab her shoulder shouting \"Satella!!\"—and the ENTIRE square goes dead silent. Pedestrians stumble back in cold dread. Her amethyst eyes widen with hurt and fury: \"Why... would you call me the Witch of Jealousy's name?!\"",
                    portraitNpc = NpcId.EMILIA,
                    speakerActor = CinematicActorRef.Npc(NpcId.EMILIA),
                    autoFaceTarget = CinematicActorRef.Player,
                    focusZoom = 1.32f
                ),
                CinematicStep.ScreenTint(0L),
                CinematicStep.SetMode(CinematicMode.WORLD),
                CinematicStep.SpawnTempActor("cine_felt", "FELT", 1660f, 1080f, Direction8.SW, AnimState.RUN),
                CinematicStep.MoveActor(CinematicActorRef.Temp("cine_felt"), 1584f, 1136f, speed = 195f, run = true),
                CinematicStep.TriggerVfx("wind", colorHex = 0xFFFFD166L, radius = 44f, lifeSec = 0.45f, actorAnchor = CinematicActorRef.Npc(NpcId.EMILIA)),
                CinematicStep.PlaySfx("dodge"),
                CinematicStep.MoveActor(CinematicActorRef.Temp("cine_felt"), 1180f, 1136f, speed = 215f, run = true),
                CinematicStep.RemoveTempActor("cine_felt"),
                CinematicStep.SetMode(CinematicMode.CHARACTER_FOCUS),
                CinematicStep.Dialogue(
                    speaker = silver,
                    text = "While she's distracted by me, a blonde blur leaps off a merchant cart canopy and snatches the Dragon Insignia straight from her coat! \"FELT!!\" I yell—making her glare like we're accomplices as both bolt toward the Back Alley!",
                    portraitNpc = NpcId.FELT,
                    speakerActor = CinematicActorRef.Npc(NpcId.EMILIA),
                    autoFaceTarget = CinematicActorRef.Player,
                    focusZoom = 1.24f
                ),
                CinematicStep.CameraReset(0.4f)
            ),
            onFinishWorldFlag = "loop3_taboo_cutscene_seen",
            onFinishToast = "Chase Felt into the Back Alley west of the Plaza!"
        )
    }

    /** Ch. 3 Back Alley Realization (Loop 3): Unopened corn soup chips prove time rewound -> ambush! */
    fun buildLoop3ChipsRealizationCutscene(): CinematicSequence = CinematicSequence(
        id = "vol1_loop3_chips_realization",
        title = "CH.3 — THE UNOPENED BAG OF CHIPS",
        steps = listOf(
            CinematicStep.SetMode(CinematicMode.WORLD),
            CinematicStep.PlaceActor(
                CinematicActorRef.Enemy("thug_ton"), 0f, 0f, Direction8.SE,
                actorAnchor = CinematicActorRef.Player, offsetX = -52f, offsetY = -12f
            ),
            CinematicStep.PlaceActor(
                CinematicActorRef.Enemy("thug_chin"), 0f, 0f, Direction8.SW,
                actorAnchor = CinematicActorRef.Player, offsetX = 46f, offsetY = -10f
            ),
            CinematicStep.PlaceActor(
                CinematicActorRef.Enemy("thug_kan"), 0f, 0f, Direction8.NW,
                actorAnchor = CinematicActorRef.Player, offsetX = -6f, offsetY = 42f
            ),
            CinematicStep.CameraFocus(CameraTarget.Actor(CinematicActorRef.Player), zoom = 1.2f, durationSec = 0.45f),
            CinematicStep.SetEmote(CinematicActorRef.Player, "?!", 1.5f),
            CinematicStep.Flash(0x887BE3FFL, durationSec = 0.25f),
            CinematicStep.SetMode(CinematicMode.CHARACTER_FOCUS),
            CinematicStep.Dialogue(
                speaker = "SUBARU NATSUKI",
                text = "Ton, Chin, and Kan block the alley a THIRD time. Reaching into my bag to toss them something, my fingers freeze on my corn soup chips—completely sealed and unopened! Old Man Rom ate every single crumb of these yesterday... No. Time REALLY rewound!",
                isSubaru = true,
                speakerActor = CinematicActorRef.Player,
                focusZoom = 1.3f
            ),
            CinematicStep.SetMode(CinematicMode.WORLD),
            CinematicStep.TriggerCombatAction(
                attacker = CinematicActorRef.Enemy("thug_chin"),
                target = CinematicActorRef.Player,
                anim = AnimState.ATTACK,
                vfxKind = "slash",
                colorHex = 0xFFFF5252L,
                shakeMag = 6.5f,
                sfxTag = "parry"
            ),
            CinematicStep.SetMode(CinematicMode.CHARACTER_FOCUS),
            CinematicStep.Dialogue(
                speaker = "CHIN",
                text = "Startled by my rambling, the skinny thug pulls a jagged knife as I try shoving past! He panics when shadows move near the main street—\"Crap, the guards!\"—just as steel rushes toward my spine!",
                isSubaru = false,
                speakerActor = CinematicActorRef.Enemy("thug_chin"),
                autoFaceTarget = CinematicActorRef.Player,
                focusZoom = 1.26f
            ),
            CinematicStep.CameraReset(0.35f)
        ),
        onFinishWorldFlag = "loop3_chips_seen",
        onFinishChainAction = "OPEN_LOOP3_ALLEY_DILEMMA"
    )

    /** Ch. 4 Opening (Loop 4): "Fourth Time's the Charm" — Tammuz 14th, naming Return by Death! */
    fun buildLoop4AwakeningCutscene(): CinematicSequence = CinematicSequence(
        id = "vol1_loop4_awakening",
        title = "CH.4 — FOURTH TIME'S THE CHARM (LOOP 4)",
        steps = listOf(
            CinematicStep.SetMode(CinematicMode.TRANSITION),
            CinematicStep.Flash(0xFFFFFFFFL, durationSec = 0.45f),
            CinematicStep.SetEnvironment(hour = 12.0f),
            CinematicStep.PlaceActor(CinematicActorRef.Player, 1438f, 1268f, Direction8.W, AnimState.IDLE),
            CinematicStep.CameraFocus(CameraTarget.Actor(CinematicActorRef.Player), zoom = 1.24f, durationSec = 0.45f),
            CinematicStep.SetMode(CinematicMode.CHARACTER_FOCUS),
            CinematicStep.Dialogue(
                speaker = "SUBARU NATSUKI",
                text = "Tammuz 14th. Noon again at Kadomon's fruit stand. Every time I die, my life resets back here—I'll call it \"Return by Death.\" And \"Satella\" was never her real name... She only gave me the Witch's name to push me away!",
                isSubaru = true,
                speakerActor = CinematicActorRef.Player,
                focusZoom = 1.28f
            ),
            CinematicStep.PlayAnim(CinematicActorRef.Player, AnimState.GESTURE, holdSec = 0.5f),
            CinematicStep.Dialogue(
                speaker = "SUBARU NATSUKI",
                text = "No more fumbling in the dark! First, remember how those alley thugs panicked at the word \"guards\"? Next, intercept Felt before she stalls the silver-haired girl—and keep Rom, Felt, and her ALL alive tonight!",
                isSubaru = true,
                speakerActor = CinematicActorRef.Player,
                focusZoom = 1.24f
            ),
            CinematicStep.CameraReset(0.4f)
        ),
        onFinishWorldFlag = "loop4_awakening_seen",
        onFinishToast = "Chapter 4 (Loop 4): Check with Kadomon or call 'GUARDS!' in the Back Alley!"
    )

    /** Ch. 4 Back Alley (Loop 4): Subaru shouts "Guards!!" and meets Sword Saint Reinhard van Astrea! */
    fun buildLoop4ReinhardAlleyCutscene(): CinematicSequence = CinematicSequence(
        id = "vol1_loop4_reinhard_alley",
        title = "CH.4 — \"GUARDS!! POLICE!!\"",
        steps = listOf(
            CinematicStep.SetMode(CinematicMode.CHARACTER_FOCUS),
            CinematicStep.PlayAnim(CinematicActorRef.Player, AnimState.GESTURE, holdSec = 0.45f),
            CinematicStep.SetEmote(CinematicActorRef.Player, "!!", 1.2f),
            CinematicStep.Dialogue(
                speaker = "SUBARU NATSUKI",
                text = "I take one massive breath in the Back Alley and roar: \"GUARDS!! CALL THE KNIGHTS!!\" Calm footsteps echo around the corner—and flame-red hair shines brighter than the noon sun!",
                isSubaru = true,
                speakerActor = CinematicActorRef.Player,
                focusZoom = 1.24f
            ),
            CinematicStep.SetMode(CinematicMode.WORLD),
            CinematicStep.SpawnTempActor(
                "cine_reinhard", "REINHARD", 620f, 276f, Direction8.W, AnimState.WALK,
                actorAnchor = CinematicActorRef.Player, offsetX = 140f, offsetY = -8f
            ),
            CinematicStep.Parallel(
                listOf(
                    CinematicStep.MoveActor(
                        CinematicActorRef.Temp("cine_reinhard"), 452f, 276f, speed = 104f,
                        actorAnchor = CinematicActorRef.Player, offsetX = 42f, offsetY = -6f
                    ),
                    CinematicStep.CameraFocus(CameraTarget.Actor(CinematicActorRef.Player), zoom = 1.12f, durationSec = 0.75f)
                )
            ),
            CinematicStep.TriggerVfx("spark", colorHex = 0xFFFFD166L, radius = 52f, lifeSec = 0.45f, actorAnchor = CinematicActorRef.Temp("cine_reinhard")),
            CinematicStep.PlaySfx("parry"),
            CinematicStep.Parallel(
                listOf(
                    CinematicStep.MoveActor(
                        CinematicActorRef.Enemy("thug_ton"), 180f, 270f, speed = 175f, run = true,
                        actorAnchor = CinematicActorRef.Player, offsetX = -190f, offsetY = -12f
                    ),
                    CinematicStep.MoveActor(
                        CinematicActorRef.Enemy("thug_chin"), 190f, 290f, speed = 180f, run = true,
                        actorAnchor = CinematicActorRef.Player, offsetX = -180f, offsetY = 12f
                    ),
                    CinematicStep.MoveActor(
                        CinematicActorRef.Enemy("thug_kan"), 170f, 255f, speed = 170f, run = true,
                        actorAnchor = CinematicActorRef.Player, offsetX = -200f, offsetY = -22f
                    )
                )
            ),
            CinematicStep.SetMode(CinematicMode.CHARACTER_FOCUS),
            CinematicStep.Dialogue(
                speaker = "REINHARD VAN ASTREA",
                text = "With one effortless disarm, the thugs bolt in sheer terror. \"I am Reinhard van Astrea—just off duty today.\" When I mention searching for a silver-haired girl near a \"loot cellar,\" his blue eyes sharpen and he swears to remember it!",
                portraitNpc = NpcId.REINHARD,
                speakerActor = CinematicActorRef.Temp("cine_reinhard"),
                autoFaceTarget = CinematicActorRef.Player,
                focusZoom = 1.28f
            ),
            CinematicStep.CameraReset(0.4f)
        ),
        onFinishWorldFlag = "reinhard_recruited",
        onFinishMemoryFlag = "met_reinhard",
        onFinishToast = "Reinhard van Astrea will answer if called near the Slums!"
    )

    /** Ch. 4 Slums (Loop 4): Mud-smeared disguise & chilling near-miss bumping into Elsa in the dark! */
    fun buildLoop4ElsaSlumsNearMissCutscene(): CinematicSequence = CinematicSequence(
        id = "vol1_loop4_elsa_nearmiss",
        title = "CH.4 — SHADOW IN THE SLUMS",
        steps = listOf(
            CinematicStep.SetMode(CinematicMode.WORLD),
            CinematicStep.SetEnvironment(hour = 19.2f),
            CinematicStep.PlaceActor(CinematicActorRef.Player, 404f, 336f, Direction8.E),
            CinematicStep.SpawnTempActor("cine_elsa", "ELSA", 528f, 336f, Direction8.W, AnimState.WALK),
            CinematicStep.CameraFocus(CameraTarget.Actor(CinematicActorRef.Player), zoom = 1.18f, durationSec = 0.4f),
            CinematicStep.Parallel(
                listOf(
                    CinematicStep.MoveActor(CinematicActorRef.Player, 444f, 336f, speed = 82f, faceEnd = Direction8.E),
                    CinematicStep.MoveActor(CinematicActorRef.Temp("cine_elsa"), 468f, 336f, speed = 82f, faceEnd = Direction8.W)
                )
            ),
            CinematicStep.CameraShake(4.5f, 0.25f),
            CinematicStep.SetEmote(CinematicActorRef.Player, "!", 1.3f),
            CinematicStep.SetMode(CinematicMode.CHARACTER_FOCUS),
            CinematicStep.Dialogue(
                speaker = "SUBARU NATSUKI",
                text = "I smeared mud across my bright tracksuit so the slum locals wouldn't jump me and got directions to Felt's shack. Rounding a narrow corner—THUMP! My shoulder brushes a tall woman in a flowing black coat...",
                isSubaru = true,
                speakerActor = CinematicActorRef.Player,
                autoFaceTarget = CinematicActorRef.Temp("cine_elsa"),
                focusZoom = 1.28f
            ),
            CinematicStep.ScreenTint(0x38280B18L),
            CinematicStep.PlaySfx("parry"),
            CinematicStep.Dialogue(
                speaker = "ELSA GRANHIERT",
                text = "My heart stops dead. ELSA! She leans in close, inhaling gently. \"Oh my... what a wonderfully intense mix of terror and rage for someone we've never met.\" She lightly flicks my forehead—and melts back into the shadows!",
                portraitNpc = NpcId.ELSA,
                speakerActor = CinematicActorRef.Temp("cine_elsa"),
                autoFaceTarget = CinematicActorRef.Player,
                focusZoom = 1.34f
            ),
            CinematicStep.ScreenTint(0L),
            CinematicStep.MoveActor(CinematicActorRef.Temp("cine_elsa"), 680f, 336f, speed = 135f, run = true),
            CinematicStep.RemoveTempActor("cine_elsa"),
            CinematicStep.CameraReset(0.4f)
        ),
        onFinishWorldFlag = "loop4_elsa_nearmiss_seen",
        onFinishToast = "Close call with Elsa! Find Felt in the Slums before she stalls the silver-haired girl."
    )

    /** Ch. 5 Pre-Boss Climax: "Puck! Block!!" — Not-Satella enters early before sunset wearing Plum's red flower! */
    fun buildChapter5PuckBlockCutscene(emiliaKnown: Boolean): CinematicSequence {
        val silver = if (emiliaKnown) "EMILIA" else "SATELLA"
        return CinematicSequence(
            id = "vol1_ch5_puck_block",
            title = "CH.5 — EARLY ARRIVAL BEFORE SUNSET",
            steps = listOf(
                CinematicStep.SetMode(CinematicMode.WORLD),
                CinematicStep.SetEnvironment(hour = 16.8f),
                CinematicStep.SpawnTempActor("cine_emilia", "EMILIA", 320f, 402f, Direction8.N, AnimState.RUN),
                CinematicStep.SpawnTempActor("cine_puck", "PUCK", 346f, 396f, Direction8.N, AnimState.CAST, floating = true),
                CinematicStep.MoveActor(CinematicActorRef.Temp("cine_emilia"), 320f, 326f, speed = 128f, run = true),
                CinematicStep.TriggerCombatAction(
                    attacker = CinematicActorRef.Enemy("elsa_boss"),
                    target = CinematicActorRef.Temp("cine_emilia"),
                    anim = AnimState.ATTACK,
                    vfxKind = "ice",
                    colorHex = 0xFF7BE3FFL,
                    shakeMag = 6.5f,
                    sfxTag = "parry"
                ),
                CinematicStep.SetMode(CinematicMode.CHARACTER_FOCUS),
                CinematicStep.Dialogue(
                    speaker = silver,
                    text = "Because I stopped Felt from hiring slum ruffians, the door swings open BEFORE sunset! Wearing little Plum's red flower in her silver hair, $silver steps inside—and behind her, Elsa's curved blade flashes out of the dark!!",
                    portraitNpc = NpcId.EMILIA,
                    speakerActor = CinematicActorRef.Temp("cine_emilia"),
                    autoFaceTarget = CinematicActorRef.Enemy("elsa_boss"),
                    focusZoom = 1.26f
                ),
                CinematicStep.TriggerVfx("ice", colorHex = 0xFF9EEBFFL, radius = 68f, lifeSec = 0.65f, actorAnchor = CinematicActorRef.Enemy("elsa_boss")),
                CinematicStep.Flash(0x887BE3FFL, durationSec = 0.25f),
                CinematicStep.Dialogue(
                    speaker = "PUCK",
                    text = "\"Nice call, kid!\" Twenty icicles force Elsa to burn her magic-warding black coat! She even slices off her own frozen shoe-sole to dodge Puck's beam—then five o'clock hits and Puck fades back into his green crystal!",
                    portraitNpc = NpcId.PUCK,
                    speakerActor = CinematicActorRef.Temp("cine_puck"),
                    focusZoom = 1.3f
                ),
                CinematicStep.RemoveTempActor("cine_puck"),
                CinematicStep.SetEnvironment(hour = 17.5f),
                CinematicStep.TriggerVfx("spark", colorHex = 0xFFFFB74DL, radius = 42f, lifeSec = 0.45f, actorAnchor = CinematicActorRef.Npc(NpcId.FELT)),
                CinematicStep.PlayAnim(CinematicActorRef.Player, AnimState.PUSH, holdSec = 0.45f),
                CinematicStep.Dialogue(
                    speaker = "SUBARU NATSUKI",
                    text = "Rom charges in and takes a brutal slash! I tackle Felt clear—\"Now we're even!\"—kick the wooden table upward to block Elsa's thrown knife, and grab Rom's club! \"Run to the main street, Felt! Bring Reinhard!!\"",
                    isSubaru = true,
                    portraitNpc = NpcId.FELT,
                    speakerActor = CinematicActorRef.Player,
                    autoFaceTarget = CinematicActorRef.Npc(NpcId.FELT),
                    focusZoom = 1.26f
                ),
                CinematicStep.MoveActor(CinematicActorRef.Npc(NpcId.FELT), 320f, 430f, speed = 180f, run = true),
                CinematicStep.CameraReset(0.35f)
            ),
            onFinishWorldFlag = "ch5_puck_block_seen",
            onFinishChainAction = "OPEN_ELSA_LOOP4_INTRO"
        )
    }

    /**
     * HERO FINALE CUTSCENE: Live in-engine Loot House confrontation!
     * Reinhard bursts through doorway -> duels Elsa -> Emilia heals Rom ->
     * House of Astrea mana blast -> Subaru blocks Elsa's lunge -> Elsa flees!
     */
    fun buildReinhardSavesTheDayCutscene(emiliaKnown: Boolean): CinematicSequence {
        val silver = if (emiliaKnown) "EMILIA" else "SATELLA"
        return CinematicSequence(
            id = "vol1_reinhard_saves_the_day",
            title = "REINHARD ARRIVES AT THE LOOT HOUSE!",
            steps = listOf(
                CinematicStep.SetMode(CinematicMode.WORLD),
                CinematicStep.PlaceActor(CinematicActorRef.Player, 286f, 292f, Direction8.N),
                CinematicStep.PlaceActor(CinematicActorRef.Npc(NpcId.ROM), 240f, 224f, Direction8.S, AnimState.HURT),
                CinematicStep.SpawnTempActor("cine_emilia", "EMILIA", 258f, 250f, Direction8.NW, AnimState.CAST),
                CinematicStep.SpawnTempActor("cine_elsa", "ELSA", 336f, 232f, Direction8.SW, AnimState.IDLE),
                CinematicStep.SpawnTempActor("cine_reinhard", "REINHARD", 320f, 444f, Direction8.N, AnimState.RUN),
                CinematicStep.CameraFocus(CameraTarget.Point(320f, 340f), zoom = 1.06f, durationSec = 0.45f),
                CinematicStep.Flash(0xCCFFE58FL, durationSec = 0.3f),
                CinematicStep.PlaySfx("hit"),
                CinematicStep.CameraShake(9f, 0.35f),
                CinematicStep.MoveActor(CinematicActorRef.Temp("cine_reinhard"), 320f, 276f, speed = 195f, run = true),
                CinematicStep.SetMode(CinematicMode.CHARACTER_FOCUS),
                CinematicStep.Dialogue(
                    speaker = "REINHARD VAN ASTREA",
                    text = "Felt's desperate sprint pays off! With a thunderous crash, Reinhard drops straight through the doorway! Seeing Old Man Rom seriously wounded and Elsa closing in on Subaru, $silver, and Felt, he steps forward: \"That's enough!\"",
                    portraitNpc = NpcId.REINHARD,
                    speakerActor = CinematicActorRef.Temp("cine_reinhard"),
                    autoFaceTarget = CinematicActorRef.Temp("cine_elsa"),
                    focusZoom = 1.24f
                ),
                // Sword Saint vs Bowel Hunter choreography
                CinematicStep.SetMode(CinematicMode.WORLD),
                CinematicStep.TriggerCombatAction(
                    attacker = CinematicActorRef.Temp("cine_reinhard"),
                    target = CinematicActorRef.Temp("cine_elsa"),
                    anim = AnimState.KICK,
                    vfxKind = "shockwave",
                    colorHex = 0xFFFFD166L,
                    shakeMag = 8f,
                    sfxTag = "hit"
                ),
                CinematicStep.MoveActor(CinematicActorRef.Temp("cine_elsa"), 390f, 180f, speed = 220f, run = true, faceEnd = Direction8.SW),
                CinematicStep.TriggerCombatAction(
                    attacker = CinematicActorRef.Temp("cine_reinhard"),
                    target = CinematicActorRef.Temp("cine_elsa"),
                    anim = AnimState.ATTACK,
                    vfxKind = "spark",
                    colorHex = 0xFFFFFFFFL,
                    shakeMag = 7f,
                    sfxTag = "parry"
                ),
                CinematicStep.SetMode(CinematicMode.CHARACTER_FOCUS),
                CinematicStep.Dialogue(
                    speaker = "REINHARD VAN ASTREA",
                    text = "A single shockwave kick blasts Elsa across the room! His Dragon Sword Reid refuses to draw, so Reinhard lifts an old rusted two-handed sword and SNAPS Elsa's kukri blade clean off! \"She's got another blade!!\" Subaru warns!",
                    portraitNpc = NpcId.REINHARD,
                    speakerActor = CinematicActorRef.Temp("cine_reinhard"),
                    autoFaceTarget = CinematicActorRef.Temp("cine_elsa"),
                    focusZoom = 1.26f
                ),
                // House of Astrea climax blast
                CinematicStep.TriggerVfx("water", colorHex = 0xFF7BE3FFL, radius = 44f, lifeSec = 0.6f, actorAnchor = CinematicActorRef.Npc(NpcId.ROM)),
                CinematicStep.CameraZoom(0.92f, durationSec = 0.55f),
                CinematicStep.TriggerVfx("shockwave", colorHex = 0xFF7BE3FFL, radius = 92f, lifeSec = 0.65f, actorAnchor = CinematicActorRef.Temp("cine_reinhard")),
                CinematicStep.Flash(0xFFE0F7FFL, durationSec = 0.55f),
                CinematicStep.CameraShake(11f, 0.5f),
                CinematicStep.PlaySfx("magic"),
                CinematicStep.Dialogue(
                    speaker = "REINHARD VAN ASTREA",
                    text = "Reinhard holds back until $silver stabilizes Rom's wounds. On Subaru's signal, he draws in EVERY shred of ambient mana—space shimmers and bends! \"Witness the sword of House Astrea.\" One colossal blue-white flash blows the entire roof into the night sky!",
                    portraitNpc = NpcId.REINHARD,
                    speakerActor = CinematicActorRef.Temp("cine_reinhard"),
                    focusZoom = 1.22f
                ),
                // Elsa's desperate lunge blocked by Subaru -> retreat
                CinematicStep.SetMode(CinematicMode.WORLD),
                CinematicStep.MoveActor(CinematicActorRef.Temp("cine_elsa"), 292f, 256f, speed = 210f, run = true),
                CinematicStep.TriggerCombatAction(
                    attacker = CinematicActorRef.Player,
                    target = CinematicActorRef.Temp("cine_elsa"),
                    anim = AnimState.GUARD,
                    vfxKind = "spark",
                    colorHex = 0xFFF57C2AL,
                    shakeMag = 6.5f,
                    sfxTag = "parry"
                ),
                CinematicStep.SetMode(CinematicMode.CHARACTER_FOCUS),
                CinematicStep.Dialogue(
                    speaker = "ELSA GRANHIERT",
                    text = "Shredded yet smiling, Elsa leaps from the rubble straight for $silver's stomach—Subaru shoves her aside and blocks with Rom's oak club! As Reinhard closes in, Elsa hurls her bent kukri as a distraction and retreats across the rooftops: \"One day, I will open the stomachs of everyone here!\"",
                    portraitNpc = NpcId.ELSA,
                    speakerActor = CinematicActorRef.Temp("cine_elsa"),
                    autoFaceTarget = CinematicActorRef.Player,
                    focusZoom = 1.28f
                ),
                CinematicStep.MoveActor(CinematicActorRef.Temp("cine_elsa"), 480f, 120f, speed = 240f, run = true),
                CinematicStep.RemoveTempActor("cine_elsa"),
                CinematicStep.CameraReset(0.45f)
            ),
            onFinishWorldFlag = "reinhard_saved_loot_house",
            onFinishChainAction = "OPEN_ARC1_FINALE_DIALOGUE",
            onFinishToast = "Reinhard drove Elsa away! Speak with the survivors."
        )
    }

    /**
     * ARC 1 CONCLUSION & EPILOGUE CUTSCENE ("The Moon is Watching"):
     * Delayed slash -> Emilia heals Subaru -> Dragon Insignia glows for Royal Selection ->
     * Mode C transition to moonlit capital street as Reinhard gazes at the moon.
     */
    fun buildMoonIsWatchingEpilogueCutscene(): CinematicSequence = CinematicSequence(
        id = "vol1_epilogue_moon_is_watching",
        title = "ARC 1 EPILOGUE — THE MOON IS WATCHING",
        steps = listOf(
            CinematicStep.SetMode(CinematicMode.CHARACTER_FOCUS),
            CinematicStep.SpawnTempActor("cine_emilia", "EMILIA", 290f, 260f, Direction8.S),
            CinematicStep.SpawnTempActor("cine_reinhard", "REINHARD", 346f, 276f, Direction8.W),
            CinematicStep.SpawnTempActor("cine_felt", "FELT", 376f, 290f, Direction8.W),
            CinematicStep.PlayAnim(CinematicActorRef.Player, AnimState.HURT, holdSec = 0.35f, resetToIdle = false),
            CinematicStep.Flash(0xAAFF3850L, durationSec = 0.25f),
            CinematicStep.PlaySfx("hurt"),
            CinematicStep.PlayAnim(CinematicActorRef.Player, AnimState.FALL, holdSec = 0.45f, resetToIdle = false),
            CinematicStep.Dialogue(
                speaker = "SUBARU NATSUKI",
                text = "Reinhard lifts Rom's oak club—and it slides cleanly apart in two! Wait... warm crimson runs down my shirt. I look down at the slit across my chest and stomach as blood pours out, my knees buckle, and the world goes dark...",
                isSubaru = true,
                speakerActor = CinematicActorRef.Player,
                focusZoom = 1.32f
            ),
            CinematicStep.TriggerVfx("water", colorHex = 0xFF7BE3FFL, radius = 48f, lifeSec = 0.65f, actorAnchor = CinematicActorRef.Player),
            CinematicStep.PlaySfx("heal"),
            CinematicStep.SpawnTempProp("glow_insignia", PropType.INSIGNIA_RELIC, 356f, 286f, "Royal Selection Insignia"),
            CinematicStep.Flash(0xCCFF5252L, durationSec = 0.35f),
            CinematicStep.Dialogue(
                speaker = "REINHARD VAN ASTREA",
                text = "Emilia mends Subaru's wound with blue water magic and forgives Felt. As Felt hands back the Dragon Insignia—FLASH!! The red jewel blazes brightly in Felt's palm! It isn't merely a personal trinket: it marks candidates for Lugunica's Royal Selection! Both Emilia and Felt are linked to the throne!",
                portraitNpc = NpcId.REINHARD,
                speakerActor = CinematicActorRef.Temp("cine_reinhard"),
                autoFaceTarget = CinematicActorRef.Temp("cine_felt"),
                focusZoom = 1.26f
            ),
            CinematicStep.PlayAnim(CinematicActorRef.Player, AnimState.GET_UP, holdSec = 0.35f),
            CinematicStep.Dialogue(
                speaker = "EMILIA",
                text = "Reinhard gently puts the shocked Felt to sleep so he can escort her into protective custody and returns the glowing insignia to Emilia. Emilia smiles softly over the unconscious boy: \"I'll be taking care of Subaru—bringing him to Roswaal Manor.\" Reinhard bows and complies.",
                portraitNpc = NpcId.EMILIA,
                speakerActor = CinematicActorRef.Temp("cine_emilia"),
                autoFaceTarget = CinematicActorRef.Temp("cine_reinhard"),
                focusZoom = 1.28f
            ),
            // Mode C transition under the full silver moon of Lugunica
            CinematicStep.SetMode(CinematicMode.TRANSITION),
            CinematicStep.FadeToBlack(0.55f),
            CinematicStep.RemoveTempProp("glow_insignia"),
            CinematicStep.RemoveTempActor("cine_emilia"),
            CinematicStep.WarpMap(MapId.ROYAL_PLAZA, 1536f, 1184f, Direction8.S),
            CinematicStep.SetActorAlpha(CinematicActorRef.Player, 0f),
            CinematicStep.SetEnvironment(hour = 22.8f, moonlightBeam = true),
            CinematicStep.PlayMusic("menu"),
            CinematicStep.PlaceActor(CinematicActorRef.Temp("cine_reinhard"), 1480f, 1170f, Direction8.E),
            CinematicStep.PlaceActor(CinematicActorRef.Temp("cine_felt"), 1456f, 1174f, Direction8.E, AnimState.IDLE),
            CinematicStep.CameraFocus(CameraTarget.Actor(CinematicActorRef.Temp("cine_reinhard")), zoom = 1.15f, durationSec = 0.01f),
            CinematicStep.FadeFromBlack(0.6f),
            CinematicStep.Parallel(
                listOf(
                    CinematicStep.MoveActor(CinematicActorRef.Temp("cine_reinhard"), 1546f, 1170f, speed = 62f, faceEnd = Direction8.N),
                    CinematicStep.MoveActor(CinematicActorRef.Temp("cine_felt"), 1522f, 1174f, speed = 62f, faceEnd = Direction8.N),
                    CinematicStep.CameraMove(1546f, 1152f, durationSec = 1.1f)
                )
            ),
            CinematicStep.SetMode(CinematicMode.CHARACTER_FOCUS),
            CinematicStep.Dialogue(
                speaker = "REINHARD VAN ASTREA",
                text = "Carrying Felt across the quiet capital streets, the Sword Saint pauses under the pale full moon and whispers: \"This may be the last time I can look up at the moon and feel at ease…\"  — END OF ARC I —",
                portraitNpc = NpcId.REINHARD,
                speakerActor = CinematicActorRef.Temp("cine_reinhard"),
                focusZoom = 1.28f
            ),
            CinematicStep.CameraReset(0.5f)
        ),
        skipFinalSteps = listOf(
            CinematicStep.WarpMap(MapId.ROYAL_PLAZA, 1536f, 1184f, Direction8.S),
            CinematicStep.FadeFromBlack(0.01f)
        ),
        onFinishMemoryFlag = "emilia_name_known",
        onFinishWorldFlag = "moon_epilogue_seen",
        onFinishToast = "★ ARC I COMPLETE! Emilia joined permanently — travel east to Roswaal Manor!"
    )
}
