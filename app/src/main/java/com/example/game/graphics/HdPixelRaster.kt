package com.example.game.graphics

import android.graphics.Bitmap
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Crisp integer pixel-grid painter for 16-bit/HD pixel art (zero anti-aliasing, zero blur).
 * Supports directional 45° golden-hour lighting, Bayer dithering, and automatic 1px outlines.
 */
class PixelBuffer(val width: Int, val height: Int) {
    val pixels = IntArray(width * height)

    fun clear(color: Int = 0) {
        pixels.fill(color)
    }

    fun get(x: Int, y: Int): Int {
        if (x !in 0 until width || y !in 0 until height) return 0
        return pixels[y * width + x]
    }

    fun px(x: Int, y: Int, color: Int) {
        if (x !in 0 until width || y !in 0 until height) return
        val a = (color ushr 24) and 0xFF
        if (a == 0) return
        if (a == 255) {
            pixels[y * width + x] = color
            return
        }
        val dst = pixels[y * width + x]
        val da = (dst ushr 24) and 0xFF
        if (da == 0) {
            pixels[y * width + x] = color
            return
        }
        val inv = 255 - a
        val r = ((((color ushr 16) and 0xFF) * a) + (((dst ushr 16) and 0xFF) * inv)) / 255
        val g = ((((color ushr 8) and 0xFF) * a) + (((dst ushr 8) and 0xFF) * inv)) / 255
        val b = (((color and 0xFF) * a) + ((dst and 0xFF) * inv)) / 255
        val outA = (a + da * inv / 255).coerceIn(0, 255)
        pixels[y * width + x] = (outA shl 24) or (r shl 16) or (g shl 8) or b
    }

    fun rect(x: Int, y: Int, w: Int, h: Int, color: Int) {
        val x0 = x.coerceAtLeast(0)
        val y0 = y.coerceAtLeast(0)
        val x1 = (x + w).coerceAtMost(width)
        val y1 = (y + h).coerceAtMost(height)
        for (py in y0 until y1) {
            for (pxPos in x0 until x1) {
                px(pxPos, py, color)
            }
        }
    }

    fun rectDither(x: Int, y: Int, w: Int, h: Int, colA: Int, colB: Int, density: Int = 2) {
        for (py in y until (y + h)) {
            for (pxPos in x until (x + w)) {
                val pickB = when (density) {
                    1 -> ((pxPos and 3) == 0 && (py and 3) == 0)
                    2 -> ((pxPos + py) and 1) == 0
                    3 -> !((pxPos and 1) == 0 && (py and 1) == 0)
                    else -> ((pxPos and 1) == 0 && (py and 1) == 0)
                }
                px(pxPos, py, if (pickB) colB else colA)
            }
        }
    }

    fun ellipse(cx: Float, cy: Float, rx: Float, ry: Float, color: Int) {
        if (rx <= 0f || ry <= 0f) return
        val minX = (cx - rx - 1).toInt().coerceAtLeast(0)
        val maxX = (cx + rx + 1).toInt().coerceAtMost(width - 1)
        val minY = (cy - ry - 1).toInt().coerceAtLeast(0)
        val maxY = (cy + ry + 1).toInt().coerceAtMost(height - 1)
        for (y in minY..maxY) {
            for (x in minX..maxX) {
                val dx = (x + 0.5f - cx) / rx
                val dy = (y + 0.5f - cy) / ry
                if (dx * dx + dy * dy <= 1f) {
                    px(x, y, color)
                }
            }
        }
    }

    fun ellipseShaded(
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        base: Int,
        highlight: Int,
        shadow: Int,
        outline: Int? = null
    ) {
        val minX = (cx - rx - 2).toInt().coerceAtLeast(0)
        val maxX = (cx + rx + 2).toInt().coerceAtMost(width - 1)
        val minY = (cy - ry - 2).toInt().coerceAtLeast(0)
        val maxY = (cy + ry + 2).toInt().coerceAtMost(height - 1)
        for (y in minY..maxY) {
            for (x in minX..maxX) {
                val dx = (x + 0.5f - cx) / rx
                val dy = (y + 0.5f - cy) / ry
                val d = dx * dx + dy * dy
                if (d <= 1f) {
                    // 45° golden-hour sunlight from top-left
                    val light = -dx * 0.65f - dy * 0.75f
                    val checker = ((x + y) and 1) == 0
                    val col = when {
                        light > 0.36f || (light > 0.24f && checker) -> highlight
                        light < -0.26f || (light < -0.14f && !checker) -> shadow
                        else -> base
                    }
                    px(x, y, col)
                } else if (outline != null && d <= 1.24f && (abs(dx) <= 1.15f && abs(dy) <= 1.15f)) {
                    // Draw 1px crisp outer rim only if adjacent pixel is inside
                    val inner = listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1).any { (ox, oy) ->
                        val ndx = (x + ox + 0.5f - cx) / rx
                        val ndy = (y + oy + 0.5f - cy) / ry
                        ndx * ndx + ndy * ndy <= 1f
                    }
                    if (inner) px(x, y, outline)
                }
            }
        }
    }

    fun line(x0: Int, y0: Int, x1: Int, y1: Int, color: Int) {
        var cx = x0
        var cy = y0
        val dx = abs(x1 - x0)
        val dy = -abs(y1 - y0)
        val sx = if (x0 < x1) 1 else -1
        val sy = if (y0 < y1) 1 else -1
        var err = dx + dy
        while (true) {
            px(cx, cy, color)
            if (cx == x1 && cy == y1) break
            val e2 = 2 * err
            if (e2 >= dy) {
                err += dy
                cx += sx
            }
            if (e2 <= dx) {
                err += dx
                cy += sy
            }
        }
    }

    fun outlineOpaque(outlineColor: Int) {
        val copy = pixels.copyOf()
        for (y in 0 until height) {
            for (x in 0 until width) {
                if ((copy[y * width + x] ushr 24) == 0) {
                    val touchesOpaque =
                        (x > 0 && (copy[y * width + (x - 1)] ushr 24) > 200) ||
                            (x < width - 1 && (copy[y * width + (x + 1)] ushr 24) > 200) ||
                            (y > 0 && (copy[(y - 1) * width + x] ushr 24) > 200) ||
                            (y < height - 1 && (copy[(y + 1) * width + x] ushr 24) > 200)
                    if (touchesOpaque) {
                        pixels[y * width + x] = outlineColor
                    }
                }
            }
        }
    }

    fun roundedStone(x: Int, y: Int, w: Int, h: Int, base: Int, hi: Int, sh: Int, rim: Int) {
        for (py in y until y + h) {
            for (pxPos in x until x + w) {
                val isCorner = (pxPos == x || pxPos == x + w - 1) && (py == y || py == y + h - 1)
                if (isCorner) continue
                val col = when {
                    py == y + h - 1 || pxPos == x + w - 1 -> rim
                    py == y || pxPos == x -> hi
                    py >= y + h - 3 -> sh
                    else -> base
                }
                px(pxPos, py, col)
            }
        }
    }

    fun leafCluster(cx: Float, cy: Float, r: Float, dark: Int, mid: Int, bright: Int, tip: Int) {
        val minX = (cx - r - 1).roundToInt().coerceAtLeast(0)
        val maxX = (cx + r + 1).roundToInt().coerceAtMost(width - 1)
        val minY = (cy - r - 1).roundToInt().coerceAtLeast(0)
        val maxY = (cy + r + 1).roundToInt().coerceAtMost(height - 1)
        for (y in minY..maxY) {
            for (x in minX..maxX) {
                val dx = (x - cx) / r
                val dy = (y - cy) / r
                val dist = hypot(dx, dy)
                if (dist <= 1.0f) {
                    val light = -dx * 0.55f - dy * 0.78f
                    val dither = ((x * 3 + y * 5) and 3)
                    val col = when {
                        light > 0.50f && dither != 0 -> tip
                        light > 0.14f || (light > 0f && dither == 0) -> bright
                        light < -0.35f || (light < -0.18f && dither == 2) -> dark
                        else -> mid
                    }
                    px(x, y, col)
                }
            }
        }
    }

    fun toBitmap(): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bmp.setPixels(pixels, 0, width, 0, 0, width, height)
        return bmp
    }
}
