# PROMPT 4 OF 8 — PHASE 3: WEAPONS AND EQUIPMENT
# Paste after Phase 2 is applied and committed. Produce code this time.

## Goal

A real equipment system: three equip slots, canon-flavored gear with stat
bonuses, derived-stats combat integration (including the Phase 1 combo engine
and Phase 2 enemies), and an EQUIP menu tab with stat-delta previews.

## Files

- CREATE model/Equipment.kt — EquipSlot, EquipmentDef, equipment catalog
- MODIFY model/GameModels.kt — PlayerRuntime: equipped: Map<EquipSlot, String>,
  derived attack/defense helpers (replace the hardcoded wooden_club bonus in
  CombatController with the equipped weapon)
- MODIFY engine/GameEngine.kt — equipItem/unequipItem, inventory integration
  with ItemCategory.WEAPON, drops from Phase 2 enemies
- MODIFY ui/RpgMenus.kt — new EQUIP tab in the command rail
- MODIFY data/SaveEntities.kt — persist equipped map (backward-compatible JSON)
- MODIFY engine/GameBalance.kt — EQUIPMENT section
- MODIFY engine/ComboTable.kt — weapon-specific combo variants (see Spec C)

## Spec A — Data model (model/Equipment.kt)

```
enum class EquipSlot { WEAPON, ARMOR, ACCESSORY }
data class EquipmentDef(
    id, name, slot: EquipSlot, atkBonus, defBonus: Int,
    critChancePct: Int, mpBonus: Int, priceCopper: Int,
    iconKey: String,   // existing drawable/prop constant; procedural fallback
    loreText: String
)
```

Catalog (9 items, all prices/lore in GameBalance or NarrativeDatabase strings):
- fists_placeholder (unarmed default, WEAPON, atk 0) — "Your own two hands."
- wooden_club (WEAPON, atk +2) — Subaru's starting improvisation, lore text.
- iron_pipe (WEAPON, atk +4, crit 10%) — BACK_ALLEY pickup; "A cold length of
  the capital's forgotten plumbing. Subaru feels at home."
- thief_kukri (WEAPON, atk +7, crit 15%) — rare drop from the Elsa fight;
  "A kukri that has seen far too much. Do not ask whose."
- worn_leather_jacket (ARMOR, def +3) — Old Man Rom's stall.
- innkeeper_apron (ARMOR, def +2, stamina regen +10% flavor flag) — inn reward.
- cellphone_talisman (ACCESSORY, def +1) — Subaru's keepsake; "Glowing screen,
  full battery, no signal across worlds."
- appa_charm (ACCESSORY, def +1, price discount flag 5%) — Kadomon friendship
  reward.
- library_flower (ACCESSORY, mpBonus +20) — Beatrice's grudging gift.
- dragon_sword_replica (WEAPON, atk +9) — Reinhard's tongue-in-cheek souvenir
  from the plaza event; lore notes the real Dragon Sword chooses its master.

Mages rule: for EMILIA/RAM/BEATRICE/REM the WEAPON atkBonus instead converts
to MP/spell power via mpBonus mapping — equipment helps whoever wields it.

## Spec B — Combat integration

- Player damage calc: base + weapon atkBonus; critChancePct → ×1.8 crit hits
  (bigger spark + SFX hook id).
- defense: incoming damage reduced by flat defBonus (min 1), stacking AFTER
  guard reduction math from Phase 1.
- Replace Subaru's hardcoded wooden_club bonus with the equipped WEAPON lookup.
- Enemy drops (Phase 2 brains already exist): thugs drop copper + rare iron_pipe
  on loop ≥ 2; Elsa drops thief_kukri once per save file; Wolgarm alpha drops
  wolgarm_fang (trade item used in Phase 5).

## Spec C — Weapon combo variants (ComboTable.kt)

- EQUIPPING a weapon swaps combo variants via a `weaponType` tag on ComboNodes:
  fists (default), pipe (P,P becomes pipe swings: +range, +dmg, −speed; new
  P,P,K "Pipe Runner"), kukri (fast, crit-heavy, P,P,P adds a 4th slash).
- Unequip → fists. The Action Ring buttons never change — only the moves do.

## Spec D — EQUIP tab (RpgMenus.kt)

- New "EQUIP" tab in the command rail next to SHOP.
- Layout: three slot cards (WEAPON / ARMOR / ACCESSORY) with current item name
  and icon; below, the owned equipment list (from inventory, ItemCategory
  WEAPON/ARMOR/ACCESSORY); tap item → shows stat delta preview vs equipped
  (+ATK green / −DEF red arrows, crit, MP) + lore text; equip/unequip buttons.
- Procedural pixel icons per iconKey; fall back to a drawn generic glyph.
- Sound hooks: equip/unequip SFX ids (wired in Phase 8).

## Spec E — Persistence

- SaveEntities JSON: add "equipped": {"WEAPON":"iron_pipe",...} at the end;
  decode with null-safety so old saves load clean (defaults: wooden_club for
  Subaru, fists for others).
- Room schema unchanged.

## Output

PLAN first, then complete files, then PHASE REPORT with acceptance tests:
equip iron_pipe → P,P visibly longer-ranged and slower; unequip → fists;
crits fire with spark; defense reduces Elsa's kukri damage while guarding
without breaking the guard math; old save file loads and Subaru has his club;
EQUIP tab shows deltas for all 9 items.
