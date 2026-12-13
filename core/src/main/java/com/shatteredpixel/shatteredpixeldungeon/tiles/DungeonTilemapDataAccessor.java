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

import com.watabou.noosa.Tilemap;

import java.lang.reflect.Field;

/**
 * Reads a {@link Tilemap}'s visual-data array for the 3D renderer.
 * Tilemap keeps {@code data} protected; DungeonTilemap subclass instances
 * in this package share it, but the renderer receives them as Tilemap.
 * Reflection keeps the 2D class untouched (no API widening).
 */
public class DungeonTilemapDataAccessor {

	private static Field dataField;

	private static Field get() {
		if (dataField == null) {
			try {
				dataField = Tilemap.class.getDeclaredField("data");
				dataField.setAccessible(true);
			} catch (Exception e) {
				//Log once: a null here means an empty 3D level mesh, which
				//otherwise fails silently (black screen). On TeaVM this
				//field must be in the web reflection config (web/build.gradle).
				System.err.println("DungeonTilemapDataAccessor: Tilemap.data not reflectable: " + e);
				dataField = null;
			}
		}
		return dataField;
	}

	public static int[] dataOf(Tilemap layer) {
		if (layer == null) return null;
		Field f = get();
		if (f == null) return null;
		try {
			return (int[]) f.get(layer);
		} catch (Exception e) {
			return null;
		}
	}
}
