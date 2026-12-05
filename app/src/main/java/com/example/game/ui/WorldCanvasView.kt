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
import com.example.game.model.CombatActionState
import com.example.game.model.Direction8
import com.example.game.model.EnemyArchetype
import com.example.game.model.EnemyRuntime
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
            // Hi-res landscape-tuned zoom clamped via GameBalance constants
            val zoom = (minOf(viewW, viewH) / 310f).coerceIn(
                GameBalance.CAMERA_ZOOM_MIN,
                GameBalance.CAMERA_ZOOM_MAX
            )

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

                // 2. Ground Rugs, Portals & Pounce Landing Shadows (frustum-culled for huge plaza performance)
                val camCenterX = camX + visibleWorldW * 0.5f
                val camCenterY = camY + visibleWorldH * 0.5f
                val cullHalfW = visibleWorldW * 0.65f + 220f
                val cullHalfH = visibleWorldH * 0.65f + 280f
                val mapProps = engine.props.filter {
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
                        val isTargetPortal = prop.id == hud.waypointPortalId && hud.waypointMapId == engine.currentMapId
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
                if (hud.waypointMapId == engine.currentMapId && hud.dialogue == null && hud.activeCutscene == null) {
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
                for (npc in engine.npcs) {
                    if (npc.mapId != engine.currentMapId) continue
                    if (hideEmiliaPreRescue && (npc.id == NpcId.EMILIA || npc.id == NpcId.PUCK)) continue
                    val n = npc
                    val isQuestTargetNpc = n.id == hud.waypointNpcId && hud.waypointMapId == engine.currentMapId
                    renderList.add(RenderEntry(n.y) {
                        val npcState = if (n.isMoving) AnimState.WALK else AnimState.IDLE
                        // Relaxed ~5.6 fps walk cycle cadence so strolling townsfolk look calm & upright
                        val walkFrame = (n.animTime * 5.6f).toInt()
                        val animFrames = PixelArtSprites.getNpcAnimFrames(n.id)
                        val spriteImg = animFrames?.let {
                            when (npcState) {
                                AnimState.WALK -> if (it.walkFrames.isNotEmpty()) {
                                    it.walkFrames[walkFrame % it.walkFrames.size]
                                } else it.idle
                                else -> it.idle
                            }
                        }
                        val fallbackBmp = if (spriteImg == null) {
                            PixelArtSprites.getNpcFrame(n.id, n.facing, n.isMoving, walkFrame)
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
                            attackProgress = 0f,
                            isHurt = false,
                            isBlocking = false,
                            spriteImg = spriteImg,
                            hasMultiFrame = animFrames?.isMultiFrame == true,
                            fallbackBitmap = fallbackBmp,
                            targetHeight = targetH,
                            isFloating = n.id == NpcId.PUCK,
                            tintHex = PixelArtSprites.getNpcTintHex(n.id)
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
                        if (isQuestTargetNpc && hud.dialogue == null) {
                            drawQuestBangBadge(n.x, n.y - targetH - 22f, engine.worldAnimTime, labelPaint)
                        }
                    })
                }

                for (enemy in liveEnemiesOnMap) {
                    val e = enemy
                    renderList.add(RenderEntry(e.y) {
                        val isWindup = e.attackWindup > 0f
                        val eState = when {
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
                                AnimState.ATTACK -> it.attack
                                AnimState.RUN -> if ((runFrame and 1) == 0) it.runA else it.runB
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
                                isHurt = e.hurtTimer > 0f || e.staggerTimer > 0f,
                                isAttacking = isWindup,
                                frameIndex = if (e.isSprinting) runFrame else walkFrame,
                                isMoving = e.isMoving || e.isSprinting
                            )
                        } else null
                        val targetH = when (e.archetype) {
                            EnemyArchetype.WOLGARM_PUP -> 42f
                            EnemyArchetype.WOLGARM_ALPHA -> 56f
                            EnemyArchetype.SLUM_BRUTE -> 54f
                            EnemyArchetype.ELSA_BOSS -> 51f
                            else -> 48f
                        }

                        // Ground telegraph rings beneath enemy sprite
                        drawEnemyTelegraph(e, targetH, engine.worldAnimTime, labelPaint)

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
                            targetHeight = targetH,
                            airborneZ = e.airborneZ,
                            tintHex = e.tintHex
                        )

                        // Overhead compact HP bar (always shown on bosses & elite high-HP Loop 1 thugs)
                        val isEliteThug = e.maxHp >= 1000 && e.archetype != EnemyArchetype.ELSA_BOSS
                        if (e.hp < e.maxHp || e.archetype == EnemyArchetype.ELSA_BOSS || e.archetype == EnemyArchetype.WOLGARM_ALPHA || isEliteThug) {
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

                        // Elsa taunt speech bubble (or mini-boss callout)
                        val taunt = e.tauntText
                        if (e.tauntTimer > 0f && !taunt.isNullOrBlank()) {
                            drawTauntBubble(e.x, e.y - targetH - e.airborneZ - 14f, taunt, labelPaint)
                        }
                    })
                }

                val p = engine.player
                renderList.add(RenderEntry(p.y) {
                    val poseIdx = engine.combatController.resolvePlayerPoseIndex(p)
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
                            p.animState == AnimState.ATTACK || p.animState == AnimState.KICK || p.animState == AnimState.PUSH || poseIdx == 3 -> it.attack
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
                        targetHeight = targetH
                    )
                })

                renderList.sortBy { it.sortY }
                renderList.forEach { it.draw(this) }

                // Floating bobbing golden '!' badge over active quest portal target
                if (hud.waypointPortalId != null && hud.waypointMapId == engine.currentMapId && hud.dialogue == null) {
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

                // 6. Warm Point Light Halos (dimmed slightly during HEAVY_RAIN)
                val isDark = map.isInterior || hud.timePhase == TimePhase.DUSK || hud.timePhase == TimePhase.NIGHT
                val rainDim = if (hud.weather == WeatherType.HEAVY_RAIN && !map.isInterior) 0.68f else 1f
                val lightAlphaScale = (if (isDark) 1f else 0.42f) * rainDim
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
                        else -> Unit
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
            } else if (hud.weather == WeatherType.HEAVY_RAIN && !map.isInterior) {
                drawRect(Color(0x220B182E))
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
                hud.activeCutscene == null &&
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
    tintHex: Long = 0L
) {
    // 1. Grounded elliptical shadow (stays on the ground & shrinks gently when airborne)
    val airScale = (1f - (airborneZ / 72f)).coerceIn(0.45f, 1f)
    val baseShadowW = if (animState == AnimState.DODGE) targetHeight * 0.42f else targetHeight * 0.56f
    val shadowW = baseShadowW * airScale
    drawOval(
        color = Color(0x66080510),
        topLeft = Offset(x - shadowW / 2f, y - 4f),
        size = Size(shadowW, 8.5f * airScale)
    )

    if (spriteImg == null) {
        if (fallbackBitmap != null) {
            drawImage(
                image = fallbackBitmap,
                dstOffset = IntOffset((x - 23f).toInt(), (y - 42f - airborneZ).toInt()),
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
            // Calm, upright strolling gait — minimal vertical bob, no frantic forward tilt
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
            // Extended low/high kick lunge with dynamic rear counter-lean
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
            // Braced defensive stance, slightly lowered center of gravity
            scaleX = 1.04f
            scaleY = 0.94f
            tiltDeg = -3.0f * leanDir
        }
        AnimState.PUSH -> {
            // Double-palm forward shove thrust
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
            tiltDeg = 4f * leanDir
        }
    }

    if (isBlocking) {
        val guardDeg = Math.toDegrees(atan2(facing.dy.toDouble(), facing.dx.toDouble())).toFloat()
        val r = targetHeight * 0.48f
        val cy = y - targetHeight * 0.45f - airborneZ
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
        rotate(tiltDeg, pivot = Offset(0f, -targetHeight * 0.45f))
    }) {
        drawImage(
            image = spriteImg.bitmap,
            dstOffset = IntOffset((-drawW / 2f).toInt(), (-targetHeight).toInt()),
            dstSize = IntSize(drawW.toInt(), targetHeight.toInt()),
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
            PropType.FOUNTAIN_PLAZA -> 144f to 36f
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
            PropType.STALL_CARAVAN_WAGON -> 92f to 14f
            PropType.STALL_ARMORY_TENT, PropType.STALL_FLORIST_CANOPY -> 84f to 12f
            PropType.STALL_CANVAS_BOOTH -> 80f to 12f
            PropType.STALL_ABBLE, PropType.STALL_POTION -> 76f to 12f
            PropType.ALLEY_DEBRIS -> 60f to 10f
            else -> 40f to 6f
        }
        val drawW = targetH * aspect
        val shadowW = drawW * 0.74f
        val shadowH = when (prop.type) {
            PropType.TREE_LUSH, PropType.TREE_PINE, PropType.TREE_CYPRESS -> 16f
            PropType.IRON_STREETLAMP -> 10f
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
                prop.type == PropType.STALL_FLORIST_CANOPY -> null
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

    val bmp = PixelArtSprites.getPropSprite(prop.type, prop.opened, animFrame)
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
        else -> QuadSize(38, 38, 19f, 30f)
    }
    drawImage(
        image = bmp,
        dstOffset = IntOffset((prop.x - offX).toInt(), (prop.y - offY).toInt()),
        dstSize = IntSize(w, h),
        filterQuality = FilterQuality.None
    )
}

private data class QuadSize(val w: Int, val h: Int, val offX: Float, val offY: Float)
