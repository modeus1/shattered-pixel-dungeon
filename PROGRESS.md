# Voxel Depths — 3D progress

Short status per part of the 3D plan. Update this file as work lands.
Nothing here is committed yet; the owner checks at the end.

**The one compile command** (portable JDK in `.jdk/`, never committed):

```
export JAVA_HOME="$PWD/.jdk"; export PATH="$JAVA_HOME/bin:$PATH"; ./gradlew :core:compileJava :SPD-classes:compileJava
```

Last result: BUILD SUCCESSFUL (2026-12-13, tileset tuning). No APK has been built (no Android
SDK in this workspace), and the 3D view has not been run in the game.

## Part 0 — assets and setup: done

- Fork renamed "Voxel Depths", package `com.spd.exp3d` (see `FORK.md`).
- Tile heights live in one file: `core/src/main/resources/tiles3d.json`.
  Java loads it; the preview copies it. Edit the JSON, never Java/code.

## Part 1 — window into 3D: done, not run

- `Camera3D` + `ModelBatch3D` beside the 2D camera; same tilt presets
  (15/35/50/60/75/flat). Toggle: Settings → Display → 3D View. 2D view
  stays default and always works. Tap picking goes through the same
  `select(cell)` path as 2D (see `docs/gameplay-in-3d.md`).

## Part 2 — standing tiles up: mostly done, not run

- Floor/wall blocks, door thresholds, chasm holes: done.
- Raised terrain uses its own texture (`raised_terrain.png`): done.
- Water: flat layer on the level water texture; scroll speed matches
  the 2D water exactly (−5 px/sec, frozen with emitters): done.
- Fog: unseen skipped (black void); visited/mapped dimmed to 40% —
  the same brightness the 2D green/black overlay leaves: done.
- Mob/item cut-outs face the camera, height cap 1.6 tiles: done.
- Direction rows: **checked, none exist** in any sprite sheet (full
  list in `tools/preview3d/README.md`). Sprites keep their current
  frame + horizontal flip. Open only if new art gains real rows.
- Per-tileset tuning: done. `tilesets` in tiles3d.json mirror the depth
  ranges the game uses (1–5 Sewers, 6–10 Prison, 11–15 Caves, 16–20 City,
  21–25 Halls). Sewers/Prison layers are empty (base table unchanged).
  Caves: taller uneven rock walls (jitter), lower glowing embers/lava,
  boulders and crystals. City: flat square walls, tall statues (1.3),
  flaming pedestals. Halls: tall cut-stone walls (1.3), deep low embers,
  rubble deco. All five previewable with a depth picker; tap still goes
  straight to the one picked tile, no aiming step.
- Not done: 45° camera steps, cut-away walls hiding rooms at low tilt.

## Part 3 — flat effects and particles: done, not run

- Beams and spell sprites: shown as camera-facing cards: done.
- `Emitter` particles (MagicMissile, sparks): each particle is a small
  camera-facing card with its colour: done.
- Hit flash: `CharSprite.flash()` tints the sprite itself, so the
  cut-out card carries the flash at the same strength: done.
- Not done: additive/blended particle look (cards are normal-alpha).

## Preview page (`tools/preview3d/`): done

- Sewers and Prison levels, same JSON table, tilt presets, orbit drag,
  fog demo. Open: `python3 -m http.server 8000 --directory tools/preview3d`
  then `http://localhost:8000/`. Refresh copies:
  `sh tools/preview3d/sync-tiles3d.sh`.

## Open items for the owner

- Run the game with 3D on and judge: water speed, fog dim 40%, particle
  cards, low-tilt wall hiding.
- Say yes/no to commit. `.jdk/` and build output stay out of git.

## Part 3b — items, weapons and effects in 3D (commit 84717b32c)
- Floor items: per-class height/lift table in DungeonLevel3DRenderer (sword/spear/staff/whip tall, potion/scroll/ring low), real items.png icons, aspect kept.
- Held weapon: in front of hero during attack/zap animation only, follows real frame timing, lean/reach toward attack direction; spear/whip reach longer.
- Hit spark at strike on target, radius by weapon (dagger 0.45 .. greataxe 1.05); Splash particles scaled the same way via emitters group.
- Thrown weapons: MissileSprites from mobs group drawn mid-flight with spin, landing spark at end only.
- Beams/lightning/chains: directional cards keep world length/direction (north draws north).
- Preview demo panel (floor/swing/thrown/wand/classes) + headless screenshots shot-swing/thrown/bolt/floor.png.

## Part 4 — turnable camera, cut-away walls, held looks (this commit)
- Camera turn: yaw in 8 steps of 45 degrees (Camera3D.yawTargetDegrees eased in update, shortest way round; hero stays centred; distance 16 and tilt presets unchanged; flat overhead keeps the south view). Input: two small arrow buttons at the screen bottom corners, 3D view only; step saved in SPDSettings (yaw_3d). Game keeps running while it turns; tap picking reads the turned camera, so aimed tile is unchanged in kind — one tap, one tile, no aim/confirm step.
- Cut-away walls (DungeonLevel3DRenderer): a BLOCK/COLUMN wall on the camera->hero line, camera->attacked-mob line, or camera->last-tapped-tile line is built as a 0.25 stub; all other walls stay full height. Mesh rebuilds on turn-step, attack-target, tapped-tile, or hero-move change. Fog rule unchanged (unseen skipped, seen dimmed 40%).
- Held looks: bow (SpiritBow) is held up idle and during the shot pulls back (negative reach, slight roll) then releases forward, no melee lean; wand/staff (Wand, MagesStaff, Quarterstaff) held upright idle, short forward jab on zap frames; whip gets a second stretched copy of its real icon reaching toward the target during the swing (long lash, not a slab), plus a short hanging lash in idle. Real items.png art throughout.
- Preview mirrored: turn buttons + ?yaw=0..7, hero-centred camera, ?level=cutaway&cut=before|after. Screenshots: shot-turn0..7.png, shot-cutaway-before/after.png (gitignored).

## Part 5 — checks around the 3D view (this commit)
- Tilt ends: flattest preset (15°) checked — camera height ~4.1 tiles clears every tile height in tiles3d.json (max ~1.35 + jitter), so nothing clips and no underside shows. Flat tilt (90°): hero/mob cards used to stand vertical and vanish edge-on; they now lie flat on the floor, centred on their tile (addCutout flatCards branch), so the top-down view stays readable and the hero shows. Preview mirrors this (?tilt=90).
- HUD/buttons: fixed the draw order so the 3D pass runs before the 2D pass (Game.render calls draw3D() then draw()); before, 3D painted over the status bar, toolbar, quickslot, turn buttons and any open window. Turn buttons now use uiCamera and layoutTurnButtons() places them above the toolbar/inventory pane/side tags, so they overlap no HUD button in portrait or landscape. Preview HUD mock (?hud=1) shows the same arrangement.
- Fog + cut-away: addLayer skips unseen tiles before any cut-away height is considered, so a cut wall can never reveal unseen space; seen stays 1.0, visited/mapped dimmed to 0.40. Verified in preview at a cut corner (?level=cutaway&fog=1&cut=after): unseen black, hero visible, no hole.
- Persistence: verified in code that view_3d / tilt_3d / yaw_3d round-trip through SPDSettings (put flushes via GameSettings) and are re-applied on scene create (GameScene.create + applyView3D). Restart-on-device check is in TESTING.md.
- Frame cost: cut per-frame waste in the 3D path (reused instance lists and per-depth member snapshots, scratch Vector3/array, reflection fields/methods resolved once instead of per frame). Preview proxy measure: full 3D scene render call 0.10–0.58 ms median/mean in the browser; level-mesh-only proxy 0.00–0.01 ms (GPU-async, near timer resolution — not a phone number). No Android device here, so the true 3D-vs-2D phone timing is an owner check (last line of TESTING.md speed section).
- TESTING.md: new repo-root phone checklist for the owner's final check.
