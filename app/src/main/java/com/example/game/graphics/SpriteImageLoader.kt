package com.example.game.graphics

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.R
import com.example.game.engine.GameBalance
import com.example.game.model.PropAngle
import com.example.game.model.PropType
import java.util.concurrent.ConcurrentHashMap

/**
 * Decodes pre-bundled pixel-art sprite images, paired sheets, 6-frame upright walking strips,
 * 4-frame horizontal animation strips, and angle-specific buildings/stalls/trees from res/drawable.
 * Uses `inSampleSize = 1` for crisp HD pixel decoding (immediately scaling down with nearest-neighbor
 * and recycling full-size temporaries), edge-seeded white-background flood-fill removal, and
 * foot-aligned relative height scaling across animation frames.
 */
object SpriteImageLoader {

    enum class SheetHalf { FULL, LEFT, RIGHT }

    data class SpriteAssetSpec(
        val resId: Int,
        val half: SheetHalf,
        val targetHeightPx: Int,
        val defaultFacesRight: Boolean = true,
        val mirrorX: Boolean = false,
        val aggressiveInteriorClear: Boolean = false
    )

    data class AnimStripSpec(
        val resId: Int,
        val targetHeightPx: Int,
        val defaultFacesRight: Boolean = true,
        val quadruped: Boolean = false,
        val aggressiveInteriorClear: Boolean = false
    )

    data class LoadedSprite(
        val bitmap: ImageBitmap,
        val widthPx: Int,
        val heightPx: Int,
        val defaultFacesRight: Boolean,
        val mirrorX: Boolean = false
    )

    data class CharacterAnimFrames(
        val idle: LoadedSprite,
        val walkFrames: List<LoadedSprite>,
        val runA: LoadedSprite,
        val runB: LoadedSprite,
        val attack: LoadedSprite,
        val defaultFacesRight: Boolean,
        val isMultiFrame: Boolean
    )

    @Volatile
    private var appResources: Resources? = null
    private val spriteCache = ConcurrentHashMap<String, LoadedSprite>()
    private val animCache = ConcurrentHashMap<String, CharacterAnimFrames>()
    private val portraitCache = ConcurrentHashMap<Int, ImageBitmap>()
    private val lock = Any()

    fun init(resources: Resources) {
        if (appResources == null) {
            appResources = resources
        }
    }

    private val bldgH = GameBalance.SPRITE_BLDG_TARGET_H
    private val charH = GameBalance.SPRITE_CHAR_TARGET_H

    private val propAngleSpecs: Map<Pair<PropType, PropAngle>, SpriteAssetSpec> = mapOf(
        // Red Tavern Inn (Front straight-on 3/4, SW iso, SE iso mirrored)
        (PropType.BUILDING_RED_INN to PropAngle.FRONT) to SpriteAssetSpec(
            R.drawable.bldg_inn_orth_1796399770610, SheetHalf.FULL, bldgH
        ),
        (PropType.BUILDING_RED_INN to PropAngle.ISO_SW) to SpriteAssetSpec(
            R.drawable.img_sprite_building_inn_1796398712046, SheetHalf.FULL, bldgH, mirrorX = false
        ),
        (PropType.BUILDING_RED_INN to PropAngle.ISO_SE) to SpriteAssetSpec(
            R.drawable.img_sprite_building_inn_1796398712046, SheetHalf.FULL, bldgH, mirrorX = true
        ),

        // Blue Slate Shop (Front straight-on 3/4, SW iso, SE iso mirrored)
        (PropType.BUILDING_BLUE_SHOP to PropAngle.FRONT) to SpriteAssetSpec(
            R.drawable.bldg_shop_orth_1796399770677, SheetHalf.FULL, bldgH
        ),
        (PropType.BUILDING_BLUE_SHOP to PropAngle.ISO_SW) to SpriteAssetSpec(
            R.drawable.img_sprite_building_shop_1796398712908, SheetHalf.FULL, bldgH, mirrorX = false
        ),
        (PropType.BUILDING_BLUE_SHOP to PropAngle.ISO_SE) to SpriteAssetSpec(
            R.drawable.img_sprite_building_shop_1796398712908, SheetHalf.FULL, bldgH, mirrorX = true
        ),

        // Roswaal Manor (Front symmetrical facade, SW iso, SE iso mirrored)
        (PropType.BUILDING_MANOR to PropAngle.FRONT) to SpriteAssetSpec(
            R.drawable.bldg_manor_orth_1796399770979, SheetHalf.FULL, bldgH + 24
        ),
        (PropType.BUILDING_MANOR to PropAngle.ISO_SW) to SpriteAssetSpec(
            R.drawable.img_sprite_building_manor_1796398712716, SheetHalf.FULL, bldgH + 24, mirrorX = false
        ),
        (PropType.BUILDING_MANOR to PropAngle.ISO_SE) to SpriteAssetSpec(
            R.drawable.img_sprite_building_manor_1796398712716, SheetHalf.FULL, bldgH + 24, mirrorX = true
        ),

        // Stalls (Front straight-on market stall + SW & SE angled stalls)
        (PropType.STALL_ABBLE to PropAngle.FRONT) to SpriteAssetSpec(
            R.drawable.sprite_pair_stall_front_tree2_1796399701886, SheetHalf.LEFT, 184, aggressiveInteriorClear = true
        ),
        (PropType.STALL_ABBLE to PropAngle.ISO_SW) to SpriteAssetSpec(
            R.drawable.img_sprite_pair_fountain_stall_1796398798399, SheetHalf.RIGHT, 184, mirrorX = false, aggressiveInteriorClear = true
        ),
        (PropType.STALL_ABBLE to PropAngle.ISO_SE) to SpriteAssetSpec(
            R.drawable.img_sprite_pair_fountain_stall_1796398798399, SheetHalf.RIGHT, 184, mirrorX = true, aggressiveInteriorClear = true
        ),
        (PropType.STALL_POTION to PropAngle.FRONT) to SpriteAssetSpec(
            R.drawable.sprite_pair_stall_front_tree2_1796399701886, SheetHalf.LEFT, 184, aggressiveInteriorClear = true
        ),
        (PropType.STALL_POTION to PropAngle.ISO_SW) to SpriteAssetSpec(
            R.drawable.img_sprite_pair_fountain_stall_1796398798399, SheetHalf.RIGHT, 184, mirrorX = false, aggressiveInteriorClear = true
        ),
        (PropType.STALL_POTION to PropAngle.ISO_SE) to SpriteAssetSpec(
            R.drawable.img_sprite_pair_fountain_stall_1796398798399, SheetHalf.RIGHT, 184, mirrorX = true, aggressiveInteriorClear = true
        ),

        // New HD Multi-Angle Props (Plaza, Alley, Slums, Interior & Garden)
        (PropType.SLUM_SHACK to PropAngle.ISO_SW) to SpriteAssetSpec(
            R.drawable.img_props_alley_pair_1796465085194, SheetHalf.LEFT, 240, mirrorX = false, aggressiveInteriorClear = true
        ),
        (PropType.SLUM_SHACK to PropAngle.ISO_SE) to SpriteAssetSpec(
            R.drawable.img_props_alley_pair_1796465085194, SheetHalf.LEFT, 240, mirrorX = true, aggressiveInteriorClear = true
        ),
        (PropType.FLOWER_CART to PropAngle.ISO_SW) to SpriteAssetSpec(
            R.drawable.img_props_plaza_pair_1796465082828, SheetHalf.RIGHT, 190, mirrorX = false, aggressiveInteriorClear = true
        ),
        (PropType.FLOWER_CART to PropAngle.ISO_SE) to SpriteAssetSpec(
            R.drawable.img_props_plaza_pair_1796465082828, SheetHalf.RIGHT, 190, mirrorX = true, aggressiveInteriorClear = true
        ),
        (PropType.ALLEY_DEBRIS to PropAngle.ISO_SW) to SpriteAssetSpec(
            R.drawable.img_props_alley_pair_1796465085194, SheetHalf.RIGHT, 140, mirrorX = false, aggressiveInteriorClear = true
        ),
        (PropType.ALLEY_DEBRIS to PropAngle.ISO_SE) to SpriteAssetSpec(
            R.drawable.img_props_alley_pair_1796465085194, SheetHalf.RIGHT, 140, mirrorX = true, aggressiveInteriorClear = true
        ),
        (PropType.ROYAL_BANNER to PropAngle.ISO_SW) to SpriteAssetSpec(
            R.drawable.img_props_slums_pair_1796465086304, SheetHalf.RIGHT, 210, mirrorX = false, aggressiveInteriorClear = true
        ),
        (PropType.ROYAL_BANNER to PropAngle.ISO_SE) to SpriteAssetSpec(
            R.drawable.img_props_slums_pair_1796465086304, SheetHalf.RIGHT, 210, mirrorX = true, aggressiveInteriorClear = true
        ),
        (PropType.ROSE_ARCH to PropAngle.ISO_SW) to SpriteAssetSpec(
            R.drawable.img_props_interior_pair_1796465087665, SheetHalf.RIGHT, 224, mirrorX = false, aggressiveInteriorClear = true
        ),
        (PropType.ROSE_ARCH to PropAngle.ISO_SE) to SpriteAssetSpec(
            R.drawable.img_props_interior_pair_1796465087665, SheetHalf.RIGHT, 224, mirrorX = true, aggressiveInteriorClear = true
        ),
        (PropType.ROYAL_STATUE to PropAngle.ISO_SE) to SpriteAssetSpec(
            R.drawable.img_props_plaza_pair_1796465082828, SheetHalf.LEFT, 220, mirrorX = true, aggressiveInteriorClear = true
        )
    )

    private val propBaseSpecs: Map<PropType, SpriteAssetSpec> = mapOf(
        PropType.TREE_LUSH to SpriteAssetSpec(
            R.drawable.img_sprite_tree_lush_1796398710917, SheetHalf.FULL, 256, aggressiveInteriorClear = true
        ),
        PropType.FOUNTAIN_PLAZA to SpriteAssetSpec(
            R.drawable.img_sprite_pair_fountain_stall_1796398798399, SheetHalf.LEFT, 256, aggressiveInteriorClear = true
        ),
        PropType.BUILDING_RED_INN to SpriteAssetSpec(
            R.drawable.img_sprite_building_inn_1796398712046, SheetHalf.FULL, bldgH
        ),
        PropType.BUILDING_BLUE_SHOP to SpriteAssetSpec(
            R.drawable.img_sprite_building_shop_1796398712908, SheetHalf.FULL, bldgH
        ),
        PropType.BUILDING_MANOR to SpriteAssetSpec(
            R.drawable.img_sprite_building_manor_1796398712716, SheetHalf.FULL, bldgH + 24
        ),
        PropType.STALL_ABBLE to SpriteAssetSpec(
            R.drawable.img_sprite_pair_fountain_stall_1796398798399, SheetHalf.RIGHT, 184, aggressiveInteriorClear = true
        ),
        PropType.STALL_POTION to SpriteAssetSpec(
            R.drawable.img_sprite_pair_fountain_stall_1796398798399, SheetHalf.RIGHT, 184, aggressiveInteriorClear = true
        ),
        PropType.ROYAL_STATUE to SpriteAssetSpec(
            R.drawable.img_props_plaza_pair_1796465082828, SheetHalf.LEFT, 220, aggressiveInteriorClear = true
        ),
        PropType.FLOWER_CART to SpriteAssetSpec(
            R.drawable.img_props_plaza_pair_1796465082828, SheetHalf.RIGHT, 190, aggressiveInteriorClear = true
        ),
        PropType.SLUM_SHACK to SpriteAssetSpec(
            R.drawable.img_props_alley_pair_1796465085194, SheetHalf.LEFT, 240, aggressiveInteriorClear = true
        ),
        PropType.ALLEY_DEBRIS to SpriteAssetSpec(
            R.drawable.img_props_alley_pair_1796465085194, SheetHalf.RIGHT, 140, aggressiveInteriorClear = true
        ),
        PropType.LOOT_HOUSE_EXT to SpriteAssetSpec(
            R.drawable.img_props_slums_pair_1796465086304, SheetHalf.LEFT, 256, aggressiveInteriorClear = true
        ),
        PropType.ROYAL_BANNER to SpriteAssetSpec(
            R.drawable.img_props_slums_pair_1796465086304, SheetHalf.RIGHT, 210, aggressiveInteriorClear = true
        ),
        PropType.TAVERN_COUNTER to SpriteAssetSpec(
            R.drawable.img_props_interior_pair_1796465087665, SheetHalf.LEFT, 190, aggressiveInteriorClear = true
        ),
        PropType.ROSE_ARCH to SpriteAssetSpec(
            R.drawable.img_props_interior_pair_1796465087665, SheetHalf.RIGHT, 224, aggressiveInteriorClear = true
        )
    )

    private val treeVariant1Spec = SpriteAssetSpec(
        R.drawable.sprite_pair_stall_front_tree2_1796399701886, SheetHalf.RIGHT, 264, aggressiveInteriorClear = true
    )

    /**
     * Primary 6-frame horizontal strips: [0]=idle, [1..4]=calm upright walk cycle, [5]=attack.
     * Includes faithful Elsa Granhiert sheet (braid, violet rose, fur collar, crimson-lined cloak, dual kukri).
     */
    private val walkStrip6Specs: Map<String, AnimStripSpec> = mapOf(
        "SUBARU" to AnimStripSpec(R.drawable.img_walk_strip_subaru_1796458869460, charH, defaultFacesRight = true),
        "EMILIA" to AnimStripSpec(R.drawable.img_walk_strip_emilia_1796458872359, charH, defaultFacesRight = true),
        "REM" to AnimStripSpec(R.drawable.img_walk_strip_rem_1796458875245, charH, defaultFacesRight = true),
        "ELSA" to AnimStripSpec(R.drawable.img_walk_strip_elsa_1796458820744, charH + 8, defaultFacesRight = true, aggressiveInteriorClear = true),
        "THUG" to AnimStripSpec(R.drawable.img_walk_strip_thug_1796458874336, charH, defaultFacesRight = true, aggressiveInteriorClear = true),
        "SLUM_BRUTE" to AnimStripSpec(R.drawable.img_walk_strip_thug_1796458874336, charH + 16, defaultFacesRight = true, aggressiveInteriorClear = true)
    )

    /**
     * 4-frame strips for characters without dedicated 6-frame walk sheets.
     * Humanoids synthesize 4 calm upright walk frames from [idle] while reserving [runA]/[runB] for sprinting.
     */
    private val animStrip4Specs: Map<String, AnimStripSpec> = mapOf(
        "RAM" to AnimStripSpec(R.drawable.anim_strip_ram_1796399662745, charH, defaultFacesRight = true),
        "BEATRICE" to AnimStripSpec(R.drawable.anim_strip_beatrice_1796399662024, (charH * 0.88f).toInt(), defaultFacesRight = true),
        "REINHARD" to AnimStripSpec(R.drawable.anim_strip_reinhard_1796399663262, charH + 10, defaultFacesRight = true),
        "WOLGARM_PUP" to AnimStripSpec(R.drawable.anim_strip_wolgarm_row_1796399698204, (charH * 0.86f).toInt(), defaultFacesRight = true, quadruped = true, aggressiveInteriorClear = true),
        "WOLGARM_ALPHA" to AnimStripSpec(R.drawable.anim_strip_wolgarm_row_1796399698204, (charH * 1.12f).toInt(), defaultFacesRight = true, quadruped = true, aggressiveInteriorClear = true)
    )

    private val characterSpecs: Map<String, SpriteAssetSpec> = mapOf(
        "SUBARU" to SpriteAssetSpec(R.drawable.img_sprite_pair_subaru_emilia_1796398756875, SheetHalf.LEFT, charH, defaultFacesRight = true),
        "EMILIA" to SpriteAssetSpec(R.drawable.img_sprite_pair_subaru_emilia_1796398756875, SheetHalf.RIGHT, charH, defaultFacesRight = false),
        "REM" to SpriteAssetSpec(R.drawable.img_sprite_pair_rem_ram_1796398757379, SheetHalf.LEFT, charH, defaultFacesRight = true),
        "RAM" to SpriteAssetSpec(R.drawable.img_sprite_pair_rem_ram_1796398757379, SheetHalf.RIGHT, charH, defaultFacesRight = false),
        "REINHARD" to SpriteAssetSpec(R.drawable.img_sprite_pair_reinhard_elsa_1796398759405, SheetHalf.LEFT, charH + 8, defaultFacesRight = true),
        "ELSA" to SpriteAssetSpec(R.drawable.img_sprite_pair_reinhard_elsa_1796398759405, SheetHalf.RIGHT, charH + 6, defaultFacesRight = false, aggressiveInteriorClear = true),
        "BEATRICE" to SpriteAssetSpec(R.drawable.img_sprite_pair_beatrice_felt_1796398759963, SheetHalf.LEFT, (charH * 0.88f).toInt(), defaultFacesRight = false),
        "FELT" to SpriteAssetSpec(R.drawable.img_sprite_pair_beatrice_felt_1796398759963, SheetHalf.RIGHT, (charH * 0.92f).toInt(), defaultFacesRight = false, aggressiveInteriorClear = true),
        "ROM" to SpriteAssetSpec(R.drawable.img_sprite_pair_rom_kadomon_1796398798657, SheetHalf.LEFT, charH + 22, defaultFacesRight = true, aggressiveInteriorClear = true),
        "KADOMON" to SpriteAssetSpec(R.drawable.img_sprite_pair_rom_kadomon_1796398798657, SheetHalf.RIGHT, charH + 6, defaultFacesRight = false, aggressiveInteriorClear = true),
        "PLUM" to SpriteAssetSpec(R.drawable.img_sprite_pair_plum_puck_1796398797428, SheetHalf.LEFT, (charH * 0.80f).toInt(), defaultFacesRight = true, aggressiveInteriorClear = true),
        "PUCK" to SpriteAssetSpec(R.drawable.img_sprite_pair_plum_puck_1796398797428, SheetHalf.RIGHT, (charH * 0.62f).toInt(), defaultFacesRight = false, aggressiveInteriorClear = true),
        "GUARD" to SpriteAssetSpec(R.drawable.img_sprite_pair_guard_merchant_1796398797657, SheetHalf.LEFT, charH + 6, defaultFacesRight = true),
        "MERCHANT" to SpriteAssetSpec(R.drawable.img_sprite_pair_guard_merchant_1796398797657, SheetHalf.RIGHT, charH, defaultFacesRight = false),
        "INNKEEPER" to SpriteAssetSpec(R.drawable.img_sprite_pair_guard_merchant_1796398797657, SheetHalf.RIGHT, charH, defaultFacesRight = false),
        "THUG" to SpriteAssetSpec(R.drawable.img_sprite_pair_thug_wolgarm_1796398798497, SheetHalf.LEFT, charH, defaultFacesRight = true, aggressiveInteriorClear = true),
        "SLUM_BRUTE" to SpriteAssetSpec(R.drawable.img_sprite_pair_thug_wolgarm_1796398798497, SheetHalf.LEFT, charH + 16, defaultFacesRight = true, aggressiveInteriorClear = true),
        "WOLGARM_PUP" to SpriteAssetSpec(R.drawable.img_sprite_pair_thug_wolgarm_1796398798497, SheetHalf.RIGHT, (charH * 0.86f).toInt(), defaultFacesRight = false, aggressiveInteriorClear = true),
        "WOLGARM_ALPHA" to SpriteAssetSpec(R.drawable.img_sprite_pair_thug_wolgarm_1796398798497, SheetHalf.RIGHT, (charH * 1.12f).toInt(), defaultFacesRight = false, aggressiveInteriorClear = true),
        // Living Royal Capital citizen species & kid pickpocket thief (all generated HD pixel-art sprites)
        "CITIZEN_HUMAN_M" to SpriteAssetSpec(R.drawable.npc_human_dwarf_1796475681923, SheetHalf.LEFT, charH, defaultFacesRight = true),
        "CITIZEN_DWARF" to SpriteAssetSpec(R.drawable.npc_human_dwarf_1796475681923, SheetHalf.RIGHT, (charH * 0.88f).toInt(), defaultFacesRight = true, aggressiveInteriorClear = true),
        "CITIZEN_ELF" to SpriteAssetSpec(R.drawable.npc_elf_lizard_1796475683612, SheetHalf.LEFT, charH + 3, defaultFacesRight = true),
        "CITIZEN_LIZARDMAN" to SpriteAssetSpec(R.drawable.npc_elf_lizard_1796475683612, SheetHalf.RIGHT, charH + 8, defaultFacesRight = true, aggressiveInteriorClear = true),
        "KID_THIEF" to SpriteAssetSpec(R.drawable.npc_thief_woman_1796475684814, SheetHalf.LEFT, (charH * 0.74f).toInt(), defaultFacesRight = true, aggressiveInteriorClear = true),
        "CITIZEN_HUMAN_F" to SpriteAssetSpec(R.drawable.npc_thief_woman_1796475684814, SheetHalf.RIGHT, charH - 2, defaultFacesRight = true, aggressiveInteriorClear = false)
    )

    private val dragonCarriageSpec = SpriteAssetSpec(
        R.drawable.dragon_trade_carriage_1796475685898,
        SheetHalf.FULL,
        204,
        defaultFacesRight = true,
        aggressiveInteriorClear = true
    )

    fun hasImageProp(type: PropType): Boolean = type in propBaseSpecs

    fun hasCharacterImage(roleKey: String): Boolean =
        roleKey in walkStrip6Specs || roleKey in animStrip4Specs || roleKey in characterSpecs

    fun hasMultiFrameStrip(roleKey: String): Boolean =
        roleKey in walkStrip6Specs || roleKey in animStrip4Specs

    fun hasDedicatedWalkStrip(roleKey: String): Boolean = roleKey in walkStrip6Specs

    fun hasPropAngleVariant(type: PropType, angle: PropAngle): Boolean = (type to angle) in propAngleSpecs

    fun getCarriageImage(): LoadedSprite? = getOrLoad("PROP_DRAGON_CARRIAGE", dragonCarriageSpec)

    fun getPropImage(type: PropType, angle: PropAngle = PropAngle.ISO_SW, variant: Int = 0): LoadedSprite? {
        if (type == PropType.TREE_LUSH && (variant and 1) == 1) {
            return getOrLoad("PROP_TREE_BIRCH", treeVariant1Spec)
        }
        val spec = propAngleSpecs[type to angle] ?: propBaseSpecs[type] ?: return null
        val key = "PROP_${type.name}_${angle.name}_$variant"
        return getOrLoad(key, spec)
    }

    fun getCharacterImage(roleKey: String): LoadedSprite? =
        getCharacterAnimFrames(roleKey)?.idle

    /**
     * Loads a dialogue bust portrait and automatically removes solid opaque white backgrounds
     * (e.g., Kadomon) via corner-verified edge BFS + gentle fringe erosion, without altering
     * already-transparent PNGs or portraits with light coats touching corners (Old Man Rom).
     */
    fun getCleanPortrait(resId: Int): ImageBitmap? {
        portraitCache[resId]?.let { return it }
        val res = appResources ?: return null
        synchronized(lock) {
            portraitCache[resId]?.let { return it }
            val decoded = decodeResourceSafe(res, resId) ?: return null
            val maxDim = 560
            val bmp = if (decoded.width > maxDim || decoded.height > maxDim) {
                val scale = maxDim.toFloat() / maxOf(decoded.width, decoded.height).toFloat()
                val nw = (decoded.width * scale).toInt().coerceAtLeast(32)
                val nh = (decoded.height * scale).toInt().coerceAtLeast(32)
                val scaled = Bitmap.createScaledBitmap(decoded, nw, nh, true)
                if (scaled !== decoded) decoded.recycle()
                scaled
            } else {
                decoded
            }

            val finalBmp = if (resId != R.drawable.img_portrait_rom && hasOpaqueWhiteCorners(bmp)) {
                stripPortraitWhiteBg(bmp)
            } else {
                bmp
            }
            if (finalBmp !== bmp) bmp.recycle()
            val img = finalBmp.asImageBitmap()
            portraitCache[resId] = img
            return img
        }
    }

    private fun hasOpaqueWhiteCorners(bmp: Bitmap): Boolean {
        val w = bmp.width
        val h = bmp.height
        if (w < 4 || h < 4) return false
        val corners = arrayOf(
            bmp.getPixel(1, 1),
            bmp.getPixel(w - 2, 1),
            bmp.getPixel(1, h - 2),
            bmp.getPixel(w - 2, h - 2)
        )
        var whiteCorners = 0
        for (c in corners) {
            val a = (c ushr 24) and 0xFF
            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF
            if (a >= 245 && r >= 242 && g >= 242 && b >= 242 && (maxOf(r, g, b) - minOf(r, g, b)) <= 12) {
                whiteCorners++
            }
        }
        return whiteCorners >= 2
    }

    private fun stripPortraitWhiteBg(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        fun isWhite(c: Int): Boolean {
            val a = (c ushr 24) and 0xFF
            if (a == 0) return true
            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF
            return r >= 226 && g >= 226 && b >= 226 && (maxOf(r, g, b) - minOf(r, g, b)) <= 24
        }

        val visited = BooleanArray(w * h)
        val queue = IntArray(w * h)
        var head = 0
        var tail = 0

        fun push(x: Int, y: Int) {
            val idx = y * w + x
            if (!visited[idx] && isWhite(pixels[idx])) {
                visited[idx] = true
                queue[tail++] = idx
            }
        }
        for (x in 0 until w) {
            push(x, 0)
            push(x, h - 1)
        }
        for (y in 0 until h) {
            push(0, y)
            push(w - 1, y)
        }
        while (head < tail) {
            val idx = queue[head++]
            pixels[idx] = 0x00000000
            val x = idx % w
            val y = idx / w
            if (x > 0) push(x - 1, y)
            if (x + 1 < w) push(x + 1, y)
            if (y > 0) push(x, y - 1)
            if (y + 1 < h) push(x, y + 1)
        }

        // Clear enclosed pure-white gaps (e.g. between arm and torso) surrounded by dark ink outlines
        val seenHole = visited.copyOf()
        val comp = IntArray(w * h)
        for (sy in 1 until h - 1) {
            for (sx in 1 until w - 1) {
                val sIdx = sy * w + sx
                if (seenHole[sIdx]) continue
                val sc = pixels[sIdx]
                if ((sc ushr 24) == 0) continue
                val sr = (sc ushr 16) and 0xFF
                val sg = (sc ushr 8) and 0xFF
                val sb = sc and 0xFF
                if (sr < 248 || sg < 248 || sb < 248 || (maxOf(sr, sg, sb) - minOf(sr, sg, sb)) > 6) continue

                var ch = 0
                var ct = 0
                seenHole[sIdx] = true
                comp[ct++] = sIdx
                var totalBorder = 0
                var darkBorder = 0
                while (ch < ct) {
                    val idx = comp[ch++]
                    val cx = idx % w
                    val cy = idx / w
                    val nbs = intArrayOf(
                        if (cx > 0) idx - 1 else -1,
                        if (cx + 1 < w) idx + 1 else -1,
                        if (cy > 0) idx - w else -1,
                        if (cy + 1 < h) idx + w else -1
                    )
                    for (nb in nbs) {
                        if (nb < 0 || seenHole[nb]) continue
                        val nc = pixels[nb]
                        if ((nc ushr 24) == 0) continue
                        val nr = (nc ushr 16) and 0xFF
                        val ng = (nc ushr 8) and 0xFF
                        val nbB = nc and 0xFF
                        if (nr >= 246 && ng >= 246 && nbB >= 246 && (maxOf(nr, ng, nbB) - minOf(nr, ng, nbB)) <= 8) {
                            seenHole[nb] = true
                            comp[ct++] = nb
                        } else {
                            totalBorder++
                            val luma = (nr * 3 + ng * 6 + nbB) / 10
                            if (luma < 120) darkBorder++
                        }
                    }
                }
                if (ct >= 40 && totalBorder > 0 && darkBorder.toFloat() / totalBorder >= 0.48f) {
                    for (i in 0 until ct) pixels[comp[i]] = 0x00000000
                }
            }
        }

        // Single-pass light anti-halo erosion
        val snap = pixels.copyOf()
        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val idx = y * w + x
                val c = snap[idx]
                if ((c ushr 24) == 0) continue
                val r = (c ushr 16) and 0xFF
                val g = (c ushr 8) and 0xFF
                val b = c and 0xFF
                if (r >= 205 && g >= 205 && b >= 205 && (maxOf(r, g, b) - minOf(r, g, b)) <= 28) {
                    if (snap[idx - 1] == 0 || snap[idx + 1] == 0 || snap[idx - w] == 0 || snap[idx + w] == 0) {
                        pixels[idx] = 0x00000000
                    }
                }
            }
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    fun getCharacterAnimFrames(roleKey: String): CharacterAnimFrames? {
        animCache[roleKey]?.let { return it }
        val res = appResources ?: return null
        synchronized(lock) {
            animCache[roleKey]?.let { return it }
            val frames = when {
                roleKey in walkStrip6Specs -> decodeAnimStrip6(res, walkStrip6Specs.getValue(roleKey))
                roleKey in animStrip4Specs -> decodeAnimStrip4(res, animStrip4Specs.getValue(roleKey))
                else -> {
                    val singleSpec = characterSpecs[roleKey] ?: return null
                    val rawBmp = decodeAndExtractBitmap(res, singleSpec) ?: return null
                    val idle = toLoadedSprite(rawBmp, singleSpec.defaultFacesRight, singleSpec.mirrorX)
                    val walk = if (roleKey == "PUCK") {
                        listOf(idle, idle, idle, idle)
                    } else {
                        synthesizeUprightWalkFrames(rawBmp, singleSpec.defaultFacesRight, singleSpec.mirrorX)
                    }
                    CharacterAnimFrames(
                        idle = idle,
                        walkFrames = walk,
                        runA = walk[0],
                        runB = walk[2],
                        attack = idle,
                        defaultFacesRight = singleSpec.defaultFacesRight,
                        isMultiFrame = roleKey != "PUCK"
                    )
                }
            }
            if (frames != null) {
                animCache[roleKey] = frames
            }
            return frames
        }
    }

    private fun getOrLoad(cacheKey: String, spec: SpriteAssetSpec): LoadedSprite? {
        spriteCache[cacheKey]?.let { return it }
        val res = appResources ?: return null
        synchronized(lock) {
            spriteCache[cacheKey]?.let { return it }
            val bmp = decodeAndExtractBitmap(res, spec) ?: return null
            val loaded = toLoadedSprite(bmp, spec.defaultFacesRight, spec.mirrorX)
            spriteCache[cacheKey] = loaded
            return loaded
        }
    }

    private fun decodeAnimStrip6(res: Resources, spec: AnimStripSpec): CharacterAnimFrames? {
        val decoded = decodeResourceSafe(res, spec.resId) ?: return null
        val splitCols = findMultiSplitColumns(decoded, 6)
        val rawSlices = listOf(0, splitCols[0], splitCols[1], splitCols[2], splitCols[3], splitCols[4], decoded.width)
        val croppedPoses = ArrayList<Bitmap>(6)
        var tallestPoseH = 1
        for (i in 0 until 6) {
            val sx = rawSlices[i]
            val ex = rawSlices[i + 1].coerceAtLeast(sx + 1)
            val slice = Bitmap.createBitmap(decoded, sx, 0, ex - sx, decoded.height)
            val cropped = makeTransparentAndCrop(slice, spec.aggressiveInteriorClear)
            if (cropped !== slice) slice.recycle()
            if (cropped.height > tallestPoseH) tallestPoseH = cropped.height
            croppedPoses.add(cropped)
        }
        decoded.recycle()

        val loaded = croppedPoses.map { pose ->
            val scaled = scalePoseProportional(pose, tallestPoseH, spec.targetHeightPx)
            toLoadedSprite(scaled, spec.defaultFacesRight)
        }
        val walk = listOf(loaded[1], loaded[2], loaded[3], loaded[4])
        // Reuse the strip's widest upright stride frames for RUN so outfit/face stay 100% consistent
        return CharacterAnimFrames(
            idle = loaded[0],
            walkFrames = walk,
            runA = loaded[1],
            runB = loaded[3],
            attack = loaded[5],
            defaultFacesRight = spec.defaultFacesRight,
            isMultiFrame = true
        )
    }

    private fun decodeAnimStrip4(res: Resources, spec: AnimStripSpec): CharacterAnimFrames? {
        val decoded = decodeResourceSafe(res, spec.resId) ?: return null
        val splitCols = findMultiSplitColumns(decoded, 4)
        val rawSlices = listOf(0, splitCols[0], splitCols[1], splitCols[2], decoded.width)
        val croppedPoses = ArrayList<Bitmap>(4)
        var tallestPoseH = 1
        for (i in 0 until 4) {
            val sx = rawSlices[i]
            val ex = rawSlices[i + 1].coerceAtLeast(sx + 1)
            val slice = Bitmap.createBitmap(decoded, sx, 0, ex - sx, decoded.height)
            val cropped = makeTransparentAndCrop(slice, spec.aggressiveInteriorClear)
            if (cropped !== slice) slice.recycle()
            if (cropped.height > tallestPoseH) tallestPoseH = cropped.height
            croppedPoses.add(cropped)
        }
        decoded.recycle()

        val scaledBitmaps = croppedPoses.map { pose ->
            scalePoseProportional(pose, tallestPoseH, spec.targetHeightPx)
        }
        val loaded = scaledBitmaps.map { bmp -> toLoadedSprite(bmp, spec.defaultFacesRight) }
        val walk = if (spec.quadruped) {
            listOf(loaded[0], loaded[1], loaded[0], loaded[2])
        } else {
            // Synthesize gentle upright stepping frames from idle so characters don't look hunched/sprinting while walking
            synthesizeUprightWalkFrames(scaledBitmaps[0], spec.defaultFacesRight, mirrorX = false)
        }
        return CharacterAnimFrames(
            idle = loaded[0],
            walkFrames = walk,
            runA = loaded[1],
            runB = loaded[2],
            attack = loaded[3],
            defaultFacesRight = spec.defaultFacesRight,
            isMultiFrame = true
        )
    }

    /**
     * Synthesizes a 4-frame calm, upright walk cycle from an [idleBmp] by keeping the upper torso
     * upright (with a subtle 1px passing-pose lift) and softly shifting the lower-leg/foot region
     * horizontally in alternating stride offsets.
     */
    private fun synthesizeUprightWalkFrames(
        idleBmp: Bitmap,
        defaultFacesRight: Boolean,
        mirrorX: Boolean
    ): List<LoadedSprite> {
        val w = idleBmp.width
        val h = idleBmp.height
        val src = IntArray(w * h)
        idleBmp.getPixels(src, 0, w, 0, 0, w, h)

        val splitY = (h * 0.70f).toInt().coerceIn(2, h - 2)
        val midX = w / 2
        val maxShift = (w * 0.045f).toInt().coerceIn(2, 5)
        val bobPx = (h * 0.014f).toInt().coerceIn(1, 3)

        // [leftStep, passing, rightStep, passing]
        data class StepPose(val leftLegDx: Int, val rightLegDx: Int, val torsoDy: Int, val leftFootLift: Int, val rightFootLift: Int)
        val poses = listOf(
            StepPose(-maxShift, maxShift, 0, 0, bobPx),
            StepPose(0, 0, -bobPx, 0, 0),
            StepPose(maxShift, -maxShift, 0, bobPx, 0),
            StepPose(0, 0, -bobPx, 0, 0)
        )

        return poses.map { pose ->
            val out = IntArray(w * h)
            for (y in 0 until h) {
                if (y < splitY) {
                    val dstY = (y + pose.torsoDy).coerceIn(0, h - 1)
                    System.arraycopy(src, y * w, out, dstY * w, w)
                } else {
                    val legFrac = (y - splitY).toFloat() / (h - splitY).coerceAtLeast(1).toFloat()
                    for (x in 0 until w) {
                        val c = src[y * w + x]
                        if ((c ushr 24) == 0) continue
                        val isLeft = x < midX
                        val dx = ((if (isLeft) pose.leftLegDx else pose.rightLegDx) * legFrac).toInt()
                        val dy = -((if (isLeft) pose.leftFootLift else pose.rightFootLift) * legFrac).toInt()
                        val nx = (x + dx).coerceIn(0, w - 1)
                        val ny = (y + dy).coerceIn(0, h - 1)
                        out[ny * w + nx] = c
                    }
                }
            }
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            bmp.setPixels(out, 0, w, 0, 0, w, h)
            toLoadedSprite(bmp, defaultFacesRight, mirrorX)
        }
    }

    private fun decodeResourceSafe(res: Resources, resId: Int): Bitmap? {
        val hiOpts = BitmapFactory.Options().apply {
            inScaled = false
            inSampleSize = 1
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return try {
            BitmapFactory.decodeResource(res, resId, hiOpts)
        } catch (_: OutOfMemoryError) {
            val fallback = BitmapFactory.Options().apply {
                inScaled = false
                inSampleSize = 2
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeResource(res, resId, fallback)
        }
    }

    private fun scalePoseProportional(pose: Bitmap, tallestPoseH: Int, targetHeightPx: Int): Bitmap {
        val relRatio = (pose.height.toFloat() / tallestPoseH.toFloat()).coerceIn(0.68f, 1.06f)
        val dstH = (targetHeightPx * relRatio).toInt().coerceAtLeast(16)
        val aspect = pose.width.toFloat() / pose.height.coerceAtLeast(1).toFloat()
        val dstW = (dstH * aspect).toInt().coerceAtLeast(16)
        return if (pose.height != dstH) {
            val scaled = Bitmap.createScaledBitmap(pose, dstW, dstH, false)
            if (scaled !== pose) pose.recycle()
            scaled
        } else {
            pose
        }
    }

    private fun decodeAndExtractBitmap(res: Resources, spec: SpriteAssetSpec): Bitmap? {
        val decoded = decodeResourceSafe(res, spec.resId) ?: return null
        val slice = when (spec.half) {
            SheetHalf.FULL -> decoded
            SheetHalf.LEFT -> {
                val splitX = findSplitColumnInRange(decoded, 0.40f, 0.60f)
                Bitmap.createBitmap(decoded, 0, 0, splitX.coerceAtLeast(1), decoded.height)
            }
            SheetHalf.RIGHT -> {
                val splitX = findSplitColumnInRange(decoded, 0.40f, 0.60f)
                val remW = (decoded.width - splitX).coerceAtLeast(1)
                Bitmap.createBitmap(decoded, splitX, 0, remW, decoded.height)
            }
        }
        if (slice !== decoded) decoded.recycle()

        val transparentCropped = makeTransparentAndCrop(slice, spec.aggressiveInteriorClear)
        if (transparentCropped !== slice) slice.recycle()

        val aspect = transparentCropped.width.toFloat() / transparentCropped.height.coerceAtLeast(1).toFloat()
        val dstH = spec.targetHeightPx.coerceAtLeast(16)
        val dstW = (dstH * aspect).toInt().coerceAtLeast(16)
        return if (transparentCropped.height != dstH) {
            val scaled = Bitmap.createScaledBitmap(transparentCropped, dstW, dstH, false)
            if (scaled !== transparentCropped) transparentCropped.recycle()
            scaled
        } else {
            transparentCropped
        }
    }

    private fun toLoadedSprite(bmp: Bitmap, defaultFacesRight: Boolean, mirrorX: Boolean = false): LoadedSprite =
        LoadedSprite(
            bitmap = bmp.asImageBitmap(),
            widthPx = bmp.width,
            heightPx = bmp.height,
            defaultFacesRight = defaultFacesRight,
            mirrorX = mirrorX
        )

    private fun findMultiSplitColumns(bmp: Bitmap, count: Int): IntArray {
        val cuts = IntArray(count - 1)
        val margin = (0.32f / count.toFloat()).coerceIn(0.035f, 0.08f)
        for (i in 1 until count) {
            val center = i.toFloat() / count.toFloat()
            cuts[i - 1] = findSplitColumnInRange(
                bmp,
                (center - margin).coerceAtLeast(0.03f),
                (center + margin).coerceAtMost(0.97f)
            )
        }
        return cuts
    }

    private fun findSplitColumnInRange(bmp: Bitmap, minFrac: Float, maxFrac: Float): Int {
        val w = bmp.width
        val h = bmp.height
        val startX = (w * minFrac).toInt().coerceIn(1, w - 2)
        val endX = (w * maxFrac).toInt().coerceIn(startX, w - 2)
        var bestX = (startX + endX) / 2
        var bestScore = -1L
        val stepY = (h / 96).coerceAtLeast(1)
        for (x in startX..endX) {
            var whiteScore = 0L
            for (y in 0 until h step stepY) {
                val c = bmp.getPixel(x, y)
                val r = (c ushr 16) and 0xFF
                val g = (c ushr 8) and 0xFF
                val b = c and 0xFF
                whiteScore += (r + g + b).toLong()
            }
            if (whiteScore > bestScore) {
                bestScore = whiteScore
                bestX = x
            }
        }
        return bestX
    }

    private fun makeTransparentAndCrop(src: Bitmap, aggressiveInteriorClear: Boolean = false): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        fun isBgWhite(argb: Int): Boolean {
            if ((argb ushr 24) == 0) return true
            val r = (argb ushr 16) and 0xFF
            val g = (argb ushr 8) and 0xFF
            val b = argb and 0xFF
            val maxC = maxOf(r, g, b)
            val minC = minOf(r, g, b)
            return r >= 222 && g >= 222 && b >= 222 && (maxC - minC) <= 28
        }

        val visited = BooleanArray(w * h)
        val queue = IntArray(w * h)
        var head = 0
        var tail = 0

        fun enqueueIfBg(x: Int, y: Int) {
            val idx = y * w + x
            if (!visited[idx] && isBgWhite(pixels[idx])) {
                visited[idx] = true
                queue[tail++] = idx
            }
        }

        for (x in 0 until w) {
            enqueueIfBg(x, 0)
            enqueueIfBg(x, h - 1)
        }
        for (y in 0 until h) {
            enqueueIfBg(0, y)
            enqueueIfBg(w - 1, y)
        }

        while (head < tail) {
            val idx = queue[head++]
            pixels[idx] = 0x00000000
            val x = idx % w
            val y = idx / w
            if (x > 0) enqueueIfBg(x - 1, y)
            if (x + 1 < w) enqueueIfBg(x + 1, y)
            if (y > 0) enqueueIfBg(x, y - 1)
            if (y + 1 < h) enqueueIfBg(x, y + 1)
        }

        // Enclosed interior pure-white hole removal (clears sky/paper trapped in arches, trees, stalls, arms, spokes)
        val minInterior = if (aggressiveInteriorClear) 242 else 248
        val maxInteriorDiff = if (aggressiveInteriorClear) 12 else 6
        val minCompSize = if (aggressiveInteriorClear) 6 else 16
        val minDarkRatio = if (aggressiveInteriorClear) 0.32f else 0.55f
        val holeVisited = visited.copyOf()
        val compBuf = IntArray(w * h)

        for (sy in 1 until h - 1) {
            for (sx in 1 until w - 1) {
                val startIdx = sy * w + sx
                if (holeVisited[startIdx]) continue
                val sc = pixels[startIdx]
                if ((sc ushr 24) == 0) continue
                val sr = (sc ushr 16) and 0xFF
                val sg = (sc ushr 8) and 0xFF
                val sb = sc and 0xFF
                if (sr < minInterior || sg < minInterior || sb < minInterior ||
                    (maxOf(sr, sg, sb) - minOf(sr, sg, sb)) > maxInteriorDiff
                ) continue

                var ch = 0
                var ct = 0
                holeVisited[startIdx] = true
                compBuf[ct++] = startIdx
                var totalBorder = 0
                var darkBorder = 0
                while (ch < ct) {
                    val idx = compBuf[ch++]
                    val cx = idx % w
                    val cy = idx / w
                    if (cx > 0) {
                        val nb = idx - 1
                        if (!holeVisited[nb]) {
                            val nc = pixels[nb]
                            if ((nc ushr 24) > 0) {
                                val nr = (nc ushr 16) and 0xFF
                                val ng = (nc ushr 8) and 0xFF
                                val nbB = nc and 0xFF
                                if (nr >= minInterior && ng >= minInterior && nbB >= minInterior &&
                                    (maxOf(nr, ng, nbB) - minOf(nr, ng, nbB)) <= maxInteriorDiff
                                ) {
                                    holeVisited[nb] = true
                                    compBuf[ct++] = nb
                                } else {
                                    totalBorder++
                                    if ((nr * 3 + ng * 6 + nbB) / 10 < 108) darkBorder++
                                }
                            }
                        }
                    }
                    if (cx + 1 < w) {
                        val nb = idx + 1
                        if (!holeVisited[nb]) {
                            val nc = pixels[nb]
                            if ((nc ushr 24) > 0) {
                                val nr = (nc ushr 16) and 0xFF
                                val ng = (nc ushr 8) and 0xFF
                                val nbB = nc and 0xFF
                                if (nr >= minInterior && ng >= minInterior && nbB >= minInterior &&
                                    (maxOf(nr, ng, nbB) - minOf(nr, ng, nbB)) <= maxInteriorDiff
                                ) {
                                    holeVisited[nb] = true
                                    compBuf[ct++] = nb
                                } else {
                                    totalBorder++
                                    if ((nr * 3 + ng * 6 + nbB) / 10 < 108) darkBorder++
                                }
                            }
                        }
                    }
                    if (cy > 0) {
                        val nb = idx - w
                        if (!holeVisited[nb]) {
                            val nc = pixels[nb]
                            if ((nc ushr 24) > 0) {
                                val nr = (nc ushr 16) and 0xFF
                                val ng = (nc ushr 8) and 0xFF
                                val nbB = nc and 0xFF
                                if (nr >= minInterior && ng >= minInterior && nbB >= minInterior &&
                                    (maxOf(nr, ng, nbB) - minOf(nr, ng, nbB)) <= maxInteriorDiff
                                ) {
                                    holeVisited[nb] = true
                                    compBuf[ct++] = nb
                                } else {
                                    totalBorder++
                                    if ((nr * 3 + ng * 6 + nbB) / 10 < 108) darkBorder++
                                }
                            }
                        }
                    }
                    if (cy + 1 < h) {
                        val nb = idx + w
                        if (!holeVisited[nb]) {
                            val nc = pixels[nb]
                            if ((nc ushr 24) > 0) {
                                val nr = (nc ushr 16) and 0xFF
                                val ng = (nc ushr 8) and 0xFF
                                val nbB = nc and 0xFF
                                if (nr >= minInterior && ng >= minInterior && nbB >= minInterior &&
                                    (maxOf(nr, ng, nbB) - minOf(nr, ng, nbB)) <= maxInteriorDiff
                                ) {
                                    holeVisited[nb] = true
                                    compBuf[ct++] = nb
                                } else {
                                    totalBorder++
                                    if ((nr * 3 + ng * 6 + nbB) / 10 < 108) darkBorder++
                                }
                            }
                        }
                    }
                }
                if (ct >= minCompSize && totalBorder > 0 && (darkBorder.toFloat() / totalBorder) >= minDarkRatio) {
                    for (i in 0 until ct) pixels[compBuf[i]] = 0x00000000
                }
            }
        }

        // 2-pass anti-halo JPEG border fringe erosion
        for (pass in 0 until 2) {
            val minFringe = if (pass == 0) 196 else 210
            val maxDiff = if (pass == 0) 34 else 26
            val snapshot = pixels.copyOf()
            for (y in 1 until h - 1) {
                for (x in 1 until w - 1) {
                    val idx = y * w + x
                    val c = snapshot[idx]
                    if ((c ushr 24) == 0) continue
                    val r = (c ushr 16) and 0xFF
                    val g = (c ushr 8) and 0xFF
                    val b = c and 0xFF
                    val maxC = maxOf(r, g, b)
                    val minC = minOf(r, g, b)
                    if (r >= minFringe && g >= minFringe && b >= minFringe && (maxC - minC) <= maxDiff) {
                        val touchesBg = snapshot[idx - 1] == 0 ||
                            snapshot[idx + 1] == 0 ||
                            snapshot[idx - w] == 0 ||
                            snapshot[idx + w] == 0
                        if (touchesBg) {
                            pixels[idx] = 0x00000000
                        }
                    }
                }
            }
        }

        var minX = w
        var minY = h
        var maxX = -1
        var maxY = -1
        for (y in 0 until h) {
            for (x in 0 until w) {
                if ((pixels[y * w + x] ushr 24) > 0) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }
        if (maxX < minX || maxY < minY) return src

        val pad = 2
        val cLeft = (minX - pad).coerceAtLeast(0)
        val cTop = (minY - pad).coerceAtLeast(0)
        val cRight = (maxX + pad).coerceAtMost(w - 1)
        val cBottom = (maxY + pad).coerceAtMost(h - 1)
        val cw = cRight - cLeft + 1
        val ch = cBottom - cTop + 1

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        val cropped = Bitmap.createBitmap(out, cLeft, cTop, cw, ch)
        if (cropped !== out) out.recycle()
        return cropped
    }
}
