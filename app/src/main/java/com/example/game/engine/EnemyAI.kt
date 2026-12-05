package com.example.game.engine

import com.example.game.graphics.GameMapData
import com.example.game.model.AttackClass
import com.example.game.model.CombatActionState
import com.example.game.model.CombatEffect
import com.example.game.model.Direction8
import com.example.game.model.EnemyArchetype
import com.example.game.model.EnemyIntent
import com.example.game.model.EnemyRuntime
import com.example.game.model.MapId
import com.example.game.model.PlayerRuntime
import com.example.game.model.TelegraphLevel
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/** Move blueprint selected by per-archetype AI brains. */
data class EnemyMoveSpec(
    val id: String,
    val label: String,
    val attackClass: AttackClass,
    val windupSec: Float,
    val range: Float,
    val damageMult: Float = 1.0f,
    val parryable: Boolean = true,
    val isProjectile: Boolean = false,
    val projectileCount: Int = 1,
    val isPounce: Boolean = false,
    val isShockwave: Boolean = false,
    val isDashSlash: Boolean = false,
    val isSpinMulti: Boolean = false,
    val appliesBlind: Boolean = false,
    val appliesBleed: Boolean = false,
    val isHowlBuff: Boolean = false,
    val isFeint: Boolean = false,
    val chainCount: Int = 1,
    val cooldownAfter: Float = 1.15f
)

/**
 * Adaptive enemy AI director enforcing:
 * - Attack-token cap (max 2 simultaneous attackers; others circle/flank)
 * - Seeded per-fight variety (`spawnIndex + loopCount + fightId`)
 * - Per-enemy `EnemyMemory` adapting parry/dodge reaction against spammed player moves
 * - Anti-kite pursuit sprint & gap-closer lunges
 * - Continuous-guard Grab punishment (>2.5s)
 * - Dodge-read delay (250ms, max once per 5s)
 * - Distinct archetype brains: ALLEY_THUG, SLUM_BRUTE, WOLGARM_PUP, WOLGARM_ALPHA, 3-phase ELSA_BOSS
 */
class EnemyAI(
    private val onPlaySfx: (String) -> Unit,
    private val onShowToast: (String) -> Unit,
    private val onSpawnEffect: (CombatEffect) -> Unit,
    private val onDamagePlayer: (
        player: PlayerRuntime,
        amount: Int,
        sourceDesc: String,
        attacker: EnemyRuntime,
        attackClass: AttackClass,
        parryable: Boolean,
        moveId: String,
        appliesBlind: Boolean,
        appliesBleed: Boolean
    ) -> Unit,
    private val onGrabPlayer: (player: PlayerRuntime, attacker: EnemyRuntime, moveLabel: String) -> Unit
) {
    private var effectSeq = 80_000L
    private val attackTokens = mutableMapOf<String, Float>() // enemyId -> remaining lease sec
    private val openerUsed = mutableSetOf<String>()
    private var fightCounter = 1

    private val elsaTauntsP1 = listOf("Let me see your bowels♪", "Oh, a lively boy!", "Come dance with my blades.")
    private val elsaTauntsP2 = listOf("More… show me more!", "Running won't save you♪", "Such lovely warmth!")
    private val elsaTauntsP3 = listOf("Ahahaha! Slice me again!", "Frenzied dance begins♪", "Your guts will gleam crimson!")

    fun resetFight(loopCount: Int, enemies: List<EnemyRuntime>) {
        fightCounter++
        attackTokens.clear()
        openerUsed.clear()
        enemies.forEachIndexed { idx, e ->
            e.aiSeed = (idx + 1) * 31 + loopCount * 97 + fightCounter * 193
            e.moveUsageMemory.clear()
            e.usedBottleSmash = false
            e.intent = EnemyIntent.IDLE
            e.telegraphLevel = TelegraphLevel.NONE
            e.hasPounceShadow = false
            e.isMoving = false
            e.isSprinting = false
        }
    }

    /** Records a player move inside nearby enemies' adaptive memory. */
    fun recordPlayerMove(moveId: String, currentMapId: MapId, enemies: List<EnemyRuntime>) {
        if (moveId.isBlank()) return
        for (e in enemies) {
            if (e.mapId == currentMapId && !e.defeated) {
                e.moveUsageMemory[moveId] = (e.moveUsageMemory[moveId] ?: 0) + 1
            }
        }
    }

    /**
     * Checks whether the enemy adaptively parries or guards an incoming player strike.
     * Returns `"PARRY"`, `"GUARD"`, or `"HIT"`.
     */
    fun evaluateDefensiveReaction(
        enemy: EnemyRuntime,
        moveId: String,
        isGuardBreak: Boolean,
        isUnblockable: Boolean
    ): String {
        if (enemy.staggerTimer > 0f || enemy.windedTimer > 0f || enemy.airborneZ > 2f) return "HIT"
        if (enemy.intent == EnemyIntent.WINDUP_ATTACK || enemy.intent == EnemyIntent.ACTIVE_STRIKE) return "HIT"
        if (isUnblockable) return "HIT"

        if (enemy.intent == EnemyIntent.PARRY_STANCE) return "PARRY"
        if (enemy.intent == EnemyIntent.GUARD_STANCE) return if (isGuardBreak) "HIT" else "GUARD"

        val rng = Random(enemy.aiSeed + (enemy.animTime * 1000).toInt())
        val uses = enemy.moveUsageMemory[moveId] ?: 0
        val baseParry = when (enemy.archetype) {
            EnemyArchetype.ELSA_BOSS -> 0.19f
            EnemyArchetype.ALLEY_THUG -> 0.06f
            EnemyArchetype.SLUM_BRUTE -> 0.04f
            EnemyArchetype.WOLGARM_ALPHA -> 0.09f
            EnemyArchetype.WOLGARM_PUP -> 0.0f
        }
        val adaptBonus = if (uses >= GameBalance.MEMORY_ADAPT_THRESHOLD) GameBalance.MEMORY_ADAPT_PARRY_BONUS else 0f
        val parryChance = (baseParry + adaptBonus).coerceAtMost(GameBalance.ENEMY_PARRY_CHANCE_CAP)
        if (!isGuardBreak && parryChance > 0f && rng.nextFloat() < parryChance) {
            return "PARRY"
        }

        val guardChance = when (enemy.archetype) {
            EnemyArchetype.SLUM_BRUTE -> 0.24f
            EnemyArchetype.ALLEY_THUG -> 0.12f
            EnemyArchetype.ELSA_BOSS -> 0.14f
            else -> 0.0f
        }
        if (!isGuardBreak && guardChance > 0f && rng.nextFloat() < guardChance) {
            enemy.intent = EnemyIntent.GUARD_STANCE
            enemy.stateTimer = 0.45f
            return "GUARD"
        }
        return "HIT"
    }

    /** Advances all active enemies on the current map. */
    fun tick(
        dt: Float,
        map: GameMapData,
        player: PlayerRuntime,
        currentMapId: MapId,
        enemies: List<EnemyRuntime>
    ) {
        // Decay attack token leases
        val expired = mutableListOf<String>()
        for ((id, rem) in attackTokens) {
            val next = rem - dt
            if (next <= 0f) expired.add(id) else attackTokens[id] = next
        }
        expired.forEach { attackTokens.remove(it) }

        val active = enemies.filter { it.mapId == currentMapId && !it.defeated }
        for (enemy in active) {
            enemy.animTime += dt
            enemy.isMoving = false
            enemy.isSprinting = false
            enemy.timeSinceDamaged += dt

            if (enemy.hurtTimer > 0f) enemy.hurtTimer = (enemy.hurtTimer - dt).coerceAtLeast(0f)
            if (enemy.attackCooldown > 0f) enemy.attackCooldown = (enemy.attackCooldown - dt).coerceAtLeast(0f)
            if (enemy.dodgeReadCooldown > 0f) enemy.dodgeReadCooldown = (enemy.dodgeReadCooldown - dt).coerceAtLeast(0f)
            if (enemy.gapCloserCooldown > 0f) enemy.gapCloserCooldown = (enemy.gapCloserCooldown - dt).coerceAtLeast(0f)
            if (enemy.howlBuffTimer > 0f) enemy.howlBuffTimer = (enemy.howlBuffTimer - dt).coerceAtLeast(0f)
            if (enemy.tauntTimer > 0f) {
                enemy.tauntTimer = (enemy.tauntTimer - dt).coerceAtLeast(0f)
                if (enemy.tauntTimer <= 0f) enemy.tauntText = null
            }

            // Airborne juggle physics (light enemies launched by P,P,K)
            if (enemy.airborneZ > 0f || enemy.airborneVz > 0f) {
                enemy.airborneZ += enemy.airborneVz * dt
                enemy.airborneVz -= 340f * dt
                if (enemy.airborneZ <= 0f) {
                    enemy.airborneZ = 0f
                    enemy.airborneVz = 0f
                    spawnEffect("dust", enemy.x, enemy.y, colorHex = 0xFFD8CFC0, radius = 14f, life = 0.28f)
                }
            }

            // Wall-safe knockback + wall-splat + enemy-into-enemy collide check
            val kbMag = hypot(enemy.knockbackX, enemy.knockbackY)
            if (kbMag > 6f) {
                val kx = enemy.x + enemy.knockbackX * dt
                val ky = enemy.y + enemy.knockbackY * dt
                var hitWall = false
                if (!map.isSolidAtWorld(kx, enemy.y) && kx in 18f..(map.worldWidth - 18f)) {
                    enemy.x = kx
                } else {
                    hitWall = true
                }
                if (!map.isSolidAtWorld(enemy.x, ky) && ky in 18f..(map.worldHeight - 18f)) {
                    enemy.y = ky
                } else {
                    hitWall = true
                }
                if (hitWall && kbMag > 165f && enemy.staggerTimer < GameBalance.WALL_SPLAT_STUN_SEC * 0.6f) {
                    enemy.staggerTimer = GameBalance.WALL_SPLAT_STUN_SEC
                    enemy.intent = EnemyIntent.STAGGERED
                    enemy.attackWindup = 0f
                    enemy.telegraphLevel = TelegraphLevel.NONE
                    enemy.knockbackX = 0f
                    enemy.knockbackY = 0f
                    onPlaySfx("wall_splat")
                    spawnEffect("dust", enemy.x, enemy.y, colorHex = 0xFFE5DEC9, radius = 20f, life = 0.35f)
                    spawnEffect("text", enemy.x, enemy.y - 30f, vy = -22f, label = "WALL SPLAT!", colorHex = 0xFFFFD54F, life = 0.9f)
                } else {
                    // Shoved enemy collides into another enemy -> stagger both!
                    if (kbMag > 165f) {
                        for (other in active) {
                            if (other.id == enemy.id) continue
                            if (hypot(other.x - enemy.x, other.y - enemy.y) < 22f && other.staggerTimer <= 0f) {
                                other.staggerTimer = GameBalance.COLLIDE_STAGGER_SEC
                                other.intent = EnemyIntent.STAGGERED
                                other.attackWindup = 0f
                                other.knockbackX = enemy.knockbackX * 0.45f
                                other.knockbackY = enemy.knockbackY * 0.45f
                                spawnEffect("text", other.x, other.y - 24f, vy = -18f, label = "COLLIDE!", colorHex = 0xFFFFE082, life = 0.6f)
                            }
                        }
                    }
                    enemy.knockbackX *= 0.84f
                    enemy.knockbackY *= 0.84f
                }
            } else {
                enemy.knockbackX = 0f
                enemy.knockbackY = 0f
            }

            // Elsa 3-phase transitions & canon accelerated regeneration
            if (enemy.archetype == EnemyArchetype.ELSA_BOSS) {
                tickElsaSpecials(dt, enemy)
            }

            // Winded vulnerability window (Elsa phase transitions)
            if (enemy.windedTimer > 0f) {
                enemy.windedTimer = (enemy.windedTimer - dt).coerceAtLeast(0f)
                enemy.intent = EnemyIntent.WINDED
                enemy.telegraphLevel = TelegraphLevel.GOLD_WINDED
                continue
            }

            // Staggered or airborne cannot act
            if (enemy.staggerTimer > 0f || enemy.airborneZ > 2f) {
                enemy.staggerTimer = (enemy.staggerTimer - dt).coerceAtLeast(0f)
                enemy.intent = if (enemy.airborneZ > 2f) EnemyIntent.AIRBORNE else EnemyIntent.STAGGERED
                enemy.telegraphLevel = TelegraphLevel.NONE
                enemy.hasPounceShadow = false
                continue
            }

            // Don't attack while player is dead or held by another enemy grab
            if (player.combatActionState == CombatActionState.DEAD) {
                enemy.intent = EnemyIntent.IDLE
                enemy.telegraphLevel = TelegraphLevel.NONE
                continue
            }

            val dx = player.x - enemy.x
            val dy = player.y - enemy.y
            val dist = hypot(dx, dy)

            // Guard / Parry / Backdash temporary stances
            if (enemy.intent == EnemyIntent.GUARD_STANCE ||
                enemy.intent == EnemyIntent.PARRY_STANCE ||
                enemy.intent == EnemyIntent.BACKDASH
            ) {
                enemy.stateTimer -= dt
                if (enemy.intent == EnemyIntent.BACKDASH && dist > 1f) {
                    val backSpeed = enemy.speed * 1.9f
                    moveEnemy(map, enemy, -(dx / dist) * backSpeed * dt, -(dy / dist) * backSpeed * dt)
                    enemy.isMoving = true
                    enemy.isSprinting = true
                }
                if (enemy.stateTimer <= 0f) {
                    enemy.intent = EnemyIntent.APPROACH
                    enemy.telegraphLevel = TelegraphLevel.NONE
                }
                continue
            }

            // Retreat-feint: back off briefly, then lunge!
            if (enemy.intent == EnemyIntent.RETREAT_FEINT) {
                enemy.stateTimer -= dt
                if (dist > 1f) {
                    moveEnemy(map, enemy, -(dx / dist) * enemy.speed * 1.15f * dt, -(dy / dist) * enemy.speed * 1.15f * dt)
                    enemy.isMoving = true
                }
                if (enemy.stateTimer <= 0f) {
                    startMove(enemy, buildGapCloserMove(enemy), player)
                }
                continue
            }

            // Active attack windup with fairness telegraphs & dodge-read delay
            if (enemy.attackWindup > 0f) {
                enemy.facing = Direction8.fromVector(dx, dy, enemy.facing)

                // DODGE_READ: if player is mid dodge i-frames just before hit, delay 250ms (max 1/5s)
                if (enemy.attackWindup < 0.08f &&
                    !enemy.dodgeReadUsedThisSwing &&
                    enemy.dodgeReadCooldown <= 0f &&
                    player.combatActionState == CombatActionState.DODGE_DASH &&
                    enemy.archetype != EnemyArchetype.WOLGARM_PUP
                ) {
                    enemy.attackWindup += GameBalance.DODGE_READ_DELAY_SEC
                    enemy.dodgeReadUsedThisSwing = true
                    enemy.dodgeReadCooldown = GameBalance.DODGE_READ_COOLDOWN_SEC
                }

                // Elsa Feint Slash briefly hesitates & doubles back
                enemy.attackWindup -= dt
                if (enemy.attackWindup <= 0f) {
                    resolveEnemyMove(map, enemy, player, active)
                }
                continue
            }

            // Outside aggro range -> calm idle at post (NO constant running!)
            if (dist > enemy.aggroRange) {
                enemy.intent = EnemyIntent.IDLE
                enemy.telegraphLevel = TelegraphLevel.NONE
                enemy.fleeChaseTimer = 0f
                attackTokens.remove(enemy.id)
                continue
            }

            // Anti-kite tracking: if player runs/stays > 3 tiles away for > 1.0s
            if (dist > GameBalance.ANTI_KITE_DISTANCE_PX) {
                enemy.fleeChaseTimer += dt
            } else {
                enemy.fleeChaseTimer = (enemy.fleeChaseTimer - dt * 1.5f).coerceAtLeast(0f)
            }

            val speedBoost = computeEffectiveSpeed(enemy)
            val hasToken = tryLeaseToken(enemy.id)

            // No attack token -> circle & flank player calmly (walking, not pile-on!)
            if (!hasToken) {
                enemy.intent = EnemyIntent.CIRCLE_FLANK
                val orbitDir = if ((enemy.aiSeed and 1) == 0) 1f else -1f
                val ang = atan2(dy, dx) + orbitDir * 1.35f
                val targetDist = enemy.attackRange + 54f
                val radial = when {
                    dist > targetDist + 14f -> 0.55f
                    dist < targetDist - 14f -> -0.45f
                    else -> 0f
                }
                val mx = (cos(ang) * 0.72f + (dx / dist.coerceAtLeast(1f)) * radial) * speedBoost * 0.65f * dt
                val my = (sin(ang) * 0.72f + (dy / dist.coerceAtLeast(1f)) * radial) * speedBoost * 0.65f * dt
                if (moveEnemy(map, enemy, mx, my)) {
                    enemy.isMoving = true
                    enemy.isSprinting = false
                }
                enemy.facing = Direction8.fromVector(dx, dy, enemy.facing)
                continue
            }

            // Anti-kite GAP CLOSER / PURSUIT SPRINT
            if (enemy.fleeChaseTimer >= GameBalance.ANTI_KITE_TRIGGER_SEC && dist > GameBalance.ANTI_KITE_DISTANCE_PX) {
                if (enemy.gapCloserCooldown <= 0f && dist < 240f) {
                    enemy.gapCloserCooldown = if (enemy.archetype == EnemyArchetype.ELSA_BOSS) 3.4f else 4.8f
                    enemy.fleeChaseTimer = 0f
                    startMove(enemy, buildGapCloserMove(enemy), player)
                    continue
                } else {
                    enemy.intent = EnemyIntent.PURSUIT_SPRINT
                    val pSpeed = speedBoost * GameBalance.ANTI_KITE_SPEED_MULT
                    if (moveEnemy(map, enemy, (dx / dist) * pSpeed * dt, (dy / dist) * pSpeed * dt)) {
                        enemy.isMoving = true
                        enemy.isSprinting = true
                    }
                    enemy.facing = Direction8.fromVector(dx, dy, enemy.facing)
                    continue
                }
            }

            // Select move when off cooldown and within range (seeded unique opener per fight!)
            if (enemy.attackCooldown <= 0f) {
                val chosen = chooseMove(enemy, player, dist)
                if (chosen != null) {
                    startMove(enemy, chosen, player)
                    continue
                }
            }

            // Approach steadily at walking pace
            if (dist > enemy.attackRange * 0.90f) {
                enemy.intent = EnemyIntent.APPROACH
                val moveSpd = speedBoost * if (enemy.archetype == EnemyArchetype.ELSA_BOSS && enemy.phase >= 2) 1.08f else 0.88f
                if (moveEnemy(map, enemy, (dx / dist) * moveSpd * dt, (dy / dist) * moveSpd * dt)) {
                    enemy.isMoving = true
                    enemy.isSprinting = enemy.archetype == EnemyArchetype.ELSA_BOSS && enemy.phase == 3
                }
                enemy.facing = Direction8.fromVector(dx, dy, enemy.facing)
            } else {
                enemy.intent = EnemyIntent.IDLE
                enemy.facing = Direction8.fromVector(dx, dy, enemy.facing)
            }
        }
    }

    private fun tickElsaSpecials(dt: Float, elsa: EnemyRuntime) {
        val ratio = elsa.hp.toFloat() / elsa.maxHp.coerceAtLeast(1)
        if (elsa.phase == 1 && ratio <= GameBalance.ELSA_PHASE2_RATIO) {
            elsa.phase = 2
            elsa.windedTimer = GameBalance.ELSA_WINDED_WINDOW_SEC
            elsa.attackWindup = 0f
            elsa.tauntText = elsaTauntsP2.random()
            elsa.tauntTimer = 3.2f
            onPlaySfx("boss_roar")
            spawnEffect("ring", elsa.x, elsa.y, colorHex = 0xFFFFD54F, radius = 64f, life = 0.65f)
            spawnEffect("text", elsa.x, elsa.y - 34f, vy = -18f, label = "PHASE 2 — WINDED!", colorHex = 0xFFFFD54F, life = 1.4f)
            onShowToast("Elsa Phase 2! Strike during her golden WINDED opening!")
        } else if (elsa.phase == 2 && ratio <= GameBalance.ELSA_PHASE3_RATIO) {
            elsa.phase = 3
            elsa.windedTimer = GameBalance.ELSA_WINDED_WINDOW_SEC
            elsa.attackWindup = 0f
            elsa.tauntText = elsaTauntsP3.random()
            elsa.tauntTimer = 3.6f
            onPlaySfx("boss_roar")
            spawnEffect("ring", elsa.x, elsa.y, colorHex = 0xFFE0485A, radius = 78f, life = 0.75f)
            spawnEffect("text", elsa.x, elsa.y - 34f, vy = -18f, label = "PHASE 3: FRENZIED DANCE!", colorHex = 0xFFFF5277, life = 1.6f)
            onShowToast("Elsa Phase 3 — Frenzied Dance! Every wound speeds her Bloodlust!")
        }

        // Accelerated regeneration after 4s without taking damage (counter = stay aggressive!)
        if (elsa.timeSinceDamaged >= GameBalance.ELSA_REGEN_DELAY_SEC && elsa.hp < elsa.maxHp && elsa.hp > 0) {
            val healAmt = GameBalance.ELSA_REGEN_HP_PER_SEC * dt
            if ((elsa.animTime * 4f).toInt() != ((elsa.animTime - dt) * 4f).toInt()) {
                val inc = (healAmt * 4f).toInt().coerceAtLeast(1)
                elsa.hp = (elsa.hp + inc).coerceAtMost(elsa.maxHp)
                spawnEffect("text", elsa.x, elsa.y - 26f, vy = -16f, label = "+$inc REGEN", colorHex = 0xFFC084FC, life = 0.55f)
            }
        }
    }

    private fun computeEffectiveSpeed(e: EnemyRuntime): Float {
        var spd = e.speed
        if (e.howlBuffTimer > 0f) spd *= 1.20f
        if (e.archetype == EnemyArchetype.ELSA_BOSS) {
            if (e.phase == 2) spd *= 1.15f
            if (e.phase == 3) {
                val bloodlust = (e.woundCount * GameBalance.ELSA_BLOODLUST_PER_WOUND)
                    .coerceAtMost(GameBalance.ELSA_BLOODLUST_CAP)
                spd *= (1.20f + bloodlust)
            }
        }
        return spd
    }

    private fun tryLeaseToken(enemyId: String): Boolean {
        if (enemyId in attackTokens) return true
        if (attackTokens.size < GameBalance.MAX_ATTACK_TOKENS) {
            attackTokens[enemyId] = GameBalance.ATTACK_TOKEN_LEASE_SEC
            return true
        }
        return false
    }

    private fun chooseMove(enemy: EnemyRuntime, player: PlayerRuntime, dist: Float): EnemyMoveSpec? {
        val rng = Random(enemy.aiSeed + (enemy.animTime * 100f).toInt())

        // Anti-turtle GRAB: if player held guard > 2.5s continuously
        if (player.continuousGuardSec >= GameBalance.TURTLE_GRAB_THRESHOLD_SEC && dist <= enemy.attackRange + 22f) {
            val grabLabel = if (enemy.archetype == EnemyArchetype.ELSA_BOSS) "Bowel Hunter Grab" else "Brutal Grab"
            return EnemyMoveSpec(
                id = if (enemy.archetype == EnemyArchetype.ELSA_BOSS) "elsa_grab" else "enemy_grab",
                label = grabLabel,
                attackClass = AttackClass.GRAB,
                windupSec = GameBalance.TELEGRAPH_MIN_GRAB_SEC,
                range = enemy.attackRange + 20f,
                damageMult = 1.45f,
                parryable = false,
                appliesBleed = enemy.archetype == EnemyArchetype.ELSA_BOSS,
                cooldownAfter = 1.6f
            )
        }

        // Seeded unique 2-move opener so consecutive fights visibly differ in first 5s
        if (enemy.id !in openerUsed && dist <= 165f) {
            openerUsed.add(enemy.id)
            val roll = (enemy.aiSeed and 3)
            if (roll == 1 && dist > enemy.attackRange + 16f) {
                return buildGapCloserMove(enemy)
            } else if (roll == 2 && enemy.archetype != EnemyArchetype.WOLGARM_PUP) {
                enemy.intent = EnemyIntent.PARRY_STANCE
                enemy.telegraphLevel = TelegraphLevel.BLUE_PARRY
                enemy.stateTimer = 0.65f
                return null
            } else if (roll == 3) {
                enemy.intent = EnemyIntent.RETREAT_FEINT
                enemy.stateTimer = 0.42f
                return null
            }
        }

        // Occasional whiff punish or giggle backdash
        if (player.combatActionState == CombatActionState.ATTACK_RECOVERY && dist <= enemy.attackRange + 28f && rng.nextFloat() < 0.35f) {
            return EnemyMoveSpec("whiff_punish", "Punish Strike", AttackClass.NORMAL, GameBalance.TELEGRAPH_MIN_NORMAL_SEC, enemy.attackRange + 24f, 1.15f, cooldownAfter = 0.95f)
        }

        return when (enemy.archetype) {
            EnemyArchetype.ALLEY_THUG -> chooseThugMove(enemy, dist, rng)
            EnemyArchetype.SLUM_BRUTE -> chooseBruteMove(dist, rng)
            EnemyArchetype.WOLGARM_PUP -> chooseWolgarmPupMove(enemy, dist, rng)
            EnemyArchetype.WOLGARM_ALPHA -> chooseWolgarmAlphaMove(enemy, dist, rng)
            EnemyArchetype.ELSA_BOSS -> chooseElsaMove(enemy, dist, rng)
        }
    }

    private fun chooseThugMove(e: EnemyRuntime, dist: Float, rng: Random): EnemyMoveSpec? {
        if (e.hp < e.maxHp * 0.30f && dist in 58f..170f && rng.nextFloat() < 0.45f) {
            return EnemyMoveSpec("bottle_toss", "Bottle Toss", AttackClass.NORMAL, 0.50f, 180f, 0.9f, isProjectile = true, cooldownAfter = 1.5f)
        }
        if (dist > e.attackRange + 12f) return null
        val r = rng.nextFloat()
        return when {
            !e.usedBottleSmash && r < 0.22f -> {
                e.usedBottleSmash = true
                EnemyMoveSpec("bottle_smash", "Bottle Smash", AttackClass.GUARD_BREAK, GameBalance.TELEGRAPH_MIN_GUARD_BREAK_SEC, 44f, 1.35f, cooldownAfter = 1.4f)
            }
            r < 0.42f -> EnemyMoveSpec("dirt_kick", "Dirt Kick", AttackClass.NORMAL, 0.44f, 44f, 0.70f, appliesBlind = true, cooldownAfter = 1.55f)
            r < 0.72f -> EnemyMoveSpec("drunk_flurry", "Drunk Flurry", AttackClass.NORMAL, GameBalance.TELEGRAPH_MIN_NORMAL_SEC, 40f, 0.80f, chainCount = 2, cooldownAfter = 1.25f)
            else -> EnemyMoveSpec("haymaker", "Haymaker Swing", AttackClass.NORMAL, 0.68f, 48f, 1.35f, cooldownAfter = 1.45f)
        }
    }

    private fun chooseBruteMove(dist: Float, rng: Random): EnemyMoveSpec? {
        if (dist in 78f..180f && rng.nextFloat() < 0.38f) {
            return EnemyMoveSpec("charging_bull", "Charging Bull", AttackClass.GUARD_BREAK, 0.62f, 180f, 1.35f, isDashSlash = true, cooldownAfter = 1.85f)
        }
        if (dist > 52f) return null
        val r = rng.nextFloat()
        return when {
            r < 0.32f -> EnemyMoveSpec("overhead_club", "Overhead Club", AttackClass.UNBLOCKABLE, GameBalance.TELEGRAPH_MIN_UNBLOCKABLE_SEC, 54f, 1.55f, parryable = false, cooldownAfter = 1.8f)
            r < 0.62f -> EnemyMoveSpec("ground_slap", "Ground Slap", AttackClass.UNBLOCKABLE, 0.68f, 70f, 1.20f, isShockwave = true, parryable = false, cooldownAfter = 1.75f)
            else -> EnemyMoveSpec("heavy_swing", "Club Bash", AttackClass.NORMAL, 0.52f, 48f, 1.15f, cooldownAfter = 1.4f)
        }
    }

    private fun chooseWolgarmPupMove(e: EnemyRuntime, dist: Float, rng: Random): EnemyMoveSpec? {
        if (dist in 62f..150f && rng.nextFloat() < 0.45f) {
            return EnemyMoveSpec("pounce", "Mabeast Pounce", AttackClass.NORMAL, 0.60f, 150f, 1.22f, isPounce = true, cooldownAfter = 1.45f)
        }
        if (dist > 44f) return null
        if (e.hp < e.maxHp * 0.50f && rng.nextFloat() < 0.18f) {
            e.intent = EnemyIntent.RETREAT_FEINT
            e.stateTimer = 0.38f
            return null
        }
        return EnemyMoveSpec("bite_chain", "Bite Chain", AttackClass.NORMAL, GameBalance.TELEGRAPH_MIN_NORMAL_SEC, 42f, 0.85f, chainCount = 2, cooldownAfter = 1.15f)
    }

    private fun chooseWolgarmAlphaMove(e: EnemyRuntime, dist: Float, rng: Random): EnemyMoveSpec? {
        if (e.howlBuffTimer <= 0f && rng.nextFloat() < 0.22f && dist < 170f) {
            return EnemyMoveSpec("alpha_howl", "Alpha Howl", AttackClass.NORMAL, 0.80f, 170f, 0f, isHowlBuff = true, cooldownAfter = 1.8f)
        }
        if (dist in 82f..190f && rng.nextFloat() < 0.42f) {
            return if (rng.nextBoolean()) {
                EnemyMoveSpec("debris_toss", "Debris Toss", AttackClass.NORMAL, 0.52f, 195f, 1.0f, isProjectile = true, cooldownAfter = 1.35f)
            } else {
                EnemyMoveSpec("alpha_pounce", "Alpha Pounce", AttackClass.GUARD_BREAK, 0.62f, 175f, 1.35f, isPounce = true, cooldownAfter = 1.55f)
            }
        }
        if (dist > 54f) return null
        val r = rng.nextFloat()
        return when {
            e.hp < e.maxHp * 0.40f && r < 0.42f ->
                EnemyMoveSpec("frenzy_barrage", "Frenzy Bite Barrage", AttackClass.NORMAL, GameBalance.TELEGRAPH_MIN_NORMAL_SEC, 48f, 0.72f, chainCount = 4, cooldownAfter = 1.65f)
            r < 0.68f ->
                EnemyMoveSpec("roar_wave", "Roar Shockwave", AttackClass.UNBLOCKABLE, GameBalance.TELEGRAPH_MIN_UNBLOCKABLE_SEC, 78f, 1.30f, isShockwave = true, parryable = false, cooldownAfter = 1.85f)
            else ->
                EnemyMoveSpec("alpha_bite", "Fang Rend", AttackClass.NORMAL, 0.42f, 48f, 1.15f, chainCount = 2, cooldownAfter = 1.2f)
        }
    }

    private fun chooseElsaMove(elsa: EnemyRuntime, dist: Float, rng: Random): EnemyMoveSpec? {
        if (elsa.tauntTimer <= 0f && rng.nextFloat() < 0.16f) {
            val pool = when (elsa.phase) {
                1 -> elsaTauntsP1
                2 -> elsaTauntsP2
                else -> elsaTauntsP3
            }
            elsa.tauntText = pool.random(rng)
            elsa.tauntTimer = 2.6f
        }
        val r = rng.nextFloat()
        // Ranged & gap-closing moves
        if (dist > 56f) {
            return when {
                elsa.phase >= 2 && r < 0.52f ->
                    EnemyMoveSpec("elsa_dash_cross", "Dash-Cross Slash", AttackClass.NORMAL, 0.41f, 225f, 1.42f, parryable = true, isDashSlash = true, cooldownAfter = 0.98f)
                elsa.phase >= 2 && r < 0.84f ->
                    EnemyMoveSpec("elsa_kukri_fan", "Kukri Fan Throw", AttackClass.NORMAL, 0.45f, 225f, 0.86f, isProjectile = true, projectileCount = 3, cooldownAfter = 0.96f)
                r < 0.62f ->
                    EnemyMoveSpec("elsa_kukri_throw", "Backstep Kukri Throw", AttackClass.NORMAL, 0.44f, 210f, 0.94f, isProjectile = true, projectileCount = 1, cooldownAfter = 0.94f)
                else -> null
            }
        }
        // Close-quarters canon moves
        if (r < 0.12f) {
            elsa.intent = EnemyIntent.BACKDASH
            elsa.stateTimer = 0.22f
            return null
        }
        return when (elsa.phase) {
            1 -> when {
                r < 0.60f -> EnemyMoveSpec("elsa_kukri_cross", "Kukri Cross", AttackClass.NORMAL, 0.43f, 54f, 1.02f, chainCount = 2, cooldownAfter = 0.88f)
                else -> EnemyMoveSpec("elsa_low_sweep", "Low Sweep", AttackClass.GUARD_BREAK, GameBalance.TELEGRAPH_MIN_GUARD_BREAK_SEC, 56f, 1.24f, cooldownAfter = 0.96f)
            }
            2 -> when {
                r < 0.28f -> EnemyMoveSpec("elsa_grab", "Bowel Hunter Grab", AttackClass.GRAB, GameBalance.TELEGRAPH_MIN_GRAB_SEC, 58f, 1.58f, parryable = false, appliesBleed = true, cooldownAfter = 1.20f)
                r < 0.54f -> EnemyMoveSpec("elsa_dash_cross", "Dash-Cross Slash", AttackClass.NORMAL, 0.40f, 168f, 1.42f, parryable = true, isDashSlash = true, cooldownAfter = 0.94f)
                r < 0.78f -> EnemyMoveSpec("elsa_feint_slash", "Feint Slash", AttackClass.NORMAL, 0.52f, 58f, 1.30f, isFeint = true, cooldownAfter = 0.88f)
                else -> EnemyMoveSpec("elsa_kukri_cross", "Kukri Cross", AttackClass.NORMAL, 0.40f, 56f, 1.08f, chainCount = 2, cooldownAfter = 0.80f)
            }
            else -> when {
                r < 0.28f -> EnemyMoveSpec("elsa_spin_crescendo", "Spinning Crescendo", AttackClass.GUARD_BREAK, 0.55f, 70f, 1.04f, isSpinMulti = true, chainCount = 2, cooldownAfter = 1.02f)
                r < 0.54f -> EnemyMoveSpec("elsa_dash_cross", "Afterimage Dash-Cross", AttackClass.NORMAL, 0.38f, 198f, 1.48f, parryable = true, isDashSlash = true, cooldownAfter = 0.78f)
                r < 0.74f -> EnemyMoveSpec("elsa_grab", "Bowel Hunter Grab", AttackClass.GRAB, GameBalance.TELEGRAPH_MIN_GRAB_SEC, 58f, 1.62f, parryable = false, appliesBleed = true, cooldownAfter = 1.15f)
                else -> EnemyMoveSpec("elsa_frenzy", "Frenzied Dance", AttackClass.NORMAL, GameBalance.TELEGRAPH_MIN_NORMAL_SEC, 56f, 0.92f, chainCount = 3, cooldownAfter = 0.78f)
            }
        }
    }

    private fun buildGapCloserMove(e: EnemyRuntime): EnemyMoveSpec = when (e.archetype) {
        EnemyArchetype.ELSA_BOSS -> EnemyMoveSpec(
            id = "elsa_dash_cross", label = "Dash-Cross Slash",
            attackClass = AttackClass.NORMAL, windupSec = 0.44f, range = 220f,
            damageMult = 1.35f, parryable = true, isDashSlash = true, cooldownAfter = 1.15f
        )
        EnemyArchetype.WOLGARM_PUP, EnemyArchetype.WOLGARM_ALPHA -> EnemyMoveSpec(
            id = "pounce_lunge", label = "Pursuit Pounce",
            attackClass = AttackClass.NORMAL, windupSec = 0.60f, range = 185f,
            damageMult = 1.20f, isPounce = true, cooldownAfter = 1.35f
        )
        EnemyArchetype.SLUM_BRUTE -> EnemyMoveSpec(
            id = "charging_bull", label = "Charging Bull",
            attackClass = AttackClass.GUARD_BREAK, windupSec = 0.62f, range = 185f,
            damageMult = 1.35f, isDashSlash = true, cooldownAfter = 1.75f
        )
        EnemyArchetype.ALLEY_THUG -> EnemyMoveSpec(
            id = "lunge_jab", label = "Gap-Closer Lunge",
            attackClass = AttackClass.NORMAL, windupSec = 0.52f, range = 150f,
            damageMult = 1.05f, isPounce = true, cooldownAfter = 1.30f
        )
    }

    private fun startMove(enemy: EnemyRuntime, spec: EnemyMoveSpec, player: PlayerRuntime) {
        // Respect fairness telegraph minimums
        val minWindup = when (spec.attackClass) {
            AttackClass.NORMAL -> GameBalance.TELEGRAPH_MIN_NORMAL_SEC
            AttackClass.GUARD_BREAK -> GameBalance.TELEGRAPH_MIN_GUARD_BREAK_SEC
            AttackClass.UNBLOCKABLE -> GameBalance.TELEGRAPH_MIN_UNBLOCKABLE_SEC
            AttackClass.GRAB -> GameBalance.TELEGRAPH_MIN_GRAB_SEC
        }
        val windup = spec.windupSec.coerceAtLeast(minWindup)
        enemy.intent = EnemyIntent.WINDUP_ATTACK
        enemy.currentMoveId = spec.id
        enemy.lastMoveName = spec.label
        enemy.currentAttackClass = spec.attackClass
        enemy.currentAttackParryable = spec.parryable
        enemy.attackWindup = windup
        enemy.attackWindupMax = windup
        enemy.dodgeReadUsedThisSwing = false
        enemy.feintDelayed = spec.isFeint
        enemy.chainRemaining = (spec.chainCount - 1).coerceAtLeast(0)
        enemy.chainPendingMove = if (enemy.chainRemaining > 0) spec.id else ""

        enemy.telegraphLevel = when (spec.attackClass) {
            AttackClass.NORMAL -> TelegraphLevel.WHITE_YELLOW
            AttackClass.GUARD_BREAK -> TelegraphLevel.AMBER_BREAK
            AttackClass.UNBLOCKABLE -> TelegraphLevel.RED_UNBLOCKABLE
            AttackClass.GRAB -> TelegraphLevel.RED_GRAB_BANG
        }

        if (spec.isPounce) {
            enemy.hasPounceShadow = true
            enemy.pounceTargetX = player.x
            enemy.pounceTargetY = player.y
        } else {
            enemy.hasPounceShadow = false
        }

        val ringColor = when (spec.attackClass) {
            AttackClass.GRAB, AttackClass.UNBLOCKABLE -> 0xFFFF3850
            AttackClass.GUARD_BREAK -> 0xFFFFB74D
            AttackClass.NORMAL -> 0xFFFFF176
        }
        spawnEffect("ring", enemy.x, enemy.y, colorHex = ringColor, radius = if (spec.isShockwave) spec.range else enemy.attackRange, life = windup)

        when (spec.attackClass) {
            AttackClass.GRAB -> onPlaySfx("grab_warn")
            AttackClass.UNBLOCKABLE -> onPlaySfx("unblockable_warn")
            else -> onPlaySfx("telegraph_warn")
        }
    }

    private fun resolveEnemyMove(
        map: GameMapData,
        enemy: EnemyRuntime,
        player: PlayerRuntime,
        allActive: List<EnemyRuntime>
    ) {
        val id = enemy.currentMoveId
        val dx = player.x - enemy.x
        val dy = player.y - enemy.y
        val dist = hypot(dx, dy).coerceAtLeast(1f)
        val ang = atan2(dy, dx)
        enemy.telegraphLevel = TelegraphLevel.NONE

        // Alpha Howl buffs entire forest pack speed +20% for 6s
        if (id == "alpha_howl") {
            for (ally in allActive) {
                if (ally.archetype == EnemyArchetype.WOLGARM_PUP || ally.archetype == EnemyArchetype.WOLGARM_ALPHA) {
                    ally.howlBuffTimer = 6.0f
                }
            }
            onPlaySfx("boss_roar")
            spawnEffect("ring", enemy.x, enemy.y, colorHex = 0xFFFFB74D, radius = 92f, life = 0.55f)
            spawnEffect("text", enemy.x, enemy.y - 30f, vy = -18f, label = "PACK BUFF +20%!", colorHex = 0xFFFFB74D, life = 1.0f)
            enemy.attackCooldown = 1.8f
            enemy.intent = EnemyIntent.APPROACH
            return
        }

        // Pounce / Leap to shadow landing spot
        if (enemy.hasPounceShadow) {
            enemy.hasPounceShadow = false
            val px = enemy.pounceTargetX
            val py = enemy.pounceTargetY
            if (!map.isSolidAtWorld(px, py)) {
                enemy.x = px.coerceIn(18f, map.worldWidth - 18f)
                enemy.y = py.coerceIn(18f, map.worldHeight - 18f)
            }
            spawnEffect("dust", enemy.x, enemy.y, colorHex = 0xFFE5DEC9, radius = 18f, life = 0.30f)
            val landDist = hypot(player.x - enemy.x, player.y - enemy.y)
            if (landDist <= 42f) {
                val dmg = (enemy.attackDamage * 1.22f).toInt()
                onDamagePlayer(player, dmg, "${enemy.name} — ${enemy.lastMoveName} (${map.id.displayName})", enemy, enemy.currentAttackClass, true, id, false, false)
            }
            enemy.attackCooldown = 1.35f
            enemy.intent = EnemyIntent.APPROACH
            return
        }

        // Dash-Cross Slash / Charging Bull
        if (id == "elsa_dash_cross" || id == "charging_bull") {
            val stepDist = (dist - 12f).coerceIn(36f, 155f)
            val destX = enemy.x + cos(ang) * stepDist
            val destY = enemy.y + sin(ang) * stepDist
            val hitWall = !moveEnemy(map, enemy, cos(ang) * stepDist, sin(ang) * stepDist)
            spawnEffect("slash", enemy.x, enemy.y, angle = ang, colorHex = if (id == "elsa_dash_cross") 0xFFC084FC else 0xFFFFB74D, radius = 44f, fromPlayer = false, life = 0.28f)
            onPlaySfx("punch_whiff")
            val hitDist = hypot(player.x - enemy.x, player.y - enemy.y)
            if (hitDist <= 48f) {
                val dmg = (enemy.attackDamage * 1.35f).toInt()
                onDamagePlayer(player, dmg, "${enemy.name} — ${enemy.lastMoveName} (${map.id.displayName})", enemy, enemy.currentAttackClass, enemy.currentAttackParryable, id, false, false)
            } else if (id == "charging_bull" && (hitWall || map.isSolidAtWorld(destX, destY))) {
                // Dodged Charging Bull into a wall -> brute stuns himself!
                enemy.staggerTimer = 1.35f
                enemy.intent = EnemyIntent.STAGGERED
                onPlaySfx("wall_splat")
                spawnEffect("text", enemy.x, enemy.y - 30f, vy = -18f, label = "CRASHED! STUN!", colorHex = 0xFF5CE6A0, life = 1.1f)
                return
            }
            enemy.attackCooldown = if (enemy.archetype == EnemyArchetype.ELSA_BOSS) 1.10f else 1.70f
            enemy.intent = EnemyIntent.APPROACH
            return
        }

        // Projectiles (Kukri throw, Fan 3-throw, Bottle Toss, Debris Toss)
        if (id == "elsa_kukri_throw" || id == "elsa_kukri_fan" || id == "bottle_toss" || id == "debris_toss") {
            val offsets = if (id == "elsa_kukri_fan") listOf(-0.28f, 0f, 0.28f) else listOf(0f)
            val spd = if (enemy.archetype == EnemyArchetype.ELSA_BOSS) 255f else 195f
            val dmg = (enemy.attackDamage * if (id == "elsa_kukri_fan") 0.78f else 0.90f).toInt().coerceAtLeast(4)
            for (off in offsets) {
                val a = ang + off
                onSpawnEffect(
                    CombatEffect(
                        id = effectSeq++,
                        kind = "kukri",
                        x = enemy.x + cos(a) * 16f,
                        y = enemy.y + sin(a) * 16f,
                        vx = cos(a) * spd,
                        vy = sin(a) * spd,
                        angle = a,
                        radius = 12f,
                        damage = dmg,
                        fromPlayer = false,
                        attackClass = AttackClass.NORMAL,
                        parryable = true,
                        sourceLabel = "${enemy.name} — ${enemy.lastMoveName} (${map.id.displayName})",
                        colorHex = if (enemy.archetype == EnemyArchetype.ELSA_BOSS) 0xFFE2E8F0 else 0xFFFFB74D,
                        life = 1.05f,
                        maxLife = 1.05f
                    )
                )
            }
            onPlaySfx("punch_whiff")
            enemy.attackCooldown = 1.25f
            enemy.intent = EnemyIntent.APPROACH
            return
        }

        // Shockwave rings (Ground Slap / Roar Shockwave)
        if (id == "ground_slap" || id == "roar_wave") {
            val r = if (id == "roar_wave") 78f else 70f
            spawnEffect("shockwave", enemy.x, enemy.y, colorHex = 0xFFFF3850, radius = r, fromPlayer = false, life = 0.35f)
            onPlaySfx("boss_roar")
            if (dist <= r) {
                val dmg = (enemy.attackDamage * 1.25f).toInt()
                onDamagePlayer(player, dmg, "${enemy.name} — ${enemy.lastMoveName} (${map.id.displayName})", enemy, AttackClass.UNBLOCKABLE, false, id, false, false)
            }
            enemy.attackCooldown = 1.75f
            enemy.intent = EnemyIntent.APPROACH
            return
        }

        // Grab attack
        if (enemy.currentAttackClass == AttackClass.GRAB) {
            if (dist <= enemy.attackRange + 24f && player.invulnTimer <= 0f) {
                onGrabPlayer(player, enemy, enemy.lastMoveName)
            } else {
                spawnEffect("text", enemy.x, enemy.y - 24f, vy = -16f, label = "WHIFF!", colorHex = 0xFF5CE6A0, life = 0.55f)
            }
            enemy.attackCooldown = 1.55f
            enemy.intent = EnemyIntent.APPROACH
            return
        }

        // Standard close-range melee slash / spin / chain
        val reach = if (id == "elsa_spin_crescendo") 68f else enemy.attackRange + 16f
        val mult = when (id) {
            "haymaker", "bottle_smash" -> 1.35f
            "overhead_club" -> 1.55f
            "dirt_kick" -> 0.70f
            "drunk_flurry", "bite_chain", "frenzy_barrage", "elsa_frenzy" -> 0.80f
            else -> 1.05f
        }
        val slashCol = if (enemy.archetype == EnemyArchetype.ELSA_BOSS) 0xFFA855F7 else 0xFFFF7043
        spawnEffect(
            kind = if (id == "elsa_spin_crescendo") "shockwave" else "slash",
            x = enemy.x + if (id == "elsa_spin_crescendo") 0f else cos(ang) * 20f,
            y = enemy.y + if (id == "elsa_spin_crescendo") 0f else sin(ang) * 20f,
            angle = ang,
            colorHex = slashCol,
            radius = if (id == "elsa_spin_crescendo") 62f else 34f,
            fromPlayer = false,
            life = 0.25f
        )
        onPlaySfx("punch_whiff")
        if (dist <= reach) {
            val dmg = (enemy.attackDamage * mult).toInt().coerceAtLeast(2)
            onDamagePlayer(
                player, dmg,
                "${enemy.name} — ${enemy.lastMoveName} (${map.id.displayName})",
                enemy, enemy.currentAttackClass, enemy.currentAttackParryable, id,
                id == "dirt_kick",
                enemy.archetype == EnemyArchetype.ELSA_BOSS && enemy.phase == 3 && id == "elsa_spin_crescendo"
            )
        }

        // Chain continuation (2-4 hit strings)
        if (enemy.chainRemaining > 0 && dist <= reach + 28f && player.combatActionState != CombatActionState.DEAD) {
            enemy.chainRemaining--
            enemy.attackWindup = 0.30f
            enemy.attackWindupMax = 0.30f
            enemy.telegraphLevel = TelegraphLevel.WHITE_YELLOW
            enemy.intent = EnemyIntent.WINDUP_ATTACK
        } else {
            enemy.attackCooldown = if (enemy.archetype == EnemyArchetype.ELSA_BOSS) {
                when (enemy.phase) {
                    1 -> 1.05f
                    2 -> 0.88f
                    else -> 0.72f
                }
            } else 1.25f
            enemy.intent = EnemyIntent.APPROACH
        }
    }

    private fun moveEnemy(map: GameMapData, e: EnemyRuntime, dx: Float, dy: Float): Boolean {
        var moved = false
        val nx = e.x + dx
        val ny = e.y + dy
        if (!map.isSolidAtWorld(nx, e.y) && nx in 16f..(map.worldWidth - 16f)) {
            e.x = nx
            if (kotlin.math.abs(dx) > 0.05f) moved = true
        }
        if (!map.isSolidAtWorld(e.x, ny) && ny in 16f..(map.worldHeight - 16f)) {
            e.y = ny
            if (kotlin.math.abs(dy) > 0.05f) moved = true
        }
        return moved
    }

    private fun spawnEffect(
        kind: String, x: Float, y: Float,
        vx: Float = 0f, vy: Float = 0f, angle: Float = 0f,
        radius: Float = 24f, fromPlayer: Boolean = false,
        colorHex: Long = 0xFFFFFFFF, label: String = "", life: Float = 0.30f
    ) {
        onSpawnEffect(
            CombatEffect(
                id = effectSeq++, kind = kind, x = x, y = y, vx = vx, vy = vy,
                angle = angle, radius = radius, fromPlayer = fromPlayer,
                colorHex = colorHex, label = label, life = life, maxLife = life
            )
        )
    }
}
