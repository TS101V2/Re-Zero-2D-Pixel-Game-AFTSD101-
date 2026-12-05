# PROMPT 2 OF 8 — PHASE 1: CIRCULAR ACTION RING + COMBAT OVERHAUL
# Paste after 01 in the same chat, once 01 is confirmed. Produce code this time.

## Goal

Rework combat input and the player's move set into a deep, skill-based action
system: a circular button cluster (all buttons circular, different sizes, PUNCH
biggest and centered, the others surrounding it), a 16+ combo system with
parry/guard/push mechanics, cancellations, juggles, combo HUD, and strong game
feel (hit-stop, screen shake, haptics). The MAGIC button exists but is LOCKED
in Arc 1 — it unlocks and gets configured through the skill tree in Phase 5.

## Files

- MODIFY model/GameEnums.kt — add enums below
- MODIFY engine/CombatController.kt — rework to data-driven combo engine
- CREATE engine/ComboTable.kt — data-driven combo graph (16+ chains)
- CREATE ui/ActionRingOverlay.kt — the circular button cluster
- MODIFY ui/GameScreen.kt — host the ActionRingOverlay, combo counter HUD
- MODIFY ui/WorldCanvasView.kt — pass raw multi-touch events through to the ring
  (the ring is a separate overlay; WorldCanvasView keeps movement/dpad/interact)
- MODIFY model/GameModels.kt — HUD state fields, stamina fields on PlayerRuntime
- CREATE engine/GameBalance.kt — Phase 1 sections (stamina, windows, damage)

## Spec A — Circular Action Ring (ui/ActionRingOverlay.kt)

Geometry (all tunable constants in GameBalance under "ACTION RING"):
- Anchored bottom-right, above any existing buttons, never overlapping the
  movement controls; mirrors for left-handed mode via a settings flag.
- Unit u = 84dp scaled by min(1f, screenWidth/720f).
- PUNCH: circular button at the CENTER, diameter 1.00u — the biggest button.
- Satellites around it, all circular, each at 90° from its neighbors, centers
  1.55u from the ring center: KICK at east, GUARD at north, PUSH at west,
  MAGIC at south. Diameters: KICK 0.78u, GUARD 0.78u, PUSH 0.62u, MAGIC 0.62u.
  (Different sizes, punch visibly dominant.)
- Hit radius = 1.15 × visual radius per button (finger forgiveness); a touch
  that overlaps two buttons resolves to the closer one.
- Drawn procedurally in pixel style: filled circle, 2px rim, inner icon glyph
  (fist / boot / shield / palm / star) drawn with Paint — no new bitmap assets.
- States per button: idle, pressed (scale 0.92 + rim flash), disabled/locked,
  cooldown sweep (arc overlay), stamina-feedback (flash red when too tired).
- PUNCH draws a thin stamina arc around its rim; GUARD draws a guard-meter arc.

Touch semantics (multi-pointer, pointer IDs tracked):
- PUNCH: press-and-hold ≥ 280ms = charged haymaker (release to swing); release
  < 280ms = normal punch. Charging shows a growing inner ring.
- GUARD: tap (< 200ms) = PARRY attempt (opens a parry window); hold ≥ 200ms =
  guard stance held while the finger stays down.
- KICK: tap = kick. PUSH: tap = shove. MAGIC: tap = cast bound spell.
- Simultaneous input allowed: e.g. GUARD held + PUNCH tap = guard-counter jab
  with attack priority; KICK during attack recovery = combo cancel (Spec C).
- MAGIC while locked: shake animation + toast "Unlocks in Arc 2 — Spirit
  Contract" + locked (padlock) rendering, desaturated.
- Expose a `MagicButtonProvider` interface (unlocked: Boolean, spellLabel:
  String, onTap: () -> Unit) implemented later by Phase 5; default provider
  returns locked. Do NOT delete the existing companion special-attack handling.

## Spec B — New enums and stats (GameEnums.kt, GameModels.kt)

- AnimState: add KICK, GUARD, PUSH.
- CombatActionState: add KICK_WINDUP, KICK_STRIKE, KICK_RECOVERY,
  PARRY_WINDOW, GUARD_HOLD, GUARD_BREAK, PUSH_SHOVE, GRABBED.
- New enum PlayerCombatInput { PUNCH_TAP, PUNCH_CHARGED, KICK, GUARD_TAP,
  GUARD_HOLD_RELEASE, PUSH, MAGIC }.
- PlayerRuntime: add stamina, maxStamina, guardMeter, isGuardHeld,
  parryWindowUntilMs, lastAttackId, combo fields (comboCount, comboDamage,
  comboTimerUntilMs). Keep ALL existing fields.
- HUD state: add comboCount, comboDamage, comboGrade (enum D/C/B/A/S),
  staminaRatio, guardRatio, magicLocked, magicSpellLabel.

## Spec C — Combo engine (engine/ComboTable.kt + CombatController rework)

Data-driven graph: `ComboNode(moveId, inputs: List<PlayerCombatInput>, damage,
staminaCost, windupMs, strikeMs, recoveryMs, hitboxes: List<HitBox>, effects:
Set<MoveEffect>, cancels: Set<CancelType>, next: Map<PlayerCombatInput,
ComboNodeId>)`. MoveEffect: LAUNCHER, KNOCKDOWN, GUARD_BREAK, STAGGER,
WALL_SPLAT, UNBLOCKABLE, ARMOR, RIPOSTE_ENABLED (riposte window opener).
CancelType: DODGE_CANCEL, GUARD_CANCEL, COMBO_CANCEL.

Minimum table (Subaru, Arc 1 — fists/kicks/shoves; iron pipe in Phase 3
modifies these nodes):
1. P,P,P "Jab-Jab-Haymaker" — 3rd hit knockdown, ×1.5 dmg
2. P,P,K "One-Two-Launcher" — LAUNCHER: small enemies go airborne (knockbackY
   boost + longer hurtTimer), juggleable
3. P,K "Gut Check" — STAGGER
4. K,K "Low-High" — sweep trips, then roundhouse knockdown
5. K,P,P "Kick String"
6. P(hold) "Charged Haymaker" — GUARD_BREAK, big stagger, slow (900ms windup)
7. GUARD tap (timed within parry window vs an incoming hit) = PARRY — freeze
   frame 120ms, spark FX, attacker staggered 1.0s, riposte window 0.9s: next
   PUNCH ×2 dmg, next KICK = shin-stomp guaranteed stagger
8. GUARD hold + PUNCH "Counter Shot" — priority over normal enemy attacks
9. PUSH — knockback 2 tiles, interrupts enemy windup, WALL_SPLAT stun 1.2s if
   the enemy is near a map boundary/prop, shoves enemies into each other
   (collide stagger), PUSH→K "Slide Trip"
10. PUSH,P,K "Bully Chain"
11. PPP then K = launcher into air juggle: P,P air hits (only vs light enemies:
    WOLGARM_PUP and staggered humans; bosses immune)
12. DODGE-cancel: dodge during any windup/recovery cancels remaining frames
    (stamina cost) — the core hit-and-run tech
13. COMBO_CANCEL: each landed hit cancels 30% of the current move's remaining
    recovery, enabling tight strings
14. GUARD hold: 70% damage reduction, drains guardMeter; broken meter =
    GUARD_BREAK stagger 1.5s; grabs and UNBLOCKABLE hits ignore guard
15. Escalation: each landed combo hit adds ×1.08 damage (cap ×1.6); combo
    resets on taking a hit or 1.6s without landing
16. "Parry Elsa's dash slash → she is stunned 1.2s" hook: a `parryable:true`
    flag on incoming enemy attacks (Phase 2 fills the real attacks)

Stamina (GameBalance): PUNCH_TAP 4, KICK 8, PUSH 10, DODGE 12, PARRY 6,
GUARD_HOLD drains 5/s, regen 14/s idle and 6/s while guarding; punch/kick
refuse to fire with a red ring flash + dull thud SFX hook when stamina is
insufficient (action does not come out — stamina is a real constraint).

## Spec D — Game feel (excitement is a requirement)

- Hit-stop: 40ms on normal hits, 80ms on finishers/parries (freeze both
  entities, not the HUD).
- Screen shake: 2px normal hit, 6px charged/launcher, 4px taking damage.
- Spark/dust particles: small procedural particle pool (≤ 40 alive), white
  sparks on parry, dust puffs on knockdowns, no blood.
- Haptics: Vibrator one-shot 10ms on taps, 30ms on landed hits, 60ms on parry
  or guard break. Respect the existing settings toggle if any, else add one.
- Combo counter HUD: top-right, pixel style (match RetroPixelUi), "12 HITS"
  with grade letter and accumulated damage; scales 1.2× for 100ms on each
  increment; slides away when the combo drops.

## What NOT to do

- Do not remove the old punch path — rewire it into the new combo engine.
- Do not touch companion AI, casting, shops, saves, or cutscenes this phase.
- Do not add any bitmap asset dependency; everything is Canvas-drawn.
- Do not let the ring overlap or intercept the movement joystick's events.

## Output

PLAN first (one line per file), then complete files, then the PHASE REPORT
with 8–12 manual acceptance tests, e.g.: ring renders with 5 circular buttons
of different sizes; punch is largest and central; simultaneous guard+punch
works; parry riposte doubles damage; launcher pops a Wolgarm pup; combo HUD
counts to S grade; magic button shows locked toast; stamina starvation blocks
punches with red flash; 60fps during a 3-enemy brawl.
