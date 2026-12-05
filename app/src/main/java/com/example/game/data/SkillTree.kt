package com.example.game.data

import androidx.compose.runtime.Immutable
import com.example.game.model.PlayableCharacterId

/** Per-character skill tree branch identifier. */
enum class SkillBranchId(val title: String, val owner: PlayableCharacterId) {
    SUBARU_GRIT("Returner's Grit", PlayableCharacterId.SUBARU),
    EMILIA_SPIRIT("Spirit Arts", PlayableCharacterId.EMILIA),
    REM_DEMON("Demon's Resilience", PlayableCharacterId.REM),
    RAM_WIND("Wind Prodigy", PlayableCharacterId.RAM),
    BEATRICE_YIN("Yin Mana", PlayableCharacterId.BEATRICE)
}

/** Declarative effect granted when a SkillNode is unlocked. */
@Immutable
sealed class SkillEffect {
    data class StatBuff(val stat: String, val pctBonus: Float) : SkillEffect()
    data class ComboMod(
        val windowMult: Float = 1f,
        val staminaMult: Float = 1f,
        val damageMult: Float = 1f,
        val launcherBoost: Float = 1f,
        val moveTag: String = "ALL"
    ) : SkillEffect()
    data class UnlockSpell(val spellId: String, val spellName: String, val mpCost: Int) : SkillEffect()
    data class UnlockButton(val buttonKey: String) : SkillEffect()
    data class PassiveFlag(val flagKey: String, val summary: String) : SkillEffect()
}

/** Single circular node rendered on the SKILLS Canvas graph. */
@Immutable
data class SkillNode(
    val id: String,
    val branch: SkillBranchId,
    val tier: Int, // 1..4 (4 = capstone)
    val row: Int,  // vertical slot 0..2 inside tier column
    val costSp: Int,
    val requires: List<String>,
    val arc: Int = 1, // arc 1 = available now, arc 2 = canon lore gate
    val requiredStoryFlag: String? = null,
    val gateNote: String = "",
    val title: String,
    val loreText: String,
    val effectSummary: String,
    val effects: List<SkillEffect>
)

/** Read-only aggregate combo modifiers computed from a character's unlocked skills. */
@Immutable
data class SkillComboModifiers(
    val punchDamageMult: Float = 1f,
    val comboWindowMult: Float = 1f,
    val dodgeStaminaMult: Float = 1f,
    val launcherBoost: Float = 1f,
    val maxStaminaMult: Float = 1f,
    val maxGuardMult: Float = 1f,
    val specialCostMult: Float = 1f,
    val spiritSensing: Boolean = false,
    val modernKnowledge: Boolean = false,
    val adrenalSurge: Boolean = false,
    val remWaterHeal: Boolean = false,
    val oniRegen: Boolean = false,
    val libraryManaRegen: Boolean = false,
    val puckFireWard: Boolean = false
)

/** Bindable spell descriptor shown in the SKILLS tab Spell Loadout. */
@Immutable
data class SpellDef(
    val id: String,
    val name: String,
    val shortLabel: String,
    val mpCost: Int,
    val owner: PlayableCharacterId,
    val description: String
)

/**
 * Full Phase 4 skill tree definitions for all 5 playable characters.
 * Enforces canon lore gates:
 * - Subaru has NO castable magic in Arc 1; "Spirit Contract" unlocks MAGIC + Shamak only in Arc 2.
 * - Ram's top wind tier is locked behind `storyFlag_horn_restored`.
 */
object SkillTreeCatalog {

    val allSpells: Map<String, SpellDef> = listOf(
        SpellDef("shamak", "Shamak", "SHAMAK", 12, PlayableCharacterId.SUBARU, "Yin shadow mist — tiny mana pool makes it cheap, brief, and blinding."),
        SpellDef("icicle_barrage", "Icicle Barrage", "ICICLE", 25, PlayableCharacterId.EMILIA, "Lesser spirits hurl a fan of crystalline ice lances."),
        SpellDef("huma_surge", "Huma Surge", "HUMA", 25, PlayableCharacterId.REM, "Tidal water barrier and shockwave around Rem."),
        SpellDef("el_fura", "El Fura Cyclone", "FURA", 25, PlayableCharacterId.RAM, "Whirling gale blades cutting outward in 8 directions."),
        SpellDef("minya_shamak", "Minya & Shamac", "MINYA", 30, PlayableCharacterId.BEATRICE, "Crystallized Yin stakes forged in the Forbidden Library.")
    ).associateBy { it.id }

    val allNodes: List<SkillNode> = listOf(
        // ── SUBARU — "Returner's Grit" ──────────────────────────────────────────
        SkillNode(
            id = "sub_second_wind",
            branch = SkillBranchId.SUBARU_GRIT,
            tier = 1, row = 0, costSp = 1, requires = emptyList(),
            title = "Second Wind",
            loreText = "Years of late-night calisthenics finally pay off across worlds.",
            effectSummary = "Max Stamina +25%",
            effects = listOf(SkillEffect.StatBuff("MAX_STAMINA", 0.25f))
        ),
        SkillNode(
            id = "sub_bruiser",
            branch = SkillBranchId.SUBARU_GRIT,
            tier = 1, row = 1, costSp = 1, requires = emptyList(),
            title = "Bruiser",
            loreText = "70kg grip strength put behind desperate, honest punches.",
            effectSummary = "Punch Damage +15%",
            effects = listOf(SkillEffect.ComboMod(damageMult = 1.15f, moveTag = "PUNCH"))
        ),
        SkillNode(
            id = "sub_light_feet",
            branch = SkillBranchId.SUBARU_GRIT,
            tier = 1, row = 2, costSp = 1, requires = emptyList(),
            title = "Light Feet",
            loreText = "Running away from alley thugs taught you when to slip a blade.",
            effectSummary = "Dodge Stamina -20%",
            effects = listOf(SkillEffect.ComboMod(staminaMult = 0.80f, moveTag = "DODGE"))
        ),
        SkillNode(
            id = "sub_flow_state",
            branch = SkillBranchId.SUBARU_GRIT,
            tier = 2, row = 0, costSp = 2, requires = listOf("sub_second_wind", "sub_bruiser"),
            title = "Flow State",
            loreText = "Muscle memory from fatal loops sharpens your rhythm.",
            effectSummary = "Combo Windows +25%",
            effects = listOf(SkillEffect.ComboMod(windowMult = 1.25f))
        ),
        SkillNode(
            id = "sub_leg_sweeper",
            branch = SkillBranchId.SUBARU_GRIT,
            tier = 2, row = 1, costSp = 2, requires = listOf("sub_bruiser"),
            title = "Leg Sweeper",
            loreText = "Nothing fancy — just sweep the ankle and knock them skyward.",
            effectSummary = "Kick Launcher Height +30%",
            effects = listOf(SkillEffect.ComboMod(launcherBoost = 1.30f, moveTag = "KICK"))
        ),
        SkillNode(
            id = "sub_iron_hide",
            branch = SkillBranchId.SUBARU_GRIT,
            tier = 2, row = 2, costSp = 2, requires = listOf("sub_light_feet"),
            title = "Iron Hide",
            loreText = "Brace your forearms, grit your teeth, don't blink.",
            effectSummary = "Guard Meter +30%",
            effects = listOf(SkillEffect.StatBuff("MAX_GUARD", 0.30f))
        ),
        SkillNode(
            id = "sub_spirit_sensing",
            branch = SkillBranchId.SUBARU_GRIT,
            tier = 3, row = 0, costSp = 3, requires = listOf("sub_flow_state"),
            title = "Spirit Sensing",
            loreText = "A chill down your spine warns when killer intent locks on.",
            effectSummary = "Offscreen threat arrows & brighter telegraphs",
            effects = listOf(SkillEffect.PassiveFlag("spirit_sensing", "Reveals threat arrows"))
        ),
        SkillNode(
            id = "sub_modern_knowledge",
            branch = SkillBranchId.SUBARU_GRIT,
            tier = 3, row = 1, costSp = 2, requires = listOf("sub_leg_sweeper"),
            title = "Modern Knowledge",
            loreText = "Convenience-store comparison shopping gives an eye for bargains.",
            effectSummary = "Shops mark undervalued items as GOOD DEAL",
            effects = listOf(SkillEffect.PassiveFlag("modern_knowledge", "Highlights shop deals"))
        ),
        SkillNode(
            id = "sub_adrenal_surge",
            branch = SkillBranchId.SUBARU_GRIT,
            tier = 3, row = 2, costSp = 3, requires = listOf("sub_iron_hide"),
            title = "Adrenal Surge",
            loreText = "At the edge of death, panic sharpens into reckless resolve.",
            effectSummary = "Below 30% HP: Stamina Regen x2",
            effects = listOf(SkillEffect.PassiveFlag("adrenal_surge", "x2 stamina regen under 30% HP"))
        ),
        SkillNode(
            id = "sub_spirit_contract",
            branch = SkillBranchId.SUBARU_GRIT,
            tier = 4, row = 1, costSp = 4,
            requires = listOf("sub_spirit_sensing", "sub_adrenal_surge"),
            arc = 2,
            gateNote = "ARC 2 GATE — Subaru has no castable magic in Arc 1. Reach Roswaal Manor (complete Arc 1) to open his Gate.",
            title = "Spirit Contract",
            loreText = "Canon: Subaru possesses a fragile Yin gate and negligible mana — only enough to veil sight with Shamak.",
            effectSummary = "Unlocks MAGIC Ring Button + Shamak",
            effects = listOf(
                SkillEffect.UnlockButton("MAGIC"),
                SkillEffect.UnlockSpell("shamak", "Shamak", 12)
            )
        ),

        // ── EMILIA — "Spirit Arts" ──────────────────────────────────────────────
        SkillNode(
            id = "emi_icicle_1",
            branch = SkillBranchId.EMILIA_SPIRIT,
            tier = 1, row = 0, costSp = 1, requires = emptyList(),
            title = "Frost Shard I",
            loreText = "Lesser spirits of fire draw warmth swiftly from the air.",
            effectSummary = "Icicle Barrage +2 shards",
            effects = listOf(SkillEffect.ComboMod(damageMult = 1.12f, moveTag = "SPECIAL"))
        ),
        SkillNode(
            id = "emi_mana_eff",
            branch = SkillBranchId.EMILIA_SPIRIT,
            tier = 1, row = 1, costSp = 1, requires = emptyList(),
            title = "Gentle Accord",
            loreText = "Asking spirits politely saves precious Od.",
            effectSummary = "Special MP Cost -15%",
            effects = listOf(SkillEffect.StatBuff("SPECIAL_COST", -0.15f))
        ),
        SkillNode(
            id = "emi_puck_ward",
            branch = SkillBranchId.EMILIA_SPIRIT,
            tier = 2, row = 0, costSp = 2, requires = listOf("emi_icicle_1"),
            title = "Puck's Fire Ward",
            loreText = "Even half-asleep, Puck deflects heat and sudden blows.",
            effectSummary = "-12% incoming damage passive",
            effects = listOf(SkillEffect.PassiveFlag("puck_ward", "Passive frost deflection"))
        ),
        SkillNode(
            id = "emi_icicle_2",
            branch = SkillBranchId.EMILIA_SPIRIT,
            tier = 2, row = 1, costSp = 2, requires = listOf("emi_mana_eff"),
            title = "Frost Shard II",
            loreText = "Crystalline spears fan cleanly across a narrow alley.",
            effectSummary = "Icicle Damage +15%",
            effects = listOf(SkillEffect.ComboMod(damageMult = 1.15f, moveTag = "SPECIAL"))
        ),
        SkillNode(
            id = "emi_icicle_3",
            branch = SkillBranchId.EMILIA_SPIRIT,
            tier = 3, row = 0, costSp = 3, requires = listOf("emi_puck_ward", "emi_icicle_2"),
            title = "Al Huma Crown",
            loreText = "A radiant ring of glacial spears worthy of a Royal candidate.",
            effectSummary = "Icicle Barrage +20% (capped)",
            effects = listOf(SkillEffect.ComboMod(damageMult = 1.20f, moveTag = "SPECIAL"))
        ),

        // ── REM — "Demon's Resilience" ──────────────────────────────────────────
        SkillNode(
            id = "rem_oni_regen",
            branch = SkillBranchId.REM_DEMON,
            tier = 1, row = 0, costSp = 1, requires = emptyList(),
            title = "Oni Bloodline",
            loreText = "The single horn of the oni lineage quietly knits minor cuts.",
            effectSummary = "Regenerates 1 HP every 2s",
            effects = listOf(SkillEffect.PassiveFlag("oni_regen", "Passive HP regeneration"))
        ),
        SkillNode(
            id = "rem_huma_range",
            branch = SkillBranchId.REM_DEMON,
            tier = 2, row = 0, costSp = 2, requires = listOf("rem_oni_regen"),
            title = "Surging Huma",
            loreText = "Expands the water-mana veil around her morningstar.",
            effectSummary = "Huma Surge radius +25%",
            effects = listOf(SkillEffect.ComboMod(damageMult = 1.18f, moveTag = "SPECIAL"))
        ),
        SkillNode(
            id = "rem_water_heal",
            branch = SkillBranchId.REM_DEMON,
            tier = 3, row = 0, costSp = 3, requires = listOf("rem_huma_range"),
            title = "Maid's Soothing Tide",
            loreText = "Water magic mends allies so nobody has to weep alone.",
            effectSummary = "Huma Surge heals 25% HP (+10 MP cost)",
            effects = listOf(SkillEffect.PassiveFlag("rem_water_heal", "Special restores 25% HP"))
        ),

        // ── RAM — "Wind Prodigy" ────────────────────────────────────────────────
        SkillNode(
            id = "ram_fura_1",
            branch = SkillBranchId.RAM_WIND,
            tier = 1, row = 0, costSp = 1, requires = emptyList(),
            title = "Fura Breeze",
            loreText = "Sharp, disdainful gusts tuned by natural genius.",
            effectSummary = "El Fura Damage +12%",
            effects = listOf(SkillEffect.ComboMod(damageMult = 1.12f, moveTag = "SPECIAL"))
        ),
        SkillNode(
            id = "ram_fura_2",
            branch = SkillBranchId.RAM_WIND,
            tier = 2, row = 0, costSp = 2, requires = listOf("ram_fura_1"),
            title = "El Fura Shear",
            loreText = "Condensed air slices even without sustained mana draw.",
            effectSummary = "Special MP Cost -15%",
            effects = listOf(SkillEffect.StatBuff("SPECIAL_COST", -0.15f))
        ),
        SkillNode(
            id = "ram_horn_unbound",
            branch = SkillBranchId.RAM_WIND,
            tier = 3, row = 0, costSp = 4, requires = listOf("ram_fura_2"),
            requiredStoryFlag = "storyFlag_horn_restored",
            gateNote = "HORN-GATED — Ram's wind magic is weakened without her lost oni horn.",
            title = "Unbound Oni Tempest",
            loreText = "The prodigy's true storm sleeps until her severed horn is answered.",
            effectSummary = "Cyclone power +35% (requires Horn Restored)",
            effects = listOf(SkillEffect.ComboMod(damageMult = 1.35f, moveTag = "SPECIAL"))
        ),

        // ── BEATRICE — "Yin Mana" ───────────────────────────────────────────────
        SkillNode(
            id = "bea_shamak_dur",
            branch = SkillBranchId.BEATRICE_YIN,
            tier = 1, row = 0, costSp = 1, requires = emptyList(),
            title = "Shamak Veil",
            loreText = "Darkness lingers longer when woven by a Great Spirit, I suppose.",
            effectSummary = "Yin blast radius +20%",
            effects = listOf(SkillEffect.ComboMod(windowMult = 1.15f))
        ),
        SkillNode(
            id = "bea_minya_dmg",
            branch = SkillBranchId.BEATRICE_YIN,
            tier = 2, row = 0, costSp = 2, requires = listOf("bea_shamak_dur"),
            title = "Crystalline Minya",
            loreText = "Violet shards shatter time along every point they pierce.",
            effectSummary = "Minya Damage +22%",
            effects = listOf(SkillEffect.ComboMod(damageMult = 1.22f, moveTag = "SPECIAL"))
        ),
        SkillNode(
            id = "bea_library_access",
            branch = SkillBranchId.BEATRICE_YIN,
            tier = 3, row = 0, costSp = 3, requires = listOf("bea_minya_dmg"),
            title = "Library Access",
            loreText = "Draws ambient mana quietly through the Door Crossing.",
            effectSummary = "Passive MP regeneration x2",
            effects = listOf(SkillEffect.PassiveFlag("library_mana_regen", "Doubles MP regen"))
        )
    )

    val byId: Map<String, SkillNode> = allNodes.associateBy { it.id }

    fun nodesFor(charId: PlayableCharacterId): List<SkillNode> =
        allNodes.filter { it.branch.owner == charId }

    fun branchFor(charId: PlayableCharacterId): SkillBranchId =
        SkillBranchId.entries.first { it.owner == charId }

    fun isNodeAvailable(
        node: SkillNode,
        unlockedSkills: Set<String>,
        currentArc: Int,
        permanentFlags: Set<String>,
        worldFlags: Set<String>
    ): Boolean {
        if (node.id in unlockedSkills) return false
        if (node.arc > currentArc) return false
        if (node.requiredStoryFlag != null &&
            node.requiredStoryFlag !in permanentFlags &&
            node.requiredStoryFlag !in worldFlags
        ) return false
        return node.requires.all { it in unlockedSkills }
    }

    /** Returns all spells currently unlocked for the specified character. */
    fun unlockedSpellsFor(charId: PlayableCharacterId, unlockedSkills: Set<String>): List<SpellDef> = when (charId) {
        PlayableCharacterId.SUBARU ->
            if ("sub_spirit_contract" in unlockedSkills) listOf(allSpells.getValue("shamak")) else emptyList()
        PlayableCharacterId.EMILIA -> listOf(allSpells.getValue("icicle_barrage"))
        PlayableCharacterId.REM -> listOf(allSpells.getValue("huma_surge"))
        PlayableCharacterId.RAM -> listOf(allSpells.getValue("el_fura"))
        PlayableCharacterId.BEATRICE -> listOf(allSpells.getValue("minya_shamak"))
    }

    /** True if the Action Ring's MAGIC button is unlocked for the active character. */
    fun isMagicButtonUnlocked(charId: PlayableCharacterId, unlockedSkills: Set<String>): Boolean =
        unlockedSpellsFor(charId, unlockedSkills).isNotEmpty()

    /** Aggregates unlocked skill effects into bounded modifiers (capped at +40% per global rule). */
    fun computeModifiers(unlockedSkills: Set<String>): SkillComboModifiers {
        var punchDmg = 1f
        var windowMult = 1f
        var dodgeStam = 1f
        var launchBoost = 1f
        var maxStam = 1f
        var maxGuard = 1f
        var specCost = 1f
        var spiritSensing = false
        var modernKnowledge = false
        var adrenalSurge = false
        var remHeal = false
        var oniRegen = false
        var libRegen = false
        var puckWard = false

        for (id in unlockedSkills) {
            val node = byId[id] ?: continue
            for (ef in node.effects) {
                when (ef) {
                    is SkillEffect.StatBuff -> when (ef.stat) {
                        "MAX_STAMINA" -> maxStam += ef.pctBonus
                        "MAX_GUARD" -> maxGuard += ef.pctBonus
                        "SPECIAL_COST" -> specCost += ef.pctBonus
                    }
                    is SkillEffect.ComboMod -> {
                        if (ef.moveTag == "PUNCH") punchDmg *= ef.damageMult
                        if (ef.moveTag == "DODGE") dodgeStam *= ef.staminaMult
                        windowMult *= ef.windowMult
                        launchBoost *= ef.launcherBoost
                    }
                    is SkillEffect.PassiveFlag -> when (ef.flagKey) {
                        "spirit_sensing" -> spiritSensing = true
                        "modern_knowledge" -> modernKnowledge = true
                        "adrenal_surge" -> adrenalSurge = true
                        "rem_water_heal" -> remHeal = true
                        "oni_regen" -> oniRegen = true
                        "library_mana_regen" -> libRegen = true
                        "puck_ward" -> puckWard = true
                    }
                    else -> {}
                }
            }
        }
        return SkillComboModifiers(
            punchDamageMult = punchDmg.coerceAtMost(1.40f),
            comboWindowMult = windowMult.coerceAtMost(1.40f),
            dodgeStaminaMult = dodgeStam.coerceAtLeast(0.65f),
            launcherBoost = launchBoost.coerceAtMost(1.40f),
            maxStaminaMult = maxStam.coerceAtMost(1.40f),
            maxGuardMult = maxGuard.coerceAtMost(1.40f),
            specialCostMult = specCost.coerceAtLeast(0.70f),
            spiritSensing = spiritSensing,
            modernKnowledge = modernKnowledge,
            adrenalSurge = adrenalSurge,
            remWaterHeal = remHeal,
            oniRegen = oniRegen,
            libraryManaRegen = libRegen,
            puckFireWard = puckWard
        )
    }
}
