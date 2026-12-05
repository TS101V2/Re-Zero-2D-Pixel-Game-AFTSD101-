# Audio & Asset Credits — Re:Zero: The Returning World

## Boss & Soundtrack Music (`app/src/main/res/raw/`)

`MusicManager` automatically loads optional `.mp3` or `.ogg` tracks placed in `app/src/main/res/raw/`.
If any track file is not present, `AudioEngine` seamlessly plays a matching procedural synthesizer soundtrack (including a driving ~152 BPM D-minor boss synth that escalates across Elsa Granhiert's 3 phases).

| Theme Key | Resource Name (`res/raw/`) | Track / Attribution | License |
|---|---|---|---|
| `boss` (Elsa Granhiert) | `music_boss_elsa.mp3` (or `.ogg`) | **Cataclysmic Molten Core** — Jingle Punks ([YouTube Audio Library](https://www.youtube.com/watch?v=Ue9ItPhn75M)) | YouTube Audio Library (Royalty-Free, no attribution required; credited here) |
| `plaza` / `menu` | `music_plaza.ogg` | Optional drop-in — Medieval fantasy town loop (e.g., Pixabay / FreePD / OpenGameArt / Incompetech) | CC0 / CC-BY 4.0 |
| `alley` | `music_alley.ogg` | Optional drop-in — Tense back-alley theme | CC0 / CC-BY 4.0 |
| `slums` | `music_slums.ogg` | Optional drop-in — Gritty slum market ambience | CC0 / CC-BY 4.0 |
| `cellar` | `music_cellar.ogg` | Optional drop-in — Suspicious cellar / standoff theme | CC0 / CC-BY 4.0 |
| `inn` / `manor` | `music_inn.ogg` | Optional drop-in — Calm tavern / Roswaal estate harp theme | CC0 / CC-BY 4.0 |
| `forest` | `music_forest.ogg` | Optional drop-in — Misty Arlam forest path theme | CC0 / CC-BY 4.0 |
| `victory` | `music_victory.ogg` | Optional drop-in — Fanfare / boss victory loop | CC0 / CC-BY 4.0 |
| `rbd` | `music_death.ogg` | Optional drop-in — Return by Death ominous ambience | CC0 / CC-BY 4.0 |

### Adding the Elsa Boss Audio File
1. Download **Cataclysmic Molten Core** by Jingle Punks from YouTube Audio Library (`https://www.youtube.com/watch?v=Ue9ItPhn75M`).
2. Save it as `app/src/main/res/raw/music_boss_elsa.mp3` (or `.ogg`).
3. Rebuild the APK — `MusicManager` detects the file automatically and crossfades into it whenever Elsa Granhiert's boss battle begins.

## Sound Effects
All 27+ combat, parry, guard-break, UI, trading, and Return by Death sound effects are synthesized in real time via `AudioEngine.kt` (no external copyrighted audio required).
