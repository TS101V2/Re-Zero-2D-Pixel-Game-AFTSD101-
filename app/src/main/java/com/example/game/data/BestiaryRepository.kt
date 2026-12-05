package com.example.game.data

import androidx.compose.runtime.Immutable
import com.example.game.model.EnemyArchetype

/**
 * Return-by-Death knowledge dossier unlocked the first time Subaru falls to an EnemyArchetype.
 * Persists across timeline rewinds so every death teaches telegraphs and counters.
 */
@Immutable
data class BestiaryDossier(
    val archetype: EnemyArchetype,
    val title: String,
    val threatRating: String,
    val encounterHint: String,
    val loreSummary: String,
    val movesAndCounters: List<String>
)

/**
 * Static lore & tactical dossiers paired with helper checks against `PersistentMemory.bestiaryUnlocked`.
 */
object BestiaryRepository {

    val dossiers: Map<EnemyArchetype, BestiaryDossier> = listOf(
        BestiaryDossier(
            archetype = EnemyArchetype.ALLEY_THUG,
            title = "Back-Alley Thugs (Ton, Chin & Kan)",
            threatRating = "★★☆☆☆",
            encounterHint = "Thugs: amber flash = Bottle Smash (break); mix P/K so they can't parry!",
            loreSummary = "Opportunistic Lugunica muggers who ambush newcomers in shadowed side streets. Easily provoked, surprisingly sneaky when cornered.",
            movesAndCounters = listOf(
                "Haymaker Swing (700ms) — wide telegraph; tap GUARD to parry & riposte.",
                "Drunk Flurry — 2 quick jabs; block or dodge sideways.",
                "Bottle Smash (GUARD BREAK, amber) — dodge or interrupt with PUSH.",
                "Dirt Kick — blinds screen for 2s if it lands; dash through.",
                "Bottle Toss (<30% HP) — backpedals then throws; close the gap.",
                "Adaptive Parry (blue spark) — stop spamming one button!"
            )
        ),
        BestiaryDossier(
            archetype = EnemyArchetype.SLUM_BRUTE,
            title = "Slums Heavy Brute",
            threatRating = "★★★☆☆",
            encounterHint = "Brute: dodge Charging Bull into a wall to stun him!",
            loreSummary = "Towering enforcers who guard the canals and alleys of Lugunica's slums with clubs and iron poise.",
            movesAndCounters = listOf(
                "Overhead Club (UNBLOCKABLE, red) — must DODGE; breaks guard instantly.",
                "Charging Bull — sprints across the lane; sidestep to wall-splat him.",
                "Ground Slap Ring — expanding shockwave; use dodge i-frames.",
                "Chain Grab (red '!') — triggered if you guard >2.5s; tap PUSH fast!"
            )
        ),
        BestiaryDossier(
            archetype = EnemyArchetype.WOLGARM_PUP,
            title = "Wolgarm Mabeast",
            threatRating = "★★★☆☆",
            encounterHint = "Wolgarm: watch the dark ground shadow for Pounce — launchable with P-P-K!",
            loreSummary = "Feral blue-black mabeast pack hunters prowling the forest trail near Roswaal Domain. Running away provokes a lunge.",
            movesAndCounters = listOf(
                "Bite Chain — 2 fast snaps; parry the first bite.",
                "Pounce — leaps at the landing shadow; dodge just before touchdown.",
                "Pack Flanking — non-attackers circle your back arc; PUSH to scatter.",
                "Light Weight — pop airborne with P-P-K for air juggles!"
            )
        ),
        BestiaryDossier(
            archetype = EnemyArchetype.WOLGARM_ALPHA,
            title = "Wolgarm Pack Alpha",
            threatRating = "★★★★☆",
            encounterHint = "Alpha: interrupt its 800ms Howl with any hit before it buffs the pack!",
            loreSummary = "A scarred crimson-eyed pack leader stalking the eastern bridge of Lugunica Forest Trail. Drops prized Wolgarm Fangs.",
            movesAndCounters = listOf(
                "Alpha Howl (800ms) — buffs pack speed +20%; strike immediately to interrupt!",
                "Debris Toss — hurls splintered stone at runners.",
                "Roar Shockwave (UNBLOCKABLE, red ring) — dodge outside the circle.",
                "Frenzy Bite Barrage (<40% HP) — 4-hit rapid lunge; guard or double-dodge."
            )
        ),
        BestiaryDossier(
            archetype = EnemyArchetype.ELSA_BOSS,
            title = "Elsa Granhiert — The Bowel Hunter",
            threatRating = "★★★★★",
            encounterHint = "Elsa: red flash = grab (DODGE) • parry Dash-Cross Slash to stun 1.2s • stay aggressive!",
            loreSummary = "Notorious assassin obsessed with the warmth of entrails. Wields dual curved kukri, regenerates rapidly when unpressured, and grows faster with every wound.",
            movesAndCounters = listOf(
                "Magic-Warding Coat — absorbs 1 spell before shattering.",
                "Regeneration — heals 3 HP/s after 4s without damage; keep combo pressure up!",
                "Phase 1 (100–66%) — Kukri Cross, Low Sweep, Backstep Throw, Giggling Backdash.",
                "Phase 2 (66–33%) — Dash-Cross Slash (PARRY → 1.2s stun!), Kukri Fan, Feint Slash, Bowel Hunter Grab (red '!').",
                "Phase 3 (<33%) — Frenzied Dance, Afterimage Dash, Spinning Crescendo, Bloodlust (+8% speed per wound, max +40%).",
                "Phase Shift Window — gold flash 'WINDED' for 1.5s; unleash Charged Haymaker!"
            )
        )
    ).associateBy { it.archetype }

    fun getDossier(archetype: EnemyArchetype): BestiaryDossier? = dossiers[archetype]

    fun getEncounterHint(archetype: EnemyArchetype, unlocked: Set<String>): String? =
        if (archetype.name in unlocked) dossiers[archetype]?.encounterHint else null
}
