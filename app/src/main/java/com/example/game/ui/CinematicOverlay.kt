package com.example.game.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.graphics.PixelArtSprites
import com.example.game.graphics.SpriteImageLoader
import com.example.game.model.CinematicMode
import com.example.game.model.CinematicUiState
import com.example.game.model.NpcId
import com.example.ui.theme.CrimsonBlood
import com.example.ui.theme.EmiliaIce
import com.example.ui.theme.SatellaViolet
import com.example.ui.theme.SubaruOrange
import kotlinx.coroutines.delay

@Composable
fun CinematicOverlay(
    cinematic: CinematicUiState,
    onAdvance: () -> Unit,
    onSkip: () -> Unit,
    onToggleSpeed: () -> Unit
) {
    val context = LocalContext.current
    remember(context) { SpriteImageLoader.init(context.resources); true }
    val tapInteraction = remember { MutableInteractionSource() }

    var cursorVisible by remember { mutableStateOf(true) }
    LaunchedEffect(cinematic.waitingForTap) {
        if (!cinematic.waitingForTap) {
            cursorVisible = false
            return@LaunchedEffect
        }
        while (true) {
            cursorVisible = !cursorVisible
            delay(420L)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clickable(interactionSource = tapInteraction, indication = null) { onAdvance() }
            .testTag("cinematic_overlay")
    ) {
        val barHeight = maxHeight * cinematic.letterboxFraction.coerceIn(0f, 0.24f)

        // 1. Subtle peripheral focus vignette in CHARACTER_FOCUS mode
        if (cinematic.mode == CinematicMode.CHARACTER_FOCUS) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            0.0f to Color.Transparent,
                            0.62f to Color(0x14050712),
                            1.0f to Color(0x88050712)
                        )
                    )
            )
        }

        // 2. Ambient color tint (e.g., eerie violet taboo haze, warm dusk light)
        if (cinematic.screenTintHex != 0L) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(cinematic.screenTintHex))
            )
        }

        // 3. Top & Bottom animated black cinema letterbox bars
        if (barHeight > 0.5.dp) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(barHeight)
                    .background(Color.Black)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(barHeight)
                    .background(Color.Black)
            )
        }

        // 4. Transition Fade Curtain (Mode C fade to/from black)
        if (cinematic.fadeAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(cinematic.fadeAlpha.coerceIn(0f, 1f))
                    .background(Color(cinematic.fadeColorHex))
            )
        }

        // 5. Impact / Summoning Flash
        if (cinematic.flashAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(cinematic.flashAlpha.coerceIn(0f, 1f))
                    .background(Color(cinematic.flashColorHex))
            )
        }

        // 6. Sleek Top Cinema Bar: Title + Mode Badge | Speed Toggle + Skip
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                val modeBadge = when (cinematic.mode) {
                    CinematicMode.WORLD -> "WORLD"
                    CinematicMode.CHARACTER_FOCUS -> "FOCUS"
                    CinematicMode.TRANSITION -> "SCENE"
                }
                val modeColor = when (cinematic.mode) {
                    CinematicMode.WORLD -> RetroPixelGold
                    CinematicMode.CHARACTER_FOCUS -> EmiliaIce
                    CinematicMode.TRANSITION -> SatellaViolet
                }
                RetroPixelBox(
                    borderColor = modeColor,
                    topColor = Color(0xCC0D142E),
                    bottomColor = Color(0xCC070B1A),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = modeBadge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = modeColor
                        )
                        Text(
                            text = cinematic.title,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RetroPixelBox(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clickable { onToggleSpeed() }
                        .testTag("cinematic_speed_button"),
                    borderColor = if (cinematic.speedMultiplier > 1) SubaruOrange else RetroPixelGold,
                    topColor = Color(0xCC131E46),
                    bottomColor = Color(0xCC0A1028),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "${cinematic.speedMultiplier}x",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (cinematic.speedMultiplier > 1) SubaruOrange else Color.White
                    )
                }

                RetroPixelBox(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clickable { onSkip() }
                        .testTag("cinematic_skip_button"),
                    borderColor = RetroPixelGold,
                    topColor = Color(0xCC1A2A5C),
                    bottomColor = Color(0xCC0D1636),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "SKIP ▶▶",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = RetroPixelGold
                    )
                }
            }
        }

        // 7. Bottom-Docked RPG Cinematic Dialogue Box (only shown during spoken/narrative beats)
        AnimatedVisibility(
            visible = cinematic.hasDialogue,
            enter = fadeIn() + slideInVertically { it / 3 },
            exit = fadeOut() + slideOutVertically { it / 3 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .safeDrawingPadding()
                .padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val speakerColor = when {
                    cinematic.isSubaru -> SubaruOrange
                    cinematic.speaker.equals("SATELLA", ignoreCase = true) -> SatellaViolet
                    cinematic.speaker.contains("ELSA", ignoreCase = true) -> CrimsonBlood
                    cinematic.portraitNpc == NpcId.EMILIA || cinematic.portraitNpc == NpcId.PUCK || cinematic.portraitNpc == NpcId.REM -> EmiliaIce
                    else -> RetroPixelGold
                }

                Row(
                    modifier = Modifier
                        .widthIn(max = 880.dp)
                        .fillMaxWidth()
                        .testTag("cinematic_dialogue_box")
                        .background(Color(0xD9091026), RoundedCornerShape(6.dp))
                        .border(2.dp, speakerColor, RoundedCornerShape(6.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val portraitRes = when {
                        cinematic.isSubaru -> R.drawable.img_portrait_subaru
                        cinematic.portraitNpc != null -> portraitForCinematicNpc(cinematic.portraitNpc)
                        else -> null
                    }
                    if (portraitRes != null) {
                        val cleanBmp = remember(portraitRes) { SpriteImageLoader.getCleanPortrait(portraitRes) }
                        Box(
                            modifier = Modifier
                                .size(70.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF060B1D))
                                .border(1.5.dp, speakerColor, RoundedCornerShape(4.dp))
                        ) {
                            if (cleanBmp != null) {
                                Image(
                                    bitmap = cleanBmp,
                                    contentDescription = cinematic.speaker,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop,
                                    alignment = Alignment.TopCenter
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = portraitRes),
                                    contentDescription = cinematic.speaker,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop,
                                    alignment = Alignment.TopCenter
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                    } else if (cinematic.portraitNpc == NpcId.PUCK) {
                        val puckBmp = remember { PixelArtSprites.getPixelPortrait(NpcId.PUCK) }
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF060B1D))
                                .border(1.5.dp, EmiliaIce, RoundedCornerShape(4.dp))
                        ) {
                            Image(
                                bitmap = puckBmp,
                                contentDescription = cinematic.speaker,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = cinematic.speaker.uppercase(),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = speakerColor,
                                maxLines = 1
                            )
                            Text(
                                text = if (cinematic.waitingForTap && cursorVisible) "TAP ▶" else "",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = RetroPixelGold
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        val visibleText = cinematic.dialogueText.take(
                            cinematic.revealedChars.coerceIn(0, cinematic.dialogueText.length)
                        )
                        Text(
                            text = visibleText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            minLines = 2
                        )
                    }
                }
            }
        }
    }
}

private fun portraitForCinematicNpc(npcId: NpcId): Int? = when (npcId) {
    NpcId.EMILIA -> R.drawable.img_portrait_emilia
    NpcId.REM -> R.drawable.img_portrait_rem
    NpcId.RAM -> R.drawable.img_portrait_ram
    NpcId.BEATRICE -> R.drawable.img_portrait_beatrice
    NpcId.FELT -> R.drawable.img_portrait_felt
    NpcId.REINHARD -> R.drawable.img_portrait_reinhard
    NpcId.ELSA -> R.drawable.img_portrait_elsa
    NpcId.KADOMON -> R.drawable.img_portrait_kadomon
    NpcId.PLUM -> R.drawable.img_portrait_plum
    NpcId.ROM -> R.drawable.img_portrait_rom
    else -> null
}
