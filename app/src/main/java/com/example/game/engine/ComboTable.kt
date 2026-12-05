package com.example.game.engine

import com.example.game.data.SkillComboModifiers
import com.example.game.model.CancelType
import com.example.game.model.MoveEffect
import com.example.game.model.PlayerCombatInput
import com.example.game.model.WeaponStyle

/** Local hitbox geometry offset forward along the player's facing direction. */
data class HitBox(
    val forwardOffset: Float,
    val radius: Float
)

/**
 * Single data-driven node in Subaru's combat combo graph.
 * Weapon style variants (`FISTS`, `PIPE`, `KUKRI`) swap timing, range, and finishers without
 * changing the Action Ring layout.
 */
data class ComboNode(
    val moveId: String,
    val displayName: String,
    val isKick: Boolean = false,
    val isPush: Boolean = false,
    val damageMult: Float,
    val staminaCost: Float,
    val windupMs: Int,
    val strikeMs: Int,
    val recoveryMs: Int,
    val lungeSpeed: Float,
    val knockback: Float,
    val hitboxes: List<HitBox>,
    val effects: Set<MoveEffect> = emptySet(),
    val cancels: Set<CancelType> = setOf(CancelType.DODGE_CANCEL, CancelType.COMBO_CANCEL),
    val sfxId: String = "punch_whiff",
    val hitSfxId: String = "punch_hit",
    val colorHex: Long = 0xFFF57C2A,
    val weaponTag: WeaponStyle = WeaponStyle.FISTS,
    val next: Map<PlayerCombatInput, String> = emptyMap()
) {
    fun windupSec(): Float = windupMs / 1000f
    fun strikeSec(): Float = strikeMs / 1000f
    fun recoverySec(): Float = recoveryMs / 1000f
}

/**
 * Data-driven combo graph containing 18 distinct combat nodes across fists, iron pipe/club,
 * and Bowel Hunter kukri weapon variants:
 * - P,P,P "Jab-Jab-Haymaker" (3rd hit knockdown, x1.5)
 * - P,P,K "One-Two-Launcher" (airborne launch vs light enemies)
 * - P,K "Gut Check" (stagger)
 * - K,K "Low-High" (sweep -> roundhouse knockdown)
 * - K,P,P "Kick String"
 * - P(hold) "Charged Haymaker" (GUARD_BREAK, heavy stagger)
 * - GUARD+P "Counter Shot" (priority jab)
 * - PUSH "Shove" (2-tile knockback, interrupt, wall-splat, collide stagger)
 * - PUSH,K "Slide Trip"
 * - PUSH,P,K "Bully Chain"
 * - Air Juggle follow-ups (air_p1, air_p2) after launcher
 * - Riposte Punch (x2 dmg) & Riposte Kick (shin-stomp guaranteed stagger)
 * - Pipe & Kukri weapon combo overrides (Pipe Runner & 4-hit Kukri Frenzy)
 */
object ComboTable {

    private val defaultCancels = setOf(CancelType.DODGE_CANCEL, CancelType.COMBO_CANCEL, CancelType.GUARD_CANCEL)

    val nodes: Map<String, ComboNode> = listOf(
        // ── Core Punch Chains ──────────────────────────────────────────────────
        ComboNode(
            moveId = "p1",
            displayName = "Left Jab",
            damageMult = 1.00f,
            staminaCost = GameBalance.STAMINA_COST_PUNCH,
            windupMs = 68, strikeMs = 115, recoveryMs = 110,
            lungeSpeed = 82f, knockback = 120f,
            hitboxes = listOf(HitBox(24f, 28f)),
            cancels = defaultCancels,
            next = mapOf(
                PlayerCombatInput.PUNCH_TAP to "p2",
                PlayerCombatInput.KICK to "pk_gut",
                PlayerCombatInput.PUSH to "push_shove"
            )
        ),
        ComboNode(
            moveId = "p2",
            displayName = "Cross Straight",
            damageMult = 1.12f,
            staminaCost = GameBalance.STAMINA_COST_PUNCH,
            windupMs = 68, strikeMs = 120, recoveryMs = 118,
            lungeSpeed = 95f, knockback = 135f,
            hitboxes = listOf(HitBox(26f, 30f)),
            cancels = defaultCancels,
            next = mapOf(
                PlayerCombatInput.PUNCH_TAP to "p3_haymaker",
                PlayerCombatInput.KICK to "ppk_launcher",
                PlayerCombatInput.PUSH to "push_shove"
            )
        ),
        ComboNode(
            moveId = "p3_haymaker",
            displayName = "Haymaker Finisher",
            damageMult = 1.50f,
            staminaCost = GameBalance.STAMINA_COST_PUNCH + 2f,
            windupMs = 95, strikeMs = 140, recoveryMs = 175,
            lungeSpeed = 132f, knockback = 230f,
            hitboxes = listOf(HitBox(28f, 36f)),
            effects = setOf(MoveEffect.KNOCKDOWN, MoveEffect.STAGGER),
            hitSfxId = "punch_heavy",
            colorHex = 0xFFFFB74D,
            next = mapOf(
                PlayerCombatInput.KICK to "ppk_launcher" // PPP -> K launcher bridge
            )
        ),
        ComboNode(
            moveId = "ppk_launcher",
            displayName = "One-Two Launcher",
            isKick = true,
            damageMult = 1.25f,
            staminaCost = GameBalance.STAMINA_COST_KICK,
            windupMs = 88, strikeMs = 135, recoveryMs = 155,
            lungeSpeed = 112f, knockback = 110f,
            hitboxes = listOf(HitBox(26f, 34f)),
            effects = setOf(MoveEffect.LAUNCHER, MoveEffect.STAGGER),
            hitSfxId = "kick_launch",
            colorHex = 0xFF7BE3FF,
            next = mapOf(
                PlayerCombatInput.PUNCH_TAP to "air_p1"
            )
        ),
        ComboNode(
            moveId = "air_p1",
            displayName = "Air Juggle Hook",
            damageMult = 0.95f,
            staminaCost = GameBalance.STAMINA_COST_PUNCH,
            windupMs = 55, strikeMs = 100, recoveryMs = 95,
            lungeSpeed = 90f, knockback = 70f,
            hitboxes = listOf(HitBox(24f, 32f)),
            effects = setOf(MoveEffect.LAUNCHER),
            hitSfxId = "punch_hit",
            colorHex = 0xFFFFE082,
            next = mapOf(
                PlayerCombatInput.PUNCH_TAP to "air_p2"
            )
        ),
        ComboNode(
            moveId = "air_p2",
            displayName = "Air Spike Slam",
            damageMult = 1.40f,
            staminaCost = GameBalance.STAMINA_COST_PUNCH,
            windupMs = 68, strikeMs = 120, recoveryMs = 150,
            lungeSpeed = 105f, knockback = 210f,
            hitboxes = listOf(HitBox(26f, 35f)),
            effects = setOf(MoveEffect.KNOCKDOWN),
            hitSfxId = "punch_heavy",
            colorHex = 0xFFFF7043
        ),
        ComboNode(
            moveId = "pk_gut",
            displayName = "Gut Check",
            isKick = true,
            damageMult = 1.18f,
            staminaCost = GameBalance.STAMINA_COST_KICK,
            windupMs = 80, strikeMs = 120, recoveryMs = 130,
            lungeSpeed = 95f, knockback = 145f,
            hitboxes = listOf(HitBox(25f, 31f)),
            effects = setOf(MoveEffect.STAGGER),
            hitSfxId = "kick_hit",
            colorHex = 0xFF5CE6A0,
            next = mapOf(
                PlayerCombatInput.PUNCH_TAP to "p3_haymaker",
                PlayerCombatInput.KICK to "kk_roundhouse"
            )
        ),

        // ── Core Kick Chains ───────────────────────────────────────────────────
        ComboNode(
            moveId = "k1_sweep",
            displayName = "Low Sweep",
            isKick = true,
            damageMult = 1.05f,
            staminaCost = GameBalance.STAMINA_COST_KICK,
            windupMs = 85, strikeMs = 120, recoveryMs = 125,
            lungeSpeed = 92f, knockback = 130f,
            hitboxes = listOf(HitBox(26f, 32f)),
            effects = setOf(MoveEffect.STAGGER),
            hitSfxId = "kick_hit",
            colorHex = 0xFF5CE6A0,
            next = mapOf(
                PlayerCombatInput.KICK to "kk_roundhouse",
                PlayerCombatInput.PUNCH_TAP to "kp_hook"
            )
        ),
        ComboNode(
            moveId = "kk_roundhouse",
            displayName = "High Roundhouse",
            isKick = true,
            damageMult = 1.42f,
            staminaCost = GameBalance.STAMINA_COST_KICK,
            windupMs = 100, strikeMs = 135, recoveryMs = 170,
            lungeSpeed = 120f, knockback = 240f,
            hitboxes = listOf(HitBox(28f, 36f)),
            effects = setOf(MoveEffect.KNOCKDOWN),
            hitSfxId = "kick_launch",
            colorHex = 0xFF26C6DA
        ),
        ComboNode(
            moveId = "kp_hook",
            displayName = "Step-In Hook",
            damageMult = 1.15f,
            staminaCost = GameBalance.STAMINA_COST_PUNCH,
            windupMs = 68, strikeMs = 115, recoveryMs = 115,
            lungeSpeed = 96f, knockback = 130f,
            hitboxes = listOf(HitBox(25f, 30f)),
            next = mapOf(
                PlayerCombatInput.PUNCH_TAP to "kpp_driver"
            )
        ),
        ComboNode(
            moveId = "kpp_driver",
            displayName = "Kick String Driver",
            damageMult = 1.48f,
            staminaCost = GameBalance.STAMINA_COST_PUNCH + 2f,
            windupMs = 88, strikeMs = 135, recoveryMs = 160,
            lungeSpeed = 125f, knockback = 220f,
            hitboxes = listOf(HitBox(28f, 35f)),
            effects = setOf(MoveEffect.KNOCKDOWN, MoveEffect.STAGGER),
            hitSfxId = "punch_heavy",
            colorHex = 0xFFFFB74D
        ),

        // ── Charged, Counter, Riposte & Push Moves ─────────────────────────────
        ComboNode(
            moveId = "p_charged",
            displayName = "Charged Haymaker",
            damageMult = 2.05f,
            staminaCost = GameBalance.STAMINA_COST_CHARGED,
            windupMs = 260, strikeMs = 165, recoveryMs = 220, // hold 280ms+ already built anticipation
            lungeSpeed = 152f, knockback = 285f,
            hitboxes = listOf(HitBox(30f, 40f)),
            effects = setOf(MoveEffect.GUARD_BREAK, MoveEffect.STAGGER, MoveEffect.KNOCKDOWN, MoveEffect.ARMOR),
            hitSfxId = "punch_charged",
            colorHex = 0xFFFF5252
        ),
        ComboNode(
            moveId = "guard_counter",
            displayName = "Counter Shot",
            damageMult = 1.32f,
            staminaCost = GameBalance.STAMINA_COST_PUNCH + 2f,
            windupMs = 45, strikeMs = 115, recoveryMs = 110,
            lungeSpeed = 110f, knockback = 160f,
            hitboxes = listOf(HitBox(28f, 32f)),
            effects = setOf(MoveEffect.ARMOR, MoveEffect.STAGGER),
            hitSfxId = "punch_heavy",
            colorHex = 0xFF7BE3FF,
            next = mapOf(
                PlayerCombatInput.PUNCH_TAP to "p2",
                PlayerCombatInput.KICK to "pk_gut"
            )
        ),
        ComboNode(
            moveId = "riposte_punch",
            displayName = "Parry Riposte!",
            damageMult = GameBalance.RIPOSTE_PUNCH_MULT,
            staminaCost = 0f,
            windupMs = 42, strikeMs = 140, recoveryMs = 125,
            lungeSpeed = 145f, knockback = 215f,
            hitboxes = listOf(HitBox(30f, 38f)),
            effects = setOf(MoveEffect.GUARD_BREAK, MoveEffect.STAGGER, MoveEffect.RIPOSTE_ENABLED),
            hitSfxId = "punch_charged",
            colorHex = 0xFFFFD54F,
            next = mapOf(
                PlayerCombatInput.PUNCH_TAP to "p3_haymaker",
                PlayerCombatInput.KICK to "ppk_launcher"
            )
        ),
        ComboNode(
            moveId = "riposte_kick",
            displayName = "Shin-Stomp Riposte!",
            isKick = true,
            damageMult = 1.55f,
            staminaCost = 0f,
            windupMs = 48, strikeMs = 135, recoveryMs = 120,
            lungeSpeed = 125f, knockback = 130f,
            hitboxes = listOf(HitBox(28f, 36f)),
            effects = setOf(MoveEffect.STAGGER, MoveEffect.GUARD_BREAK, MoveEffect.RIPOSTE_ENABLED),
            hitSfxId = "kick_launch",
            colorHex = 0xFFFFD54F,
            next = mapOf(
                PlayerCombatInput.PUNCH_TAP to "p2"
            )
        ),
        ComboNode(
            moveId = "push_shove",
            displayName = "Power Shove",
            isPush = true,
            damageMult = 0.55f,
            staminaCost = GameBalance.STAMINA_COST_PUSH,
            windupMs = 60, strikeMs = 125, recoveryMs = 130,
            lungeSpeed = 75f, knockback = GameBalance.PUSH_KNOCKBACK_FORCE,
            hitboxes = listOf(HitBox(26f, 36f)),
            effects = setOf(MoveEffect.WALL_SPLAT, MoveEffect.STAGGER),
            sfxId = "push_shove",
            hitSfxId = "push_shove",
            colorHex = 0xFFE2E8F0,
            next = mapOf(
                PlayerCombatInput.KICK to "push_k_trip",
                PlayerCombatInput.PUNCH_TAP to "push_p_bully"
            )
        ),
        ComboNode(
            moveId = "push_k_trip",
            displayName = "Slide Trip",
            isKick = true,
            damageMult = 1.15f,
            staminaCost = GameBalance.STAMINA_COST_KICK,
            windupMs = 72, strikeMs = 125, recoveryMs = 135,
            lungeSpeed = 148f, knockback = 165f,
            hitboxes = listOf(HitBox(30f, 34f)),
            effects = setOf(MoveEffect.KNOCKDOWN),
            hitSfxId = "kick_hit",
            colorHex = 0xFF5CE6A0
        ),
        ComboNode(
            moveId = "push_p_bully",
            displayName = "Bully Backhand",
            damageMult = 1.10f,
            staminaCost = GameBalance.STAMINA_COST_PUNCH,
            windupMs = 68, strikeMs = 115, recoveryMs = 115,
            lungeSpeed = 126f, knockback = 120f,
            hitboxes = listOf(HitBox(28f, 32f)),
            effects = setOf(MoveEffect.STAGGER),
            next = mapOf(
                PlayerCombatInput.KICK to "push_pk_chain"
            )
        ),
        ComboNode(
            moveId = "push_pk_chain",
            displayName = "Bully Chain Boot",
            isKick = true,
            damageMult = 1.52f,
            staminaCost = GameBalance.STAMINA_COST_KICK,
            windupMs = 82, strikeMs = 135, recoveryMs = 160,
            lungeSpeed = 138f, knockback = 250f,
            hitboxes = listOf(HitBox(30f, 36f)),
            effects = setOf(MoveEffect.KNOCKDOWN, MoveEffect.WALL_SPLAT),
            hitSfxId = "kick_launch",
            colorHex = 0xFFFFB74D
        ),

        // ── Weapon Variant: IRON PIPE / CLUB (longer reach, heavy swing, slower) ──
        ComboNode(
            moveId = "pipe_p1",
            displayName = "Pipe Swing",
            damageMult = 1.18f,
            staminaCost = GameBalance.STAMINA_COST_PUNCH + 2f,
            windupMs = 95, strikeMs = 135, recoveryMs = 140,
            lungeSpeed = 86f, knockback = 155f,
            hitboxes = listOf(HitBox(34f, 36f)),
            weaponTag = WeaponStyle.PIPE,
            colorHex = 0xFFCBD5E1,
            next = mapOf(
                PlayerCombatInput.PUNCH_TAP to "pipe_p2",
                PlayerCombatInput.KICK to "pk_gut",
                PlayerCombatInput.PUSH to "push_shove"
            )
        ),
        ComboNode(
            moveId = "pipe_p2",
            displayName = "Pipe Backswing",
            damageMult = 1.32f,
            staminaCost = GameBalance.STAMINA_COST_PUNCH + 2f,
            windupMs = 100, strikeMs = 140, recoveryMs = 145,
            lungeSpeed = 98f, knockback = 175f,
            hitboxes = listOf(HitBox(36f, 38f)),
            effects = setOf(MoveEffect.STAGGER),
            weaponTag = WeaponStyle.PIPE,
            colorHex = 0xFFCBD5E1,
            next = mapOf(
                PlayerCombatInput.PUNCH_TAP to "p3_haymaker",
                PlayerCombatInput.KICK to "pipe_runner"
            )
        ),
        ComboNode(
            moveId = "pipe_runner",
            displayName = "Pipe Runner",
            isKick = true,
            damageMult = 1.62f,
            staminaCost = GameBalance.STAMINA_COST_KICK + 2f,
            windupMs = 105, strikeMs = 155, recoveryMs = 175,
            lungeSpeed = 150f, knockback = 240f,
            hitboxes = listOf(HitBox(36f, 40f)),
            effects = setOf(MoveEffect.LAUNCHER, MoveEffect.GUARD_BREAK),
            hitSfxId = "punch_charged",
            weaponTag = WeaponStyle.PIPE,
            colorHex = 0xFF93C5FD
        ),

        // ── Weapon Variant: KUKRI (fast, crit-heavy, 4-hit slash string) ──────────
        ComboNode(
            moveId = "kukri_p1",
            displayName = "Kukri Flick",
            damageMult = 0.96f,
            staminaCost = GameBalance.STAMINA_COST_PUNCH,
            windupMs = 48, strikeMs = 95, recoveryMs = 88,
            lungeSpeed = 105f, knockback = 95f,
            hitboxes = listOf(HitBox(28f, 32f)),
            weaponTag = WeaponStyle.KUKRI,
            colorHex = 0xFFC084FC,
            next = mapOf(
                PlayerCombatInput.PUNCH_TAP to "kukri_p2",
                PlayerCombatInput.KICK to "pk_gut"
            )
        ),
        ComboNode(
            moveId = "kukri_p2",
            displayName = "Reverse Rend",
            damageMult = 1.08f,
            staminaCost = GameBalance.STAMINA_COST_PUNCH,
            windupMs = 48, strikeMs = 98, recoveryMs = 92,
            lungeSpeed = 112f, knockback = 105f,
            hitboxes = listOf(HitBox(30f, 33f)),
            weaponTag = WeaponStyle.KUKRI,
            colorHex = 0xFFC084FC,
            next = mapOf(
                PlayerCombatInput.PUNCH_TAP to "kukri_p3",
                PlayerCombatInput.KICK to "ppk_launcher"
            )
        ),
        ComboNode(
            moveId = "kukri_p3",
            displayName = "Cross Slash",
            damageMult = 1.24f,
            staminaCost = GameBalance.STAMINA_COST_PUNCH,
            windupMs = 56, strikeMs = 108, recoveryMs = 100,
            lungeSpeed = 128f, knockback = 125f,
            hitboxes = listOf(HitBox(31f, 35f)),
            effects = setOf(MoveEffect.STAGGER),
            weaponTag = WeaponStyle.KUKRI,
            colorHex = 0xFFA855F7,
            next = mapOf(
                PlayerCombatInput.PUNCH_TAP to "kukri_p4"
            )
        ),
        ComboNode(
            moveId = "kukri_p4",
            displayName = "Crimson Fang 4th Slash",
            damageMult = 1.65f,
            staminaCost = GameBalance.STAMINA_COST_PUNCH + 2f,
            windupMs = 68, strikeMs = 130, recoveryMs = 155,
            lungeSpeed = 158f, knockback = 235f,
            hitboxes = listOf(HitBox(34f, 40f)),
            effects = setOf(MoveEffect.KNOCKDOWN, MoveEffect.STAGGER),
            hitSfxId = "punch_heavy",
            weaponTag = WeaponStyle.KUKRI,
            colorHex = 0xFFE879F9
        )
    ).associateBy { it.moveId }

    /** Resolves the next ComboNode from a player input, weapon style, current node, and guard/riposte context. */
    fun resolveNode(
        input: PlayerCombatInput,
        currentMoveId: String?,
        weaponStyle: WeaponStyle,
        isGuardHeld: Boolean,
        riposteActive: Boolean
    ): ComboNode? {
        if (input == PlayerCombatInput.PUNCH_CHARGED) return nodes["p_charged"]
        if (riposteActive && currentMoveId == null) {
            if (input == PlayerCombatInput.PUNCH_TAP) return nodes["riposte_punch"]
            if (input == PlayerCombatInput.KICK) return nodes["riposte_kick"]
        }
        if (isGuardHeld && input == PlayerCombatInput.PUNCH_TAP && currentMoveId == null) {
            return nodes["guard_counter"]
        }
        val cur = currentMoveId?.let { nodes[it] }
        if (cur != null) {
            val nextId = cur.next[input]
            if (nextId != null) return nodes[nextId]
        }
        return when (input) {
            PlayerCombatInput.PUNCH_TAP -> when (weaponStyle) {
                WeaponStyle.FISTS -> nodes["p1"]
                WeaponStyle.PIPE -> nodes["pipe_p1"]
                WeaponStyle.KUKRI -> nodes["kukri_p1"]
            }
            PlayerCombatInput.KICK -> nodes["k1_sweep"]
            PlayerCombatInput.PUSH -> nodes["push_shove"]
            else -> null
        }
    }

    /** Applies read-only SkillTree modifiers to a ComboNode's damage multiplier. */
    fun effectiveDamageMult(node: ComboNode, mods: SkillComboModifiers): Float {
        return if (!node.isKick && !node.isPush) {
            node.damageMult * mods.punchDamageMult
        } else {
            node.damageMult
        }
    }
}
