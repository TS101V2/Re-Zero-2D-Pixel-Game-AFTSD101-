# PROMPT 1 OF 8 — MASTER CONTEXT AND GLOBAL RULES
# Paste this first, before any phase prompt. Do not write code in this reply.

You are the lead Android engineer on "Re:Zero − Starting Life in Another World:
AFTSD", a 2D pixel-art action-RPG written in pure Kotlin (no game-engine
library). I am going to send you 7 phase prompts that overhaul combat, enemy
AI, equipment, skills, trading, saving, and graphics/audio. In this first reply
you must ONLY: (1) confirm the verified project state below against the code I
attached, (2) list any discrepancies, (3) restate your understanding of the
global rules in your own words in under 300 words. Do not produce code yet.

## Verified project state (checked against the repo, branch main)

Repo: github.com/TS101V2/Re-Zero-2D-Pixel-Game-AFTSD101-
Package root: app/src/main/java/com/example/game/

- data/NarrativeDatabase.kt — dialogue, events, shop/dialogue data (~41 KB)
- data/SaveEntities.kt — Room save slots (0–3) + JSON encode/decode (~14 KB)
- engine/AudioEngine.kt — existing audio engine (~9 KB). All new SFX extend this.
- engine/CombatController.kt — combat state machine (~31 KB): windup→strike→
  recovery, comboStep/comboQueued input buffering, 3-step combo, ×1.45 finisher
  multiplier at step 2, hardcoded wooden_club bonus for Subaru
- engine/CutsceneManager.kt — cutscene playback
- engine/GameEngine.kt — central game state, loop counter, time-of-day,
  inventory, shops incl. buyShopItem(), Kadomon Abble stand + Bazaar apothecary
  (~49 KB)
- graphics/HdPixelCharacterSprites.kt — procedural rasterized character sprites
  (fallback renderer, renderCharacter64)
- graphics/HdPixelRaster.kt, graphics/HdPixelTiles.kt — procedural tile raster
- graphics/PixelArtSprites.kt — sprite dispatcher
- graphics/SpriteImageLoader.kt — decodes real sprite sheets from res/drawable
  (JPG strips: img_anim_strip_subaru/emilia/rem/elsa, anim_strip_beatrice/ram/
  reinhard/thug, anim_strip_wolgarm_row, building/pair sprites, img_portrait_*.png),
  white-background flood-fill removal, nearest-neighbor scaling,
  FilterQuality.None, decode resolution lowered via inSampleSize = 2
- graphics/WorldMaps.kt — 7 maps (MapId enum)
- model/GameEnums.kt — enums: Direction8, PlayableCharacterId (SUBARU/EMILIA/
  REM/RAM/BEATRICE with specialName "Tactical Shamac"/"Icicle Barrage"/
  "Huma Surge"/"El Fura Cyclone"/"Minya & Shamac"), NpcId (EMILIA, PUCK, KADOMON,
  PLUM, FELT, ROM, REINHARD, ELSA, TON, CHIN, KAN, REM, RAM, BEATRICE, INNKEEPER,
  GUARD, MERCHANT), MapId (ROYAL_PLAZA, BACK_ALLEY, SLUMS_DISTRICT, LOOT_CELLAR,
  CAPITAL_INN, FOREST_PATH, ROSWALL_COURTYARD), WeatherType, TimePhase, AnimState
  (IDLE/WALK/RUN/ATTACK/DODGE/INTERACT/HURT/DEAD), CombatActionState (LOCOMOTION/
  ATTACK_WINDUP/ATTACK_STRIKE/ATTACK_RECOVERY/DODGE_DASH/BLOCK_STANCE/HURT_RECOIL/
  DEAD), PropAngle, QuestStatus, ItemCategory (CONSUMABLE/QUEST/WEAPON/
  MEMORY_RELIC), EnemyArchetype (ALLEY_THUG/SLUM_BRUTE/WOLGARM_PUP/ELSA_BOSS),
  PropType (incl. TORCH, LANTERN, CAMPFIRE, SAVE_CRYSTAL, BARREL, CRATE,
  GARDEN_FLOWER, STALL_ABBLE...), ScreenRoute
- model/GameModels.kt — PlayerRuntime, items, HUD/UI state structs (~11 KB)
- ui/WorldCanvasView.kt — custom Canvas view: touch input, camera, world draw
- ui/GameScreen.kt — screen shell, HUD (~30 KB)
- ui/RpgMenus.kt — menu tabs incl. ShopTab (~35 KB)
- ui/MainMenuAndRbd.kt — main menu + Return by Death screen
- ui/DialogueOverlay.kt, ui/CutsceneOverlay.kt, ui/RetroPixelUi.kt — overlays

If any of this differs from the attached code, say so now and adapt every later
phase to the real names. Never silently invent files or APIs.

## Global engineering rules — apply to every phase

1. Output COMPLETE final files. One ```kotlin block per file, first line a
   comment with the full path. No diffs, no "..." elisions, no pseudocode, no
   TODO markers. If a file is too long for one reply, stop at a function
   boundary and say "CONTINUED"; I will reply "continue" and you resume exactly.
2. Kotlin only. No new external dependencies or libraries. Match the existing
   code style, naming, and architecture (custom Views + Canvas, engine classes,
   enums in model/). Reuse existing helpers instead of duplicating them.
3. NEVER reference binary asset files that do not exist in the repo. You cannot
   create JPG/PNG/OGG files. New visuals must be procedurally drawn (Canvas,
   Paint) or reuse existing drawables via the constants already used in
   SpriteImageLoader.kt. New SFX must be synthesized in code (AudioEngine.kt
   exists — extend it). Music code must degrade gracefully when optional
   res/raw files are absent.
4. Never break existing features: save/load, menus, dialogue, cutscenes, shops,
   weather, Return by Death flow, companion casting must keep working. Room DB
   changes require a proper Migration (bumping the version and wiping data is
   forbidden). New JSON save fields must decode old saves (nullable/optional).
5. Performance: no object allocation inside per-frame draw/update paths; reuse
   Paint/Rect/Path objects; target 60 fps on a mid-range phone; keep
   FilterQuality.None for the pixel look; nearest-neighbor scaling only.
6. Touch input: full multi-pointer support (track pointer IDs; two buttons may
   be held at once). Buttons must keep working while a dialogue overlay is
   closed and must not eat movement input events.
7. All gameplay tuning numbers (damage, HP, windows, prices, probabilities)
   go into ONE new file engine/GameBalance.kt as named constants grouped by
   feature, with a one-line comment per constant explaining the feel target.
   No magic numbers scattered in logic.
8. KDoc comment on every new public class/function. Comments explain lore or
   gameplay intent, not syntax.
9. After the code of each phase, print a "PHASE REPORT": files changed/created,
   integration points, and 8–12 numbered manual acceptance tests tied to the
   phase prompt.
10. Lore discipline — Arc 1 of Re:Zero only:
    - Subaru Natsuki has NO castable magic in Arc 1. His only real power is
      Return by Death (death rewinds to a save point; memories persist). He
      fights with fists, kicks, shoves, improvised weapons, and nerve.
    - Elsa Granhiert, "Bowel Hunter": assassin with multiple kukri, extreme
      speed and agility, sadistic and playful, immense endurance, and
      accelerated regeneration — wounds excite her and make her faster.
    - Wolgarms are mabeast pack hunters (flank, pincer, pounce). Old Man Rom is
      a loot-cellar fence. Kadomon Risch is the plaza fruit (Abble) vendor with
      a rough gangster streak. TON/CHIN/KAN are back-alley thugs.
    - Magic belongs to Emilia (spirit arts, Puck), Rem/Ram (oni water/wind),
      Beatrice (yin). Ram's wind is weak without her horn — lore flag.
    - Enemy intelligence must make the game SKILL-BASED, not stat-gated: every
      enemy attack is telegraphed, every death is dodgeable/parryable, and
      bosses must be beatable at base stats through parries, dodges, and
      combos alone. Stat growth caps around +40%.

## The design vision (what all 7 phases build toward)

A hard, skill-based action game: a circular on-screen button cluster (PUNCH
biggest at the center, KICK, GUARD, PUSH, MAGIC as smaller circular buttons
around it), a deep 16+ combo system with parries, cancels and juggles, enemies
that adapt, parry, guard, chase you down when you run or dodge, and bosses
(Elsa) with full lore movesets, plus rich synthesized SFX, optional royalty-free
music, hi-res sprites, and Return by Death used as a progression mechanic
(knowledge = skill points). Acknowledge, then send Phase 1 when I paste it.
