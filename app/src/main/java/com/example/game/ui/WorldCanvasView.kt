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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.engine.GameBalance
import com.example.game.engine.GameEngine
import com.example.game.graphics.PixelArtSprites
import com.example.game.graphics.SpriteImageLoader
import com.example.game.graphics.WorldMaps
import com.example.game.model.AnimState
import com.example.game.model.CinematicActorRef
import com.example.game.model.CombatActionState
import com.example.game.model.Direction8
import com.example.game.model.EnemyArchetype
import com.example.game.model.EnemyRuntime
import com.example.game.model.MapId
import com.example.game.model.NpcId
import com.example.game.model.PlayableCharacterId
import com.example.game.model.PropType
import com.example.game.model.TelegraphLevel
import com.example.game.model.TimePhase
import com.example.game.model.WeatherType
import com.example.game.model.WorldProp
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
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
            val camCtrl = engine.cinematicDirector.camera
            // Hi-res landscape-tuned zoom clamped via GameBalance constants (multiplied by cinematic camera zoom when active)
            val baseZoom = (minOf(viewW, viewH) / 310f).coerceIn(
                GameBalance.CAMERA_ZOOM_MIN,
                GameBalance.CAMERA_ZOOM_MAX
            )
            val zoom = if (camCtrl.active) {
                (baseZoom * camCtrl.zoomMultiplier).coerceIn(
                    GameBalance.CAMERA_ZOOM_MIN * 0.72f,
                    GameBalance.CAMERA_ZOOM_MAX * 1.75f
                )
            } else {
                baseZoom
            }

            val visibleWorldW = viewW / zoom
            val visibleWorldH = viewH / zoom

            val activeShakeMag = maxOf(
                if (engine.screenShakeTimer > 0f) engine.screenShakeMag else 0f,
                if (camCtrl.active && camCtrl.shakeTimer > 0f) camCtrl.shakeMag else 0f
            )
            val shakeX = if (activeShakeMag > 0f) (Random.nextFloat() - 0.5f) * activeShakeMag * 2f else 0f
            val shakeY = if (activeShakeMag > 0f) (Random.nextFloat() - 0.5f) * activeShakeMag * 2f else 0f

            val focusX = if (camCtrl.active) camCtrl.focusX else engine.player.x
            val focusY = if (camCtrl.active) camCtrl.focusY else engine.player.y
            val rawCamX = focusX - visibleWorldW / 2f
            val rawCamY = focusY - visibleWorldH / 2f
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
            val liveEnemiesOnMap = engine.enemies.filter { it.mapId == engine.currentMapId && !it.defeated }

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
                        val variant = if (engine.currentMapId == MapId.KONBINI_STORE) {
                            when (ch) {
                                'W' -> when {
                                    ty == 1 && tx in 10..13 -> 3
                                    ty == 1 && tx in 3..4 -> 1
                                    ty == 1 && (tx == 8 || tx == 17) -> 2
                                    else -> 0
                                }
                                'G' -> if (tx == 5 || tx == 18) 1 else 0
                                'S' -> if (ty == 14 && tx in 10..13) 3 else ((tx + ty) and 1)
                                'p' -> if (ty == 16 && (tx % 4 == 1)) 0 else 1
                                else -> (tx + ty) and 1
                            }
                        } else {
                            (tx * 7 + ty * 13) and 3
                        }
                        val bmp = PixelArtSprites.getTile(tileId, tileAnimFrame, variant)
                        drawImage(
                            image = bmp,
                            dstOffset = IntOffset((tx * tileSize).toInt(), (ty * tileSize).toInt()),
                            dstSize = IntSize(tileSizeInt, tileSizeInt),
                            filterQuality = FilterQuality.None
                        )
                    }
                }

                // 2. Ground Rugs, Portals & Pounce Landing Shadows (frustum-culled for huge plaza performance)
                val camCenterX = camX + visibleWorldW * 0.5f
                val camCenterY = camY + visibleWorldH * 0.5f
                val cullHalfW = visibleWorldW * 0.65f + 220f
                val cullHalfH = visibleWorldH * 0.65f + 280f
                val mapProps = (engine.props + engine.cinematicDirector.tempProps).filter {
                    it.mapId == engine.currentMapId &&
                        abs(it.x - camCenterX) <= cullHalfW &&
                        abs(it.y - camCenterY) <= cullHalfH
                }
                for (prop in mapProps) {
                    if (prop.type == PropType.RUG_CARPET) {
                        val rugBmp = PixelArtSprites.getPropSprite(prop.type, prop.opened, tileAnimFrame)
                        drawImage(
                            image = rugBmp,
                            dstOffset = IntOffset((prop.x - 48f).toInt(), (prop.y - 32f).toInt()),
                            dstSize = IntSize(96, 64),
                            filterQuality = FilterQuality.None
                        )
                    } else if (prop.type == PropType.DOOR_PORTAL) {
                        val isTargetPortal = prop.id == hud.waypointPortalId && hud.waypointMapId == engine.currentMapId && hud.activeCinematic == null
                        drawPortalMarker(prop, engine.worldAnimTime, isTargetPortal)
                    }
                }
                for (enemy in liveEnemiesOnMap) {
                    if (enemy.hasPounceShadow) {
                        val pulse = 0.65f + 0.35f * abs(sin(engine.worldAnimTime * 14f))
                        drawOval(
                            color = Color(0x8814040C),
                            topLeft = Offset(enemy.pounceTargetX - 18f, enemy.pounceTargetY - 7f),
                            size = Size(36f, 14f)
                        )
                        drawOval(
                            color = Color(0xFFE03131).copy(alpha = pulse),
                            topLeft = Offset(enemy.pounceTargetX - 19f, enemy.pounceTargetY - 8f),
                            size = Size(38f, 16f),
                            style = Stroke(width = 1.6f)
                        )
                    }
                }

                // Subtle golden quest direction chevron around Subaru's feet when waypoint is active
                if (hud.waypointMapId == engine.currentMapId && hud.dialogue == null && hud.activeCinematic == null) {
                    val wdx = hud.waypointX - engine.player.x
                    val wdy = hud.waypointY - engine.player.y
                    val wDist = hypot(wdx, wdy)
                    if (wDist > 72f) {
                        val wAngle = atan2(wdy, wdx)
                        val orbitR = 24f + 2.2f * sin(engine.worldAnimTime * 5.2f)
                        val cx = engine.player.x + cos(wAngle) * orbitR
                        val cy = engine.player.y - 2f + sin(wAngle) * orbitR * 0.65f
                        val pulse = 0.68f + 0.32f * abs(sin(engine.worldAnimTime * 5.2f))
                        withTransform({
                            translate(cx, cy)
                            rotate(Math.toDegrees(wAngle.toDouble()).toFloat(), pivot = Offset.Zero)
                        }) {
                            val chev = Path().apply {
                                moveTo(7.5f, 0f)
                                lineTo(-4.5f, -5.0f)
                                lineTo(-1.8f, 0f)
                                lineTo(-4.5f, 5.0f)
                                close()
                            }
                            drawPath(chev, color = Color(0xFFFFD86B).copy(alpha = pulse))
                            drawPath(chev, color = Color(0xFF2B1904).copy(alpha = pulse * 0.9f), style = Stroke(width = 1.0f))
                        }
                    }
                }

                // 3. Y-Sorted 2.5D Layer (Props, NPCs, Enemies, Player)
                data class RenderEntry(val sortY: Float, val draw: DrawScope.() -> Unit)
                val renderList = ArrayList<RenderEntry>(96)

                for (prop in mapProps) {
                    if (prop.type == PropType.DOOR_PORTAL || prop.type == PropType.RUG_CARPET) continue
                    val p = prop
                    renderList.add(RenderEntry(p.y) {
                        drawSpriteProp(p, tileAnimFrame, engine.worldAnimTime)
                        if (p.shopId != null && hypot(p.x - engine.player.x, p.y - engine.player.y) <= 155f) {
                            val tagY = p.y - 68f
                            drawContext.canvas.nativeCanvas.save()
                            drawContext.canvas.nativeCanvas.scale(0.32f, 0.32f, p.x, tagY)
                            labelPaint.color = android.graphics.Color.argb(245, 255, 232, 140)
                            drawContext.canvas.nativeCanvas.drawText(
                                p.label.uppercase(),
                                p.x,
                                tagY,
                                labelPaint
                            )
                            drawContext.canvas.nativeCanvas.restore()
                        }
                    })
                }

                val hideEmiliaPreRescue = hud.loopCount == 1 && hud.currentArc == 1 && hud.storyStep < 6
                val inCinematic = hud.activeCinematic != null
                for (npc in engine.npcs) {
                    if (npc.mapId != engine.currentMapId) continue
                    val cinematicOv = engine.cinematicDirector.overrideFor(CinematicActorRef.Npc(npc.id))
                    if (hideEmiliaPreRescue && (npc.id == NpcId.EMILIA || npc.id == NpcId.PUCK) && !(inCinematic && cinematicOv != null)) continue
                    val n = npc
                    val isQuestTargetNpc = n.id == hud.waypointNpcId && hud.waypointMapId == engine.currentMapId && !inCinematic
                    renderList.add(RenderEntry(n.y) {
                        val npcState = cinematicOv?.animOverride ?: if (n.isMoving) AnimState.WALK else AnimState.IDLE
                        val walkFrame = (n.animTime * 5.6f).toInt()
                        val runFrame = (n.animTime * 9.5f).toInt()
                        val animFrames = PixelArtSprites.getNpcAnimFrames(n.id)
                        val spriteImg = animFrames?.let {
                            when (npcState) {
                                AnimState.ATTACK, AnimState.CAST -> it.attack
                                AnimState.RUN, AnimState.JUMP -> if ((runFrame and 1) == 0) it.runA else it.runB
                                AnimState.WALK -> if (it.walkFrames.isNotEmpty()) {
                                    it.walkFrames[walkFrame % it.walkFrames.size]
                                } else it.idle
                                else -> it.idle
                            }
                        }
                        val fallbackBmp = if (spriteImg == null) {
                            PixelArtSprites.getNpcFrame(n.id, n.facing, n.isMoving || npcState == AnimState.WALK, walkFrame)
                        } else null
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
                            attackProgress = if (npcState == AnimState.ATTACK) 0.5f else 0f,
                            isHurt = npcState == AnimState.HURT,
                            isBlocking = false,
                            spriteImg = spriteImg,
                            hasMultiFrame = animFrames?.isMultiFrame == true,
                            fallbackBitmap = fallbackBmp,
                            targetHeight = targetH,
                            isFloating = n.id == NpcId.PUCK,
                            tintHex = PixelArtSprites.getNpcTintHex(n.id),
                            alpha = cinematicOv?.alpha ?: 1f
                        )
                        drawContext.canvas.nativeCanvas.save()
                        drawContext.canvas.nativeCanvas.scale(0.35f, 0.35f, n.x, n.y - targetH - 4f)
                        labelPaint.color = if (isQuestTargetNpc) {
                            android.graphics.Color.argb(255, 255, 232, 130)
                        } else {
                            android.graphics.Color.argb(240, 248, 240, 255)
                        }
                        drawContext.canvas.nativeCanvas.drawText(
                            n.id.effectiveDisplayName(hud.emiliaNameKnown),
                            n.x,
                            n.y - targetH - 4f,
                            labelPaint
                        )
                        drawContext.canvas.nativeCanvas.restore()
                        val emote = cinematicOv?.emoteText
                        if (!emote.isNullOrBlank()) {
                            drawEmoteBadge(n.x, n.y - targetH - 22f, emote, engine.worldAnimTime, labelPaint)
                        } else if (isQuestTargetNpc && hud.dialogue == null) {
                            drawQuestBangBadge(n.x, n.y - targetH - 22f, engine.worldAnimTime, labelPaint)
                        }
                    })
                }

                for (enemy in liveEnemiesOnMap) {
                    val e = enemy
                    val cinematicOv = engine.cinematicDirector.overrideFor(CinematicActorRef.Enemy(e.id))
                    renderList.add(RenderEntry(e.y) {
                        val isWindup = e.attackWindup > 0f
                        val eState = cinematicOv?.animOverride ?: when {
                            e.hurtTimer > 0f || e.staggerTimer > 0f -> AnimState.HURT
                            isWindup -> AnimState.ATTACK
                            e.isSprinting -> AnimState.RUN
                            e.isMoving -> AnimState.WALK
                            else -> AnimState.IDLE
                        }
                        val walkFrame = (e.animTime * 6.0f).toInt()
                        val runFrame = (e.animTime * 9.5f).toInt()
                        val windupDenom = e.attackWindupMax.coerceAtLeast(0.18f)
                        val atkProg = if (isWindup) (1f - (e.attackWindup / windupDenom).coerceIn(0f, 1f)) else 0f
                        val animFrames = PixelArtSprites.getEnemyAnimFrames(e.archetype)
                        val spriteImg = animFrames?.let {
                            when (eState) {
                                AnimState.ATTACK, AnimState.CAST -> it.attack
                                AnimState.RUN, AnimState.JUMP -> if ((runFrame and 1) == 0) it.runA else it.runB
                                AnimState.WALK -> if (it.walkFrames.isNotEmpty()) {
                                    it.walkFrames[walkFrame % it.walkFrames.size]
                                } else it.idle
                                else -> it.idle
                            }
                        }
                        val fallbackBmp = if (spriteImg == null) {
                            PixelArtSprites.getEnemyFrame(
                                archetype = e.archetype,
                                facing = e.facing,
                                isHurt = e.hurtTimer > 0f || e.staggerTimer > 0f || eState == AnimState.HURT,
                                isAttacking = isWindup || eState == AnimState.ATTACK,
                                frameIndex = if (e.isSprinting || eState == AnimState.RUN) runFrame else walkFrame,
                                isMoving = e.isMoving || e.isSprinting || eState == AnimState.WALK || eState == AnimState.RUN
                            )
                        } else null
                        val targetH = when (e.archetype) {
                            EnemyArchetype.WOLGARM_PUP -> 42f
                            EnemyArchetype.WOLGARM_ALPHA -> 56f
                            EnemyArchetype.SLUM_BRUTE -> 54f
                            EnemyArchetype.ELSA_BOSS -> 51f
                            else -> 48f
                        }

                        if (!inCinematic) {
                            drawEnemyTelegraph(e, targetH, engine.worldAnimTime, labelPaint)
                        }

                        drawCharacterSprite(
                            x = e.x,
                            y = e.y,
                            facing = e.facing,
                            animState = eState,
                            animTime = e.animTime,
                            attackProgress = atkProg,
                            isHurt = e.hurtTimer > 0f || eState == AnimState.HURT,
                            isBlocking = false,
                            spriteImg = spriteImg,
                            hasMultiFrame = animFrames?.isMultiFrame == true,
                            fallbackBitmap = fallbackBmp,
                            targetHeight = targetH,
                            airborneZ = e.airborneZ,
                            tintHex = e.tintHex,
                            alpha = cinematicOv?.alpha ?: 1f
                        )

                        val isEliteThug = e.maxHp >= 1000 && e.archetype != EnemyArchetype.ELSA_BOSS
                        if (!inCinematic && (e.hp < e.maxHp || e.archetype == EnemyArchetype.ELSA_BOSS || e.archetype == EnemyArchetype.WOLGARM_ALPHA || isEliteThug)) {
                            val ratio = (e.hp.toFloat() / e.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val barW = when {
                                e.archetype == EnemyArchetype.ELSA_BOSS || e.archetype == EnemyArchetype.WOLGARM_ALPHA -> 36f
                                isEliteThug -> 38f
                                else -> 28f
                            }
                            val barH = if (isEliteThug) 4.4f else 3.6f
                            val barY = e.y - targetH - e.airborneZ - 6f
                            drawRect(Color(0xDD140E1C), Offset(e.x - barW / 2f - 0.8f, barY - 0.8f), Size(barW + 1.6f, barH + 1.6f))
                            drawRect(
                                when {
                                    e.archetype == EnemyArchetype.ELSA_BOSS -> Color(0xFFA855F7)
                                    e.archetype == EnemyArchetype.WOLGARM_ALPHA -> Color(0xFFFF8833)
                                    isEliteThug -> Color(0xFFD92B4B)
                                    else -> Color(0xFFE0485A)
                                },
                                Offset(e.x - barW / 2f, barY),
                                Size(barW * ratio, barH)
                            )
                            if (isEliteThug) {
                                drawRect(
                                    Color(0xFFFFD84D),
                                    Offset(e.x - barW / 2f - 0.8f, barY - 0.8f),
                                    Size(barW + 1.6f, barH + 1.6f),
                                    style = Stroke(width = 0.7f)
                                )
                                drawContext.canvas.nativeCanvas.save()
                                drawContext.canvas.nativeCanvas.scale(0.27f, 0.27f, e.x, barY - 2.5f)
                                labelPaint.color = android.graphics.Color.argb(248, 255, 224, 118)
                                drawContext.canvas.nativeCanvas.drawText("${e.name}  ${e.hp}/${e.maxHp}", e.x, barY - 2.5f, labelPaint)
                                drawContext.canvas.nativeCanvas.restore()
                            }
                        }

                        val emote = cinematicOv?.emoteText
                        if (!emote.isNullOrBlank()) {
                            drawEmoteBadge(e.x, e.y - targetH - e.airborneZ - 16f, emote, engine.worldAnimTime, labelPaint)
                        }

                        val taunt = e.tauntText
                        if (!inCinematic && e.tauntTimer > 0f && !taunt.isNullOrBlank()) {
                            drawTauntBubble(e.x, e.y - targetH - e.airborneZ - 14f, taunt, labelPaint)
                        }
                    })
                }

                // Render temporary cinematic actors spawned by CinematicDirector
                for (temp in engine.cinematicDirector.tempActors) {
                    val t = temp
                    renderList.add(RenderEntry(t.y) {
                        val animFrames = SpriteImageLoader.getCharacterAnimFrames(t.spriteKey)
                        val walkFrame = (t.animTime * 6.0f).toInt()
                        val runFrame = (t.animTime * 9.5f).toInt()
                        val spriteImg = animFrames?.let {
                            when (t.animState) {
                                AnimState.ATTACK, AnimState.CAST -> it.attack
                                AnimState.RUN, AnimState.JUMP -> if ((runFrame and 1) == 0) it.runA else it.runB
                                AnimState.WALK -> if (it.walkFrames.isNotEmpty()) {
                                    it.walkFrames[walkFrame % it.walkFrames.size]
                                } else it.idle
                                else -> it.idle
                            }
                        }
                        val fallbackBmp = if (spriteImg == null) {
                            PixelArtSprites.getRoleFrame(t.spriteKey, t.facing, t.animState, walkFrame)
                        } else null
                        val targetH = when {
                            t.spriteKey == "PUCK" -> 28f
                            t.spriteKey == "PLUM" || t.spriteKey == "BEATRICE" -> 40f
                            t.spriteKey == "ROM" -> 56f
                            t.spriteKey == "REINHARD" -> 50f
                            else -> 48f
                        }
                        drawCharacterSprite(
                            x = t.x,
                            y = t.y,
                            facing = t.facing,
                            animState = t.animState,
                            animTime = t.animTime,
                            attackProgress = if (t.animState == AnimState.ATTACK) 0.55f else 0f,
                            isHurt = t.animState == AnimState.HURT,
                            isBlocking = false,
                            spriteImg = spriteImg,
                            hasMultiFrame = animFrames?.isMultiFrame == true,
                            fallbackBitmap = fallbackBmp,
                            targetHeight = targetH,
                            isFloating = t.floating,
                            tintHex = t.tintHex,
                            alpha = t.alpha,
                            extraScale = t.scale
                        )
                        val emote = t.emoteText
                        if (!emote.isNullOrBlank()) {
                            drawEmoteBadge(t.x, t.y - targetH - 16f, emote, engine.worldAnimTime, labelPaint)
                        }
                    })
                }

                val p = engine.player
                // Living Royal Capital entities: diverse citizens, ground-dragon trading carriages, kid pickpockets
                if (engine.currentMapId == MapId.ROYAL_PLAZA) {
                    val cullLeft = camX - 180f
                    val cullRight = camX + viewW / zoom + 180f
                    val cullTop = camY - 140f
                    val cullBottom = camY + viewH / zoom + 140f

                    for (cit in engine.cityLifeController.citizens) {
                        if (cit.isIndoors) continue
                        if (cit.x !in cullLeft..cullRight || cit.y !in cullTop..cullBottom) continue
                        renderList.add(RenderEntry(cit.y) {
                            val frames = PixelArtSprites.getCitizenAnimFrames(cit.species.spriteRoleKey)
                            val walkIdx = (cit.animTime * 5.2f).toInt()
                            val cState = if (cit.isMoving) AnimState.WALK else AnimState.IDLE
                            val spriteImg = frames?.let {
                                if (cit.isMoving && it.walkFrames.isNotEmpty()) {
                                    it.walkFrames[walkIdx % it.walkFrames.size]
                                } else it.idle
                            }
                            drawCharacterSprite(
                                x = cit.x,
                                y = cit.y,
                                facing = cit.facing,
                                animState = cState,
                                animTime = cit.animTime,
                                attackProgress = 0f,
                                isHurt = false,
                                isBlocking = false,
                                spriteImg = spriteImg,
                                hasMultiFrame = frames?.isMultiFrame == true,
                                fallbackBitmap = null,
                                targetHeight = cit.species.targetHeight,
                                tintHex = if (cit.tintHex == 0xFFFFFFFFL) 0L else cit.tintHex
                            )
                            val distToPlayer = hypot(cit.x - p.x, cit.y - p.y)
                            if (distToPlayer <= 108f) {
                                val tag = if (cit.headingHome) "${cit.name} • Home" else cit.name
                                val labelY = cit.y - cit.species.targetHeight - 4f
                                drawContext.canvas.nativeCanvas.save()
                                drawContext.canvas.nativeCanvas.scale(0.27f, 0.27f, cit.x, labelY)
                                labelPaint.color = if (cit.headingHome) {
                                    android.graphics.Color.argb(235, 255, 214, 148)
                                } else {
                                    android.graphics.Color.argb(228, 232, 238, 250)
                                }
                                drawContext.canvas.nativeCanvas.drawText(tag, cit.x, labelY, labelPaint)
                                drawContext.canvas.nativeCanvas.restore()
                            }
                        })
                    }

                    for (kid in engine.cityLifeController.pickpockets) {
                        if (kid.isHiddenAtNight) continue
                        if (kid.x !in cullLeft..cullRight || kid.y !in cullTop..cullBottom) continue
                        renderList.add(RenderEntry(kid.y) {
                            val isFleeing = kid.state == com.example.game.engine.ThiefState.FLEEING
                            val isStalking = kid.state == com.example.game.engine.ThiefState.STALKING
                            val frames = PixelArtSprites.getCitizenAnimFrames("KID_THIEF")
                            val stepRate = if (isFleeing || isStalking) 10.5f else 6.0f
                            val wIdx = (kid.animTime * stepRate).toInt()
                            val kState = when {
                                isFleeing || isStalking -> AnimState.RUN
                                kid.isMoving -> AnimState.WALK
                                else -> AnimState.IDLE
                            }
                            val spriteImg = frames?.let {
                                if (kid.isMoving && it.walkFrames.isNotEmpty()) {
                                    it.walkFrames[wIdx % it.walkFrames.size]
                                } else it.idle
                            }
                            if (isFleeing) {
                                val pulse = 0.55f + 0.45f * abs(sin(engine.worldAnimTime * 11f))
                                drawOval(
                                    color = Color(0xFFFF4B3E).copy(alpha = 0.42f * pulse),
                                    topLeft = Offset(kid.x - 16f, kid.y - 6f),
                                    size = Size(32f, 12f)
                                )
                                drawOval(
                                    color = Color(0xFFFFD84D).copy(alpha = 0.9f * pulse),
                                    topLeft = Offset(kid.x - 16f, kid.y - 6f),
                                    size = Size(32f, 12f),
                                    style = Stroke(width = 1.6f)
                                )
                            }
                            drawCharacterSprite(
                                x = kid.x,
                                y = kid.y,
                                facing = kid.facing,
                                animState = kState,
                                animTime = kid.animTime,
                                attackProgress = 0f,
                                isHurt = false,
                                isBlocking = false,
                                spriteImg = spriteImg,
                                hasMultiFrame = frames?.isMultiFrame == true,
                                fallbackBitmap = null,
                                targetHeight = 35f
                            )
                            if (isFleeing) {
                                val bob = sin(engine.worldAnimTime * 12f) * 2.5f
                                val badgeY = kid.y - 42f + bob
                                drawRoundRect(
                                    color = Color(0xE62B0B0B),
                                    topLeft = Offset(kid.x - 20f, badgeY - 7.5f),
                                    size = Size(40f, 11f),
                                    cornerRadius = CornerRadius(3f, 3f)
                                )
                                drawRoundRect(
                                    color = Color(0xFFFFD84D),
                                    topLeft = Offset(kid.x - 20f, badgeY - 7.5f),
                                    size = Size(40f, 11f),
                                    cornerRadius = CornerRadius(3f, 3f),
                                    style = Stroke(width = 0.9f)
                                )
                                drawContext.canvas.nativeCanvas.save()
                                drawContext.canvas.nativeCanvas.scale(0.28f, 0.28f, kid.x, badgeY + 0.5f)
                                labelPaint.color = android.graphics.Color.rgb(255, 224, 102)
                                drawContext.canvas.nativeCanvas.drawText("! ${kid.stolenCoins}c", kid.x, badgeY + 0.5f, labelPaint)
                                drawContext.canvas.nativeCanvas.restore()
                            }
                            val bark = kid.barkText
                            if (kid.barkTimer > 0f && !bark.isNullOrBlank()) {
                                drawTauntBubble(kid.x, kid.y - (if (isFleeing) 56f else 42f), bark, labelPaint)
                            }
                        })
                    }

                    for (wagon in engine.cityLifeController.carriages) {
                        if (wagon.isOffRoute) continue
                        if (wagon.x !in (cullLeft - 90f)..(cullRight + 90f) || wagon.y !in cullTop..cullBottom) continue
                        renderList.add(RenderEntry(wagon.y) {
                            val sprite = PixelArtSprites.getCarriageSprite()
                            if (sprite != null) {
                                val targetH = 72f
                                val aspect = sprite.widthPx.toFloat() / sprite.heightPx.coerceAtLeast(1).toFloat()
                                val targetW = targetH * aspect
                                val rolling = !wagon.isTrading
                                val bounceY = if (rolling) -abs(sin(wagon.wheelTime * 11f)) * 1.4f else 0f
                                // Soft trade ring beneath halted carriage
                                if (wagon.isTrading) {
                                    val pulse = 0.6f + 0.4f * abs(sin(engine.worldAnimTime * 4.2f))
                                    drawOval(
                                        color = Color(0xFFFFD86B).copy(alpha = 0.22f * pulse),
                                        topLeft = Offset(wagon.x - targetW * 0.48f, wagon.y - 12f),
                                        size = Size(targetW * 0.96f, 22f)
                                    )
                                    drawOval(
                                        color = Color(0xFFFFD86B).copy(alpha = 0.72f * pulse),
                                        topLeft = Offset(wagon.x - targetW * 0.48f, wagon.y - 12f),
                                        size = Size(targetW * 0.96f, 22f),
                                        style = Stroke(width = 1.6f)
                                    )
                                }
                                // Ground shadow under wagon & ground dragon
                                drawOval(
                                    color = Color(0x6809070F),
                                    topLeft = Offset(wagon.x - targetW * 0.46f, wagon.y - 7f),
                                    size = Size(targetW * 0.92f, 14f)
                                )
                                val flipX = wagon.directionX < 0f
                                withTransform({
                                    if (flipX) {
                                        scale(-1f, 1f, pivot = Offset(wagon.x, wagon.y))
                                    }
                                }) {
                                    drawImage(
                                        image = sprite.bitmap,
                                        dstOffset = IntOffset(
                                            (wagon.x - targetW / 2f).roundToInt(),
                                            (wagon.y - targetH + 4f + bounceY).roundToInt()
                                        ),
                                        dstSize = IntSize(targetW.roundToInt().coerceAtLeast(1), targetH.roundToInt().coerceAtLeast(1)),
                                        filterQuality = FilterQuality.None
                                    )
                                }
                                if (wagon.isTrading) {
                                    val secs = wagon.tradeTimer.toInt().coerceAtLeast(1)
                                    val tagY = wagon.y - targetH - 7f + sin(engine.worldAnimTime * 4f) * 1.6f
                                    drawRoundRect(
                                        color = Color(0xE0141A2E),
                                        topLeft = Offset(wagon.x - 36f, tagY - 7.5f),
                                        size = Size(72f, 11.5f),
                                        cornerRadius = CornerRadius(3f, 3f)
                                    )
                                    drawRoundRect(
                                        color = Color(0xFFF6D265),
                                        topLeft = Offset(wagon.x - 36f, tagY - 7.5f),
                                        size = Size(72f, 11.5f),
                                        cornerRadius = CornerRadius(3f, 3f),
                                        style = Stroke(width = 0.9f)
                                    )
                                    drawContext.canvas.nativeCanvas.save()
                                    drawContext.canvas.nativeCanvas.scale(0.27f, 0.27f, wagon.x, tagY + 0.6f)
                                    labelPaint.color = android.graphics.Color.rgb(255, 228, 128)
                                    drawContext.canvas.nativeCanvas.drawText("TRADE • ${secs}s", wagon.x, tagY + 0.6f, labelPaint)
                                    drawContext.canvas.nativeCanvas.restore()
                                }
                                val shout = wagon.shoutText
                                if (wagon.shoutTimer > 0f && !shout.isNullOrBlank()) {
                                    drawTauntBubble(wagon.x, wagon.y - targetH - 19f, shout, labelPaint)
                                }
                            }
                        })
                    }
                }

                renderList.add(RenderEntry(p.y) {
                    val isAttackPose = p.animState == AnimState.ATTACK ||
                        p.animState == AnimState.KICK ||
                        p.animState == AnimState.PUSH ||
                        p.combatActionState == CombatActionState.ATTACK_WINDUP ||
                        p.combatActionState == CombatActionState.ATTACK_STRIKE ||
                        p.combatActionState == CombatActionState.ATTACK_RECOVERY ||
                        p.combatActionState == CombatActionState.KICK_WINDUP ||
                        p.combatActionState == CombatActionState.KICK_STRIKE ||
                        p.combatActionState == CombatActionState.KICK_RECOVERY ||
                        p.combatActionState == CombatActionState.PUSH_SHOVE
                    val atkProg = when (p.combatActionState) {
                        CombatActionState.ATTACK_WINDUP, CombatActionState.KICK_WINDUP -> 0.16f
                        CombatActionState.ATTACK_STRIKE, CombatActionState.KICK_STRIKE, CombatActionState.PUSH_SHOVE -> 0.56f
                        CombatActionState.ATTACK_RECOVERY, CombatActionState.KICK_RECOVERY -> 0.88f
                        else -> if (p.animState == AnimState.ATTACK || p.animState == AnimState.KICK) {
                            1f - (p.attackAnimTimer / 0.28f).coerceIn(0f, 1f)
                        } else 0f
                    }
                    // Calm ~6.2 fps upright walk cycle for strolling, crisp faster stride only when sprinting
                    val walkFrame = (p.animTime * 6.2f).toInt()
                    val runFrame = (p.animTime * 9.5f).toInt()
                    val fallbackFrame = when (p.animState) {
                        AnimState.ATTACK, AnimState.KICK, AnimState.PUSH -> (atkProg * 3.99f).toInt().coerceIn(0, 3)
                        AnimState.RUN -> runFrame
                        else -> walkFrame
                    }
                    val animFrames = PixelArtSprites.getPlayerAnimFrames(p.activeCharacter)
                    val spriteImg = animFrames?.let {
                        when {
                            isAttackPose -> it.attack
                            p.animState == AnimState.WALK -> if (it.walkFrames.isNotEmpty()) {
                                it.walkFrames[walkFrame % it.walkFrames.size]
                            } else it.idle
                            p.animState == AnimState.RUN -> if ((runFrame and 1) == 0) it.runA else it.runB
                            p.animState == AnimState.DODGE -> it.runA
                            else -> it.idle
                        }
                    }
                    val fallbackBmp = if (spriteImg == null) {
                        PixelArtSprites.getPlayerFrame(p.activeCharacter, p.facing, p.animState, fallbackFrame)
                    } else null
                    val playerOv = engine.cinematicDirector.overrideFor(CinematicActorRef.Player)
                    val targetH = if (p.activeCharacter == PlayableCharacterId.BEATRICE) 42f else 48f
                    drawCharacterSprite(
                        x = p.x,
                        y = p.y,
                        facing = p.facing,
                        animState = p.animState,
                        animTime = p.animTime,
                        attackProgress = atkProg,
                        isHurt = p.hurtTimer > 0f,
                        isBlocking = p.isBlocking || p.animState == AnimState.GUARD,
                        spriteImg = spriteImg,
                        hasMultiFrame = animFrames?.isMultiFrame == true,
                        fallbackBitmap = fallbackBmp,
                        targetHeight = targetH,
                        alpha = playerOv?.alpha ?: 1f
                    )
                    val playerEmote = playerOv?.emoteText
                    if (!playerEmote.isNullOrBlank()) {
                        drawEmoteBadge(p.x, p.y - targetH - 18f, playerEmote, engine.worldAnimTime, labelPaint)
                    }
                })

                renderList.sortBy { it.sortY }
                renderList.forEach { it.draw(this) }

                // Floating bobbing golden '!' badge over active quest portal target
                if (hud.waypointPortalId != null && hud.waypointMapId == engine.currentMapId && hud.dialogue == null && hud.activeCinematic == null) {
                    val targetPortal = mapProps.firstOrNull { it.id == hud.waypointPortalId }
                    if (targetPortal != null) {
                        drawQuestBangBadge(targetPortal.x, targetPortal.y - 26f, engine.worldAnimTime, labelPaint)
                    }
                }

                // 4. Combat Effects & Floating Damage Numbers
                for (ef in engine.effects) {
                    val alpha = (ef.life / ef.maxLife.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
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
                                style = Stroke(width = 7.2f, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = Color.White.copy(alpha = alpha * 0.92f),
                                startAngle = deg - 48f,
                                sweepAngle = 96f,
                                useCenter = false,
                                topLeft = Offset(ef.x - ef.radius * 0.92f, ef.y - ef.radius * 0.92f),
                                size = Size(ef.radius * 1.84f, ef.radius * 1.84f),
                                style = Stroke(width = 2.6f, cap = StrokeCap.Round)
                            )
                        }
                        "kukri" -> {
                            // Spinning curved silver-crimson kukri dagger projectile
                            val spinDeg = (engine.worldAnimTime * 960f) % 360f
                            val r = ef.radius.coerceIn(7f, 18f)
                            withTransform({
                                translate(ef.x, ef.y)
                                rotate(spinDeg, pivot = Offset.Zero)
                            }) {
                                val blade = Path().apply {
                                    moveTo(-r * 0.65f, 0f)
                                    quadraticTo(0f, -r * 0.65f, r * 0.90f, -r * 0.12f)
                                    quadraticTo(r * 0.18f, r * 0.15f, -r * 0.50f, r * 0.25f)
                                    close()
                                }
                                drawPath(blade, color = Color(0xFFE6ECF8).copy(alpha = alpha))
                                drawPath(blade, color = Color(0xFFFF3860).copy(alpha = alpha * 0.9f), style = Stroke(width = 1.6f))
                                drawCircle(Color(0xFFFF3860).copy(alpha = alpha * 0.35f), radius = r * 0.85f, style = Stroke(width = 1.4f))
                            }
                        }
                        "dust" -> {
                            // Soft ground puff expanding as it fades
                            val curR = ef.radius * (1.35f - alpha * 0.45f)
                            drawCircle(
                                color = Color(0xFFE4D8C2).copy(alpha = alpha * 0.45f),
                                radius = curR,
                                center = Offset(ef.x, ef.y)
                            )
                            drawCircle(
                                color = Color(0xFFF6EFE0).copy(alpha = alpha * 0.32f),
                                radius = curR * 0.65f,
                                center = Offset(ef.x + curR * 0.35f, ef.y - curR * 0.22f)
                            )
                        }
                        "shockwave" -> {
                            // Heavy expanding impact wave ring (haymaker, wall-splat, ground slam)
                            val progress = 1f - alpha
                            val curR = ef.radius * (0.45f + progress * 0.85f)
                            drawCircle(
                                color = baseCol.copy(alpha = alpha * 0.28f),
                                radius = curR,
                                center = Offset(ef.x, ef.y)
                            )
                            drawCircle(
                                color = baseCol,
                                radius = curR,
                                center = Offset(ef.x, ef.y),
                                style = Stroke(width = (6.0f * alpha).coerceAtLeast(1.8f))
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = alpha * 0.85f),
                                radius = curR * 0.78f,
                                center = Offset(ef.x, ef.y),
                                style = Stroke(width = 2.0f)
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

                // 5b. Ambient Capital Sky Wildlife: White Doves by day/dusk, Dark Bats at night
                if (engine.currentMapId == MapId.ROYAL_PLAZA) {
                    val cullLeft = camX - 100f
                    val cullRight = camX + viewW / zoom + 100f
                    val cullTop = camY - 100f
                    val cullBottom = camY + viewH / zoom + 100f
                    for (bird in engine.cityLifeController.skyCreatures) {
                        if (bird.x !in cullLeft..cullRight || bird.y !in cullTop..cullBottom) continue
                        val flapRate = if (bird.isBat) 9.5f else 6.8f
                        val flapCycle = ((bird.animTime * flapRate + bird.flapOffset).toInt() % 4 + 4) % 4
                        val frame = when (flapCycle) {
                            0 -> 0
                            1, 3 -> 1
                            else -> 2
                        }
                        val bmp = PixelArtSprites.getSkyCreatureBitmap(bird.isBat, frame)
                        val drawW = (24f * bird.scale).roundToInt().coerceAtLeast(14)
                        val drawH = ((if (bird.isBat) 17f else 19f) * bird.scale).roundToInt().coerceAtLeast(12)
                        val glideBob = sin(bird.animTime * flapRate * 0.5f + bird.flapOffset) * 2.2f

                        // Soft ground shadow far beneath the flying bird/bat
                        val shAlpha = if (bird.isBat) 0.16f else 0.22f
                        val shW = (drawW * (0.72f + (if (frame == 1) 0.16f else 0f))).coerceAtLeast(8f)
                        drawOval(
                            color = Color(0xFF070912).copy(alpha = shAlpha),
                            topLeft = Offset(bird.x + 12f - shW * 0.5f, bird.y + 38f),
                            size = Size(shW, 6.5f)
                        )

                        withTransform({
                            if (bird.vx < 0f) {
                                scale(-1f, 1f, pivot = Offset(bird.x, bird.y))
                            }
                        }) {
                            drawImage(
                                image = bmp,
                                dstOffset = IntOffset(
                                    (bird.x - drawW / 2f).roundToInt(),
                                    (bird.y - drawH / 2f + glideBob).roundToInt()
                                ),
                                dstSize = IntSize(drawW, drawH),
                                filterQuality = FilterQuality.None
                            )
                        }
                    }
                }

                // 6. Warm Point Light Halos (smoothly brighten from dusk through dawn; dim slightly in storm)
                val hNow = ((hud.gameHour % 24f) + 24f) % 24f
                val darknessFactor = when {
                    map.isInterior -> 0.88f
                    hNow < 5.0f || hNow >= 21.0f -> 1.0f
                    hNow in 5.0f..7.2f -> 1f - ((hNow - 5.0f) / 2.2f)
                    hNow in 16.8f..21.0f -> ((hNow - 16.8f) / 4.2f)
                    else -> 0f
                }.coerceIn(0f, 1f)
                val isDark = darknessFactor > 0.35f
                val rainDim = if (hud.weather == WeatherType.HEAVY_RAIN && !map.isInterior) 0.72f else 1f
                val lightAlphaScale = (0.30f + darknessFactor * 0.92f) * rainDim
                for (prop in mapProps) {
                    when (prop.type) {
                        PropType.TORCH, PropType.LANTERN, PropType.CAMPFIRE, PropType.SAVE_CRYSTAL -> {
                            val flicker = 1f + 0.08f * sin(engine.worldAnimTime * 8f + prop.x)
                            val baseColor = if (prop.type == PropType.SAVE_CRYSTAL) Color(0xFF7BE3FF) else Color(0xFFFFB347)
                            val lightRadius = (if (isDark) 72f else 46f) * flicker * (if (hud.weather == WeatherType.HEAVY_RAIN && !map.isInterior) 0.86f else 1f)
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
                        PropType.ROYAL_BANNER -> {
                            val flicker = 1f + 0.05f * sin(engine.worldAnimTime * 6f + prop.x)
                            val lightRadius = (if (isDark) 62f else 36f) * flicker * rainDim
                            val c = Offset(prop.x, prop.y - 54f)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0xFFFFD27D).copy(alpha = 0.28f * lightAlphaScale), Color.Transparent),
                                    center = c,
                                    radius = lightRadius
                                ),
                                radius = lightRadius,
                                center = c
                            )
                        }
                        PropType.LOOT_HOUSE_EXT, PropType.SLUM_SHACK -> {
                            val flicker = 1f + 0.07f * sin(engine.worldAnimTime * 7f + prop.y)
                            val lightRadius = (if (isDark) 84f else 42f) * flicker * rainDim
                            val c = Offset(prop.x, prop.y - 28f)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0xFFFFA94D).copy(alpha = 0.26f * lightAlphaScale), Color.Transparent),
                                    center = c,
                                    radius = lightRadius
                                ),
                                radius = lightRadius,
                                center = c
                            )
                        }
                        PropType.IRON_STREETLAMP -> {
                            val flicker = 1f + 0.04f * sin(engine.worldAnimTime * 5f + prop.x)
                            val lightRadius = (if (isDark) 96f else 48f) * flicker * rainDim
                            val c = Offset(prop.x, prop.y - 78f)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0xFFFFDC85).copy(alpha = 0.36f * lightAlphaScale), Color.Transparent),
                                    center = c,
                                    radius = lightRadius
                                ),
                                radius = lightRadius,
                                center = c
                            )
                        }
                        PropType.BRAZIER_PILLAR -> {
                            val flicker = 1f + 0.11f * sin(engine.worldAnimTime * 11f + prop.x + prop.y)
                            val lightRadius = (if (isDark) 104f else 58f) * flicker * rainDim
                            val c = Offset(prop.x, prop.y - 54f)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0xFFFF8C2E).copy(alpha = 0.42f * lightAlphaScale), Color.Transparent),
                                    center = c,
                                    radius = lightRadius
                                ),
                                radius = lightRadius,
                                center = c
                            )
                        }
                        PropType.BUILDING_BLACKSMITH_FORGE -> {
                            val flicker = 1f + 0.10f * sin(engine.worldAnimTime * 10f + prop.x)
                            val lightRadius = (if (isDark) 118f else 66f) * flicker * rainDim
                            val c = Offset(prop.x, prop.y - 42f)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0xFFFF7A29).copy(alpha = 0.38f * lightAlphaScale), Color.Transparent),
                                    center = c,
                                    radius = lightRadius
                                ),
                                radius = lightRadius,
                                center = c
                            )
                        }
                        PropType.KONBINI_FRIDGE, PropType.KONBINI_FREEZER -> {
                            val flicker = 1f + 0.03f * sin(engine.worldAnimTime * 5f + prop.x)
                            val lightRadius = 68f * flicker
                            val c = Offset(prop.x, prop.y - 24f)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0xFFAEEBFF).copy(alpha = 0.28f), Color.Transparent),
                                    center = c,
                                    radius = lightRadius
                                ),
                                radius = lightRadius,
                                center = c
                            )
                        }
                        PropType.KONBINI_COUNTER -> {
                            val lightRadius = 52f
                            val c = Offset(prop.x + 32f, prop.y - 24f)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0xFFFFD873).copy(alpha = 0.24f), Color.Transparent),
                                    center = c,
                                    radius = lightRadius
                                ),
                                radius = lightRadius,
                                center = c
                            )
                        }
                        PropType.KONBINI_SLIDING_DOOR -> {
                            val lightRadius = if (prop.opened) 92f else 70f
                            val c = Offset(prop.x, prop.y + 8f)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0xFFFFF5D6).copy(alpha = 0.34f), Color.Transparent),
                                    center = c,
                                    radius = lightRadius
                                ),
                                radius = lightRadius,
                                center = c
                            )
                        }
                        else -> Unit
                    }
                }
                // Warm hanging lantern halo on active Ground-Dragon trading carriages
                if (engine.currentMapId == MapId.ROYAL_PLAZA && darknessFactor > 0.12f) {
                    for (w in engine.cityLifeController.carriages) {
                        if (w.isOffRoute) continue
                        val lanX = w.x - w.directionX * 48f
                        val lanY = w.y - 34f
                        val r = 68f + darknessFactor * 42f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFFFFC96B).copy(alpha = 0.40f * darknessFactor), Color.Transparent),
                                center = Offset(lanX, lanY),
                                radius = r
                            ),
                            radius = r,
                            center = Offset(lanX, lanY)
                        )
                    }
                }
            }

            // 7. Smooth Continuous 24-Hour Day-to-Night Atmospheric Grading, Sunbeams & Night Fireflies
            if (engine.currentMapId == MapId.KONBINI_STORE) {
                // Keep fluorescent Konbini interior crisp & bright, while shading the midnight street outside
                val streetStartY = ((444f - camY) * zoom).coerceIn(0f, viewH)
                if (streetStartY < viewH) {
                    drawRect(
                        color = Color(0x6804081A),
                        topLeft = Offset(0f, streetStartY),
                        size = Size(viewW, viewH - streetStartY)
                    )
                    val doorScreenX = (384f - camX) * zoom
                    val doorScreenY = (456f - camY) * zoom
                    val spillR = 110f * zoom
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x4DFFF6D6), Color.Transparent),
                            center = Offset(doorScreenX, doorScreenY),
                            radius = spillR
                        ),
                        radius = spillR,
                        center = Offset(doorScreenX, doorScreenY)
                    )
                }
            } else if (map.isInterior) {
                drawRect(Color(0x2E120C1E))
            } else {
                val hr = ((hud.gameHour % 24f) + 24f) % 24f
                fun lerpCol(a: Color, b: Color, t: Float): Color {
                    val c = t.coerceIn(0f, 1f)
                    return Color(
                        red = a.red + (b.red - a.red) * c,
                        green = a.green + (b.green - a.green) * c,
                        blue = a.blue + (b.blue - a.blue) * c,
                        alpha = a.alpha + (b.alpha - a.alpha) * c
                    )
                }

                val nightTop = Color(0x82060B22)
                val nightBot = Color(0x6E0B1330)
                val dawnTop = Color(0x3D6A4682)
                val dawnBot = Color(0x36FFA973)
                val morningTop = Color(0x1FFFD982)
                val morningBot = Color(0x10FFB56B)
                val noonTop = Color(0x0DFFF6D6)
                val noonBot = Color(0x05FFFFFF)
                val sunsetTop = Color(0x467E2F54)
                val sunsetBot = Color(0x48F57F38)
                val twilightTop = Color(0x6B251A4A)
                val twilightBot = Color(0x5245234F)

                val (topTint, botTint) = when {
                    hr < 4.5f -> nightTop to nightBot
                    hr < 6.5f -> {
                        val t = (hr - 4.5f) / 2.0f
                        lerpCol(nightTop, dawnTop, t) to lerpCol(nightBot, dawnBot, t)
                    }
                    hr < 8.5f -> {
                        val t = (hr - 6.5f) / 2.0f
                        lerpCol(dawnTop, morningTop, t) to lerpCol(dawnBot, morningBot, t)
                    }
                    hr < 11.5f -> {
                        val t = (hr - 8.5f) / 3.0f
                        lerpCol(morningTop, noonTop, t) to lerpCol(morningBot, noonBot, t)
                    }
                    hr < 16.0f -> noonTop to noonBot
                    hr < 18.2f -> {
                        val t = (hr - 16.0f) / 2.2f
                        lerpCol(noonTop, sunsetTop, t) to lerpCol(noonBot, sunsetBot, t)
                    }
                    hr < 20.0f -> {
                        val t = (hr - 18.2f) / 1.8f
                        lerpCol(sunsetTop, twilightTop, t) to lerpCol(sunsetBot, twilightBot, t)
                    }
                    hr < 21.5f -> {
                        val t = (hr - 20.0f) / 1.5f
                        lerpCol(twilightTop, nightTop, t) to lerpCol(twilightBot, nightBot, t)
                    }
                    else -> nightTop to nightBot
                }

                drawRect(
                    Brush.linearGradient(
                        colors = listOf(topTint, lerpCol(topTint, botTint, 0.5f), botTint),
                        start = Offset.Zero,
                        end = Offset(viewW, viewH)
                    )
                )

                // Diagonal warm sunbeams during morning & golden-hour sunset
                val beamAlpha = when {
                    hr in 6.2f..10.5f -> 0.075f * sin(((hr - 6.2f) / 4.3f) * Math.PI.toFloat())
                    hr in 15.8f..19.0f -> 0.092f * sin(((hr - 15.8f) / 3.2f) * Math.PI.toFloat())
                    else -> 0f
                }.coerceIn(0f, 0.1f)
                if (beamAlpha > 0.006f) {
                    val beamCol = if (hr >= 15.5f) Color(0xFFFFA857) else Color(0xFFFFE8A6)
                    val shift = if (hr >= 15.5f) -0.14f else 0.18f
                    for (i in 0..2) {
                        val xStart = viewW * (0.12f + i * 0.28f)
                        val path = Path().apply {
                            moveTo(xStart, 0f)
                            lineTo(xStart + viewW * 0.11f, 0f)
                            lineTo(xStart + viewW * (0.14f + shift), viewH)
                            lineTo(xStart + viewW * shift, viewH)
                            close()
                        }
                        drawPath(
                            path = path,
                            brush = Brush.verticalGradient(
                                listOf(beamCol.copy(alpha = beamAlpha), Color.Transparent)
                            )
                        )
                    }
                }

                // Soft moonlight shimmer & drifting fireflies during deep twilight/night
                val nightVis = when {
                    hr < 4.8f || hr >= 20.8f -> 1f
                    hr in 4.8f..6.2f -> 1f - (hr - 4.8f) / 1.4f
                    hr in 19.2f..20.8f -> (hr - 19.2f) / 1.6f
                    else -> 0f
                }.coerceIn(0f, 1f)
                if (nightVis > 0.05f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x2899C2FF).copy(alpha = 0.22f * nightVis), Color.Transparent),
                            center = Offset(viewW * 0.80f, viewH * 0.14f),
                            radius = maxOf(viewW, viewH) * 0.42f
                        ),
                        radius = maxOf(viewW, viewH) * 0.42f,
                        center = Offset(viewW * 0.80f, viewH * 0.14f)
                    )
                    for (i in 0 until 14) {
                        val seed = i * 37.3f
                        val fx = ((viewW * ((i * 0.173f) % 1f)) + sin(engine.worldAnimTime * 0.55f + seed) * 28f + viewW) % viewW
                        val fy = ((viewH * ((i * 0.239f + 0.08f) % 0.85f)) + cos(engine.worldAnimTime * 0.45f + seed) * 18f + viewH) % viewH
                        val tw = (0.35f + 0.65f * abs(sin(engine.worldAnimTime * (1.8f + (i % 4) * 0.5f) + seed))) * nightVis
                        drawCircle(
                            color = Color(0xFFFFE680).copy(alpha = 0.42f * tw),
                            radius = 4.2f,
                            center = Offset(fx, fy)
                        )
                        drawCircle(
                            color = Color(0xFFFFFBE0).copy(alpha = 0.85f * tw),
                            radius = 1.4f,
                            center = Offset(fx, fy)
                        )
                    }
                }
            }

            if (hud.weather == WeatherType.FOG) {
                drawRect(Color(0x2AD8DCE8))
            } else if (hud.weather == WeatherType.HEAVY_RAIN && !map.isInterior) {
                drawRect(Color(0x220B182E))
            }

            // Dramatic diagonal moonlight spotlight beam during night/epilogue cinematics
            if (engine.cinematicDirector.moonlightBeamActive) {
                val beamPath = Path().apply {
                    moveTo(viewW * 0.62f, 0f)
                    lineTo(viewW * 0.90f, 0f)
                    lineTo(viewW * 0.56f, viewH)
                    lineTo(viewW * 0.24f, viewH)
                    close()
                }
                drawPath(
                    path = beamPath,
                    brush = Brush.verticalGradient(
                        listOf(Color(0x3DB9D8FF), Color(0x18A8C8FF), Color.Transparent)
                    )
                )
            }

            // 8. Soft framing vignette for premium RPG polish
            drawRect(
                Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color(0x4D080610)),
                    center = Offset(viewW / 2f, viewH / 2f),
                    radius = maxOf(viewW, viewH) * 0.78f
                )
            )

            // 9. Dirt Kick Blind Vignette Overlay when player.blindTimer > 0
            if (engine.player.blindTimer > 0f) {
                val blindAlpha = (engine.player.blindTimer / 2.0f).coerceIn(0f, 1f)
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF2B2118).copy(alpha = blindAlpha * 0.28f),
                            Color(0xFF140D08).copy(alpha = blindAlpha * 0.88f)
                        ),
                        center = Offset(viewW / 2f, viewH / 2f),
                        radius = minOf(viewW, viewH) * 0.42f
                    )
                )
            }

            // 10. Spirit Sensing Offscreen Threat Chevrons (Emilia/Beatrice/Subaru Spirit skill)
            if (engine.combatController.skillModifiers.spiritSensing) {
                val pad = 34f
                val cx = viewW / 2f
                val cy = viewH / 2f
                val pulse = 0.65f + 0.35f * abs(sin(engine.worldAnimTime * 6.5f))
                for (enemy in liveEnemiesOnMap) {
                    val sx = (enemy.x - camX) * zoom
                    val sy = (enemy.y - camY) * zoom
                    if (sx in 0f..viewW && sy in 0f..viewH) continue
                    val angle = atan2(sy - cy, sx - cx)
                    val ix = (cx + cos(angle) * (cx - pad)).coerceIn(pad, viewW - pad)
                    val iy = (cy + sin(angle) * (cy - pad)).coerceIn(pad, viewH - pad)
                    val col = if (enemy.archetype == EnemyArchetype.ELSA_BOSS || enemy.archetype == EnemyArchetype.WOLGARM_ALPHA) {
                        Color(0xFFFF4D6D).copy(alpha = pulse)
                    } else {
                        Color(0xFF9BE7FF).copy(alpha = pulse)
                    }
                    withTransform({
                        translate(ix, iy)
                        rotate(Math.toDegrees(angle.toDouble()).toFloat(), pivot = Offset.Zero)
                    }) {
                        val chevron = Path().apply {
                            moveTo(14f, 0f)
                            lineTo(-8f, -10f)
                            lineTo(-3f, 0f)
                            lineTo(-8f, 10f)
                            close()
                        }
                        drawPath(chevron, color = col)
                        drawPath(chevron, color = Color.White.copy(alpha = pulse * 0.8f), style = Stroke(width = 1.6f))
                    }
                }
            }

            // 11. On-Screen Golden Quest Compass Chip (when target is off-screen or > 160 world units away)
            if (hud.waypointMapId == engine.currentMapId &&
                hud.waypointLabel.isNotBlank() &&
                hud.dialogue == null &&
                hud.activeCinematic == null &&
                hud.openMenuTab == null
            ) {
                val wx = hud.waypointX
                val wy = hud.waypointY
                val worldDist = hypot(wx - engine.player.x, wy - engine.player.y)
                val sx = (wx - camX) * zoom
                val sy = (wy - camY) * zoom
                val isOffScreen = sx < 44f || sx > viewW - 44f || sy < 96f || sy > viewH - 96f
                if (isOffScreen || worldDist > 160f) {
                    val cx = viewW / 2f
                    val cy = viewH / 2f
                    val angle = atan2(sy - cy, sx - cx)
                    val meters = (worldDist / 16f).roundToInt().coerceAtLeast(1)
                    val tagText = "${hud.waypointLabel.uppercase().take(18)} • ${meters}M"
                    val padX = 112f
                    val padTop = 132f
                    val padBottom = 138f
                    val dirX = cos(angle)
                    val dirY = sin(angle)
                    val tx = if (abs(dirX) > 0.001f) {
                        ((if (dirX > 0f) viewW - padX else padX) - cx) / dirX
                    } else Float.MAX_VALUE
                    val ty = if (abs(dirY) > 0.001f) {
                        ((if (dirY > 0f) viewH - padBottom else padTop) - cy) / dirY
                    } else Float.MAX_VALUE
                    val t = minOf(abs(tx), abs(ty))
                    val ix = (cx + dirX * t).coerceIn(padX, (viewW - padX).coerceAtLeast(padX))
                    val iy = (cy + dirY * t).coerceIn(padTop, (viewH - padBottom).coerceAtLeast(padTop))

                    val pulse = 0.78f + 0.22f * abs(sin(engine.worldAnimTime * 4.8f))
                    val chipW = (tagText.length * 11.2f + 46f).coerceIn(132f, 272f)
                    val chipH = 38f
                    val left = (ix - chipW / 2f).coerceIn(18f, (viewW - chipW - 18f).coerceAtLeast(18f))
                    val top = (iy - chipH / 2f).coerceIn(padTop - 20f, (viewH - chipH - 28f).coerceAtLeast(padTop - 20f))

                    // Retro dark-blue pixel-bordered pill
                    drawRoundRect(
                        color = Color(0xE00A1638),
                        topLeft = Offset(left, top),
                        size = Size(chipW, chipH),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    drawRoundRect(
                        color = Color(0xFFFFD86B).copy(alpha = pulse),
                        topLeft = Offset(left, top),
                        size = Size(chipW, chipH),
                        cornerRadius = CornerRadius(4f, 4f),
                        style = Stroke(width = 2.6f)
                    )

                    // Rotated directional arrow inside left slot of chip
                    withTransform({
                        translate(left + 20f, top + chipH / 2f)
                        rotate(Math.toDegrees(angle.toDouble()).toFloat(), pivot = Offset.Zero)
                    }) {
                        val arrow = Path().apply {
                            moveTo(11f, 0f)
                            lineTo(-7f, -8f)
                            lineTo(-3f, 0f)
                            lineTo(-7f, 8f)
                            close()
                        }
                        drawPath(arrow, color = Color(0xFFFFD86B))
                        drawPath(arrow, color = Color.White.copy(alpha = 0.75f), style = Stroke(width = 1.2f))
                    }

                    // Label text
                    drawContext.canvas.nativeCanvas.save()
                    labelPaint.textSize = 20f
                    labelPaint.color = android.graphics.Color.argb(255, 255, 232, 140)
                    drawContext.canvas.nativeCanvas.drawText(
                        tagText,
                        left + 34f + (chipW - 40f) / 2f,
                        top + chipH / 2f + 7f,
                        labelPaint
                    )
                    labelPaint.textSize = 24f
                    drawContext.canvas.nativeCanvas.restore()
                }
            }
        }
    }
}

private fun DrawScope.drawEnemyTelegraph(
    e: EnemyRuntime,
    targetH: Float,
    worldAnimTime: Float,
    labelPaint: Paint
) {
    val pulse = 0.58f + 0.42f * abs(sin(worldAnimTime * 16f))
    val level = if (e.windedTimer > 0f && e.telegraphLevel == TelegraphLevel.NONE) {
        TelegraphLevel.GOLD_WINDED
    } else {
        e.telegraphLevel
    }
    when (level) {
        TelegraphLevel.NONE -> return
        TelegraphLevel.WHITE_YELLOW -> {
            drawOval(
                color = Color(0xFFFFF3B0).copy(alpha = 0.34f * pulse),
                topLeft = Offset(e.x - 16f, e.y - 6f),
                size = Size(32f, 12f)
            )
            drawCircle(
                color = Color(0xFFFFE066).copy(alpha = pulse),
                radius = 5.5f * pulse,
                center = Offset(e.x + e.facing.dx * 10f, e.y - targetH * 0.55f)
            )
        }
        TelegraphLevel.AMBER_BREAK -> {
            val r = 18f + 2.5f * pulse
            drawOval(
                color = Color(0xFFFF922B).copy(alpha = 0.28f),
                topLeft = Offset(e.x - r, e.y - r * 0.38f),
                size = Size(r * 2f, r * 0.76f)
            )
            drawOval(
                color = Color(0xFFFFA94D).copy(alpha = pulse),
                topLeft = Offset(e.x - r, e.y - r * 0.38f),
                size = Size(r * 2f, r * 0.76f),
                style = Stroke(width = 2.4f)
            )
        }
        TelegraphLevel.RED_UNBLOCKABLE -> {
            val r = 20f + 3f * pulse
            drawOval(
                color = Color(0xFFE03131).copy(alpha = 0.35f * pulse),
                topLeft = Offset(e.x - r, e.y - r * 0.40f),
                size = Size(r * 2f, r * 0.80f)
            )
            drawOval(
                color = Color(0xFFFF4D6D).copy(alpha = pulse),
                topLeft = Offset(e.x - r, e.y - r * 0.40f),
                size = Size(r * 2f, r * 0.80f),
                style = Stroke(width = 2.8f)
            )
        }
        TelegraphLevel.RED_GRAB_BANG -> {
            val r = 19f + 2f * pulse
            drawOval(
                color = Color(0xFFFF2E4C).copy(alpha = pulse),
                topLeft = Offset(e.x - r, e.y - r * 0.38f),
                size = Size(r * 2f, r * 0.76f),
                style = Stroke(width = 2.6f)
            )
            val bangY = e.y - targetH - e.airborneZ - 11f
            drawContext.canvas.nativeCanvas.save()
            drawContext.canvas.nativeCanvas.scale(0.56f, 0.56f, e.x, bangY)
            labelPaint.color = android.graphics.Color.rgb(255, 72, 92)
            drawContext.canvas.nativeCanvas.drawText("!", e.x, bangY, labelPaint)
            drawContext.canvas.nativeCanvas.restore()
        }
        TelegraphLevel.BLUE_PARRY -> {
            drawCircle(
                color = Color(0xFF7BE3FF).copy(alpha = pulse),
                radius = targetH * 0.42f,
                center = Offset(e.x, e.y - targetH * 0.48f),
                style = Stroke(width = 2.6f)
            )
        }
        TelegraphLevel.GOLD_WINDED -> {
            drawOval(
                color = Color(0xFFFFD43B).copy(alpha = 0.36f * pulse),
                topLeft = Offset(e.x - 19f, e.y - 7f),
                size = Size(38f, 14f)
            )
            drawOval(
                color = Color(0xFFFFE066).copy(alpha = pulse),
                topLeft = Offset(e.x - 19f, e.y - 7f),
                size = Size(38f, 14f),
                style = Stroke(width = 2.0f)
            )
            val txtY = e.y - targetH - e.airborneZ - 10f
            drawContext.canvas.nativeCanvas.save()
            drawContext.canvas.nativeCanvas.scale(0.32f, 0.32f, e.x, txtY)
            labelPaint.color = android.graphics.Color.rgb(255, 224, 102)
            drawContext.canvas.nativeCanvas.drawText("WINDED", e.x, txtY, labelPaint)
            drawContext.canvas.nativeCanvas.restore()
        }
    }
}

private fun DrawScope.drawTauntBubble(x: Float, y: Float, text: String, labelPaint: Paint) {
    val clipped = text.take(36)
    val boxW = (clipped.length * 3.8f + 12f).coerceIn(38f, 136f)
    val boxH = 12f
    drawRoundRect(
        color = Color(0xDE160B24),
        topLeft = Offset(x - boxW / 2f, y - boxH),
        size = Size(boxW, boxH),
        cornerRadius = CornerRadius(3f, 3f)
    )
    drawRoundRect(
        color = Color(0xFFE056FD),
        topLeft = Offset(x - boxW / 2f, y - boxH),
        size = Size(boxW, boxH),
        cornerRadius = CornerRadius(3f, 3f),
        style = Stroke(width = 1.0f)
    )
    drawContext.canvas.nativeCanvas.save()
    drawContext.canvas.nativeCanvas.scale(0.28f, 0.28f, x, y - 3.2f)
    labelPaint.color = android.graphics.Color.rgb(255, 236, 250)
    drawContext.canvas.nativeCanvas.drawText(clipped, x, y - 3.2f, labelPaint)
    drawContext.canvas.nativeCanvas.restore()
}

private fun DrawScope.drawPortalMarker(prop: WorldProp, animTime: Float, isQuestTarget: Boolean = false) {
    val pulse = 0.55f + 0.35f * sin(animTime * (if (isQuestTarget) 6.5f else 4f))
    if (isQuestTarget) {
        val outerR = 20f + 4.5f * abs(sin(animTime * 4.5f))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFD86B).copy(alpha = 0.52f * pulse), Color.Transparent),
                center = Offset(prop.x, prop.y),
                radius = outerR + 6f
            ),
            radius = outerR + 6f,
            center = Offset(prop.x, prop.y)
        )
        drawCircle(
            color = Color(0xFFFFE066).copy(alpha = pulse),
            radius = outerR,
            center = Offset(prop.x, prop.y),
            style = Stroke(width = 2.6f)
        )
    }
    drawCircle(
        color = (if (isQuestTarget) Color(0xFFFFE066) else Color(0xFF7BE3FF)).copy(alpha = pulse * 0.44f),
        radius = 14f,
        center = Offset(prop.x, prop.y)
    )
    drawCircle(
        color = Color(0xFFE9C46A).copy(alpha = pulse),
        radius = 10f,
        center = Offset(prop.x, prop.y),
        style = Stroke(width = if (isQuestTarget) 2.4f else 1.8f)
    )
}

private fun DrawScope.drawQuestBangBadge(x: Float, baseY: Float, animTime: Float, labelPaint: Paint) {
    val bob = sin(animTime * 5.8f) * 3.2f
    val pulse = 0.75f + 0.25f * abs(sin(animTime * 5.8f))
    val cy = baseY + bob
    val r = 9.2f
    // Soft golden aura
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFD86B).copy(alpha = 0.50f * pulse), Color.Transparent),
            center = Offset(x, cy),
            radius = r * 1.9f
        ),
        radius = r * 1.9f,
        center = Offset(x, cy)
    )
    // Crisp pixel-bordered golden diamond marker
    val diamond = Path().apply {
        moveTo(x, cy - r)
        lineTo(x + r, cy)
        lineTo(x, cy + r)
        lineTo(x - r, cy)
        close()
    }
    drawPath(diamond, color = Color(0xFFFFD84D))
    drawPath(diamond, color = Color(0xFF1A1030), style = Stroke(width = 1.6f))
    drawContext.canvas.nativeCanvas.save()
    drawContext.canvas.nativeCanvas.scale(0.46f, 0.46f, x, cy + 3.6f)
    labelPaint.color = android.graphics.Color.rgb(22, 12, 36)
    drawContext.canvas.nativeCanvas.drawText("!", x, cy + 3.6f, labelPaint)
    drawContext.canvas.nativeCanvas.restore()
}

private fun DrawScope.drawEmoteBadge(x: Float, baseY: Float, symbol: String, animTime: Float, labelPaint: Paint) {
    val bob = sin(animTime * 7f) * 2.2f
    val cy = baseY + bob
    val boxW = (symbol.length * 6.5f + 10f).coerceIn(18f, 44f)
    val boxH = 14f
    drawRoundRect(
        color = Color(0xF011162E),
        topLeft = Offset(x - boxW / 2f, cy - boxH),
        size = Size(boxW, boxH),
        cornerRadius = CornerRadius(4f, 4f)
    )
    val rimColor = when (symbol) {
        "!", "!!", "?!" -> Color(0xFFFF6B6B)
        "✦", "♥" -> Color(0xFF7BE3FF)
        else -> Color(0xFFFFD84D)
    }
    drawRoundRect(
        color = rimColor,
        topLeft = Offset(x - boxW / 2f, cy - boxH),
        size = Size(boxW, boxH),
        cornerRadius = CornerRadius(4f, 4f),
        style = Stroke(width = 1.4f)
    )
    drawContext.canvas.nativeCanvas.save()
    drawContext.canvas.nativeCanvas.scale(0.36f, 0.36f, x, cy - 3.6f)
    labelPaint.color = android.graphics.Color.WHITE
    drawContext.canvas.nativeCanvas.drawText(symbol, x, cy - 3.6f, labelPaint)
    drawContext.canvas.nativeCanvas.restore()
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
    isFloating: Boolean = false,
    airborneZ: Float = 0f,
    tintHex: Long = 0L,
    alpha: Float = 1f,
    extraScale: Float = 1f
) {
    val clampedAlpha = alpha.coerceIn(0f, 1f)
    if (clampedAlpha <= 0.01f) return
    val airScale = (1f - (airborneZ / 72f)).coerceIn(0.45f, 1f)
    val baseShadowW = if (animState == AnimState.DODGE) targetHeight * 0.42f else targetHeight * 0.56f
    val shadowW = baseShadowW * airScale * extraScale
    drawOval(
        color = Color(0x66080510).copy(alpha = 0.4f * clampedAlpha),
        topLeft = Offset(x - shadowW / 2f, y - 4f),
        size = Size(shadowW, 8.5f * airScale)
    )

    if (spriteImg == null) {
        if (fallbackBitmap != null) {
            val sz = (46f * extraScale).toInt().coerceAtLeast(1)
            drawImage(
                image = fallbackBitmap,
                dstOffset = IntOffset((x - sz / 2f).toInt(), (y - sz + 4f - airborneZ).toInt()),
                dstSize = IntSize(sz, sz),
                alpha = clampedAlpha,
                filterQuality = FilterQuality.None
            )
        }
        return
    }

    val scaledTargetH = targetHeight * extraScale
    val aspect = spriteImg.widthPx.toFloat() / spriteImg.heightPx.coerceAtLeast(1).toFloat()
    val drawW = scaledTargetH * aspect
    val wantsRight = when {
        facing.dx > 0.1f -> true
        facing.dx < -0.1f -> false
        else -> spriteImg.defaultFacesRight
    }
    val mirrorX = wantsRight != spriteImg.defaultFacesRight
    val leanDir = if (wantsRight) 1f else -1f

    var offsetX = 0f
    var offsetY = (if (isFloating) -4f - 2.5f * sin(animTime * 4.5f) else 0f) - airborneZ
    var scaleX = 1f
    var scaleY = 1f
    var tiltDeg = 0f

    when (animState) {
        AnimState.IDLE -> {
            val breath = sin(animTime * 3.4f)
            scaleY = 1f + 0.018f * breath
            scaleX = 1f - 0.010f * breath
        }
        AnimState.WALK -> {
            val bob = abs(sin(animTime * 6.2f))
            offsetY -= bob * (if (hasMultiFrame) 0.7f else 1.4f)
        }
        AnimState.RUN -> {
            val hop = abs(sin(animTime * 14f))
            offsetY -= hop * (if (hasMultiFrame) 2.0f else 3.6f)
            tiltDeg = 4.0f * leanDir
            if (hop < 0.35f) {
                drawCircle(
                    color = Color(0x55E8DFC8),
                    radius = 3.0f,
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
        AnimState.KICK -> {
            val lunge = when {
                attackProgress < 0.22f -> -3.0f
                attackProgress < 0.62f -> 8.5f
                else -> 2.0f
            }
            tiltDeg = -7.5f * leanDir
            offsetX += facing.dx * lunge
            offsetY += facing.dy * lunge - 2.2f
            scaleX = 1.07f
            scaleY = 0.98f
        }
        AnimState.GUARD -> {
            scaleX = 1.04f
            scaleY = 0.94f
            tiltDeg = -3.0f * leanDir
        }
        AnimState.PUSH -> {
            val thrust = if (attackProgress < 0.6f) 6.5f else 2.0f
            offsetX += facing.dx * thrust
            offsetY += facing.dy * thrust
            tiltDeg = 6.5f * leanDir
            scaleX = 1.06f
            scaleY = 0.97f
        }
        AnimState.DODGE -> {
            tiltDeg = 10f * leanDir
            offsetY -= 2.5f
            withTransform({
                translate(x - facing.dx * 9f, y - facing.dy * 9f + offsetY)
                scale(if (mirrorX) -1f else 1f, 1f, pivot = Offset.Zero)
                rotate(tiltDeg, pivot = Offset(0f, -scaledTargetH * 0.45f))
            }) {
                drawImage(
                    image = spriteImg.bitmap,
                    dstOffset = IntOffset((-drawW / 2f).toInt(), (-scaledTargetH).toInt()),
                    dstSize = IntSize(drawW.toInt(), scaledTargetH.toInt()),
                    alpha = 0.35f * clampedAlpha,
                    colorFilter = ColorFilter.tint(Color(0x997BE3FF), BlendMode.SrcAtop),
                    filterQuality = FilterQuality.None
                )
            }
        }
        AnimState.HURT -> {
            offsetX += if (((animTime * 40f).toInt() % 2) == 0) -2.2f else 2.2f
            tiltDeg = if (wantsRight) -9f else 9f
        }
        AnimState.DEAD, AnimState.FALL -> {
            offsetY += 6f
            tiltDeg = if (wantsRight) -76f else 76f
            scaleY = 0.92f
        }
        AnimState.INTERACT, AnimState.TALK -> {
            val nod = abs(sin(animTime * 7.2f))
            offsetY -= nod * 1.4f
            scaleY = 1f + 0.024f * nod
            tiltDeg = 2.5f * leanDir * sin(animTime * 3.6f)
        }
        AnimState.GESTURE -> {
            val pulse = sin(animTime * 8f)
            offsetX += 2.2f * leanDir * abs(pulse)
            offsetY -= abs(pulse) * 2.4f
            tiltDeg = 5.5f * leanDir
            scaleX = 1.04f
        }
        AnimState.JUMP -> {
            val arc = abs(sin(animTime * 7f))
            offsetY -= 7f + arc * 6f
            scaleY = 1.06f
            scaleX = 0.95f
        }
        AnimState.GET_UP -> {
            val rise = abs(sin(animTime * 5f))
            offsetY -= rise * 1.6f
            tiltDeg = -10f * leanDir * (1f - rise)
            scaleY = 0.90f + 0.10f * rise
        }
        AnimState.CAST -> {
            val pulse = 0.5f + 0.5f * sin(animTime * 10f)
            offsetY -= 3f + pulse * 2f
            scaleY = 1.05f
            tiltDeg = -4f * leanDir
            drawCircle(
                color = Color(0xFF9BE7FF).copy(alpha = 0.32f * clampedAlpha),
                radius = scaledTargetH * (0.42f + pulse * 0.12f),
                center = Offset(x, y - scaledTargetH * 0.5f)
            )
        }
    }

    if (isBlocking) {
        val guardDeg = Math.toDegrees(atan2(facing.dy.toDouble(), facing.dx.toDouble())).toFloat()
        val r = scaledTargetH * 0.48f
        val cy = y - scaledTargetH * 0.45f - airborneZ
        drawArc(
            color = Color(0xBB7BE3FF),
            startAngle = guardDeg - 58f,
            sweepAngle = 116f,
            useCenter = false,
            topLeft = Offset(x - r, cy - r),
            size = Size(r * 2f, r * 2f),
            style = Stroke(width = 3.2f, cap = StrokeCap.Round)
        )
        drawCircle(
            color = Color(0x447BE3FF),
            radius = r * 0.92f,
            center = Offset(x, cy),
            style = Stroke(width = 1.6f)
        )
    }

    val colorFilter = when {
        isHurt -> ColorFilter.tint(Color(0x88FF3850), BlendMode.SrcAtop)
        tintHex != 0L && tintHex != 0xFFFFFFFFL -> ColorFilter.tint(Color(tintHex), BlendMode.Modulate)
        else -> null
    }

    withTransform({
        translate(x + offsetX, y + offsetY)
        scale(if (mirrorX) -scaleX else scaleX, scaleY, pivot = Offset.Zero)
        rotate(tiltDeg, pivot = Offset(0f, -scaledTargetH * 0.45f))
    }) {
        drawImage(
            image = spriteImg.bitmap,
            dstOffset = IntOffset((-drawW / 2f).toInt(), (-scaledTargetH).toInt()),
            dstSize = IntSize(drawW.toInt().coerceAtLeast(1), scaledTargetH.toInt().coerceAtLeast(1)),
            alpha = clampedAlpha,
            colorFilter = colorFilter,
            filterQuality = FilterQuality.None
        )
    }
}

private fun DrawScope.drawSpriteProp(prop: WorldProp, animFrame: Int, worldAnimTime: Float) {
    val spriteImg = PixelArtSprites.getPropSpriteImage(prop.type, prop.angle, prop.variant, animFrame)
    if (spriteImg != null) {
        val aspect = spriteImg.widthPx.toFloat() / spriteImg.heightPx.coerceAtLeast(1).toFloat()
        val (targetH, ySink) = when (prop.type) {
            PropType.BUILDING_ROYAL_PALACE -> 276f to 16f
            PropType.BUILDING_GAZEBO_BLUE -> if (prop.variant == 1) 136f to 14f else 104f to 12f
            PropType.BUILDING_RED_INN, PropType.BUILDING_BLUE_SHOP -> 190f to 14f
            PropType.BUILDING_MANOR -> 208f to 14f
            PropType.BUILDING_CATHEDRAL_KEEP -> 228f to 14f
            PropType.BUILDING_CLOCK_SPIRE -> 244f to 14f
            PropType.BUILDING_TWIN_GABLE -> 212f to 14f
            PropType.BUILDING_TERRACOTTA_TAVERN -> 196f to 14f
            PropType.BUILDING_SLATE_GUILD -> 186f to 14f
            PropType.BUILDING_CARVED_HALL -> 192f to 14f
            PropType.BUILDING_BLACKSMITH_FORGE -> 176f to 14f
            PropType.BUILDING_STONE_BARRACKS -> 198f to 14f
            PropType.BUILDING_BLUE_WATCHTOWER -> 214f to 14f
            PropType.BUILDING_THATCHED_COTTAGE -> 168f to 14f
            PropType.BUILDING_BROWN_COTTAGE -> 174f to 14f
            PropType.BUILDING_ARCH_GATEHOUSE -> 172f to 12f
            PropType.LOOT_HOUSE_EXT -> 168f to 16f
            PropType.SLUM_SHACK -> 152f to 14f
            PropType.FOUNTAIN_PLAZA -> 152f to 36f
            PropType.STATUE_WINGED -> 144f to 14f
            PropType.STATUE_LION -> 64f to 10f
            PropType.ROYAL_BANNER_BLUE -> if (prop.variant == 1) 96f to 10f else 72f to 8f
            PropType.STONE_BALUSTRADE -> 42f to 6f
            PropType.FLOWERBED_RECT -> 42f to 8f
            PropType.GATE_ARCH_PIER -> 104f to 10f
            PropType.NOTICE_BOARD -> 72f to 10f
            PropType.TREE_LUSH -> 132f to 14f
            PropType.TREE_PINE -> 138f to 12f
            PropType.TREE_CYPRESS -> 124f to 10f
            PropType.IRON_STREETLAMP -> 108f to 8f
            PropType.BRAZIER_PILLAR -> 76f to 10f
            PropType.WISHING_WELL -> 78f to 12f
            PropType.HAY_WOODPILE -> 54f to 8f
            PropType.ROSE_ARCH -> 126f to 14f
            PropType.ROYAL_STATUE -> 116f to 14f
            PropType.ROYAL_BANNER -> 108f to 10f
            PropType.TAVERN_COUNTER -> 86f to 12f
            PropType.FLOWER_CART -> 82f to 12f
            PropType.STALL_APPA_WAGON -> 100f to 14f
            PropType.STALL_CARAVAN_WAGON -> 92f to 14f
            PropType.STALL_ARMORY_TENT, PropType.STALL_FLORIST_CANOPY -> 84f to 12f
            PropType.STALL_CANVAS_BOOTH, PropType.STALL_TEA_PINK -> 84f to 12f
            PropType.STALL_AWNING_ORANGE -> 76f to 10f
            PropType.STALL_ABBLE, PropType.STALL_POTION -> 76f to 12f
            PropType.ALLEY_DEBRIS -> 60f to 10f
            else -> 40f to 6f
        }
        val drawW = targetH * aspect
        val shadowW = drawW * 0.74f
        val shadowH = when (prop.type) {
            PropType.TREE_LUSH, PropType.TREE_PINE, PropType.TREE_CYPRESS -> 16f
            PropType.IRON_STREETLAMP, PropType.ROYAL_BANNER_BLUE -> 10f
            PropType.STONE_BALUSTRADE, PropType.FLOWERBED_RECT -> 8f
            else -> 18f
        }
        drawOval(
            color = Color(0x4D080510),
            topLeft = Offset(prop.x - shadowW / 2f, prop.y - shadowH / 2f + 4f),
            size = Size(shadowW, shadowH)
        )

        val swayDeg = when (prop.type) {
            PropType.TREE_LUSH -> sin(worldAnimTime * 1.8f + prop.x * 0.05f) * 1.15f
            PropType.TREE_PINE -> sin(worldAnimTime * 1.5f + prop.x * 0.04f) * 0.9f
            PropType.TREE_CYPRESS -> sin(worldAnimTime * 2.1f + prop.y * 0.05f) * 1.35f
            else -> 0f
        }

        val tint = when {
            prop.type == PropType.STALL_CARAVAN_WAGON ||
                prop.type == PropType.STALL_ARMORY_TENT ||
                prop.type == PropType.STALL_FLORIST_CANOPY ||
                prop.type == PropType.STALL_APPA_WAGON ||
                prop.type == PropType.STALL_TEA_PINK ||
                prop.type == PropType.STALL_AWNING_ORANGE ||
                prop.type == PropType.STALL_CANVAS_BOOTH -> null
            prop.shopId == "bazaar_apothecary" -> ColorFilter.tint(Color(0x2836D6E8), BlendMode.SrcAtop)
            prop.shopId == "plaza_armory" -> ColorFilter.tint(Color(0x2C9EB0C7), BlendMode.SrcAtop)
            prop.shopId == "plaza_bakery" -> ColorFilter.tint(Color(0x2CF5B642), BlendMode.SrcAtop)
            prop.shopId == "plaza_curio" -> ColorFilter.tint(Color(0x2CA864F5), BlendMode.SrcAtop)
            prop.shopId == "plaza_tea" -> ColorFilter.tint(Color(0x2438D98A), BlendMode.SrcAtop)
            prop.shopId == "plaza_tailor" -> ColorFilter.tint(Color(0x206890F0), BlendMode.SrcAtop)
            prop.shopId == "plaza_provisions" -> ColorFilter.tint(Color(0x2048B8D8), BlendMode.SrcAtop)
            prop.type == PropType.STALL_POTION -> ColorFilter.tint(Color(0x2236D6E8), BlendMode.SrcAtop)
            else -> null
        }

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

    val bmp = PixelArtSprites.getPropSprite(prop.type, prop.opened, animFrame, prop.variant)
    val (w, h, offX, offY) = when (prop.type) {
        PropType.CLOTHESLINE -> QuadSize(64, 58, 32f, 48f)
        PropType.BOOKSHELF -> QuadSize(52, 56, 26f, 46f)
        PropType.WOOD_TABLE -> QuadSize(54, 46, 27f, 34f)
        PropType.WOOD_FENCE -> QuadSize(52, 42, 26f, 34f)
        PropType.BUSH_CLUSTER -> QuadSize(48, 44, 24f, 34f)
        PropType.MUSHROOM_LOG -> QuadSize(52, 42, 26f, 32f)
        PropType.GARDEN_FLOWER -> QuadSize(44, 40, 22f, 30f)
        PropType.ROCK_MOSS -> QuadSize(44, 40, 22f, 30f)
        PropType.RUG_CARPET -> QuadSize(96, 64, 48f, 32f)
        PropType.KONBINI_SHELF -> QuadSize(64, 80, 32f, 68f)
        PropType.KONBINI_FRIDGE -> QuadSize(96, 72, 48f, 60f)
        PropType.KONBINI_COUNTER -> QuadSize(128, 64, 64f, 48f)
        PropType.KONBINI_BACK_SHELF -> QuadSize(96, 64, 48f, 52f)
        PropType.KONBINI_FREEZER -> QuadSize(64, 64, 32f, 50f)
        PropType.KONBINI_MAGAZINE_RACK -> QuadSize(64, 72, 32f, 58f)
        PropType.KONBINI_COFFEE_TRASH -> QuadSize(96, 64, 48f, 52f)
        PropType.KONBINI_EAT_IN -> QuadSize(80, 64, 40f, 50f)
        PropType.KONBINI_SIGN_BOARD -> QuadSize(48, 56, 24f, 48f)
        PropType.KONBINI_SLIDING_DOOR -> QuadSize(128, 72, 64f, 54f)
        PropType.KONBINI_WINDOW_WALL -> QuadSize(128, 64, 64f, 52f)
        PropType.KONBINI_BAG -> QuadSize(28, 28, 14f, 22f)
        PropType.INSIGNIA_RELIC -> QuadSize(26, 26, 13f, 20f)
        else -> QuadSize(38, 38, 19f, 30f)
    }
    if (prop.type == PropType.INSIGNIA_RELIC) {
        val pulse = 0.55f + 0.45f * abs(sin(worldAnimTime * 5f))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFD84D).copy(alpha = 0.55f * pulse), Color.Transparent),
                center = Offset(prop.x, prop.y - 8f),
                radius = 22f
            ),
            radius = 22f,
            center = Offset(prop.x, prop.y - 8f)
        )
    }
    drawImage(
        image = bmp,
        dstOffset = IntOffset((prop.x - offX).toInt(), (prop.y - offY).toInt()),
        dstSize = IntSize(w, h),
        filterQuality = FilterQuality.None
    )
}

private data class QuadSize(val w: Int, val h: Int, val offX: Float, val offY: Float)
