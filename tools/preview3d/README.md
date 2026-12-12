# Voxel Depths — web 3D preview

A small page that draws one dungeon level in 3D with three.js, so the
shape of the level can be judged in a browser before any APK exists. It
follows the game: it reads the **same** tile table the game reads. Do not
change the game's renderer to suit this page.

## The one rule

`core/src/main/resources/tiles3d.json` is the **only source of heights**
(and looks: flat / block / column / hole / door, plus where each side
colour comes from). Java loads that file into `DungeonTileTable3D`. This
page loads `tools/preview3d/tiles3d.json`, which is a **generated copy**
of the same file. Never tune heights in Java or in the page JS — edit
the JSON, then run the sync script below.

## Open the page

Serve this folder over HTTP (a static page cannot fetch the JSON over
`file://` in most browsers):

```
python3 -m http.server 8000 --directory tools/preview3d
```

Then open `http://localhost:8000/`. three.js loads from a CDN by ES
module import, so there is nothing to install. You need internet access
for the CDN.

- Drag to orbit, scroll to zoom.
- Buttons `15° / 35° / 50° / 60° (default) / 75° / Flat` set the same
  tilt presets as the game.
- The `fog demo` checkbox blacks out unseen tiles and dims remembered
  ones, like the game.

## Refresh the copies after editing the JSON

From the repo root:

```
sh tools/preview3d/sync-tiles3d.sh
```

This copies `tiles3d.json` and the preview PNGs from their single
sources in `core/src/main/assets/`. Run it after any JSON or asset
change.

## Add a level

Edit the `LEVEL` grid at the top of `preview3d.js`. One character per
tile: `#` wall, `.` floor, `D` door, `~` water, `O` chasm, `g` grass.
The tile index for each character is in the `tileIndex` map just below
the grid, and the height/look for that index comes from `tiles3d.json`.
Move `HERO` and `MOBS` to place the cut-outs. Keep one tile = one unit:
the page must not stretch tiles.

## What it draws

Floor blocks, full-height wall blocks, doorways as thresholds, chasms
as holes, and the hero plus two mobs as flat cut-outs that face the
camera, height-capped like the game. Sewers tileset. Flat effects that
must face the camera in the game (hit flash, beams, sparks) are noted
in the game's Part 3 work; this preview only shows the level shape.

## Sprite sheets: direction rows — checked, none exist

Every sprite class in
`core/.../sprites/*Sprite.java` was checked against its PNG (frame size
from its `TextureFilm`, sheet size from the file). **No sheet has real
4-direction rows** (up/right/down/left). Frame numbers in each class run
in one animation row, and `CharSprite.turnTo` only flips horizontally
(`flipHorizontal`). So the game keeps the current frame and the flip,
and cut-outs yaw to face the camera. Do not re-check this list; it is
the result of the check.

Sheets with more than one row in the PNG — none of these rows are
directions:

| Sheet | Rows | What the rows are |
|---|---|---|
| `warrior.png`, `rogue.png`, `mage.png`, `huntress.png` (hero classes) | 8 | Armor tiers 0–7 (`HeroSprite.tiers()`), one row per tier |
| `rat.png` | 4 | Rat variants: Rat (row 0), Albino, Fetid Rat, Rat King offsets |
| `crab.png` | 4 | Crab variants: Crab, Great Crab, Hermit Crab |
| `gnoll.png` | 4 | Gnoll variants: Gnoll, Exile, Guard, Sapper, Trickster (frame offsets) |
| `slime.png` | 2 | Slime / Caustic Slime |
| `brute.png` | 2 | Brute / Shielded Brute |
| `thief.png` | 2 | Thief / Bandit |
| `monk.png` | 2 | Monk / Senior |
| `dm100.png`, `dm200.png`, `dm300.png`, `dm201` (uses `dm200.png`) | 2–3 | DM variants, frame offsets |
| `elemental.png` | 2 | Elemental / Newborn Elemental |
| `necromancer.png` | 4 | Necromancer / Spectral Necromancer |
| `piranha.png` | 2 | Piranha / Phantom Piranha |
| `scorpio.png` | 3 | Scorpio / Acidic variant offsets |
| `wraith.png` | 2 | Wraith / Tormented Spirit |
| `yog_fists.png` | 7 | Fist types, one per fist class |
| `crystal_spire.png` | 3 | Spire states/variants |
| `ratking.png` | many | Rat King poses, frame offset `c` (0 or 8) |
| `vault_boss_elemental.png` | 4 | Boss elemental variants |
| `crystal_guardian.png`, `mimic.png`, `shaman.png`, `statue.png` | 4 | Animation frames laid over several rows — indexes still run 0..N in one sequence, not directions |

All other mob sheets are a single row in the PNG (bat, bee, snake,
ghoul, golem, goo, ripper, undead, tengu, king, imp, eye, ghost, and
the rest). Static sprites with no animation rows at all: Sentry
(single 8×15 frame from `sentry.png`), Shopkeeper, Wandmaker,
Blacksmith, Lotus, Pylon.

If a future sheet ever gains true direction rows, add the row order
here first, then teach `DungeonLevel3DRenderer.directionFrame` that
one order. Until then it returns the current frame unchanged.
