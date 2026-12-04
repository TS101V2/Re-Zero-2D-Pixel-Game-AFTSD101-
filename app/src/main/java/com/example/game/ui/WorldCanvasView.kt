package com.example.game.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.engine.GameEngine
import com.example.game.graphics.PixelArtSprites
import com.example.game.graphics.WorldMaps
import com.example.game.model.EnemyArchetype
import com.example.game.model.PropType
import com.example.game.model.TimePhase
import com.example.game.model.WeatherType
import com.example.game.model.WorldProp
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun WorldCanvasView(
    engine: GameEngine,
    modifier: Modifier = Modifier
) {
    val frameTick by engine.frameTick.collectAsStateWithLifecycle()
    val hud by engine.hudState.collectAsStateWithLifecycle()

    val labelPaint = remember {
        Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = 24f
            isAntiAlias = true
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
            setShadowLayer(4f, 0f, 2f, android.graphics.Color.BLACK)
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            @Suppress("UNUSED_VARIABLE")
            val tick = frameTick

            val map = WorldMaps.getMap(engine.currentMapId)
            val viewW = size.width
            val viewH = size.height
            // Landscape-tuned zoom for 32x32 HD pixel tiles (shows rich village vistas cleanly)
            val zoom = (minOf(viewW, viewH) / 360f).coerceIn(1.8f, 3.6f)

            val visibleWorldW = viewW / zoom
            val visibleWorldH = viewH / zoom

            val shakeX = if (engine.screenShakeTimer > 0f) (Random.nextFloat() - 0.5f) * engine.screenShakeMag * 2f else 0f
            val shakeY = if (engine.screenShakeTimer > 0f) (Random.nextFloat() - 0.5f) * engine.screenShakeMag * 2f else 0f

            val rawCamX = engine.player.x - visibleWorldW / 2f
            val rawCamY = engine.player.y - visibleWorldH / 2f
            val camX = if (map.worldWidth > visibleWorldW) {
                rawCamX.coerceIn(0f, map.worldWidth - visibleWorldW)
            } else {
                (map.worldWidth - visibleWorldW) / 2f
            } + shakeX
            val camY = if (map.worldHeight > visibleWorldH) {
                rawCamY.coerceIn(0f, map.worldHeight - visibleWorldH)
            } else {
                (map.worldHeight - visibleWorldH) / 2f
            } + shakeY

            // Deep twilight backdrop behind map borders
            drawRect(Color(0xFF0A0812))

            val tileAnimFrame = (engine.worldAnimTime * 3.5f).toInt()
            val tileSize = map.tileSize
            val tileSizeInt = tileSize.toInt()

            withTransform({
                scale(zoom, zoom, pivot = Offset.Zero)
                translate(-camX, -camY)
            }) {
                // 1. 32x32 HD Tilemap Layer with subtle organic variation
                val startTx = ((camX / tileSize).toInt() - 1).coerceIn(0, map.width - 1)
                val endTx = (((camX + visibleWorldW) / tileSize).toInt() + 1).coerceIn(0, map.width - 1)
                val startTy = ((camY / tileSize).toInt() - 1).coerceIn(0, map.height - 1)
                val endTy = (((camY + visibleWorldH) / tileSize).toInt() + 1).coerceIn(0, map.height - 1)

                for (ty in startTy..endTy) {
                    for (tx in startTx..endTx) {
                        val ch = map.tileCharAt(tx, ty)
                        val tileId = map.tileIdForChar(ch)
                        val variant = (tx * 7 + ty * 13) and 3
                        val bmp = PixelArtSprites.getTile(tileId, tileAnimFrame, variant)
                        drawImage(
                            image = bmp,
                            dstOffset = IntOffset((tx * tileSize).toInt(), (ty * tileSize).toInt()),
                            dstSize = IntSize(tileSizeInt, tileSizeInt),
                            filterQuality = FilterQuality.None
                        )
                    }
                }

                // 2. Ground Portals (drawn beneath characters/stalls)
                val mapProps = engine.props.filter { it.mapId == engine.currentMapId }
                for (prop in mapProps) {
                    if (prop.type == PropType.DOOR_PORTAL) {
                        drawPortalMarker(prop, engine.worldAnimTime)
                    }
                }

                // 3. Y-Sorted 2.5D Layer (Stalls, Potted Plants, Benches, Chests, NPCs, Enemies, Player)
                data class RenderEntry(val sortY: Float, val draw: DrawScope.() -> Unit)
                val renderList = ArrayList<RenderEntry>(64)

                for (prop in mapProps) {
                    if (prop.type == PropType.DOOR_PORTAL) continue
                    val p = prop
                    renderList.add(RenderEntry(p.y) {
                        drawSpriteProp(p, tileAnimFrame)
                    })
                }

                for (npc in engine.npcs) {
                    if (npc.mapId != engine.currentMapId) continue
                    val n = npc
                    renderList.add(RenderEntry(n.y) {
                        val frame = (n.animTime * 6f).toInt()
                        val bmp = PixelArtSprites.getNpcFrame(n.id, n.facing, n.isMoving, frame)
                        drawImage(
                            image = bmp,
                            dstOffset = IntOffset((n.x - 23f).toInt(), (n.y - 42f).toInt()),
                            dstSize = IntSize(46, 46),
                            filterQuality = FilterQuality.None
                        )
                        drawContext.canvas.nativeCanvas.save()
                        drawContext.canvas.nativeCanvas.scale(0.35f, 0.35f, n.x, n.y - 43f)
                        labelPaint.color = android.graphics.Color.argb(240, 248, 240, 255)
                        drawContext.canvas.nativeCanvas.drawText(
                            n.id.effectiveDisplayName(hud.emiliaNameKnown),
                            n.x,
                            n.y - 43f,
                            labelPaint
                        )
                        drawContext.canvas.nativeCanvas.restore()
                    })
                }

                for (enemy in engine.enemies) {
                    if (enemy.mapId != engine.currentMapId || enemy.defeated) continue
                    val e = enemy
                    renderList.add(RenderEntry(e.y) {
                        val isWindup = e.attackWindup > 0f
                        val frame = if (isWindup) (e.animTime * 11f).toInt() else (e.animTime * 7f).toInt()
                        val bmp = PixelArtSprites.getEnemyFrame(
                            e.archetype,
                            e.facing,
                            e.hurtTimer > 0f,
                            isWindup,
                            frame
                        )
                        drawImage(
                            image = bmp,
                            dstOffset = IntOffset((e.x - 23f).toInt(), (e.y - 42f).toInt()),
                            dstSize = IntSize(46, 46),
                            filterQuality = FilterQuality.None
                        )
                        if (e.hp < e.maxHp || e.archetype == EnemyArchetype.ELSA_BOSS) {
                            val ratio = (e.hp.toFloat() / e.maxHp).coerceIn(0f, 1f)
                            drawRect(Color(0xCC140E1C), Offset(e.x - 14f, e.y - 46f), Size(28f, 3.5f))
                            drawRect(
                                if (e.archetype == EnemyArchetype.ELSA_BOSS) Color(0xFFA855F7) else Color(0xFFE0485A),
                                Offset(e.x - 14f, e.y - 46f),
                                Size(28f * ratio, 3.5f)
                            )
                        }
                    })
                }

                val p = engine.player
                renderList.add(RenderEntry(p.y) {
                    val frame = if (p.animState == com.example.game.model.AnimState.ATTACK) {
                        val progress = 1f - (p.attackAnimTimer / 0.28f).coerceIn(0f, 1f)
                        (progress * 3.99f).toInt().coerceIn(0, 3)
                    } else {
                        (p.animTime * 8f).toInt()
                    }
                    val bmp = PixelArtSprites.getPlayerFrame(p.activeCharacter, p.facing, p.animState, frame)
                    if (p.animState == com.example.game.model.AnimState.DODGE) {
                        drawImage(
                            image = bmp,
                            dstOffset = IntOffset(
                                (p.x - 23f - p.facing.dx * 8f).toInt(),
                                (p.y - 42f - p.facing.dy * 8f).toInt()
                            ),
                            dstSize = IntSize(46, 46),
                            alpha = 0.34f,
                            filterQuality = FilterQuality.None
                        )
                    }
                    if (p.isBlocking) {
                        drawCircle(
                            color = Color(0x777BE3FF),
                            radius = 22f,
                            center = Offset(p.x, p.y - 16f),
                            style = Stroke(width = 2.4f)
                        )
                    }
                    drawImage(
                        image = bmp,
                        dstOffset = IntOffset((p.x - 23f).toInt(), (p.y - 42f).toInt()),
                        dstSize = IntSize(46, 46),
                        filterQuality = FilterQuality.None
                    )
                })

                renderList.sortBy { it.sortY }
                renderList.forEach { it.draw(this) }

                // 4. Combat Effects & Floating Damage Numbers
                for (ef in engine.effects) {
                    val alpha = (ef.life / ef.maxLife).coerceIn(0f, 1f)
                    val baseCol = Color(ef.colorHex).copy(alpha = alpha)
                    when (ef.kind) {
                        "slash" -> {
                            val deg = Math.toDegrees(ef.angle.toDouble()).toFloat()
                            drawArc(
                                color = baseCol,
                                startAngle = deg - 62f,
                                sweepAngle = 124f,
                                useCenter = false,
                                topLeft = Offset(ef.x - ef.radius, ef.y - ef.radius),
                                size = Size(ef.radius * 2f, ef.radius * 2f),
                                style = Stroke(width = 7.2f)
                            )
                            drawArc(
                                color = Color.White.copy(alpha = alpha * 0.92f),
                                startAngle = deg - 48f,
                                sweepAngle = 96f,
                                useCenter = false,
                                topLeft = Offset(ef.x - ef.radius * 0.92f, ef.y - ef.radius * 0.92f),
                                size = Size(ef.radius * 1.84f, ef.radius * 1.84f),
                                style = Stroke(width = 2.6f)
                            )
                        }
                        "ice" -> {
                            val r = ef.radius * 0.55f
                            val tipX = ef.x + cos(ef.angle) * r
                            val tipY = ef.y + sin(ef.angle) * r
                            val backX = ef.x - cos(ef.angle) * r * 0.8f
                            val backY = ef.y - sin(ef.angle) * r * 0.8f
                            val perpX = -sin(ef.angle) * r * 0.42f
                            val perpY = cos(ef.angle) * r * 0.42f
                            val shard = Path().apply {
                                moveTo(tipX, tipY)
                                lineTo(ef.x + perpX, ef.y + perpY)
                                lineTo(backX, backY)
                                lineTo(ef.x - perpX, ef.y - perpY)
                                close()
                            }
                            drawPath(shard, color = baseCol)
                            drawPath(shard, color = Color.White.copy(alpha = alpha * 0.9f), style = Stroke(width = 1.6f))
                            drawCircle(color = Color.White.copy(alpha = alpha * 0.7f), radius = r * 0.25f, center = Offset(ef.x, ef.y))
                        }
                        "wind" -> {
                            val deg = Math.toDegrees(ef.angle.toDouble()).toFloat() + (1f - alpha) * 140f
                            val r = ef.radius * 0.78f
                            drawArc(
                                color = baseCol,
                                startAngle = deg - 50f,
                                sweepAngle = 100f,
                                useCenter = false,
                                topLeft = Offset(ef.x - r, ef.y - r),
                                size = Size(r * 2f, r * 2f),
                                style = Stroke(width = 3.2f)
                            )
                            drawArc(
                                color = Color.White.copy(alpha = alpha * 0.85f),
                                startAngle = deg + 130f,
                                sweepAngle = 100f,
                                useCenter = false,
                                topLeft = Offset(ef.x - r * 0.75f, ef.y - r * 0.75f),
                                size = Size(r * 1.5f, r * 1.5f),
                                style = Stroke(width = 2.0f)
                            )
                        }
                        "yin", "water", "ring" -> {
                            val curR = ef.radius * (1.15f - alpha * 0.25f)
                            drawCircle(
                                color = baseCol.copy(alpha = alpha * 0.32f),
                                radius = curR,
                                center = Offset(ef.x, ef.y)
                            )
                            drawCircle(
                                color = baseCol,
                                radius = curR,
                                center = Offset(ef.x, ef.y),
                                style = Stroke(width = 2.8f)
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = alpha * 0.75f),
                                radius = curR * 0.65f,
                                center = Offset(ef.x, ef.y),
                                style = Stroke(width = 1.4f)
                            )
                        }
                        "spark" -> {
                            for (i in 0 until 6) {
                                val a = i * 1.047f + ef.life * 6f
                                drawLine(
                                    color = baseCol,
                                    start = Offset(ef.x, ef.y),
                                    end = Offset(ef.x + cos(a) * ef.radius, ef.y + sin(a) * ef.radius),
                                    strokeWidth = 2.4f
                                )
                            }
                        }
                        "text" -> {
                            drawContext.canvas.nativeCanvas.save()
                            drawContext.canvas.nativeCanvas.scale(0.40f, 0.40f, ef.x, ef.y)
                            labelPaint.color = android.graphics.Color.argb(
                                (alpha * 255).toInt(),
                                ((ef.colorHex shr 16) and 0xFF).toInt(),
                                ((ef.colorHex shr 8) and 0xFF).toInt(),
                                (ef.colorHex and 0xFF).toInt()
                            )
                            drawContext.canvas.nativeCanvas.drawText(ef.label, ef.x, ef.y, labelPaint)
                            drawContext.canvas.nativeCanvas.restore()
                        }
                    }
                }

                // 5. Weather Particles in World Space (Pollen motes, Rain, Mana Snow)
                for (wp in engine.weatherParticles) {
                    when (hud.weather) {
                        WeatherType.LIGHT_RAIN, WeatherType.HEAVY_RAIN -> {
                            drawLine(
                                color = Color(0xAA9ED8FF),
                                start = Offset(wp.x, wp.y),
                                end = Offset(wp.x - 3f, wp.y + 10f),
                                strokeWidth = 1.2f
                            )
                        }
                        WeatherType.MANA_SNOW -> {
                            drawCircle(
                                color = Color(0xCCBCEEFF).copy(alpha = wp.alpha),
                                radius = wp.size * 0.9f,
                                center = Offset(wp.x, wp.y)
                            )
                        }
                        else -> {
                            val pulse = 0.5f + 0.5f * sin(engine.worldAnimTime * 3f + wp.x)
                            drawCircle(
                                color = Color(0xFFFFE599).copy(alpha = wp.alpha * pulse * 0.65f),
                                radius = wp.size * 0.7f,
                                center = Offset(wp.x, wp.y)
                            )
                        }
                    }
                }

                // 6. Warm Point Light Halos (always subtle glow on fires/crystals, stronger at Dusk/Night/Interior)
                val isDark = map.isInterior || hud.timePhase == TimePhase.DUSK || hud.timePhase == TimePhase.NIGHT
                val lightAlphaScale = if (isDark) 1f else 0.42f
                for (prop in mapProps) {
                    if (prop.type == PropType.TORCH || prop.type == PropType.LANTERN || prop.type == PropType.CAMPFIRE || prop.type == PropType.SAVE_CRYSTAL) {
                        val flicker = 1f + 0.08f * sin(engine.worldAnimTime * 8f + prop.x)
                        val baseColor = if (prop.type == PropType.SAVE_CRYSTAL) Color(0xFF7BE3FF) else Color(0xFFFFB347)
                        val lightRadius = if (isDark) 72f * flicker else 46f * flicker
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(baseColor.copy(alpha = 0.34f * lightAlphaScale), Color.Transparent),
                                center = Offset(prop.x, prop.y - 6f),
                                radius = lightRadius
                            ),
                            radius = lightRadius,
                            center = Offset(prop.x, prop.y - 6f)
                        )
                    }
                }
            }

            // 7. Golden-Hour / Day-Night Atmospheric Grading & Diagonal Sunbeams
            if (!map.isInterior && (hud.timePhase == TimePhase.MORNING || hud.timePhase == TimePhase.AFTERNOON)) {
                drawRect(
                    Brush.linearGradient(
                        colors = listOf(Color(0x1FFFD47A), Color.Transparent, Color(0x14FF9F5A)),
                        start = Offset.Zero,
                        end = Offset(viewW, viewH)
                    )
                )
                // Subtle Octopath-style diagonal golden sunbeams from top-left
                val beamAlpha = if (hud.timePhase == TimePhase.MORNING) 0.075f else 0.055f
                for (i in 0..2) {
                    val xStart = viewW * (0.08f + i * 0.28f)
                    val path = Path().apply {
                        moveTo(xStart, 0f)
                        lineTo(xStart + viewW * 0.12f, 0f)
                        lineTo(xStart + viewW * 0.34f, viewH)
                        lineTo(xStart + viewW * 0.18f, viewH)
                        close()
                    }
                    drawPath(
                        path = path,
                        brush = Brush.verticalGradient(
                            listOf(Color(0xFFFFE59E).copy(alpha = beamAlpha), Color.Transparent)
                        )
                    )
                }
            } else {
                val tint = when {
                    map.isInterior -> Color(0x2E120C1E)
                    hud.timePhase == TimePhase.DUSK -> Color(0x3D7A3142)
                    else -> Color(0x680B0B24)
                }
                drawRect(tint)
            }

            if (hud.weather == WeatherType.FOG) {
                drawRect(Color(0x2AD8DCE8))
            }

            // Soft framing vignette for premium RPG polish
            drawRect(
                Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color(0x4D080610)),
                    center = Offset(viewW / 2f, viewH / 2f),
                    radius = maxOf(viewW, viewH) * 0.78f
                )
            )
        }
    }
}

private fun DrawScope.drawPortalMarker(prop: WorldProp, animTime: Float) {
    val pulse = 0.55f + 0.35f * sin(animTime * 4f)
    drawCircle(
        color = Color(0xFF7BE3FF).copy(alpha = pulse * 0.38f),
        radius = 14f,
        center = Offset(prop.x, prop.y)
    )
    drawCircle(
        color = Color(0xFFE9C46A).copy(alpha = pulse),
        radius = 10f,
        center = Offset(prop.x, prop.y),
        style = Stroke(width = 1.8f)
    )
}

private fun DrawScope.drawSpriteProp(prop: WorldProp, animFrame: Int) {
    val bmp = PixelArtSprites.getPropSprite(prop.type, prop.opened, animFrame)
    val (w, h, offX, offY) = when (prop.type) {
        PropType.BUILDING_RED_INN, PropType.BUILDING_BLUE_SHOP, PropType.BUILDING_MANOR ->
            QuadSize(204, 178, 102f, 162f)
        PropType.FOUNTAIN_PLAZA ->
            QuadSize(144, 144, 72f, 104f)
        PropType.TREE_LUSH ->
            QuadSize(92, 116, 46f, 104f)
        PropType.STALL_ABBLE, PropType.STALL_POTION ->
            QuadSize(84, 64, 42f, 54f)
        else ->
            QuadSize(38, 38, 19f, 30f)
    }
    drawImage(
        image = bmp,
        dstOffset = IntOffset((prop.x - offX).toInt(), (prop.y - offY).toInt()),
        dstSize = IntSize(w, h),
        filterQuality = FilterQuality.None
    )
}

private data class QuadSize(val w: Int, val h: Int, val offX: Float, val offY: Float)

