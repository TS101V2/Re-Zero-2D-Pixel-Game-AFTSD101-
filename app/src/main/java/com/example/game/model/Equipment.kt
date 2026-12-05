package com.example.game.model

import androidx.compose.runtime.Immutable

/** Three canonical equipment slots shared across Subaru and allied party members. */
enum class EquipSlot(val label: String) {
    WEAPON("WEAPON"),
    ARMOR("ARMOR"),
    ACCESSORY("ACCESSORY")
}

/** Weapon style tag driving weapon-specific combo node overrides in ComboTable. */
enum class WeaponStyle {
    FISTS,
    PIPE,
    KUKRI
}

/**
 * Canon-flavored equipment definition with stat bonuses, crit chance, and shop metadata.
 * For mage party members (Emilia/Rem/Ram/Beatrice), weapon atkBonus converts to spell power/MP.
 */
@Immutable
data class EquipmentDef(
    val id: String,
    val name: String,
    val slot: EquipSlot,
    val atkBonus: Int = 0,
    val defBonus: Int = 0,
    val critChancePct: Int = 0,
    val mpBonus: Int = 0,
    val priceCopper: Int = 0,
    val iconKey: String = id,
    val weaponStyle: WeaponStyle = WeaponStyle.FISTS,
    val staminaRegenBonus: Boolean = false,
    val shopDiscountFlag: Boolean = false,
    val loreText: String = ""
)

/** Computed aggregate bonuses from a character's equipped gear. */
@Immutable
data class DerivedEquipStats(
    val atkBonus: Int,
    val defBonus: Int,
    val critChancePct: Int,
    val mpBonus: Int,
    val spellPowerBonus: Int,
    val weaponStyle: WeaponStyle,
    val hasStaminaRegenBonus: Boolean,
    val hasShopDiscount: Boolean
)

/** Full Phase 3 equipment catalog (unarmed placeholder + 9 canon Re:Zero items). */
object EquipmentCatalog {

    val all: Map<String, EquipmentDef> = listOf(
        EquipmentDef(
            id = "fists_placeholder",
            name = "Bare Fists",
            slot = EquipSlot.WEAPON,
            atkBonus = 0,
            priceCopper = 0,
            iconKey = "fists_placeholder",
            weaponStyle = WeaponStyle.FISTS,
            loreText = "Your own two hands. Fast jabs, tight kicks, and stubborn nerve."
        ),
        EquipmentDef(
            id = "wooden_club",
            name = "Rom's Spare Club",
            slot = EquipSlot.WEAPON,
            atkBonus = 2,
            priceCopper = 45,
            iconKey = "wooden_club",
            weaponStyle = WeaponStyle.PIPE,
            loreText = "A heavy notched oak club borrowed from the Loot Cellar."
        ),
        EquipmentDef(
            id = "iron_pipe",
            name = "Back-Alley Iron Pipe",
            slot = EquipSlot.WEAPON,
            atkBonus = 4,
            critChancePct = 10,
            priceCopper = 68,
            iconKey = "iron_pipe",
            weaponStyle = WeaponStyle.PIPE,
            loreText = "A cold length of the capital's forgotten plumbing. Subaru feels at home."
        ),
        EquipmentDef(
            id = "thief_kukri",
            name = "Bowel Hunter's Kukri",
            slot = EquipSlot.WEAPON,
            atkBonus = 7,
            critChancePct = 15,
            priceCopper = 140,
            iconKey = "thief_kukri",
            weaponStyle = WeaponStyle.KUKRI,
            loreText = "A curved kukri that has seen far too much. Do not ask whose."
        ),
        EquipmentDef(
            id = "worn_leather_jacket",
            name = "Worn Leather Jacket",
            slot = EquipSlot.ARMOR,
            defBonus = 3,
            priceCopper = 65,
            iconKey = "worn_leather_jacket",
            loreText = "Patched hide coat fenced at Old Man Rom's stall. Turns aside grazing blades."
        ),
        EquipmentDef(
            id = "innkeeper_apron",
            name = "Martha's Hearth Apron",
            slot = EquipSlot.ARMOR,
            defBonus = 2,
            priceCopper = 52,
            iconKey = "innkeeper_apron",
            staminaRegenBonus = true,
            loreText = "Heavy quilted linen gifted at Silver Dragon Inn. +10% stamina recovery."
        ),
        EquipmentDef(
            id = "cellphone_talisman",
            name = "Cellphone Talisman",
            slot = EquipSlot.ACCESSORY,
            defBonus = 1,
            priceCopper = 40,
            iconKey = "cellphone_talisman",
            loreText = "Glowing screen, full battery, no signal across worlds. Keeps Subaru grounded."
        ),
        EquipmentDef(
            id = "appa_charm",
            name = "Kadomon's Abble Charm",
            slot = EquipSlot.ACCESSORY,
            defBonus = 1,
            priceCopper = 48,
            iconKey = "appa_charm",
            shopDiscountFlag = true,
            loreText = "Carved red fruit trinket gifted by Plum and Kadomon. Flat 5% shop discount."
        ),
        EquipmentDef(
            id = "library_flower",
            name = "Forbidden Library Blossom",
            slot = EquipSlot.ACCESSORY,
            mpBonus = 20,
            priceCopper = 85,
            iconKey = "library_flower",
            loreText = "Beatrice's grudging gift, I suppose. Pressed petals hum with Yin mana."
        ),
        EquipmentDef(
            id = "dragon_sword_replica",
            name = "Dragon Sword Replica",
            slot = EquipSlot.WEAPON,
            atkBonus = 9,
            critChancePct = 12,
            priceCopper = 220,
            iconKey = "dragon_sword_replica",
            weaponStyle = WeaponStyle.KUKRI,
            loreText = "Reinhard's tongue-in-cheek souvenir. The real Reid chooses its own master."
        ),
        // Secret rewards for defeating Ton, Chin & Kan solo without Satella's rescue
        EquipmentDef(
            id = "alley_king_knuckles",
            name = "Alley King's Knuckles",
            slot = EquipSlot.WEAPON,
            atkBonus = 12,
            critChancePct = 22,
            priceCopper = 450,
            iconKey = "alley_king_knuckles",
            weaponStyle = WeaponStyle.FISTS,
            loreText = "SECRET REWARD: Brass-bound fist wraps earned by defeating Ton, Chin, and Kan alone without magic rescue."
        ),
        EquipmentDef(
            id = "unbroken_emblem",
            name = "Unbroken Tracksuit Emblem",
            slot = EquipSlot.ACCESSORY,
            atkBonus = 4,
            defBonus = 5,
            mpBonus = 15,
            priceCopper = 400,
            iconKey = "unbroken_emblem",
            staminaRegenBonus = true,
            shopDiscountFlag = true,
            loreText = "SECRET REWARD: Proof of impossible grit—standing tall in the Back Alley when fate demanded you fall."
        ),
        // Distinct Royal Plaza corner stall equipment
        EquipmentDef(
            id = "steel_baton",
            name = "Watchman's Steel Baton",
            slot = EquipSlot.WEAPON,
            atkBonus = 6,
            critChancePct = 8,
            priceCopper = 110,
            iconKey = "steel_baton",
            weaponStyle = WeaponStyle.PIPE,
            loreText = "Tempered baton forged in the northeast Armory Bazaar for Capital patrols."
        ),
        EquipmentDef(
            id = "knight_buckler_coat",
            name = "Royal Guard Brigandine",
            slot = EquipSlot.ARMOR,
            defBonus = 5,
            priceCopper = 115,
            iconKey = "knight_buckler_coat",
            loreText = "Riveted dark-blue mail-lined tunic sold at the northeast Armory corner."
        ),
        EquipmentDef(
            id = "lugunica_rose_brooch",
            name = "Silver Rose Brooch",
            slot = EquipSlot.ACCESSORY,
            defBonus = 2,
            mpBonus = 18,
            priceCopper = 92,
            iconKey = "lugunica_rose_brooch",
            loreText = "Delicate floral clasp from the southeast Curio & Florist Terrace."
        ),
        EquipmentDef(
            id = "lucky_dragon_coin",
            name = "Gilded Dragon Coin",
            slot = EquipSlot.ACCESSORY,
            critChancePct = 12,
            priceCopper = 135,
            iconKey = "lucky_dragon_coin",
            shopDiscountFlag = true,
            loreText = "Mint-stamped Volcanica medallion favored by shrewd merchants and duelists."
        ),
        // Secret Fate-Defier rewards for surviving canonically fatal story encounters
        EquipmentDef(
            id = "fatebreaker_cloak",
            name = "Fatebreaker's Shadow Cloak",
            slot = EquipSlot.ARMOR,
            defBonus = 9,
            mpBonus = 25,
            priceCopper = 750,
            iconKey = "fatebreaker_cloak",
            staminaRegenBonus = true,
            loreText = "SECRET REWARD: Tattered dark-violet mantle torn from Elsa in Loop 1's darkened cellar. Defies certain death."
        ),
        EquipmentDef(
            id = "crimson_kukri_fang",
            name = "Crimson Kukri Fang",
            slot = EquipSlot.WEAPON,
            atkBonus = 16,
            critChancePct = 28,
            priceCopper = 820,
            iconKey = "crimson_kukri_fang",
            weaponStyle = WeaponStyle.KUKRI,
            loreText = "SECRET REWARD: Elsa's prized curved blade, shattered from her grasp on Night One before a single death."
        ),
        EquipmentDef(
            id = "roms_giant_maul",
            name = "Old Man Rom's War Club",
            slot = EquipSlot.WEAPON,
            atkBonus = 14,
            critChancePct = 18,
            priceCopper = 640,
            iconKey = "roms_giant_maul",
            weaponStyle = WeaponStyle.PIPE,
            loreText = "SECRET REWARD: Iron-studded giant's club gifted by Old Man Rom for saving both him and Felt in Loop 2."
        ),
        EquipmentDef(
            id = "felt_wind_scarf",
            name = "Felt's Gale Scarf",
            slot = EquipSlot.ACCESSORY,
            atkBonus = 5,
            defBonus = 4,
            mpBonus = 20,
            priceCopper = 580,
            iconKey = "felt_wind_scarf",
            staminaRegenBonus = true,
            shopDiscountFlag = true,
            loreText = "SECRET REWARD: Sun-gold scarf tossed to Subaru by a grateful Felt after surviving the cellar ambush together."
        ),
        EquipmentDef(
            id = "witch_defier_signet",
            name = "Signet of the Defied Loop",
            slot = EquipSlot.ACCESSORY,
            atkBonus = 6,
            defBonus = 6,
            mpBonus = 30,
            priceCopper = 680,
            iconKey = "witch_defier_signet",
            staminaRegenBonus = true,
            loreText = "SECRET REWARD: Amethyst ring bestowed in awe for driving off the Bowel Hunter without Reinhard's blade."
        ),
        EquipmentDef(
            id = "zero_death_crown",
            name = "Unbroken Timeline Crown",
            slot = EquipSlot.ACCESSORY,
            atkBonus = 8,
            defBonus = 8,
            mpBonus = 35,
            priceCopper = 1200,
            iconKey = "zero_death_crown",
            staminaRegenBonus = true,
            shopDiscountFlag = true,
            loreText = "LEGENDARY MIRACLE: Earned by clearing all of Arc 1 with ZERO deaths. Return by Death never once awoke."
        )
    ).associateBy { it.id }

    fun get(id: String?): EquipmentDef? = id?.let { all[it] }

    /** Computes combined stat bonuses for the active character's equipped map. */
    fun computeStats(
        character: PlayableCharacterId,
        equipped: Map<EquipSlot, String>
    ): DerivedEquipStats {
        var atk = 0
        var def = 0
        var crit = 0
        var mp = 0
        var spellPow = 0
        var style = WeaponStyle.FISTS
        var staminaBonus = false
        var discount = false

        val isMage = character.isMageRole()
        for ((slot, itemId) in equipped) {
            val item = all[itemId] ?: continue
            if (slot == EquipSlot.WEAPON) {
                style = item.weaponStyle
                if (isMage) {
                    // Canon mage conversion: weapon atkBonus bolsters mana & spirit arts power
                    mp += item.atkBonus * 4
                    spellPow += item.atkBonus
                } else {
                    atk += item.atkBonus
                }
            } else {
                atk += item.atkBonus
            }
            def += item.defBonus
            crit += item.critChancePct
            mp += item.mpBonus
            if (item.staminaRegenBonus) staminaBonus = true
            if (item.shopDiscountFlag) discount = true
        }
        return DerivedEquipStats(
            atkBonus = atk,
            defBonus = def,
            critChancePct = crit.coerceIn(0, 60),
            mpBonus = mp,
            spellPowerBonus = spellPow,
            weaponStyle = style,
            hasStaminaRegenBonus = staminaBonus,
            hasShopDiscount = discount
        )
    }

    /** Converts an EquipmentDef into a matching InventoryItem for satchel/shop display. */
    fun toInventoryItem(def: EquipmentDef, qty: Int = 1): InventoryItem {
        val cat = when (def.slot) {
            EquipSlot.WEAPON -> ItemCategory.WEAPON
            EquipSlot.ARMOR -> ItemCategory.ARMOR
            EquipSlot.ACCESSORY -> ItemCategory.ACCESSORY
        }
        val statLine = buildList {
            if (def.atkBonus > 0) add("+${def.atkBonus} ATK")
            if (def.defBonus > 0) add("+${def.defBonus} DEF")
            if (def.critChancePct > 0) add("+${def.critChancePct}% CRIT")
            if (def.mpBonus > 0) add("+${def.mpBonus} MP")
            if (def.staminaRegenBonus) add("+10% STAM")
            if (def.shopDiscountFlag) add("-5% SHOP")
        }.joinToString(" • ")
        return InventoryItem(
            id = def.id,
            name = def.name,
            description = if (statLine.isNotEmpty()) "$statLine — ${def.loreText}" else def.loreText,
            category = cat,
            quantity = qty,
            priceCopper = def.priceCopper
        )
    }
}
