package com.example.game.graphics

import com.example.game.model.MapId
import com.example.game.model.PropAngle
import com.example.game.model.PropType
import com.example.game.model.WorldProp

/**
 * Canonical 96x68 (3,072 x 2,176 px) recreation of Lugunica's Royal Capital – Central Plaza.
 *
 * Closely mirrors the reference layout across all 14 landmarks, canals, bridges, gates & gardens:
 *  1. Royal Palace, Grand Central Staircase, Golden Processional Carpet & NW/NE Balustrade Gardens
 *  2. Apothecary Quarter (NW blue-roofed shops & open courtyard around 512,448)
 *  3. Golden Dragon Tavern (terracotta roof facing Upper Promenade)
 *  4. Forge & Barracks (NE across the Upper Vertical Canal & stone bridge)
 *  5. Capital Notary & Guild (blue-roofed guildhall along Upper Canal west bank)
 *  6. Sunlit Merchant Hall (wide orange-and-white storefront awning east of the guildhall)
 *  7. Royal Selection Notice Board (centered north of the Central Angel Fountain)
 *  8. Silver Dragon Inn (NW corner of Monument Square, directly north of #9 Tailor Stall)
 *  9. Tailor Stall (red-and-white booth SW of the Winged Royal Statue)
 * 10. Central Plaza Market Stall (red-and-white booth immediately west of the Fountain)
 * 11. Kadomon's Appa Wagon (crimson-and-gold arched wagon immediately east of the Fountain)
 * 12. Royal Tea & Sweets (pink-and-white booth SE of #11, bordering twin Cypress Columns)
 * 13. Bakery Village (SW cluster of thatched & red-roofed cottages south of the Horizontal Canal)
 * 14. Cypress Terrace (SE waterfront south of the Horizontal Canal with benches & blue Gazebo)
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

    // Silver Dragon Inn (#8) sits at NW corner of Monument Square (col 14..17, row 29..30)
    const val INN_DOOR_X = 512f // tile 16.0
    const val INN_DOOR_Y = 992f // tile 31.0
    const val INN_EXIT_Y = 1024f // tile 32.0

    data class DistrictLabel(
        val name: String,
        val shortName: String,
        val tileX: Int,
        val tileY: Int
    )

    val districtLabels: List<DistrictLabel> = listOf(
        DistrictLabel("ROYAL PALACE", "PALACE", 48, 9),
        DistrictLabel("PALACE GARDENS", "GARDENS", 28, 6),
        DistrictLabel("APOTHECARY QUARTER", "APOTHECARY", 12, 13),
        DistrictLabel("FORGE & BARRACKS", "FORGE & BARRACKS", 84, 8),
        DistrictLabel("MONUMENT SQUARE", "MONUMENT SQ.", 25, 34),
        DistrictLabel("FOUNTAIN PLAZA", "FOUNTAIN PLAZA", 48, 34),
        DistrictLabel("BAKERY VILLAGE", "BAKERY (SW)", 12, 60),
        DistrictLabel("CANAL WHARF PARK", "CANAL WHARF", 48, 59),
        DistrictLabel("CYPRESS TERRACE", "CYPRESS (SE)", 82, 60)
    )

    fun districtNameAt(wx: Float, wy: Float): String {
        val tx = (wx / 32f).toInt().coerceIn(0, WIDTH - 1)
        val ty = (wy / 32f).toInt().coerceIn(0, HEIGHT - 1)
        return when {
            ty >= 54 -> when {
                tx <= 24 -> "BAKERY VILLAGE"
                tx >= 67 -> "CYPRESS TERRACE"
                else -> "CANAL WHARF PARK"
            }
            ty <= 12 && tx in 39..56 -> "ROYAL PALACE"
            ty <= 12 && (tx in 19..38 || tx in 57..68) -> "PALACE GARDENS"
            tx >= 73 && ty <= 14 -> "FORGE & BARRACKS"
            tx <= 18 && ty <= 24 -> "APOTHECARY QUARTER"
            tx in 16..34 && ty in 26..44 -> "MONUMENT SQUARE"
            else -> "FOUNTAIN PLAZA"
        }
    }

    private fun tx(t: Int): Float = t * 32f + 16f
    private fun ty(t: Int): Float = t * 32f + 16f

    private data class BldgSpec(
        val id: String,
        val type: PropType,
        val col: Int, // left tile X of solid footprint
        val row: Int, // bottom tile Y of solid footprint
        val fw: Int,  // footprint width in tiles
        val fh: Int,  // footprint height in tiles
        val label: String,
        val angle: PropAngle = PropAngle.FRONT,
        val variant: Int = 0
    )

    // Placed city buildings spanning ALL 17 distinct BUILDING_* PropTypes
    private val buildings: List<BldgSpec> = listOf(
        // --- #1 ROYAL PALACE & GARDEN PAVILION (tx 19..68, ty 0..11) ---
        BldgSpec("bldg_royal_palace", PropType.BUILDING_ROYAL_PALACE, 40, 6, 16, 5, "Lugunica Royal Palace", PropAngle.FRONT),
        BldgSpec("bldg_nw_gazebo", PropType.BUILDING_GAZEBO_BLUE, 28, 6, 2, 2, "Royal Garden Pavilion", PropAngle.FRONT, variant = 0),

        // --- #2 APOTHECARY QUARTER (NW, tx 1..18, ty 0..24) ---
        // Keeps tx 12..21, ty 12..16 wide-open walkable cobble around (512f, 448f) for combat unit tests
        BldgSpec("bldg_nw_manor", PropType.BUILDING_MANOR, 1, 4, 4, 2, "Royal Apothecary Manor", PropAngle.ISO_SW),
        BldgSpec("bldg_nw_blue_shop", PropType.BUILDING_BLUE_SHOP, 6, 5, 4, 2, "Apothecary Corner", PropAngle.FRONT),
        BldgSpec("bldg_nw_slate", PropType.BUILDING_SLATE_GUILD, 11, 5, 4, 2, "Notary Chambers", PropAngle.ISO_SW),
        BldgSpec("bldg_nw_tower", PropType.BUILDING_BLUE_WATCHTOWER, 16, 5, 2, 2, "North Garden Turret", PropAngle.ISO_SW),
        BldgSpec("bldg_nw_red_w", PropType.BUILDING_RED_INN, 2, 10, 4, 2, "West Quarter Gables", PropAngle.ISO_SW),
        BldgSpec("bldg_nw_twin", PropType.BUILDING_TWIN_GABLE, 7, 10, 4, 2, "Twin Gable Row", PropAngle.FRONT),
        BldgSpec("bldg_nw_brown_w", PropType.BUILDING_BROWN_COTTAGE, 2, 19, 4, 2, "Herbalist Cottage", PropAngle.FRONT),
        BldgSpec("bldg_nw_blue_se", PropType.BUILDING_BLUE_SHOP, 7, 20, 4, 2, "Crystal Vials Shop", PropAngle.ISO_SE),

        // --- #3 GOLDEN DRAGON TAVERN (tx 21..37, ty 14..21) ---
        BldgSpec("bldg_plaza_tavern", PropType.BUILDING_TERRACOTTA_TAVERN, 21, 20, 6, 2, "Golden Dragon Tavern", PropAngle.FRONT),
        BldgSpec("bldg_tavern_wing", PropType.BUILDING_RED_INN, 29, 20, 5, 2, "Golden Dragon Wing", PropAngle.ISO_SE),

        // --- #5 CAPITAL NOTARY & GUILD (tx 57..68, ty 14..21) ---
        BldgSpec("bldg_plaza_guild", PropType.BUILDING_SLATE_GUILD, 57, 20, 6, 2, "Capital Notary & Guild", PropAngle.FRONT),
        BldgSpec("bldg_guild_arch", PropType.BUILDING_ARCH_GATEHOUSE, 64, 20, 3, 1, "Canal Quay Archway", PropAngle.FRONT),

        // --- #4 FORGE & BARRACKS (NE east of Upper Vertical Canal, tx 74..94, ty 0..13) ---
        BldgSpec("bldg_ne_cathedral", PropType.BUILDING_CATHEDRAL_KEEP, 75, 5, 5, 2, "High Citadel Garrison", PropAngle.FRONT),
        BldgSpec("bldg_ne_barracks", PropType.BUILDING_STONE_BARRACKS, 81, 6, 5, 2, "Knight Order Barracks", PropAngle.FRONT),
        BldgSpec("bldg_ne_forge", PropType.BUILDING_BLACKSMITH_FORGE, 87, 7, 6, 2, "Grand Royal Forge", PropAngle.ISO_SE),
        BldgSpec("bldg_ne_clock", PropType.BUILDING_CLOCK_SPIRE, 74, 10, 3, 2, "Arsenal Bell Spire", PropAngle.ISO_SW),

        // --- #6 SUNLIT MERCHANT HALL (East side south of Upper Canal Bridge, tx 74..93, ty 15..22) ---
        BldgSpec("bldg_plaza_carved_e", PropType.BUILDING_CARVED_HALL, 76, 20, 6, 2, "Sunlit Merchant Hall", PropAngle.FRONT),
        BldgSpec("bldg_e_red_inn", PropType.BUILDING_RED_INN, 84, 20, 4, 2, "Sunlit Annex", PropAngle.ISO_SE),
        BldgSpec("bldg_e_blue_shop", PropType.BUILDING_BLUE_SHOP, 89, 20, 4, 2, "East Canal Imports", PropAngle.ISO_SE),

        // --- #8 SILVER DRAGON INN & WEST WARD BUILDINGS (tx 2..17, ty 25..44) ---
        BldgSpec("bldg_inn_main", PropType.BUILDING_RED_INN, 14, 30, 4, 2, "Silver Dragon Inn", PropAngle.FRONT),
        BldgSpec("bldg_w_watch", PropType.BUILDING_BLUE_WATCHTOWER, 2, 28, 2, 2, "West Rampart Tower", PropAngle.ISO_SW),
        BldgSpec("bldg_w_inn", PropType.BUILDING_RED_INN, 6, 29, 4, 2, "West Ward House", PropAngle.ISO_SW),
        BldgSpec("bldg_sw_blue", PropType.BUILDING_BLUE_SHOP, 2, 42, 4, 2, "West Gate Outfitter", PropAngle.ISO_SW),
        BldgSpec("bldg_sw_cottage", PropType.BUILDING_BROWN_COTTAGE, 7, 42, 4, 2, "Cobbler's House", PropAngle.ISO_SE),

        // --- EAST GATE WARD BUILDINGS (tx 89..93, ty 27..43) ---
        BldgSpec("bldg_e_gate_n", PropType.BUILDING_RED_INN, 89, 31, 4, 2, "East Gate Tavern", PropAngle.ISO_SE),
        BldgSpec("bldg_e_gate_s", PropType.BUILDING_SLATE_GUILD, 89, 42, 4, 2, "East Ward Customs", PropAngle.ISO_SE),

        // --- #13 BAKERY VILLAGE (SW south of Horizontal Canal, tx 2..24, ty 55..66) ---
        BldgSpec("bldg_sw_thatch_1", PropType.BUILDING_THATCHED_COTTAGE, 2, 60, 4, 2, "Golden Crust Bakehouse", PropAngle.FRONT),
        BldgSpec("bldg_sw_tavern", PropType.BUILDING_TERRACOTTA_TAVERN, 7, 60, 5, 2, "Warm Hearth Bakery", PropAngle.ISO_SW),
        BldgSpec("bldg_sw_thatch_2", PropType.BUILDING_THATCHED_COTTAGE, 13, 61, 4, 2, "Miller's Thatched Cottage", PropAngle.ISO_SE),
        BldgSpec("bldg_sw_brown", PropType.BUILDING_BROWN_COTTAGE, 18, 61, 4, 2, "Riverside Granary House", PropAngle.FRONT),

        // --- #14 CYPRESS TERRACE (SE south of Horizontal Canal, tx 72..93, ty 55..66) ---
        BldgSpec("bldg_se_gazebo", PropType.BUILDING_GAZEBO_BLUE, 74, 60, 3, 2, "Cypress Lakeside Rotunda", PropAngle.FRONT, variant = 1),
        BldgSpec("bldg_se_carved", PropType.BUILDING_CARVED_HALL, 80, 61, 5, 2, "Cypress Terrace Hall", PropAngle.FRONT),
        BldgSpec("bldg_se_blue", PropType.BUILDING_BLUE_SHOP, 87, 61, 4, 2, "Terrace Silk Boutique", PropAngle.ISO_SE),
        BldgSpec("bldg_se_red", PropType.BUILDING_RED_INN, 83, 66, 4, 2, "Waterfront Tea House", PropAngle.ISO_SW)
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

        // 1. Perimeter fortified ramparts
        fill(0, 0, WIDTH - 1, 0, '#')
        fill(0, HEIGHT - 1, WIDTH - 1, HEIGHT - 1, '#')
        fill(0, 0, 0, HEIGHT - 1, '#')
        fill(WIDTH - 1, 0, WIDTH - 1, HEIGHT - 1, '#')

        // 2. Northern Royal Palace Gardens (NW & NE symmetric lawns + geometric boxwood hedges)
        fill(19, 1, 38, 10, '.')
        fill(57, 1, 67, 10, '.')
        // NW Garden geometric hedge border & inner parterres around gazebo (col 28..29, row 5..6)
        fill(20, 2, 37, 2, 'H')
        fill(20, 9, 37, 9, 'H')
        fill(20, 2, 20, 9, 'H')
        fill(37, 2, 37, 9, 'H')
        fill(23, 4, 26, 4, 'H')
        fill(31, 4, 34, 4, 'H')
        fill(23, 7, 26, 7, 'H')
        fill(31, 7, 34, 7, 'H')
        // Walkable garden entrances & circular promenade around Gazebo
        fill(28, 8, 30, 11, 'c') // South main garden entry path
        fill(21, 5, 27, 6, '.')  // West garden walk
        fill(30, 5, 36, 6, '.')  // East garden walk
        fill(27, 2, 30, 4, '.')  // North walk
        // NE Garden hedges & garden walk
        fill(58, 2, 66, 2, 'H')
        fill(58, 9, 66, 9, 'H')
        fill(58, 2, 58, 9, 'H')
        fill(66, 2, 66, 9, 'H')
        fill(60, 4, 64, 4, 'H')
        fill(61, 5, 63, 11, 'c') // South entry path into NE garden
        fill(59, 6, 65, 7, '.')

        // Garden balustrades along ty 11 (with central entryways kept open!)
        fill(19, 11, 27, 11, 'Q')
        fill(31, 11, 38, 11, 'Q')
        fill(57, 11, 60, 11, 'Q')
        fill(64, 11, 67, 11, 'Q')

        // 3. Royal Palace Staircase, Processional Carpet & Flanking Flower Strips (tx 39..56, ty 6..22)
        fill(39, 7, 56, 22, 'g')
        // Stone balustrades framing staircase sides
        fill(43, 7, 43, 12, 'Q')
        fill(52, 7, 52, 12, 'Q')
        // Grand Central Staircase ('=')
        fill(44, 7, 51, 12, '=')
        // Golden Royal Carpet Runner ('C') down from stairs to upper promenade
        fill(47, 13, 48, 21, 'C')
        // Flanking palace forecourt garden strips
        fill(39, 13, 42, 21, '.')
        fill(53, 13, 56, 21, '.')
        fill(40, 14, 41, 20, ',')
        fill(54, 14, 55, 20, ',')

        // 4. Upper Vertical Canal (NE tx 69..72, ty 1..22 ONLY — stops cleanly at seawall basin ty 22!)
        fill(69, 1, 72, 21, 'w')
        fill(69, 9, 72, 11, 'b') // Upper Forge Canal Stone Bridge
        fill(68, 22, 73, 22, 'Q') // Stone canal basin seawall cap
        fill(73, 1, 73, 21, 'c') // East canal embankment
        fill(68, 1, 68, 21, 'c') // West canal embankment

        // 5. Streets & Promenade connecting NW Apothecary, Forge, #3/#5/#6 & Plaza
        fill(1, 7, 18, 8, 'c')   // NW Upper Street
        fill(1, 11, 18, 16, 'c') // NW Courtyard & unit-test open arena (contains 512f, 448f)
        fill(73, 9, 94, 13, 'c') // NE Forge Yard & Bridge Road
        fill(1, 22, 94, 25, 'g') // Upper Grand Promenade in front of #3, #7, #5, #6

        // 6. Monument Square (#8 Silver Dragon Inn, Winged Statue, #9 Tailor Stall) & Central Golden Plaza
        fill(13, 26, 94, 46, 'g')
        // Monument Square green lawns (north & south of E-W Boulevard ty 34..36)
        fill(20, 27, 31, 32, '.')
        fill(20, 38, 31, 41, '.')
        // Walkable plaza border & cross paths inside Monument Square
        fill(24, 27, 27, 33, 'g')
        fill(24, 37, 27, 42, 'g')
        fill(19, 30, 32, 30, 'c') // Inn approach lane
        fill(13, 31, 19, 33, 'c') // Silver Dragon Inn doorway apron
        fill(13, 37, 19, 41, 'c') // Tailor Stall apron
        fill(21, 28, 23, 31, ',')
        fill(28, 28, 30, 31, ',')

        // Grand E-W Boulevard (straight unbroken 'g' corridor from West Gate tx 1 to East Gate tx 94!)
        fill(1, 34, 94, 36, 'g')

        // Eastern Cypress Promenade twin lawn beds (north & south of E-W Boulevard so ty 34..36 stays clear!)
        fill(70, 28, 72, 32, '.')
        fill(77, 28, 79, 32, '.')
        fill(70, 38, 72, 42, '.')
        fill(77, 38, 79, 42, '.')

        // Central Fountain solid basin ('F' at tx 47..48, ty 32..33 -> FOUNTAIN_X=1536, FOUNTAIN_Y=1056)
        fill(47, 32, 48, 33, 'F')

        // Raised solid pedestal under #8/Monument Winged Royal Statue (tx 25..26, ty 31)
        fill(25, 31, 26, 31, 'X')

        // 7. Southern Stone Balustrade Rampart, Horizontal Canal & Grand South Bridge (ty 46..54)
        fill(1, 47, 94, 47, 'Q')  // Balustrade seawall overlooking horizontal canal
        fill(1, 48, 94, 52, 'w')  // Full-width horizontal blue canal
        // Grand South Bridge staircase + bridge deck spanning tx 44..51
        fill(44, 46, 51, 47, '=')
        fill(44, 48, 51, 52, 'b')
        fill(44, 53, 51, 54, '=')

        // 8. Southern Waterfront (#13 SW Bakery Village, Canal Wharf Park, #14 SE Cypress Terrace, ty 53..66)
        fill(1, 53, 94, 66, '.')
        // Waterfront boulevard connecting Bakery Village -> Canal Wharf Park -> Cypress Terrace
        fill(2, 54, 93, 57, 'c')
        fill(44, 55, 51, 64, 'g') // Canal Wharf Park central esplanade
        // Flowerbeds & meadow accents along Southern Parks
        fill(28, 59, 36, 63, ',')
        fill(59, 59, 66, 63, ',')
        fill(3, 55, 11, 55, ',')
        fill(82, 55, 90, 55, ',')
        fill(10, 62, 23, 64, 'c') // Bakery village south lane
        fill(72, 62, 91, 64, 'c') // Cypress Terrace south lane

        // 9. Stamp solid footprints ('X') under all placed buildings
        for (b in buildings) {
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

        // 10. Guarantee critical corridors, spawn, gates, inn doorway, unit-test arena & bridge mouths stay clear
        fill(12, 12, 21, 16, 'c')  // NW unit-test courtyard (contains 512f, 448f)
        fill(1, 34, 94, 36, 'g')   // Full E-W Boulevard (carriage corridor & gates)
        fill(46, 35, 50, 39, 'g')  // Subaru spawn apron south of fountain (1536f, 1184f)
        fill(47, 32, 48, 33, 'F')  // Re-assert Central Fountain basin
        fill(14, 31, 18, 33, 'c')  // Silver Dragon Inn (#8) doorway apron
        fill(44, 7, 51, 12, '=')   // Re-assert Palace Grand Staircase
        fill(47, 13, 48, 21, 'C')  // Re-assert Royal Carpet Runner
        fill(44, 46, 51, 47, '=')  // Re-assert South Bridge stairs
        fill(44, 48, 51, 52, 'b')  // Re-assert South Bridge span
        fill(44, 53, 51, 54, '=')  // Re-assert Wharf approach stairs
        fill(28, 10, 30, 11, 'c')  // Re-assert NW Garden entrance
        fill(61, 10, 63, 11, 'c')  // Re-assert NE Garden entrance
        fill(67, 9, 68, 11, 'c')   // Re-assert Upper Canal Bridge west landing
        fill(73, 9, 74, 11, 'c')   // Re-assert Upper Canal Bridge east landing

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

        // 1. All placed medieval buildings & architectural pavilions (17 distinct BUILDING_* types!)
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
                    angle = b.angle,
                    variant = b.variant
                )
            )
        }

        // 2. Portals (West Gate -> Back Alley, East Gate -> Forest Trail, Silver Dragon Inn #8)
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

        // 3. 10 Interactive Market Stalls (matching expectedShops + exact reference landmarks #9-#12)
        // #11 Kadomon's Crimson-and-Gold Appa Wagon east of Central Fountain
        add(PropType.STALL_APPA_WAGON, 56.5f, 32.6f, "Kadomon's Appa Wagon", PropAngle.FRONT, id = "stall_kadomon", shopId = "kadomon_stand")
        // #10 Red-and-White Striped Plaza Market Stall west of Central Fountain
        add(PropType.STALL_CANVAS_BOOTH, 39.5f, 32.6f, "Royal Plaza Caravan Booth", PropAngle.FRONT, variant = 0, id = "stall_caravan", shopId = "plaza_caravan")
        // #12 Pink-and-White Royal Tea & Sweets SE of #11
        add(PropType.STALL_TEA_PINK, 64.5f, 38.6f, "Royal Tea & Sweets", PropAngle.FRONT, id = "stall_tea_plaza", shopId = "plaza_tea")
        // #9 Red-and-White Tailor Stall SW of Monument Winged Statue (south of Silver Dragon Inn)
        add(PropType.STALL_CANVAS_BOOTH, 16.0f, 39.2f, "Royal Tailor & Clothier", PropAngle.FRONT, variant = 0, id = "stall_tailor_mon", shopId = "plaza_tailor")
        // #2 Apothecary Quarter Stall
        add(PropType.STALL_POTION, 7.0f, 12.5f, "NW Apothecary Stall", PropAngle.ISO_SW, id = "stall_apothecary_nw", shopId = "bazaar_apothecary")
        // #4 NE Forge & Barracks Armory Tent
        add(PropType.STALL_ARMORY_TENT, 79.5f, 10.5f, "Ironcrest Armory Tent", PropAngle.FRONT, id = "stall_armory_ne", shopId = "plaza_armory")
        // #13 SW Bakery Village Bakehouse Stall
        add(PropType.STALL_ABBLE, 23.0f, 58.2f, "Golden Crust Bakery", PropAngle.ISO_SE, id = "stall_bakery_sw", shopId = "plaza_bakery")
        // #14 SE Cypress Terrace Florist & Curio
        add(PropType.STALL_FLORIST_CANOPY, 71.5f, 62.5f, "Cypress Garden Florist", PropAngle.ISO_SW, id = "stall_florist_se", shopId = "plaza_florist")
        add(PropType.STALL_POTION, 91.5f, 62.5f, "Royal Curio & Relics", PropAngle.ISO_SE, id = "stall_curio_se", shopId = "plaza_curio")
        // Canal Wharf Park Provisions Booth
        add(PropType.STALL_CANVAS_BOOTH, 40.5f, 59.5f, "Canal Wharf Provisions", PropAngle.FRONT, variant = 1, id = "stall_wharf_provisions", shopId = "plaza_provisions")

        // #6 Sunlit Merchant Hall iconic Orange-and-White Storefront Awning (visual landmark)
        add(PropType.STALL_AWNING_ORANGE, 78.5f, 22.2f, "Merchant Hall Storefront", PropAngle.FRONT)

        // 4. 8 Discoverable Treasure Chests across every neighborhood & waterfront
        fun chest(id: String, col: Int, row: Int, label: String, item: String, coins: Int) {
            out.add(WorldProp(id, PropType.CHEST, MapId.ROYAL_PLAZA, tx(col), ty(row), label, rewardItemId = item, rewardCoins = coins))
        }
        chest("chest_plaza_palace", 25, 6, "Palace Garden Pavilion Chest", "mana_crystal", 100)
        chest("chest_plaza_nw", 4, 21, "Apothecary Alley Chest", "stamina_tonic", 55)
        chest("chest_plaza_ne", 92, 11, "Forge Yard Supply Chest", "healing_herb", 80)
        chest("chest_plaza_sw", 5, 64, "Bakery Village Chest", "butter_brioche", 50)
        chest("chest_plaza_se", 91, 29, "East Promenade Chest", "royal_milk_tea", 85)
        chest("chest_plaza", 54, 61, "Canal Wharf Park Chest", "abble_fruit", 60)
        chest("chest_plaza_wharf", 18, 56, "West Wharf Hidden Chest", "meat_skewer", 70)
        chest("chest_plaza_east_park", 80, 56, "Cypress Terrace Chest", "stamina_tonic", 75)

        // 5. Grand Central Angel Fountain, #7 Royal Selection Notice Board, Save Crystal & Signposts
        out.add(WorldProp("fountain_plaza_main", PropType.FOUNTAIN_PLAZA, MapId.ROYAL_PLAZA, FOUNTAIN_X, FOUNTAIN_Y, "Grand Royal Fountain"))
        out.add(WorldProp("crystal_plaza", PropType.SAVE_CRYSTAL, MapId.ROYAL_PLAZA, tx(52), ty(14), "Palace Approach Mana Crystal"))
        // #7 Centered directly north of the Central Fountain
        out.add(WorldProp("notice_plaza", PropType.NOTICE_BOARD, MapId.ROYAL_PLAZA, 47.5f * 32f + 16f, 24.5f * 32f + 16f, "Royal Selection Notice Board", variant = 1))
        out.add(WorldProp("notice_monument", PropType.NOTICE_BOARD, MapId.ROYAL_PLAZA, tx(33), ty(32), "Monument Square Bulletin", variant = 0))

        add(PropType.SIGNPOST, 37f, 35f, "<- Monument Sq. & West Gate")
        add(PropType.SIGNPOST, 61f, 35f, "Cypress Walk & East Gate ->")
        add(PropType.SIGNPOST, 43.5f, 25f, "^ Royal Palace Approach")
        add(PropType.SIGNPOST, 52.5f, 54.5f, "South Bridge -> Canal Wharf Park")
        add(PropType.SIGNPOST, 18f, 15f, "NW Apothecary Quarter")
        add(PropType.SIGNPOST, 73.5f, 12f, "NE Forge & Barracks ->")

        // 6. Monumental Statues, Guardian Lions, Gatehouse Piers & Wishing Wells
        // Large Winged Royal Statue in Monument Square (#8/#9)
        add(PropType.STATUE_WINGED, 25.5f, 31.4f, "Winged Royal Statue", PropAngle.FRONT, id = "statue_monument_center")
        // Twin Guardian Lion Statues framing Subaru spawn south of the Central Fountain
        add(PropType.STATUE_LION, 40.5f, 40.2f, "West Guardian Lion", PropAngle.FRONT, id = "statue_lion_w")
        add(PropType.STATUE_LION, 55.5f, 40.2f, "East Guardian Lion", PropAngle.FRONT, id = "statue_lion_e")
        // Royal Knight & Angel Statues at Palace Staircase & Wharf
        add(PropType.ROYAL_STATUE, 43.5f, 11.5f, "Palace Knight Sentinel", PropAngle.ISO_SW)
        add(PropType.ROYAL_STATUE, 52.5f, 11.5f, "Palace Knight Sentinel", PropAngle.ISO_SE)
        add(PropType.ROYAL_STATUE, 43.5f, 55.5f, "Wharf Knight Sentinel", PropAngle.ISO_SW)
        add(PropType.ROYAL_STATUE, 52.5f, 55.5f, "Wharf Knight Sentinel", PropAngle.ISO_SE)
        add(PropType.ROSE_ARCH, 47.5f, 13.0f, "Royal Approach Arch", PropAngle.FRONT)
        add(PropType.ROSE_ARCH, 29.0f, 11.0f, "Palace Garden Arch", PropAngle.FRONT)
        add(PropType.ROSE_ARCH, 62.0f, 11.0f, "East Garden Arch", PropAngle.FRONT)

        // West Gate, East Gate & South Bridge Stone Piers
        add(PropType.GATE_ARCH_PIER, 2.0f, 33.4f, "West Gate North Pier")
        add(PropType.GATE_ARCH_PIER, 2.0f, 37.8f, "West Gate South Pier")
        add(PropType.GATE_ARCH_PIER, 93.0f, 33.4f, "East Gate North Pier")
        add(PropType.GATE_ARCH_PIER, 93.0f, 37.8f, "East Gate South Pier")
        add(PropType.GATE_ARCH_PIER, 43.5f, 46.8f, "South Bridge West Pier")
        add(PropType.GATE_ARCH_PIER, 51.5f, 46.8f, "South Bridge East Pier")

        // Wishing Wells
        add(PropType.WISHING_WELL, 35.5f, 41.5f, "Plaza Wishing Well")
        add(PropType.WISHING_WELL, 9.0f, 14.5f, "Apothecary Well")
        add(PropType.WISHING_WELL, 91.5f, 12.0f, "Forge Quench Well")
        add(PropType.WISHING_WELL, 12.0f, 58.0f, "Bakery Village Well")

        // 7. Carved Stone Balustrades along Palace Terraces (ty 11) & Southern Rampart (ty 47)
        for (bx in listOf(21f, 24.5f, 33f, 36.5f, 58.5f, 65.5f)) {
            add(PropType.STONE_BALUSTRADE, bx, 11.0f, "Garden Balustrade")
        }
        for (bx in listOf(4f, 8f, 12f, 16f, 20f, 24f, 28f, 32f, 36f, 40f, 54f, 58f, 62f, 66f, 70f, 74f, 78f, 82f, 86f, 90f)) {
            add(PropType.STONE_BALUSTRADE, bx, 46.9f, "Canal Rampart Balustrade")
        }

        // 8. Rectangular Stone-Curbed Flowerbeds matching Reference Symmetry
        val flowerbedCoords = listOf(
            // Palace Carpet Approach flanking flowerbeds (3 pairs)
            41.0f to 15.0f, 54.0f to 15.0f,
            41.0f to 18.0f, 54.0f to 18.0f,
            41.0f to 21.0f, 54.0f to 21.0f,
            // Flanking #7 Notice Board north of Central Fountain
            41.5f to 24.5f, 53.5f to 24.5f,
            // Upper Central Fountain Plaza Ring
            41.5f to 28.0f, 53.5f to 28.0f,
            // South of Central Fountain framing Subaru Spawn
            43.5f to 40.5f, 51.5f to 40.5f,
            // Southern Plaza Balustrade Promenade
            16.0f to 45.2f, 28.0f to 45.2f, 62.0f to 45.2f, 74.0f to 45.2f, 85.0f to 45.2f,
            // Monument Square framing
            21.5f to 28.5f, 29.5f to 28.5f, 21.5f to 40.5f, 29.5f to 40.5f,
            // South Waterfront Park flowerbeds
            32.0f to 58.5f, 62.0f to 58.5f
        )
        flowerbedCoords.forEachIndexed { i, (fx, fy) ->
            add(PropType.FLOWERBED_RECT, fx, fy, "Royal Flowerbed", variant = i % 2)
        }

        // 9. Tall Royal Blue Banners (Processional poles & plaza ring) + Crimson Banners
        for ((rx, ry, v) in listOf(
            Triple(43.5f, 13.5f, 1), Triple(51.5f, 13.5f, 1),
            Triple(43.5f, 21.8f, 1), Triple(51.5f, 21.8f, 1),
            Triple(43.5f, 30.0f, 1), Triple(51.5f, 30.0f, 1),
            Triple(43.5f, 47.0f, 1), Triple(51.5f, 47.0f, 1),
            Triple(43.5f, 54.2f, 1), Triple(51.5f, 54.2f, 1)
        )) {
            add(PropType.ROYAL_BANNER_BLUE, rx, ry, "Lugunica Royal Banner", variant = v)
        }
        for ((rx, ry, ang) in listOf(
            Triple(20.0f, 30.5f, PropAngle.ISO_SW), Triple(31.0f, 30.5f, PropAngle.ISO_SE),
            Triple(20.0f, 39.5f, PropAngle.ISO_SW), Triple(31.0f, 39.5f, PropAngle.ISO_SE),
            Triple(4.5f, 33.2f, PropAngle.ISO_SW), Triple(90.5f, 33.2f, PropAngle.ISO_SE)
        )) {
            add(PropType.ROYAL_BANNER, rx, ry, "Noble Crest Banner", ang)
        }

        // 10. Flaming Bridge Braziers & Ornate Wrought-Iron Streetlamps
        for ((bx, by) in listOf(
            67.8f to 8.8f, 73.2f to 8.8f, 67.8f to 11.8f, 73.2f to 11.8f,
            43.8f to 52.8f, 51.2f to 52.8f,
            43.8f to 7.2f, 51.2f to 7.2f
        )) {
            add(PropType.BRAZIER_PILLAR, bx, by, "Capital Torch Brazier")
        }

        for ((lx, ly) in listOf(
            // Monument Square corners
            19.5f to 28.0f, 31.5f to 28.0f, 19.5f to 40.5f, 31.5f to 40.5f,
            // Central Plaza ring
            38.0f to 28.5f, 57.0f to 28.5f, 38.0f to 41.5f, 57.0f to 41.5f,
            34.0f to 45.2f, 60.0f to 45.2f, 71.0f to 45.2f, 83.0f to 45.2f, 20.0f to 45.2f,
            // E-W Boulevard lamps
            10.0f to 33.2f, 15.0f to 33.2f, 64.0f to 33.2f, 74.0f to 33.2f, 85.0f to 33.2f,
            // Northern Promenade & Quarters
            6.0f to 8.0f, 16.0f to 10.5f, 24.0f to 22.0f, 62.0f to 22.0f, 80.0f to 23.0f,
            78.0f to 12.5f, 88.0f to 12.5f,
            // Southern Wharf & Parks
            37.0f to 57.0f, 58.0f to 57.0f, 17.0f to 57.0f, 71.0f to 57.0f, 86.0f to 57.0f
        )) {
            add(PropType.IRON_STREETLAMP, lx, ly, "Capital Streetlamp")
        }

        // 11. Signature Conical Royal Cypresses (Palace Approach + Twin Columns east of #12 + SE Terrace)
        for ((cx, cy) in listOf(
            // Palace Approach flanking columns
            39.2f to 14.2f, 39.2f to 17.2f, 39.2f to 20.2f,
            56.2f to 14.2f, 56.2f to 17.2f, 56.2f to 20.2f,
            // Flanking #7 Notice Board
            39.5f to 24.5f, 55.5f to 24.5f,
            // Eastern Cypress Promenade — Twin 3-tree columns (open at ty 34..36 for Boulevard!)
            71.0f to 29.0f, 71.0f to 31.8f, 71.0f to 38.8f,
            78.0f to 29.0f, 78.0f to 31.8f, 78.0f to 38.8f,
            // #14 Cypress Terrace waterfront accents
            68.5f to 60.0f, 79.0f to 60.0f, 88.5f to 56.5f, 92.5f to 64.5f,
            // NW/NE Palace Garden corners
            21.5f to 3.5f, 35.5f to 3.5f, 59.5f to 3.5f, 65.5f to 3.5f
        )) {
            add(PropType.TREE_CYPRESS, cx, cy, "Royal Cypress")
        }

        // 12. Lush Oak & Birch Trees (variant 0 & variant 1) + Medieval Conifer Pines
        val lushCoords = listOf(
            21.0f to 8.0f, 35.5f to 8.0f, 60.0f to 7.5f, 65.5f to 7.5f,
            3.0f to 14.0f, 16.5f to 21.0f, 36.0f to 20.5f, 67.5f to 23.0f,
            12.0f to 25.0f, 12.0f to 41.0f, 86.0f to 26.0f, 86.0f to 41.5f,
            // Southern Wharf Park, Bakery Village & Cypress Terrace groves
            5.0f to 54.0f, 25.0f to 57.0f, 30.0f to 62.5f, 36.0f to 63.0f,
            56.0f to 63.0f, 62.0f to 62.5f, 67.0f to 58.0f, 87.0f to 57.5f,
            18.5f to 64.0f, 75.5f to 64.5f
        )
        lushCoords.forEachIndexed { i, (lx, ly) ->
            add(PropType.TREE_LUSH, lx, ly, if (i % 2 == 0) "City Oak" else "Silver Birch", variant = i % 2)
        }

        for ((px, py) in listOf(
            18.5f to 5.5f, 73.5f to 3.5f, 93.0f to 3.5f, 93.0f to 14.0f,
            2.5f to 23.0f, 2.5f to 45.5f, 92.5f to 45.5f,
            2.5f to 64.5f, 27.5f to 65.0f, 64.5f to 65.0f, 92.5f to 54.5f
        )) {
            add(PropType.TREE_PINE, px, py, "Lugunica Pine")
        }

        // 13. Benches (including the 3 iconic SE Canal Waterfront Benches!), Flower Carts, Tables, Supply Props
        for ((bx, by) in listOf(
            // 3 Waterfront Canal Benches east of South Bridge (#14 reference detail!)
            61.5f to 56.2f, 65.5f to 56.2f, 69.5f to 56.2f,
            // South Wharf Park & Bakery benches
            38.0f to 56.2f, 54.0f to 56.2f, 19.0f to 56.2f,
            // Southern Rampart Promenade benches
            23.0f to 45.2f, 38.0f to 45.2f, 57.0f to 45.2f, 79.0f to 45.2f,
            // Central Plaza & Monument Square benches
            42.5f to 33.5f, 53.5f to 33.5f, 23.5f to 29.0f, 27.5f to 29.0f,
            23.5f to 39.5f, 27.5f to 39.5f, 15.5f to 14.0f, 84.5f to 33.0f
        )) {
            add(PropType.WOOD_BENCH, bx, by, "City Bench")
        }

        for ((fx, fy) in listOf(
            41.5f to 36.5f, 55.0f to 36.5f, 29.5f to 36.8f, 69.0f to 60.5f, 34.5f to 59.5f
        )) {
            add(PropType.FLOWER_CART, fx, fy, "Blossom Cart")
        }

        for ((hx, hy) in listOf(
            81.5f to 8.2f, 86.5f to 11.0f, 90.0f to 11.5f, 6.0f to 21.5f, 11.5f to 62.5f
        )) {
            add(PropType.HAY_WOODPILE, hx, hy, "Hay & Firewood Pile")
        }

        for ((txPos, tyPos) in listOf(
            23.5f to 21.2f, 27.0f to 21.2f, 61.5f to 39.5f, 14.5f to 63.0f, 84.5f to 63.0f
        )) {
            add(PropType.WOOD_TABLE, txPos, tyPos, "Outdoor Café Table")
        }

        for ((bx, by) in listOf(
            21.5f to 21.2f, 34.0f to 21.2f, 56.5f to 21.2f, 75.5f to 21.5f,
            13.5f to 31.2f, 18.2f to 31.2f, 74.5f to 11.5f, 84.5f to 10.5f,
            3.5f to 58.5f, 22.0f to 62.5f, 79.0f to 62.5f, 43.0f to 60.5f
        )) {
            add(PropType.BARREL, bx, by, "Oak Supply Barrel")
        }

        for ((cx, cy) in listOf(
            38.0f to 33.0f, 58.2f to 33.0f, 14.5f to 39.5f, 66.0f to 39.0f,
            82.5f to 22.2f, 5.5f to 12.8f, 24.5f to 58.5f, 39.0f to 60.0f, 89.0f to 62.8f
        )) {
            add(PropType.CRATE, cx, cy, "Merchant Crate")
        }

        for ((px, py) in listOf(
            45.5f to 29.8f, 50.5f to 29.8f, 45.5f to 36.2f, 50.5f to 36.2f,
            15.0f to 31.2f, 17.0f to 31.2f, 58.0f to 21.2f, 61.5f to 21.2f,
            72.0f to 59.0f, 78.0f to 59.0f, 30.0f to 21.2f, 81.5f to 62.2f
        )) {
            add(PropType.POTTED_PLANT, px, py, "Potted Shrub")
        }

        for ((lx, ly) in listOf(
            5.0f to 20.5f, 16.5f to 63.0f, 86.5f to 63.5f, 88.5f to 22.5f
        )) {
            add(PropType.CLOTHESLINE, lx, ly, "Neighborhood Laundry")
        }

        for ((fx, fy) in listOf(
            33.0f to 55.0f, 60.0f to 55.0f, 22.0f to 55.0f, 83.0f to 55.0f,
            4.5f to 59.5f, 90.0f to 59.5f, 75.5f to 42.5f, 26.0f to 41.0f
        )) {
            add(PropType.GARDEN_FLOWER, fx, fy, "Capital Blossoms")
        }

        for ((bx, by) in listOf(
            22.0f to 7.0f, 35.0f to 7.0f, 60.0f to 6.5f, 64.5f to 6.5f,
            26.0f to 58.0f, 59.0f to 61.0f, 70.0f to 30.5f, 77.0f to 40.5f
        )) {
            add(PropType.BUSH_CLUSTER, bx, by, "Trimmed Hedge")
        }

        return out
    }
}
