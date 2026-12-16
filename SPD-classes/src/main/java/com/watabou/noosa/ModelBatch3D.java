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
import com.watabou.glwrap.Blending;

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

	/** Restore GL state the 3D pass changes, back to what the 2D pass expects.
	 *  WebGL bench: ModelBatch also toggles attribute enables (and on
	 *  WebGL2 contexts VAO state), so re-enabling the 2D attributes is
	 *  not enough — the depth func and depth mask and cull face left by
	 *  the 3D pass must be fully restored, and the 2D pass relies on
	 *  scissor disabled outside cameras and blending symmetric. Gated
	 *  on WebGL for the extra restores; desktop path unchanged. */
	public static void resetState() {
		Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
		Gdx.gl.glDisable(GL20.GL_CULL_FACE);
		boolean webgl = Gdx.app != null
				&& Gdx.app.getType() == com.badlogic.gdx.Application.ApplicationType.WebGL;
		if (webgl) {
			//depth func / mask / vao leftovers from ModelBatch
			Gdx.gl.glDepthMask(true);
			Gdx.gl.glDepthFunc(GL20.GL_LESS);
			Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
			Gdx.gl.glDisable(GL20.GL_CULL_FACE);
			//2D cameras toggle scissor themselves; start clean
			Gdx.gl.glDisable(GL20.GL_SCISSOR_TEST);
			//attributes 0..3 may have been left enabled pointing at
			//ModelBatch data; NoosaScript.use() re-enables aXY/aUV (0,1)
			//on WebGL, and 2/3 are unused by 2D. Disable 2 and 3 here.
			Gdx.gl.glDisableVertexAttribArray(2);
			Gdx.gl.glDisableVertexAttribArray(3);
			if (Gdx.gl30 != null) {
				Gdx.gl30.glBindVertexArray(0);
			}
			//WebGL bench: ModelBatch leaves GL_BLEND disabled when it ends
			//(the 2D pass enables blending once at startup and nothing puts
			//it back). Without this the semi-transparent 2D fog of war drew
			//as an opaque black sheet, so the 2D view went black after any
			//3D frame (and text drew without alpha). Restore the default.
			Blending.useDefault();
		}
	}
}
