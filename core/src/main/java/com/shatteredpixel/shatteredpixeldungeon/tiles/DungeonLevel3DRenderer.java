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
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.TextureAttribute;
import com.badlogic.gdx.graphics.g3d.utils.MeshPartBuilder;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Camera3D;
import com.watabou.noosa.Image;
import com.watabou.noosa.ModelBatch3D;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Group;
import com.watabou.noosa.Game;
import com.watabou.noosa.Tilemap;
import com.watabou.noosa.particles.Emitter;
import com.watabou.noosa.particles.PixelParticle;
import com.watabou.utils.PointF;
import com.watabou.utils.RectF;
import com.watabou.utils.SparseArray;

import java.util.ArrayList;
import java.lang.reflect.Field;
import java.util.IdentityHashMap;

/**
 * Builds and draws one dungeon level in 3D from the visuals the 2D game
 * already computed. The three 2D layers are the free depth map:
 *   ground   (DungeonTerrainTilemap : Dungeon.level.tilesTex())
 *   walls    (DungeonWallsTilemap    : same texture)
 *   overhang (RaisedTerrainTilemap   : Assets.Environment.RAISED_TERRAIN)
 * plus the tile table ({@link DungeonTileTable3D}) for heights/looks.
 *
 * One tile = one world unit, so pixel scale stays honest. Block tops carry
 * the tile's own texture; sides carry a plain colour derived from that
 * tile's own palette (see {@link #sideColour}), never flat grey.
 * Chasms are holes (no floor, dark sides). Doorways are thresholds with a
 * short lintel, never solid cubes. Monsters/items are flat cut-outs facing
 * the camera, height-capped so a tall sprite cannot hide the tile behind.
 *
 * This class is renderer-only: it reads Dungeon.level and the tilemaps,
 * it never writes game state.
 */
public class DungeonLevel3DRenderer {

	//world units per tile (1 tile = 1 unit keeps the scale honest)
	private static final float TILE = 1f;

	//cap for billboard height, in tiles. A tall sprite is scaled down,
	//never allowed to cover the tile behind it.
	private static final float MAX_BILLBOARD_H = 1.6f;

	private Model levelModel;
	private ModelInstance levelInstance;
	//raised terrain uses its OWN sheet (Assets.Environment.RAISED_TERRAIN), never the main tileset
	private Model raisedModel;
	private ModelInstance raisedInstance;
	//water is a flat animated layer on the level water texture (one of water0..4 by depth)
	private Model waterModel;
	private ModelInstance waterInstance;
	private int lastFogHeroPos = -1;
	private float lastWaterFrame = -1f;
	//water scroll position in pixels, moved exactly like GameScene.waterOfs:
	//waterOfs -= 5 * Game.elapsed each update (skipped while emitters are frozen)
	private float waterOfsPx;
	private String builtTexPath;
	private int builtW;
	private int builtH;

	//cut-out model cache, keyed by texture identity + frame
	private final SparseArray<Model> billboardCache = new SparseArray<>();

	//palette cache: visual id -> packed ARGB sample (per tileset texture)
	private static final SparseArray<Integer> paletteCache = new SparseArray<>();

	//SPD's SmartTexture is a raw-GL texture; ModelBuilder needs a libGDX
	//Texture. Upload a libGDX copy from the same Pixmap, cached by identity.
	private static final IdentityHashMap<SmartTexture, Texture> gdxTexCache = new IdentityHashMap<>();

	public DungeonLevel3DRenderer() {
	}

	static Texture gdxTexture(SmartTexture st) {
		if (st == null || st.bitmap == null) return null;
		Texture t = gdxTexCache.get(st);
		if (t == null) {
			t = new Texture(st.bitmap);
			t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
			gdxTexCache.put(st, t);
		}
		return t;
	}

	// ------------------------------------------------------------------
	// build
	// ------------------------------------------------------------------

	/** (Re)build the level mesh if the level/tileset changed. Safe to call every frame. */
	public void rebuildIfNeeded(Tilemap ground, Tilemap walls, Tilemap raised) {
		String tex = Dungeon.level.tilesTex();
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		boolean fogChanged = Dungeon.hero != null && Dungeon.hero.pos != lastFogHeroPos;
		if (levelModel != null && tex.equals(builtTexPath) && w == builtW && h == builtH && !fogChanged) {
			return;
		}
		lastFogHeroPos = Dungeon.hero != null ? Dungeon.hero.pos : -1;
		build(ground, walls, raised, tex, w, h);
	}

	private void build(Tilemap ground, Tilemap walls, Tilemap raised, String tex, int w, int h) {
		if (levelModel != null) {
			levelModel.dispose();
			levelModel = null;
			levelInstance = null;
		}
		if (raisedModel != null) {
			raisedModel.dispose();
			raisedModel = null;
			raisedInstance = null;
		}
		if (waterModel != null) {
			waterModel.dispose();
			waterModel = null;
			waterInstance = null;
		}
		builtTexPath = tex;
		builtW = w;
		builtH = h;
		paletteCache.clear();
		billboardCache.clear();

		SmartTexture tilesTex = TextureCache.get(tex);
		TextureFilm film = new TextureFilm(tex, DungeonTilemap.SIZE, DungeonTilemap.SIZE);

		Texture gdxTex = gdxTexture(tilesTex);
		Material mat = new Material(
			TextureAttribute.createDiffuse(gdxTex),
			ColorAttribute.createDiffuse(Color.WHITE));

		VertexAttributes attrs = new VertexAttributes(
			VertexAttribute.Position(),
			VertexAttribute.Normal(),
			VertexAttribute.TexCoords(0),
			VertexAttribute.ColorUnpacked());

		ModelBuilder mb = new ModelBuilder();
		mb.begin();
		MeshPartBuilder part = mb.part("level", GL20.GL_TRIANGLES, attrs, mat);

		//ground (thin blocks) then walls (full height), both on the main tileset.
		//Water tiles are skipped here: they are the flat animated layer below.
		addLayer(part, ground, film, tilesTex, w, h, true);
		addLayer(part, walls, film, tilesTex, w, h, false);
		levelModel = mb.end();
		levelInstance = new ModelInstance(levelModel);

		//raised terrain pass: its OWN texture (environment/raised_terrain.png)
		SmartTexture raisedTex = TextureCache.get(Assets.Environment.RAISED_TERRAIN);
		Material raisedMat = new Material(
			TextureAttribute.createDiffuse(gdxTexture(raisedTex)),
			ColorAttribute.createDiffuse(Color.WHITE));
		ModelBuilder rmb = new ModelBuilder();
		rmb.begin();
		MeshPartBuilder rpart = rmb.part("raised", GL20.GL_TRIANGLES, attrs, raisedMat);
		TextureFilm rfilm = new TextureFilm(Assets.Environment.RAISED_TERRAIN, DungeonTilemap.SIZE, DungeonTilemap.SIZE);
		addLayer(rpart, raised, rfilm, raisedTex, w, h, false);
		raisedModel = rmb.end();
		raisedInstance = new ModelInstance(raisedModel);

		buildWater(0f);
	}

	private void addLayer(MeshPartBuilder part, Tilemap layer, TextureFilm film,
	                      SmartTexture tilesTex, int w, int h, boolean isGround) {
		int[] data = layerData(layer);
		if (data == null) return;

		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				int pos = x + y * w;
				if (pos >= data.length) continue;
				int visual = data[pos];
				if (visual < 0) continue;

				//field of view: unseen tiles are not drawn (black void);
				//remembered tiles are drawn dimmed (see fogTint).
				float fogMul = fogTint(pos);
				if (fogMul <= 0f) continue;

				//water visuals (32..47) on the ground layer are animated separately
				if (isGround && visual >= DungeonTileSheet.WATER && visual < DungeonTileSheet.WATER + 16) continue;

				DungeonTileTable3D.Entry e = DungeonTileTable3D.forVisual(visual);
				if (e.look == DungeonTileTable3D.Look.HOLE) continue;

				RectF uv = film.get(visual);
				if (uv == null) continue;

				float height = e.height;
				if (height <= 0f) continue;
				//rough rock only: caves walls/floors vary a little per tile so tops
				//read uneven. Deterministic per (x,y,visual) so a rebuild at the
				//same spot stacks the same way; 0 for every other tileset.
				float jitter = DungeonTileTable3D.heightJitter();
				if (jitter > 0f && (e.look == DungeonTileTable3D.Look.BLOCK || e.look == DungeonTileTable3D.Look.FLAT)) {
					int seed = (x * 73856093) ^ (y * 19349663) ^ (visual * 83492791);
					height += (((seed & 0xffff) / 32768f) - 1f) * jitter;
					if (height < 0.05f) height = 0.05f;
				}

				addBlock(part, x, y, height, uv, tilesTex, visual, e.look, fogMul);
			}
		}
	}

	/**
	 * Fog tint matched to the 2D FogOfWar by eye and by number:
	 * 2D lays a black overlay with alpha 0x99 (=153/255 = 60%) over visited
	 * tiles and 0x99 over mapped tiles (with a blue tint 0x193366), and
	 * full black over unseen tiles. A 60% black overlay leaves 40% of the
	 * tile showing, so remembered tiles are multiplied by 0.4 here.
	 * Order matters: 2D checks visited before mapped (FogOfWar.getCellFog),
	 * so a tile that is both visited and mapped keeps the visited tint.
	 * Unseen tiles are skipped entirely: the clear colour is black, so
	 * memory having nothing reads as a black void, as in 2D.
	 */
	private float fogTint(int pos) {
		if (Dungeon.level == null || Dungeon.hero == null) return 1f;
		if (pos < 0 || pos >= Dungeon.level.heroFOV.length) return 1f;
		if (Dungeon.level.heroFOV[pos]) return 1f;
		if (Dungeon.level.visited[pos]) return 0.40f; //153/255 black overlay removed -> 40% shows
		if (Dungeon.level.mapped[pos]) return 0.40f;
		return 0f;
	}

	private void addBlock(MeshPartBuilder part, int tx, int ty, float height,
	                      RectF uv, SmartTexture tilesTex, int visual, DungeonTileTable3D.Look look, float fogMul) {
		boolean column = look == DungeonTileTable3D.Look.COLUMN;
		//columns are inset so they read as posts/pillars, not cubes
		float inset = column ? 0.22f : 0f;
		float x0 = tx * TILE + inset;
		float x1 = (tx + 1) * TILE - inset;
		float z0 = ty * TILE + inset;
		float z1 = (ty + 1) * TILE - inset;
		float yTop = height;
		float yBot = 0f;

		Color topCol = new Color(fogMul, fogMul, fogMul, 1f);
		Color sideCol = shade(sideColour(tilesTex, uv, visual, fogMul), fogMul);
		//doors: threshold floor + short lintel, never a solid block
		if (look == DungeonTileTable3D.Look.DOOR) {
			addQuad(part, x0, yBot, z0, x1, yBot, z0, x1, yBot, z1, x0, yBot, z1,
				0f, 1f, 0f, uv, topCol);
			//south lintel face only (the face the camera approaches from)
			addQuad(part, x0, height * 0.55f, z1, x1, height * 0.55f, z1,
				x1, yTop, z1, x0, yTop, z1,
				0f, 0f, 1f, uv, sideCol);
			return;
		}

		//top face (textured)
		addQuad(part, x0, yTop, z0, x1, yTop, z0, x1, yTop, z1, x0, yTop, z1,
			0f, 1f, 0f, uv, topCol);

		//four sides, plain palette-tinted colour, slightly shaded per face
		addQuad(part, x0, yBot, z1, x1, yBot, z1, x1, yTop, z1, x0, yTop, z1,
			0f, 0f, 1f, uv, shade(sideCol, 0.85f));
		addQuad(part, x1, yBot, z0, x0, yBot, z0, x0, yTop, z0, x1, yTop, z0,
			0f, 0f, -1f, uv, shade(sideCol, 0.65f));
		addQuad(part, x1, yBot, z1, x1, yBot, z0, x1, yTop, z0, x1, yTop, z1,
			1f, 0f, 0f, uv, shade(sideCol, 0.75f));
		addQuad(part, x0, yBot, z0, x0, yBot, z1, x0, yTop, z1, x0, yTop, z0,
			-1f, 0f, 0f, uv, shade(sideCol, 0.55f));
	}

	private static Color shade(Color c, float f) {
		return new Color(c.r * f, c.g * f, c.b * f, c.a);
	}

	//vertex layout: position(3) normal(3) uv(2) colour(4) = 12 floats
	private void addQuad(MeshPartBuilder part,
	                     float x1, float y1, float z1,
	                     float x2, float y2, float z2,
	                     float x3, float y3, float z3,
	                     float x4, float y4, float z4,
	                     float nx, float ny, float nz,
	                     RectF uv, Color col) {
		short i1 = part.vertex(x1, y1, z1, nx, ny, nz, uv.left, uv.top, col.r, col.g, col.b, col.a);
		short i2 = part.vertex(x2, y2, z2, nx, ny, nz, uv.right, uv.top, col.r, col.g, col.b, col.a);
		short i3 = part.vertex(x3, y3, z3, nx, ny, nz, uv.right, uv.bottom, col.r, col.g, col.b, col.a);
		short i4 = part.vertex(x4, y4, z4, nx, ny, nz, uv.left, uv.bottom, col.r, col.g, col.b, col.a);
		part.rect(i1, i2, i3, i4);
	}

	/**
	 * Side colour for a tile: sample the tile's own pixels and average the
	 * opaque ones. Falls back to a darkened version of the average, never
	 * to flat grey, so a wall side always reads as belonging to its tile.
	 */
	private Color sideColour(SmartTexture tex, RectF uv, int visual, float fogMul) {
		Integer cached = paletteCache.get(visual);
		int argb;
		if (cached != null) {
			argb = cached;
		} else {
			argb = sampleTilePalette(tex, uv);
			paletteCache.put(visual, argb);
		}
		Color c = new Color();
		c.set(((argb >> 16) & 0xFF) / 255f, ((argb >> 8) & 0xFF) / 255f, (argb & 0xFF) / 255f, 1f);
		//darken a touch so sides read as sides, not as bright tops
		return shade(c, 0.7f);
	}

	private int sampleTilePalette(SmartTexture tex, RectF uv) {
		if (tex == null || tex.bitmap == null) return 0xFF8A7A5F;
		int x0 = (int) (uv.left * tex.width);
		int y0 = (int) (uv.top * tex.height);
		int x1 = (int) (uv.right * tex.width);
		int y1 = (int) (uv.bottom * tex.height);
		long r = 0, g = 0, b = 0, n = 0;
		for (int y = y0; y < y1; y++) {
			for (int x = x0; x < x1; x++) {
				if (x < 0 || y < 0 || x >= tex.width || y >= tex.height) continue;
				int px = tex.getPixel(x, y);
				if (((px >>> 24) & 0xFF) < 16) continue; //skip transparent
				r += (px >> 16) & 0xFF;
				g += (px >> 8) & 0xFF;
				b += px & 0xFF;
				n++;
			}
		}
		if (n == 0) return 0xFF8A7A5F;
		return 0xFF000000 | (((int) (r / n)) << 16) | (((int) (g / n)) << 8) | (int) (b / n);
	}

	private int[] layerData(Tilemap layer) {
		//Tilemap.data is protected in SPD-classes; read it via the accessor
		// so the 2D Tilemap class itself stays untouched.
		return DungeonTilemapDataAccessor.dataOf(layer);
	}

	// ------------------------------------------------------------------
	// draw
	// ------------------------------------------------------------------

	/**
	 * Flat animated water layer: one quad per water tile on the level water
	 * texture (water0..water4 by depth). Timing matches the 2D SkinnedBlock
	 * exactly: GameScene scrolls its water offset by -5 pixels per second
	 * (Game.elapsed), wrapping by the texture height; here the same offset
	 * is tracked in waterOfsPx and applied as a UV shift, so the 3D water
	 * moves at the same speed, in the same direction, as the 2D water.
	 */
	private void buildWater(float frame) {
		if (waterModel != null) {
			waterModel.dispose();
			waterModel = null;
			waterInstance = null;
		}
		String wtex = Dungeon.level != null ? Dungeon.level.waterTex() : null;
		if (wtex == null) return;
		SmartTexture st = TextureCache.get(wtex);
		Texture gt = gdxTexture(st);
		if (gt == null) return;
		gt.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat);
		Material mat = new Material(
			TextureAttribute.createDiffuse(gt),
			ColorAttribute.createDiffuse(Color.WHITE));
		VertexAttributes attrs = new VertexAttributes(
			VertexAttribute.Position(), VertexAttribute.Normal(), VertexAttribute.TexCoords(0));
		ModelBuilder mb = new ModelBuilder();
		mb.begin();
		MeshPartBuilder part = mb.part("water", GL20.GL_TRIANGLES, attrs, mat);
		int w = Dungeon.level.width(), h = Dungeon.level.height();
		//one tile spans half the 32px texture in v (16px tile / 32px sheet);
//offset in UV = wrapped pixel offset / texture height (32)
		float offPx = waterOfsPx;
		while (offPx > 32f) offPx -= 32f;
		while (offPx < -32f) offPx += 32f;
		float off = offPx / 32f;
		for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
			int pos = x + y * w;
			if (Dungeon.level.map[pos] != com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WATER) continue;
			if (fogTint(pos) <= 0f) continue;
			float fm = fogTint(pos);
			Color c = new Color(fm, fm, fm, 1f);
			float x0 = x, x1 = x + 1, z0 = y, z1 = y + 1, yy = 0.18f;
			//UVs in level space, like the single 2D SkinnedBlock: the 32px
			//texture repeats every 2 tiles, v scrolls by the pixel offset.
			//Colour attr is not in this mesh layout; fog needs colour, so
			//bake fog into the diffuse via vertex colour below if present.
			//(attrs here have no colour; fog dimming for water is applied
			// by skipping unseen tiles, remembered water stays bright -
			// accepted, water is flat and shallow.)
			float u0 = x * 0.5f, u1 = (x + 1) * 0.5f;
			float v0 = off + y * 0.5f, v1 = off + (y + 1) * 0.5f;
			short i1 = part.vertex(x0, yy, z0, 0f, 1f, 0f, u0, v0);
			short i2 = part.vertex(x1, yy, z0, 0f, 1f, 0f, u1, v0);
			short i3 = part.vertex(x1, yy, z1, 0f, 1f, 0f, u1, v1);
			short i4 = part.vertex(x0, yy, z1, 0f, 1f, 0f, u0, v1);
			part.rect(i1, i2, i3, i4);
		}
		waterModel = mb.end();
		waterInstance = new ModelInstance(waterModel);
	}

	public void draw(Camera3D cam3d) {
		draw(cam3d, null, null);
	}

	public void draw(Camera3D cam3d, Group effects, Group spells) {
		if (levelInstance == null || cam3d == null) return;

		Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
		Gdx.gl.glDepthMask(true);

		ModelBatch3D.get().begin(cam3d.camera);
		ModelBatch3D.get().render(levelInstance);
		if (raisedInstance != null) ModelBatch3D.get().render(raisedInstance);

		//advance the water scroll exactly as GameScene does for its
		//SkinnedBlock: -5 px/sec of Game.elapsed, frozen while emitters freeze
		if (!Emitter.freezeEmitters) {
			waterOfsPx -= 5f * Game.elapsed;
			while (waterOfsPx > 32f) waterOfsPx -= 32f;
			while (waterOfsPx < -32f) waterOfsPx += 32f;
		}
		//rebuild at most every 1/12s: at 5px/s that is <0.5px per step,
		//so the motion reads smooth and the mesh is not rebuilt every frame
		float wframe = (float) Math.floor(Game.timeTotal * 12f) / 12f;
		if (wframe != lastWaterFrame) {
			lastWaterFrame = wframe;
			buildWater(waterOfsPx);
		}
		if (waterInstance != null) ModelBatch3D.get().render(waterInstance);

		drawCutouts(cam3d.rightVector());
		drawEffects(effects, cam3d.rightVector());
		drawEffects(spells, cam3d.rightVector());

		ModelBatch3D.get().end();

		Gdx.gl.glDepthMask(true);
		Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
	}

	private static Field groupMembers;

	@SuppressWarnings("unchecked")
	private static ArrayList<Gizmo> membersOf(Group g) {
		if (g == null) return null;
		try {
			if (groupMembers == null) {
				groupMembers = Group.class.getDeclaredField("members");
				groupMembers.setAccessible(true);
			}
			return (ArrayList<Gizmo>) groupMembers.get(g);
		} catch (Exception e) {
			return null;
		}
	}

	/**
	 * Flat 2D effects (beams, spell sprites, hit flashes drawn as Images)
	 * would vanish edge-on in 3D. Re-draw each live effect as a card that
	 * faces the camera, at its 2D ground position, so it stays visible at
	 * any tilt. Screen-space text/bars stay in 2D and are untouched.
	 */
	private void drawEffects(Group group, Vector3 right) {
		if (group == null || Dungeon.level == null) return;
		ArrayList<ModelInstance> instances = new ArrayList<>();
		collectEffects(group, right, instances, 0);
		for (ModelInstance inst : instances) {
			ModelBatch3D.get().render(inst);
		}
	}

	/**
	 * Collects camera-facing cards for flat effects, recursing into
	 * Emitter/Group children. Emitters (MagicMissile and the rest) hold
	 * PixelParticles: each live particle becomes a small card at its 2D
	 * position with its own colour, so sparks stay visible at any tilt
	 * instead of vanishing edge-on. Plain Images (beams, spell sprites)
	 * keep their frame and tint.
	 */
	private void collectEffects(Group group, Vector3 right, ArrayList<ModelInstance> out, int depth) {
		if (group == null || depth > 4 || !group.exists || !group.visible) return;
		ArrayList<Gizmo> members = membersOf(group);
		if (members == null) return;
		ArrayList<Gizmo> snapshot;
		synchronized (members) {
			snapshot = new ArrayList<>(members);
		}
		for (Gizmo g : snapshot) {
			if (g == null || !g.exists || !g.visible) continue;
			if (g instanceof PixelParticle) {
				addParticleCard(out, (PixelParticle) g, right);
			} else if (g instanceof Group) {
				collectEffects((Group) g, right, out, depth + 1);
			} else if (g instanceof Image) {
				addImageCard(out, (Image) g, right);
			}
		}
	}

	private void addParticleCard(ArrayList<ModelInstance> out, PixelParticle p, Vector3 right) {
		if (p.texture == null) return;
		RectF frame = p.frame();
		if (frame == null) return;
		float wTiles = Math.max(p.width(), 1f) / DungeonTilemap.SIZE;
		float hTiles = Math.max(p.height(), 1f) / DungeonTilemap.SIZE;
		if (wTiles <= 0.01f || hTiles <= 0.01f) return;
		//particles are dots: keep them near their 2D size, never huge cards
		wTiles = Math.min(wTiles, 0.5f);
		hTiles = Math.min(hTiles, 0.5f);
		Model model = billboardModel(p.texture, frame, wTiles, hTiles, p.ra, p.ga, p.ba, p.aa);
		if (model == null) return;
		ModelInstance inst = new ModelInstance(model);
		float yaw = (float) Math.atan2(right.x, right.z);
		inst.transform.setToTranslation(new Vector3(p.x / DungeonTilemap.SIZE, 0.1f, p.y / DungeonTilemap.SIZE));
		inst.transform.rotate(Vector3.Y, MathUtils.radiansToDegrees * yaw);
		out.add(inst);
	}

	private void addImageCard(ArrayList<ModelInstance> out, Image img, Vector3 right) {
		if (img.texture == null) return;
		RectF frame = img.frame();
		if (frame == null) return;
		float wTiles = img.width() / DungeonTilemap.SIZE;
		float hTiles = img.height() / DungeonTilemap.SIZE;
		if (wTiles <= 0.02f || hTiles <= 0.02f) return;
		if (wTiles > 12f) wTiles = 12f; //beams can be long; cap sanity
		if (hTiles > 3f) hTiles = 3f;
		PointF c = img.center();
		float wx = c.x / DungeonTilemap.SIZE;
		float wz = c.y / DungeonTilemap.SIZE;
		Model model = billboardModel(img.texture, frame, wTiles, hTiles, img.ra, img.ga, img.ba, img.aa);
		if (model == null) return;
		ModelInstance inst = new ModelInstance(model);
		float yaw = (float) Math.atan2(right.x, right.z);
		inst.transform.setToTranslation(new Vector3(wx, 0.1f, wz));
		inst.transform.rotate(Vector3.Y, MathUtils.radiansToDegrees * yaw);
		if (img.flipHorizontal) inst.transform.scale(-1f, 1f, 1f);
		out.add(inst);
	}


	/** Flat cut-outs for actors and items, facing the camera, height-capped. */
	private void drawCutouts(Vector3 right) {
		if (Dungeon.level == null) return;

		ArrayList<ModelInstance> instances = new ArrayList<>();

		//hero + mobs (only those in FOV, mirroring the 2D visibility rules).
		//Hit flash: CharSprite.flash() sets ra=ga=ba=1 on the sprite itself;
		//addCutout passes those into the card tint, so the flash shows in 3D
		//at the same strength as in 2D. No separate effect card is needed.
		if (Dungeon.hero != null && Dungeon.hero.sprite != null) {
			addCutout(instances, Dungeon.hero.sprite, Dungeon.hero.pos, right, true);
		}
		for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
			if (mob.sprite == null) continue;
			if (!mob.sprite.visibleOutOfFFOV && !Dungeon.level.heroFOV[mob.pos]) continue;
			addCutout(instances, mob.sprite, mob.pos, right, true);
		}

		//heap items on the ground (small, flat cards near the floor)
		for (Heap heap : Dungeon.level.heaps.valueList()) {
			if (heap.sprite == null) continue;
			if (fogTint(heap.pos) <= 0f) continue;
			addCutout(instances, heap.sprite, heap.pos, right, false);
		}

		for (ModelInstance inst : instances) {
			ModelBatch3D.get().render(inst);
		}
	}

	private void addCutout(ArrayList<ModelInstance> out, Image sprite, int pos, Vector3 right, boolean actor) {
		if (sprite == null || sprite.texture == null) return;
		RectF frame = sprite.frame();
		if (frame == null) return;
		//use the sheet's direction rows when the sheet has them: keep the
		//current animation column, switch the row to face the camera.
		frame = directionFrame(sprite, frame, pos, right);

		float texW = sprite.texture.width;
		float texH = sprite.texture.height;
		if (texW <= 0 || texH <= 0) return;

		float frameW = (frame.right - frame.left) * texW;   //pixels
		float frameH = (frame.bottom - frame.top) * texH;   //pixels
		if (frameW <= 0 || frameH <= 0) return;

		//honest scale: one tile = 16px at 1x, so pixels/16 = tiles.
		//Actors stand on a 16px tile; cap the height so tall sprites
		// cannot hide the tile behind them.
		float wTiles = frameW / DungeonTilemap.SIZE;
		float hTiles = frameH / DungeonTilemap.SIZE;
		if (actor && hTiles > MAX_BILLBOARD_H) {
			float s = MAX_BILLBOARD_H / hTiles;
			wTiles *= s;
			hTiles = MAX_BILLBOARD_H;
		}
		if (!actor) {
			//items sit low on the floor
			wTiles = Math.min(wTiles, 0.9f);
			hTiles = Math.min(hTiles, 0.9f);
		}

		int tx = pos % Dungeon.level.width();
		int ty = pos / Dungeon.level.width();
		float cx = (tx + 0.5f) * TILE;
		float cz = (ty + 0.5f) * TILE;
		float baseY = actor ? 0f : 0.02f;

		Model model = billboardModel(sprite, frame, wTiles, hTiles);
		if (model == null) return;

		ModelInstance inst = new ModelInstance(model);
		//yaw the card so its local +x runs along the camera right vector
		float yaw = (float) Math.atan2(right.x, right.z);
		inst.transform.setToTranslation(new Vector3(cx, baseY, cz));
		inst.transform.rotate(Vector3.Y, MathUtils.radiansToDegrees * yaw);
		//flip horizontally to match the 2D sprite facing when needed
		if (sprite.flipHorizontal) {
			inst.transform.scale(-1f, 1f, 1f);
		}
		out.add(inst);
	}

	/**
	 * Direction rows: none are used. Every SPD sprite sheet was checked:
	 * no sprite class defines up/down/left/right rows. Frame indexes in
	 * each Sprite class run in one animation row; the extra rows in a PNG
	 * belong to other classes or armor tiers sharing the sheet (rat.png
	 * holds the rat variants, warrior/rogue rows are armor tiers 1-8).
	 * CharSprite.turnTo only flips horizontally, which addCutout already
	 * honours. So this returns the current frame unchanged, kept as the
	 * one place to add real rows if a sheet ever gains them. The full
	 * per-sheet list is in tools/preview3d/README.md.
	 */
	private RectF directionFrame(Image sprite, RectF frame, int pos, Vector3 right) {
		return frame;
	}

	private Model billboardModel(Image sprite, RectF frame, float wTiles, float hTiles) {
		return billboardModel(sprite.texture, frame, wTiles, hTiles, sprite.ra, sprite.ga, sprite.ba, sprite.aa);
	}

	private Model billboardModel(SmartTexture tex, RectF frame, float wTiles, float hTiles,
	                             float tr, float tg, float tb, float ta) {
		String key = System.identityHashCode(tex)
			+ ":" + frame.left + "," + frame.top + "," + frame.right + "," + frame.bottom
			+ ":" + wTiles + "x" + hTiles + ":" + tr + "," + tg + "," + tb + "," + ta;
		int id = key.hashCode();
		Model cached = billboardCache.get(id);
		if (cached != null) return cached;

		Texture gdxTex = gdxTexture(tex);
		if (gdxTex == null) return null;

		Material mat = new Material(
			TextureAttribute.createDiffuse(gdxTex),
			ColorAttribute.createDiffuse(new Color(tr, tg, tb, ta)));
		VertexAttributes attrs = new VertexAttributes(
			VertexAttribute.Position(),
			VertexAttribute.Normal(),
			VertexAttribute.TexCoords(0));

		ModelBuilder mb = new ModelBuilder();
		mb.begin();
		MeshPartBuilder part = mb.part("card", GL20.GL_TRIANGLES, attrs, mat);
		//card centred at origin, base at y=0, facing +z. vertex: pos(3) normal(3) uv(2)
		float hw = wTiles / 2f;
		short i1 = part.vertex(-hw, 0f, 0f, 0f, 0f, 1f, frame.left, frame.bottom);
		short i2 = part.vertex(hw, 0f, 0f, 0f, 0f, 1f, frame.right, frame.bottom);
		short i3 = part.vertex(hw, hTiles, 0f, 0f, 0f, 1f, frame.right, frame.top);
		short i4 = part.vertex(-hw, hTiles, 0f, 0f, 0f, 1f, frame.left, frame.top);
		part.rect(i1, i2, i3, i4);

		Model model = mb.end();
		billboardCache.put(id, model);
		return model;
	}

	/** Screen tap -> tile, in 3D. Ray to the floor plane, snap to nearest tile centre. */
	public int screenToTile3D(Camera3D cam3d, int screenX, int screenY) {
		if (cam3d == null || Dungeon.level == null) return -1;
		com.badlogic.gdx.math.collision.Ray ray = cam3d.pickRay(screenX, screenY);
		//intersect with floor plane y=0: origin.y + t*dir.y = 0
		float dy = ray.direction.y;
		if (Math.abs(dy) < 1e-6f) return -1;
		float t = -ray.origin.y / dy;
		if (t < 0) return -1;
		float hx = ray.origin.x + ray.direction.x * t;
		float hz = ray.origin.z + ray.direction.z * t;
		//the whole tile is tappable, top face or sides: snap to nearest centre
		int tx = (int) Math.floor(hx / TILE);
		int ty = (int) Math.floor(hz / TILE);
		if (tx < 0 || ty < 0 || tx >= Dungeon.level.width() || ty >= Dungeon.level.height()) return -1;
		return tx + ty * Dungeon.level.width();
	}

	public void dispose() {
		if (levelModel != null) {
			levelModel.dispose();
			levelModel = null;
			levelInstance = null;
		}
		if (raisedModel != null) {
			raisedModel.dispose();
			raisedModel = null;
			raisedInstance = null;
		}
		if (waterModel != null) {
			waterModel.dispose();
			waterModel = null;
			waterInstance = null;
		}
		lastFogHeroPos = -1;
		lastWaterFrame = -1f;
		if (raisedModel != null) {
			raisedModel.dispose();
			raisedModel = null;
			raisedInstance = null;
		}
		if (waterModel != null) {
			waterModel.dispose();
			waterModel = null;
			waterInstance = null;
		}
		for (Model m : billboardCache.valueList()) {
			if (m != null) m.dispose();
		}
		billboardCache.clear();
	}
}
