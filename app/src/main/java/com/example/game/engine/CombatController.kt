package com.example.game.engine

import com.example.game.data.SkillComboModifiers
import com.example.game.graphics.GameMapData
import com.example.game.model.AnimState
import com.example.game.model.AttackClass
import com.example.game.model.CombatActionState
import com.example.game.model.CombatEffect
import com.example.game.model.Direction8
import com.example.game.model.EnemyArchetype
import com.example.game.model.EnemyIntent
import com.example.game.model.EnemyRuntime
import com.example.game.model.EquipmentCatalog
import com.example.game.model.MapId
import com.example.game.model.MoveEffect
import com.example.game.model.PlayableCharacterId
import com.example.game.model.PlayerCombatInput
import com.example.game.model.PlayerRuntime
import com.example.game.model.TelegraphLevel
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Real-time Action RPG combat controller handling:
 * - Data-driven 18+ move ComboTable state machine (fists, iron pipe, kukri variants)
 * - Stamina economy with red-flash lockout when exhausted
 * - Timed PARRY (120ms freeze, 1.0s stun, 1.2s vs Elsa Dash-Cross Slash, 0.9s riposte window)
 * - GUARD hold (70% mitigation, guard meter, GUARD_BREAK stagger) & Guard-Counter Jab
 * - PUSH shove (2-tile knockback, windup interrupt, wall-splat, enemy collide)
 * - Air juggles on light enemies (WOLGARM_PUP & staggered humans; bosses immune)
 * - Grab escape (mash PUNCH 5x or tap PUSH within 350ms)
 * - Adaptive EnemyAI delegation (parry/guard/grab/anti-kite/3-phase Elsa)
 */
class CombatController(
    private val onPlaySfx: (String) -> Unit = {},
    private val onShowToast: (String) -> Unit = {},
    private val onScreenShake: (Float, Float) -> Unit = { _, _ -> },
    private val onHitStop: (Float) -> Unit = {},
    private val onHaptic: (Long) -> Unit = {},
    private val onSpawnEffect: (CombatEffect) -> Unit = {},
    private val onLearnBossPattern: (String) -> Unit = {},
    private val onEnemyDefeated: (EnemyRuntime) -> Unit = {},
    private val onElsaReinhardFinale: (EnemyRuntime) -> Unit = {},
    private val onPlayerFatalBlow: (String, EnemyArchetype?) -> Unit = { _, _ -> }
) {
    private var effectSeq: Long = 10_000L
    private var activeParticleCount: Int = 0
    var skillModifiers: SkillComboModifiers = SkillComboModifiers()

    val enemyAI: EnemyAI = EnemyAI(
        onPlaySfx = onPlaySfx,
        onShowToast = onShowToast,
        onSpawnEffect = { emitEffect(it) },
        onDamagePlayer = { player, amount, sourceDesc, attacker, attackClass, parryable, moveId, blind, bleed ->
            applyIncomingEnemyHit(
                player = player,
                amount = amount,
                sourceDescription = sourceDesc,
                attacker = attacker,
                attackClass = attackClass,
                parryable = parryable,
                moveId = moveId,
                appliesBlind = blind,
                appliesBleed = bleed
            )
        },
        onGrabPlayer = { player, attacker, label ->
            beginPlayerGrabbed(player, attacker, label)
        }
    )

    fun resetPlayerCombatState(player: PlayerRuntime) {
        player.combatActionState = CombatActionState.LOCOMOTION
        player.combatStateTimer = 0f
        player.combatStateDuration = 0f
        player.activeMoveId = null
        player.lastAttackId = ""
        player.queuedInput = null
        player.comboStep = 0
        player.comboWindowTimer = 0f
        player.comboQueued = false
        player.comboCount = 0
        player.comboDamage = 0
        player.comboTimerSec = 0f
        player.activeHitFired = false
        player.activeHitCancelled = false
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
        player.isGuardHeld = false
        player.continuousGuardSec = 0f
        player.guardCooldownTimer = 0f
        player.parryWindowTimer = 0f
        player.riposteTimer = 0f
        player.grabEscapeTimer = 0f
        player.grabMashCount = 0
        player.grabbedByEnemyId = null
        player.bleedTimer = 0f
        player.blindTimer = 0f
        player.maxStamina = GameBalance.BASE_MAX_STAMINA * skillModifiers.maxStaminaMult
        player.stamina = player.maxStamina
        player.maxGuardMeter = GameBalance.BASE_MAX_GUARD_METER * skillModifiers.maxGuardMult
        player.guardMeter = player.maxGuardMeter
        player.animState = AnimState.IDLE
    }

    /** Primary unified entry point for all Circular Action Ring and keyboard combat inputs. */
    fun handleCombatInput(
        player: PlayerRuntime,
        input: PlayerCombatInput,
        currentMapId: MapId = MapId.ROYAL_PLAZA,
        enemies: List<EnemyRuntime> = emptyList()
    ): Boolean {
        if (player.combatActionState == CombatActionState.DEAD || player.animState == AnimState.DEAD) return false

        // Grab escape mechanics: PUSH once within first 350ms OR mash PUNCH 5 times!
        if (player.combatActionState == CombatActionState.GRABBED) {
            if (input == PlayerCombatInput.PUSH && player.grabElapsedSec <= GameBalance.GRAB_PUSH_INSTANT_WINDOW_SEC) {
                breakOutOfGrab(player, enemies, "SHOVE BREAK!")
                return true
            }
            if (input == PlayerCombatInput.PUNCH_TAP) {
                player.grabMashCount++
                onHaptic(GameBalance.HAPTIC_TAP_MS)
                if (player.grabMashCount >= GameBalance.GRAB_MASH_REQUIRED) {
                    breakOutOfGrab(player, enemies, "ESCAPED!")
                }
                return true
            }
            return false
        }

        if (player.combatActionState == CombatActionState.HURT_RECOIL ||
            player.combatActionState == CombatActionState.GUARD_BREAK ||
            player.combatActionState == CombatActionState.DODGE_DASH
        ) return false

        when (input) {
            PlayerCombatInput.GUARD_TAP -> return triggerParry(player)
            PlayerCombatInput.GUARD_HOLD_RELEASE -> {
                setBlocking(player, false)
                return true
            }
            PlayerCombatInput.MAGIC -> return triggerSpecial(player)
            else -> {}
        }

        val inStrikeOrRecovery = player.combatActionState in setOf(
            CombatActionState.ATTACK_STRIKE, CombatActionState.ATTACK_RECOVERY,
            CombatActionState.KICK_STRIKE, CombatActionState.KICK_RECOVERY,
            CombatActionState.PUSH_SHOVE
        )
        if (inStrikeOrRecovery) {
            player.queuedInput = input
            player.comboQueued = true
            return true
        }
        val inWindup = player.combatActionState == CombatActionState.ATTACK_WINDUP ||
            player.combatActionState == CombatActionState.KICK_WINDUP
        if (inWindup || player.attackCooldown > 0f) return false

        val equipStats = EquipmentCatalog.computeStats(player.activeCharacter, player.equipped)
        val linkBase = if (player.comboWindowTimer > 0f) player.activeMoveId else null
        val node = ComboTable.resolveNode(
            input = input,
            currentMoveId = linkBase,
            weaponStyle = equipStats.weaponStyle,
            isGuardHeld = player.isGuardHeld || player.isBlocking,
            riposteActive = player.riposteTimer > 0f
        ) ?: return false

        if (player.stamina < node.staminaCost) {
            player.staminaFlashTimer = 0.35f
            onPlaySfx("ui_move")
            return false
        }
        player.stamina = (player.stamina - node.staminaCost).coerceAtLeast(0f)
        if (node.moveId.startsWith("riposte_")) {
            player.riposteTimer = 0f
        }
        if (linkBase == null) player.comboStep = 0 else player.comboStep = (player.comboStep + 1) % 4
        startComboNode(player, node)
        enemyAI.recordPlayerMove(node.moveId, currentMapId, enemies)
        onHaptic(GameBalance.HAPTIC_TAP_MS)
        return true
    }

    /** Timed GUARD tap (<200ms) opens the active parry window. */
    fun triggerParry(player: PlayerRuntime): Boolean {
        if (player.combatActionState == CombatActionState.DEAD ||
            player.combatActionState == CombatActionState.GUARD_BREAK ||
            player.combatActionState == CombatActionState.GRABBED
        ) return false
        if (player.guardCooldownTimer > 0f) {
            onPlaySfx("ui_move")
            return false
        }
        if (player.stamina < GameBalance.STAMINA_COST_PARRY) {
            player.staminaFlashTimer = 0.35f
            onPlaySfx("ui_move")
            return false
        }
        player.stamina = (player.stamina - GameBalance.STAMINA_COST_PARRY).coerceAtLeast(0f)
        player.parryWindowTimer = GameBalance.PARRY_WINDOW_SEC
        player.parryWindowUntilMs = System.currentTimeMillis() + (GameBalance.PARRY_WINDOW_SEC * 1000L).toLong()
        player.combatActionState = CombatActionState.PARRY_WINDOW
        player.combatStateTimer = GameBalance.PARRY_WINDOW_SEC
        player.combatStateDuration = GameBalance.PARRY_WINDOW_SEC
        player.animState = AnimState.GUARD
        player.comboQueued = false
        player.queuedInput = null
        emitEffect(newEffect("ring", player.x, player.y, colorHex = 0xFFFFE082, radius = 24f, life = 0.22f))
        onHaptic(GameBalance.HAPTIC_TAP_MS)
        return true
    }

    /** Backward-compatible attack trigger delegating into the ComboTable graph. */
    fun triggerAttack(player: PlayerRuntime): Boolean =
        handleCombatInput(player, PlayerCombatInput.PUNCH_TAP)

    fun triggerSpecial(player: PlayerRuntime, customCost: Int? = null): Boolean {
        if (player.combatActionState == CombatActionState.DEAD || player.animState == AnimState.DEAD) return false
        if (player.specialCooldown > 0f) return false
        val char = player.activeCharacter
        val baseCost = customCost ?: char.specialCost
        val extraRemCost = if (char == PlayableCharacterId.REM && skillModifiers.remWaterHeal) 10 else 0
        val cost = ((baseCost + extraRemCost) * skillModifiers.specialCostMult).toInt().coerceAtLeast(6)
        if (player.mp < cost) {
            player.magicFlashTimer = 0.38f
            onPlaySfx("ui_move")
            onShowToast("Not enough MP for ${char.specialName}!")
            return false
        }
        player.mp -= cost
        player.specialCooldown = 2.6f
        player.comboQueued = false
        player.queuedInput = null
        player.activeMoveId = null
        player.pendingAttackIsSpecial = true
        player.activeHitFired = false
        player.isBlocking = false
        player.isGuardHeld = false
        player.combatActionState = CombatActionState.ATTACK_WINDUP
        player.combatStateDuration = 0.065f
        player.combatStateTimer = 0.065f
        player.attackAnimTimer = 0.28f
        player.animState = AnimState.ATTACK
        return true
    }

    /** Dodge cancels any windup or recovery cleanly for hit-and-run play. */
    fun triggerDodge(player: PlayerRuntime): Boolean {
        if (player.combatActionState == CombatActionState.DEAD ||
            player.combatActionState == CombatActionState.GRABBED ||
            player.combatActionState == CombatActionState.GUARD_BREAK
        ) return false
        val cost = GameBalance.STAMINA_COST_DODGE * skillModifiers.dodgeStaminaMult
        if (player.dodgeCooldown > 0f) return false
        if (player.stamina < cost) {
            player.staminaFlashTimer = 0.35f
            onPlaySfx("ui_move")
            return false
        }
        player.stamina = (player.stamina - cost).coerceAtLeast(0f)
        player.dodgeTimer = 0.22f
        player.dodgeCooldown = 0.48f
        player.invulnTimer = 0.30f
        player.comboQueued = false
        player.queuedInput = null
        player.isBlocking = false
        player.isGuardHeld = false
        player.combatActionState = CombatActionState.DODGE_DASH
        player.combatStateDuration = 0.22f
        player.combatStateTimer = 0.22f
        player.animState = AnimState.DODGE
        emitEffect(newEffect("dust", player.x, player.y, colorHex = 0xFFE8E4F5, radius = 14f, life = 0.22f))
        onPlaySfx("wind")
        onHaptic(GameBalance.HAPTIC_TAP_MS)
        return true
    }

    fun setBlocking(player: PlayerRuntime, blocking: Boolean) {
        if (blocking && (
                player.combatActionState == CombatActionState.GUARD_BREAK ||
                    player.combatActionState == CombatActionState.GRABBED ||
                    player.guardCooldownTimer > 0f
                )
        ) {
            if (player.guardCooldownTimer > 0f) onPlaySfx("ui_move")
            return
        }
        player.isBlocking = blocking
        player.isGuardHeld = blocking
        if (!blocking) player.continuousGuardSec = 0f
        if (player.combatActionState == CombatActionState.LOCOMOTION && blocking) {
            player.combatActionState = CombatActionState.GUARD_HOLD
        } else if ((player.combatActionState == CombatActionState.GUARD_HOLD || player.combatActionState == CombatActionState.BLOCK_STANCE) && !blocking) {
            player.combatActionState = CombatActionState.LOCOMOTION
        }
    }

    /** Advances player combat state machine, stamina, guard meter, bleed/blind, combos & locomotion. */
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

        // Sync dynamic stamina & guard caps with skills
        player.maxStamina = GameBalance.BASE_MAX_STAMINA * skillModifiers.maxStaminaMult
        player.maxGuardMeter = GameBalance.BASE_MAX_GUARD_METER * skillModifiers.maxGuardMult

        // Decay timers
        if (player.attackCooldown > 0f) player.attackCooldown = (player.attackCooldown - dt).coerceAtLeast(0f)
        if (player.attackAnimTimer > 0f) player.attackAnimTimer = (player.attackAnimTimer - dt).coerceAtLeast(0f)
        if (player.specialCooldown > 0f) player.specialCooldown = (player.specialCooldown - dt).coerceAtLeast(0f)
        if (player.dodgeTimer > 0f) player.dodgeTimer = (player.dodgeTimer - dt).coerceAtLeast(0f)
        if (player.dodgeCooldown > 0f) player.dodgeCooldown = (player.dodgeCooldown - dt).coerceAtLeast(0f)
        if (player.guardCooldownTimer > 0f) player.guardCooldownTimer = (player.guardCooldownTimer - dt).coerceAtLeast(0f)
        if (player.invulnTimer > 0f) player.invulnTimer = (player.invulnTimer - dt).coerceAtLeast(0f)
        if (player.hurtTimer > 0f) player.hurtTimer = (player.hurtTimer - dt).coerceAtLeast(0f)
        if (player.parryWindowTimer > 0f) player.parryWindowTimer = (player.parryWindowTimer - dt).coerceAtLeast(0f)
        if (player.riposteTimer > 0f) player.riposteTimer = (player.riposteTimer - dt).coerceAtLeast(0f)
        if (player.blindTimer > 0f) player.blindTimer = (player.blindTimer - dt).coerceAtLeast(0f)
        if (player.staminaFlashTimer > 0f) player.staminaFlashTimer = (player.staminaFlashTimer - dt).coerceAtLeast(0f)
        if (player.magicFlashTimer > 0f) player.magicFlashTimer = (player.magicFlashTimer - dt).coerceAtLeast(0f)

        // Bleed DoT from Elsa's Bowel Hunter Grab
        if (player.bleedTimer > 0f) {
            player.bleedTimer = (player.bleedTimer - dt).coerceAtLeast(0f)
            player.bleedTickAccum += dt
            if (player.bleedTickAccum >= 1.0f) {
                player.bleedTickAccum -= 1.0f
                player.hp = (player.hp - 3).coerceAtLeast(1)
                emitEffect(newEffect("text", player.x, player.y - 26f, vy = -18f, label = "-3 BLEED", colorHex = 0xFFE0485A, life = 0.55f))
            }
        }

        // Combo link & counter expiry
        if (player.comboWindowTimer > 0f) {
            player.comboWindowTimer = (player.comboWindowTimer - dt).coerceAtLeast(0f)
            if (player.comboWindowTimer <= 0f && isInLocomotion(player)) {
                player.comboStep = 0
                player.activeMoveId = null
            }
        }
        if (player.comboTimerSec > 0f) {
            player.comboTimerSec = (player.comboTimerSec - dt).coerceAtLeast(0f)
            if (player.comboTimerSec <= 0f && player.comboCount > 0) {
                if (player.comboCount >= 3) onPlaySfx("combo_drop")
                player.comboCount = 0
                player.comboDamage = 0
            }
        }

        // Knockback decay with wall clamping
        if (hypot(player.knockbackX, player.knockbackY) > 6f) {
            moveWithCollision(player, map, player.knockbackX * dt, player.knockbackY * dt)
            player.knockbackX *= 0.82f
            player.knockbackY *= 0.82f
        } else {
            player.knockbackX = 0f
            player.knockbackY = 0f
        }

        // Stamina & guard meter recovery
        val equipStats = EquipmentCatalog.computeStats(player.activeCharacter, player.equipped)
        var regenMult = if (equipStats.hasStaminaRegenBonus) 1f + GameBalance.APRON_STAMINA_REGEN_BONUS else 1f
        if (skillModifiers.adrenalSurge && player.hp <= player.maxHp * 0.30f) regenMult *= 2f
        if (player.isGuardHeld || player.isBlocking) {
            player.continuousGuardSec += dt
            player.stamina = (player.stamina - GameBalance.STAMINA_DRAIN_GUARD_PER_SEC * dt).coerceAtLeast(0f)
        } else {
            player.continuousGuardSec = 0f
            if (!isSprinting && isInLocomotion(player)) {
                player.stamina = (player.stamina + GameBalance.STAMINA_REGEN_IDLE_PER_SEC * regenMult * dt).coerceAtMost(player.maxStamina)
            }
            if (player.combatActionState != CombatActionState.GUARD_BREAK) {
                player.guardMeter = (player.guardMeter + GameBalance.GUARD_METER_REGEN_PER_SEC * dt).coerceAtMost(player.maxGuardMeter)
            }
        }

        val mag = hypot(rawMoveX, rawMoveY)
        val nx = if (mag > 1f) rawMoveX / mag else rawMoveX
        val ny = if (mag > 1f) rawMoveY / mag else rawMoveY
        var movedInLocomotion = false

        when (player.combatActionState) {
            CombatActionState.GRABBED -> {
                player.grabEscapeTimer -= dt
                player.grabElapsedSec += dt
                player.animState = AnimState.HURT
                if (player.grabEscapeTimer <= 0f) {
                    val holder = enemies.firstOrNull { it.id == player.grabbedByEnemyId }
                    player.grabbedByEnemyId = null
                    player.combatActionState = CombatActionState.LOCOMOTION
                    val dmg = ((holder?.attackDamage ?: 18) * 1.45f).toInt()
                    val label = if (holder != null) "${holder.name} — ${holder.lastMoveName} (${map.id.displayName})" else "Enemy Grab"
                    if (holder?.archetype == EnemyArchetype.ELSA_BOSS) {
                        player.bleedTimer = 3.0f
                    }
                    damagePlayerDirect(player, dmg, label, holder?.x ?: player.x, holder?.y ?: player.y, holder?.archetype)
                }
            }

            CombatActionState.GUARD_BREAK -> {
                player.combatStateTimer -= dt
                player.animState = AnimState.HURT
                if (player.combatStateTimer <= 0f) {
                    player.guardMeter = player.maxGuardMeter * 0.65f
                    player.combatActionState = CombatActionState.LOCOMOTION
                }
            }

            CombatActionState.PARRY_WINDOW -> {
                player.combatStateTimer -= dt
                player.animState = AnimState.GUARD
                if (player.combatStateTimer <= 0f) {
                    player.combatActionState = if (player.isGuardHeld) CombatActionState.GUARD_HOLD else CombatActionState.LOCOMOTION
                }
            }

            CombatActionState.HURT_RECOIL -> {
                player.combatStateTimer -= dt
                player.animState = AnimState.HURT
                if (player.combatStateTimer <= 0f) {
                    player.combatActionState = if (player.isGuardHeld) CombatActionState.GUARD_HOLD else CombatActionState.LOCOMOTION
                }
            }

            CombatActionState.DODGE_DASH -> {
                player.combatStateTimer -= dt
                val dashSpeed = player.activeCharacter.speed * 2.45f
                moveWithCollision(player, map, player.facing.dx * dashSpeed * dt, player.facing.dy * dashSpeed * dt)
                player.animState = AnimState.DODGE
                if (player.combatStateTimer <= 0f) {
                    player.combatActionState = if (player.isGuardHeld) CombatActionState.GUARD_HOLD else CombatActionState.LOCOMOTION
                }
            }

            CombatActionState.ATTACK_WINDUP, CombatActionState.KICK_WINDUP -> {
                player.combatStateTimer -= dt
                player.animState = if (player.combatActionState == CombatActionState.KICK_WINDUP) AnimState.KICK else AnimState.ATTACK
                if (mag > 0.25f) player.facing = Direction8.fromVector(nx, ny, player.facing)
                if (player.combatStateTimer <= 0f) {
                    enterActiveStrike(player, currentMapId, enemies, autoTargetAssist)
                }
            }

            CombatActionState.ATTACK_STRIKE, CombatActionState.KICK_STRIKE, CombatActionState.PUSH_SHOVE -> {
                player.combatStateTimer -= dt
                val node = player.activeMoveId?.let { ComboTable.nodes[it] }
                val lunge = node?.lungeSpeed ?: 88f
                moveWithCollision(player, map, player.facing.dx * lunge * dt, player.facing.dy * lunge * dt)
                player.animState = when (player.combatActionState) {
                    CombatActionState.KICK_STRIKE -> AnimState.KICK
                    CombatActionState.PUSH_SHOVE -> AnimState.PUSH
                    else -> AnimState.ATTACK
                }
                if (player.combatStateTimer <= 0f) {
                    enterRecovery(player, node)
                }
            }

            CombatActionState.ATTACK_RECOVERY, CombatActionState.KICK_RECOVERY -> {
                player.combatStateTimer -= dt
                player.animState = if (player.combatActionState == CombatActionState.KICK_RECOVERY) AnimState.KICK else AnimState.ATTACK
                if (player.combatStateTimer <= 0f) {
                    val queued = player.queuedInput ?: if (player.comboQueued) PlayerCombatInput.PUNCH_TAP else null
                    player.queuedInput = null
                    player.comboQueued = false
                    if (queued != null) {
                        val nextNode = ComboTable.resolveNode(
                            input = queued,
                            currentMoveId = player.activeMoveId,
                            weaponStyle = equipStats.weaponStyle,
                            isGuardHeld = player.isGuardHeld,
                            riposteActive = player.riposteTimer > 0f
                        )
                        if (nextNode != null && player.stamina >= nextNode.staminaCost) {
                            player.stamina = (player.stamina - nextNode.staminaCost).coerceAtLeast(0f)
                            player.comboStep = (player.comboStep + 1) % 4
                            startComboNode(player, nextNode)
                            enemyAI.recordPlayerMove(nextNode.moveId, currentMapId, enemies)
                        } else {
                            if (nextNode != null) player.staminaFlashTimer = 0.30f
                            exitToLocomotion(player)
                        }
                    } else {
                        exitToLocomotion(player)
                    }
                }
            }

            CombatActionState.GUARD_HOLD, CombatActionState.BLOCK_STANCE, CombatActionState.LOCOMOTION -> {
                val guarding = player.isGuardHeld || player.isBlocking
                player.combatActionState = if (guarding) CombatActionState.GUARD_HOLD else CombatActionState.LOCOMOTION
                if (mag > 0.12f) {
                    val sprintActive = isSprinting && player.stamina > 4f && !guarding
                    if (sprintActive) {
                        player.stamina = (player.stamina - GameBalance.STAMINA_DRAIN_SPRINT_PER_SEC * dt).coerceAtLeast(0f)
                    }
                    val speedMult = when {
                        guarding -> 0.42f
                        sprintActive -> 1.56f
                        else -> 0.96f // calm upright walking pace
                    }
                    val moveSpeed = player.activeCharacter.speed * speedMult
                    moveWithCollision(player, map, nx * moveSpeed * dt, ny * moveSpeed * dt)
                    player.facing = Direction8.fromVector(nx, ny, player.facing)
                    player.animState = when {
                        guarding -> AnimState.GUARD
                        sprintActive -> AnimState.RUN
                        else -> AnimState.WALK
                    }
                    movedInLocomotion = true
                } else {
                    player.animState = if (guarding) AnimState.GUARD else AnimState.IDLE
                }
            }

            CombatActionState.DEAD -> player.animState = AnimState.DEAD
        }

        player.animTime += dt
        return movedInLocomotion
    }

    private fun isInLocomotion(p: PlayerRuntime): Boolean =
        p.combatActionState == CombatActionState.LOCOMOTION ||
            p.combatActionState == CombatActionState.GUARD_HOLD ||
            p.combatActionState == CombatActionState.BLOCK_STANCE

    private fun startComboNode(player: PlayerRuntime, node: ComboNode) {
        player.pendingAttackIsSpecial = false
        player.activeMoveId = node.moveId
        player.lastAttackId = node.moveId
        player.activeHitFired = false
        player.activeHitCancelled = false
        player.isBlocking = false
        val wSec = node.windupSec()
        player.combatActionState = if (node.isKick) CombatActionState.KICK_WINDUP else CombatActionState.ATTACK_WINDUP
        player.combatStateDuration = wSec
        player.combatStateTimer = wSec
        player.attackAnimTimer = wSec + node.strikeSec() + node.recoverySec()
        player.animState = when {
            node.isKick -> AnimState.KICK
            node.isPush -> AnimState.PUSH
            else -> AnimState.ATTACK
        }
    }

    private fun enterActiveStrike(
        player: PlayerRuntime,
        currentMapId: MapId,
        enemies: List<EnemyRuntime>,
        autoTargetAssist: Boolean
    ) {
        val node = player.activeMoveId?.let { ComboTable.nodes[it] }
        val strikeDur = node?.strikeSec() ?: 0.13f
        player.combatActionState = when {
            node?.isPush == true -> CombatActionState.PUSH_SHOVE
            node?.isKick == true -> CombatActionState.KICK_STRIKE
            else -> CombatActionState.ATTACK_STRIKE
        }
        player.combatStateDuration = strikeDur
        player.combatStateTimer = strikeDur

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
        } else if (node != null) {
            executeComboStrike(player, node, dirX, dirY)
        }
        player.activeHitFired = true
    }

    private fun enterRecovery(player: PlayerRuntime, node: ComboNode?) {
        val baseRec = node?.recoverySec() ?: 0.12f
        val recDur = if (player.activeHitCancelled) baseRec * (1f - GameBalance.COMBO_CANCEL_RECOVERY_CUT) else baseRec
        player.combatActionState = if (node?.isKick == true) CombatActionState.KICK_RECOVERY else CombatActionState.ATTACK_RECOVERY
        player.combatStateDuration = recDur
        player.combatStateTimer = recDur
        player.attackCooldown = 0.06f
    }

    private fun exitToLocomotion(player: PlayerRuntime) {
        player.combatActionState = if (player.isGuardHeld) CombatActionState.GUARD_HOLD else CombatActionState.LOCOMOTION
        player.comboWindowTimer = GameBalance.COMBO_LINK_WINDOW_SEC * skillModifiers.comboWindowMult
    }

    private fun executeComboStrike(player: PlayerRuntime, node: ComboNode, dirX: Float, dirY: Float) {
        val char = player.activeCharacter
        val angle = atan2(dirY, dirX)
        val equipStats = EquipmentCatalog.computeStats(char, player.equipped)
        val basePower = char.attackPower + equipStats.atkBonus + (if (char.isMageRole()) equipStats.spellPowerBonus else 0)
        val escalation = (1f + player.comboCount * GameBalance.COMBO_ESCALATION_PER_HIT)
            .coerceAtMost(GameBalance.COMBO_ESCALATION_CAP)
        val mult = ComboTable.effectiveDamageMult(node, skillModifiers) * escalation
        val isCrit = equipStats.critChancePct > 0 && Random.nextInt(100) < equipStats.critChancePct
        val critMult = if (isCrit) GameBalance.CRIT_DAMAGE_MULT else 1f
        val dmg = (basePower * mult * critMult).toInt().coerceAtLeast(1)

        if (char == PlayableCharacterId.SUBARU || char == PlayableCharacterId.REM || node.isPush || node.isKick) {
            val hb = node.hitboxes.first()
            emitEffect(
                newEffect(
                    kind = if (node.isPush) "ring" else "slash",
                    x = player.x + dirX * hb.forwardOffset,
                    y = player.y + dirY * hb.forwardOffset,
                    angle = angle,
                    damage = dmg,
                    isCrit = isCrit,
                    moveId = node.moveId,
                    moveEffects = node.effects,
                    colorHex = if (char == PlayableCharacterId.REM) 0xFF5FA8FF else node.colorHex,
                    radius = hb.radius + if (char == PlayableCharacterId.REM) 8f else 0f,
                    isMagic = false,
                    life = 0.22f
                )
            )
            onPlaySfx(node.sfxId)
        } else {
            val (kind, spd, col, sfx) = when (char) {
                PlayableCharacterId.EMILIA -> Quad4("ice", 275f, 0xFF7BE3FF, "ice")
                PlayableCharacterId.RAM -> Quad4("wind", 295f, 0xFFFF82B2, "wind")
                else -> Quad4("yin", 240f, 0xFFD06BFF, "yin")
            }
            emitEffect(
                newEffect(
                    kind = kind,
                    x = player.x + dirX * 16f,
                    y = player.y + dirY * 16f,
                    vx = dirX * spd,
                    vy = dirY * spd,
                    angle = angle,
                    damage = dmg,
                    isCrit = isCrit,
                    moveId = node.moveId,
                    moveEffects = node.effects,
                    colorHex = col,
                    radius = 20f,
                    isMagic = true,
                    life = 0.55f
                )
            )
            onPlaySfx(sfx)
        }
    }

    private fun executeSpecialEffects(player: PlayerRuntime) {
        val equipStats = EquipmentCatalog.computeStats(player.activeCharacter, player.equipped)
        val spBonus = equipStats.spellPowerBonus
        when (player.activeCharacter) {
            PlayableCharacterId.SUBARU -> {
                // Canon weak Shamak yin veil (blinds/staggers nearby foes)
                emitEffect(
                    newEffect(
                        "yin", player.x, player.y, damage = 14 + spBonus,
                        moveId = "shamak", moveEffects = setOf(MoveEffect.STAGGER),
                        colorHex = 0xFF7B3FE4, radius = 64f, isMagic = true, life = 0.65f
                    )
                )
                onShowToast("Subaru cast Shamak!")
                onPlaySfx("yin")
            }
            PlayableCharacterId.EMILIA -> {
                val baseAngle = atan2(player.facing.dy, player.facing.dx)
                val offsets = listOf(-0.48f, -0.24f, 0f, 0.24f, 0.48f)
                for (offset in offsets) {
                    val a = baseAngle + offset
                    emitEffect(
                        newEffect(
                            "ice", player.x, player.y,
                            vx = cos(a) * 260f, vy = sin(a) * 260f,
                            angle = a, damage = 26 + spBonus, colorHex = 0xFF7BE3FF,
                            radius = 20f, isMagic = true, life = 0.65f
                        )
                    )
                }
                onPlaySfx("ice")
            }
            PlayableCharacterId.REM -> {
                val heal = if (skillModifiers.remWaterHeal) (player.maxHp * 0.25f).toInt() else 25
                player.hp = (player.hp + heal).coerceAtMost(player.maxHp)
                emitEffect(
                    newEffect("water", player.x, player.y, damage = 42 + spBonus, colorHex = 0xFF5FA8FF, radius = 72f, isMagic = true, life = 0.55f)
                )
                onPlaySfx("water")
            }
            PlayableCharacterId.RAM -> {
                for (i in 0 until 8) {
                    val a = (i * Math.PI / 4.0).toFloat()
                    emitEffect(
                        newEffect(
                            "wind", player.x, player.y,
                            vx = cos(a) * 250f, vy = sin(a) * 250f,
                            angle = a, damage = 28 + spBonus, colorHex = 0xFFFF82B2,
                            radius = 22f, isMagic = true, life = 0.55f
                        )
                    )
                }
                onPlaySfx("wind")
            }
            PlayableCharacterId.BEATRICE -> {
                emitEffect(
                    newEffect("yin", player.x, player.y, damage = 58 + spBonus, colorHex = 0xFFD06BFF, radius = 88f, isMagic = true, life = 0.72f)
                )
                onScreenShake(0.25f, GameBalance.SHAKE_HEAVY_PX)
                onPlaySfx("yin")
            }
        }
    }

    /** Public legacy-compatible player damage helper. */
    fun damagePlayer(
        player: PlayerRuntime,
        amount: Int,
        sourceDescription: String,
        attackerX: Float = player.x,
        attackerY: Float = player.y
    ) {
        applyIncomingEnemyHit(
            player = player,
            amount = amount,
            sourceDescription = sourceDescription,
            attacker = null,
            attackClass = AttackClass.NORMAL,
            parryable = true,
            moveId = "",
            appliesBlind = false,
            appliesBleed = false,
            fallbackX = attackerX,
            fallbackY = attackerY
        )
    }

    private fun applyIncomingEnemyHit(
        player: PlayerRuntime,
        amount: Int,
        sourceDescription: String,
        attacker: EnemyRuntime?,
        attackClass: AttackClass,
        parryable: Boolean,
        moveId: String,
        appliesBlind: Boolean,
        appliesBleed: Boolean,
        fallbackX: Float = attacker?.x ?: player.x,
        fallbackY: Float = attacker?.y ?: player.y
    ) {
        if (player.invulnTimer > 0f || player.combatActionState == CombatActionState.DEAD) return

        // 1. Timed PARRY check!
        if (parryable && (player.parryWindowTimer > 0f || player.combatActionState == CombatActionState.PARRY_WINDOW)) {
            val isElsaDash = attacker?.archetype == EnemyArchetype.ELSA_BOSS && moveId == "elsa_dash_cross"
            val stunSec = if (isElsaDash) GameBalance.PARRY_STUN_ELSA_DASH_SEC else GameBalance.PARRY_STUN_NORMAL_SEC
            attacker?.let {
                it.staggerTimer = stunSec
                it.attackWindup = 0f
                it.chainRemaining = 0
                it.intent = EnemyIntent.STAGGERED
                it.telegraphLevel = TelegraphLevel.NONE
                val pushA = atan2(it.y - player.y, it.x - player.x)
                it.knockbackX = cos(pushA) * 120f
                it.knockbackY = sin(pushA) * 120f
            }
            player.parryWindowTimer = 0f
            player.riposteTimer = GameBalance.RIPOSTE_WINDOW_SEC
            player.invulnTimer = 0.35f
            player.combatActionState = CombatActionState.LOCOMOTION
            player.stamina = (player.stamina + 12f).coerceAtMost(player.maxStamina)
            onHitStop(GameBalance.HITSTOP_PARRY_SEC)
            onScreenShake(0.18f, GameBalance.SHAKE_HEAVY_PX)
            onHaptic(GameBalance.HAPTIC_PARRY_MS)
            onPlaySfx("parry_flash")
            emitEffect(newEffect("spark", player.x, player.y, colorHex = 0xFFFFFFFF, radius = 26f, life = 0.28f))
            emitEffect(newEffect("ring", player.x, player.y, colorHex = 0xFFFFD54F, radius = 38f, life = 0.30f))
            emitEffect(
                newEffect(
                    "text", player.x, player.y - 30f, vy = -24f,
                    label = if (isElsaDash) "DASH PARRY! 1.2s STUN!" else "PARRY! RIPOSTE!",
                    colorHex = 0xFFFFD54F, life = 0.95f
                )
            )
            return
        }

        // 2. GUARD HOLD check (ignores UNBLOCKABLE & GRAB)
        val equipStats = EquipmentCatalog.computeStats(player.activeCharacter, player.equipped)
        val guarding = (player.isGuardHeld || player.isBlocking || player.combatActionState == CombatActionState.GUARD_HOLD) &&
            attackClass != AttackClass.UNBLOCKABLE && attackClass != AttackClass.GRAB

        if (guarding) {
            val guardDrain = if (attackClass == AttackClass.GUARD_BREAK) 65f else amount * 1.45f
            player.guardMeter = (player.guardMeter - guardDrain).coerceAtLeast(0f)
            if (player.guardMeter <= 0f) {
                // GUARD BREAK!
                player.isBlocking = false
                player.isGuardHeld = false
                player.combatActionState = CombatActionState.GUARD_BREAK
                player.combatStateTimer = GameBalance.GUARD_BREAK_STAGGER_SEC
                player.combatStateDuration = GameBalance.GUARD_BREAK_STAGGER_SEC
                player.animState = AnimState.HURT
                onScreenShake(0.22f, GameBalance.SHAKE_HEAVY_PX)
                onHaptic(GameBalance.HAPTIC_PARRY_MS)
                onPlaySfx("guard_break")
                emitEffect(newEffect("ring", player.x, player.y, colorHex = 0xFFFF5252, radius = 34f, life = 0.35f))
                emitEffect(newEffect("text", player.x, player.y - 28f, vy = -20f, label = "GUARD BREAK!", colorHex = 0xFFFF5252, life = 1.0f))
                val breakDmg = ((amount * 0.65f).toInt() - equipStats.defBonus).coerceAtLeast(1)
                damagePlayerDirect(player, breakDmg, sourceDescription, fallbackX, fallbackY, attacker?.archetype, overrideState = false)
                return
            }
            // Successful block: 70% reduction, then flat equipment defBonus (min 1)
            // Apply a slight guard cooldown after blocking a strike so player can't permanently turtle-spam.
            val reduced = (amount * GameBalance.GUARD_DAMAGE_TAKEN_MULT).toInt()
            val finalDmg = (reduced - equipStats.defBonus).coerceAtLeast(1)
            player.hp = (player.hp - finalDmg).coerceAtLeast(0)
            player.invulnTimer = 0.28f
            player.isBlocking = false
            player.isGuardHeld = false
            player.continuousGuardSec = 0f
            player.guardCooldownTimer = GameBalance.GUARD_SUCCESS_COOLDOWN_SEC
            if (player.combatActionState == CombatActionState.GUARD_HOLD || player.combatActionState == CombatActionState.BLOCK_STANCE) {
                player.combatActionState = CombatActionState.LOCOMOTION
            }
            val pushA = atan2(player.y - fallbackY, player.x - fallbackX)
            player.knockbackX = cos(pushA) * 64f
            player.knockbackY = sin(pushA) * 64f
            emitEffect(newEffect("spark", player.x, player.y, colorHex = 0xFF7BE3FF, radius = 16f, life = 0.20f))
            emitEffect(newEffect("text", player.x, player.y - 24f, vy = -22f, label = "GUARD -$finalDmg", colorHex = 0xFF7BE3FF, life = 0.55f))
            onScreenShake(0.08f, GameBalance.SHAKE_NORMAL_PX)
            onPlaySfx("guard_block")
            if (player.hp <= 0) handleFatal(player, sourceDescription, attacker?.archetype)
            return
        }

        // 3. Direct unblocked hit (apply Puck passive & flat armor DEF)
        var raw = amount
        if (player.activeCharacter == PlayableCharacterId.EMILIA && skillModifiers.puckFireWard) {
            raw = (raw * 0.88f).toInt()
        }
        val finalDmg = (raw - equipStats.defBonus).coerceAtLeast(1)
        if (appliesBlind) player.blindTimer = 2.0f
        if (appliesBleed) player.bleedTimer = 3.0f
        damagePlayerDirect(player, finalDmg, sourceDescription, fallbackX, fallbackY, attacker?.archetype)
    }

    private fun damagePlayerDirect(
        player: PlayerRuntime,
        finalDmg: Int,
        sourceDescription: String,
        attackerX: Float,
        attackerY: Float,
        attackerArch: EnemyArchetype?,
        overrideState: Boolean = true
    ) {
        player.hp = (player.hp - finalDmg).coerceAtLeast(0)
        player.invulnTimer = 0.48f
        player.comboQueued = false
        player.queuedInput = null
        // Taking a hit resets combo streak!
        if (player.comboCount >= 3) onPlaySfx("combo_drop")
        player.comboCount = 0
        player.comboDamage = 0
        player.comboTimerSec = 0f

        val pushAngle = atan2(player.y - attackerY, player.x - attackerX)
        player.knockbackX = cos(pushAngle) * 145f
        player.knockbackY = sin(pushAngle) * 145f

        if (overrideState) {
            player.hurtTimer = 0.26f
            player.combatActionState = CombatActionState.HURT_RECOIL
            player.combatStateDuration = 0.26f
            player.combatStateTimer = 0.26f
            player.animState = AnimState.HURT
        }
        onScreenShake(0.18f, GameBalance.SHAKE_HURT_PX)
        onHaptic(GameBalance.HAPTIC_HIT_MS)
        onPlaySfx("hurt")
        emitEffect(newEffect("text", player.x, player.y - 24f, vy = -25f, label = "-$finalDmg", colorHex = 0xFFE0485A, life = 0.65f))

        if (player.hp <= 0) handleFatal(player, sourceDescription, attackerArch)
    }

    private fun handleFatal(player: PlayerRuntime, sourceDescription: String, attackerArch: EnemyArchetype?) {
        player.combatActionState = CombatActionState.DEAD
        player.animState = AnimState.DEAD
        player.deadTimer = 1.15f
        onPlaySfx("rbd_sting")
        onPlayerFatalBlow(sourceDescription, attackerArch)
    }

    private fun beginPlayerGrabbed(player: PlayerRuntime, attacker: EnemyRuntime, label: String) {
        player.isBlocking = false
        player.isGuardHeld = false
        player.continuousGuardSec = 0f
        player.combatActionState = CombatActionState.GRABBED
        player.grabEscapeTimer = GameBalance.GRAB_ESCAPE_DURATION_SEC
        player.grabElapsedSec = 0f
        player.grabMashCount = 0
        player.grabbedByEnemyId = attacker.id
        onPlaySfx("grab_warn")
        onHaptic(GameBalance.HAPTIC_PARRY_MS)
        emitEffect(newEffect("text", player.x, player.y - 34f, vy = -16f, label = "GRABBED! PUSH / MASH!", colorHex = 0xFFFF3850, life = 1.2f))
        onShowToast("$label! Tap PUSH fast or mash PUNCH x5!")
    }

    private fun breakOutOfGrab(player: PlayerRuntime, enemies: List<EnemyRuntime>, banner: String) {
        val holder = enemies.firstOrNull { it.id == player.grabbedByEnemyId }
        holder?.let {
            it.staggerTimer = 0.85f
            val a = atan2(it.y - player.y, it.x - player.x)
            it.knockbackX = cos(a) * 180f
            it.knockbackY = sin(a) * 180f
        }
        player.grabbedByEnemyId = null
        player.combatActionState = CombatActionState.LOCOMOTION
        player.invulnTimer = 0.45f
        onPlaySfx("push_shove")
        onHaptic(GameBalance.HAPTIC_PARRY_MS)
        emitEffect(newEffect("spark", player.x, player.y, colorHex = 0xFF5CE6A0, radius = 22f, life = 0.25f))
        emitEffect(newEffect("text", player.x, player.y - 28f, vy = -22f, label = banner, colorHex = 0xFF5CE6A0, life = 0.75f))
    }

    fun tickEnemies(
        dt: Float,
        map: GameMapData,
        player: PlayerRuntime,
        currentMapId: MapId,
        enemies: List<EnemyRuntime>
    ) {
        enemyAI.tick(dt, map, player, currentMapId, enemies)
    }

    fun tickCombatEffects(
        dt: Float,
        currentMapId: MapId,
        player: PlayerRuntime,
        enemies: List<EnemyRuntime>,
        effects: MutableList<CombatEffect>,
        reinhardRecruited: Boolean
    ) {
        activeParticleCount = effects.count { it.kind == "spark" || it.kind == "dust" }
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
            } else if (!ef.fromPlayer && ef.damage > 0 && ef.kind == "kukri") {
                val dist = pointToSegmentDistance(player.x, player.y, prevX, prevY, ef.x, ef.y)
                if (dist <= ef.radius + 12f) {
                    expired.add(ef)
                    val attacker = enemies.firstOrNull { it.mapId == currentMapId && !it.defeated && it.archetype == EnemyArchetype.ELSA_BOSS }
                    applyIncomingEnemyHit(
                        player = player, amount = ef.damage, sourceDescription = ef.sourceLabel.ifBlank { "Thrown Blade" },
                        attacker = attacker, attackClass = ef.attackClass, parryable = ef.parryable,
                        moveId = "kukri", appliesBlind = false, appliesBleed = false,
                        fallbackX = prevX, fallbackY = prevY
                    )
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
        // Elsa's canon Magic-Warding Coat absorbs 1 spell
        if (enemy.archetype == EnemyArchetype.ELSA_BOSS && ef.isMagic && enemy.magicShieldCharges > 0) {
            enemy.magicShieldCharges--
            onLearnBossPattern("elsa_coat_blocks_one_magic")
            emitEffect(newEffect("text", enemy.x, enemy.y - 24f, label = "COAT WARDED MAGIC!", colorHex = 0xFFA06BFF, life = 1.0f))
            onShowToast("Elsa's coat nullified 1 magic attack! Now her ward is shattered!")
            onPlaySfx("yin")
            return
        }

        // Interrupt Alpha Howl on any hit!
        if (enemy.currentMoveId == "alpha_howl" && enemy.attackWindup > 0f) {
            enemy.attackWindup = 0f
            enemy.staggerTimer = 0.9f
            enemy.telegraphLevel = TelegraphLevel.NONE
            emitEffect(newEffect("text", enemy.x, enemy.y - 30f, vy = -20f, label = "HOWL INTERRUPTED!", colorHex = 0xFF5CE6A0, life = 0.9f))
        }

        // Enemy adaptive PARRY / GUARD reaction
        val isGuardBreak = MoveEffect.GUARD_BREAK in ef.moveEffects
        val isUnblockable = MoveEffect.UNBLOCKABLE in ef.moveEffects
        val reaction = if (ef.moveId.startsWith("riposte_") || ef.isMagic) "HIT" else {
            enemyAI.evaluateDefensiveReaction(enemy, ef.moveId, isGuardBreak, isUnblockable)
        }
        if (reaction == "PARRY") {
            // Distinct blue spark enemy parry -> stagger player 0.6s!
            enemy.intent = EnemyIntent.APPROACH
            enemy.telegraphLevel = TelegraphLevel.NONE
            enemy.attackCooldown = 0.25f
            player.combatActionState = CombatActionState.HURT_RECOIL
            player.combatStateTimer = GameBalance.ENEMY_PARRY_STAGGER_SEC
            player.combatStateDuration = GameBalance.ENEMY_PARRY_STAGGER_SEC
            player.animState = AnimState.HURT
            player.comboCount = 0
            player.comboDamage = 0
            onHitStop(GameBalance.HITSTOP_FINISHER_SEC)
            onPlaySfx("parry_flash")
            emitEffect(newEffect("spark", enemy.x, enemy.y, colorHex = 0xFF38BDF8, radius = 24f, life = 0.28f))
            emitEffect(newEffect("text", enemy.x, enemy.y - 28f, vy = -20f, label = "ENEMY PARRY!", colorHex = 0xFF38BDF8, life = 0.85f))
            return
        }
        if (reaction == "GUARD") {
            val chip = (ef.damage * 0.25f).toInt().coerceAtLeast(1)
            enemy.hp = (enemy.hp - chip).coerceAtLeast(1)
            val ka = atan2(enemy.y - player.y, enemy.x - player.x)
            enemy.knockbackX = cos(ka) * 70f
            enemy.knockbackY = sin(ka) * 70f
            onPlaySfx("guard_block")
            emitEffect(newEffect("spark", enemy.x, enemy.y, colorHex = 0xFF94A3B8, radius = 14f, life = 0.18f))
            emitEffect(newEffect("text", enemy.x, enemy.y - 24f, vy = -16f, label = "BLOCKED -$chip", colorHex = 0xFFCBD5E1, life = 0.55f))
            return
        }

        // Landed hit! Trigger COMBO_CANCEL (shave 30% recovery) & update combo counter
        player.activeHitCancelled = true
        player.comboCount++
        player.comboDamage += ef.damage
        player.comboTimerSec = GameBalance.COMBO_DROP_TIMEOUT_SEC * skillModifiers.comboWindowMult
        player.comboTimerUntilMs = System.currentTimeMillis() + (player.comboTimerSec * 1000L).toLong()
        if (player.comboCount % 3 == 0) onPlaySfx("combo_up")

        val bonusWinded = if (enemy.windedTimer > 0f) (ef.damage * 1.35f).toInt() else ef.damage
        enemy.hp = (enemy.hp - bonusWinded).coerceAtLeast(0)
        enemy.hurtTimer = 0.22f
        enemy.timeSinceDamaged = 0f
        if (enemy.archetype == EnemyArchetype.ELSA_BOSS && enemy.phase == 3) {
            enemy.woundCount = (enemy.woundCount + 1).coerceAtMost(8)
        }

        // Poise & stagger: Elsa only staggers to parry-ripostes, charged/guard-break, or winded
        val isBoss = enemy.archetype == EnemyArchetype.ELSA_BOSS || enemy.archetype == EnemyArchetype.WOLGARM_ALPHA
        val heavyStagger = MoveEffect.GUARD_BREAK in ef.moveEffects || MoveEffect.RIPOSTE_ENABLED in ef.moveEffects
        if (MoveEffect.WALL_SPLAT in ef.moveEffects && enemy.attackWindup > 0f && !isBoss) {
            enemy.attackWindup = 0f
            enemy.telegraphLevel = TelegraphLevel.NONE
            enemy.staggerTimer = 0.65f
        } else if (MoveEffect.STAGGER in ef.moveEffects && (!isBoss || heavyStagger)) {
            enemy.staggerTimer = maxOf(enemy.staggerTimer, if (heavyStagger) 0.90f else 0.48f)
            enemy.attackWindup = 0f
            enemy.telegraphLevel = TelegraphLevel.NONE
        }

        // Launcher air-juggle (light enemies & staggered humans; bosses immune)
        val canLaunch = !isBoss && (enemy.archetype == EnemyArchetype.WOLGARM_PUP || enemy.staggerTimer > 0f || enemy.airborneZ > 0f)
        if (MoveEffect.LAUNCHER in ef.moveEffects && canLaunch) {
            enemy.airborneVz = 148f * skillModifiers.launcherBoost
            enemy.hurtTimer = 0.55f
            emitEffect(newEffect("dust", enemy.x, enemy.y, colorHex = 0xFFE8E4F5, radius = 16f, life = 0.28f))
        }

        val node = ComboTable.nodes[ef.moveId]
        val kAngle = atan2(enemy.y - player.y, enemy.x - player.x)
        val baseKb = node?.knockback ?: 165f
        val knockPower = if (enemy.archetype == EnemyArchetype.ELSA_BOSS) baseKb * 0.55f else baseKb
        enemy.knockbackX = cos(kAngle) * knockPower
        enemy.knockbackY = sin(kAngle) * knockPower

        val isHeavy = MoveEffect.KNOCKDOWN in ef.moveEffects || MoveEffect.GUARD_BREAK in ef.moveEffects || MoveEffect.LAUNCHER in ef.moveEffects || ef.isCrit
        onHitStop(if (isHeavy) GameBalance.HITSTOP_FINISHER_SEC else GameBalance.HITSTOP_NORMAL_SEC)
        onScreenShake(if (isHeavy) 0.16f else 0.10f, if (isHeavy) GameBalance.SHAKE_HEAVY_PX else GameBalance.SHAKE_NORMAL_PX)
        onHaptic(GameBalance.HAPTIC_HIT_MS)
        onPlaySfx(node?.hitSfxId ?: "enemy_hurt")

        emitEffect(newEffect("spark", enemy.x, enemy.y - enemy.airborneZ, colorHex = if (ef.isCrit) 0xFFFFD54F else ef.colorHex, radius = if (ef.isCrit) 24f else 15f, life = 0.22f))
        if (MoveEffect.KNOCKDOWN in ef.moveEffects) {
            emitEffect(newEffect("dust", enemy.x, enemy.y, colorHex = 0xFFD8CFC0, radius = 18f, life = 0.30f))
        }
        val dmgLabel = if (ef.isCrit) "CRIT -$bonusWinded!" else "-$bonusWinded"
        emitEffect(newEffect("text", enemy.x, enemy.y - 20f - enemy.airborneZ, vy = -28f, label = dmgLabel, colorHex = if (ef.isCrit) 0xFFFFD54F else 0xFFFFE58F, life = 0.62f))

        if (enemy.hp <= 0) {
            onPlaySfx("enemy_die")
            onEnemyDefeated(enemy)
        } else if (enemy.archetype == EnemyArchetype.ELSA_BOSS && enemy.hp <= enemy.maxHp * 0.15f && reinhardRecruited) {
            enemy.defeated = true
            onPlaySfx("heal")
            onElsaReinhardFinale(enemy)
        }
    }

    /**
     * Resolves the animation pose index for rendering:
     * - 0 = IDLE
     * - 1..4 = smooth 4-beat upright WALK cycle frames
     * - 3 (during ATTACK/KICK/PUSH) = ATTACK strike frame (kept compatible with tests!)
     */
    fun resolvePlayerPoseIndex(player: PlayerRuntime): Int = when (player.combatActionState) {
        CombatActionState.ATTACK_WINDUP,
        CombatActionState.ATTACK_STRIKE,
        CombatActionState.ATTACK_RECOVERY,
        CombatActionState.KICK_WINDUP,
        CombatActionState.KICK_STRIKE,
        CombatActionState.KICK_RECOVERY,
        CombatActionState.PUSH_SHOVE -> 3
        CombatActionState.DODGE_DASH -> 1
        CombatActionState.LOCOMOTION,
        CombatActionState.GUARD_HOLD,
        CombatActionState.BLOCK_STANCE -> when (player.animState) {
            AnimState.WALK -> 1 + ((player.animTime * 6.5f).toInt() % 4)
            AnimState.RUN -> 1 + ((player.animTime * 11.0f).toInt() and 1)
            else -> 0
        }
        CombatActionState.PARRY_WINDOW,
        CombatActionState.GUARD_BREAK,
        CombatActionState.GRABBED,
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

    private fun emitEffect(ef: CombatEffect) {
        if ((ef.kind == "spark" || ef.kind == "dust") && activeParticleCount >= GameBalance.MAX_PARTICLES) return
        if (ef.kind == "spark" || ef.kind == "dust") activeParticleCount++
        onSpawnEffect(ef)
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
        isCrit: Boolean = false,
        moveId: String = "",
        moveEffects: Set<MoveEffect> = emptySet(),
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
        isCrit = isCrit,
        moveId = moveId,
        moveEffects = moveEffects,
        colorHex = colorHex,
        label = label,
        life = life,
        maxLife = life
    )

    private data class Quad4(val kind: String, val spd: Float, val col: Long, val sfx: String)
}
