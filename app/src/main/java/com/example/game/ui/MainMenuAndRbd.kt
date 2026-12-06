package com.example.game.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.data.SaveSlotEntity
import com.example.game.model.GameSettings
import com.example.game.model.HudUiState
import com.example.ui.theme.CinzelDecorativeFontFamily
import com.example.ui.theme.CormorantGaramondFontFamily
import com.example.ui.theme.CrimsonBlood
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.EmiliaIce
import com.example.ui.theme.ParchmentGold
import com.example.ui.theme.RoyalSlate
import com.example.ui.theme.SatellaViolet
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

@Composable
fun MainMenuScreen(
    hasSavedGame: Boolean,
    saveSlots: List<SaveSlotEntity> = emptyList(),
    settings: GameSettings,
    onContinue: () -> Unit,
    onLoadSlot: (Int) -> Unit = {},
    onStartNew: () -> Unit,
    onUpdateSettings: (GameSettings) -> Unit
) {
    var showSettings by remember { mutableStateOf(false) }
    var showCredits by remember { mutableStateOf(false) }
    var showLoadSave by remember { mutableStateOf(false) }
    var selectedMenuKey by remember(hasSavedGame) {
        mutableStateOf(if (hasSavedGame) "continue" else "start")
    }

    var elapsedSec by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var lastNs = withFrameNanos { it }
        while (true) {
            val nowNs = withFrameNanos { it }
            val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastNs = nowNs
            elapsedSec += dt
        }
    }

    // Constant gentle camera panning + subtle breathing zoom drift
    val panX = sin(elapsedSec * 0.21f) * 24f
    val panY = cos(elapsedSec * 0.16f) * 14f
    val bgZoom = 1.08f + 0.018f * sin(elapsedSec * 0.25f)

    // Layered dark-fantasy exposure breathing + erratic light/shadow flickering
    val breath = 0.5f + 0.5f * sin(elapsedSec * 0.68f)
    val gate = ((sin(elapsedSec * 2.15f) + sin(elapsedSec * 3.65f)) * 0.5f).coerceAtLeast(0f)
    val erraticWave = abs(sin(elapsedSec * 16.4f) * cos(elapsedSec * 27.8f))
    val surgeFlicker = gate * erraticWave
    val shadowDip = if (sin(elapsedSec * 4.9f) > 0.72f && cos(elapsedSec * 21.3f) > 0.15f) {
        0.34f * abs(sin(elapsedSec * 37f))
    } else {
        0f
    }
    val exposureWave = (breath * 0.52f + surgeFlicker * 0.78f - shadowDip).coerceIn(-0.26f, 1.25f)
    val exposureScale = (1.03f + exposureWave * 0.28f).coerceIn(0.80f, 1.38f)
    val exposureLift = (exposureWave * 16f - shadowDip * 26f).coerceIn(-18f, 24f)
    val crimsonWarmth = (surgeFlicker * 16f + breath * 6f).coerceIn(0f, 20f)

    val bgColorMatrix = ColorMatrix(
        floatArrayOf(
            exposureScale + crimsonWarmth * 0.005f, 0f, 0f, 0f, exposureLift + crimsonWarmth * 0.55f,
            0f, exposureScale * 0.95f, 0f, 0f, exposureLift,
            0f, 0f, exposureScale * 0.96f, 0f, exposureLift,
            0f, 0f, 0f, 1f, 0f
        )
    )

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF030205))) {
        // Sole main-menu artwork with dynamic exposure & subtle camera pan
        Image(
            painter = painterResource(id = R.drawable.img_hero_menu_alt),
            contentDescription = "Re:Zero Crimson Reflection",
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = bgZoom
                    scaleY = bgZoom
                    translationX = panX
                    translationY = panY
                },
            contentScale = ContentScale.Crop,
            colorFilter = ColorFilter.colorMatrix(bgColorMatrix)
        )

        // Heavy obsidian ambience, flickering shadow veils, crimson-ash glow & drifting motes
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.5f
            val maxR = maxOf(w, h) * 0.76f

            // Subtle dark column framing in the center abyss + deeper edges for crisp typography
            drawRect(
                Brush.horizontalGradient(
                    0.00f to Color(0x9E020105),
                    0.22f to Color(0x36020105),
                    0.50f to Color(0x8E030206),
                    0.78f to Color(0x36020105),
                    1.00f to Color(0x9E020105)
                )
            )
            drawRect(
                Brush.radialGradient(
                    colors = listOf(Color(0x28040206), Color(0x6E030206), Color(0xD8020104)),
                    center = Offset(cx, cy),
                    radius = maxR
                )
            )

            // Flickering dark ambience + brief crimson-pale exposure flash surges
            val ambientDarkAlpha = (0.09f + (1f - breath) * 0.11f + shadowDip * 0.55f).coerceIn(0.06f, 0.38f)
            drawRect(Color(0xFF020104).copy(alpha = ambientDarkAlpha))

            val flashAlpha = (surgeFlicker * 0.14f + breath * 0.04f).coerceIn(0f, 0.19f)
            if (flashAlpha > 0.005f) {
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF9E1B2B).copy(alpha = flashAlpha * 0.65f),
                            Color(0xFF3F0D18).copy(alpha = flashAlpha * 0.35f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy * 0.75f),
                        radius = maxR * 0.78f
                    )
                )
            }

            // Drifting cold ash snow & slow rising crimson embers
            for (i in 0 until 40) {
                if (i % 4 == 0) {
                    // Rising dim crimson ember
                    val speed = 15f + (i % 5) * 5.5f
                    val sway = cos(elapsedSec * 1.3f + i * 1.1f) * 18f
                    val ex = ((i * 197f + sway) % w + w) % w
                    val ey = ((h - (elapsedSec * speed + i * 71f) % h) + h) % h
                    val r = 2.0f + (i % 3) * 0.9f
                    val emberAlpha = (0.14f + surgeFlicker * 0.26f).coerceIn(0.10f, 0.42f)
                    drawCircle(
                        color = Color(0xFFE11D48).copy(alpha = emberAlpha),
                        radius = r,
                        center = Offset(ex, ey)
                    )
                } else {
                    // Falling pale ash / snow mote
                    val speed = 14f + (i % 6) * 5.0f
                    val sway = sin(elapsedSec * 1.05f + i * 0.85f) * (10f + (i % 3) * 5f)
                    val sx = ((i * 163f + sway + elapsedSec * ((i % 3) - 1) * 5f) % w + w) % w
                    val sy = ((i * 83f + elapsedSec * speed) % h + h) % h
                    val pSize = if (i % 5 == 0) 4.2f else 2.5f
                    val col = if (i % 7 == 0) Color(0xFFD6C7B2) else Color(0xFFF3EFE6)
                    val moteAlpha = (0.09f + (i % 4) * 0.035f + breath * 0.03f).coerceAtMost(0.24f)
                    drawRect(
                        color = col.copy(alpha = moteAlpha),
                        topLeft = Offset(sx, sy),
                        size = Size(pSize, pSize)
                    )
                }
            }
        }

        val heroShadow = Shadow(
            color = Color(0xF2020104),
            offset = Offset(0f, 4f),
            blurRadius = 10f
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            val isCompactHeight = maxHeight < 460.dp
            val titleSize = if (isCompactHeight) 36.sp else 48.sp
            val titleLineHeight = if (isCompactHeight) 40.sp else 54.sp
            val subtitleSize = if (isCompactHeight) 18.sp else 23.sp
            val taglineSize = if (isCompactHeight) 13.sp else 15.sp
            val menuItemFontSize = if (isCompactHeight) 16.sp else 19.sp
            val menuRowHeight = if (isCompactHeight) 48.dp else 50.dp
            val headerToMenuGap = if (isCompactHeight) 10.dp else 22.dp
            val menuItemSpacing = if (isCompactHeight) 0.dp else 4.dp
            val shimmerPhase = 0.86f + 0.14f * sin(elapsedSec * 4.2f)

            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = stringResource(R.string.game_title),
                    style = TextStyle(
                        fontFamily = CinzelDecorativeFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = titleSize,
                        lineHeight = titleLineHeight,
                        letterSpacing = 3.2.sp,
                        shadow = heroShadow
                    ),
                    color = Color(0xFFEAD7B0),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(if (isCompactHeight) 2.dp else 4.dp))
                Text(
                    text = "- ${stringResource(R.string.game_subtitle)}",
                    style = TextStyle(
                        fontFamily = CormorantGaramondFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = subtitleSize,
                        lineHeight = subtitleSize * 1.2f,
                        letterSpacing = 1.2.sp,
                        shadow = heroShadow
                    ),
                    color = Color(0xFFF4EFE6),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(if (isCompactHeight) 3.dp else 6.dp))
                Text(
                    text = stringResource(R.string.game_tagline),
                    style = TextStyle(
                        fontFamily = CormorantGaramondFontFamily,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Medium,
                        fontSize = taglineSize,
                        lineHeight = taglineSize * 1.3f,
                        letterSpacing = 0.7.sp,
                        shadow = heroShadow
                    ),
                    color = Color(0xFFC8C0B4),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(headerToMenuGap))

                Column(
                    modifier = Modifier.widthIn(max = 340.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(menuItemSpacing)
                ) {
                    if (hasSavedGame) {
                        SoulsMenuButton(
                            text = stringResource(R.string.btn_continue),
                            selected = selectedMenuKey == "continue",
                            shimmerAlpha = shimmerPhase,
                            fontSize = menuItemFontSize,
                            minHeightDp = menuRowHeight.value,
                            onSelect = { selectedMenuKey = "continue" },
                            onClick = {
                                selectedMenuKey = "continue"
                                onContinue()
                            },
                            modifier = Modifier.testTag("continue_button")
                        )
                    }

                    SoulsMenuButton(
                        text = stringResource(R.string.btn_start_game),
                        selected = selectedMenuKey == "start",
                        shimmerAlpha = shimmerPhase,
                        fontSize = menuItemFontSize,
                        minHeightDp = menuRowHeight.value,
                        onSelect = { selectedMenuKey = "start" },
                        onClick = {
                            selectedMenuKey = "start"
                            onStartNew()
                        },
                        modifier = Modifier.testTag("start_game_button")
                    )

                    SoulsMenuButton(
                        text = stringResource(R.string.btn_load_save),
                        selected = selectedMenuKey == "load",
                        shimmerAlpha = shimmerPhase,
                        fontSize = menuItemFontSize,
                        minHeightDp = menuRowHeight.value,
                        onSelect = { selectedMenuKey = "load" },
                        onClick = {
                            selectedMenuKey = "load"
                            showLoadSave = true
                        },
                        modifier = Modifier.testTag("load_save_button")
                    )

                    SoulsMenuButton(
                        text = stringResource(R.string.btn_settings),
                        selected = selectedMenuKey == "settings",
                        shimmerAlpha = shimmerPhase,
                        fontSize = menuItemFontSize,
                        minHeightDp = menuRowHeight.value,
                        onSelect = { selectedMenuKey = "settings" },
                        onClick = {
                            selectedMenuKey = "settings"
                            showSettings = true
                        },
                        modifier = Modifier.testTag("settings_button")
                    )

                    SoulsMenuButton(
                        text = stringResource(R.string.btn_credits),
                        selected = selectedMenuKey == "credits",
                        shimmerAlpha = shimmerPhase,
                        fontSize = menuItemFontSize,
                        minHeightDp = menuRowHeight.value,
                        onSelect = { selectedMenuKey = "credits" },
                        onClick = {
                            selectedMenuKey = "credits"
                            showCredits = true
                        },
                        modifier = Modifier.testTag("credits_button")
                    )
                }
            }
        }
    }

    if (showLoadSave) {
        val slotMap = saveSlots.associateBy { it.slotId }
        val fmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }
        AlertDialog(
            onDismissRequest = { showLoadSave = false },
            containerColor = RoyalSlate,
            title = { Text("LOAD SAVE", style = MaterialTheme.typography.titleMedium, color = ParchmentGold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (saveSlots.isEmpty()) {
                        Text(
                            text = "No saved timelines found yet. Start a journey or save at a crystal to record a slot.",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmiliaIce
                        )
                    }
                    for (slotId in listOf(0, 1, 2, 3)) {
                        val entity = slotMap[slotId]
                        val slotTitle = if (slotId == 0) "AUTO-SAVE" else "MEMORY SLOT $slotId"
                        RetroPixelBox(
                            borderColor = if (entity != null) RetroPixelGold else RetroPixelRim.copy(alpha = 0.4f),
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(slotTitle, style = MaterialTheme.typography.labelLarge, color = RetroPixelGold)
                                    if (entity != null) {
                                        Text(
                                            "Loop #${entity.loopNumber} • ${entity.mapName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White
                                        )
                                        Text(
                                            fmt.format(Date(entity.savedAtMillis)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmiliaIce
                                        )
                                    } else {
                                        Text("Empty Slot", style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                                    }
                                }
                                if (entity != null) {
                                    RetroPixelButton(
                                        text = "LOAD",
                                        onClick = {
                                            showLoadSave = false
                                            onLoadSlot(slotId)
                                        },
                                        accent = true,
                                        modifier = Modifier.testTag("title_load_slot_$slotId")
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLoadSave = false }) {
                    Text("CLOSE", style = MaterialTheme.typography.labelLarge, color = ParchmentGold)
                }
            }
        )
    }

    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            containerColor = RoyalSlate,
            title = { Text("SETTINGS", style = MaterialTheme.typography.titleMedium, color = ParchmentGold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Ambient Audio", color = Color.White)
                        Switch(checked = settings.ambientEnabled, onCheckedChange = { onUpdateSettings(settings.copy(ambientEnabled = it)) })
                    }
                    Slider(value = settings.ambientVolume, onValueChange = { onUpdateSettings(settings.copy(ambientVolume = it)) })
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
private fun SoulsMenuButton(
    text: String,
    selected: Boolean,
    shimmerAlpha: Float,
    fontSize: TextUnit,
    minHeightDp: Float,
    onSelect: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isPressed by interactionSource.collectIsPressedAsState()

    LaunchedEffect(isHovered) {
        if (isHovered) onSelect()
    }

    val isHighlighted = selected || isHovered || isPressed
    val highlightAnim by animateFloatAsState(
        targetValue = if (isHighlighted) 1f else 0f,
        animationSpec = tween(durationMillis = 160),
        label = "soulsHighlight"
    )
    val textColor by animateColorAsState(
        targetValue = if (isHighlighted) Color(0xFFFAF5EA) else Color(0xFFBDB5A6),
        animationSpec = tween(durationMillis = 160),
        label = "soulsTextColor"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeightDp.dp)
            .hoverable(interactionSource = interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick
            )
            .drawBehind {
                if (highlightAnim > 0.01f) {
                    val bandAlpha = highlightAnim * shimmerAlpha
                    val insetY = 5.dp.toPx()
                    val topY = insetY
                    val bottomY = (size.height - insetY).coerceAtLeast(topY + 2f)

                    // Horizontal smoky warm-ash gradient highlight band fading toward edges
                    drawRect(
                        brush = Brush.horizontalGradient(
                            0.00f to Color.Transparent,
                            0.14f to Color(0xFF8C7F6C).copy(alpha = 0.18f * bandAlpha),
                            0.50f to Color(0xFFB3A58E).copy(alpha = 0.38f * bandAlpha),
                            0.86f to Color(0xFF8C7F6C).copy(alpha = 0.18f * bandAlpha),
                            1.00f to Color.Transparent
                        ),
                        topLeft = Offset(0f, topY),
                        size = Size(size.width, bottomY - topY)
                    )

                    // Crisp top & bottom tapered hairline bars flanking the active menu option
                    val lineBrush = Brush.horizontalGradient(
                        0.00f to Color.Transparent,
                        0.15f to Color(0xFFD6CBB8).copy(alpha = 0.50f * bandAlpha),
                        0.50f to Color(0xFFF3EBDC).copy(alpha = 0.90f * bandAlpha),
                        0.85f to Color(0xFFD6CBB8).copy(alpha = 0.50f * bandAlpha),
                        1.00f to Color.Transparent
                    )
                    val strokePx = 1.1.dp.toPx()
                    drawLine(
                        brush = lineBrush,
                        start = Offset(0f, topY),
                        end = Offset(size.width, topY),
                        strokeWidth = strokePx
                    )
                    drawLine(
                        brush = lineBrush,
                        start = Offset(0f, bottomY),
                        end = Offset(size.width, bottomY),
                        strokeWidth = strokePx
                    )
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text.uppercase(),
            style = TextStyle(
                fontFamily = CormorantGaramondFontFamily,
                fontWeight = if (isHighlighted) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = fontSize,
                letterSpacing = 2.8.sp,
                shadow = Shadow(
                    color = Color(0xF0020104),
                    offset = Offset(0f, 3f),
                    blurRadius = 8f
                )
            ),
            color = textColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 20.dp)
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
