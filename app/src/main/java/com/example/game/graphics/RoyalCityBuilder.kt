package com.example.game.graphics

import com.example.game.model.MapId
import com.example.game.model.PropAngle
import com.example.game.model.PropType
import com.example.game.model.WorldProp

/**
 * Modular generator for Lugunica's massive 96x68 (3,072 x 2,176 px) medieval Royal Capital City.
 *
 * Arranged into 8 richly differentiated, fully interconnected neighborhoods inspired by classic
 * European fantasy RPG cities:
 *  - North Royal Citadel & Cathedral Keep (with navigable Royal Hedge Labyrinth)
 *  - Grand Central Fountain Plaza (player spawn, Kadomon, Crimson Caravan Wagon, Royal Tea)
 *  - West-Center Enclosed Monumental Statue Square (Silver Dragon Inn, Royal Tailor, corner lamps)
 *  - NW Apothecary, Notary & Twin-Gable Maze Quarter (Apothecary stall, Merchant NPC, barrel alleys)
 *  - NE Blacksmith Forge & Knight Barracks Quarter (across the vertical canal & flaming braziers)
 *  - SW Golden Thatched-Roof Bakery Village (cozy thatched cottages, café yard, Bakery stall)
 *  - SE Cypress Angel-Statue Terrace (twin statues ringed by slender cypresses, Florist & Curio)
 *  - South Canal Rampart Park & Wharf (dual canals, waterfall sluice, Provisions stall, 3 parks)
 */
object RoyalCityBuilder {

    const val WIDTH = 96
    const val HEIGHT = 68

    // Key canonical world coordinates (32 px per tile)
    const val SPAWN_X = 1536f // tile 48
    const val SPAWN_Y = 1184f // tile 37
    const val FOUNTAIN_X = 1536f // tile 48
    const val FOUNTAIN_Y = 1056f // tile 33

    const val WEST_GATE_X = 48f // tile 1
    const val WEST_GATE_Y = 1136f // tile 35
    const val WEST_GATE_RETURN_X = 112f // tile 3.5

    const val EAST_GATE_X = 3024f // tile 94
    const val EAST_GATE_Y = 1136f // tile 35
    const val EAST_GATE_RETURN_X = 2944f // tile 92

    const val INN_DOOR_X = 816f // tile 25.5
    const val INN_DOOR_Y = 912f // tile 28.5
    const val INN_EXIT_Y = 944f // tile 29.5

    data class DistrictLabel(
        val name: String,
        val shortName: String,
        val tileX: Int,
        val tileY: Int
    )

    val districtLabels: List<DistrictLabel> = listOf(
        DistrictLabel("PALACE CITADEL", "CITADEL", 48, 10),
        DistrictLabel("APOTHECARY QUARTER", "APOTHECARY", 15, 13),
        DistrictLabel("BLACKSMITH FORGE", "FORGE & BARRACKS", 82, 14),
        DistrictLabel("MONUMENT SQUARE", "MONUMENT SQ.", 25, 34),
        DistrictLabel("FOUNTAIN PLAZA", "FOUNTAIN PLAZA", 48, 34),
        DistrictLabel("BAKERY VILLAGE", "BAKERY (SW)", 14, 48),
        DistrictLabel("CYPRESS TERRACE", "CYPRESS (SE)", 82, 41),
        DistrictLabel("CANAL WHARF PARK", "CANAL WHARF", 48, 61)
    )

    fun districtNameAt(wx: Float, wy: Float): String {
        val tx = (wx / 32f).toInt().coerceIn(0, WIDTH - 1)
        val ty = (wy / 32f).toInt().coerceIn(0, HEIGHT - 1)
        return when {
            ty >= 56 -> when {
                tx < 30 -> "WEST CANAL PARK"
                tx > 68 -> "WATERFALL GARDENS"
                else -> "CANAL WHARF PARK"
            }
            ty <= 21 && tx in 30..65 -> "PALACE CITADEL"
            tx >= 69 && ty <= 27 -> "BLACKSMITH FORGE"
            tx >= 69 -> "CYPRESS TERRACE"
            tx <= 29 && ty <= 24 -> "APOTHECARY QUARTER"
            tx <= 34 && ty >= 43 -> "BAKERY VILLAGE"
            tx in 16..34 && ty in 25..42 -> "MONUMENT SQUARE"
            tx < 16 && ty in 25..42 -> "WEST GATE WARD"
            else -> "FOUNTAIN PLAZA"
        }
    }

    private fun tx(t: Int): Float = t * 32f + 16f
    private fun ty(t: Int): Float = t * 32f + 16f

    private data class BldgSpec(
        val id: String,
        val type: PropType,
        val col: Int, // center-left tile X of footprint
        val row: Int, // bottom row tile Y of footprint
        val fw: Int,  // footprint width in tiles
        val fh: Int,  // footprint height in tiles
        val label: String,
        val angle: PropAngle = PropAngle.FRONT
    )

    // All placed city buildings (46 buildings spanning ALL 15 distinct PropType archetypes!)
    private val buildings: List<BldgSpec> = listOf(
        // --- 1. NORTH PALACE CITADEL & CATHEDRAL KEEP (ty 2..7) ---
        BldgSpec("bldg_cathedral", PropType.BUILDING_CATHEDRAL_KEEP, 46, 5, 5, 2, "Lugunica Royal Cathedral", PropAngle.FRONT),
        BldgSpec("bldg_palace_w", PropType.BUILDING_MANOR, 36, 5, 4, 2, "West Royal Wing", PropAngle.ISO_SW),
        BldgSpec("bldg_palace_e", PropType.BUILDING_MANOR, 56, 5, 4, 2, "East Royal Wing", PropAngle.ISO_SE),
        BldgSpec("bldg_tower_nw_cit", PropType.BUILDING_BLUE_WATCHTOWER, 31, 6, 2, 2, "Citadel West Spire", PropAngle.ISO_SW),
        BldgSpec("bldg_tower_ne_cit", PropType.BUILDING_BLUE_WATCHTOWER, 62, 6, 2, 2, "Citadel East Spire", PropAngle.ISO_SE),
        BldgSpec("bldg_clock_cit", PropType.BUILDING_CLOCK_SPIRE, 60, 14, 3, 2, "Royal Bell & Clock Tower", PropAngle.FRONT),
        BldgSpec("bldg_gate_cit", PropType.BUILDING_ARCH_GATEHOUSE, 47, 22, 3, 1, "Citadel South Gatehouse", PropAngle.FRONT),

        // --- 2. GRAND CENTRAL FOUNTAIN PLAZA RIM (tx 36..61, ty 23..44) ---
        BldgSpec("bldg_plaza_tavern", PropType.BUILDING_TERRACOTTA_TAVERN, 37, 25, 4, 2, "Golden Dragon Tavern", PropAngle.ISO_SW),
        BldgSpec("bldg_plaza_guild", PropType.BUILDING_SLATE_GUILD, 52, 25, 4, 2, "Capital Notary & Guild", PropAngle.FRONT),
        BldgSpec("bldg_plaza_carved_e", PropType.BUILDING_CARVED_HALL, 59, 30, 4, 2, "Sunlit Merchant Hall", PropAngle.ISO_SE),
        BldgSpec("bldg_plaza_spire_e", PropType.BUILDING_CLOCK_SPIRE, 60, 41, 3, 2, "Grand Trade Clock Spire", PropAngle.ISO_SE),
        BldgSpec("bldg_plaza_twin_sw", PropType.BUILDING_TWIN_GABLE, 37, 45, 4, 2, "Plaza Twin Townhouses", PropAngle.ISO_SW),
        BldgSpec("bldg_plaza_slate_se", PropType.BUILDING_SLATE_GUILD, 53, 45, 4, 2, "Magistrate Rowhouse", PropAngle.ISO_SE),
        BldgSpec("bldg_plaza_arch_s", PropType.BUILDING_ARCH_GATEHOUSE, 46, 49, 4, 1, "Canal Bridge Gatehouse", PropAngle.FRONT),

        // --- 3. WEST-CENTER ENCLOSED MONUMENT SQUARE (Ref 4 layout, tx 18..33, ty 26..42) ---
        BldgSpec("bldg_inn_main", PropType.BUILDING_RED_INN, 24, 27, 3, 2, "Silver Dragon Inn", PropAngle.FRONT),
        BldgSpec("bldg_mon_twin_nw", PropType.BUILDING_TWIN_GABLE, 17, 27, 4, 2, "West Square Gables", PropAngle.ISO_SW),
        BldgSpec("bldg_mon_arch_ne", PropType.BUILDING_ARCH_GATEHOUSE, 30, 27, 3, 1, "North Square Archway", PropAngle.FRONT),
        BldgSpec("bldg_mon_brown_w", PropType.BUILDING_BROWN_COTTAGE, 14, 32, 3, 2, "Cobbler Alley Cottage", PropAngle.ISO_SW),
        BldgSpec("bldg_mon_barracks_w", PropType.BUILDING_STONE_BARRACKS, 14, 40, 3, 2, "Square Watch House", PropAngle.ISO_SW),
        BldgSpec("bldg_mon_blue_e", PropType.BUILDING_BLUE_SHOP, 33, 31, 3, 2, "Astrolabe Curio Shop", PropAngle.ISO_SW),
        BldgSpec("bldg_mon_brown_s", PropType.BUILDING_BROWN_COTTAGE, 18, 43, 3, 2, "South Square Cottage", PropAngle.FRONT),
        BldgSpec("bldg_mon_thatch_se", PropType.BUILDING_THATCHED_COTTAGE, 29, 43, 4, 2, "Golden Straw Millhouse", PropAngle.ISO_SE),

        // --- 4. NW APOTHECARY, NOTARY & TWIN-GABLE MAZE QUARTER (tx 2..29, ty 2..23) ---
        // (Keeps tx 12..21, ty 12..16 wide-open walkable courtyard so 512f,448f & 536f,448f are free!)
        BldgSpec("bldg_nw_tavern", PropType.BUILDING_TERRACOTTA_TAVERN, 3, 5, 4, 2, "Amber Mug Tavern", PropAngle.FRONT),
        BldgSpec("bldg_nw_slate", PropType.BUILDING_SLATE_GUILD, 10, 5, 4, 2, "Herbalist Guildhall", PropAngle.ISO_SW),
        BldgSpec("bldg_nw_barracks", PropType.BUILDING_STONE_BARRACKS, 18, 5, 3, 2, "North Gate Barracks", PropAngle.FRONT),
        BldgSpec("bldg_nw_blue_front", PropType.BUILDING_BLUE_SHOP, 24, 5, 3, 2, "Sapphire Scroll Shop", PropAngle.FRONT),
        BldgSpec("bldg_nw_twin_1", PropType.BUILDING_TWIN_GABLE, 3, 14, 4, 2, "High Street Twin Gables", PropAngle.ISO_SW),
        BldgSpec("bldg_nw_inn_sw", PropType.BUILDING_RED_INN, 23, 13, 3, 2, "Crimson Lantern Inn", PropAngle.ISO_SW),
        BldgSpec("bldg_nw_brown_1", PropType.BUILDING_BROWN_COTTAGE, 8, 20, 3, 2, "Apothecary Annex", PropAngle.ISO_SE),
        BldgSpec("bldg_nw_carved", PropType.BUILDING_CARVED_HALL, 15, 21, 4, 2, "Vintner's Guild Hall", PropAngle.FRONT),
        BldgSpec("bldg_nw_barracks_2", PropType.BUILDING_STONE_BARRACKS, 24, 21, 3, 2, "City Bailiff Keep", PropAngle.ISO_SE),

        // --- 5. WEST GATE WARD (tx 2..12, ty 25..42) ---
        BldgSpec("bldg_wg_tower", PropType.BUILDING_BLUE_WATCHTOWER, 4, 28, 2, 2, "West Gate North Tower", PropAngle.ISO_SW),
        BldgSpec("bldg_wg_barracks", PropType.BUILDING_STONE_BARRACKS, 8, 28, 3, 2, "West Gate Guardhouse", PropAngle.FRONT),
        BldgSpec("bldg_wg_tower_s", PropType.BUILDING_BLUE_WATCHTOWER, 4, 40, 2, 2, "West Gate South Tower", PropAngle.ISO_SE),
        BldgSpec("bldg_wg_brown", PropType.BUILDING_BROWN_COTTAGE, 8, 40, 3, 2, "Gatekeeper's Lodge", PropAngle.ISO_SW),

        // --- 6. NE BLACKSMITH FORGE & KNIGHT BARRACKS (Ref 1 right, tx 70..93, ty 2..26) ---
        BldgSpec("bldg_ne_tower", PropType.BUILDING_BLUE_WATCHTOWER, 71, 6, 2, 2, "Canal Watchtower", PropAngle.ISO_SW),
        BldgSpec("bldg_ne_forge_1", PropType.BUILDING_BLACKSMITH_FORGE, 76, 6, 5, 2, "Grand Royal Forge", PropAngle.FRONT),
        BldgSpec("bldg_ne_barracks", PropType.BUILDING_STONE_BARRACKS, 88, 6, 3, 2, "Knight Order Barracks", PropAngle.ISO_SE),
        BldgSpec("bldg_ne_forge_2", PropType.BUILDING_BLACKSMITH_FORGE, 71, 16, 5, 2, "Ironcrest Anvil Hall", PropAngle.ISO_SE),
        BldgSpec("bldg_ne_inn_se", PropType.BUILDING_RED_INN, 80, 16, 3, 2, "Steel & Ale Tavern", PropAngle.ISO_SE),
        BldgSpec("bldg_ne_brown", PropType.BUILDING_BROWN_COTTAGE, 88, 15, 3, 2, "Armorer's Quarters", PropAngle.FRONT),
        BldgSpec("bldg_ne_twin", PropType.BUILDING_TWIN_GABLE, 74, 23, 4, 2, "Smithy Row Townhouses", PropAngle.FRONT),
        BldgSpec("bldg_ne_slate", PropType.BUILDING_SLATE_GUILD, 84, 23, 4, 2, "Foundry Assay Office", PropAngle.ISO_SE),

        // --- 7. SW GOLDEN THATCHED-ROOF BAKERY VILLAGE (tx 2..33, ty 44..52) ---
        BldgSpec("bldg_sw_thatch_1", PropType.BUILDING_THATCHED_COTTAGE, 3, 47, 4, 2, "Golden Crust Bakehouse", PropAngle.FRONT),
        BldgSpec("bldg_sw_thatch_2", PropType.BUILDING_THATCHED_COTTAGE, 14, 47, 4, 2, "Miller's Thatched Home", PropAngle.ISO_SW),
        BldgSpec("bldg_sw_tavern", PropType.BUILDING_TERRACOTTA_TAVERN, 22, 49, 4, 2, "Warm Hearth Café", PropAngle.ISO_SE),
        BldgSpec("bldg_sw_blue_se", PropType.BUILDING_BLUE_SHOP, 31, 49, 3, 2, "Spice & Flour Depot", PropAngle.ISO_SE),

        // --- 8. SE CYPRESS ANGEL-STATUE TERRACE (Ref 3 layout, tx 70..93, ty 28..52) ---
        BldgSpec("bldg_se_carved_n", PropType.BUILDING_CARVED_HALL, 73, 30, 4, 2, "Golden Fascia Pavilion", PropAngle.FRONT),
        BldgSpec("bldg_se_tavern", PropType.BUILDING_TERRACOTTA_TAVERN, 83, 30, 4, 2, "Sunbeam Terrace Inn", PropAngle.ISO_SE),
        BldgSpec("bldg_se_clock", PropType.BUILDING_CLOCK_SPIRE, 71, 42, 3, 2, "Garden Chime Spire", PropAngle.ISO_SW),
        BldgSpec("bldg_se_carved_s", PropType.BUILDING_CARVED_HALL, 87, 41, 4, 2, "Botanist's Guild Hall", PropAngle.ISO_SE),
        BldgSpec("bldg_se_blue", PropType.BUILDING_BLUE_SHOP, 72, 50, 3, 2, "Velvet Ribbon Boutique", PropAngle.ISO_SW),
        BldgSpec("bldg_se_thatch", PropType.BUILDING_THATCHED_COTTAGE, 81, 50, 4, 2, "Gardener's Cottage", PropAngle.FRONT)
    )

    fun buildRows(): List<String> {
        val g = Array(HEIGHT) { CharArray(WIDTH) { 'c' } }

        fun fill(x0: Int, y0: Int, x1: Int, y1: Int, ch: Char) {
            for (y in y0.coerceIn(0, HEIGHT - 1)..y1.coerceIn(0, HEIGHT - 1)) {
                for (x in x0.coerceIn(0, WIDTH - 1)..x1.coerceIn(0, WIDTH - 1)) {
                    g[y][x] = ch
                }
            }
        }

        // Outer fortified city stone walls
        fill(0, 0, WIDTH - 1, 0, '#')
        fill(0, HEIGHT - 1, WIDTH - 1, HEIGHT - 1, '#')
        fill(0, 0, 0, HEIGHT - 1, '#')
        fill(WIDTH - 1, 0, WIDTH - 1, HEIGHT - 1, '#')

        // Soft grass lawns & garden beds in scenic zones
        fill(31, 7, 64, 20, '.') // Palace Citadel garden lawn
        fill(1, 56, 94, 66, '.') // South Canal Park lawn (Ref 1)
        fill(74, 37, 86, 46, '.') // SE Cypress Angel-Statue square garden (Ref 3)
        fill(2, 43, 35, 52, '.') // SW Bakery Village grassy lanes

        // Wildflower meadow accents
        fill(4, 59, 11, 61, ',')
        fill(22, 58, 29, 60, ',')
        fill(33, 60, 38, 63, ',')
        fill(57, 60, 62, 63, ',')
        fill(71, 59, 75, 62, ',')
        fill(84, 59, 91, 63, ',')
        fill(75, 38, 76, 45, ',')
        fill(84, 38, 85, 45, ',')
        fill(3, 49, 6, 51, ',')

        // --- MASTER ROAD & PLAZA NETWORK (generous gold & cobble avenues) ---
        // Grand Central Fountain Plaza (gold plaza tiles framed by cobble)
        fill(36, 26, 61, 44, 'c')
        fill(40, 28, 56, 41, 'g')
        fill(44, 30, 52, 39, 'c')
        fill(46, 31, 50, 36, 'g')

        // Enclosed Monumental Statue Square (West-Center, Ref 4 layout)
        fill(17, 28, 33, 41, 'c')
        fill(20, 30, 30, 39, 'g')
        fill(22, 32, 28, 37, 'c')
        fill(24, 33, 26, 36, 'g')

        // Grand E-W Boulevard (3 tiles wide from West Gate to East Gate!)
        fill(1, 34, 94, 36, 'g')

        // Grand N-S Royal Avenue (Cathedral -> Fountain -> South Wharf Park)
        fill(47, 6, 49, 64, 'g')

        // Secondary N-S & E-W city streets linking all 8 neighborhoods
        fill(1, 9, 94, 10, 'c')    // Upper North Avenue (through Apothecary & Forge)
        fill(1, 18, 94, 19, 'c')   // Mid-North Crossroad
        fill(1, 24, 94, 25, 'c')   // Plaza North Boulevard
        fill(1, 43, 94, 44, 'c')   // South Bazaar Boulevard
        fill(1, 48, 94, 49, 'c')   // Lower Bakery / Terrace Lane
        fill(1, 51, 94, 52, 'c')   // Canal Promenade
        fill(12, 2, 13, 52, 'c')   // West Apothecary N-S Street
        fill(21, 2, 22, 52, 'c')   // Monument West N-S Street
        fill(29, 2, 30, 52, 'c')   // Citadel West N-S Street
        fill(35, 2, 36, 52, 'c')   // Fountain West N-S Street
        fill(63, 2, 65, 52, 'c')   // Canal West Embankment
        fill(69, 2, 70, 52, 'c')   // Canal East Embankment
        fill(78, 2, 79, 52, 'c')   // Forge / Cypress Mid Avenue
        fill(86, 2, 87, 52, 'c')   // East Wall Avenue

        // South Canal Park stone walkways
        fill(10, 61, 63, 62, 'c')
        fill(14, 56, 16, 63, 'c')
        fill(46, 56, 49, 64, 'g')
        fill(74, 61, 86, 62, 'c')
        fill(78, 56, 80, 63, 'c')

        // Cypress Statue Square interior stone walkways (keeps Ref 3 lawn & twin statues bordered)
        fill(77, 39, 83, 44, 'g')
        fill(79, 36, 81, 47, 'c')

        // NW unit-test guaranteed open cobblestone square around (512f, 448f) = tile (16, 14)
        fill(12, 12, 21, 16, 'c')

        // --- NAVIGABLE NORTH PALACE HEDGE LABYRINTH (ty 9..19, tx 33..58) ---
        fill(33, 9, 58, 9, 'H')
        fill(33, 19, 58, 19, 'H')
        fill(33, 9, 33, 19, 'H')
        fill(58, 9, 58, 19, 'H')
        fill(38, 12, 53, 12, 'H')
        fill(38, 16, 53, 16, 'H')
        fill(38, 12, 38, 16, 'H')
        fill(53, 12, 53, 16, 'H')
        // Labyrinth archways & navigable lanes (clear multi-path maze!)
        fill(47, 9, 49, 19, 'g')   // Central Royal Processional Walk
        fill(33, 14, 38, 14, 'c')  // West maze entrance
        fill(53, 14, 58, 14, 'c')  // East maze entrance
        fill(42, 9, 43, 12, 'c')   // NW inner turn
        fill(50, 16, 51, 19, 'c')  // SE inner turn
        fill(40, 13, 51, 15, 'g')  // Inner Sanctum courtyard

        // --- GRAND CANALS (Ref 1 Vertical East Canal + Horizontal South Canal + Waterfall Sluice) ---
        fill(66, 1, 68, 55, 'w')   // Vertical East Grand Canal
        fill(1, 53, 94, 55, 'w')   // Horizontal South Grand Canal
        // South city stone retaining rampart at ty 56 with staircase openings & waterfall sluice
        fill(1, 56, 94, 56, '#')
        fill(66, 56, 68, 66, 'w')  // Waterfall sluice pouring south through city wall (Ref 1!)

        // 4 Bridges over Vertical East Canal
        fill(66, 11, 68, 13, 'b')  // North Forge Brazier Bridge (Ref 1!)
        fill(66, 24, 68, 25, 'b')  // Upper Trade Canal Bridge
        fill(66, 34, 68, 36, 'b')  // Grand East Boulevard Bridge
        fill(66, 45, 68, 46, 'b')  // Cypress Terrace Bridge

        // 3 Bridges + Rampart Stairs over Horizontal South Canal
        fill(14, 53, 16, 56, 'b')  // SW Bakery Park Bridge
        fill(46, 53, 49, 56, 'b')  // Grand Central Wharf Bridge
        fill(78, 53, 80, 56, 'b')  // SE Waterfall Garden Bridge

        // Outer West & East City Gate openings inside perimeter walls
        fill(1, 34, 3, 36, 'g')
        fill(92, 34, 94, 36, 'g')

        // Central Fountain solid basin (tile 47..48, 32..33 -> world 1536f, 1056f)
        fill(47, 32, 48, 33, 'F')

        // Raised stone statue pedestal center of Monument Square (tile 25, 34)
        g[34][25] = 'X'

        // Stamp solid cobble footprints ('X') under all 53 buildings
        for (b in buildings) {
            // Arch gatehouses keep center tile walkable so players can walk right beneath the arch!
            if (b.type == PropType.BUILDING_ARCH_GATEHOUSE) {
                g[b.row.coerceIn(1, HEIGHT - 2)][b.col.coerceIn(1, WIDTH - 2)] = 'X'
                g[b.row.coerceIn(1, HEIGHT - 2)][(b.col + b.fw - 1).coerceIn(1, WIDTH - 2)] = 'X'
            } else {
                val y0 = (b.row - b.fh + 1).coerceIn(1, HEIGHT - 2)
                val y1 = b.row.coerceIn(1, HEIGHT - 2)
                val x0 = b.col.coerceIn(1, WIDTH - 2)
                val x1 = (b.col + b.fw - 1).coerceIn(1, WIDTH - 2)
                fill(x0, y0, x1, y1, 'X')
            }
        }

        // Guarantee key walkways, unit-test arena, spawn, gates, inn doorway & bridge mouths stay clear
        fill(12, 12, 21, 16, 'c')  // Unit-test open courtyard (512f, 448f)
        fill(46, 34, 50, 39, 'g')  // Spawn apron south of fountain (1536f, 1184f)
        fill(47, 32, 48, 33, 'F')  // Re-assert fountain basin after apron
        fill(24, 28, 26, 30, 'c')  // Silver Dragon Inn entrance apron
        fill(1, 34, 4, 36, 'g')    // West Gate apron
        fill(91, 34, 94, 36, 'g')  // East Gate apron
        fill(47, 6, 49, 8, 'g')    // Cathedral entrance steps
        fill(46, 51, 49, 52, 'g')  // South Bridge north landing
        fill(46, 57, 49, 59, 'g')  // South Bridge park landing
        fill(13, 51, 17, 52, 'c')  // SW Bridge north landing
        fill(77, 51, 81, 52, 'c')  // SE Bridge north landing
        fill(64, 11, 65, 13, 'c')  // NE Brazier bridge west approach
        fill(69, 11, 70, 13, 'c')  // NE Brazier bridge east approach
        fill(64, 24, 65, 25, 'c')
        fill(69, 24, 70, 25, 'c')
        fill(64, 34, 65, 36, 'g')
        fill(69, 34, 70, 36, 'g')
        fill(64, 45, 65, 46, 'c')
        fill(69, 45, 70, 46, 'c')

        return g.map { String(it) }
    }

    fun buildProps(): List<WorldProp> {
        val out = mutableListOf<WorldProp>()
        var seq = 0
        fun add(
            type: PropType,
            col: Float,
            row: Float,
            label: String,
            angle: PropAngle = PropAngle.FRONT,
            variant: Int = 0,
            id: String = "rc_${type.name.lowercase()}_${seq++}",
            shopId: String? = null
        ) {
            out.add(
                WorldProp(
                    id = id,
                    type = type,
                    mapId = MapId.ROYAL_PLAZA,
                    x = col * 32f + 16f,
                    y = row * 32f + 22f,
                    label = label,
                    angle = angle,
                    variant = variant,
                    shopId = shopId
                )
            )
        }

        // 1. All 53 distinct medieval buildings (15 archetypes!)
        for (b in buildings) {
            val centerX = (b.col + b.fw * 0.5f) * 32f
            val baseY = (b.row + 1) * 32f - 4f
            out.add(
                WorldProp(
                    id = b.id,
                    type = b.type,
                    mapId = MapId.ROYAL_PLAZA,
                    x = centerX,
                    y = baseY,
                    label = b.label,
                    angle = b.angle
                )
            )
        }

        // 2. Portals (West Gate -> Back Alley, East Gate -> Forest Trail, Silver Dragon Inn)
        out.add(
            WorldProp(
                "portal_plaza_alley", PropType.DOOR_PORTAL, MapId.ROYAL_PLAZA,
                WEST_GATE_X, WEST_GATE_Y, "West Gate -> Back Alley",
                MapId.BACK_ALLEY, 824f, 288f
            )
        )
        out.add(
            WorldProp(
                "portal_plaza_forest", PropType.DOOR_PORTAL, MapId.ROYAL_PLAZA,
                EAST_GATE_X, EAST_GATE_Y, "East Gate -> Forest Trail",
                MapId.FOREST_PATH, 64f, 192f
            )
        )
        out.add(
            WorldProp(
                "portal_plaza_inn", PropType.DOOR_PORTAL, MapId.ROYAL_PLAZA,
                INN_DOOR_X, INN_DOOR_Y, "Enter Silver Dragon Inn",
                MapId.CAPITAL_INN, 320f, 416f
            )
        )

        // 3. 10 Distinct Interactive City Market Stalls (every corner & ward sells unique wares!)
        add(PropType.STALL_ABBLE, 43f, 38f, "Kadomon's Appa Stand", PropAngle.ISO_SW, id = "stall_kadomon", shopId = "kadomon_stand")
        add(PropType.STALL_CARAVAN_WAGON, 54f, 30.5f, "Crimson Caravan Wagon", PropAngle.FRONT, id = "stall_caravan", shopId = "plaza_caravan")
        add(PropType.STALL_CANVAS_BOOTH, 55f, 39f, "Royal Tea & Sweets", PropAngle.ISO_SE, id = "stall_tea_plaza", shopId = "plaza_tea")
        add(PropType.STALL_CANVAS_BOOTH, 20.5f, 29.5f, "Royal Tailor & Clothier", PropAngle.FRONT, id = "stall_tailor_mon", shopId = "plaza_tailor")
        add(PropType.STALL_POTION, 7.5f, 8f, "NW Apothecary Stall", PropAngle.ISO_SW, id = "stall_apothecary_nw", shopId = "bazaar_apothecary")
        add(PropType.STALL_ARMORY_TENT, 84.5f, 8.5f, "Ironcrest Armory Tent", PropAngle.FRONT, id = "stall_armory_ne", shopId = "plaza_armory")
        add(PropType.STALL_ABBLE, 9.5f, 48.5f, "Golden Crust Bakery", PropAngle.ISO_SE, id = "stall_bakery_sw", shopId = "plaza_bakery")
        add(PropType.STALL_FLORIST_CANOPY, 74.5f, 46.5f, "Cypress Garden Florist", PropAngle.ISO_SW, id = "stall_florist_se", shopId = "plaza_florist")
        add(PropType.STALL_POTION, 88.5f, 47.5f, "Royal Curio & Relics", PropAngle.ISO_SE, id = "stall_curio_se", shopId = "plaza_curio")
        add(PropType.STALL_CANVAS_BOOTH, 42f, 60.5f, "Canal Wharf Provisions", PropAngle.FRONT, id = "stall_wharf_provisions", shopId = "plaza_provisions")

        // 4. 8 Discoverable Treasure Chests spread across all 8 neighborhoods
        fun chest(id: String, col: Int, row: Int, label: String, item: String, coins: Int) {
            out.add(WorldProp(id, PropType.CHEST, MapId.ROYAL_PLAZA, tx(col), ty(row), label, rewardItemId = item, rewardCoins = coins))
        }
        chest("chest_plaza_palace", 45, 14, "Royal Labyrinth Chest", "mana_crystal", 100)
        chest("chest_plaza_nw", 4, 21, "Apothecary Alley Chest", "stamina_tonic", 55)
        chest("chest_plaza_ne", 91, 19, "Foundry Yard Chest", "healing_herb", 80)
        chest("chest_plaza_sw", 5, 50, "Bakery Village Chest", "butter_brioche", 50)
        chest("chest_plaza_se", 91, 31, "Cypress Terrace Chest", "royal_milk_tea", 85)
        chest("chest_plaza", 53, 62, "Canal Park Supply Chest", "abble_fruit", 60)
        chest("chest_plaza_wharf", 15, 62, "West Park Hidden Chest", "meat_skewer", 70)
        chest("chest_plaza_east_park", 82, 62, "Waterfall Garden Chest", "stamina_tonic", 75)

        // 5. Grand Central Fountain, Save Crystal, Notice Board & Signposts
        out.add(WorldProp("fountain_plaza_main", PropType.FOUNTAIN_PLAZA, MapId.ROYAL_PLAZA, FOUNTAIN_X, FOUNTAIN_Y, "Grand Royal Fountain"))
        out.add(WorldProp("crystal_plaza", PropType.SAVE_CRYSTAL, MapId.ROYAL_PLAZA, tx(51), ty(14), "Citadel Mana Crystal"))
        out.add(WorldProp("notice_plaza", PropType.NOTICE_BOARD, MapId.ROYAL_PLAZA, tx(44), ty(31), "Royal Selection Notice Board"))
        out.add(WorldProp("notice_monument", PropType.NOTICE_BOARD, MapId.ROYAL_PLAZA, tx(31), ty(33), "Monument Square Bulletin"))
        add(PropType.SIGNPOST, 40f, 35f, "<- West Gate & Monument Sq.")
        add(PropType.SIGNPOST, 57f, 35f, "East Canal & Forest ->")
        add(PropType.SIGNPOST, 46f, 27f, "^ Royal Cathedral & Labyrinth")
        add(PropType.SIGNPOST, 50f, 59f, "South Wharf & Waterfall Park")
        add(PropType.SIGNPOST, 18f, 15f, "NW Apothecary Quarter")
        add(PropType.SIGNPOST, 73f, 12f, "NE Forge & Armory ->")

        // 6. Monumental Statues, Arches & Wishing Wells (inspired by Refs 1, 3 & 4)
        add(PropType.ROYAL_STATUE, 25f, 34f, "Valkyrie of Lugunica", PropAngle.FRONT, id = "statue_monument_center")
        add(PropType.ROYAL_STATUE, 78f, 41.5f, "West Angel Monument", PropAngle.ISO_SW, id = "statue_cypress_w")
        add(PropType.ROYAL_STATUE, 82f, 41.5f, "East Angel Monument", PropAngle.ISO_SE, id = "statue_cypress_e")
        add(PropType.ROYAL_STATUE, 44f, 7f, "Citadel Knight Statue", PropAngle.ISO_SW)
        add(PropType.ROYAL_STATUE, 52f, 7f, "Citadel Knight Statue", PropAngle.ISO_SE)
        add(PropType.ROYAL_STATUE, 45f, 58f, "Wharf Knight Guard", PropAngle.ISO_SW)
        add(PropType.ROYAL_STATUE, 50f, 58f, "Wharf Knight Guard", PropAngle.ISO_SE)
        add(PropType.ROYAL_STATUE, 41f, 30f, "Fountain Lion Statue", PropAngle.ISO_SW)
        add(PropType.ROYAL_STATUE, 55f, 36f, "Fountain Lion Statue", PropAngle.ISO_SE)
        add(PropType.ROSE_ARCH, 48f, 20f, "Labyrinth South Arch", PropAngle.FRONT)
        add(PropType.ROSE_ARCH, 48f, 12f, "Inner Sanctum Arch", PropAngle.FRONT)
        add(PropType.ROSE_ARCH, 80f, 36.5f, "Cypress Garden Arch", PropAngle.FRONT)
        // Wishing wells (Ref 1 signature prop!)
        add(PropType.WISHING_WELL, 39f, 39f, "Plaza Wishing Well")
        add(PropType.WISHING_WELL, 9f, 13f, "Tavern Yard Well")
        add(PropType.WISHING_WELL, 91f, 10f, "Forge Quench Well")
        add(PropType.WISHING_WELL, 12f, 46f, "Bakery Village Well")
        add(PropType.WISHING_WELL, 24f, 62f, "Canal Park Well")

        // 7. Flaming Bridge Braziers (Ref 1 vertical canal signature!)
        for ((bx, by) in listOf(
            65f to 10.5f, 69f to 10.5f, 65f to 13.5f, 69f to 13.5f,
            65f to 33.5f, 69f to 33.5f, 65f to 36.5f, 69f to 36.5f,
            45.5f to 52.5f, 49.5f to 52.5f,
            45.5f to 8f, 50.5f to 8f,
            2.5f to 33.5f, 2.5f to 36.5f, 93f to 33.5f, 93f to 36.5f
        )) {
            add(PropType.BRAZIER_PILLAR, bx, by, "Canal Brazier")
        }

        // 8. Ornate Wrought-Iron Streetlamps (Refs 2, 3 & 4 — glowing warm amber halos!)
        for ((lx, ly) in listOf(
            // 4 corners of Monument Square (Ref 4!)
            19.5f to 30f, 30.5f to 30f, 19.5f to 39.5f, 30.5f to 39.5f,
            // Grand Fountain Plaza ring
            41f to 28.5f, 55f to 28.5f, 41f to 41f, 55f to 41f,
            44f to 34.5f, 52f to 34.5f,
            // Grand Boulevard & Avenues
            10f to 33.5f, 16f to 33.5f, 35f to 33.5f, 62f to 33.5f, 75f to 33.5f, 85f to 33.5f,
            // NW Apothecary streets
            6f to 10f, 14f to 10f, 22f to 10f, 12f to 18f, 22f to 18f,
            // NE Forge & SE Cypress streets
            74f to 10f, 82f to 10f, 78f to 21f, 87f to 27f, 74f to 44f, 86f to 44f,
            // SW Bakery & South Park
            8f to 44f, 18f to 44f, 31f to 44f, 38f to 60f, 56f to 60f, 76f to 60f
        )) {
            add(PropType.IRON_STREETLAMP, lx, ly, "Capital Streetlamp")
        }

        // 9. Rich Varied City Trees: Lush Oaks (variant 0 & 1!), Conifer Pines (Ref 1), Slender Cypresses (Ref 3)
        // Cypresses framing SE Angel Statues (Ref 3 iconic layout!)
        for ((cx, cy) in listOf(
            75f to 38.5f, 76.5f to 38.5f, 78f to 38.5f,
            82f to 38.5f, 83.5f to 38.5f, 85f to 38.5f,
            75f to 42.5f, 75f to 44.5f, 85f to 42.5f, 85f to 44.5f,
            // North Cathedral flanking cypresses
            41f to 7f, 42.5f to 7f, 53.5f to 7f, 55f to 7f,
            // Central Caravan cypress planter (Ref 3 upper left!)
            51f to 27.5f, 52.3f to 27.5f, 58f to 27.5f
        )) {
            add(PropType.TREE_CYPRESS, cx, cy, "Royal Cypress")
        }

        // Blue-green medieval conifer Pines (Ref 1!)
        for ((px, py) in listOf(
            32f to 10f, 32f to 18f, 59f to 10f, 64f to 18f,
            43f to 8f, 53f to 8f, 36f to 27f, 63f to 27f,
            2f to 11f, 29f to 12f, 93f to 12f, 93f to 24f,
            3f to 58f, 20f to 64f, 34f to 58f, 62f to 59f, 71f to 64f, 91f to 58f,
            6f to 44f, 27f to 51f
        )) {
            add(PropType.TREE_PINE, px, py, "Lugunica Pine")
        }

        // Lush layered oak & birch trees (both variant = 0 and variant = 1 verified by unit test!)
        val lushCoords = listOf(
            34f to 7f, 61f to 7f, 35f to 21f, 57f to 21f,
            2f to 23f, 29f to 22f, 64f to 49f, 70f to 49f,
            8f to 63f, 28f to 63f, 39f to 64f, 58f to 64f,
            74f to 58f, 87f to 63f, 92f to 46f, 2f to 51f,
            17f to 51f, 35f to 51f, 59f to 49f, 40f to 22f
        )
        lushCoords.forEachIndexed { i, (lx, ly) ->
            add(PropType.TREE_LUSH, lx, ly, if (i % 2 == 0) "City Oak" else "Silver Birch", variant = i % 2)
        }

        // 10. Royal Crimson-Gold Banners along Citadel & Boulevard
        for ((rx, ry, ang) in listOf(
            Triple(45f, 21f, PropAngle.ISO_SW), Triple(51f, 21f, PropAngle.ISO_SE),
            Triple(43f, 27f, PropAngle.ISO_SW), Triple(53f, 27f, PropAngle.ISO_SE),
            Triple(36f, 33f, PropAngle.ISO_SW), Triple(61f, 33f, PropAngle.ISO_SE),
            Triple(45f, 49f, PropAngle.ISO_SW), Triple(51f, 49f, PropAngle.ISO_SE),
            Triple(4f, 33f, PropAngle.ISO_SW), Triple(91f, 33f, PropAngle.ISO_SE),
            Triple(44f, 57f, PropAngle.ISO_SW), Triple(51f, 57f, PropAngle.ISO_SE)
        )) {
            add(PropType.ROYAL_BANNER, rx, ry, "Royal Crest Banner", ang)
        }

        // 11. Blacksmith Forge Hay Bales & Chopping Stumps (Ref 1 right bottom!)
        for ((hx, hy) in listOf(
            75f to 8.5f, 81f to 8.5f, 71f to 19f, 76f to 19f,
            89f to 20f, 11f to 49.5f, 21f to 51f, 62f to 18f
        )) {
            add(PropType.HAY_WOODPILE, hx, hy, "Hay & Firewood Pile")
        }

        // 12. Cozy Urban Clutter: Benches, Flower Carts, Barrels, Crates, Tables, Potted Plants, Clotheslines, Fences
        for ((bx, by) in listOf(
            48f to 29.5f, 43.5f to 33.5f, 52.5f to 33.5f, 48f to 40.5f,
            23f to 31.5f, 27f to 31.5f, 23f to 38f, 27f to 38f,
            15f to 15.5f, 19f to 13f, 79f to 45.5f, 82f to 45.5f,
            36f to 62f, 55f to 62f, 19f to 62f, 77f to 62f,
            41f to 14f, 55f to 14f, 84f to 18f, 15f to 49f
        )) {
            add(PropType.WOOD_BENCH, bx, by, "City Bench")
        }

        for ((fx, fy) in listOf(
            41.5f to 37f, 56f to 32f, 29f to 37f, 76f to 44f, 84f to 44f, 12f to 45f, 45f to 60f
        )) {
            add(PropType.FLOWER_CART, fx, fy, "Blossom Cart")
        }

        for ((txPos, tyPos) in listOf(
            39f to 27f, 57f to 27f, 56f to 40.5f, 24f to 51f, 18f to 50f,
            84f to 32f, 7f to 6.5f, 82f to 18f, 40f to 61.5f
        )) {
            add(PropType.WOOD_TABLE, txPos, tyPos, "Outdoor Café Table")
        }

        for ((bx, by) in listOf(
            3.5f to 7f, 11f to 7f, 5f to 16f, 26f to 15f, 9f to 22f,
            18f to 29f, 32f to 38f, 38f to 47f, 57f to 47f,
            45f to 39.5f, 52f to 30f, 64f to 30f, 64f to 41f,
            73f to 8f, 79f to 8f, 87f to 17f, 75f to 25f, 89f to 25f,
            74f to 32f, 89f to 43f, 40f to 59.5f, 44f to 61.5f,
            6f to 49f, 33f to 51f, 10f to 30f, 10f to 38f
        )) {
            add(PropType.BARREL, bx, by, "Oak Supply Barrel")
        }

        for ((cx, cy) in listOf(
            5.5f to 7f, 12f to 22f, 27f to 7f, 22f to 29.5f, 31f to 39f,
            41.5f to 39.5f, 58f to 31.5f, 63f to 21f, 77f to 8f, 86f to 10f,
            90f to 17f, 86f to 25f, 89f to 49f, 72f to 32f, 43f to 59.5f,
            16f to 60f, 80f to 60f, 8f to 49f, 15f to 49.5f
        )) {
            add(PropType.CRATE, cx, cy, "Merchant Crate")
        }

        for ((px, py) in listOf(
            45f to 31f, 51f to 31f, 45f to 37f, 51f to 37f,
            24f to 29f, 27f to 29f, 21f to 36f, 29f to 32f,
            46f to 7f, 50f to 7f, 77f to 39.5f, 83f to 39.5f,
            77f to 43.5f, 83f to 43.5f, 38f to 26.5f, 54f to 26.5f,
            17f to 23f, 74f to 48f, 86f to 48f
        )) {
            add(PropType.POTTED_PLANT, px, py, "Potted Shrub")
        }

        for ((lx, ly) in listOf(
            6f to 19f, 16f to 45f, 27f to 47f, 82f to 52f, 84f to 20f
        )) {
            add(PropType.CLOTHESLINE, lx, ly, "Neighborhood Laundry")
        }

        // Canal promenade safety wooden rails
        for (fx in listOf(8f, 20f, 26f, 34f, 40f, 54f, 60f, 73f, 84f, 90f)) {
            add(PropType.WOOD_FENCE, fx, 52.2f, "Canal Promenade Rail")
        }

        // Garden flowers & lush hedges in parks and citadel
        for ((fx, fy) in listOf(
            35f to 11f, 35f to 17f, 56f to 11f, 56f to 17f,
            42f to 14f, 50f to 14f, 44f to 18f, 52f to 18f,
            6f to 60f, 11f to 59f, 25f to 59f, 35f to 61f,
            60f to 61f, 73f to 61f, 86f to 60f, 89f to 62f,
            76f to 41f, 84f to 41f, 4f to 50f, 20f to 46f
        )) {
            add(PropType.GARDEN_FLOWER, fx, fy, "Capital Blossoms")
        }

        for ((bx, by) in listOf(
            31f to 14f, 60f to 18f, 13f to 64f, 31f to 64f,
            43f to 64f, 53f to 64f, 70f to 61f, 88f to 58f,
            71f to 36f, 92f to 38f, 2f to 46f, 64f to 8f
        )) {
            add(PropType.BUSH_CLUSTER, bx, by, "Trimmed Hedge")
        }

        return out
    }
}
