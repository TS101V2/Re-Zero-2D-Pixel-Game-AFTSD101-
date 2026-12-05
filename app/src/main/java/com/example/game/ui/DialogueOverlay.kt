package com.example.game.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.graphics.PixelArtSprites
import com.example.game.graphics.SpriteImageLoader
import com.example.game.model.ActiveDialogueState
import com.example.game.model.DialogueChoice
import com.example.game.model.NpcId
import com.example.ui.theme.EmiliaIce
import com.example.ui.theme.SilkscreenFontFamily
import com.example.ui.theme.SubaruOrange

@Composable
fun DialogueOverlay(
    dialogue: ActiveDialogueState,
    emiliaNameKnown: Boolean = false,
    onAdvance: () -> Unit,
    onSelectChoice: (DialogueChoice) -> Unit,
    modifier: Modifier = Modifier
) {
    var showHistory by remember { mutableStateOf(false) }
    val currentLine = dialogue.currentNode.lines.getOrNull(dialogue.lineIndex) ?: return
    val isFinishedLine = dialogue.revealedChars >= currentLine.text.length
    val isLastLine = dialogue.lineIndex >= dialogue.currentNode.lines.lastIndex
    val showChoices = isFinishedLine && isLastLine && dialogue.currentNode.choices.isNotEmpty()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 920.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.End
        ) {
            if (showHistory) {
                RetroPixelBox(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp)
                        .padding(bottom = 8.dp),
                    borderColor = RetroPixelGold
                ) {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(dialogue.history) { line ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "${line.speakerName}:",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = RetroPixelGold
                                )
                                Text(
                                    text = line.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // Classic Retro-RPG Dark-Blue Dialogue Bar + Bordered Portrait Box + Name Tag Box
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom
            ) {
                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn() + slideInVertically { it / 4 }
                ) {
                    CharacterBustPortrait(
                        isSubaru = currentLine.isSubaruSpeaking,
                        npcId = currentLine.speakerNpc,
                        emiliaNameKnown = emiliaNameKnown,
                        modifier = Modifier.padding(end = 10.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    // Floating Name Tag + Emotion Badge directly atop the dialogue text box
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        RetroPixelBox(
                            borderColor = RetroPixelGold,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = currentLine.speakerName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (currentLine.isSubaruSpeaking) SubaruOrange else RetroPixelGold
                                )
                                Text(
                                    text = "[${currentLine.emotion.uppercase()}]",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmiliaIce
                                )
                            }
                        }

                        RetroPixelBox(
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.padding(bottom = 2.dp)
                        ) {
                            IconButton(
                                onClick = { showHistory = !showHistory },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = "Dialogue history",
                                    tint = RetroPixelRim
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    // Main Dark-Blue Pixel-Bordered Text Area
                    RetroPixelBox(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onAdvance() }
                            .testTag("dialogue_box"),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            val visibleText = currentLine.text.take(dialogue.revealedChars.coerceAtLeast(0))
                            Text(
                                text = visibleText,
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color.White,
                                minLines = 2,
                                maxLines = 3
                            )

                            if (showChoices) {
                                Spacer(modifier = Modifier.height(10.dp))
                                val rows = dialogue.currentNode.choices.chunked(2)
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    rows.forEachIndexed { rowIdx, pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            pair.forEachIndexed { colIdx, choice ->
                                                val flatIdx = rowIdx * 2 + colIdx
                                                Button(
                                                    onClick = { onSelectChoice(choice) },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 48.dp)
                                                        .testTag("dialogue_choice_$flatIdx"),
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = Color(0xFF1A3170),
                                                        contentColor = Color.White
                                                    ),
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                                    shape = RoundedCornerShape(2.dp),
                                                    border = BorderStroke(1.5.dp, RetroPixelGold)
                                                ) {
                                                    Text(
                                                        text = "▶ ${choice.text}",
                                                        fontFamily = SilkscreenFontFamily,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = RetroPixelGold,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.fillMaxWidth()
                                                    )
                                                }
                                            }
                                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    Text(
                                        text = if (isFinishedLine) "NEXT ▼" else "SKIP ▶▶",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RetroPixelGold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CharacterBustPortrait(
    isSubaru: Boolean,
    npcId: NpcId?,
    emiliaNameKnown: Boolean,
    modifier: Modifier = Modifier
) {
    val highResDrawable = when {
        isSubaru -> R.drawable.img_portrait_subaru
        npcId == NpcId.EMILIA -> R.drawable.img_portrait_emilia
        npcId == NpcId.REM -> R.drawable.img_portrait_rem
        npcId == NpcId.RAM -> R.drawable.img_portrait_ram
        npcId == NpcId.BEATRICE -> R.drawable.img_portrait_beatrice
        npcId == NpcId.ELSA -> R.drawable.img_portrait_elsa
        npcId == NpcId.REINHARD -> R.drawable.img_portrait_reinhard
        npcId == NpcId.FELT -> R.drawable.img_portrait_felt
        npcId == NpcId.ROM -> R.drawable.img_portrait_rom
        npcId == NpcId.KADOMON -> R.drawable.img_portrait_kadomon
        npcId == NpcId.PLUM -> R.drawable.img_portrait_plum
        else -> null
    }

    RetroPixelBox(
        modifier = modifier.size(width = 122.dp, height = 132.dp),
        borderColor = RetroPixelGold,
        contentPadding = PaddingValues(4.dp)
    ) {
        Box(modifier = Modifier.size(114.dp, 124.dp), contentAlignment = Alignment.BottomCenter) {
            if (highResDrawable != null) {
                val cleanPortrait = remember(highResDrawable) {
                    SpriteImageLoader.getCleanPortrait(highResDrawable)
                }
                if (cleanPortrait != null) {
                    Image(
                        bitmap = cleanPortrait,
                        contentDescription = npcId?.effectiveDisplayName(emiliaNameKnown) ?: "Subaru Natsuki",
                        modifier = Modifier.size(width = 114.dp, height = 124.dp),
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter
                    )
                } else {
                    Image(
                        painter = painterResource(id = highResDrawable),
                        contentDescription = npcId?.effectiveDisplayName(emiliaNameKnown) ?: "Subaru Natsuki",
                        modifier = Modifier.size(width = 114.dp, height = 124.dp),
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter
                    )
                }
            } else {
                val spritePortrait = remember(npcId) { npcId?.let { PixelArtSprites.getNpcSpriteImage(it) } }
                if (spritePortrait != null) {
                    Image(
                        bitmap = spritePortrait.bitmap,
                        contentDescription = npcId?.effectiveDisplayName(emiliaNameKnown) ?: "NPC",
                        modifier = Modifier.size(width = 108.dp, height = 118.dp),
                        contentScale = ContentScale.Fit,
                        filterQuality = FilterQuality.None
                    )
                } else {
                    val bmp = remember(npcId) {
                        PixelArtSprites.getPixelPortrait(npcId ?: NpcId.GUARD)
                    }
                    androidx.compose.foundation.Canvas(modifier = Modifier.size(108.dp)) {
                        drawImage(
                            image = bmp,
                            dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                            filterQuality = FilterQuality.None
                        )
                    }
                }
            }
        }
    }
}
