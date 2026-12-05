package com.example.game.engine.cinematic

fun buildKonbiniIntroTimeline(): CinematicTimeline {
    return CinematicTimeline(
        id = "intro_konbini_isekai",
        title = "Ch.1 • Late-Night Convenience Store & Isekai Transition",
        initialMode = CinematicMode.WORLD,
        steps = listOf(
            CinematicAction.SetEnvironment(
                tintHex = "#1E293B",
                tintAlpha = 0.35f,
                timeHourOverride = 23,
                flickerStrength = 0.2f,
                vignetteExtra = 0.2f,
                moonlightGlow = true,
                durationSec = 0.5f
            ),
            CinematicAction.SetLetterbox(visible = true, ratio = 0.16f, durationSec = 0.5f),
            CinematicAction.SwitchMap("KONBINI_STORE", 8f, 14f, "UP", 23, "night"),

            // Spawn living Konbini NPCs
            CinematicAction.SpawnTempActor(
                CinematicActor(
                    id = "clerk",
                    name = "Konbini Clerk",
                    x = 8f * 32f,
                    y = 3f * 32f,
                    facing = "DOWN",
                    pose = CinematicPose.IDLE,
                    spriteRoleKey = "guard",
                    targetHeight = 46f,
                    label = "Store Clerk"
                )
            ),
            CinematicAction.SpawnTempActor(
                CinematicActor(
                    id = "salaryman",
                    name = "Tired Salaryman",
                    x = 4f * 32f,
                    y = 8f * 32f,
                    facing = "RIGHT",
                    pose = CinematicPose.WALK,
                    spriteRoleKey = "thug",
                    targetHeight = 46f,
                    patrolWaypoints = listOf(4f * 32f to 8f * 32f, 4f * 32f to 12f * 32f)
                )
            ),
            CinematicAction.SpawnTempActor(
                CinematicActor(
                    id = "student",
                    name = "Late-Night Student",
                    x = 14f * 32f,
                    y = 7f * 32f,
                    facing = "LEFT",
                    pose = CinematicPose.IDLE,
                    spriteRoleKey = "merchant",
                    targetHeight = 46f
                )
            ),

            // Spawn Konbini Props
            CinematicAction.SpawnTempProp(
                CinematicProp("shelf_snacks", "KONBINI_SHELF_SNACKS", 3f * 32f, 6f * 32f)
            ),
            CinematicAction.SpawnTempProp(
                CinematicProp("shelf_ramen", "KONBINI_SHELF_RAMEN", 13f * 32f, 6f * 32f)
            ),
            CinematicAction.SpawnTempProp(
                CinematicProp("fridge_drinks", "KONBINI_FRIDGE_DRINKS", 18f * 32f, 6f * 32f)
            ),
            CinematicAction.SpawnTempProp(
                CinematicProp("magazine_rack", "KONBINI_MAGAZINE_RACK", 14f * 32f, 10f * 32f)
            ),
            CinematicAction.SpawnTempProp(
                CinematicProp("counter", "KONBINI_COUNTER", 8f * 32f, 4f * 32f)
            ),
            CinematicAction.SpawnTempProp(
                CinematicProp("door", "KONBINI_SLIDING_DOOR", 8f * 32f, 15f * 32f, openProgress = 0f)
            ),

            // Camera focus on Subaru walking down aisle
            CinematicAction.CameraMove(8f * 32f, 12f * 32f, zoom = 1.45f, durationSec = 1.0f),
            CinematicAction.MoveActor(ActorTarget.Player, 8f * 32f, 9f * 32f, speed = 65f, run = false, faceOnArrive = "UP"),

            CinematicAction.Speak(
                speakerName = "Subaru Natsuki",
                text = "Man, midnight snack runs are the absolute best part of being a high school senior. Cup ramen, corn soup chips, and a liter of iced tea...",
                isSubaru = true,
                accentColorHex = "#F97316",
                portraitRoleKey = "subaru",
                sfxBurst = "TEXT_BEEP"
            ),

            CinematicAction.ShowEmote(ActorTarget.Player, EmoteKind.EXCLAMATION, durationSec = 1.2f),
            CinematicAction.SetEnvironment(tintHex = "#7C3AED", tintAlpha = 0.45f, flickerStrength = 0.8f, durationSec = 0.4f),

            CinematicAction.Speak(
                speakerName = "Subaru Natsuki",
                text = "Huh...? What was that strange flash just now? It felt like... a bizarre premonition of death and blood-soaked loops.",
                isSubaru = true,
                accentColorHex = "#F97316",
                portraitRoleKey = "subaru",
                sfxBurst = "MYSTIC_HISS"
            ),

            CinematicAction.SetEnvironment(tintHex = "#1E293B", tintAlpha = 0.35f, flickerStrength = 0.1f, durationSec = 0.6f),
            CinematicAction.MoveActor(ActorTarget.Player, 8f * 32f, 4f * 32f, speed = 70f, run = false, faceOnArrive = "DOWN"),

            CinematicAction.Speak(
                speakerName = "Konbini Clerk",
                text = "That will be 740 yen, customer. Thank you very much, please come again!",
                accentColorHex = "#10B981",
                sfxBurst = "CASH_REGISTER"
            ),

            CinematicAction.SpawnTempProp(
                CinematicProp("bag", "KONBINI_GROCERY_BAG", 8f * 32f, 4.5f * 32f)
            ),
            CinematicAction.PlaySfx("ITEM_GET"),
            CinematicAction.Wait(0.6f),

            // Walk out through automatic sliding doors
            CinematicAction.AnimateProp("door", targetOpenProgress = 1.0f, durationSec = 0.5f),
            CinematicAction.CameraMove(8f * 32f, 15f * 32f, zoom = 1.35f, durationSec = 0.9f),
            CinematicAction.MoveActor(ActorTarget.Player, 8f * 32f, 16.5f * 32f, speed = 80f, run = false, faceOnArrive = "DOWN"),

            CinematicAction.Speak(
                speakerName = "Subaru Natsuki",
                text = "Alright! Bag of snacks secured. Time to head home and dive straight into my late-night gaming session!",
                isSubaru = true,
                accentColorHex = "#F97316",
                portraitRoleKey = "subaru"
            ),

            // Warp transition to fantasy world
            CinematicAction.FadeOut(durationSec = 0.8f, kind = TransitionKind.WARP_DISTORTION, colorHex = "#FFFFFF"),
            CinematicAction.Flash(colorHex = "#9333EA", peakAlpha = 0.95f, durationSec = 0.5f),
            CinematicAction.PlaySfx("TELEPORT_WARP"),
            CinematicAction.Wait(0.9f),

            CinematicAction.SwitchMap("ROYAL_PLAZA", 12f, 12f, "DOWN", 12, "day"),
            CinematicAction.SetEnvironment(tintHex = null, tintAlpha = 0f, timeHourOverride = 12, flickerStrength = 0f, vignetteExtra = 0f, moonlightGlow = false, durationSec = 0.5f),
            CinematicAction.FadeIn(durationSec = 0.8f, kind = TransitionKind.FADE_WHITE),

            CinematicAction.CameraWide(durationSec = 0.8f),
            CinematicAction.Speak(
                speakerName = "Subaru Natsuki",
                text = "Wait... Where am I?! Where did the convenience store go?! Is this... a bustling fantasy capital city square?!",
                isSubaru = true,
                accentColorHex = "#F97316",
                portraitRoleKey = "subaru",
                sfxBurst = "SHOCK_GASP"
            ),
            CinematicAction.CameraRelease(durationSec = 0.6f)
        ),
        onFinishWorldFlag = "konbini_intro_completed",
        onFinishToast = "Welcome to Re:Zero! Follow quest prompts.",
        restorePlayerTransformOnEnd = false,
        finalMapId = "ROYAL_PLAZA",
        finalPlayerX = 12f * 32f,
        finalPlayerY = 12f * 32f,
        finalPlayerFacing = "DOWN",
        finalGameHour = 12
    )
}

fun buildThugsSurroundTimeline(): CinematicTimeline {
    return CinematicTimeline(
        id = "story_thugs_surround",
        title = "Act I • The Three Street Thugs Encounter",
        initialMode = CinematicMode.CHARACTER_FOCUSED,
        steps = listOf(
            CinematicAction.SetLetterbox(visible = true, ratio = 0.15f, durationSec = 0.4f),
            CinematicAction.CameraFocus(ActorTarget.Player, zoom = 1.55f, durationSec = 0.6f),
            CinematicAction.SpawnTempActor(
                CinematicActor("thug_ton", "Ton", 14f * 32f, 12f * 32f, facing = "LEFT", spriteRoleKey = "thug", targetHeight = 48f)
            ),
            CinematicAction.SpawnTempActor(
                CinematicActor("thug_chin", "Chin", 14f * 32f, 11f * 32f, facing = "LEFT", spriteRoleKey = "thug", targetHeight = 48f)
            ),
            CinematicAction.SpawnTempActor(
                CinematicActor("thug_kann", "Kann", 14f * 32f, 13f * 32f, facing = "LEFT", spriteRoleKey = "thug", targetHeight = 48f)
            ),
            CinematicAction.Speak(
                speakerName = "Ton",
                text = "Hey there, black-haired boy! You look completely lost in the capital. Hand over your valuables right now or things get ugly!",
                accentColorHex = "#EF4444",
                sfxBurst = "THUG_LAUGH"
            ),
            CinematicAction.Speak(
                speakerName = "Subaru Natsuki",
                text = "Whoa, timeout! Is this a mandatory mugging event right after getting summoned? Let's talk this out rationally, my dudes!",
                isSubaru = true,
                accentColorHex = "#F97316",
                portraitRoleKey = "subaru"
            )
        ),
        onFinishWorldFlag = "thugs_surround_completed",
        restorePlayerTransformOnEnd = true
    )
}

fun buildAlleyRescueTimeline(isEmiliaKnown: Boolean): CinematicTimeline {
    val name = if (isEmiliaKnown) "Emilia" else "Satella"
    return CinematicTimeline(
        id = "story_alley_rescue",
        title = "Act I • Silver-Haired Half-Elf Rescue",
        initialMode = CinematicMode.CHARACTER_FOCUSED,
        steps = listOf(
            CinematicAction.SetLetterbox(visible = true, ratio = 0.16f, durationSec = 0.4f),
            CinematicAction.Flash(colorHex = "#60A5FA", peakAlpha = 0.8f, durationSec = 0.4f),
            CinematicAction.PlaySfx("ICE_CAST"),
            CinematicAction.SpawnTempActor(
                CinematicActor("emilia_hero", name, 16f * 32f, 12f * 32f, facing = "LEFT", spriteRoleKey = "emilia", targetHeight = 48f)
            ),
            CinematicAction.CameraFocus(ActorTarget.Temp("emilia_hero"), zoom = 1.6f, durationSec = 0.6f),
            CinematicAction.Speak(
                speakerName = name,
                text = "That's quite enough bullying three against one. Leave him alone immediately, or my spirit Puck won't be pleased!",
                accentColorHex = "#60A5FA",
                sfxBurst = "ICE_BOOM"
            ),
            CinematicAction.CameraRelease(durationSec = 0.6f)
        ),
        onFinishWorldFlag = "alley_rescue_completed",
        restorePlayerTransformOnEnd = true
    )
}
