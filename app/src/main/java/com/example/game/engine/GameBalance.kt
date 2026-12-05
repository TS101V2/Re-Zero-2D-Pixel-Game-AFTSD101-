package com.example.game.engine

/**
 * Single source of truth for all gameplay tuning constants across combat, AI, difficulty,
 * equipment, skill trees, trading, saves, and audio. Every number includes its feel target.
 */
object GameBalance {

    // ── ACTION RING (Phase 1) ───────────────────────────────────────────────────────
    /** Base diameter unit (dp) for the central PUNCH button on wide landscape phones. */
    const val RING_BASE_UNIT_DP = 76f
    /** Reference width (dp) below which the action ring scales down cleanly. */
    const val RING_REF_WIDTH_DP = 720f
    /** Central PUNCH visual diameter ratio (dominant, unmistakable primary input). */
    const val RING_PUNCH_RATIO = 1.00f
    /** Satellite KICK & GUARD visual diameter ratio (secondary core verbs). */
    const val RING_SATELLITE_MAJOR_RATIO = 0.78f
    /** Satellite PUSH & MAGIC visual diameter ratio (utility/capstone verbs). */
    const val RING_SATELLITE_MINOR_RATIO = 0.62f
    /** Distance from ring center to each satellite center in units of u (tight thumb reach). */
    const val RING_ORBIT_RADIUS_RATIO = 1.18f
    /** Touch-target forgiveness multiplier around each visual circle. */
    const val RING_HIT_FORGIVENESS = 1.15f
    /** Hold threshold (ms) for turning a PUNCH press into a Charged Haymaker. */
    const val PUNCH_CHARGE_HOLD_MS = 280L
    /** Tap cutoff (ms) for turning a GUARD press into a timed PARRY attempt. */
    const val GUARD_PARRY_TAP_MS = 200L

    // ── STAMINA & GUARD (Phase 1) ───────────────────────────────────────────────────
    /** Default base max stamina for Subaru before skill buffs. */
    const val BASE_MAX_STAMINA = 100f
    /** Light punch stamina cost (snappy jab cadence without infinite mash). */
    const val STAMINA_COST_PUNCH = 4f
    /** Charged haymaker stamina cost (commits significant energy for guard break). */
    const val STAMINA_COST_CHARGED = 14f
    /** Kick stamina cost (heavier leg sweep / launcher commitment). */
    const val STAMINA_COST_KICK = 8f
    /** Push shove stamina cost (crowd-control interrupt tool). */
    const val STAMINA_COST_PUSH = 10f
    /** Dodge roll/dash stamina cost (encourages reactive hit-and-run timing). */
    const val STAMINA_COST_DODGE = 12f
    /** Parry attempt stamina cost (low risk, high reward when timed cleanly). */
    const val STAMINA_COST_PARRY = 6f
    /** Sprint stamina drain per second. */
    const val STAMINA_DRAIN_SPRINT_PER_SEC = 22f
    /** Guard hold stamina drain per second (prevents passive turtling). */
    const val STAMINA_DRAIN_GUARD_PER_SEC = 5f
    /** Idle/walking stamina regeneration per second. */
    const val STAMINA_REGEN_IDLE_PER_SEC = 14f
    /** Guarding stamina regeneration fallback when not draining under hit. */
    const val STAMINA_REGEN_GUARD_PER_SEC = 6f
    /** Default maximum guard stability meter before GUARD_BREAK. */
    const val BASE_MAX_GUARD_METER = 100f
    /** Passive guard meter recovery per second when not guarding. */
    const val GUARD_METER_REGEN_PER_SEC = 18f
    /** Damage multiplier while holding guard (70% damage reduction). */
    const val GUARD_DAMAGE_TAKEN_MULT = 0.30f
    /** Stagger duration (seconds) after guard meter breaks. */
    const val GUARD_BREAK_STAGGER_SEC = 1.50f
    /** Slight recovery cooldown (seconds) triggered after a successful regular guard block. */
    const val GUARD_SUCCESS_COOLDOWN_SEC = 1.15f
    /** Cooldown (seconds) between consuming healing, mana, or food potions. */
    const val POTION_COOLDOWN_SEC = 8.50f
    /** Active parry window duration (seconds) on GUARD tap. */
    const val PARRY_WINDOW_SEC = 0.24f
    /** Enemy stagger duration (seconds) after a standard player parry. */
    const val PARRY_STUN_NORMAL_SEC = 1.00f
    /** Elsa stagger duration (seconds) after parrying her Dash-Cross Slash. */
    const val PARRY_STUN_ELSA_DASH_SEC = 1.20f
    /** Riposte empowerment window (seconds) after landing a parry. */
    const val RIPOSTE_WINDOW_SEC = 0.90f
    /** Riposte punch damage multiplier (doubles punch damage). */
    const val RIPOSTE_PUNCH_MULT = 2.0f

    // ── COMBO & ESCALATION (Phase 1) ────────────────────────────────────────────────
    /** Seconds before an un-extended combo counter drops. */
    const val COMBO_DROP_TIMEOUT_SEC = 1.60f
    /** Window (seconds) after recovery to chain into the next combo node. */
    const val COMBO_LINK_WINDOW_SEC = 0.62f
    /** Recovery fraction shaved off immediately when a strike connects (COMBO_CANCEL). */
    const val COMBO_CANCEL_RECOVERY_CUT = 0.30f
    /** Multiplicative damage bonus per consecutive hit in a combo. */
    const val COMBO_ESCALATION_PER_HIT = 0.08f
    /** Maximum combo escalation multiplier (caps at x1.60). */
    const val COMBO_ESCALATION_CAP = 1.60f
    /** Push shove horizontal distance in world pixels (~2 tiles = 64px). */
    const val PUSH_KNOCKBACK_FORCE = 260f
    /** Wall-splat stun duration (seconds) when shoved into a solid tile/prop. */
    const val WALL_SPLAT_STUN_SEC = 1.20f
    /** Collide stagger duration (seconds) when one shoved enemy hits another. */
    const val COLLIDE_STAGGER_SEC = 0.75f
    /** Critical strike damage multiplier (Phase 3 equipment crits). */
    const val CRIT_DAMAGE_MULT = 1.80f
    /** Maximum duration (seconds) player can stay grabbed before heavy throw hit. */
    const val GRAB_ESCAPE_DURATION_SEC = 1.20f
    /** Early PUSH instant-escape window (seconds) when grabbed. */
    const val GRAB_PUSH_INSTANT_WINDOW_SEC = 0.35f
    /** Number of PUNCH mashes required to break out of an enemy grab. */
    const val GRAB_MASH_REQUIRED = 5

    // ── GAME FEEL (Phase 1) ─────────────────────────────────────────────────────────
    /** Normal hit-stop freeze duration (seconds). */
    const val HITSTOP_NORMAL_SEC = 0.040f
    /** Finisher or launcher hit-stop freeze duration (seconds). */
    const val HITSTOP_FINISHER_SEC = 0.080f
    /** Parry clash freeze frame duration (seconds). */
    const val HITSTOP_PARRY_SEC = 0.120f
    /** Screen shake pixels for normal landed hits. */
    const val SHAKE_NORMAL_PX = 2.2f
    /** Screen shake pixels for taking damage. */
    const val SHAKE_HURT_PX = 4.2f
    /** Screen shake pixels for charged hits, launchers, parries, and guard breaks. */
    const val SHAKE_HEAVY_PX = 6.2f
    /** Maximum live spark/dust/impact particles in the procedural canvas pool. */
    const val MAX_PARTICLES = 40
    /** Haptic pulse (ms) for light button taps. */
    const val HAPTIC_TAP_MS = 10L
    /** Haptic pulse (ms) for landed strikes. */
    const val HAPTIC_HIT_MS = 30L
    /** Haptic pulse (ms) for parry flash or guard break. */
    const val HAPTIC_PARRY_MS = 60L

    // ── ENEMY AI & DIFFICULTY (Phase 2) ─────────────────────────────────────────────
    /** Global Hard baseline HP multiplier relative to legacy spawns. */
    const val DIFFICULTY_HP_MULT = 1.70f
    /** Global Hard baseline damage multiplier relative to legacy spawns. */
    const val DIFFICULTY_DMG_MULT = 1.35f
    /** Maximum simultaneous attackers allowed to lease attack tokens. */
    const val MAX_ATTACK_TOKENS = 2
    /** Attack token lease duration (seconds) so pack members rotate pressure. */
    const val ATTACK_TOKEN_LEASE_SEC = 1.20f
    /** Minimum fair telegraph windup (seconds) for NORMAL attacks. */
    const val TELEGRAPH_MIN_NORMAL_SEC = 0.38f
    /** Minimum fair telegraph windup (seconds) for GUARD_BREAK attacks. */
    const val TELEGRAPH_MIN_GUARD_BREAK_SEC = 0.55f
    /** Minimum fair telegraph windup (seconds) for UNBLOCKABLE attacks (red flash). */
    const val TELEGRAPH_MIN_UNBLOCKABLE_SEC = 0.65f
    /** Minimum fair telegraph windup (seconds) for GRAB attacks (red flash + !). */
    const val TELEGRAPH_MIN_GRAB_SEC = 0.70f
    /** Distance in pixels (~3 tiles) above which anti-kite pursuit timer ticks. */
    const val ANTI_KITE_DISTANCE_PX = 96f
    /** Seconds spent fleeing before an enemy sprints/lunges to catch Subaru. */
    const val ANTI_KITE_TRIGGER_SEC = 1.00f
    /** Pursuit sprint speed multiplier when closing a runaway player gap. */
    const val ANTI_KITE_SPEED_MULT = 1.60f
    /** Continuous player guard duration (seconds) before enemies attempt a GRAB. */
    const val TURTLE_GRAB_THRESHOLD_SEC = 2.50f
    /** Dodge-read delay (seconds) added to punish dodge-spam once per cooldown. */
    const val DODGE_READ_DELAY_SEC = 0.25f
    /** Cooldown (seconds) between enemy dodge-read delays (keeps fights readable). */
    const val DODGE_READ_COOLDOWN_SEC = 5.00f
    /** Uses of a single player move before EnemyMemory adapts parry chance. */
    const val MEMORY_ADAPT_THRESHOLD = 4
    /** Adaptive parry bonus added against a spammed player move (+20%). */
    const val MEMORY_ADAPT_PARRY_BONUS = 0.20f
    /** Maximum enemy parry chance cap so fights remain fair and fluid. */
    const val ENEMY_PARRY_CHANCE_CAP = 0.42f
    /** Player stagger duration (seconds) when an enemy parries an attack. */
    const val ENEMY_PARRY_STAGGER_SEC = 0.60f
    /** Elsa Granhiert canonical base HP (3-phase boss — high difficulty). */
    const val ELSA_BASE_HP = 960
    /** Elsa Granhiert canonical base attack power (Loop 4+). */
    const val ELSA_BASE_ATK = 40
    /** Elsa Granhiert canonical movement speed (Loop 4+). */
    const val ELSA_BASE_SPEED = 112f
    /** Elsa Granhiert magic-warding coat shield charges (Loop 4+). */
    const val ELSA_BASE_SHIELD_CHARGES = 3
    /** Wolgarm Alpha mini-boss HP (Forest Trail pack leader). */
    const val WOLGARM_ALPHA_HP = 520
    /** Wolgarm Alpha mini-boss attack power. */
    const val WOLGARM_ALPHA_ATK = 34
    /** Wolgarm Alpha mini-boss movement speed. */
    const val WOLGARM_ALPHA_SPEED = 108f
    /** Elsa Phase 2 threshold ratio (66% HP). */
    const val ELSA_PHASE2_RATIO = 0.66f
    /** Elsa Phase 3 threshold ratio (33% HP). */
    const val ELSA_PHASE3_RATIO = 0.33f
    /** Seconds without taking damage before Elsa's accelerated regeneration kicks in. */
    const val ELSA_REGEN_DELAY_SEC = 3.2f
    /** Elsa HP regenerated per second when left unpressured. */
    const val ELSA_REGEN_HP_PER_SEC = 5.5f
    /** Elsa bloodlust speed boost per hit taken in Phase 3 (+9% each). */
    const val ELSA_BLOODLUST_PER_WOUND = 0.09f
    /** Elsa bloodlust speed cap (+54% max). */
    const val ELSA_BLOODLUST_CAP = 0.54f
    /** Elsa phase-transition "winded" gold vulnerability window (seconds). */
    const val ELSA_WINDED_WINDOW_SEC = 1.25f

    // ── OPENING ALLEY THUGS (LOOP 1 NEAR-UNBEATABLE CHALLENGE) ─────────────────────
    /** Loop 1 Ton HP — punishing endurance boss-tier brawler unless rescued by Satella. */
    const val ALLEY_THUG_TON_LOOP1_HP = 1250
    /** Loop 1 Chin HP — agile high-HP knife thug. */
    const val ALLEY_THUG_CHIN_LOOP1_HP = 1400
    /** Loop 1 Kan HP — hulking brute anchor of the trio. */
    const val ALLEY_THUG_KAN_LOOP1_HP = 1850
    /** Damage multiplier for Loop 1 alley thugs so reckless brawling drops Subaru fast. */
    const val ALLEY_THUG_LOOP1_DMG_MULT = 1.65f
    /** Secret bonus Copper Coins for solo-defeating all 3 opening thugs without Satella. */
    const val SECRET_ALLEY_SOLO_COINS = 500
    /** Secret bonus Skill Points for solo-defeating all 3 opening thugs without Satella. */
    const val SECRET_ALLEY_SOLO_SP = 5

    // ── FATE-DEFIER FATAL ENCOUNTERS (EXTREME SURVIVAL CHALLENGES) ─────────────────
    /** Loop 1 Darkened Loot Cellar ambush — Nightmare Elsa stats (canonically unavoidable death). */
    const val ELSA_LOOP1_NIGHTMARE_HP = 2650
    const val ELSA_LOOP1_NIGHTMARE_ATK = 58
    const val ELSA_LOOP1_NIGHTMARE_SPEED = 126f
    const val ELSA_LOOP1_SHIELD_CHARGES = 5

    /** Loop 2 Loot Cellar negotiation ambush — Overdriven Elsa stats. */
    const val ELSA_LOOP2_AMBUSH_HP = 2050
    const val ELSA_LOOP2_AMBUSH_ATK = 52
    const val ELSA_LOOP2_AMBUSH_SPEED = 122f
    const val ELSA_LOOP2_SHIELD_CHARGES = 4

    /** Loop 3 Solo Elsa stats (fighting without Reinhard's rescue). */
    const val ELSA_LOOP3_SOLO_HP = 1550
    const val ELSA_LOOP3_SOLO_ATK = 48
    const val ELSA_LOOP3_SOLO_SPEED = 118f
    const val ELSA_LOOP3_SHIELD_CHARGES = 3

    /** Secret reward payouts for defying mandatory-death scenarios. */
    const val SECRET_LOOP1_ELSA_COINS = 900
    const val SECRET_LOOP1_ELSA_SP = 8
    const val SECRET_LOOP2_ELSA_COINS = 650
    const val SECRET_LOOP2_ELSA_SP = 6
    const val SECRET_SOLO_ELSA_COINS = 500
    const val SECRET_SOLO_ELSA_SP = 6
    const val SECRET_ZERO_DEATH_COINS = 1000
    const val SECRET_ZERO_DEATH_SP = 5

    // ── EQUIPMENT & DROPS (Phase 3) ─────────────────────────────────────────────────
    /** Chance for alley thugs to drop an iron_pipe on Loop >= 2. */
    const val DROP_CHANCE_IRON_PIPE = 0.25f
    /** Flat price discount from equipping Kadomon's Appa Charm accessory (5%). */
    const val APPA_CHARM_DISCOUNT = 0.05f
    /** Stamina regen bonus when wearing Martha's Innkeeper Apron (+10%). */
    const val APRON_STAMINA_REGEN_BONUS = 0.10f

    // ── SKILL TREE (Phase 4) ────────────────────────────────────────────────────────
    /** Enemy kills needed to award +1 Skill Point to the active character. */
    const val KILLS_PER_SKILL_POINT = 5
    /** Skill Points awarded on first death to each EnemyArchetype per loop (RbD knowledge). */
    const val SP_FIRST_DEATH_ARCHETYPE = 2
    /** Skill Points awarded for clearing a boss (Elsa or Wolgarm Alpha). */
    const val SP_BOSS_CLEAR = 5
    /** Skill Points awarded for completing a major story milestone/quest. */
    const val SP_STORY_MILESTONE = 3
    /** Maximum stat growth cap from skill tree nodes (+40% — keeps game skill-based). */
    const val STAT_GROWTH_CAP_MULT = 1.40f

    // ── TRADING & HAGGLING (Phase 5) ────────────────────────────────────────────────
    /** Base refund percentage when selling non-quest, unequipped items (50%). */
    const val SELL_REFUND_PCT = 0.50f
    /** Rom's Loot Cellar fence bonus added on top of base sell rate (+5%). */
    const val ROM_FENCE_BONUS_PCT = 0.05f
    /** Kadomon's gangster side-income premium for buying Wolgarm Fangs (180%). */
    const val KADOMON_FANG_PREMIUM_PCT = 1.80f
    /** Minimum affinity needed to attempt haggling with Kadomon. */
    const val HAGGLE_AFFINITY_KADOMON = 40
    /** Minimum affinity needed to attempt haggling with Old Man Rom. */
    const val HAGGLE_AFFINITY_ROM = 60
    /** Buy discount (and sell bonus) on a successful haggle (−15%). */
    const val HAGGLE_SUCCESS_DISCOUNT = 0.15f
    /** Price penalty on a failed haggle (+5%). */
    const val HAGGLE_FAIL_PENALTY = 0.05f

    // ── SAVE BACKUPS (Phase 6) ──────────────────────────────────────────────────────
    /** Current save export/import JSON schema version. */
    const val SAVE_SCHEMA_VERSION = 2
    /** Maximum rotating manual backup snapshots kept per source slot (0–3). */
    const val MAX_BACKUPS_PER_SLOT = 5
    /** Maximum rotating Return-by-Death pre-death autosaves retained. */
    const val MAX_RBD_AUTOSAVES = 5

    // ── AUDIO & GRAPHICS (Phase 7) ──────────────────────────────────────────────────
    /** Maximum concurrent synthesized SFX voices in AudioEngine. */
    const val SFX_MAX_CONCURRENT_VOICES = 6
    /** Music crossfade duration (ms) on map and boss battle transitions. */
    const val MUSIC_CROSSFADE_MS = 800L
    /** Base decoded character sprite height (px) at inSampleSize = 1. */
    const val SPRITE_CHAR_TARGET_H = 180
    /** Base decoded building sprite height (px) at inSampleSize = 1. */
    const val SPRITE_BLDG_TARGET_H = 340
    /** Minimum/maximum camera zoom bounds in WorldCanvasView. */
    const val CAMERA_ZOOM_MIN = 2.0f
    const val CAMERA_ZOOM_MAX = 4.2f
}
