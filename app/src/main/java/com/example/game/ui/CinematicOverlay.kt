package com.example.game.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.engine.cinematic.CinematicHudSnapshot
import com.example.game.engine.cinematic.TransitionKind

@Composable
fun CinematicOverlay(
    snapshot: CinematicHudSnapshot,
    onAdvance: () -> Unit,
    onChoiceSelected: (com.example.game.engine.cinematic.CinematicChoice) -> Unit,
    onToggleFastForward: () -> Unit,
    onSkip: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onAdvance)
    ) {
        // Transition / Fade Layer
        if (snapshot.transitionAlpha > 0f) {
            val color = if (snapshot.transitionKind == TransitionKind.FADE_WHITE) Color.White else Color.Black
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(color.copy(alpha = snapshot.transitionAlpha))
            )
        }

        // Flash Layer
        if (snapshot.flashAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = snapshot.flashAlpha))
            )
        }

        // Environment Tint Layer
        if (snapshot.envTintHex != null && snapshot.envTintAlpha > 0f) {
            val tint = try { Color(android.graphics.Color.parseColor(snapshot.envTintHex)) } catch (e: Exception) { Color.Transparent }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(tint.copy(alpha = snapshot.envTintAlpha + snapshot.flickerAlpha))
            )
        }

        // Top & Bottom Letterbox Bars
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Letterbox
            val topH = ((snapshot.letterboxHeightRatio * snapshot.letterboxProgress * 300f)).toInt().dp
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(topH),
                color = Color.Black
            ) {
                if (topH > 40.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = snapshot.title,
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(
                                onClick = onToggleFastForward,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (snapshot.fastForward) MaterialTheme.colorScheme.primary else Color.DarkGray
                                ),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Text(text = if (snapshot.fastForward) "2.5×" else "1×", fontSize = 11.sp)
                            }
                            Button(
                                onClick = onSkip,
                                colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Text(text = "SKIP ▶▶", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            // Bottom Letterbox / Dialogue Box
            val bottomH = ((snapshot.letterboxHeightRatio * snapshot.letterboxProgress * 350f)).toInt().dp
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(bottomH),
                color = Color.Black
            ) {
                if (snapshot.text != null && bottomH > 60.dp) {
                    val accentColor = try { Color(android.graphics.Color.parseColor(snapshot.accentColorHex)) } catch (e: Exception) { Color.Blue }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (snapshot.speaker != null) {
                            Text(
                                text = snapshot.speaker,
                                color = accentColor,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }

                        val revealed = snapshot.text!!.take(snapshot.revealedChars)
                        Text(
                            text = revealed,
                            color = Color.White,
                            fontSize = 16.sp,
                            lineHeight = 22.sp
                        )

                        if (snapshot.choices.isNotEmpty() && snapshot.revealedChars >= snapshot.text!!.length) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                snapshot.choices.forEach { choice ->
                                    Button(
                                        onClick = { onChoiceSelected(choice) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                    ) {
                                        Text(text = choice.text, color = Color.White, fontSize = 14.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
