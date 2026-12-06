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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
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
import com.example.game.engine.ThiefState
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

private val GtaBezelDark = Color(0xFF141820)
private val GtaBezelSteel = Color(0xFF3A4354)
private val GtaBezelInner = Color(0xFF66738A)
private val GtaGold = Color(0xFFF6D265)
private val GtaGoldDim = Color(0xFFA0863B)
private val GtaCyan = Color(0xFF56E0FF)
private val GtaEnemy = Color(0xFFFF3E5B)
private val GtaCarriage = Color(0xFFFFC145)
private val GtaThiefAlert = Color(0xFFFF5232)

private const val MAP_PX_PER_TILE = 4

/**
 * Compact circular GTA-style radar Mini-Map anchored in the top-right HUD.
 * Renders crisp 4px-per-tile high-contrast vector-like street cartography (light-gray curbed roads,
 * golden arterial boulevards, dark-outlined building blocks with drop shadows, coastal-blue canals
 * with shorelines, timber bridges with railings, olive parks), cardinal compass ring, player
 * chevron arrow, trading carriages, fleeing pickpocket alert beacon, shops, gates, and quest GPS.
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
        buildGtaCityMapBitmap(map, mapProps)
    }

    val pulse by rememberInfiniteTransition(label = "minimap_pulse").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 820),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val playerX = hud.playerWorldX
    val playerY = hud.playerWorldY
    val playerFacing = engine.player.facing
    val hasActiveThief = hud.mapId == MapId.ROYAL_PLAZA &&
        engine.cityLifeController.pickpockets.any { it.state == ThiefState.FLEEING }

    val districtLabel = if (hud.mapId == MapId.ROYAL_PLAZA) {
        RoyalCityBuilder.districtNameAt(playerX, playerY)
    } else {
        hud.mapDisplayName.uppercase()
    }

    val hasDist = hud.waypointMapId == hud.mapId && hud.waypointLabel.isNotBlank()
    val distM = if (hasDist) {
        (hypot(hud.waypointX - playerX, hud.waypointY - playerY) / 16f).roundToInt().coerceAtLeast(1)
    } else 0

    val radarDiameter = 104.dp
    val rimColor = if (hasActiveThief) {
        Color(0xFFFF4B3E).copy(alpha = 0.65f + pulse * 0.35f)
    } else {
        GtaBezelSteel
    }

    Column(
        modifier = modifier
            .testTag("minimap_widget")
            .semantics { contentDescription = "Circular GTA-style mini-map showing $districtLabel. Tap to expand full city map." }
            .clickable(role = Role.Button, onClick = onExpandClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(radarDiameter + 4.dp),
            contentAlignment = Alignment.Center
        ) {
            // Circular radar body with sleek dark gunmetal double bezel
            Box(
                modifier = Modifier
                    .size(radarDiameter)
                    .shadow(6.dp, CircleShape, clip = false)
                    .clip(CircleShape)
                    .background(Color(0xFF1F242D))
                    .border(3.dp, GtaBezelDark, CircleShape)
                    .border(1.8.dp, rimColor, CircleShape)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cw = size.width
                    val ch = size.height
                    val cx = cw / 2f
                    val cy = ch / 2f
                    val radius = minOf(cw, ch) / 2f
                    val isLargeCity = map.width > 48 || map.height > 36

                    // Tight zoomed GTA street viewport on huge 96x68 Royal Capital
                    val winTiles: Float
                    val srcTileX: Float
                    val srcTileY: Float
                    if (isLargeCity) {
                        winTiles = 36f
                        val pTx = playerX / map.tileSize
                        val pTy = playerY / map.tileSize
                        srcTileX = (pTx - winTiles / 2f).coerceIn(0f, (map.width - winTiles).coerceAtLeast(0f))
                        srcTileY = (pTy - winTiles / 2f).coerceIn(0f, (map.height - winTiles).coerceAtLeast(0f))
                    } else {
                        winTiles = maxOf(map.width, map.height).toFloat()
                        srcTileX = (map.width - winTiles) / 2f
                        srcTileY = (map.height - winTiles) / 2f
                    }

                    // Draw cartography bitmap smoothly aligned to circular radar
                    val clampedSrcLeft = (srcTileX * MAP_PX_PER_TILE).roundToInt().coerceIn(0, terrainBitmap.width - 1)
                    val clampedSrcTop = (srcTileY * MAP_PX_PER_TILE).roundToInt().coerceIn(0, terrainBitmap.height - 1)
                    val rawSrcRight = ((srcTileX + winTiles) * MAP_PX_PER_TILE).roundToInt().coerceIn(clampedSrcLeft + 1, terrainBitmap.width)
                    val rawSrcBottom = ((srcTileY + winTiles) * MAP_PX_PER_TILE).roundToInt().coerceIn(clampedSrcTop + 1, terrainBitmap.height)

                    val pxToScreenX = cw / (winTiles * MAP_PX_PER_TILE)
                    val pxToScreenY = ch / (winTiles * MAP_PX_PER_TILE)
                    val dstLeft = (clampedSrcLeft - srcTileX * MAP_PX_PER_TILE) * pxToScreenX
                    val dstTop = (clampedSrcTop - srcTileY * MAP_PX_PER_TILE) * pxToScreenY
                    val dstW = (rawSrcRight - clampedSrcLeft) * pxToScreenX
                    val dstH = (rawSrcBottom - clampedSrcTop) * pxToScreenY

                    drawImage(
                        image = terrainBitmap,
                        srcOffset = IntOffset(clampedSrcLeft, clampedSrcTop),
                        srcSize = IntSize((rawSrcRight - clampedSrcLeft).coerceAtLeast(1), (rawSrcBottom - clampedSrcTop).coerceAtLeast(1)),
                        dstOffset = IntOffset(dstLeft.roundToInt(), dstTop.roundToInt()),
                        dstSize = IntSize(dstW.roundToInt().coerceAtLeast(1), dstH.roundToInt().coerceAtLeast(1)),
                        filterQuality = FilterQuality.None
                    )

                    fun worldToScreen(wx: Float, wy: Float): Offset {
                        val tx = wx / map.tileSize
                        val ty = wy / map.tileSize
                        return Offset(
                            ((tx - srcTileX) / winTiles) * cw,
                            ((ty - srcTileY) / winTiles) * ch
                        )
                    }

                    fun inCircle(pt: Offset): Boolean =
                        hypot(pt.x - cx, pt.y - cy) <= radius - 3f

                    drawGtaMapMarkers(
                        engine = engine,
                        hud = hud,
                        worldToScreen = ::worldToScreen,
                        inView = ::inCircle,
                        center = Offset(cx, cy),
                        circularRadius = radius,
                        boundsLeft = 0f,
                        boundsTop = 0f,
                        boundsW = cw,
                        boundsH = ch,
                        playerPos = worldToScreen(playerX, playerY),
                        playerFacing = playerFacing,
                        pulse = pulse,
                        expanded = false
                    )

                    // Subtle dark inner vignette around circular edge for GTA depth
                    drawCircle(
                        brush = Brush.radialGradient(
                            0.72f to Color.Transparent,
                            1.0f to Color(0x8A0A0D14),
                            center = Offset(cx, cy),
                            radius = radius
                        ),
                        radius = radius,
                        center = Offset(cx, cy)
                    )

                    // Inner metallic hairline + subtle E / S / W compass bezel ticks
                    drawCircle(
                        color = GtaBezelInner.copy(alpha = 0.55f),
                        radius = radius - 3.2f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.1f)
                    )
                    for (deg in intArrayOf(0, 90, 180)) {
                        val rad = Math.toRadians(deg.toDouble())
                        val ox = cx + cos(rad).toFloat() * (radius - 2.5f)
                        val oy = cy + sin(rad).toFloat() * (radius - 2.5f)
                        val ix = cx + cos(rad).toFloat() * (radius - 7.5f)
                        val iy = cy + sin(rad).toFloat() * (radius - 7.5f)
                        drawLine(
                            color = Color(0xFFD6DEEC).copy(alpha = 0.65f),
                            start = Offset(ix, iy),
                            end = Offset(ox, oy),
                            strokeWidth = 1.5f
                        )
                    }
                    // Subtle diagonal 45° micro ticks
                    for (deg in intArrayOf(45, 135, 225, 315)) {
                        val rad = Math.toRadians(deg.toDouble())
                        val ox = cx + cos(rad).toFloat() * (radius - 2.5f)
                        val oy = cy + sin(rad).toFloat() * (radius - 2.5f)
                        val ix = cx + cos(rad).toFloat() * (radius - 5.2f)
                        val iy = cy + sin(rad).toFloat() * (radius - 5.2f)
                        drawLine(
                            color = Color(0xFF9EA8BC).copy(alpha = 0.42f),
                            start = Offset(ix, iy),
                            end = Offset(ox, oy),
                            strokeWidth = 1.0f
                        )
                    }
                }
            }

            // Iconic GTA pinned 'N' compass medallion at 12 o'clock on the circle rim
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-2).dp)
                    .size(width = 15.dp, height = 13.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(GtaBezelDark)
                    .border(1.dp, Color(0xFFBAC4D6), RoundedCornerShape(3.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "N",
                    color = Color.White,
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    lineHeight = 8.sp
                )
            }

            // Tiny bottom-right expand pip on bezel
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-4).dp, y = (-4).dp)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(Color(0xE6141820))
                    .border(1.dp, GtaGold.copy(alpha = 0.85f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.OpenInFull,
                    contentDescription = "Expand full city map",
                    tint = GtaGold,
                    modifier = Modifier.size(9.dp)
                )
            }
        }

        // Ultra-compact slim district + quest distance micro-pill directly below the circle
        Row(
            modifier = Modifier
                .widthIn(min = 74.dp, max = 112.dp)
                .offset(y = (-3).dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xDE141820))
                .border(1.dp, if (hasActiveThief) GtaThiefAlert else GtaBezelSteel, RoundedCornerShape(8.dp))
                .padding(horizontal = 6.dp, vertical = 1.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = if (hasActiveThief) "! THIEF" else districtLabel,
                color = if (hasActiveThief) Color(0xFFFF9882) else Color(0xFFE7ECF5),
                fontSize = 6.8.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (hasDist && !hasActiveThief) {
                Spacer(Modifier.width(3.dp))
                Text(
                    text = "${distM}m",
                    color = GtaGold,
                    fontSize = 6.8.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

/**
 * Full-city GTA-style tactical map modal opened by tapping the circular Mini-Map radar.
 * Displays the entire city in crisp 4px-per-tile curbed-street cartography with district labels,
 * live travelling Ground-Dragon carriages, pickpocket alert beacon, shops, portals, chests,
 * player chevron arrow, GPS quest route line, and clean legend.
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
        buildGtaCityMapBitmap(map, mapProps)
    }

    val pulse by rememberInfiniteTransition(label = "fullmap_pulse").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val labelPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setShadowLayer(4.5f, 0f, 1.6f, android.graphics.Color.BLACK)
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
            .background(Color(0xCC0A0D14))
            .clickable(onClick = onDismiss)
            .padding(14.dp)
            .testTag("minimap_expanded_overlay"),
        contentAlignment = Alignment.Center
    ) {
        val panelShape = RoundedCornerShape(8.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 780.dp)
                .clip(panelShape)
                .background(Color(0xF5151A24))
                .border(2.dp, GtaBezelInner, panelShape)
                .clickable(enabled = false, onClick = {})
                .padding(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = districtLabel,
                        color = GtaGold,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (hud.activeQuestObjective.isNotBlank()) {
                        Text(
                            text = "★ ${hud.activeQuestObjective}",
                            color = Color(0xFFFFEDB5),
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
                        tint = GtaGold
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            val mapRatio = (map.width.toFloat() / map.height.coerceAtLeast(1).toFloat()).coerceIn(0.9f, 2.0f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .aspectRatio(mapRatio)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF1A1F28))
                    .border(1.5.dp, GtaGoldDim, RoundedCornerShape(4.dp))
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

                    // Subtle GTA tactical sector grid lines
                    if (map.id == MapId.ROYAL_PLAZA) {
                        for (gx in 1..5) {
                            val x = cw * gx / 6f
                            drawLine(Color(0x16FFFFFF), Offset(x, 0f), Offset(x, ch), strokeWidth = 1f)
                        }
                        for (gy in 1..3) {
                            val y = ch * gy / 4f
                            drawLine(Color(0x16FFFFFF), Offset(0f, y), Offset(cw, y), strokeWidth = 1f)
                        }
                    }

                    drawGtaMapMarkers(
                        engine = engine,
                        hud = hud,
                        worldToScreen = ::worldToScreen,
                        inView = { true },
                        center = Offset(cw / 2f, ch / 2f),
                        circularRadius = null,
                        boundsLeft = 0f,
                        boundsTop = 0f,
                        boundsW = cw,
                        boundsH = ch,
                        playerPos = worldToScreen(playerX, playerY),
                        playerFacing = engine.player.facing,
                        pulse = pulse,
                        expanded = true
                    )

                    if (map.id == MapId.ROYAL_PLAZA) {
                        val nc = drawContext.canvas.nativeCanvas
                        labelPaint.textSize = (cw * 0.0185f).coerceIn(12f, 21f)
                        labelPaint.color = android.graphics.Color.argb(238, 255, 245, 204)
                        for (d in RoyalCityBuilder.districtLabels) {
                            val dx = (d.tileX.toFloat() / map.width) * cw
                            val dy = (d.tileY.toFloat() / map.height) * ch
                            nc.drawText(d.shortName, dx, dy, labelPaint)
                        }
                        labelPaint.textSize = (cw * 0.0145f).coerceIn(10f, 16f)
                        labelPaint.color = android.graphics.Color.argb(242, 132, 224, 255)
                        nc.drawText("← ALLEY", cw * 0.065f, ch * 0.50f, labelPaint)
                        nc.drawText("FOREST →", cw * 0.93f, ch * 0.50f, labelPaint)
                        nc.drawText(
                            "INN",
                            (RoyalCityBuilder.INN_DOOR_X / map.worldWidth) * cw,
                            (RoyalCityBuilder.INN_DOOR_Y / map.worldHeight) * ch - 10f,
                            labelPaint
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xB80E121A), RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendChip(Color.White, "YOU")
                LegendChip(GtaGold, "QUEST")
                LegendChip(Color(0xFFFF6B6B), "SHOP")
                LegendChip(GtaCarriage, "WAGON")
                LegendChip(Color(0xFF58A6FF), "GATE")
                LegendChip(Color(0xFFD8B8FF), "NPC")
                LegendChip(GtaEnemy, "FOE")
                LegendChip(GtaCyan, "SAVE")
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
            color = Color(0xFFDDE4F0),
            fontSize = 7.8.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}

private fun DrawScope.drawGtaMapMarkers(
    engine: GameEngine,
    hud: HudUiState,
    worldToScreen: (Float, Float) -> Offset,
    inView: (Offset) -> Boolean,
    center: Offset,
    circularRadius: Float?,
    boundsLeft: Float,
    boundsTop: Float,
    boundsW: Float,
    boundsH: Float,
    playerPos: Offset,
    playerFacing: Direction8,
    pulse: Float,
    expanded: Boolean
) {
    val s = if (expanded) 1.48f else 0.96f

    // 1. GPS-style dashed golden route line to active quest objective
    val hasWaypoint = hud.waypointMapId == hud.mapId && hud.waypointLabel.isNotBlank()
    val wpScreen = if (hasWaypoint) worldToScreen(hud.waypointX, hud.waypointY) else Offset.Zero
    if (hasWaypoint) {
        val lineEnd = if (circularRadius != null) {
            val dx = wpScreen.x - center.x
            val dy = wpScreen.y - center.y
            val dist = hypot(dx, dy)
            val maxR = circularRadius - 7f
            if (dist > maxR && dist > 0.01f) {
                Offset(center.x + (dx / dist) * maxR, center.y + (dy / dist) * maxR)
            } else wpScreen
        } else {
            Offset(
                wpScreen.x.coerceIn(boundsLeft + 4f, boundsLeft + boundsW - 4f),
                wpScreen.y.coerceIn(boundsTop + 4f, boundsTop + boundsH - 4f)
            )
        }
        drawLine(
            color = Color(0x88141000),
            start = playerPos,
            end = lineEnd,
            strokeWidth = if (expanded) 3.8f else 2.6f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f * s, 4f * s), 0f)
        )
        drawLine(
            color = GtaGold.copy(alpha = if (expanded) 0.85f else 0.72f),
            start = playerPos,
            end = lineEnd,
            strokeWidth = if (expanded) 2.1f else 1.4f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f * s, 4f * s), 0f)
        )
    }

    // 2. Props: portals, save crystals, unopened chests, specialty shop blips
    for (p in engine.props) {
        if (p.mapId != hud.mapId) continue
        val pt = worldToScreen(p.x, p.y)
        if (!inView(pt)) continue
        when {
            p.type == PropType.DOOR_PORTAL -> {
                val r = 3.1f * s
                drawDiamond(pt, r + 1.0f, GtaBezelDark)
                drawDiamond(pt, r, Color(0xFF4CA3FF))
                drawCircle(Color.White, radius = r * 0.36f, center = pt)
            }
            p.type == PropType.SAVE_CRYSTAL -> {
                val r = 3.0f * s
                drawDiamond(pt, r + 0.9f, GtaBezelDark)
                drawDiamond(pt, r, GtaCyan)
            }
            p.type == PropType.CHEST && !p.opened -> {
                val r = 2.3f * s
                drawDiamond(pt, r + 0.8f, Color(0xFF1F1400))
                drawDiamond(pt, r, Color(0xFFFFCE4A))
            }
            p.shopId != null -> {
                val shopCol = when (p.shopId) {
                    "bazaar_apothecary" -> Color(0xFF39DCE6)
                    "plaza_caravan" -> Color(0xFFFF5252)
                    "plaza_armory" -> Color(0xFF8CB4E8)
                    "plaza_bakery", "kadomon_stand" -> Color(0xFFFFBE3D)
                    "plaza_curio" -> Color(0xFFC27DFF)
                    "plaza_florist", "plaza_tea" -> Color(0xFF4ADE80)
                    "plaza_tailor" -> Color(0xFF759FFF)
                    "plaza_provisions" -> Color(0xFF56C9E8)
                    else -> Color(0xFFFF8855)
                }
                val hs = 2.6f * s
                drawRect(Color(0xFF10131A), Offset(pt.x - hs - 0.9f, pt.y - hs - 0.9f), Size((hs + 0.9f) * 2, (hs + 0.9f) * 2))
                drawRect(shopCol, Offset(pt.x - hs, pt.y - hs), Size(hs * 2, hs * 2))
                drawCircle(Color.White.copy(alpha = 0.85f), radius = 0.75f * s, center = pt)
            }
        }
    }

    // 3. Living Royal City ambient citizens (subtle pedestrian pips; disappear when indoors at night!)
    if (hud.mapId == MapId.ROYAL_PLAZA) {
        for (c in engine.cityLifeController.citizens) {
            if (c.isIndoors) continue
            val pt = worldToScreen(c.x, c.y)
            if (!inView(pt)) continue
            drawCircle(Color(0xAA0E121A), radius = 1.5f * s, center = pt)
            drawCircle(Color(0xCCD5DCE8), radius = 0.95f * s, center = pt)
        }

        // Ground-Dragon Trading Carriages (distinctive amber wagon icon; pulses gold when stopped to trade!)
        for (w in engine.cityLifeController.carriages) {
            if (w.isOffRoute) continue
            val pt = worldToScreen(w.x, w.y)
            if (!inView(pt)) continue
            val hw = 4.2f * s
            val hh = 2.4f * s
            if (w.isTrading) {
                drawCircle(
                    color = GtaCarriage.copy(alpha = 0.25f + (1f - pulse) * 0.35f),
                    radius = (5.4f + pulse * 3.2f) * s,
                    center = pt
                )
            }
            drawRect(Color(0xFF161006), Offset(pt.x - hw - 0.9f, pt.y - hh - 0.9f), Size((hw + 0.9f) * 2f, (hh + 0.9f) * 2f))
            drawRect(if (w.isTrading) Color(0xFFFFE066) else GtaCarriage, Offset(pt.x - hw, pt.y - hh), Size(hw * 2f, hh * 2f))
            // Tiny emerald dragon dot leading the carriage
            val leadX = pt.x + w.directionX * (hw + 1.0f)
            drawCircle(Color(0xFF2DC673), radius = 1.35f * s, center = Offset(leadX, pt.y))
        }
    }

    // 4. Key Story NPCs
    val hideEmiliaPreRescue = hud.loopCount == 1 && hud.currentArc == 1 && hud.storyStep < 6
    for (n in engine.npcs) {
        if (n.mapId != hud.mapId) continue
        if (hideEmiliaPreRescue && (n.id == NpcId.EMILIA || n.id == NpcId.PUCK)) continue
        val pt = worldToScreen(n.x, n.y)
        if (!inView(pt)) continue
        val col = when (n.id) {
            NpcId.EMILIA, NpcId.PUCK -> Color(0xFFE0B8FF)
            NpcId.REINHARD -> Color(0xFFFF8A9B)
            else -> Color(0xFFFFFFFF)
        }
        drawCircle(GtaBezelDark, radius = 2.5f * s, center = pt)
        drawCircle(col, radius = 1.75f * s, center = pt)
    }

    // 5. Live Hostile Enemies
    for (e in engine.enemies) {
        if (e.mapId != hud.mapId || e.defeated) continue
        val pt = worldToScreen(e.x, e.y)
        if (!inView(pt)) continue
        drawCircle(GtaBezelDark, radius = 2.9f * s, center = pt)
        drawCircle(GtaEnemy, radius = 2.0f * s, center = pt)
    }

    // 6. Fleeing Pickpocket Kid Alert Blip (flashing crimson-gold beacon + circular rim clamp!)
    if (hud.mapId == MapId.ROYAL_PLAZA) {
        for (k in engine.cityLifeController.pickpockets) {
            if (k.isHiddenAtNight || k.state != ThiefState.FLEEING) continue
            val pt = worldToScreen(k.x, k.y)
            val inside = inView(pt)
            if (inside) {
                val r = (4.2f + pulse * 4.2f) * s
                drawCircle(GtaThiefAlert.copy(alpha = 0.35f + (1f - pulse) * 0.4f), radius = r, center = pt)
                drawCircle(Color(0xFFFFD84D), radius = r, center = pt, style = Stroke(width = 1.3f * s))
                drawCircle(GtaBezelDark, radius = 3.0f * s, center = pt)
                drawCircle(GtaThiefAlert, radius = 2.1f * s, center = pt)
            } else if (circularRadius != null) {
                val ang = atan2(pt.y - center.y, pt.x - center.x)
                val edgeR = circularRadius - 8.5f
                val ep = Offset(center.x + cos(ang) * edgeR, center.y + sin(ang) * edgeR)
                drawCircle(GtaThiefAlert, radius = 3.6f + pulse * 1.4f, center = ep)
                drawCircle(Color(0xFFFFE166), radius = 1.6f, center = ep)
            }
        }
    }

    // 7. Active Quest Objective (pulsing golden beacon OR radial circular rim pointer!)
    if (hasWaypoint) {
        val inside = if (circularRadius != null) {
            hypot(wpScreen.x - center.x, wpScreen.y - center.y) <= circularRadius - 8f
        } else {
            wpScreen.x in (boundsLeft + 5f)..(boundsLeft + boundsW - 5f) &&
                wpScreen.y in (boundsTop + 5f)..(boundsTop + boundsH - 5f)
        }
        if (inside) {
            val ringR = (4.4f + pulse * 4.2f) * s
            drawCircle(GtaGold.copy(alpha = 0.25f + (1f - pulse) * 0.35f), radius = ringR, center = wpScreen)
            drawCircle(GtaGold.copy(alpha = 0.94f), radius = ringR, center = wpScreen, style = Stroke(width = 1.4f * s))
            drawDiamond(wpScreen, 3.6f * s, Color(0xFF211400))
            drawDiamond(wpScreen, 2.7f * s, GtaGold)
            drawCircle(Color.White, radius = 1.05f * s, center = wpScreen)
        } else {
            val ang = atan2(wpScreen.y - center.y, wpScreen.x - center.x)
            val edgePos = if (circularRadius != null) {
                val r = circularRadius - 9.0f
                Offset(center.x + cos(ang) * r, center.y + sin(ang) * r)
            } else {
                val pad = 8f
                val dx = cos(ang)
                val dy = sin(ang)
                val tx = if (abs(dx) > 0.001f) ((if (dx > 0f) boundsLeft + boundsW - pad else boundsLeft + pad) - center.x) / dx else Float.MAX_VALUE
                val ty = if (abs(dy) > 0.001f) ((if (dy > 0f) boundsTop + boundsH - pad else boundsTop + pad) - center.y) / dy else Float.MAX_VALUE
                val t = minOf(abs(tx), abs(ty))
                Offset(
                    (center.x + dx * t).coerceIn(boundsLeft + pad, boundsLeft + boundsW - pad),
                    (center.y + dy * t).coerceIn(boundsTop + pad, boundsTop + boundsH - pad)
                )
            }
            withTransform({
                translate(edgePos.x, edgePos.y)
                rotate(Math.toDegrees(ang.toDouble()).toFloat(), pivot = Offset.Zero)
            }) {
                val arrow = Path().apply {
                    moveTo(5.8f + pulse * 1.2f, 0f)
                    lineTo(-3.6f, -4.0f)
                    lineTo(-1.5f, 0f)
                    lineTo(-3.6f, 4.0f)
                    close()
                }
                drawPath(arrow, color = GtaGold)
                drawPath(arrow, color = Color(0xFF1F1200), style = Stroke(width = 1.15f))
            }
        }
    }

    // 8. Classic GTA-style Sharp White Player Directional Arrow Chevron
    val pAng = Math.toDegrees(atan2(playerFacing.dy.toDouble(), playerFacing.dx.toDouble())).toFloat()
    if (expanded) {
        drawCircle(
            color = Color.White.copy(alpha = 0.22f + (1f - pulse) * 0.28f),
            radius = 6.5f + pulse * 4f,
            center = playerPos
        )
    }
    withTransform({
        translate(playerPos.x, playerPos.y)
        rotate(pAng, pivot = Offset.Zero)
    }) {
        val sz = 4.5f * s
        val chev = Path().apply {
            moveTo(sz * 1.32f, 0f)
            lineTo(-sz * 0.92f, -sz * 0.88f)
            lineTo(-sz * 0.42f, 0f)
            lineTo(-sz * 0.92f, sz * 0.88f)
            close()
        }
        drawPath(chev, color = Color(0xFF0A0D14), style = Stroke(width = 2.8f))
        drawPath(chev, color = Color.White)
        drawCircle(Color(0xFFFF8A2B), radius = 1.15f * s, center = Offset.Zero)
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
 * Generates a detailed, high-contrast 4x4-pixel-per-tile GTA-style overhead vector cartography
 * bitmap cached per MapId:
 *  - Crisp light-gray streets ('c') and warm arterial boulevards ('g') framed by 1px dark curbs
 *  - Architectural building footprints ('X'/'R'/'B') with district roof shading, NW roof bevel,
 *    crisp dark perimeter outlines, and SE cast drop shadows
 *  - Vivid coastal-blue canals ('w') with lighter shoreline edges and deeper mid-channels
 *  - Timber bridges ('b') with dark side railings clearly spanning water
 *  - Muted olive-emerald parks ('.', ',') with stylized rounded tree-canopy dots ('t', 'H')
 */
private fun buildGtaCityMapBitmap(map: GameMapData, mapProps: List<WorldProp>): ImageBitmap {
    val s = MAP_PX_PER_TILE
    val bw = (map.width * s).coerceAtLeast(s)
    val bh = (map.height * s).coerceAtLeast(s)
    val pixels = IntArray(bw * bh) { 0xFF232830.toInt() }

    fun setPx(x: Int, y: Int, col: Int) {
        if (x in 0 until bw && y in 0 until bh) {
            pixels[y * bw + x] = col
        }
    }

    fun fillTile(tx: Int, ty: Int, col: Int) {
        val bx = tx * s
        val by = ty * s
        for (dy in 0 until s) {
            val row = (by + dy) * bw + bx
            for (dx in 0 until s) pixels[row + dx] = col
        }
    }

    fun tileOf(tx: Int, ty: Int): Char =
        if (tx in 0 until map.width && ty in 0 until map.height) map.tileCharAt(tx, ty) else '#'

    fun isRoad(ch: Char): Boolean = ch == 'c' || ch == 'g' || ch == 'b' || ch == 'd' || ch == '=' || ch == 'C'
    fun isBuilding(ch: Char): Boolean = ch == 'X' || ch == 'R' || ch == 'B'

    // Per-tile architectural roof override map (subtle GTA-style muted tonal roofs)
    val roofBase = IntArray(map.width * map.height)
    val roofHi = IntArray(map.width * map.height)
    for (p in mapProps) {
        val pair: Pair<Int, Int>? = when (p.type) {
            PropType.BUILDING_RED_INN, PropType.BUILDING_TERRACOTTA_TAVERN, PropType.BUILDING_CARVED_HALL ->
                0xFF6B4C43.toInt() to 0xFF8C665A.toInt()
            PropType.BUILDING_BLUE_SHOP, PropType.BUILDING_BLUE_WATCHTOWER, PropType.BUILDING_GAZEBO_BLUE ->
                0xFF425E6E.toInt() to 0xFF5E8296.toInt()
            PropType.BUILDING_SLATE_GUILD ->
                0xFF4B5361.toInt() to 0xFF687285.toInt()
            PropType.BUILDING_ROYAL_PALACE ->
                0xFFD4CBB8.toInt() to 0xFFE6BE53.toInt()
            PropType.BUILDING_CATHEDRAL_KEEP, PropType.BUILDING_MANOR ->
                0xFF7B8594.toInt() to 0xFFA2AEBF.toInt()
            PropType.BUILDING_CLOCK_SPIRE ->
                0xFF3E6E68.toInt() to 0xFF5A9991.toInt()
            PropType.BUILDING_BLACKSMITH_FORGE ->
                0xFF5E4A3E.toInt() to 0xFFC77D44.toInt()
            PropType.BUILDING_THATCHED_COTTAGE ->
                0xFF786942.toInt() to 0xFF9E8B5A.toInt()
            PropType.BUILDING_TWIN_GABLE, PropType.BUILDING_BROWN_COTTAGE ->
                0xFF5F4C3D.toInt() to 0xFF7D6654.toInt()
            PropType.BUILDING_STONE_BARRACKS, PropType.BUILDING_ARCH_GATEHOUSE ->
                0xFF5D625E.toInt() to 0xFF7E847F.toInt()
            else -> null
        }
        if (pair != null) {
            val ctx = (p.x / map.tileSize).toInt()
            val cty = (p.y / map.tileSize).toInt() - 1
            val hw = if (p.type == PropType.BUILDING_BLUE_WATCHTOWER || p.type == PropType.BUILDING_CLOCK_SPIRE) 1 else 2
            for (dy in -1..0) {
                for (dx in -hw..(hw - 1)) {
                    val tx = ctx + dx
                    val ty = cty + dy
                    if (tx in 0 until map.width && ty in 0 until map.height && tileOf(tx, ty) == 'X') {
                        val idx = ty * map.width + tx
                        roofBase[idx] = pair.first
                        roofHi[idx] = pair.second
                    }
                }
            }
        }
    }

    val curbCol = 0xFF1A1F28.toInt()
    val shoreCol = 0xFF68B6DA.toInt()
    val waterMid = 0xFF2B7DA6.toInt()
    val waterDeep = 0xFF22678A.toInt()
    val bldgOutline = 0xFF11151C.toInt()
    val bldgShadow = 0xFF161A22.toInt()

    // Pass 1: Base GTA surface layer (high-contrast roads, coastal canals, olive parks, walls)
    for (ty in 0 until map.height) {
        for (tx in 0 until map.width) {
            val ch = tileOf(tx, ty)
            val bx = tx * s
            val by = ty * s
            val alt = ((tx + ty) and 1) == 0
            when (ch) {
                'c' -> {
                    val roadCol = if (alt) 0xFFBAC2CE.toInt() else 0xFFB2BAC7.toInt()
                    fillTile(tx, ty, roadCol)
                }
                'g' -> {
                    // Major arterial highway / royal plaza boulevard (warm cream-sand like GTA main avenues)
                    val aveCol = if (alt) 0xFFE3D6B4.toInt() else 0xFFDDD0AC.toInt()
                    fillTile(tx, ty, aveCol)
                    // Subtle center median dash along Grand E-W Boulevard (ty == 35) & N-S Avenue (tx == 48)
                    if (map.id == MapId.ROYAL_PLAZA && ty == 35 && (tx % 2 == 0)) {
                        setPx(bx + 1, by + 2, 0xFFF7EBC8.toInt())
                        setPx(bx + 2, by + 2, 0xFFF7EBC8.toInt())
                    } else if (map.id == MapId.ROYAL_PLAZA && tx == 48 && (ty % 2 == 0)) {
                        setPx(bx + 2, by + 1, 0xFFF7EBC8.toInt())
                        setPx(bx + 2, by + 2, 0xFFF7EBC8.toInt())
                    }
                }
                'd' -> fillTile(tx, ty, if (alt) 0xFF8C7965.toInt() else 0xFF83715E.toInt())
                '.' -> fillTile(tx, ty, if (alt) 0xFF426E4B.toInt() else 0xFF3E6846.toInt())
                ',' -> {
                    fillTile(tx, ty, 0xFF4B7C52.toInt())
                    setPx(bx + 1, by + 1, if (alt) 0xFF88B87A.toInt() else 0xFFD9C97E.toInt())
                    setPx(bx + 2, by + 2, 0xFF6FA068.toInt())
                }
                'w' -> {
                    val isInner = tileOf(tx - 1, ty) == 'w' && tileOf(tx + 1, ty) == 'w' &&
                        tileOf(tx, ty - 1) == 'w' && tileOf(tx, ty + 1) == 'w'
                    fillTile(tx, ty, if (isInner) waterDeep else waterMid)
                    if (tileOf(tx, ty - 1) != 'w') for (dx in 0 until s) setPx(bx + dx, by, shoreCol)
                    if (tileOf(tx, ty + 1) != 'w') for (dx in 0 until s) setPx(bx + dx, by + s - 1, shoreCol)
                    if (tileOf(tx - 1, ty) != 'w') for (dy in 0 until s) setPx(bx, by + dy, shoreCol)
                    if (tileOf(tx + 1, ty) != 'w') for (dy in 0 until s) setPx(bx + s - 1, by + dy, shoreCol)
                }
                'b' -> {
                    // Crisp wooden bridge deck with dark handrails along water edges
                    fillTile(tx, ty, 0xFFC79B63.toInt())
                    for (d in 0 until s) {
                        if (d % 2 == 0) setPx(bx + d, by + 1, 0xFFB0844E.toInt())
                    }
                    val railCol = 0xFF2B2014.toInt()
                    if (tileOf(tx, ty - 1) == 'w') for (dx in 0 until s) setPx(bx + dx, by, railCol)
                    if (tileOf(tx, ty + 1) == 'w') for (dx in 0 until s) setPx(bx + dx, by + s - 1, railCol)
                    if (tileOf(tx - 1, ty) == 'w') for (dy in 0 until s) setPx(bx, by + dy, railCol)
                    if (tileOf(tx + 1, ty) == 'w') for (dy in 0 until s) setPx(bx + s - 1, by + dy, railCol)
                }
                'H' -> {
                    // Palace hedge labyrinth walls (crisp dark topiary with light center ridge)
                    fillTile(tx, ty, 0xFF21472A.toInt())
                    setPx(bx + 1, by + 1, 0xFF336B40.toInt())
                    setPx(bx + 2, by + 1, 0xFF336B40.toInt())
                    setPx(bx + 1, by + 2, 0xFF2B5C36.toInt())
                    setPx(bx + 2, by + 2, 0xFF2B5C36.toInt())
                }
                't', 'Y' -> {
                    fillTile(tx, ty, 0xFF3A6342.toInt())
                    setPx(bx + 1, by + 1, 0xFF1F4226.toInt())
                    setPx(bx + 2, by + 1, 0xFF285431.toInt())
                    setPx(bx + 1, by + 2, 0xFF18361E.toInt())
                    setPx(bx + 2, by + 2, 0xFF1F4226.toInt())
                }
                '#' -> {
                    // Outer stone ramparts & walls
                    fillTile(tx, ty, 0xFF2E3440.toInt())
                    for (dx in 0 until s) setPx(bx + dx, by, 0xFF475061.toInt())
                }
                'F' -> {
                    // Central Plaza Fountain (bright turquoise marble ring)
                    fillTile(tx, ty, 0xFF4AD2F0.toInt())
                    setPx(bx, by, 0xFFD9E2EC.toInt())
                    setPx(bx + 3, by + 3, 0xFFD9E2EC.toInt())
                    setPx(bx + 1, by + 1, 0xFFB8F5FF.toInt())
                }
                'C' -> {
                    fillTile(tx, ty, 0xFFE6BE53.toInt())
                    setPx(bx, by, 0xFFFFE58F.toInt())
                    setPx(bx + s - 1, by, 0xFFFFE58F.toInt())
                }
                '=' -> {
                    fillTile(tx, ty, if (alt) 0xFFD9CDB8.toInt() else 0xFFC8BCA6.toInt())
                    for (dx in 0 until s) setPx(bx + dx, by, 0xFFEDE3D0.toInt())
                    for (dx in 0 until s) setPx(bx + dx, by + 2, 0xFF9A8E7A.toInt())
                }
                'Q' -> {
                    fillTile(tx, ty, 0xFFA3ABB8.toInt())
                    for (dx in 0 until s) setPx(bx + dx, by, 0xFFD4DCE8.toInt())
                }
                'f' -> fillTile(tx, ty, if (alt) 0xFF66513E.toInt() else 0xFF5D4A38.toInt())
                's' -> fillTile(tx, ty, if (alt) 0xFF484E5C.toInt() else 0xFF414754.toInt())
                'T' -> fillTile(tx, ty, 0xFF59402E.toInt())
                'k' -> fillTile(tx, ty, if (alt) 0xFFDCE4F0.toInt() else 0xFFE9EEF5.toInt())
                'W' -> fillTile(tx, ty, 0xFF334155.toInt())
                'p' -> fillTile(tx, ty, if (alt) 0xFF282C38.toInt() else 0xFF323746.toInt())
                else -> fillTile(tx, ty, 0xFF48505E.toInt())
            }
        }
    }

    // Pass 2: Road curbs (1px dark casing where roads meet grass/walls/non-roads for sharp GTA grid!)
    for (ty in 0 until map.height) {
        for (tx in 0 until map.width) {
            val ch = tileOf(tx, ty)
            if (ch != 'c' && ch != 'g' && ch != 'C' && ch != '=') continue
            val bx = tx * s
            val by = ty * s
            if (!isRoad(tileOf(tx, ty - 1))) for (dx in 0 until s) setPx(bx + dx, by, curbCol)
            if (!isRoad(tileOf(tx, ty + 1))) for (dx in 0 until s) setPx(bx + dx, by + s - 1, curbCol)
            if (!isRoad(tileOf(tx - 1, ty))) for (dy in 0 until s) setPx(bx, by + dy, curbCol)
            if (!isRoad(tileOf(tx + 1, ty))) for (dy in 0 until s) setPx(bx + s - 1, by + dy, curbCol)
        }
    }

    // Pass 3: Architectural Building Blocks with 1px SE drop shadow, NW roof bevel & crisp dark outline
    for (ty in 0 until map.height) {
        for (tx in 0 until map.width) {
            val ch = tileOf(tx, ty)
            if (!isBuilding(ch)) continue
            val bx = tx * s
            val by = ty * s
            // Soft 1px drop shadow cast to East & South onto ground/streets
            if (!isBuilding(tileOf(tx + 1, ty))) {
                for (dy in 1..s) setPx(bx + s, by + dy, bldgShadow)
            }
            if (!isBuilding(tileOf(tx, ty + 1))) {
                for (dx in 1..s) setPx(bx + dx, by + s, bldgShadow)
            }
        }
    }
    for (ty in 0 until map.height) {
        for (tx in 0 until map.width) {
            val ch = tileOf(tx, ty)
            if (!isBuilding(ch)) continue
            val idx = ty * map.width + tx
            val baseCol = when {
                roofBase[idx] != 0 -> roofBase[idx]
                ch == 'R' -> 0xFF6B4C43.toInt()
                ch == 'B' -> 0xFF425E6E.toInt()
                else -> 0xFF4E5666.toInt()
            }
            val hiCol = when {
                roofHi[idx] != 0 -> roofHi[idx]
                ch == 'R' -> 0xFF8C665A.toInt()
                ch == 'B' -> 0xFF5E8296.toInt()
                else -> 0xFF6D788C.toInt()
            }
            fillTile(tx, ty, baseCol)
            val bx = tx * s
            val by = ty * s
            val sameN = isBuilding(tileOf(tx, ty - 1))
            val sameS = isBuilding(tileOf(tx, ty + 1))
            val sameW = isBuilding(tileOf(tx - 1, ty))
            val sameE = isBuilding(tileOf(tx + 1, ty))
            // NW roof highlight ridge
            if (!sameN) for (dx in 0 until s) setPx(bx + dx, by + 1, hiCol)
            if (!sameW) for (dy in 0 until s) setPx(bx + 1, by + dy, hiCol)
            // Crisp dark exterior footprint outline
            if (!sameN) for (dx in 0 until s) setPx(bx + dx, by, bldgOutline)
            if (!sameS) for (dx in 0 until s) setPx(bx + dx, by + s - 1, bldgOutline)
            if (!sameW) for (dy in 0 until s) setPx(bx, by + dy, bldgOutline)
            if (!sameE) for (dy in 0 until s) setPx(bx + s - 1, by + dy, bldgOutline)
        }
    }

    val bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
    bmp.setPixels(pixels, 0, bw, 0, 0, bw, bh)
    return bmp.asImageBitmap()
}
