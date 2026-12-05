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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.model.ComicPanelItem
import com.example.game.model.CutsceneSequence
import com.example.game.model.CutsceneVisualKind
import com.example.game.model.NpcId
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
            .background(Color(0xFF06060D))
            .clickable { onAdvance() }
            .testTag("cutscene_overlay")
    ) {
        if (slide.comicPanels.isNotEmpty()) {
            // Multi-panel comic book gutter layout powered by CutsceneManager panels
            ComicMultiPanelPage(
                panels = slide.comicPanels,
                zoom = zoomAnim.value
            )
        } else {
            val bgRes = drawableForVisual(slide.visualKind)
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

            if (slide.visualKind == CutsceneVisualKind.NAME_REVEAL ||
                slide.visualKind == CutsceneVisualKind.ALLEY_RESCUE ||
                slide.visualKind == CutsceneVisualKind.MANOR_ARRIVAL
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x88080D24)),
                    contentAlignment = Alignment.Center
                ) {
                    val portraitRes = portraitForNpc(slide.portraitNpc)
                    Image(
                        painter = painterResource(id = portraitRes),
                        contentDescription = slide.speaker,
                        modifier = Modifier
                            .fillMaxHeight(0.84f)
                            .padding(bottom = 84.dp),
                        contentScale = ContentScale.Fit
                    )
                }
            }
        }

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
                        1.0f to Color(0xDD030714)
                    )
                )
        )

        // Top Bar: Scene Banner + Comic SFX Burst + Slide Counter + Skip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .safeDrawingPadding()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                if (slide.sfxBurst.isNotBlank()) {
                    ComicSfxBurstBadge(text = slide.sfxBurst)
                }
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

        // Impact / Eerie Foreshadowing Flash Overlay
        if (flashAlpha.value > 0.01f) {
            val flashColor = when (slide.visualKind) {
                CutsceneVisualKind.KONBINI_FORESHADOW -> Color(0xFF4A0E5C)
                CutsceneVisualKind.KONBINI_WARP -> Color(0xFFD8B8FF)
                CutsceneVisualKind.THUGS_SURROUND -> Color(0xFFFFB74D)
                CutsceneVisualKind.SUBARU_BEATEN -> Color(0xFFB71C1C)
                CutsceneVisualKind.EMILIA_RESCUE -> Color(0xFF7BE3FF)
                CutsceneVisualKind.LOOT_HOUSE_APPROACH -> Color(0xFF3E1866)
                else -> Color.White
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(flashAlpha.value)
                    .background(flashColor)
            )
        }
    }
}

@Composable
private fun ComicMultiPanelPage(
    panels: List<ComicPanelItem>,
    zoom: Float
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 18.dp, end = 18.dp, top = 56.dp, bottom = 124.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        panels.forEachIndexed { idx, panel ->
            val weight = if (panels.size == 3 && idx == 1) 1.45f else 1f
            val borderCol = Color(panel.borderHex)
            Box(
                modifier = Modifier
                    .weight(weight)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF0A0D1D))
                    .border(3.5.dp, Color.White, RoundedCornerShape(4.dp))
                    .border(1.5.dp, borderCol, RoundedCornerShape(4.dp))
            ) {
                Image(
                    painter = painterResource(id = drawableForVisual(panel.visualKind)),
                    contentDescription = panel.sfxBurst,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoom
                            scaleY = zoom
                        },
                    contentScale = ContentScale.Crop
                )
                if (panel.isSubaru || panel.portraitNpc != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x55080D22)),
                        contentAlignment = Alignment.Center
                    ) {
                        val res = if (panel.isSubaru) R.drawable.img_portrait_subaru else portraitForNpc(panel.portraitNpc)
                        val desc = if (panel.isSubaru) "Subaru Natsuki" else panel.portraitNpc?.displayName.orEmpty()
                        Image(
                            painter = painterResource(id = res),
                            contentDescription = desc,
                            modifier = Modifier.fillMaxHeight(0.85f),
                            contentScale = ContentScale.Fit
                        )
                    }
                }
                if (panel.sfxBurst.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        ComicSfxBurstBadge(text = panel.sfxBurst)
                    }
                }
            }
        }
    }
}

@Composable
private fun ComicSfxBurstBadge(text: String) {
    Box(
        modifier = Modifier
            .graphicsLayer { rotationZ = -6f }
            .background(Color(0xFFFFD43B), RoundedCornerShape(4.dp))
            .border(2.dp, Color.Black, RoundedCornerShape(4.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFFB71C1C)
        )
    }
}

private fun drawableForVisual(kind: CutsceneVisualKind): Int = when (kind) {
    CutsceneVisualKind.KONBINI_SHOP -> R.drawable.img_intro_konbini_shop_1796458813948
    CutsceneVisualKind.KONBINI_FORESHADOW -> R.drawable.img_intro_konbini_flash_1796458815040
    CutsceneVisualKind.KONBINI_WARP -> R.drawable.img_intro_konbini_warp_1796458820107
    CutsceneVisualKind.TRUCK_PANIC -> R.drawable.img_cutscene_truck_panic_1796396968870
    CutsceneVisualKind.TRUCK_IMPACT -> R.drawable.img_cutscene_truck_impact_1796396969669
    CutsceneVisualKind.COMIC_AFTER_HIT -> R.drawable.img_cutscene_comic_panic_1796396971487
    CutsceneVisualKind.PLAZA_ARRIVAL -> R.drawable.img_cutscene_plaza_arrival_1796396970533
    CutsceneVisualKind.THUGS_SURROUND -> R.drawable.img_cutscene_thugs_surround_1796465132150
    CutsceneVisualKind.SUBARU_BEATEN -> R.drawable.img_cutscene_subaru_beaten_1796465135221
    CutsceneVisualKind.EMILIA_RESCUE,
    CutsceneVisualKind.ALLEY_RESCUE -> R.drawable.img_cutscene_emilia_rescue_1796465136639
    CutsceneVisualKind.LOOT_HOUSE_APPROACH -> R.drawable.img_cutscene_loot_house_1796465137309
    CutsceneVisualKind.MANOR_ARRIVAL,
    CutsceneVisualKind.NAME_REVEAL -> R.drawable.img_hero_banner
}

private fun portraitForNpc(npcId: NpcId?): Int = when (npcId) {
    NpcId.REM -> R.drawable.img_portrait_rem
    NpcId.RAM -> R.drawable.img_portrait_ram
    NpcId.BEATRICE -> R.drawable.img_portrait_beatrice
    NpcId.FELT -> R.drawable.img_portrait_felt
    NpcId.REINHARD -> R.drawable.img_portrait_reinhard
    NpcId.ELSA -> R.drawable.img_portrait_elsa
    else -> R.drawable.img_portrait_emilia
}
