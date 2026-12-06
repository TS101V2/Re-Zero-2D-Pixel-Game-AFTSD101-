package com.example.game.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.graphics.BootupPhase
import com.example.game.graphics.BootupPixelAssets
import com.example.game.graphics.HandStage
import com.example.ui.theme.CinzelDecorativeFontFamily
import com.example.ui.theme.CormorantGaramondFontFamily
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private class DiagonalTearShape(
    private val openProgress: Float,
    private val angleDeg: Float,
    private val shimmerSeed: Float
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val rad = Math.toRadians(angleDeg.toDouble())
        val dx = cos(rad).toFloat()
        val dy = sin(rad).toFloat()
        val nx = -dy
        val ny = dx
        val halfLen = hypot(w, h) * 0.72f
        val maxHalfOpen = hypot(w, h) * 0.62f
        val halfOpen = (openProgress * maxHalfOpen).coerceAtLeast(1.5f)

        val steps = 18
        val path = Path()
        // Upper-left jagged edge moving along -halfLen -> +halfLen
        for (i in 0..steps) {
            val u = (i.toFloat() / steps) * 2f - 1f
            val jag = sin(i * 2.9f + shimmerSeed) * 6f * (1f - openProgress * 0.55f).coerceAtLeast(0.15f)
            val px = cx + dx * halfLen * u - nx * (halfOpen + jag)
            val py = cy + dy * halfLen * u - ny * (halfOpen + jag)
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        // Lower-right jagged edge returning +halfLen -> -halfLen
        for (i in steps downTo 0) {
            val u = (i.toFloat() / steps) * 2f - 1f
            val jag = cos(i * 3.1f + shimmerSeed * 0.8f) * 6f * (1f - openProgress * 0.55f).coerceAtLeast(0.15f)
            val px = cx + dx * halfLen * u + nx * (halfOpen + jag)
            val py = cy + dy * halfLen * u + ny * (halfOpen + jag)
            path.lineTo(px, py)
        }
        path.close()
        return Outline.Generic(path)
    }
}

/**
 * Full-screen dark-fantasy 2D pixel-art anime bootup cinematic:
 * Silence -> "Made by TS101" -> Original TS101 Star Emblem materialization & burst ("ts101_ting") ->
 * Diagonal dimensional slash ("dim_slash") -> Left/Right dark-purple pixel shadow hands emerge,
 * reach, grip, hold ("dim_rumble"), tear open ("dim_tear"), release ("dim_shimmer") & dissolve,
 * seamlessly unmasking the live [menuContent] as the OST & night breeze fade in.
 */
@Composable
fun BootupCinematicOverlay(
    onSfx: (String) -> Unit,
    onAudioFade: (Float) -> Unit,
    onFinished: () -> Unit,
    menuContent: @Composable () -> Unit
) {
    var elapsedSec by remember { mutableFloatStateOf(0f) }
    var tingFired by remember { mutableStateOf(false) }
    var slashFired by remember { mutableStateOf(false) }
    var rumbleFired by remember { mutableStateOf(false) }
    var tearFired by remember { mutableStateOf(false) }
    var shimmerFired by remember { mutableStateOf(false) }
    var completed by remember { mutableStateOf(false) }

    val sparkleBmp = remember { BootupPixelAssets.getSparkleBitmap() }

    LaunchedEffect(Unit) {
        onAudioFade(0f)
        var lastNs = withFrameNanos { it }
        while (!completed) {
            val nowNs = withFrameNanos { it }
            val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastNs = nowNs
            elapsedSec += dt

            if (!tingFired && elapsedSec >= 3.25f) {
                tingFired = true
                onSfx("ts101_ting")
            }
            if (!slashFired && elapsedSec >= 4.40f) {
                slashFired = true
                onSfx("dim_slash")
            }
            if (!rumbleFired && elapsedSec >= 6.28f) {
                rumbleFired = true
                onSfx("dim_rumble")
            }
            if (!tearFired && elapsedSec >= 7.10f) {
                tearFired = true
                onSfx("dim_tear")
            }
            if (!shimmerFired && elapsedSec >= 8.40f) {
                shimmerFired = true
                onSfx("dim_shimmer")
            }

            if (elapsedSec >= 7.85f) {
                val fadeFrac = ((elapsedSec - 7.85f) / 2.60f).coerceIn(0f, 1f)
                onAudioFade(fadeFrac)
            } else {
                onAudioFade(0f)
            }

            if (elapsedSec >= BootupPixelAssets.TOTAL_DURATION_SEC && !completed) {
                completed = true
                onAudioFade(1f)
                onFinished()
            }
        }
    }

    val t = elapsedSec
    val phase = BootupPixelAssets.phaseAt(t)
    val handStage = BootupPixelAssets.handStageAt(t)
    val tearOpen = BootupPixelAssets.tearOpenProgressAt(t)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("bootup_cinematic_overlay")
    ) {
        // Real animated Main Menu revealed progressively through the jagged diagonal tear
        if (tearOpen > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(DiagonalTearShape(tearOpen, BootupPixelAssets.SLASH_ANGLE_DEG, t * 2.2f))
            ) {
                menuContent()
            }
        }

        // Phases 1B–1D: TS101 Developer Emblem with Name Underneath (non-pixel serif typography) + Crystal Burst
        if (phase == BootupPhase.BRAND_TEXT || phase == BootupPhase.LOGO_MATERIALIZE || phase == BootupPhase.LOGO_BURST) {
            val matProg = ((t - 0.55f) / 1.85f).coerceIn(0f, 1f)
            val easedMat = 1f - (1f - matProg) * (1f - matProg)
            val burstProg = ((t - 3.25f) / 0.90f).coerceIn(0f, 1f)
            val logoScale = when {
                t < 3.25f -> 0.52f + 0.48f * easedMat
                else -> 1.0f + burstProg * 0.22f
            }
            val logoAlpha = when {
                t < 0.50f -> 0f
                t < 1.35f -> ((t - 0.50f) / 0.85f).coerceIn(0f, 1f) * 0.65f
                t < 3.25f -> 0.65f + ((t - 1.35f) / 1.15f).coerceIn(0f, 1f) * 0.35f
                else -> (1f - burstProg * 1.40f).coerceIn(0f, 1f)
            }
            val nameAlpha = when {
                t < 0.75f -> 0f
                t < 1.60f -> ((t - 0.75f) / 0.85f).coerceIn(0f, 1f)
                t < 3.25f -> 1f
                else -> (1f - burstProg * 1.35f).coerceIn(0f, 1f)
            }

            // Subtle dark-violet & silver-white aura + star explosion particles on Canvas
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f - 18f
                if (t in 0.55f..3.65f) {
                    val glowStrength = (if (t < 3.25f) easedMat * 0.44f else (1f - burstProg * 1.8f).coerceAtLeast(0f) * 0.56f)
                    if (glowStrength > 0.01f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFC4B5FD).copy(alpha = glowStrength),
                                    Color(0xFF4C1D95).copy(alpha = glowStrength * 0.45f),
                                    Color.Transparent
                                ),
                                center = Offset(cx, cy),
                                radius = 210f
                            ),
                            radius = 210f,
                            center = Offset(cx, cy)
                        )
                    }
                }

                // Initial pinpoint silver spark as emblem materializes
                if (t in 0.55f..1.35f) {
                    val spFade = 1f - abs(t - 0.95f) / 0.40f
                    if (spFade > 0f) {
                        val spSize = (24 + spFade * 42).roundToInt()
                        drawImage(
                            image = sparkleBmp,
                            dstOffset = IntOffset((cx - spSize / 2).roundToInt(), (cy - spSize / 2).roundToInt()),
                            dstSize = IntSize(spSize, spSize),
                            alpha = spFade.coerceIn(0f, 1f),
                            filterQuality = FilterQuality.None
                        )
                    }
                }

                // Crystal burst particles + radial streaks on TS101 "ting" cue
                if (t in 3.25f..4.28f) {
                    val bp = ((t - 3.25f) / 1.00f).coerceIn(0f, 1f)
                    val fade = (1f - bp * bp).coerceIn(0f, 1f)
                    // Bright crisp star flash at impact
                    val flashAlpha = exp(-((t - 3.27f) * 14f) * ((t - 3.27f) * 14f))
                    if (flashAlpha > 0.02f) {
                        drawCircle(
                            color = Color.White.copy(alpha = flashAlpha * 0.58f),
                            radius = 120f + bp * 160f,
                            center = Offset(cx, cy)
                        )
                    }
                    // Radial pixel streaks + crystal stars
                    val count = 34
                    val maxDist = minOf(size.width, size.height) * 0.58f
                    for (i in 0 until count) {
                        val ang = (i.toFloat() / count) * (2f * PI.toFloat()) + (i % 3) * 0.14f
                        val spd = 0.55f + ((i * 37) % 10) * 0.07f
                        val dist = bp * maxDist * spd
                        val px = cx + cos(ang) * dist
                        val py = cy + sin(ang) * dist
                        if (i % 3 == 0) {
                            val spSz = (16f * (1f - bp * 0.5f)).roundToInt().coerceAtLeast(4)
                            drawImage(
                                image = sparkleBmp,
                                dstOffset = IntOffset((px - spSz / 2f).roundToInt(), (py - spSz / 2f).roundToInt()),
                                dstSize = IntSize(spSz, spSz),
                                alpha = fade,
                                filterQuality = FilterQuality.None
                            )
                        } else {
                            val pxSize = if (i % 2 == 0) 6f else 4f
                            val col = if (i % 4 == 1) Color(0xFFA78BFA) else Color(0xFFF1F5FF)
                            drawRect(
                                color = col.copy(alpha = fade),
                                topLeft = Offset((px / 2f).roundToInt() * 2f, (py / 2f).roundToInt() * 2f),
                                size = Size(pxSize, pxSize)
                            )
                        }
                        if (i % 5 == 0 && bp < 0.55f) {
                            drawLine(
                                color = Color(0xFFE0E7FF).copy(alpha = fade * 0.72f),
                                start = Offset(cx + cos(ang) * dist * 0.55f, cy + sin(ang) * dist * 0.55f),
                                end = Offset(px, py),
                                strokeWidth = 2.5f
                            )
                        }
                    }
                }
            }

            if (logoAlpha > 0.01f || nameAlpha > 0.01f) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_ts101_logo),
                            contentDescription = "TS101 Developer Emblem",
                            modifier = Modifier
                                .size(148.dp)
                                .graphicsLayer {
                                    scaleX = logoScale
                                    scaleY = logoScale
                                    alpha = logoAlpha
                                }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "TS101",
                            style = TextStyle(
                                fontFamily = CinzelDecorativeFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 26.sp,
                                letterSpacing = 8.sp,
                                shadow = Shadow(
                                    color = Color(0xCC6D28D9),
                                    offset = Offset(0f, 0f),
                                    blurRadius = 14f
                                )
                            ),
                            color = Color(0xFFF1EEF9),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.graphicsLayer {
                                scaleX = 0.94f + 0.06f * easedMat
                                scaleY = 0.94f + 0.06f * easedMat
                                alpha = nameAlpha
                            }
                        )
                    }
                }
            }
        }

        // Phases 2–4: Dimensional Slash, Jagged Tear Seam, Pixel Shadow Hands & Dissolution Particles
        if (t >= 4.40f && t < 10.55f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val cx = w * 0.5f
                val cy = h * 0.5f
                val rad = Math.toRadians(BootupPixelAssets.SLASH_ANGLE_DEG.toDouble())
                val dx = cos(rad).toFloat()
                val dy = sin(rad).toFloat()
                val nx = -dy
                val ny = dx
                val halfSpan = hypot(w, h) * 0.60f

                // Slash sweep fraction (fast diagonal cut across black void)
                val slashSweep = ((t - 4.40f) / 0.24f).coerceIn(0f, 1f)
                val slashFade = if (t >= 8.70f) (1f - (t - 8.70f) / 0.95f).coerceIn(0f, 1f) else 1f
                val maxHalfOpen = hypot(w, h) * 0.62f
                val seamHalfOpen = if (tearOpen > 0f) tearOpen * maxHalfOpen else 0f

                // Micro-tremble during tense grip pause before pulling open
                val tremble = if (handStage == HandStage.PAUSE_TENSE) {
                    sin(t * 94f) * 2.5f
                } else 0f

                // Draw bright fast blade streak right at impact
                if (t in 4.40f..4.95f) {
                    val streakFade = (1f - (t - 4.40f) / 0.55f).coerceIn(0f, 1f)
                    val tipU = -1f + 2f * slashSweep
                    val startP = Offset(cx - dx * halfSpan, cy - dy * halfSpan)
                    val endP = Offset(cx + dx * halfSpan * tipU, cy + dy * halfSpan * tipU)
                    drawLine(
                        color = Color(0xFF8B5CF6).copy(alpha = streakFade * 0.62f),
                        start = startP,
                        end = endP,
                        strokeWidth = 18f * streakFade + 3f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color.White.copy(alpha = streakFade * 0.96f),
                        start = startP,
                        end = endP,
                        strokeWidth = 4.5f,
                        cap = StrokeCap.Round
                    )
                }

                // Glowing jagged pixel crack edges along both sides of the dimensional tear
                if (slashFade > 0.01f) {
                    val segs = 18
                    val seamSides = if (seamHalfOpen <= 2f) listOf(0f) else listOf(-seamHalfOpen, seamHalfOpen)
                    for ((sideIdx, off) in seamSides.withIndex()) {
                        val edgePath = Path()
                        for (i in 0..segs) {
                            val u = -1f + (i.toFloat() / segs) * 2f * slashSweep
                            val jag = if (sideIdx == 0) {
                                sin(i * 2.9f + t * 2.2f) * 6f * (1f - tearOpen * 0.55f).coerceAtLeast(0.15f)
                            } else {
                                cos(i * 3.1f + t * 1.76f) * 6f * (1f - tearOpen * 0.55f).coerceAtLeast(0.15f)
                            }
                            val jitter = if (handStage == HandStage.PAUSE_TENSE) tremble * ((i % 3) - 1) else 0f
                            val px = cx + dx * halfSpan * u + nx * (off + jag + jitter)
                            val py = cy + dy * halfSpan * u + ny * (off + jag + jitter)
                            if (i == 0) edgePath.moveTo(px, py) else edgePath.lineTo(px, py)
                        }
                        drawPath(
                            path = edgePath,
                            color = Color(0xFF6D28D9).copy(alpha = slashFade * 0.65f),
                            style = Stroke(width = 11f, cap = StrokeCap.Square)
                        )
                        drawPath(
                            path = edgePath,
                            color = Color(0xFFE0E7FF).copy(alpha = slashFade * 0.94f),
                            style = Stroke(width = 3.2f, cap = StrokeCap.Square)
                        )
                    }
                }

                // Pixel-art Left & Right dark purple shadow hands reaching perpendicularly & gripping the tear line
                if (handStage != null) {
                    val handSizePx = (minOf(w, h) * 0.36f).roundToInt().coerceIn(144, 272)
                    val handAlpha = when (handStage) {
                        HandStage.EMERGENCE -> ((t - 5.20f) / 0.35f).coerceIn(0.25f, 1f)
                        HandStage.RELEASE -> 0.92f
                        HandStage.DISSOLUTION -> (1f - (t - 9.00f) / 0.72f).coerceIn(0f, 1f)
                        else -> 1f
                    }
                    val leftBmp = BootupPixelAssets.getHandBitmap(isRight = false, stage = handStage)
                    val rightBmp = BootupPixelAssets.getHandBitmap(isRight = true, stage = handStage)

                    // Smooth distance from seam so fingertips (~0.36 * handSizePx from center) clamp directly onto the line
                    val gripOffset = when (handStage) {
                        HandStage.EMERGENCE -> {
                            val u = ((t - 5.20f) / 0.35f).coerceIn(0f, 1f)
                            handSizePx * (0.72f - u * 0.14f)
                        }
                        HandStage.REACHING -> {
                            val u = ((t - 5.55f) / 0.40f).coerceIn(0f, 1f)
                            handSizePx * (0.58f - u * 0.27f)
                        }
                        HandStage.GRIPPING, HandStage.PAUSE_TENSE -> handSizePx * 0.30f
                        HandStage.PULLING -> seamHalfOpen + handSizePx * 0.31f
                        HandStage.RELEASE -> {
                            val u = ((t - 8.35f) / 0.65f).coerceIn(0f, 1f)
                            seamHalfOpen + handSizePx * (0.33f + u * 0.19f)
                        }
                        HandStage.DISSOLUTION -> {
                            val u = ((t - 9.00f) / 0.75f).coerceIn(0f, 1f)
                            seamHalfOpen + handSizePx * (0.52f + u * 0.18f)
                        }
                    }

                    // Stagger hands slightly along the diagonal line so opposing claws frame the tear without colliding
                    val leftAnchorX = cx - dx * (handSizePx * 0.24f) - nx * gripOffset + tremble
                    val leftAnchorY = cy - dy * (handSizePx * 0.24f) - ny * gripOffset + tremble * 0.5f

                    val rightAnchorX = cx + dx * (handSizePx * 0.24f) + nx * gripOffset - tremble
                    val rightAnchorY = cy + dy * (handSizePx * 0.24f) + ny * gripOffset - tremble * 0.5f

                    // Billowing pixel purple smoke puffs trailing behind each forearm & wrist
                    for (sIdx in 0 until 16) {
                        val sideSign = if (sIdx % 2 == 0) -1f else 1f
                        val drift = ((t * 1.9f + sIdx * 0.41f) % 1f)
                        val smokeBaseX = if (sideSign < 0f) leftAnchorX else rightAnchorX
                        val smokeBaseY = if (sideSign < 0f) leftAnchorY else rightAnchorY
                        val sx = smokeBaseX + nx * sideSign * (18f + drift * 58f) + cos(sIdx * 2.1f) * 32f
                        val sy = smokeBaseY + ny * sideSign * (18f + drift * 58f) + sin(sIdx * 1.7f) * 28f
                        val pSize = ((1f - drift) * 10f + 4f).roundToInt().toFloat()
                        drawRect(
                            color = (if (sIdx % 3 == 0) Color(0xFF7C3AED) else Color(0xFF2E1065)).copy(
                                alpha = (1f - drift) * 0.65f * handAlpha
                            ),
                            topLeft = Offset((sx / 3f).roundToInt() * 3f, (sy / 3f).roundToInt() * 3f),
                            size = Size(pSize, pSize)
                        )
                    }

                    // Rotate +90° relative to the slash angle so local +X/-X fingertips point perpendicularly into the crack edges
                    val perpAngle = BootupPixelAssets.SLASH_ANGLE_DEG + 90f

                    withTransform({
                        translate(leftAnchorX, leftAnchorY)
                        rotate(perpAngle, pivot = Offset.Zero)
                    }) {
                        drawImage(
                            image = leftBmp,
                            dstOffset = IntOffset(-handSizePx / 2, -handSizePx / 2),
                            dstSize = IntSize(handSizePx, handSizePx),
                            alpha = handAlpha,
                            filterQuality = FilterQuality.None
                        )
                    }

                    withTransform({
                        translate(rightAnchorX, rightAnchorY)
                        rotate(perpAngle, pivot = Offset.Zero)
                    }) {
                        drawImage(
                            image = rightBmp,
                            dstOffset = IntOffset(-handSizePx / 2, -handSizePx / 2),
                            dstSize = IntSize(handSizePx, handSizePx),
                            alpha = handAlpha,
                            filterQuality = FilterQuality.None
                        )
                    }
                }

                // Shimmering silver & violet dust particles as edges scatter open
                if (t >= 7.10f) {
                    val sparkFade = when {
                        t < 9.50f -> 0.85f
                        else -> (1f - (t - 9.50f) / 1.05f).coerceIn(0f, 0.85f)
                    }
                    if (sparkFade > 0.02f) {
                        for (i in 0 until 26) {
                            val u = -0.9f + (i / 25f) * 1.8f
                            val side = if (i % 2 == 0) 1f else -1f
                            val drift = ((t - 7.10f) * (18f + (i % 5) * 9f)) % 140f
                            val off = seamHalfOpen + drift * 0.45f
                            val px = cx + dx * halfSpan * u + nx * side * off + sin(t * 3f + i) * 8f
                            val py = cy + dy * halfSpan * u + ny * side * off + cos(t * 2.5f + i) * 8f
                            val sz = if (i % 3 == 0) 6f else 4f
                            val col = if (i % 4 == 0) Color(0xFFC4B5FD) else Color(0xFFF1F5FF)
                            drawRect(
                                color = col.copy(alpha = sparkFade * (1f - drift / 145f)),
                                topLeft = Offset((px / 2f).roundToInt() * 2f, (py / 2f).roundToInt() * 2f),
                                size = Size(sz, sz)
                            )
                        }
                    }
                }
            }
        }

        // Unobtrusive skip control enabled once developer branding begins
        if (t >= 0.60f && !completed) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .safeDrawingPadding()
                    .padding(16.dp)
                    .size(width = 88.dp, height = 48.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0x99080A16))
                    .border(1.dp, Color(0x66C4B5FD), RoundedCornerShape(4.dp))
                    .clickable {
                        if (!completed) {
                            completed = true
                            onAudioFade(1f)
                            onFinished()
                        }
                    }
                    .testTag("bootup_skip_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "SKIP ▸▸",
                    style = TextStyle(
                        fontFamily = CormorantGaramondFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        letterSpacing = 1.8.sp
                    ),
                    color = Color(0xFFDCE2F0)
                )
            }
        }
    }
}
