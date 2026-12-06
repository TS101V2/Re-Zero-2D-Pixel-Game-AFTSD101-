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
import com.example.game.model.PlayableCharacterId
import com.example.game.model.PropType

/**
 * Factory registry for all Re:Zero in-engine hybrid cinematic timelines.
 * Every cutscene runs directly inside the live 2D pixel-art world (Mode A: WORLD,
 * Mode B: CHARACTER_FOCUS, Mode C: TRANSITION) — never fullscreen AI slideshows.
 */
object CutsceneManager {

    /** Backwards-compatible alias that launches the canon convenience store intro. */
    fun buildIntroTruckCutscene(): CinematicSequence = buildIntroKonbiniCutscene()

    fun buildIntroKonbiniCutscene(): CinematicSequence = CinematicSequence(
        id = "intro_konbini_isekai",
        title = "PROLOGUE — LATE-NIGHT KONBINI",
        steps = listOf(
            CinematicStep.SetMode(CinematicMode.TRANSITION),
            CinematicStep.FadeToBlack(0f),
            CinematicStep.WarpMap(MapId.KONBINI_STORE, 238f, 286f, Direction8.NE),
            CinematicStep.SpawnTempActor("konbini_clerk", "KONBINI_CASHIER", 148f, 132f, facing = Direction8.S, anim = AnimState.IDLE),
            CinematicStep.SpawnTempActor("konbini_staff", "KONBINI_STAFF", 468f, 132f, facing = Direction8.N, anim = AnimState.INTERACT),
            CinematicStep.SpawnTempActor("konbini_cust_1", "CITIZEN_HUMAN_F", 570f, 286f, facing = Direction8.W, anim = AnimState.IDLE),
            CinematicStep.SpawnTempActor("konbini_cust_2", "CITIZEN_HUMAN_M", 348f, 134f, facing = Direction8.N, anim = AnimState.IDLE),
            CinematicStep.SpawnTempActor("konbini_cust_3", "KID_THIEF", 106f, 278f, facing = Direction8.W, anim = AnimState.IDLE),
            CinematicStep.SetEnvironment(hour = 23.2f),
            CinematicStep.PlayMusic("menu"),
            CinematicStep.CameraFocus(CameraTarget.Point(384f, 250f), zoom = 0.88f, durationSec = 0.01f),
            CinematicStep.FadeFromBlack(0.55f),
            CinematicStep.SetMode(CinematicMode.WORLD),
            CinematicStep.PlaySfx("ui_confirm"),
            CinematicStep.Parallel(
                listOf(
                    CinematicStep.MoveActor(CinematicActorRef.Player, 196f, 198f, speed = 82f, faceEnd = Direction8.N),
                    CinematicStep.CameraMove(270f, 200f, durationSec = 1.0f, ease = CameraEase.EASE_IN_OUT)
                )
            ),
            CinematicStep.FaceActor(CinematicActorRef.Temp("konbini_clerk"), towardsActor = CinematicActorRef.Player),
            CinematicStep.PlayAnim(CinematicActorRef.Temp("konbini_clerk"), AnimState.GESTURE, holdSec = 0.35f),
            CinematicStep.SpawnTempProp("bought_bag", PropType.KONBINI_BAG, 186f, 162f, "Cup Ramen & Chips"),
            CinematicStep.PlaySfx("ui_confirm"),
            CinematicStep.SetMode(CinematicMode.CHARACTER_FOCUS),
            CinematicStep.Dialogue(
                speaker = "SUBARU NATSUKI",
                text = "Cup ramen, corn soup chips, and a cold drink... Just a quiet late-night convenience store run under buzzing fluorescent lights.",
                isSubaru = true,
                speakerActor = CinematicActorRef.Player,
                focusZoom = 1.24f
            ),
            CinematicStep.RemoveTempProp("bought_bag"),
            CinematicStep.SetMode(CinematicMode.WORLD),
            CinematicStep.Parallel(
                listOf(
                    CinematicStep.MoveActor(CinematicActorRef.Player, 384f, 344f, speed = 92f, faceEnd = Direction8.S),
                    CinematicStep.CameraMove(384f, 340f, durationSec = 1.0f, ease = CameraEase.EASE_IN_OUT)
                )
            ),
            CinematicStep.Parallel(
                listOf(
                    CinematicStep.MoveActor(CinematicActorRef.Player, 384f, 462f, speed = 84f, faceEnd = Direction8.S),
                    CinematicStep.CameraMove(384f, 430f, durationSec = 0.9f, ease = CameraEase.EASE_IN_OUT)
                )
            ),
            // Eerie Return-by-Death premonition flash outside the konbini automatic sliding doors
            CinematicStep.PlaySfx("parry"),
            CinematicStep.Flash(0xCC9C4DFFL, durationSec = 0.28f),
            CinematicStep.ScreenTint(0x552E0A49L),
            CinematicStep.SpawnTempActor(
                id = "konbini_shadow_emilia",
                spriteKey = "EMILIA",
                x = 384f,
                y = 522f,
                facing = Direction8.N,
                anim = AnimState.CAST,
                tintHex = 0xFFD0A6FFL,
                alpha = 0.72f
            ),
            CinematicStep.TriggerVfx("yin", colorHex = 0xFF9C4DFFL, radius = 56f, lifeSec = 0.55f, actorAnchor = CinematicActorRef.Temp("konbini_shadow_emilia")),
            CinematicStep.CameraShake(6.5f, 0.35f),
            CinematicStep.SetEmote(CinematicActorRef.Player, "?!", 1.3f),
            CinematicStep.PlayAnim(CinematicActorRef.Player, AnimState.HURT, holdSec = 0.35f),
            CinematicStep.Dialogue(
                speaker = "SUBARU NATSUKI",
                text = "...W-wait, what was that just now?! Cold blood, a silver-haired girl reaching through shadow, the glint of curved blades—my chest hurts... Did I imagine it?",
                isSubaru = true,
                speakerActor = CinematicActorRef.Player,
                focusZoom = 1.30f
            ),
            CinematicStep.RemoveTempActor("konbini_shadow_emilia"),
            CinematicStep.ScreenTint(0L),
            CinematicStep.SetMode(CinematicMode.TRANSITION),
            CinematicStep.Dialogue(
                speaker = "SUBARU NATSUKI",
                text = "I grip my plastic grocery bag and step past the sliding doors... Wait—my eyes blink dry, the street noise warps, and neon night splits open into sunlight—?!",
                isSubaru = true,
                speakerActor = CinematicActorRef.Player,
                focusZoom = 1.18f
            ),
            CinematicStep.Flash(0xFFFFFFFFL, durationSec = 0.45f),
            CinematicStep.PlaySfx("skill_unlock"),
            CinematicStep.FadeToBlack(0.45f, colorHex = 0xFFFFFFFFL),
            CinematicStep.RemoveTempActor("konbini_clerk"),
            CinematicStep.RemoveTempActor("konbini_staff"),
            CinematicStep.RemoveTempActor("konbini_cust_1"),
            CinematicStep.RemoveTempActor("konbini_cust_2"),
            CinematicStep.RemoveTempActor("konbini_cust_3"),
            CinematicStep.WarpMap(MapId.ROYAL_PLAZA, 1536f, 1184f, Direction8.S),
            CinematicStep.SetEnvironment(hour = 9.5f),
            CinematicStep.PlayMusic("plaza"),
            CinematicStep.CameraFocus(CameraTarget.Point(1490f, 1210f), zoom = 0.94f, durationSec = 0.01f),
            CinematicStep.FadeFromBlack(0.55f),
            CinematicStep.SetMode(CinematicMode.WORLD),
            CinematicStep.Parallel(
                listOf(
                    CinematicStep.CameraMove(1536f, 1184f, durationSec = 1.0f, ease = CameraEase.EASE_OUT_CUBIC),
                    CinematicStep.PlayAnim(CinematicActorRef.Player, AnimState.GESTURE, holdSec = 0.7f)
                )
            ),
            CinematicStep.SetMode(CinematicMode.CHARACTER_FOCUS),
            CinematicStep.Dialogue(
                speaker = "SUBARU NATSUKI",
                text = "...Whoa!! No convenience store, no asphalt—cobblestone plazas, market stalls, and giant ground dragons?! I actually got summoned to another world! Let's ask around!",
                isSubaru = true,
                speakerActor = CinematicActorRef.Player,
                focusZoom = 1.24f
            ),
            CinematicStep.CameraReset(0.4f)
        ),
        skipFinalSteps = listOf(
            CinematicStep.WarpMap(MapId.ROYAL_PLAZA, 1536f, 1184f, Direction8.S),
            CinematicStep.SetEnvironment(hour = 9.5f),
            CinematicStep.PlayMusic("plaza"),
            CinematicStep.ScreenTint(0L),
            CinematicStep.FadeFromBlack(0.01f)
        ),
        onFinishToast = "Welcome to Lugunica! Move with the stick and talk to Kadomon."
    )

    /** Beats 1 & 2: Subaru encounters Ton, Chin & Kan in the Back Alley and gets surrounded. */
    fun buildThugsSurroundCutscene(): CinematicSequence = CinematicSequence(
        id = "story_thugs_surround",
        title = "BACK ALLEY AMBUSH — STEP 2/13",
        steps = listOf(
            CinematicStep.SetMode(CinematicMode.WORLD),
            CinematicStep.PlaceActor(
                CinematicActorRef.Enemy("thug_ton"), 0f, 0f, Direction8.SE,
                actorAnchor = CinematicActorRef.Player, offsetX = -82f, offsetY = -18f
            ),
            CinematicStep.PlaceActor(
                CinematicActorRef.Enemy("thug_chin"), 0f, 0f, Direction8.SW,
                actorAnchor = CinematicActorRef.Player, offsetX = 76f, offsetY = -20f
            ),
            CinematicStep.PlaceActor(
                CinematicActorRef.Enemy("thug_kan"), 0f, 0f, Direction8.NW,
                actorAnchor = CinematicActorRef.Player, offsetX = -8f, offsetY = 66f
            ),
            CinematicStep.CameraFocus(CameraTarget.Actor(CinematicActorRef.Player), zoom = 1.15f, durationSec = 0.45f),
            CinematicStep.Parallel(
                listOf(
                    CinematicStep.MoveActor(
                        CinematicActorRef.Enemy("thug_ton"), 0f, 0f, speed = 82f,
                        actorAnchor = CinematicActorRef.Player, offsetX = -46f, offsetY = -10f
                    ),
                    CinematicStep.MoveActor(
                        CinematicActorRef.Enemy("thug_chin"), 0f, 0f, speed = 82f,
                        actorAnchor = CinematicActorRef.Player, offsetX = 46f, offsetY = -10f
                    ),
                    CinematicStep.MoveActor(
                        CinematicActorRef.Enemy("thug_kan"), 0f, 0f, speed = 80f,
                        actorAnchor = CinematicActorRef.Player, offsetX = -8f, offsetY = 38f
                    )
                )
            ),
            CinematicStep.SetEmote(CinematicActorRef.Player, "!", 1.2f),
            CinematicStep.PlaySfx("parry"),
            CinematicStep.SetMode(CinematicMode.CHARACTER_FOCUS),
            CinematicStep.Dialogue(
                speaker = "TON, CHIN & KAN",
                text = "Well, well... look at that strange black-and-orange getup, boys! He's totally lost in the capital. Step right inside—let's see what you've got in those pockets!",
                speakerActor = CinematicActorRef.Enemy("thug_ton"),
                autoFaceTarget = CinematicActorRef.Player,
                focusZoom = 1.24f
            ),
            CinematicStep.SetEmote(CinematicActorRef.Player, "?!", 1.2f),
            CinematicStep.Dialogue(
                speaker = "SUBARU NATSUKI",
                text = "Gah—three of 'em blocking both exits! Stay cool, Subaru... I'm broke in Lugunica currency, maybe I can talk my way out of this!",
                isSubaru = true,
                speakerActor = CinematicActorRef.Player,
                autoFaceTarget = CinematicActorRef.Enemy("thug_ton"),
                focusZoom = 1.28f
            ),
            CinematicStep.CameraReset(0.35f)
        ),
        onFinishWorldFlag = "story_step_2",
        onFinishChainAction = "OPEN_ALLEY_NEGOTIATE"
    )

    /** Beat 5: The three thugs overpower Subaru and leave him bruised in the alley. */
    fun buildSubaruBeatenCutscene(): CinematicSequence = CinematicSequence(
        id = "story_subaru_beaten",
        title = "OVERPOWERED — STEP 5/13",
        steps = listOf(
            CinematicStep.SetMode(CinematicMode.WORLD),
            CinematicStep.CameraFocus(CameraTarget.Actor(CinematicActorRef.Player), zoom = 1.26f, durationSec = 0.35f),
            CinematicStep.TriggerCombatAction(
                attacker = CinematicActorRef.Enemy("thug_kan"),
                target = CinematicActorRef.Player,
                anim = AnimState.ATTACK,
                vfxKind = "spark",
                colorHex = 0xFFFF5252L,
                shakeMag = 7.5f,
                sfxTag = "hurt",
                targetReaction = AnimState.FALL
            ),
            CinematicStep.SpawnTempProp(
                "beaten_konbini_bag", PropType.KONBINI_BAG, 404f, 304f, "Scattered Snacks",
                actorAnchor = CinematicActorRef.Player, offsetX = 22f, offsetY = 10f
            ),
            CinematicStep.Wait(0.35f),
            CinematicStep.SetMode(CinematicMode.CHARACTER_FOCUS),
            CinematicStep.Dialogue(
                speaker = "SUBARU NATSUKI",
                text = "Ugh—!! Three against one isn't fair... My ribs feel cracked, my convenience store snacks are everywhere... Damn it, is this really how my fantasy adventure ends?!",
                isSubaru = true,
                speakerActor = CinematicActorRef.Player,
                focusZoom = 1.32f
            ),
            CinematicStep.SetMode(CinematicMode.TRANSITION),
            CinematicStep.FadeToBlack(0.35f)
        ),
        onFinishWorldFlag = "story_step_5",
        onFinishChainAction = "PLAY_EMILIA_RESCUE"
    )

    /** Beat 6: Silver-haired half-elf & Puck arrive and scatter the thugs with radiant ice magic. */
    fun buildAlleyRescueCutscene(emiliaKnown: Boolean): CinematicSequence {
        val silver = if (emiliaKnown) "EMILIA" else "SATELLA"
        return CinematicSequence(
            id = "alley_spirit_rescue",
            title = "SILVER SPIRIT ARRIVES — STEP 6/13",
            steps = listOf(
                CinematicStep.SetMode(CinematicMode.TRANSITION),
                CinematicStep.Flash(0xBB7BE3FFL, durationSec = 0.35f),
                CinematicStep.PlaySfx("magic"),
                CinematicStep.SpawnTempActor(
                    "cine_emilia", "EMILIA", 352f, 244f, Direction8.SE, AnimState.CAST,
                    actorAnchor = CinematicActorRef.Player, offsetX = -84f, offsetY = -30f
                ),
                CinematicStep.SpawnTempActor(
                    "cine_puck", "PUCK", 332f, 224f, Direction8.SE, AnimState.IDLE, floating = true,
                    actorAnchor = CinematicActorRef.Player, offsetX = -104f, offsetY = -46f
                ),
                CinematicStep.CameraFocus(CameraTarget.Actor(CinematicActorRef.Player), zoom = 1.18f, durationSec = 0.01f),
                CinematicStep.FadeFromBlack(0.35f),
                CinematicStep.MoveActor(
                    CinematicActorRef.Temp("cine_emilia"), 382f, 272f, speed = 104f, run = true,
                    actorAnchor = CinematicActorRef.Player, offsetX = -38f, offsetY = -12f
                ),
                CinematicStep.SetMode(CinematicMode.CHARACTER_FOCUS),
                CinematicStep.Dialogue(
                    speaker = silver,
                    text = "Stop right there! Three grown men ganging up on an injured stranger—how shameful! Puck, drive them back!",
                    portraitNpc = NpcId.EMILIA,
                    speakerActor = CinematicActorRef.Temp("cine_emilia"),
                    autoFaceTarget = CinematicActorRef.Enemy("thug_ton"),
                    focusZoom = 1.28f
                ),
                CinematicStep.TriggerVfx("ice", colorHex = 0xFF7BE3FFL, radius = 64f, lifeSec = 0.6f, actorAnchor = CinematicActorRef.Temp("cine_puck")),
                CinematicStep.PlaySfx("heal"),
                CinematicStep.CameraShake(5.5f, 0.3f),
                CinematicStep.Dialogue(
                    speaker = "PUCK",
                    text = "Ice shards coming right up! Better run along, boys, before Lia gets genuinely upset!",
                    portraitNpc = NpcId.PUCK,
                    speakerActor = CinematicActorRef.Temp("cine_puck"),
                    autoFaceTarget = CinematicActorRef.Enemy("thug_kan"),
                    focusZoom = 1.32f
                ),
                CinematicStep.SetMode(CinematicMode.WORLD),
                CinematicStep.Parallel(
                    listOf(
                        CinematicStep.MoveActor(
                            CinematicActorRef.Enemy("thug_ton"), 680f, 270f, speed = 165f, run = true,
                            actorAnchor = CinematicActorRef.Player, offsetX = 185f, offsetY = -14f
                        ),
                        CinematicStep.MoveActor(
                            CinematicActorRef.Enemy("thug_chin"), 690f, 290f, speed = 170f, run = true,
                            actorAnchor = CinematicActorRef.Player, offsetX = 195f, offsetY = 10f
                        ),
                        CinematicStep.MoveActor(
                            CinematicActorRef.Enemy("thug_kan"), 700f, 260f, speed = 160f, run = true,
                            actorAnchor = CinematicActorRef.Player, offsetX = 205f, offsetY = -20f
                        )
                    )
                ),
                CinematicStep.PlayAnim(CinematicActorRef.Player, AnimState.GET_UP, holdSec = 0.4f),
                CinematicStep.FaceActor(CinematicActorRef.Temp("cine_emilia"), towardsActor = CinematicActorRef.Player),
                CinematicStep.CameraReset(0.4f)
            ),
            onFinishWorldFlag = "story_step_6",
            onFinishChainAction = "SPAWN_EMILIA_ALLEY",
            onFinishToast = "The thugs fled! Speak to the silver-haired girl who rescued you."
        )
    }

    /** Beat 13: Subaru & Emilia arrive outside Old Man Rom's Loot House at dusk chasing Felt. */
    fun buildLootHouseApproachCutscene(emiliaKnown: Boolean): CinematicSequence {
        val silver = if (emiliaKnown) "EMILIA" else "SATELLA"
        return CinematicSequence(
            id = "story_loot_house_approach",
            title = "ROM'S LOOT HOUSE — STEP 13/13",
            steps = listOf(
                CinematicStep.SetMode(CinematicMode.WORLD),
                CinematicStep.SetEnvironment(hour = 17.8f),
                CinematicStep.SpawnTempActor("cine_emilia", "EMILIA", 512f, 444f, Direction8.N),
                CinematicStep.SpawnTempActor("cine_felt", "FELT", 544f, 412f, Direction8.N, AnimState.RUN),
                CinematicStep.CameraFocus(CameraTarget.Point(536f, 418f), zoom = 1.12f, durationSec = 0.5f),
                CinematicStep.MoveActor(CinematicActorRef.Temp("cine_felt"), 544f, 384f, speed = 140f, run = true),
                CinematicStep.RemoveTempActor("cine_felt"),
                CinematicStep.SetEmote(CinematicActorRef.Temp("cine_emilia"), "!", 1.2f),
                CinematicStep.SetMode(CinematicMode.CHARACTER_FOCUS),
                CinematicStep.Dialogue(
                    speaker = silver,
                    text = "That's her—Felt! She's carrying my Dragon Insignia into that weathered cabin... Wait, Puck is silent, and the air around the cellar feels strangely cold.",
                    portraitNpc = NpcId.EMILIA,
                    speakerActor = CinematicActorRef.Temp("cine_emilia"),
                    autoFaceTarget = CinematicActorRef.Player,
                    focusZoom = 1.26f
                ),
                CinematicStep.Dialogue(
                    speaker = "SUBARU NATSUKI",
                    text = "Stay right behind me! We traced Felt all the way here—let's step inside Old Man Rom's Loot House and get your insignia back!",
                    isSubaru = true,
                    speakerActor = CinematicActorRef.Player,
                    autoFaceTarget = CinematicActorRef.Temp("cine_emilia"),
                    focusZoom = 1.24f
                ),
                CinematicStep.SetMode(CinematicMode.TRANSITION),
                CinematicStep.FadeToBlack(0.4f)
            ),
            onFinishWorldFlag = "loot_house_cutscene_seen",
            onFinishChainAction = "ENTER_LOOT_CELLAR"
        )
    }

    fun buildManorArrivalCutscene(): CinematicSequence = CinematicSequence(
        id = "roswaal_manor_arrival",
        title = "ROSWAAL ESTATE COURTYARD",
        steps = listOf(
            CinematicStep.SetMode(CinematicMode.TRANSITION),
            CinematicStep.FadeToBlack(0f),
            CinematicStep.PlaceActor(CinematicActorRef.Npc(NpcId.REM), 372f, 340f, Direction8.S),
            CinematicStep.PlaceActor(CinematicActorRef.Npc(NpcId.RAM), 548f, 340f, Direction8.SW),
            CinematicStep.CameraFocus(CameraTarget.Point(480f, 310f), zoom = 0.96f, durationSec = 0.01f),
            CinematicStep.FadeFromBlack(0.45f),
            CinematicStep.SetMode(CinematicMode.WORLD),
            CinematicStep.CameraFocus(CameraTarget.Point(480f, 310f), zoom = 0.96f, durationSec = 0.7f),
            CinematicStep.Parallel(
                listOf(
                    CinematicStep.MoveActor(CinematicActorRef.Npc(NpcId.REM), 444f, 354f, speed = 78f),
                    CinematicStep.MoveActor(CinematicActorRef.Npc(NpcId.RAM), 512f, 354f, speed = 78f)
                )
            ),
            CinematicStep.SetMode(CinematicMode.CHARACTER_FOCUS),
            CinematicStep.Dialogue(
                speaker = "REM & RAM",
                text = "Welcome to Margrave Roswaal's Domain, honored guest. Sister, observe his atrocious posture—still, Lord Roswaal expects you inside.",
                portraitNpc = NpcId.REM,
                speakerActor = CinematicActorRef.Npc(NpcId.REM),
                autoFaceTarget = CinematicActorRef.Player,
                focusZoom = 1.26f
            ),
            CinematicStep.CameraReset(0.45f)
        ),
        onFinishToast = "Arrived at Roswaal Manor Courtyard! Speak to Rem, Ram & Beatrice."
    )

    fun buildNameRevealCutscene(): CinematicSequence = CinematicSequence(
        id = "emilia_name_reveal",
        title = "TRUE NAME REVEALED",
        steps = listOf(
            CinematicStep.SetMode(CinematicMode.CHARACTER_FOCUS),
            CinematicStep.FaceActor(CinematicActorRef.Npc(NpcId.EMILIA), towardsActor = CinematicActorRef.Player),
            CinematicStep.FaceActor(CinematicActorRef.Player, towardsActor = CinematicActorRef.Npc(NpcId.EMILIA)),
            CinematicStep.TriggerVfx("ring", colorHex = 0xFF7BE3FFL, radius = 48f, lifeSec = 0.75f, actorAnchor = CinematicActorRef.Npc(NpcId.EMILIA)),
            CinematicStep.PlaySfx("heal"),
            CinematicStep.Dialogue(
                speaker = "EMILIA",
                text = "I owe you everything, Subaru. Calling myself 'Satella' was unfair—my true name is Emilia. Let's walk together toward Roswaal Manor!",
                portraitNpc = NpcId.EMILIA,
                speakerActor = CinematicActorRef.Npc(NpcId.EMILIA),
                autoFaceTarget = CinematicActorRef.Player,
                focusZoom = 1.32f
            ),
            CinematicStep.CameraReset(0.4f)
        ),
        onFinishMemoryFlag = "emilia_name_known",
        onFinishToast = "Emilia's true name revealed! Travel east to Roswaal Manor."
    )

    // ── SECRET FATE-DEFIER EXCEPTION CUTSCENES ──────────────────────────────────────

    /** Exception Cutscene 1: Subaru defeats Ton, Chin & Kan completely solo in Loop 1 Back Alley. */
    fun buildAlleySoloMiracleCutscene(emiliaKnown: Boolean): CinematicSequence {
        val silver = if (emiliaKnown) "EMILIA" else "SATELLA"
        return CinematicSequence(
            id = "secret_alley_solo_miracle",
            title = "FATE DEFIED — UNBROKEN IN THE ALLEY!",
            steps = listOf(
                CinematicStep.SetMode(CinematicMode.WORLD),
                CinematicStep.CameraFocus(CameraTarget.Actor(CinematicActorRef.Player), zoom = 1.22f, durationSec = 0.35f),
                CinematicStep.TriggerCombatAction(
                    attacker = CinematicActorRef.Player,
                    target = CinematicActorRef.Enemy("thug_kan"),
                    anim = AnimState.KICK,
                    vfxKind = "shockwave",
                    colorHex = 0xFFFFC145L,
                    shakeMag = 6.5f,
                    sfxTag = "hit"
                ),
                CinematicStep.Dialogue(
                    speaker = "TON, CHIN & KAN",
                    text = "H-hold on! This tracksuit kid just knocked Kan flat on his back?! Run for it—he's a monster!!",
                    isSubaru = false,
                    speakerActor = CinematicActorRef.Enemy("thug_ton"),
                    autoFaceTarget = CinematicActorRef.Player,
                    focusZoom = 1.2f
                ),
                CinematicStep.Parallel(
                    listOf(
                        CinematicStep.MoveActor(
                            CinematicActorRef.Enemy("thug_ton"), 680f, 270f, speed = 175f, run = true,
                            actorAnchor = CinematicActorRef.Player, offsetX = 185f, offsetY = -14f
                        ),
                        CinematicStep.MoveActor(
                            CinematicActorRef.Enemy("thug_chin"), 690f, 290f, speed = 175f, run = true,
                            actorAnchor = CinematicActorRef.Player, offsetX = 195f, offsetY = 10f
                        )
                    )
                ),
                CinematicStep.SpawnTempActor(
                    "cine_emilia", "EMILIA", 336f, 260f, Direction8.E, AnimState.RUN,
                    actorAnchor = CinematicActorRef.Player, offsetX = -76f, offsetY = -18f
                ),
                CinematicStep.SpawnTempActor(
                    "cine_puck", "PUCK", 316f, 240f, Direction8.E, AnimState.IDLE, floating = true,
                    actorAnchor = CinematicActorRef.Player, offsetX = -96f, offsetY = -36f
                ),
                CinematicStep.MoveActor(
                    CinematicActorRef.Temp("cine_emilia"), 380f, 276f, speed = 110f, run = true,
                    actorAnchor = CinematicActorRef.Player, offsetX = -38f, offsetY = -8f
                ),
                CinematicStep.SetEmote(CinematicActorRef.Temp("cine_emilia"), "?!", 1.3f),
                CinematicStep.SetMode(CinematicMode.CHARACTER_FOCUS),
                CinematicStep.Dialogue(
                    speaker = silver,
                    text = "I rushed in ready to freeze them... yet you drove all three street thugs off by yourself?! Even Puck is speechless!",
                    portraitNpc = NpcId.EMILIA,
                    speakerActor = CinematicActorRef.Temp("cine_emilia"),
                    autoFaceTarget = CinematicActorRef.Player,
                    focusZoom = 1.28f
                ),
                CinematicStep.CameraReset(0.4f)
            ),
            onFinishChainAction = "OPEN_ALLEY_SOLO_DIALOGUE",
            onFinishToast = "★ FATE DEFIED! Alley King's Knuckles & Unbroken Emblem unlocked!"
        )
    }

    /** Exception Cutscene 2: Subaru defies Loop 1's darkened Loot Cellar death and defeats Nightmare Elsa! */
    fun buildLoop1CellarMiracleCutscene(emiliaKnown: Boolean): CinematicSequence {
        val silver = if (emiliaKnown) "EMILIA" else "SATELLA"
        return CinematicSequence(
            id = "secret_loop1_cellar_miracle",
            title = "FATE SHATTERED — NIGHT ONE MIRACLE!",
            steps = listOf(
                CinematicStep.SetMode(CinematicMode.WORLD),
                CinematicStep.Flash(0xCCFFD166L, durationSec = 0.35f),
                CinematicStep.TriggerCombatAction(
                    attacker = CinematicActorRef.Player,
                    target = CinematicActorRef.Enemy("elsa_boss"),
                    anim = AnimState.ATTACK,
                    vfxKind = "spark",
                    colorHex = 0xFFFFD166L,
                    shakeMag = 7f,
                    sfxTag = "parry"
                ),
                CinematicStep.SetMode(CinematicMode.CHARACTER_FOCUS),
                CinematicStep.Dialogue(
                    speaker = "ELSA GRANHIERT",
                    text = "Impossible... The dark cellar was mine! A nameless boy read every slash of my kukri in the pitch black?! ...Magnificent. Remember my warmth until next time!",
                    portraitNpc = NpcId.ELSA,
                    speakerActor = CinematicActorRef.Enemy("elsa_boss"),
                    autoFaceTarget = CinematicActorRef.Player,
                    focusZoom = 1.28f
                ),
                CinematicStep.SpawnTempActor("cine_puck", "PUCK", 320f, 330f, Direction8.N, AnimState.CAST, floating = true),
                CinematicStep.TriggerVfx("ice", colorHex = 0xFF7BE3FFL, radius = 64f, lifeSec = 0.55f, actorAnchor = CinematicActorRef.Enemy("elsa_boss")),
                CinematicStep.SetActorAlpha(CinematicActorRef.Enemy("elsa_boss"), 0f),
                CinematicStep.SetMode(CinematicMode.TRANSITION),
                CinematicStep.Flash(0xAAFFFFFFL, durationSec = 0.3f),
                CinematicStep.SetEnvironment(hour = 7.0f),
                CinematicStep.SpawnTempActor("cine_emilia", "EMILIA", 320f, 360f, Direction8.N, AnimState.CAST),
                CinematicStep.SetMode(CinematicMode.CHARACTER_FOCUS),
                CinematicStep.Dialogue(
                    speaker = silver,
                    text = "She fled through the shattered window, leaving her blade and cloak behind! Old Man Rom is still breathing—Puck, channel healing light right now!",
                    portraitNpc = NpcId.EMILIA,
                    speakerActor = CinematicActorRef.Temp("cine_emilia"),
                    autoFaceTarget = CinematicActorRef.Player,
                    focusZoom = 1.26f
                ),
                CinematicStep.CameraReset(0.4f)
            ),
            onFinishChainAction = "OPEN_LOOP1_ELSA_MIRACLE_DIALOGUE",
            onFinishToast = "★ NIGHT ONE MIRACLE! You shattered Loop 1's fatal destiny!"
        )
    }

    /** Exception Cutscene 3: Subaru holds off Elsa alone in Loop 2, keeping both Rom and Felt alive! */
    fun buildLoop2AmbushSurvivalCutscene(emiliaKnown: Boolean): CinematicSequence = CinematicSequence(
        id = "secret_loop2_ambush_miracle",
        title = "FATE DEFIED — GUARDIAN OF THE CELLAR!",
        steps = listOf(
            CinematicStep.SetMode(CinematicMode.WORLD),
            CinematicStep.TriggerCombatAction(
                attacker = CinematicActorRef.Player,
                target = CinematicActorRef.Enemy("elsa_boss"),
                anim = AnimState.GUARD,
                vfxKind = "spark",
                colorHex = 0xFFFFD166L,
                shakeMag = 6.5f,
                sfxTag = "parry"
            ),
            CinematicStep.SetActorAlpha(CinematicActorRef.Enemy("elsa_boss"), 0f),
            CinematicStep.SetMode(CinematicMode.CHARACTER_FOCUS),
            CinematicStep.Dialogue(
                speaker = "OLD MAN ROM",
                text = "He stood right in front of Felt and parried the Bowel Hunter's ambush blow for blow! That kid really is crazy—and he just sent her packing!",
                portraitNpc = NpcId.ROM,
                speakerActor = CinematicActorRef.Npc(NpcId.ROM),
                autoFaceTarget = CinematicActorRef.Player,
                focusZoom = 1.24f
            ),
            CinematicStep.Dialogue(
                speaker = "FELT",
                text = "Y-you idiot! Why jump in front of a lunatic assassin for a thief like me?! ...Tch. Take the shiny badge back—and wear my scarf, big bro!",
                portraitNpc = NpcId.FELT,
                speakerActor = CinematicActorRef.Npc(NpcId.FELT),
                autoFaceTarget = CinematicActorRef.Player,
                focusZoom = 1.28f
            ),
            CinematicStep.CameraReset(0.4f)
        ),
        onFinishChainAction = "OPEN_LOOP2_ELSA_MIRACLE_DIALOGUE",
        onFinishToast = "★ CELLAR GUARDIAN! Rom & Felt both survived Loop 2!"
    )

    /** Exception Cutscene 4: Subaru defeats Elsa on Loop 3+ without recruiting Reinhard! */
    fun buildElsaSoloNoReinhardCutscene(emiliaKnown: Boolean): CinematicSequence = CinematicSequence(
        id = "secret_elsa_solo_miracle",
        title = "FATE DEFIED — BEYOND THE SWORD SAINT!",
        steps = listOf(
            CinematicStep.SetMode(CinematicMode.CHARACTER_FOCUS),
            CinematicStep.Flash(0x999C4DFFL, durationSec = 0.3f),
            CinematicStep.Dialogue(
                speaker = "ELSA GRANHIERT",
                text = "Haa... haa... No Sword Saint came bursting through that door—only you! Bleeding, defiant, and grinning through every loop's terror... Until we dance again, Subaru!",
                portraitNpc = NpcId.ELSA,
                speakerActor = CinematicActorRef.Enemy("elsa_boss"),
                autoFaceTarget = CinematicActorRef.Player,
                focusZoom = 1.28f
            ),
            CinematicStep.SetActorAlpha(CinematicActorRef.Enemy("elsa_boss"), 0f),
            CinematicStep.SetMode(CinematicMode.WORLD),
            CinematicStep.SpawnTempActor("cine_reinhard", "REINHARD", 320f, 430f, Direction8.N, AnimState.RUN),
            CinematicStep.MoveActor(CinematicActorRef.Temp("cine_reinhard"), 320f, 340f, speed = 135f, run = true),
            CinematicStep.SetEmote(CinematicActorRef.Temp("cine_reinhard"), "!", 1.3f),
            CinematicStep.SetMode(CinematicMode.CHARACTER_FOCUS),
            CinematicStep.Dialogue(
                speaker = "REINHARD VAN ASTREA",
                text = "I hurried as fast as my legs could carry me... yet the Bowel Hunter is already gone?! Subaru, you accomplished what even seasoned knights dread—without my blade.",
                portraitNpc = NpcId.REINHARD,
                speakerActor = CinematicActorRef.Temp("cine_reinhard"),
                autoFaceTarget = CinematicActorRef.Player,
                focusZoom = 1.26f
            ),
            CinematicStep.CameraReset(0.4f)
        ),
        onFinishChainAction = "OPEN_ELSA_SOLO_MIRACLE_DIALOGUE",
        onFinishToast = "★ BEYOND THE SWORD SAINT! Elsa defeated without Reinhard!"
    )

    // ── RE:ZERO VOLUME 1 CANON STORY CUTSCENES (POST-STEP 13, LOOPS 2–4 & EPILOGUE) ──

    fun buildLoop1CellarTragedyCutscene(emiliaKnown: Boolean): CinematicSequence =
        Vol1Cutscenes.buildLoop1CellarTragedyCutscene(emiliaKnown)

    fun buildLoop2AwakeningCutscene(): CinematicSequence =
        Vol1Cutscenes.buildLoop2AwakeningCutscene()

    fun buildLoop2BiddingWarCutscene(): CinematicSequence =
        Vol1Cutscenes.buildLoop2BiddingWarCutscene()

    fun buildLoop3AwakeningCutscene(): CinematicSequence =
        Vol1Cutscenes.buildLoop3AwakeningCutscene()

    fun buildLoop3SatellaTabooCutscene(emiliaKnown: Boolean): CinematicSequence =
        Vol1Cutscenes.buildLoop3SatellaTabooCutscene(emiliaKnown)

    fun buildLoop3ChipsRealizationCutscene(): CinematicSequence =
        Vol1Cutscenes.buildLoop3ChipsRealizationCutscene()

    fun buildLoop4AwakeningCutscene(): CinematicSequence =
        Vol1Cutscenes.buildLoop4AwakeningCutscene()

    fun buildLoop4ReinhardAlleyCutscene(): CinematicSequence =
        Vol1Cutscenes.buildLoop4ReinhardAlleyCutscene()

    fun buildLoop4ElsaSlumsNearMissCutscene(): CinematicSequence =
        Vol1Cutscenes.buildLoop4ElsaSlumsNearMissCutscene()

    fun buildChapter5PuckBlockCutscene(emiliaKnown: Boolean): CinematicSequence =
        Vol1Cutscenes.buildChapter5PuckBlockCutscene(emiliaKnown)

    fun buildReinhardSavesTheDayCutscene(emiliaKnown: Boolean): CinematicSequence =
        Vol1Cutscenes.buildReinhardSavesTheDayCutscene(emiliaKnown)

    fun buildMoonIsWatchingEpilogueCutscene(): CinematicSequence =
        Vol1Cutscenes.buildMoonIsWatchingEpilogueCutscene()
}
