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
        // ============================================================
        // 1. ROYAL CAPITAL PLAZA (58 props — grand bustling fantasy square)
        // ============================================================
        WorldProp("bldg_plaza_west", PropType.BUILDING_BLUE_SHOP, MapId.ROYAL_PLAZA, 224f, 102f, "Royal Merchant Guild", angle = PropAngle.ISO_SE),
        WorldProp("bldg_plaza_inn", PropType.BUILDING_RED_INN, MapId.ROYAL_PLAZA, 544f, 102f, "Silver Dragon Inn", angle = PropAngle.FRONT),
        WorldProp("bldg_plaza_east", PropType.BUILDING_RED_INN, MapId.ROYAL_PLAZA, 832f, 102f, "Lugunica Bakery", angle = PropAngle.ISO_SW),
        WorldProp("bldg_plaza_sw", PropType.BUILDING_BLUE_SHOP, MapId.ROYAL_PLAZA, 256f, 550f, "Tailor House", angle = PropAngle.ISO_SE),
        WorldProp("bldg_plaza_se", PropType.BUILDING_RED_INN, MapId.ROYAL_PLAZA, 800f, 550f, "Abble Warehouse", angle = PropAngle.ISO_SW),
        WorldProp("fountain_plaza_main", PropType.FOUNTAIN_PLAZA, MapId.ROYAL_PLAZA, 544f, 326f, "Central Plaza Fountain"),
        // Twin dragon-knight monuments flanking the promenade
        WorldProp("statue_plaza_w", PropType.ROYAL_STATUE, MapId.ROYAL_PLAZA, 344f, 178f, "Dragon Knight Monument", angle = PropAngle.ISO_SW),
        WorldProp("statue_plaza_e", PropType.ROYAL_STATUE, MapId.ROYAL_PLAZA, 742f, 178f, "Dragon Knight Monument", angle = PropAngle.ISO_SE),
        // Royal blue-and-gold banner streetlamps lining avenues
        WorldProp("banner_plaza_nw", PropType.ROYAL_BANNER, MapId.ROYAL_PLAZA, 160f, 212f, "Royal Crest Banner", angle = PropAngle.ISO_SW),
        WorldProp("banner_plaza_ne", PropType.ROYAL_BANNER, MapId.ROYAL_PLAZA, 896f, 212f, "Royal Crest Banner", angle = PropAngle.ISO_SE),
        WorldProp("banner_plaza_mw", PropType.ROYAL_BANNER, MapId.ROYAL_PLAZA, 272f, 368f, "Royal Crest Banner", angle = PropAngle.ISO_SW),
        WorldProp("banner_plaza_me", PropType.ROYAL_BANNER, MapId.ROYAL_PLAZA, 824f, 368f, "Royal Crest Banner", angle = PropAngle.ISO_SE),
        WorldProp("banner_plaza_sw", PropType.ROYAL_BANNER, MapId.ROYAL_PLAZA, 432f, 560f, "Bridge Banner", angle = PropAngle.ISO_SW),
        WorldProp("banner_plaza_se", PropType.ROYAL_BANNER, MapId.ROYAL_PLAZA, 640f, 560f, "Bridge Banner", angle = PropAngle.ISO_SE),
        // Flower & bakery carts adding lively market charm
        WorldProp("cart_plaza_west", PropType.FLOWER_CART, MapId.ROYAL_PLAZA, 196f, 412f, "Capital Flower Cart", angle = PropAngle.ISO_SE),
        WorldProp("cart_plaza_east", PropType.FLOWER_CART, MapId.ROYAL_PLAZA, 868f, 436f, "Morning Bakery Wagon", angle = PropAngle.ISO_SW),
        // Lush layered oaks & birches framing the square
        WorldProp("tree_plaza_nw", PropType.TREE_LUSH, MapId.ROYAL_PLAZA, 368f, 250f, "Plaza Oak", variant = 0),
        WorldProp("tree_plaza_ne", PropType.TREE_LUSH, MapId.ROYAL_PLAZA, 720f, 250f, "Plaza Birch", variant = 1),
        WorldProp("tree_plaza_far_nw", PropType.TREE_LUSH, MapId.ROYAL_PLAZA, 84f, 164f, "West Gate Oak", variant = 1),
        WorldProp("tree_plaza_far_ne", PropType.TREE_LUSH, MapId.ROYAL_PLAZA, 944f, 164f, "East Gate Birch", variant = 0),
        WorldProp("tree_plaza_far_sw", PropType.TREE_LUSH, MapId.ROYAL_PLAZA, 108f, 520f, "Canal Oak", variant = 0),
        WorldProp("tree_plaza_far_se", PropType.TREE_LUSH, MapId.ROYAL_PLAZA, 926f, 496f, "Canal Birch", variant = 1),
        // Portals, crystal, signs & chests (preserved coordinates)
        WorldProp("portal_plaza_alley", PropType.DOOR_PORTAL, MapId.ROYAL_PLAZA, 32f, 304f, "To Back Alley", MapId.BACK_ALLEY, 816f, 288f),
        WorldProp("portal_plaza_inn", PropType.DOOR_PORTAL, MapId.ROYAL_PLAZA, 544f, 114f, "Enter Silver Dragon Inn", MapId.CAPITAL_INN, 320f, 432f),
        WorldProp("portal_plaza_forest", PropType.DOOR_PORTAL, MapId.ROYAL_PLAZA, 984f, 304f, "East Gate -> Forest Trail", MapId.FOREST_PATH, 64f, 192f),
        WorldProp("crystal_plaza", PropType.SAVE_CRYSTAL, MapId.ROYAL_PLAZA, 608f, 176f, "Checkpoint Save Crystal"),
        WorldProp("notice_plaza", PropType.NOTICE_BOARD, MapId.ROYAL_PLAZA, 384f, 168f, "Royal Capital Notice Board", infoText = "ROYAL DECREE: Keep watch for thieves in the Slums. Roswaal Manor lies east beyond the Forest Trail."),
        WorldProp("sign_plaza_east", PropType.SIGNPOST, MapId.ROYAL_PLAZA, 928f, 256f, "East Road Signpost"),
        WorldProp("sign_plaza_west", PropType.SIGNPOST, MapId.ROYAL_PLAZA, 96f, 256f, "Back Alley Signpost"),
        WorldProp("chest_plaza", PropType.CHEST, MapId.ROYAL_PLAZA, 896f, 528f, "Supply Chest", rewardItemId = "abble_fruit", rewardCoins = 25),
        // Market stalls (angled for visual variety)
        WorldProp("stall_abble_p", PropType.STALL_ABBLE, MapId.ROYAL_PLAZA, 416f, 416f, "Kadomon's Abble Stall", angle = PropAngle.ISO_SE),
        WorldProp("stall_potion_p", PropType.STALL_POTION, MapId.ROYAL_PLAZA, 720f, 416f, "Apothecary Market Stall", angle = PropAngle.FRONT),
        WorldProp("stall_spice_p", PropType.STALL_POTION, MapId.ROYAL_PLAZA, 560f, 512f, "Spice & Tea Stall", angle = PropAngle.ISO_SW),
        // Flower beds, shrubs & potted plants around the fountain and storefronts
        WorldProp("flower_p1", PropType.GARDEN_FLOWER, MapId.ROYAL_PLAZA, 446f, 276f, "Plaza Marigolds"),
        WorldProp("flower_p2", PropType.GARDEN_FLOWER, MapId.ROYAL_PLAZA, 640f, 276f, "Plaza Roses"),
        WorldProp("flower_p3", PropType.GARDEN_FLOWER, MapId.ROYAL_PLAZA, 446f, 354f, "Plaza Tulips"),
        WorldProp("flower_p4", PropType.GARDEN_FLOWER, MapId.ROYAL_PLAZA, 640f, 354f, "Plaza Lavender"),
        WorldProp("flower_p5", PropType.GARDEN_FLOWER, MapId.ROYAL_PLAZA, 118f, 198f, "Border Blooms"),
        WorldProp("flower_p6", PropType.GARDEN_FLOWER, MapId.ROYAL_PLAZA, 932f, 404f, "Gate Blooms"),
        WorldProp("bush_p1", PropType.BUSH_CLUSTER, MapId.ROYAL_PLAZA, 116f, 384f, "Trimmed Hedge"),
        WorldProp("bush_p2", PropType.BUSH_CLUSTER, MapId.ROYAL_PLAZA, 924f, 354f, "Trimmed Hedge"),
        WorldProp("bush_p3", PropType.BUSH_CLUSTER, MapId.ROYAL_PLAZA, 396f, 224f, "Fountain Shrub"),
        WorldProp("bush_p4", PropType.BUSH_CLUSTER, MapId.ROYAL_PLAZA, 688f, 224f, "Fountain Shrub"),
        WorldProp("plant_p1", PropType.POTTED_PLANT, MapId.ROYAL_PLAZA, 352f, 424f, "Potted Olive Shrub"),
        WorldProp("plant_p2", PropType.POTTED_PLANT, MapId.ROYAL_PLAZA, 664f, 424f, "Potted Sunflowers"),
        WorldProp("plant_p3", PropType.POTTED_PLANT, MapId.ROYAL_PLAZA, 480f, 134f, "Inn Door Shrub"),
        WorldProp("plant_p4", PropType.POTTED_PLANT, MapId.ROYAL_PLAZA, 610f, 134f, "Inn Door Shrub"),
        // Benches, street lanterns, barrels, crates & fences
        WorldProp("bench_p1", PropType.WOOD_BENCH, MapId.ROYAL_PLAZA, 392f, 320f, "Plaza Bench"),
        WorldProp("bench_p2", PropType.WOOD_BENCH, MapId.ROYAL_PLAZA, 688f, 320f, "Plaza Bench"),
        WorldProp("bench_p3", PropType.WOOD_BENCH, MapId.ROYAL_PLAZA, 544f, 228f, "Fountain North Bench"),
        WorldProp("lantern_p1", PropType.LANTERN, MapId.ROYAL_PLAZA, 304f, 184f, "Plaza Lantern"),
        WorldProp("lantern_p2", PropType.LANTERN, MapId.ROYAL_PLAZA, 780f, 184f, "Plaza Lantern"),
        WorldProp("lantern_p3", PropType.LANTERN, MapId.ROYAL_PLAZA, 492f, 484f, "Plaza Lantern"),
        WorldProp("barrel_p1", PropType.BARREL, MapId.ROYAL_PLAZA, 464f, 424f, "Abble Barrel"),
        WorldProp("barrel_p2", PropType.BARREL, MapId.ROYAL_PLAZA, 212f, 146f, "Guild Wine Cask"),
        WorldProp("crate_p1", PropType.ABBLE_CRATE, MapId.ROYAL_PLAZA, 488f, 424f, "Abble Crate"),
        WorldProp("crate_p2", PropType.CRATE, MapId.ROYAL_PLAZA, 772f, 420f, "Apothecary Crate"),
        WorldProp("crate_p3", PropType.ABBLE_CRATE, MapId.ROYAL_PLAZA, 360f, 546f, "Warehouse Abbles"),
        WorldProp("fence_p1", PropType.WOOD_FENCE, MapId.ROYAL_PLAZA, 344f, 588f, "Canal Rail"),
        WorldProp("fence_p2", PropType.WOOD_FENCE, MapId.ROYAL_PLAZA, 728f, 588f, "Canal Rail"),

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
        WorldProp("portal_alley_plaza", PropType.DOOR_PORTAL, MapId.BACK_ALLEY, 864f, 288f, "Return to Royal Plaza", MapId.ROYAL_PLAZA, 76f, 304f),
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
        WorldProp("portal_inn_exit", PropType.DOOR_PORTAL, MapId.CAPITAL_INN, 320f, 464f, "Exit to Royal Plaza", MapId.ROYAL_PLAZA, 544f, 144f),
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
        WorldProp("portal_forest_plaza", PropType.DOOR_PORTAL, MapId.FOREST_PATH, 32f, 192f, "Back to Royal Plaza", MapId.ROYAL_PLAZA, 936f, 304f),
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
