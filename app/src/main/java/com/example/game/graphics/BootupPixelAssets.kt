package com.example.game.graphics

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

enum class HandStage {
    EMERGENCE,
    REACHING,
    GRIPPING,
    PAUSE_TENSE,
    PULLING,
    RELEASE,
    DISSOLUTION
}

enum class BootupPhase {
    SILENCE,
    BRAND_TEXT,
    LOGO_MATERIALIZE,
    LOGO_BURST,
    SLASH,
    HANDS_GRAB,
    PULL_REVEAL,
    SETTLED
}

/**
 * Pure pixel-art raster assets and timeline math for the TS101 dimensional tear bootup cinematic.
 * Built on integer [PixelBuffer] grids so geometry can be verified in JVM unit tests and rendered
 * strictly with nearest-neighbor sampling (`FilterQuality.None`).
 */
object BootupPixelAssets {

    const val TOTAL_DURATION_SEC = 10.6f
    const val SLASH_ANGLE_DEG = -28f

    // Dark-fantasy palette matching Re:Zero Witch's Shadow / Satella aesthetic
    private const val COL_OUTLINE = 0xFF040108.toInt()
    private const val COL_CORE = 0xFF0E041C.toInt()
    private const val COL_INDIGO = 0xFF230F3E.toInt()
    private const val COL_PURPLE_MID = 0xFF431C76.toInt()
    private const val COL_VIOLET_HI = 0xFF7E3FF2.toInt()
    private const val COL_LAVENDER_EDGE = 0xFFC084FC.toInt()
    private const val COL_SILVER_GLOW = 0xFFEAE6FF.toInt()

    private val handBitmapCache = mutableMapOf<String, ImageBitmap>()
    private var sparkleBitmapCache: ImageBitmap? = null

    fun phaseAt(t: Float): BootupPhase = when {
        t < 0.45f -> BootupPhase.SILENCE
        t < 1.85f -> BootupPhase.BRAND_TEXT
        t < 3.25f -> BootupPhase.LOGO_MATERIALIZE
        t < 4.40f -> BootupPhase.LOGO_BURST
        t < 5.20f -> BootupPhase.SLASH
        t < 7.10f -> BootupPhase.HANDS_GRAB
        t < 9.65f -> BootupPhase.PULL_REVEAL
        else -> BootupPhase.SETTLED
    }

    fun handStageAt(t: Float): HandStage? = when {
        t < 5.20f -> null
        t < 5.55f -> HandStage.EMERGENCE
        t < 5.95f -> HandStage.REACHING
        t < 6.25f -> HandStage.GRIPPING
        t < 7.10f -> HandStage.PAUSE_TENSE
        t < 8.35f -> HandStage.PULLING
        t < 9.00f -> HandStage.RELEASE
        t < 9.75f -> HandStage.DISSOLUTION
        else -> null
    }

    /**
     * Normalized opening of the dimensional tear (`0f` = closed hairline slit, `1f+` = full screen reveal).
     */
    fun tearOpenProgressAt(t: Float): Float = when {
        t < 7.10f -> 0f
        t < 8.45f -> {
            val u = ((t - 7.10f) / 1.35f).coerceIn(0f, 1f)
            // Ease-out tension rip (slow dramatic start, accelerating apart)
            u * u * (3f - 2f * u) * 0.78f
        }
        t < 9.55f -> {
            val u = ((t - 8.45f) / 1.10f).coerceIn(0f, 1f)
            0.78f + (1f - (1f - u) * (1f - u)) * 0.62f
        }
        else -> 1.40f
    }

    fun getHandBitmap(isRight: Boolean, stage: HandStage): ImageBitmap {
        val key = "${if (isRight) "R" else "L"}_${stage.name}"
        return handBitmapCache.getOrPut(key) {
            buildHandPixelBuffer(isRight, stage).toBitmap().asImageBitmap()
        }
    }

    fun getSparkleBitmap(): ImageBitmap {
        return sparkleBitmapCache ?: buildSparklePixelBuffer().toBitmap().asImageBitmap().also {
            sparkleBitmapCache = it
        }
    }

    /**
     * Builds a 64x64 crisp pixel-art dark-purple clawed hand sprite.
     * Canonical orientation (`isRight = false`): forearm enters from left (`x=0`), fingers reach
     * and hook onto the right edge (`x=48..58`) to grip the dimensional tear seam.
     * When `isRight = true`, horizontally mirrors so fingers grip from the opposite side.
     */
    fun buildHandPixelBuffer(isRight: Boolean, stage: HandStage): PixelBuffer {
        val size = 64
        val buf = PixelBuffer(size, size)

        val fingerReachShift = when (stage) {
            HandStage.EMERGENCE -> -14
            HandStage.REACHING -> -2
            HandStage.GRIPPING, HandStage.PAUSE_TENSE -> 2
            HandStage.PULLING -> -3
            HandStage.RELEASE -> -8
            HandStage.DISSOLUTION -> -11
        }
        val spreadDelta = when (stage) {
            HandStage.EMERGENCE -> 1
            HandStage.REACHING -> 2
            HandStage.GRIPPING, HandStage.PAUSE_TENSE -> 0
            HandStage.PULLING -> -1
            HandStage.RELEASE -> 3
            HandStage.DISSOLUTION -> 4
        }
        val hookDrop = when (stage) {
            HandStage.GRIPPING, HandStage.PAUSE_TENSE -> 4
            HandStage.PULLING -> 5
            HandStage.REACHING -> 1
            else -> 0
        }

        // 1. Swirling shadowy forearm entering from edge
        val armEnd = (26 + fingerReachShift / 2).coerceIn(14, 30)
        for (x in 0..armEnd) {
            val wave = (sin(x * 0.25) * 1.4).roundToInt()
            val halfH = if (stage == HandStage.EMERGENCE) 5 + (x / 5) else 6 + (x / 6)
            for (y in (32 - halfH + wave)..(32 + halfH + wave)) {
                if (y !in 2 until size - 2) continue
                val d = abs(y - (32 + wave)).toFloat() / halfH.coerceAtLeast(1)
                val col = when {
                    d > 0.80f -> COL_INDIGO
                    x > armEnd - 5 && d < 0.45f -> COL_PURPLE_MID
                    else -> COL_CORE
                }
                buf.px(x, y, col)
            }
        }

        // 2. Sculpted dark-purple palm with glowing dorsal veins
        val palmCx = (29 + fingerReachShift / 2).toFloat()
        val palmCy = 32f
        if (stage != HandStage.EMERGENCE) {
            buf.ellipseShaded(
                cx = palmCx,
                cy = palmCy,
                rx = 10.5f,
                ry = 11.5f,
                base = COL_INDIGO,
                highlight = COL_PURPLE_MID,
                shadow = COL_CORE
            )
            // Mystic violet veins across back of hand
            buf.line(palmCx.toInt() - 7, 30, palmCx.toInt() + 5, 25, COL_VIOLET_HI)
            buf.line(palmCx.toInt() - 6, 33, palmCx.toInt() + 6, 33, COL_VIOLET_HI)
            buf.line(palmCx.toInt() - 4, 36, palmCx.toInt() + 5, 41, COL_PURPLE_MID)
        } else {
            // Partially materialized ethereal wisps for emergence stage
            buf.ellipse(palmCx - 2f, palmCy, 8f, 9f, COL_CORE)
            buf.rectDither((palmCx - 4).toInt(), 24, 10, 16, COL_INDIGO, 0, density = 2)
        }

        // 3. Four long clawed anime fingers + opposable thumb (adjacent to index finger)
        data class FingerSpec(val baseY: Int, val tipYOffset: Int, val length: Int, val thick: Int)
        val fingers = listOf(
            FingerSpec(21 - spreadDelta, -3, 19, 3), // Index
            FingerSpec(28 - spreadDelta / 2, -1, 22, 3), // Middle
            FingerSpec(35 + spreadDelta / 2, 1, 20, 3), // Ring
            FingerSpec(42 + spreadDelta, 3, 16, 2) // Pinky
        )

        val fingerStartX = (palmCx + 6).toInt()
        if (stage != HandStage.EMERGENCE) {
            val isGrip = stage == HandStage.GRIPPING || stage == HandStage.PAUSE_TENSE || stage == HandStage.PULLING
            for ((idx, f) in fingers.withIndex()) {
                val len = f.length + (if (stage == HandStage.REACHING) 2 else if (isGrip) -1 else 0)
                val endX = (fingerStartX + len + fingerReachShift / 3).coerceIn(fingerStartX + 6, size - 4)
                val midX = if (isGrip) ((fingerStartX + endX) / 2 + 2).coerceAtMost(size - 6) else (fingerStartX + endX) / 2
                val midY = f.baseY + f.tipYOffset / 2 - if (isGrip) 2 else 1
                val tipX = if (isGrip) (endX - 2).coerceAtLeast(midX + 2) else endX
                val tipY = (f.baseY + f.tipYOffset + hookDrop).coerceIn(4, size - 6)

                // Proximal phalanx arching into grip
                drawThickPixelSegment(buf, fingerStartX, f.baseY, midX, midY, f.thick, COL_INDIGO, COL_PURPLE_MID)
                // Knuckle accent glow
                buf.px(midX, midY - 1, COL_VIOLET_HI)
                buf.px(midX + 1, midY - 1, COL_VIOLET_HI)
                // Hooked distal claw segment curling onto the dimensional line
                drawThickPixelSegment(buf, midX, midY, tipX, tipY, (f.thick - 1).coerceAtLeast(1), COL_CORE, COL_VIOLET_HI)
                // Sharp glowing claw tip
                buf.px(tipX, tipY, COL_LAVENDER_EDGE)
                buf.px(tipX + (if (isGrip) 0 else 1), tipY + (if (hookDrop > 0) 1 else 0), if (stage == HandStage.PAUSE_TENSE) COL_SILVER_GLOW else COL_VIOLET_HI)

                // Energy crackles around gripping fingertips during tense pause / pulling
                if ((stage == HandStage.PAUSE_TENSE || stage == HandStage.PULLING) && idx % 2 == 0) {
                    buf.px((tipX + 2).coerceAtMost(size - 2), (tipY - 2).coerceAtLeast(1), COL_SILVER_GLOW)
                    buf.px((tipX - 1).coerceAtLeast(1), (tipY + 3).coerceAtMost(size - 2), COL_LAVENDER_EDGE)
                }
            }

            // Opposable thumb on index-finger side gripping upper edge of seam
            val thumbStartX = palmCx.toInt() + 2
            val thumbStartY = 21 - spreadDelta / 2
            val thumbMidX = thumbStartX + 8
            val thumbMidY = (14 - spreadDelta / 2).coerceAtLeast(6)
            val thumbEndX = (thumbMidX + 7 + fingerReachShift / 4).coerceAtMost(size - 6)
            val thumbEndY = (12 + hookDrop / 2).coerceIn(5, 20)
            drawThickPixelSegment(buf, thumbStartX, thumbStartY, thumbMidX, thumbMidY, 3, COL_INDIGO, COL_PURPLE_MID)
            drawThickPixelSegment(buf, thumbMidX, thumbMidY, thumbEndX, thumbEndY, 2, COL_CORE, COL_VIOLET_HI)
            buf.px(thumbEndX, thumbEndY, COL_LAVENDER_EDGE)
        }

        // 4. Crisp 1px abyssal ink outline around hand silhouette
        buf.outlineOpaque(COL_OUTLINE)

        // 5. Trailing smoke puffs & dissolution scatter
        if (stage == HandStage.EMERGENCE || stage == HandStage.DISSOLUTION) {
            for (y in 0 until size) {
                for (x in 0 until size) {
                    val idx = y * size + x
                    val cur = buf.pixels[idx]
                    if ((cur ushr 24) == 0) continue
                    val checker = ((x * 3 + y * 5) and 3)
                    val drop = when {
                        stage == HandStage.DISSOLUTION && (x > 36 || checker == 0 || (x + y) % 5 == 0) -> true
                        stage == HandStage.EMERGENCE && (x < 10 && checker != 0) -> true
                        else -> false
                    }
                    if (drop) {
                        buf.pixels[idx] = 0
                    } else if (stage == HandStage.DISSOLUTION && checker == 1) {
                        buf.pixels[idx] = COL_VIOLET_HI
                    }
                }
            }
            // Drifting pixel smoke particles around dissolving/emerging hand
            val puffs = listOf(12 to 18, 22 to 48, 34 to 14, 45 to 52, 52 to 24, 38 to 44)
            for ((px, py) in puffs) {
                buf.rect(px, py, 2, 2, COL_PURPLE_MID)
                buf.px(px + 1, py - 1, COL_LAVENDER_EDGE)
            }
        }

        // Mirror horizontally if right-side hand
        if (isRight) {
            val mirrored = PixelBuffer(size, size)
            for (y in 0 until size) {
                for (x in 0 until size) {
                    mirrored.pixels[y * size + (size - 1 - x)] = buf.pixels[y * size + x]
                }
            }
            return mirrored
        }
        return buf
    }

    /**
     * Sharp 16x16 pixel-art 4-point silver crystal sparkle used for logo burst & dimensional seam dust.
     */
    fun buildSparklePixelBuffer(): PixelBuffer {
        val s = 16
        val buf = PixelBuffer(s, s)
        val c = s / 2
        // Cross core arms
        for (d in 0..6) {
            val col = when {
                d <= 2 -> COL_SILVER_GLOW
                d <= 4 -> 0xFFC4B5FD.toInt()
                else -> COL_VIOLET_HI
            }
            buf.px(c + d, c, col)
            buf.px(c - d, c, col)
            buf.px(c, c + d, col)
            buf.px(c, c - d, col)
        }
        // Inner diamond glow
        buf.rect(c - 1, c - 1, 3, 3, 0xFFFFFFFF.toInt())
        buf.px(c - 2, c - 2, 0xFFC4B5FD.toInt())
        buf.px(c + 2, c - 2, 0xFFC4B5FD.toInt())
        buf.px(c - 2, c + 2, 0xFFC4B5FD.toInt())
        buf.px(c + 2, c + 2, 0xFFC4B5FD.toInt())
        return buf
    }

    private fun drawThickPixelSegment(
        buf: PixelBuffer,
        x0: Int,
        y0: Int,
        x1: Int,
        y1: Int,
        thickness: Int,
        baseCol: Int,
        topHiCol: Int
    ) {
        val steps = maxOf(abs(x1 - x0), abs(y1 - y0)).coerceAtLeast(1)
        val r = (thickness - 1).coerceAtLeast(0)
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val cx = (x0 + (x1 - x0) * t).roundToInt()
            val cy = (y0 + (y1 - y0) * t).roundToInt()
            for (dy in -r..r) {
                for (dx in -1..1) {
                    if (hypot(dx.toFloat(), dy.toFloat()) <= r + 0.6f) {
                        val col = if (dy == -r) topHiCol else baseCol
                        buf.px(cx + dx, cy + dy, col)
                    }
                }
            }
        }
    }
}
