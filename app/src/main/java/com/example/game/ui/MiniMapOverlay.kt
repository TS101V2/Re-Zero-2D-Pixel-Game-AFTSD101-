package com.example.game.ui

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.engine.GameEngine
import com.example.game.graphics.GameMapData
import com.example.game.graphics.RoyalCityBuilder
import com.example.game.graphics.WorldMaps
import com.example.game.model.Direction8
import com.example.game.model.HudUiState
import com.example.game.model.MapId
import com.example.game.model.NpcId
import com.example.game.model.PropType
import com.example.game.model.WorldProp
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private val MapBg = Color(0xD90A1432)
private val MapHeaderBg = Color(0xEB0E1E4A)
private val MapGold = Color(0xFFF4D06F)
private val MapGoldDim = Color(0xFF9E823C)
private val MapCyan = Color(0xFF66E2FF)
private val MapEnemy = Color(0xFFFF4260)

/**
 * Compact, zoom-tracking pixel-art radar Mini-Map HUD anchored in the top-right corner.
 * Displays color-coded medieval rooftops, canals, bridges, shops, portals, chests, NPCs,
 * enemies, live player facing arrow, and pulsing golden quest objective (with edge arrow
 * beacon whenever the objective lies beyond the radar window).
 */
@Composable
fun MiniMapWidget(
    engine: GameEngine,
    hud: HudUiState,
    onExpandClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val map = remember(hud.mapId) { WorldMaps.getMap(hud.mapId) }
    val terrainBitmap = remember(hud.mapId) {
        val mapProps = engine.props.filter { it.mapId == hud.mapId }
        buildMiniMapBitmap(map, mapProps)
    }

    val pulse by rememberInfiniteTransition(label = "minimap_pulse").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 950),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val playerX = hud.playerWorldX
    val playerY = hud.playerWorldY
    val playerFacing = engine.player.facing
    val districtLabel = if (hud.mapId == MapId.ROYAL_PLAZA) {
        RoyalCityBuilder.districtNameAt(playerX, playerY)
    } else {
        hud.mapDisplayName.uppercase()
    }

    val shape = RoundedCornerShape(4.dp)
    Column(
        modifier = modifier
            .width(154.dp)
            .clip(shape)
            .background(MapBg)
            .border(2.dp, MapGold, shape)
            .border(3.dp, Color(0xFF060B1E), shape)
            .testTag("minimap_widget")
            .semantics { contentDescription = "Mini-map showing $districtLabel. Tap to expand full map." }
            .clickable(role = Role.Button, onClick = onExpandClick)
    ) {
        // District title strip + expand icon
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MapHeaderBg)
                .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = districtLabel,
                color = MapGold,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(3.dp))
            Icon(
                imageVector = Icons.Default.OpenInFull,
                contentDescription = "Expand mini-map",
                tint = MapGold,
                modifier = Modifier.size(10.dp)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(MapGoldDim)
        )

        // Radar Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(94.dp)
                .background(Color(0xFF070C1D))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cw = size.width
                val ch = size.height
                val isLargeCity = map.width > 48 || map.height > 36

                // Compute source tile viewport (zoomed radar on huge Royal City; full fit on smaller maps)
                val winTilesW: Float
                val winTilesH: Float
                val srcTileX: Float
                val srcTileY: Float
                if (isLargeCity) {
                    winTilesW = 46f
                    winTilesH = (winTilesW * (ch / cw.coerceAtLeast(1f))).coerceAtMost(map.height.toFloat())
                    val pTx = playerX / map.tileSize
                    val pTy = playerY / map.tileSize
                    srcTileX = (pTx - winTilesW / 2f).coerceIn(0f, (map.width - winTilesW).coerceAtLeast(0f))
                    srcTileY = (pTy - winTilesH / 2f).coerceIn(0f, (map.height - winTilesH).coerceAtLeast(0f))
                } else {
                    winTilesW = map.width.toFloat()
                    winTilesH = map.height.toFloat()
                    srcTileX = 0f
                    srcTileY = 0f
                }

                // Aspect-preserving destination rect inside radar canvas
                val dstLeft: Float
                val dstTop: Float
                val dstW: Float
                val dstH: Float
                if (isLargeCity) {
                    dstLeft = 0f; dstTop = 0f; dstW = cw; dstH = ch
                } else {
                    val mapAspect = winTilesW / winTilesH.coerceAtLeast(1f)
                    val boxAspect = cw / ch.coerceAtLeast(1f)
                    if (mapAspect > boxAspect) {
                        dstW = cw
                        dstH = cw / mapAspect
                        dstLeft = 0f
                        dstTop = (ch - dstH) / 2f
                    } else {
                        dstH = ch
                        dstW = ch * mapAspect
                        dstLeft = (cw - dstW) / 2f
                        dstTop = 0f
                    }
                }

                val pxPerTile = 2
                drawImage(
                    image = terrainBitmap,
                    srcOffset = IntOffset(
                        (srcTileX * pxPerTile).roundToInt().coerceIn(0, terrainBitmap.width - 1),
                        (srcTileY * pxPerTile).roundToInt().coerceIn(0, terrainBitmap.height - 1)
                    ),
                    srcSize = IntSize(
                        (winTilesW * pxPerTile).roundToInt().coerceIn(1, terrainBitmap.width - (srcTileX * pxPerTile).roundToInt().coerceAtLeast(0)),
                        (winTilesH * pxPerTile).roundToInt().coerceIn(1, terrainBitmap.height - (srcTileY * pxPerTile).roundToInt().coerceAtLeast(0))
                    ),
                    dstOffset = IntOffset(dstLeft.roundToInt(), dstTop.roundToInt()),
                    dstSize = IntSize(dstW.roundToInt().coerceAtLeast(1), dstH.roundToInt().coerceAtLeast(1)),
                    filterQuality = FilterQuality.None
                )

                fun worldToScreen(wx: Float, wy: Float): Offset {
                    val tx = wx / map.tileSize
                    val ty = wy / map.tileSize
                    val sx = dstLeft + ((tx - srcTileX) / winTilesW) * dstW
                    val sy = dstTop + ((ty - srcTileY) / winTilesH) * dstH
                    return Offset(sx, sy)
                }

                fun inView(pt: Offset): Boolean =
                    pt.x in (dstLeft - 2f)..(dstLeft + dstW + 2f) &&
                        pt.y in (dstTop - 2f)..(dstTop + dstH + 2f)

                drawMapMarkers(
                    engine = engine,
                    hud = hud,
                    worldToScreen = ::worldToScreen,
                    inView = ::inView,
                    boundsLeft = dstLeft,
                    boundsTop = dstTop,
                    boundsW = dstW,
                    boundsH = dstH,
                    playerPos = worldToScreen(playerX, playerY),
                    playerFacing = playerFacing,
                    pulse = pulse,
                    expanded = false
                )

                // Subtle N compass pip top-left corner inside radar
                drawRect(
                    color = Color(0x99060B1E),
                    topLeft = Offset(3f, 3f),
                    size = Size(13f, 12f)
                )
            }
            Text(
                text = "N",
                color = Color(0xFFEAEFFF),
                fontSize = 7.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 5.dp, top = 1.dp)
            )
            // Objective distance micro-chip at bottom-left when waypoint is active on this map
            if (hud.waypointMapId == hud.mapId && hud.waypointLabel.isNotBlank()) {
                val distM = (hypot(hud.waypointX - playerX, hud.waypointY - playerY) / 16f)
                    .roundToInt().coerceAtLeast(1)
                Text(
                    text = "★ ${distM}m",
                    color = MapGold,
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .background(Color(0xB8070D22), RoundedCornerShape(topEnd = 3.dp))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        }
    }
}

/**
 * Full-city tactical map modal opened by tapping the compact Mini-Map HUD.
 * Shows the entire map with labeled city districts, all 10 specialty market stalls,
 * portals, chests, live player facing arrow, quest route line, and legend.
 */
@Composable
fun ExpandedMiniMapModal(
    engine: GameEngine,
    hud: HudUiState,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val map = remember(hud.mapId) { WorldMaps.getMap(hud.mapId) }
    val terrainBitmap = remember(hud.mapId) {
        val mapProps = engine.props.filter { it.mapId == hud.mapId }
        buildMiniMapBitmap(map, mapProps)
    }

    val pulse by rememberInfiniteTransition(label = "fullmap_pulse").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val labelPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setShadowLayer(4f, 0f, 1.5f, android.graphics.Color.BLACK)
        }
    }

    val playerX = hud.playerWorldX
    val playerY = hud.playerWorldY
    val districtLabel = if (hud.mapId == MapId.ROYAL_PLAZA) {
        "LUGUNICA ROYAL CITY — ${RoyalCityBuilder.districtNameAt(playerX, playerY)}"
    } else {
        hud.mapDisplayName.uppercase()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xC8050814))
            .clickable(onClick = onDismiss)
            .padding(16.dp)
            .testTag("minimap_expanded_overlay"),
        contentAlignment = Alignment.Center
    ) {
        val panelShape = RoundedCornerShape(6.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .clip(panelShape)
                .background(Color(0xF50B1636))
                .border(2.5.dp, MapGold, panelShape)
                .clickable(enabled = false, onClick = {}) // consume inner taps
                .padding(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = districtLabel,
                        color = MapGold,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (hud.activeQuestObjective.isNotBlank()) {
                        Text(
                            text = "★ ${hud.activeQuestObjective}",
                            color = Color(0xFFFFEBA8),
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("minimap_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close city map",
                        tint = MapGold
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            // Full Map Tactical Canvas
            val mapRatio = (map.width.toFloat() / map.height.coerceAtLeast(1).toFloat()).coerceIn(0.9f, 2.0f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .aspectRatio(mapRatio)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF060B1C))
                    .border(1.5.dp, MapGoldDim, RoundedCornerShape(4.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cw = size.width
                    val ch = size.height
                    drawImage(
                        image = terrainBitmap,
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(cw.roundToInt().coerceAtLeast(1), ch.roundToInt().coerceAtLeast(1)),
                        filterQuality = FilterQuality.None
                    )

                    fun worldToScreen(wx: Float, wy: Float): Offset = Offset(
                        (wx / map.worldWidth) * cw,
                        (wy / map.worldHeight) * ch
                    )

                    // Subtle grid lines on expanded city map
                    if (map.id == MapId.ROYAL_PLAZA) {
                        for (gx in 1..5) {
                            val x = cw * gx / 6f
                            drawLine(Color(0x18FFFFFF), Offset(x, 0f), Offset(x, ch), strokeWidth = 1f)
                        }
                        for (gy in 1..3) {
                            val y = ch * gy / 4f
                            drawLine(Color(0x18FFFFFF), Offset(0f, y), Offset(cw, y), strokeWidth = 1f)
                        }
                    }

                    val playerPt = worldToScreen(playerX, playerY)
                    drawMapMarkers(
                        engine = engine,
                        hud = hud,
                        worldToScreen = ::worldToScreen,
                        inView = { true },
                        boundsLeft = 0f,
                        boundsTop = 0f,
                        boundsW = cw,
                        boundsH = ch,
                        playerPos = playerPt,
                        playerFacing = engine.player.facing,
                        pulse = pulse,
                        expanded = true
                    )

                    // District & Gate labels directly overlaid on Royal Capital City
                    if (map.id == MapId.ROYAL_PLAZA) {
                        val nc = drawContext.canvas.nativeCanvas
                        labelPaint.textSize = (cw * 0.019f).coerceIn(13f, 22f)
                        labelPaint.color = android.graphics.Color.argb(230, 255, 240, 186)
                        for (d in RoyalCityBuilder.districtLabels) {
                            val dx = (d.tileX.toFloat() / map.width) * cw
                            val dy = (d.tileY.toFloat() / map.height) * ch
                            nc.drawText(d.shortName, dx, dy, labelPaint)
                        }
                        labelPaint.textSize = (cw * 0.015f).coerceIn(11f, 17f)
                        labelPaint.color = android.graphics.Color.argb(240, 140, 228, 255)
                        nc.drawText("← ALLEY", cw * 0.065f, ch * 0.50f, labelPaint)
                        nc.drawText("FOREST →", cw * 0.93f, ch * 0.50f, labelPaint)
                        nc.drawText("INN", (RoyalCityBuilder.INN_DOOR_X / map.worldWidth) * cw, (RoyalCityBuilder.INN_DOOR_Y / map.worldHeight) * ch - 10f, labelPaint)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Legend strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0x99060C20), RoundedCornerShape(4.dp))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendChip(Color.White, "YOU")
                LegendChip(MapGold, "QUEST")
                LegendChip(Color(0xFFFF6B6B), "SHOP")
                LegendChip(Color(0xFF58A6FF), "GATE")
                LegendChip(Color(0xFFF5B82E), "CHEST")
                LegendChip(Color(0xFFD8B8FF), "NPC")
                LegendChip(MapEnemy, "FOE")
                LegendChip(MapCyan, "SAVE")
            }
        }
    }
}

@Composable
private fun LegendChip(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .background(color, CircleShape)
                .border(0.8.dp, Color.Black, CircleShape)
        )
        Spacer(Modifier.width(3.dp))
        Text(
            text = label,
            color = Color(0xFFDDE4F8),
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}

private fun DrawScope.drawMapMarkers(
    engine: GameEngine,
    hud: HudUiState,
    worldToScreen: (Float, Float) -> Offset,
    inView: (Offset) -> Boolean,
    boundsLeft: Float,
    boundsTop: Float,
    boundsW: Float,
    boundsH: Float,
    playerPos: Offset,
    playerFacing: Direction8,
    pulse: Float,
    expanded: Boolean
) {
    val s = if (expanded) 1.55f else 1f
    val props = engine.props

    // 1. Dashed golden guide line to active quest objective on this map
    val hasWaypoint = hud.waypointMapId == hud.mapId && hud.waypointLabel.isNotBlank()
    val wpScreen = if (hasWaypoint) worldToScreen(hud.waypointX, hud.waypointY) else Offset.Zero
    if (hasWaypoint) {
        val clampedEnd = Offset(
            wpScreen.x.coerceIn(boundsLeft + 4f, boundsLeft + boundsW - 4f),
            wpScreen.y.coerceIn(boundsTop + 4f, boundsTop + boundsH - 4f)
        )
        drawLine(
            color = MapGold.copy(alpha = if (expanded) 0.58f else 0.42f),
            start = playerPos,
            end = clampedEnd,
            strokeWidth = if (expanded) 2.0f else 1.1f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f * s, 5f * s), 0f)
        )
    }

    // 2. Props: unopened chests, market stalls, save crystals, portals
    for (p in props) {
        if (p.mapId != hud.mapId) continue
        val pt = worldToScreen(p.x, p.y)
        if (!inView(pt)) continue
        when {
            p.type == PropType.DOOR_PORTAL -> {
                val r = 3.2f * s
                drawDiamond(pt, r + 1f, Color(0xFF060B1E))
                drawDiamond(pt, r, Color(0xFF58A6FF))
                drawCircle(Color.White, radius = r * 0.35f, center = pt)
            }
            p.type == PropType.SAVE_CRYSTAL -> {
                val r = 3.2f * s
                drawDiamond(pt, r + 0.8f, Color.Black)
                drawDiamond(pt, r, MapCyan)
            }
            p.type == PropType.CHEST && !p.opened -> {
                val r = 2.5f * s
                drawDiamond(pt, r + 0.8f, Color(0xFF2B1800))
                drawDiamond(pt, r, Color(0xFFFFCA45))
            }
            p.shopId != null -> {
                val shopCol = when (p.shopId) {
                    "bazaar_apothecary" -> Color(0xFF3FE0E8)
                    "plaza_caravan" -> Color(0xFFFF5252)
                    "plaza_armory" -> Color(0xFF9EBEE6)
                    "plaza_bakery", "kadomon_stand" -> Color(0xFFFFBE3D)
                    "plaza_curio" -> Color(0xFFC27DFF)
                    "plaza_florist", "plaza_tea" -> Color(0xFF52E08E)
                    "plaza_tailor" -> Color(0xFF7CA6FF)
                    "plaza_provisions" -> Color(0xFF66D1E8)
                    else -> Color(0xFFFF8A5B)
                }
                val hs = 2.6f * s
                drawRect(Color.Black, Offset(pt.x - hs - 0.8f, pt.y - hs - 0.8f), Size((hs + 0.8f) * 2, (hs + 0.8f) * 2))
                drawRect(shopCol, Offset(pt.x - hs, pt.y - hs), Size(hs * 2, hs * 2))
            }
        }
    }

    // 3. NPCs
    val hideEmiliaPreRescue = hud.loopCount == 1 && hud.currentArc == 1 && hud.storyStep < 6
    for (n in engine.npcs) {
        if (n.mapId != hud.mapId) continue
        if (hideEmiliaPreRescue && (n.id == NpcId.EMILIA || n.id == NpcId.PUCK)) continue
        val pt = worldToScreen(n.x, n.y)
        if (!inView(pt)) continue
        val col = when (n.id) {
            NpcId.EMILIA, NpcId.PUCK -> Color(0xFFE0B8FF)
            NpcId.REINHARD -> Color(0xFFFF8899)
            else -> Color(0xFFEDEFF8)
        }
        drawCircle(Color.Black, radius = 2.4f * s, center = pt)
        drawCircle(col, radius = 1.7f * s, center = pt)
    }

    // 4. Live Enemies
    for (e in engine.enemies) {
        if (e.mapId != hud.mapId || e.defeated) continue
        val pt = worldToScreen(e.x, e.y)
        if (!inView(pt)) continue
        drawCircle(Color.Black, radius = 2.8f * s, center = pt)
        drawCircle(MapEnemy, radius = 2.0f * s, center = pt)
    }

    // 5. Active Quest Objective (pulsing beacon OR clamped edge arrow if outside radar)
    if (hasWaypoint) {
        val inside = wpScreen.x in (boundsLeft + 5f)..(boundsLeft + boundsW - 5f) &&
            wpScreen.y in (boundsTop + 5f)..(boundsTop + boundsH - 5f)
        if (inside) {
            val ringR = (4.5f + pulse * 4.5f) * s
            drawCircle(MapGold.copy(alpha = 0.25f + (1f - pulse) * 0.35f), radius = ringR, center = wpScreen)
            drawCircle(MapGold.copy(alpha = 0.9f), radius = ringR, center = wpScreen, style = Stroke(width = 1.4f * s))
            drawDiamond(wpScreen, 3.6f * s, Color(0xFF2B1900))
            drawDiamond(wpScreen, 2.7f * s, MapGold)
            drawCircle(Color.White, radius = 1.1f * s, center = wpScreen)
        } else {
            val pad = 8f
            val cx = boundsLeft + boundsW / 2f
            val cy = boundsTop + boundsH / 2f
            val ang = atan2(wpScreen.y - cy, wpScreen.x - cx)
            val dx = cos(ang)
            val dy = sin(ang)
            val tx = if (abs(dx) > 0.001f) ((if (dx > 0f) boundsLeft + boundsW - pad else boundsLeft + pad) - cx) / dx else Float.MAX_VALUE
            val ty = if (abs(dy) > 0.001f) ((if (dy > 0f) boundsTop + boundsH - pad else boundsTop + pad) - cy) / dy else Float.MAX_VALUE
            val t = minOf(abs(tx), abs(ty))
            val ex = (cx + dx * t).coerceIn(boundsLeft + pad, boundsLeft + boundsW - pad)
            val ey = (cy + dy * t).coerceIn(boundsTop + pad, boundsTop + boundsH - pad)
            withTransform({
                translate(ex, ey)
                rotate(Math.toDegrees(ang.toDouble()).toFloat(), pivot = Offset.Zero)
            }) {
                val arrow = Path().apply {
                    moveTo(6.2f + pulse * 1.4f, 0f)
                    lineTo(-4.0f, -4.5f)
                    lineTo(-1.8f, 0f)
                    lineTo(-4.0f, 4.5f)
                    close()
                }
                drawPath(arrow, color = MapGold)
                drawPath(arrow, color = Color(0xFF221300), style = Stroke(width = 1.1f))
            }
        }
    }

    // 6. Live Player Facing Arrow (on top of all markers)
    val pAng = Math.toDegrees(atan2(playerFacing.dy.toDouble(), playerFacing.dx.toDouble())).toFloat()
    if (expanded) {
        drawCircle(
            color = Color.White.copy(alpha = 0.25f + (1f - pulse) * 0.3f),
            radius = (6.5f + pulse * 4f),
            center = playerPos
        )
    }
    withTransform({
        translate(playerPos.x, playerPos.y)
        rotate(pAng, pivot = Offset.Zero)
    }) {
        val sz = 4.4f * s
        val chev = Path().apply {
            moveTo(sz * 1.25f, 0f)
            lineTo(-sz * 0.9f, -sz * 0.85f)
            lineTo(-sz * 0.45f, 0f)
            lineTo(-sz * 0.9f, sz * 0.85f)
            close()
        }
        drawPath(chev, color = Color(0xFF0A0D18), style = Stroke(width = 2.6f))
        drawPath(chev, color = Color(0xFFFFF8E8))
        drawCircle(Color(0xFFFF8A2B), radius = 1.25f * s, center = Offset.Zero)
    }
}

private fun DrawScope.drawDiamond(center: Offset, r: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - r)
        lineTo(center.x + r, center.y)
        lineTo(center.x, center.y + r)
        lineTo(center.x - r, center.y)
        close()
    }
    drawPath(path, color = color)
}

/**
 * Generates a crisp 2x2-pixel-per-tile medieval RPG cartography bitmap cached per MapId.
 * Building props tint their roof block by architectural style (terracotta, slate, thatch gold,
 * cathedral limestone, teal watchtower, emerald clock spire, etc.) for instant visual landmarks.
 */
private fun buildMiniMapBitmap(map: GameMapData, mapProps: List<WorldProp>): ImageBitmap {
    val scale = 2
    val bw = (map.width * scale).coerceAtLeast(2)
    val bh = (map.height * scale).coerceAtLeast(2)
    val pixels = IntArray(bw * bh)

    fun setBlock(tx: Int, ty: Int, c0: Int, c1: Int = c0, topEdge: Int = c0) {
        if (tx !in 0 until map.width || ty !in 0 until map.height) return
        val px = tx * scale
        val py = ty * scale
        pixels[py * bw + px] = topEdge
        pixels[py * bw + px + 1] = topEdge
        pixels[(py + 1) * bw + px] = c0
        pixels[(py + 1) * bw + px + 1] = c1
    }

    for (ty in 0 until map.height) {
        for (tx in 0 until map.width) {
            val ch = map.tileCharAt(tx, ty)
            val alt = ((tx + ty) and 1) == 0
            when (ch) {
                'c' -> setBlock(tx, ty, if (alt) 0xFF6B7387.toInt() else 0xFF626A7D.toInt())
                'g' -> setBlock(tx, ty, if (alt) 0xFFC4A866.toInt() else 0xFFB89C5C.toInt())
                'd' -> setBlock(tx, ty, if (alt) 0xFF7D654C.toInt() else 0xFF735C44.toInt())
                '.' -> setBlock(tx, ty, if (alt) 0xFF3D734B.toInt() else 0xFF356943.toInt())
                ',' -> setBlock(tx, ty, 0xFF569458.toInt(), if (alt) 0xFFF28CB0.toInt() else 0xFFFFD86B.toInt(), 0xFF47854B.toInt())
                'w' -> setBlock(tx, ty, if (ty % 2 == 0) 0xFF2884BA.toInt() else 0xFF3396CF.toInt())
                'b' -> setBlock(tx, ty, 0xFFAD7D49.toInt(), 0xFF996C3C.toInt(), 0xFFC7965E.toInt())
                'H' -> setBlock(tx, ty, 0xFF1A4226.toInt(), 0xFF14361F.toInt(), 0xFF2B633B.toInt())
                't' -> setBlock(tx, ty, 0xFF14331E.toInt(), 0xFF0E2616.toInt(), 0xFF214D2E.toInt())
                '#' -> setBlock(tx, ty, 0xFF383D4C.toInt(), 0xFF2F3442.toInt(), 0xFF5C6478.toInt())
                'T' -> setBlock(tx, ty, 0xFF5E412C.toInt(), 0xFF4F3624.toInt(), 0xFF7D583D.toInt())
                'R' -> setBlock(tx, ty, 0xFFB54A32.toInt(), 0xFF9C3D28.toInt(), 0xFFD4644A.toInt())
                'B' -> setBlock(tx, ty, 0xFF3E6385.toInt(), 0xFF335270.toInt(), 0xFF5985AD.toInt())
                'F' -> setBlock(tx, ty, 0xFF5CE1FF.toInt(), 0xFF8EF0FF.toInt(), 0xFFC8FAFF.toInt())
                'f' -> setBlock(tx, ty, if (alt) 0xFF6B5038.toInt() else 0xFF614832.toInt())
                's' -> setBlock(tx, ty, if (alt) 0xFF4C5263.toInt() else 0xFF434857.toInt())
                'X' -> setBlock(tx, ty, 0xFF8C533D.toInt(), 0xFF7A4633.toInt(), 0xFF2B1914.toInt())
                'Y' -> setBlock(tx, ty, 0xFF2D5938.toInt())
                else -> setBlock(tx, ty, 0xFF5E6575.toInt())
            }
        }
    }

    // Paint distinct architectural roof colors over building footprints so every district pops!
    for (p in mapProps) {
        val roofColors: Pair<Int, Int>? = when (p.type) {
            PropType.BUILDING_RED_INN, PropType.BUILDING_TERRACOTTA_TAVERN, PropType.BUILDING_CARVED_HALL ->
                0xFFC95A36.toInt() to 0xFFE6835C.toInt()
            PropType.BUILDING_BLUE_SHOP, PropType.BUILDING_BLUE_WATCHTOWER ->
                0xFF3B7F9E.toInt() to 0xFF62AED1.toInt()
            PropType.BUILDING_SLATE_GUILD ->
                0xFF4F5C73.toInt() to 0xFF70809E.toInt()
            PropType.BUILDING_CATHEDRAL_KEEP, PropType.BUILDING_MANOR ->
                0xFFA8B5C4.toInt() to 0xFFD4DFEB.toInt()
            PropType.BUILDING_CLOCK_SPIRE ->
                0xFF3E9486.toInt() to 0xFF68CCB9.toInt()
            PropType.BUILDING_BLACKSMITH_FORGE ->
                0xFF6E4B3A.toInt() to 0xFFFF8833.toInt()
            PropType.BUILDING_THATCHED_COTTAGE ->
                0xFFD4AC46.toInt() to 0xFFF2D272.toInt()
            PropType.BUILDING_TWIN_GABLE, PropType.BUILDING_BROWN_COTTAGE ->
                0xFF8C542B.toInt() to 0xFFB57442.toInt()
            PropType.BUILDING_STONE_BARRACKS, PropType.BUILDING_ARCH_GATEHOUSE ->
                0xFF8B8E85.toInt() to 0xFFB8BBB2.toInt()
            else -> null
        }
        if (roofColors != null) {
            val ctx = (p.x / map.tileSize).toInt()
            val cty = (p.y / map.tileSize).toInt() - 1
            val hw = if (p.type == PropType.BUILDING_BLUE_WATCHTOWER || p.type == PropType.BUILDING_CLOCK_SPIRE) 1 else 2
            for (dy in -1..0) {
                for (dx in -hw..(hw - 1)) {
                    val tx = ctx + dx
                    val ty = cty + dy
                    if (map.tileCharAt(tx, ty) == 'X') {
                        setBlock(tx, ty, roofColors.first, roofColors.first, if (dy == -1) roofColors.second else roofColors.first)
                    }
                }
            }
        }
    }

    val bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
    bmp.setPixels(pixels, 0, bw, 0, 0, bw, bh)
    return bmp.asImageBitmap()
}
