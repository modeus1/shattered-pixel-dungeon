# Voxel Depths — Android fork

This repository is your fork of Shattered Pixel Dungeon for **Android**,
renamed to **Voxel Depths**.

- App name: `Voxel Depths` (root `build.gradle` → `appName`)
- Package: `com.spd.exp3d` (root `build.gradle` → `appPackageName`)
- Version code is unchanged from upstream (932) on purpose — see
  `docs/recommended-changes.md`. Increment it for each release you ship.
- Version name: `4.0.3` — change it in root `build.gradle` when you release.

## What was changed for the fork

1. **Identity** — app name and package above, so Android treats this as a
   separate app that can sit next to the original.
2. **Android prefs/backup** — preferences file renamed from
   `ShatteredPixelDungeon` to `VoxelDepths` in `AndroidLauncher` and
   `AndroidBackupHandler`, so saves/settings do not clash with the original.
3. **Release update/news services disabled** — `android/build.gradle` release
   builds now use the no-op `debugUpdates`/`debugNews` modules instead of
   upstream's GitHub/news feeds. Point `GitHubUpdates.java` at your own repo
   (`modeus1/<your-repo>`) if you want update prompts later.
4. **Title screen** — Support (Patreon) and News buttons are hidden in
   `TitleScene.java` and the remaining buttons were re-laid-out. Uncomment
   the `add(btnSupport);` / `add(btnNews);` lines to bring them back.

## 3D view (experimental, opt-in)

An additive, switchable 3D renderer sits beside the unchanged 2D view
(2D stays the default and always works). Toggle it in
**Settings → Display → 3D View** plus a tilt preset slider (15° / 35° /
50° / 60° default / 75° / flat). Gameplay logic is untouched; in 3D a
tap still means "this tile" — only the picking changes.

- `SPD-classes/.../noosa/Camera3D.java` — perspective camera next to the
  2D `Camera` (fixed tilt, follows the hero). `ModelBatch3D.java` holds
  the single `ModelBatch`. `Scene.camera3D()`/`draw3D()` are the hooks;
  `Game` calls `draw3D()` only when a scene provides a 3D camera.
- `tiles/DungeonTileTable3D.java` — hand-tuning table: every
  `DungeonTileSheet` visual → height + look (flat / block / column /
  hole / door). Sewers defaults; edit heights there, never in code.
- `tiles/DungeonLevel3DRenderer.java` — builds one level from the three
  existing 2D layers (ground/walls/raised), textured tops, palette-
  tinted sides (never flat grey), chasms as holes, doorways as
  thresholds, and height-capped camera-facing cut-outs for mobs/heroes
  and items. See `docs/gameplay-in-3d.md` for the interaction design.
- Verified here with a portable Temurin JDK 21:
  `./gradlew :core:compileJava :SPD-classes:compileJava` →
  **BUILD SUCCESSFUL**. No APK was built (no Android SDK in this
  environment), and the 3D view was not run — check it on a device.

Still open (Parts 1–2 of the 3D plan): in-game debug-key toggle,
per-depth tileset tuning beyond Sewers, 45° camera steps and cut-away
walls, full FOV tinting (black void + dimmed memory), directional
sprite rows, and water animation in 3D.

## Still to do before you publish

These are visual/asset changes the upstream guide calls for. They are **not**
done yet:

- [ ] Title banner art — `core/src/main/assets/interfaces/banners.png`
      still shows the Shattered Pixel Dungeon logo.
- [ ] App icons — `android/src/main/res` (release) still uses the original
      icons.
- [ ] Credits / supporter links — `AboutScene.java` / `SupporterScene.java`
      still credit upstream. Keep required GPL credits, but remove or
      reposition the Patreon link (store rules).
- [ ] Optional: strip iOS/desktop modules (`settings.gradle`) if this fork
      is Android-only.

## Build the Android app

Follow `docs/compiling-for-android.md`. In short: open the project in
Android Studio (or IntelliJ with the Android plugin), sync Gradle, then
build the `:android` module. Debug builds get the `.indev` package suffix.

You will need a JDK 17+/Android Studio and the Android SDK installed —
this environment has neither, so no APK was built here.

## License

GPLv3, same as upstream — see `LICENSE.txt`. If you distribute this fork,
you must keep the source open and keep the original credits (repositioned
if you like, but not removed). See `docs/recommended-changes.md`.

## 3D preview page (this job)

- Single source of heights: `core/src/main/resources/tiles3d.json`
  (tile index, height, look, side colour source, fallbacks).
  `DungeonTileTable3D` now only loads that file; edit the JSON, not Java.
  Unsure tiles use the fallback ranges in the file.
- Page: `tools/preview3d/` (index.html + preview3d.js, three.js by CDN
  ES module import). It fetches a generated copy `tools/preview3d/tiles3d.json`;
  refresh with `sh tools/preview3d/sync-tiles3d.sh`. README in that folder
  explains opening, adding levels, and the one rule.
- Game Part 2/3 additions on top of Part 1: flat water layer matching
  the 2D SkinnedBlock speed (-5 px/sec), raised-terrain pass on its own
  texture, fog of war (unseen skipped = black void, visited/mapped
  dimmed to 40% — the brightness the 2D overlay leaves, rebuilt as the
  hero moves), camera-facing cut-outs (height cap 1.6 kept; no sprite
  sheet has real direction rows — see `tools/preview3d/README.md`),
  and flat effects plus Emitter particles re-drawn as camera-facing
  cards; hit flash rides on the cut-out tint. Status per part is in
  `PROGRESS.md`. 2D gameplay logic unchanged; 2D always works.

