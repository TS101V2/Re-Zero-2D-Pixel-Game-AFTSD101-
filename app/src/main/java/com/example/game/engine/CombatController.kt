package com.example.game.engine

import com.example.game.graphics.GameMapData
import com.example.game.model.AnimState
import com.example.game.model.CombatActionState
import com.example.game.model.CombatEffect
import com.example.game.model.Direction8
import com.example.game.model.EnemyArchetype
import com.example.game.model.EnemyRuntime
import com.example.game.model.MapId
import com.example.game.model.PlayableCharacterId
import com.example.game.model.PlayerRuntime
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Real-time Action RPG combat controller handling:
 * - Formal state machine for Subaru & party attack/combo/dodge/block/hurt/dead states
 * - Swept melee & projectile hit detection
 * - Momentum knockback with wall collision clamping + hit-stop impact frames
 */
class CombatController(
    private val onPlaySfx: (String) -> Unit = {},
    private val onShowToast: (String) -> Unit = {},
    private val onScreenShake: (Float, Float) -> Unit = { _, _ -> },
    private val onHitStop: (Float) -> Unit = {},
    private val onSpawnEffect: (CombatEffect) -> Unit = {},
    private val onLearnBossPattern: (String) -> Unit = {},
    private val onEnemyDefeated: (EnemyRuntime) -> Unit = {},
    private val onElsaReinhardFinale: (EnemyRuntime) -> Unit = {},
    private val onPlayerFatalBlow: (String) -> Unit = {}
) {
    private var effectSeq: Long = 10_000L

    fun resetPlayerCombatState(player: PlayerRuntime) {
        player.combatActionState = CombatActionState.LOCOMOTION
        player.combatStateTimer = 0f
        player.combatStateDuration = 0f
        player.comboStep = 0
        player.comboWindowTimer = 0f
        player.comboQueued = false
        player.activeHitFired = false
        player.pendingAttackIsSpecial = false
        player.knockbackX = 0f
        player.knockbackY = 0f
        player.attackCooldown = 0f
        player.attackAnimTimer = 0f
        player.dodgeTimer = 0f
        player.dodgeCooldown = 0f
        player.hurtTimer = 0f
        player.deadTimer = 0f
        player.invulnTimer = 0f
        player.isBlocking = false
        player.animState = AnimState.IDLE
    }

    /**
     * Advances player combat state machine, locomotion, knockback decay, and buffered combos.
     * Returns true if footstep audio should play this frame.
     */
    fun stepPlayer(
        dt: Float,
        player: PlayerRuntime,
        map: GameMapData,
        rawMoveX: Float,
        rawMoveY: Float,
        isSprinting: Boolean,
        currentMapId: MapId,
        enemies: List<EnemyRuntime>,
        autoTargetAssist: Boolean
    ): Boolean {
        if (player.combatActionState == CombatActionState.DEAD || player.animState == AnimState.DEAD) {
            player.combatActionState = CombatActionState.DEAD
            player.animState = AnimState.DEAD
            player.deadTimer -= dt
            return false
        }

        // Tick cooldowns & timers
        if (player.attackCooldown > 0f) player.attackCooldown = (player.attackCooldown - dt).coerceAtLeast(0f)
        if (player.attackAnimTimer > 0f) player.attackAnimTimer = (player.attackAnimTimer - dt).coerceAtLeast(0f)
        if (player.specialCooldown > 0f) player.specialCooldown = (player.specialCooldown - dt).coerceAtLeast(0f)
        if (player.dodgeTimer > 0f) player.dodgeTimer = (player.dodgeTimer - dt).coerceAtLeast(0f)
        if (player.dodgeCooldown > 0f) player.dodgeCooldown = (player.dodgeCooldown - dt).coerceAtLeast(0f)
        if (player.invulnTimer > 0f) player.invulnTimer = (player.invulnTimer - dt).coerceAtLeast(0f)
        if (player.hurtTimer > 0f) player.hurtTimer = (player.hurtTimer - dt).coerceAtLeast(0f)
        if (player.comboWindowTimer > 0f) {
            player.comboWindowTimer = (player.comboWindowTimer - dt).coerceAtLeast(0f)
            if (player.comboWindowTimer <= 0f && player.combatActionState == CombatActionState.LOCOMOTION) {
                player.comboStep = 0
            }
        }

        // Apply player knockback recoil (with wall collision clamping)
        if (hypot(player.knockbackX, player.knockbackY) > 6f) {
            moveWithCollision(player, map, player.knockbackX * dt, player.knockbackY * dt)
            player.knockbackX *= 0.82f
            player.knockbackY *= 0.82f
        } else {
            player.knockbackX = 0f
            player.knockbackY = 0f
        }

        if (!isSprinting) {
            player.stamina = (player.stamina + dt * 24f).coerceAtMost(100f)
        }

        val mag = hypot(rawMoveX, rawMoveY)
        val nx = if (mag > 1f) rawMoveX / mag else rawMoveX
        val ny = if (mag > 1f) rawMoveY / mag else rawMoveY
        var movedInLocomotion = false

        when (player.combatActionState) {
            CombatActionState.HURT_RECOIL -> {
                player.combatStateTimer -= dt
                player.animState = AnimState.HURT
                if (player.combatStateTimer <= 0f) {
                    player.combatActionState = if (player.isBlocking) CombatActionState.BLOCK_STANCE else CombatActionState.LOCOMOTION
                }
            }

            CombatActionState.DODGE_DASH -> {
                player.combatStateTimer -= dt
                val dashSpeed = player.activeCharacter.speed * 2.45f
                moveWithCollision(player, map, player.facing.dx * dashSpeed * dt, player.facing.dy * dashSpeed * dt)
                player.animState = AnimState.DODGE
                if (player.combatStateTimer <= 0f) {
                    player.combatActionState = if (player.isBlocking) CombatActionState.BLOCK_STANCE else CombatActionState.LOCOMOTION
                }
            }

            CombatActionState.ATTACK_WINDUP -> {
                player.combatStateTimer -= dt
                player.animState = AnimState.ATTACK
                // Allow slight directional pivot during wind-up
                if (mag > 0.25f) {
                    player.facing = Direction8.fromVector(nx, ny, player.facing)
                }
                if (player.combatStateTimer <= 0f) {
                    enterAttackStrike(player, currentMapId, enemies, autoTargetAssist)
                }
            }

            CombatActionState.ATTACK_STRIKE -> {
                player.combatStateTimer -= dt
                player.animState = AnimState.ATTACK
                // Forward melee lunge during active strike frames
                val lungeSpeed = if (player.comboStep == 2) 128f else 88f
                moveWithCollision(player, map, player.facing.dx * lungeSpeed * dt, player.facing.dy * lungeSpeed * dt)
                if (player.combatStateTimer <= 0f) {
                    enterAttackRecovery(player)
                }
            }

            CombatActionState.ATTACK_RECOVERY -> {
                player.combatStateTimer -= dt
                player.animState = AnimState.ATTACK
                if (player.combatStateTimer <= 0f) {
                    if (player.comboQueued) {
                        player.comboQueued = false
                        player.comboStep = (player.comboStep + 1) % 3
                        beginAttackWindup(player, isSpecial = false)
                    } else {
                        player.combatActionState = if (player.isBlocking) CombatActionState.BLOCK_STANCE else CombatActionState.LOCOMOTION
                        player.comboWindowTimer = 0.55f
                    }
                }
            }

            CombatActionState.BLOCK_STANCE, CombatActionState.LOCOMOTION -> {
                if (player.isBlocking) {
                    player.combatActionState = CombatActionState.BLOCK_STANCE
                } else {
                    player.combatActionState = CombatActionState.LOCOMOTION
                }
                if (mag > 0.12f) {
                    val sprintActive = isSprinting && player.stamina > 4f && !player.isBlocking
                    if (sprintActive) player.stamina = (player.stamina - dt * 28f).coerceAtLeast(0f)
                    val speedMult = when {
                        player.isBlocking -> 0.45f
                        sprintActive -> 1.58f
                        else -> 1.0f
                    }
                    val moveSpeed = player.activeCharacter.speed * speedMult
                    moveWithCollision(player, map, nx * moveSpeed * dt, ny * moveSpeed * dt)
                    player.facing = Direction8.fromVector(nx, ny, player.facing)
                    player.animState = if (sprintActive) AnimState.RUN else AnimState.WALK
                    movedInLocomotion = true
                } else {
                    player.animState = AnimState.IDLE
                }
            }

            CombatActionState.DEAD -> {
                player.animState = AnimState.DEAD
            }
        }

        player.animTime += dt
        return movedInLocomotion
    }

    /**
     * Triggers standard attack or queues the next combo swing if already mid-swing.
     */
    fun triggerAttack(player: PlayerRuntime): Boolean {
        if (player.combatActionState == CombatActionState.DEAD || player.animState == AnimState.DEAD) return false
        if (player.combatActionState == CombatActionState.HURT_RECOIL || player.combatActionState == CombatActionState.DODGE_DASH) return false

        if (player.combatActionState == CombatActionState.ATTACK_STRIKE ||
            player.combatActionState == CombatActionState.ATTACK_RECOVERY
        ) {
            player.comboQueued = true
            return true
        }
        if (player.combatActionState == CombatActionState.ATTACK_WINDUP || player.attackCooldown > 0f) return false

        if (player.comboWindowTimer <= 0f) {
            player.comboStep = 0
        }
        beginAttackWindup(player, isSpecial = false)
        return true
    }

    fun triggerSpecial(player: PlayerRuntime): Boolean {
        if (player.combatActionState == CombatActionState.DEAD || player.animState == AnimState.DEAD) return false
        if (player.specialCooldown > 0f) return false
        val char = player.activeCharacter
        if (player.mp < char.specialCost) {
            onShowToast("Not enough MP for ${char.specialName}!")
            return false
        }
        player.mp -= char.specialCost
        player.specialCooldown = 2.6f
        player.comboQueued = false
        beginAttackWindup(player, isSpecial = true)
        return true
    }

    fun triggerDodge(player: PlayerRuntime): Boolean {
        if (player.combatActionState == CombatActionState.DEAD || player.animState == AnimState.DEAD) return false
        if (player.dodgeCooldown > 0f || player.stamina < 18f) return false
        // Dodge can cancel recovery/windup cleanly!
        player.stamina -= 18f
        player.dodgeTimer = 0.22f
        player.dodgeCooldown = 0.55f
        player.invulnTimer = 0.30f
        player.comboQueued = false
        player.combatActionState = CombatActionState.DODGE_DASH
        player.combatStateDuration = 0.22f
        player.combatStateTimer = 0.22f
        player.animState = AnimState.DODGE
        onSpawnEffect(
            newEffect("spark", player.x, player.y, colorHex = 0xFFE8E4F5, radius = 14f, life = 0.20f)
        )
        onPlaySfx("wind")
        return true
    }

    fun setBlocking(player: PlayerRuntime, blocking: Boolean) {
        player.isBlocking = blocking
        if (player.combatActionState == CombatActionState.LOCOMOTION && blocking) {
            player.combatActionState = CombatActionState.BLOCK_STANCE
        } else if (player.combatActionState == CombatActionState.BLOCK_STANCE && !blocking) {
            player.combatActionState = CombatActionState.LOCOMOTION
        }
    }

    private fun beginAttackWindup(player: PlayerRuntime, isSpecial: Boolean) {
        val windupDur = if (player.activeCharacter == PlayableCharacterId.RAM) 0.055f else 0.07f
        player.isBlocking = false
        player.pendingAttackIsSpecial = isSpecial
        player.activeHitFired = false
        player.combatActionState = CombatActionState.ATTACK_WINDUP
        player.combatStateDuration = windupDur
        player.combatStateTimer = windupDur
        player.attackAnimTimer = 0.28f
        player.animState = AnimState.ATTACK
    }

    private fun enterAttackStrike(
        player: PlayerRuntime,
        currentMapId: MapId,
        enemies: List<EnemyRuntime>,
        autoTargetAssist: Boolean
    ) {
        val strikeDur = 0.13f
        player.combatActionState = CombatActionState.ATTACK_STRIKE
        player.combatStateDuration = strikeDur
        player.combatStateTimer = strikeDur

        // Snap facing toward nearest enemy in front if assist enabled
        var dirX = player.facing.dx
        var dirY = player.facing.dy
        if (autoTargetAssist) {
            val nearest = enemies.filter { it.mapId == currentMapId && !it.defeated }
                .minByOrNull { hypot(it.x - player.x, it.y - player.y) }
            if (nearest != null && hypot(nearest.x - player.x, nearest.y - player.y) < 148f) {
                val d = hypot(nearest.x - player.x, nearest.y - player.y).coerceAtLeast(1f)
                dirX = (nearest.x - player.x) / d
                dirY = (nearest.y - player.y) / d
                player.facing = Direction8.fromVector(dirX, dirY, player.facing)
            }
        }

        if (player.pendingAttackIsSpecial) {
            executeSpecialEffects(player)
        } else {
            executeStandardStrikeEffects(player, dirX, dirY)
        }
        player.activeHitFired = true
    }

    private fun enterAttackRecovery(player: PlayerRuntime) {
        val recoveryDur = if (player.comboStep == 2) 0.15f else 0.11f
        player.combatActionState = CombatActionState.ATTACK_RECOVERY
        player.combatStateDuration = recoveryDur
        player.combatStateTimer = recoveryDur
        player.attackCooldown = if (player.activeCharacter == PlayableCharacterId.RAM) 0.14f else 0.18f
    }

    private fun executeStandardStrikeEffects(player: PlayerRuntime, dirX: Float, dirY: Float) {
        val char = player.activeCharacter
        val angle = atan2(dirY, dirX)
        val comboMult = if (player.comboStep == 2) 1.45f else 1.0f
        val baseDmg = char.attackPower + if (char == PlayableCharacterId.SUBARU) player.equippedWeaponBonus else 0
        val dmg = (baseDmg * comboMult).toInt().coerceAtLeast(1)
        val radiusBoost = if (player.comboStep == 2) 8f else 0f

        when (char) {
            PlayableCharacterId.SUBARU -> {
                onSpawnEffect(
                    newEffect(
                        kind = "slash",
                        x = player.x + dirX * 24f,
                        y = player.y + dirY * 24f,
                        angle = angle,
                        damage = dmg,
                        colorHex = if (player.comboStep == 2) 0xFFFFB74D else 0xFFF57C2A,
                        radius = 28f + radiusBoost,
                        isMagic = false,
                        life = 0.22f
                    )
                )
                onPlaySfx("swing")
            }
            PlayableCharacterId.EMILIA -> {
                onSpawnEffect(
                    newEffect(
                        kind = "ice",
                        x = player.x + dirX * 16f,
                        y = player.y + dirY * 16f,
                        vx = dirX * 270f,
                        vy = dirY * 270f,
                        angle = angle,
                        damage = dmg,
                        colorHex = 0xFF7BE3FF,
                        radius = 18f + radiusBoost * 0.4f,
                        isMagic = true,
                        life = 0.55f
                    )
                )
                onPlaySfx("ice")
            }
            PlayableCharacterId.REM -> {
                onSpawnEffect(
                    newEffect(
                        kind = "slash",
                        x = player.x + dirX * 28f,
                        y = player.y + dirY * 28f,
                        angle = angle,
                        damage = dmg,
                        colorHex = 0xFF5FA8FF,
                        radius = 38f + radiusBoost,
                        isMagic = false,
                        life = 0.26f
                    )
                )
                onPlaySfx("swing")
            }
            PlayableCharacterId.RAM -> {
                onSpawnEffect(
                    newEffect(
                        kind = "wind",
                        x = player.x + dirX * 16f,
                        y = player.y + dirY * 16f,
                        vx = dirX * 295f,
                        vy = dirY * 295f,
                        angle = angle,
                        damage = dmg,
                        colorHex = 0xFFFF82B2,
                        radius = 20f + radiusBoost * 0.4f,
                        isMagic = true,
                        life = 0.45f
                    )
                )
                onPlaySfx("wind")
            }
            PlayableCharacterId.BEATRICE -> {
                onSpawnEffect(
                    newEffect(
                        kind = "yin",
                        x = player.x + dirX * 16f,
                        y = player.y + dirY * 16f,
                        vx = dirX * 235f,
                        vy = dirY * 235f,
                        angle = angle,
                        damage = dmg,
                        colorHex = 0xFFD06BFF,
                        radius = 22f + radiusBoost * 0.4f,
                        isMagic = true,
                        life = 0.65f
                    )
                )
                onPlaySfx("yin")
            }
        }
    }

    private fun executeSpecialEffects(player: PlayerRuntime) {
        when (player.activeCharacter) {
            PlayableCharacterId.SUBARU -> {
                onSpawnEffect(
                    newEffect("yin", player.x, player.y, damage = 22, colorHex = 0xFF7B3FE4, radius = 66f, isMagic = true, life = 0.6f)
                )
                onShowToast("Subaru cast Shamac!")
                onPlaySfx("yin")
            }
            PlayableCharacterId.EMILIA -> {
                val baseAngle = atan2(player.facing.dy, player.facing.dx)
                for (offset in listOf(-0.45f, -0.22f, 0f, 0.22f, 0.45f)) {
                    val a = baseAngle + offset
                    onSpawnEffect(
                        newEffect(
                            "ice", player.x, player.y,
                            vx = cos(a) * 255f, vy = sin(a) * 255f,
                            angle = a, damage = 26, colorHex = 0xFF7BE3FF, radius = 20f, isMagic = true, life = 0.65f
                        )
                    )
                }
                onPlaySfx("ice")
            }
            PlayableCharacterId.REM -> {
                player.hp = (player.hp + 35).coerceAtMost(player.maxHp)
                onSpawnEffect(
                    newEffect("water", player.x, player.y, damage = 42, colorHex = 0xFF5FA8FF, radius = 68f, isMagic = true, life = 0.55f)
                )
                onPlaySfx("water")
            }
            PlayableCharacterId.RAM -> {
                for (i in 0 until 8) {
                    val a = (i * Math.PI / 4.0).toFloat()
                    onSpawnEffect(
                        newEffect(
                            "wind", player.x, player.y,
                            vx = cos(a) * 245f, vy = sin(a) * 245f,
                            angle = a, damage = 28, colorHex = 0xFFFF82B2, radius = 22f, isMagic = true, life = 0.55f
                        )
                    )
                }
                onPlaySfx("wind")
            }
            PlayableCharacterId.BEATRICE -> {
                onSpawnEffect(
                    newEffect("yin", player.x, player.y, damage = 58, colorHex = 0xFFD06BFF, radius = 84f, isMagic = true, life = 0.7f)
                )
                onScreenShake(0.25f, 6f)
                onPlaySfx("yin")
            }
        }
    }

    fun damagePlayer(
        player: PlayerRuntime,
        amount: Int,
        sourceDescription: String,
        attackerX: Float = player.x,
        attackerY: Float = player.y
    ) {
        if (player.invulnTimer > 0f || player.combatActionState == CombatActionState.DEAD || player.animState == AnimState.DEAD) return

        val blocked = player.isBlocking || player.combatActionState == CombatActionState.BLOCK_STANCE
        val finalDmg = if (blocked) (amount * 0.3f).toInt().coerceAtLeast(2) else amount
        player.hp = (player.hp - finalDmg).coerceAtLeast(0)
        player.invulnTimer = 0.55f
        player.comboQueued = false

        val pushAngle = atan2(player.y - attackerY, player.x - attackerX)
        val pushForce = if (blocked) 70f else 155f
        player.knockbackX = cos(pushAngle) * pushForce
        player.knockbackY = sin(pushAngle) * pushForce

        if (!blocked) {
            player.hurtTimer = 0.28f
            player.combatActionState = CombatActionState.HURT_RECOIL
            player.combatStateDuration = 0.28f
            player.combatStateTimer = 0.28f
            player.animState = AnimState.HURT
            onScreenShake(0.20f, 6f)
            onPlaySfx("hurt")
        } else {
            onSpawnEffect(newEffect("spark", player.x, player.y, colorHex = 0xFF7BE3FF, radius = 16f, life = 0.2f))
            onScreenShake(0.10f, 2.5f)
            onPlaySfx("hit")
        }

        onSpawnEffect(
            newEffect(
                kind = "text",
                x = player.x,
                y = player.y - 24f,
                vy = -25f,
                label = if (blocked) "GUARD -$finalDmg" else "-$finalDmg",
                colorHex = if (blocked) 0xFF7BE3FF else 0xFFE0485A,
                life = 0.65f
            )
        )

        if (player.hp <= 0) {
            player.combatActionState = CombatActionState.DEAD
            player.animState = AnimState.DEAD
            player.deadTimer = 1.15f
            onPlaySfx("rbd")
            onPlayerFatalBlow(sourceDescription)
        }
    }

    fun tickEnemies(
        dt: Float,
        map: GameMapData,
        player: PlayerRuntime,
        currentMapId: MapId,
        enemies: List<EnemyRuntime>
    ) {
        val activeEnemies = enemies.filter { it.mapId == currentMapId && !it.defeated }
        for (enemy in activeEnemies) {
            enemy.animTime += dt
            if (enemy.hurtTimer > 0f) enemy.hurtTimer = (enemy.hurtTimer - dt).coerceAtLeast(0f)
            if (enemy.attackCooldown > 0f) enemy.attackCooldown = (enemy.attackCooldown - dt).coerceAtLeast(0f)

            // Wall-safe knockback sliding
            if (hypot(enemy.knockbackX, enemy.knockbackY) > 4f) {
                val kx = enemy.x + enemy.knockbackX * dt
                val ky = enemy.y + enemy.knockbackY * dt
                if (!map.isSolidAtWorld(kx, enemy.y)) enemy.x = kx.coerceIn(16f, map.worldWidth - 16f)
                if (!map.isSolidAtWorld(enemy.x, ky)) enemy.y = ky.coerceIn(16f, map.worldHeight - 16f)
                enemy.knockbackX *= 0.84f
                enemy.knockbackY *= 0.84f
            }

            if (enemy.archetype == EnemyArchetype.ELSA_BOSS && enemy.phase == 1 && enemy.hp < enemy.maxHp * 0.55f) {
                enemy.phase = 2
                enemy.speed *= 1.25f
                onSpawnEffect(newEffect("text", enemy.x, enemy.y - 26f, label = "PHASE 2: COAT SHED!", colorHex = 0xFFE0485A, life = 1.2f))
                onShowToast("Elsa shed her cloak—her speed surged!")
            }

            val dx = player.x - enemy.x
            val dy = player.y - enemy.y
            val dist = hypot(dx, dy)

            if (enemy.attackWindup > 0f) {
                enemy.attackWindup -= dt
                if (enemy.attackWindup <= 0f) {
                    val strikeReach = enemy.attackRange + 14f
                    if (dist <= strikeReach) {
                        damagePlayer(player, enemy.attackDamage, "${enemy.name} in ${map.id.displayName}", enemy.x, enemy.y)
                    }
                    if (enemy.archetype == EnemyArchetype.ELSA_BOSS) {
                        onSpawnEffect(
                            newEffect(
                                "slash",
                                enemy.x + enemy.facing.dx * 22f,
                                enemy.y + enemy.facing.dy * 22f,
                                angle = atan2(dy, dx),
                                colorHex = 0xFFA855F7,
                                radius = 34f,
                                fromPlayer = false,
                                life = 0.25f
                            )
                        )
                        onPlaySfx("swing")
                    }
                    enemy.attackCooldown = if (enemy.archetype == EnemyArchetype.ELSA_BOSS) 1.05f else 1.45f
                }
                continue
            }

            if (dist < enemy.aggroRange && dist > enemy.attackRange) {
                val vx = (dx / dist) * enemy.speed * dt
                val vy = (dy / dist) * enemy.speed * dt
                if (!map.isSolidAtWorld(enemy.x + vx, enemy.y)) enemy.x += vx
                if (!map.isSolidAtWorld(enemy.x, enemy.y + vy)) enemy.y += vy
                enemy.facing = Direction8.fromVector(dx, dy, enemy.facing)
            } else if (dist <= enemy.attackRange && enemy.attackCooldown <= 0f) {
                enemy.facing = Direction8.fromVector(dx, dy, enemy.facing)
                enemy.attackWindup = if (enemy.archetype == EnemyArchetype.ELSA_BOSS) 0.34f else 0.45f
                onSpawnEffect(newEffect("ring", enemy.x, enemy.y, colorHex = 0xFFE0485A, radius = enemy.attackRange, life = enemy.attackWindup))
            }
        }
    }

    fun tickCombatEffects(
        dt: Float,
        currentMapId: MapId,
        player: PlayerRuntime,
        enemies: List<EnemyRuntime>,
        effects: MutableList<CombatEffect>,
        reinhardRecruited: Boolean
    ) {
        val expired = mutableListOf<CombatEffect>()
        for (ef in effects.toList()) {
            ef.life -= dt
            if (ef.life <= 0f) {
                expired.add(ef)
                continue
            }
            val prevX = ef.x
            val prevY = ef.y
            ef.x += ef.vx * dt
            ef.y += ef.vy * dt
            if (ef.fromPlayer && ef.damage > 0) {
                for (enemy in enemies) {
                    if (enemy.mapId != currentMapId || enemy.defeated || enemy.id in ef.hitIds) continue
                    val dist = pointToSegmentDistance(enemy.x, enemy.y, prevX, prevY, ef.x, ef.y)
                    if (dist <= ef.radius + 18f) {
                        ef.hitIds.add(enemy.id)
                        applyDamageToEnemy(player, enemy, ef, reinhardRecruited)
                    }
                }
            }
        }
        if (expired.isNotEmpty()) {
            effects.removeAll(expired.toSet())
        }
    }

    private fun applyDamageToEnemy(
        player: PlayerRuntime,
        enemy: EnemyRuntime,
        ef: CombatEffect,
        reinhardRecruited: Boolean
    ) {
        if (enemy.archetype == EnemyArchetype.ELSA_BOSS && ef.isMagic && enemy.magicShieldCharges > 0) {
            enemy.magicShieldCharges--
            onLearnBossPattern("elsa_coat_blocks_one_magic")
            onSpawnEffect(newEffect("text", enemy.x, enemy.y - 24f, label = "COAT WARDED MAGIC!", colorHex = 0xFFA06BFF, life = 1.0f))
            onShowToast("Elsa's coat nullified 1 magic attack! Now her magic ward is broken!")
            onPlaySfx("yin")
            return
        }

        enemy.hp = (enemy.hp - ef.damage).coerceAtLeast(0)
        enemy.hurtTimer = 0.22f
        val kAngle = atan2(enemy.y - player.y, enemy.x - player.x)
        val knockPower = if (enemy.archetype == EnemyArchetype.ELSA_BOSS) 115f else 175f
        enemy.knockbackX = cos(kAngle) * knockPower
        enemy.knockbackY = sin(kAngle) * knockPower
        onHitStop(0.038f)
        onScreenShake(0.14f, 4.2f)
        onPlaySfx("hit")
        onSpawnEffect(newEffect("spark", enemy.x, enemy.y, colorHex = ef.colorHex, radius = 16f, life = 0.22f))
        onSpawnEffect(newEffect("text", enemy.x, enemy.y - 20f, vx = 0f, vy = -28f, label = "-${ef.damage}", colorHex = 0xFFFFE58F, life = 0.6f))

        if (enemy.hp <= 0) {
            onEnemyDefeated(enemy)
        } else if (enemy.archetype == EnemyArchetype.ELSA_BOSS && enemy.hp <= enemy.maxHp * 0.2f && reinhardRecruited) {
            enemy.defeated = true
            onPlaySfx("heal")
            onElsaReinhardFinale(enemy)
        }
    }

    fun resolvePlayerPoseIndex(player: PlayerRuntime): Int = when (player.combatActionState) {
        CombatActionState.ATTACK_WINDUP,
        CombatActionState.ATTACK_STRIKE,
        CombatActionState.ATTACK_RECOVERY -> 3
        CombatActionState.DODGE_DASH -> 1
        CombatActionState.LOCOMOTION,
        CombatActionState.BLOCK_STANCE -> when (player.animState) {
            AnimState.WALK -> 1 + ((player.animTime * 6.5f).toInt() and 1)
            AnimState.RUN -> 1 + ((player.animTime * 11.5f).toInt() and 1)
            else -> 0
        }
        CombatActionState.HURT_RECOIL,
        CombatActionState.DEAD -> 0
    }

    private fun moveWithCollision(player: PlayerRuntime, map: GameMapData, dx: Float, dy: Float) {
        val half = 7f
        val nextX = player.x + dx
        val blockedX = map.isSolidAtWorld(nextX - half, player.y - 3f) ||
            map.isSolidAtWorld(nextX + half, player.y - 3f) ||
            map.isSolidAtWorld(nextX - half, player.y + 8f) ||
            map.isSolidAtWorld(nextX + half, player.y + 8f)
        if (!blockedX) player.x = nextX.coerceIn(16f, map.worldWidth - 16f)

        val nextY = player.y + dy
        val blockedY = map.isSolidAtWorld(player.x - half, nextY - 3f) ||
            map.isSolidAtWorld(player.x + half, nextY - 3f) ||
            map.isSolidAtWorld(player.x - half, nextY + 8f) ||
            map.isSolidAtWorld(player.x + half, nextY + 8f)
        if (!blockedY) player.y = nextY.coerceIn(16f, map.worldHeight - 16f)
    }

    private fun pointToSegmentDistance(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val vx = x2 - x1
        val vy = y2 - y1
        val lenSq = vx * vx + vy * vy
        if (lenSq < 0.001f) return hypot(px - x1, py - y1)
        val t = (((px - x1) * vx + (py - y1) * vy) / lenSq).coerceIn(0f, 1f)
        return hypot(px - (x1 + t * vx), py - (y1 + t * vy))
    }

    private fun newEffect(
        kind: String,
        x: Float,
        y: Float,
        vx: Float = 0f,
        vy: Float = 0f,
        angle: Float = 0f,
        radius: Float = 24f,
        damage: Int = 0,
        fromPlayer: Boolean = true,
        isMagic: Boolean = false,
        colorHex: Long = 0xFFFFFFFF,
        label: String = "",
        life: Float = 0.35f
    ): CombatEffect = CombatEffect(
        id = effectSeq++,
        kind = kind,
        x = x,
        y = y,
        vx = vx,
        vy = vy,
        angle = angle,
        radius = radius,
        damage = damage,
        fromPlayer = fromPlayer,
        isMagic = isMagic,
        colorHex = colorHex,
        label = label,
        life = life,
        maxLife = life
    )
}
