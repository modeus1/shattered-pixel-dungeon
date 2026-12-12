/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License is published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.tiles;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.watabou.utils.SparseArray;

/**
 * HAND-TUNING TABLE for the 3D view. The single source of heights is
 * {@code tiles3d.json} on the classpath (core/src/main/resources/tiles3d.json).
 * This class only loads it; edit the JSON to tune heights, never Java.
 * The web preview in tools/preview3d reads the same file, so the page
 * always shows what the game will draw.
 *
 * Look meanings:
 *  - FLAT   : thin slab at ground level. Floors, grass, water.
 *  - BLOCK  : full block standing on the ground with the tile texture on
 *             top and a palette-tinted side. Walls.
 *  - COLUMN : narrower/taller block. Pillars, statues, crystals, pots.
 *  - HOLE   : no floor. Chasms. The renderer drops the tile.
 *  - DOOR   : doorway. Deliberately NOT a solid block: a flat threshold
 *             with a short lintel card, never a full cube.
 *
 * Heights are in tile units (1.0 = one full tile high). The raised/wall/
 * overhang separation already exists in the 2D layers (DungeonTilemap =
 * ground, DungeonWallsTilemap = walls, RaisedTerrainTilemap = overhang),
 * so the JSON only has to describe what each *visual* should look like
 * once stood up. Tiles with no name in the JSON use the fallback ranges
 * at the end of the file, so new tiles never crash the renderer.
 */
public class DungeonTileTable3D {

	public enum Look { FLAT, BLOCK, COLUMN, HOLE, DOOR }

	public static class Entry {
		public final float height;
		public final Look look;
		public Entry(float height, Look look) {
			this.height = height;
			this.look = look;
		}
	}

	public static final String JSON_PATH = "tiles3d.json";

	private static final SparseArray<Entry> TABLE = new SparseArray<>();
	private static Entry defaultFloor = new Entry(.25f, Look.FLAT);
	private static Entry defaultWall = new Entry(1f, Look.BLOCK);
	private static Entry defaultHole = new Entry(0f, Look.HOLE);
	private static int chasmIndex = 24;       // DungeonTileSheet.CHASM
	private static int flatWallIndex = 48;    // DungeonTileSheet.FLAT_WALL
	private static int wallsInternalIndex = 144; // DungeonTileSheet.WALLS_INTERNAL
	private static boolean loaded = false;

	public static synchronized void ensureLoaded() {
		if (loaded) return;
		loaded = true;
		try {
			FileHandle fh = Gdx.files.classpath(JSON_PATH);
			JsonValue root = new JsonReader().parse(fh);
			for (JsonValue t : root.get("tiles")) {
				int index = t.getInt("index");
				float height = t.getFloat("height", 0f);
				Look look = Look.valueOf(t.getString("look", "FLAT"));
				TABLE.put(index, new Entry(height, look));
			}
			JsonValue fb = root.get("fallback");
			if (fb != null) {
				defaultFloor = readFallback(fb, "defaultFloor", defaultFloor);
				defaultWall = readFallback(fb, "defaultWall", defaultWall);
				defaultHole = readFallback(fb, "nullIndex", defaultHole);
				chasmIndex = fb.getInt("chasmIndex", chasmIndex);
				flatWallIndex = fb.getInt("flatWallIndex", flatWallIndex);
				wallsInternalIndex = fb.getInt("wallsInternalIndex", wallsInternalIndex);
			}
		} catch (Exception e) {
			//Never fail the game over a tuning file: keep the built-in
			// defaults above and log once.
			System.err.println("DungeonTileTable3D: could not load " + JSON_PATH + ": " + e);
		}
	}

	private static Entry readFallback(JsonValue fb, String key, Entry def) {
		JsonValue v = fb.get(key);
		if (v == null) return def;
		try {
			return new Entry(v.getFloat("height", def.height), Look.valueOf(v.getString("look", def.look.name())));
		} catch (Exception e) {
			return def;
		}
	}

	/**
	 * Height/look for a tile visual id (the ids DungeonTileSheet produces,
	 * e.g. what the tilemaps store in their data arrays).
	 * Unlisted visuals fall back by range so new tiles never crash the
	 * renderer: low ids are floors, high ids are walls.
	 */
	public static Entry forVisual(int visual) {
		ensureLoaded();
		Entry e = TABLE.get(visual);
		if (e != null) return e;
		if (visual < 0) return defaultHole;
		if (visual < chasmIndex) return defaultFloor;
		if (visual >= wallsInternalIndex) return defaultWall;
		if (visual >= flatWallIndex) return defaultWall;
		return defaultFloor;
	}

	public static boolean isHole(int visual) {
		return forVisual(visual).look == Look.HOLE;
	}

	public static float heightFor(int visual) {
		return forVisual(visual).height;
	}
}
