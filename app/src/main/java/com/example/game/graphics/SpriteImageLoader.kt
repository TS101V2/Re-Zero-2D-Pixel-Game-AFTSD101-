package com.example.game.graphics

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.R
import com.example.game.model.PropType
import java.util.concurrent.ConcurrentHashMap

/**
 * Decodes pre-bundled pixel-art sprite images & sprite-pair sheets from res/drawable,
 * auto-splits paired sheets along their cleanest vertical gutter, removes exterior
 * white backgrounds via edge-seeded BFS flood-fill (preserving interior whites),
 * tightly crops opaque bounds, and caches nearest-neighbor scaled ImageBitmaps.
 */
object SpriteImageLoader {

    enum class SheetHalf { FULL, LEFT, RIGHT }

    data class SpriteAssetSpec(
        val resId: Int,
        val half: SheetHalf,
        val targetHeightPx: Int,
        val defaultFacesRight: Boolean = true
    )

    data class LoadedSprite(
        val bitmap: ImageBitmap,
        val widthPx: Int,
        val heightPx: Int,
        val defaultFacesRight: Boolean
    )

    @Volatile
    private var appResources: Resources? = null
    private val cache = ConcurrentHashMap<String, LoadedSprite>()
    private val lock = Any()

    fun init(resources: Resources) {
        if (appResources == null) {
            appResources = resources
        }
    }

    private val propSpecs: Map<PropType, SpriteAssetSpec> = mapOf(
        PropType.TREE_LUSH to SpriteAssetSpec(
            resId = R.drawable.img_sprite_tree_lush_1796398710917,
            half = SheetHalf.FULL,
            targetHeightPx = 192
        ),
        PropType.BUILDING_RED_INN to SpriteAssetSpec(
            resId = R.drawable.img_sprite_building_inn_1796398712046,
            half = SheetHalf.FULL,
            targetHeightPx = 240
        ),
        PropType.BUILDING_BLUE_SHOP to SpriteAssetSpec(
            resId = R.drawable.img_sprite_building_shop_1796398712908,
            half = SheetHalf.FULL,
            targetHeightPx = 240
        ),
        PropType.BUILDING_MANOR to SpriteAssetSpec(
            resId = R.drawable.img_sprite_building_manor_1796398712716,
            half = SheetHalf.FULL,
            targetHeightPx = 256
        ),
        PropType.FOUNTAIN_PLAZA to SpriteAssetSpec(
            resId = R.drawable.img_sprite_pair_fountain_stall_1796398798399,
            half = SheetHalf.LEFT,
            targetHeightPx = 192
        ),
        PropType.STALL_ABBLE to SpriteAssetSpec(
            resId = R.drawable.img_sprite_pair_fountain_stall_1796398798399,
            half = SheetHalf.RIGHT,
            targetHeightPx = 136
        ),
        PropType.STALL_POTION to SpriteAssetSpec(
            resId = R.drawable.img_sprite_pair_fountain_stall_1796398798399,
            half = SheetHalf.RIGHT,
            targetHeightPx = 136
        )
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

    fun hasImageProp(type: PropType): Boolean = type in propSpecs

    fun hasCharacterImage(roleKey: String): Boolean = roleKey in characterSpecs

    fun getPropImage(type: PropType): LoadedSprite? {
        val spec = propSpecs[type] ?: return null
        val key = "PROP_${type.name}"
        return getOrLoad(key, spec)
    }

    fun getCharacterImage(roleKey: String): LoadedSprite? {
        val spec = characterSpecs[roleKey] ?: return null
        val key = "CHAR_$roleKey"
        return getOrLoad(key, spec)
    }

    private fun getOrLoad(cacheKey: String, spec: SpriteAssetSpec): LoadedSprite? {
        cache[cacheKey]?.let { return it }
        val res = appResources ?: return null
        synchronized(lock) {
            cache[cacheKey]?.let { return it }
            val loaded = decodeAndExtract(res, spec) ?: return null
            cache[cacheKey] = loaded
            return loaded
        }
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
                val splitX = findSplitColumn(decoded)
                Bitmap.createBitmap(decoded, 0, 0, splitX.coerceAtLeast(1), decoded.height)
            }
            SheetHalf.RIGHT -> {
                val splitX = findSplitColumn(decoded)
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
            defaultFacesRight = spec.defaultFacesRight
        )
    }

    private fun findSplitColumn(bmp: Bitmap): Int {
        val w = bmp.width
        val h = bmp.height
        val startX = (w * 0.40f).toInt().coerceIn(1, w - 2)
        val endX = (w * 0.60f).toInt().coerceIn(startX, w - 2)
        var bestX = w / 2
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
