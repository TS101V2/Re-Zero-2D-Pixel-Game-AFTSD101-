package com.example.game.engine.cinematic

fun buildReinhardSavesTheDayTimeline(isEmiliaKnown: Boolean): CinematicTimeline {
    val name = if (isEmiliaKnown) "Emilia" else "Satella"
    return CinematicTimeline(
        id = "vol1_reinhard_saves_the_day",
        title = "Climax • Reinhard von Astrea vs Bowel Hunter Elsa",
        initialMode = CinematicMode.CHARACTER_FOCUSED,
        steps = listOf(
            CinematicAction.SetLetterbox(visible = true, ratio = 0.18f, durationSec = 0.5f),
            CinematicAction.PlayMusic("BOSS_THEME"),
            CinematicAction.CameraShake(durationSec = 0.8f, magnitude = 10f),
            CinematicAction.Flash(colorHex = "#3B82F6", peakAlpha = 0.95f, durationSec = 0.5f),
            CinematicAction.PlaySfx("SWORD_CLASH"),

            CinematicAction.SpawnTempActor(
                CinematicActor("reinhard_hero", "Reinhard", 8f * 32f, 10f * 32f, facing = "RIGHT", spriteRoleKey = "guard", targetHeight = 48f)
            ),
            CinematicAction.SpawnTempActor(
                CinematicActor("elsa_boss", "Elsa Granhiert", 11f * 32f, 10f * 32f, facing = "LEFT", spriteRoleKey = "boss_elsa", targetHeight = 52f)
            ),

            CinematicAction.CameraFocus(ActorTarget.Temp("reinhard_hero"), zoom = 1.6f, durationSec = 0.7f),
            CinematicAction.Speak(
                speakerName = "Reinhard von Astrea",
                text = "It is a knight's duty to protect the innocent and uphold justice. Bowel Hunter Elsa, your murderous spree ends right here and now!",
                accentColorHex = "#EAB308",
                sfxBurst = "ASTREA_SHOUT"
            ),

            CinematicAction.CameraFocus(ActorTarget.Temp("elsa_boss"), zoom = 1.6f, durationSec = 0.6f),
            CinematicAction.Speak(
                speakerName = "Elsa Granhiert",
                text = "Ooh? The Sword Saint himself graces our little loot house. My belly aches just thinking of carving you open...",
                accentColorHex = "#EF4444",
                sfxBurst = "ELsa_LAUGH"
            ),

            // Scripted clash
            CinematicAction.ScriptedCombat(
                attacker = ActorTarget.Temp("reinhard_hero"),
                defender = ActorTarget.Temp("elsa_boss"),
                effectKind = "SLASH",
                effectColorHex = "#3B82F6",
                damageLabel = "9999 CRIT",
                defenderReaction = CinematicPose.HURT,
                knockbackDist = 48f,
                shakeMag = 12f,
                hitStopSec = 0.2f,
                sfx = "ASTREA_SLASH"
            ),

            CinematicAction.Flash(colorHex = "#FFFFFF", peakAlpha = 1.0f, durationSec = 0.6f),
            CinematicAction.PlaySfx("ROOF_BREAK"),

            CinematicAction.Speak(
                speakerName = "Reinhard von Astrea",
                text = "Divine Protection of the Wind Blade! Surrender or flee while you still can!",
                accentColorHex = "#EAB308"
            ),

            CinematicAction.Speak(
                speakerName = "Elsa Granhiert",
                text = "Tch... Monstrous strength as rumored. I yield for tonight... but I shall return for those magnificent guts!",
                accentColorHex = "#EF4444"
            ),

            CinematicAction.FadeOut(durationSec = 0.8f, kind = TransitionKind.FADE_BLACK),
            CinematicAction.Wait(0.9f),
            CinematicAction.FadeIn(durationSec = 0.8f, kind = TransitionKind.FADE_BLACK),
            CinematicAction.CameraRelease(durationSec = 0.6f)
        ),
        onFinishWorldFlag = "reinhard_saved_completed",
        onFinishMemoryFlag = "sword_saint_legend",
        onFinishToast = "Reinhard repelled Elsa! The loot house is saved.",
        restorePlayerTransformOnEnd = true
    )
}

fun buildMoonIsWatchingEpilogueTimeline(isEmiliaKnown: Boolean): CinematicTimeline {
    val name = if (isEmiliaKnown) "Emilia" else "Satella"
    return CinematicTimeline(
        id = "vol1_epilogue_moon_is_watching",
        title = "Epilogue • The Moon is Watching",
        initialMode = CinematicMode.CHARACTER_FOCUSED,
        steps = listOf(
            CinematicAction.SetEnvironment(
                tintHex = "#0F172A",
                tintAlpha = 0.6f,
                timeHourOverride = 1,
                moonlightGlow = true,
                durationSec = 0.8f
            ),
            CinematicAction.SetLetterbox(visible = true, ratio = 0.18f, durationSec = 0.5f),
            CinematicAction.PlayMusic("EPILOGUE_THEME"),

            CinematicAction.CameraFocus(ActorTarget.Player, zoom = 1.5f, durationSec = 0.8f),
            CinematicAction.Speak(
                speakerName = "Subaru Natsuki",
                text = "Ow ow ow... getting sliced up by an assassin is no joke. But everyone is safe... Rom, Felt, $name...",
                isSubaru = true,
                accentColorHex = "#F97316",
                portraitRoleKey = "subaru"
            ),

            CinematicAction.Speak(
                speakerName = name,
                text = "You really are a reckless, foolish boy, Subaru. Stop moving so abruptly before your wounds open up again!",
                accentColorHex = "#60A5FA",
                portraitRoleKey = "emilia"
            ),

            CinematicAction.FadeOut(durationSec = 1.2f, kind = TransitionKind.FADE_BLACK),
            CinematicAction.Wait(1.3f),

            CinematicAction.Speak(
                speakerName = "Subaru Natsuki",
                text = "As I gazed up at the silver moon hanging high above the quiet capital night sky, I realized this perilous, beautiful world was now my reality.",
                isSubaru = true,
                accentColorHex = "#F97316",
                portraitRoleKey = "subaru",
                autoAdvanceSec = 4.5f
            ),

            CinematicAction.FadeIn(durationSec = 1.2f, kind = TransitionKind.FADE_BLACK),
            CinematicAction.CameraWide(durationSec = 1.0f),
            CinematicAction.CameraRelease(durationSec = 0.8f)
        ),
        onFinishWorldFlag = "epilogue_moon_completed",
        onFinishMemoryFlag = "volume_1_completed",
        onFinishToast = "Volume 1 Completed! Thank you for playing Re:Zero.",
        restorePlayerTransformOnEnd = true
    )
}
