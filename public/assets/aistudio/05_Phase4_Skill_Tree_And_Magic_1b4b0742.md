# PROMPT 5 OF 8 — PHASE 4: SKILL TREE AND MAGIC UNLOCK (ARC 2 GATE)
# Paste after Phase 3 is applied and committed. Produce code this time.

## Goal

A per-character skill tree system, skill points earned from combat and from
Return by Death (knowledge = XP), a SKILLS menu tab rendered as a Canvas node
graph, and the skill-driven configuration of the Action Ring's MAGIC button —
which stays LOCKED for Subaru until the Arc 2 "Spirit Contract" capstone
(canonical: Subaru cannot cast magic in Arc 1).

## Files

- CREATE data/SkillTree.kt — SkillNode model + full tree definitions
- MODIFY engine/GameEngine.kt — skill point awarding, node purchase,
  effect application, persistence
- MODIFY ui/RpgMenus.kt — new SKILLS tab (Canvas node graph)
- MODIFY ui/ActionRingOverlay.kt — consume MagicButtonProvider (real impl)
- MODIFY data/SaveEntities.kt — persist skillPoints + unlockedSkills
- MODIFY model/GameModels.kt — SkillState on PlayerRuntime / global state
- MODIFY engine/GameBalance.kt — SKILL TREE section
- MODIFY engine/ComboTable.kt — tree-modified windows/costs via modifiers

## Spec A — Data model (data/SkillTree.kt)

```
enum class SkillBranchId { SUBARU_GRIT, EMILIA_SPIRIT, REM_DEMON, RAM_WIND,
                           BEATRICE_YIN }
data class SkillNode(
    id: String, branch: SkillBranchId, tier: Int, costSp: Int,
    requires: List<String>, arc: Int,  // arc 1 = available now, arc 2 = gated
    title: String, loreText: String,
    effect: SkillEffect  // sealed class: StatBuff, ComboMod, UnlockSpell,
                         // UnlockButton, PassiveFlag
)
```

Trees (3–5 nodes per branch per tier, 3 tiers; every node gets lore text):

SUBARU — "Returner's Grit" (Arc 1, combat/survival):
- T1: Second Wind (maxStamina +25%), Bruiser (punch dmg +15%), Light Feet
  (dodge stamina −20%)
- T2: Flow State (combo windows +25%), Leg Sweeper (kick knockbackY +,
  launcher stronger), Iron Hide (guard meter +30%)
- T3: Spirit Sensing (enemy aggro visualization: offscreen threat arrows +
  telegraph glows), Modern Knowledge (shops show a "good deal" tag — hook for
  Phase 5), Adrenal Surge (below 30% HP: stamina regen ×2)
- CAPSTONE (arc = 2, LORE GATE): "Spirit Contract" — unlocks the MAGIC button
  (UnlockButton) + spell Shamak (UnlockSpell). Description cites canon: Subaru
  gains negligible mana via a spirit contract, yin magic only. This node stays
  visibly locked in Arc 1 with lore text; it becomes purchasable when the
  story arc flag advances to 2.

EMILIA — "Spirit Arts": Icicle Barrage multi-shot tiers (T1/T2/T3), Puck fire
ward passive, mana-efficiency (special cost −15%).
REM — "Demon's Resilience": oni-bloodline regen passive, Huma Surge range
tier, water healing (special heals 25% HP, cost +10).
RAM — "Wind Prodigy": El Fura cyclone tiers; TOP TIER gated behind a story
flag storyFlag_horn_restored (Ram's wind is weak without her horn — show the
node locked with that lore note).
BEATRICE — "Yin Mana": Shamac duration tier, Minya damage tier, "Library
Access" passive (mana regen +).

## Spec B — Skill points (lore-true economy)

- Sources: every 5 enemy kills = +1 SP; boss clear = +5 SP; FIRST death per
  EnemyArchetype per loop = +2 SP (Return by Death knowledge — consume the
  pendingSkillPoints hook from Phase 2; the Bestiary unlock and SP share the
  same trigger); each completed story milestone = +3.
- SP is per-character (characters level what you play; kills credit the active
  character). Display: current SP on the SKILLS tab header.
- Persistence: skillPoints + unlockedSkills: Set<String> must survive Return
  by Death resets (memories persist — store in PersistentMemory/DataStore) AND
  be saved in the save-slot JSON (nullable decode, old saves load clean).

## Spec C — SKILLS tab UI (RpgMenus.kt)

- New "SKILLS" tab in the command rail; shows the ACTIVE character's tree
  (switch character via the existing character switcher).
- Canvas-drawn pixel node graph: nodes as circles (matching the ring's
  circular visual language) connected by lines to their prerequisites; tiers
  left→right; states: unlocked (filled, accent color), purchasable (pulsing
  outline), locked (dimmed, lock glyph), arc-gated (dimmed + "ARC 2" label).
- Tap node → detail panel: title, lore text, cost, effect summary, SPEND
  button (disabled when unaffordable, requirement unmet, or arc-gated).
- Redraw efficiently; cache paths; no allocation per frame.

## Spec D — Magic button wiring (ActionRingOverlay.kt)

- Implement MagicButtonProvider for real: unlocked = SUBARU owns the "Spirit
  Contract" node (or the active companion has any spell); spellLabel = the
  spell bound in the new Spell Loadout section of the SKILLS tab.
- Spell Loadout: lists the character's unlocked spells (Subaru: Shamak after
  the capstone; companions: their specials as bindable spells); tapping a
  spell binds it to the ring's MAGIC button; the binding persists in
  PersistentMemory + save JSON.
- Casting: MAGIC tap consumes MP (Subaru's tiny mana pool makes Shamak cheap
  but weak — lore), shows the spell's effect via the existing special-attack
  effect path; if MP is insufficient, dull thud + red flash like stamina.
- Arc 1 Subaru with no contract: MAGIC remains locked exactly as Phase 1.

## Spec E — Combo modifier integration

- ComboMod effects feed into the combo engine as read-only modifiers
  (windowMultiplier, staminaMultiplier, damageMultiplier per move tag) — no
  duplication of ComboTable entries.

## What NOT to do

- Do not unlock magic for Subaru in Arc 1. The capstone node must remain
  visibly arc-gated with canon lore text.
- Do not tie skill effects to save-slot JSON alone (they must survive RbD).
- Do not redesign the ring geometry from Phase 1.

## Output

PLAN first, then complete files, then PHASE REPORT with acceptance tests:
kill 5 thugs → +1 SP; die to Elsa → dossier + 2 SP survive the rewind; spend
SP on Flow State → combo windows visibly longer; Subaru's MAGIC stays locked;
Ram's top wind node is horn-gated; the graph draws all branches with correct
line connections; an old save loads with zero SP and no crash.
