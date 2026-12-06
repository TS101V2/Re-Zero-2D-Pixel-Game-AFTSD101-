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

    /** Returns true for magic-focused allies whose equipped weapon bonus converts into spell power/MP. */
    fun isMageRole(): Boolean = this != SUBARU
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
    ROSWALL_COURTYARD("Roswaal Manor Courtyard", "Maid Gardens & Sanctuary Gate", "manor"),
    KONBINI_STORE("Late-Night Konbini", "Convenience Store — Japan", "inn")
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
                h >= 6f && h < 12f -> MORNING
                h >= 12f && h < 17f -> AFTERNOON
                h >= 17f && h < 20f -> DUSK
                else -> NIGHT
            }
        }
    }
}

enum class AnimState {
    IDLE, WALK, RUN, ATTACK, KICK, GUARD, PUSH, DODGE, INTERACT, HURT, DEAD,
    TALK, GESTURE, JUMP, FALL, GET_UP, CAST
}

enum class CombatActionState {
    LOCOMOTION,
    ATTACK_WINDUP,
    ATTACK_STRIKE,
    ATTACK_RECOVERY,
    KICK_WINDUP,
    KICK_STRIKE,
    KICK_RECOVERY,
    PARRY_WINDOW,
    GUARD_HOLD,
    GUARD_BREAK,
    PUSH_SHOVE,
    GRABBED,
    DODGE_DASH,
    BLOCK_STANCE,
    HURT_RECOIL,
    DEAD
}

/** Discrete player inputs produced by the Circular Action Ring or keyboard bindings. */
enum class PlayerCombatInput {
    PUNCH_TAP,
    PUNCH_CHARGED,
    KICK,
    GUARD_TAP,
    GUARD_HOLD_RELEASE,
    PUSH,
    MAGIC
}

/** Style grade shown on the top-right Combo Counter HUD. */
enum class ComboGrade(val label: String, val colorHex: Long) {
    D("D", 0xFFB0BEC5),
    C("C", 0xFF7BE3FF),
    B("B", 0xFF5CE6A0),
    A("A", 0xFFFFB74D),
    S("S", 0xFFFF5277);

    companion object {
        fun fromHits(hits: Int): ComboGrade = when {
            hits >= 12 -> S
            hits >= 8 -> A
            hits >= 5 -> B
            hits >= 3 -> C
            else -> D
        }
    }
}

/** Special hit/state properties attached to data-driven ComboNodes. */
enum class MoveEffect {
    LAUNCHER,
    KNOCKDOWN,
    GUARD_BREAK,
    STAGGER,
    WALL_SPLAT,
    UNBLOCKABLE,
    ARMOR,
    RIPOSTE_ENABLED
}

/** Supported cancel routes out of a ComboNode. */
enum class CancelType {
    DODGE_CANCEL,
    GUARD_CANCEL,
    COMBO_CANCEL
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
    CONSUMABLE, QUEST, WEAPON, ARMOR, ACCESSORY, TRADE, MEMORY_RELIC
}

enum class EnemyArchetype {
    ALLEY_THUG,
    SLUM_BRUTE,
    WOLGARM_PUP,
    WOLGARM_ALPHA,
    ELSA_BOSS
}

/** High-level AI state selected by per-archetype brains. */
enum class EnemyIntent {
    IDLE,
    CIRCLE_FLANK,
    APPROACH,
    PURSUIT_SPRINT,
    GAP_CLOSER_LUNGE,
    WINDUP_ATTACK,
    ACTIVE_STRIKE,
    GUARD_STANCE,
    PARRY_STANCE,
    BACKDASH,
    RETREAT_FEINT,
    STAGGERED,
    AIRBORNE,
    WINDED
}

/** Fairness classification governing enemy telegraph flash color & minimum windup. */
enum class AttackClass {
    NORMAL,
    GUARD_BREAK,
    UNBLOCKABLE,
    GRAB
}

/** Visual urgency cue rendered on WorldCanvasView before an enemy hit connects. */
enum class TelegraphLevel {
    NONE,
    WHITE_YELLOW,
    AMBER_BREAK,
    RED_UNBLOCKABLE,
    RED_GRAB_BANG,
    BLUE_PARRY,
    GOLD_WINDED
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
    BUILDING_TERRACOTTA_TAVERN,
    BUILDING_SLATE_GUILD,
    BUILDING_CATHEDRAL_KEEP,
    BUILDING_BLUE_WATCHTOWER,
    BUILDING_BLACKSMITH_FORGE,
    BUILDING_TWIN_GABLE,
    BUILDING_STONE_BARRACKS,
    BUILDING_THATCHED_COTTAGE,
    BUILDING_CARVED_HALL,
    BUILDING_BROWN_COTTAGE,
    BUILDING_ARCH_GATEHOUSE,
    BUILDING_CLOCK_SPIRE,
    BUILDING_ROYAL_PALACE,
    BUILDING_GAZEBO_BLUE,
    STALL_CARAVAN_WAGON,
    STALL_CANVAS_BOOTH,
    STALL_ARMORY_TENT,
    STALL_FLORIST_CANOPY,
    STALL_APPA_WAGON,
    STALL_TEA_PINK,
    STALL_AWNING_ORANGE,
    STATUE_WINGED,
    STATUE_LION,
    ROYAL_BANNER_BLUE,
    STONE_BALUSTRADE,
    FLOWERBED_RECT,
    GATE_ARCH_PIER,
    WISHING_WELL,
    TREE_LUSH,
    TREE_PINE,
    TREE_CYPRESS,
    IRON_STREETLAMP,
    BRAZIER_PILLAR,
    HAY_WOODPILE,
    ROYAL_STATUE,
    FLOWER_CART,
    SLUM_SHACK,
    ALLEY_DEBRIS,
    LOOT_HOUSE_EXT,
    ROYAL_BANNER,
    TAVERN_COUNTER,
    ROSE_ARCH,
    WOOD_TABLE,
    BOOKSHELF,
    RUG_CARPET,
    BUSH_CLUSTER,
    ROCK_MOSS,
    WOOD_FENCE,
    CLOTHESLINE,
    MUSHROOM_LOG,
    KONBINI_SHELF,
    KONBINI_FRIDGE,
    KONBINI_COUNTER,
    KONBINI_BAG,
    KONBINI_SLIDING_DOOR,
    KONBINI_WINDOW_WALL,
    KONBINI_BACK_SHELF,
    KONBINI_FREEZER,
    KONBINI_MAGAZINE_RACK,
    KONBINI_COFFEE_TRASH,
    KONBINI_EAT_IN,
    KONBINI_SIGN_BOARD,
    INSIGNIA_RELIC
}

enum class ScreenRoute {
    BOOTUP,
    MAIN_MENU,
    PLAYING,
    RETURN_BY_DEATH
}
