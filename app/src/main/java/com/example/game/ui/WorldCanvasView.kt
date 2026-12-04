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
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.engine.GameEngine
import com.example.game.graphics.PixelArtSprites
import com.example.game.graphics.SpriteImageLoader
import com.example.game.graphics.WorldMaps
import com.example.game.model.AnimState
import com.example.game.model.CombatActionState
import com.example.game.model.Direction8
import com.example.game.model.EnemyArchetype
import com.example.game.model.NpcId
import com.example.game.model.PlayableCharacterId
import com.example.game.model.PropType
import com.example.game.model.TimePhase
import com.example.game.model.WeatherType
import com.example.game.model.WorldProp
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun WorldCanvasView(
    engine: GameEngine,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    remember(context) { PixelArtSprites.init(context.resources); true }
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
                        drawSpriteProp(p, tileAnimFrame, engine.worldAnimTime)
                    })
                }

                for (npc in engine.npcs) {
                    if (npc.mapId != engine.currentMapId) continue
                    val n = npc
                    renderList.add(RenderEntry(n.y) {
                        val npcState = if (n.isMoving) AnimState.WALK else AnimState.IDLE
                        val frame = (n.animTime * 6f).toInt()
                        val animFrames = PixelArtSprites.getNpcAnimFrames(n.id)
                        val spriteImg = animFrames?.let {
                            when (npcState) {
                                AnimState.WALK -> if ((frame and 1) == 0) it.runA else it.runB
                                else -> it.idle
                            }
                        }
                        val fallbackBmp = if (spriteImg == null) PixelArtSprites.getNpcFrame(n.id, n.facing, n.isMoving, frame) else null
                        val targetH = when (n.id) {
                            NpcId.PUCK -> 28f
                            NpcId.PLUM, NpcId.BEATRICE -> 40f
                            NpcId.ROM -> 56f
                            NpcId.REINHARD -> 50f
                            else -> 48f
                        }
                        drawCharacterSprite(
                            x = n.x,
                            y = n.y,
                            facing = n.facing,
                            animState = npcState,
                            animTime = n.animTime,
                            attackProgress = 0f,
                            isHurt = false,
                            isBlocking = false,
                            spriteImg = spriteImg,
                            hasMultiFrame = animFrames?.isMultiFrame == true,
                            fallbackBitmap = fallbackBmp,
                            targetHeight = targetH,
                            isFloating = n.id == NpcId.PUCK
                        )
                        drawContext.canvas.nativeCanvas.save()
                        drawContext.canvas.nativeCanvas.scale(0.35f, 0.35f, n.x, n.y - targetH - 4f)
                        labelPaint.color = android.graphics.Color.argb(240, 248, 240, 255)
                        drawContext.canvas.nativeCanvas.drawText(
                            n.id.effectiveDisplayName(hud.emiliaNameKnown),
                            n.x,
                            n.y - targetH - 4f,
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
                        val frame = if (isWindup) (e.animTime * 11f).toInt() else (e.animTime * 8f).toInt()
                        val eState = when {
                            e.hurtTimer > 0f -> AnimState.HURT
                            isWindup -> AnimState.ATTACK
                            else -> AnimState.WALK
                        }
                        val atkProg = if (isWindup) (1f - (e.attackWindup / 0.45f).coerceIn(0f, 1f)) else 0f
                        val animFrames = PixelArtSprites.getEnemyAnimFrames(e.archetype)
                        val spriteImg = animFrames?.let {
                            when (eState) {
                                AnimState.ATTACK -> it.attack
                                AnimState.WALK -> if ((frame and 1) == 0) it.runA else it.runB
                                else -> it.idle
                            }
                        }
                        val fallbackBmp = if (spriteImg == null) {
                            PixelArtSprites.getEnemyFrame(e.archetype, e.facing, e.hurtTimer > 0f, isWindup, frame)
                        } else null
                        val targetH = when (e.archetype) {
                            EnemyArchetype.WOLGARM_PUP -> 42f
                            EnemyArchetype.SLUM_BRUTE -> 54f
                            else -> 48f
                        }
                        drawCharacterSprite(
                            x = e.x,
                            y = e.y,
                            facing = e.facing,
                            animState = eState,
                            animTime = e.animTime,
                            attackProgress = atkProg,
                            isHurt = e.hurtTimer > 0f,
                            isBlocking = false,
                            spriteImg = spriteImg,
                            hasMultiFrame = animFrames?.isMultiFrame == true,
                            fallbackBitmap = fallbackBmp,
                            targetHeight = targetH
                        )
                        if (e.hp < e.maxHp || e.archetype == EnemyArchetype.ELSA_BOSS) {
                            val ratio = (e.hp.toFloat() / e.maxHp).coerceIn(0f, 1f)
                            val barY = e.y - targetH - 4f
                            drawRect(Color(0xCC140E1C), Offset(e.x - 14f, barY), Size(28f, 3.5f))
                            drawRect(
                                if (e.archetype == EnemyArchetype.ELSA_BOSS) Color(0xFFA855F7) else Color(0xFFE0485A),
                                Offset(e.x - 14f, barY),
                                Size(28f * ratio, 3.5f)
                            )
                        }
                    })
                }

                val p = engine.player
                renderList.add(RenderEntry(p.y) {
                    val poseIdx = engine.combatController.resolvePlayerPoseIndex(p)
                    val atkProg = when (p.combatActionState) {
                        CombatActionState.ATTACK_WINDUP -> 0.16f
                        CombatActionState.ATTACK_STRIKE -> 0.55f
                        CombatActionState.ATTACK_RECOVERY -> 0.88f
                        else -> if (p.animState == AnimState.ATTACK) 1f - (p.attackAnimTimer / 0.28f).coerceIn(0f, 1f) else 0f
                    }
                    val frame = if (p.animState == AnimState.ATTACK) (atkProg * 3.99f).toInt().coerceIn(0, 3) else (p.animTime * 8f).toInt()
                    val animFrames = PixelArtSprites.getPlayerAnimFrames(p.activeCharacter)
                    val spriteImg = animFrames?.let {
                        when (poseIdx) {
                            3 -> it.attack
                            1 -> it.runA
                            2 -> it.runB
                            else -> it.idle
                        }
                    }
                    val fallbackBmp = if (spriteImg == null) {
                        PixelArtSprites.getPlayerFrame(p.activeCharacter, p.facing, p.animState, frame)
                    } else null
                    val targetH = if (p.activeCharacter == PlayableCharacterId.BEATRICE) 42f else 48f
                    drawCharacterSprite(
                        x = p.x,
                        y = p.y,
                        facing = p.facing,
                        animState = p.animState,
                        animTime = p.animTime,
                        attackProgress = atkProg,
                        isHurt = p.hurtTimer > 0f,
                        isBlocking = p.isBlocking,
                        spriteImg = spriteImg,
                        hasMultiFrame = animFrames?.isMultiFrame == true,
                        fallbackBitmap = fallbackBmp,
                        targetHeight = targetH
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

private fun DrawScope.drawCharacterSprite(
    x: Float,
    y: Float,
    facing: Direction8,
    animState: AnimState,
    animTime: Float,
    attackProgress: Float,
    isHurt: Boolean,
    isBlocking: Boolean,
    spriteImg: SpriteImageLoader.LoadedSprite?,
    hasMultiFrame: Boolean,
    fallbackBitmap: ImageBitmap?,
    targetHeight: Float,
    isFloating: Boolean = false
) {
    // 1. Grounded elliptical shadow
    val shadowW = if (animState == AnimState.DODGE) targetHeight * 0.42f else targetHeight * 0.56f
    drawOval(
        color = Color(0x66080510),
        topLeft = Offset(x - shadowW / 2f, y - 4f),
        size = Size(shadowW, 8.5f)
    )

    if (spriteImg == null) {
        if (fallbackBitmap != null) {
            drawImage(
                image = fallbackBitmap,
                dstOffset = IntOffset((x - 23f).toInt(), (y - 42f).toInt()),
                dstSize = IntSize(46, 46),
                filterQuality = FilterQuality.None
            )
        }
        return
    }

    val aspect = spriteImg.widthPx.toFloat() / spriteImg.heightPx.coerceAtLeast(1).toFloat()
    val drawW = targetHeight * aspect
    val wantsRight = when {
        facing.dx > 0.1f -> true
        facing.dx < -0.1f -> false
        else -> spriteImg.defaultFacesRight
    }
    val mirrorX = wantsRight != spriteImg.defaultFacesRight

    var offsetX = 0f
    var offsetY = if (isFloating) -4f - 2.5f * sin(animTime * 4.5f) else 0f
    var scaleX = 1f
    var scaleY = 1f
    var tiltDeg = 0f

    when (animState) {
        AnimState.IDLE -> {
            val breath = sin(animTime * 3.8f)
            scaleY = 1f + 0.02f * breath
            scaleX = 1f - 0.012f * breath
        }
        AnimState.WALK, AnimState.RUN -> {
            val freq = if (animState == AnimState.RUN) 16f else 10.5f
            val hop = abs(sin(animTime * freq))
            if (hasMultiFrame) {
                // Genuine multi-frame strips already animate leg/arm stride cleanly; keep vertical bounce crisp & subtle
                offsetY -= hop * (if (animState == AnimState.RUN) 2.1f else 1.1f)
            } else {
                offsetY -= hop * (if (animState == AnimState.RUN) 4.2f else 2.6f)
                tiltDeg = sin(animTime * freq) * (if (animState == AnimState.RUN) 5.5f else 3.2f)
            }
            if (animState == AnimState.RUN && hop < 0.35f) {
                drawCircle(
                    color = Color(0x55E8DFC8),
                    radius = 3.2f,
                    center = Offset(x - facing.dx * 8f, y - 1f)
                )
            }
        }
        AnimState.ATTACK -> {
            val lunge = when {
                attackProgress < 0.22f -> -2.5f
                attackProgress < 0.58f -> 7.0f
                attackProgress < 0.84f -> 4.0f
                else -> 1.0f
            }
            if (!hasMultiFrame) {
                val leanDir = if (wantsRight) 1f else -1f
                tiltDeg = when {
                    attackProgress < 0.22f -> -7f * leanDir
                    attackProgress < 0.58f -> 9.5f * leanDir
                    attackProgress < 0.84f -> 4.5f * leanDir
                    else -> 0f
                }
            }
            offsetX += facing.dx * lunge
            offsetY += facing.dy * lunge - 1.2f
            scaleX = 1.04f
            scaleY = 1.03f
        }
        AnimState.DODGE -> {
            val leanDir = if (wantsRight) 1f else -1f
            tiltDeg = 10f * leanDir
            offsetY -= 2.5f
            withTransform({
                translate(x - facing.dx * 9f, y - facing.dy * 9f + offsetY)
                scale(if (mirrorX) -1f else 1f, 1f, pivot = Offset.Zero)
                rotate(tiltDeg, pivot = Offset(0f, -targetHeight * 0.45f))
            }) {
                drawImage(
                    image = spriteImg.bitmap,
                    dstOffset = IntOffset((-drawW / 2f).toInt(), (-targetHeight).toInt()),
                    dstSize = IntSize(drawW.toInt(), targetHeight.toInt()),
                    alpha = 0.35f,
                    colorFilter = ColorFilter.tint(Color(0x997BE3FF), BlendMode.SrcAtop),
                    filterQuality = FilterQuality.None
                )
            }
        }
        AnimState.HURT, AnimState.DEAD -> {
            offsetX += if (((animTime * 40f).toInt() % 2) == 0) -2.2f else 2.2f
            tiltDeg = if (wantsRight) -9f else 9f
        }
        AnimState.INTERACT -> {
            val nod = sin(animTime * 8f)
            offsetY -= abs(nod) * 1.5f
            tiltDeg = if (wantsRight) 4f else -4f
        }
    }

    if (isBlocking) {
        drawCircle(
            color = Color(0x777BE3FF),
            radius = targetHeight * 0.48f,
            center = Offset(x, y - targetHeight * 0.45f),
            style = Stroke(width = 2.4f)
        )
    }

    val hurtFilter = if (isHurt) ColorFilter.tint(Color(0x88FF3850), BlendMode.SrcAtop) else null

    withTransform({
        translate(x + offsetX, y + offsetY)
        scale(if (mirrorX) -scaleX else scaleX, scaleY, pivot = Offset.Zero)
        rotate(tiltDeg, pivot = Offset(0f, -targetHeight * 0.45f))
    }) {
        drawImage(
            image = spriteImg.bitmap,
            dstOffset = IntOffset((-drawW / 2f).toInt(), (-targetHeight).toInt()),
            dstSize = IntSize(drawW.toInt(), targetHeight.toInt()),
            colorFilter = hurtFilter,
            filterQuality = FilterQuality.None
        )
    }
}

private fun DrawScope.drawSpriteProp(prop: WorldProp, animFrame: Int, worldAnimTime: Float) {
    val spriteImg = PixelArtSprites.getPropSpriteImage(prop.type, prop.angle, prop.variant)
    if (spriteImg != null) {
        val aspect = spriteImg.widthPx.toFloat() / spriteImg.heightPx.coerceAtLeast(1).toFloat()
        val (targetH, ySink) = when (prop.type) {
            PropType.BUILDING_RED_INN, PropType.BUILDING_BLUE_SHOP -> 190f to 14f
            PropType.BUILDING_MANOR -> 208f to 14f
            PropType.FOUNTAIN_PLAZA -> 144f to 36f
            PropType.TREE_LUSH -> 132f to 14f
            PropType.STALL_ABBLE, PropType.STALL_POTION -> 76f to 12f
            else -> 40f to 6f
        }
        val drawW = targetH * aspect
        val shadowW = drawW * 0.72f
        val shadowH = if (prop.type == PropType.TREE_LUSH) 16f else 18f
        drawOval(
            color = Color(0x4D080510),
            topLeft = Offset(prop.x - shadowW / 2f, prop.y - shadowH / 2f + 4f),
            size = Size(shadowW, shadowH)
        )

        val swayDeg = if (prop.type == PropType.TREE_LUSH) {
            sin(worldAnimTime * 1.8f + prop.x * 0.05f) * 1.15f
        } else 0f

        val tint = if (prop.type == PropType.STALL_POTION) {
            ColorFilter.tint(Color(0x2236D6E8), BlendMode.SrcAtop)
        } else null

        withTransform({
            translate(prop.x, prop.y)
            scale(if (spriteImg.mirrorX) -1f else 1f, 1f, pivot = Offset.Zero)
            rotate(swayDeg, pivot = Offset.Zero)
        }) {
            drawImage(
                image = spriteImg.bitmap,
                dstOffset = IntOffset((-drawW / 2f).toInt(), (-targetH + ySink).toInt()),
                dstSize = IntSize(drawW.toInt(), targetH.toInt()),
                colorFilter = tint,
                filterQuality = FilterQuality.None
            )
        }

        // Animated water sparkle overlay on the Plaza Fountain
        if (prop.type == PropType.FOUNTAIN_PLAZA) {
            for (i in 0 until 4) {
                val a = worldAnimTime * 2.4f + i * 1.57f
                val pulse = 0.4f + 0.6f * abs(sin(a * 1.5f))
                drawCircle(
                    color = Color(0xFFD6FAFF).copy(alpha = pulse * 0.75f),
                    radius = 2.1f,
                    center = Offset(prop.x + cos(a) * 26f, prop.y - 32f + sin(a) * 10f)
                )
            }
        }
        return
    }

    val bmp = PixelArtSprites.getPropSprite(prop.type, prop.opened, animFrame)
    val (w, h, offX, offY) = QuadSize(38, 38, 19f, 30f)
    drawImage(
        image = bmp,
        dstOffset = IntOffset((prop.x - offX).toInt(), (prop.y - offY).toInt()),
        dstSize = IntSize(w, h),
        filterQuality = FilterQuality.None
    )
}

private data class QuadSize(val w: Int, val h: Int, val offX: Float, val offY: Float)

