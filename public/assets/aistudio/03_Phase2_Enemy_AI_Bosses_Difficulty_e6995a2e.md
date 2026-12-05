# PROMPT 3 OF 8 — PHASE 2: ENEMY AI, BOSSES, DIFFICULTY
# Paste after Phase 1 is applied and committed. Produce code this time.

## Goal

Make every enemy genuinely hard and genuinely different: per-archetype brains
with 6–12 moves each, a NEW pattern every fight (seeded), enemies that parry,
guard, punish whiffs, grab turtlers, and catch Subaru when he runs or dodge-
spams, adaptive counters to the player's favorite move, and a lore-accurate
3-phase Elsa boss fight. The game must stay fair: everything is telegraphed,
everything is dodgeable, progression is skill, not stats.

## Files

- CREATE engine/EnemyAI.kt — EnemyBrain framework, IntentPlanner, EnemyMemory,
  per-archetype brains, attack-token system
- MODIFY engine/CombatController.kt — enemy verbs (parry/guard/grab/catch-up)
  integrated with the Phase 1 combo engine
- MODIFY engine/GameEngine.kt — spawn seeding, boss config, bestiary hooks
- MODIFY model/GameEnums.kt — add WOLGARM_ALPHA to EnemyArchetype; add
  EnemyIntent, AttackClass (NORMAL/GUARD_BREAK/UNBLOCKABLE/GRAB), TelegraphLevel
- MODIFY graphics/WorldCanvasView.kt — telegraph rendering (windup flash, red
  flash for unblockables, pounce ground shadows, aggro visualization hook)
- CREATE data/BestiaryRepository.kt — dossier unlock persistence (DataStore or
  a JSON in PersistentMemory, surviving RbD)
- MODIFY engine/GameBalance.kt — ENEMY AI + DIFFICULTY sections

## Spec A — Shared enemy verbs (every archetype can use these)

- ATTACK_CHAIN: 2–4 hit strings with per-hit timing
- PARRY: a timed parry — if the player's attack lands during the enemy's parry
  stance, the player is staggered 0.6s and the enemy ripostes (visual: blue
  spark, distinct from the player's golden parry)
- GUARD: blocks normal player hits (chip damage + pushback); breaks to
  Charged Haymaker, GUARD_BREAK moves, and grabs
- DODGE_BACKDASH: evades player attacks with i-frames; used vs player combos
- PUNISH_WHIFF: if a player attack misses, attack during the recovery frames
- GRAB: unblockable (red flash telegraph), deals heavy damage, escapes by
  mashing PUNCH 5 times within 1.2s or tapping PUSH once in the first 350ms;
  used against players who guard for > 2.5s continuously
- GAP_CLOSER (anti-run): if the player sprints/dodges AWAY from the enemy and
  distance stays > 3 tiles for > 1.0s, the enemy enters pursuit — sprint at
  ×1.6 speed, or, if on cooldown, a lunge attack with a 600ms ground-shadow
  telegraph that crosses the gap. Running away must never be a safe strategy.
- DODGE_READ: if the player's dodge i-frames are active when the enemy's hit
  would land, the enemy delays the hit by 250ms to punish the recovery frames
  (max once per 5s, so it is readable, not unfair)
- RETREAT_FEINT: backs off, then immediately lunges — punishes greedy chases

## Spec B — Unique patterns every fight (seeded variety)

- Each spawned enemy gets a seed = spawnIndex + loopCount + fightId; from the
  seed it draws: a 2-move opener pattern, tactic weights (aggression / defense
  / spacing / pack-play), and preferred gap-closer type. Two fights against
  the same archetype must visibly differ within the first 5 seconds.
- EnemyMemory (adaptive): per enemy, track the player's most-used move since
  spawn; after 4 uses, raise the enemy's parry chance vs that move (base +
  20%, capped per GameBalance) and raise dodge chance vs charged moves.
  Reset on new spawn. This is why spamming one move stops working.
- Attack-token system: at most 2 enemies attack the player simultaneously
  (tokens leased ~1.2s), pack members without tokens circle, flank, or wait —
  pressure without unfair pile-ons.

## Spec C — Telegraph standard (fairness contract)

Every enemy attack shows: windup body flash (white → yellow), a windup SFX cue
(hook ids, wired in Phase 8), and per AttackClass: NORMAL ≥ 380ms windup,
GUARD_BREAK ≥ 550ms, UNBLOCKABLE ≥ 650ms with red flash, GRAB ≥ 700ms with red
flash + "!" marker. Pounce-type leaps draw a ground shadow at the landing
spot for their full windup. No enemy may attack from off-screen. These minimum
windows are constants in GameBalance; do not hardcode.

## Spec D — Archetype brains

ALLEY_THUG (TON/CHIN/KAN variants share one brain, tint per NpcId) — 8 moves:
Haymaker Swing (wide, 700ms), Drunk Flurry (2 random jabs), Bottle Smash
(GUARD_BREAK, once per thug per fight), Dirt Kick (blinds: vignette overlay
2s, dodgeable), Guard stance, Parry stance, Backpedal → Bottle Toss below 30%
HP, Grab & Pummel vs turtlers.

SLUM_BRUTE — 8 moves: slower, higher HP/poise; Overhead Club (UNBLOCKABLE,
jump-back dodgeable), Charging Bull (gap-closer, wall-splats himself if
dodged — punish window), Ground Slap shockwave ring (jump-over not available —
dodge i-frames required), Chain Grab, guard-heavy AI.

WOLGARM_PUP — 6 moves: Bite Chain (2 bites), Pounce (leap + ground shadow),
Circling (moves to the player's side/back arc before attacking), Lunge
gap-closer, Retreat-Feint, Yelp (calls the pack when HP < 50%).
WOLGARM_ALPHA (new archetype, mini-boss, FOREST_PATH) — 9 moves: everything a
pup has, plus Alpha Howl (800ms windup, buffs pack speed +20% 6s, interruptible
by any hit), Debris Toss (projectile), Roar Shockwave (UNBLOCKABLE ring around
the alpha, dodge out), Frenzy Bite Barrage below 40% HP (4-hit string).

ELSA_BOSS — the Bowel Hunter, LOOT_CELLAR boss, 12 moves across 3 phases.
Canon anchors: multiple kukri, extreme speed, sadistic playfulness (taunt
popups: "Let me see your bowels♪", "More… show me more"), immense endurance,
accelerated regeneration, and pain feeding her bloodlust.
- Base: HP 420, high poise (only parry-ripostes and charged hits stagger her),
  i-frame-respecting, immune to juggle/launch.
- Phase 1 (100–66%): Kukri Cross (2 slashes, 500ms), Low Sweep (knockdown,
  dodge), Backstep Kukri Throw (projectile), Giggling Backdash (baits, then
  PUNISH_WHIFF).
- Phase 2 (66–33%): adds Dash-Cross Slash — crosses the screen in 380ms,
  explicitly punishes running/fleeing (anti-kite, lore: her speed);
  Kukri Fan Throw (3 spread projectiles); Feint Slash (windup cancels, delayed
  second hit — punishes dodge-spam); Bowel Hunter Grab (UNBLOCKABLE red flash
  700ms, heavy damage + bleed DoT 3s).
- Phase 3 (< 33%) "Frenzied Dance": 3–4 slash strings, afterimage dash
  (240ms reposition — catch-up), Spinning Crescendo (1.2s multi-hit spin,
  guard-chips hard, must be dodged twice), and BLOODLUST: +8% move/attack
  speed per wound she takes (cap +40%) — the longer the fight drags, the
  scarier she gets.
- Regeneration: heals 3 HP/s after 4s without taking damage (lore). The counter
  is aggression: keep the combo alive, or burst her during phase-transition
  "winded" vulnerability windows (1.5s, gold flash — the skill reward).
- Player parry of her Dash-Cross Slash staggers her 1.2s (Phase 1 hook).
- Phase transitions trigger a roar SFX hook, brief pause, and taunt popup.

## Spec E — Difficulty + death-as-progress (GameBalance + BestiaryRepository)

- Difficulty baseline ("Hard", single global preset, constants in GameBalance):
  enemy HP ×1.7 and damage ×1.35 vs current values; parry/dodge reaction
  chances by archetype; telegraph minimums from Spec C; player stat growth
  capped ≤ +40% (Phase 4 tree).
- Bestiary: the first death to each EnemyArchetype unlocks its dossier (move
  list + telegraph hints, shown in a new BESTIARY section of the menu and as a
  1-line hint banner at encounter start, e.g. "Elsa: red flash = grab — DODGE").
  Dossier persists across RbD resets. This is Return by Death knowledge as
  progression: dying teaches you.
- Hook fields now, consumed by Phase 4: `pendingSkillPoints` (first death per
  archetype per loop = +2, boss clear = +5). Store on the loop-state, not the
  save slot.

## What NOT to do

- Do not make enemies deal damage without a telegraph; no off-screen attacks.
- Do not exceed 2 simultaneous attackers; i-frames must always be honored.
- Do not touch shops, equipment, or skill-tree UI this phase.
- Do not delete the old enemy update code paths until the new brains fully
  replace them; keep companion party members unaffected.

## Output

PLAN first, then complete files, then PHASE REPORT with acceptance tests,
e.g.: two consecutive thug fights open differently; fleeing a Wolgarm gets you
lunge-caught; guarding 3s gets you grabbed; spamming PUNCH makes thugs parry
it; Elsa heals when you play passive; her phase-3 speed visibly rises; the
bestiary dossier appears after dying to her once; the fight is winnable at
base stats using only parry/dodge/combos (playtest it).
