package com.example.game.model

enum class Direction8(val dx: Float, val dy: Float, val index: Int) {
    S(0f, 1f, 0),
    SW(-0.7071f, 0.7071f, 1),
    W(-1f, 0f, 2),
    NW(-0.7071f, -0.7071f, 3),
    N(0f, -1f, 4),
    NE(0.7071f, -0.7071f, 5),
    E(1f, 0f, 6),
    SE(0.7071f, 0.7071f, 7);

    companion object {
        fun fromVector(vx: Float, vy: Float, fallback: Direction8 = S): Direction8 {
            if (vx * vx + vy * vy < 0.04f) return fallback
            val angle = kotlin.math.atan2(vy.toDouble(), vx.toDouble())
            val deg = Math.toDegrees(angle).let { if (it < 0) it + 360.0 else it }
            return when {
                deg >= 337.5 || deg < 22.5 -> E
                deg < 67.5 -> SE
                deg < 112.5 -> S
                deg < 157.5 -> SW
                deg < 202.5 -> W
                deg < 247.5 -> NW
                deg < 292.5 -> N
                else -> NE
            }
        }
    }
}

enum class PlayableCharacterId(
    val displayName: String,
    val title: String,
    val maxHp: Int,
    val maxMp: Int,
    val speed: Float,
    val attackPower: Int,
    val specialName: String,
    val specialCost: Int,
    val accentColorHex: Long
) {
    SUBARU("Subaru Natsuki", "Returner in Tracksuit", 100, 40, 118f, 14, "Tactical Shamac", 20, 0xFFF57C2A),
    EMILIA("Emilia", "Silver Spirit User", 120, 120, 115f, 22, "Icicle Barrage", 25, 0xFF7BE3FF),
    REM("Rem", "Oni Maid", 150, 80, 126f, 30, "Huma Surge", 25, 0xFF5FA8FF),
    RAM("Ram", "Wind Prodigy", 110, 110, 130f, 24, "El Fura Cyclone", 25, 0xFFFF82B2),
    BEATRICE("Beatrice", "Great Spirit of Yin", 115, 160, 108f, 28, "Minya & Shamac", 30, 0xFFD06BFF);

    fun effectiveDisplayName(emiliaRevealed: Boolean): String =
        if (this == EMILIA && !emiliaRevealed) "Satella" else displayName
}

enum class NpcId(val displayName: String, val role: String) {
    EMILIA("Emilia", "Silver-Haired Spirit Arts User"),
    PUCK("Puck", "Great Spirit of Fire"),
    KADOMON("Kadomon Risch", "Royal Capital Fruit Vendor"),
    PLUM("Plum Risch", "Kadomon's Daughter"),
    FELT("Felt", "Slums Thief"),
    ROM("Old Man Rom", "Loot Cellar Broker"),
    REINHARD("Reinhard van Astrea", "Sword Saint & Royal Guard"),
    ELSA("Elsa Granhiert", "The Bowel Hunter"),
    TON("Ton", "Back Alley Thug"),
    CHIN("Chin", "Back Alley Thug"),
    KAN("Kan", "Back Alley Thug"),
    REM("Rem", "Roswaal Manor Maid"),
    RAM("Ram", "Roswaal Manor Head Maid"),
    BEATRICE("Beatrice", "Librarian of the Forbidden Library"),
    INNKEEPER("Martha", "Lugunica Innkeeper"),
    GUARD("Royal Guard", "Capital Gate Sentry"),
    MERCHANT("Bazaar Merchant", "Capital Apothecary");

    fun effectiveDisplayName(emiliaRevealed: Boolean): String =
        if (this == EMILIA && !emiliaRevealed) "Satella" else displayName
}

enum class MapId(
    val displayName: String,
    val subtitle: String,
    val ambientTheme: String
) {
    ROYAL_PLAZA("Royal Capital Plaza", "Fountain Square & Market Street", "plaza"),
    BACK_ALLEY("Lugunica Back Alley", "Shadowed Side Streets", "alley"),
    SLUMS_DISTRICT("Slums District", "Outskirts & Canal Crossing", "slums"),
    LOOT_CELLAR("Old Man Rom's Loot Cellar", "Dim Tavern & Fence Interior", "cellar"),
    CAPITAL_INN("Silver Dragon Inn", "Warm Hearth & Guest Quarters", "inn"),
    FOREST_PATH("Lugunica Forest Trail", "Mabeast Woods & River Bridge", "forest"),
    ROSWALL_COURTYARD("Roswaal Manor Courtyard", "Maid Gardens & Sanctuary Gate", "manor")
}

enum class WeatherType(val label: String) {
    CLEAR("Clear"),
    LIGHT_RAIN("Drizzle"),
    HEAVY_RAIN("Storm"),
    FOG("Mist"),
    MANA_SNOW("Mana Snow")
}

enum class TimePhase(val label: String, val startHour: Float) {
    MORNING("Morning", 7f),
    AFTERNOON("Afternoon", 13f),
    DUSK("Dusk", 17.5f),
    NIGHT("Night", 20.5f);

    companion object {
        fun fromHour(hour: Float): TimePhase {
            val h = ((hour % 24f) + 24f) % 24f
            return when {
                h in 6f..11.99f -> MORNING
                h in 12f..16.99f -> AFTERNOON
                h in 17f..19.99f -> DUSK
                else -> NIGHT
            }
        }
    }
}

enum class AnimState {
    IDLE, WALK, RUN, ATTACK, DODGE, INTERACT, HURT, DEAD
}

enum class CombatActionState {
    LOCOMOTION,
    ATTACK_WINDUP,
    ATTACK_STRIKE,
    ATTACK_RECOVERY,
    DODGE_DASH,
    BLOCK_STANCE,
    HURT_RECOIL,
    DEAD
}

enum class PropAngle {
    FRONT,
    ISO_SW,
    ISO_SE
}

enum class QuestStatus {
    ACTIVE, COMPLETED, FAILED_LOOP
}

enum class ItemCategory {
    CONSUMABLE, QUEST, WEAPON, MEMORY_RELIC
}

enum class EnemyArchetype {
    ALLEY_THUG,
    SLUM_BRUTE,
    WOLGARM_PUP,
    ELSA_BOSS
}

enum class PropType {
    CHEST,
    CAMPFIRE,
    TORCH,
    LANTERN,
    DOOR_PORTAL,
    SHOP_STALL,
    INN_COUNTER,
    NOTICE_BOARD,
    SAVE_CRYSTAL,
    ABBLE_CRATE,
    GARDEN_FLOWER,
    STALL_ABBLE,
    STALL_POTION,
    POTTED_PLANT,
    WOOD_BENCH,
    BARREL,
    CRATE,
    SIGNPOST,
    FOUNTAIN_PLAZA,
    BUILDING_RED_INN,
    BUILDING_BLUE_SHOP,
    BUILDING_MANOR,
    TREE_LUSH
}

enum class ScreenRoute {
    MAIN_MENU,
    PLAYING,
    RETURN_BY_DEATH
}
