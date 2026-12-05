# PROMPT 8 OF 8 — PHASE 7: HI-RES GRAPHICS, DECORATION, LIGHTING, SFX, MUSIC
# Paste after Phase 6 is applied and committed. Produce code this time.

## Goal

The polish pass: raise sprite resolution to true image quality, route every
remaining procedural sprite through real image assets first, decorate the maps
(canon-flavored), add a lighting layer, fill the game with synthesized SFX,
and add a royalty-free music system that degrades gracefully until I drop
audio files into res/raw myself.

## Files

- MODIFY graphics/SpriteImageLoader.kt — resolution bump
- MODIFY graphics/PixelArtSprites.kt — image-first routing for every sprite type
- MODIFY graphics/WorldMaps.kt — decoration props per map
- MODIFY graphics/WorldCanvasView.kt — zoom clamp, lighting layer, draw order
- MODIFY engine/AudioEngine.kt — procedural SFX synthesizer + named sound table
- CREATE engine/MusicManager.kt — looping music with fades, optional res/raw
- CREATE CREDITS.md content block + a small in-game credits line
- MODIFY engine/GameBalance.kt — AUDIO section (volumes, sfx budget)

## Spec A — Sprite resolution

- SpriteImageLoader: inSampleSize 2 → 1 in decodeAndExtract/decodeAnimStrip4;
  target character height 128 → 192px, buildings 240 → 384px. Keep
  nearest-neighbor scaling and FilterQuality.None (crisp pixels, no blur).
- WorldCanvasView: raise the camera zoom clamp to match the new decode size
  (characters ~1.5× bigger on screen at max zoom); verify no cropping at min
  zoom on small screens.
- PixelArtSprites: route getNpcFrame/getEnemyFrame/getPixelPortrait/getItemIcon
  through SpriteImageLoader FIRST, falling back to HdPixel* procedural rasters
  only when no asset exists. TON/CHIN/KAN reuse the THUG strip with distinct
  tint variants; portraits crop from the higher-res idle frames.
- Verify the flood-fill still handles the JPG white backgrounds at full res.

## Spec B — Decoration pass (WorldMaps.kt, canon-flavored)

- ROYAL_PLAZA: market awnings over stalls, crate/barrel clusters around
  Kadomon's Abble stand, banner poles near the fountain.
- BACK_ALLEY: lantern strings between buildings (light sources), stacked
  crates, drainage grates.
- SLUMS_DISTRICT: canal-side reeds, leaning fence posts, stray barrels.
- LOOT_CELLAR: treasure piles, hanging caged lamps (light sources), Rom's
  board with wanted notices.
- CAPITAL_INN: hearth glow point, table props.
- FOREST_PATH: denser tree clusters near the bridge, glowing wolgarm-eye
  glints at night (ambience only).
- ROSWALL_COURTYARD: Rem's canonical flower garden — GARDEN_FLOWER beds in
  patterns, hedges, a stone path.
- Reuse existing PropType values (BARREL, CRATE, TORCH, LANTERN, GARDEN_FLOWER,
  WOOD_BENCH, SIGNPOST...) and procedural prop drawing; no new bitmap assets.
- Keep maps walkable: decorations must not block critical paths.

## Spec C — Lighting layer (WorldCanvasView.kt)

- Draw order: tiles → Y-sorted props/entities → LIGHTING → weather particles
  → HUD.
- LIGHTING: ambient multiply-blend tint by TimePhase (MORNING none, AFTERNOON
  none, DUSK warm amber, NIGHT deep blue ~35% dark) + radial warm gradients
  around TORCH/LANTERN/CAMPFIRE/SAVE_CRYSTAL/caged lamps + the hearth; flicker
  via a cheap sine noise; heavy rain dims lights slightly (WeatherType hook).
- Cache gradient bitmaps; do not allocate per frame.

## Spec D — SFX synthesizer (AudioEngine.kt extension)

- Build a small procedural synth on AudioTrack: recipes combining noise bursts,
  square/saw blips, pitch envelopes, and low-pass thuds. One SfxSpec table,
  ~24 named sounds, all callable by id (hook ids from Phases 1–5 now connect):
  punch_whiff, punch_hit, punch_heavy, punch_charged, kick_hit, kick_launch,
  push_shove, wall_splat, parry_flash, guard_block, guard_break, enemy_hurt,
  enemy_die, telegraph_warn, unblockable_warn, grab_warn, boss_roar,
  combo_up, combo_drop, skill_unlock, coin_buy, coin_sell, ui_move, ui_confirm,
  save_crystal, rbd_sting (dark rewind sting — the Return by Death moment),
  heartbeat_low (loops under 25% HP).
- Voice budget: max 6 concurrent voices, priority dropping; master volume in
  DataStore settings; mute toggle.
- Voice-line popups (Elsa taunts) remain text-only — no TTS.

## Spec E — Music system (MusicManager.kt) — I add the files, you add the code

- MediaPlayer-based looping manager: track map by MapId/battle state:
  music_plaza, music_alley, music_slums, music_cellar, music_inn, music_forest,
  music_boss_elsa (combat vs ELSA_BOSS), music_victory (boss clear jingle may
  be synthesized instead), music_death (RbD sting overlap allowed).
- Behavior: 800ms crossfades on map/battle transitions; boss theme starts on
  Elsa's phase changes; respects a music volume setting; if a res/raw file is
  missing, skip it silently (log once) — the game must never crash on audio.
- Document the expected res/raw filenames in a comment block.
- Create CREDITS.md at repo root listing the sources I will use (Pixabay
  Content License, FreePD CC0, OpenGameArt CC0/CC-BY, Kevin MacLeod CC BY 4.0)
  with placeholder lines I fill in per track, plus a one-line attribution in
  the in-game credits/menu screen.

## Output

PLAN first, then complete files, then PHASE REPORT with acceptance tests:
sprites visibly sharper at max zoom; thugs/wolgarm render from image strips
(not procedural); plaza has awnings and crates; night alley shows lantern
pools of light; punch/parry/boss-roar SFX play without clipping; music loads
when I drop an OGG in res/raw and the game stays silent-but-stable without it;
CREDITS.md exists.
