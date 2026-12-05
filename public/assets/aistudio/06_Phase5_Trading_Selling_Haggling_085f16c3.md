# PROMPT 6 OF 8 — PHASE 5: TRADING — SELLING, HAGGLING, SHOP STOCK
# Paste after Phase 4 is applied and committed. Produce code this time.

## Goal

Complete the economy: selling items, a SELL tab at Rom's Loot Cellar (canon:
Rom is a fence), Kadomon buying wolgarm fangs at a premium, affinity-based
haggling discounts, and shop stock that refreshes with time phase and loop
count (with the canon Felt-apothecary theft hook on loop 1).

## Files

- MODIFY engine/GameEngine.kt — sellItem(), shop stock model, haggle logic
- MODIFY ui/RpgMenus.kt — SELL tab UI at shops, haggle dialogue choice
- MODIFY data/NarrativeDatabase.kt — merchant dialogue lines (haggle success/
  failure, Rom's fence lines, Kadomon fang lines), scripted event hooks
- MODIFY model/GameModels.kt — ShopStock, TradeResult models
- MODIFY engine/GameBalance.kt — TRADING section
- MODIFY engine/AudioEngine.kt — reserve sfx ids coin_buy / coin_sell (wired
  fully in Phase 8; if the synth is trivial, implement now)

## Spec A — Selling

- sellItem(itemId): refunds 50% of priceCopper (GameBalance SELL_REFUND_PCT),
  blocked for QUEST items and equipped gear; confirmation line in the SELL tab
  ("Old Man Rom eyes the kukri… 'Fifty coppers. Final.'").
- SELL tab appears in the shop UI only at LOOT_CELLAR (Rom — anything goes,
  +5% bonus "fence rate") and ROYAL_PLAZA (Kadomon — consumables + mabeast
  parts only).
- Kadomon buys wolgarm_fang (Phase 2 drop) at a premium: 180% of base value —
  his rough gangster side-income, per canon. Fangs in stock → special dialogue.

## Spec B — Haggling

- After Phase 4 affinity data: if affinity ≥ threshold (Kadomon 40, Rom 60, in
  GameBalance), a new dialogue choice appears ("Try to haggle").
- Success roll (affinity + loop knowledge bonus): prices −15% for that shop
  visit; failure costs +5% and a snarky line; Kadomon can be re-attempted once
  per visit, Rom never (fence etiquette). Sell prices benefit symmetrically.
- appa_charm accessory (Phase 3) adds a flat 5% discount flag.

## Spec C — Stock refresh

- ShopStock per shop: base stock + TimePhase additions (apothecary potions at
  DUSK, Kadomon fresh abbles at MORNING, Rom's "hot items" rotate by loop).
- Loop hooks: on loop 1, a scripted event flag drains the Bazaar apothecary's
  stock once (Felt's canon theft — one-time narrative hook via
  NarrativeDatabase event), restoring next morning.
- Modern Knowledge skill (Phase 4) tags undervalued stock with a "good deal"
  marker.

## Spec D — UI

- SHOP tab gains BUY | SELL sub-toggle where allowed; sell list = inventory
  minus quest/equipped, each row: name, qty, refund price; tap → confirm.
- Prices reflect haggle/discount state live; header shows the current rate.
- All trades play sfx ids coin_buy/coin_sell and float a small "+25c" popup.

## What NOT to do

- Do not break existing buyShopItem() behavior — selling is additive.
- Do not allow selling equipped items or story-critical quest items.

## Output

PLAN first, then complete files, then PHASE REPORT with acceptance tests: sell
a potion at Rom's for 50%+5%; Kadomon pays 180% for a fang; haggle succeeds at
high affinity (−15%) and fails at low (+5%); apothecary is drained on loop 1
and restocks next morning; selling an equipped weapon is blocked.
