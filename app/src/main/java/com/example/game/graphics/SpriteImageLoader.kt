package com.example.game.graphics

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.R
import com.example.game.model.PropAngle
import com.example.game.model.PropType
import java.util.concurrent.ConcurrentHashMap

/**
 * Decodes pre-bundled pixel-art sprite images, paired sheets, 4-frame horizontal animation
 * strips, and angle-specific buildings/stalls/trees from res/drawable.
 * Removes exterior solid white backgrounds via edge-seeded BFS flood-fill (preserving interior
 * whites), crops cleanly with foot-aligned relative heights across animation frames, and caches
 * nearest-neighbor scaled ImageBitmaps.
 */
object SpriteImageLoader {

    enum class SheetHalf { FULL, LEFT, RIGHT }

    data class SpriteAssetSpec(
        val resId: Int,
        val half: SheetHalf,
        val targetHeightPx: Int,
        val defaultFacesRight: Boolean = true,
        val mirrorX: Boolean = false
    )

    data class AnimStripSpec(
        val resId: Int,
        val targetHeightPx: Int,
        val defaultFacesRight: Boolean = true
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
    private val lock = Any()

    fun init(resources: Resources) {
        if (appResources == null) {
            appResources = resources
        }
    }

    private val propAngleSpecs: Map<Pair<PropType, PropAngle>, SpriteAssetSpec> = mapOf(
        // Red Tavern Inn (Front straight-on 3/4, SW iso, SE iso mirrored)
        (PropType.BUILDING_RED_INN to PropAngle.FRONT) to SpriteAssetSpec(
            R.drawable.bldg_inn_orth_1796399770610, SheetHalf.FULL, 240
        ),
        (PropType.BUILDING_RED_INN to PropAngle.ISO_SW) to SpriteAssetSpec(
            R.drawable.img_sprite_building_inn_1796398712046, SheetHalf.FULL, 240, mirrorX = false
        ),
        (PropType.BUILDING_RED_INN to PropAngle.ISO_SE) to SpriteAssetSpec(
            R.drawable.img_sprite_building_inn_1796398712046, SheetHalf.FULL, 240, mirrorX = true
        ),

        // Blue Slate Shop (Front straight-on 3/4, SW iso, SE iso mirrored)
        (PropType.BUILDING_BLUE_SHOP to PropAngle.FRONT) to SpriteAssetSpec(
            R.drawable.bldg_shop_orth_1796399770677, SheetHalf.FULL, 240
        ),
        (PropType.BUILDING_BLUE_SHOP to PropAngle.ISO_SW) to SpriteAssetSpec(
            R.drawable.img_sprite_building_shop_1796398712908, SheetHalf.FULL, 240, mirrorX = false
        ),
        (PropType.BUILDING_BLUE_SHOP to PropAngle.ISO_SE) to SpriteAssetSpec(
            R.drawable.img_sprite_building_shop_1796398712908, SheetHalf.FULL, 240, mirrorX = true
        ),

        // Roswaal Manor (Front symmetrical facade, SW iso, SE iso mirrored)
        (PropType.BUILDING_MANOR to PropAngle.FRONT) to SpriteAssetSpec(
            R.drawable.bldg_manor_orth_1796399770979, SheetHalf.FULL, 256
        ),
        (PropType.BUILDING_MANOR to PropAngle.ISO_SW) to SpriteAssetSpec(
            R.drawable.img_sprite_building_manor_1796398712716, SheetHalf.FULL, 256, mirrorX = false
        ),
        (PropType.BUILDING_MANOR to PropAngle.ISO_SE) to SpriteAssetSpec(
            R.drawable.img_sprite_building_manor_1796398712716, SheetHalf.FULL, 256, mirrorX = true
        ),

        // Stalls (Front straight-on market stall + SW & SE angled stalls)
        (PropType.STALL_ABBLE to PropAngle.FRONT) to SpriteAssetSpec(
            R.drawable.sprite_pair_stall_front_tree2_1796399701886, SheetHalf.LEFT, 136
        ),
        (PropType.STALL_ABBLE to PropAngle.ISO_SW) to SpriteAssetSpec(
            R.drawable.img_sprite_pair_fountain_stall_1796398798399, SheetHalf.RIGHT, 136, mirrorX = false
        ),
        (PropType.STALL_ABBLE to PropAngle.ISO_SE) to SpriteAssetSpec(
            R.drawable.img_sprite_pair_fountain_stall_1796398798399, SheetHalf.RIGHT, 136, mirrorX = true
        ),
        (PropType.STALL_POTION to PropAngle.FRONT) to SpriteAssetSpec(
            R.drawable.sprite_pair_stall_front_tree2_1796399701886, SheetHalf.LEFT, 136
        ),
        (PropType.STALL_POTION to PropAngle.ISO_SW) to SpriteAssetSpec(
            R.drawable.img_sprite_pair_fountain_stall_1796398798399, SheetHalf.RIGHT, 136, mirrorX = false
        ),
        (PropType.STALL_POTION to PropAngle.ISO_SE) to SpriteAssetSpec(
            R.drawable.img_sprite_pair_fountain_stall_1796398798399, SheetHalf.RIGHT, 136, mirrorX = true
        )
    )

    private val propBaseSpecs: Map<PropType, SpriteAssetSpec> = mapOf(
        PropType.TREE_LUSH to SpriteAssetSpec(
            R.drawable.img_sprite_tree_lush_1796398710917, SheetHalf.FULL, 192
        ),
        PropType.FOUNTAIN_PLAZA to SpriteAssetSpec(
            R.drawable.img_sprite_pair_fountain_stall_1796398798399, SheetHalf.LEFT, 192
        ),
        PropType.BUILDING_RED_INN to SpriteAssetSpec(
            R.drawable.img_sprite_building_inn_1796398712046, SheetHalf.FULL, 240
        ),
        PropType.BUILDING_BLUE_SHOP to SpriteAssetSpec(
            R.drawable.img_sprite_building_shop_1796398712908, SheetHalf.FULL, 240
        ),
        PropType.BUILDING_MANOR to SpriteAssetSpec(
            R.drawable.img_sprite_building_manor_1796398712716, SheetHalf.FULL, 256
        ),
        PropType.STALL_ABBLE to SpriteAssetSpec(
            R.drawable.img_sprite_pair_fountain_stall_1796398798399, SheetHalf.RIGHT, 136
        ),
        PropType.STALL_POTION to SpriteAssetSpec(
            R.drawable.img_sprite_pair_fountain_stall_1796398798399, SheetHalf.RIGHT, 136
        )
    )

    private val treeVariant1Spec = SpriteAssetSpec(
        R.drawable.sprite_pair_stall_front_tree2_1796399701886, SheetHalf.RIGHT, 198
    )

    private val animStripSpecs: Map<String, AnimStripSpec> = mapOf(
        "SUBARU" to AnimStripSpec(R.drawable.img_anim_strip_subaru_1796399573923, 128, defaultFacesRight = true),
        "EMILIA" to AnimStripSpec(R.drawable.img_anim_strip_emilia_1796399574764, 128, defaultFacesRight = true),
        "REM" to AnimStripSpec(R.drawable.img_anim_strip_rem_1796399575489, 128, defaultFacesRight = true),
        "RAM" to AnimStripSpec(R.drawable.anim_strip_ram_1796399662745, 128, defaultFacesRight = true),
        "BEATRICE" to AnimStripSpec(R.drawable.anim_strip_beatrice_1796399662024, 114, defaultFacesRight = true),
        "REINHARD" to AnimStripSpec(R.drawable.anim_strip_reinhard_1796399663262, 134, defaultFacesRight = true),
        "ELSA" to AnimStripSpec(R.drawable.img_anim_strip_elsa_1796399577579, 130, defaultFacesRight = true),
        "THUG" to AnimStripSpec(R.drawable.anim_strip_thug_1796399663281, 128, defaultFacesRight = true),
        "SLUM_BRUTE" to AnimStripSpec(R.drawable.anim_strip_thug_1796399663281, 140, defaultFacesRight = true),
        "WOLGARM_PUP" to AnimStripSpec(R.drawable.anim_strip_wolgarm_row_1796399698204, 116, defaultFacesRight = true)
    )

    private val characterSpecs: Map<String, SpriteAssetSpec> = mapOf(
        "SUBARU" to SpriteAssetSpec(R.drawable.img_sprite_pair_subaru_emilia_1796398756875, SheetHalf.LEFT, 128, defaultFacesRight = true),
        "EMILIA" to SpriteAssetSpec(R.drawable.img_sprite_pair_subaru_emilia_1796398756875, SheetHalf.RIGHT, 128, defaultFacesRight = false),
        "REM" to SpriteAssetSpec(R.drawable.img_sprite_pair_rem_ram_1796398757379, SheetHalf.LEFT, 128, defaultFacesRight = true),
        "RAM" to SpriteAssetSpec(R.drawable.img_sprite_pair_rem_ram_1796398757379, SheetHalf.RIGHT, 128, defaultFacesRight = false),
        "REINHARD" to SpriteAssetSpec(R.drawable.img_sprite_pair_reinhard_elsa_1796398759405, SheetHalf.LEFT, 132, defaultFacesRight = true),
        "ELSA" to SpriteAssetSpec(R.drawable.img_sprite_pair_reinhard_elsa_1796398759405, SheetHalf.RIGHT, 130, defaultFacesRight = false),
        "BEATRICE" to SpriteAssetSpec(R.drawable.img_sprite_pair_beatrice_felt_1796398759963, SheetHalf.LEFT, 114, defaultFacesRight = false),
        "FELT" to SpriteAssetSpec(R.drawable.img_sprite_pair_beatrice_felt_1796398759963, SheetHalf.RIGHT, 120, defaultFacesRight = false),
        "ROM" to SpriteAssetSpec(R.drawable.img_sprite_pair_rom_kadomon_1796398798657, SheetHalf.LEFT, 144, defaultFacesRight = true),
        "KADOMON" to SpriteAssetSpec(R.drawable.img_sprite_pair_rom_kadomon_1796398798657, SheetHalf.RIGHT, 132, defaultFacesRight = false),
        "PLUM" to SpriteAssetSpec(R.drawable.img_sprite_pair_plum_puck_1796398797428, SheetHalf.LEFT, 108, defaultFacesRight = true),
        "PUCK" to SpriteAssetSpec(R.drawable.img_sprite_pair_plum_puck_1796398797428, SheetHalf.RIGHT, 84, defaultFacesRight = false),
        "GUARD" to SpriteAssetSpec(R.drawable.img_sprite_pair_guard_merchant_1796398797657, SheetHalf.LEFT, 132, defaultFacesRight = true),
        "MERCHANT" to SpriteAssetSpec(R.drawable.img_sprite_pair_guard_merchant_1796398797657, SheetHalf.RIGHT, 126, defaultFacesRight = false),
        "INNKEEPER" to SpriteAssetSpec(R.drawable.img_sprite_pair_guard_merchant_1796398797657, SheetHalf.RIGHT, 126, defaultFacesRight = false),
        "THUG" to SpriteAssetSpec(R.drawable.img_sprite_pair_thug_wolgarm_1796398798497, SheetHalf.LEFT, 128, defaultFacesRight = true),
        "SLUM_BRUTE" to SpriteAssetSpec(R.drawable.img_sprite_pair_thug_wolgarm_1796398798497, SheetHalf.LEFT, 140, defaultFacesRight = true),
        "WOLGARM_PUP" to SpriteAssetSpec(R.drawable.img_sprite_pair_thug_wolgarm_1796398798497, SheetHalf.RIGHT, 120, defaultFacesRight = false)
    )

    fun hasImageProp(type: PropType): Boolean = type in propBaseSpecs

    fun hasCharacterImage(roleKey: String): Boolean = roleKey in characterSpecs || roleKey in animStripSpecs

    fun hasMultiFrameStrip(roleKey: String): Boolean = roleKey in animStripSpecs

    fun hasPropAngleVariant(type: PropType, angle: PropAngle): Boolean = (type to angle) in propAngleSpecs

    fun getPropImage(type: PropType, angle: PropAngle = PropAngle.ISO_SW, variant: Int = 0): LoadedSprite? {
        if (type == PropType.TREE_LUSH && (variant and 1) == 1) {
            return getOrLoad("PROP_TREE_BIRCH", treeVariant1Spec)
        }
        val spec = propAngleSpecs[type to angle] ?: propBaseSpecs[type] ?: return null
        val key = "PROP_${type.name}_${angle.name}_$variant"
        return getOrLoad(key, spec)
    }

    fun getCharacterImage(roleKey: String): LoadedSprite? {
        return getCharacterAnimFrames(roleKey)?.idle
    }

    fun getCharacterAnimFrames(roleKey: String): CharacterAnimFrames? {
        animCache[roleKey]?.let { return it }
        val res = appResources ?: return null
        synchronized(lock) {
            animCache[roleKey]?.let { return it }
            val stripSpec = animStripSpecs[roleKey]
            val frames = if (stripSpec != null) {
                decodeAnimStrip4(res, stripSpec)
            } else {
                val singleSpec = characterSpecs[roleKey] ?: return null
                val single = decodeAndExtract(res, singleSpec) ?: return null
                CharacterAnimFrames(
                    idle = single,
                    runA = single,
                    runB = single,
                    attack = single,
                    defaultFacesRight = single.defaultFacesRight,
                    isMultiFrame = false
                )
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
            val loaded = decodeAndExtract(res, spec) ?: return null
            spriteCache[cacheKey] = loaded
            return loaded
        }
    }

    private fun decodeAnimStrip4(res: Resources, spec: AnimStripSpec): CharacterAnimFrames? {
        val opts = BitmapFactory.Options().apply {
            inScaled = false
            inSampleSize = 2
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeResource(res, spec.resId, opts) ?: return null
        val splitCols = findMultiSplitColumns(decoded, 4)
        val rawSlices = listOf(0, splitCols[0], splitCols[1], splitCols[2], decoded.width)
        val croppedPoses = ArrayList<Bitmap>(4)
        var tallestPoseH = 1
        for (i in 0 until 4) {
            val sx = rawSlices[i]
            val ex = rawSlices[i + 1].coerceAtLeast(sx + 1)
            val slice = Bitmap.createBitmap(decoded, sx, 0, ex - sx, decoded.height)
            val cropped = makeTransparentAndCrop(slice)
            if (cropped !== slice) slice.recycle()
            if (cropped.height > tallestPoseH) tallestPoseH = cropped.height
            croppedPoses.add(cropped)
        }
        decoded.recycle()

        // Scale proportionally relative to the strip's tallest frame so crouching/lunging stays grounded
        val loaded = croppedPoses.map { pose ->
            val relRatio = (pose.height.toFloat() / tallestPoseH.toFloat()).coerceIn(0.65f, 1.08f)
            val dstH = (spec.targetHeightPx * relRatio).toInt().coerceAtLeast(16)
            val aspect = pose.width.toFloat() / pose.height.coerceAtLeast(1).toFloat()
            val dstW = (dstH * aspect).toInt().coerceAtLeast(16)
            val finalBmp = if (pose.height != dstH) {
                val scaled = Bitmap.createScaledBitmap(pose, dstW, dstH, false)
                if (scaled !== pose) pose.recycle()
                scaled
            } else {
                pose
            }
            LoadedSprite(
                bitmap = finalBmp.asImageBitmap(),
                widthPx = finalBmp.width,
                heightPx = finalBmp.height,
                defaultFacesRight = spec.defaultFacesRight
            )
        }
        return CharacterAnimFrames(
            idle = loaded[0],
            runA = loaded[1],
            runB = loaded[2],
            attack = loaded[3],
            defaultFacesRight = spec.defaultFacesRight,
            isMultiFrame = true
        )
    }

    private fun decodeAndExtract(res: Resources, spec: SpriteAssetSpec): LoadedSprite? {
        val opts = BitmapFactory.Options().apply {
            inScaled = false
            inSampleSize = 2
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeResource(res, spec.resId, opts) ?: return null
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

        val transparentCropped = makeTransparentAndCrop(slice)
        if (transparentCropped !== slice) slice.recycle()

        val aspect = transparentCropped.width.toFloat() / transparentCropped.height.coerceAtLeast(1).toFloat()
        val dstH = spec.targetHeightPx.coerceAtLeast(16)
        val dstW = (dstH * aspect).toInt().coerceAtLeast(16)
        val finalBmp = if (transparentCropped.height != dstH) {
            val scaled = Bitmap.createScaledBitmap(transparentCropped, dstW, dstH, false)
            if (scaled !== transparentCropped) transparentCropped.recycle()
            scaled
        } else {
            transparentCropped
        }

        return LoadedSprite(
            bitmap = finalBmp.asImageBitmap(),
            widthPx = finalBmp.width,
            heightPx = finalBmp.height,
            defaultFacesRight = spec.defaultFacesRight,
            mirrorX = spec.mirrorX
        )
    }

    private fun findMultiSplitColumns(bmp: Bitmap, count: Int): IntArray {
        val cuts = IntArray(count - 1)
        for (i in 1 until count) {
            val center = i.toFloat() / count.toFloat()
            cuts[i - 1] = findSplitColumnInRange(bmp, (center - 0.08f).coerceAtLeast(0.05f), (center + 0.08f).coerceAtMost(0.95f))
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
        val stepY = (h / 80).coerceAtLeast(1)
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

    private fun makeTransparentAndCrop(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        fun isBgWhite(argb: Int): Boolean {
            val r = (argb ushr 16) and 0xFF
            val g = (argb ushr 8) and 0xFF
            val b = argb and 0xFF
            val maxC = maxOf(r, g, b)
            val minC = minOf(r, g, b)
            return r >= 232 && g >= 232 && b >= 232 && (maxC - minC) <= 26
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

        // Remove single-pixel bright JPEG halo immediately bordering cleared background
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
                if (r >= 202 && g >= 202 && b >= 202 && (maxC - minC) <= 30) {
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
