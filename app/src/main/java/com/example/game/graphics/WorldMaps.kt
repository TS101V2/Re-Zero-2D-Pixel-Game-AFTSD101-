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

    private val mapRows: Map<MapId, GameMapData> = mapOf(
        MapId.ROYAL_PLAZA to GameMapData(
            id = MapId.ROYAL_PLAZA,
            width = 32,
            height = 22,
            rows = listOf(
                "ttttXXXXXXccccXXXXXXccccXXXXtttt",
                "ttt#XXXXXXccccXXXXXXccccXXXX#ttt",
                "tt##XXXXXXccccXXXXXXccccXXXX##tt",
                "t..cccccccdccccccccccccdcccccc.t",
                "t.,cccccccdccccccccccccdcccccc.t",
                "t..cccccccggggggggggggggcccccc.t",
                "X..cccccccgcccccccccccccgccccc.X",
                "X..cccccccgY..........Ygcccccc.X",
                "X..cccccccgc.,..FF..,.cgcccccc.X",
                "c..cccccccgc....FF....cgcccccc..",
                "c..cccccccgc.,......,.cgcccccc..",
                "c..cccccccgcccccccccccccgccccc..",
                "t..cccccccggggggggggggggcccccc.t",
                "t..ccccccccccccccccccccccccccc.t",
                "t..cccXXXXcccccccccccccXXXXccc.t",
                "t..cccXXXXcccccccccccccXXXXccc.t",
                "t..cccXXXXcccccccccccccXXXXccc.t",
                "t.,cccccccccccccccccccccccccc,.t",
                "tt.ccccccccwwwbbbbbbwwwccccccc.t",
                "tttccccccccwwwwwwwwwwwwccccccctt",
                "tttt#cccccc############ccccc#ttt",
                "ttttt######tttttttttttt######ttt"
            )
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
        // Royal Plaza Architectural Landmarks, Fountain, Trees, Stalls & Props
        WorldProp("bldg_plaza_west", PropType.BUILDING_BLUE_SHOP, MapId.ROYAL_PLAZA, 224f, 102f, "Royal Merchant Guild", angle = PropAngle.ISO_SE),
        WorldProp("bldg_plaza_inn", PropType.BUILDING_RED_INN, MapId.ROYAL_PLAZA, 544f, 102f, "Silver Dragon Inn", angle = PropAngle.FRONT),
        WorldProp("bldg_plaza_east", PropType.BUILDING_RED_INN, MapId.ROYAL_PLAZA, 832f, 102f, "Lugunica Bakery", angle = PropAngle.ISO_SW),
        WorldProp("bldg_plaza_sw", PropType.BUILDING_BLUE_SHOP, MapId.ROYAL_PLAZA, 256f, 550f, "Tailor House", angle = PropAngle.ISO_SE),
        WorldProp("bldg_plaza_se", PropType.BUILDING_RED_INN, MapId.ROYAL_PLAZA, 800f, 550f, "Abble Warehouse", angle = PropAngle.ISO_SW),
        WorldProp("fountain_plaza_main", PropType.FOUNTAIN_PLAZA, MapId.ROYAL_PLAZA, 544f, 326f, "Central Plaza Fountain"),
        WorldProp("tree_plaza_nw", PropType.TREE_LUSH, MapId.ROYAL_PLAZA, 368f, 250f, "Plaza Oak", variant = 0),
        WorldProp("tree_plaza_ne", PropType.TREE_LUSH, MapId.ROYAL_PLAZA, 720f, 250f, "Plaza Birch", variant = 1),

        WorldProp("portal_plaza_alley", PropType.DOOR_PORTAL, MapId.ROYAL_PLAZA, 32f, 304f, "To Back Alley", MapId.BACK_ALLEY, 816f, 288f),
        WorldProp("portal_plaza_inn", PropType.DOOR_PORTAL, MapId.ROYAL_PLAZA, 544f, 114f, "Enter Silver Dragon Inn", MapId.CAPITAL_INN, 320f, 432f),
        WorldProp("portal_plaza_forest", PropType.DOOR_PORTAL, MapId.ROYAL_PLAZA, 984f, 304f, "East Gate -> Forest Trail", MapId.FOREST_PATH, 64f, 192f),
        WorldProp("crystal_plaza", PropType.SAVE_CRYSTAL, MapId.ROYAL_PLAZA, 608f, 176f, "Checkpoint Save Crystal"),
        WorldProp("notice_plaza", PropType.NOTICE_BOARD, MapId.ROYAL_PLAZA, 384f, 168f, "Royal Capital Notice Board", infoText = "ROYAL DECREE: Keep watch for thieves in the Slums. Roswaal Manor lies east beyond the Forest Trail."),
        WorldProp("sign_plaza_east", PropType.SIGNPOST, MapId.ROYAL_PLAZA, 928f, 256f, "East Road Signpost"),
        WorldProp("chest_plaza", PropType.CHEST, MapId.ROYAL_PLAZA, 896f, 528f, "Supply Chest", rewardItemId = "abble_fruit", rewardCoins = 25),
        WorldProp("stall_abble_p", PropType.STALL_ABBLE, MapId.ROYAL_PLAZA, 416f, 416f, "Kadomon's Abble Stall", angle = PropAngle.ISO_SE),
        WorldProp("stall_potion_p", PropType.STALL_POTION, MapId.ROYAL_PLAZA, 720f, 416f, "Apothecary Market Stall", angle = PropAngle.FRONT),
        WorldProp("plant_p1", PropType.POTTED_PLANT, MapId.ROYAL_PLAZA, 352f, 424f, "Potted Olive Shrub"),
        WorldProp("plant_p2", PropType.POTTED_PLANT, MapId.ROYAL_PLAZA, 664f, 424f, "Potted Sunflowers"),
        WorldProp("plant_p3", PropType.POTTED_PLANT, MapId.ROYAL_PLAZA, 320f, 208f, "Potted Shrub"),
        WorldProp("plant_p4", PropType.POTTED_PLANT, MapId.ROYAL_PLAZA, 672f, 208f, "Potted Shrub"),
        WorldProp("bench_p1", PropType.WOOD_BENCH, MapId.ROYAL_PLAZA, 392f, 320f, "Plaza Bench"),
        WorldProp("bench_p2", PropType.WOOD_BENCH, MapId.ROYAL_PLAZA, 680f, 320f, "Plaza Bench"),
        WorldProp("lantern_p1", PropType.LANTERN, MapId.ROYAL_PLAZA, 304f, 184f, "Plaza Lantern"),
        WorldProp("lantern_p2", PropType.LANTERN, MapId.ROYAL_PLAZA, 720f, 184f, "Plaza Lantern"),
        WorldProp("lantern_p3", PropType.LANTERN, MapId.ROYAL_PLAZA, 512f, 496f, "Plaza Lantern"),
        WorldProp("barrel_p1", PropType.BARREL, MapId.ROYAL_PLAZA, 464f, 424f, "Abble Barrel"),
        WorldProp("crate_p1", PropType.ABBLE_CRATE, MapId.ROYAL_PLAZA, 488f, 424f, "Abble Crate"),
        WorldProp("crate_p2", PropType.CRATE, MapId.ROYAL_PLAZA, 772f, 420f, "Apothecary Crate"),

        // Back Alley Portals & Props
        WorldProp("portal_alley_plaza", PropType.DOOR_PORTAL, MapId.BACK_ALLEY, 864f, 288f, "Return to Royal Plaza", MapId.ROYAL_PLAZA, 76f, 304f),
        WorldProp("portal_alley_slums", PropType.DOOR_PORTAL, MapId.BACK_ALLEY, 480f, 592f, "Descend to Slums District", MapId.SLUMS_DISTRICT, 480f, 72f),
        WorldProp("chest_alley", PropType.CHEST, MapId.BACK_ALLEY, 144f, 512f, "Hidden Alley Stash", rewardItemId = "healing_herb", rewardCoins = 35),
        WorldProp("torch_a1", PropType.TORCH, MapId.BACK_ALLEY, 352f, 144f, "Alley Torch"),
        WorldProp("torch_a2", PropType.TORCH, MapId.BACK_ALLEY, 608f, 400f, "Alley Torch"),
        WorldProp("barrel_a1", PropType.BARREL, MapId.BACK_ALLEY, 208f, 144f, "Alley Barrel"),
        WorldProp("crate_a1", PropType.CRATE, MapId.BACK_ALLEY, 238f, 144f, "Alley Crate"),
        WorldProp("barrel_a2", PropType.BARREL, MapId.BACK_ALLEY, 712f, 152f, "Rusted Barrel"),
        WorldProp("crate_a2", PropType.CRATE, MapId.BACK_ALLEY, 650f, 476f, "Stacked Crates"),
        WorldProp("lantern_a1", PropType.LANTERN, MapId.BACK_ALLEY, 770f, 240f, "Alley Gate Lantern"),

        // Slums Portals & Props
        WorldProp("portal_slums_alley", PropType.DOOR_PORTAL, MapId.SLUMS_DISTRICT, 480f, 36f, "Up to Back Alley", MapId.BACK_ALLEY, 480f, 556f),
        WorldProp("portal_slums_cellar", PropType.DOOR_PORTAL, MapId.SLUMS_DISTRICT, 544f, 420f, "Enter Loot Cellar", MapId.LOOT_CELLAR, 320f, 428f),
        WorldProp("chest_slums", PropType.CHEST, MapId.SLUMS_DISTRICT, 160f, 544f, "Canal Crate", rewardItemId = "mana_crystal", rewardCoins = 40),
        WorldProp("campfire_slums", PropType.CAMPFIRE, MapId.SLUMS_DISTRICT, 288f, 336f, "Slums Campfire"),
        WorldProp("barrel_s1", PropType.BARREL, MapId.SLUMS_DISTRICT, 496f, 430f, "Cellar Barrel"),
        WorldProp("crate_s1", PropType.CRATE, MapId.SLUMS_DISTRICT, 624f, 430f, "Salvage Crate"),
        WorldProp("torch_s1", PropType.TORCH, MapId.SLUMS_DISTRICT, 430f, 96f, "Slums Gate Torch"),
        WorldProp("bench_s1", PropType.WOOD_BENCH, MapId.SLUMS_DISTRICT, 224f, 336f, "Weathered Bench"),
        WorldProp("sign_slums", PropType.SIGNPOST, MapId.SLUMS_DISTRICT, 578f, 372f, "Rom's Loot Cellar Sign"),

        // Loot Cellar Interior
        WorldProp("portal_cellar_exit", PropType.DOOR_PORTAL, MapId.LOOT_CELLAR, 320f, 464f, "Exit to Slums District", MapId.SLUMS_DISTRICT, 544f, 460f),
        WorldProp("torch_c1", PropType.TORCH, MapId.LOOT_CELLAR, 144f, 96f, "Cellar Torch"),
        WorldProp("torch_c2", PropType.TORCH, MapId.LOOT_CELLAR, 496f, 96f, "Cellar Torch"),
        WorldProp("torch_c3", PropType.TORCH, MapId.LOOT_CELLAR, 144f, 352f, "Lower Cellar Torch"),
        WorldProp("torch_c4", PropType.TORCH, MapId.LOOT_CELLAR, 496f, 352f, "Lower Cellar Torch"),
        WorldProp("notice_cellar", PropType.NOTICE_BOARD, MapId.LOOT_CELLAR, 212f, 96f, "Rom's Fence Ledger", infoText = "ROM'S FENCE: No questions asked. +5% bonus coin on non-quest goods. Watch out for hooded buyers after dusk."),
        WorldProp("chest_cellar", PropType.CHEST, MapId.LOOT_CELLAR, 128f, 192f, "Rom's Pawned Chest", rewardItemId = "wooden_club", rewardCoins = 30),
        WorldProp("barrel_c1", PropType.BARREL, MapId.LOOT_CELLAR, 512f, 160f, "Ale Cask"),
        WorldProp("barrel_c2", PropType.BARREL, MapId.LOOT_CELLAR, 512f, 196f, "Spiced Mead Cask"),
        WorldProp("crate_c1", PropType.CRATE, MapId.LOOT_CELLAR, 544f, 160f, "Fence Goods"),

        // Capital Inn Interior
        WorldProp("portal_inn_exit", PropType.DOOR_PORTAL, MapId.CAPITAL_INN, 320f, 464f, "Exit to Royal Plaza", MapId.ROYAL_PLAZA, 544f, 144f),
        WorldProp("hearth_inn", PropType.CAMPFIRE, MapId.CAPITAL_INN, 320f, 176f, "Inn Hearth"),
        WorldProp("plant_i1", PropType.POTTED_PLANT, MapId.CAPITAL_INN, 160f, 176f, "Inn Fern"),
        WorldProp("plant_i2", PropType.POTTED_PLANT, MapId.CAPITAL_INN, 480f, 176f, "Inn Fern"),
        WorldProp("lantern_i1", PropType.LANTERN, MapId.CAPITAL_INN, 200f, 384f, "Inn Warm Lantern"),
        WorldProp("lantern_i2", PropType.LANTERN, MapId.CAPITAL_INN, 440f, 384f, "Inn Warm Lantern"),
        WorldProp("barrel_i1", PropType.BARREL, MapId.CAPITAL_INN, 520f, 112f, "Cider Barrel"),

        // Forest Trail Portals & Props
        WorldProp("portal_forest_plaza", PropType.DOOR_PORTAL, MapId.FOREST_PATH, 32f, 192f, "Back to Royal Plaza", MapId.ROYAL_PLAZA, 936f, 304f),
        WorldProp("portal_forest_manor", PropType.DOOR_PORTAL, MapId.FOREST_PATH, 984f, 192f, "Enter Roswaal Manor Courtyard", MapId.ROSWALL_COURTYARD, 72f, 320f),
        WorldProp("chest_forest_folio", PropType.CHEST, MapId.FOREST_PATH, 784f, 448f, "Ancient Stone Chest", rewardItemId = "forbidden_page", rewardCoins = 50),
        WorldProp("campfire_forest", PropType.CAMPFIRE, MapId.FOREST_PATH, 512f, 144f, "Ranger Campfire"),
        WorldProp("lantern_f1", PropType.LANTERN, MapId.FOREST_PATH, 160f, 172f, "Trail Lantern"),
        WorldProp("lantern_f2", PropType.LANTERN, MapId.FOREST_PATH, 864f, 172f, "Manor Gate Lantern"),
        WorldProp("barrel_f1", PropType.BARREL, MapId.FOREST_PATH, 476f, 144f, "Camp Supply Barrel"),
        WorldProp("sign_forest", PropType.SIGNPOST, MapId.FOREST_PATH, 120f, 156f, "Manor Trail Sign"),

        // Roswaal Manor Courtyard
        WorldProp("bldg_manor_west", PropType.BUILDING_BLUE_SHOP, MapId.ROSWALL_COURTYARD, 224f, 102f, "Manor West Wing", angle = PropAngle.ISO_SE),
        WorldProp("bldg_manor_main", PropType.BUILDING_MANOR, MapId.ROSWALL_COURTYARD, 480f, 102f, "Roswaal Manor Hall", angle = PropAngle.FRONT),
        WorldProp("bldg_manor_east", PropType.BUILDING_BLUE_SHOP, MapId.ROSWALL_COURTYARD, 736f, 102f, "Manor East Wing", angle = PropAngle.ISO_SW),
        WorldProp("bldg_manor_sw", PropType.BUILDING_RED_INN, MapId.ROSWALL_COURTYARD, 176f, 550f, "Gardener Cottage", angle = PropAngle.ISO_SE),
        WorldProp("bldg_manor_se", PropType.BUILDING_BLUE_SHOP, MapId.ROSWALL_COURTYARD, 784f, 550f, "Guest Villa", angle = PropAngle.ISO_SW),
        WorldProp("tree_manor_w", PropType.TREE_LUSH, MapId.ROSWALL_COURTYARD, 160f, 240f, "Estate Birch", variant = 1),
        WorldProp("tree_manor_e", PropType.TREE_LUSH, MapId.ROSWALL_COURTYARD, 800f, 240f, "Estate Oak", variant = 0),
        WorldProp("fountain_manor", PropType.FOUNTAIN_PLAZA, MapId.ROSWALL_COURTYARD, 480f, 260f, "Manor Fountain"),
        WorldProp("portal_manor_forest", PropType.DOOR_PORTAL, MapId.ROSWALL_COURTYARD, 32f, 320f, "Exit to Forest Trail", MapId.FOREST_PATH, 936f, 192f),
        WorldProp("crystal_manor", PropType.SAVE_CRYSTAL, MapId.ROSWALL_COURTYARD, 480f, 184f, "Manor Save Crystal"),
        WorldProp("chest_manor", PropType.CHEST, MapId.ROSWALL_COURTYARD, 824f, 544f, "Maid Garden Chest", rewardItemId = "healing_herb", rewardCoins = 60),
        WorldProp("lantern_m1", PropType.LANTERN, MapId.ROSWALL_COURTYARD, 352f, 288f, "Manor Lantern"),
        WorldProp("lantern_m2", PropType.LANTERN, MapId.ROSWALL_COURTYARD, 608f, 288f, "Manor Lantern"),
        WorldProp("lantern_m3", PropType.LANTERN, MapId.ROSWALL_COURTYARD, 352f, 448f, "Courtyard Gate Lantern"),
        WorldProp("lantern_m4", PropType.LANTERN, MapId.ROSWALL_COURTYARD, 608f, 448f, "Courtyard Gate Lantern"),
        WorldProp("plant_m1", PropType.POTTED_PLANT, MapId.ROSWALL_COURTYARD, 288f, 288f, "Manor Rose Pot"),
        WorldProp("plant_m2", PropType.POTTED_PLANT, MapId.ROSWALL_COURTYARD, 672f, 288f, "Manor Rose Pot"),
        WorldProp("plant_m3", PropType.POTTED_PLANT, MapId.ROSWALL_COURTYARD, 256f, 448f, "Estate Hydrangea"),
        WorldProp("plant_m4", PropType.POTTED_PLANT, MapId.ROSWALL_COURTYARD, 704f, 448f, "Estate Hydrangea"),
        WorldProp("bench_m1", PropType.WOOD_BENCH, MapId.ROSWALL_COURTYARD, 480f, 360f, "Courtyard Bench")
    )

    fun initialNpcs(loop: Int, permanentFlags: Set<String>): List<NpcRuntime> {
        val epilogueDone = "epilogue_completed" in permanentFlags
        val list = mutableListOf<NpcRuntime>()

        // Kadomon & his daughter Plum in Royal Plaza
        list.add(
            NpcRuntime(
                id = NpcId.KADOMON,
                mapId = MapId.ROYAL_PLAZA,
                x = 448f, y = 456f,
                homeX = 448f, homeY = 456f,
                facing = Direction8.N,
                patrolRadius = 14f,
                schedules = listOf(
                    NpcScheduleSpot(TimePhase.MORNING, MapId.ROYAL_PLAZA, 448f, 456f, Direction8.N),
                    NpcScheduleSpot(TimePhase.AFTERNOON, MapId.ROYAL_PLAZA, 448f, 456f, Direction8.N),
                    NpcScheduleSpot(TimePhase.DUSK, MapId.ROYAL_PLAZA, 448f, 456f, Direction8.N),
                    NpcScheduleSpot(TimePhase.NIGHT, MapId.CAPITAL_INN, 212f, 290f, Direction8.E)
                )
            )
        )
        list.add(
            NpcRuntime(
                id = NpcId.PLUM,
                mapId = MapId.ROYAL_PLAZA,
                x = 584f, y = 392f,
                homeX = 584f, homeY = 392f,
                facing = Direction8.W,
                patrolRadius = 18f
            )
        )

        list.add(
            NpcRuntime(
                id = NpcId.MERCHANT,
                mapId = MapId.ROYAL_PLAZA,
                x = 712f, y = 440f,
                homeX = 712f, homeY = 440f,
                facing = Direction8.N,
                patrolRadius = 16f
            )
        )
        list.add(
            NpcRuntime(
                id = NpcId.GUARD,
                mapId = MapId.ROYAL_PLAZA,
                x = 912f, y = 288f,
                homeX = 912f, homeY = 288f,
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
        val emiliaX = if (epilogueDone) 480f else 576f
        val emiliaY = if (epilogueDone) 340f else 360f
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
                x = 176f, y = 296f,
                homeX = 176f, homeY = 296f,
                facing = Direction8.E,
                patrolRadius = 32f,
                schedules = listOf(
                    NpcScheduleSpot(TimePhase.MORNING, MapId.ROYAL_PLAZA, 176f, 296f, Direction8.E),
                    NpcScheduleSpot(TimePhase.AFTERNOON, MapId.ROYAL_PLAZA, 212f, 320f, Direction8.S),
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

        val list = mutableListOf(
            EnemyRuntime(
                id = "thug_ton",
                name = "Ton",
                archetype = EnemyArchetype.ALLEY_THUG,
                mapId = MapId.BACK_ALLEY,
                x = 360f, y = 268f, homeX = 360f, homeY = 268f,
                hp = sHp(55), maxHp = sHp(55), attackDamage = sDmg(10), speed = 68f,
                tintHex = 0xFFFFD8C4L
            ),
            EnemyRuntime(
                id = "thug_chin",
                name = "Chin",
                archetype = EnemyArchetype.ALLEY_THUG,
                mapId = MapId.BACK_ALLEY,
                x = 428f, y = 320f, homeX = 428f, homeY = 320f,
                hp = sHp(50), maxHp = sHp(50), attackDamage = sDmg(9), speed = 72f,
                tintHex = 0xFFC6E6FFL
            ),
            EnemyRuntime(
                id = "thug_kan",
                name = "Kan",
                archetype = EnemyArchetype.SLUM_BRUTE,
                mapId = MapId.BACK_ALLEY,
                x = 308f, y = 348f, homeX = 308f, homeY = 348f,
                hp = sHp(75), maxHp = sHp(75), attackDamage = sDmg(13), speed = 60f,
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
