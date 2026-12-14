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

import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;

/**
 * A perspective camera that sits next to the existing 2D {@link Camera}.
 * It is purely a renderer-side object: gameplay never reads it, and the 2D
 * camera/path are completely untouched while this sits unused.
 *
 * World convention for the 3D view (tile units, one tile = one unit):
 * x grows with the dungeon's column, z grows with the dungeon's row
 * (south, toward the bottom of the 2D map), y is up.
 */
public class Camera3D extends Gizmo {

	public PerspectiveCamera camera;

	//current follow target, in world (tile) units
	public float targetX;
	public float targetZ;

	//camera elevation above the ground plane, degrees.
	//90 = flat overhead, 0 = level with the ground.
	public float tiltDegrees = 60f;

	//rotation around the target. 0 = camera south of the target looking north.
	//Part 4: the view turns in eight 45-degree steps. yawTargetDegrees is the
	//step the player asked for; yawDegrees eases toward it every frame, so
	//the turn is smooth while the game keeps running. yawDegrees is only
	//read by the 3D renderer (drawing and tap picking); gameplay never
	//reads either value, so a turn can never change what a tap means.
	public float yawDegrees = 0f;
	public float yawTargetDegrees = 0f;

	/** Current turn step, 0..7 (0 = south side, each step +45 degrees). */
	public int yawStep() {
		int s = Math.round(yawTargetDegrees / 45f) % 8;
		return s < 0 ? s + 8 : s;
	}

	/** Ask for the next/previous 45-degree step. Smooth, hero stays centred. */
	public void turnBy(int dir) {
		int s = yawStep() + Integer.signum(dir);
		s = ((s % 8) + 8) % 8;
		yawTargetDegrees = s * 45f;
	}

	/** Set the turn step directly (0..7); the camera eases there. */
	public void setYawStep(int step) {
		step = ((step % 8) + 8) % 8;
		yawTargetDegrees = step * 45f;
	}

	/** Jump straight to the target step (used when the 3D view is switched on). */
	public void snapYaw() {
		yawDegrees = yawTargetDegrees;
	}

	//distance from the target, in tile units
	public float distance = 12.5f; //closer than 16: sprites read on a phone portrait screen

	private float smoothX;
	private float smoothZ;
	private boolean snapped = false;

	public Camera3D() {
		camera = new PerspectiveCamera(55f, 1f, 1f);
		camera.far = 500f;
		camera.position.set(0f, 20f, 20f);
		camera.lookAt(0f, 0f, 0f);
		camera.update();
	}

	public void resize(int width, int height) {
		camera.viewportWidth = width;
		camera.viewportHeight = height;
	}

	/** Set a tilt preset by index: 0=15, 1=35, 2=50, 3=60 (default), 4=75, 5=flat(90). */
	public static float presetTilt(int index) {
		switch (index) {
			case 0: return 15f;
			case 1: return 35f;
			case 2: return 50f;
			case 4: return 75f;
			case 5: return 90f;
			default: return 60f;
		}
	}

	public void setTiltPreset(int index) {
		tiltDegrees = presetTilt(index);
	}

	/** Move the follow target. Call with the hero's tile centre each frame. */
	public void follow(float x, float z) {
		targetX = x;
		targetZ = z;
	}

	public void snapToTarget() {
		smoothX = targetX;
		smoothZ = targetZ;
		snapYaw();
		snapped = true;
		updateCamera();
	}

	@Override
	public void update() {
		super.update();
		if (!snapped) {
			snapToTarget();
			return;
		}
		//ease toward the hero so turning a corner does not jump the view
		float t = Math.min(1f, Game.elapsed * 6f);
		smoothX += (targetX - smoothX) * t;
		smoothZ += (targetZ - smoothZ) * t;
		//ease the yaw to its step along the short way round (about 0.4 s
		//for one 45-degree step); the hero stays centred throughout
		float dyaw = ((yawTargetDegrees - yawDegrees) % 360f + 540f) % 360f - 180f;
		yawDegrees += dyaw * Math.min(1f, Game.elapsed * 8f);
		if (Math.abs(dyaw) < 0.05f) yawDegrees = yawTargetDegrees;
		updateCamera();
	}

	private void updateCamera() {
		float tilt = MathUtils.degreesToRadians * MathUtils.clamp(tiltDegrees, 0f, 90f);
		float yaw = MathUtils.degreesToRadians * yawDegrees;
		//flat overhead (tilt 90) keeps the default south view: a turn there
		//would spin the map under the player's finger for no gain, and the
		//2D screen-up must stay north for the tap rule to read naturally
		if (tiltDegrees >= 89.9f) yaw = 0f;

		float horiz = distance * (float) Math.cos(tilt);
		float height = distance * (float) Math.sin(tilt);

		//yaw 0 puts the camera on the south (+z) side, looking north (-z)
		camera.position.set(
			smoothX + horiz * (float) Math.sin(yaw),
			height,
			smoothZ + horiz * (float) Math.cos(yaw));

		if (tiltDegrees >= 89.9f) {
			//looking straight down: use north as up to avoid a degenerate lookAt
			camera.up.set(0f, 0f, -1f);
		} else {
			camera.up.set(0f, 1f, 0f);
		}
		camera.lookAt(smoothX, 0f, smoothZ);
		camera.update();
	}

	/** The camera's right vector in world space (used to face billboards at the camera). */
	public Vector3 rightVector() {
		return rightVector( _right );
	}

	private final Vector3 _right = new Vector3();

	/** Reusable-out form: fills {@code out}, allocates nothing. */
	public Vector3 rightVector( Vector3 out ) {
		return out.set( camera.direction ).crs( camera.up ).nor();
	}

	/** True at the flat (top-down) tilt, where vertical cards are edge-on. */
	public boolean isFlat() {
		return tiltDegrees >= 89.9f;
	}

	/** Ray from the camera through a screen pixel, for tap-to-tile picking. */
	public com.badlogic.gdx.math.collision.Ray pickRay(float screenX, float screenY) {
		return camera.getPickRay(screenX, screenY);
	}
}
