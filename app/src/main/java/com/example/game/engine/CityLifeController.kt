package com.example.game.engine

import com.example.game.graphics.GameMapData
import com.example.game.model.DialogueLine
import com.example.game.model.DialogueNode
import com.example.game.model.Direction8
import com.example.game.model.MapId
import com.example.game.model.TimePhase
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

enum class CitizenSpecies(
    val spriteRoleKey: String,
    val label: String,
    val targetHeight: Float
) {
    HUMAN_MALE("CITIZEN_HUMAN_M", "Human", 46f),
    HUMAN_FEMALE("CITIZEN_HUMAN_F", "Human", 45f),
    DWARF("CITIZEN_DWARF", "Dwarf", 39f),
    ELF("CITIZEN_ELF", "Elf", 48f),
    LIZARDMAN("CITIZEN_LIZARDMAN", "Lizardman", 52f)
}

enum class ThiefState {
    ROAMING,
    STALKING,
    FLEEING,
    COOLDOWN
}

data class AmbientCitizen(
    val id: String,
    val name: String,
    val title: String,
    val species: CitizenSpecies,
    var x: Float,
    var y: Float,
    var facing: Direction8 = Direction8.E,
    var animTime: Float = 0f,
    var isMoving: Boolean = false,
    val waypoints: List<Pair<Float, Float>>,
    var waypointIndex: Int = 0,
    var pauseTimer: Float = 0f,
    val homeDoorX: Float,
    val homeDoorY: Float,
    val homeName: String,
    val nightOwl: Boolean = false,
    var headingHome: Boolean = false,
    var isIndoors: Boolean = false,
    var stuckTimer: Float = 0f,
    val walkSpeed: Float = 27f,
    val tintHex: Long = 0xFFFFFFFFL,
    val dayLines: List<String>,
    val duskLines: List<String>,
    var lineCursor: Int = 0
)

data class TradeCarriage(
    val id: String,
    val name: String,
    val driverName: String,
    val shopId: String = "carriage_trader",
    var x: Float,
    var y: Float,
    var directionX: Float = 1f, // +1f moving east, -1f moving west
    val speed: Float = 46f,
    val stopXs: List<Float>,
    var lastStopIndex: Int = -1,
    var isTrading: Boolean = false,
    var tradeTimer: Float = 0f,
    var isOffRoute: Boolean = false,
    var wheelTime: Float = 0f,
    var shoutTimer: Float = 0f,
    var shoutText: String? = null
)

data class PickpocketKid(
    val id: String,
    val name: String,
    var x: Float,
    var y: Float,
    var facing: Direction8 = Direction8.E,
    var animTime: Float = 0f,
    var isMoving: Boolean = false,
    val homeX: Float,
    val homeY: Float,
    val roamPoints: List<Pair<Float, Float>>,
    var roamIndex: Int = 0,
    var pauseTimer: Float = 1.2f,
    var state: ThiefState = ThiefState.ROAMING,
    var stolenCoins: Int = 0,
    var stateTimer: Float = 0f,
    var cooldownTimer: Float = 12f,
    var isHiddenAtNight: Boolean = false,
    var barkText: String? = null,
    var barkTimer: Float = 0f
)

data class SkyCreature(
    val id: String,
    var isBat: Boolean,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val flapOffset: Float,
    val scale: Float = 1.0f,
    var animTime: Float = 0f
)

/**
 * Simulates the living populace of Lugunica's Royal Capital (`MapId.ROYAL_PLAZA`):
 *  - Diverse fantasy townsfolk (Humans, Dwarves, Elves, Lizardmen) who stroll the districts
 *    and physically walk home & head indoors at nightfall, returning at dawn.
 *  - Re:Zero-style Ground-Dragon trading carriages driving along the Grand E-W Boulevard
 *    and stopping periodically at major squares to trade rare goods.
 *  - Nimble street-urchin kid pickpockets who can swipe a handful of copper coins if
 *    Subaru passes close by—chase and tag/talk to them to recover the stolen pouch!
 *  - Overhead flocks of white capital doves during daytime/dusk and night bats after dusk.
 */
class CityLifeController(
    private val rng: Random = Random.Default
) {
    val citizens: CopyOnWriteArrayList<AmbientCitizen> = CopyOnWriteArrayList()
    val carriages: CopyOnWriteArrayList<TradeCarriage> = CopyOnWriteArrayList()
    val pickpockets: CopyOnWriteArrayList<PickpocketKid> = CopyOnWriteArrayList()
    val skyCreatures: CopyOnWriteArrayList<SkyCreature> = CopyOnWriteArrayList()

    companion object {
        // Grand E-W Boulevard center track (ty = 35.68, clear of fountain & monument statue)
        const val BOULEVARD_Y = 1142f
        const val WEST_GATE_OFF_X = 68f
        const val EAST_GATE_OFF_X = 2988f
        const val CARRIAGE_TRADE_DURATION_SEC = 24f
        const val CARRIAGE_INTERACT_RADIUS = 82f
        const val CITIZEN_INTERACT_RADIUS = 48f
        const val THIEF_CATCH_RADIUS = 56f
        const val THIEF_STEAL_RADIUS = 25f
        const val THIEF_STALK_RADIUS = 148f
    }

    fun reset(initialHour: Float = 9.5f) {
        citizens.clear()
        carriages.clear()
        pickpockets.clear()
        skyCreatures.clear()

        citizens.addAll(buildInitialCitizens())
        carriages.addAll(buildInitialCarriages())
        pickpockets.addAll(buildInitialPickpockets())
        skyCreatures.addAll(buildInitialSkyCreatures(isNightHour(initialHour)))

        // Align initial indoor/outdoor state with starting clock
        val deepNight = initialHour >= 20.5f || initialHour < 6.0f
        if (deepNight) {
            for (c in citizens) {
                if (!c.nightOwl) {
                    c.x = c.homeDoorX
                    c.y = c.homeDoorY
                    c.isIndoors = true
                    c.headingHome = false
                }
            }
            for (w in carriages) {
                w.isOffRoute = true
                w.isTrading = false
            }
        }
    }

    fun step(
        dt: Float,
        currentMapId: MapId,
        map: GameMapData,
        gameHour: Float,
        playerX: Float,
        playerY: Float,
        playerCoins: Int,
        allowTheft: Boolean,
        onPickpocketSteal: (PickpocketKid, Int) -> Unit,
        onPickpocketEscaped: (PickpocketKid, Int) -> Unit,
        onCarriageArrived: (TradeCarriage) -> Unit = {}
    ) {
        if (currentMapId != MapId.ROYAL_PLAZA) return
        val h = ((gameHour % 24f) + 24f) % 24f
        val duskWalkHome = h >= 18.0f || h < 6.0f
        val curfewIndoors = h >= 19.6f || h < 6.0f

        stepCitizens(dt, map, duskWalkHome, curfewIndoors, h)
        stepCarriages(dt, h, onCarriageArrived)
        stepPickpockets(dt, map, h, playerX, playerY, playerCoins, allowTheft, onPickpocketSteal, onPickpocketEscaped)
        stepSkyCreatures(dt, h)
    }

    fun isNightHour(hour: Float): Boolean {
        val h = ((hour % 24f) + 24f) % 24f
        return h >= 20.0f || h < 6.0f
    }

    fun stepSkyCreatures(dt: Float, gameHour: Float) {
        val nightNow = isNightHour(gameHour)
        val minX = -96f
        val maxX = 3168f
        val minY = -96f
        val maxY = 2272f
        val spanX = maxX - minX
        val spanY = maxY - minY
        for (c in skyCreatures) {
            if (c.isBat != nightNow) {
                c.isBat = nightNow
                val signX = if (c.vx >= 0f) 1f else -1f
                val baseSpeed = if (nightNow) 74f else 54f
                c.vx = signX * (baseSpeed + abs(c.vx) % 24f)
            }
            c.animTime += dt
            val speedScale = if (c.isBat) 1.18f else 1.0f
            val swoop = if (c.isBat) sin(c.animTime * 2.8f + c.flapOffset) * 14f else sin(c.animTime * 1.4f + c.flapOffset) * 6f
            c.x += c.vx * speedScale * dt
            c.y += (c.vy * speedScale + swoop) * dt

            if (c.x < minX) c.x += spanX
            if (c.x > maxX) c.x -= spanX
            if (c.y < minY) c.y += spanY
            if (c.y > maxY) c.y -= spanY
        }
    }

    private fun stepCitizens(
        dt: Float,
        map: GameMapData,
        duskWalkHome: Boolean,
        curfewIndoors: Boolean,
        hour: Float
    ) {
        for (c in citizens) {
            c.animTime += dt
            if (!c.nightOwl && !duskWalkHome && c.isIndoors) {
                // Dawn emergence right from the citizen's front door
                c.isIndoors = false
                c.headingHome = false
                c.x = c.homeDoorX
                c.y = c.homeDoorY
                c.pauseTimer = 0.5f + rng.nextFloat() * 1.5f
                c.facing = Direction8.S
            }

            if (c.isIndoors) {
                c.isMoving = false
                continue
            }

            if (!c.nightOwl && duskWalkHome) {
                c.headingHome = true
                val distHome = hypot(c.homeDoorX - c.x, c.homeDoorY - c.y)
                if (distHome <= 22f) {
                    if (curfewIndoors) {
                        c.isIndoors = true
                        c.isMoving = false
                        c.stuckTimer = 0f
                        continue
                    } else {
                        c.isMoving = false
                        c.facing = Direction8.S
                        continue
                    }
                }
                val moved = moveEntityToward(map, c.x, c.y, c.homeDoorX, c.homeDoorY, c.walkSpeed * 1.38f * dt)
                val stepDist = hypot(moved.first - c.x, moved.second - c.y)
                if (stepDist < 0.08f) {
                    c.stuckTimer += dt
                    if (c.stuckTimer > 4.5f && (hour >= 20.5f || hour < 6.0f)) {
                        // Slip indoors safely if blocked long after curfew
                        c.x = c.homeDoorX
                        c.y = c.homeDoorY
                        c.isIndoors = true
                        c.isMoving = false
                        c.stuckTimer = 0f
                        continue
                    }
                } else {
                    c.stuckTimer = 0f
                    c.facing = Direction8.fromVector(moved.first - c.x, moved.second - c.y, c.facing)
                    c.x = moved.first
                    c.y = moved.second
                }
                c.isMoving = stepDist >= 0.08f
                continue
            }

            c.headingHome = false
            if (c.pauseTimer > 0f) {
                c.pauseTimer -= dt
                c.isMoving = false
                continue
            }

            val target = c.waypoints[c.waypointIndex % c.waypoints.size]
            val dist = hypot(target.first - c.x, target.second - c.y)
            if (dist <= 12f) {
                c.waypointIndex = (c.waypointIndex + 1) % c.waypoints.size
                c.pauseTimer = 1.8f + rng.nextFloat() * 3.4f
                c.isMoving = false
                c.stuckTimer = 0f
                continue
            }

            val moved = moveEntityToward(map, c.x, c.y, target.first, target.second, c.walkSpeed * dt)
            val stepDist = hypot(moved.first - c.x, moved.second - c.y)
            if (stepDist < 0.06f) {
                c.stuckTimer += dt
                if (c.stuckTimer > 2.0f) {
                    c.waypointIndex = (c.waypointIndex + 1) % c.waypoints.size
                    c.pauseTimer = 0.8f
                    c.stuckTimer = 0f
                }
                c.isMoving = false
            } else {
                c.stuckTimer = 0f
                c.facing = Direction8.fromVector(moved.first - c.x, moved.second - c.y, c.facing)
                c.x = moved.first
                c.y = moved.second
                c.isMoving = true
            }
        }
    }

    private fun stepCarriages(
        dt: Float,
        hour: Float,
        onCarriageArrived: (TradeCarriage) -> Unit
    ) {
        val isNight = hour >= 20.5f || hour < 6.2f
        for (w in carriages) {
            if (w.shoutTimer > 0f) {
                w.shoutTimer = (w.shoutTimer - dt).coerceAtLeast(0f)
                if (w.shoutTimer <= 0f) w.shoutText = null
            }

            if (isNight) {
                if (w.isOffRoute) continue
                w.isTrading = false
                w.tradeTimer = 0f
                w.wheelTime += dt
                w.x += w.directionX * (w.speed * 1.15f) * dt
                if (w.x <= WEST_GATE_OFF_X || w.x >= EAST_GATE_OFF_X) {
                    w.isOffRoute = true
                    w.x = if (w.directionX < 0f) WEST_GATE_OFF_X else EAST_GATE_OFF_X
                    w.directionX = -w.directionX
                    w.lastStopIndex = -1
                }
                continue
            }

            if (w.isOffRoute) {
                // Re-enter city at dawn
                w.isOffRoute = false
                w.lastStopIndex = -1
                w.shoutText = "Fresh goods arriving!"
                w.shoutTimer = 4.0f
            }

            if (w.isTrading) {
                w.tradeTimer -= dt
                if (w.tradeTimer <= 0f) {
                    w.isTrading = false
                    w.shoutText = "Moving out! Catch us at the next square!"
                    w.shoutTimer = 3.2f
                }
                continue
            }

            val prevX = w.x
            w.x += w.directionX * w.speed * dt
            w.y = BOULEVARD_Y
            w.wheelTime += dt

            // Check if crossing a designated trading stop
            for (idx in w.stopXs.indices) {
                if (idx == w.lastStopIndex) continue
                val sx = w.stopXs[idx]
                val crossed = (w.directionX > 0f && prevX <= sx && w.x >= sx) ||
                    (w.directionX < 0f && prevX >= sx && w.x <= sx)
                if (crossed) {
                    w.x = sx
                    w.lastStopIndex = idx
                    w.isTrading = true
                    w.tradeTimer = CARRIAGE_TRADE_DURATION_SEC
                    w.shoutText = "Caravan open! Rare wares!"
                    w.shoutTimer = 4.5f
                    onCarriageArrived(w)
                    break
                }
            }

            // Turn around smoothly past city gates
            if (w.x >= EAST_GATE_OFF_X && w.directionX > 0f) {
                w.x = EAST_GATE_OFF_X
                w.directionX = -1f
                w.lastStopIndex = -1
            } else if (w.x <= WEST_GATE_OFF_X && w.directionX < 0f) {
                w.x = WEST_GATE_OFF_X
                w.directionX = 1f
                w.lastStopIndex = -1
            }
        }
    }

    private fun stepPickpockets(
        dt: Float,
        map: GameMapData,
        hour: Float,
        playerX: Float,
        playerY: Float,
        playerCoins: Int,
        allowTheft: Boolean,
        onPickpocketSteal: (PickpocketKid, Int) -> Unit,
        onPickpocketEscaped: (PickpocketKid, Int) -> Unit
    ) {
        val lateNight = hour >= 22.0f || hour < 6.5f
        for (k in pickpockets) {
            k.animTime += dt
            if (k.barkTimer > 0f) {
                k.barkTimer = (k.barkTimer - dt).coerceAtLeast(0f)
                if (k.barkTimer <= 0f) k.barkText = null
            }

            if (lateNight && k.state != ThiefState.FLEEING) {
                k.isHiddenAtNight = true
                k.isMoving = false
                continue
            } else {
                k.isHiddenAtNight = false
            }

            if (k.cooldownTimer > 0f) {
                k.cooldownTimer = (k.cooldownTimer - dt).coerceAtLeast(0f)
            }

            val distToPlayer = hypot(playerX - k.x, playerY - k.y)

            when (k.state) {
                ThiefState.ROAMING -> {
                    // Only one kid stalks/flees at a time so the player isn't dogpiled
                    val anotherActive = pickpockets.any {
                        it.id != k.id && (it.state == ThiefState.STALKING || it.state == ThiefState.FLEEING)
                    }
                    if (allowTheft && !anotherActive && k.cooldownTimer <= 0f && playerCoins >= 10 && distToPlayer <= THIEF_STALK_RADIUS) {
                        k.state = ThiefState.STALKING
                        k.stateTimer = 7.5f
                        continue
                    }
                    stepKidRoam(k, map, dt, speed = 34f)
                }

                ThiefState.STALKING -> {
                    k.stateTimer -= dt
                    if (!allowTheft || playerCoins < 10 || k.stateTimer <= 0f || distToPlayer > THIEF_STALK_RADIUS * 1.45f) {
                        k.state = ThiefState.ROAMING
                        k.cooldownTimer = 10f
                        continue
                    }
                    if (distToPlayer <= THIEF_STEAL_RADIUS) {
                        val maxSwipe = minOf(playerCoins, 16)
                        val minSwipe = minOf(maxSwipe, 6)
                        val amount = if (maxSwipe <= minSwipe) maxSwipe else rng.nextInt(minSwipe, maxSwipe + 1)
                        k.stolenCoins = amount
                        k.state = ThiefState.FLEEING
                        k.stateTimer = 24f
                        k.barkText = "Hehe! Yoink!"
                        k.barkTimer = 2.6f
                        onPickpocketSteal(k, amount)
                        continue
                    }
                    val moved = moveEntityToward(map, k.x, k.y, playerX, playerY, 82f * dt)
                    val stepD = hypot(moved.first - k.x, moved.second - k.y)
                    if (stepD > 0.05f) {
                        k.facing = Direction8.fromVector(moved.first - k.x, moved.second - k.y, k.facing)
                        k.x = moved.first
                        k.y = moved.second
                        k.isMoving = true
                    } else {
                        k.isMoving = false
                    }
                }

                ThiefState.FLEEING -> {
                    k.stateTimer -= dt
                    if (k.stateTimer <= 0f) {
                        val lost = k.stolenCoins
                        k.stolenCoins = 0
                        k.state = ThiefState.COOLDOWN
                        k.cooldownTimer = 75f
                        k.stateTimer = 6f
                        k.barkText = "Too slow, mister!"
                        k.barkTimer = 2.4f
                        if (lost > 0) onPickpocketEscaped(k, lost)
                        continue
                    }
                    // Run away from Subaru along open street directions
                    val awayAng = atan2(k.y - playerY, k.x - playerX)
                    val fleeSpeed = 76f // Slightly slower than player sprint/walk-chase so catching feels fair & fun!
                    var moved = moveEntityToward(
                        map, k.x, k.y,
                        k.x + cos(awayAng) * 90f,
                        k.y + sin(awayAng) * 90f,
                        fleeSpeed * dt
                    )
                    if (hypot(moved.first - k.x, moved.second - k.y) < 0.25f) {
                        // Try perpendicular sidestep around buildings/canals
                        val sideAng = awayAng + (if (k.roamIndex % 2 == 0) 1.35f else -1.35f)
                        moved = moveEntityToward(
                            map, k.x, k.y,
                            k.x + cos(sideAng) * 90f,
                            k.y + sin(sideAng) * 90f,
                            fleeSpeed * dt
                        )
                    }
                    val stepD = hypot(moved.first - k.x, moved.second - k.y)
                    if (stepD > 0.05f) {
                        k.facing = Direction8.fromVector(moved.first - k.x, moved.second - k.y, k.facing)
                        k.x = moved.first
                        k.y = moved.second
                        k.isMoving = true
                    } else {
                        k.isMoving = false
                    }
                }

                ThiefState.COOLDOWN -> {
                    k.stateTimer -= dt
                    stepKidRoam(k, map, dt, speed = 42f)
                    if (k.stateTimer <= 0f) {
                        k.state = ThiefState.ROAMING
                    }
                }
            }
        }
    }

    private fun stepKidRoam(k: PickpocketKid, map: GameMapData, dt: Float, speed: Float) {
        if (k.pauseTimer > 0f) {
            k.pauseTimer -= dt
            k.isMoving = false
            return
        }
        val pt = k.roamPoints[k.roamIndex % k.roamPoints.size]
        if (hypot(pt.first - k.x, pt.second - k.y) <= 14f) {
            k.roamIndex = (k.roamIndex + 1) % k.roamPoints.size
            k.pauseTimer = 1.0f + rng.nextFloat() * 2.2f
            k.isMoving = false
            return
        }
        val moved = moveEntityToward(map, k.x, k.y, pt.first, pt.second, speed * dt)
        val stepD = hypot(moved.first - k.x, moved.second - k.y)
        if (stepD < 0.06f) {
            k.roamIndex = (k.roamIndex + 1) % k.roamPoints.size
            k.pauseTimer = 0.6f
            k.isMoving = false
        } else {
            k.facing = Direction8.fromVector(moved.first - k.x, moved.second - k.y, k.facing)
            k.x = moved.first
            k.y = moved.second
            k.isMoving = true
        }
    }

    /**
     * Attempts to catch a fleeing pickpocket kid near `(px, py)` (via Interact OR light tap/shove).
     * Returns `(kid, refundedCoins, bonusCoins)` if caught, or null. No lethal damage is ever dealt to kids.
     */
    fun tryCatchFleeingKid(px: Float, py: Float, radius: Float = THIEF_CATCH_RADIUS): Triple<PickpocketKid, Int, Int>? {
        val caught = pickpockets.firstOrNull {
            !it.isHiddenAtNight && it.state == ThiefState.FLEEING && hypot(it.x - px, it.y - py) <= radius
        } ?: return null
        val refund = caught.stolenCoins
        val bonus = if (refund > 0) 3 else 0
        caught.stolenCoins = 0
        caught.state = ThiefState.COOLDOWN
        caught.stateTimer = 8f
        caught.cooldownTimer = 70f
        caught.barkText = "Ack! Sorry mister, here's your pouch!"
        caught.barkTimer = 3.4f
        return Triple(caught, refund, bonus)
    }

    fun nearestFleeingKid(px: Float, py: Float, radius: Float = THIEF_CATCH_RADIUS): PickpocketKid? =
        pickpockets.filter { !it.isHiddenAtNight && it.state == ThiefState.FLEEING }
            .minByOrNull { hypot(it.x - px, it.y - py) }
            ?.takeIf { hypot(it.x - px, it.y - py) <= radius }

    fun nearestTradingCarriage(px: Float, py: Float, radius: Float = CARRIAGE_INTERACT_RADIUS): TradeCarriage? =
        carriages.filter { !it.isOffRoute && it.isTrading }
            .minByOrNull { hypot(it.x - px, it.y - py) }
            ?.takeIf { hypot(it.x - px, it.y - py) <= radius }

    fun nearestOutdoorCitizen(px: Float, py: Float, radius: Float = CITIZEN_INTERACT_RADIUS): AmbientCitizen? =
        citizens.filter { !it.isIndoors }
            .minByOrNull { hypot(it.x - px, it.y - py) }
            ?.takeIf { hypot(it.x - px, it.y - py) <= radius }

    fun buildCitizenDialogue(citizen: AmbientCitizen, timePhase: TimePhase): DialogueNode {
        val pool = if (citizen.headingHome || timePhase == TimePhase.DUSK || timePhase == TimePhase.NIGHT) {
            citizen.duskLines
        } else {
            citizen.dayLines
        }
        val text = pool[citizen.lineCursor % pool.size]
        citizen.lineCursor = (citizen.lineCursor + 1) % pool.size
        citizen.pauseTimer = 3.5f
        return DialogueNode(
            id = "citizen_${citizen.id}_${citizen.lineCursor}",
            lines = listOf(
                DialogueLine(
                    speakerName = "${citizen.name} (${citizen.species.label})",
                    speakerNpc = null,
                    emotion = "Normal",
                    text = text
                )
            )
        )
    }

    private fun moveEntityToward(
        map: GameMapData,
        cx: Float,
        cy: Float,
        tx: Float,
        ty: Float,
        maxStep: Float
    ): Pair<Float, Float> {
        val dx = tx - cx
        val dy = ty - cy
        val d = hypot(dx, dy)
        if (d < 0.001f) return cx to cy
        val step = minOf(maxStep, d)
        val sx = (dx / d) * step
        val sy = (dy / d) * step

        val half = 6f
        var nx = cx
        var ny = cy
        val candX = (cx + sx).coerceIn(48f, map.worldWidth - 48f)
        val blockedX = map.isSolidAtWorld(candX - half, cy - 2f) ||
            map.isSolidAtWorld(candX + half, cy - 2f) ||
            map.isSolidAtWorld(candX - half, cy + 6f) ||
            map.isSolidAtWorld(candX + half, cy + 6f)
        if (!blockedX) nx = candX

        val candY = (cy + sy).coerceIn(48f, map.worldHeight - 48f)
        val blockedY = map.isSolidAtWorld(nx - half, candY - 2f) ||
            map.isSolidAtWorld(nx + half, candY - 2f) ||
            map.isSolidAtWorld(nx - half, candY + 6f) ||
            map.isSolidAtWorld(nx + half, candY + 6f)
        if (!blockedY) ny = candY
        return nx to ny
    }

    private fun buildInitialCitizens(): List<AmbientCitizen> = listOf(
        // === CENTRAL FOUNTAIN PLAZA (visible right near spawn!) ===
        AmbientCitizen(
            id = "cit_human_bram",
            name = "Bram",
            title = "Cloth Peddler",
            species = CitizenSpecies.HUMAN_MALE,
            x = 1408f, y = 1136f,
            waypoints = listOf(1376f to 1088f, 1664f to 1088f, 1696f to 1248f, 1376f to 1248f),
            homeDoorX = 768f, homeDoorY = 704f,
            homeName = "Golden Dragon Tavern",
            walkSpeed = 26f,
            dayLines = listOf(
                "Watch your coin purse near the Fountain Plaza! Quick-footed street kids dart through the crowds.",
                "Ground-dragon carriages roll down the Grand Boulevard all day—flag one down when it stops to trade!"
            ),
            duskLines = listOf(
                "Sun's dipping behind the royal palace spires. I'm heading back to the Golden Dragon Tavern before dark.",
                "Best lock up your pack after twilight—Lugunica's alleys grow quiet fast."
            )
        ),
        AmbientCitizen(
            id = "cit_human_clara",
            name = "Clara",
            title = "Market Homemaker",
            species = CitizenSpecies.HUMAN_FEMALE,
            x = 1664f, y = 1184f,
            waypoints = listOf(1664f to 1184f, 1696f to 992f, 1376f to 992f, 1440f to 1248f),
            homeDoorX = 304f, homeDoorY = 384f,
            homeName = "Twin Gable Row",
            walkSpeed = 24f,
            dayLines = listOf(
                "Oh, what an unusual black-and-orange outfit! Are you a traveler from Kararagi?",
                "Kadomon's abbles are extra sweet this morning, and the bakery south of the canal makes fresh brioche."
            ),
            duskLines = listOf(
                "Supper will burn if I don't hurry home to Twin Gable Row!",
                "The iron streetlamps along the plaza always look lovely when evening settles in."
            )
        ),
        AmbientCitizen(
            id = "cit_dwarf_dorn",
            name = "Dorn",
            title = "Bronze Tinker",
            species = CitizenSpecies.DWARF,
            x = 1328f, y = 1216f,
            waypoints = listOf(1328f to 1216f, 1536f to 1296f, 1744f to 1264f, 1344f to 1024f),
            homeDoorX = 1920f, homeDoorY = 704f,
            homeName = "Capital Notary & Guild",
            walkSpeed = 23f,
            dayLines = listOf(
                "Hah! Fine sandstone paving in this square—my clan helped set half the curbs east of the guildhall!",
                "Need honest steel? Cross the northeast canal bridge to the Grand Royal Forge."
            ),
            duskLines = listOf(
                "My boots have earned a mug of dark ale. Heading inside the guildhall for the night!",
                "Keep your chin up, lad. Dusk turns sharp in the capital."
            )
        ),
        AmbientCitizen(
            id = "cit_elf_sylvi",
            name = "Sylvi",
            title = "Wandering Botanist",
            species = CitizenSpecies.ELF,
            x = 1616f, y = 960f,
            waypoints = listOf(1616f to 960f, 1792f to 1024f, 1776f to 1232f, 1488f to 928f),
            homeDoorX = 2528f, homeDoorY = 768f,
            homeName = "Sunlit Merchant Hall",
            walkSpeed = 28f,
            dayLines = listOf(
                "The breeze off the south canal carries wildflower scent all the way from Cypress Terrace.",
                "Folk stare at pointed ears less here in the grand market than in the back alleys, thankfully."
            ),
            duskLines = listOf(
                "Twilight settles softly over Lugunica. Returning to my room at the Sunlit Merchant Hall.",
                "May gentle spirits watch over your steps tonight, traveler."
            )
        ),
        AmbientCitizen(
            id = "cit_lizard_kraz",
            name = "Kraz",
            title = "Caravan Escort",
            species = CitizenSpecies.LIZARDMAN,
            x = 1488f, y = 1280f,
            waypoints = listOf(1488f to 1280f, 1296f to 1152f, 1536f to 1136f, 1824f to 1152f),
            homeDoorX = 2912f, homeDoorY = 1408f,
            homeName = "East Ward Customs",
            nightOwl = true,
            walkSpeed = 29f,
            dayLines = listOf(
                "Sss... warm afternoon sun feels good on my scales. Good day for trading dragon-caravan cargo!",
                "Keep an eye on the Royal Selection rumors—notice boards up north stay busy all week."
            ),
            duskLines = listOf(
                "I take the late-night watch near the Fountain Plaza. Cold air slows my tail, not my eyes.",
                "Most townsfolk bolt their shutters by nightfall. Smart habit."
            )
        ),

        // === MONUMENT SQUARE & WEST GATE WARD ===
        AmbientCitizen(
            id = "cit_human_mira",
            name = "Mira",
            title = "Inn Seamstress",
            species = CitizenSpecies.HUMAN_FEMALE,
            x = 592f, y = 1040f,
            waypoints = listOf(592f to 1040f, 960f to 1040f, 960f to 1184f, 592f to 1184f),
            homeDoorX = com.example.game.graphics.RoyalCityBuilder.INN_DOOR_X,
            homeDoorY = com.example.game.graphics.RoyalCityBuilder.INN_EXIT_Y,
            homeName = "Silver Dragon Inn",
            tintHex = 0xFFFFE6D8L,
            walkSpeed = 25f,
            dayLines = listOf(
                "The Silver Dragon Inn sits right at the northwest corner of Monument Square—best warm stew in the ward!",
                "There's a cheeky little hooded kid loitering by the winged statue sometimes. Hold your coins tight."
            ),
            duskLines = listOf(
                "Heading back inside the Silver Dragon Inn to mend tablecloths by candlelight."
            )
        ),
        AmbientCitizen(
            id = "cit_lizard_grish",
            name = "Grish",
            title = "West Gate Courier",
            species = CitizenSpecies.LIZARDMAN,
            x = 320f, y = 1136f,
            waypoints = listOf(192f to 1136f, 512f to 1136f, 384f to 1024f, 256f to 992f),
            homeDoorX = 256f, homeDoorY = 992f,
            homeName = "West Ward House",
            tintHex = 0xFFD9F7E4L,
            walkSpeed = 30f,
            dayLines = listOf(
                "Careful stepping past the West Gate into the Back Alley. Rough thugs like cornering newcomers.",
                "Ground-dragon wagons roll straight through here toward the central fountain."
            ),
            duskLines = listOf(
                "Turning in my courier satchel at the West Ward House for the evening."
            )
        ),
        AmbientCitizen(
            id = "cit_dwarf_bori",
            name = "Bori",
            title = "Stone Mason",
            species = CitizenSpecies.DWARF,
            x = 928f, y = 1184f,
            waypoints = listOf(640f to 1184f, 960f to 1184f, 960f to 1024f, 640f to 1024f),
            homeDoorX = 288f, homeDoorY = 1408f,
            homeName = "Cobbler's House",
            nightOwl = true,
            tintHex = 0xFFEADBC8L,
            walkSpeed = 22f,
            dayLines = listOf(
                "See that winged royal statue in Monument Square? Not a single crack after two hundred winters!",
                "Never haggle with a dwarf on an empty stomach—grab a pastry first!"
            ),
            duskLines = listOf(
                "Even at midnight, Monument Square glows warm under those corner lamps."
            )
        ),

        // === NW APOTHECARY QUARTER ===
        AmbientCitizen(
            id = "cit_elf_lira",
            name = "Lira",
            title = "Herbal Scholar",
            species = CitizenSpecies.ELF,
            x = 512f, y = 448f,
            waypoints = listOf(416f to 448f, 640f to 448f, 544f to 384f, 416f to 384f),
            homeDoorX = 288f, homeDoorY = 704f,
            homeName = "Crystal Vials Shop",
            tintHex = 0xFFE6F0FFL,
            walkSpeed = 27f,
            dayLines = listOf(
                "I browse the Apothecary Quarter every morning for mana crystals and dried meadow herbs.",
                "Past the hedge balustrade east of here stands the Royal Garden Pavilion."
            ),
            duskLines = listOf(
                "Back to Crystal Vials Shop before the evening mist dampens my parchment."
            )
        ),
        AmbientCitizen(
            id = "cit_human_willem",
            name = "Willem",
            title = "Vintner's Apprentice",
            species = CitizenSpecies.HUMAN_MALE,
            x = 256f, y = 384f,
            waypoints = listOf(160f to 384f, 416f to 384f, 416f to 480f, 160f to 480f),
            homeDoorX = 112f, homeDoorY = 224f,
            homeName = "Royal Apothecary Manor",
            tintHex = 0xFFEADCF5L,
            walkSpeed = 28f,
            dayLines = listOf(
                "East of here lies the Royal Palace's hedge garden and white marble grand staircase!",
                "Golden Dragon Tavern just south of the gardens pours the sharpest cider in Lugunica."
            ),
            duskLines = listOf(
                "Cellar casks won't seal themselves! Hurrying back to the Royal Apothecary Manor."
            )
        ),

        // === NE BLACKSMITH FORGE & BARRACKS ===
        AmbientCitizen(
            id = "cit_dwarf_thrain",
            name = "Thrain",
            title = "Master Armorsmith",
            species = CitizenSpecies.DWARF,
            x = 2656f, y = 320f,
            waypoints = listOf(2512f to 320f, 2880f to 320f, 2880f to 416f, 2512f to 416f),
            homeDoorX = 2880f, homeDoorY = 288f,
            homeName = "Grand Royal Forge",
            walkSpeed = 24f,
            dayLines = listOf(
                "CLANG! Hear the Royal Forge singing? Half the knights' pauldrons come off our anvils!",
                "A stout iron baton or buckler coat beats bare knuckles against alley ruffians."
            ),
            duskLines = listOf(
                "Banking the forge coals for tonight. Come back at sunrise if you want fresh steel!"
            )
        ),
        AmbientCitizen(
            id = "cit_dwarf_kilda",
            name = "Hilda",
            title = "Foundry Assayer",
            species = CitizenSpecies.DWARF,
            x = 2496f, y = 768f,
            waypoints = listOf(2304f to 768f, 2816f to 768f, 2560f to 416f, 2368f to 352f),
            homeDoorX = 2720f, homeDoorY = 704f,
            homeName = "Sunlit Annex",
            tintHex = 0xFFFFD8C4L,
            walkSpeed = 23f,
            dayLines = listOf(
                "The burning braziers on the northeast canal bridge never go out, even in drizzle.",
                "Every silver coin stamped in the capital passes by the Sunlit Merchant Hall first."
            ),
            duskLines = listOf(
                "Shutting the ledger book—home to the Sunlit Annex for warm porridge!"
            )
        ),

        // === #13 SW BAKERY VILLAGE (south of Horizontal Canal) ===
        AmbientCitizen(
            id = "cit_human_greta",
            name = "Greta",
            title = "Village Baker",
            species = CitizenSpecies.HUMAN_FEMALE,
            x = 320f, y = 1792f,
            waypoints = listOf(160f to 1792f, 640f to 1792f, 640f to 1856f, 160f to 1856f),
            homeDoorX = 128f, homeDoorY = 1856f,
            homeName = "Golden Crust Bakehouse",
            tintHex = 0xFFFFF0D4L,
            walkSpeed = 24f,
            dayLines = listOf(
                "Smell that? Fresh butter brioche just out of the brick ovens!",
                "We weave our own thatched roofs here in Bakery Village—keeps the canal breeze cozy."
            ),
            duskLines = listOf(
                "Time to sweep the flour and bolt the bakehouse door until dawn!"
            )
        ),

        // === EASTERN CYPRESS PROMENADE ===
        AmbientCitizen(
            id = "cit_elf_faelan",
            name = "Faelan",
            title = "Garden Harpist",
            species = CitizenSpecies.ELF,
            x = 2368f, y = 1136f,
            waypoints = listOf(2368f to 960f, 2368f to 1344f, 2176f to 1344f, 2176f to 960f),
            homeDoorX = 2912f, homeDoorY = 1056f,
            homeName = "East Gate Tavern",
            tintHex = 0xFFE4FFE8L,
            walkSpeed = 26f,
            dayLines = listOf(
                "The symmetrical cypress colonnades here on the east plaza frame the sunrise like palace pillars.",
                "The travelling dragon carriage rolls straight down this boulevard between both city gates."
            ),
            duskLines = listOf(
                "Evening dew settles on harp strings. Heading to East Gate Tavern for the night."
            )
        ),
        // === #14 SE CYPRESS TERRACE (south of Horizontal Canal) ===
        AmbientCitizen(
            id = "cit_elf_neris",
            name = "Neris",
            title = "Silk Dyer",
            species = CitizenSpecies.ELF,
            x = 2624f, y = 1792f,
            waypoints = listOf(2112f to 1792f, 2816f to 1792f, 2816f to 1856f, 2112f to 1856f),
            homeDoorX = 2624f, homeDoorY = 1984f,
            homeName = "Cypress Terrace Hall",
            tintHex = 0xFFFCE6FFL,
            walkSpeed = 25f,
            dayLines = listOf(
                "The white marble gazebo overlooking the south canal is the calmest spot in all of Lugunica!",
                "Rose petals from the terrace florist make the richest crimson dye."
            ),
            duskLines = listOf(
                "Folding the silk bolts indoors at Cypress Terrace Hall before nightfall."
            )
        ),

        // === SOUTH CANAL WHARF PARK ===
        AmbientCitizen(
            id = "cit_lizard_sokka",
            name = "Vexx",
            title = "Canal Dockhand",
            species = CitizenSpecies.LIZARDMAN,
            x = 1536f, y = 1792f,
            waypoints = listOf(1184f to 1792f, 1888f to 1792f, 1536f to 1984f, 1536f to 1792f),
            homeDoorX = 304f, homeDoorY = 1984f,
            homeName = "Warm Hearth Bakery",
            tintHex = 0xFFD0ECE8L,
            walkSpeed = 28f,
            dayLines = listOf(
                "Barges glide right beneath the Grand South Bridge! Best honey pastries are west in Bakery Village.",
                "Us lizardfolk don't mind the canal mist one bit—keeps the scales glossy."
            ),
            duskLines = listOf(
                "Heading west along the waterfront to Warm Hearth Bakery for a hot bowl of broth."
            )
        )
    )

    private fun buildInitialCarriages(): List<TradeCarriage> = listOf(
        TradeCarriage(
            id = "carriage_otto",
            name = "Otto's Dragon Wagon",
            driverName = "Otto",
            x = 1260f,
            y = BOULEVARD_Y,
            directionX = 1f,
            speed = 46f,
            stopXs = listOf(768f, 1472f, 2480f),
            lastStopIndex = 0
        ),
        TradeCarriage(
            id = "carriage_gaston",
            name = "Kararagi Trade Caravan",
            driverName = "Gaston",
            x = 2780f,
            y = BOULEVARD_Y,
            directionX = -1f,
            speed = 42f,
            stopXs = listOf(736f, 1624f, 2512f)
        )
    )

    private fun buildInitialPickpockets(): List<PickpocketKid> = listOf(
        PickpocketKid(
            id = "kid_pip",
            name = "Pip",
            x = 1712f, y = 1136f,
            homeX = 1712f, homeY = 1136f,
            roamPoints = listOf(1712f to 1024f, 1696f to 1296f, 1360f to 1280f, 1360f to 1024f),
            cooldownTimer = 9f
        ),
        PickpocketKid(
            id = "kid_squeak",
            name = "Squeak",
            x = 896f, y = 1136f,
            homeX = 896f, homeY = 1136f,
            roamPoints = listOf(640f to 1136f, 960f to 1136f, 960f to 1216f, 640f to 1216f),
            cooldownTimer = 14f
        ),
        PickpocketKid(
            id = "kid_titch",
            name = "Titch",
            x = 2240f, y = 1136f,
            homeX = 2240f, homeY = 1136f,
            roamPoints = listOf(2176f to 1136f, 2560f to 1136f, 2560f to 1344f, 2176f to 1344f),
            cooldownTimer = 16f
        )
    )

    private fun buildInitialSkyCreatures(night: Boolean): List<SkyCreature> {
        val baseSpd = if (night) 76f else 54f
        val seeds = listOf(
            // Flock circling near Central Fountain Plaza & Royal Selection Board (visible immediately at spawn!)
            SkyCreature("sky_0", night, 1380f, 1020f, baseSpd, -14f, 0.2f, 1.05f),
            SkyCreature("sky_1", night, 1445f, 1065f, baseSpd * 1.05f, -12f, 1.4f, 0.95f),
            SkyCreature("sky_2", night, 1620f, 1140f, -baseSpd * 0.95f, -10f, 2.3f, 1.00f),
            SkyCreature("sky_3", night, 1695f, 1190f, -baseSpd * 0.90f, -12f, 3.1f, 0.92f),
            // Royal Palace Gardens & Grand Staircase
            SkyCreature("sky_4", night, 1180f, 440f, baseSpd * 1.12f, 8f, 0.8f, 1.08f),
            SkyCreature("sky_5", night, 1840f, 480f, -baseSpd * 1.08f, 10f, 2.0f, 0.98f),
            // Monument Square & West District
            SkyCreature("sky_6", night, 640f, 880f, baseSpd * 0.94f, -18f, 1.1f, 1.00f),
            SkyCreature("sky_7", night, 710f, 920f, baseSpd * 0.98f, -15f, 2.6f, 0.90f),
            SkyCreature("sky_8", night, 420f, 1280f, -baseSpd * 1.04f, 14f, 3.7f, 1.02f),
            // Eastern Promenade & Merchant Hall
            SkyCreature("sky_9", night, 2320f, 780f, baseSpd * 1.08f, 12f, 0.5f, 1.04f),
            SkyCreature("sky_10", night, 2410f, 825f, baseSpd * 1.02f, 10f, 1.9f, 0.96f),
            SkyCreature("sky_11", night, 2680f, 1160f, -baseSpd * 1.15f, -16f, 4.1f, 1.00f),
            // South Canal & Waterfront Park
            SkyCreature("sky_12", night, 1260f, 1740f, baseSpd * 0.92f, -11f, 2.8f, 1.06f),
            SkyCreature("sky_13", night, 2060f, 1810f, -baseSpd * 0.98f, -9f, 4.7f, 0.95f)
        )
        return seeds
    }
}
