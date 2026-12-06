package com.example.game.graphics

import android.graphics.Bitmap
import com.example.game.model.PropType
import kotlin.math.abs

/**
 * Generates high-resolution 64x64 terrain tiles & props, 128x96 striped market stalls,
 * 192x192 stone plaza fountains, 128x160 lush trees, and 256x224 multi-story fantasy buildings
 * inspired by crisp 16-bit HD RPG pixel art.
 */
object HdPixelTiles {

    private const val INK = 0xFF1A1421.toInt()

    fun renderTile64(tileId: String, animFrame: Int, variant: Int): Bitmap {
        val pb = PixelBuffer(64, 64)
        when (tileId) {
            "grass" -> drawGrass64(pb, variant)
            "flowers" -> drawFlowers64(pb, animFrame, variant)
            "cobble" -> drawCobble64(pb, variant)
            "plaza_gold" -> drawPlazaGold64(pb, variant)
            "dirt" -> drawDirt64(pb, variant)
            "wood_floor" -> drawWoodFloor64(pb)
            "cellar_stone" -> drawCellarStone64(pb, variant)
            "water" -> drawWater64(pb, animFrame)
            "bridge" -> drawBridge64(pb)
            "stone_stairs" -> drawStoneStairs64(pb, variant)
            "canal_wall" -> drawCanalWall64(pb, variant)
            "royal_carpet" -> drawRoyalCarpet64(pb, variant)
            "wall_brick" -> drawWallBrick64(pb)
            "wall_timber" -> drawWallTimber64(pb)
            "roof_red" -> drawRoof64(pb, isRed = true)
            "roof_blue" -> drawRoof64(pb, isRed = false)
            "hedge" -> drawHedge64(pb)
            "tree" -> {
                drawGrass64(pb, variant)
                drawTreeCanopy64(pb)
            }
            "fountain" -> drawPlazaGold64(pb, variant)
            "konbini_floor" -> drawKonbiniFloor64(pb, variant)
            "konbini_wall" -> drawKonbiniWall64(pb, variant)
            "konbini_window" -> drawKonbiniWindow64(pb, variant)
            "konbini_sidewalk" -> drawKonbiniSidewalk64(pb, variant)
            "asphalt" -> drawAsphalt64(pb, variant)
            else -> drawCobble64(pb, variant)
        }
        return pb.toBitmap()
    }

    private fun drawGrass64(pb: PixelBuffer, variant: Int) {
        pb.rectDither(0, 0, 64, 64, 0xFF3E7843.toInt(), 0xFF47864A.toInt(), density = 1)
        val tufts = listOf(8 to 10, 28 to 18, 46 to 8, 16 to 40, 38 to 46, 54 to 34, 24 to 56)
        tufts.forEachIndexed { idx, (tx, ty) ->
            val ox = (tx + variant * 5) % 58
            val oy = (ty + idx * 3) % 58
            pb.px(ox, oy + 2, 0xFF28522E.toInt())
            pb.px(ox + 1, oy + 1, 0xFF5FA85E.toInt())
            pb.px(ox + 2, oy, 0xFF7EC973.toInt())
            pb.px(ox + 3, oy + 2, 0xFF28522E.toInt())
            pb.px(ox + 4, oy + 1, 0xFF6BB566.toInt())
        }
    }

    private fun drawFlowers64(pb: PixelBuffer, animFrame: Int, variant: Int) {
        drawGrass64(pb, variant)
        val sway = if (animFrame % 2 == 1) 1 else 0
        val spots = listOf(
            Triple(14, 16, 0xFFFFD166.toInt()),
            Triple(36, 12, 0xFFFF7A9E.toInt()),
            Triple(22, 42, 0xFF9BE3FF.toInt()),
            Triple(48, 38, 0xFFFFD166.toInt()),
            Triple(10, 52, 0xFFFF9EC4.toInt()),
            Triple(50, 54, 0xFFFFFFFF.toInt())
        )
        for ((fx, fy, petal) in spots) {
            pb.rect(fx - 2, fy + 2, 5, 4, 0xFF28522E.toInt())
            pb.rect(fx - 1, fy + 1, 3, 2, 0xFF4F9950.toInt())
            pb.px(fx + sway, fy - 2, petal)
            pb.px(fx - 1 + sway, fy - 1, petal)
            pb.px(fx + 1 + sway, fy - 1, petal)
            pb.px(fx + sway, fy, petal)
            pb.px(fx + sway, fy - 1, 0xFFFFF4B8.toInt())
        }
    }

    private fun drawCobble64(pb: PixelBuffer, variant: Int) {
        pb.rect(0, 0, 64, 64, 0xFF3E3847.toInt())
        val baseStones = listOf(
            intArrayOf(1, 1, 19, 14, 0),
            intArrayOf(21, 1, 22, 15, 1),
            intArrayOf(44, 1, 19, 14, 2),
            intArrayOf(1, 16, 14, 15, 2),
            intArrayOf(16, 17, 23, 14, 0),
            intArrayOf(40, 16, 23, 15, 1),
            intArrayOf(1, 32, 22, 15, 1),
            intArrayOf(24, 32, 19, 15, 2),
            intArrayOf(44, 32, 19, 14, 0),
            intArrayOf(1, 48, 16, 15, 0),
            intArrayOf(18, 48, 25, 15, 1),
            intArrayOf(44, 47, 19, 16, 2)
        )
        val tones = arrayOf(
            intArrayOf(0xFF8C7E77.toInt(), 0xFFB09E8E.toInt(), 0xFF6B605D.toInt(), 0xFF4D444A.toInt()),
            intArrayOf(0xFF7D7480.toInt(), 0xFFA196A3.toInt(), 0xFF5D5663.toInt(), 0xFF443E4B.toInt()),
            intArrayOf(0xFF968576.toInt(), 0xFFBA9E84.toInt(), 0xFF736258.toInt(), 0xFF524441.toInt())
        )
        baseStones.forEachIndexed { idx, s ->
            val pal = tones[(s[4] + variant + idx) % tones.size]
            pb.roundedStone(s[0], s[1], s[2], s[3], pal[0], pal[1], pal[2], pal[3])
            pb.px(s[0] + 4, s[1] + 4, pal[1])
            pb.px(s[0] + s[2] - 5, s[1] + s[3] - 5, pal[2])
        }
        if (variant == 1) {
            pb.rect(14, 30, 4, 3, 0xFF3E6E42.toInt())
            pb.px(15, 30, 0xFF63A864.toInt())
        } else if (variant == 2) {
            pb.rect(42, 14, 3, 3, 0xFF437044.toInt())
        }
    }

    private fun drawPlazaGold64(pb: PixelBuffer, variant: Int) {
        // Warm golden sandstone courtyard flagstones matching the Royal Capital Plaza reference
        pb.rect(0, 0, 64, 64, 0xFF8C7258.toInt())
        val baseA = 0xFFD9BC93.toInt()
        val hiA = 0xFFEDD6B2.toInt()
        val shA = 0xFFB89974.toInt()
        val rimA = 0xFF967A5C.toInt()

        val baseB = 0xFFCFAE84.toInt()
        val hiB = 0xFFE3C69D.toInt()
        val shB = 0xFFAC8B66.toInt()

        if ((variant and 1) == 0) {
            pb.roundedStone(1, 1, 30, 30, baseA, hiA, shA, rimA)
            pb.roundedStone(33, 1, 30, 30, baseB, hiB, shB, rimA)
            pb.roundedStone(1, 33, 30, 30, baseB, hiB, shB, rimA)
            pb.roundedStone(33, 33, 30, 30, baseA, hiA, shA, rimA)
        } else {
            pb.roundedStone(1, 1, 38, 30, baseA, hiA, shA, rimA)
            pb.roundedStone(41, 1, 22, 30, baseB, hiB, shB, rimA)
            pb.roundedStone(1, 33, 22, 30, baseB, hiB, shB, rimA)
            pb.roundedStone(25, 33, 38, 30, baseA, hiA, shA, rimA)
        }
        if (variant == 0) {
            pb.px(12, 11, 0xFFF5E3C3.toInt())
            pb.px(46, 46, 0xFFF5E3C3.toInt())
        } else if (variant == 2) {
            pb.px(18, 44, 0xFFB8946D.toInt())
            pb.px(48, 18, 0xFFB8946D.toInt())
        }
    }

    private fun drawDirt64(pb: PixelBuffer, variant: Int) {
        pb.rectDither(0, 0, 64, 64, 0xFF7D5C40.toInt(), 0xFF8C694A.toInt(), density = 2)
        val pebbles = listOf(10 to 14, 34 to 8, 52 to 24, 18 to 44, 42 to 50)
        pebbles.forEachIndexed { idx, (pxPos, py) ->
            val x = (pxPos + variant * 6) % 56
            pb.roundedStone(x, py, 6, 4, 0xFF9E7B5B.toInt(), 0xFFB8926E.toInt(), 0xFF664831.toInt(), 0xFF4F3523.toInt())
            if (idx % 2 == 0) pb.px(x + 8, py + 6, 0xFF593D28.toInt())
        }
    }

    private fun drawWoodFloor64(pb: PixelBuffer) {
        pb.rect(0, 0, 64, 64, 0xFF4A2E1B.toInt())
        for (row in 0 until 4) {
            val y = row * 16
            pb.rect(0, y + 1, 64, 14, if (row % 2 == 0) 0xFF7D5233.toInt() else 0xFF734A2D.toInt())
            pb.rect(0, y + 1, 64, 2, 0xFF966642.toInt())
            pb.rect(0, y + 13, 64, 2, 0xFF5E3B22.toInt())
            val seamX = if (row % 2 == 0) 28 else 48
            pb.rect(seamX, y, 2, 16, 0xFF3D2414.toInt())
            pb.rect(8, y + 6, 14, 1, 0xFF633E24.toInt())
            pb.rect(36, y + 9, 16, 1, 0xFF633E24.toInt())
            pb.px(seamX - 3, y + 4, 0xFF2B190D.toInt())
            pb.px(seamX + 4, y + 11, 0xFF2B190D.toInt())
        }
    }

    private fun drawCellarStone64(pb: PixelBuffer, variant: Int) {
        pb.rect(0, 0, 64, 64, 0xFF1F1A29.toInt())
        pb.roundedStone(2, 2, 29, 29, 0xFF3A324A.toInt(), 0xFF4D4361.toInt(), 0xFF2B2438.toInt(), 0xFF1C1724.toInt())
        pb.roundedStone(33, 2, 29, 29, 0xFF352D45.toInt(), 0xFF473E59.toInt(), 0xFF272133.toInt(), 0xFF1C1724.toInt())
        pb.roundedStone(2, 33, 29, 29, 0xFF352D45.toInt(), 0xFF473E59.toInt(), 0xFF272133.toInt(), 0xFF1C1724.toInt())
        pb.roundedStone(33, 33, 29, 29, 0xFF3D344F.toInt(), 0xFF524766.toInt(), 0xFF2E273D.toInt(), 0xFF1C1724.toInt())
        if (variant == 1) pb.rect(28, 28, 6, 4, 0xFF314D3A.toInt())
    }

    private fun drawWater64(pb: PixelBuffer, animFrame: Int) {
        // Vivid Lugunica turquoise-sapphire canal water with soft ripples
        pb.rectDither(0, 0, 64, 64, 0xFF287DBB.toInt(), 0xFF338FD0.toInt(), density = 1)
        val shift = animFrame * 8
        for (i in 0..4) {
            val wx = (i * 15 + shift) % 50
            val wy = 7 + i * 11
            pb.rect(wx, wy, 12, 2, 0xFF66C7F5.toInt())
            pb.rect(wx + 2, wy, 5, 1, 0xFFC7F4FF.toInt())
            pb.rect((wx + 24) % 52, wy + 5, 7, 1, 0xFF4CAEE3.toInt())
        }
    }

    private fun drawBridge64(pb: PixelBuffer) {
        // Cut-stone arched Lugunica canal bridge decking
        pb.rect(0, 0, 64, 64, 0xFF917D69.toInt())
        for (row in 0 until 4) {
            val y = row * 16
            val shift = if (row % 2 == 0) 0 else 16
            for (x in -16..64 step 32) {
                pb.roundedStone(
                    x + shift + 1, y + 1, 30, 14,
                    0xFFD4C1A5.toInt(), 0xFFECE0CA.toInt(), 0xFFA8947A.toInt(), 0xFF7D6B58.toInt()
                )
            }
        }
        // Decorative stone edge trims
        pb.rect(0, 0, 64, 3, 0xFFF2E8D5.toInt())
        pb.rect(0, 61, 64, 3, 0xFF8C7A68.toInt())
    }

    private fun drawStoneStairs64(pb: PixelBuffer, variant: Int) {
        // Ascending ceremonial white-tan stone stairs (used for Palace Staircase & South Rampart)
        pb.rect(0, 0, 64, 64, 0xFF7A6857.toInt())
        val treads = 4
        val stepH = 64 / treads
        for (i in 0 until treads) {
            val y = i * stepH
            val treadCol = if ((i + variant) % 2 == 0) 0xFFE2CCA8.toInt() else 0xFFD9C09A.toInt()
            val riserCol = 0xFF9A836C.toInt()
            pb.rect(0, y, 64, 2, 0xFFF7EBD4.toInt())
            pb.rect(0, y + 2, 64, stepH - 6, treadCol)
            pb.rect(0, y + stepH - 4, 64, 4, riserCol)
            // Subtle stone joint seams
            pb.rect(20 + (i % 2) * 14, y + 1, 1, stepH - 4, 0xFFA68F75.toInt())
            pb.rect(48 - (i % 2) * 10, y + 1, 1, stepH - 4, 0xFFA68F75.toInt())
        }
    }

    private fun drawCanalWall64(pb: PixelBuffer, variant: Int) {
        // Carved limestone canal seawall & garden terrace retaining wall
        pb.rect(0, 0, 64, 64, 0xFF565E6E.toInt())
        // Bright pale-stone coping ledge along top
        pb.roundedStone(1, 2, 30, 18, 0xFFC8CDD6.toInt(), 0xFFE6EAF0.toInt(), 0xFF969EAB.toInt(), 0xFF424854.toInt())
        pb.roundedStone(33, 2, 30, 18, 0xFFBEC4CF.toInt(), 0xFFDFE4EB.toInt(), 0xFF8D95A3.toInt(), 0xFF424854.toInt())
        // Ashlar masonry wall face
        for (row in 0 until 2) {
            val y = 21 + row * 21
            val off = if ((row + variant) % 2 == 0) 0 else 16
            for (x in -16..64 step 32) {
                pb.roundedStone(
                    x + off, y, 31, 19,
                    0xFF7D8596.toInt(), 0xFFA2AAB8.toInt(), 0xFF586070.toInt(), 0xFF3A404D.toInt()
                )
            }
        }
    }

    private fun drawRoyalCarpet64(pb: PixelBuffer, variant: Int) {
        // Golden royal processional runner over sandstone plaza with ornate gold-and-navy edge trim
        drawPlazaGold64(pb, variant)
        pb.rect(4, 0, 56, 64, 0xFF8F6B28.toInt())
        pb.rect(6, 0, 52, 64, 0xFFE3B84B.toInt())
        pb.rect(10, 0, 44, 64, 0xFFF2CC63.toInt())
        pb.rectDither(12, 0, 40, 64, 0xFFF2CC63.toInt(), 0xFFE6BD53.toInt(), density = 1)
        // Subtle woven diamond emblem every tile
        val cy = 32
        val cx = 32
        for (d in -5..5) {
            val w = 5 - abs(d)
            for (x in -w..w) {
                val col = if (abs(x) == w || abs(d) == 5) 0xFFB88628.toInt() else 0xFFFFE596.toInt()
                pb.px(cx + x, cy + d, col)
            }
        }
        // Subtle side trim bands
        pb.rect(7, 0, 2, 64, 0xFF284785.toInt())
        pb.rect(55, 0, 2, 64, 0xFF284785.toInt())
    }

    private fun drawWallBrick64(pb: PixelBuffer) {
        pb.rect(0, 0, 64, 64, 0xFF2B2638.toInt())
        for (row in 0 until 4) {
            val y = row * 16
            val offset = if (row % 2 == 0) 0 else 16
            for (x in -16..64 step 32) {
                pb.roundedStone(x + offset, y + 1, 30, 14, 0xFF564E6B.toInt(), 0xFF71678A.toInt(), 0xFF413B52.toInt(), 0xFF262130.toInt())
            }
        }
        pb.rect(0, 58, 64, 6, 0xFF1E1A29.toInt())
    }

    private fun drawWallTimber64(pb: PixelBuffer) {
        pb.rect(0, 0, 64, 64, 0xFFE6D5B8.toInt())
        pb.rectDither(4, 4, 56, 54, 0xFFE6D5B8.toInt(), 0xFFD9C39E.toInt(), density = 1)
        pb.rect(0, 0, 64, 6, 0xFF543520.toInt())
        pb.rect(0, 54, 64, 10, 0xFF472C19.toInt())
        pb.rect(0, 0, 6, 64, 0xFF543520.toInt())
        pb.rect(58, 0, 6, 64, 0xFF543520.toInt())
        pb.rect(18, 12, 28, 28, 0xFF382214.toInt())
        pb.rect(20, 14, 24, 24, 0xFFFFB74D.toInt())
        pb.rect(22, 16, 9, 9, 0xFFFFE58F.toInt())
        pb.rect(33, 16, 9, 9, 0xFFFFE58F.toInt())
        pb.rect(31, 14, 2, 24, 0xFF4A2D1A.toInt())
        pb.rect(20, 25, 24, 2, 0xFF4A2D1A.toInt())
        pb.rect(16, 40, 32, 8, 0xFF6B4226.toInt())
        pb.leafCluster(24f, 38f, 6f, 0xFF1F4D26.toInt(), 0xFF33753B.toInt(), 0xFF53A354.toInt(), 0xFFFF7597.toInt())
        pb.leafCluster(40f, 38f, 6f, 0xFF1F4D26.toInt(), 0xFF33753B.toInt(), 0xFF53A354.toInt(), 0xFFFFD166.toInt())
    }

    private fun drawRoof64(pb: PixelBuffer, isRed: Boolean) {
        val dark = if (isRed) 0xFF632127.toInt() else 0xFF23324D.toInt()
        val mid = if (isRed) 0xFF9E3B40.toInt() else 0xFF3A527A.toInt()
        val hi = if (isRed) 0xFFC75856.toInt() else 0xFF5876A8.toInt()
        val rim = if (isRed) 0xFF451418.toInt() else 0xFF161F30.toInt()
        pb.rect(0, 0, 64, 64, rim)
        for (row in 0 until 4) {
            val y = row * 16
            val shift = if (row % 2 == 0) 0 else 8
            for (x in -8..64 step 16) {
                pb.roundedStone(x + shift, y + 1, 15, 14, mid, hi, dark, rim)
            }
        }
    }

    private fun drawHedge64(pb: PixelBuffer) {
        drawGrass64(pb, 0)
        pb.rect(4, 52, 56, 8, 0x660B170D)
        pb.leafCluster(18f, 30f, 16f, 0xFF1A3D21.toInt(), 0xFF2C6634.toInt(), 0xFF48944B.toInt(), 0xFF70BF69.toInt())
        pb.leafCluster(46f, 30f, 16f, 0xFF1A3D21.toInt(), 0xFF2C6634.toInt(), 0xFF48944B.toInt(), 0xFF70BF69.toInt())
        pb.leafCluster(32f, 24f, 18f, 0xFF1A3D21.toInt(), 0xFF2C6634.toInt(), 0xFF48944B.toInt(), 0xFF70BF69.toInt())
    }

    private fun drawTreeCanopy64(pb: PixelBuffer) {
        pb.ellipse(32f, 56f, 22f, 7f, 0x660B170D)
        pb.rect(26, 38, 12, 18, 0xFF4D2E1B.toInt())
        pb.rect(28, 39, 5, 16, 0xFF70462B.toInt())
        pb.leafCluster(20f, 30f, 16f, 0xFF16381C.toInt(), 0xFF295E31.toInt(), 0xFF468C49.toInt(), 0xFF71BA68.toInt())
        pb.leafCluster(44f, 30f, 16f, 0xFF16381C.toInt(), 0xFF295E31.toInt(), 0xFF468C49.toInt(), 0xFF71BA68.toInt())
        pb.leafCluster(32f, 20f, 20f, 0xFF16381C.toInt(), 0xFF295E31.toInt(), 0xFF468C49.toInt(), 0xFF71BA68.toInt())
    }

    fun renderPropBitmap(type: PropType, opened: Boolean, animFrame: Int, variant: Int = 0): Bitmap {
        return when (type) {
            PropType.FOUNTAIN_PLAZA -> renderFountain192(animFrame)
            PropType.BUILDING_RED_INN -> renderBuilding256x224(style = 0)
            PropType.BUILDING_BLUE_SHOP -> renderBuilding256x224(style = 1)
            PropType.BUILDING_MANOR -> renderBuilding256x224(style = 2)
            PropType.TREE_LUSH -> renderTree128x160()
            PropType.STALL_ABBLE, PropType.STALL_POTION, PropType.SHOP_STALL -> renderStall128x96(type == PropType.STALL_ABBLE, animFrame)
            PropType.POTTED_PLANT -> renderPottedPlant64()
            PropType.LANTERN -> renderLantern64(animFrame)
            PropType.WOOD_BENCH -> renderBench64()
            PropType.BARREL -> renderBarrel64()
            PropType.CRATE, PropType.ABBLE_CRATE -> renderCrate64(type == PropType.ABBLE_CRATE)
            PropType.CHEST -> renderChest64(opened)
            PropType.SAVE_CRYSTAL -> renderSaveCrystal64(animFrame)
            PropType.CAMPFIRE, PropType.TORCH -> renderFire64(animFrame)
            PropType.NOTICE_BOARD, PropType.SIGNPOST -> renderSignpost64(type == PropType.NOTICE_BOARD)
            PropType.GARDEN_FLOWER -> renderGardenFlower64()
            PropType.WOOD_TABLE -> renderWoodTable64()
            PropType.BOOKSHELF, PropType.INN_COUNTER -> renderBookshelf64()
            PropType.RUG_CARPET -> renderRugCarpet64()
            PropType.BUSH_CLUSTER -> renderBushCluster64()
            PropType.ROCK_MOSS -> renderRockMoss64()
            PropType.WOOD_FENCE -> renderWoodFence64()
            PropType.CLOTHESLINE -> renderClothesline64()
            PropType.MUSHROOM_LOG -> renderMushroomLog64()
            PropType.KONBINI_SHELF -> renderKonbiniShelf64(variant)
            PropType.KONBINI_FRIDGE -> renderKonbiniFridge96x72(animFrame)
            PropType.KONBINI_COUNTER -> renderKonbiniCounter128x64()
            PropType.KONBINI_BAG -> renderKonbiniBag64()
            PropType.KONBINI_SLIDING_DOOR -> renderKonbiniSlidingDoor128x72(opened)
            PropType.KONBINI_WINDOW_WALL -> renderKonbiniWindowWall128x64(variant)
            PropType.KONBINI_BACK_SHELF -> renderKonbiniBackShelf96x64()
            PropType.KONBINI_FREEZER -> renderKonbiniFreezer64(animFrame)
            PropType.KONBINI_MAGAZINE_RACK -> renderKonbiniMagazineRack64(variant)
            PropType.KONBINI_COFFEE_TRASH -> renderKonbiniCoffeeTrash96x64()
            PropType.KONBINI_EAT_IN -> renderKonbiniEatIn80x64()
            PropType.KONBINI_SIGN_BOARD -> renderKonbiniSignBoard48x56()
            PropType.INSIGNIA_RELIC -> renderInsigniaRelic64(animFrame)
            else -> PixelBuffer(64, 64).toBitmap()
        }
    }

    private fun renderFountain192(animFrame: Int): Bitmap {
        val pb = PixelBuffer(192, 192)
        val cx = 96f
        val cy = 114f
        // Grand stone octagonal stepped plaza apron + radial shadow
        pb.ellipse(cx, cy + 12f, 84f, 52f, 0x550D0914)
        pb.ellipseShaded(cx, cy + 2f, 78f, 48f, 0xFF8C8089.toInt(), 0xFFB8ACA9.toInt(), 0xFF5D5461.toInt(), INK)
        pb.ellipseShaded(cx, cy - 3f, 68f, 41f, 0xFF9E929B.toInt(), 0xFFCFC3C0.toInt(), 0xFF69606E.toInt(), INK)

        // Sparkling sapphire-turquoise water basin
        pb.ellipse(cx, cy - 3f, 58f, 34f, 0xFF1B5382.toInt())
        pb.ellipseShaded(cx, cy - 2f, 54f, 30f, 0xFF2D85BF.toInt(), 0xFF5EC2F0.toInt(), 0xFF194B78.toInt())
        val shift = animFrame % 4
        pb.ellipse(cx, cy - 2f, 36f + shift * 2.5f, 18f + shift * 1.2f, 0x66A8EEFF)
        pb.ellipse(cx, cy - 2f, 22f + shift * 1.5f, 11f + shift * 0.6f, 0x88E0FAFF.toInt())

        // Corner ornamental stone pillars & golden lanterns (matching reference plaza)
        for ((pxPos, pyPos) in listOf(38 to 132, 154 to 132, 42 to 86, 150 to 86)) {
            pb.roundedStone(pxPos - 7, pyPos - 14, 14, 20, 0xFF8C808A.toInt(), 0xFFBFB3B0.toInt(), 0xFF5C5260.toInt(), INK)
            pb.ellipseShaded(pxPos.toFloat(), (pyPos - 16).toFloat(), 5f, 5f, 0xFFFFCA58.toInt(), 0xFFFFF4B8.toInt(), 0xFFD97E26.toInt(), INK)
        }

        // Tiered carved stone pedestal + middle basin + golden flame finial
        pb.ellipseShaded(cx, cy - 10f, 22f, 13f, 0xFF9E929B.toInt(), 0xFFD6CAC6.toInt(), 0xFF69606E.toInt(), INK)
        pb.rect(85, 68, 22, 34, 0xFF8C808A.toInt())
        pb.rect(88, 68, 7, 32, 0xFFC8BCB9.toInt())
        pb.rect(100, 68, 6, 34, 0xFF5E5563.toInt())
        pb.ellipseShaded(cx, 67f, 28f, 14f, 0xFF9E929B.toInt(), 0xFFE0D4CE.toInt(), 0xFF69606E.toInt(), INK)
        pb.ellipse(cx, 66f, 22f, 9f, 0xFF42A8DB.toInt())
        pb.rect(90, 40, 12, 26, 0xFFB0A3AD.toInt())
        pb.rect(92, 40, 4, 25, 0xFFE6DAD4.toInt())
        pb.ellipseShaded(cx, 31f, 7f, 11f, 0xFFE9C46A.toInt(), 0xFFFFF3B0.toInt(), 0xFFB87F24.toInt(), INK)

        // Multi-arc water spouts
        for (side in listOf(-1, 1)) {
            for (step in 0..10) {
                val wx = 96 + side * (10 + step * 2)
                val wy = 66 + (step * step) / 3 + (animFrame % 2) * 2
                pb.px(wx, wy, 0xFF9EEBFF.toInt())
                pb.px(wx, wy + 1, 0xFFFFFFFF.toInt())
                pb.px(wx + side, wy + 2, 0xFF66C9F2.toInt())
            }
        }
        return pb.toBitmap()
    }

    /**
     * style: 0 = Red Terracotta Inn, 1 = Slate-Blue Guild/Shop (with striped side awning), 2 = Grand Roswaal Manor
     */
    private fun renderBuilding256x224(style: Int): Bitmap {
        val pb = PixelBuffer(256, 224)
        // Soft plaza shadow beneath base
        pb.rect(14, 196, 228, 22, 0x660B0812)

        // Stepped carved limestone foundation plinth & paved doorstep
        pb.roundedStone(18, 178, 220, 26, 0xFF665D73.toInt(), 0xFF8C8299.toInt(), 0xFF4A4257.toInt(), INK)
        pb.roundedStone(104, 194, 48, 12, 0xFF968A96.toInt(), 0xFFC7BBB8.toInt(), 0xFF6B606E.toInt(), INK)

        // Two-story European timber-framed facade
        val plasterBase = if (style == 2) 0xFFEEE4D3.toInt() else 0xFFE6D5B8.toInt()
        val plasterSh = if (style == 2) 0xFFD9CBB2.toInt() else 0xFFD4BE96.toInt()
        pb.rect(22, 100, 212, 82, plasterBase)
        pb.rectDither(24, 102, 208, 78, plasterBase, plasterSh, 1)

        // Horizontal & vertical dark oak timber framing + diagonal cross beams
        val beam = 0xFF4D2F1C.toInt()
        val beamHi = 0xFF784E32.toInt()
        pb.rect(20, 98, 216, 8, beam)
        pb.rect(20, 136, 216, 5, beam)
        pb.rect(20, 176, 216, 6, beam)
        for (bx in listOf(22, 78, 172, 226)) {
            pb.rect(bx, 100, 8, 78, beam)
            pb.rect(bx + 2, 100, 2, 78, beamHi)
        }
        // Diagonal timber bracing in upper frieze bays
        pb.line(29, 106, 77, 135, beam)
        pb.line(77, 106, 29, 135, beam)
        pb.line(179, 106, 225, 135, beam)
        pb.line(225, 106, 179, 135, beam)

        // Stone-arched oak entrance door (or grand manor double doors)
        pb.roundedStone(102, 122, 52, 58, 0xFF5A5166.toInt(), 0xFF847A91.toInt(), 0xFF3E3747.toInt(), INK)
        pb.ellipseShaded(128f, 128f, 22f, 15f, 0xFF6B3E22.toInt(), 0xFF8F5734.toInt(), 0xFF472814.toInt(), INK)
        pb.rect(108, 128, 40, 51, 0xFF6B3E22.toInt())
        for (pxPos in 114..142 step 6) pb.rect(pxPos, 128, 1, 51, 0xFF422411.toInt())
        if (style == 2) pb.rect(127, 126, 2, 53, 0xFF2B170A.toInt())
        pb.rect(140, 152, 4, 5, 0xFFE9C46A.toInt())

        // Wrought-iron hanging lantern & signboard beside the door
        pb.rect(154, 132, 9, 2, 0xFF2A2636.toInt())
        pb.ellipse(161f, 138f, 5f, 6f, 0xFFFFC857.toInt())
        pb.ellipse(161f, 138f, 2.5f, 3.5f, 0xFFFFF6CC.toInt())
        if (style == 0 || style == 1) {
            pb.rect(86, 128, 14, 2, 0xFF2A2636.toInt())
            pb.roundedStone(86, 130, 14, 12, if (style == 0) 0xFFB83B3B.toInt() else 0xFF2C5B8E.toInt(), 0xFFE9C46A.toInt(), 0xFF3A2418.toInt(), INK)
        }

        // Warm glowing leaded-glass ground-floor & upper-bay windows + flower boxes
        for (wx in listOf(36, 186)) {
            pb.rect(wx, 142, 34, 26, 0xFF362113.toInt())
            pb.rect(wx + 2, 144, 30, 22, 0xFFFFB347.toInt())
            pb.rect(wx + 4, 146, 12, 8, 0xFFFFE58F.toInt())
            pb.rect(wx + 18, 146, 12, 8, 0xFFFFE58F.toInt())
            pb.rect(wx + 16, 144, 2, 22, 0xFF472B17.toInt())
            pb.rect(wx + 2, 154, 30, 2, 0xFF472B17.toInt())
            // Window flower sill box
            pb.roundedStone(wx - 2, 168, 38, 8, 0xFF7D4E2B.toInt(), 0xFFA66C41.toInt(), 0xFF523118.toInt(), INK)
            pb.leafCluster((wx + 8).toFloat(), 166f, 6f, 0xFF1A4221.toInt(), 0xFF2E6B35.toInt(), 0xFF4E9E52.toInt(), 0xFFFF7A9E.toInt())
            pb.leafCluster((wx + 24).toFloat(), 166f, 6f, 0xFF1A4221.toInt(), 0xFF2E6B35.toInt(), 0xFF4E9E52.toInt(), 0xFFFFD166.toInt())
        }

        // Optional striped merchant shop awning on Blue Guild Shop
        if (style == 1) {
            for (y in 136..152) {
                val inset = ((152 - y) / 3)
                for (x in (28 + inset)..(82 - inset)) {
                    val col = if (((x - 28) / 8) % 2 == 0) 0xFF29568A.toInt() else 0xFFF7EEDB.toInt()
                    pb.px(x, y, if (y == 152 || y == 136) INK else col)
                }
            }
        }

        // Pitched Shingled Roof (Terracotta Red / Slate Blue / Royal Manor Blue-Gold)
        val rDark = when (style) {
            2 -> 0xFF23395D.toInt()
            0 -> 0xFF6B2127.toInt()
            else -> 0xFF243652.toInt()
        }
        val rMid = when (style) {
            2 -> 0xFF3D6191.toInt()
            0 -> 0xFFA63E42.toInt()
            else -> 0xFF3A5780.toInt()
        }
        val rHi = when (style) {
            2 -> 0xFF6390C7.toInt()
            0 -> 0xFFD4605B.toInt()
            else -> 0xFF5B7FB0.toInt()
        }

        // Tall carved stone chimney with cap
        pb.roundedStone(188, 12, 22, 54, 0xFF70667D.toInt(), 0xFF968BA3.toInt(), 0xFF4F4659.toInt(), INK)
        pb.roundedStone(184, 9, 30, 8, 0xFF8C8099.toInt(), 0xFFB5A9BF.toInt(), 0xFF5D5369.toInt(), INK)

        for (y in 22..102) {
            val t = (y - 22) / 80f
            val inset = ((1f - t) * 38).toInt()
            val x0 = 10 + inset
            val x1 = 246 - inset
            for (x in x0 until x1) {
                val shingle = ((y / 8) % 2) * 6
                val isTileEdge = (y % 8 == 0) || ((x + shingle) % 12 == 0)
                val sun = (x - x0) < (x1 - x0) * 0.44f
                val col = when {
                    x == x0 || x == x1 - 1 || y == 22 || y == 102 -> INK
                    y <= 26 -> if (style == 2) 0xFFE9C46A.toInt() else rHi
                    isTileEdge -> rDark
                    sun -> rHi
                    else -> rMid
                }
                pb.px(x, y, col)
            }
        }

        // Grand Center Gable Dormer with twin leaded-glass attic windows & crest
        for (dy in 0..48) {
            val halfW = (dy * 0.74f).toInt().coerceAtLeast(1)
            for (x in (128 - halfW)..(128 + halfW)) {
                val isBorder = x <= 128 - halfW + 2 || x >= 128 + halfW - 2 || dy >= 46
                pb.px(x, 12 + dy, if (isBorder) 0xFF472A17.toInt() else plasterBase)
            }
        }
        pb.ellipseShaded(128f, 40f, 11f, 11f, 0xFFFFB74D.toInt(), 0xFFFFE58F.toInt(), 0xFFD9822B.toInt(), 0xFF472A17.toInt())
        if (style == 2) {
            pb.ellipseShaded(128f, 14f, 6f, 6f, 0xFFE9C46A.toInt(), 0xFFFFF4B8.toInt(), 0xFFA87724.toInt(), INK)
        }
        return pb.toBitmap()
    }

    private fun renderTree128x160(): Bitmap {
        val pb = PixelBuffer(128, 160)
        pb.ellipse(64f, 142f, 44f, 13f, 0x660B170D)
        pb.rect(52, 92, 24, 52, 0xFF4F2F1B.toInt())
        pb.rect(55, 92, 9, 50, 0xFF784B2E.toInt())
        pb.rect(68, 94, 6, 48, 0xFF331D10.toInt())
        pb.rect(45, 132, 12, 12, 0xFF4F2F1B.toInt())
        pb.rect(71, 133, 12, 11, 0xFF3B2213.toInt())
        pb.leafCluster(34f, 76f, 28f, 0xFF15361B.toInt(), 0xFF285C30.toInt(), 0xFF448A47.toInt(), 0xFF70BA66.toInt())
        pb.leafCluster(92f, 76f, 28f, 0xFF15361B.toInt(), 0xFF285C30.toInt(), 0xFF448A47.toInt(), 0xFF70BA66.toInt())
        pb.leafCluster(46f, 50f, 30f, 0xFF15361B.toInt(), 0xFF285C30.toInt(), 0xFF448A47.toInt(), 0xFF70BA66.toInt())
        pb.leafCluster(82f, 52f, 28f, 0xFF15361B.toInt(), 0xFF285C30.toInt(), 0xFF448A47.toInt(), 0xFF70BA66.toInt())
        pb.leafCluster(64f, 32f, 30f, 0xFF15361B.toInt(), 0xFF285C30.toInt(), 0xFF448A47.toInt(), 0xFF8AD17B.toInt())
        return pb.toBitmap()
    }

    private fun renderStall128x96(isAbble: Boolean, animFrame: Int): Bitmap {
        val pb = PixelBuffer(128, 96)
        pb.rect(10, 80, 108, 12, 0x5508060E)
        // Timber posts & carved plank counter
        pb.rect(14, 30, 8, 56, 0xFF4D2F1C.toInt())
        pb.rect(106, 30, 8, 56, 0xFF4D2F1C.toInt())
        pb.roundedStone(16, 54, 96, 32, 0xFF7D4E2B.toInt(), 0xFFA66C41.toInt(), 0xFF57351B.toInt(), INK)
        pb.rect(18, 58, 92, 4, 0xFF54331A.toInt())

        // Side wooden fruit crate / apothecary barrel
        pb.roundedStone(4, 62, 18, 22, 0xFF8F5D36.toInt(), 0xFFB87C4D.toInt(), 0xFF5E391F.toInt(), INK)

        // Crisp pyramid of red Lugunica Abbles OR glowing potion bottles + herb jars
        if (isAbble) {
            for (bx in listOf(28, 46, 64, 82, 98)) {
                pb.ellipseShaded(bx.toFloat(), 51f, 6.5f, 5.5f, 0xFFD93848.toInt(), 0xFFFF808C.toInt(), 0xFF941D29.toInt(), INK)
                pb.px(bx, 45, 0xFF4FB057.toInt())
                pb.px(bx + 1, 44, 0xFF82E882.toInt())
            }
            for (bx in listOf(37, 55, 73, 90)) {
                pb.ellipseShaded(bx.toFloat(), 44f, 5.5f, 5f, 0xFFE63946.toInt(), 0xFFFF949E.toInt(), 0xFFA1222E.toInt(), INK)
            }
        } else {
            val cols = listOf(0xFF4CC9F0.toInt(), 0xFFF72585.toInt(), 0xFF4AD66D.toInt(), 0xFFA855F7.toInt(), 0xFFFFBE0B.toInt())
            cols.forEachIndexed { idx, col ->
                val fx = 28 + idx * 18
                pb.ellipseShaded(fx.toFloat(), 49f, 6f, 7f, col, 0xFFFFFFFF.toInt(), 0xFF231B36.toInt(), INK)
                pb.rect(fx - 2, 39, 4, 4, 0xFFD9B277.toInt())
            }
        }

        // Hanging warm stall lantern under awning
        val glow = if (animFrame % 2 == 0) 0xFFFFCA58.toInt() else 0xFFFFAE42.toInt()
        pb.ellipseShaded(102f, 40f, 5f, 5f, glow, 0xFFFFF4B8.toInt(), 0xFFD97E26.toInt(), INK)

        // Scalloped Striped Canvas Awning (Red/Cream or Royal Blue/Cream)
        val stripeA = if (isAbble) 0xFFB8323B.toInt() else 0xFF29568A.toInt()
        val stripeADark = if (isAbble) 0xFF852028.toInt() else 0xFF1B3A61.toInt()
        val stripeB = 0xFFF7EEDB.toInt()
        val stripeBDark = 0xFFD1C3A9.toInt()
        for (y in 8..37) {
            val t = (y - 8) / 29f
            val inset = ((1f - t) * 6).toInt()
            for (x in (6 + inset) until (122 - inset)) {
                val stripeIdx = (x - 6) / 14
                val isA = stripeIdx % 2 == 0
                val col = when {
                    y == 8 || y == 37 || x == 6 + inset || x == 121 - inset -> INK
                    y > 31 -> if (isA) stripeADark else stripeBDark
                    else -> if (isA) stripeA else stripeB
                }
                pb.px(x, y, col)
            }
        }
        return pb.toBitmap()
    }

    private fun renderPottedPlant64(): Bitmap {
        val pb = PixelBuffer(64, 64)
        pb.ellipse(32f, 54f, 15f, 5f, 0x5508060E)
        pb.roundedStone(19, 34, 26, 20, 0xFFB35A39.toInt(), 0xFFD97852.toInt(), 0xFF7D3B22.toInt(), INK)
        pb.roundedStone(16, 31, 32, 6, 0xFFC76844.toInt(), 0xFFE88A64.toInt(), 0xFF8C4328.toInt(), INK)
        pb.leafCluster(24f, 24f, 11f, 0xFF194020.toInt(), 0xFF2E6E36.toInt(), 0xFF4CA152.toInt(), 0xFF7AD177.toInt())
        pb.leafCluster(40f, 24f, 11f, 0xFF194020.toInt(), 0xFF2E6E36.toInt(), 0xFF4CA152.toInt(), 0xFF7AD177.toInt())
        pb.leafCluster(32f, 16f, 12f, 0xFF194020.toInt(), 0xFF2E6E36.toInt(), 0xFF4CA152.toInt(), 0xFFFFD166.toInt())
        return pb.toBitmap()
    }

    private fun renderLantern64(animFrame: Int): Bitmap {
        val pb = PixelBuffer(64, 64)
        pb.ellipse(32f, 56f, 11f, 4f, 0x5508060E)
        pb.rect(29, 22, 6, 34, 0xFF2A2636.toInt())
        pb.roundedStone(23, 50, 18, 6, 0xFF3E384F.toInt(), 0xFF5A5270.toInt(), 0xFF252030.toInt(), INK)
        pb.roundedStone(23, 10, 18, 5, 0xFF2A2636.toInt(), 0xFF464059.toInt(), 0xFF1B1824.toInt(), INK)
        pb.ellipseShaded(
            32f, 20f, 8f, 8f,
            if (animFrame % 2 == 0) 0xFFFFCA58.toInt() else 0xFFFFB242.toInt(),
            0xFFFFF4B8.toInt(), 0xFFD97E26.toInt(), INK
        )
        return pb.toBitmap()
    }

    private fun renderBench64(): Bitmap {
        val pb = PixelBuffer(64, 64)
        pb.ellipse(32f, 51f, 24f, 6f, 0x5508060E)
        pb.roundedStone(8, 22, 48, 12, 0xFF7D4D2B.toInt(), 0xFFA66C41.toInt(), 0xFF543219.toInt(), INK)
        pb.roundedStone(8, 34, 48, 11, 0xFF8C5832.toInt(), 0xFFB5784A.toInt(), 0xFF5E381D.toInt(), INK)
        pb.rect(12, 45, 5, 8, 0xFF382111.toInt())
        pb.rect(47, 45, 5, 8, 0xFF382111.toInt())
        return pb.toBitmap()
    }

    private fun renderBarrel64(): Bitmap {
        val pb = PixelBuffer(64, 64)
        pb.ellipse(32f, 53f, 16f, 5f, 0x5508060E)
        pb.roundedStone(17, 17, 30, 36, 0xFF82502E.toInt(), 0xFFAB6E44.toInt(), 0xFF57331B.toInt(), INK)
        pb.ellipseShaded(32f, 18f, 14f, 5f, 0xFF9E643B.toInt(), 0xFFC28255.toInt(), 0xFF6B4124.toInt(), INK)
        pb.rect(17, 28, 30, 4, 0xFF474A59.toInt())
        pb.rect(17, 41, 30, 4, 0xFF474A59.toInt())
        return pb.toBitmap()
    }

    private fun renderCrate64(isAbbleCrate: Boolean): Bitmap {
        val pb = PixelBuffer(64, 64)
        pb.ellipse(32f, 53f, 17f, 5f, 0x5508060E)
        pb.roundedStone(15, 20, 34, 33, 0xFF8F5D36.toInt(), 0xFFB87C4D.toInt(), 0xFF633E21.toInt(), INK)
        pb.line(18, 23, 46, 50, 0xFF54331A.toInt())
        pb.line(46, 23, 18, 50, 0xFF54331A.toInt())
        if (isAbbleCrate) {
            pb.ellipseShaded(26f, 18f, 5f, 5f, 0xFFE63946.toInt(), 0xFFFF8590.toInt(), 0xFF941D29.toInt(), INK)
            pb.ellipseShaded(38f, 18f, 5f, 5f, 0xFFE63946.toInt(), 0xFFFF8590.toInt(), 0xFF941D29.toInt(), INK)
        }
        return pb.toBitmap()
    }

    private fun renderChest64(opened: Boolean): Bitmap {
        val pb = PixelBuffer(64, 64)
        pb.ellipse(32f, 52f, 18f, 5f, 0x5508060E)
        pb.roundedStone(13, 20, 38, 32, if (opened) 0xFF574436.toInt() else 0xFF945D30.toInt(), 0xFFBD7C46.toInt(), 0xFF543218.toInt(), INK)
        pb.rect(14, 32, 36, 5, 0xFFE9C46A.toInt())
        if (!opened) pb.roundedStone(28, 29, 8, 9, 0xFFFFE066.toInt(), 0xFFFFFFFF.toInt(), 0xFFB88624.toInt(), INK)
        return pb.toBitmap()
    }

    private fun renderSaveCrystal64(animFrame: Int): Bitmap {
        val pb = PixelBuffer(64, 64)
        val bob = if (animFrame % 2 == 1) -3 else 0
        pb.ellipse(32f, 53f, 15f, 5f, 0x664CC9F0)
        for (dy in -19..19) {
            val hw = (12 - abs(dy) * 0.6f).toInt().coerceAtLeast(1)
            for (x in (32 - hw)..(32 + hw)) {
                val isRim = x == 32 - hw || x == 32 + hw
                val col = when {
                    isRim -> INK
                    x < 32 -> 0xFFA6F2FF.toInt()
                    else -> 0xFF42B4E6.toInt()
                }
                pb.px(x, 31 + bob + dy, col)
            }
        }
        return pb.toBitmap()
    }

    private fun renderFire64(animFrame: Int): Bitmap {
        val pb = PixelBuffer(64, 64)
        pb.ellipse(32f, 52f, 18f, 6f, 0x55120A08)
        pb.roundedStone(17, 40, 30, 10, 0xFF593822.toInt(), 0xFF7D5031.toInt(), 0xFF3B2314.toInt(), INK)
        val sway = if (animFrame % 2 == 0) -2 else 2
        pb.ellipseShaded(32f, 33f, 12f, 14f, 0xFFFF6B35.toInt(), 0xFFFFB74D.toInt(), 0xFFC93B1D.toInt())
        pb.ellipse(32f + sway, 35f, 7f, 9f, 0xFFFFE066.toInt())
        pb.ellipse(32f, 38f, 3.5f, 5f, 0xFFFFFFFF.toInt())
        return pb.toBitmap()
    }

    private fun renderSignpost64(isBoard: Boolean): Bitmap {
        val pb = PixelBuffer(64, 64)
        pb.ellipse(32f, 54f, 15f, 5f, 0x5508060E)
        pb.rect(29, 34, 6, 20, 0xFF4D2F1C.toInt())
        if (isBoard) {
            pb.roundedStone(13, 13, 38, 26, 0xFF6B4226.toInt(), 0xFF8F5B36.toInt(), 0xFF472A17.toInt(), INK)
            pb.rect(17, 17, 30, 18, 0xFFE8D8B9.toInt())
            pb.rect(20, 21, 18, 3, 0xFF8C3B3E.toInt())
            pb.rect(20, 27, 24, 2, 0xFF5C4B3B.toInt())
        } else {
            pb.roundedStone(15, 17, 34, 16, 0xFF7D4E2B.toInt(), 0xFFA66C41.toInt(), 0xFF4F2F19.toInt(), INK)
            pb.rect(19, 24, 24, 3, 0xFFE8D8B9.toInt())
        }
        return pb.toBitmap()
    }

    private fun renderGardenFlower64(): Bitmap {
        val pb = PixelBuffer(64, 64)
        pb.ellipse(32f, 48f, 24f, 10f, 0x440D1F10)
        // Low stone planter rim & rich dark soil
        pb.roundedStone(8, 36, 48, 16, 0xFF7D747E.toInt(), 0xFFA89EA6.toInt(), 0xFF524A57.toInt(), INK)
        pb.ellipse(32f, 38f, 20f, 6f, 0xFF472F1F.toInt())
        // Layered lush foliage mounds
        pb.leafCluster(19f, 32f, 10f, 0xFF194220.toInt(), 0xFF2D6E35.toInt(), 0xFF4BA150.toInt(), 0xFF7AD477.toInt())
        pb.leafCluster(45f, 32f, 10f, 0xFF194220.toInt(), 0xFF2D6E35.toInt(), 0xFF4BA150.toInt(), 0xFF7AD477.toInt())
        pb.leafCluster(32f, 29f, 11f, 0xFF194220.toInt(), 0xFF2D6E35.toInt(), 0xFF4BA150.toInt(), 0xFF7AD477.toInt())
        // Bright floral blossoms (roses, marigolds, lavender)
        val blooms = listOf(
            Triple(16f, 27f, 0xFFFF6B8B.toInt()),
            Triple(26f, 22f, 0xFFFFD166.toInt()),
            Triple(36f, 24f, 0xFFFF82B2.toInt()),
            Triple(47f, 27f, 0xFFB388FF.toInt()),
            Triple(23f, 34f, 0xFFFFF0A8.toInt()),
            Triple(41f, 33f, 0xFFFF5C77.toInt()),
            Triple(32f, 30f, 0xFFFFFFFF.toInt())
        )
        for ((bx, by, col) in blooms) {
            pb.ellipseShaded(bx, by, 4f, 3.5f, col, 0xFFFFFFFF.toInt(), 0xFF6B2D42.toInt(), INK)
        }
        return pb.toBitmap()
    }

    private fun renderWoodTable64(): Bitmap {
        val pb = PixelBuffer(64, 64)
        pb.ellipse(32f, 52f, 24f, 7f, 0x5508060E)
        // Four oak legs & cross stretcher
        pb.rect(10, 34, 6, 18, 0xFF4A2B16.toInt())
        pb.rect(48, 34, 6, 18, 0xFF4A2B16.toInt())
        pb.rect(15, 42, 34, 4, 0xFF3A2110.toInt())
        // Thick plank tabletop
        pb.roundedStone(6, 18, 52, 18, 0xFF8C5832.toInt(), 0xFFB87C4D.toInt(), 0xFF5C361C.toInt(), INK)
        pb.rect(8, 24, 48, 1, 0xFF543018.toInt())
        pb.rect(8, 29, 48, 1, 0xFF543018.toInt())
        // Cozy mug + melted tallow candle on table
        pb.roundedStone(18, 15, 8, 9, 0xFFB08968.toInt(), 0xFFDDB892.toInt(), 0xFF6F4E37.toInt(), INK)
        pb.rect(39, 13, 4, 8, 0xFFF5ECD7.toInt())
        pb.ellipse(41f, 11f, 2.5f, 3.2f, 0xFFFFD166.toInt())
        return pb.toBitmap()
    }

    private fun renderBookshelf64(): Bitmap {
        val pb = PixelBuffer(64, 64)
        pb.rect(8, 54, 48, 7, 0x5508060E)
        // Tall dark-oak bookcase frame
        pb.roundedStone(8, 6, 48, 50, 0xFF5E3A22.toInt(), 0xFF875634.toInt(), 0xFF3B2212.toInt(), INK)
        val bookColors = listOf(0xFFB8323B.toInt(), 0xFF2B5B8E.toInt(), 0xFF3A7D44.toInt(), 0xFFD99B26.toInt(), 0xFF7B4397.toInt(), 0xFF8C5332.toInt())
        for ((rowIdx, sy) in listOf(12, 26, 40).withIndex()) {
            pb.rect(12, sy, 40, 10, 0xFF2B180C.toInt())
            var bx = 13
            var ci = rowIdx * 2
            while (bx < 48) {
                val bw = 4 + (ci % 3)
                val bh = 7 + (ci % 3)
                pb.rect(bx, sy + (10 - bh), bw, bh, bookColors[ci % bookColors.size])
                pb.rect(bx, sy + (10 - bh) + 1, bw, 1, 0xFFE9C46A.toInt())
                bx += bw + 1
                ci++
            }
            pb.rect(11, sy + 10, 42, 3, 0xFF7A4B2A.toInt())
        }
        return pb.toBitmap()
    }

    private fun renderRugCarpet64(): Bitmap {
        val pb = PixelBuffer(64, 64)
        // Rich woven royal crimson & gold medieval carpet (drawn beneath furniture & NPCs)
        pb.roundedStone(2, 12, 60, 40, 0xFF7D2430.toInt(), 0xFF9E3140.toInt(), 0xFF52151E.toInt(), 0xFF300B11.toInt())
        // Gold ornate inner trim
        pb.rect(6, 16, 52, 2, 0xFFD9B254.toInt())
        pb.rect(6, 46, 52, 2, 0xFFD9B254.toInt())
        pb.rect(6, 16, 2, 32, 0xFFD9B254.toInt())
        pb.rect(56, 16, 2, 32, 0xFFD9B254.toInt())
        // Woven diamond centerpiece
        for (dy in -8..8) {
            val hw = (12 - abs(dy) * 1.3f).toInt().coerceAtLeast(1)
            pb.rect(32 - hw, 32 + dy, hw * 2, 1, if (abs(dy) >= 6) 0xFFE9C46A.toInt() else 0xFF421C2B.toInt())
        }
        pb.ellipse(32f, 32f, 4f, 3f, 0xFFE9C46A.toInt())
        // Fringe tassels along left & right edges
        for (fy in 15..49 step 4) {
            pb.rect(0, fy, 2, 2, 0xFFE8D4A2.toInt())
            pb.rect(62, fy, 2, 2, 0xFFE8D4A2.toInt())
        }
        return pb.toBitmap()
    }

    private fun renderBushCluster64(): Bitmap {
        val pb = PixelBuffer(64, 64)
        pb.ellipse(32f, 52f, 24f, 7f, 0x550B180D)
        pb.leafCluster(19f, 38f, 14f, 0xFF143319.toInt(), 0xFF24572B.toInt(), 0xFF3E8744.toInt(), 0xFF69B863.toInt())
        pb.leafCluster(45f, 38f, 14f, 0xFF143319.toInt(), 0xFF24572B.toInt(), 0xFF3E8744.toInt(), 0xFF69B863.toInt())
        pb.leafCluster(32f, 28f, 17f, 0xFF143319.toInt(), 0xFF24572B.toInt(), 0xFF3E8744.toInt(), 0xFF7FD171.toInt())
        // Tiny red berries
        pb.px(24, 30, 0xFFE63946.toInt())
        pb.px(25, 30, 0xFFFF8590.toInt())
        pb.px(40, 34, 0xFFE63946.toInt())
        pb.px(33, 22, 0xFFFFD166.toInt())
        return pb.toBitmap()
    }

    private fun renderRockMoss64(): Bitmap {
        val pb = PixelBuffer(64, 64)
        pb.ellipse(32f, 52f, 22f, 6f, 0x550A0A12)
        pb.ellipseShaded(26f, 40f, 16f, 12f, 0xFF767885.toInt(), 0xFFA2A6B5.toInt(), 0xFF4C4E59.toInt(), INK)
        pb.ellipseShaded(44f, 44f, 11f, 8f, 0xFF696B78.toInt(), 0xFF9397A6.toInt(), 0xFF42444F.toInt(), INK)
        // Moss patches draped across upper curve
        pb.leafCluster(22f, 32f, 7f, 0xFF1E4A24.toInt(), 0xFF34783A.toInt(), 0xFF56AB54.toInt(), 0xFF83D97C.toInt())
        pb.leafCluster(41f, 39f, 5f, 0xFF1E4A24.toInt(), 0xFF34783A.toInt(), 0xFF56AB54.toInt(), 0xFF83D97C.toInt())
        return pb.toBitmap()
    }

    private fun renderWoodFence64(): Bitmap {
        val pb = PixelBuffer(64, 64)
        pb.rect(4, 52, 56, 6, 0x4408060E)
        // Cross rails
        pb.roundedStone(4, 29, 56, 6, 0xFF7D4E2B.toInt(), 0xFFA66C41.toInt(), 0xFF4F2F19.toInt(), INK)
        pb.roundedStone(4, 41, 56, 6, 0xFF724626.toInt(), 0xFF99623A.toInt(), 0xFF482A16.toInt(), INK)
        // Vertical fence pickets
        for (pxPos in listOf(6, 20, 36, 50)) {
            pb.roundedStone(pxPos, 18, 9, 36, 0xFF8A5732.toInt(), 0xFFB5784A.toInt(), 0xFF54321A.toInt(), INK)
            pb.px(pxPos + 4, 31, 0xFF2B2B36.toInt())
            pb.px(pxPos + 4, 43, 0xFF2B2B36.toInt())
        }
        return pb.toBitmap()
    }

    private fun renderClothesline64(): Bitmap {
        val pb = PixelBuffer(64, 64)
        // Timber poles on both ends
        pb.rect(4, 10, 5, 48, 0xFF4F2F1C.toInt())
        pb.rect(55, 10, 5, 48, 0xFF4F2F1C.toInt())
        // Sagging hemp rope
        for (x in 8..55) {
            val t = (x - 32f) / 24f
            val sag = ((1f - t * t) * 5f).toInt()
            pb.px(x, 14 + sag, 0xFFC7B28E.toInt())
            pb.px(x, 15 + sag, 0xFF6B5940.toInt())
        }
        // Hanging laundry garments (shirt, patched sheet, blue scarf)
        pb.roundedStone(13, 17, 12, 16, 0xFFD9CDB8.toInt(), 0xFFF2EBDC.toInt(), 0xFFA89C85.toInt(), INK)
        pb.roundedStone(27, 19, 11, 18, 0xFF4F7CAC.toInt(), 0xFF7CA5CF.toInt(), 0xFF2E5077.toInt(), INK)
        pb.roundedStone(41, 17, 10, 14, 0xFFB85C5C.toInt(), 0xFFD98484.toInt(), 0xFF7D3434.toInt(), INK)
        return pb.toBitmap()
    }

    private fun renderMushroomLog64(): Bitmap {
        val pb = PixelBuffer(64, 64)
        pb.ellipse(32f, 50f, 25f, 7f, 0x550B170D)
        // Fallen mossy oak trunk
        pb.roundedStone(6, 33, 52, 16, 0xFF5E3B23.toInt(), 0xFF855635.toInt(), 0xFF3B2212.toInt(), INK)
        pb.ellipseShaded(10f, 41f, 5f, 7f, 0xFFB88C5E.toInt(), 0xFFD9B282.toInt(), 0xFF755232.toInt(), INK)
        pb.leafCluster(30f, 34f, 7f, 0xFF1B4521.toInt(), 0xFF327337.toInt(), 0xFF55A852.toInt(), 0xFF82D67A.toInt())
        // Red-capped woodland toadstools
        for ((mx, my, rad) in listOf(Triple(21f, 28f, 5.5f), Triple(40f, 29f, 5f), Triple(48f, 32f, 4f))) {
            pb.rect((mx - 1.5f).toInt(), my.toInt(), 3, 6, 0xFFF2E8D5.toInt())
            pb.ellipseShaded(mx, my, rad, rad * 0.65f, 0xFFD93B48.toInt(), 0xFFFF7A85.toInt(), 0xFF8C1D27.toInt(), INK)
            pb.px(mx.toInt(), (my - 1).toInt(), 0xFFFFFFFF.toInt())
        }
        return pb.toBitmap()
    }

    private fun drawKonbiniFloor64(pb: PixelBuffer, variant: Int) {
        // Warm bright ivory/cream ceramic Konbini tiles matching Lawson interior reference
        val tileA = 0xFFF4EDE4.toInt()
        val tileB = 0xFFEDE4D8.toInt()
        val grout = 0xFFD4C9BC.toInt()
        pb.rect(0, 0, 64, 64, grout)
        pb.rect(1, 1, 30, 30, tileA)
        pb.rect(33, 1, 30, 30, tileB)
        pb.rect(1, 33, 30, 30, tileB)
        pb.rect(33, 33, 30, 30, tileA)
        // Subtle glossy tile corner sheen
        pb.rect(2, 2, 28, 2, 0xFFFFFBF5.toInt())
        pb.rect(34, 34, 28, 2, 0xFFFFFBF5.toInt())
        if (variant == 1) {
            pb.rect(8, 8, 12, 3, 0xFFFFFFFF.toInt())
            pb.rect(40, 40, 10, 3, 0xFFFFFFFF.toInt())
        }
    }

    private fun drawKonbiniWall64(pb: PixelBuffer, variant: Int) {
        // Clean store interior wall w/ cobalt-blue & white Lawson fascia band + charcoal frame
        pb.rect(0, 0, 64, 64, 0xFFECE8E2.toInt())
        pb.rect(0, 0, 64, 5, 0xFF282E3B.toInt())
        pb.rect(0, 5, 64, 11, 0xFF1D4ED8.toInt())
        pb.rect(0, 16, 64, 4, 0xFFFFFFFF.toInt())
        pb.rect(0, 20, 64, 3, 0xFF2563EB.toInt())
        pb.rect(0, 56, 64, 8, 0xFF94A3B8.toInt())
        when (variant and 3) {
            1 -> {
                // Staff back-room door & AC grille
                pb.roundedStone(18, 26, 28, 36, 0xFFCBD5E1.toInt(), 0xFFE2E8F0.toInt(), 0xFF94A3B8.toInt(), INK)
                pb.rect(24, 32, 16, 10, 0xFF93C5FD.toInt())
                pb.rect(41, 44, 3, 4, 0xFF334155.toInt())
            }
            2 -> {
                // Illuminated promo menu / skyline poster
                pb.roundedStone(14, 26, 36, 26, 0xFF1E3A8A.toInt(), 0xFF3B82F6.toInt(), 0xFF0F172A.toInt(), INK)
                pb.rect(18, 30, 28, 12, 0xFFBAE6FD.toInt())
                pb.rect(22, 36, 20, 6, 0xFFF59E0B.toInt())
            }
            3 -> {
                // Overhead glowing "KONBINI" marquee strip
                pb.rect(4, 6, 56, 9, 0xFF1E40AF.toInt())
                pb.rect(8, 8, 48, 5, 0xFFFFFFFF.toInt())
                pb.rect(12, 9, 40, 3, 0xFF38BDF8.toInt())
            }
            else -> {
                pb.rect(0, 24, 64, 2, 0xFFD6D0C7.toInt())
            }
        }
    }

    private fun drawKonbiniWindow64(pb: PixelBuffer, variant: Int) {
        // Storefront glass curtain wall with steel mullions, blue Lawson stripe, and warm floor reflection
        pb.rect(0, 0, 64, 64, 0xFFD9D3CB.toInt())
        pb.rect(0, 0, 64, 6, 0xFF2B3140.toInt())
        pb.rect(2, 6, 60, 36, 0xFF7DD3FC.toInt())
        pb.rect(4, 8, 56, 32, 0xFFBAE6FD.toInt())
        // Horizontal blue Lawson window frosting stripe
        pb.rect(2, 22, 60, 5, 0xFF2563EB.toInt())
        pb.rect(2, 27, 60, 2, 0xFFFFFFFF.toInt())
        // Steel vertical mullion dividers
        pb.rect(0, 6, 3, 38, 0xFF334155.toInt())
        pb.rect(61, 6, 3, 38, 0xFF334155.toInt())
        // Lower brick/cream kneewall sill
        pb.rect(0, 42, 64, 22, 0xFFE5DFD5.toInt())
        pb.rect(0, 42, 64, 3, 0xFF475569.toInt())
        pb.rect(0, 58, 64, 6, 0xFF94A3B8.toInt())
        if ((variant and 1) == 1) {
            // Window food poster (Onigiri / Promo banner)
            pb.roundedStone(18, 12, 28, 26, 0xFFF8FAFC.toInt(), 0xFFFFFFFF.toInt(), 0xFFCBD5E1.toInt(), INK)
            pb.ellipse(32f, 25f, 7f, 6f, 0xFFFFFFFF.toInt())
            pb.rect(29, 27, 6, 4, 0xFF1E293B.toInt())
        }
    }

    private fun drawKonbiniSidewalk64(pb: PixelBuffer, variant: Int) {
        // Light concrete sidewalk apron outside storefront w/ tactile yellow strip option
        pb.rect(0, 0, 64, 64, 0xFF8B929E.toInt())
        pb.rect(1, 1, 30, 30, 0xFFAAB2BF.toInt())
        pb.rect(33, 1, 30, 30, 0xFF9FA7B5.toInt())
        pb.rect(1, 33, 30, 30, 0xFF9FA7B5.toInt())
        pb.rect(33, 33, 30, 30, 0xFFAAB2BF.toInt())
        pb.rect(0, 60, 64, 4, 0xFF64748B.toInt())
        if (variant == 3) {
            // Yellow tactile entryway tiles right outside sliding doors
            pb.rect(6, 12, 52, 22, 0xFFFACC15.toInt())
            pb.rect(6, 34, 52, 3, 0xFFCA8A04.toInt())
            for (tx in 10..52 step 6) {
                pb.px(tx, 18, 0xFFFEF08A.toInt())
                pb.px(tx, 26, 0xFFFEF08A.toInt())
            }
        }
    }

    private fun drawAsphalt64(pb: PixelBuffer, variant: Int) {
        pb.rectDither(0, 0, 64, 64, 0xFF1D2230.toInt(), 0xFF252B3B.toInt(), density = 2)
        if (variant == 0) {
            pb.rect(18, 28, 28, 5, 0xFFE2E8F0.toInt())
        }
        pb.rect(0, 0, 64, 2, 0xFF334155.toInt())
    }

    private fun renderKonbiniShelf64(variant: Int): Bitmap {
        val pb = PixelBuffer(64, 80)
        // Double-sided supermarket gondola rack with blue Lawson aisle header sign
        pb.rect(8, 72, 48, 6, 0x55090D16)
        pb.roundedStone(10, 14, 44, 60, 0xFFE2E8F0.toInt(), 0xFFF8FAFC.toInt(), 0xFF94A3B8.toInt(), INK)
        // Blue aisle header topper sign
        pb.rect(30, 10, 4, 5, 0xFF475569.toInt())
        pb.roundedStone(18, 2, 28, 10, 0xFF1D4ED8.toInt(), 0xFF3B82F6.toInt(), 0xFF1E3A8A.toInt(), INK)
        pb.rect(22, 5, 20, 3, 0xFFFFFFFF.toInt())

        val palettes = when (variant % 3) {
            0 -> listOf(
                listOf(0xFFEF4444.toInt(), 0xFFF59E0B.toInt(), 0xFFEF4444.toInt(), 0xFFFACC15.toInt(), 0xFFF97316.toInt()),
                listOf(0xFF10B981.toInt(), 0xFF22C55E.toInt(), 0xFFFACC15.toInt(), 0xFFEC4899.toInt(), 0xFFF59E0B.toInt()),
                listOf(0xFFDC2626.toInt(), 0xFFF8FAFC.toInt(), 0xFFF59E0B.toInt(), 0xFF2563EB.toInt(), 0xFFEF4444.toInt()),
                listOf(0xFF3B82F6.toInt(), 0xFFFACC15.toInt(), 0xFF10B981.toInt(), 0xFFF97316.toInt(), 0xFFEF4444.toInt())
            )
            1 -> listOf(
                listOf(0xFF78350F.toInt(), 0xFF92400E.toInt(), 0xFF1E293B.toInt(), 0xFF92400E.toInt(), 0xFF78350F.toInt()),
                listOf(0xFF0284C7.toInt(), 0xFF22C55E.toInt(), 0xFFF59E0B.toInt(), 0xFF0284C7.toInt(), 0xFFDC2626.toInt()),
                listOf(0xFFEC4899.toInt(), 0xFFF8FAFC.toInt(), 0xFF38BDF8.toInt(), 0xFF10B981.toInt(), 0xFFF59E0B.toInt()),
                listOf(0xFF64748B.toInt(), 0xFFF59E0B.toInt(), 0xFF94A3B8.toInt(), 0xFF2563EB.toInt(), 0xFF78350F.toInt())
            )
            else -> listOf(
                listOf(0xFFF472B6.toInt(), 0xFF93C5FD.toInt(), 0xFFFDE047.toInt(), 0xFF6EE7B7.toInt(), 0xFFFCA5A5.toInt()),
                listOf(0xFF2563EB.toInt(), 0xFFF8FAFC.toInt(), 0xFFEF4444.toInt(), 0xFFFACC15.toInt(), 0xFF8B5CF6.toInt()),
                listOf(0xFF10B981.toInt(), 0xFFFDE047.toInt(), 0xFFEC4899.toInt(), 0xFF38BDF8.toInt(), 0xFFF59E0B.toInt()),
                listOf(0xFF93C5FD.toInt(), 0xFFFCA5A5.toInt(), 0xFFFDE047.toInt(), 0xFF6EE7B7.toInt(), 0xFF2563EB.toInt())
            )
        }
        for ((rowIdx, sy) in listOf(18, 31, 44, 57).withIndex()) {
            pb.rect(13, sy, 38, 10, 0xFF1E293B.toInt())
            val rowCols = palettes[rowIdx]
            for (i in 0 until 5) {
                val bx = 15 + i * 7
                pb.rect(bx, sy + 1, 5, 8, rowCols[i])
                pb.rect(bx + 1, sy + 2, 3, 2, 0xFFFFFFFF.toInt())
            }
            pb.rect(12, sy + 10, 40, 2, 0xFF2563EB.toInt())
        }
        return pb.toBitmap()
    }

    private fun renderKonbiniFridge96x72(animFrame: Int): Bitmap {
        val pb = PixelBuffer(96, 72)
        pb.rect(4, 62, 88, 6, 0x55090D16)
        pb.roundedStone(4, 6, 88, 58, 0xFFCBD5E1.toInt(), 0xFFF8FAFC.toInt(), 0xFF64748B.toInt(), INK)
        val glow = if (animFrame % 2 == 0) 0xFFBAE6FD.toInt() else 0xFFE0F2FE.toInt()
        val bottleCols = listOf(0xFF10B981.toInt(), 0xFF3B82F6.toInt(), 0xFFF59E0B.toInt(), 0xFFEF4444.toInt(), 0xFF0EA5E9.toInt())
        // 3 illuminated vertical glass cooler bays
        for (bay in 0 until 3) {
            val bx = 9 + bay * 27
            pb.rect(bx, 11, 24, 46, glow)
            pb.rect(bx, 11, 24, 2, 0xFF38BDF8.toInt())
            for ((rIdx, sy) in listOf(22, 33, 44, 54).withIndex()) {
                pb.rect(bx + 1, sy, 22, 2, 0xFF334155.toInt())
                for (c in 0 until 4) {
                    val bCol = bottleCols[(bay + rIdx + c) % bottleCols.size]
                    pb.rect(bx + 2 + c * 5, sy - 7, 4, 7, bCol)
                    pb.rect(bx + 3 + c * 5, sy - 5, 2, 2, 0xFFFFFFFF.toInt())
                }
            }
            // Door handle bar
            pb.rect(bx + 20, 26, 2, 16, 0xFF475569.toInt())
        }
        return pb.toBitmap()
    }

    private fun renderKonbiniCounter128x64(): Bitmap {
        val pb = PixelBuffer(128, 64)
        pb.rect(4, 54, 120, 7, 0x55090D16)
        // Left short L-return desk + crisp white main counter body w/ Lawson blue trim
        pb.roundedStone(4, 22, 120, 34, 0xFFF8FAFC.toInt(), 0xFFFFFFFF.toInt(), 0xFFCBD5E1.toInt(), INK)
        pb.rect(5, 22, 118, 5, 0xFFE2E8F0.toInt())
        pb.rect(5, 34, 118, 4, 0xFF2563EB.toInt())
        pb.rect(5, 38, 118, 2, 0xFF38BDF8.toInt())
        // POS Monitor & Keyboard
        pb.roundedStone(24, 10, 18, 14, 0xFF1E293B.toInt(), 0xFF475569.toInt(), 0xFF0F172A.toInt(), INK)
        pb.rect(27, 12, 12, 7, 0xFF38BDF8.toInt())
        // Card reader & Blue coin tray
        pb.roundedStone(48, 14, 10, 10, 0xFF334155.toInt(), 0xFF64748B.toInt(), 0xFF0F172A.toInt(), INK)
        pb.rect(64, 23, 14, 5, 0xFF2563EB.toInt())
        // Glowing warm-yellow Hot Snack Steamer Case (nikuman/karaage)
        pb.roundedStone(86, 8, 28, 18, 0xFFD97706.toInt(), 0xFFFDE047.toInt(), 0xFF92400E.toInt(), INK)
        pb.rect(89, 11, 22, 12, 0xFFFEF3C7.toInt())
        pb.ellipseShaded(95f, 17f, 3f, 2.5f, 0xFFF8FAFC.toInt(), 0xFFFFFFFF.toInt(), 0xFFE2E8F0.toInt(), INK)
        pb.ellipseShaded(104f, 17f, 3f, 2.5f, 0xFFF59E0B.toInt(), 0xFFFDE047.toInt(), 0xFFB45309.toInt(), INK)
        return pb.toBitmap()
    }

    private fun renderKonbiniBackShelf96x64(): Bitmap {
        val pb = PixelBuffer(96, 64)
        pb.rect(6, 54, 84, 6, 0x55090D16)
        pb.roundedStone(6, 6, 84, 50, 0xFFCBD5E1.toInt(), 0xFFF1F5F9.toInt(), 0xFF64748B.toInt(), INK)
        for ((r, sy) in listOf(12, 24, 36).withIndex()) {
            pb.rect(10, sy, 76, 9, 0xFF334155.toInt())
            for (i in 0 until 8) {
                val col = when ((i + r) % 4) {
                    0 -> 0xFFF59E0B.toInt()
                    1 -> 0xFF10B981.toInt()
                    2 -> 0xFFEF4444.toInt()
                    else -> 0xFF3B82F6.toInt()
                }
                pb.rect(12 + i * 9, sy + 2, 7, 6, col)
            }
        }
        return pb.toBitmap()
    }

    private fun renderKonbiniFreezer64(animFrame: Int): Bitmap {
        val pb = PixelBuffer(64, 64)
        pb.rect(8, 52, 48, 6, 0x55090D16)
        // White & cobalt chest ice cream freezer
        pb.roundedStone(8, 12, 48, 42, 0xFFF1F5F9.toInt(), 0xFFFFFFFF.toInt(), 0xFF94A3B8.toInt(), INK)
        pb.rect(9, 44, 46, 5, 0xFF2563EB.toInt())
        val iceGlow = if (animFrame % 2 == 0) 0xFFBAE6FD.toInt() else 0xFFE0F2FE.toInt()
        pb.rect(12, 16, 40, 22, iceGlow)
        // Popsicles & ice cream tubs visible through frosted glass top
        val cols = listOf(0xFFF43F5E.toInt(), 0xFF38BDF8.toInt(), 0xFFFDE047.toInt(), 0xFFA855F7.toInt())
        for (i in 0 until 4) {
            pb.rect(15 + i * 9, 19, 6, 7, cols[i])
            pb.rect(15 + i * 9, 29, 7, 6, cols[(i + 2) % 4])
        }
        pb.rect(31, 16, 2, 22, 0xFF64748B.toInt())
        return pb.toBitmap()
    }

    private fun renderKonbiniMagazineRack64(variant: Int): Bitmap {
        val pb = PixelBuffer(64, 72)
        pb.rect(8, 62, 48, 6, 0x55090D16)
        pb.roundedStone(10, 10, 44, 54, 0xFF1E40AF.toInt(), 0xFF2563EB.toInt(), 0xFF172554.toInt(), INK)
        val covers = if (variant % 2 == 0) {
            listOf(0xFFEC4899.toInt(), 0xFF38BDF8.toInt(), 0xFFFACC15.toInt(), 0xFF10B981.toInt())
        } else {
            listOf(0xFFF97316.toInt(), 0xFFA855F7.toInt(), 0xFF22C55E.toInt(), 0xFFEF4444.toInt())
        }
        for ((row, sy) in listOf(14, 29, 44).withIndex()) {
            for (c in 0 until 3) {
                val mx = 14 + c * 13
                pb.roundedStone(mx, sy, 10, 12, covers[(row + c) % covers.size], 0xFFFFFFFF.toInt(), 0xFF334155.toInt(), INK)
                pb.rect(mx + 2, sy + 2, 6, 3, 0xFFFFFFFF.toInt())
            }
        }
        return pb.toBitmap()
    }

    private fun renderKonbiniCoffeeTrash96x64(): Bitmap {
        val pb = PixelBuffer(96, 64)
        pb.rect(6, 54, 84, 6, 0x55090D16)
        // Left: Espresso / Fresh Drip Coffee Station
        pb.roundedStone(8, 12, 32, 44, 0xFFE2E8F0.toInt(), 0xFFFFFFFF.toInt(), 0xFF64748B.toInt(), INK)
        pb.rect(12, 16, 24, 16, 0xFF1E293B.toInt())
        pb.rect(14, 18, 8, 5, 0xFF38BDF8.toInt())
        pb.rect(25, 18, 8, 5, 0xFFF59E0B.toInt())
        pb.rect(18, 27, 8, 5, 0xFF92400E.toInt())
        // Right: Dual Blue & Grey Recycling Bins
        pb.roundedStone(46, 22, 20, 34, 0xFFCBD5E1.toInt(), 0xFFF8FAFC.toInt(), 0xFF64748B.toInt(), INK)
        pb.rect(50, 26, 12, 5, 0xFF2563EB.toInt())
        pb.roundedStone(68, 22, 20, 34, 0xFFCBD5E1.toInt(), 0xFFF8FAFC.toInt(), 0xFF64748B.toInt(), INK)
        pb.rect(72, 26, 12, 5, 0xFF475569.toInt())
        return pb.toBitmap()
    }

    private fun renderKonbiniEatIn80x64(): Bitmap {
        val pb = PixelBuffer(80, 64)
        pb.ellipse(40f, 52f, 34f, 6f, 0x55090D16)
        // Left & Right Cobalt Blue Chairs
        pb.roundedStone(8, 24, 16, 26, 0xFF1D4ED8.toInt(), 0xFF60A5FA.toInt(), 0xFF1E3A8A.toInt(), INK)
        pb.roundedStone(56, 24, 16, 26, 0xFF1D4ED8.toInt(), 0xFF60A5FA.toInt(), 0xFF1E3A8A.toInt(), INK)
        // Center Eat-In Table + mini menu stand
        pb.rect(37, 36, 6, 16, 0xFF475569.toInt())
        pb.roundedStone(22, 20, 36, 18, 0xFFF3E8D8.toInt(), 0xFFFFFFFF.toInt(), 0xFFC7B8A1.toInt(), INK)
        pb.roundedStone(37, 15, 7, 9, 0xFFF8FAFC.toInt(), 0xFFFFFFFF.toInt(), 0xFF2563EB.toInt(), INK)
        return pb.toBitmap()
    }

    private fun renderKonbiniSignBoard48x56(): Bitmap {
        val pb = PixelBuffer(48, 56)
        pb.ellipse(24f, 50f, 16f, 4f, 0x55090D16)
        pb.roundedStone(10, 8, 28, 42, 0xFF784E2B.toInt(), 0xFFA66C41.toInt(), 0xFF4D2F1B.toInt(), INK)
        pb.rect(14, 12, 20, 26, 0xFF1E3A8A.toInt())
        pb.rect(16, 15, 16, 4, 0xFFFFFFFF.toInt())
        pb.rect(16, 22, 14, 3, 0xFF93C5FD.toInt())
        pb.rect(16, 28, 12, 3, 0xFFFACC15.toInt())
        return pb.toBitmap()
    }

    private fun renderKonbiniSlidingDoor128x72(opened: Boolean): Bitmap {
        val pb = PixelBuffer(128, 72)
        // Charcoal entrance frame & top motion sensor header
        pb.rect(2, 2, 124, 10, 0xFF282E3B.toInt())
        pb.rect(52, 4, 24, 5, if (opened) 0xFF34D399.toInt() else 0xFF38BDF8.toInt())
        pb.rect(2, 12, 6, 54, 0xFF282E3B.toInt())
        pb.rect(120, 12, 6, 54, 0xFF282E3B.toInt())
        // Cozy cobalt-blue welcome mat centered on threshold
        pb.roundedStone(36, 52, 56, 15, 0xFF2563EB.toInt(), 0xFF3B82F6.toInt(), 0xFF1E3A8A.toInt(), INK)
        pb.rect(40, 55, 48, 9, 0xFF334155.toInt())
        // Left & right sliding glass door leaves
        val leftX = if (opened) 8 else 28
        val rightX = if (opened) 86 else 66
        for (dx in listOf(leftX, rightX)) {
            pb.roundedStone(dx, 12, 34, 48, 0xFF334155.toInt(), 0xFF475569.toInt(), 0xFF1E293B.toInt(), INK)
            pb.rect(dx + 3, 15, 28, 42, 0x667DD3FC)
            pb.rect(dx + 5, 17, 6, 36, 0x99E0F2FE.toInt())
            pb.rect(dx + 3, 33, 28, 4, 0xFF2563EB.toInt())
            pb.rect(dx + 3, 37, 28, 2, 0xFFFFFFFF.toInt())
        }
        return pb.toBitmap()
    }

    private fun renderKonbiniWindowWall128x64(variant: Int): Bitmap {
        val pb = PixelBuffer(128, 64)
        pb.rect(0, 0, 128, 6, 0xFF282E3B.toInt())
        pb.rect(2, 6, 124, 34, 0x77BAE6FD)
        pb.rect(2, 22, 124, 5, 0xFF2563EB.toInt())
        pb.rect(2, 27, 124, 2, 0xFFFFFFFF.toInt())
        pb.rect(0, 6, 4, 38, 0xFF334155.toInt())
        pb.rect(62, 6, 4, 38, 0xFF334155.toInt())
        pb.rect(124, 6, 4, 38, 0xFF334155.toInt())
        pb.rect(0, 40, 128, 24, 0xFFE5DFD5.toInt())
        pb.rect(0, 40, 128, 3, 0xFF475569.toInt())
        if (variant % 2 == 0) {
            pb.roundedStone(18, 12, 32, 24, 0xFFF8FAFC.toInt(), 0xFFFFFFFF.toInt(), 0xFFCBD5E1.toInt(), INK)
            pb.rect(24, 16, 20, 10, 0xFF38BDF8.toInt())
        } else {
            pb.roundedStone(78, 12, 32, 24, 0xFFF8FAFC.toInt(), 0xFFFFFFFF.toInt(), 0xFFCBD5E1.toInt(), INK)
            pb.ellipse(94f, 24f, 7f, 6f, 0xFFFFFFFF.toInt())
            pb.rect(91, 26, 6, 4, 0xFF1E293B.toInt())
        }
        return pb.toBitmap()
    }

    private fun renderKonbiniBag64(): Bitmap {
        val pb = PixelBuffer(64, 64)
        pb.ellipse(32f, 44f, 11f, 4f, 0x5508060E)
        pb.roundedStone(21, 27, 22, 18, 0xFFF8FAFC.toInt(), 0xFFFFFFFF.toInt(), 0xFFCBD5E1.toInt(), INK)
        pb.rect(24, 33, 16, 4, 0xFFF57C2A.toInt())
        pb.rect(24, 21, 4, 6, 0xFFE2E8F0.toInt())
        pb.rect(36, 21, 4, 6, 0xFFE2E8F0.toInt())
        return pb.toBitmap()
    }

    private fun renderInsigniaRelic64(animFrame: Int): Bitmap {
        val pb = PixelBuffer(64, 64)
        pb.ellipse(32f, 46f, 12f, 4f, 0x5508060E)
        val glowCol = if (animFrame % 2 == 0) 0x66FFE58F else 0x88FFF5BA.toInt()
        pb.ellipse(32f, 32f, 15f, 15f, glowCol)
        pb.ellipseShaded(32f, 32f, 10f, 10f, 0xFFE9C46A.toInt(), 0xFFFFF8D6.toInt(), 0xFF9C7228.toInt(), INK)
        pb.ellipseShaded(32f, 32f, 5f, 5f, 0xFFE63946.toInt(), 0xFFFF9EA6.toInt(), 0xFF7D1622.toInt(), INK)
        return pb.toBitmap()
    }

    /** Crisp 32x32 pixel-art icons for the Retro Inventory Grid */
    fun renderItemIcon32(itemId: String): Bitmap {
        val pb = PixelBuffer(32, 32)
        when (itemId) {
            "abble_fruit" -> {
                pb.ellipseShaded(16f, 17f, 9f, 8f, 0xFFD93848.toInt(), 0xFFFF8590.toInt(), 0xFF8C1D2A.toInt(), INK)
                pb.rect(15, 6, 2, 4, 0xFF5C3A21.toInt())
                pb.leafCluster(19f, 7f, 3.5f, 0xFF235C2B.toInt(), 0xFF439E4C.toInt(), 0xFF75D678.toInt(), 0xFFA3F5A3.toInt())
            }
            "healing_herb" -> {
                pb.leafCluster(13f, 16f, 6f, 0xFF1F4F27.toInt(), 0xFF398C45.toInt(), 0xFF66C96E.toInt(), 0xFF9DF09E.toInt())
                pb.leafCluster(19f, 13f, 6f, 0xFF1F4F27.toInt(), 0xFF398C45.toInt(), 0xFF66C96E.toInt(), 0xFF9DF09E.toInt())
                pb.ellipseShaded(16f, 22f, 5f, 4f, 0xFFE6C88A.toInt(), 0xFFFFF0C2.toInt(), 0xFF9E7B42.toInt(), INK)
            }
            "mana_crystal", "emilia_light_crystal" -> {
                val base = if (itemId == "emilia_light_crystal") 0xFFE8F4FF.toInt() else 0xFF4CC9F0.toInt()
                val sh = if (itemId == "emilia_light_crystal") 0xFFA4C6E8.toInt() else 0xFF2B7AB5.toInt()
                for (dy in -10..10) {
                    val hw = (7 - abs(dy) * 0.6f).toInt().coerceAtLeast(1)
                    for (x in (16 - hw)..(16 + hw)) {
                        pb.px(x, 16 + dy, if (x == 16 - hw || x == 16 + hw) INK else if (x < 16) base else sh)
                    }
                }
            }
            "wooden_club" -> {
                for (i in 0..16) {
                    val w = 2 + i / 5
                    pb.ellipseShaded(8f + i, 24f - i, w.toFloat(), w.toFloat(), 0xFF8C5A34.toInt(), 0xFFB87A4B.toInt(), 0xFF54331A.toInt(), INK)
                }
            }
            "dragon_badge" -> {
                pb.ellipseShaded(16f, 16f, 9f, 10f, 0xFFE9C46A.toInt(), 0xFFFFF3B0.toInt(), 0xFFA87724.toInt(), INK)
                pb.ellipseShaded(16f, 16f, 4f, 5f, 0xFFE03E52.toInt(), 0xFFFF94A1.toInt(), 0xFF8A1828.toInt(), INK)
            }
            "flip_phone" -> {
                pb.roundedStone(10, 6, 12, 20, 0xFFBCC4D4.toInt(), 0xFFE8EEFA.toInt(), 0xFF7B8499.toInt(), INK)
                pb.rect(12, 9, 8, 7, 0xFF3A7BD5.toInt())
                pb.rect(12, 18, 8, 6, 0xFF4A4E5C.toInt())
            }
            "convenience_bag" -> {
                pb.roundedStone(8, 11, 16, 15, 0xFFF2F4F8.toInt(), 0xFFFFFFFF.toInt(), 0xFFB8C0CC.toInt(), INK)
                pb.rect(11, 16, 10, 3, 0xFFF57C2A.toInt())
                pb.rect(10, 7, 3, 4, 0xFFDDE3ED.toInt())
                pb.rect(19, 7, 3, 4, 0xFFDDE3ED.toInt())
            }
            "elsa_coat_scrap" -> {
                pb.roundedStone(7, 9, 18, 15, 0xFF3A1F33.toInt(), 0xFF6B365E.toInt(), 0xFF1F0F1C.toInt(), INK)
                pb.rect(11, 13, 10, 3, 0xFFA855F7.toInt())
            }
            "mabeast_fang" -> {
                for (i in 0..14) {
                    val hw = (5 - i / 3).coerceAtLeast(1)
                    pb.rect(16 - hw, 8 + i, hw * 2, 1, if (i % 2 == 0) 0xFFF5EEDB.toInt() else 0xFFD6C9AD.toInt())
                }
                pb.outlineOpaque(INK)
            }
            "forbidden_page" -> {
                pb.roundedStone(8, 7, 16, 18, 0xFFE8D8B9.toInt(), 0xFFFFF5DE.toInt(), 0xFFB5A07D.toInt(), INK)
                pb.rect(11, 11, 10, 2, 0xFF9C52E0.toInt())
                pb.rect(11, 15, 8, 2, 0xFF7B3FE4.toInt())
                pb.rect(11, 19, 6, 2, 0xFF9C52E0.toInt())
            }
            "alley_king_knuckles" -> {
                // Gleaming gold-plated brass knuckles
                pb.roundedStone(5, 11, 22, 10, 0xFFE9C46A.toInt(), 0xFFFFF3A8.toInt(), 0xFF9C6B1E.toInt(), INK)
                for (i in 0..3) {
                    pb.rect(7 + i * 5, 14, 3, 4, 0xFF1A1424.toInt())
                }
                pb.rect(8, 21, 16, 4, 0xFF7D4F18.toInt())
                pb.outlineOpaque(INK)
            }
            "unbroken_emblem" -> {
                // Subaru orange/obsidian crest emblem
                pb.ellipseShaded(16f, 16f, 10f, 10f, 0xFF202432.toInt(), 0xFF3E465E.toInt(), 0xFF0E1018.toInt(), INK)
                pb.ellipseShaded(16f, 16f, 6f, 6f, 0xFFF57C2A.toInt(), 0xFFFFC178.toInt(), 0xFFA3420D.toInt(), INK)
                pb.rect(14, 12, 4, 8, 0xFFFFFFFF.toInt())
            }
            "steel_baton", "iron_pipe" -> {
                val base = if (itemId == "steel_baton") 0xFF9CB4CC.toInt() else 0xFF7D8590.toInt()
                val hi = if (itemId == "steel_baton") 0xFFE0F0FF.toInt() else 0xFFB4BDC9.toInt()
                for (i in 0..17) {
                    pb.ellipseShaded(7f + i, 24f - i, 2.5f, 2.5f, base, hi, 0xFF3D4550.toInt(), INK)
                }
                pb.rect(6, 22, 5, 4, 0xFF2A2018.toInt())
            }
            "knight_buckler_coat", "worn_leather_jacket", "innkeeper_apron" -> {
                val (b, h, s) = when (itemId) {
                    "knight_buckler_coat" -> Triple(0xFF25427A.toInt(), 0xFF4C76C4.toInt(), 0xFF132245.toInt())
                    "innkeeper_apron" -> Triple(0xFFD9C5A3.toInt(), 0xFFF7EBD5.toInt(), 0xFF8F7B5B.toInt())
                    else -> Triple(0xFF6B442A.toInt(), 0xFF996642.toInt(), 0xFF3D2414.toInt())
                }
                pb.roundedStone(7, 8, 18, 17, b, h, s, INK)
                pb.rect(14, 10, 4, 13, 0xFFE9C46A.toInt())
            }
            "lugunica_rose_brooch", "library_flower" -> {
                val pet = if (itemId == "library_flower") 0xFFA855F7.toInt() else 0xFFE63960.toInt()
                val hi = if (itemId == "library_flower") 0xFFE9C8FF.toInt() else 0xFFFF9AB2.toInt()
                pb.leafCluster(16f, 20f, 6f, 0xFF1F4F27.toInt(), 0xFF398C45.toInt(), 0xFF66C96E.toInt(), 0xFF9DF09E.toInt())
                pb.ellipseShaded(16f, 13f, 6.5f, 6.5f, pet, hi, 0xFF6E122B.toInt(), INK)
            }
            "butter_brioche" -> {
                pb.ellipseShaded(16f, 18f, 10f, 7f, 0xFFD9953B.toInt(), 0xFFFFD885.toInt(), 0xFF8C5318.toInt(), INK)
                pb.ellipseShaded(16f, 12f, 5f, 4f, 0xFFE8AD4F.toInt(), 0xFFFFE7A8.toInt(), 0xFF9E6420.toInt(), INK)
            }
            "meat_skewer" -> {
                for (i in 0..18) pb.px(6 + i, 25 - i, 0xFF8C6239.toInt())
                pb.ellipseShaded(12f, 19f, 4f, 3.5f, 0xFF9E3B28.toInt(), 0xFFD9694B.toInt(), 0xFF5E1D12.toInt(), INK)
                pb.ellipseShaded(17f, 14f, 4.5f, 3.5f, 0xFF8C3120.toInt(), 0xFFCF5E42.toInt(), 0xFF54180E.toInt(), INK)
                pb.ellipseShaded(21f, 10f, 3.5f, 3f, 0xFFB04630.toInt(), 0xFFE88061.toInt(), 0xFF692214.toInt(), INK)
            }
            "royal_milk_tea", "stamina_tonic" -> {
                val (liq, hi) = if (itemId == "royal_milk_tea") {
                    0xFFD4A06A.toInt() to 0xFFFFE6C2.toInt()
                } else {
                    0xFF34D399.toInt() to 0xFFA7F3D0.toInt()
                }
                pb.roundedStone(10, 12, 12, 13, liq, hi, 0xFF3B2820.toInt(), INK)
                pb.rect(13, 7, 6, 5, 0xFFDDE6F2.toInt())
                pb.rect(13, 6, 6, 2, 0xFF8C5A34.toInt())
                pb.outlineOpaque(INK)
            }
            "fatebreaker_cloak" -> {
                // Dark violet mantle with glowing golden clasp and jagged hem
                pb.roundedStone(6, 7, 20, 19, 0xFF2D1640.toInt(), 0xFF5D2D82.toInt(), 0xFF14091F.toInt(), INK)
                pb.rect(11, 7, 10, 4, 0xFF8B45B8.toInt())
                pb.ellipseShaded(16f, 11f, 3.2f, 3.2f, 0xFFF4C44E.toInt(), 0xFFFFF3B0.toInt(), 0xFF9C6B18.toInt(), INK)
                pb.rect(9, 23, 3, 3, 0)
                pb.rect(20, 23, 3, 3, 0)
                pb.outlineOpaque(INK)
            }
            "crimson_kukri_fang" -> {
                // Curved crimson-edged kukri blade with obsidian hilt
                for (i in 0..16) {
                    val bend = if (i > 7) ((i - 7) * 0.45f) else 0f
                    val bx = 8f + i
                    val by = 23f - i + bend
                    val w = if (i in 8..13) 3.4f else 2.2f
                    pb.ellipseShaded(bx, by, w, w, 0xFFC81D3A.toInt(), 0xFFFF8AA0.toInt(), 0xFF540A18.toInt(), INK)
                }
                pb.rect(6, 21, 5, 5, 0xFF1F1B26.toInt())
                pb.px(9, 22, 0xFFE9C46A.toInt())
                pb.outlineOpaque(INK)
            }
            "roms_giant_maul" -> {
                // Heavy iron-studded giant's war club
                for (i in 0..13) {
                    val w = 2.0f + i * 0.25f
                    pb.ellipseShaded(7f + i, 24f - i, w, w, 0xFF6B4226.toInt(), 0xFF9E6B43.toInt(), 0xFF3A2110.toInt(), INK)
                }
                pb.ellipseShaded(21f, 10f, 6f, 6f, 0xFF5D6570.toInt(), 0xFFA6B0BD.toInt(), 0xFF2B3038.toInt(), INK)
                pb.px(18, 7, 0xFFFFF0A8.toInt())
                pb.px(24, 9, 0xFFFFF0A8.toInt())
                pb.px(22, 13, 0xFFFFF0A8.toInt())
                pb.outlineOpaque(INK)
            }
            "felt_wind_scarf" -> {
                // Flowing golden scarf with scarlet trim
                pb.roundedStone(7, 9, 18, 8, 0xFFE8B43C.toInt(), 0xFFFFE98A.toInt(), 0xFF996B16.toInt(), INK)
                pb.roundedStone(8, 16, 7, 10, 0xFFD9A12B.toInt(), 0xFFFFDC73.toInt(), 0xFF8C5E12.toInt(), INK)
                pb.roundedStone(18, 16, 6, 8, 0xFFE8B43C.toInt(), 0xFFFFE98A.toInt(), 0xFF996B16.toInt(), INK)
                pb.rect(8, 22, 7, 2, 0xFFD93B4E.toInt())
                pb.rect(18, 21, 6, 2, 0xFFD93B4E.toInt())
                pb.outlineOpaque(INK)
            }
            "witch_defier_signet" -> {
                // Silver-gold signet ring topped with radiant amethyst
                pb.ellipseShaded(16f, 18f, 8.5f, 7.5f, 0xFFC5CEDB.toInt(), 0xFFF2F6FC.toInt(), 0xFF6A7485.toInt(), INK)
                pb.ellipseShaded(16f, 19f, 4.2f, 3.6f, 0xFF1A1424.toInt(), 0xFF1A1424.toInt(), 0xFF1A1424.toInt(), INK)
                pb.ellipseShaded(16f, 10f, 5.2f, 4.4f, 0xFF9333EA.toInt(), 0xFFE9D5FF.toInt(), 0xFF4C1D95.toInt(), INK)
                pb.outlineOpaque(INK)
            }
            "zero_death_crown" -> {
                // Radiant golden crown with three sapphire & ruby jewels
                pb.rect(6, 17, 20, 7, 0xFFE6B43C.toInt())
                pb.rect(6, 11, 4, 7, 0xFFFFDC73.toInt())
                pb.rect(14, 8, 4, 10, 0xFFFFF3B0.toInt())
                pb.rect(22, 11, 4, 7, 0xFFFFDC73.toInt())
                pb.rect(10, 14, 4, 4, 0xFFD49E2A.toInt())
                pb.rect(18, 14, 4, 4, 0xFFD49E2A.toInt())
                pb.rect(15, 19, 2, 3, 0xFF38BDF8.toInt())
                pb.rect(9, 19, 2, 2, 0xFFF43F5E.toInt())
                pb.rect(21, 19, 2, 2, 0xFFF43F5E.toInt())
                pb.outlineOpaque(INK)
            }
            else -> {
                pb.ellipseShaded(16f, 16f, 8f, 8f, 0xFFE9C46A.toInt(), 0xFFFFF0A8.toInt(), 0xFF9C7228.toInt(), INK)
            }
        }
        return pb.toBitmap()
    }
}
