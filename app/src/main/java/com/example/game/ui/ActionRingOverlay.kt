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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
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
import com.example.ui.theme.SubaruOrange
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Contract decoupling the Action Ring's South MAGIC slot from Skill Tree state. */
@Immutable
data class MagicButtonProvider(
    val isLocked: Boolean,
    val label: String,
    val cooldownRatio: Float,
    val lowFlash: Boolean
)

private enum class RingSlot { PUNCH, KICK, GUARD, PUSH, MAGIC }

private data class ActivePointerPress(
    val slot: RingSlot,
    val downTimeMs: Long,
    var guardHoldStarted: Boolean = false
)

/**
 * Multi-pointer Circular Action Ring (Phase 1):
 * - Center: **PUNCH** (1.00u) — tap for combo chain, hold >= 280ms for Charged Haymaker; stamina rim arc.
 * - North: **GUARD** (0.78u) — tap < 200ms for timed PARRY, hold for 70% mitigation guard; guard-meter arc.
 * - East (or West when mirrored): **KICK** (0.78u) — low sweep / launcher / air combo.
 * - West (or East when mirrored): **PUSH** (0.62u) — 2-tile shove, windup interrupt, wall-splat, grab break.
 * - South: **MAGIC** (0.62u) — padlock + shake animation in Arc 1 for Subaru until Spirit Contract.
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
    modifier: Modifier = Modifier
) {
    val scale = (availableWidthDp.value / GameBalance.RING_REF_WIDTH_DP).coerceIn(0.68f, 1.05f)
    val unitDp = (GameBalance.RING_BASE_UNIT_DP * scale).dp
    val ringBoxDp = unitDp * 3.15f
    val density = LocalDensity.current
    val unitPx = with(density) { unitDp.toPx() }
    val boxPx = with(density) { ringBoxDp.toPx() }

    val currentOnInput by rememberUpdatedState(onInput)
    val currentOnSetBlocking by rememberUpdatedState(onSetBlocking)
    val currentMagicLocked by rememberUpdatedState(magicProvider.isLocked)

    val activePointers = remember { mutableStateMapOf<PointerId, ActivePointerPress>() }
    var punchDownTimeMs by remember { mutableLongStateOf(0L) }
    var punchChargeFrac by remember { mutableFloatStateOf(0f) }
    var lockShakeTrigger by remember { mutableStateOf(0) }
    val lockShake = remember { Animatable(0f) }

    // Shake the locked MAGIC padlock when tapped
    LaunchedEffect(lockShakeTrigger) {
        if (lockShakeTrigger > 0) {
            for (v in listOf(-6f, 6f, -4f, 4f, -2f, 0f)) {
                lockShake.animateTo(v, tween(34))
            }
        }
    }

    // Drive punch charge ring growth and GUARD hold threshold while pointers remain held
    LaunchedEffect(activePointers.size, punchDownTimeMs) {
        while (activePointers.isNotEmpty()) {
            val now = System.currentTimeMillis()
            if (punchDownTimeMs > 0L) {
                punchChargeFrac = ((now - punchDownTimeMs).toFloat() / GameBalance.PUNCH_CHARGE_HOLD_MS).coerceIn(0f, 1f)
            } else {
                punchChargeFrac = 0f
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

    val labelPaint = remember {
        android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            isAntiAlias = true
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            textAlign = android.graphics.Paint.Align.CENTER
            setShadowLayer(3f, 0f, 1.5f, android.graphics.Color.BLACK)
        }
    }

    val center = Offset(boxPx / 2f, boxPx / 2f)
    val orbit = unitPx * GameBalance.RING_ORBIT_RADIUS_RATIO
    val eastSign = if (leftHanded) -1f else 1f

    val slotCenters = mapOf(
        RingSlot.PUNCH to center,
        RingSlot.GUARD to Offset(center.x, center.y - orbit * 0.90f),
        RingSlot.KICK to Offset(center.x + orbit * eastSign * 0.92f, center.y - orbit * 0.08f),
        RingSlot.PUSH to Offset(center.x - orbit * eastSign * 0.90f, center.y + orbit * 0.06f),
        RingSlot.MAGIC to Offset(center.x, center.y + orbit * 0.86f)
    )
    val slotRadii = mapOf(
        RingSlot.PUNCH to (unitPx * GameBalance.RING_PUNCH_RATIO * 0.5f),
        RingSlot.GUARD to (unitPx * GameBalance.RING_SATELLITE_MAJOR_RATIO * 0.5f),
        RingSlot.KICK to (unitPx * GameBalance.RING_SATELLITE_MAJOR_RATIO * 0.5f),
        RingSlot.PUSH to (unitPx * GameBalance.RING_SATELLITE_MINOR_RATIO * 0.5f),
        RingSlot.MAGIC to (unitPx * GameBalance.RING_SATELLITE_MINOR_RATIO * 0.5f)
    )

    fun hitTestSlot(pos: Offset): RingSlot? {
        var best: RingSlot? = null
        var bestNorm = Float.MAX_VALUE
        for (slot in RingSlot.entries) {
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
            .size(ringBoxDp)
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
                                    RingSlot.KICK -> currentOnInput(PlayerCombatInput.KICK)
                                    RingSlot.PUSH -> currentOnInput(PlayerCombatInput.PUSH)
                                    RingSlot.MAGIC -> {
                                        if (currentMagicLocked) lockShakeTrigger++
                                        currentOnInput(PlayerCombatInput.MAGIC)
                                    }
                                    RingSlot.GUARD -> {
                                        // Decided between PARRY tap (<200ms) and GUARD hold (>=200ms)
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

            // Subtle orbital ring guide connecting satellites
            drawCircle(
                color = Color(0x389BB8FF),
                radius = orbit * 0.88f,
                center = center,
                style = Stroke(width = 2.2f)
            )

            // 1. NORTH — GUARD / PARRY
            val gCenter = slotCenters.getValue(RingSlot.GUARD)
            val gR = slotRadii.getValue(RingSlot.GUARD)
            val guardHeld = RingSlot.GUARD in pressedSlots || hud.isBlocking
            drawRingButtonBase(
                center = gCenter,
                radius = gR,
                pressed = guardHeld,
                accent = if (hud.riposteActive) RetroPixelGold else EmiliaIce,
                fill = if (guardHeld) Color(0xE01F4D8F) else Color(0xCC0D1B44)
            )
            // Guard stability arc
            drawArc(
                color = if (hud.guardRatio < 0.25f) CrimsonBlood else EmiliaIce,
                startAngle = -90f,
                sweepAngle = 360f * hud.guardRatio.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(gCenter.x - gR - 4f, gCenter.y - gR - 4f),
                size = Size((gR + 4f) * 2f, (gR + 4f) * 2f),
                style = Stroke(width = 4.2f, cap = StrokeCap.Round)
            )
            drawShieldGlyph(gCenter, gR * 0.44f, if (hud.riposteActive) RetroPixelGold else EmiliaIce)
            drawSlotCaption(labelPaint, "GUARD", gCenter.x, gCenter.y + gR * 0.66f, gR * 0.30f)

            // 2. EAST — KICK
            val kCenter = slotCenters.getValue(RingSlot.KICK)
            val kR = slotRadii.getValue(RingSlot.KICK)
            val kickPressed = RingSlot.KICK in pressedSlots
            drawRingButtonBase(
                center = kCenter,
                radius = kR,
                pressed = kickPressed,
                accent = SubaruOrange,
                fill = if (kickPressed) Color(0xE06E3818) else Color(0xCC181B3E)
            )
            drawBootGlyph(kCenter, kR * 0.44f, SubaruOrange)
            drawSlotCaption(labelPaint, "KICK", kCenter.x, kCenter.y + kR * 0.66f, kR * 0.30f)

            // 3. WEST — PUSH
            val shCenter = slotCenters.getValue(RingSlot.PUSH)
            val shR = slotRadii.getValue(RingSlot.PUSH)
            val pushPressed = RingSlot.PUSH in pressedSlots
            drawRingButtonBase(
                center = shCenter,
                radius = shR,
                pressed = pushPressed,
                accent = EmeraldCrest,
                fill = if (pushPressed) Color(0xE0165E46) else Color(0xCC0F1D3A)
            )
            drawPalmGlyph(shCenter, shR * 0.42f, EmeraldCrest)
            drawSlotCaption(labelPaint, "PUSH", shCenter.x, shCenter.y + shR * 0.68f, shR * 0.32f)

            // 4. SOUTH — MAGIC (with Arc 1 padlock + shake)
            val mBase = slotCenters.getValue(RingSlot.MAGIC)
            val mCenter = Offset(mBase.x + lockShake.value, mBase.y)
            val mR = slotRadii.getValue(RingSlot.MAGIC)
            val magicAccent = when {
                magicProvider.lowFlash -> CrimsonBlood
                magicProvider.isLocked -> Color(0xFF777E96)
                magicProvider.cooldownRatio > 0f -> Color(0xFF6C5B8E)
                else -> SatellaViolet
            }
            drawRingButtonBase(
                center = mCenter,
                radius = mR,
                pressed = RingSlot.MAGIC in pressedSlots,
                accent = magicAccent,
                fill = if (magicProvider.isLocked) Color(0xBF141726) else Color(0xCC211245)
            )
            if (!magicProvider.isLocked && magicProvider.cooldownRatio > 0f) {
                drawArc(
                    color = Color(0xAA06060F),
                    startAngle = -90f,
                    sweepAngle = 360f * magicProvider.cooldownRatio,
                    useCenter = true,
                    topLeft = Offset(mCenter.x - mR, mCenter.y - mR),
                    size = Size(mR * 2f, mR * 2f)
                )
            }
            if (magicProvider.isLocked) {
                drawPadlockGlyph(mCenter, mR * 0.40f, Color(0xFFB5BCD4))
                drawSlotCaption(labelPaint, "ARC 2", mCenter.x, mCenter.y + mR * 0.68f, mR * 0.29f, 0xFFB5BCD4.toInt())
            } else {
                drawStarGlyph(mCenter, mR * 0.42f, Color(0xFFE0B8FF))
                drawSlotCaption(labelPaint, magicProvider.label.take(6), mCenter.x, mCenter.y + mR * 0.68f, mR * 0.28f)
            }

            // 5. CENTER — PUNCH (largest, dominant primary button)
            val pCenter = slotCenters.getValue(RingSlot.PUNCH)
            val pR = slotRadii.getValue(RingSlot.PUNCH)
            val punchPressed = RingSlot.PUNCH in pressedSlots
            val punchAccent = when {
                hud.staminaLowFlash -> CrimsonBlood
                hud.riposteActive -> Color(0xFFFFF066)
                punchChargeFrac >= 0.98f -> Color(0xFFFF5A36)
                else -> RetroPixelGold
            }
            drawRingButtonBase(
                center = pCenter,
                radius = pR,
                pressed = punchPressed,
                accent = punchAccent,
                fill = when {
                    hud.riposteActive -> Color(0xE65C3B0C)
                    punchPressed -> Color(0xE63D2A14)
                    else -> Color(0xE0132252)
                }
            )
            // Outer stamina rim arc around PUNCH
            drawArc(
                color = Color(0x44000000),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(pCenter.x - pR - 5f, pCenter.y - pR - 5f),
                size = Size((pR + 5f) * 2f, (pR + 5f) * 2f),
                style = Stroke(width = 5.5f)
            )
            drawArc(
                color = if (hud.staminaLowFlash || hud.staminaRatio < 0.2f) CrimsonBlood else EmeraldCrest,
                startAngle = -90f,
                sweepAngle = 360f * hud.staminaRatio.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(pCenter.x - pR - 5f, pCenter.y - pR - 5f),
                size = Size((pR + 5f) * 2f, (pR + 5f) * 2f),
                style = Stroke(width = 5.5f, cap = StrokeCap.Round)
            )
            // Growing charge ring when holding PUNCH
            if (punchChargeFrac > 0.08f) {
                val chargeCol = if (punchChargeFrac >= 0.98f) Color(0xFFFF4D38) else Color(0xFFFFD43B)
                drawCircle(
                    color = chargeCol.copy(alpha = 0.24f + punchChargeFrac * 0.22f),
                    radius = pR * (0.45f + punchChargeFrac * 0.50f),
                    center = pCenter
                )
                drawArc(
                    color = chargeCol,
                    startAngle = -90f,
                    sweepAngle = 360f * punchChargeFrac,
                    useCenter = false,
                    topLeft = Offset(pCenter.x - pR * 0.86f, pCenter.y - pR * 0.86f),
                    size = Size(pR * 1.72f, pR * 1.72f),
                    style = Stroke(width = 4.5f, cap = StrokeCap.Round)
                )
            }
            drawFistGlyph(pCenter, pR * 0.44f, punchAccent)
            val pLabel = when {
                hud.isGrabbed -> "MASH!"
                hud.riposteActive -> "RIPOSTE!"
                punchChargeFrac >= 0.98f -> "HEAVY!"
                else -> "PUNCH"
            }
            drawSlotCaption(labelPaint, pLabel, pCenter.x, pCenter.y + pR * 0.66f, pR * 0.26f)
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

private fun DrawScope.drawRingButtonBase(
    center: Offset,
    radius: Float,
    pressed: Boolean,
    accent: Color,
    fill: Color
) {
    val r = if (pressed) radius * 0.93f else radius
    drawCircle(Color(0x6602040D), radius = r + 3f, center = Offset(center.x, center.y + 3f))
    drawCircle(fill, radius = r, center = center)
    drawCircle(
        color = Color.White.copy(alpha = if (pressed) 0.14f else 0.08f),
        radius = r * 0.78f,
        center = Offset(center.x, center.y - r * 0.14f)
    )
    drawCircle(accent, radius = r, center = center, style = Stroke(width = if (pressed) 4.0f else 2.8f))
}

private fun DrawScope.drawSlotCaption(
    paint: android.graphics.Paint,
    text: String,
    cx: Float,
    baselineY: Float,
    sizePx: Float,
    argb: Int = android.graphics.Color.WHITE
) {
    paint.textSize = sizePx.coerceIn(13f, 28f)
    paint.color = argb
    drawContext.canvas.nativeCanvas.drawText(text, cx, baselineY, paint)
}

private fun DrawScope.drawFistGlyph(c: Offset, s: Float, col: Color) {
    val topY = c.y - s * 0.62f
    // Four pixel knuckles + chunky fist block
    val kw = s * 0.36f
    for (i in 0..3) {
        drawRoundRect(
            color = col,
            topLeft = Offset(c.x - s * 0.78f + i * kw, topY),
            size = Size(kw - 2f, s * 0.48f),
            cornerRadius = CornerRadius(2f, 2f)
        )
    }
    drawRoundRect(
        color = col,
        topLeft = Offset(c.x - s * 0.78f, topY + s * 0.38f),
        size = Size(s * 1.44f, s * 0.62f),
        cornerRadius = CornerRadius(3f, 3f)
    )
    // Thumb tuck
    drawRoundRect(
        color = Color(0xFF0A1026),
        topLeft = Offset(c.x - s * 0.45f, topY + s * 0.48f),
        size = Size(s * 0.68f, s * 0.18f),
        cornerRadius = CornerRadius(1f, 1f)
    )
}

private fun DrawScope.drawBootGlyph(c: Offset, s: Float, col: Color) {
    val p = Path().apply {
        moveTo(c.x - s * 0.45f, c.y - s * 0.65f)
        lineTo(c.x + s * 0.10f, c.y - s * 0.65f)
        lineTo(c.x + s * 0.12f, c.y - s * 0.04f)
        lineTo(c.x + s * 0.78f, c.y + s * 0.04f)
        lineTo(c.x + s * 0.78f, c.y + s * 0.40f)
        lineTo(c.x - s * 0.48f, c.y + s * 0.40f)
        close()
    }
    drawPath(p, color = col)
    drawLine(Color.White.copy(alpha = 0.75f), Offset(c.x - s * 0.48f, c.y + s * 0.38f), Offset(c.x + s * 0.78f, c.y + s * 0.38f), strokeWidth = 2.4f)
}

private fun DrawScope.drawShieldGlyph(c: Offset, s: Float, col: Color) {
    val p = Path().apply {
        moveTo(c.x, c.y - s * 0.72f)
        lineTo(c.x + s * 0.62f, c.y - s * 0.44f)
        lineTo(c.x + s * 0.48f, c.y + s * 0.18f)
        lineTo(c.x, c.y + s * 0.56f)
        lineTo(c.x - s * 0.48f, c.y + s * 0.18f)
        lineTo(c.x - s * 0.62f, c.y - s * 0.44f)
        close()
    }
    drawPath(p, color = col.copy(alpha = 0.30f))
    drawPath(p, color = col, style = Stroke(width = 3.2f))
    drawLine(col, Offset(c.x, c.y - s * 0.46f), Offset(c.x, c.y + s * 0.32f), strokeWidth = 2.4f)
}

private fun DrawScope.drawPalmGlyph(c: Offset, s: Float, col: Color) {
    // Open shove palm + two speed chevrons
    drawRoundRect(
        color = col,
        topLeft = Offset(c.x - s * 0.48f, c.y - s * 0.36f),
        size = Size(s * 0.64f, s * 0.72f),
        cornerRadius = CornerRadius(3f, 3f)
    )
    for (i in 0..2) {
        val fy = c.y - s * 0.34f + i * (s * 0.24f)
        drawLine(col, Offset(c.x + s * 0.26f, fy), Offset(c.x + s * 0.68f, fy), strokeWidth = 2.6f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawStarGlyph(c: Offset, s: Float, col: Color) {
    val p = Path()
    for (i in 0 until 8) {
        val r = if (i % 2 == 0) s * 0.68f else s * 0.26f
        val a = -Math.PI / 2.0 + i * (Math.PI / 4.0)
        val px = c.x + (cos(a) * r).toFloat()
        val py = c.y - s * 0.12f + (sin(a) * r).toFloat()
        if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
    }
    p.close()
    drawPath(p, color = col)
}

private fun DrawScope.drawPadlockGlyph(c: Offset, s: Float, col: Color) {
    // Shackle arch
    drawArc(
        color = col,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(c.x - s * 0.36f, c.y - s * 0.74f),
        size = Size(s * 0.72f, s * 0.64f),
        style = Stroke(width = 3.2f)
    )
    // Lock body
    drawRoundRect(
        color = col,
        topLeft = Offset(c.x - s * 0.52f, c.y - s * 0.32f),
        size = Size(s * 1.04f, s * 0.72f),
        cornerRadius = CornerRadius(3f, 3f)
    )
    drawCircle(Color(0xFF141726), radius = s * 0.14f, center = Offset(c.x, c.y + s * 0.02f))
}
