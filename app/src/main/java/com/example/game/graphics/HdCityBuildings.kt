package com.example.game.graphics

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import com.example.game.model.PropType
import kotlin.math.abs

/**
 * High-detail procedural 16-bit HD pixel-art renderer for the 12 new distinct medieval city
 * buildings, 4 specialty market stalls, and 6 city landmarks (all drawn with isAntiAlias = false
 * for crisp nearest-neighbor scaling via FilterQuality.None).
 *
 * Combined with the 3 bundled drawable buildings (BUILDING_RED_INN, BUILDING_BLUE_SHOP,
 * BUILDING_MANOR), Lugunica's Royal Plaza showcases 15 genuinely distinct building archetypes.
 */
object HdCityBuildings {

    private const val INK = 0xFF1F1918.toInt()
    private const val INK_SOFT = 0xFF2D2523.toInt()
    private const val TIMBER_DARK = 0xFF3E291A.toInt()
    private const val TIMBER_MID = 0xFF634229.toInt()
    private const val TIMBER_HI = 0xFF8A5E3B.toInt()
    private const val PLASTER_LIGHT = 0xFFE9DFCA.toInt()
    private const val PLASTER_SHADE = 0xFFCFC1A6.toInt()
    private const val WIN_GLOW_HI = 0xFFFFF0AE.toInt()
    private const val WIN_GLOW_MID = 0xFFF5B952.toInt()
    private const val WIN_DARK = 0xFF2C3448.toInt()
    private const val WIN_BLUE = 0xFF3B4F73.toInt()

    fun isCityAsset(type: PropType, variant: Int = 0): Boolean = when (type) {
        PropType.BUILDING_TERRACOTTA_TAVERN,
        PropType.BUILDING_SLATE_GUILD,
        PropType.BUILDING_CATHEDRAL_KEEP,
        PropType.BUILDING_BLUE_WATCHTOWER,
        PropType.BUILDING_BLACKSMITH_FORGE,
        PropType.BUILDING_TWIN_GABLE,
        PropType.BUILDING_STONE_BARRACKS,
        PropType.BUILDING_THATCHED_COTTAGE,
        PropType.BUILDING_CARVED_HALL,
        PropType.BUILDING_BROWN_COTTAGE,
        PropType.BUILDING_ARCH_GATEHOUSE,
        PropType.BUILDING_CLOCK_SPIRE,
        PropType.BUILDING_ROYAL_PALACE,
        PropType.BUILDING_GAZEBO_BLUE,
        PropType.FOUNTAIN_PLAZA,
        PropType.STALL_CARAVAN_WAGON,
        PropType.STALL_CANVAS_BOOTH,
        PropType.STALL_ARMORY_TENT,
        PropType.STALL_FLORIST_CANOPY,
        PropType.STALL_APPA_WAGON,
        PropType.STALL_TEA_PINK,
        PropType.STALL_AWNING_ORANGE,
        PropType.STATUE_WINGED,
        PropType.STATUE_LION,
        PropType.ROYAL_BANNER_BLUE,
        PropType.STONE_BALUSTRADE,
        PropType.FLOWERBED_RECT,
        PropType.GATE_ARCH_PIER,
        PropType.WISHING_WELL,
        PropType.TREE_PINE,
        PropType.TREE_CYPRESS,
        PropType.IRON_STREETLAMP,
        PropType.BRAZIER_PILLAR,
        PropType.HAY_WOODPILE -> true
        PropType.NOTICE_BOARD -> variant >= 1
        else -> false
    }

    fun isAnimatedCityAsset(type: PropType): Boolean =
        type == PropType.BUILDING_BLACKSMITH_FORGE ||
            type == PropType.BRAZIER_PILLAR ||
            type == PropType.FOUNTAIN_PLAZA ||
            type == PropType.ROYAL_BANNER_BLUE

    fun renderCityProp(type: PropType, animFrame: Int = 0, variant: Int = 0): Bitmap {
        val f = animFrame % 4
        return when (type) {
            PropType.BUILDING_TERRACOTTA_TAVERN -> renderTerracottaTavern()
            PropType.BUILDING_SLATE_GUILD -> renderSlateGuild()
            PropType.BUILDING_CATHEDRAL_KEEP -> renderCathedralKeep()
            PropType.BUILDING_BLUE_WATCHTOWER -> renderBlueWatchtower()
            PropType.BUILDING_BLACKSMITH_FORGE -> renderBlacksmithForge(f)
            PropType.BUILDING_TWIN_GABLE -> renderTwinGable()
            PropType.BUILDING_STONE_BARRACKS -> renderStoneBarracks()
            PropType.BUILDING_THATCHED_COTTAGE -> renderThatchedCottage()
            PropType.BUILDING_CARVED_HALL -> renderCarvedHall()
            PropType.BUILDING_BROWN_COTTAGE -> renderBrownCottage()
            PropType.BUILDING_ARCH_GATEHOUSE -> renderArchGatehouse()
            PropType.BUILDING_CLOCK_SPIRE -> renderClockSpire()
            PropType.BUILDING_ROYAL_PALACE -> renderRoyalPalace()
            PropType.BUILDING_GAZEBO_BLUE -> renderGazeboBlue(variant)
            PropType.FOUNTAIN_PLAZA -> renderCentralAngelFountain(f)
            PropType.STALL_CARAVAN_WAGON -> renderCaravanWagon()
            PropType.STALL_CANVAS_BOOTH -> renderCanvasBooth(variant)
            PropType.STALL_ARMORY_TENT -> renderArmoryTent()
            PropType.STALL_FLORIST_CANOPY -> renderFloristCanopy()
            PropType.STALL_APPA_WAGON -> renderAppaWagon()
            PropType.STALL_TEA_PINK -> renderPinkTeaStall()
            PropType.STALL_AWNING_ORANGE -> renderOrangeStoreAwning()
            PropType.STATUE_WINGED -> renderWingedStatue()
            PropType.STATUE_LION -> renderLionStatue()
            PropType.ROYAL_BANNER_BLUE -> renderRoyalBannerBlue(variant, f)
            PropType.STONE_BALUSTRADE -> renderStoneBalustrade()
            PropType.FLOWERBED_RECT -> renderFlowerbedRect(variant)
            PropType.GATE_ARCH_PIER -> renderGateArchPier()
            PropType.NOTICE_BOARD -> renderRoyalNoticeBoard()
            PropType.WISHING_WELL -> renderWishingWell()
            PropType.TREE_PINE -> renderPineTree()
            PropType.TREE_CYPRESS -> renderCypressTree()
            PropType.IRON_STREETLAMP -> renderIronStreetlamp()
            PropType.BRAZIER_PILLAR -> renderBrazierPillar(f)
            PropType.HAY_WOODPILE -> renderHayWoodpile()
            else -> Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888)
        }
    }

    private fun newBmp(w: Int, h: Int): Pair<Bitmap, Canvas> {
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        return b to Canvas(b)
    }

    private fun paint(color: Int = INK): Paint = Paint().apply {
        isAntiAlias = false
        isDither = false
        this.color = color
        style = Paint.Style.FILL
    }

    private fun rect(c: Canvas, p: Paint, x: Int, y: Int, w: Int, h: Int, col: Int) {
        p.color = col
        c.drawRect(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat(), p)
    }

    private fun boxed(c: Canvas, p: Paint, x: Int, y: Int, w: Int, h: Int, fill: Int, border: Int = INK) {
        rect(c, p, x, y, w, h, border)
        if (w > 2 && h > 2) rect(c, p, x + 1, y + 1, w - 2, h - 2, fill)
    }

    private fun drawShingledRoof(
        c: Canvas, p: Paint, x: Int, y: Int, w: Int, h: Int,
        base: Int, hi: Int, shade: Int, seam: Int, tileW: Int = 8, tileH: Int = 6
    ) {
        boxed(c, p, x, y, w, h, base, INK)
        // Ridge beam across top
        rect(c, p, x + 1, y + 1, w - 2, 3, hi)
        rect(c, p, x + 1, y + 4, w - 2, 1, seam)
        var row = 0
        var ry = y + 5
        while (ry < y + h - 2) {
            val rowH = minOf(tileH, y + h - 2 - ry)
            val offset = (row % 2) * (tileW / 2)
            var rx = x + 1 - offset
            var colIdx = 0
            while (rx < x + w - 1) {
                val tx0 = maxOf(x + 1, rx)
                val tx1 = minOf(x + w - 1, rx + tileW - 1)
                if (tx1 > tx0) {
                    val hash = ((row * 31 + colIdx * 17) and 7)
                    val tileCol = when {
                        hash == 0 || hash == 3 -> hi
                        hash == 2 || hash == 6 -> shade
                        else -> base
                    }
                    rect(c, p, tx0, ry, tx1 - tx0, rowH, tileCol)
                    if (rowH >= 3) rect(c, p, tx0, ry, tx1 - tx0, 1, hi)
                    rect(c, p, tx0, ry + rowH - 1, tx1 - tx0, 1, seam)
                    if (rx + tileW - 1 < x + w - 1) {
                        rect(c, p, rx + tileW - 1, ry, 1, rowH, seam)
                    }
                }
                rx += tileW
                colIdx++
            }
            ry += tileH
            row++
        }
        // Bottom eave cast shadow
        rect(c, p, x + 1, y + h - 3, w - 2, 2, shade)
        rect(c, p, x, y + h - 1, w, 1, INK)
    }

    private fun drawGableTriangle(
        c: Canvas, p: Paint, cx: Int, topY: Int, halfW: Int, h: Int,
        roofBase: Int, roofHi: Int, roofShade: Int, plaster: Int
    ) {
        for (i in 0 until h) {
            val span = ((i + 1) * halfW) / h.coerceAtLeast(1)
            val rowCol = if ((i / 4) % 2 == 0) roofBase else roofHi
            // Outer roof bargeboard
            rect(c, p, cx - span - 5, topY + i, 6, 1, if (i % 5 == 0) roofShade else rowCol)
            rect(c, p, cx + span - 1, topY + i, 6, 1, if (i % 5 == 0) roofShade else roofShade)
            rect(c, p, cx - span - 6, topY + i, 1, 1, INK)
            rect(c, p, cx + span + 5, topY + i, 1, 1, INK)
            // Inner plaster triangle
            if (span > 2) {
                rect(c, p, cx - span + 1, topY + i, (span - 1) * 2, 1, if (i < 5) PLASTER_SHADE else plaster)
            }
        }
        // Timber rafters & truss inside gable
        rect(c, p, cx - 2, topY + 6, 4, h - 6, TIMBER_MID)
        rect(c, p, cx - halfW / 2, topY + h / 2, halfW, 3, TIMBER_MID)
        for (k in 0 until h / 2) {
            val dx = (k * (halfW - 6)) / (h / 2).coerceAtLeast(1)
            rect(c, p, cx - dx - 1, topY + h - k - 1, 2, 2, TIMBER_DARK)
            rect(c, p, cx + dx - 1, topY + h - k - 1, 2, 2, TIMBER_DARK)
        }
        rect(c, p, cx - halfW - 3, topY + h, (halfW + 3) * 2, 3, TIMBER_DARK)
    }

    private fun drawStoneWall(
        c: Canvas, p: Paint, x: Int, y: Int, w: Int, h: Int,
        base: Int, hi: Int, shade: Int, mortar: Int, bw: Int = 10, bh: Int = 6
    ) {
        boxed(c, p, x, y, w, h, mortar, INK)
        var row = 0
        var ry = y + 1
        while (ry < y + h - 1) {
            val rh = minOf(bh - 1, y + h - 1 - ry)
            val off = (row % 2) * (bw / 2)
            var rx = x + 1 - off
            var ci = 0
            while (rx < x + w - 1) {
                val x0 = maxOf(x + 1, rx)
                val x1 = minOf(x + w - 1, rx + bw - 1)
                if (x1 > x0) {
                    val v = (row * 19 + ci * 29) and 7
                    val col = when {
                        v == 0 || v == 5 -> hi
                        v == 2 || v == 7 -> shade
                        else -> base
                    }
                    rect(c, p, x0, ry, x1 - x0, rh, col)
                    if (rh >= 3) rect(c, p, x0, ry, x1 - x0, 1, hi)
                }
                rx += bw
                ci++
            }
            ry += bh
            row++
        }
    }

    private fun drawWindow(
        c: Canvas, p: Paint, x: Int, y: Int, w: Int, h: Int,
        lit: Boolean = true, shutters: Boolean = false
    ) {
        if (shutters) {
            boxed(c, p, x - 3, y, 3, h, TIMBER_MID, INK)
            boxed(c, p, x + w, y, 3, h, TIMBER_MID, INK)
        }
        boxed(c, p, x, y, w, h, TIMBER_DARK, INK)
        val glass = if (lit) WIN_GLOW_MID else WIN_DARK
        val glassHi = if (lit) WIN_GLOW_HI else WIN_BLUE
        rect(c, p, x + 2, y + 2, w - 4, h - 4, glass)
        rect(c, p, x + 2, y + 2, (w - 4).coerceAtLeast(1), ((h - 4) / 2).coerceAtLeast(1), glassHi)
        // Mullion crossbars
        rect(c, p, x + w / 2, y + 1, 1, h - 2, TIMBER_DARK)
        rect(c, p, x + 1, y + h / 2, w - 2, 1, TIMBER_DARK)
        // Sill
        rect(c, p, x - 1, y + h, w + 2, 2, TIMBER_HI)
        rect(c, p, x - 1, y + h + 2, w + 2, 1, INK)
    }

    private fun drawFlowerBox(c: Canvas, p: Paint, x: Int, y: Int, w: Int, pink: Boolean = true) {
        boxed(c, p, x, y + 2, w, 5, TIMBER_MID, INK)
        rect(c, p, x + 1, y, w - 2, 3, 0xFF2E6B38.toInt())
        rect(c, p, x + 2, y + 1, w - 4, 2, 0xFF47944C.toInt())
        val f1 = if (pink) 0xFFFF6B9E.toInt() else 0xFF66C8FF.toInt()
        val f2 = if (pink) 0xFFFFD86B.toInt() else 0xFFFF96B8.toInt()
        var fx = x + 2
        var i = 0
        while (fx < x + w - 2) {
            rect(c, p, fx, y - 1 + (i % 2), 2, 2, if (i % 2 == 0) f1 else f2)
            fx += 4
            i++
        }
    }

    private fun drawDoor(c: Canvas, p: Paint, x: Int, y: Int, w: Int, h: Int, wood: Int, arched: Boolean = false) {
        if (arched) {
            rect(c, p, x + 2, y, w - 4, 2, INK)
            rect(c, p, x + 1, y + 2, w - 2, 2, INK)
            rect(c, p, x, y + 4, w, h - 4, INK)
            rect(c, p, x + 2, y + 2, w - 4, 2, wood)
            rect(c, p, x + 1, y + 4, w - 2, h - 5, wood)
        } else {
            boxed(c, p, x, y, w, h, wood, INK)
        }
        // Vertical planks
        var px = x + 4
        while (px < x + w - 2) {
            rect(c, p, px, y + 3, 1, h - 4, INK_SOFT)
            px += 4
        }
        // Iron hinges & ring handle
        rect(c, p, x + 2, y + 6, w - 4, 2, 0xFF3A3F4B.toInt())
        rect(c, p, x + 2, y + h - 8, w - 4, 2, 0xFF3A3F4B.toInt())
        rect(c, p, x + w - 5, y + h / 2, 2, 2, 0xFFE6C25A.toInt())
    }

    private fun drawDormer(c: Canvas, p: Paint, cx: Int, y: Int, w: Int, roofBase: Int, roofHi: Int, lit: Boolean = false) {
        val hw = w / 2
        for (i in 0..8) {
            val sp = (i * (hw + 2)) / 8
            rect(c, p, cx - sp - 1, y + i, (sp + 1) * 2, 1, if (i % 2 == 0) roofHi else roofBase)
            rect(c, p, cx - sp - 2, y + i, 1, 1, INK)
            rect(c, p, cx + sp + 1, y + i, 1, 1, INK)
        }
        boxed(c, p, cx - hw + 1, y + 8, w - 2, 11, TIMBER_MID, INK)
        drawWindow(c, p, cx - hw + 3, y + 10, w - 6, 7, lit = lit)
    }

    private fun drawChimney(c: Canvas, p: Paint, x: Int, y: Int, w: Int, h: Int, stone: Boolean = true) {
        val base = if (stone) 0xFF838C96.toInt() else 0xFF9C4D3B.toInt()
        val hi = if (stone) 0xFFA7B0BA.toInt() else 0xFFBC6A54.toInt()
        val sh = if (stone) 0xFF5C646E.toInt() else 0xFF6E3226.toInt()
        drawStoneWall(c, p, x, y + 3, w, h - 3, base, hi, sh, INK_SOFT, 6, 4)
        boxed(c, p, x - 2, y, w + 4, 4, hi, INK)
        rect(c, p, x + 2, y - 2, 3, 2, sh)
        if (w >= 12) rect(c, p, x + w - 5, y - 2, 3, 2, sh)
    }

    private fun drawIvy(c: Canvas, p: Paint, x: Int, y: Int, w: Int, h: Int) {
        for (row in 0 until h step 3) {
            val spread = (w * (h - row * 0.45f) / h).toInt().coerceAtLeast(4)
            for (col in 0 until spread step 3) {
                val hash = (row * 13 + col * 7) % 5
                if (hash != 4) {
                    val colHex = when (hash) {
                        0 -> 0xFF215E46.toInt()
                        1 -> 0xFF33855F.toInt()
                        2 -> 0xFF4CA874.toInt()
                        else -> 0xFF1A4737.toInt()
                    }
                    rect(c, p, x + col + (row % 2), y + row, 3, 3, colHex)
                }
            }
        }
    }

    private fun drawFlame(c: Canvas, p: Paint, cx: Int, baseY: Int, r: Int, f: Int) {
        val sway = when (f % 4) {
            1 -> -1
            3 -> 1
            else -> 0
        }
        val hBoost = if (f % 2 == 0) 2 else 0
        rect(c, p, cx - r, baseY - r, r * 2, r + 1, 0xFFD93E1A.toInt())
        rect(c, p, cx - r + 1 + sway, baseY - r - 4 - hBoost, r * 2 - 2, 5 + hBoost, 0xFFFF7A1C.toInt())
        rect(c, p, cx - r + 2, baseY - r + 1, (r - 2) * 2, r - 1, 0xFFFFB82E.toInt())
        rect(c, p, cx - 2 + sway, baseY - r - 6 - hBoost, 4, 4, 0xFFFFCE42.toInt())
        rect(c, p, cx - 2, baseY - r + 2, 4, (r - 3).coerceAtLeast(2), 0xFFFFF6B3.toInt())
    }

    // -------------------------------------------------------------------------
    // 1. Terracotta Timber Tavern (Ref 1 left)
    // -------------------------------------------------------------------------
    private fun renderTerracottaTavern(): Bitmap {
        val (b, c) = newBmp(144, 144)
        val p = paint()
        // Main terracotta tiled roof
        drawShingledRoof(c, p, 10, 10, 124, 52, 0xFFC85E33.toInt(), 0xFFE38352.toInt(), 0xFF983E1E.toInt(), 0xFF5D2310.toInt(), 9, 6)
        drawDormer(c, p, 36, 18, 22, 0xFF8B3B1E.toInt(), 0xFFBA5832.toInt(), false)
        drawDormer(c, p, 108, 18, 22, 0xFF8B3B1E.toInt(), 0xFFBA5832.toInt(), false)
        // Upper right wing plaster & wood facade
        boxed(c, p, 12, 60, 120, 74, PLASTER_LIGHT, INK)
        // Shadow under roof eave
        rect(c, p, 13, 61, 118, 5, PLASTER_SHADE)
        // Protruding front left gable wing
        drawGableTriangle(c, p, 56, 36, 40, 32, 0xFFC85E33.toInt(), 0xFFE38352.toInt(), 0xFF8C3618.toInt(), PLASTER_LIGHT)
        drawChimney(c, p, 52, 26, 14, 18, stone = true)
        // Timber framing beams
        rect(c, p, 12, 68, 120, 4, TIMBER_MID)
        rect(c, p, 12, 100, 120, 5, TIMBER_MID)
        rect(c, p, 12, 104, 120, 2, TIMBER_DARK)
        for (bx in listOf(12, 34, 56, 78, 96, 114, 128)) {
            rect(c, p, bx, 68, 4, 66, TIMBER_MID)
            rect(c, p, bx, 68, 1, 66, TIMBER_DARK)
        }
        // Stone plinth foundation
        drawStoneWall(c, p, 12, 126, 120, 10, 0xFF7B7F85.toInt(), 0xFF9CA0A6.toInt(), 0xFF585C63.toInt(), INK_SOFT, 8, 5)
        // Upper windows + flowerboxes
        drawWindow(c, p, 40, 75, 14, 17, lit = false)
        drawWindow(c, p, 62, 75, 14, 17, lit = false)
        drawFlowerBox(c, p, 38, 92, 38, pink = true)
        drawWindow(c, p, 101, 74, 12, 17, lit = false)
        drawWindow(c, p, 116, 74, 11, 17, lit = false)
        // Glowing lower tavern windows
        drawWindow(c, p, 18, 108, 14, 16, lit = true)
        drawWindow(c, p, 39, 108, 15, 16, lit = true)
        drawFlowerBox(c, p, 38, 123, 17, pink = true)
        drawWindow(c, p, 81, 108, 13, 16, lit = true)
        // Oak front tavern door
        drawDoor(c, p, 61, 108, 15, 27, 0xFF8A603B.toInt())
        // Hanging Beer Mug Signboard on right wing
        rect(c, p, 98, 98, 16, 2, INK)
        boxed(c, p, 101, 100, 13, 14, 0xFF3E291A.toInt(), INK)
        rect(c, p, 104, 104, 6, 7, 0xFFF2B63D.toInt())
        rect(c, p, 104, 102, 7, 3, 0xFFFFFAF0.toInt())
        rect(c, p, 110, 105, 2, 4, 0xFFD9D9D9.toInt())
        // Barrels on right side
        boxed(c, p, 116, 118, 12, 16, 0xFF7C512D.toInt(), INK)
        rect(c, p, 117, 122, 10, 2, 0xFF3C4048.toInt())
        rect(c, p, 117, 129, 10, 2, 0xFF3C4048.toInt())
        // Leaning wooden wagon wheel on left corner
        for (a in -9..9) for (d in -9..9) {
            val r2 = a * a + d * d
            if (r2 in 56..86) rect(c, p, 14 + a, 124 + d, 1, 1, if (r2 > 76) INK else TIMBER_MID)
            else if (r2 < 6) rect(c, p, 14 + a, 124 + d, 1, 1, TIMBER_HI)
        }
        rect(c, p, 6, 124, 16, 1, TIMBER_DARK)
        rect(c, p, 14, 116, 1, 16, TIMBER_DARK)
        return b
    }

    // -------------------------------------------------------------------------
    // 2. Dark Slate Notary & Justice Guild Rowhouse (Ref 1 center)
    // -------------------------------------------------------------------------
    private fun renderSlateGuild(): Bitmap {
        val (b, c) = newBmp(160, 136)
        val p = paint()
        // Side tan canvas awning on left
        boxed(c, p, 4, 72, 20, 32, 0xFFD1BE9B.toInt(), INK)
        rect(c, p, 5, 73, 18, 4, 0xFFE6D6B8.toInt())
        rect(c, p, 6, 104, 3, 24, TIMBER_DARK)
        boxed(c, p, 10, 112, 11, 15, 0xFF7D5432.toInt(), INK)
        // Left slate roof (taller)
        drawShingledRoof(c, p, 22, 16, 62, 62, 0xFF4A5468.toInt(), 0xFF66738C.toInt(), 0xFF323A4A.toInt(), 0xFF202530.toInt(), 9, 6)
        drawDormer(c, p, 46, 28, 20, 0xFF374052.toInt(), 0xFF67758F.toInt(), false)
        drawDormer(c, p, 46, 52, 20, 0xFF374052.toInt(), 0xFF67758F.toInt(), false)
        // Right slate roof (stepped)
        drawShingledRoof(c, p, 82, 30, 58, 48, 0xFF444E61.toInt(), 0xFF5D6A82.toInt(), 0xFF2E3545.toInt(), 0xFF1E232E.toInt(), 8, 6)
        drawChimney(c, p, 112, 20, 15, 22, stone = true)
        rect(c, p, 114, 17, 4, 4, 0xFF9C4D3B.toInt())
        rect(c, p, 121, 17, 4, 4, 0xFF9C4D3B.toInt())
        // Side crates awning on right
        boxed(c, p, 138, 68, 18, 34, 0xFFC5B190.toInt(), INK)
        rect(c, p, 152, 102, 3, 25, TIMBER_DARK)
        boxed(c, p, 139, 106, 13, 20, 0xFF8C623B.toInt(), INK)
        // Timber & dark plaster facades
        boxed(c, p, 22, 78, 118, 50, 0xFF7B6452.toInt(), INK)
        rect(c, p, 22, 78, 118, 5, TIMBER_DARK)
        drawStoneWall(c, p, 22, 116, 118, 12, 0xFF6C727D.toInt(), 0xFF8A919E.toInt(), 0xFF4D525C.toInt(), INK_SOFT, 8, 5)
        // Vertical timber pilasters
        for (bx in listOf(22, 42, 62, 82, 108, 136)) rect(c, p, bx, 78, 4, 48, TIMBER_DARK)
        // Glowing left mullioned windows
        drawWindow(c, p, 27, 88, 13, 18, lit = true)
        drawWindow(c, p, 47, 88, 13, 18, lit = true)
        drawWindow(c, p, 67, 88, 13, 18, lit = true)
        drawFlowerBox(c, p, 26, 107, 54, pink = false)
        // Crimson notary door
        drawDoor(c, p, 90, 92, 15, 34, 0xFFA82C2C.toInt())
        // Right leaded lattice window + blue flowerbox
        drawWindow(c, p, 115, 92, 18, 16, lit = false)
        drawFlowerBox(c, p, 113, 110, 22, pink = false)
        // Hanging Scroll Sign (above left of red door)
        boxed(c, p, 84, 80, 11, 11, TIMBER_MID, INK)
        rect(c, p, 87, 82, 5, 7, 0xFFF2E2BE.toInt())
        // Hanging Golden Scales of Justice Sign
        boxed(c, p, 114, 80, 14, 10, TIMBER_DARK, INK)
        rect(c, p, 120, 82, 2, 6, 0xFFFFD86B.toInt())
        rect(c, p, 116, 83, 10, 1, 0xFFFFD86B.toInt())
        rect(c, p, 116, 85, 3, 2, 0xFFE5B842.toInt())
        rect(c, p, 123, 85, 3, 2, 0xFFE5B842.toInt())
        // Cascading lush green ivy down middle roof seam
        drawIvy(c, p, 64, 56, 22, 46)
        // Wooden bench out front
        boxed(c, p, 44, 122, 34, 6, 0xFF8B5E3A.toInt(), INK)
        return b
    }

    // -------------------------------------------------------------------------
    // 3. Gothic Cathedral / Royal Keep Gatehouse (Ref 1 top)
    // -------------------------------------------------------------------------
    private fun renderCathedralKeep(): Bitmap {
        val (b, c) = newBmp(160, 148)
        val p = paint()
        // Crenelated top stone parapet
        drawStoneWall(c, p, 10, 16, 140, 124, 0xFF8E9AA6.toInt(), 0xFFB0BCC8.toInt(), 0xFF6B7785.toInt(), 0xFF3E4752.toInt(), 12, 8)
        for (mx in 10 until 150 step 18) {
            drawStoneWall(c, p, mx, 6, 12, 12, 0xFF99A5B2.toInt(), 0xFFBAC6D2.toInt(), 0xFF707C8A.toInt(), 0xFF3E4752.toInt(), 6, 6)
        }
        // Central protruding royal gate tower
        drawStoneWall(c, p, 54, 12, 52, 128, 0xFF97A3B0.toInt(), 0xFFBBC7D4.toInt(), 0xFF717D8B.toInt(), 0xFF3E4752.toInt(), 10, 7)
        // Steep twin stained-glass Gothic lancet windows (left & right wings)
        for (wx in listOf(20, 36, 110, 126)) {
            rect(c, p, wx + 2, 32, 10, 4, INK)
            rect(c, p, wx, 36, 14, 54, INK)
            rect(c, p, wx + 2, 35, 10, 52, 0xFF2B3554.toInt())
            rect(c, p, wx + 4, 38, 6, 18, 0xFF465C94.toInt())
            rect(c, p, wx + 6, 35, 2, 52, 0xFF7D8A99.toInt())
            rect(c, p, wx + 2, 54, 10, 2, 0xFF7D8A99.toInt())
            rect(c, p, wx + 2, 72, 10, 2, 0xFF7D8A99.toInt())
            // Stained glass gold & ruby hints
            rect(c, p, wx + 4, 42, 2, 4, 0xFFD9A84E.toInt())
            rect(c, p, wx + 8, 42, 2, 4, 0xFF9E4466.toInt())
        }
        // Royal Purple Dragon Crest Banner in center
        rect(c, p, 66, 22, 28, 3, 0xFFD8B254.toInt())
        boxed(c, p, 68, 25, 24, 36, 0xFF6B4C8A.toInt(), INK)
        rect(c, p, 70, 27, 20, 32, 0xFF8360A6.toInt())
        // Swallowtail tip
        rect(c, p, 74, 61, 12, 4, 0xFF6B4C8A.toInt())
        rect(c, p, 78, 65, 4, 3, INK)
        // Dragon silhouette emblem
        rect(c, p, 76, 32, 8, 5, 0xFF3E2924.toInt())
        rect(c, p, 74, 37, 12, 11, 0xFF3E2924.toInt())
        rect(c, p, 78, 39, 4, 6, 0xFFE8C868.toInt())
        rect(c, p, 72, 48, 5, 7, 0xFF3E2924.toInt())
        rect(c, p, 83, 48, 5, 7, 0xFF3E2924.toInt())
        // Grand arched iron-banded cathedral double doors
        rect(c, p, 60, 78, 40, 62, 0xFF5A6573.toInt())
        drawDoor(c, p, 64, 82, 16, 56, 0xFF5D3D2B.toInt(), arched = true)
        drawDoor(c, p, 80, 82, 16, 56, 0xFF523525.toInt(), arched = true)
        // Gothic stone arch rose transom
        rect(c, p, 66, 76, 28, 6, 0xFF384254.toInt())
        rect(c, p, 76, 77, 8, 4, 0xFFD9B252.toInt())
        // Flickering golden wall sconces
        for (sx in listOf(16, 48, 108, 140)) {
            rect(c, p, sx, 94, 4, 8, 0xFF3A3F4B.toInt())
            drawFlame(c, p, sx + 2, 94, 3, 0)
        }
        // Creeping ivy around archway
        drawIvy(c, p, 96, 86, 12, 34)
        drawIvy(c, p, 52, 64, 10, 22)
        // Wide stone step apron
        boxed(c, p, 48, 136, 64, 8, 0xFFA2AEB8.toInt(), INK)
        return b
    }

    // -------------------------------------------------------------------------
    // 4. Cylindrical Conical Blue-Roof Watchtower (Ref 1 right)
    // -------------------------------------------------------------------------
    private fun renderBlueWatchtower(): Bitmap {
        val (b, c) = newBmp(96, 148)
        val p = paint()
        val cx = 48
        // Cylindrical stone tower body with radial lighting
        for (sy in 66..138) {
            val hw = if (sy < 74) 27 else 24
            for (sx in (cx - hw)..(cx + hw)) {
                val edge = abs(sx - cx)
                val col = when {
                    edge == hw -> INK
                    sx < cx - 10 -> 0xFFB0BAC4.toInt()
                    sx < cx + 4 -> 0xFF8F9AA6.toInt()
                    else -> 0xFF687380.toInt()
                }
                val isMortar = (sy % 8 == 0) || (((sx + ((sy / 8) % 2) * 6) % 12 == 0) && edge < hw)
                rect(c, p, sx, sy, 1, 1, if (isMortar && edge < hw) 0xFF47515C.toInt() else col)
            }
        }
        // Timber brackets / machicolations
        for (mx in (cx - 24)..(cx + 20) step 8) {
            boxed(c, p, mx, 68, 5, 7, 0xFF56606B.toInt(), INK)
        }
        // Narrow arrow slits
        boxed(c, p, cx - 2, 86, 5, 15, 0xFF1F242E.toInt(), 0xFF4E5763.toInt())
        boxed(c, p, cx - 13, 108, 4, 12, 0xFF1F242E.toInt(), 0xFF4E5763.toInt())
        boxed(c, p, cx + 10, 108, 4, 12, 0xFF1F242E.toInt(), 0xFF4E5763.toInt())
        // Steep conical teal-blue shingled roof
        val roofTop = 14
        val roofH = 56
        for (i in 0 until roofH) {
            val hw = ((i + 2) * 35) / roofH
            val isRowSeam = (i % 6 == 5)
            for (sx in (cx - hw)..(cx + hw)) {
                val edge = abs(sx - cx)
                val shingleV = (((sx + (i / 6) * 4) / 7) + i / 6) % 3
                val col = when {
                    edge == hw -> INK
                    isRowSeam -> 0xFF1A3A4A.toInt()
                    sx < cx - hw / 4 -> if (shingleV == 0) 0xFF66B5D1.toInt() else 0xFF4B94B0.toInt()
                    sx < cx + hw / 3 -> if (shingleV == 1) 0xFF4B94B0.toInt() else 0xFF34738C.toInt()
                    else -> 0xFF245266.toInt()
                }
                rect(c, p, sx, roofTop + i, 1, 1, col)
            }
        }
        rect(c, p, cx - 35, roofTop + roofH, 70, 2, INK)
        // Brass/iron finial spire
        rect(c, p, cx - 1, 3, 3, 12, 0xFF2B313B.toInt())
        rect(c, p, cx - 3, 8, 7, 2, 0xFFE5C158.toInt())
        return b
    }

    // -------------------------------------------------------------------------
    // 5. Open-Air Blacksmith Forge Hall (Ref 1 right) — Animated furnace!
    // -------------------------------------------------------------------------
    private fun renderBlacksmithForge(f: Int): Bitmap {
        val (b, c) = newBmp(160, 128)
        val p = paint()
        // Wide dark-brown shingled roof with timber vertical ribs
        drawShingledRoof(c, p, 6, 12, 148, 56, 0xFF6D5549.toInt(), 0xFF8B6F61.toInt(), 0xFF4E3B32.toInt(), 0xFF2D211C.toInt(), 10, 7)
        for (rx in listOf(42, 118)) rect(c, p, rx, 12, 4, 56, TIMBER_DARK)
        // Heavy central stone furnace chimney
        drawChimney(c, p, 72, 28, 18, 28, stone = true)
        // Stone & timber lower forge walls
        drawStoneWall(c, p, 8, 68, 36, 48, 0xFF6F7A82.toInt(), 0xFF8B97A0.toInt(), 0xFF515A61.toInt(), INK_SOFT, 8, 6)
        drawStoneWall(c, p, 116, 68, 36, 48, 0xFF6F7A82.toInt(), 0xFF8B97A0.toInt(), 0xFF515A61.toInt(), INK_SOFT, 8, 6)
        // Small armored slit windows on flanks
        boxed(c, p, 16, 78, 12, 12, 0xFF28303B.toInt(), 0xFF9EA8B0.toInt())
        boxed(c, p, 134, 78, 12, 12, 0xFF28303B.toInt(), 0xFF9EA8B0.toInt())
        // Open central timber-framed hearth bay
        boxed(c, p, 44, 68, 72, 48, 0xFF2A1D18.toInt(), INK)
        rect(c, p, 44, 68, 72, 5, TIMBER_MID)
        rect(c, p, 44, 68, 5, 48, TIMBER_MID)
        rect(c, p, 111, 68, 5, 48, TIMBER_MID)
        // Stone hearth bench & glowing furnace fire
        drawStoneWall(c, p, 52, 92, 56, 22, 0xFF7B7773.toInt(), 0xFF9B9690.toInt(), 0xFF585450.toInt(), INK_SOFT, 8, 6)
        rect(c, p, 58, 76, 44, 18, 0xFF45190D.toInt())
        rect(c, p, 62, 86, 36, 8, 0xFFB83214.toInt())
        drawFlame(c, p, 70, 92, 6, f)
        drawFlame(c, p, 80, 92, 7, (f + 1) % 4)
        drawFlame(c, p, 90, 92, 5, (f + 2) % 4)
        // Hanging Armor plaque (left) & Sword plaque (right)
        boxed(c, p, 30, 74, 15, 16, TIMBER_MID, INK)
        rect(c, p, 34, 77, 7, 9, 0xFFCBD4DE.toInt())
        rect(c, p, 32, 78, 2, 5, 0xFF98A4B3.toInt())
        rect(c, p, 41, 78, 2, 5, 0xFF98A4B3.toInt())
        boxed(c, p, 116, 74, 15, 16, TIMBER_MID, INK)
        for (k in 0..7) rect(c, p, 120 + k, 78 + k, 2, 2, 0xFFDCE4ED.toInt())
        // Anvil on heavy oak block & quench water barrel out front
        boxed(c, p, 48, 108, 14, 14, TIMBER_MID, INK)
        rect(c, p, 44, 102, 22, 6, 0xFF424852.toInt())
        rect(c, p, 46, 102, 18, 2, 0xFF7B8494.toInt())
        boxed(c, p, 98, 104, 14, 18, 0xFF78512E.toInt(), INK)
        rect(c, p, 100, 106, 10, 4, 0xFF3E94C4.toInt())
        // Weapon rack displaying 3 forged blades
        boxed(c, p, 122, 98, 24, 22, TIMBER_DARK, INK)
        for (sx in listOf(127, 134, 141)) {
            rect(c, p, sx, 94, 2, 20, 0xFFD4DCE6.toInt())
            rect(c, p, sx - 2, 100, 6, 2, 0xFFE5B84B.toInt())
        }
        return b
    }

    // -------------------------------------------------------------------------
    // 6. Tall Twin-Gable Timber Townhouses w/ Balcony & Stone Cellar (Ref 2 left)
    // -------------------------------------------------------------------------
    private fun renderTwinGable(): Bitmap {
        val (b, c) = newBmp(148, 152)
        val p = paint()
        // Rear roof fill
        drawShingledRoof(c, p, 8, 26, 132, 42, 0xFF8C532B.toInt(), 0xFFB87442.toInt(), 0xFF613618.toInt(), 0xFF381D0B.toInt(), 7, 6)
        // Twin dramatic front gables
        drawGableTriangle(c, p, 42, 8, 32, 48, 0xFF8C532B.toInt(), 0xFFB87442.toInt(), 0xFF5E3316.toInt(), PLASTER_LIGHT)
        drawGableTriangle(c, p, 106, 8, 32, 48, 0xFF8C532B.toInt(), 0xFFB87442.toInt(), 0xFF5E3316.toInt(), PLASTER_LIGHT)
        // Attic windows inside gables
        drawWindow(c, p, 35, 36, 14, 12, lit = false)
        drawWindow(c, p, 96, 36, 20, 12, lit = false)
        // Two upper timber-framed cream plaster stories
        boxed(c, p, 10, 56, 128, 54, PLASTER_LIGHT, INK)
        rect(c, p, 10, 82, 128, 4, TIMBER_MID)
        for (bx in listOf(10, 32, 52, 72, 92, 114, 134)) rect(c, p, bx, 56, 4, 54, TIMBER_MID)
        // Decorative diagonal X timber bracing
        for (k in 0..16) {
            rect(c, p, 15 + k, 61 + k, 2, 2, TIMBER_MID)
            rect(c, p, 31 - k, 61 + k, 2, 2, TIMBER_MID)
            rect(c, p, 77 + k, 61 + k, 2, 2, TIMBER_MID)
            rect(c, p, 91 - k, 61 + k, 2, 2, TIMBER_MID)
        }
        // Story 2 windows & Story 1 balcony doors
        drawWindow(c, p, 36, 62, 12, 15, lit = true)
        drawWindow(c, p, 56, 62, 12, 15, lit = false)
        drawWindow(c, p, 96, 62, 14, 16, lit = true)
        drawDoor(c, p, 16, 88, 12, 20, 0xFF8A5D36.toInt())
        drawWindow(c, p, 36, 90, 12, 12, lit = true)
        drawWindow(c, p, 96, 90, 12, 12, lit = false)
        drawDoor(c, p, 118, 88, 12, 20, 0xFF8A5D36.toInt())
        // Full-width projecting wooden balcony balustrade
        boxed(c, p, 4, 106, 140, 12, TIMBER_DARK, INK)
        rect(c, p, 5, 107, 138, 2, TIMBER_HI)
        for (px in 8 until 140 step 6) rect(c, p, px, 109, 2, 7, TIMBER_HI)
        // Rough fieldstone vaulted cellar beneath balcony
        drawStoneWall(c, p, 10, 118, 128, 28, 0xFF87887F.toInt(), 0xFFA8A99F.toInt(), 0xFF5D5E57.toInt(), 0xFF33342F.toInt(), 9, 6)
        // Wooden support posts & stored cellar barrels
        for (px in listOf(12, 46, 72, 102, 132)) rect(c, p, px, 118, 4, 28, TIMBER_MID)
        boxed(c, p, 22, 124, 12, 18, 0xFF8A5A32.toInt(), INK)
        rect(c, p, 23, 129, 10, 2, 0xFF3A3D45.toInt())
        boxed(c, p, 80, 126, 12, 16, 0xFF7D502B.toInt(), INK)
        boxed(c, p, 86, 120, 10, 10, 0xFF9C6D3E.toInt(), INK)
        // Cellar arrow slits
        boxed(c, p, 56, 125, 6, 12, 0xFF1A1B20.toInt(), 0xFF4A4B44.toInt())
        boxed(c, p, 114, 125, 6, 12, 0xFF1A1B20.toInt(), 0xFF4A4B44.toInt())
        return b
    }

    // -------------------------------------------------------------------------
    // 7. Fortified Fieldstone Barracks / Keep Residence (Ref 2 center)
    // -------------------------------------------------------------------------
    private fun renderStoneBarracks(): Bitmap {
        val (b, c) = newBmp(128, 144)
        val p = paint()
        drawShingledRoof(c, p, 10, 8, 108, 42, 0xFF7D4B28.toInt(), 0xFFA3683B.toInt(), 0xFF573219.toInt(), 0xFF331B0B.toInt(), 8, 6)
        // Overhanging upper timber gallery
        boxed(c, p, 12, 48, 104, 24, PLASTER_LIGHT, INK)
        rect(c, p, 12, 48, 104, 3, TIMBER_DARK)
        rect(c, p, 12, 68, 104, 4, TIMBER_MID)
        for (bx in listOf(12, 38, 62, 88, 112)) rect(c, p, bx, 48, 4, 24, TIMBER_MID)
        drawWindow(c, p, 18, 53, 16, 12, lit = true)
        drawWindow(c, p, 43, 53, 16, 12, lit = false)
        drawWindow(c, p, 68, 53, 16, 12, lit = true)
        drawWindow(c, p, 94, 53, 16, 12, lit = false)
        // Heavy fieldstone fortress walls
        drawStoneWall(c, p, 14, 72, 100, 64, 0xFF8B8D84.toInt(), 0xFFACAEA5.toInt(), 0xFF63655D.toInt(), 0xFF343530.toInt(), 10, 7)
        // Corner quoins
        for (qy in 72..130 step 10) {
            boxed(c, p, 14, qy, 8, 8, 0xFFA2A49C.toInt(), 0xFF3C3D38.toInt())
            boxed(c, p, 106, qy, 8, 8, 0xFF7B7D75.toInt(), 0xFF3C3D38.toInt())
        }
        // Narrow arched Gothic arrow slits
        for (ay in listOf(82, 102)) {
            boxed(c, p, 34, ay, 8, 14, 0xFF1A1C22.toInt(), 0xFF50524C.toInt())
            boxed(c, p, 86, ay, 8, 14, 0xFF1A1C22.toInt(), 0xFF50524C.toInt())
        }
        boxed(c, p, 60, 82, 8, 16, 0xFF1A1C22.toInt(), 0xFF50524C.toInt())
        // Arched iron-studded oak barracks door
        drawDoor(c, p, 52, 106, 24, 30, 0xFF6E4424.toInt(), arched = true)
        // Twin mounted knight shields
        boxed(c, p, 34, 118, 10, 12, 0xFF345985.toInt(), 0xFFD9C06C.toInt())
        boxed(c, p, 84, 118, 10, 12, 0xFF8A2C36.toInt(), 0xFFD9C06C.toInt())
        return b
    }

    // -------------------------------------------------------------------------
    // 8. Golden Thatched-Roof Bakery Cottage (Ref 4 bottom-right)
    // -------------------------------------------------------------------------
    private fun renderThatchedCottage(): Bitmap {
        val (b, c) = newBmp(136, 128)
        val p = paint()
        // Thick golden straw thatched roof with vertical combed strands
        boxed(c, p, 10, 16, 116, 56, 0xFFD6AE49.toInt(), INK)
        for (rx in 12 until 124 step 3) {
            val hVar = ((rx * 13) % 5)
            val col = when (hVar) {
                0 -> 0xFFF2D272.toInt()
                1, 3 -> 0xFFD8B04A.toInt()
                else -> 0xFFB0882C.toInt()
            }
            rect(c, p, rx, 20, 2, 50, col)
            // Scalloped shaggy straw overhang
            rect(c, p, rx, 70, 2, 3 + (rx % 3), if (rx % 2 == 0) 0xFFB0882C.toInt() else 0xFF8C691E.toInt())
        }
        // Layered straw tier shadows
        rect(c, p, 11, 38, 114, 2, 0xFF946E1E.toInt())
        rect(c, p, 11, 56, 114, 2, 0xFF946E1E.toInt())
        // Woven ridge bind across peak
        rect(c, p, 12, 15, 112, 6, 0xFFE8C45E.toInt())
        for (bx in 16 until 120 step 10) {
            rect(c, p, bx, 14, 3, 8, 0xFF7D5A1C.toInt())
            rect(c, p, bx + 4, 16, 2, 6, 0xFF7D5A1C.toInt())
        }
        // Side gable bulge (like Ref 4 thatched cottage)
        drawGableTriangle(c, p, 46, 36, 26, 28, 0xFFD6AE49.toInt(), 0xFFF2D272.toInt(), 0xFFA67E26.toInt(), PLASTER_LIGHT)
        drawChimney(c, p, 94, 8, 15, 24, stone = false)
        // Warm cream cottage walls
        boxed(c, p, 16, 72, 104, 48, 0xFFEDE2C9.toInt(), INK)
        rect(c, p, 16, 72, 104, 4, TIMBER_MID)
        for (bx in listOf(16, 40, 68, 94, 116)) rect(c, p, bx, 72, 4, 48, TIMBER_MID)
        drawStoneWall(c, p, 16, 110, 104, 10, 0xFF8D8170.toInt(), 0xFFA99D8C.toInt(), 0xFF665C4E.toInt(), INK_SOFT, 8, 5)
        // Cozy glowing hearth windows + flowerboxes
        drawWindow(c, p, 23, 82, 14, 15, lit = true, shutters = true)
        drawFlowerBox(c, p, 22, 98, 16, pink = true)
        drawWindow(c, p, 75, 82, 15, 15, lit = true, shutters = true)
        drawFlowerBox(c, p, 74, 98, 17, pink = true)
        drawWindow(c, p, 101, 84, 12, 13, lit = true)
        // Arched wooden bakery door
        drawDoor(c, p, 47, 86, 18, 33, 0xFF8C5D34.toInt(), arched = true)
        // Hanging bread loaf sign
        boxed(c, p, 64, 78, 11, 9, TIMBER_DARK, INK)
        rect(c, p, 66, 80, 7, 4, 0xFFE6A94C.toInt())
        return b
    }

    // -------------------------------------------------------------------------
    // 9. Sunlit Grand Carved Mercantile Hall (Ref 3 right)
    // -------------------------------------------------------------------------
    private fun renderCarvedHall(): Bitmap {
        val (b, c) = newBmp(160, 138)
        val p = paint()
        // Bright sunlit terracotta tile roof w/ twin dormers
        drawShingledRoof(c, p, 6, 8, 148, 54, 0xFFCC502C.toInt(), 0xFFEA7D50.toInt(), 0xFF943318.toInt(), 0xFF5A1D0D.toInt(), 8, 6)
        drawChimney(c, p, 30, 4, 14, 18, stone = true)
        drawDormer(c, p, 92, 16, 22, 0xFFA33C1D.toInt(), 0xFFEB8054.toInt(), false)
        drawDormer(c, p, 130, 16, 22, 0xFFA33C1D.toInt(), 0xFFEB8054.toInt(), false)
        // Upper dark-beam gallery
        boxed(c, p, 10, 62, 140, 20, PLASTER_LIGHT, INK)
        for (wx in listOf(22, 48, 74, 100, 126)) drawWindow(c, p, wx, 64, 16, 14, lit = false)
        // Ornate golden carved timber fascia frieze (signature Ref 3 look!)
        boxed(c, p, 8, 78, 144, 14, 0xFF6B421E.toInt(), INK)
        rect(c, p, 9, 79, 142, 2, 0xFFD9A352.toInt())
        rect(c, p, 9, 89, 142, 2, 0xFFD9A352.toInt())
        for (fx in 12 until 148 step 8) {
            rect(c, p, fx, 82, 4, 5, 0xFFC28A3C.toInt())
            rect(c, p, fx + 1, 83, 2, 3, 0xFFF0C473.toInt())
        }
        // Lush red & gold flowerboxes anchored to carved frieze
        drawFlowerBox(c, p, 46, 76, 26, pink = true)
        drawFlowerBox(c, p, 90, 76, 26, pink = true)
        // Sunlit ground floor arcade
        boxed(c, p, 12, 92, 136, 38, 0xFFF2E8D5.toInt(), INK)
        for (bx in listOf(12, 42, 72, 104, 144)) rect(c, p, bx, 92, 4, 38, 0xFF87552B.toInt())
        drawWindow(c, p, 19, 98, 19, 20, lit = true)
        drawFlowerBox(c, p, 18, 117, 21, pink = true)
        drawDoor(c, p, 50, 98, 18, 32, 0xFF7D4B24.toInt(), arched = true)
        drawWindow(c, p, 79, 98, 20, 20, lit = true)
        drawWindow(c, p, 112, 98, 26, 20, lit = true)
        drawFlowerBox(c, p, 112, 117, 26, pink = false)
        // Hanging wine/guild crest shield on left corner
        boxed(c, p, 4, 88, 11, 13, 0xFF8C5528.toInt(), INK)
        rect(c, p, 8, 91, 3, 7, 0xFFF0C968.toInt())
        return b
    }

    // -------------------------------------------------------------------------
    // 10. Steep Brown-Shingle Narrow Alley Cottage (Ref 2/4)
    // -------------------------------------------------------------------------
    private fun renderBrownCottage(): Bitmap {
        val (b, c) = newBmp(116, 132)
        val p = paint()
        drawShingledRoof(c, p, 14, 18, 88, 46, 0xFF6B4226.toInt(), 0xFF8F5C38.toInt(), 0xFF472A16.toInt(), 0xFF28160B.toInt(), 7, 5)
        drawGableTriangle(c, p, 46, 8, 28, 44, 0xFF6B4226.toInt(), 0xFF94613C.toInt(), 0xFF472A16.toInt(), PLASTER_LIGHT)
        drawChimney(c, p, 82, 10, 12, 18, stone = true)
        // Upper timber loft
        boxed(c, p, 16, 52, 84, 34, PLASTER_LIGHT, INK)
        for (bx in listOf(16, 44, 72, 96)) rect(c, p, bx, 52, 4, 34, TIMBER_DARK)
        drawWindow(c, p, 24, 60, 15, 16, lit = true, shutters = true)
        drawWindow(c, p, 52, 60, 15, 16, lit = false)
        drawWindow(c, p, 79, 60, 13, 16, lit = true)
        // Rough stone ground story
        drawStoneWall(c, p, 16, 86, 84, 38, 0xFF7D7E76.toInt(), 0xFF9C9D95.toInt(), 0xFF595A53.toInt(), 0xFF2D2E29.toInt(), 8, 6)
        drawDoor(c, p, 26, 94, 18, 30, 0xFF6B4326.toInt())
        drawWindow(c, p, 58, 96, 22, 16, lit = true)
        drawFlowerBox(c, p, 57, 113, 24, pink = false)
        return b
    }

    // -------------------------------------------------------------------------
    // 11. Stone Courtyard Archway Gatehouse (Ref 4 upper-right)
    // -------------------------------------------------------------------------
    private fun renderArchGatehouse(): Bitmap {
        val (b, c) = newBmp(140, 128)
        val p = paint()
        // Twin flanking crenelated turrets + shingled turret roof
        drawShingledRoof(c, p, 16, 8, 108, 32, 0xFF7D4830.toInt(), 0xFFA66444.toInt(), 0xFF542E1D.toInt(), 0xFF2E180E.toInt(), 8, 5)
        // Timber watch gallery
        boxed(c, p, 18, 40, 104, 22, 0xFFD9CEB8.toInt(), INK)
        for (bx in listOf(18, 44, 68, 92, 118)) rect(c, p, bx, 40, 4, 22, TIMBER_DARK)
        drawWindow(c, p, 26, 45, 13, 12, lit = true)
        drawWindow(c, p, 51, 45, 13, 12, lit = true)
        drawWindow(c, p, 75, 45, 13, 12, lit = true)
        drawWindow(c, p, 100, 45, 13, 12, lit = false)
        // Dressed limestone gate wall
        drawStoneWall(c, p, 10, 62, 120, 60, 0xFF969A94.toInt(), 0xFFB8BCB6.toInt(), 0xFF6E726C.toInt(), 0xFF3A3D38.toInt(), 11, 7)
        // Recessed stone vault archway w/ iron portcullis teeth
        rect(c, p, 44, 72, 52, 50, 0xFF5E625D.toInt())
        rect(c, p, 50, 76, 40, 46, 0xFF1F222A.toInt())
        rect(c, p, 48, 82, 44, 40, 0xFF1A1D24.toInt())
        // Stone voussoirs around arch
        for (vx in 46..90 step 8) boxed(c, p, vx, 71, 7, 6, 0xFFC2C6C0.toInt(), 0xFF3A3D38.toInt())
        // Raised iron portcullis bars
        for (px in 52..88 step 6) rect(c, p, px, 76, 2, 18, 0xFF49505C.toInt())
        rect(c, p, 50, 82, 40, 2, 0xFF49505C.toInt())
        rect(c, p, 50, 89, 40, 2, 0xFF49505C.toInt())
        // Hanging Lugunica crimson-gold banners
        boxed(c, p, 22, 74, 14, 28, 0xFF9E2634.toInt(), INK)
        rect(c, p, 27, 80, 4, 14, 0xFFFFD466.toInt())
        boxed(c, p, 104, 74, 14, 28, 0xFF9E2634.toInt(), INK)
        rect(c, p, 109, 80, 4, 14, 0xFFFFD466.toInt())
        return b
    }

    // -------------------------------------------------------------------------
    // 12. Royal Verdigris-Copper Clock Spire (Lugunica landmark)
    // -------------------------------------------------------------------------
    private fun renderClockSpire(): Bitmap {
        val (b, c) = newBmp(112, 164)
        val p = paint()
        val cx = 56
        // Tall conical verdigris copper spire
        for (i in 0..48) {
            val hw = (i * 34) / 48 + 1
            for (sx in (cx - hw)..(cx + hw)) {
                val edge = abs(sx - cx)
                val col = when {
                    edge == hw -> INK
                    i % 8 == 7 -> 0xFF1B4740.toInt()
                    sx < cx - 4 -> 0xFF5FB8A8.toInt()
                    sx < cx + 10 -> 0xFF3C8B7E.toInt()
                    else -> 0xFF265E55.toInt()
                }
                rect(c, p, sx, 12 + i, 1, 1, col)
            }
        }
        // Golden weathervane finial
        rect(c, p, cx - 1, 1, 3, 12, 0xFFF2C95C.toInt())
        rect(c, p, cx - 5, 5, 11, 2, 0xFFF2C95C.toInt())
        // Square dressed limestone tower body
        drawStoneWall(c, p, 24, 60, 64, 96, 0xFFC2BCAD.toInt(), 0xFFDDD8CB.toInt(), 0xFF969081.toInt(), 0xFF524E45.toInt(), 10, 7)
        // Belfry louvers
        for (bx in listOf(34, 64)) {
            boxed(c, p, bx, 66, 14, 16, 0xFF252A33.toInt(), 0xFF6B665A.toInt())
            for (ly in 69..79 step 3) rect(c, p, bx + 2, ly, 10, 1, 0xFF575348.toInt())
        }
        // Ornate Golden Royal Clock Face
        val cY = 104
        for (dy in -15..15) for (dx in -15..15) {
            val r2 = dx * dx + dy * dy
            when {
                r2 in 196..225 -> rect(c, p, cx + dx, cY + dy, 1, 1, INK)
                r2 in 144..195 -> rect(c, p, cx + dx, cY + dy, 1, 1, 0xFFE6BE53.toInt())
                r2 < 144 -> rect(c, p, cx + dx, cY + dy, 1, 1, 0xFFFAF5E8.toInt())
            }
        }
        // Clock tick marks & hands (10:10 iconic pose)
        rect(c, p, cx - 1, cY - 10, 2, 3, INK)
        rect(c, p, cx - 1, cY + 8, 2, 3, INK)
        rect(c, p, cx - 10, cY - 1, 3, 2, INK)
        rect(c, p, cx + 8, cY - 1, 3, 2, INK)
        for (k in 0..7) rect(c, p, cx - k, cY - k / 2, 2, 2, INK)
        for (k in 0..9) rect(c, p, cx + k, cY - (k * 2) / 3, 2, 2, 0xFF8C1D28.toInt())
        rect(c, p, cx - 2, cY - 2, 4, 4, 0xFFE6BE53.toInt())
        // Arched base portal door
        drawDoor(c, p, 46, 128, 20, 28, 0xFF5C3A24.toInt(), arched = true)
        boxed(c, p, 20, 154, 72, 6, 0xFF9C9688.toInt(), INK)
        return b
    }

    // -------------------------------------------------------------------------
    // 4 NEW MARKET STALLS
    // -------------------------------------------------------------------------
    private fun renderCaravanWagon(): Bitmap {
        val (b, c) = newBmp(128, 96)
        val p = paint()
        // Diagonal side loading ramp (Ref 3 left)
        for (k in 0..18) rect(c, p, 6 + k, 80 - k, 12, 3, if (k % 3 == 0) TIMBER_DARK else TIMBER_HI)
        // Wooden wagon chassis
        boxed(c, p, 22, 48, 86, 36, 0xFF9E6B38.toInt(), INK)
        rect(c, p, 23, 50, 84, 4, 0xFFC78F52.toInt())
        // Display goods on deck (barrel, glowing red/gold potion flasks, framed art)
        boxed(c, p, 52, 44, 15, 18, 0xFF7D5029.toInt(), INK)
        for (fx in listOf(70, 76, 82, 88)) {
            boxed(c, p, fx, 50, 5, 10, if (fx % 12 == 0) 0xFFE03A4A.toInt() else 0xFFFFCA45.toInt(), INK)
        }
        boxed(c, p, 30, 46, 16, 14, 0xFFE8C15A.toInt(), INK)
        rect(c, p, 33, 49, 10, 8, 0xFF5CA4CC.toInt())
        // Twin crimson kite shields mounted on front sideboard
        for (sx in listOf(30, 84)) {
            boxed(c, p, sx, 62, 16, 18, 0xFFB8242C.toInt(), 0xFFF2D680.toInt())
            rect(c, p, sx + 4, 66, 8, 10, 0xFFDF3840.toInt())
        }
        // Wooden spoked wheels peeking underneath
        for (wx in listOf(32, 96)) {
            boxed(c, p, wx - 7, 78, 14, 14, TIMBER_DARK, INK)
            rect(c, p, wx - 3, 82, 6, 6, TIMBER_HI)
        }
        // Red-and-white striped peaked canopy awning (Ref 3 signature!)
        val awX = 36
        val awW = 58
        boxed(c, p, awX, 10, awW, 38, 0xFFF7EFE4.toInt(), INK)
        for (s in 0 until awW - 2 step 10) {
            rect(c, p, awX + 1 + s, 11, 5, 36, 0xFFD93E36.toInt())
            rect(c, p, awX + 1 + s, 43, 5, 4, 0xFFA32620.toInt())
        }
        // Scalloped fringe edge
        for (fx in awX until awX + awW step 6) rect(c, p, fx, 48, 5, 3, if ((fx / 6) % 2 == 0) 0xFFD93E36.toInt() else 0xFFF2E6D8.toInt())
        // Twin fluttering crimson triangular pennants
        for (py in listOf(18, 52)) {
            rect(c, p, 24, py, 2, 18, TIMBER_DARK)
            val path = Path().apply {
                moveTo(26f, py.toFloat())
                lineTo(39f, (py + 6).toFloat())
                lineTo(26f, (py + 12).toFloat())
                close()
            }
            p.color = 0xFFD92632.toInt()
            c.drawPath(path, p)
        }
        // Side barrel
        boxed(c, p, 108, 62, 14, 20, 0xFF7D512C.toInt(), INK)
        rect(c, p, 109, 68, 12, 2, 0xFF393E46.toInt())
        return b
    }

    private fun renderCanvasBooth(variant: Int): Bitmap {
        val (b, c) = newBmp(108, 88)
        val p = paint()
        // Crisp Red & Cream striped market booth (variant 0: #9 Tailor & #10 Central Stall)
        // or Navy Blue & Cream (variant 1: Canal Wharf Provisions)
        val isBlue = variant == 1
        val stripeMain = if (isBlue) 0xFF2D5C96.toInt() else 0xFFC9343E.toInt()
        val stripeShade = if (isBlue) 0xFF1D3F6B.toInt() else 0xFF8C1E26.toInt()
        val stripeCream = 0xFFF8F0E2.toInt()
        val creamShade = 0xFFD9CDB8.toInt()

        rect(c, p, 12, 22, 5, 58, TIMBER_DARK)
        rect(c, p, 91, 22, 5, 58, TIMBER_DARK)
        // Striped sloped canopy awning
        boxed(c, p, 8, 8, 92, 34, stripeCream, INK)
        for (sx in 10 until 98 step 10) {
            val isMain = ((sx - 10) / 10) % 2 == 0
            rect(c, p, sx, 9, 9, 28, if (isMain) stripeMain else stripeCream)
            rect(c, p, sx, 36, 9, 5, if (isMain) stripeShade else creamShade)
        }
        // Dark oak market counter
        boxed(c, p, 10, 52, 88, 28, 0xFF7D532E.toInt(), INK)
        rect(c, p, 11, 53, 86, 5, 0xFFA87645.toInt())
        rect(c, p, 14, 62, 80, 14, 0xFF5C3A1E.toInt())
        // Display wares: rolled silk bolts, porcelain wares, spice jars & baskets
        boxed(c, p, 16, 44, 18, 9, if (isBlue) 0xFF4CA8D8.toInt() else 0xFF3A75A8.toInt(), INK)
        boxed(c, p, 20, 39, 14, 6, 0xFFE6AC4E.toInt(), INK)
        boxed(c, p, 40, 45, 16, 8, 0xFFD96B90.toInt(), INK)
        boxed(c, p, 62, 43, 8, 10, 0xFF5CD6E8.toInt(), INK)
        boxed(c, p, 72, 44, 8, 9, 0xFFFFCA58.toInt(), INK)
        boxed(c, p, 83, 44, 11, 9, 0xFFE0C896.toInt(), INK)
        return b
    }

    private fun renderArmoryTent(): Bitmap {
        val (b, c) = newBmp(116, 88)
        val p = paint()
        rect(c, p, 12, 22, 5, 58, 0xFF3E444F.toInt())
        rect(c, p, 99, 22, 5, 58, 0xFF3E444F.toInt())
        // Steel-blue & ivory knight pavilion roof
        boxed(c, p, 8, 12, 100, 32, 0xFF3E5A7D.toInt(), INK)
        for (sx in 10 until 104 step 12) {
            rect(c, p, sx, 13, 6, 30, 0xFFCFD8E3.toInt())
            rect(c, p, sx + 6, 13, 6, 30, 0xFF365275.toInt())
        }
        // Iron spear finials
        rect(c, p, 14, 3, 2, 10, 0xFFC7D0DC.toInt())
        rect(c, p, 57, 1, 2, 12, 0xFFE8C258.toInt())
        rect(c, p, 100, 3, 2, 10, 0xFFC7D0DC.toInt())
        // Dark iron-bound counter
        boxed(c, p, 12, 54, 92, 26, 0xFF4F5560.toInt(), INK)
        rect(c, p, 13, 55, 90, 4, 0xFF7B8391.toInt())
        // Displayed broadswords, steel helm & knight shield
        for (bx in listOf(22, 30, 38)) {
            rect(c, p, bx, 38, 3, 18, 0xFFDCE4ED.toInt())
            rect(c, p, bx - 2, 46, 7, 2, 0xFFE6BE53.toInt())
        }
        boxed(c, p, 52, 42, 14, 13, 0xFFAAB4C2.toInt(), INK)
        rect(c, p, 55, 48, 8, 2, 0xFF1F242E.toInt())
        boxed(c, p, 74, 44, 18, 24, 0xFF2E4D75.toInt(), 0xFFE6BE53.toInt())
        rect(c, p, 81, 48, 4, 16, 0xFFE6BE53.toInt())
        rect(c, p, 77, 54, 12, 4, 0xFFE6BE53.toInt())
        return b
    }

    private fun renderFloristCanopy(): Bitmap {
        val (b, c) = newBmp(112, 88)
        val p = paint()
        rect(c, p, 12, 22, 5, 58, TIMBER_MID)
        rect(c, p, 95, 22, 5, 58, TIMBER_MID)
        // Emerald-sage & cream striped canopy
        boxed(c, p, 8, 12, 96, 30, 0xFF3E8C62.toInt(), INK)
        for (sx in 10 until 100 step 12) {
            rect(c, p, sx, 13, 6, 28, 0xFFF5EFE0.toInt())
            rect(c, p, sx + 6, 13, 6, 28, 0xFF367D58.toInt())
        }
        // Hanging fern baskets
        for (hx in listOf(24, 82)) {
            rect(c, p, hx, 42, 10, 6, 0xFF2D6E3E.toInt())
            rect(c, p, hx + 2, 44, 2, 2, 0xFFFF75A0.toInt())
            rect(c, p, hx + 6, 43, 2, 2, 0xFFFFE066.toInt())
        }
        // Stepped flower stall display counter
        boxed(c, p, 12, 54, 88, 26, 0xFF8C623B.toInt(), INK)
        val blooms = listOf(0xFFE84364.toInt(), 0xFFB06BF0.toInt(), 0xFFFFD44F.toInt(), 0xFF66C8FF.toInt(), 0xFFFF88B0.toInt())
        for (i in 0 until 5) {
            val px = 17 + i * 16
            boxed(c, p, px, 50, 12, 8, 0xFFBA5D3A.toInt(), INK)
            rect(c, p, px - 1, 44, 14, 7, 0xFF2E7A3E.toInt())
            rect(c, p, px + 1, 42, 4, 4, blooms[i])
            rect(c, p, px + 7, 43, 4, 4, blooms[(i + 2) % blooms.size])
        }
        return b
    }

    // -------------------------------------------------------------------------
    // 6 NEW CITY LANDMARKS
    // -------------------------------------------------------------------------
    private fun renderWishingWell(): Bitmap {
        val (b, c) = newBmp(68, 80)
        val p = paint()
        // Circular stone well rim & azure water
        drawStoneWall(c, p, 12, 48, 44, 24, 0xFF8C949E.toInt(), 0xFFB3BCC7.toInt(), 0xFF636B75.toInt(), INK_SOFT, 8, 6)
        boxed(c, p, 16, 44, 36, 12, 0xFF2C7CB0.toInt(), 0xFFB8C2CC.toInt())
        rect(c, p, 20, 47, 14, 3, 0xFF66CCF2.toInt())
        // Timber posts & crank bar
        rect(c, p, 16, 26, 4, 24, TIMBER_MID)
        rect(c, p, 48, 26, 4, 24, TIMBER_MID)
        rect(c, p, 16, 36, 36, 2, TIMBER_DARK)
        rect(c, p, 33, 36, 2, 10, 0xFFD9C59A.toInt())
        // Slate shingled pitched mini-roof
        drawShingledRoof(c, p, 8, 8, 52, 22, 0xFF566073.toInt(), 0xFF77849C.toInt(), 0xFF394150.toInt(), 0xFF212630.toInt(), 7, 5)
        return b
    }

    private fun renderPineTree(): Bitmap {
        val (b, c) = newBmp(84, 116)
        val p = paint()
        val cx = 42
        boxed(c, p, cx - 6, 88, 12, 22, 0xFF5C3E28.toInt(), INK)
        rect(c, p, cx - 3, 90, 3, 18, 0xFF7D563A.toInt())
        // 5 layered medieval blue-green conifer tiers (Ref 1)
        val tiers = listOf(
            Triple(72, 34, 22),
            Triple(56, 30, 22),
            Triple(40, 25, 20),
            Triple(24, 19, 18),
            Triple(8, 12, 18)
        )
        for ((ty, hw, th) in tiers) {
            for (i in 0 until th) {
                val sp = ((i + 2) * hw) / th
                val jagged = if (i > th - 5) ((i * 3) % 3) else 0
                for (sx in (cx - sp)..(cx + sp)) {
                    val edge = abs(sx - cx)
                    val col = when {
                        edge == sp -> 0xFF102B26.toInt()
                        i > th - 3 && (sx % 4 == 0) -> 0xFF153832.toInt()
                        sx < cx - sp / 4 -> 0xFF3EA37D.toInt()
                        sx < cx + sp / 3 -> 0xFF297862.toInt()
                        else -> 0xFF1C5449.toInt()
                    }
                    rect(c, p, sx, ty + i + jagged, 1, 1, col)
                }
            }
        }
        return b
    }

    private fun renderCypressTree(): Bitmap {
        val (b, c) = newBmp(52, 108)
        val p = paint()
        val cx = 26
        boxed(c, p, cx - 4, 88, 8, 14, 0xFF5C3E24.toInt(), INK)
        // Flame-shaped sunlit Mediterranean cypress (Ref 3)
        for (y in 8..90) {
            val t = (y - 8) / 82f
            val hw = (kotlin.math.sin(t * kotlin.math.PI) * 19f * (0.45f + t * 0.72f)).toInt().coerceAtLeast(1)
            for (sx in (cx - hw)..(cx + hw)) {
                val edge = abs(sx - cx)
                val tuft = ((y / 4 + sx / 3) % 3)
                val col = when {
                    edge == hw -> 0xFF1A3A10.toInt()
                    sx < cx - hw / 4 -> if (tuft == 0) 0xFF8CD147.toInt() else 0xFF6AB032.toInt()
                    sx < cx + hw / 3 -> if (tuft == 1) 0xFF5BA12A.toInt() else 0xFF3E7D1D.toInt()
                    else -> 0xFF285714.toInt()
                }
                rect(c, p, sx, y, 1, 1, col)
            }
        }
        return b
    }

    private fun renderIronStreetlamp(): Bitmap {
        val (b, c) = newBmp(44, 104)
        val p = paint()
        val cx = 22
        // Octagonal carved stone base
        boxed(c, p, cx - 9, 88, 18, 10, 0xFF8E949B.toInt(), INK)
        boxed(c, p, cx - 6, 82, 12, 7, 0xFF424752.toInt(), INK)
        // Tall wrought-iron shaft
        rect(c, p, cx - 2, 26, 4, 58, 0xFF2B2F38.toInt())
        rect(c, p, cx - 1, 26, 1, 58, 0xFF586070.toInt())
        // Ornate crossbar arms
        rect(c, p, cx - 13, 32, 26, 3, 0xFF2B2F38.toInt())
        rect(c, p, cx - 13, 28, 2, 6, 0xFF2B2F38.toInt())
        rect(c, p, cx + 11, 28, 2, 6, 0xFF2B2F38.toInt())
        // 3 warm glowing lantern globes (Ref 3/4)
        for ((lx, ly) in listOf(cx - 12 to 20, cx to 12, cx + 12 to 20)) {
            boxed(c, p, lx - 4, ly, 8, 10, 0xFFFFE694.toInt(), 0xFF232730.toInt())
            rect(c, p, lx - 2, ly + 2, 4, 5, 0xFFFFFCE0.toInt())
            rect(c, p, lx - 5, ly - 2, 10, 2, 0xFF232730.toInt())
            rect(c, p, lx - 2, ly - 4, 4, 2, 0xFF232730.toInt())
        }
        return b
    }

    private fun renderBrazierPillar(f: Int): Bitmap {
        val (b, c) = newBmp(56, 84)
        val p = paint()
        val cx = 28
        drawStoneWall(c, p, 12, 34, 32, 44, 0xFF9AA4AD.toInt(), 0xFFBAC4CD.toInt(), 0xFF6F7982.toInt(), 0xFF3E464F.toInt(), 10, 7)
        boxed(c, p, 8, 30, 40, 6, 0xFFB8C2CB.toInt(), INK)
        // Heavy iron fire bowl
        boxed(c, p, 11, 22, 34, 10, 0xFF3A404B.toInt(), INK)
        rect(c, p, 14, 23, 28, 3, 0xFF5D6675.toInt())
        // Roaring animated brazier flame
        drawFlame(c, p, cx - 5, 24, 6, f)
        drawFlame(c, p, cx + 4, 24, 6, (f + 2) % 4)
        drawFlame(c, p, cx, 23, 8, (f + 1) % 4)
        return b
    }

    private fun renderHayWoodpile(): Bitmap {
        val (b, c) = newBmp(80, 56)
        val p = paint()
        // Golden hay bale (left)
        boxed(c, p, 4, 24, 30, 24, 0xFFE3BA52.toInt(), INK)
        for (hx in 7..30 step 3) rect(c, p, hx, 26, 2, 20, if (hx % 2 == 0) 0xFFF5D878.toInt() else 0xFFC29534.toInt())
        rect(c, p, 12, 24, 2, 24, 0xFF7D5324.toInt())
        rect(c, p, 24, 24, 2, 24, 0xFF7D5324.toInt())
        // Chopping stump w/ embedded axe (center)
        boxed(c, p, 38, 30, 16, 18, 0xFF6E4B2E.toInt(), INK)
        rect(c, p, 40, 30, 12, 4, 0xFFC99D6B.toInt())
        rect(c, p, 46, 22, 6, 9, 0xFFBCC6D4.toInt())
        for (k in 0..12) rect(c, p, 49 + k, 22 - k, 2, 2, 0xFF8C5B32.toInt())
        // Stacked split firewood logs (right)
        for (row in 0..2) {
            for (col in 0..(2 - row)) {
                val lx = 56 + col * 7 + row * 3
                val ly = 40 - row * 6
                boxed(c, p, lx, ly, 7, 7, 0xFF754D2B.toInt(), INK)
                rect(c, p, lx + 2, ly + 2, 3, 3, 0xFFD1A470.toInt())
            }
        }
        return b
    }

    // -------------------------------------------------------------------------
    // ROYAL CAPITAL REFERENCE LANDMARK RENDERERS
    // -------------------------------------------------------------------------

    /**
     * #1 Grand Lugunica Royal Palace facade (white marble, gold pediments, twin blue-spired turrets, 4 blue crest banners)
     */
    private fun renderRoyalPalace(): Bitmap {
        val (b, c) = newBmp(280, 184)
        val p = paint()
        val marble = 0xFFEFE9DC.toInt()
        val marbleHi = 0xFFFAF6EC.toInt()
        val marbleSh = 0xFFC7BFB0.toInt()
        val gold = 0xFFE6BE53.toInt()
        val goldHi = 0xFFFFE58F.toInt()
        val goldSh = 0xFFB08428.toInt()
        val blueRoof = 0xFF2E5C94.toInt()
        val blueRoofHi = 0xFF538AC9.toInt()
        val blueRoofSh = 0xFF1B3A63.toInt()

        // Main wide palace wings (left & right)
        drawStoneWall(c, p, 14, 52, 252, 122, marble, marbleHi, marbleSh, 0xFF7D7468.toInt(), 14, 8)
        // Roof parapet & crenellations across upper terrace
        boxed(c, p, 12, 46, 256, 8, marbleHi, INK)
        rect(c, p, 14, 50, 252, 3, gold)

        // Upper-story tall palace arched windows
        for (wx in listOf(28, 52, 214, 238)) {
            boxed(c, p, wx, 64, 14, 28, 0xFF2B3554.toInt(), INK)
            rect(c, p, wx + 2, 66, 10, 12, 0xFF4F78B8.toInt())
            rect(c, p, wx + 6, 65, 2, 26, gold)
            rect(c, p, wx + 2, 78, 10, 2, gold)
            boxed(c, p, wx - 2, 62, 18, 4, goldHi, INK)
        }
        // Lower-story arched palace windows
        for (wx in listOf(28, 52, 214, 238)) {
            boxed(c, p, wx, 114, 14, 34, 0xFF2B3554.toInt(), INK)
            rect(c, p, wx + 2, 116, 10, 18, 0xFF5888CC.toInt())
            rect(c, p, wx + 6, 115, 2, 32, gold)
        }

        // Twin cylindrical blue-capped palace flanking turrets (x=76 and x=204)
        for (tcx in listOf(84, 196)) {
            for (sy in 48..172) {
                val hw = 18
                for (sx in (tcx - hw)..(tcx + hw)) {
                    val edge = abs(sx - tcx)
                    val col = when {
                        edge == hw -> INK
                        sx < tcx - 6 -> marbleHi
                        sx < tcx + 5 -> marble
                        else -> marbleSh
                    }
                    rect(c, p, sx, sy, 1, 1, col)
                }
            }
            // Gold trim bands
            rect(c, p, tcx - 18, 92, 36, 3, gold)
            rect(c, p, tcx - 18, 134, 36, 3, gold)
            // Narrow royal turret windows
            boxed(c, p, tcx - 4, 66, 8, 18, 0xFF283454.toInt(), gold)
            boxed(c, p, tcx - 4, 106, 8, 18, 0xFF283454.toInt(), gold)
            // Conical royal blue turret spire
            for (i in 0..42) {
                val hw = ((i + 2) * 23) / 42
                for (sx in (tcx - hw)..(tcx + hw)) {
                    val edge = abs(sx - tcx)
                    val col = when {
                        edge == hw -> INK
                        i % 7 == 6 -> blueRoofSh
                        sx < tcx - 3 -> blueRoofHi
                        sx < tcx + 6 -> blueRoof
                        else -> blueRoofSh
                    }
                    rect(c, p, sx, 6 + i, 1, 1, col)
                }
            }
            rect(c, p, tcx - 1, 0, 2, 7, goldHi)
        }

        // Central grand royal entrance pavilion & golden gable pediment
        drawStoneWall(c, p, 102, 42, 76, 132, marbleHi, 0xFFFFFFFF.toInt(), marble, 0xFF8A8070.toInt(), 12, 8)
        for (i in 0..26) {
            val hw = (i * 42) / 26 + 2
            rect(c, p, 140 - hw, 16 + i, hw * 2, 1, if (i < 4) goldHi else gold)
            if (hw > 8 && i > 5) {
                rect(c, p, 140 - hw + 6, 16 + i, (hw - 6) * 2, 1, marbleHi)
            }
            rect(c, p, 140 - hw - 1, 16 + i, 1, 1, INK)
            rect(c, p, 140 + hw, 16 + i, 1, 1, INK)
        }
        // Central Lugunica crest medallion inside pediment
        boxed(c, p, 134, 28, 12, 12, blueRoof, gold)
        rect(c, p, 138, 31, 4, 6, goldHi)
        // Twin central rose/tall arched gallery windows above main portal
        boxed(c, p, 114, 52, 52, 34, goldSh, INK)
        rect(c, p, 118, 56, 44, 26, 0xFF283456.toInt())
        rect(c, p, 122, 58, 16, 22, 0xFF5386CC.toInt())
        rect(c, p, 142, 58, 16, 22, 0xFF5386CC.toInt())
        rect(c, p, 138, 56, 4, 26, gold)
        // Grand gilded royal palace archway doors at staircase head
        boxed(c, p, 116, 104, 48, 70, gold, INK)
        drawDoor(c, p, 121, 109, 19, 63, 0xFF5C3A21.toInt(), arched = true)
        drawDoor(c, p, 140, 109, 19, 63, 0xFF4F311B.toInt(), arched = true)
        rect(c, p, 114, 100, 52, 5, goldHi)

        // 4 Signature Hanging Royal Blue Heraldic Banners on facade
        for (bx in listOf(72, 104, 166, 198)) {
            rect(c, p, bx - 1, 114, 14, 3, gold)
            boxed(c, p, bx, 117, 12, 36, 0xFF244985.toInt(), INK)
            rect(c, p, bx + 2, 119, 8, 28, 0xFF3366B8.toInt())
            // Gold trim + white crest diamond
            rect(c, p, bx + 4, 125, 4, 10, 0xFFFFE58F.toInt())
            rect(c, p, bx + 2, 153, 8, 4, 0xFF244985.toInt())
        }

        // Wide stepped marble palace plinth base
        boxed(c, p, 10, 170, 260, 10, 0xFFD9D0BE.toInt(), INK)
        return b
    }

    /**
     * #1/#14 White-pillar blue-domed Royal Gazebo (variant 0: NW Garden pavilion, variant 1: SE Lakeside Rotunda #14)
     */
    private fun renderGazeboBlue(variant: Int): Bitmap {
        val isLarge = variant == 1
        val w = if (isLarge) 108 else 76
        val h = if (isLarge) 124 else 88
        val (b, c) = newBmp(w, h)
        val p = paint()
        val cx = w / 2
        val domeR = if (isLarge) 38 else 26
        val domeH = if (isLarge) 40 else 28
        val baseY = h - 10
        val pillarTopY = if (isLarge) 54 else 38
        val pillarH = baseY - pillarTopY - 8

        // Stepped circular white limestone dais
        boxed(c, p, cx - domeR - 4, baseY - 6, (domeR + 4) * 2, 10, 0xFFD6D0C4.toInt(), INK)
        boxed(c, p, cx - domeR + 2, baseY - 12, (domeR - 2) * 2, 7, 0xFFECE6DA.toInt(), INK)

        // Four sculpted classical marble columns + subtle stone balustrade
        val colOffsets = if (isLarge) listOf(-30, -11, 11, 30) else listOf(-18, -6, 6, 18)
        for (dx in colOffsets) {
            boxed(c, p, cx + dx - 3, pillarTopY, 6, pillarH, 0xFFEBE5D8.toInt(), INK)
            rect(c, p, cx + dx - 1, pillarTopY + 2, 2, pillarH - 4, 0xFFFFFFFF.toInt())
            boxed(c, p, cx + dx - 4, pillarTopY, 8, 4, 0xFFD4CCBC.toInt(), INK)
        }
        // Decorative entablature cornice beam
        boxed(c, p, cx - domeR, pillarTopY - 6, domeR * 2, 8, 0xFFF2ECE0.toInt(), INK)
        rect(c, p, cx - domeR + 2, pillarTopY - 2, domeR * 2 - 4, 2, 0xFFE5C158.toInt())

        // Blue scalloped cupola dome
        val domeTop = pillarTopY - 6 - domeH
        for (i in 0 until domeH) {
            val t = i.toFloat() / domeH.coerceAtLeast(1)
            val hw = (kotlin.math.sin(t * (Math.PI * 0.52)) * domeR).toInt().coerceAtLeast(2)
            for (sx in (cx - hw)..(cx + hw)) {
                val edge = abs(sx - cx)
                val rib = ((sx - cx) % 10 == 0)
                val col = when {
                    edge == hw -> INK
                    rib -> 0xFF1D365E.toInt()
                    sx < cx - hw / 4 -> 0xFF5C8CD1.toInt()
                    sx < cx + hw / 3 -> 0xFF3964A3.toInt()
                    else -> 0xFF244375.toInt()
                }
                rect(c, p, sx, domeTop + i, 1, 1, col)
            }
        }
        // Golden spire finial
        rect(c, p, cx - 1, domeTop - 12, 3, 13, 0xFFE6BE53.toInt())
        boxed(c, p, cx - 3, domeTop - 5, 7, 4, 0xFFFFE58F.toInt(), INK)
        return b
    }

    /**
     * Grand Central Angel Fountain (white marble circular basin, turquoise water, winged angel centerpiece, 4 animated water arcs)
     */
    private fun renderCentralAngelFountain(f: Int): Bitmap {
        val (b, c) = newBmp(200, 176)
        val p = paint()
        val cx = 100
        val cy = 114
        val ink = INK

        // Outer circular stepped marble dais & basin coping
        fun drawEllipse(ecX: Int, ecY: Int, rx: Int, ry: Int, col: Int, rim: Int? = null) {
            for (dy in -ry..ry) {
                for (dx in -rx..rx) {
                    val v = (dx * dx).toFloat() / (rx * rx) + (dy * dy).toFloat() / (ry * ry)
                    if (v <= 1f) {
                        val isRim = rim != null && v >= 0.88f
                        rect(c, p, ecX + dx, ecY + dy, 1, 1, if (isRim) rim!! else col)
                    }
                }
            }
        }

        // Soft cast ground shadow
        drawEllipse(cx, cy + 12, 86, 48, 0x440D0914)
        // Outer white-cream carved stone basin wall + rim
        drawEllipse(cx, cy + 4, 82, 46, 0xFFB8B2A6.toInt(), ink)
        drawEllipse(cx, cy - 2, 80, 44, 0xFFEBE4D5.toInt(), ink)
        drawEllipse(cx, cy - 4, 74, 39, 0xFFF7F2E6.toInt())

        // Sparkling turquoise fountain water pool
        drawEllipse(cx, cy - 2, 68, 35, 0xFF1F6396.toInt())
        drawEllipse(cx, cy - 1, 64, 32, 0xFF3393CC.toInt())
        drawEllipse(cx, cy - 1, 52 + (f % 2) * 3, 25 + (f % 2), 0xFF4BB5E8.toInt())
        drawEllipse(cx, cy - 1, 36 + ((f + 1) % 3) * 2, 17 + ((f + 1) % 3), 0x888FE6FF.toInt())

        // 4 small stone rim lanterns/finials around cardinal diagonals
        for ((fx, fy) in listOf(cx - 56 to cy + 20, cx + 56 to cy + 20, cx - 54 to cy - 24, cx + 54 to cy - 24)) {
            boxed(c, p, fx - 5, fy - 7, 10, 14, 0xFFE6DFD0.toInt(), ink)
            rect(c, p, fx - 3, fy - 9, 6, 4, 0xFFF7F2E6.toInt())
        }

        // Central carved stone pedestal + middle water bowl
        drawEllipse(cx, cy - 8, 22, 12, 0xFFD9D2C4.toInt(), ink)
        boxed(c, p, cx - 10, cy - 36, 20, 28, 0xFFDCD5C7.toInt(), ink)
        rect(c, p, cx - 6, cy - 35, 5, 26, 0xFFF5EFE3.toInt())
        drawEllipse(cx, cy - 36, 28, 12, 0xFFEBE4D5.toInt(), ink)
        drawEllipse(cx, cy - 38, 22, 8, 0xFF4FB8EB.toInt())

        // White marble Winged Angel centerpiece holding golden-marble chalice/spear
        // Sweeping carved wings
        for (side in listOf(-1, 1)) {
            for (k in 0..16) {
                val wx = cx + side * (5 + k)
                val wy = cy - 70 - (k * 6) / 10
                rect(c, p, wx - 1, wy, 3, 14 - k / 2, 0xFFEAE4D7.toInt())
                rect(c, p, wx, wy, 2, 8 - k / 3, 0xFFFFFFFF.toInt())
            }
        }
        // Draped angel robe, torso, head & halo crest
        boxed(c, p, cx - 6, cy - 68, 12, 26, 0xFFF4EFE4.toInt(), ink)
        rect(c, p, cx - 4, cy - 66, 4, 22, 0xFFFFFFFF.toInt())
        boxed(c, p, cx - 5, cy - 80, 10, 11, 0xFFF7F3EA.toInt(), ink)
        // Elevated fountain urn / crest spray jet
        boxed(c, p, cx - 4, cy - 90, 8, 9, 0xFFE6BE53.toInt(), ink)

        // 4 Animated glistening water arcs splashing into lower basin
        val frameShift = (f % 4)
        for (side in listOf(-1, 1)) {
            for (step in 0..14) {
                val wx = cx + side * (10 + step * 3)
                val wy = (cy - 44) + (step * step) / 4 + if ((step + frameShift) % 3 == 0) -1 else 0
                rect(c, p, wx, wy, 2, 2, 0xFFB8F2FF.toInt())
                if ((step + frameShift) % 2 == 0) {
                    rect(c, p, wx + side, wy + 1, 2, 2, 0xFFFFFFFF.toInt())
                }
            }
            // Splash foam ring where jet lands in water
            val splashX = cx + side * 48
            val splashY = cy + 6
            rect(c, p, splashX - 5 - (f % 2) * 2, splashY, 10 + (f % 2) * 4, 2, 0xFFE0FAFF.toInt())
        }
        return b
    }

    /**
     * Monument Square Iconic Winged Royal Statue on multi-tiered stone dais
     */
    private fun renderWingedStatue(): Bitmap {
        val (b, c) = newBmp(96, 136)
        val p = paint()
        val cx = 48
        // 3 stepped stone pedestal tiers
        boxed(c, p, 12, 114, 72, 16, 0xFFA3A7AD.toInt(), INK)
        rect(c, p, 14, 115, 68, 3, 0xFFD4D8DE.toInt())
        boxed(c, p, 20, 100, 56, 16, 0xFFB6BAC0.toInt(), INK)
        rect(c, p, 22, 101, 52, 3, 0xFFE3E6EC.toInt())
        boxed(c, p, 28, 76, 40, 26, 0xFFC8CCD2.toInt(), INK)
        rect(c, p, 30, 78, 12, 22, 0xFFE8ECEF.toInt())
        // Carved shield emblem on pedestal
        boxed(c, p, 42, 82, 12, 14, 0xFF9096A0.toInt(), INK)
        rect(c, p, 45, 85, 6, 8, 0xFFE5C158.toInt())

        // Sweeping angelic marble wings
        for (side in listOf(-1, 1)) {
            for (k in 0..24) {
                val wx = cx + side * (5 + k)
                val wy = 24 - (k * 4) / 6 + (k / 8)
                val fh = (28 - k * 0.7f).toInt().coerceAtLeast(4)
                rect(c, p, wx - 1, wy, 3, fh, if (k % 3 == 0) 0xFFCFD4DC.toInt() else 0xFFF2F5F8.toInt())
                if (k == 24 || k == 0) rect(c, p, wx, wy, 1, fh, INK)
            }
        }
        // Standing winged Valkyrie / angel figure in sculpted drapery
        boxed(c, p, cx - 8, 42, 16, 36, 0xFFEAECEF.toInt(), INK)
        rect(c, p, cx - 6, 44, 6, 32, 0xFFFFFFFF.toInt())
        boxed(c, p, cx - 6, 28, 12, 13, 0xFFF2F4F7.toInt(), INK)
        // Golden/silver upright royal lance held in right hand
        rect(c, p, cx + 12, 12, 2, 64, 0xFF7D8591.toInt())
        rect(c, p, cx + 11, 6, 4, 8, 0xFFEAECEF.toInt())
        return b
    }

    /**
     * Guardian Lion Statue on stone plinth flanking the Central Plaza spawn
     */
    private fun renderLionStatue(): Bitmap {
        val (b, c) = newBmp(64, 72)
        val p = paint()
        val cx = 32
        // Stone plinth
        boxed(c, p, 12, 54, 40, 14, 0xFFB0AAA0.toInt(), INK)
        boxed(c, p, 16, 48, 32, 8, 0xFFD9D3C7.toInt(), INK)
        // Seated cream-marble guardian lion body + proud mane
        boxed(c, p, 19, 28, 24, 21, 0xFFE6E0D3.toInt(), INK)
        rect(c, p, 21, 30, 8, 17, 0xFFF7F2E6.toInt())
        // Front paws
        boxed(c, p, 18, 41, 7, 8, 0xFFF5EFE3.toInt(), INK)
        boxed(c, p, 35, 41, 7, 8, 0xFFE0D9CC.toInt(), INK)
        // Sculpted lion mane & head
        boxed(c, p, cx - 10, 14, 18, 18, 0xFFD4CCB8.toInt(), INK)
        boxed(c, p, cx - 7, 17, 12, 11, 0xFFF7F2E6.toInt(), INK)
        rect(c, p, cx - 4, 21, 2, 2, 0xFF474A54.toInt())
        rect(c, p, cx + 1, 21, 2, 2, 0xFF474A54.toInt())
        // Royal shield held under paw
        boxed(c, p, cx + 2, 34, 10, 12, 0xFF8C929E.toInt(), INK)
        rect(c, p, cx + 5, 37, 4, 6, 0xFFE5C158.toInt())
        return b
    }

    /**
     * #11 Kadomon's Ornate Crimson-and-Gold Appa Merchant Wagon
     */
    private fun renderAppaWagon(): Bitmap {
        val (b, c) = newBmp(120, 112)
        val p = paint()
        val crimson = 0xFFB82430.toInt()
        val crimsonHi = 0xFFE33E4A.toInt()
        val crimsonSh = 0xFF7D141D.toInt()
        val gold = 0xFFE8BE4B.toInt()
        val goldHi = 0xFFFFE68F.toInt()

        // Heavy wooden undercarriage & large spoked wagon wheels
        for (wx in listOf(30, 90)) {
            for (dy in -14..14) for (dx in -14..14) {
                val r2 = dx * dx + dy * dy
                if (r2 in 130..196) rect(c, p, wx + dx, 92 + dy, 1, 1, INK)
                else if (r2 in 70..129) rect(c, p, wx + dx, 92 + dy, 1, 1, 0xFF6B4223.toInt())
                else if (r2 < 25) rect(c, p, wx + dx, 92 + dy, 1, 1, gold)
            }
            rect(c, p, wx - 1, 79, 2, 26, 0xFF4D2E16.toInt())
            rect(c, p, wx - 13, 91, 26, 2, 0xFF4D2E16.toInt())
        }

        // Wagon body & ornamental golden moldings
        boxed(c, p, 16, 46, 88, 42, 0xFF6B3E22.toInt(), INK)
        boxed(c, p, 19, 49, 82, 36, crimsonSh, gold)
        // Open shop window counter filled with gleaming Lugunica Abbles
        boxed(c, p, 24, 52, 72, 22, 0xFF2B1911.toInt(), goldHi)
        boxed(c, p, 22, 68, 76, 8, 0xFF9C6639.toInt(), INK)
        for (ax in 28..88 step 9) {
            boxed(c, p, ax, 60, 7, 7, 0xFFE63946.toInt(), INK)
            rect(c, p, ax + 1, 61, 3, 2, 0xFFFF8E96.toInt())
            rect(c, p, ax + 3, 58, 2, 2, 0xFF4FB057.toInt())
        }
        // Ornate arched crimson-and-gold barrel-vault canopy roof
        for (y in 12..46) {
            val t = (y - 12) / 34f
            val inset = ((1f - kotlin.math.sin(t * Math.PI * 0.5)) * 22).toInt()
            val x0 = 12 + inset
            val x1 = 108 - inset
            for (x in x0 until x1) {
                val rib = ((x - 12) % 14 == 0)
                val col = when {
                    x == x0 || x == x1 - 1 || y == 12 -> INK
                    y > 41 || rib -> gold
                    x < 48 -> crimsonHi
                    else -> crimson
                }
                rect(c, p, x, y, 1, 1, col)
            }
        }
        // Gold arched crown ornament at roof peak
        boxed(c, p, 52, 6, 16, 8, goldHi, INK)
        return b
    }

    /**
     * #12 Royal Tea & Sweets — Pink & White Striped Market Booth
     */
    private fun renderPinkTeaStall(): Bitmap {
        val (b, c) = newBmp(104, 88)
        val p = paint()
        val pink = 0xFFE86FA6.toInt()
        val pinkSh = 0xFFB8487D.toInt()
        val cream = 0xFFFFF5FA.toInt()
        val creamSh = 0xFFE6CEDB.toInt()

        rect(c, p, 12, 22, 5, 58, TIMBER_MID)
        rect(c, p, 87, 22, 5, 58, TIMBER_MID)
        // Pink & cream striped canopy awning
        boxed(c, p, 8, 8, 88, 34, cream, INK)
        for (sx in 10 until 94 step 10) {
            val isPink = ((sx - 10) / 10) % 2 == 0
            rect(c, p, sx, 9, 9, 28, if (isPink) pink else cream)
            rect(c, p, sx, 36, 9, 5, if (isPink) pinkSh else creamSh)
        }
        // Dark-wood tea shop counter with pastry cakes & ceramic teapots
        boxed(c, p, 10, 52, 84, 28, 0xFF6E473B.toInt(), INK)
        rect(c, p, 11, 53, 82, 5, 0xFF9C6B5B.toInt())
        boxed(c, p, 18, 43, 14, 10, 0xFFF5EFE6.toInt(), INK) // Tiered cake stand
        rect(c, p, 20, 41, 10, 4, 0xFFFF85B3.toInt())
        boxed(c, p, 40, 44, 12, 9, 0xFF7BE3FF.toInt(), INK) // Blue porcelain teapot
        boxed(c, p, 58, 45, 10, 8, 0xFFFFD86B.toInt(), INK) // Sweet tea tin
        boxed(c, p, 74, 44, 14, 9, 0xFFD9A66C.toInt(), INK) // Macaron box
        return b
    }

    /**
     * #6 Sunlit Merchant Hall — Orange & White Striped Storefront Awning Stall
     */
    private fun renderOrangeStoreAwning(): Bitmap {
        val (b, c) = newBmp(128, 76)
        val p = paint()
        val orange = 0xFFE87728.toInt()
        val orangeSh = 0xFFB55112.toInt()
        val cream = 0xFFFFF6EB.toInt()
        val creamSh = 0xFFE3D2BD.toInt()

        rect(c, p, 10, 18, 5, 52, TIMBER_DARK)
        rect(c, p, 113, 18, 5, 52, TIMBER_DARK)
        // Wide orange-and-white striped storefront awning
        boxed(c, p, 6, 6, 116, 26, cream, INK)
        for (sx in 8 until 120 step 10) {
            val isOrange = ((sx - 8) / 10) % 2 == 0
            rect(c, p, sx, 7, 9, 20, if (isOrange) orange else cream)
            rect(c, p, sx, 26, 9, 4, if (isOrange) orangeSh else creamSh)
        }
        // Rich oak merchant table laden with baskets of fruit, spices & lanterns
        boxed(c, p, 10, 44, 108, 24, 0xFF7D4E2B.toInt(), INK)
        rect(c, p, 11, 45, 106, 4, 0xFFA66C41.toInt())
        val items = listOf(0xFFE63946.toInt(), 0xFFFFBE0B.toInt(), 0xFF4CC9F0.toInt(), 0xFF5CE6A0.toInt(), 0xFFB87C4D.toInt(), 0xFFFF7A9E.toInt())
        for (i in 0..5) {
            val ix = 16 + i * 16
            boxed(c, p, ix, 36, 12, 9, items[i], INK)
        }
        return b
    }

    /**
     * #7 Royal Selection Notice Board — Gabled twin-post bulletin board north of Central Fountain
     */
    private fun renderRoyalNoticeBoard(): Bitmap {
        val (b, c) = newBmp(108, 84)
        val p = paint()
        // Heavy oak posts
        boxed(c, p, 12, 24, 8, 54, TIMBER_DARK, INK)
        boxed(c, p, 88, 24, 8, 54, TIMBER_DARK, INK)
        // Cork/plank backing frame
        boxed(c, p, 16, 22, 76, 40, TIMBER_MID, INK)
        rect(c, p, 20, 26, 68, 32, 0xFF573B26.toInt())
        // Pinned royal parchment decrees & crimson wax seals
        boxed(c, p, 24, 29, 18, 24, 0xFFF2E6C8.toInt(), INK)
        rect(c, p, 27, 33, 12, 2, 0xFF7A2832.toInt())
        rect(c, p, 27, 38, 10, 2, 0xFF5C4B3B.toInt())
        boxed(c, p, 46, 28, 18, 26, 0xFFFFF5DB.toInt(), INK)
        rect(c, p, 52, 30, 5, 5, 0xFF284F8E.toInt())
        rect(c, p, 49, 38, 12, 2, 0xFF473729.toInt())
        boxed(c, p, 68, 30, 16, 22, 0xFFEBD9B3.toInt(), INK)
        rect(c, p, 71, 35, 10, 2, 0xFF6B3A24.toInt())
        // Steep shingled notice-board gable roof + gold royal crest
        drawShingledRoof(c, p, 6, 8, 96, 16, 0xFF7D4830.toInt(), 0xFFA66444.toInt(), 0xFF542E1D.toInt(), 0xFF2E180E.toInt(), 8, 5)
        boxed(c, p, 48, 3, 12, 9, 0xFFE6BE53.toInt(), INK)
        return b
    }

    /**
     * Tall Royal Blue Heraldic Crest Banner (variant 0: hanging stone banner, variant 1: tall processional pole banner, animated wind flutter)
     */
    private fun renderRoyalBannerBlue(variant: Int, f: Int): Bitmap {
        val isPole = variant == 1
        val (b, c) = newBmp(44, if (isPole) 96 else 72)
        val p = paint()
        val cx = 22
        val wind = when (f % 4) {
            1 -> 1
            3 -> -1
            else -> 0
        }
        if (isPole) {
            rect(c, p, cx - 2, 10, 4, 80, TIMBER_MID)
            boxed(c, p, cx - 4, 4, 8, 8, 0xFFE6BE53.toInt(), INK)
            rect(c, p, cx - 12, 16, 24, 3, 0xFFE6BE53.toInt())
            // Vertical royal blue swallowtail banner hanging from crossbar
            boxed(c, p, cx - 10 + wind, 19, 20, 46, 0xFF1F4582.toInt(), INK)
            rect(c, p, cx - 8 + wind, 21, 16, 40, 0xFF3166BA.toInt())
            rect(c, p, cx - 2 + wind, 30, 4, 16, 0xFFFFE58F.toInt())
            rect(c, p, cx - 5 + wind, 36, 10, 4, 0xFFFFE58F.toInt())
            rect(c, p, cx - 7 + wind, 65, 6, 6, 0xFF1F4582.toInt())
            rect(c, p, cx + 1 + wind, 65, 6, 6, 0xFF1F4582.toInt())
        } else {
            rect(c, p, cx - 12, 8, 24, 4, 0xFFE6BE53.toInt())
            boxed(c, p, cx - 10 + wind, 12, 20, 44, 0xFF1F4582.toInt(), INK)
            rect(c, p, cx - 8 + wind, 14, 16, 38, 0xFF3166BA.toInt())
            rect(c, p, cx - 2 + wind, 24, 4, 14, 0xFFFFE58F.toInt())
            rect(c, p, cx - 5 + wind, 29, 10, 4, 0xFFFFE58F.toInt())
        }
        return b
    }

    /**
     * Carved white-grey limestone balustrade railing segment (palace terraces & southern canal rampart)
     */
    private fun renderStoneBalustrade(): Bitmap {
        val (b, c) = newBmp(96, 42)
        val p = paint()
        // Bottom plinth + top handrail coping
        boxed(c, p, 2, 30, 92, 9, 0xFF9EA5B0.toInt(), INK)
        boxed(c, p, 2, 10, 92, 7, 0xFFE8ECF2.toInt(), INK)
        // Turned stone balusters
        for (bx in 12..80 step 11) {
            boxed(c, p, bx, 17, 6, 13, 0xFFD4DAE3.toInt(), INK)
            rect(c, p, bx + 1, 18, 2, 11, 0xFFF7FAFC.toInt())
        }
        // End stone piers
        boxed(c, p, 2, 6, 10, 34, 0xFFCFD6E0.toInt(), INK)
        boxed(c, p, 84, 6, 10, 34, 0xFFCFD6E0.toInt(), INK)
        return b
    }

    /**
     * Neat rectangular stone-curbed flowerbed with vivid roses & tulips
     */
    private fun renderFlowerbedRect(variant: Int): Bitmap {
        val (b, c) = newBmp(96, 42)
        val p = paint()
        // Stone border curb & soil
        boxed(c, p, 4, 16, 88, 22, 0xFFA29B92.toInt(), INK)
        rect(c, p, 8, 19, 80, 14, 0xFF473020.toInt())
        // Dense foliage base
        rect(c, p, 9, 13, 78, 14, 0xFF286330.toInt())
        rect(c, p, 12, 11, 72, 12, 0xFF438F46.toInt())
        // Vibrant alternating blossom clusters
        val cols = if (variant % 2 == 0) {
            listOf(0xFFFF668C.toInt(), 0xFFFFD859.toInt(), 0xFF70B8FF.toInt(), 0xFFFF9EC4.toInt(), 0xFFFFFFFF.toInt())
        } else {
            listOf(0xFFB388FF.toInt(), 0xFFFF8040.toInt(), 0xFFFFE066.toInt(), 0xFFFF5C8A.toInt(), 0xFF7BE3FF.toInt())
        }
        var fx = 14
        var idx = 0
        while (fx < 82) {
            val col = cols[idx % cols.size]
            boxed(c, p, fx, 11 + (idx % 3) * 3, 6, 5, col, 0xFF1F4724.toInt())
            rect(c, p, fx + 1, 12 + (idx % 3) * 3, 2, 2, 0xFFFFF8D6.toInt())
            fx += 8
            idx++
        }
        return b
    }

    /**
     * Ornate stone City Gatehouse Pier framing West Gate, East Gate & South Bridge
     */
    private fun renderGateArchPier(): Bitmap {
        val (b, c) = newBmp(56, 92)
        val p = paint()
        drawStoneWall(c, p, 12, 18, 32, 66, 0xFFB8BFC7.toInt(), 0xFFDCE2EA.toInt(), 0xFF838C96.toInt(), 0xFF3E4652.toInt(), 10, 7)
        boxed(c, p, 8, 14, 40, 7, 0xFFE6ECF2.toInt(), INK)
        boxed(c, p, 18, 4, 20, 11, 0xFFD2D8E0.toInt(), INK)
        boxed(c, p, 24, 0, 8, 5, 0xFFE6BE53.toInt(), INK)
        // Small crest shield plaque
        boxed(c, p, 21, 34, 14, 18, 0xFF284F8E.toInt(), 0xFFE6BE53.toInt())
        rect(c, p, 26, 38, 4, 9, 0xFFFFE58F.toInt())
        return b
    }
}
