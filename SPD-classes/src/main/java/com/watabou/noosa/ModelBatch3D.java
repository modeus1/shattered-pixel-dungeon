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

package com.watabou.noosa;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g3d.ModelBatch;

/**
 * Holder for the single {@link ModelBatch} used by the optional 3D view.
 * Lives next to the 2D render path: creating it never touches the 2D
 * batch, the 2D camera, or any existing draw call. The caller owns
 * begin/end so the 2D pass can finish cleanly before/after.
 */
public class ModelBatch3D {

	private static ModelBatch batch;

	public static ModelBatch get() {
		if (batch == null) {
			batch = new ModelBatch();
		}
		return batch;
	}

	public static void dispose() {
		if (batch != null) {
			batch.dispose();
			batch = null;
		}
	}

	/** Restore GL state the 3D pass changes, back to what the 2D pass expects. */
	public static void resetState() {
		Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
		Gdx.gl.glDisable(GL20.GL_CULL_FACE);
	}
}
