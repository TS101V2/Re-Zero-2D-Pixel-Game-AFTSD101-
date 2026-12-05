package com.example.game.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.model.GameSettings
import com.example.game.model.HudUiState
import com.example.ui.theme.CrimsonBlood
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.EmiliaIce
import com.example.ui.theme.ParchmentGold
import com.example.ui.theme.RoyalSlate
import com.example.ui.theme.SatellaViolet
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

@Composable
fun MainMenuScreen(
    hasSavedGame: Boolean,
    settings: GameSettings,
    onContinue: () -> Unit,
    onStartNew: () -> Unit,
    onUpdateSettings: (GameSettings) -> Unit
) {
    var showSettings by remember { mutableStateOf(false) }
    var showCredits by remember { mutableStateOf(false) }

    val inf = rememberInfiniteTransition(label = "menu_particles")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(tween(9000), RepeatMode.Restart),
        label = "phase"
    )

    Box(modifier = Modifier.fillMaxSize().background(DeepObsidian)) {
        Image(
            painter = painterResource(id = R.drawable.img_hero_banner),
            contentDescription = "Lugunica Royal Capital Banner",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                Brush.horizontalGradient(
                    listOf(Color(0xD4060B1E), Color(0x660B1536), Color(0xCC060B1E))
                )
            )
            for (i in 0 until 24) {
                val px = ((i * 151f + sin(phase + i) * 35f) % size.width + size.width) % size.width
                val py = ((i * 97f - phase * 40f + cos(phase + i * 0.7f) * 20f) % size.height + size.height) % size.height
                val col = if (i % 2 == 0) RetroPixelGold else EmiliaIce
                drawCircle(col.copy(alpha = 0.45f), radius = (3f + (i % 3)), center = Offset(px, py))
            }
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 36.dp, vertical = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(32.dp)
        ) {
            Column(
                modifier = Modifier.weight(1.15f),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.Start
            ) {
                RetroPixelBox(
                    borderColor = EmiliaIce,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "16-BIT HD PIXEL RPG • VOL. 1 & MANOR",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmiliaIce
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "RE:ZERO",
                    style = MaterialTheme.typography.displayLarge,
                    color = RetroPixelGold
                )
                Text(
                    text = "THE RETURNING WORLD",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Explore golden-hour Lugunica, forge bonds across Roswaal Domain, and shatter fate through Return by Death.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    modifier = Modifier.widthIn(max = 460.dp)
                )
            }

            RetroPixelBox(
                modifier = Modifier.weight(0.85f).widthIn(max = 380.dp),
                borderColor = RetroPixelGold,
                contentPadding = PaddingValues(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "▶ SELECT DESTINY",
                        style = MaterialTheme.typography.labelLarge,
                        color = RetroPixelGold
                    )

                    if (hasSavedGame) {
                        RetroPixelButton(
                            text = "▶ ${stringResource(R.string.btn_continue).uppercase()}",
                            onClick = onContinue,
                            accent = true,
                            modifier = Modifier.fillMaxWidth().testTag("continue_button")
                        )
                    }

                    RetroPixelButton(
                        text = "▶ ${stringResource(R.string.btn_start_game).uppercase()}",
                        onClick = onStartNew,
                        accent = !hasSavedGame,
                        modifier = Modifier.fillMaxWidth().testTag("start_game_button")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RetroPixelButton(
                            text = stringResource(R.string.btn_settings).uppercase(),
                            onClick = { showSettings = true },
                            modifier = Modifier.weight(1f).testTag("settings_button")
                        )
                        RetroPixelButton(
                            text = stringResource(R.string.btn_credits).uppercase(),
                            onClick = { showCredits = true },
                            modifier = Modifier.weight(1f).testTag("credits_button")
                        )
                    }
                }
            }
        }
    }

    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            containerColor = RoyalSlate,
            title = { Text("SETTINGS", style = MaterialTheme.typography.titleMedium, color = ParchmentGold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Music", color = Color.White)
                        Switch(checked = settings.musicEnabled, onCheckedChange = { onUpdateSettings(settings.copy(musicEnabled = it)) })
                    }
                    Slider(value = settings.musicVolume, onValueChange = { onUpdateSettings(settings.copy(musicVolume = it)) })
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Sound Effects", color = Color.White)
                        Switch(checked = settings.sfxEnabled, onCheckedChange = { onUpdateSettings(settings.copy(sfxEnabled = it)) })
                    }
                    Slider(value = settings.sfxVolume, onValueChange = { onUpdateSettings(settings.copy(sfxVolume = it)) })
                }
            },
            confirmButton = {
                TextButton(onClick = { showSettings = false }) { Text("DONE", style = MaterialTheme.typography.labelLarge, color = ParchmentGold) }
            }
        )
    }

    if (showCredits) {
        AlertDialog(
            onDismissRequest = { showCredits = false },
            containerColor = RoyalSlate,
            title = { Text("CREDITS & CONTROLS", style = MaterialTheme.typography.titleMedium, color = ParchmentGold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Inspired by Re:Zero − Starting Life in Another World (Vol. 1).", color = Color.White, style = MaterialTheme.typography.bodySmall)
                    Text("Elsa Boss Track: \"Cataclysmic Molten Core\" — Jingle Punks (YouTube Audio Library, royalty-free). Optional drop-in: res/raw/music_boss_elsa.mp3 (or .ogg); procedural synth fallback plays automatically.", color = ParchmentGold, style = MaterialTheme.typography.bodySmall)
                    Text("Desktop: WASD Move • Shift Sprint • Space Punch • K Kick • G Guard/Parry • V Push • Q/F Magic • C Dodge • E Interact • I/J/M Menus • 1-5 Party.", color = EmiliaIce, style = MaterialTheme.typography.bodySmall)
                    Text("Mobile: Thumbstick + Multi-Touch Circular Action Ring (hold Guard + tap Punch for Guard-Counter!).", color = Color.White, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = { showCredits = false }) { Text("CLOSE", style = MaterialTheme.typography.labelLarge, color = ParchmentGold) }
            }
        )
    }
}

@Composable
fun ReturnByDeathOverlay(
    hud: HudUiState,
    onAwaken: () -> Unit
) {
    // High-precision elapsed timer driving the 3-phase distortion & rewind choreography
    var elapsedSec by remember(hud.totalDeaths, hud.loopCount) { mutableFloatStateOf(0f) }
    var skipIntro by remember(hud.totalDeaths, hud.loopCount) { mutableStateOf(false) }

    LaunchedEffect(hud.totalDeaths, hud.loopCount) {
        var lastNs = withFrameNanos { it }
        while (true) {
            val nowNs = withFrameNanos { it }
            val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastNs = nowNs
            elapsedSec += dt
        }
    }

    val t = if (skipIntro) maxOf(elapsedSec, 2.35f) else elapsedSec
    val prevLoop = (hud.loopCount - 1).coerceAtLeast(1)

    // Phase strengths:
    // Phase 1 (0.00..0.75s): Heart-clutch shock & crimson fracture
    // Phase 2 (0.35..2.05s): Intense chromatic aberration, scanline tearing & Witch-hand grasp
    // Phase 3 (1.15s+): Reverse-spinning temporal clockwork + rewind dossier card reveal
    val heartbeat1 = exp(-((t - 0.08f) * 9.5f) * ((t - 0.08f) * 9.5f))
    val heartbeat2 = exp(-((t - 0.30f) * 8.0f) * ((t - 0.30f) * 8.0f)) * 1.25f
    val slowBeat = 0.14f * abs(sin(t * 2.6f))
    val beatIntensity = (heartbeat1 + heartbeat2 + slowBeat).coerceIn(0f, 1.4f)

    val glitchBurst = when {
        t < 0.25f -> 0.45f + t * 2.2f
        t < 1.75f -> 1.0f - (t - 0.25f) * 0.22f
        else -> 0.20f + 0.18f * abs(sin(t * 9.3f)) * if (sin(t * 3.1f) > 0.65f) 2.2f else 0.5f
    }.coerceIn(0f, 1.2f)

    val cardAlpha = ((t - 0.85f) / 0.70f).coerceIn(0f, 1f)
    val screenShakeX = sin(t * 73f) * glitchBurst * (if (t < 1.5f) 11f else 2.2f)
    val screenShakeY = cos(t * 59f) * glitchBurst * (if (t < 1.5f) 6f else 1.2f)
    val zoomPulse = 1f + beatIntensity * 0.032f + if (t in 1.35f..1.62f) sin(((t - 1.35f) / 0.27f) * PI.toFloat()) * 0.045f else 0f

    val whiteSnapFlash = exp(-((t - 0.24f) * 20f) * ((t - 0.24f) * 20f)) * 0.72f +
        exp(-((t - 1.92f) * 14f) * ((t - 1.92f) * 14f)) * 0.55f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF040108))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (t < 2.2f) skipIntro = true
            }
            .testTag("return_by_death_overlay"),
        contentAlignment = Alignment.Center
    ) {
        // Full-bleed procedural distortion, reality-fracture, miasma, Witch-hand tendrils & reverse clock
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = zoomPulse
                    scaleY = zoomPulse
                    translationX = screenShakeX
                    translationY = screenShakeY
                }
        ) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.5f
            val maxR = maxOf(w, h) * 0.75f

            // 1. Pulsing crimson-to-abyssal-violet radial core
            val coreColor = Color(
                red = (0.26f + 0.42f * (heartbeat1 + heartbeat2)).coerceIn(0f, 0.88f),
                green = 0.02f,
                blue = (0.34f - 0.16f * heartbeat2).coerceIn(0.06f, 0.5f),
                alpha = 1f
            )
            drawRect(
                Brush.radialGradient(
                    colors = listOf(coreColor, Color(0xFF140424), Color(0xFF030106)),
                    center = Offset(cx, cy),
                    radius = maxR * (0.85f + beatIntensity * 0.14f)
                )
            )

            // 2. Wavy vertical miasma distortion ribbons
            val ribbonCount = 14
            for (i in 0 until ribbonCount) {
                val baseX = (i.toFloat() / (ribbonCount - 1)) * w
                val phase = t * (2.4f + (i % 4) * 0.7f) + i * 1.3f
                val wavePath = Path().apply {
                    moveTo(baseX + sin(phase) * 28f * glitchBurst, 0f)
                    val segs = 10
                    for (s in 1..segs) {
                        val sy = (s.toFloat() / segs) * h
                        val sx = baseX + sin(phase + s * 0.85f) * (24f + 34f * glitchBurst)
                        lineTo(sx, sy)
                    }
                }
                val ribCol = when (i % 3) {
                    0 -> Color(0xFF6B21A8).copy(alpha = 0.18f + 0.12f * glitchBurst)
                    1 -> Color(0xFFDC143C).copy(alpha = 0.12f + 0.14f * beatIntensity)
                    else -> Color(0xFF0A0214).copy(alpha = 0.45f)
                }
                drawPath(wavePath, color = ribCol, style = Stroke(width = 18f + (i % 3) * 14f))
            }

            // 3. Reverse-spinning temporal clockwork & arcane rewind rings
            val rewindSpeed = if (t < 2.2f) -210f else -42f
            val outerClockR = minOf(w, h) * 0.43f
            val innerClockR = outerClockR * 0.74f
            val ringAlpha = ((t - 0.2f) * 0.9f).coerceIn(0f, 0.52f)
            withTransform({
                rotate(t * rewindSpeed, pivot = Offset(cx, cy))
            }) {
                drawCircle(
                    color = SatellaViolet.copy(alpha = ringAlpha),
                    radius = outerClockR,
                    center = Offset(cx, cy),
                    style = Stroke(width = 3.2f)
                )
                for (tick in 0 until 24) {
                    val a = tick * (2.0 * PI / 24.0)
                    val isMajor = tick % 2 == 0
                    val r0 = outerClockR - if (isMajor) 20f else 10f
                    val r1 = outerClockR + if (isMajor) 5f else 0f
                    drawLine(
                        color = (if (isMajor) Color(0xFFFF3860) else SatellaViolet).copy(alpha = ringAlpha * 1.15f),
                        start = Offset(cx + (cos(a) * r0).toFloat(), cy + (sin(a) * r0).toFloat()),
                        end = Offset(cx + (cos(a) * r1).toFloat(), cy + (sin(a) * r1).toFloat()),
                        strokeWidth = if (isMajor) 3.4f else 1.6f
                    )
                }
                // Rewinding clock hands
                drawLine(
                    color = Color(0xFFE879F9).copy(alpha = ringAlpha * 0.85f),
                    start = Offset(cx, cy),
                    end = Offset(cx, cy - outerClockR * 0.82f),
                    strokeWidth = 4.2f,
                    cap = StrokeCap.Round
                )
            }
            withTransform({
                rotate(t * rewindSpeed * -0.58f, pivot = Offset(cx, cy))
            }) {
                drawCircle(
                    color = Color(0xFFFF2E55).copy(alpha = ringAlpha * 0.65f),
                    radius = innerClockR,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.0f)
                )
                for (arcIdx in 0 until 6) {
                    drawArc(
                        color = Color(0xFFC084FC).copy(alpha = ringAlpha * 0.8f),
                        startAngle = arcIdx * 60f,
                        sweepAngle = 28f,
                        useCenter = false,
                        topLeft = Offset(cx - innerClockR * 0.88f, cy - innerClockR * 0.88f),
                        size = Size(innerClockR * 1.76f, innerClockR * 1.76f),
                        style = Stroke(width = 4.5f, cap = StrokeCap.Round)
                    )
                }
            }

            // 4. Center clutched glowing crimson heart pulse + shadowy claw vignette
            val heartR = (38f + beatIntensity * 22f)
            drawCircle(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFF1E4D).copy(alpha = (0.45f * beatIntensity).coerceIn(0.12f, 0.72f)),
                        Color(0xFF7E22CE).copy(alpha = 0.22f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = heartR * 3.8f
                ),
                radius = heartR * 3.8f,
                center = Offset(cx, cy)
            )
            // Expanding heartbeat shockwave rings
            for (ring in 0..2) {
                val rp = ((t * 1.15f + ring * 0.33f) % 1f)
                val rad = rp * maxR * 0.82f
                val alpha = (1f - rp) * (if (t < 1.8f) 0.45f else 0.16f)
                drawCircle(
                    color = if (ring % 2 == 0) Color(0xFFFF2A5F).copy(alpha = alpha) else SatellaViolet.copy(alpha = alpha),
                    radius = rad,
                    center = Offset(cx, cy),
                    style = Stroke(width = 4.5f * (1f - rp) + 1.2f)
                )
            }

            // 5. Shadowy Witch-hand tendrils curling inward from all 4 screen edges
            val tendrilReach = (t / 0.95f).coerceIn(0.15f, 1.0f) * (0.38f + 0.08f * sin(t * 3.2f))
            val tendrilCount = 12
            for (i in 0 until tendrilCount) {
                val baseAngle = (i.toFloat() / tendrilCount) * (2f * PI.toFloat()) + 0.18f
                val startX = cx + cos(baseAngle) * maxR * 1.05f
                val startY = cy + sin(baseAngle) * maxR * 1.05f
                val path = Path().apply {
                    moveTo(startX, startY)
                    val steps = 7
                    for (s in 1..steps) {
                        val frac = (s.toFloat() / steps) * tendrilReach
                        val curl = sin(t * 4.2f + i * 1.7f + s * 0.9f) * (26f + s * 6f)
                        val px = startX + (cx - startX) * frac - sin(baseAngle) * curl
                        val py = startY + (cy - startY) * frac + cos(baseAngle) * curl
                        lineTo(px, py)
                    }
                }
                drawPath(
                    path = path,
                    color = Color(0xE805010A),
                    style = Stroke(width = 24f - (i % 3) * 5f, cap = StrokeCap.Round)
                )
                drawPath(
                    path = path,
                    color = Color(0xFF9333EA).copy(alpha = 0.28f + 0.18f * glitchBurst),
                    style = Stroke(width = 3.2f, cap = StrokeCap.Round)
                )
            }

            // 6. Reality fracture / shattered glass cracks radiating from center
            val crackAlpha = (if (t < 0.24f) t * 3f else exp(-(t - 0.24f) * 0.48f)).coerceIn(0.16f, 0.92f)
            val crackAngles = floatArrayOf(0.18f, 0.78f, 1.42f, 2.08f, 2.65f, 3.28f, 4.02f, 4.78f, 5.46f, 5.95f)
            for ((idx, ang) in crackAngles.withIndex()) {
                val crackLen = maxR * (0.48f + (idx % 3) * 0.18f) * ((t / 0.35f).coerceIn(0.1f, 1f))
                val cPath = Path().apply {
                    moveTo(cx, cy)
                    var curX = cx
                    var curY = cy
                    for (seg in 1..6) {
                        val segFrac = seg / 6f
                        val jitter = sin(idx * 17.3f + seg * 9.1f) * 28f * segFrac
                        curX = cx + cos(ang) * crackLen * segFrac - sin(ang) * jitter
                        curY = cy + sin(ang) * crackLen * segFrac + cos(ang) * jitter
                        lineTo(curX, curY)
                    }
                }
                // Chromatic split crack glow (cyan/magenta offset)
                val shift = 4.5f * glitchBurst
                withTransform({ translate(-shift, 0f) }) {
                    drawPath(cPath, color = Color(0xFF38BDF8).copy(alpha = crackAlpha * 0.36f), style = Stroke(width = 2.0f))
                }
                withTransform({ translate(shift, 0f) }) {
                    drawPath(cPath, color = Color(0xFFFF1E56).copy(alpha = crackAlpha * 0.45f), style = Stroke(width = 2.2f))
                }
                drawPath(cPath, color = Color(0xFFFCE7F3).copy(alpha = crackAlpha * 0.72f), style = Stroke(width = 1.5f))
            }

            // 7. Drifting Witch's Miasma ember wisps
            for (i in 0 until 38) {
                val seed = i * 37.7f
                val px = ((sin(seed) * 0.5f + 0.5f) * w + sin(t * 2.2f + i) * 32f + w) % w
                val py = ((cos(seed * 1.3f) * 0.5f + 0.5f) * h - t * (36f + (i % 5) * 18f) + h * 12f) % h
                val r = 2.2f + (i % 4) * 1.6f
                val col = when (i % 3) {
                    0 -> Color(0xFFD946EF)
                    1 -> Color(0xFFFF3860)
                    else -> Color(0xFF7E22CE)
                }
                drawCircle(col.copy(alpha = 0.48f), radius = r, center = Offset(px, py))
            }

            // 8. Horizontal chromatic aberration glitch tear bars & CRT scanlines
            val sliceCount = (10 + (glitchBurst * 16).toInt()).coerceIn(6, 26)
            val tickBucket = (t * 22f).toInt()
            for (s in 0 until sliceCount) {
                val hash = sin((s * 12.9898f + tickBucket * 78.233f).toDouble()).toFloat()
                val fracY = abs(hash * 43758.547f) % 1f
                val bandY = fracY * h
                val bandH = (2.5f + (abs(hash * 19.3f) % 1f) * (18f * glitchBurst + 3f))
                val shiftX = sin((s * 3.7f + tickBucket * 1.9f).toDouble()).toFloat() * 44f * glitchBurst
                val bandCol = when (s % 4) {
                    0 -> Color(0xFFFF1E56).copy(alpha = 0.22f * glitchBurst)
                    1 -> Color(0xFF22D3EE).copy(alpha = 0.16f * glitchBurst)
                    2 -> Color(0xFFC084FC).copy(alpha = 0.24f * glitchBurst)
                    else -> Color(0xFF000000).copy(alpha = 0.42f * glitchBurst)
                }
                drawRect(
                    color = bandCol,
                    topLeft = Offset(shiftX, bandY),
                    size = Size(w, bandH)
                )
            }

            // Fine dark horizontal scanlines for retro distortion texture
            var sy = 0f
            while (sy < h) {
                drawLine(
                    color = Color(0x28000000),
                    start = Offset(0f, sy),
                    end = Offset(w, sy),
                    strokeWidth = 1.5f
                )
                sy += 6f
            }

            // 9. Inverted/white-crimson reality snap flash
            if (whiteSnapFlash > 0.01f) {
                drawRect(Color(0xFFFFE4F2).copy(alpha = whiteSnapFlash.coerceIn(0f, 0.85f)))
            }

            // 10. Deep oppressive vignette
            drawRect(
                Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color(0xD8030006)),
                    center = Offset(cx, cy),
                    radius = maxR * 0.92f
                )
            )
        }

        // Dramatic Phase 1-2 centered chromatic-aberration flash title before card settles
        if (cardAlpha < 0.85f) {
            val heroAlpha = (1f - cardAlpha).coerceIn(0f, 1f)
            val rgbOffset = (6f + glitchBurst * 10f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = heroAlpha },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "RETURN BY DEATH",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF22D3EE).copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.graphicsLayer { translationX = -rgbOffset; translationY = 1.5f }
                )
                Text(
                    text = "RETURN BY DEATH",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFFFF1E56).copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.graphicsLayer { translationX = rgbOffset; translationY = -1.5f }
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "死 に 戻 り",
                        color = SatellaViolet.copy(alpha = 0.9f),
                        fontSize = 15.sp,
                        letterSpacing = 6.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "RETURN BY DEATH",
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "LOOP #$prevLoop  ◀◀  REWINDING...",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFFF8FA3)
                    )
                }
            }
        }

        // Phase 3: Rewind Dossier & Awaken Button (always mounted with testTag for responsiveness)
        val borderPulse = (0.55f + 0.45f * abs(sin(t * 3.8f))).coerceIn(0.45f, 1f)
        val titleSplit = 3.2f * glitchBurst.coerceAtMost(0.9f)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(22.dp)
                .graphicsLayer {
                    alpha = cardAlpha.coerceAtLeast(0.02f)
                    scaleX = 0.94f + 0.06f * cardAlpha
                    scaleY = 0.94f + 0.06f * cardAlpha
                },
            contentAlignment = Alignment.Center
        ) {
            RetroPixelBox(
                modifier = Modifier
                    .widthIn(max = 820.dp)
                    .fillMaxWidth(),
                borderColor = SatellaViolet.copy(alpha = borderPulse),
                topColor = Color(0xE8160626),
                bottomColor = Color(0xF0080212),
                contentPadding = PaddingValues(22.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(22.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "死 に 戻 り  •  LOOP #$prevLoop → #${hud.loopCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFE879F9),
                            textAlign = TextAlign.Center
                        )
                        // Ghosted chromatic-aberration headline
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = stringResource(R.string.rbd_title).uppercase(),
                                style = MaterialTheme.typography.headlineLarge,
                                color = Color(0xFF38BDF8).copy(alpha = 0.55f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.graphicsLayer { translationX = -titleSplit }
                            )
                            Text(
                                text = stringResource(R.string.rbd_title).uppercase(),
                                style = MaterialTheme.typography.headlineLarge,
                                color = Color(0xFFD946EF).copy(alpha = 0.65f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.graphicsLayer { translationX = titleSplit }
                            )
                            Text(
                                text = stringResource(R.string.rbd_title).uppercase(),
                                style = MaterialTheme.typography.headlineLarge,
                                color = CrimsonBlood,
                                textAlign = TextAlign.Center
                            )
                        }
                        Text(
                            text = stringResource(R.string.rbd_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = SatellaViolet,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        RetroPixelButton(
                            text = "▶ ${stringResource(R.string.rbd_continue).uppercase()}",
                            onClick = onAwaken,
                            accent = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("rbd_awaken_button")
                        )
                    }

                    RetroPixelBox(
                        modifier = Modifier.weight(1f),
                        borderColor = RetroPixelGold,
                        topColor = Color(0xDD110A24),
                        bottomColor = Color(0xE8070312),
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("CAUSE OF DEATH", style = MaterialTheme.typography.labelLarge, color = CrimsonBlood)
                            Text(hud.deathCause, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text("TIMELINE REWIND", style = MaterialTheme.typography.labelLarge, color = RetroPixelGold)
                            Text("• World reset to Checkpoint (Loop #${hud.loopCount})", style = MaterialTheme.typography.bodySmall, color = Color.White)
                            Text("• Retained: ${hud.persistentMemory.discoveredLore.size} Lore, ${hud.persistentMemory.bestiaryUnlocked.size} Bestiary, ${hud.persistentMemory.unlockedCharacters.size} Allies, Skills & Gear", style = MaterialTheme.typography.bodySmall, color = EmiliaIce)
                            if (hud.persistentMemory.pendingSkillPoints > 0) {
                                Text("• Death Insight: +${hud.persistentMemory.pendingSkillPoints} Skill Points gained!", style = MaterialTheme.typography.labelMedium, color = RetroPixelGold)
                            }
                            if (hud.lastRbdLabel.isNotBlank()) {
                                Text("• Snapshot saved: ${hud.lastRbdLabel}", style = MaterialTheme.typography.labelSmall, color = SatellaViolet)
                            }
                        }
                    }
                }
            }
        }
    }
}
