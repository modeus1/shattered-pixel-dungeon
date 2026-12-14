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
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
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

	public enum Look { FLAT, BLOCK, COLUMN, HOLE, DOOR, STAIRS, PEDESTAL, BARRICADE, GRASSBLADES }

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
	//per-tileset override layers (tilesets.* in tiles3d.json), keyed by tile size x region;
	//the active layer is the one whose depth range holds Dungeon.depth (see forVisual).
	//Sewers/Prison carry an empty layer and so keep the base TABLE exactly as before.
	private static final SparseArray<SparseArray<Entry>> TILESET_LAYERS = new SparseArray<>();
	private static final SparseArray<String> TILESET_TEXTURES = new SparseArray<>();
	private static final SparseArray<Float> TILESET_JITTER = new SparseArray<>();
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
			// Web bench only: the TeaVM backend cannot read classpath files
			// (gdx.files.classpath throws), but the bench ships tiles3d.json
			// as a regular asset. Fall back to the internal (asset) handle
			// when the classpath handle has no such file, so the height
			// table loads on web too. Desktop/Android/iOS keep the
			// classpath file, which exists there, so nothing changes.
			try {
				if (!fh.exists()) {
					FileHandle alt = Gdx.files.internal(JSON_PATH);
					if (alt != null && alt.exists()) fh = alt;
				}
			} catch (Exception ignored) { }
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
			JsonValue sets = root.get("tilesets");
			if (sets != null) {
				for (JsonValue s : sets) {
					String key = s.name;
					JsonValue depth = s.get("depth");
					if (key == null || depth == null || depth.size < 2) continue;
					int lo = depth.getInt(0);
					int hi = depth.getInt(1);
					SparseArray<Entry> layer = new SparseArray<>();
					JsonValue ts = s.get("tiles");
					if (ts != null) {
						for (JsonValue t : ts) {
							layer.put(t.getInt("index"), new Entry(
								t.getFloat("height", 0f),
								Look.valueOf(t.getString("look", "FLAT"))));
						}
					}
					//store per depth in range so forVisual never re-parses ranges
					for (int d = lo; d <= hi; d++) {
						TILESET_LAYERS.put(d, layer);
						String tex = s.getString("texture", null);
						if (tex != null) TILESET_TEXTURES.put(d, tex);
						TILESET_JITTER.put(d, s.getFloat("heightJitter", 0f));
					}
				}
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
	/** Height/look for a tile visual id. How a tileset is chosen per depth: the
	 *  level class for Dungeon.depth (SewerLevel/PrisonLevel/CavesLevel/
	 *  CityLevel/HallsLevel) already picked the sheet via tilesTex(); the JSON
	 *  mirrors that with tilesets.&lt;name&gt;.depth ranges, and the active layer for
	 *  the current depth overrides the base table. Sewers/Prison layers are
	 *  empty, so those five regions look exactly as before. */
	public static Entry forVisual(int visual) {
		ensureLoaded();
		SparseArray<Entry> layer = TILESET_LAYERS.get(Dungeon.depth);
		if (layer != null) {
			Entry e = layer.get(visual);
			if (e != null) return e;
		}
		Entry e = TABLE.get(visual);
		if (e != null) return e;
		if (visual < 0) return defaultHole;
		if (visual < chasmIndex) return defaultFloor;
		if (visual >= wallsInternalIndex) return defaultWall;
		if (visual >= flatWallIndex) return defaultWall;
		return defaultFloor;
	}

	/** Rough-rock height jitter for the active tileset (0 unless tuned, caves). */
	public static float heightJitter() {
		ensureLoadedSafe();
		Float j = TILESET_JITTER.get(Dungeon.depth);
		return j != null ? j : 0f;
	}

	private static void ensureLoadedSafe() {
		if (!loaded) ensureLoaded();
	}

	public static boolean isHole(int visual) {
		return forVisual(visual).look == Look.HOLE;
	}

	public static float heightFor(int visual) {
		return forVisual(visual).height;
	}
}
