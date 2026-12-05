package com.example.game.graphics

import com.example.game.engine.GameBalance
import com.example.game.model.Direction8
import com.example.game.model.EnemyArchetype
import com.example.game.model.EnemyRuntime
import com.example.game.model.MapId
import com.example.game.model.NpcId
import com.example.game.model.NpcRuntime
import com.example.game.model.NpcScheduleSpot
import com.example.game.model.PropAngle
import com.example.game.model.PropType
import com.example.game.model.TimePhase
import com.example.game.model.WorldProp

/**
 * Tile legend (32x32 HD pixel tiles):
 * . = grass | , = flowers | c = cobblestone | g = plaza_gold | d = dirt
 * w = water | b = bridge | f = wood_floor | s = cellar_stone
 * # = wall_brick (solid) | T = wall_timber (solid) | R = roof_red (solid) | B = roof_blue (solid)
 * t = tree (solid) | F = fountain (solid) | H = hedge (solid)
 */
data class GameMapData(
    val id: MapId,
    val width: Int,
    val height: Int,
    val rows: List<String>,
    val isInterior: Boolean = false
) {
    val tileSize: Float = 32f
    val worldWidth: Float get() = width * tileSize
    val worldHeight: Float get() = height * tileSize

    fun tileCharAt(tx: Int, ty: Int): Char {
        if (ty !in rows.indices) return '#'
        val row = rows[ty]
        if (tx !in row.indices) return '#'
        return row[tx]
    }

    fun isSolidAtWorld(wx: Float, wy: Float): Boolean {
        val tx = (wx / tileSize).toInt()
        val ty = (wy / tileSize).toInt()
        return when (tileCharAt(tx, ty)) {
            '#', 'T', 'R', 'B', 't', 'F', 'H', 'w', 'X', 'Y' -> true
            else -> false
        }
    }

    fun tileIdForChar(ch: Char): String = when (ch) {
        '.' -> "grass"
        ',' -> "flowers"
        'c' -> "cobble"
        'g' -> "plaza_gold"
        'd' -> "dirt"
        'w' -> "water"
        'b' -> "bridge"
        'f' -> "wood_floor"
        's' -> "cellar_stone"
        '#' -> "wall_brick"
        'T' -> "wall_timber"
        'R' -> "roof_red"
        'B' -> "roof_blue"
        't' -> "tree"
        'F' -> "fountain"
        'H' -> "hedge"
        'X' -> "cobble"
        'Y' -> "grass"
        else -> "cobble"
    }
}

object WorldMaps {

    private fun buildGrandRoyalPlazaRows(): List<String> {
        val w = 64
        val h = 46
        val g = Array(h) { CharArray(w) { 'c' } }

        fun fill(x1: Int, y1: Int, x2: Int, y2: Int, ch: Char) {
            for (y in y1.coerceIn(0, h - 1)..y2.coerceIn(0, h - 1)) {
                for (x in x1.coerceIn(0, w - 1)..x2.coerceIn(0, w - 1)) {
                    g[y][x] = ch
                }
            }
        }

        // Outer royal border: dense palace treeline & stone perimeter wall
        fill(0, 0, w - 1, 0, 't')
        fill(0, h - 1, w - 1, h - 1, 't')
        fill(0, 0, 0, h - 1, 't')
        fill(w - 1, 0, w - 1, h - 1, 't')
        fill(1, 1, w - 2, 1, '#')
        fill(1, h - 2, w - 2, h - 2, '#')
        fill(1, 1, 1, h - 2, '#')
        fill(w - 2, 1, w - 2, h - 2, '#')

        // Soft grass/flower inner margins along outer corners
        fill(2, 2, 17, 19, 'c')
        fill(46, 2, 61, 19, 'c')
        fill(2, 27, 19, 43, 'c')
        fill(44, 27, 61, 43, 'c')

        // ── 1. NORTH-CENTRAL ROYAL PALACE GATES & HEDGE-GARDEN LABYRINTH (tx 19..44, ty 2..16) ──
        fill(19, 2, 44, 16, '.')
        fill(20, 5, 43, 6, 'g') // Inner palace forecourt
        // Palace wall & wings ('X' renders cobble beneath building sprite)
        fill(28, 2, 35, 4, 'X') // Grand Palace Hall (BUILDING_MANOR)
        fill(21, 2, 25, 4, 'X') // West Palace Wing
        fill(38, 2, 42, 4, 'X') // East Palace Wing
        // Outer hedge enclosure around royal garden labyrinth
        fill(19, 7, 19, 15, 'H')
        fill(44, 7, 44, 15, 'H')
        fill(19, 15, 44, 15, 'H')
        // Internal staggered hedge maze rows (2-tile wide walkable garden lanes!)
        fill(21, 9, 42, 9, 'H')
        fill(21, 12, 42, 12, 'H')
        // Vertical hedge dividers creating authentic maze turns
        fill(26, 7, 26, 8, 'H')
        fill(37, 7, 37, 8, 'H')
        fill(31, 10, 32, 11, 'H')
        fill(23, 13, 23, 14, 'H')
        fill(40, 13, 40, 14, 'H')
        // Carve guaranteed 2–4 tile wide maze openings
        fill(30, 15, 33, 15, 'g') // Grand South Arch into Maze
        fill(19, 13, 19, 14, 'c') // West shortcut from Tavern/NW Quarter
        fill(44, 13, 44, 14, 'c') // East shortcut from NE Armory
        fill(26, 12, 28, 12, 'g') // South-inner lane W opening
        fill(35, 12, 37, 12, 'g') // South-inner lane E opening
        fill(21, 9, 23, 9, 'g')   // North-inner lane W opening
        fill(40, 9, 42, 9, 'g')   // North-inner lane E opening
        fill(30, 9, 33, 9, 'g')   // Center opening behind central divider
        fill(28, 7, 35, 8, 'g')   // Inner sanctuary court leading to Palace chest
        // Flower-bed accents along safe garden edges
        g[7][21] = ','; g[7][42] = ','; g[10][24] = ','; g[10][39] = ','
        g[13][28] = ','; g[13][35] = ','
        // Palace South Forecourt
        fill(20, 16, 43, 16, 'c')
        fill(30, 16, 33, 16, 'g')

        // ── 2. GRAND CENTRAL FOUNTAIN PLAZA (tx 22..41, ty 17..31) ──
        fill(22, 17, 41, 31, 'g')
        fill(23, 18, 40, 30, 'c')
        // Lush central fountain garden diamond
        fill(28, 19, 35, 24, '.')
        fill(29, 20, 34, 23, 'c')
        g[19][28] = ','; g[19][35] = ','; g[24][28] = ','; g[24][35] = ','
        // Fountain basin solid tiles (center = tile 31..32, 21..22 -> world 1024f, 704f)
        fill(31, 21, 32, 22, 'F')
        // Gold tile cross rays radiating from fountain
        fill(31, 17, 32, 19, 'g')
        fill(31, 25, 32, 31, 'g')
        fill(22, 23, 27, 24, 'g')
        fill(36, 23, 41, 24, 'g')

        // ── 3. NW CORNER — ALCHEMIST & APOTHECARY TOWNHOUSE MAZE (tx 2..18, ty 2..20) ──
        // Distinct winding lanes between multi-angle townhouses
        fill(5, 2, 8, 3, 'X')     // North-west Alchemy House
        fill(12, 2, 15, 4, 'X')   // Guild Hall Annex
        fill(2, 6, 3, 9, 'X')     // Apothecary West Cottage
        fill(11, 7, 13, 9, 'X')   // Middle Lane Townhouse
        fill(16, 6, 17, 8, 'H')   // Courtyard topiary divider
        fill(4, 12, 7, 14, 'X')   // Herbalist Residence
        fill(10, 13, 12, 15, 'X') // Cobbler House
        fill(2, 17, 5, 19, 'X')   // West Boulevard Rowhouse
        fill(9, 18, 12, 20, 'X')  // Watchman Lodge
        // Silver Dragon Inn tucked along Tavern Lane (tx 17..19, ty 10..12)
        fill(17, 10, 18, 11, 'X')
        // Apothecary courtyard paving (tx 5..9, ty 6..9)
        fill(5, 6, 9, 9, 'g')
        g[6][5] = ','; g[9][5] = ','
        // Stone maze low wall accents (leaving wide 2–3 tile walkable lanes everywhere)
        fill(5, 16, 6, 16, 'H')
        fill(14, 18, 15, 19, 'H')
        // Preserve backward-compatible open plaza strip around tile (16, 14) = world (512f, 448f) & Inn door (19,14) = (608f,448f)
        fill(14, 13, 21, 16, 'c')
        // Secret NW chest pocket at tile (3, 3) open via (4, 3..5)
        fill(2, 2, 4, 5, 'd')

        // ── 4. NE CORNER — ROYAL BLACKSMITH & ARMORY BAZAAR MAZE (tx 45..61, ty 2..20) ──
        fill(48, 2, 51, 4, 'X')   // Knight Barracks W
        fill(54, 2, 57, 3, 'X')   // Royal Foundry
        fill(60, 6, 61, 9, 'X')   // East Watch Towerhouse
        fill(49, 7, 51, 9, 'X')   // Armory Guild House
        fill(46, 6, 47, 8, 'H')   // Topiary screen
        fill(55, 12, 58, 14, 'X') // Fletcher Workshop
        fill(49, 13, 52, 15, 'X') // Shieldsmith House
        fill(57, 17, 60, 19, 'X') // East Gate Inn Annex
        fill(50, 18, 53, 20, 'X') // Quartermaster Hall
        // Armory Bazaar courtyard (tx 53..57, ty 6..10)
        fill(53, 6, 57, 10, 'd')
        fill(54, 7, 56, 9, 'g')
        // Low masonry partitions adding maze turns without blocking paths
        fill(46, 12, 47, 12, '#')
        fill(59, 13, 59, 14, '#')
        fill(46, 18, 47, 19, 'H')
        // Secret NE chest alcove at tile (59, 3) open via (58..60, 4..5)
        fill(58, 2, 61, 5, 'd')

        // ── 5. SW CORNER — MORNING BAKERY, CAFÉ & COTTAGE MAZE (tx 2..19, ty 27..43) ──
        fill(3, 28, 6, 30, 'X')   // Millhouse Cottage
        fill(10, 27, 13, 29, 'X') // Tailor Shop
        fill(16, 28, 18, 30, 'X') // Cheese Cellar
        fill(2, 33, 3, 36, 'X')   // West Baker's Oven
        fill(13, 33, 15, 35, 'X') // Café Townhouse
        fill(11, 39, 14, 41, 'X') // Canal Weaver Cottage
        fill(5, 41, 8, 42, 'H')   // South Bakery Hedge
        // Bakery Courtyard (tx 6..10, ty 35..38)
        fill(6, 35, 10, 38, 'g')
        g[35][6] = ','; g[38][10] = ','
        // Café lawn pocket
        fill(16, 33, 18, 36, '.')
        fill(16, 39, 18, 42, '.')
        // Winding hedge walls inside SW quarter
        fill(7, 32, 9, 32, 'H')
        fill(17, 37, 18, 37, 'H')
        // Secret SW chest pocket at tile (3, 41)
        fill(2, 39, 4, 42, 'd')

        // ── 6. SE CORNER — CURIO, RELIC & FLORIST TERRACE MAZE (tx 44..61, ty 27..43) ──
        fill(45, 28, 48, 30, 'X') // Antiquarian House
        fill(51, 27, 54, 29, 'X') // Royal Cartographer
        fill(57, 28, 60, 30, 'X') // Florist Villa
        fill(60, 33, 61, 36, 'X') // Relic Vault
        fill(48, 33, 50, 35, 'X') // Glassblower Cottage
        fill(49, 39, 52, 41, 'X') // Botanist Conservatory
        fill(55, 41, 58, 42, 'H') // South Rose Hedge
        // Curio Terrace Courtyard (tx 53..57, ty 35..38)
        fill(53, 35, 57, 38, 'g')
        g[35][57] = ','; g[38][53] = ','
        // Lush garden terrace strips
        fill(45, 33, 46, 36, '.')
        fill(45, 39, 47, 42, '.')
        g[34][45] = ','; g[40][46] = ','
        // Winding topiary maze partitions
        fill(54, 32, 56, 32, 'H')
        fill(45, 37, 46, 37, 'H')
        // Secret SE chest pocket at tile (59, 41)
        fill(59, 39, 61, 42, 'd')

        // ── 7. GRAND E-W BOULEVARD (open gates W & E) ──
        fill(0, 23, 21, 25, 'c')
        fill(42, 23, 63, 25, 'c')
        fill(2, 24, 21, 24, 'g')
        fill(42, 24, 61, 24, 'g')

        // ── 8. SOUTH GRAND CANAL, 3 BRIDGES & SOUTHERN CANAL PARK (tx 20..43, ty 32..43) ──
        fill(20, 32, 43, 35, 'c')
        fill(20, 36, 43, 38, 'w') // Canal water
        // 3 Wide Bridges spanning canal
        fill(23, 36, 25, 38, 'b') // West Bridge
        fill(30, 36, 33, 38, 'b') // Grand Central Royal Bridge
        fill(38, 36, 40, 38, 'b') // East Bridge
        // Southern Canal Park & connecting paths to SW/SE corners
        fill(20, 39, 43, 43, '.')
        fill(20, 40, 43, 41, 'c')
        fill(30, 39, 33, 42, 'g')
        g[39][21] = ','; g[39][27] = ','; g[39][36] = ','; g[39][42] = ','
        g[42][22] = ','; g[42][28] = ','; g[42][35] = ','; g[42][41] = ','

        // Keep direct inner avenues clear between corners and Central Plaza
        fill(19, 20, 21, 35, 'c') // West inner ring road
        fill(42, 20, 44, 35, 'c') // East inner ring road
        fill(2, 21, 18, 22, 'c')  // NW->West Boulevard collector
        fill(45, 21, 61, 22, 'c') // NE->East Boulevard collector
        fill(18, 40, 20, 42, 'c') // SW->Canal Park east-west lane
        fill(43, 40, 45, 42, 'c') // SE->Canal Park east-west lane

        return g.map { String(it) }
    }

    private val mapRows: Map<MapId, GameMapData> = mapOf(
        MapId.ROYAL_PLAZA to GameMapData(
            id = MapId.ROYAL_PLAZA,
            width = 64,
            height = 46,
            rows = buildGrandRoyalPlazaRows()
        ),
        MapId.BACK_ALLEY to GameMapData(
            id = MapId.BACK_ALLEY,
            width = 28,
            height = 20,
            rows = listOf(
                "############################",
                "#ccccccddddddddddddddcccccc#",
                "#cc##ccdddd##dddd##ddcccccc#",
                "#cc##ccdddd##dddd##ddcccccc#",
                "#ccccccddddddddddddddcccccc#",
                "#ccccccccccddddddcccccccccc#",
                "#cRRRccccccddddddccccccBBB##",
                "#cTTTccccccddddddccccccTTT##",
                "cccccccccccddddddddccccccccc",
                "cccccccccccddddddddccccccccc",
                "#c###ccccccddddddddcccccc###",
                "#c###ccccccddddddcccccccc###",
                "#ccccccccccddddddcccccccccc#",
                "#ccccccddddddddddddddcccccc#",
                "#cc##ccddddccccccddddcccccc#",
                "#cc##ccddddccccccddddcccccc#",
                "#ccccccddddccccccddddcccccc#",
                "#ccccccddddccccccddddcccccc#",
                "###########cccccc###########",
                "###########cccccc###########"
            )
        ),
        MapId.SLUMS_DISTRICT to GameMapData(
            id = MapId.SLUMS_DISTRICT,
            width = 30,
            height = 22,
            rows = listOf(
                "tttttttttttttcccccc##ttttttttt",
                "tttddd#######cccccc##ttttttttt",
                "ttdddd#RRRRR#ccccccdddddddtttt",
                "tddddd#TTTTT#ccccccddddddddttt",
                "tddddddddddddccccccccddddddttt",
                "tdddwwwwwwwwwwwbbbwwwwwwdddttt",
                "tdddwwwwwwwwwwwbbbwwwwwwdddttt",
                "tdddddddddddddddddccccccdddttt",
                "tddddBBBBdddddddddcBBBBcdddttt",
                "tddddTTTTdddddddddccccccdddttt",
                "tddddddddddddddddddddddddddttt",
                "tdddd###ddddddd#####dddddddttt",
                "tdddd###ddddddd#sss#dddddddttt",
                "tdddddddddddddd#sss#dddddddttt",
                "tddddddddddddddddddddddddddttt",
                "tdd,,dddddddRRRddddddddddddttt",
                "tdddddddddddTTTddddddddddddttt",
                "tddddddddddddddddddddddddddttt",
                "ttddddddddddddddddddddddddtttt",
                "tttddddddddddddddddddddddttttt",
                "tttttttttttttttttttttttttttttt",
                "tttttttttttttttttttttttttttttt"
            )
        ),
        MapId.LOOT_CELLAR to GameMapData(
            id = MapId.LOOT_CELLAR,
            width = 20,
            height = 16,
            isInterior = true,
            rows = listOf(
                "####################",
                "#ssssssssssssssssss#",
                "#s##ssssssssssss##s#",
                "#ssssssssssssssssss#",
                "#sssss########sssss#",
                "#ssssssssssssssssss#",
                "#ssssssssssssssssss#",
                "#ss##ssssssssss##ss#",
                "#ss##ssssssssss##ss#",
                "#ssssssssssssssssss#",
                "#ssssssssssssssssss#",
                "#ssssssffffffssssss#",
                "#ssssssffffffssssss#",
                "#ssssssssssssssssss#",
                "########ssss########",
                "########ssss########"
            )
        ),
        MapId.CAPITAL_INN to GameMapData(
            id = MapId.CAPITAL_INN,
            width = 20,
            height = 16,
            isInterior = true,
            rows = listOf(
                "####################",
                "#ffffffffffffffffff#",
                "#f####ffffffff####f#",
                "#ffffffffffffffffff#",
                "#fffff########fffff#",
                "#ffffffffffffffffff#",
                "#fff##ffffffff##fff#",
                "#fff##ffffffff##fff#",
                "#ffffffffffffffffff#",
                "#ffffffffffffffffff#",
                "#ff##ffffffffff##ff#",
                "#ffffffffffffffffff#",
                "#ffffffffffffffffff#",
                "#ffffffffffffffffff#",
                "########ffff########",
                "########ffff########"
            )
        ),
        MapId.FOREST_PATH to GameMapData(
            id = MapId.FOREST_PATH,
            width = 32,
            height = 20,
            rows = listOf(
                "tttttttttttttttttttttttttttttttt",
                "ttt..,,,....ttttttt....,,,..tttt",
                "tt..dddddd..ttttttt..dddddd...tt",
                "t..dddddddd..ttttt..dddddddd...t",
                "t.dddddddddd..ttt..dddddddddd..t",
                "dddddddddddddd...ddddddddddddddd",
                "dddddddddddddddddddddddddddddddd",
                "t..ddddddwwwbbbbbbbwwwdddddd...t",
                "tt.,ddddwwwwwwwwwwwwwwwdddd,..tt",
                "ttt.ddddwwwbbbbbbbbbwwwdddd..ttt",
                "tt..ddddddddddddddddddddddd...tt",
                "t..ddd,,,dddddddddddddd,,,ddd..t",
                "t.dddddddddddddddddddddddddddd.t",
                "t..ddddddddddtttttddddddddddd..t",
                "tt..ddddddd..ttttt..dddddddd..tt",
                "ttt...,,,,...ttttt...,,,,....ttt",
                "tttt.........ttttt..........tttt",
                "ttttt..,,,,..ttttt..,,,,...ttttt",
                "tttttttttttttttttttttttttttttttt",
                "tttttttttttttttttttttttttttttttt"
            )
        ),
        MapId.ROSWALL_COURTYARD to GameMapData(
            id = MapId.ROSWALL_COURTYARD,
            width = 30,
            height = 22,
            rows = listOf(
                "ttttXXXXXXXXXXXXXXXXXXXXXXtttt",
                "ttt#XXXXXXXXXXXXXXXXXXXXXX#ttt",
                "tt##XXXXXXXXXXXXXXXXXXXXXX##tt",
                "t..,,,cccccccccccccccccc,,,..t",
                "t.,...cccccccccccccccccc...,t.",
                "t..HH.cccccggggggggccccc.HH..t",
                "t..HH.cccccg......gccccc.HH..t",
                "t.....cccccg..FF..gccccc.....t",
                "t..,,,cccccg......gccccc,,,..t",
                "d..,,,cccccggggggggccccc,,,..t",
                "d.....cccccccccccccccccc.....t",
                "d..HH.cccccccccccccccccc.HH..t",
                "t..HH.cccccccccccccccccc.HH..t",
                "t.,.......cccccccccc.......,t.",
                "t..,,,,,..cccccccccc..,,,,,..t",
                "t..XXXX...cccccccccc...XXXX..t",
                "t..XXXX...cccccccccc...XXXX..t",
                "t.........cccccccccc.........t",
                "tt..,,,,..cccccccccc..,,,,..tt",
                "ttt.......cccccccccc.......ttt",
                "ttttHHHHHHccccccccccHHHHHHtttt",
                "tttttttttttttttttttttttttttttt"
            )
        )
    )

    fun getMap(id: MapId): GameMapData = mapRows.getValue(id)

    fun initialProps(): List<WorldProp> = listOf(
        // ============================================================
        // 1. GRAND ROYAL PALACE PLAZA (64x46 maze — 138 richly angled props)
        // ============================================================
        // --- District A: North-Central Royal Palace Gates & Hedge-Garden Maze ---
        WorldProp("bldg_palace_main", PropType.BUILDING_MANOR, MapId.ROYAL_PLAZA, 1024f, 152f, "Royal Palace Hall", angle = PropAngle.FRONT),
        WorldProp("bldg_palace_west", PropType.BUILDING_BLUE_SHOP, MapId.ROYAL_PLAZA, 752f, 152f, "Palace West Wing", angle = PropAngle.ISO_SE),
        WorldProp("bldg_palace_east", PropType.BUILDING_BLUE_SHOP, MapId.ROYAL_PLAZA, 1296f, 152f, "Palace East Wing", angle = PropAngle.ISO_SW),
        WorldProp("arch_palace_south", PropType.ROSE_ARCH, MapId.ROYAL_PLAZA, 1024f, 496f, "Royal Labyrinth Gate", angle = PropAngle.FRONT),
        WorldProp("arch_palace_inner", PropType.ROSE_ARCH, MapId.ROYAL_PLAZA, 1024f, 298f, "Inner Sanctum Arch", angle = PropAngle.FRONT),
        WorldProp("statue_palace_nw", PropType.ROYAL_STATUE, MapId.ROYAL_PLAZA, 896f, 198f, "Dragon Saint Monument", angle = PropAngle.ISO_SW),
        WorldProp("statue_palace_ne", PropType.ROYAL_STATUE, MapId.ROYAL_PLAZA, 1152f, 198f, "Dragon Saint Monument", angle = PropAngle.ISO_SE),
        WorldProp("statue_maze_w", PropType.ROYAL_STATUE, MapId.ROYAL_PLAZA, 912f, 520f, "Labyrinth Guard Statue", angle = PropAngle.ISO_SW),
        WorldProp("statue_maze_e", PropType.ROYAL_STATUE, MapId.ROYAL_PLAZA, 1136f, 520f, "Labyrinth Guard Statue", angle = PropAngle.ISO_SE),
        WorldProp("banner_pal_1", PropType.ROYAL_BANNER, MapId.ROYAL_PLAZA, 848f, 206f, "Palace Banner", angle = PropAngle.ISO_SW),
        WorldProp("banner_pal_2", PropType.ROYAL_BANNER, MapId.ROYAL_PLAZA, 1200f, 206f, "Palace Banner", angle = PropAngle.ISO_SE),
        WorldProp("banner_pal_3", PropType.ROYAL_BANNER, MapId.ROYAL_PLAZA, 944f, 504f, "Royal Crest Banner", angle = PropAngle.ISO_SW),
        WorldProp("banner_pal_4", PropType.ROYAL_BANNER, MapId.ROYAL_PLAZA, 1104f, 504f, "Royal Crest Banner", angle = PropAngle.ISO_SE),
        WorldProp("tree_pal_w", PropType.TREE_LUSH, MapId.ROYAL_PLAZA, 672f, 192f, "Palace Cypress", variant = 0),
        WorldProp("tree_pal_e", PropType.TREE_LUSH, MapId.ROYAL_PLAZA, 1376f, 192f, "Palace Birch", variant = 1),
        WorldProp("flower_pal_1", PropType.GARDEN_FLOWER, MapId.ROYAL_PLAZA, 688f, 240f, "Royal Roses"),
        WorldProp("flower_pal_2", PropType.GARDEN_FLOWER, MapId.ROYAL_PLAZA, 1360f, 240f, "Royal Roses"),
        WorldProp("flower_pal_3", PropType.GARDEN_FLOWER, MapId.ROYAL_PLAZA, 784f, 336f, "Maze Lavender"),
        WorldProp("flower_pal_4", PropType.GARDEN_FLOWER, MapId.ROYAL_PLAZA, 1264f, 336f, "Maze Lavender"),
        WorldProp("flower_pal_5", PropType.GARDEN_FLOWER, MapId.ROYAL_PLAZA, 912f, 432f, "Maze Tulips"),
        WorldProp("flower_pal_6", PropType.GARDEN_FLOWER, MapId.ROYAL_PLAZA, 1136f, 432f, "Maze Tulips"),
        WorldProp("lantern_pal_1", PropType.LANTERN, MapId.ROYAL_PLAZA, 960f, 208f, "Sanctum Lantern"),
        WorldProp("lantern_pal_2", PropType.LANTERN, MapId.ROYAL_PLAZA, 1088f, 208f, "Sanctum Lantern"),
        WorldProp("lantern_pal_3", PropType.LANTERN, MapId.ROYAL_PLAZA, 816f, 432f, "Maze Lamp"),
        WorldProp("lantern_pal_4", PropType.LANTERN, MapId.ROYAL_PLAZA, 1232f, 432f, "Maze Lamp"),
        WorldProp("bench_pal_1", PropType.WOOD_BENCH, MapId.ROYAL_PLAZA, 960f, 260f, "Sanctum Bench"),
        WorldProp("bench_pal_2", PropType.WOOD_BENCH, MapId.ROYAL_PLAZA, 1088f, 260f, "Sanctum Bench"),
        WorldProp("chest_plaza_palace", PropType.CHEST, MapId.ROYAL_PLAZA, 1024f, 208f, "Royal Labyrinth Chest", rewardItemId = "mana_crystal", rewardCoins = 80),
        WorldProp("crystal_plaza", PropType.SAVE_CRYSTAL, MapId.ROYAL_PLAZA, 1088f, 528f, "Checkpoint Save Crystal"),

        // --- District B: Grand Central Fountain Plaza ---
        WorldProp("fountain_plaza_main", PropType.FOUNTAIN_PLAZA, MapId.ROYAL_PLAZA, 1024f, 704f, "Grand Royal Fountain"),
        WorldProp("stall_abble_p", PropType.STALL_ABBLE, MapId.ROYAL_PLAZA, 896f, 848f, "Kadomon's Abble Stall", angle = PropAngle.ISO_SE, shopId = "kadomon_stand"),
        WorldProp("stall_spice_p", PropType.STALL_POTION, MapId.ROYAL_PLAZA, 1168f, 896f, "Royal Spice & Tea Stall", angle = PropAngle.ISO_SW, shopId = "plaza_tea"),
        WorldProp("notice_plaza", PropType.NOTICE_BOARD, MapId.ROYAL_PLAZA, 864f, 560f, "Royal Capital Notice Board", infoText = "ROYAL DECREE: Explore all 4 market corners—Apothecary (NW), Armory (NE), Bakery (SW), Curio Terrace (SE). Keep watch in the Back Alley west of the plaza!"),
        WorldProp("statue_plaza_w", PropType.ROYAL_STATUE, MapId.ROYAL_PLAZA, 784f, 624f, "Dragon Knight Monument", angle = PropAngle.ISO_SW),
        WorldProp("statue_plaza_e", PropType.ROYAL_STATUE, MapId.ROYAL_PLAZA, 1264f, 624f, "Dragon Knight Monument", angle = PropAngle.ISO_SE),
        WorldProp("banner_plaza_nw", PropType.ROYAL_BANNER, MapId.ROYAL_PLAZA, 736f, 704f, "Royal Crest Banner", angle = PropAngle.ISO_SW),
        WorldProp("banner_plaza_ne", PropType.ROYAL_BANNER, MapId.ROYAL_PLAZA, 1312f, 704f, "Royal Crest Banner", angle = PropAngle.ISO_SE),
        WorldProp("banner_plaza_sw", PropType.ROYAL_BANNER, MapId.ROYAL_PLAZA, 752f, 928f, "Plaza Banner", angle = PropAngle.ISO_SW),
        WorldProp("banner_plaza_se", PropType.ROYAL_BANNER, MapId.ROYAL_PLAZA, 1296f, 928f, "Plaza Banner", angle = PropAngle.ISO_SE),
        WorldProp("tree_plaza_nw", PropType.TREE_LUSH, MapId.ROYAL_PLAZA, 816f, 608f, "Fountain Oak", variant = 0),
        WorldProp("tree_plaza_ne", PropType.TREE_LUSH, MapId.ROYAL_PLAZA, 1232f, 608f, "Fountain Birch", variant = 1),
        WorldProp("tree_plaza_sw", PropType.TREE_LUSH, MapId.ROYAL_PLAZA, 800f, 912f, "South Plaza Oak", variant = 1),
        WorldProp("tree_plaza_se", PropType.TREE_LUSH, MapId.ROYAL_PLAZA, 1248f, 912f, "South Plaza Birch", variant = 0),
        WorldProp("cart_plaza_west", PropType.FLOWER_CART, MapId.ROYAL_PLAZA, 784f, 832f, "Capital Flower Cart", angle = PropAngle.ISO_SE),
        WorldProp("cart_plaza_east", PropType.FLOWER_CART, MapId.ROYAL_PLAZA, 1264f, 832f, "Tea Merchant Wagon", angle = PropAngle.ISO_SW),
        WorldProp("flower_p1", PropType.GARDEN_FLOWER, MapId.ROYAL_PLAZA, 912f, 624f, "Plaza Marigolds"),
        WorldProp("flower_p2", PropType.GARDEN_FLOWER, MapId.ROYAL_PLAZA, 1136f, 624f, "Plaza Roses"),
        WorldProp("flower_p3", PropType.GARDEN_FLOWER, MapId.ROYAL_PLAZA, 912f, 768f, "Plaza Tulips"),
        WorldProp("flower_p4", PropType.GARDEN_FLOWER, MapId.ROYAL_PLAZA, 1136f, 768f, "Plaza Lavender"),
        WorldProp("bush_p1", PropType.BUSH_CLUSTER, MapId.ROYAL_PLAZA, 880f, 672f, "Fountain Shrub"),
        WorldProp("bush_p2", PropType.BUSH_CLUSTER, MapId.ROYAL_PLAZA, 1168f, 672f, "Fountain Shrub"),
        WorldProp("plant_p1", PropType.POTTED_PLANT, MapId.ROYAL_PLAZA, 844f, 856f, "Potted Olive Shrub"),
        WorldProp("plant_p2", PropType.POTTED_PLANT, MapId.ROYAL_PLAZA, 1218f, 904f, "Potted Sunflowers"),
        WorldProp("bench_p1", PropType.WOOD_BENCH, MapId.ROYAL_PLAZA, 880f, 720f, "Fountain West Bench"),
        WorldProp("bench_p2", PropType.WOOD_BENCH, MapId.ROYAL_PLAZA, 1168f, 720f, "Fountain East Bench"),
        WorldProp("bench_p3", PropType.WOOD_BENCH, MapId.ROYAL_PLAZA, 1024f, 592f, "Fountain North Bench"),
        WorldProp("lantern_p1", PropType.LANTERN, MapId.ROYAL_PLAZA, 832f, 768f, "Plaza Lantern"),
        WorldProp("lantern_p2", PropType.LANTERN, MapId.ROYAL_PLAZA, 1216f, 768f, "Plaza Lantern"),
        WorldProp("lantern_p3", PropType.LANTERN, MapId.ROYAL_PLAZA, 960f, 944f, "Promenade Lantern"),
        WorldProp("lantern_p4", PropType.LANTERN, MapId.ROYAL_PLAZA, 1088f, 944f, "Promenade Lantern"),
        WorldProp("barrel_p1", PropType.BARREL, MapId.ROYAL_PLAZA, 944f, 848f, "Abble Barrel"),
        WorldProp("crate_p1", PropType.ABBLE_CRATE, MapId.ROYAL_PLAZA, 856f, 886f, "Abble Crate"),
        WorldProp("crate_p2", PropType.CRATE, MapId.ROYAL_PLAZA, 1122f, 904f, "Tea Spice Crate"),
        WorldProp("sign_plaza_center_w", PropType.SIGNPOST, MapId.ROYAL_PLAZA, 720f, 736f, "W: Back Alley • NW: Apothecary • SW: Bakery"),
        WorldProp("sign_plaza_center_e", PropType.SIGNPOST, MapId.ROYAL_PLAZA, 1328f, 736f, "E: Forest Trail • NE: Armory • SE: Curios"),

        // --- District C: NW Corner — Alchemist & Apothecary Quarter + Silver Dragon Inn ---
        WorldProp("bldg_nw_alch", PropType.BUILDING_BLUE_SHOP, MapId.ROYAL_PLAZA, 224f, 122f, "Alchemist Guildhall", angle = PropAngle.ISO_SE),
        WorldProp("bldg_nw_annex", PropType.BUILDING_RED_INN, MapId.ROYAL_PLAZA, 448f, 152f, "Royal Merchant Guild", angle = PropAngle.ISO_SW),
        WorldProp("bldg_nw_cot", PropType.BUILDING_BLUE_SHOP, MapId.ROYAL_PLAZA, 96f, 304f, "Tincture Cottage", angle = PropAngle.ISO_SE),
        WorldProp("bldg_nw_mid", PropType.BUILDING_RED_INN, MapId.ROYAL_PLAZA, 400f, 304f, "Lantern Townhouse", angle = PropAngle.FRONT),
        WorldProp("bldg_nw_herb", PropType.BUILDING_BLUE_SHOP, MapId.ROYAL_PLAZA, 192f, 468f, "Herbalist Residence", angle = PropAngle.ISO_SW),
        WorldProp("bldg_nw_cob", PropType.BUILDING_RED_INN, MapId.ROYAL_PLAZA, 368f, 500f, "Cobbler House", angle = PropAngle.ISO_SE),
        WorldProp("bldg_nw_row", PropType.BUILDING_BLUE_SHOP, MapId.ROYAL_PLAZA, 128f, 628f, "West Gate Rowhouse", angle = PropAngle.FRONT),
        WorldProp("bldg_nw_lodge", PropType.BUILDING_RED_INN, MapId.ROYAL_PLAZA, 352f, 660f, "Watchman Lodge", angle = PropAngle.ISO_SW),
        WorldProp("bldg_plaza_inn", PropType.BUILDING_RED_INN, MapId.ROYAL_PLAZA, 576f, 376f, "Silver Dragon Inn", angle = PropAngle.FRONT),
        WorldProp("portal_plaza_inn", PropType.DOOR_PORTAL, MapId.ROYAL_PLAZA, 608f, 448f, "Enter Silver Dragon Inn", MapId.CAPITAL_INN, 320f, 432f),
        WorldProp("stall_potion_p", PropType.STALL_POTION, MapId.ROYAL_PLAZA, 224f, 224f, "NW Apothecary & Alchemy Stall", angle = PropAngle.FRONT, shopId = "bazaar_apothecary"),
        WorldProp("chest_plaza_nw", PropType.CHEST, MapId.ROYAL_PLAZA, 112f, 112f, "Alchemist Hidden Stash", rewardItemId = "stamina_tonic", rewardCoins = 45),
        WorldProp("tree_nw_1", PropType.TREE_LUSH, MapId.ROYAL_PLAZA, 320f, 160f, "Alchemist Birch", variant = 1),
        WorldProp("tree_nw_2", PropType.TREE_LUSH, MapId.ROYAL_PLAZA, 288f, 576f, "Tavern Lane Oak", variant = 0),
        WorldProp("lantern_nw_1", PropType.LANTERN, MapId.ROYAL_PLAZA, 176f, 256f, "Apothecary Lamp"),
        WorldProp("lantern_nw_2", PropType.LANTERN, MapId.ROYAL_PLAZA, 304f, 256f, "Apothecary Lamp"),
        WorldProp("lantern_nw_3", PropType.LANTERN, MapId.ROYAL_PLAZA, 528f, 416f, "Inn Sign Lantern"),
        WorldProp("plant_nw_1", PropType.POTTED_PLANT, MapId.ROYAL_PLAZA, 560f, 420f, "Inn Door Shrub"),
        WorldProp("plant_nw_2", PropType.POTTED_PLANT, MapId.ROYAL_PLAZA, 646f, 420f, "Inn Door Shrub"),
        WorldProp("barrel_nw_1", PropType.BARREL, MapId.ROYAL_PLAZA, 176f, 212f, "Herb Cask"),
        WorldProp("crate_nw_1", PropType.CRATE, MapId.ROYAL_PLAZA, 276f, 214f, "Glass Vial Crate"),
        WorldProp("flower_nw_1", PropType.GARDEN_FLOWER, MapId.ROYAL_PLAZA, 176f, 304f, "Moonpetal Blooms"),
        WorldProp("bench_nw_1", PropType.WOOD_BENCH, MapId.ROYAL_PLAZA, 448f, 368f, "Tavern Lane Bench"),
        WorldProp("line_nw_1", PropType.CLOTHESLINE, MapId.ROYAL_PLAZA, 288f, 384f, "Alley Washline"),

        // --- District D: NE Corner — Royal Blacksmith & Armory Bazaar ---
        WorldProp("bldg_ne_bar", PropType.BUILDING_RED_INN, MapId.ROYAL_PLAZA, 1600f, 152f, "Knight Barracks", angle = PropAngle.ISO_SE),
        WorldProp("bldg_ne_forge", PropType.BUILDING_BLUE_SHOP, MapId.ROYAL_PLAZA, 1792f, 122f, "Royal Foundry", angle = PropAngle.FRONT),
        WorldProp("bldg_ne_tow", PropType.BUILDING_RED_INN, MapId.ROYAL_PLAZA, 1952f, 304f, "East Watchhouse", angle = PropAngle.ISO_SW),
        WorldProp("bldg_ne_guild", PropType.BUILDING_BLUE_SHOP, MapId.ROYAL_PLAZA, 1616f, 304f, "Armory Guildhall", angle = PropAngle.ISO_SE),
        WorldProp("bldg_ne_fletch", PropType.BUILDING_RED_INN, MapId.ROYAL_PLAZA, 1824f, 468f, "Fletcher Workshop", angle = PropAngle.ISO_SW),
        WorldProp("bldg_ne_shield", PropType.BUILDING_BLUE_SHOP, MapId.ROYAL_PLAZA, 1632f, 500f, "Shieldsmith House", angle = PropAngle.FRONT),
        WorldProp("bldg_ne_gate", PropType.BUILDING_RED_INN, MapId.ROYAL_PLAZA, 1888f, 628f, "East Gate Annex", angle = PropAngle.ISO_SW),
        WorldProp("bldg_ne_qm", PropType.BUILDING_BLUE_SHOP, MapId.ROYAL_PLAZA, 1664f, 660f, "Quartermaster Hall", angle = PropAngle.ISO_SE),
        WorldProp("stall_armory_ne", PropType.STALL_ABBLE, MapId.ROYAL_PLAZA, 1760f, 256f, "NE Royal Armory & Forge", angle = PropAngle.ISO_SW, shopId = "plaza_armory"),
        WorldProp("chest_plaza_ne", PropType.CHEST, MapId.ROYAL_PLAZA, 1904f, 112f, "Quartermaster Strongbox", rewardItemId = "healing_herb", rewardCoins = 60),
        WorldProp("torch_ne_1", PropType.TORCH, MapId.ROYAL_PLAZA, 1712f, 248f, "Forge Brazier"),
        WorldProp("torch_ne_2", PropType.TORCH, MapId.ROYAL_PLAZA, 1808f, 248f, "Forge Brazier"),
        WorldProp("barrel_ne_1", PropType.BARREL, MapId.ROYAL_PLAZA, 1708f, 290f, "Quench Barrel"),
        WorldProp("barrel_ne_2", PropType.BARREL, MapId.ROYAL_PLAZA, 1548f, 352f, "Coal Cask"),
        WorldProp("crate_ne_1", PropType.CRATE, MapId.ROYAL_PLAZA, 1820f, 292f, "Iron Ingot Crate"),
        WorldProp("crate_ne_2", PropType.CRATE, MapId.ROYAL_PLAZA, 1744f, 528f, "Spear Rack Crate"),
        WorldProp("tree_ne_1", PropType.TREE_LUSH, MapId.ROYAL_PLAZA, 1488f, 192f, "Barracks Oak", variant = 0),
        WorldProp("tree_ne_2", PropType.TREE_LUSH, MapId.ROYAL_PLAZA, 1744f, 592f, "Foundry Birch", variant = 1),
        WorldProp("lantern_ne_1", PropType.LANTERN, MapId.ROYAL_PLAZA, 1536f, 448f, "Armory Lamp"),
        WorldProp("lantern_ne_2", PropType.LANTERN, MapId.ROYAL_PLAZA, 1856f, 368f, "Foundry Lamp"),
        WorldProp("banner_ne_1", PropType.ROYAL_BANNER, MapId.ROYAL_PLAZA, 1680f, 192f, "Knight Guild Banner", angle = PropAngle.ISO_SE),
        WorldProp("rock_ne_1", PropType.ROCK_MOSS, MapId.ROYAL_PLAZA, 1936f, 176f, "Anvil Stone"),

        // --- District E: SW Corner — Morning Bakery, Café & Cottage Lanes ---
        WorldProp("bldg_sw_mill", PropType.BUILDING_RED_INN, MapId.ROYAL_PLAZA, 160f, 980f, "Windmill Bakery House", angle = PropAngle.ISO_SE),
        WorldProp("bldg_sw_tailor", PropType.BUILDING_BLUE_SHOP, MapId.ROYAL_PLAZA, 384f, 948f, "Lugunica Tailor Shop", angle = PropAngle.FRONT),
        WorldProp("bldg_sw_cheese", PropType.BUILDING_RED_INN, MapId.ROYAL_PLAZA, 560f, 980f, "Creamery & Cellar", angle = PropAngle.ISO_SW),
        WorldProp("bldg_sw_oven", PropType.BUILDING_RED_INN, MapId.ROYAL_PLAZA, 96f, 1172f, "Brick Hearth Cottage", angle = PropAngle.ISO_SE),
        WorldProp("bldg_sw_cafe", PropType.BUILDING_BLUE_SHOP, MapId.ROYAL_PLAZA, 464f, 1140f, "Terrace Café", angle = PropAngle.ISO_SW),
        WorldProp("bldg_sw_weaver", PropType.BUILDING_BLUE_SHOP, MapId.ROYAL_PLAZA, 416f, 1332f, "Canal Weaver Cottage", angle = PropAngle.ISO_SE),
        WorldProp("stall_bakery_sw", PropType.STALL_ABBLE, MapId.ROYAL_PLAZA, 256f, 1184f, "SW Lugunica Morning Bakery", angle = PropAngle.ISO_SE, shopId = "plaza_bakery"),
        WorldProp("chest_plaza_sw", PropType.CHEST, MapId.ROYAL_PLAZA, 112f, 1328f, "Baker's Reserve Box", rewardItemId = "butter_brioche", rewardCoins = 35),
        WorldProp("table_sw_1", PropType.WOOD_TABLE, MapId.ROYAL_PLAZA, 336f, 1216f, "Café Pastry Table"),
        WorldProp("table_sw_2", PropType.WOOD_TABLE, MapId.ROYAL_PLAZA, 544f, 1120f, "Lawn Tea Table"),
        WorldProp("bench_sw_1", PropType.WOOD_BENCH, MapId.ROYAL_PLAZA, 336f, 1248f, "Café Bench"),
        WorldProp("cart_sw_1", PropType.FLOWER_CART, MapId.ROYAL_PLAZA, 192f, 1104f, "Flour & Bread Wagon", angle = PropAngle.ISO_SW),
        WorldProp("crate_sw_1", PropType.ABBLE_CRATE, MapId.ROYAL_PLAZA, 208f, 1196f, "Fresh Pie Abbles"),
        WorldProp("barrel_sw_1", PropType.BARREL, MapId.ROYAL_PLAZA, 312f, 1168f, "Cider Keg"),
        WorldProp("line_sw_1", PropType.CLOTHESLINE, MapId.ROYAL_PLAZA, 288f, 1024f, "Cottage Laundry"),
        WorldProp("tree_sw_1", PropType.TREE_LUSH, MapId.ROYAL_PLAZA, 544f, 1312f, "Bakery Oak", variant = 0),
        WorldProp("lantern_sw_1", PropType.LANTERN, MapId.ROYAL_PLAZA, 208f, 1248f, "Bakery Lamp"),
        WorldProp("lantern_sw_2", PropType.LANTERN, MapId.ROYAL_PLAZA, 480f, 1232f, "Café Lamp"),
        WorldProp("flower_sw_1", PropType.GARDEN_FLOWER, MapId.ROYAL_PLAZA, 208f, 1136f, "Buttercups"),
        WorldProp("flower_sw_2", PropType.GARDEN_FLOWER, MapId.ROYAL_PLAZA, 336f, 1232f, "Café Daisies"),

        // --- District F: SE Corner — Curio, Relic & Florist Terrace ---
        WorldProp("bldg_se_antiq", PropType.BUILDING_BLUE_SHOP, MapId.ROYAL_PLAZA, 1504f, 980f, "Antiquarian Library", angle = PropAngle.ISO_SE),
        WorldProp("bldg_se_carto", PropType.BUILDING_RED_INN, MapId.ROYAL_PLAZA, 1696f, 948f, "Royal Cartographer", angle = PropAngle.FRONT),
        WorldProp("bldg_se_flor", PropType.BUILDING_BLUE_SHOP, MapId.ROYAL_PLAZA, 1888f, 980f, "Florist Villa", angle = PropAngle.ISO_SW),
        WorldProp("bldg_se_vault", PropType.BUILDING_RED_INN, MapId.ROYAL_PLAZA, 1952f, 1172f, "Relic Collector Vault", angle = PropAngle.ISO_SW),
        WorldProp("bldg_se_glass", PropType.BUILDING_BLUE_SHOP, MapId.ROYAL_PLAZA, 1584f, 1140f, "Glassblower Cottage", angle = PropAngle.ISO_SE),
        WorldProp("bldg_se_bot", PropType.BUILDING_RED_INN, MapId.ROYAL_PLAZA, 1632f, 1332f, "Botanist Conservatory", angle = PropAngle.ISO_SW),
        WorldProp("stall_curio_se", PropType.STALL_POTION, MapId.ROYAL_PLAZA, 1760f, 1184f, "SE Royal Curio & Relics", angle = PropAngle.FRONT, shopId = "plaza_curio"),
        WorldProp("chest_plaza_se", PropType.CHEST, MapId.ROYAL_PLAZA, 1904f, 1328f, "Collector's Lockbox", rewardItemId = "royal_milk_tea", rewardCoins = 70),
        WorldProp("arch_se_1", PropType.ROSE_ARCH, MapId.ROYAL_PLAZA, 1680f, 1088f, "Terrace Rose Arch", angle = PropAngle.ISO_SW),
        WorldProp("cart_se_1", PropType.FLOWER_CART, MapId.ROYAL_PLAZA, 1824f, 1120f, "Rare Orchid Cart", angle = PropAngle.ISO_SE),
        WorldProp("shelf_se_1", PropType.BOOKSHELF, MapId.ROYAL_PLAZA, 1704f, 1176f, "Outdoor Folio Rack"),
        WorldProp("plant_se_1", PropType.POTTED_PLANT, MapId.ROYAL_PLAZA, 1814f, 1188f, "Potted Rosebush"),
        WorldProp("flower_se_1", PropType.GARDEN_FLOWER, MapId.ROYAL_PLAZA, 1456f, 1104f, "Terrace Roses"),
        WorldProp("flower_se_2", PropType.GARDEN_FLOWER, MapId.ROYAL_PLAZA, 1488f, 1296f, "Terrace Lilies"),
        WorldProp("tree_se_1", PropType.TREE_LUSH, MapId.ROYAL_PLAZA, 1488f, 1344f, "Conservatory Birch", variant = 1),
        WorldProp("lantern_se_1", PropType.LANTERN, MapId.ROYAL_PLAZA, 1712f, 1248f, "Curio Lantern"),
        WorldProp("lantern_se_2", PropType.LANTERN, MapId.ROYAL_PLAZA, 1824f, 1248f, "Curio Lantern"),
        WorldProp("bench_se_1", PropType.WOOD_BENCH, MapId.ROYAL_PLAZA, 1648f, 1232f, "Garden Terrace Bench"),
        WorldProp("bush_se_1", PropType.BUSH_CLUSTER, MapId.ROYAL_PLAZA, 1872f, 1264f, "Sculpted Boxwood"),

        // --- District G: West & East Grand Boulevard Gates ---
        WorldProp("portal_plaza_alley", PropType.DOOR_PORTAL, MapId.ROYAL_PLAZA, 48f, 768f, "To Back Alley", MapId.BACK_ALLEY, 816f, 288f),
        WorldProp("portal_plaza_forest", PropType.DOOR_PORTAL, MapId.ROYAL_PLAZA, 1984f, 768f, "East Gate -> Forest Trail", MapId.FOREST_PATH, 64f, 192f),
        WorldProp("sign_plaza_west", PropType.SIGNPOST, MapId.ROYAL_PLAZA, 128f, 720f, "Back Alley Signpost"),
        WorldProp("sign_plaza_east", PropType.SIGNPOST, MapId.ROYAL_PLAZA, 1920f, 720f, "East Road Signpost"),
        WorldProp("banner_gate_w1", PropType.ROYAL_BANNER, MapId.ROYAL_PLAZA, 160f, 720f, "West Gate Banner", angle = PropAngle.ISO_SW),
        WorldProp("banner_gate_w2", PropType.ROYAL_BANNER, MapId.ROYAL_PLAZA, 448f, 720f, "West Avenue Banner", angle = PropAngle.ISO_SE),
        WorldProp("banner_gate_e1", PropType.ROYAL_BANNER, MapId.ROYAL_PLAZA, 1888f, 720f, "East Gate Banner", angle = PropAngle.ISO_SE),
        WorldProp("banner_gate_e2", PropType.ROYAL_BANNER, MapId.ROYAL_PLAZA, 1600f, 720f, "East Avenue Banner", angle = PropAngle.ISO_SW),
        WorldProp("lantern_ave_w", PropType.LANTERN, MapId.ROYAL_PLAZA, 320f, 824f, "West Avenue Lamp"),
        WorldProp("lantern_ave_e", PropType.LANTERN, MapId.ROYAL_PLAZA, 1728f, 824f, "East Avenue Lamp"),

        // --- District H: South Grand Canal, 3 Bridges & Southern Canal Park ---
        WorldProp("chest_plaza", PropType.CHEST, MapId.ROYAL_PLAZA, 1024f, 1344f, "Canal Park Supply Chest", rewardItemId = "abble_fruit", rewardCoins = 55),
        WorldProp("banner_br_w", PropType.ROYAL_BANNER, MapId.ROYAL_PLAZA, 784f, 1120f, "West Bridge Banner", angle = PropAngle.ISO_SW),
        WorldProp("banner_br_c1", PropType.ROYAL_BANNER, MapId.ROYAL_PLAZA, 944f, 1120f, "Royal Bridge Banner", angle = PropAngle.ISO_SW),
        WorldProp("banner_br_c2", PropType.ROYAL_BANNER, MapId.ROYAL_PLAZA, 1104f, 1120f, "Royal Bridge Banner", angle = PropAngle.ISO_SE),
        WorldProp("banner_br_e", PropType.ROYAL_BANNER, MapId.ROYAL_PLAZA, 1264f, 1120f, "East Bridge Banner", angle = PropAngle.ISO_SE),
        WorldProp("fence_p1", PropType.WOOD_FENCE, MapId.ROYAL_PLAZA, 688f, 1140f, "Canal Rail"),
        WorldProp("fence_p2", PropType.WOOD_FENCE, MapId.ROYAL_PLAZA, 880f, 1140f, "Canal Rail"),
        WorldProp("fence_p3", PropType.WOOD_FENCE, MapId.ROYAL_PLAZA, 1168f, 1140f, "Canal Rail"),
        WorldProp("fence_p4", PropType.WOOD_FENCE, MapId.ROYAL_PLAZA, 1360f, 1140f, "Canal Rail"),
        WorldProp("statue_canal_w", PropType.ROYAL_STATUE, MapId.ROYAL_PLAZA, 896f, 1312f, "Canal Lion Statue", angle = PropAngle.ISO_SW),
        WorldProp("statue_canal_e", PropType.ROYAL_STATUE, MapId.ROYAL_PLAZA, 1152f, 1312f, "Canal Lion Statue", angle = PropAngle.ISO_SE),
        WorldProp("tree_canal_w", PropType.TREE_LUSH, MapId.ROYAL_PLAZA, 704f, 1344f, "Canal Willow", variant = 0),
        WorldProp("tree_canal_e", PropType.TREE_LUSH, MapId.ROYAL_PLAZA, 1344f, 1344f, "Canal Birch", variant = 1),
        WorldProp("bench_canal_w", PropType.WOOD_BENCH, MapId.ROYAL_PLAZA, 816f, 1344f, "Park Bench"),
        WorldProp("bench_canal_e", PropType.WOOD_BENCH, MapId.ROYAL_PLAZA, 1232f, 1344f, "Park Bench"),
        WorldProp("flower_canal_1", PropType.GARDEN_FLOWER, MapId.ROYAL_PLAZA, 720f, 1264f, "Canal Iris"),
        WorldProp("flower_canal_2", PropType.GARDEN_FLOWER, MapId.ROYAL_PLAZA, 1328f, 1264f, "Canal Iris"),
        WorldProp("lantern_canal_1", PropType.LANTERN, MapId.ROYAL_PLAZA, 960f, 1264f, "Canal Park Lamp"),
        WorldProp("lantern_canal_2", PropType.LANTERN, MapId.ROYAL_PLAZA, 1088f, 1264f, "Canal Park Lamp"),

        // ============================================================
        // 2. LUGUNICA BACK ALLEY (36 props — gritty shadowed side street)
        // ============================================================
        WorldProp("shack_alley_nw", PropType.SLUM_SHACK, MapId.BACK_ALLEY, 148f, 114f, "Tenement Rear", angle = PropAngle.ISO_SE),
        WorldProp("shack_alley_ne", PropType.SLUM_SHACK, MapId.BACK_ALLEY, 704f, 114f, "Abandoned Warehouse", angle = PropAngle.ISO_SW),
        WorldProp("shack_alley_w", PropType.SLUM_SHACK, MapId.BACK_ALLEY, 128f, 250f, "Boarded Backhouse", angle = PropAngle.ISO_SE),
        WorldProp("shack_alley_e", PropType.SLUM_SHACK, MapId.BACK_ALLEY, 744f, 250f, "Alley Storage", angle = PropAngle.ISO_SW),
        WorldProp("shack_alley_sw", PropType.SLUM_SHACK, MapId.BACK_ALLEY, 196f, 492f, "Leaning Shack", angle = PropAngle.ISO_SE),
        WorldProp("shack_alley_se", PropType.SLUM_SHACK, MapId.BACK_ALLEY, 736f, 488f, "Soot-Stained Shed", angle = PropAngle.ISO_SW),
        // Broken handcart & alley debris heaps
        WorldProp("debris_a1", PropType.ALLEY_DEBRIS, MapId.BACK_ALLEY, 260f, 176f, "Broken Handcart", angle = PropAngle.ISO_SW),
        WorldProp("debris_a2", PropType.ALLEY_DEBRIS, MapId.BACK_ALLEY, 584f, 172f, "Discarded Crates", angle = PropAngle.ISO_SE),
        WorldProp("debris_a3", PropType.ALLEY_DEBRIS, MapId.BACK_ALLEY, 232f, 386f, "Alley Rubbish Heap", angle = PropAngle.ISO_SE),
        WorldProp("debris_a4", PropType.ALLEY_DEBRIS, MapId.BACK_ALLEY, 614f, 434f, "Smashed Barrels", angle = PropAngle.ISO_SW),
        WorldProp("debris_a5", PropType.ALLEY_DEBRIS, MapId.BACK_ALLEY, 344f, 526f, "Abandoned Wagon Parts", angle = PropAngle.ISO_SW),
        // Overhead laundry clotheslines & wooden barriers
        WorldProp("line_a1", PropType.CLOTHESLINE, MapId.BACK_ALLEY, 448f, 160f, "Alley Laundry Line"),
        WorldProp("line_a2", PropType.CLOTHESLINE, MapId.BACK_ALLEY, 360f, 420f, "Damp Clothesline"),
        WorldProp("line_a3", PropType.CLOTHESLINE, MapId.BACK_ALLEY, 560f, 240f, "Tattered Washline"),
        WorldProp("fence_a1", PropType.WOOD_FENCE, MapId.BACK_ALLEY, 280f, 110f, "Broken Fence"),
        WorldProp("fence_a2", PropType.WOOD_FENCE, MapId.BACK_ALLEY, 524f, 110f, "Rotted Palings"),
        WorldProp("fence_a3", PropType.WOOD_FENCE, MapId.BACK_ALLEY, 304f, 566f, "Alley Barricade"),
        WorldProp("fence_a4", PropType.WOOD_FENCE, MapId.BACK_ALLEY, 650f, 566f, "Alley Barricade"),
        // Portals & stash
        WorldProp("portal_alley_plaza", PropType.DOOR_PORTAL, MapId.BACK_ALLEY, 864f, 288f, "Return to Royal Plaza", MapId.ROYAL_PLAZA, 96f, 768f),
        WorldProp("portal_alley_slums", PropType.DOOR_PORTAL, MapId.BACK_ALLEY, 480f, 592f, "Descend to Slums District", MapId.SLUMS_DISTRICT, 480f, 72f),
        WorldProp("chest_alley", PropType.CHEST, MapId.BACK_ALLEY, 144f, 512f, "Hidden Alley Stash", rewardItemId = "healing_herb", rewardCoins = 35),
        // Torches, damp lanterns, barrels, crates & mossy stones
        WorldProp("torch_a1", PropType.TORCH, MapId.BACK_ALLEY, 352f, 144f, "Alley Torch"),
        WorldProp("torch_a2", PropType.TORCH, MapId.BACK_ALLEY, 608f, 400f, "Alley Torch"),
        WorldProp("torch_a3", PropType.TORCH, MapId.BACK_ALLEY, 412f, 566f, "Slums Stair Torch"),
        WorldProp("torch_a4", PropType.TORCH, MapId.BACK_ALLEY, 548f, 566f, "Slums Stair Torch"),
        WorldProp("lantern_a1", PropType.LANTERN, MapId.BACK_ALLEY, 770f, 240f, "Alley Gate Lantern"),
        WorldProp("lantern_a2", PropType.LANTERN, MapId.BACK_ALLEY, 200f, 290f, "Dim Alley Lamp"),
        WorldProp("barrel_a1", PropType.BARREL, MapId.BACK_ALLEY, 208f, 144f, "Alley Barrel"),
        WorldProp("barrel_a2", PropType.BARREL, MapId.BACK_ALLEY, 712f, 152f, "Rusted Barrel"),
        WorldProp("barrel_a3", PropType.BARREL, MapId.BACK_ALLEY, 512f, 396f, "Rainwater Cask"),
        WorldProp("crate_a1", PropType.CRATE, MapId.BACK_ALLEY, 238f, 144f, "Alley Crate"),
        WorldProp("crate_a2", PropType.CRATE, MapId.BACK_ALLEY, 650f, 476f, "Stacked Crates"),
        WorldProp("crate_a3", PropType.CRATE, MapId.BACK_ALLEY, 152f, 416f, "Moldy Supply Box"),
        WorldProp("rock_a1", PropType.ROCK_MOSS, MapId.BACK_ALLEY, 298f, 466f, "Mossy Cobble Pile"),
        WorldProp("rock_a2", PropType.ROCK_MOSS, MapId.BACK_ALLEY, 668f, 360f, "Cracked Masonry"),
        WorldProp("bush_a1", PropType.BUSH_CLUSTER, MapId.BACK_ALLEY, 108f, 560f, "Alley Weeds"),
        WorldProp("sign_alley", PropType.SIGNPOST, MapId.BACK_ALLEY, 536f, 530f, "To Slums District"),

        // ============================================================
        // 3. SLUMS DISTRICT (44 props — canal crossing & Rom's Loot House)
        // ============================================================
        // Hero Landmark: Old Man Rom's Loot House framing portal_slums_cellar
        WorldProp("bldg_loot_house", PropType.LOOT_HOUSE_EXT, MapId.SLUMS_DISTRICT, 544f, 412f, "Old Man Rom's Loot House"),
        // Weathered tenement shacks around the canal banks
        WorldProp("shack_slum_nw", PropType.SLUM_SHACK, MapId.SLUMS_DISTRICT, 286f, 126f, "North Bank Shack", angle = PropAngle.ISO_SE),
        WorldProp("shack_slum_ne", PropType.SLUM_SHACK, MapId.SLUMS_DISTRICT, 728f, 134f, "Tinker's Hovel", angle = PropAngle.ISO_SW),
        WorldProp("shack_slum_mw", PropType.SLUM_SHACK, MapId.SLUMS_DISTRICT, 224f, 296f, "Canal Lean-To", angle = PropAngle.ISO_SE),
        WorldProp("shack_slum_me", PropType.SLUM_SHACK, MapId.SLUMS_DISTRICT, 718f, 298f, "Rusted Tenement", angle = PropAngle.ISO_SW),
        WorldProp("shack_slum_sw", PropType.SLUM_SHACK, MapId.SLUMS_DISTRICT, 200f, 496f, "Scavenger Hut", angle = PropAngle.ISO_SE),
        WorldProp("shack_slum_sc", PropType.SLUM_SHACK, MapId.SLUMS_DISTRICT, 418f, 526f, "Old Smokehouse", angle = PropAngle.ISO_SW),
        // Twisted trees & overgrown brush
        WorldProp("tree_slum_1", PropType.TREE_LUSH, MapId.SLUMS_DISTRICT, 102f, 204f, "Gnarled Canal Oak", variant = 0),
        WorldProp("tree_slum_2", PropType.TREE_LUSH, MapId.SLUMS_DISTRICT, 822f, 220f, "Outskirts Birch", variant = 1),
        WorldProp("tree_slum_3", PropType.TREE_LUSH, MapId.SLUMS_DISTRICT, 804f, 496f, "Slums Willow", variant = 0),
        WorldProp("tree_slum_4", PropType.TREE_LUSH, MapId.SLUMS_DISTRICT, 114f, 558f, "Weathered Tree", variant = 1),
        // Salvage debris clusters
        WorldProp("debris_s1", PropType.ALLEY_DEBRIS, MapId.SLUMS_DISTRICT, 178f, 134f, "Salvage Cart", angle = PropAngle.ISO_SW),
        WorldProp("debris_s2", PropType.ALLEY_DEBRIS, MapId.SLUMS_DISTRICT, 646f, 138f, "Scrap Barrels", angle = PropAngle.ISO_SE),
        WorldProp("debris_s3", PropType.ALLEY_DEBRIS, MapId.SLUMS_DISTRICT, 368f, 344f, "Junk Heap", angle = PropAngle.ISO_SW),
        WorldProp("debris_s4", PropType.ALLEY_DEBRIS, MapId.SLUMS_DISTRICT, 738f, 442f, "Fence Surplus", angle = PropAngle.ISO_SE),
        WorldProp("debris_s5", PropType.ALLEY_DEBRIS, MapId.SLUMS_DISTRICT, 628f, 560f, "Broken Cart", angle = PropAngle.ISO_SW),
        // Clotheslines & dilapidated fences
        WorldProp("line_s1", PropType.CLOTHESLINE, MapId.SLUMS_DISTRICT, 344f, 260f, "Patchwork Laundry"),
        WorldProp("line_s2", PropType.CLOTHESLINE, MapId.SLUMS_DISTRICT, 646f, 276f, "Canal Washline"),
        WorldProp("line_s3", PropType.CLOTHESLINE, MapId.SLUMS_DISTRICT, 320f, 540f, "Frayed Laundry"),
        WorldProp("fence_s1", PropType.WOOD_FENCE, MapId.SLUMS_DISTRICT, 396f, 168f, "Canal Rail"),
        WorldProp("fence_s2", PropType.WOOD_FENCE, MapId.SLUMS_DISTRICT, 614f, 168f, "Canal Rail"),
        WorldProp("fence_s3", PropType.WOOD_FENCE, MapId.SLUMS_DISTRICT, 466f, 446f, "Loot House Fence"),
        WorldProp("fence_s4", PropType.WOOD_FENCE, MapId.SLUMS_DISTRICT, 642f, 446f, "Loot House Fence"),
        // Portals, chest & campfire hangout
        WorldProp("portal_slums_alley", PropType.DOOR_PORTAL, MapId.SLUMS_DISTRICT, 480f, 36f, "Up to Back Alley", MapId.BACK_ALLEY, 480f, 556f),
        WorldProp("portal_slums_cellar", PropType.DOOR_PORTAL, MapId.SLUMS_DISTRICT, 544f, 420f, "Enter Loot Cellar", MapId.LOOT_CELLAR, 320f, 428f),
        WorldProp("chest_slums", PropType.CHEST, MapId.SLUMS_DISTRICT, 160f, 544f, "Canal Crate", rewardItemId = "mana_crystal", rewardCoins = 40),
        WorldProp("campfire_slums", PropType.CAMPFIRE, MapId.SLUMS_DISTRICT, 288f, 336f, "Slums Campfire"),
        WorldProp("campfire_slums_2", PropType.CAMPFIRE, MapId.SLUMS_DISTRICT, 690f, 536f, "Watch Fire"),
        WorldProp("bench_s1", PropType.WOOD_BENCH, MapId.SLUMS_DISTRICT, 224f, 336f, "Weathered Bench"),
        WorldProp("bench_s2", PropType.WOOD_BENCH, MapId.SLUMS_DISTRICT, 288f, 386f, "Camp Log Bench"),
        WorldProp("barrel_s1", PropType.BARREL, MapId.SLUMS_DISTRICT, 496f, 430f, "Cellar Barrel"),
        WorldProp("barrel_s2", PropType.BARREL, MapId.SLUMS_DISTRICT, 260f, 316f, "Tar Barrel"),
        WorldProp("barrel_s3", PropType.BARREL, MapId.SLUMS_DISTRICT, 608f, 432f, "Mead Keg"),
        WorldProp("crate_s1", PropType.CRATE, MapId.SLUMS_DISTRICT, 624f, 430f, "Salvage Crate"),
        WorldProp("crate_s2", PropType.CRATE, MapId.SLUMS_DISTRICT, 440f, 240f, "Bridge Crate"),
        WorldProp("torch_s1", PropType.TORCH, MapId.SLUMS_DISTRICT, 430f, 96f, "Slums Gate Torch"),
        WorldProp("torch_s2", PropType.TORCH, MapId.SLUMS_DISTRICT, 532f, 96f, "Slums Gate Torch"),
        WorldProp("lantern_s1", PropType.LANTERN, MapId.SLUMS_DISTRICT, 496f, 388f, "Loot House Lamp"),
        WorldProp("lantern_s2", PropType.LANTERN, MapId.SLUMS_DISTRICT, 592f, 388f, "Loot House Lamp"),
        WorldProp("sign_slums", PropType.SIGNPOST, MapId.SLUMS_DISTRICT, 578f, 372f, "Rom's Loot Cellar Sign"),
        WorldProp("rock_s1", PropType.ROCK_MOSS, MapId.SLUMS_DISTRICT, 148f, 248f, "River Rocks"),
        WorldProp("rock_s2", PropType.ROCK_MOSS, MapId.SLUMS_DISTRICT, 780f, 344f, "Mossy Boulder"),
        WorldProp("bush_s1", PropType.BUSH_CLUSTER, MapId.SLUMS_DISTRICT, 128f, 456f, "Briar Bush"),
        WorldProp("flower_s1", PropType.GARDEN_FLOWER, MapId.SLUMS_DISTRICT, 140f, 488f, "Wild Dandelions"),

        // ============================================================
        // 4. OLD MAN ROM'S LOOT CELLAR (28 props — cozy dim pawn tavern)
        // ============================================================
        WorldProp("rug_cellar_main", PropType.RUG_CARPET, MapId.LOOT_CELLAR, 320f, 312f, "Worn Cellar Rug"),
        WorldProp("rug_cellar_entry", PropType.RUG_CARPET, MapId.LOOT_CELLAR, 320f, 396f, "Frayed Runner"),
        WorldProp("counter_cellar_rom", PropType.TAVERN_COUNTER, MapId.LOOT_CELLAR, 320f, 168f, "Rom's Pawn Bar"),
        WorldProp("shelf_c1", PropType.BOOKSHELF, MapId.LOOT_CELLAR, 168f, 64f, "Ledger & Curio Shelf"),
        WorldProp("shelf_c2", PropType.BOOKSHELF, MapId.LOOT_CELLAR, 472f, 64f, "Bottles & Relics Shelf"),
        WorldProp("table_c1", PropType.WOOD_TABLE, MapId.LOOT_CELLAR, 196f, 286f, "Card Table"),
        WorldProp("table_c2", PropType.WOOD_TABLE, MapId.LOOT_CELLAR, 444f, 286f, "Negotiation Table"),
        WorldProp("table_c3", PropType.WOOD_TABLE, MapId.LOOT_CELLAR, 196f, 390f, "Drinking Table"),
        WorldProp("bench_c1", PropType.WOOD_BENCH, MapId.LOOT_CELLAR, 196f, 320f, "Tavern Bench"),
        WorldProp("bench_c2", PropType.WOOD_BENCH, MapId.LOOT_CELLAR, 444f, 320f, "Tavern Bench"),
        WorldProp("debris_c1", PropType.ALLEY_DEBRIS, MapId.LOOT_CELLAR, 534f, 260f, "Pawned Goods Pile", angle = PropAngle.ISO_SW),
        WorldProp("debris_c2", PropType.ALLEY_DEBRIS, MapId.LOOT_CELLAR, 108f, 286f, "Appraisal Stock", angle = PropAngle.ISO_SE),
        WorldProp("portal_cellar_exit", PropType.DOOR_PORTAL, MapId.LOOT_CELLAR, 320f, 464f, "Exit to Slums District", MapId.SLUMS_DISTRICT, 544f, 460f),
        WorldProp("torch_c1", PropType.TORCH, MapId.LOOT_CELLAR, 144f, 96f, "Cellar Torch"),
        WorldProp("torch_c2", PropType.TORCH, MapId.LOOT_CELLAR, 496f, 96f, "Cellar Torch"),
        WorldProp("torch_c3", PropType.TORCH, MapId.LOOT_CELLAR, 144f, 352f, "Lower Cellar Torch"),
        WorldProp("torch_c4", PropType.TORCH, MapId.LOOT_CELLAR, 496f, 352f, "Lower Cellar Torch"),
        WorldProp("lantern_c1", PropType.LANTERN, MapId.LOOT_CELLAR, 256f, 424f, "Stairwell Lamp"),
        WorldProp("lantern_c2", PropType.LANTERN, MapId.LOOT_CELLAR, 384f, 424f, "Stairwell Lamp"),
        WorldProp("notice_cellar", PropType.NOTICE_BOARD, MapId.LOOT_CELLAR, 224f, 84f, "Rom's Fence Ledger", infoText = "ROM'S FENCE: No questions asked. +5% bonus coin on non-quest goods. Watch out for hooded buyers after dusk."),
        WorldProp("chest_cellar", PropType.CHEST, MapId.LOOT_CELLAR, 128f, 192f, "Rom's Pawned Chest", rewardItemId = "wooden_club", rewardCoins = 30),
        WorldProp("barrel_c1", PropType.BARREL, MapId.LOOT_CELLAR, 512f, 160f, "Ale Cask"),
        WorldProp("barrel_c2", PropType.BARREL, MapId.LOOT_CELLAR, 512f, 196f, "Spiced Mead Cask"),
        WorldProp("barrel_c3", PropType.BARREL, MapId.LOOT_CELLAR, 96f, 128f, "Aged Milk Cask"),
        WorldProp("barrel_c4", PropType.BARREL, MapId.LOOT_CELLAR, 488f, 412f, "Reserve Keg"),
        WorldProp("crate_c1", PropType.CRATE, MapId.LOOT_CELLAR, 544f, 160f, "Fence Goods"),
        WorldProp("crate_c2", PropType.CRATE, MapId.LOOT_CELLAR, 424f, 112f, "Sealed Strongbox"),
        WorldProp("crate_c3", PropType.CRATE, MapId.LOOT_CELLAR, 112f, 412f, "Empty Crates"),

        // ============================================================
        // 5. SILVER DRAGON INN INTERIOR (25 props — warm inviting tavern)
        // ============================================================
        WorldProp("rug_inn_center", PropType.RUG_CARPET, MapId.CAPITAL_INN, 320f, 308f, "Royal Crimson Carpet"),
        WorldProp("rug_inn_entry", PropType.RUG_CARPET, MapId.CAPITAL_INN, 320f, 396f, "Welcome Runner"),
        WorldProp("counter_inn_bar", PropType.TAVERN_COUNTER, MapId.CAPITAL_INN, 320f, 174f, "Silver Dragon Bar"),
        WorldProp("shelf_i1", PropType.BOOKSHELF, MapId.CAPITAL_INN, 176f, 64f, "Traveler Bookshelf"),
        WorldProp("shelf_i2", PropType.BOOKSHELF, MapId.CAPITAL_INN, 464f, 64f, "Vintage Wine Rack"),
        WorldProp("table_i1", PropType.WOOD_TABLE, MapId.CAPITAL_INN, 184f, 278f, "Dining Table"),
        WorldProp("table_i2", PropType.WOOD_TABLE, MapId.CAPITAL_INN, 456f, 278f, "Dining Table"),
        WorldProp("table_i3", PropType.WOOD_TABLE, MapId.CAPITAL_INN, 184f, 372f, "Hearthside Table"),
        WorldProp("table_i4", PropType.WOOD_TABLE, MapId.CAPITAL_INN, 456f, 372f, "Corner Table"),
        WorldProp("bench_i1", PropType.WOOD_BENCH, MapId.CAPITAL_INN, 184f, 312f, "Oak Bench"),
        WorldProp("bench_i2", PropType.WOOD_BENCH, MapId.CAPITAL_INN, 456f, 312f, "Oak Bench"),
        WorldProp("portal_inn_exit", PropType.DOOR_PORTAL, MapId.CAPITAL_INN, 320f, 464f, "Exit to Royal Plaza", MapId.ROYAL_PLAZA, 608f, 480f),
        WorldProp("hearth_inn", PropType.CAMPFIRE, MapId.CAPITAL_INN, 320f, 92f, "Inn Hearth"),
        WorldProp("plant_i1", PropType.POTTED_PLANT, MapId.CAPITAL_INN, 152f, 176f, "Inn Fern"),
        WorldProp("plant_i2", PropType.POTTED_PLANT, MapId.CAPITAL_INN, 488f, 176f, "Inn Fern"),
        WorldProp("plant_i3", PropType.POTTED_PLANT, MapId.CAPITAL_INN, 252f, 434f, "Entry Palm"),
        WorldProp("plant_i4", PropType.POTTED_PLANT, MapId.CAPITAL_INN, 388f, 434f, "Entry Palm"),
        WorldProp("lantern_i1", PropType.LANTERN, MapId.CAPITAL_INN, 224f, 408f, "Inn Warm Lantern"),
        WorldProp("lantern_i2", PropType.LANTERN, MapId.CAPITAL_INN, 416f, 408f, "Inn Warm Lantern"),
        WorldProp("lantern_i3", PropType.LANTERN, MapId.CAPITAL_INN, 118f, 212f, "Wall Lamp"),
        WorldProp("lantern_i4", PropType.LANTERN, MapId.CAPITAL_INN, 522f, 212f, "Wall Lamp"),
        WorldProp("barrel_i1", PropType.BARREL, MapId.CAPITAL_INN, 524f, 112f, "Cider Barrel"),
        WorldProp("barrel_i2", PropType.BARREL, MapId.CAPITAL_INN, 524f, 148f, "Honey Ale Cask"),
        WorldProp("crate_i1", PropType.ABBLE_CRATE, MapId.CAPITAL_INN, 112f, 118f, "Kitchen Abbles"),
        WorldProp("notice_inn", PropType.NOTICE_BOARD, MapId.CAPITAL_INN, 240f, 84f, "Inn Guest Registry", infoText = "SILVER DRAGON INN: Hot stew and warm beds. Ask Martha for rest to restore full HP & MP."),

        // ============================================================
        // 6. LUGUNICA FOREST TRAIL (40 props — lush ancient woodland)
        // ============================================================
        // Ancient vine-draped stone archway marking the manor road
        WorldProp("arch_forest_east", PropType.ROSE_ARCH, MapId.FOREST_PATH, 896f, 172f, "Overgrown Estate Arch", angle = PropAngle.ISO_SW),
        // Layered oak & birch groves framing clearings and riverbanks
        WorldProp("tree_f1", PropType.TREE_LUSH, MapId.FOREST_PATH, 108f, 104f, "Trailhead Oak", variant = 0),
        WorldProp("tree_f2", PropType.TREE_LUSH, MapId.FOREST_PATH, 268f, 86f, "Tall Birch", variant = 1),
        WorldProp("tree_f3", PropType.TREE_LUSH, MapId.FOREST_PATH, 396f, 92f, "Whispering Oak", variant = 0),
        WorldProp("tree_f4", PropType.TREE_LUSH, MapId.FOREST_PATH, 628f, 92f, "Silver Birch", variant = 1),
        WorldProp("tree_f5", PropType.TREE_LUSH, MapId.FOREST_PATH, 774f, 88f, "Ancient Oak", variant = 0),
        WorldProp("tree_f6", PropType.TREE_LUSH, MapId.FOREST_PATH, 920f, 106f, "Border Birch", variant = 1),
        WorldProp("tree_f7", PropType.TREE_LUSH, MapId.FOREST_PATH, 134f, 444f, "South Grove Oak", variant = 0),
        WorldProp("tree_f8", PropType.TREE_LUSH, MapId.FOREST_PATH, 316f, 512f, "Mossy Birch", variant = 1),
        WorldProp("tree_f9", PropType.TREE_LUSH, MapId.FOREST_PATH, 688f, 512f, "Deepwood Oak", variant = 0),
        WorldProp("tree_f10", PropType.TREE_LUSH, MapId.FOREST_PATH, 888f, 448f, "Hollow Birch", variant = 1),
        // Fallen mushroom logs & mossy boulders
        WorldProp("log_f1", PropType.MUSHROOM_LOG, MapId.FOREST_PATH, 212f, 344f, "Mushroom Log"),
        WorldProp("log_f2", PropType.MUSHROOM_LOG, MapId.FOREST_PATH, 620f, 348f, "Fallen Birch Log"),
        WorldProp("log_f3", PropType.MUSHROOM_LOG, MapId.FOREST_PATH, 352f, 466f, "Mossy Timber"),
        WorldProp("log_f4", PropType.MUSHROOM_LOG, MapId.FOREST_PATH, 822f, 392f, "Fungal Log"),
        WorldProp("rock_f1", PropType.ROCK_MOSS, MapId.FOREST_PATH, 178f, 224f, "Trail Boulder"),
        WorldProp("rock_f2", PropType.ROCK_MOSS, MapId.FOREST_PATH, 348f, 218f, "Riverbank Stone"),
        WorldProp("rock_f3", PropType.ROCK_MOSS, MapId.FOREST_PATH, 672f, 218f, "Riverbank Stone"),
        WorldProp("rock_f4", PropType.ROCK_MOSS, MapId.FOREST_PATH, 260f, 438f, "Mossy Rock"),
        WorldProp("rock_f5", PropType.ROCK_MOSS, MapId.FOREST_PATH, 512f, 336f, "Clearing Cairn"),
        WorldProp("rock_f6", PropType.ROCK_MOSS, MapId.FOREST_PATH, 748f, 470f, "Ruined Stone"),
        // Dense underbrush & wildflower patches
        WorldProp("bush_f1", PropType.BUSH_CLUSTER, MapId.FOREST_PATH, 166f, 126f, "Fern Cluster"),
        WorldProp("bush_f2", PropType.BUSH_CLUSTER, MapId.FOREST_PATH, 834f, 134f, "Berry Bush"),
        WorldProp("bush_f3", PropType.BUSH_CLUSTER, MapId.FOREST_PATH, 128f, 356f, "Forest Bracken"),
        WorldProp("bush_f4", PropType.BUSH_CLUSTER, MapId.FOREST_PATH, 452f, 496f, "Thick Hedge"),
        WorldProp("bush_f5", PropType.BUSH_CLUSTER, MapId.FOREST_PATH, 578f, 496f, "Thick Hedge"),
        WorldProp("bush_f6", PropType.BUSH_CLUSTER, MapId.FOREST_PATH, 876f, 348f, "Woodland Shrub"),
        WorldProp("flower_f1", PropType.GARDEN_FLOWER, MapId.FOREST_PATH, 224f, 118f, "Wild Bluebells"),
        WorldProp("flower_f2", PropType.GARDEN_FLOWER, MapId.FOREST_PATH, 720f, 122f, "Forest Daisies"),
        WorldProp("flower_f3", PropType.GARDEN_FLOWER, MapId.FOREST_PATH, 218f, 384f, "Meadow Clover"),
        WorldProp("flower_f4", PropType.GARDEN_FLOWER, MapId.FOREST_PATH, 780f, 376f, "Sunpetal Patch"),
        // Portals, chest & ranger camp
        WorldProp("portal_forest_plaza", PropType.DOOR_PORTAL, MapId.FOREST_PATH, 32f, 192f, "Back to Royal Plaza", MapId.ROYAL_PLAZA, 1936f, 768f),
        WorldProp("portal_forest_manor", PropType.DOOR_PORTAL, MapId.FOREST_PATH, 984f, 192f, "Enter Roswaal Manor Courtyard", MapId.ROSWALL_COURTYARD, 72f, 320f),
        WorldProp("chest_forest_folio", PropType.CHEST, MapId.FOREST_PATH, 784f, 448f, "Ancient Stone Chest", rewardItemId = "forbidden_page", rewardCoins = 50),
        WorldProp("campfire_forest", PropType.CAMPFIRE, MapId.FOREST_PATH, 512f, 144f, "Ranger Campfire"),
        WorldProp("bench_f1", PropType.WOOD_BENCH, MapId.FOREST_PATH, 558f, 144f, "Camp Bench"),
        WorldProp("barrel_f1", PropType.BARREL, MapId.FOREST_PATH, 476f, 144f, "Camp Supply Barrel"),
        WorldProp("crate_f1", PropType.CRATE, MapId.FOREST_PATH, 452f, 152f, "Ranger Rations"),
        WorldProp("lantern_f1", PropType.LANTERN, MapId.FOREST_PATH, 160f, 172f, "Trail Lantern"),
        WorldProp("lantern_f2", PropType.LANTERN, MapId.FOREST_PATH, 836f, 172f, "Manor Gate Lantern"),
        WorldProp("sign_forest", PropType.SIGNPOST, MapId.FOREST_PATH, 120f, 156f, "Manor Trail Sign"),

        // ============================================================
        // 7. ROSWAAL MANOR COURTYARD (44 props — grand aristocratic estate)
        // ============================================================
        WorldProp("bldg_manor_west", PropType.BUILDING_BLUE_SHOP, MapId.ROSWALL_COURTYARD, 224f, 102f, "Manor West Wing", angle = PropAngle.ISO_SE),
        WorldProp("bldg_manor_main", PropType.BUILDING_MANOR, MapId.ROSWALL_COURTYARD, 480f, 102f, "Roswaal Manor Hall", angle = PropAngle.FRONT),
        WorldProp("bldg_manor_east", PropType.BUILDING_BLUE_SHOP, MapId.ROSWALL_COURTYARD, 736f, 102f, "Manor East Wing", angle = PropAngle.ISO_SW),
        WorldProp("bldg_manor_sw", PropType.BUILDING_RED_INN, MapId.ROSWALL_COURTYARD, 176f, 550f, "Gardener Cottage", angle = PropAngle.ISO_SE),
        WorldProp("bldg_manor_se", PropType.BUILDING_BLUE_SHOP, MapId.ROSWALL_COURTYARD, 784f, 550f, "Guest Villa", angle = PropAngle.ISO_SW),
        WorldProp("fountain_manor", PropType.FOUNTAIN_PLAZA, MapId.ROSWALL_COURTYARD, 480f, 260f, "Manor Fountain"),
        // Twin rose-covered garden arches & estate monuments
        WorldProp("arch_manor_w", PropType.ROSE_ARCH, MapId.ROSWALL_COURTYARD, 240f, 388f, "West Rose Pergola", angle = PropAngle.ISO_SW),
        WorldProp("arch_manor_e", PropType.ROSE_ARCH, MapId.ROSWALL_COURTYARD, 720f, 388f, "East Rose Pergola", angle = PropAngle.ISO_SE),
        WorldProp("statue_manor_w", PropType.ROYAL_STATUE, MapId.ROSWALL_COURTYARD, 356f, 172f, "Mathers Crest Statue", angle = PropAngle.ISO_SW),
        WorldProp("statue_manor_e", PropType.ROYAL_STATUE, MapId.ROSWALL_COURTYARD, 604f, 172f, "Mathers Crest Statue", angle = PropAngle.ISO_SE),
        // Royal estate banners lining the grand drive
        WorldProp("banner_m1", PropType.ROYAL_BANNER, MapId.ROSWALL_COURTYARD, 390f, 512f, "Estate Banner", angle = PropAngle.ISO_SW),
        WorldProp("banner_m2", PropType.ROYAL_BANNER, MapId.ROSWALL_COURTYARD, 570f, 512f, "Estate Banner", angle = PropAngle.ISO_SE),
        WorldProp("banner_m3", PropType.ROYAL_BANNER, MapId.ROSWALL_COURTYARD, 390f, 368f, "Courtyard Banner", angle = PropAngle.ISO_SW),
        WorldProp("banner_m4", PropType.ROYAL_BANNER, MapId.ROSWALL_COURTYARD, 570f, 368f, "Courtyard Banner", angle = PropAngle.ISO_SE),
        // Gardener flower cart
        WorldProp("cart_manor_g", PropType.FLOWER_CART, MapId.ROSWALL_COURTYARD, 246f, 520f, "Gardener Rose Cart", angle = PropAngle.ISO_SE),
        // Symmetrical estate trees
        WorldProp("tree_manor_w", PropType.TREE_LUSH, MapId.ROSWALL_COURTYARD, 160f, 240f, "Estate Birch", variant = 1),
        WorldProp("tree_manor_e", PropType.TREE_LUSH, MapId.ROSWALL_COURTYARD, 800f, 240f, "Estate Oak", variant = 0),
        WorldProp("tree_manor_nw", PropType.TREE_LUSH, MapId.ROSWALL_COURTYARD, 96f, 152f, "Orchard Oak", variant = 0),
        WorldProp("tree_manor_ne", PropType.TREE_LUSH, MapId.ROSWALL_COURTYARD, 864f, 152f, "Orchard Birch", variant = 1),
        WorldProp("tree_manor_sw", PropType.TREE_LUSH, MapId.ROSWALL_COURTYARD, 98f, 454f, "Garden Birch", variant = 1),
        WorldProp("tree_manor_se", PropType.TREE_LUSH, MapId.ROSWALL_COURTYARD, 862f, 454f, "Garden Oak", variant = 0),
        // Symmetrical rose beds & hedges
        WorldProp("flower_m1", PropType.GARDEN_FLOWER, MapId.ROSWALL_COURTYARD, 168f, 134f, "Pink Estate Roses"),
        WorldProp("flower_m2", PropType.GARDEN_FLOWER, MapId.ROSWALL_COURTYARD, 792f, 134f, "White Estate Roses"),
        WorldProp("flower_m3", PropType.GARDEN_FLOWER, MapId.ROSWALL_COURTYARD, 168f, 294f, "Lavender Bed"),
        WorldProp("flower_m4", PropType.GARDEN_FLOWER, MapId.ROSWALL_COURTYARD, 792f, 294f, "Lavender Bed"),
        WorldProp("flower_m5", PropType.GARDEN_FLOWER, MapId.ROSWALL_COURTYARD, 204f, 466f, "Hydrangea Bed"),
        WorldProp("flower_m6", PropType.GARDEN_FLOWER, MapId.ROSWALL_COURTYARD, 756f, 466f, "Hydrangea Bed"),
        WorldProp("flower_m7", PropType.GARDEN_FLOWER, MapId.ROSWALL_COURTYARD, 260f, 594f, "Driveway Blooms"),
        WorldProp("flower_m8", PropType.GARDEN_FLOWER, MapId.ROSWALL_COURTYARD, 700f, 594f, "Driveway Blooms"),
        WorldProp("bush_m1", PropType.BUSH_CLUSTER, MapId.ROSWALL_COURTYARD, 292f, 212f, "Manicured Boxwood"),
        WorldProp("bush_m2", PropType.BUSH_CLUSTER, MapId.ROSWALL_COURTYARD, 668f, 212f, "Manicured Boxwood"),
        WorldProp("bush_m3", PropType.BUSH_CLUSTER, MapId.ROSWALL_COURTYARD, 326f, 560f, "South Hedge"),
        WorldProp("bush_m4", PropType.BUSH_CLUSTER, MapId.ROSWALL_COURTYARD, 634f, 560f, "South Hedge"),
        // Portals, crystal, chest, lanterns, plants & benches
        WorldProp("portal_manor_forest", PropType.DOOR_PORTAL, MapId.ROSWALL_COURTYARD, 32f, 320f, "Exit to Forest Trail", MapId.FOREST_PATH, 936f, 192f),
        WorldProp("crystal_manor", PropType.SAVE_CRYSTAL, MapId.ROSWALL_COURTYARD, 480f, 184f, "Manor Save Crystal"),
        WorldProp("chest_manor", PropType.CHEST, MapId.ROSWALL_COURTYARD, 824f, 544f, "Maid Garden Chest", rewardItemId = "healing_herb", rewardCoins = 60),
        WorldProp("lantern_m1", PropType.LANTERN, MapId.ROSWALL_COURTYARD, 352f, 288f, "Manor Lantern"),
        WorldProp("lantern_m2", PropType.LANTERN, MapId.ROSWALL_COURTYARD, 608f, 288f, "Manor Lantern"),
        WorldProp("lantern_m3", PropType.LANTERN, MapId.ROSWALL_COURTYARD, 352f, 448f, "Courtyard Gate Lantern"),
        WorldProp("lantern_m4", PropType.LANTERN, MapId.ROSWALL_COURTYARD, 608f, 448f, "Courtyard Gate Lantern"),
        WorldProp("plant_m1", PropType.POTTED_PLANT, MapId.ROSWALL_COURTYARD, 288f, 288f, "Manor Rose Pot"),
        WorldProp("plant_m2", PropType.POTTED_PLANT, MapId.ROSWALL_COURTYARD, 672f, 288f, "Manor Rose Pot"),
        WorldProp("bench_m1", PropType.WOOD_BENCH, MapId.ROSWALL_COURTYARD, 480f, 360f, "Courtyard Bench"),
        WorldProp("bench_m2", PropType.WOOD_BENCH, MapId.ROSWALL_COURTYARD, 480f, 594f, "Gate Garden Bench")
    )

    fun initialNpcs(loop: Int, permanentFlags: Set<String>): List<NpcRuntime> {
        val epilogueDone = "epilogue_completed" in permanentFlags
        val list = mutableListOf<NpcRuntime>()

        // Kadomon & his daughter Plum in Grand Central Fountain Plaza
        list.add(
            NpcRuntime(
                id = NpcId.KADOMON,
                mapId = MapId.ROYAL_PLAZA,
                x = 916f, y = 886f,
                homeX = 916f, homeY = 886f,
                facing = Direction8.N,
                patrolRadius = 14f,
                schedules = listOf(
                    NpcScheduleSpot(TimePhase.MORNING, MapId.ROYAL_PLAZA, 916f, 886f, Direction8.N),
                    NpcScheduleSpot(TimePhase.AFTERNOON, MapId.ROYAL_PLAZA, 916f, 886f, Direction8.N),
                    NpcScheduleSpot(TimePhase.DUSK, MapId.ROYAL_PLAZA, 916f, 886f, Direction8.N),
                    NpcScheduleSpot(TimePhase.NIGHT, MapId.CAPITAL_INN, 212f, 290f, Direction8.E)
                )
            )
        )
        list.add(
            NpcRuntime(
                id = NpcId.PLUM,
                mapId = MapId.ROYAL_PLAZA,
                x = 1120f, y = 824f,
                homeX = 1120f, homeY = 824f,
                facing = Direction8.W,
                patrolRadius = 18f
            )
        )

        // Royal Bazaar Merchant near the NW Apothecary Corner Stall
        list.add(
            NpcRuntime(
                id = NpcId.MERCHANT,
                mapId = MapId.ROYAL_PLAZA,
                x = 256f, y = 256f,
                homeX = 256f, homeY = 256f,
                facing = Direction8.N,
                patrolRadius = 16f
            )
        )
        list.add(
            NpcRuntime(
                id = NpcId.GUARD,
                mapId = MapId.ROYAL_PLAZA,
                x = 1856f, y = 768f,
                homeX = 1856f, homeY = 768f,
                facing = Direction8.W,
                patrolRadius = 24f
            )
        )
        list.add(
            NpcRuntime(
                id = NpcId.INNKEEPER,
                mapId = MapId.CAPITAL_INN,
                x = 320f, y = 212f,
                homeX = 320f, homeY = 212f,
                facing = Direction8.S,
                patrolRadius = 10f
            )
        )

        val emiliaMap = if (epilogueDone) MapId.ROSWALL_COURTYARD else MapId.ROYAL_PLAZA
        val emiliaX = if (epilogueDone) 480f else 1072f
        val emiliaY = if (epilogueDone) 340f else 784f
        list.add(
            NpcRuntime(
                id = NpcId.EMILIA,
                mapId = emiliaMap,
                x = emiliaX, y = emiliaY,
                homeX = emiliaX, homeY = emiliaY,
                facing = Direction8.S,
                patrolRadius = 28f
            )
        )
        list.add(
            NpcRuntime(
                id = NpcId.PUCK,
                mapId = emiliaMap,
                x = emiliaX + 30f, y = emiliaY - 16f,
                homeX = emiliaX + 30f, homeY = emiliaY - 16f,
                facing = Direction8.SW,
                patrolRadius = 20f
            )
        )

        list.add(
            NpcRuntime(
                id = NpcId.REINHARD,
                mapId = MapId.ROYAL_PLAZA,
                x = 256f, y = 768f,
                homeX = 256f, homeY = 768f,
                facing = Direction8.E,
                patrolRadius = 32f,
                schedules = listOf(
                    NpcScheduleSpot(TimePhase.MORNING, MapId.ROYAL_PLAZA, 256f, 768f, Direction8.E),
                    NpcScheduleSpot(TimePhase.AFTERNOON, MapId.ROYAL_PLAZA, 320f, 784f, Direction8.S),
                    NpcScheduleSpot(TimePhase.DUSK, MapId.BACK_ALLEY, 690f, 280f, Direction8.W)
                )
            )
        )

        list.add(
            NpcRuntime(
                id = NpcId.FELT,
                mapId = if (loop >= 2) MapId.LOOT_CELLAR else MapId.SLUMS_DISTRICT,
                x = if (loop >= 2) 256f else 480f,
                y = if (loop >= 2) 240f else 280f,
                homeX = if (loop >= 2) 256f else 480f,
                homeY = if (loop >= 2) 240f else 280f,
                facing = Direction8.S,
                patrolRadius = 26f
            )
        )
        list.add(
            NpcRuntime(
                id = NpcId.ROM,
                mapId = MapId.LOOT_CELLAR,
                x = 320f, y = 196f,
                homeX = 320f, homeY = 196f,
                facing = Direction8.S,
                patrolRadius = 16f
            )
        )

        list.add(
            NpcRuntime(
                id = NpcId.REM,
                mapId = MapId.ROSWALL_COURTYARD,
                x = 320f, y = 340f,
                homeX = 320f, homeY = 340f,
                facing = Direction8.S,
                patrolRadius = 30f
            )
        )
        list.add(
            NpcRuntime(
                id = NpcId.RAM,
                mapId = MapId.ROSWALL_COURTYARD,
                x = 608f, y = 340f,
                homeX = 608f, homeY = 340f,
                facing = Direction8.W,
                patrolRadius = 22f
            )
        )
        list.add(
            NpcRuntime(
                id = NpcId.BEATRICE,
                mapId = MapId.ROSWALL_COURTYARD,
                x = 736f, y = 192f,
                homeX = 736f, homeY = 192f,
                facing = Direction8.S,
                patrolRadius = 16f
            )
        )

        return list
    }

    fun initialEnemies(loop: Int, permanentFlags: Set<String>): List<EnemyRuntime> {
        fun sHp(base: Int) = (base * GameBalance.DIFFICULTY_HP_MULT).toInt()
        fun sDmg(base: Int) = (base * GameBalance.DIFFICULTY_DMG_MULT).toInt()

        val isLoop1Opening = loop == 1 && "epilogue_completed" !in permanentFlags
        val tonHp = if (isLoop1Opening) GameBalance.ALLEY_THUG_TON_LOOP1_HP else sHp(55)
        val chinHp = if (isLoop1Opening) GameBalance.ALLEY_THUG_CHIN_LOOP1_HP else sHp(50)
        val kanHp = if (isLoop1Opening) GameBalance.ALLEY_THUG_KAN_LOOP1_HP else sHp(75)
        val thugDmgMult = if (isLoop1Opening) GameBalance.ALLEY_THUG_LOOP1_DMG_MULT else 1f
        val thugSpdBonus = if (isLoop1Opening) 10f else 0f

        val list = mutableListOf(
            EnemyRuntime(
                id = "thug_ton",
                name = if (isLoop1Opening) "Ton ★" else "Ton",
                archetype = EnemyArchetype.ALLEY_THUG,
                mapId = MapId.BACK_ALLEY,
                x = 360f, y = 268f, homeX = 360f, homeY = 268f,
                hp = tonHp, maxHp = tonHp,
                attackDamage = (sDmg(10) * thugDmgMult).toInt(),
                speed = 68f + thugSpdBonus,
                tintHex = 0xFFFFD8C4L
            ),
            EnemyRuntime(
                id = "thug_chin",
                name = if (isLoop1Opening) "Chin ★" else "Chin",
                archetype = EnemyArchetype.ALLEY_THUG,
                mapId = MapId.BACK_ALLEY,
                x = 428f, y = 320f, homeX = 428f, homeY = 320f,
                hp = chinHp, maxHp = chinHp,
                attackDamage = (sDmg(9) * thugDmgMult).toInt(),
                speed = 72f + thugSpdBonus,
                tintHex = 0xFFC6E6FFL
            ),
            EnemyRuntime(
                id = "thug_kan",
                name = if (isLoop1Opening) "Kan ★" else "Kan",
                archetype = EnemyArchetype.SLUM_BRUTE,
                mapId = MapId.BACK_ALLEY,
                x = 308f, y = 348f, homeX = 308f, homeY = 348f,
                hp = kanHp, maxHp = kanHp,
                attackDamage = (sDmg(13) * thugDmgMult).toInt(),
                speed = 60f + thugSpdBonus,
                tintHex = 0xFFDFCCFFL
            ),
            EnemyRuntime(
                id = "slum_ambusher",
                name = "Slums Cutthroat",
                archetype = EnemyArchetype.SLUM_BRUTE,
                mapId = MapId.SLUMS_DISTRICT,
                x = 348f, y = 388f, homeX = 348f, homeY = 388f,
                hp = sHp(80), maxHp = sHp(80), attackDamage = sDmg(14), speed = 66f,
                tintHex = 0xFFFFCCCCL
            ),
            EnemyRuntime(
                id = "wolgarm_1",
                name = "Wolgarm Mabeast",
                archetype = EnemyArchetype.WOLGARM_PUP,
                mapId = MapId.FOREST_PATH,
                x = 428f, y = 348f, homeX = 428f, homeY = 348f,
                hp = sHp(90), maxHp = sHp(90), attackDamage = sDmg(16), speed = 86f
            ),
            EnemyRuntime(
                id = "wolgarm_2",
                name = "Shadow Wolgarm",
                archetype = EnemyArchetype.WOLGARM_PUP,
                mapId = MapId.FOREST_PATH,
                x = 720f, y = 336f, homeX = 720f, homeY = 336f,
                hp = sHp(105), maxHp = sHp(105), attackDamage = sDmg(18), speed = 90f,
                tintHex = 0xFFD2C4FFL
            ),
            EnemyRuntime(
                id = "wolgarm_alpha",
                name = "Wolgarm Alpha — Pack Leader",
                archetype = EnemyArchetype.WOLGARM_ALPHA,
                mapId = MapId.FOREST_PATH,
                x = 576f, y = 400f, homeX = 576f, homeY = 400f,
                hp = sHp(165), maxHp = sHp(165), attackDamage = sDmg(22), speed = 96f,
                aggroRange = 230f,
                attackRange = 46f,
                tintHex = 0xFFFFB0B8L
            )
        )

        if ("epilogue_completed" !in permanentFlags && loop >= 2) {
            list.add(
                EnemyRuntime(
                    id = "elsa_boss",
                    name = "Elsa Granhiert — The Bowel Hunter",
                    archetype = EnemyArchetype.ELSA_BOSS,
                    mapId = MapId.LOOT_CELLAR,
                    x = 320f, y = 280f, homeX = 320f, homeY = 280f,
                    hp = GameBalance.ELSA_BASE_HP, maxHp = GameBalance.ELSA_BASE_HP,
                    attackDamage = if (loop < 4) 44 else 28,
                    speed = if (loop < 4) 110f else 98f,
                    aggroRange = 360f,
                    attackRange = 50f,
                    magicShieldCharges = 2
                )
            )
        }
        return list
    }
}
