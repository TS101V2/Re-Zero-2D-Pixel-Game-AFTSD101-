# Re:Zero 2D Pixel Game — Prompt Pack for Google AI Studio (Gemini)

This pack drives Gemini through a full combat / AI / content overhaul of your
Re:Zero 2D pixel game in 7 safe, buildable phases. Repo:
`github.com/TS101V2/Re-Zero-2D-Pixel-Game-AFTSD101-` (branch `main`).

Verified against your actual repo: package `app/src/main/java/com/example/game/`
contains `data/`, `engine/`, `graphics/`, `model/`, `ui/` with exactly the files
listed in prompt 01. Gemini will also see them when you attach the code, so the
prompts stay accurate even if you have moved things since.

## The files, in paste order

| File | What it does |
|---|---|
| `01_Master_Context_And_Global_Rules.md` | Paste FIRST and keep at the top of the chat. Sets verified project state, hard engineering rules, lore constraints, output contract. |
| `02_Phase1_Action_Ring_And_Combat_Overhaul.md` | Circular button cluster (PUNCH biggest, KICK/GUARD/PUSH/MAGIC around it), 16+ combos, parry, guard, push, game feel (hit-stop, shake, haptics), combo HUD. MAGIC button locked until Arc 2. |
| `03_Phase2_Enemy_AI_Bosses_Difficulty.md` | Hard adaptive enemies: unique patterns per fight, anti-kite catch-up, enemy parry/guard/grab, Wolgarm pack tactics, lore-accurate 3-phase Elsa with regeneration, all balance numbers in one file, death-as-progress bestiary. |
| `04_Phase3_Weapons_Equipment.md` | EquipSlot/EquipmentDef, canon items, stat deltas, EQUIP menu tab. |
| `05_Phase4_Skill_Tree_And_Magic.md` | Per-character skill trees, skill points from kills and Return-by-Death deaths, SKILLS canvas tab, spell loadout that unlocks and configures the ring's MAGIC button in Arc 2. |
| `06_Phase5_Trading_Selling_Haggling.md` | Selling at 50%, Rom's fence SELL tab, Kadomon fang premium, affinity haggling, time/loop-based stock. |
| `07_Phase6_Save_Backup_System.md` | Rotating backup slots, export/import JSON, pre-death Return-by-Death autosaves labeled with the death cause. |
| `08_Phase7_Graphics_SFX_Music.md` | Hi-res sprite decode, image-first sprite routing, map decoration, lighting layer, ~24 synthesized SFX, music manager + royalty-free sourcing. |

## Setup in Google AI Studio

1. Model: the latest Gemini Pro available (Gemini 3 Pro or newer; 2.5 Pro works).
   Temperature 0.2–0.4. Thinking / extended reasoning ON.
2. Give Gemini the code: on GitHub press Code → Download ZIP, then attach that
   ZIP in AI Studio. If ZIP parsing is flaky, attach instead:
   every file under `app/src/main/java/com/example/game/` (19 Kotlin files),
   plus `app/build.gradle(.kts)` and `AndroidManifest.xml`.
3. Paste `01`, let it reply with its plan. Then paste `02`. When it finishes,
   apply the code, build, test, commit, then paste `03`. Continue through `08`.
4. If a reply gets cut off mid-file, reply: `continue from <name of the last
   complete function> — do not repeat anything already written`.
5. One chat for all phases is best (Gemini remembers). If the chat gets too
   long or quality drops: start a fresh chat, attach the UPDATED code, re-paste
   `01`, then continue with the next phase.

## Between phases (do not skip)

- Build: `./gradlew assembleDebug` (or Android Studio Run).
- Play through the Acceptance Tests printed at the end of each phase prompt.
- Commit: `git add -A && git commit -m "phase N: <short title>"`.
- If a phase broke something, fix it BEFORE pasting the next phase. Templates:

```
BUG REPORT: after Phase N, <what is wrong>. Stack trace / logcat: <paste>.
Affected files: <paste the files Gemini named>. Fix in place; output only the
files that change; do not redesign Phase N.
```

```
ROLLBACK: revert to the state before Phase N. Then re-apply Phase N but keep
<the thing that broke> unchanged.
```

## Music files — you add these yourself (after Phase 8 code exists)

Gemini cannot download binary files, so prompt 08 has it build a music manager
that plays OGG/MP3 files from `res/raw` and stays silent if a file is missing.
You drop the files in yourself, from royalty-free sources:

- pixabay.com/music — Pixabay Content License, no attribution required.
- freepd.com — CC0 public domain.
- opengameart.org — filter by CC0 or CC-BY per asset.
- incompetech.com (Kevin MacLeod) — CC BY 4.0, attribution required in credits.

Expected names (Phase 8 wires these): `music_plaza.ogg`, `music_alley.ogg`,
`music_slums.ogg`, `music_cellar.ogg`, `music_inn.ogg`, `music_forest.ogg`,
`music_boss_elsa.ogg`, `music_victory.ogg`, `music_death.ogg`.
Resource names must be lowercase letters/numbers/underscores.

## Single-shot alternative (not recommended)

You can concatenate 01 + 02…08 into one giant message. It works because each
phase is written as a standalone instruction, but phased pasting gives better
code, smaller diffs, and testable checkpoints.
