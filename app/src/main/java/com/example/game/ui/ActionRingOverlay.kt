package com.example.game.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.engine.GameBalance
import com.example.game.model.ComboGrade
import com.example.game.model.HudUiState
import com.example.game.model.PlayerCombatInput
import com.example.ui.theme.CrimsonBlood
import com.example.ui.theme.EmiliaIce
import com.example.ui.theme.EmeraldCrest
import com.example.ui.theme.SatellaViolet
import kotlinx.coroutines.delay
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Contract decoupling the Action Ring's MAGIC slot from Skill Tree state. */
@Immutable
data class MagicButtonProvider(
    val isLocked: Boolean,
    val label: String,
    val cooldownRatio: Float,
    val lowFlash: Boolean
)

private enum class RingSlot { PUNCH, DODGE, KICK, MAGIC, POTION, GUARD, PUSH }

private data class ActivePointerPress(
    val slot: RingSlot,
    val downTimeMs: Long,
    var guardHoldStarted: Boolean = false
)

// Monochrome pixel-ink arcade palette inspired by Otherworld Legends UI reference
private val InkBlack = Color(0xFF0B0D12)
private val InkCharcoalFill = Color(0xBD1D2028)
private val InkCharcoalPressed = Color(0xE6343946)
private val InkCharcoalBezel = Color(0xCC6E7482)
private val InkWhite = Color(0xFFF7F8FA)
private val InkWhitePressed = Color(0xFFD5DAE2)
private val InkSilver = Color(0xFFB7BECB)
private val InkMuted = Color(0xFF7B8291)

/**
 * Multi-pointer curved monochrome pixel-ink Action Ring:
 * - Bottom-Right anchor: **PUNCH** (1.14u) — dominant dark bezel disc with bright white starburst core,
 *   thin outer stamina arc, tap for combo chain, hold >= 280ms for Charged Haymaker.
 * - Bottom-Left of Punch: **DODGE** (0.74u) — dark ring + triple-arrow dash glyph.
 * - Upper-Left arc: **KICK** (0.82u) — bright white disc with thick black double-ink border + bold wind-kick emblem.
 * - Upper-Right above Punch: **MAGIC** (0.88u) — bright white disc with thick black double-ink border + martial stance
 *   silhouette (or padlock + shake while locked in Arc 1) + compact right-rim pill badge.
 * - Upper-Inner between Kick & Magic: **POTION** (0.58u) — dark ring + white pixel flask + top-right count badge.
 * - Far-Left of Kick: **GUARD** (0.64u) — dark ring + shield glyph + guard-meter arc (<200ms tap PARRY, hold GUARD).
 * - Far-Lower-Left: **PUSH** (0.54u) — compact dark ring + palm shove glyph (interrupt / grab break).
 *
 * Tracks each [PointerId] independently so holding GUARD while tapping PUNCH (Guard-Counter Jab) works natively.
 */
@Composable
fun ActionRingOverlay(
    hud: HudUiState,
    magicProvider: MagicButtonProvider,
    leftHanded: Boolean,
    availableWidthDp: Dp,
    onInput: (PlayerCombatInput) -> Unit,
    onSetBlocking: (Boolean) -> Unit = {},
    onDodge: () -> Unit = {},
    onQuickHeal: () -> Unit = {},
    healItemCount: Int = 0,
    dodgeUnlocked: Boolean = true,
    modifier: Modifier = Modifier
) {
    val scale = (availableWidthDp.value / GameBalance.RING_REF_WIDTH_DP).coerceIn(0.60f, 0.91f)
    val unitDp = (GameBalance.RING_BASE_UNIT_DP * scale * 0.89f).dp
    val boxWidthDp = unitDp * 3.44f
    val boxHeightDp = unitDp * 2.46f

    val density = LocalDensity.current
    val unitPx = with(density) { unitDp.toPx() }
    val boxWPx = with(density) { boxWidthDp.toPx() }
    val boxHPx = with(density) { boxHeightDp.toPx() }

    val currentOnInput by rememberUpdatedState(onInput)
    val currentOnSetBlocking by rememberUpdatedState(onSetBlocking)
    val currentOnDodge by rememberUpdatedState(onDodge)
    val currentOnQuickHeal by rememberUpdatedState(onQuickHeal)
    val currentMagicLocked by rememberUpdatedState(magicProvider.isLocked)
    val currentDodgeUnlocked by rememberUpdatedState(dodgeUnlocked)

    val activePointers = remember { mutableStateMapOf<PointerId, ActivePointerPress>() }
    var punchDownTimeMs by remember { mutableLongStateOf(0L) }
    var punchChargeFrac by remember { mutableFloatStateOf(0f) }
    var lockShakeTrigger by remember { mutableIntStateOf(0) }
    val lockShake = remember { Animatable(0f) }

    LaunchedEffect(lockShakeTrigger) {
        if (lockShakeTrigger > 0) {
            for (v in listOf(-6f, 6f, -4f, 4f, -2f, 0f)) {
                lockShake.animateTo(v, tween(34))
            }
        }
    }

    LaunchedEffect(activePointers.size, punchDownTimeMs) {
        while (activePointers.isNotEmpty()) {
            val now = System.currentTimeMillis()
            punchChargeFrac = if (punchDownTimeMs > 0L) {
                ((now - punchDownTimeMs).toFloat() / GameBalance.PUNCH_CHARGE_HOLD_MS).coerceIn(0f, 1f)
            } else {
                0f
            }
            activePointers.values.forEach { press ->
                if (press.slot == RingSlot.GUARD && !press.guardHoldStarted &&
                    (now - press.downTimeMs) >= GameBalance.GUARD_PARRY_TAP_MS
                ) {
                    press.guardHoldStarted = true
                    currentOnSetBlocking(true)
                }
            }
            delay(20L)
        }
        punchChargeFrac = 0f
    }

    val badgePaint = remember {
        android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            isAntiAlias = true
            typeface = android.graphics.Typeface.MONOSPACE
            isFakeBoldText = true
            textAlign = android.graphics.Paint.Align.CENTER
            setShadowLayer(2.5f, 0f, 1f, android.graphics.Color.BLACK)
        }
    }

    val tinyLabelPaint = remember {
        android.graphics.Paint().apply {
            color = 0xFFE8ECF5.toInt()
            isAntiAlias = true
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            textAlign = android.graphics.Paint.Align.CENTER
            setShadowLayer(3f, 0f, 1.4f, android.graphics.Color.BLACK)
        }
    }

    val kanjiPaint = remember {
        android.graphics.Paint().apply {
            color = 0xFF0B0D12.toInt()
            isAntiAlias = true
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            textAlign = android.graphics.Paint.Align.CENTER
        }
    }

    fun mirrorX(rx: Float): Float = if (leftHanded) boxWPx - rx else rx

    // Gently compacted curved arcade fan anchored around bottom-right PUNCH disc
    val pAnchorX = boxWPx - unitPx * 0.66f
    val pAnchorY = boxHPx - unitPx * 0.61f

    val slotCenters = mapOf(
        RingSlot.PUNCH to Offset(mirrorX(pAnchorX), pAnchorY),
        RingSlot.DODGE to Offset(mirrorX(pAnchorX - unitPx * 1.01f), pAnchorY + unitPx * 0.12f),
        RingSlot.KICK to Offset(mirrorX(pAnchorX - unitPx * 0.78f), pAnchorY - unitPx * 0.67f),
        RingSlot.MAGIC to Offset(mirrorX(pAnchorX + unitPx * 0.07f), pAnchorY - unitPx * 1.03f),
        RingSlot.POTION to Offset(mirrorX(pAnchorX - unitPx * 0.65f), pAnchorY - unitPx * 1.40f),
        RingSlot.GUARD to Offset(mirrorX(pAnchorX - unitPx * 1.56f), pAnchorY - unitPx * 0.59f),
        RingSlot.PUSH to Offset(mirrorX(pAnchorX - unitPx * 1.83f), pAnchorY + unitPx * 0.12f)
    )

    val slotRadii = mapOf(
        RingSlot.PUNCH to unitPx * 0.54f,
        RingSlot.DODGE to unitPx * 0.35f,
        RingSlot.KICK to unitPx * 0.39f,
        RingSlot.MAGIC to unitPx * 0.42f,
        RingSlot.POTION to unitPx * 0.275f,
        RingSlot.GUARD to unitPx * 0.30f,
        RingSlot.PUSH to unitPx * 0.255f
    )

    fun hitTestSlot(pos: Offset): RingSlot? {
        var best: RingSlot? = null
        var bestNorm = Float.MAX_VALUE
        for (slot in RingSlot.entries) {
            if (slot == RingSlot.DODGE && !currentDodgeUnlocked) continue
            val c = slotCenters.getValue(slot)
            val r = slotRadii.getValue(slot) * GameBalance.RING_HIT_FORGIVENESS
            val d = hypot(pos.x - c.x, pos.y - c.y)
            if (d <= r) {
                val norm = d / r
                if (norm < bestNorm) {
                    bestNorm = norm
                    best = slot
                }
            }
        }
        return best
    }

    Box(
        modifier = modifier
            .size(width = boxWidthDp, height = boxHeightDp)
            .testTag("action_ring_overlay")
            .pointerInput(leftHanded, unitPx) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val now = System.currentTimeMillis()
                        for (change in event.changes) {
                            val pid = change.id
                            if (change.changedToDown()) {
                                val slot = hitTestSlot(change.position) ?: continue
                                change.consume()
                                activePointers[pid] = ActivePointerPress(slot, now)
                                when (slot) {
                                    RingSlot.PUNCH -> punchDownTimeMs = now
                                    RingSlot.DODGE -> currentOnDodge()
                                    RingSlot.KICK -> currentOnInput(PlayerCombatInput.KICK)
                                    RingSlot.PUSH -> currentOnInput(PlayerCombatInput.PUSH)
                                    RingSlot.POTION -> currentOnQuickHeal()
                                    RingSlot.MAGIC -> {
                                        if (currentMagicLocked) lockShakeTrigger++
                                        currentOnInput(PlayerCombatInput.MAGIC)
                                    }
                                    RingSlot.GUARD -> {
                                        // Resolved between PARRY tap (<200ms) and GUARD hold (>=200ms)
                                    }
                                }
                            } else if (change.changedToUpIgnoreConsumed()) {
                                val press = activePointers.remove(pid) ?: continue
                                change.consume()
                                val heldMs = now - press.downTimeMs
                                when (press.slot) {
                                    RingSlot.PUNCH -> {
                                        punchDownTimeMs = 0L
                                        punchChargeFrac = 0f
                                        if (heldMs >= GameBalance.PUNCH_CHARGE_HOLD_MS) {
                                            currentOnInput(PlayerCombatInput.PUNCH_CHARGED)
                                        } else {
                                            currentOnInput(PlayerCombatInput.PUNCH_TAP)
                                        }
                                    }
                                    RingSlot.GUARD -> {
                                        if (press.guardHoldStarted) {
                                            currentOnSetBlocking(false)
                                            currentOnInput(PlayerCombatInput.GUARD_HOLD_RELEASE)
                                        } else {
                                            currentOnInput(PlayerCombatInput.GUARD_TAP)
                                        }
                                    }
                                    else -> {}
                                }
                            }
                        }
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pressedSlots = activePointers.values.map { it.slot }.toSet()

            // 1. POTION — upper-inner translucent charcoal ring + white pixel flask + count badge + cooldown sweep
            val potCenter = slotCenters.getValue(RingSlot.POTION)
            val potR = slotRadii.getValue(RingSlot.POTION)
            val potPressed = RingSlot.POTION in pressedSlots
            val hasPotion = healItemCount > 0
            val potOnCd = hud.potionCooldownSec > 0.04f
            val potCdRatio = if (potOnCd && hud.potionCooldownMax > 0f) {
                (hud.potionCooldownSec / hud.potionCooldownMax).coerceIn(0f, 1f)
            } else 0f
            drawDarkArcadeDisc(
                center = potCenter,
                radius = potR,
                pressed = potPressed && !potOnCd,
                rimColor = when {
                    potOnCd -> Color(0xCC9AA3B5)
                    hasPotion -> InkWhite.copy(alpha = 0.88f)
                    else -> InkMuted.copy(alpha = 0.65f)
                },
                fillColor = if (potPressed && !potOnCd) InkCharcoalPressed else Color(0xA6242830),
                doubleRim = true
            )
            drawPotionFlaskGlyph(
                c = potCenter,
                s = potR * 0.56f,
                col = if (hasPotion && !potOnCd) InkWhite else InkMuted
            )
            if (potOnCd) {
                drawArc(
                    color = Color(0xBD090C12),
                    startAngle = -90f,
                    sweepAngle = 360f * potCdRatio,
                    useCenter = true,
                    topLeft = Offset(potCenter.x - potR * 0.90f, potCenter.y - potR * 0.90f),
                    size = Size(potR * 1.80f, potR * 1.80f)
                )
                badgePaint.textSize = (potR * 0.66f).coerceIn(11f, 22f)
                badgePaint.color = 0xFFFFE082.toInt()
                drawContext.canvas.nativeCanvas.drawText(
                    "${ceil(hud.potionCooldownSec).toInt()}s",
                    potCenter.x,
                    potCenter.y + badgePaint.textSize * 0.36f,
                    badgePaint
                )
            }
            // Small circular quantity badge overlapping top-right rim
            val bOffX = if (leftHanded) -potR * 0.72f else potR * 0.72f
            val badgeCenter = Offset(potCenter.x + bOffX, potCenter.y - potR * 0.68f)
            val badgeR = (potR * 0.39f).coerceAtLeast(10f)
            drawCircle(InkBlack, radius = badgeR + 1.8f, center = badgeCenter)
            drawCircle(if (hasPotion) Color(0xFF4C5361) else Color(0xFF2B2E36), radius = badgeR, center = badgeCenter)
            drawCircle(InkWhite.copy(alpha = if (hasPotion) 0.95f else 0.55f), radius = badgeR, center = badgeCenter, style = Stroke(width = 2.0f))
            badgePaint.textSize = (badgeR * 1.25f).coerceIn(11f, 22f)
            badgePaint.color = if (hasPotion) android.graphics.Color.WHITE else 0xFFA2A8B6.toInt()
            val countText = if (healItemCount > 99) "99" else healItemCount.toString()
            drawContext.canvas.nativeCanvas.drawText(
                countText,
                badgeCenter.x,
                badgeCenter.y + badgePaint.textSize * 0.36f,
                badgePaint
            )

            // 2. GUARD / PARRY — middle-left dark ring + crisp double white border + shield glyph + post-block cooldown
            val gCenter = slotCenters.getValue(RingSlot.GUARD)
            val gR = slotRadii.getValue(RingSlot.GUARD)
            val guardOnCd = hud.guardCooldownSec > 0.04f
            val guardCdRatio = if (guardOnCd && hud.guardCooldownMax > 0f) {
                (hud.guardCooldownSec / hud.guardCooldownMax).coerceIn(0f, 1f)
            } else 0f
            val guardHeld = !guardOnCd && (RingSlot.GUARD in pressedSlots || hud.isBlocking)
            val guardRim = when {
                guardOnCd -> Color(0xCC94A3B8)
                hud.riposteActive -> RetroPixelGold
                else -> InkWhite
            }
            drawDarkArcadeDisc(
                center = gCenter,
                radius = gR,
                pressed = guardHeld,
                rimColor = guardRim,
                fillColor = if (guardHeld) Color(0xE03A4458) else InkCharcoalFill,
                doubleRim = true
            )
            // Outer thin guard stability arc
            drawArc(
                color = when {
                    guardOnCd -> Color(0xFF60A5FA)
                    hud.riposteActive -> RetroPixelGold
                    hud.guardRatio < 0.25f -> CrimsonBlood
                    else -> InkWhite.copy(alpha = 0.85f)
                },
                startAngle = -90f,
                sweepAngle = 360f * hud.guardRatio.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(gCenter.x - gR - 3.5f, gCenter.y - gR - 3.5f),
                size = Size((gR + 3.5f) * 2f, (gR + 3.5f) * 2f),
                style = Stroke(width = 3.0f, cap = StrokeCap.Round)
            )
            drawMonochromeShieldGlyph(
                gCenter,
                gR * 0.48f,
                when {
                    guardOnCd -> InkMuted
                    hud.riposteActive -> RetroPixelGold
                    else -> InkWhite
                }
            )
            if (guardOnCd) {
                drawArc(
                    color = Color(0xBD090C12),
                    startAngle = -90f,
                    sweepAngle = 360f * guardCdRatio,
                    useCenter = true,
                    topLeft = Offset(gCenter.x - gR * 0.90f, gCenter.y - gR * 0.90f),
                    size = Size(gR * 1.80f, gR * 1.80f)
                )
                badgePaint.textSize = (gR * 0.54f).coerceIn(10f, 20f)
                badgePaint.color = 0xFF7BE3FF.toInt()
                val tenths = (ceil(hud.guardCooldownSec * 10f).toInt()).coerceAtLeast(1)
                val cdText = "${tenths / 10}.${tenths % 10}s"
                drawContext.canvas.nativeCanvas.drawText(
                    cdText,
                    gCenter.x,
                    gCenter.y + badgePaint.textSize * 0.36f,
                    badgePaint
                )
            }
            drawTinySubCaption(
                tinyLabelPaint,
                when {
                    guardOnCd -> "RECOVER"
                    hud.riposteActive -> "PARRY"
                    else -> "GUARD"
                },
                gCenter.x,
                gCenter.y + gR + 11f,
                gR * 0.34f,
                if (guardOnCd) 0xFF7BE3FF.toInt() else 0xFFE8ECF5.toInt()
            )

            // 3. PUSH / SHOVE — compact far-lower-left dark ring + palm wave glyph
            val shCenter = slotCenters.getValue(RingSlot.PUSH)
            val shR = slotRadii.getValue(RingSlot.PUSH)
            val pushPressed = RingSlot.PUSH in pressedSlots
            drawDarkArcadeDisc(
                center = shCenter,
                radius = shR,
                pressed = pushPressed,
                rimColor = if (hud.isGrabbed) RetroPixelGold else InkSilver,
                fillColor = if (pushPressed) InkCharcoalPressed else Color(0xB3191C24),
                doubleRim = true
            )
            drawMonochromePalmGlyph(shCenter, shR * 0.46f, if (hud.isGrabbed) RetroPixelGold else InkWhite)
            drawTinySubCaption(tinyLabelPaint, if (hud.isGrabbed) "BREAK" else "PUSH", shCenter.x, shCenter.y + shR + 10f, shR * 0.36f)

            // 4. DODGE — bottom-left of Primary, dark disc with double white ink ring + triple-arrow dash glyph
            if (dodgeUnlocked) {
                val dCenter = slotCenters.getValue(RingSlot.DODGE)
                val dR = slotRadii.getValue(RingSlot.DODGE)
                val dodgePressed = RingSlot.DODGE in pressedSlots
                drawDarkArcadeDisc(
                    center = dCenter,
                    radius = dR,
                    pressed = dodgePressed,
                    rimColor = InkWhite,
                    fillColor = if (dodgePressed) InkCharcoalPressed else InkCharcoalFill,
                    doubleRim = true,
                    thickOuterGray = true
                )
                drawTripleDashArrowGlyph(
                    c = dCenter,
                    s = dR * 0.56f,
                    col = InkWhite,
                    flipX = leftHanded
                )
            }

            // 5. KICK — upper-left arc, bright WHITE filled circle with thick BLACK double-ink border + brush glyph
            val kCenter = slotCenters.getValue(RingSlot.KICK)
            val kR = slotRadii.getValue(RingSlot.KICK)
            val kickPressed = RingSlot.KICK in pressedSlots
            drawWhiteInkDisc(
                center = kCenter,
                radius = kR,
                pressed = kickPressed,
                accentRim = InkWhite
            )
            drawBrushKickEmblem(kCenter, kR * 0.62f, kanjiPaint)

            // 6. MAGIC / SPECIAL — upper-right above Primary, bright WHITE filled circle + thick BLACK double-ink border
            val mBase = slotCenters.getValue(RingSlot.MAGIC)
            val mCenter = Offset(mBase.x + lockShake.value, mBase.y)
            val mR = slotRadii.getValue(RingSlot.MAGIC)
            val magicPressed = RingSlot.MAGIC in pressedSlots
            drawWhiteInkDisc(
                center = mCenter,
                radius = mR,
                pressed = magicPressed,
                accentRim = if (magicProvider.lowFlash) CrimsonBlood else InkWhite,
                faceColor = when {
                    magicProvider.isLocked -> Color(0xFFE1E4EC)
                    magicPressed -> InkWhitePressed
                    else -> InkWhite
                }
            )
            if (magicProvider.isLocked) {
                drawMonochromePadlockGlyph(mCenter, mR * 0.44f, InkBlack)
            } else {
                drawMartialStanceSilhouette(mCenter, mR * 0.66f, InkBlack)
            }
            if (!magicProvider.isLocked && magicProvider.cooldownRatio > 0f) {
                drawArc(
                    color = Color(0xA60B0D12),
                    startAngle = -90f,
                    sweepAngle = 360f * magicProvider.cooldownRatio.coerceIn(0f, 1f),
                    useCenter = true,
                    topLeft = Offset(mCenter.x - mR * 0.88f, mCenter.y - mR * 0.88f),
                    size = Size(mR * 1.76f, mR * 1.76f)
                )
            }
            // Right-edge compact dark pixel pill tag (echoing the "10+" badge in reference screenshot)
            val pillText = when {
                magicProvider.isLocked -> "LOCK"
                magicProvider.cooldownRatio > 0.02f -> "${(magicProvider.cooldownRatio * 10f).toInt() + 1}s"
                else -> "MP"
            }
            val pillW = (mR * 0.82f).coerceAtLeast(30f)
            val pillH = (mR * 0.44f).coerceAtLeast(16f)
            val pillCenterX = if (leftHanded) mCenter.x - mR * 0.90f else mCenter.x + mR * 0.90f
            val pillTopLeft = Offset(pillCenterX - pillW * 0.5f, mCenter.y - pillH * 0.5f)
            drawRoundRect(
                color = InkBlack,
                topLeft = pillTopLeft,
                size = Size(pillW, pillH),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawRoundRect(
                color = if (magicProvider.lowFlash) CrimsonBlood else InkWhite,
                topLeft = pillTopLeft,
                size = Size(pillW, pillH),
                cornerRadius = CornerRadius(4f, 4f),
                style = Stroke(width = 1.8f)
            )
            badgePaint.textSize = (pillH * 0.58f).coerceIn(9.5f, 16f)
            badgePaint.color = if (magicProvider.lowFlash) 0xFFFF9B9B.toInt() else android.graphics.Color.WHITE
            drawContext.canvas.nativeCanvas.drawText(
                pillText,
                pillCenterX,
                mCenter.y + badgePaint.textSize * 0.36f,
                badgePaint
            )

            // 7. PUNCH — dominant bottom-right anchor, dark concentric bezel disc + bright white 4-point starburst core
            val pCenter = slotCenters.getValue(RingSlot.PUNCH)
            val pR = slotRadii.getValue(RingSlot.PUNCH)
            val punchPressed = RingSlot.PUNCH in pressedSlots
            val coreColor = when {
                hud.staminaLowFlash -> Color(0xFFFF6B6B)
                hud.riposteActive -> Color(0xFFFFEA61)
                punchChargeFrac >= 0.96f -> Color(0xFFFF7A3D)
                punchPressed -> InkWhitePressed
                else -> InkWhite
            }
            val effPR = if (punchPressed) pR * 0.95f else pR
            // Drop shadow
            drawCircle(Color(0x88000000), radius = effPR + 3.5f, center = Offset(pCenter.x, pCenter.y + 3f))
            // Outer semi-transparent charcoal base
            drawCircle(Color(0xB8181B22), radius = effPR, center = pCenter)
            // Thick silver-gray outer bezel ring
            drawCircle(
                color = InkCharcoalBezel.copy(alpha = 0.72f),
                radius = effPR - 3.5f,
                center = pCenter,
                style = Stroke(width = 6.0f)
            )
            // Crisp dark ink outer hairline
            drawCircle(InkBlack, radius = effPR, center = pCenter, style = Stroke(width = 2.0f))
            // Thin inner concentric guide ring with 4 subtle diagonal notches
            drawCircle(
                color = Color(0x55FFFFFF),
                radius = effPR * 0.72f,
                center = pCenter,
                style = Stroke(width = 2.0f)
            )
            for (k in 0..3) {
                val deg = 45.0 + k * 90.0
                val rad = Math.toRadians(deg)
                val p1 = Offset(
                    pCenter.x + (cos(rad) * effPR * 0.78f).toFloat(),
                    pCenter.y + (sin(rad) * effPR * 0.78f).toFloat()
                )
                val p2 = Offset(
                    pCenter.x + (cos(rad) * effPR * 0.94f).toFloat(),
                    pCenter.y + (sin(rad) * effPR * 0.94f).toFloat()
                )
                drawLine(InkBlack.copy(alpha = 0.65f), p1, p2, strokeWidth = 3.2f)
            }

            // Thin outer stamina rim arc around PUNCH
            drawArc(
                color = Color(0x55000000),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(pCenter.x - effPR - 4.5f, pCenter.y - effPR - 4.5f),
                size = Size((effPR + 4.5f) * 2f, (effPR + 4.5f) * 2f),
                style = Stroke(width = 3.8f)
            )
            drawArc(
                color = when {
                    hud.staminaLowFlash || hud.staminaRatio < 0.2f -> CrimsonBlood
                    hud.riposteActive -> RetroPixelGold
                    else -> InkWhite.copy(alpha = 0.85f)
                },
                startAngle = -90f,
                sweepAngle = 360f * hud.staminaRatio.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(pCenter.x - effPR - 4.5f, pCenter.y - effPR - 4.5f),
                size = Size((effPR + 4.5f) * 2f, (effPR + 4.5f) * 2f),
                style = Stroke(width = 3.8f, cap = StrokeCap.Round)
            )

            // Haymaker hold charge ring
            if (punchChargeFrac > 0.08f) {
                val chargeCol = if (punchChargeFrac >= 0.96f) Color(0xFFFF5238) else Color(0xFFFFD84D)
                drawCircle(
                    color = chargeCol.copy(alpha = 0.20f + punchChargeFrac * 0.22f),
                    radius = effPR * (0.48f + punchChargeFrac * 0.42f),
                    center = pCenter
                )
                drawArc(
                    color = chargeCol,
                    startAngle = -90f,
                    sweepAngle = 360f * punchChargeFrac,
                    useCenter = false,
                    topLeft = Offset(pCenter.x - effPR * 0.82f, pCenter.y - effPR * 0.82f),
                    size = Size(effPR * 1.64f, effPR * 1.64f),
                    style = Stroke(width = 4.5f, cap = StrokeCap.Round)
                )
            }

            // Iconic white starburst / 4-point compass center core from reference screenshot
            drawStarburstPrimaryCore(pCenter, effPR * 0.56f, coreColor)

            // Dynamic situational micro-prompt inside/below Punch only when special state triggers
            val stateHint = when {
                hud.isGrabbed -> "MASH!"
                hud.riposteActive -> "RIPOSTE!"
                punchChargeFrac >= 0.96f -> "HEAVY!"
                else -> null
            }
            if (stateHint != null) {
                drawTinySubCaption(tinyLabelPaint, stateHint, pCenter.x, pCenter.y + effPR * 0.88f, effPR * 0.22f, 0xFFFFEA61.toInt())
            }
        }
    }
}

/**
 * Floating Combo Counter HUD rendered top-right whenever [hud.comboCount] >= 2.
 * Displays bouncing hit count, grade letter (D/C/B/A/S), active move label, and total combo damage.
 */
@Composable
fun ComboCounterHud(
    hud: HudUiState,
    modifier: Modifier = Modifier
) {
    val scaleAnim = remember { Animatable(1f) }
    LaunchedEffect(hud.comboCount) {
        if (hud.comboCount >= 2) {
            scaleAnim.snapTo(1.24f)
            scaleAnim.animateTo(1f, tween(170))
        }
    }

    AnimatedVisibility(visible = hud.comboCount >= 2, modifier = modifier) {
        val gradeCol = when (hud.comboGrade) {
            ComboGrade.S -> Color(0xFFFFD43B)
            ComboGrade.A -> Color(0xFFFF6B4A)
            ComboGrade.B -> SatellaViolet
            ComboGrade.C -> EmiliaIce
            ComboGrade.D -> Color(0xFFD0D8EE)
        }
        RetroPixelBox(
            modifier = Modifier
                .graphicsLayer {
                    scaleX = scaleAnim.value
                    scaleY = scaleAnim.value
                }
                .testTag("combo_counter_hud"),
            borderColor = gradeCol,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(gradeCol.copy(alpha = 0.22f), RoundedCornerShape(3.dp))
                        .border(2.dp, gradeCol, RoundedCornerShape(3.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = hud.comboGrade.label,
                        color = gradeCol,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${hud.comboCount} HITS",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = "${hud.comboDamage} DMG${if (hud.activeMoveLabel.isNotBlank()) " • ${hud.activeMoveLabel}" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = gradeCol
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawDarkArcadeDisc(
    center: Offset,
    radius: Float,
    pressed: Boolean,
    rimColor: Color,
    fillColor: Color,
    doubleRim: Boolean = true,
    thickOuterGray: Boolean = false
) {
    val r = if (pressed) radius * 0.93f else radius
    drawCircle(Color(0x80000000), radius = r + 2.5f, center = Offset(center.x, center.y + 2.5f))
    if (thickOuterGray) {
        drawCircle(InkCharcoalBezel.copy(alpha = 0.78f), radius = r, center = center)
        drawCircle(InkBlack, radius = r, center = center, style = Stroke(width = 2.0f))
        val inner = r * 0.83f
        drawCircle(fillColor, radius = inner, center = center)
        drawCircle(rimColor, radius = inner, center = center, style = Stroke(width = 3.0f))
        drawCircle(InkBlack, radius = inner - 2.6f, center = center, style = Stroke(width = 1.6f))
    } else {
        drawCircle(fillColor, radius = r, center = center)
        drawCircle(InkBlack, radius = r + 1.2f, center = center, style = Stroke(width = 2.2f))
        drawCircle(rimColor, radius = r, center = center, style = Stroke(width = if (pressed) 3.4f else 2.6f))
        if (doubleRim) {
            drawCircle(
                rimColor.copy(alpha = 0.42f),
                radius = r * 0.83f,
                center = center,
                style = Stroke(width = 1.6f)
            )
        }
    }
}

private fun DrawScope.drawWhiteInkDisc(
    center: Offset,
    radius: Float,
    pressed: Boolean,
    accentRim: Color,
    faceColor: Color = InkWhite
) {
    val r = if (pressed) radius * 0.93f else radius
    // Drop shadow
    drawCircle(Color(0x8C000000), radius = r + 3.2f, center = Offset(center.x, center.y + 3f))
    // Outer black ink halo
    drawCircle(InkBlack, radius = r + 1.6f, center = center)
    // Bright white outer border ring
    drawCircle(accentRim, radius = r, center = center)
    // Thick black inner ink ring
    drawCircle(InkBlack, radius = r * 0.89f, center = center)
    // Bright white main button face
    drawCircle(faceColor, radius = r * 0.81f, center = center)
    // Subtle inner ink ring accent
    drawCircle(
        color = Color(0x330B0D12),
        radius = r * 0.74f,
        center = center,
        style = Stroke(width = 1.5f)
    )
}

private fun DrawScope.drawStarburstPrimaryCore(c: Offset, r: Float, col: Color) {
    // 4 cardinal diamond-like spike flares extending outward from the ring
    val spikes = Path().apply {
        val inner = r * 0.56f
        val tip = r * 1.02f
        val halfW = r * 0.24f
        // North
        moveTo(c.x - halfW, c.y - inner)
        lineTo(c.x, c.y - tip)
        lineTo(c.x + halfW, c.y - inner)
        // East
        moveTo(c.x + inner, c.y - halfW)
        lineTo(c.x + tip, c.y)
        lineTo(c.x + inner, c.y + halfW)
        // South
        moveTo(c.x + halfW, c.y + inner)
        lineTo(c.x, c.y + tip)
        lineTo(c.x - halfW, c.y + inner)
        // West
        moveTo(c.x - inner, c.y + halfW)
        lineTo(c.x - tip, c.y)
        lineTo(c.x - inner, c.y - halfW)
    }
    drawPath(spikes, color = InkBlack, style = Stroke(width = 3.6f, join = StrokeJoin.Miter))
    drawPath(spikes, color = col)

    // Outer white ring connecting spikes
    drawCircle(InkBlack, radius = r * 0.74f, center = c, style = Stroke(width = 6.2f))
    drawCircle(col, radius = r * 0.74f, center = c, style = Stroke(width = 3.2f))

    // Solid dark gap then crisp white center sphere
    drawCircle(InkBlack, radius = r * 0.59f, center = c)
    drawCircle(col, radius = r * 0.50f, center = c)
}

private fun DrawScope.drawTripleDashArrowGlyph(c: Offset, s: Float, col: Color, flipX: Boolean) {
    val dir = if (flipX) -1f else 1f
    val rowOffsets = listOf(-s * 0.44f, 0f, s * 0.44f)
    val rowLens = listOf(0.56f, 0.76f, 0.56f)
    val barH = s * 0.24f

    for (i in 0..2) {
        val y = c.y + rowOffsets[i]
        val len = s * rowLens[i]
        val startX = c.x - dir * (s * 0.76f)
        val endX = startX + dir * len
        // Crisp horizontal bar shaft
        val left = minOf(startX, endX)
        drawRoundRect(
            color = col,
            topLeft = Offset(left, y - barH * 0.5f),
            size = Size(kotlin.math.abs(endX - startX), barH),
            cornerRadius = CornerRadius(1.5f, 1.5f)
        )
        // Arrowhead triangle at the end of each row (largest in middle)
        val headW = if (i == 1) s * 0.42f else s * 0.30f
        val headH = if (i == 1) s * 0.34f else s * 0.24f
        val tri = Path().apply {
            moveTo(endX - dir * 1f, y - headH)
            lineTo(endX + dir * headW, y)
            lineTo(endX - dir * 1f, y + headH)
            close()
        }
        drawPath(tri, color = col)
    }
}

private fun DrawScope.drawBrushKickEmblem(c: Offset, s: Float, paint: android.graphics.Paint) {
    // High-contrast brush kanji "蹴" / stylized wind-kick emblem "风" matching screenshot aesthetic
    paint.textSize = (s * 1.62f).coerceIn(20f, 64f)
    paint.color = 0xFF0B0D12.toInt()
    paint.style = android.graphics.Paint.Style.FILL_AND_STROKE
    paint.strokeWidth = (s * 0.08f).coerceAtLeast(1.6f)
    val fm = paint.fontMetrics
    val baseline = c.y - (fm.ascent + fm.descent) * 0.46f
    drawContext.canvas.nativeCanvas.drawText("风", c.x, baseline, paint)
    paint.style = android.graphics.Paint.Style.FILL
    // Subtle crisp diagonal pixel speed slash beneath
    drawLine(
        color = InkBlack,
        start = Offset(c.x - s * 0.55f, c.y + s * 0.62f),
        end = Offset(c.x + s * 0.55f, c.y + s * 0.50f),
        strokeWidth = 2.6f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawMartialStanceSilhouette(c: Offset, s: Float, col: Color) {
    // Bold monochrome martial-artist stance silhouette (echoing the screenshot's upper-right skill icon)
    // Radial action aura dashes behind the figure
    for (angleDeg in listOf(-145.0, -35.0, 155.0, 25.0)) {
        val a = Math.toRadians(angleDeg)
        val p1 = Offset(c.x + (cos(a) * s * 0.68f).toFloat(), c.y + (sin(a) * s * 0.68f).toFloat())
        val p2 = Offset(c.x + (cos(a) * s * 0.94f).toFloat(), c.y + (sin(a) * s * 0.94f).toFloat())
        drawLine(col.copy(alpha = 0.42f), p1, p2, strokeWidth = 2.6f, cap = StrokeCap.Round)
    }
    // Head + spiky Subaru hair tuft
    drawCircle(col, radius = s * 0.20f, center = Offset(c.x, c.y - s * 0.52f))
    val hair = Path().apply {
        moveTo(c.x - s * 0.20f, c.y - s * 0.58f)
        lineTo(c.x - s * 0.14f, c.y - s * 0.80f)
        lineTo(c.x - s * 0.02f, c.y - s * 0.68f)
        lineTo(c.x + s * 0.08f, c.y - s * 0.82f)
        lineTo(c.x + s * 0.21f, c.y - s * 0.56f)
        close()
    }
    drawPath(hair, color = col)
    // Flowing scarf / headband tail to the right
    drawLine(
        col,
        Offset(c.x + s * 0.14f, c.y - s * 0.44f),
        Offset(c.x + s * 0.44f, c.y - s * 0.34f),
        strokeWidth = s * 0.11f,
        cap = StrokeCap.Round
    )
    // Broad shoulders + raised guard arms forming a martial-arts diamond chest
    val torso = Path().apply {
        moveTo(c.x - s * 0.44f, c.y - s * 0.18f)
        lineTo(c.x - s * 0.24f, c.y - s * 0.32f)
        lineTo(c.x + s * 0.24f, c.y - s * 0.32f)
        lineTo(c.x + s * 0.44f, c.y - s * 0.18f)
        lineTo(c.x + s * 0.52f, c.y + s * 0.08f)
        lineTo(c.x + s * 0.28f, c.y + s * 0.16f)
        lineTo(c.x + s * 0.34f, c.y + s * 0.68f)
        lineTo(c.x + s * 0.12f, c.y + s * 0.68f)
        lineTo(c.x, c.y + s * 0.34f)
        lineTo(c.x - s * 0.12f, c.y + s * 0.68f)
        lineTo(c.x - s * 0.34f, c.y + s * 0.68f)
        lineTo(c.x - s * 0.28f, c.y + s * 0.16f)
        lineTo(c.x - s * 0.52f, c.y + s * 0.08f)
        close()
    }
    drawPath(torso, color = col)
    // Negative-space white fists raised near chest + tracksuit collar stripe
    drawCircle(InkWhite, radius = s * 0.09f, center = Offset(c.x - s * 0.11f, c.y - s * 0.14f))
    drawCircle(InkWhite, radius = s * 0.09f, center = Offset(c.x + s * 0.11f, c.y - s * 0.14f))
    drawLine(
        InkWhite,
        Offset(c.x - s * 0.18f, c.y + s * 0.14f),
        Offset(c.x + s * 0.18f, c.y + s * 0.14f),
        strokeWidth = 2.0f
    )
}

private fun DrawScope.drawPotionFlaskGlyph(c: Offset, s: Float, col: Color) {
    // Cork stopper
    drawRoundRect(
        color = col,
        topLeft = Offset(c.x - s * 0.22f, c.y - s * 0.78f),
        size = Size(s * 0.44f, s * 0.20f),
        cornerRadius = CornerRadius(1.5f, 1.5f)
    )
    // Bottle neck rim
    drawRoundRect(
        color = col,
        topLeft = Offset(c.x - s * 0.28f, c.y - s * 0.58f),
        size = Size(s * 0.56f, s * 0.14f),
        cornerRadius = CornerRadius(1.5f, 1.5f)
    )
    // Round-bottomed potion body outline
    val bodyCenter = Offset(c.x, c.y + s * 0.16f)
    val bodyR = s * 0.58f
    drawCircle(col, radius = bodyR, center = bodyCenter, style = Stroke(width = 2.8f))
    // Lower liquid fill crescent
    val liquid = Path().apply {
        addArc(
            oval = Rect(
                left = bodyCenter.x - bodyR * 0.74f,
                top = bodyCenter.y - bodyR * 0.74f,
                right = bodyCenter.x + bodyR * 0.74f,
                bottom = bodyCenter.y + bodyR * 0.74f
            ),
            startAngleDegrees = 10f,
            sweepAngleDegrees = 160f
        )
        close()
    }
    drawPath(liquid, color = col.copy(alpha = 0.85f))
    // Tiny sparkle dot inside flask
    drawCircle(col, radius = s * 0.11f, center = Offset(c.x - s * 0.16f, c.y - s * 0.02f))
}

private fun DrawScope.drawMonochromeShieldGlyph(c: Offset, s: Float, col: Color) {
    val p = Path().apply {
        moveTo(c.x, c.y - s * 0.78f)
        lineTo(c.x + s * 0.66f, c.y - s * 0.48f)
        lineTo(c.x + s * 0.52f, c.y + s * 0.22f)
        lineTo(c.x, c.y + s * 0.72f)
        lineTo(c.x - s * 0.52f, c.y + s * 0.22f)
        lineTo(c.x - s * 0.66f, c.y - s * 0.48f)
        close()
    }
    drawPath(p, color = col.copy(alpha = 0.22f))
    drawPath(p, color = col, style = Stroke(width = 3.2f, join = StrokeJoin.Miter))
    drawLine(col, Offset(c.x, c.y - s * 0.50f), Offset(c.x, c.y + s * 0.48f), strokeWidth = 2.4f)
    drawLine(col, Offset(c.x - s * 0.36f, c.y - s * 0.08f), Offset(c.x + s * 0.36f, c.y - s * 0.08f), strokeWidth = 2.2f)
}

private fun DrawScope.drawMonochromePalmGlyph(c: Offset, s: Float, col: Color) {
    drawRoundRect(
        color = col,
        topLeft = Offset(c.x - s * 0.56f, c.y - s * 0.42f),
        size = Size(s * 0.66f, s * 0.84f),
        cornerRadius = CornerRadius(3f, 3f)
    )
    for (i in 0..2) {
        val fy = c.y - s * 0.34f + i * (s * 0.34f)
        drawLine(col, Offset(c.x + s * 0.22f, fy), Offset(c.x + s * 0.68f, fy), strokeWidth = 2.8f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawMonochromePadlockGlyph(c: Offset, s: Float, col: Color) {
    drawArc(
        color = col,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(c.x - s * 0.42f, c.y - s * 0.84f),
        size = Size(s * 0.84f, s * 0.76f),
        style = Stroke(width = 4.2f)
    )
    drawRoundRect(
        color = col,
        topLeft = Offset(c.x - s * 0.58f, c.y - s * 0.34f),
        size = Size(s * 1.16f, s * 0.84f),
        cornerRadius = CornerRadius(4f, 4f)
    )
    drawCircle(InkWhite, radius = s * 0.16f, center = Offset(c.x, c.y + s * 0.02f))
    drawLine(InkWhite, Offset(c.x, c.y + s * 0.08f), Offset(c.x, c.y + s * 0.32f), strokeWidth = 3.0f, cap = StrokeCap.Round)
}

private fun DrawScope.drawTinySubCaption(
    paint: android.graphics.Paint,
    text: String,
    cx: Float,
    baselineY: Float,
    sizePx: Float,
    argb: Int = 0xFFE8ECF5.toInt()
) {
    paint.textSize = sizePx.coerceIn(10f, 18f)
    paint.color = argb
    drawContext.canvas.nativeCanvas.drawText(text, cx, baselineY, paint)
}
