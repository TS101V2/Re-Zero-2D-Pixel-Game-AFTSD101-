package com.example.game.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.model.CutsceneSequence
import com.example.game.model.CutsceneVisualKind
import com.example.ui.theme.CrimsonBlood
import com.example.ui.theme.EmiliaIce
import com.example.ui.theme.SubaruOrange

@Composable
fun CutsceneOverlay(
    cutscene: CutsceneSequence,
    onAdvance: () -> Unit,
    onSkip: () -> Unit
) {
    val slide = cutscene.slides.getOrNull(cutscene.slideIndex) ?: return
    val isLast = cutscene.slideIndex >= cutscene.slides.lastIndex

    val zoomAnim = remember(cutscene.id, cutscene.slideIndex) { Animatable(1.06f) }
    val flashAlpha = remember(cutscene.id, cutscene.slideIndex) {
        Animatable(if (slide.showFlashOnEnter) 0.92f else 0f)
    }

    LaunchedEffect(cutscene.id, cutscene.slideIndex) {
        zoomAnim.animateTo(1.0f, animationSpec = tween(2200, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(cutscene.id, cutscene.slideIndex, slide.showFlashOnEnter) {
        if (slide.showFlashOnEnter) {
            flashAlpha.animateTo(0f, animationSpec = tween(420))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable { onAdvance() }
            .testTag("cutscene_overlay")
    ) {
        val bgRes = when (slide.visualKind) {
            CutsceneVisualKind.TRUCK_PANIC -> R.drawable.img_cutscene_truck_panic_1796396968870
            CutsceneVisualKind.TRUCK_IMPACT -> R.drawable.img_cutscene_truck_impact_1796396969669
            CutsceneVisualKind.COMIC_AFTER_HIT -> R.drawable.img_cutscene_comic_panic_1796396971487
            CutsceneVisualKind.PLAZA_ARRIVAL -> R.drawable.img_cutscene_plaza_arrival_1796396970533
            CutsceneVisualKind.ALLEY_RESCUE, CutsceneVisualKind.NAME_REVEAL -> R.drawable.img_hero_banner
        }

        Image(
            painter = painterResource(id = bgRes),
            contentDescription = slide.title,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = zoomAnim.value
                    scaleY = zoomAnim.value
                },
            contentScale = if (slide.isComicPage) ContentScale.Fit else ContentScale.Crop
        )

        // Character spotlight for story dialogue cutscenes (e.g. Emilia true name reveal)
        if (slide.visualKind == CutsceneVisualKind.NAME_REVEAL || slide.visualKind == CutsceneVisualKind.ALLEY_RESCUE) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x88080D24)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_portrait_emilia),
                    contentDescription = slide.speaker,
                    modifier = Modifier
                        .fillMaxHeight(0.86f)
                        .padding(bottom = 84.dp),
                    contentScale = ContentScale.Fit
                )
            }
        }

        // Bold Comic-Book Frame Border when showing comic panel page
        if (slide.isComicPage) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp)
                    .border(5.dp, Color.White, RoundedCornerShape(4.dp))
                    .border(2.dp, Color.Black, RoundedCornerShape(4.dp))
            )
        }

        // Bottom atmospheric scrim for crisp legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0x44030714),
                        0.55f to Color.Transparent,
                        1.0f to Color(0xD9030714)
                    )
                )
        )

        // Top Bar: Scene Banner + Slide Counter + Skip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .safeDrawingPadding()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RetroPixelBox(
                borderColor = if (slide.isComicPage) CrimsonBlood else RetroPixelGold,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "${slide.title}  [${cutscene.slideIndex + 1}/${cutscene.slides.size}]",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (slide.isComicPage) SubaruOrange else RetroPixelGold
                )
            }

            RetroPixelButton(
                text = "SKIP ▶▶",
                onClick = onSkip,
                modifier = Modifier.testTag("cutscene_skip_button")
            )
        }

        // Bottom Retro Caption & Next Box
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.widthIn(max = 900.dp).fillMaxWidth()) {
                RetroPixelBox(
                    borderColor = RetroPixelGold,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = slide.speaker,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (slide.isSubaru) SubaruOrange else EmiliaIce
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                RetroPixelBox(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = slide.caption,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White,
                            modifier = Modifier.weight(1f).padding(end = 14.dp)
                        )
                        RetroPixelButton(
                            text = if (isLast) "PLAY ▶" else "NEXT ▶",
                            onClick = onAdvance,
                            accent = true,
                            modifier = Modifier
                                .width(126.dp)
                                .testTag("cutscene_next_button")
                        )
                    }
                }
            }
        }

        // Impact White Flash Overlay
        if (flashAlpha.value > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(flashAlpha.value)
                    .background(Color.White)
            )
        }
    }
}
