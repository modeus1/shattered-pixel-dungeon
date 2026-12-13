#!/bin/sh
# Regenerates the preview copies from the single sources.
# Run from the repo root: sh tools/preview3d/sync-tiles3d.sh
set -eu
cp core/src/main/resources/tiles3d.json tools/preview3d/tiles3d.json
for f in tiles_sewers tiles_prison tiles_caves tiles_city tiles_halls raised_terrain water0 water1 water2 water3 water4; do
  cp "core/src/main/assets/environment/$f.png" "tools/preview3d/assets/$f.png"
done
for f in warrior rat brute; do
  cp "core/src/main/assets/sprites/$f.png" "tools/preview3d/assets/$f.png"
done
echo "synced tiles3d.json and preview assets"
