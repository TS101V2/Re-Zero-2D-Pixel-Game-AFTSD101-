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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.model.GameSettings
import com.example.game.model.HudUiState
import com.example.ui.theme.CrimsonBlood
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.EmiliaIce
import com.example.ui.theme.ParchmentGold
import com.example.ui.theme.RoyalSlate
import com.example.ui.theme.SatellaViolet
import kotlin.math.cos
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
    val inf = rememberInfiniteTransition(label = "rbd_pulse")
    val pulse by inf.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Reverse),
        label = "pulse"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(listOf(Color(0xFF280B3B), Color(0xFF070B1E), Color.Black))
            )
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        RetroPixelBox(
            modifier = Modifier.widthIn(max = 800.dp).fillMaxWidth(),
            borderColor = SatellaViolet.copy(alpha = pulse),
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
                        text = stringResource(R.string.rbd_title).uppercase(),
                        style = MaterialTheme.typography.headlineLarge,
                        color = CrimsonBlood,
                        textAlign = TextAlign.Center
                    )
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
                        modifier = Modifier.fillMaxWidth().testTag("rbd_awaken_button")
                    )
                }

                RetroPixelBox(
                    modifier = Modifier.weight(1f),
                    borderColor = RetroPixelGold,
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
