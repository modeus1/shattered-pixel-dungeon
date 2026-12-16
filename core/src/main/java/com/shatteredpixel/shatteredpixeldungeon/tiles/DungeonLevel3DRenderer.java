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
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.environment.PointLight;
import com.badlogic.gdx.graphics.g3d.attributes.BlendingAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.IntAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.GLTexture;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.g3d.utils.TextureDescriptor;
import com.badlogic.gdx.graphics.g3d.attributes.TextureAttribute;
import com.badlogic.gdx.graphics.g3d.utils.MeshPartBuilder;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Belongings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.Beam;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.effects.Fireball;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dirk;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Glaive;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greataxe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greatsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Quarterstaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Spear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WarHammer;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Whip;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Camera3D;
import com.watabou.noosa.Image;
import com.watabou.noosa.ModelBatch3D;
import com.watabou.noosa.MovieClip;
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
	private static final float MAX_BILLBOARD_H = 1.9f;

			private Model levelModel;
	private ModelInstance levelInstance;
	private Model levelSideModel;
	private ModelInstance levelSideInstance;
	private Model raisedModel;
	private ModelInstance raisedInstance;
	private Model raisedSideModel;
	private ModelInstance raisedSideInstance;
	//water is a flat animated layer on the level water texture (one of water0..4 by depth)
	private Model waterModel;
	//Water fix: scroll by UV offset only. Base verts stored once; per frame
	//only the V coordinate moves (mesh.setVertices), no shape rebuild.
	private Mesh waterMesh;
	private float[] waterBaseVerts;
	private float[] waterVerts;
	private int[] waterUvIdx; //float index of V (and U=V-1) per vertex
	private float[] waterUvK; //per-vertex V scroll factor (0 lip/shore, 0.6 layer2, 1 rest)
	private int lastPickTile = -1;
	private final java.util.ArrayList<Float> waterKList = new java.util.ArrayList<>();
	private int waterVertOff, waterVertCount;
	private ModelInstance waterInstance;
	private int lastFogHeroPos = -1;
	//GLSTAT: web-only draw/error counter. The web backend ids buffers
	//from 1 (id 0 maps to null), so a mesh whose index buffer later
	//gets id 0 (deleted ids are never reused, but a cleared 2D buffer
	//list can leave stale objects behind) binds null and draws with
	//no element buffer. Count every ModelBatch render, drain GL
	//errors per frame, and log once per second with the mesh names
	//that errored. Web-gated: zero cost on desktop/Android.
	private static final boolean GLSTAT_WEB = isWebGLApp();
	private static int glDraws;
	private static int glErrors;
	private static long glLastLogMs;
	private static String glLastErrorMesh = "none";
	private static String glLastErrorSprite = "none";
	private static String glErrorMeshes = "";
	private static boolean isWebGLApp() {
		try { return Gdx.app != null && Gdx.app.getType() == com.badlogic.gdx.Application.ApplicationType.WebGL; }
		catch (Throwable t) { return false; }
	}
	private static void glTick(String mesh, ModelInstance inst) {
		glDraws++;
		if (!GLSTAT_WEB) return;
		try {
			String name = mesh;
			if (inst != null && inst.model != null && inst.model.meshParts != null && inst.model.meshParts.size > 0) {
				com.badlogic.gdx.graphics.g3d.model.MeshPart mp = inst.model.meshParts.get(0);
				if (mp != null && mp.id != null) name = mp.id;
			}
			int err = Gdx.gl.glGetError();
			if (err != 0) {
				glErrors++;
				glLastErrorMesh = name;
				glLastErrorSprite = name;
				if (glErrorMeshes.length() < 200 && !glErrorMeshes.contains(name)) glErrorMeshes += name + ",";
			}
			long now = com.badlogic.gdx.utils.TimeUtils.millis();
			if (now - glLastLogMs >= 1000) {
				glLastLogMs = now;
				int[] bid = new int[1];
				try { java.nio.IntBuffer ib = java.nio.IntBuffer.wrap(bid); Gdx.gl.glGetIntegerv(Gdx.gl.GL_ELEMENT_ARRAY_BUFFER_BINDING, ib); } catch (Throwable t2) { }
				System.err.println("WEBBENCH GLSTAT draws=" + glDraws + " errors=" + glErrors
						+ " bufferId=" + bid[0]
						+ " mesh=" + glLastErrorMesh + " sprite=" + glLastErrorSprite
						+ " meshes=" + glErrorMeshes);
			}
		} catch (Throwable t) { }
	}
	private void glRender(String mesh, ModelInstance inst) {
		if (inst == null) return;
		//Skip empty parts: a part with size 0 still binds/unbinds and can
		//leave no element buffer bound on strict WebGL drivers.
		try {
			if (inst.model != null && inst.model.meshParts != null) {
				boolean any = false;
				for (com.badlogic.gdx.graphics.g3d.model.MeshPart mp : inst.model.meshParts) if (mp != null && mp.size > 0) { any = true; break; }
				if (!any) { glDraws++; return; }
			}
		} catch (Throwable t) { }
		ModelBatch3D.get().render(inst);
		glTick(mesh, inst);
	}
	private void glRenderList(String mesh, java.util.List<ModelInstance> list) {
		for (ModelInstance i : list) glRender(mesh, i);
	}
	//Part 4 cut-away: the last tile the player tapped (set from GameScene's
	//pick), the camera yaw step the mesh was built for, and the attack
	//target the mesh was built for. A wall that stands on the line from
	//the camera to the hero, to the attacked mob, or to the tapped tile
	//is built short (see isCutAway), so it stops hiding what is behind it.
	//Everything else stays at full height, so a room still reads as a room.
	private int focusTile = -1;
	private int builtYawStep = -1;
	private int builtAttackTarget = -2;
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
		//Do not cache a copy of a texture whose pixels are not ready yet.
		//On web a SmartTexture can exist with a correctly sized Pixmap
		//whose bytes are still blank; copying it once and caching the
		//copy forever makes that sheet black for the whole session
		//(the warrior sheet: hero invisible while its 2D sprite, drawn
		//from the live SmartTexture after upload, shows fine).
		if (copyBlank(st.bitmap)) return null;
		Texture t = gdxTexCache.get(st);
		if (t == null) {
			//Copy the pixels into a fresh Pixmap instead of wrapping SPD's
			//bitmap directly. On web the game loads assets very early, before
			//the GL context exists; a Texture built from that Pixmap then
			//uploads an empty image when first bound, so every mesh samples
			//black. A fresh copy made here (first draw, context live) uploads
			//the real pixels. Pixmap.getPixel returns RGBA8888 on every
			//platform, which keeps the byte order right on web too.
			Pixmap src = st.bitmap;
			Pixmap copy = copyViaPixels(src);
			t = new Texture(copy);
			copy.dispose();
			t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
			gdxTexCache.put(st, t);
		}
		return t;
	}

	/** Per-pixel copy via setPixel/getPixel. On the web backend the
	 *  Pixmap.drawPixmap copy swaps channels in the destination buffer
	 *  (tiles upload dark/green, floor reads black), while setPixel/
	 *  getPixel round-trip correctly (bench probe: 11223344/aabbccdd).
	 *  Used for every 3D texture copy; the 2D path is unchanged. */
	private static Pixmap copyViaPixels(Pixmap src) {
		Pixmap copy = new Pixmap(src.getWidth(), src.getHeight(), Pixmap.Format.RGBA8888);
		copy.setBlending(Pixmap.Blending.None);
		for (int y = 0; y < src.getHeight(); y++) {
			for (int x = 0; x < src.getWidth(); x++) {
				copy.drawPixel(x, y, src.getPixel(x, y));
			}
		}
		return copy;
	}

	/** True while a pixmap holds no visible pixel yet (sampled coarse grid,
	 *  alpha-aware). Cheap enough per call site: called once per cached
	 *  texture lookup, never per pixel of the level mesh. */
	private static boolean copyBlank(Pixmap pm) {
		try {
			int w = pm.getWidth(), h = pm.getHeight();
			if (w <= 0 || h <= 0) return true;
			int stepX = Math.max(1, w / 32), stepY = Math.max(1, h / 32);
			for (int y = 0; y < h; y += stepY) {
				for (int x = 0; x < w; x += stepX) {
					int p = pm.getPixel(x, y);
					int a = (p >>> 24) & 0xFF;
					if (a == 0) continue;
					if (((p >>> 16) & 0xFF) > 8 || ((p >>> 8) & 0xFF) > 8 || (p & 0xFF) > 8) return false;
				}
			}
			return true;
		} catch (Exception e) {
			return false;
		}
	}

	/** Bind a libGDX texture through its descriptor, never the raw texture.
	 *  ModelBatch would otherwise upload a texture built before the GL
	 *  context existed as an empty image. */
	static TextureDescriptor desc(Texture t) {
		TextureDescriptor d = new TextureDescriptor((com.badlogic.gdx.graphics.Texture) t);
		d.magFilter = Texture.TextureFilter.Nearest;
		d.minFilter = Texture.TextureFilter.Nearest;
		return d;
	}

	// ------------------------------------------------------------------
	// build
	// ------------------------------------------------------------------

	/**
	 * Part 4: remember the tile a tap picked, so walls hiding it can be cut.
	 * Called from the 3D pick only; it changes nothing about the pick.
	 */
	public void setFocusTile(int cell) {
		focusTile = cell;
	}

	/** (Re)build the level mesh if the level/tileset changed. Safe to call every frame. */
	public void rebuildIfNeeded(Tilemap ground, Tilemap walls, Tilemap raised) {
		rebuildIfNeeded(ground, walls, raised, null);
	}

	/**
	 * As above, plus the cut-away rebuild triggers: the mesh is rebuilt when
	 * the turn step changes, when the attacked mob changes, when the tapped
	 * tile changes, or when the hero moves (fog). The rebuild is a mesh
	 * rebuild only; gameplay state is never touched.
	 */
	public void rebuildIfNeeded(Tilemap ground, Tilemap walls, Tilemap raised, Camera3D cam3d) {
		String tex = Dungeon.level.tilesTex();
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		boolean fogChanged = Dungeon.hero != null && Dungeon.hero.pos != lastFogHeroPos;
		int yawStep = cam3d != null ? cam3d.yawStep() : 0;
		int atk = attackTargetPosQuiet();
		boolean cutChanged = cam3d != null && (yawStep != builtYawStep
				|| atk != builtAttackTarget || focusTile != builtFocusStep);
		if (levelModel != null && tex.equals(builtTexPath) && w == builtW && h == builtH
				&& !fogChanged && !cutChanged) {
			return;
		}
		lastFogHeroPos = Dungeon.hero != null ? Dungeon.hero.pos : -1;
		builtYawStep = yawStep;
		builtAttackTarget = atk;
		builtFocusStep = focusTile;
		if (cam3d != null) { cutCamPos = new Vector3(cam3d.camera.position.x, 0f, cam3d.camera.position.z); flatCards = cam3d.isFlat(); }
		frameAttackTarget = atk;
		build(ground, walls, raised, tex, w, h);
	}

	private int builtFocusStep = -999;
	private Vector3 cutCamPos;

	//Part 5 frame-cost: reused draw lists (cleared per call). The collect pass
	//runs every frame, so per-frame ArrayList/Vector3 churn was needless GC.
	private final ArrayList<ModelInstance> effectInstances = new ArrayList<>();
	private final ArrayList<ModelInstance> cutoutInstances = new ArrayList<>();
	private final Vector3 scratchV = new Vector3(); //reused translation scratch
	private final ArrayList<Gizmo>[] membersSnapshots = new ArrayList[5]; //per-depth reused snapshots (collect depth <= 4)
	private final float[] progressScratch = new float[2]; //reused attack-progress scratch
	//Part 5: reflection fields resolved once, never per frame
	private static Field curAnimField;
	private static Field curFrameField;
	private static Field frameTimerField;
	private static Field finishedField;
	private static Field attackAnimField;
	private static Field zapAnimField;
	private static boolean reflectionTried;
	private static boolean belongsWeaponTried;
	private static Field belongingsField;
	private static Field weaponField;
	private static java.lang.reflect.Method attackingWeaponMethod;
	private static java.lang.reflect.Method attackTargetHeroMethod;
	private static boolean attackTargetHeroTried;
	private static int attackTargetHeroClassId;
	private boolean flatCards; //true while the camera is at the flat top-down tilt
	private int frameAttackTarget = -1; //attack target resolved once per draw
	private java.lang.reflect.Method attackTargetMethod;
	private boolean attackTargetMethodTried;

	/** Attack target tile for cut-away bookkeeping; -1 when nobody is targeted. */
	private int attackTargetPosQuiet() {
		if (Dungeon.hero == null) return -1;
		try {
			Char t = Dungeon.hero.attackTarget();
			if (t != null) return t.pos;
		} catch (Exception e) { }
		return -1;
	}

	/**
	 * Part 4 cut-away test: is tile (x,y) on the line from the camera to the
	 * hero, to the attacked mob, or to the tapped tile? Uses a generous
	 * corridor (points within 0.75 tile of the line) so a wall corner does
	 * not poke through the view. Only tiles strictly between the camera and
	 * the protected tile count; the protected tile itself is never cut.
	 */
	private boolean isCutAway(int x, int y) {
		if (cutCamPos == null || Dungeon.level == null || Dungeon.hero == null) return false;
		float cx = x + 0.5f, cz = y + 0.5f;
		//Map-fix 1: never cut a wall touching the protected tile, and drop
		//the hero line unless a real blocker stands between camera and hero.
		//The old 0.75 halo cut the whole south/east room ring into stubs.
		if (frameAttackTarget >= 0 && adjacentTo(x, y, frameAttackTarget)) return false;
		if (focusTile >= 0 && adjacentTo(x, y, focusTile)) return false;
		if (frameAttackTarget >= 0 && onCutLine(cx, cz, frameAttackTarget)) return true;
		if (focusTile >= 0 && onCutLine(cx, cz, focusTile)) return true;
		if (adjacentTo(x, y, Dungeon.hero.pos)) return false;
		return onCutLine(cx, cz, Dungeon.hero.pos);
	}

	private boolean adjacentTo(int x, int y, int targetPos) {
		int w = Dungeon.level.width();
		int tx = targetPos % w, ty = targetPos / w;
		return Math.abs(x - tx) <= 1 && Math.abs(y - ty) <= 1;
	}

	private boolean onCutLine(float cx, float cz, int targetPos) {
		int w = Dungeon.level.width();
		float tx = (targetPos % w) + 0.5f;
		float tz = (targetPos / w) + 0.5f;
		float dx = tx - cutCamPos.x, dz = tz - cutCamPos.z;
		float len2 = dx * dx + dz * dz;
		if (len2 < 0.01f) return false;
		float t = ((cx - cutCamPos.x) * dx + (cz - cutCamPos.z) * dz) / len2;
		if (t <= 0.02f || t >= 0.98f) return false; //not between camera and target
		float px = cutCamPos.x + dx * t, pz = cutCamPos.z + dz * t;
		float halo = 0.45f; //map-fix 1: tight corridor; only a wall truly on the sight line is cut
		return (cx - px) * (cx - px) + (cz - pz) * (cz - pz) < halo * halo;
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
		if (levelSideModel != null) {
			levelSideModel.dispose();
			levelSideModel = null;
			levelSideInstance = null;
		}
		if (raisedSideModel != null) {
			raisedSideModel.dispose();
			raisedSideModel = null;
			raisedSideInstance = null;
		}
		if (waterModel != null) {
			waterModel.dispose();
			waterModel = null;
			waterInstance = null;
			waterMesh = null;
			waterBaseVerts = null;
			waterVerts = null;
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

		//side part: same vertex layout, side-atlas texture (cull off so
		//grass cards and door posts show both faces).
		Texture sideGdx = sideTexture(tilesTex);
		Material sideMat = new Material(
			TextureAttribute.createDiffuse(sideGdx != null ? sideGdx : gdxTex),
			ColorAttribute.createDiffuse(Color.WHITE),
			IntAttribute.createCullFace(0));
		//Cleanup fix (element buffer): a mesh with two parts draws its
		//second part with no element buffer bound on some WebGL drivers
		//(the library binds the buffer only when the mesh changes, and
		//the two parts share one mesh). That fired thousands of
		//glDrawElements warnings. Give the side faces their own mesh
		//so every mesh has one part and binds its own buffer once.
		ModelBuilder mb = new ModelBuilder();
		mb.begin();
		MeshPartBuilder part = mb.part("level", GL20.GL_TRIANGLES, attrs, mat);
		//ground (thin blocks) then walls (full height), both on the main tileset.
		//Water tiles are skipped here: they are the flat animated layer below.
		addLayer(part, null, ground, film, tilesTex, w, h, true);
		addLayer(part, null, walls, film, tilesTex, w, h, false);
		levelModel = mb.end();
		levelInstance = new ModelInstance(levelModel);
		ModelBuilder smb = new ModelBuilder();
		smb.begin();
		MeshPartBuilder sidePart = smb.part("sides", GL20.GL_TRIANGLES, attrs, sideMat);
		mainSheetPass = true;
		addLayer(null, sidePart, ground, film, tilesTex, w, h, true);
		addLayer(null, sidePart, walls, film, tilesTex, w, h, false);
		levelSideModel = smb.end();
		levelSideInstance = new ModelInstance(levelSideModel);

		//raised terrain pass: its OWN texture (environment/raised_terrain.png)
		SmartTexture raisedTex = TextureCache.get(Assets.Environment.RAISED_TERRAIN);
		Material raisedMat = new Material(
			TextureAttribute.createDiffuse(gdxTexture(raisedTex)),
			ColorAttribute.createDiffuse(Color.WHITE));
		Texture raisedSideGdx = sideTexture(raisedTex);
		Material raisedSideMat = new Material(
			TextureAttribute.createDiffuse(raisedSideGdx != null ? raisedSideGdx : gdxTexture(raisedTex)),
			ColorAttribute.createDiffuse(Color.WHITE),
			IntAttribute.createCullFace(0));
		ModelBuilder rmb = new ModelBuilder();
		rmb.begin();
		MeshPartBuilder rpart = rmb.part("raised", GL20.GL_TRIANGLES, attrs, raisedMat);
		TextureFilm rfilm = new TextureFilm(Assets.Environment.RAISED_TERRAIN, DungeonTilemap.SIZE, DungeonTilemap.SIZE);
		mainSheetPass = false;
		addLayer(rpart, null, raised, rfilm, raisedTex, w, h, false);
		mainSheetPass = true;
		raisedModel = rmb.end();
		raisedInstance = new ModelInstance(raisedModel);
		ModelBuilder rsmb = new ModelBuilder();
		rsmb.begin();
		MeshPartBuilder rsidePart = rsmb.part("raisedSides", GL20.GL_TRIANGLES, attrs, raisedSideMat);
		mainSheetPass = false;
		addLayer(null, rsidePart, raised, rfilm, raisedTex, w, h, false);
		mainSheetPass = true;
		raisedSideModel = rsmb.end();
		raisedSideInstance = new ModelInstance(raisedSideModel);

		buildWater(0f);
	}

	//Second-pass fix 1: inner walls are black in the 2D sheet (drawn only
	//as cover for the front wall). In 3D a black cell makes a black gap,
	//so inner and raised wall visuals use the flat wall brick sprite
	//(DungeonTileSheet.FLAT_WALL_DECO for deco range) for top and sides.
	private static int wallVisualRemap(int visual, int terrainPos, int w, int h) {
		if (terrainPos < 0 || Dungeon.level == null || Dungeon.level.map == null) return visual;
		int t = Dungeon.level.map[terrainPos];
		if (visual >= DungeonTileSheet.WALL_OVERHANG && visual < DungeonTileSheet.WALL_OVERHANG + 4) {
			return DungeonTileSheet.FLAT_WALL;
		}
		if (visual >= DungeonTileSheet.WALLS_INTERNAL && visual < DungeonTileSheet.WALLS_INTERNAL + 48) {
			if (t == Terrain.WALL_DECO) return DungeonTileSheet.FLAT_WALL_DECO;
			if (t == Terrain.BOOKSHELF
					|| (terrainPos + w < Dungeon.level.map.length && Dungeon.level.map[terrainPos + w] == Terrain.BOOKSHELF)) {
				return DungeonTileSheet.FLAT_BOOKSHELF;
			}
			if (t == Terrain.LOCKED_EXIT || t == Terrain.UNLOCKED_EXIT) return visual;
			return DungeonTileSheet.FLAT_WALL;
		}
		return visual;
	}

	private boolean mainSheetPass = true;
	//Grass void fix: count of grass tiles the ground pass draws, and a
	//one-time log when a raised-pass grass cell is skipped (no stone under it).
	private static final java.util.Set<String> grassSkipLogged = new java.util.HashSet<>();
	private static int grassDrawnCount;
	//Crop fix: log once per visual id that this branch runs.
	//Crop-fix round: one-time branch logs. GrassLog fires once per visual
	//id; itemLog fires once per (item class, branch) so a live run can
	//prove no floor item takes the card fallback.
	private static final java.util.Set<String> grassLogged = new java.util.HashSet<>();
	private static final java.util.Set<String> itemLogged = new java.util.HashSet<>();
	private void logItemBranch(Item item, String branch) {
		String cls = item != null ? item.getClass().getSimpleName() : "none";
		String key = cls + ":" + branch;
		if (itemLogged.add(key)) System.err.println("WEBBENCH ITEMBRANCH kind=" + cls + " branch=" + branch);
	}

	//Blank-picture fix 1: a cell counts as blank when it is fully clear or
	//one flat colour (clear, pure black, one solid tone). Sparse cards
	//(grass blades, water stitch) have many colours and are never blank.
	//Blank cells are cached per sheet. The first hit is logged loudly;
	//the tile then uses a real picture of the same kind. Flat grey is
	//never used as a fill anywhere.
	private static final IdentityHashMap<SmartTexture, boolean[]> blankCache = new IdentityHashMap<>();
	private static final java.util.Set<String> blankLogged = new java.util.HashSet<>();
	private static boolean[] blankCells(SmartTexture tex) {
		boolean[] c = blankCache.get(tex);
		if (c != null || tex == null || tex.bitmap == null) return c;
		try {
			Pixmap pm = tex.bitmap;
			int cols = Math.max(1, pm.getWidth() / 16), rows = Math.max(1, pm.getHeight() / 16);
			c = new boolean[cols * rows];
			for (int v = 0; v < c.length; v++) {
				int sx = (v % cols) * 16, sy = (v / cols) * 16;
				int opaque = 0; java.util.Set<Integer> colsSeen = new java.util.HashSet<>();
				for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
					int px = pm.getPixel(sx + x, sy + y);
					if ((px & 0xFF) >= 16) { opaque++; colsSeen.add(px >>> 8); }
				}
				c[v] = opaque == 0 || (opaque >= 250 && colsSeen.size() <= 1);
			}
			blankCache.put(tex, c);
		} catch (Exception e) { c = null; }
		return c;
	}
	private boolean isBlankVisual(SmartTexture tex, int visual) {
		if (tex == null || visual < 0) return false;
		boolean[] c = blankCells(tex);
		if (c == null) return false;
		return visual >= c.length || c[visual];
	}
	/** Real-picture fallback of the same kind for a blank visual. */
	private int blankFallback(int visual, int terr, boolean isGround) {
		if (terr == Terrain.WATER && isGround) return DungeonTileSheet.WATER;
		if (terr == Terrain.WALL_DECO) return DungeonTileSheet.FLAT_WALL_DECO;
		if (terr == Terrain.BOOKSHELF) return DungeonTileSheet.FLAT_BOOKSHELF;
		if (terr == Terrain.WALL || terr == Terrain.SECRET_DOOR || terr == Terrain.LOCKED_EXIT || terr == Terrain.UNLOCKED_EXIT) return DungeonTileSheet.FLAT_WALL;
		if (DungeonTileSheet.doorTile(terr)) return DungeonTileSheet.FLAT_DOOR_OPEN;
		if (terr == Terrain.HIGH_GRASS || terr == Terrain.FURROWED_GRASS) return DungeonTileSheet.FLAT_HIGH_GRASS;
		if (terr == Terrain.BARRICADE) return DungeonTileSheet.FLAT_BARRICADE;
		if (terr == Terrain.ALCHEMY) return DungeonTileSheet.FLAT_ALCHEMY_POT;
		if (terr == Terrain.STATUE) return DungeonTileSheet.FLAT_STATUE;
		if (terr == Terrain.STATUE_SP) return DungeonTileSheet.FLAT_STATUE_SP;
		if (terr == Terrain.EMPTY_DECO) return 1;
		if (!isGround) return DungeonTileSheet.FLAT_WALL; //walls layer: wall kind
		return 0; //plain floor picture
	}
	/** One-tile ring (fix 2): a wall-layer tile draws only when a neighbour
	 *  is a seen or remembered floor or door tile. No apron behind a room. */
	private boolean touchesSeenFloor(int x, int y, int w, int h) {
		for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) {
			if (dx == 0 && dy == 0) continue;
			int nx = x + dx, ny = y + dy;
			if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue;
			int np = nx + ny * w;
			if (fogTint(np) <= 0f) continue;
			int t = Dungeon.level.map[np];
			if (t == Terrain.WALL || t == Terrain.WALL_DECO || t == Terrain.BOOKSHELF
					|| t == Terrain.SECRET_DOOR || t == Terrain.LOCKED_EXIT || t == Terrain.UNLOCKED_EXIT) continue;
			return true;
		}
		return false;
	}

	private void addLayer(MeshPartBuilder part, MeshPartBuilder sidePart, Tilemap layer, TextureFilm film,
	                      SmartTexture tilesTex, int w, int h, boolean isGround) {
		int[] data = layerData(layer);
		if (data == null) return;

		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				int pos = x + y * w;
				if (pos >= data.length) continue;
				int visual = data[pos];
				if (visual < 0) continue;

				Color fogMul = tileColour(pos);
				if (Math.max(fogMul.r, Math.max(fogMul.g, fogMul.b)) <= 0f) continue;
				//Map-fix 4: never draw a lone slab in the void. A tile with
				//some fog but no lit neighbour within 1 tile is hidden.
				if (!hasLitNeighbour(x, y, w, h)) continue;
				//Depth 6c: nothing outside the room's wall ring, and no
				//unexplored wall block in the dark. A wall-layer tile
				//whose own tile is unseen (fog zero) or whose ground is
				//unseen is skipped; remembered (visited/mapped) tiles
				//in the ring still draw.
				if (!isGround) {
					//Fix 2 (wide south platform): the 2D wall sheets draw a
					//"wall with the floor below it" cell on the tile just
					//INSIDE the south wall (the overhang strip), and the 3D
					//remap turned that strip into a full wall block. South
					//thus had two wall rows (platform) while north had one.
					//Skip side-sheet multi-row cells on floor tiles; the
					//ground layer already draws the floor there. Wall tiles
					//and door tiles keep their cells.
					{
						int terrHere = pos < Dungeon.level.map.length ? Dungeon.level.map[pos] : -1;
						boolean solidWallHere = terrHere == Terrain.WALL || terrHere == Terrain.WALL_DECO
								|| terrHere == Terrain.BOOKSHELF || terrHere == Terrain.SECRET_DOOR
								|| DungeonTileSheet.doorTile(terrHere);
						if (!solidWallHere && visual >= DungeonTileSheet.WALL_OVERHANG) continue;
					}
					if (fogTint(pos) <= 0f) continue;
					//Fix 2 ring: one-tile ring only. The tile must touch a
					//seen or remembered floor or door tile.
					if (!touchesSeenFloor(x, y, w, h)) continue;
				}

				//water visuals (32..47) on the ground layer are animated separately
				if (isGround && visual >= DungeonTileSheet.WATER && visual < DungeonTileSheet.WATER + 16) continue;

				if (!isGround) visual = wallVisualRemap(visual, pos, w, h); //second-pass 1
				//Fix 1: blank or near-blank picture (fully clear or one flat
				//colour) on the main sheet maps to a real picture of the same
				//kind, by terrain. Chasm (24) is a real black pit: kept.
				//Raised sheet sparse cards are intended art: not remapped.
				if (mainSheetPass && visual != 24 && isBlankVisual(tilesTex, visual)) {
					int fb = blankFallback(visual, pos < Dungeon.level.map.length ? Dungeon.level.map[pos] : -1, isGround);
					String key = System.identityHashCode(tilesTex) + ":" + visual;
					if (blankLogged.add(key)) System.err.println("WEBBENCH BLANKVIS visual=" + visual + " fallback=" + fb + " ground=" + isGround);
					visual = fb;
				}
				DungeonTileTable3D.Entry e = DungeonTileTable3D.forVisual(visual);
				if (e.look == DungeonTileTable3D.Look.HOLE) {
					//chasm: no floor, but dark inner sides on the pit walls
					addChasmSides(sidePart, film, tilesTex, data, w, h, x, y, visual);
					continue;
				}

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

				//Part 4 cut-away: a solid wall (BLOCK/COLUMN) between the camera
				//and the hero, the attacked mob, or the tapped tile is built
				//short (a 0.25 stub, like a floor), so what is behind it stays
				//visible. Every other tile keeps its table height, so rooms
				//still read as rooms with solid walls.
				if (!isGround && (e.look == DungeonTileTable3D.Look.BLOCK
						|| e.look == DungeonTileTable3D.Look.COLUMN
						|| e.look == DungeonTileTable3D.Look.PEDESTAL
						|| e.look == DungeonTileTable3D.Look.BARRICADE) && isCutAway(x, y)) {
					height = height * 0.75f; //fix 2: cut wall keeps 3/4 height, close to its neighbours
				}

				//Depth 1: tiny per-tile floor height variation (+/-0.02),
				//deterministic per tile so rebuilds stack the same way.
				if (isGround && e.look == DungeonTileTable3D.Look.FLAT && visual != 32) {
					int seedF = (int) ((x * 2654435761L) ^ (y * 40503L) ^ (visual * 97L));
					float vf = ((seedF & 0xFFFF) / 32768f - 1f) * 0.02f;
					height = Math.max(0.12f, height + vf);
				}
				RectF suv = sideUv(tilesTex, visual, uv);
				//Second-pass 2 bridge: FLOOR_SP next to water keeps its flat
				//floor height and shape; only the plank top striping in
				//addShapedBlock marks it, so it lies level with the floor.
				DungeonTileTable3D.Look useLook = e.look;
				if (isGround && (visual == 4 || visual == 10) && touchesWater(x, y, w, h)) {
					useLook = DungeonTileTable3D.Look.BARRICADE; //marker for flat plank top only
				}
				//Grass fix v2c: raised grass offsets (0-3, 8-11) map to
				//FLOOR/GRASS in the base table; route them to the blade
				//branch so raised grass stands as 3D tufts, not flat cards.
				if (!mainSheetPass && ((visual >= 0 && visual <= 3) || (visual >= 8 && visual <= 11))) {
					useLook = DungeonTileTable3D.Look.GRASSBLADES;
				}
				addShapedBlock(part, sidePart, x, y, height, uv, suv, visual, useLook, fogMul);
			}
		}
	}

	/** Flip a tile's stored 2D fog state to fit the 3D look: tiles the
	 *  player has seen in the 2D sense (discoverable and in hero FOV) must
	 *  read as seen here too. The 2D fog overlay is what makes those tiles
	 *  dim in 2D, but the 3D renderer applies its own light falloff on
	 *  top, so leaving the stored state untouched double-dims them.
	 *  Called only from the web bench right after doors are opened and
	 *  the level is observed; it never touches game logic. */
	public static void flipSeenTilesToVisible() {
		if (Dungeon.level == null) return;
		boolean[] d = Dungeon.level.discoverable;
		if (d == null) return;
		int n = Math.min(d.length, Dungeon.level.heroFOV.length);
		for (int i = 0; i < n; i++) {
			if (d[i] && Dungeon.level.heroFOV[i]) {
				Dungeon.level.visited[i] = true;
				Dungeon.level.mapped[i] = false;
			}
		}
		// (builtW is set by the instance markDirty() call below.)
	}

	/** Mark the mesh dirty so the next rebuildIfNeeded rebuilds it. */
	public void markDirty() {
		builtW = -1;
	}

	/**
	 * Vertex colour for one tile: this tile's contribution to the black
	 * overlay (and blue mapped tint) FogOfWar would lay over it in 2D,
	 * folded with a distance falloff inside the hero's light.
	 *
	 * 2D FogOfWar is binary: visible = no overlay; visited = 0x99/0x77/0x55
	 * black by SPDSettings brightness; mapped = same alphas with 0x193366
	 * (0x193388 at +brightness); unseen = 0xFF black. It gives no gradient:
	 * the game's own light model gives the hero a view radius only
	 * (heroFOV; radius = hero.viewDistance = level viewDistance 8, or
	 * max(Light.DISTANCE=6, ...) while the Light buff is up, see
	 * Dungeon.java). The goal has to be a light radius around the hero:
	 * bright nearby, dark at the edge, moving with the hero (the mesh
	 * already rebuilds on every hero step, lastFogHeroPos). So inside FOV
	 * the same endpoint numbers are interpolated by Chebyshev distance
	 * over the hero's view radius: 1.0 at the hero, down to the visited
	 * value (1 - alpha) at the radius edge. The maximum extra falloff
	 * over the old binary code is second-order (0.2 at the edge) and
	 * cannot make the room darker than the 2D game itself; the floor of
	 * the curve is the visited level, never black. Outside FOV the exact
	 * FogOfWar numbers are used, and unseen tiles are skipped (black void).
	 * Order matches getCellFog: visible, then visited, then mapped.
	 */
	/** How a tile reads in the 3D light: hero-FOV tiles window out to the
	 *  visited tint at the radius edge; visited and mapped tiles keep
	 *  their 2D fog numbers. A tile counts as seen when its stored flag
	 *  is discoverable AND it lies inside the hero's FOV set right now.
	 *  This matches the 2D FogOfWar texture, which darkens a cell by its
	 *  visible/visited/mapped state, and it avoids the black-floor bug:
	 *  tiles the player can see were drawn with fog value 0 (black)
	 *  because their room flag was still false at build time. */
	private Color tileColour(int pos) {
		if (Dungeon.level == null || Dungeon.hero == null) return new Color(1f, 1f, 1f, 1f);
		if (pos < 0 || pos >= Dungeon.level.heroFOV.length) return new Color(1f, 1f, 1f, 1f);
		boolean[] d = Dungeon.level.discoverable;
		boolean seen = d != null && pos < d.length && d[pos] && Dungeon.level.heroFOV[pos];
		int brightness = SPDSettings.brightness();
		float visitedKeep = 1f - ((brightness >= 1 ? 0x55 : 0x77) / 255f);
		if (seen) {
			//TorchHalo source: the Light buff adds its own halo in 2D; here
			//it only widens the radius (already reflected in viewDistance
			//by Dungeon.observe) and warms the colour slightly.
			boolean lit = Dungeon.hero.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Light.class) != null;
			float falloff = lightFalloff(pos, lit);
			//Square the falloff: tiles near the hero stay at full light and
			//only the outer part of the radius dims, so the room reads as a
			//pool of light around the hero instead of a flat dark wash.
			//The floor is still the visited value, never black.
			float f2 = falloff * falloff;
			float k = visitedKeep + (1f - visitedKeep) * Math.min(1f, f2);
			if (lit) return new Color(k, k * 0.93f, k * 0.82f, 1f);
			float pool = 0.18f * Math.max(0f, falloff - 0.25f) / 0.75f;
			float bright = Math.min(1f, k + pool);
			return new Color(bright, bright, bright, 1f);
		}
		if (Dungeon.level.visited[pos]) return new Color(visitedKeep, visitedKeep, visitedKeep, 1f);
		if (seen) return new Color(visitedKeep, visitedKeep, visitedKeep, 1f);
		if (Dungeon.level.mapped[pos]) {
			//0x193366 dark-blue memory tint: out = tile*(1-a) + tint*a
			float a = 1f - visitedKeep;
			float r = (1f - a) + a * (0x19 / 255f),
				  g = (1f - a) + a * (0x33 / 255f),
				  b = (1f - a) + a * (0x66 / 255f);
			return new Color(r, g, b, 1f);
		}
		return new Color(0f, 0f, 0f, 1f);
	}

	/** Keep current for seen checks: seen = any colour above the void. */
	private float fogTint(int pos) {
		Color c = tileColour(pos);
		return Math.max(c.r, Math.max(c.g, c.b));
	}

	/**
	 * Distance falloff 1 at the hero to 0 at the view radius, Chebyshev
	 * distance in tiles, the same metric the game uses for viewDistance.
	 * SacrificialFire blobs, if any, count as extra light sources: tiles
	 * near one fall off from that tile instead of from the hero.
	 */
	private float lightFalloff(int pos, boolean lit) {
		int w = Dungeon.level.width();
		float radius = Math.max(1, Dungeon.hero.viewDistance);
		int hx = Dungeon.hero.pos % w, hy = Dungeon.hero.pos / w;
		int tx = pos % w, ty = pos / w;
		float d = Math.max(Math.abs(tx - hx), Math.abs(ty - hy));
		float f = 1f - d / (radius + 0.5f);
		try {
			if (Dungeon.level.blobs != null) {
				for (Blob b : Dungeon.level.blobs.values()) {
					if (!(b instanceof com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SacrificialFire)) continue;
					for (int cell = 0; cell < Dungeon.level.length(); cell++) {
						if (Blob.volumeAt(cell, b.getClass()) <= 0) continue;
						int bx = cell % w, by = cell / w;
						float bd = Math.max(Math.abs(tx - bx), Math.abs(ty - by));
						float bf = 1f - bd / (radius + 0.5f);
						if (bf > f) f = bf;
					}
				}
			}
		} catch (Exception e) { }
		if (f < 0f) f = 0f;
		if (f > 1f) f = 1f;
		return f;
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


	// ---------- 3D assets pass: voxel actors, textured sides, tile shapes ----------

	//Per-face light (vertex colour only, no shader): top full, south
	//slightly darker, east darker, north/west darkest. Fog multiplies after.
	//Depth pass: one light from the upper left. Tops brightest (1.0),
	//north and west faces mid, south and east faces darkest.
	private static final float SHADE_TOP = 1.00f;
	private static final float SHADE_SOUTH = 0.62f;
	private static final float SHADE_EAST = 0.68f;
	private static final float SHADE_NORTH = 0.88f;
	private static final float SHADE_WEST = 0.82f;
	private static final float FLOOR_TOP = 0.18f; //depth pass 1: floor tiles are 0.18 high blocks
	private static final float WATER_BED = -0.17f; //water fix: bed 0.35 below floor top (0.18)
	private static final float WATER_SURF = -0.09f; //water fix: surface below floor top, above bed

	//Voxel actor cache: key = texture id + frame rect + scaled size + depth.
	//Built once per sprite frame; instances are placed every frame.
	private final SparseArray<Model> voxelCache = new SparseArray<>();
	private Model shadowModel; //depth pass 5: soft dark quad under each actor/item
	private static int depthShadowCount;
	//Side-texture atlas: one 16x16 cell per tile visual, texture id -> Texture.
	private static final IdentityHashMap<SmartTexture, Texture> sideTexCache = new IdentityHashMap<>();
	private static final IdentityHashMap<SmartTexture, RectF[]> sideUvCache = new IdentityHashMap<>();
	//Counters for the report (meshes built, triangles per typical mesh).
	private static int voxelMeshCount;
	private static long voxelTriApprox;

	private RectF sideUv(SmartTexture tex, int visual, RectF topUv) {
		if (tex == null || tex.bitmap == null) return topUv;
		RectF[] cells = sideUvCache.get(tex);
		if (cells == null) {
			cells = buildSideAtlas(tex);
			if (cells == null) {
				//Bug 3: atlas unavailable. If the side material fell back
				//to the main sheet, topUv is correct; otherwise grey cell.
				return sideTexCache.containsKey(tex) ? new RectF(0f, 0f, 16f / 256f, 16f / 256f) : topUv;
			}
			sideUvCache.put(tex, cells);
		}
		if (visual < 0 || visual >= cells.length || cells[visual] == null) {
			//Bug 3: never fall back to topUv on the side part (that UV
			//samples the main sheet while the part is textured with the
			//side atlas, giving black/wrong cells). Use cell 0, which
			//buildSideAtlas now fills stone-grey when empty.
			return new RectF(0f, 0f, 16f / 256f, 16f / 256f);
		}
		return cells[visual];
	}

	/** Build a 256x256 atlas (16x16 grid of 16px cells, one per visual id).
	 *  Each cell is the tile sprite pixels, darkened, with brick row shading. */
	private RectF[] buildSideAtlas(SmartTexture tex) {
		try {
			Pixmap src = tex.bitmap;
			int tw = src.getWidth(), th = src.getHeight();
			if (tw <= 0 || th <= 0) return null;
			if (copyBlank(src)) return null;
			int cols = Math.max(1, tw / 16);
			int rows = Math.max(1, th / 16);
			int atlasCols = 16, atlasRows = 16;
			Pixmap atlas = new Pixmap(atlasCols * 16, atlasRows * 16, Pixmap.Format.RGBA8888);
			atlas.setBlending(Pixmap.Blending.None);
			for (int y = 0; y < atlas.getHeight(); y++)
				for (int x = 0; x < atlas.getWidth(); x++) atlas.drawPixel(x, y, 0x00000000); //fix 1: no flat fill; blank pixels take the fallback picture
			RectF[] cells = new RectF[256];
			int sheetTiles = Math.max(1, cols * rows);
			int count = 256; //bug 3: every visual gets a real cell; source wraps if sheet is smaller
			for (int v = 0; v < count; v++) {
				int sv = v % sheetTiles;
				int sx = (sv % cols) * 16, sy = (sv / cols) * 16;
				int dx0 = (v % atlasCols) * 16, dy0 = (v / atlasCols) * 16;
				for (int y = 0; y < 16; y++) {
					for (int x = 0; x < 16; x++) {
						int px = sx + x, py = sy + y;
						int c = (px < tw && py < th) ? src.getPixel(px, py) : 0x000000FF;
						int a = c & 0xFF; //Pixmap packing is RGBA (0xRRGGBBAA), not ARGB
						if (a < 16) { int fc = src.getPixel(x, y); if ((fc & 0xFF) < 16) fc = 0x3A3630FF; int fr = (fc >>> 24) & 0xFF, fg = (fc >>> 16) & 0xFF, fb = (fc >>> 8) & 0xFF; float ff = 1.0f; if ((y & 4) == 0) ff *= 0.88f; if (y >= 13) ff *= 0.75f; atlas.drawPixel(dx0 + x, dy0 + y, ((int)(fr*ff) << 24) | ((int)(fg*ff) << 16) | ((int)(fb*ff) << 8) | 0xFF); continue; } //fix 1: fallback picture, never flat grey
						int r = (c >>> 24) & 0xFF, g = (c >>> 16) & 0xFF, b = (c >>> 8) & 0xFF;
						float f = 1.0f; //bug 3: sides keep the tile's own brightness; brick bands still shade rows
						if ((y & 4) == 0) f *= 0.88f;
						if (y >= 13) f *= 0.75f;
						if (x == 0 || x == 15) f *= 0.9f;
						int nr = Math.min(255, (int) (r * f)), ng = Math.min(255, (int) (g * f)), nb = Math.min(255, (int) (b * f));
						atlas.drawPixel(dx0 + x, dy0 + y, (nr << 24) | (ng << 16) | (nb << 8) | 0xFF);
					}
				}
				float u0 = dx0 / (float) (atlasCols * 16), v0 = dy0 / (float) (atlasRows * 16);
				float u1 = (dx0 + 16) / (float) (atlasCols * 16), v1 = (dy0 + 16) / (float) (atlasRows * 16);
				cells[v] = new RectF(u0, v0, u1, v1);
			}
			Texture t = new Texture(atlas);
			atlas.dispose();
			t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
			sideTexCache.put(tex, t);
			return cells;
		} catch (Exception e) {
			return null;
		}
	}

	private Texture sideTexture(SmartTexture tex) {
		Texture t = sideTexCache.get(tex);
		if (t != null) return t;
		buildSideAtlas(tex);
		return sideTexCache.get(tex);
	}

	private void quadUV(MeshPartBuilder part,
	                    float x1, float y1, float z1, float x2, float y2, float z2,
	                    float x3, float y3, float z3, float x4, float y4, float z4,
	                    float nx, float ny, float nz, RectF uv, Color col) {
		if (part == null) return; //cleanup fix: side/top passes split into own meshes
		short i1 = part.vertex(x1, y1, z1, nx, ny, nz, uv.left, uv.top, col.r, col.g, col.b, col.a);
		short i2 = part.vertex(x2, y2, z2, nx, ny, nz, uv.right, uv.top, col.r, col.g, col.b, col.a);
		short i3 = part.vertex(x3, y3, z3, nx, ny, nz, uv.right, uv.bottom, col.r, col.g, col.b, col.a);
		short i4 = part.vertex(x4, y4, z4, nx, ny, nz, uv.left, uv.bottom, col.r, col.g, col.b, col.a);
		part.rect(i1, i2, i3, i4);
	}

	private void voxQuad(MeshPartBuilder part,
	                     float x0, float y0, float x1, float y1, float z,
	                     float nx, float ny, float nz,
	                     float u0, float v0, float u1, float v1, Color col) {
		short i1 = part.vertex(x0, y0, z, nx, ny, nz, u0, v1, col.r, col.g, col.b, col.a);
		short i2 = part.vertex(x1, y0, z, nx, ny, nz, u1, v1, col.r, col.g, col.b, col.a);
		short i3 = part.vertex(x1, y1, z, nx, ny, nz, u1, v0, col.r, col.g, col.b, col.a);
		short i4 = part.vertex(x0, y1, z, nx, ny, nz, u0, v0, col.r, col.g, col.b, col.a);
		part.rect(i1, i2, i3, i4);
	}

	/** Side face of one voxel pixel: a quad spanning the full depth
	 *  (-hd..+hd) along one silhouette edge, textured with the pixel. */
	private void voxSideQuad(MeshPartBuilder part,
	                     float ex0, float ey0, float ex1, float ey1, float hd,
	                     float nx, float ny, float nz,
	                     float u0, float v0, float u1, float v1, Color col) {
		short i1, i2, i3, i4;
		if (nz == 0f && nx == 0f) { //top/bottom edge: quad in XZ at fixed y
			i1 = part.vertex(ex0, ey0, -hd, nx, ny, nz, u0, v1, col.r, col.g, col.b, col.a);
			i2 = part.vertex(ex1, ey1, -hd, nx, ny, nz, u1, v1, col.r, col.g, col.b, col.a);
			i3 = part.vertex(ex1, ey1, hd, nx, ny, nz, u1, v0, col.r, col.g, col.b, col.a);
			i4 = part.vertex(ex0, ey0, hd, nx, ny, nz, u0, v0, col.r, col.g, col.b, col.a);
		} else { //left/right edge: quad in YZ at fixed x
			i1 = part.vertex(ex0, ey0, -hd, nx, ny, nz, u0, v1, col.r, col.g, col.b, col.a);
			i2 = part.vertex(ex1, ey1, -hd, nx, ny, nz, u1, v1, col.r, col.g, col.b, col.a);
			i3 = part.vertex(ex1, ey1, hd, nx, ny, nz, u1, v0, col.r, col.g, col.b, col.a);
			i4 = part.vertex(ex0, ey0, hd, nx, ny, nz, u0, v0, col.r, col.g, col.b, col.a);
		}
		part.rect(i1, i2, i3, i4);
	}

	/**
	 * Build a voxel-relief mesh for one sprite frame. Each opaque pixel
	 * (after 2x downsample on large frames) becomes a small block: front
	 * face at +depth/2 textured with that pixel, back face at -depth/2,
	 * and side quads only on the silhouette edge, so count stays small.
	 * Returns null when the frame has no visible pixels (flat card fallback).
	 */
	private Model voxelModel(SmartTexture tex, RectF frame, float wTiles, float hTiles,
	                         float depthTiles, Color tint) {
		if (tex == null || tex.bitmap == null) return null;
		String key = "vox:" + System.identityHashCode(tex) + ":" + frame.left + "," + frame.top
			+ "," + frame.right + "," + frame.bottom + ":" + wTiles + "x" + hTiles + ":" + depthTiles
			+ ":" + tint.r + "," + tint.g + "," + tint.b + "," + tint.a;
		int id = key.hashCode();
		Model cached = voxelCache.get(id);
		if (cached != null) return cached;

		Pixmap src = tex.bitmap;
		int tw = src.getWidth(), th = src.getHeight();
		int fx0 = (int) (frame.left * tw), fy0 = (int) (frame.top * th);
		int fx1 = (int) (frame.right * tw), fy1 = (int) (frame.bottom * th);
		int fw = fx1 - fx0, fh = fy1 - fy0;
		if (fw <= 0 || fh <= 0) return null;
		if (copyBlank(src)) return null;

		//Depth pass 5: cubes about 0.04 tiles wide where the frame allows.
		//gw targets wTiles/0.04 columns (min step 1). Horizontal runs of
		//the same rough pixel colour merge into one front quad, so a
		//hero is a few hundred quads, not thousands, and every source
		//pixel cell keeps its own colour on its sides.
		int step = 1;
		if (fw > 1 && wTiles > 0f) {
			float want = wTiles / 0.04f;
			if (want > 8f) step = Math.max(1, Math.round(fw / want));
		}
		if ((fw > 32 || fh > 32) && step < 2) step = 2;
		boolean[] opaque = null;
		int[] cellPx = null; //depth pass 5: sampled RGBA per grid cell, for run merging
		int gw = 0, gh = 0, opaqueCount = 0;
		for (int attempt = 0; attempt < 2; attempt++) {
			gw = (fw + step - 1) / step; gh = (fh + step - 1) / step;
			opaque = new boolean[gw * gh];
			cellPx = new int[gw * gh];
			opaqueCount = 0;
			for (int gy = 0; gy < gh; gy++) {
				for (int gx = 0; gx < gw; gx++) {
					int sx = fx0 + gx * step, sy = fy0 + gy * step;
					int c = src.getPixel(Math.min(sx, tw - 1), Math.min(sy, th - 1));
					cellPx[gy * gw + gx] = c;
					if ((c & 0xFF) >= 40) { opaque[gy * gw + gx] = true; opaqueCount++; } //RGBA packing: alpha is the low byte
				}
			}
			if (opaqueCount >= 3 || step == 1) break;
			step = 1;
		}
		if (opaqueCount < 3) return null;

		Texture gdxTex = gdxTexture(tex);
		if (gdxTex == null) return null;
		Material mat = new Material(
			TextureAttribute.createDiffuse(gdxTex),
			ColorAttribute.createDiffuse(Color.WHITE),
			new BlendingAttribute(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA),
			IntAttribute.createCullFace(0));
		VertexAttributes attrs = new VertexAttributes(
			VertexAttribute.Position(), VertexAttribute.Normal(),
			VertexAttribute.TexCoords(0), VertexAttribute.ColorUnpacked());
		ModelBuilder mb = new ModelBuilder();
		mb.begin();
		MeshPartBuilder part = mb.part("voxel", GL20.GL_TRIANGLES, attrs, mat);

		float cw = wTiles / gw, ch = hTiles / gh;
		float hd = depthTiles / 2f;
		float uStep = step / (float) tw, vStep = step / (float) th;
		long tris = 0;
		for (int gy = 0; gy < gh; gy++) {
			for (int gx = 0; gx < gw; gx++) {
				if (!opaque[gy * gw + gx]) continue;
				float x0 = -wTiles / 2f + gx * cw, x1 = x0 + cw;
				float y1 = hTiles - gy * ch, y0 = y1 - ch;
				float u0 = (fx0 + gx * step) / (float) tw, u1 = u0 + uStep;
				float v0 = (fy0 + gy * step) / (float) th, v1 = v0 + vStep;
				Color front = tint;
				//Depth pass 5: front faces merge horizontally over runs
				//with the same rough colour (top bits of RGBA). Each cell
				//still gets its silhouette sides below, so the merged
				//front keeps full 3D thickness on every cube edge.
				int runEnd = gx;
				int c0 = cellPx[gy * gw + gx];
				while (runEnd + 1 < gw && opaque[gy * gw + runEnd + 1]
						&& ((cellPx[gy * gw + runEnd + 1] >>> 4) == (c0 >>> 4))) runEnd++;
				if (runEnd > gx) {
					float rx1 = -wTiles / 2f + (runEnd + 1) * cw;
					float ru1 = (fx0 + (runEnd + 1) * step) / (float) tw;
					voxQuad(part, x0, y0, rx1, y1, hd, 0f, 0f, 1f, u0, v0, ru1, v1, front); tris += 2;
				} else {
					voxQuad(part, x0, y0, x1, y1, hd, 0f, 0f, 1f, u0, v0, u1, v1, front); tris += 2;
				}
				if (gy == 0 || !opaque[(gy - 1) * gw + gx]) {
					voxSideQuad(part, x0, y1, x1, y1, hd, 0f, 1f, 0f, u0, v0, u1, v1, shade(front, SHADE_TOP)); tris += 2;
				}
				//No underside quad: the camera is always above the floor, so a
				//downward-facing quad is never seen from the front. Without this
				//skip, a thin silhouette part (the rat's tail) gets a full-depth
				//plank under it that shows from above as a solid box.
				if (gx == 0 || !opaque[gy * gw + gx - 1]) {
					voxSideQuad(part, x0, y0, x0, y1, hd, -1f, 0f, 0f, u0, v0, u1, v1, shade(front, SHADE_WEST)); tris += 2;
				}
				if (gx == gw - 1 || !opaque[gy * gw + gx + 1]) {
					voxSideQuad(part, x1, y0, x1, y1, hd, 1f, 0f, 0f, u0, v0, u1, v1, shade(front, SHADE_EAST)); tris += 2;
				}
			}
		}
		Model model = mb.end();
		voxelCache.put(id, model);
		voxelMeshCount++;
		voxelTriApprox += tris;
		return model;
	}

	private static float voxelDepthForItem(Item item) {
		//Grass/item volume fix: every floor item is at least 0.25 tile deep.
		if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Whip) return 0.26f;
		if (item instanceof Spear || item instanceof Glaive) return 0.30f;
		if (item instanceof Greataxe || item instanceof Greatsword) return 0.38f;
		if (item instanceof MeleeWeapon) return 0.32f;
		if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon) return 0.26f;
		if (item instanceof MagesStaff || item instanceof Quarterstaff) return 0.34f;
		if (item instanceof Wand) return 0.28f;
		if (item instanceof Armor) return 0.42f;
		if (item instanceof Potion) return 0.42f;
		if (item instanceof Ring) return 0.26f;
		if (item instanceof Scroll) return 0.26f;
		if (item instanceof Food) return 0.36f;
		return 0.32f;
	}

	private Model voxelHeapModel(Heap heap, Image sprite, RectF frame, float wTiles, float hTiles) { //depth pass 5: deeper bodies
		Item item = null;
		try { item = heap != null ? heap.peek() : null; } catch (Exception ignored) { }
		float depth;
		switch (heap != null ? heap.type : Heap.Type.HEAP) {
			case CHEST: case LOCKED_CHEST: case CRYSTAL_CHEST: depth = 0.42f; break;
			case TOMB: depth = 0.36f; break;
			case SKELETON: case REMAINS: depth = 0.28f; break;
			default: depth = voxelDepthForItem(item); break;
		}
		return voxelModel(sprite.texture, frame, wTiles, hTiles, depth, spriteDiffuse(sprite));
	}




	private boolean touchesWater(int x, int y, int w, int h) {
		int[][] dirs = new int[][]{{0,-1},{0,1},{-1,0},{1,0}};
		for (int[] d : dirs) {
			int nx = x + d[0], ny = y + d[1];
			if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue;
			if (Dungeon.level.map[nx + ny * w] == Terrain.WATER) return true;
		}
		return false;
	}

	private boolean hasLitNeighbour(int x, int y, int w, int h) {
		for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) {
			if (dx == 0 && dy == 0) continue;
			int nx = x + dx, ny = y + dy;
			if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue;
			if (fogTint(nx + ny * w) > 0f) return true;
		}
		return false;
	}

	/** Chasm pit walls: for each HOLE tile, draw dark side quads on edges
	 *  that touch a non-hole neighbour. No floor is drawn. Side texture is
	 *  the neighbour tile's side cell, darkened hard so the pit reads deep. */
	private void addChasmSides(MeshPartBuilder sidePart, TextureFilm film, SmartTexture tilesTex,
	                           int[] data, int w, int h, int x, int y, int visual) {
		if (sidePart == null) return;
		float x0 = x * TILE, x1 = (x + 1) * TILE;
		float z0 = y * TILE, z1 = (y + 1) * TILE;
		float pitDepth = 1.2f;
		//neighbours: N (y-1), S (y+1), W (x-1), E (x+1)
		int[][] dirs = new int[][]{{0, -1}, {0, 1}, {-1, 0}, {1, 0}};
		for (int[] d : dirs) {
			int nx = x + d[0], ny = y + d[1];
			if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue;
			int npos = nx + ny * w;
			if (npos >= data.length) continue;
			int nv = data[npos];
			if (nv < 0) continue;
			DungeonTileTable3D.Entry ne = DungeonTileTable3D.forVisual(nv);
			if (ne.look == DungeonTileTable3D.Look.HOLE) continue;
			RectF nuv = film.get(nv);
			if (nuv == null) continue;
			RectF suv = sideUv(tilesTex, nv, nuv);
			Color fog = tileColour(npos);
			if (Math.max(fog.r, Math.max(fog.g, fog.b)) <= 0f) continue;
			Color dark = shade(new Color(fog.r * 0.35f, fog.g * 0.35f, fog.b * 0.4f, 1f), 0.6f);
			if (d[1] == -1) { //north wall of pit: inner face looks south (+z)
				quadUV(sidePart, x0, -pitDepth, z0, x1, -pitDepth, z0, x1, 0f, z0, x0, 0f, z0,
					0f, 0f, 1f, suv, dark);
			} else if (d[1] == 1) { //south wall: inner face looks north (-z)
				quadUV(sidePart, x1, -pitDepth, z1, x0, -pitDepth, z1, x0, 0f, z1, x1, 0f, z1,
					0f, 0f, -1f, suv, dark);
			} else if (d[0] == -1) { //west wall: inner face looks east (+x)
				quadUV(sidePart, x0, -pitDepth, z1, x0, -pitDepth, z0, x0, 0f, z0, x0, 0f, z1,
					1f, 0f, 0f, suv, dark);
			} else { //east wall: inner face looks west (-x)
				quadUV(sidePart, x1, -pitDepth, z0, x1, -pitDepth, z1, x1, 0f, z1, x1, 0f, z0,
					-1f, 0f, 0f, suv, dark);
			}
		}
	}

	/** A block built from the tile's own pixels: top textured with the tile
	 *  UV, sides textured from the side atlas cell for this visual, fog
	 *  multiplied on every face, per-face shade from vertex colour.
	 *  Shapes by look: BLOCK full box; COLUMN inset box with a cap slab;
	 *  PEDESTAL short inset box with a wide cap; BARRICADE low wide box;
	 *  STAIRS three rising steps southward; DOOR frame posts + lintel with
	 *  an open doorway; GRASSBLADES ground slab plus crossed blade cards. */
	private void addShapedBlock(MeshPartBuilder part, MeshPartBuilder sidePart,
	                            int tx, int ty, float height, RectF uv, RectF sideUvRect,
	                            int visual, DungeonTileTable3D.Look look, Color fogMul) {
		float x0 = tx * TILE, x1 = (tx + 1) * TILE;
		float z0 = ty * TILE, z1 = (ty + 1) * TILE;
		float yTop = height, yBot = 0f;
		Color topCol = shade(fogMul, SHADE_TOP);
		Color southCol = shade(fogMul, SHADE_SOUTH);
		Color eastCol = shade(fogMul, SHADE_EAST);
		Color northCol = shade(fogMul, SHADE_NORTH);
		Color westCol = shade(fogMul, SHADE_WEST);

		if (look == DungeonTileTable3D.Look.DOOR) {
			//threshold floor (textured top, fog)
			quadUV(part, x0, yBot, z0, x0, yBot, z1, x1, yBot, z1, x1, yBot, z0,
				0f, 1f, 0f, uv, topCol);
			//two side posts (textured sides) leaving an open doorway
			float postW = 0.18f;
			float mh = Math.max(height, 0.55f);
			//left post
			quadUV(sidePart, x0, yBot, z1, x0 + postW, yBot, z1, x0 + postW, mh, z1, x0, mh, z1,
				0f, 0f, 1f, sideUvRect, southCol);
			quadUV(sidePart, x0 + postW, yBot, z1, x0 + postW, yBot, z0, x0 + postW, mh, z0, x0 + postW, mh, z1,
				1f, 0f, 0f, sideUvRect, eastCol);
			quadUV(sidePart, x0, yBot, z0, x0, yBot, z1, x0, mh, z1, x0, mh, z0,
				-1f, 0f, 0f, sideUvRect, westCol);
			//right post
			quadUV(sidePart, x1 - postW, yBot, z1, x1, yBot, z1, x1, mh, z1, x1 - postW, mh, z1,
				0f, 0f, 1f, sideUvRect, southCol);
			quadUV(sidePart, x1, yBot, z0, x1, yBot, z1, x1, mh, z1, x1, mh, z0,
				1f, 0f, 0f, sideUvRect, eastCol);
			quadUV(sidePart, x1 - postW, yBot, z0, x1 - postW, yBot, z1, x1 - postW, mh, z1, x1 - postW, mh, z0,
				-1f, 0f, 0f, sideUvRect, westCol);
			//lintel across the top (open doorway below it)
			float lintelY0 = mh * 0.72f;
			quadUV(sidePart, x0, lintelY0, z1, x1, lintelY0, z1, x1, mh, z1, x0, mh, z1,
				0f, 0f, 1f, sideUvRect, southCol);
			quadUV(part, x0, mh, z0, x0, mh, z1, x1, mh, z1, x1, mh, z0,
				0f, 1f, 0f, uv, topCol);
			return;
		}

		if (look == DungeonTileTable3D.Look.STAIRS) {
			//three visible steps rising to the north (-z is up the stairs)
			int steps = 3;
			for (int s = 0; s < steps; s++) {
				float sz0 = z0 + s * (TILE / steps), sz1 = sz0 + TILE / steps;
				float sy = yTop * (1f - (float) s / steps) * 0.85f + yTop * 0.15f;
				//step top (textured)
				quadUV(part, x0, sy, sz0, x0, sy, sz1, x1, sy, sz1, x1, sy, sz0,
					0f, 1f, 0f, uv, topCol);
				//step riser (south face, textured side)
				if (s > 0) {
					float prevY = yTop * (1f - (float) (s - 1) / steps) * 0.85f + yTop * 0.15f;
					quadUV(sidePart, x0, prevY, sz0, x1, prevY, sz0, x1, sy, sz0, x0, sy, sz0,
						0f, 0f, 1f, sideUvRect, southCol);
				}
			}
			//east/west cheeks
			quadUV(sidePart, x1, yBot, z0, x1, yBot, z1, x1, yTop, z1, x1, yTop, z0,
				1f, 0f, 0f, sideUvRect, eastCol);
			quadUV(sidePart, x0, yBot, z1, x0, yBot, z0, x0, yTop, z0, x0, yTop, z1,
				-1f, 0f, 0f, sideUvRect, westCol);
			return;
		}

		if (look == DungeonTileTable3D.Look.GRASSBLADES) {
			//Grass void fix: grass obeys the same rule as mobs and items.
			//It draws only on a seen or remembered floor tile (fog > 0),
			//and only in the ground (main sheet) pass, where the stone
			//slab under it is drawn in the same pass. The raised pass
			//skips grass: its fog gate allowed blades over the black
			//void with no tile under them.
			{
				int gpos = tx + ty * Dungeon.level.width();
				int gt = gpos < Dungeon.level.map.length ? Dungeon.level.map[gpos] : -1;
				//Ground pass: the tile's own stone is drawn in the same call.
				//The tile must be seen or remembered (fog > 0) and must be a
				//floor-like tile, so no grass draws in the void.
				boolean seenFloor = fogTint(gpos) > 0f && gt != Terrain.WALL && gt != Terrain.WALL_DECO
						&& gt != Terrain.BOOKSHELF && gt != Terrain.WATER && gt != Terrain.CHASM;
				boolean raisedPass = !mainSheetPass;
				//Raised pass (visuals 0-3/8-11 on the small sheet): draw
				//blades only when the ground pass drew this tile's stone.
				//Ground grass is the 122/123 family only (see the ground
				//tilemap), so a seen ground tile with no ground grass
				//visual still has its stone: require fog > 0 and a lit
				//neighbour, which is exactly the ground pass gate.
				if (raisedPass) seenFloor = seenFloor && tileColour(gpos) != null
						&& Math.max(tileColour(gpos).r, Math.max(tileColour(gpos).g, tileColour(gpos).b)) > 0f;
				if (!seenFloor) {
					if (grassSkipLogged.add("s" + visual + ":" + mainSheetPass + ":" + seenFloor))
						System.err.println("WEBBENCH GRASSSKIP visual=" + visual + " mainSheet=" + mainSheetPass + " seenFloor=" + seenFloor);
					return;
				}
				grassDrawnCount++;
			}
			//Log once per visual id that this branch runs, then build the tufts.
			if (grassLogged.add("v" + visual + ":" + mainSheetPass)) System.err.println("WEBBENCH GRASSLOG visual=" + visual + " mainSheet=" + mainSheetPass + " drawn=" + grassDrawnCount);
			float groundY = FLOOR_TOP;
			RectF stoneUv = new RectF(0f, 0f, 1f / 16f, 1f / 16f);
			//Stone slab under the tuft (the old beige patch was the stone
			//picture at full fog tint; the slab top takes the tile's own
			//top colour so the floor reads as stone, and the soft shadow
			//under the blades replaces the beige patch).
			quadUV(part, x0, groundY - 0.01f, z0, x0, groundY - 0.01f, z1, x1, groundY - 0.01f, z1, x1, groundY - 0.01f, z0, 0f, 1f, 0f, stoneUv, topCol);
			quadUV(sidePart, x0, yBot, z1, x1, yBot, z1, x1, groundY, z1, x0, groundY, z1,
				0f, 0f, 1f, sideUvRect, southCol);
			//soft dark shadow spot at the base of the tuft
			quadUV(part, x0 + 0.20f, groundY + 0.006f, z0 + 0.20f, x0 + 0.20f, groundY + 0.006f, z1 - 0.20f, x1 - 0.20f, groundY + 0.006f, z1 - 0.20f, x1 - 0.20f, groundY + 0.006f, z0 + 0.20f, 0f,1f,0f, stoneUv, shade(fogMul, 0.30f));			int terrHere = (tx + ty * Dungeon.level.width()) < Dungeon.level.map.length ? Dungeon.level.map[tx + ty * Dungeon.level.width()] : -1;
			boolean furrowed = terrHere == Terrain.FURROWED_GRASS || visual == 67 || visual == 70 || visual == 123 || visual == 126;
			if (furrowed) {
				Color soil = shade(fogMul, 0.55f);
				for (int rI = 0; rI < 2; rI++) {
					float rz = z0 + 0.30f + rI * 0.40f;
					quadUV(part, x0 + 0.06f, groundY + 0.025f, rz - 0.03f, x0 + 0.06f, groundY + 0.025f, rz + 0.03f, x1 - 0.06f, groundY + 0.025f, rz + 0.03f, x1 - 0.06f, groundY + 0.025f, rz - 0.03f, 0f,1f,0f, stoneUv, soil);
					quadUV(sidePart, x0 + 0.06f, groundY, rz + 0.03f, x1 - 0.06f, groundY, rz + 0.03f, x1 - 0.06f, groundY + 0.025f, rz + 0.03f, x0 + 0.06f, groundY + 0.025f, rz + 0.03f, 0f,0f,1f, sideUvRect, shade(soil, SHADE_SOUTH));
				}
			}
			//solid blade colour: the whole-cell grass texture paints slabs
			//(this sheet's grass cells are mostly mossy stone, opaque 256).
			//Colour comes from the green pixels of this tile's own cell.
			Color bladeSolid = grassBladeColour(uv);
			RectF bladeUv = grassBladeUv(uv);
			Color bladeAvg = sampleBladeColour(uv);
			float lum = bladeAvg != null ? Math.min(1.15f, Math.max(0.55f, (bladeAvg.r + bladeAvg.g + bladeAvg.b) / 3f * 1.6f)) : 0.9f;
			float baseY = groundY;
			int seedG = (tx * 73856093) ^ (ty * 19349663) ^ (visual * 83492791);
			int blades = furrowed ? 12 : 14;
			for (int t = 0; t < blades; t++) {
				int ss = seedG + t * 40503 + t * t * 97;
				float gx = x0 + 0.14f + (((ss >>> 3) & 0xFF) / 255f) * 0.72f;
				float gz = z0 + 0.14f + (((ss >>> 11) & 0xFF) / 255f) * 0.72f;
				float th = 0.42f + (((ss >>> 5) & 0x3F) / 63f) * 0.42f; //varied heights 0.42..0.84
				float th2 = th;
				float tw2 = 0.018f + (((ss >>> 13) & 0x1F) / 31f) * 0.016f; //half width 0.018..0.034: narrow blade, gaps between blades
				float leanX = ((((ss >>> 17) & 0xFF) / 255f) - 0.5f) * 0.24f;
				float leanZ = ((((ss >>> 19) & 0xFF) / 255f) - 0.5f) * 0.24f;
				float y1t = baseY + th;
				//per-blade shade from the darker green pixels of this tile:
				//some blades darker, some lighter, none a flat bright fill.
				float tone = 0.65f + (((ss >>> 7) & 0xF) / 15f) * 0.55f; //0.65..1.20
				Color tc = bladeSolid != null ? shade(bladeSolid, tone) : shade(fogMul, lum * tone);
				if (bladeSolid != null) { tc.r *= fogMul.r; tc.g *= fogMul.g; tc.b *= fogMul.b; }
				//keep the tile's own green ratio; only a small lift so dark
				//blades still read against dark stone.
				tc.r = Math.min(tc.r * 1.15f, 1f); tc.g = Math.min(tc.g * 1.25f, 1f); tc.b = Math.min(tc.b * 1.10f, 1f);
				float bx0 = gx - tw2, bx1 = gx + tw2, bz0 = gz - tw2, bz1 = gz + tw2;
				float tipX = gx + leanX, tipZ = gz + leanZ;
				float q = 0.002f; //near-pointed tip
				quadUV(part, bx0, baseY, bz1, bx1, baseY, bz1, tipX + q, y1t, tipZ + q, tipX - q, y1t, tipZ + q, 0f,0f,1f, bladeUv, shade(tc, SHADE_SOUTH));
				quadUV(part, bx1, baseY, bz0, bx0, baseY, bz0, tipX - q, y1t, tipZ - q, tipX + q, y1t, tipZ - q, 0f,0f,-1f, bladeUv, shade(tc, SHADE_NORTH));
				quadUV(part, bx1, baseY, bz1, bx1, baseY, bz0, tipX + q, y1t, tipZ - q, tipX + q, y1t, tipZ + q, 1f,0f,0f, bladeUv, shade(tc, SHADE_EAST));
				quadUV(part, bx0, baseY, bz0, bx0, baseY, bz1, tipX - q, y1t, tipZ + q, tipX - q, y1t, tipZ - q, -1f,0f,0f, bladeUv, shade(tc, SHADE_WEST));
				quadUV(part, tipX - q, y1t, tipZ - q, tipX - q, y1t, tipZ + q, tipX + q, y1t, tipZ + q, tipX + q, y1t, tipZ - q, 0f,1f,0f, bladeUv, shade(tc, SHADE_TOP));
			}
			return;
		}

		//Second-pass 2 bridge: flat planks level with the floor, as in
		//the old flat build. Thin slab top only, plank gaps by shade;
		//no raised sides and no rails.
		if ((visual == 4 || visual == 10) && look == DungeonTileTable3D.Look.BARRICADE) {
			//Depth 3: real planks. Four separate strips across the tile,
			//small gaps between them, tiny height steps, edge sides on
			//every strip, sitting level with the floor (0.18) or 0.02
			//above. No box, no rails.
			float baseH = FLOOR_TOP + 0.02f;
			int seedP = (tx * 73856093) ^ (ty * 19349663) ^ (visual * 83492791);
			for (int k = 0; k < 4; k++) {
				int ss = seedP + k * 40503;
				float step = (((ss & 0xFF) / 255f) - 0.5f) * 0.02f; //+/-0.01 steps
				float ph = baseH + step;
				float gap = 0.035f;
				float sz0 = z0 + k * 0.25f + gap * 0.5f, sz1 = sz0 + 0.25f - gap;
				float px0 = x0 + 0.03f, px1 = x1 - 0.03f;
				float v0 = uv.top + (uv.bottom - uv.top) * k / 4f;
				float v1 = uv.top + (uv.bottom - uv.top) * (k + 1) / 4f;
				RectF puv = new RectF(uv.left, v0, uv.right, v1);
				Color pc = shade(fogMul, 1.0f - (((ss >>> 4) & 0xF) / 15f) * 0.18f);
				quadUV(part, px0, ph, sz0, px0, ph, sz1, px1, ph, sz1, px1, ph, sz0, 0f,1f,0f, puv, pc);
				//edge sides down to the water bed line
				float eBot = WATER_BED + 0.05f;
				quadUV(sidePart, px0, eBot, sz1, px1, eBot, sz1, px1, ph, sz1, px0, ph, sz1, 0f,0f,1f, sideUvRect, shade(pc, SHADE_SOUTH));
				quadUV(sidePart, px1, eBot, sz0, px0, eBot, sz0, px0, ph, sz0, px1, ph, sz0, 0f,0f,-1f, sideUvRect, shade(pc, SHADE_NORTH));
				quadUV(sidePart, px1, eBot, sz1, px1, eBot, sz0, px1, ph, sz0, px1, ph, sz1, 1f,0f,0f, sideUvRect, shade(pc, SHADE_EAST));
				quadUV(sidePart, px0, eBot, sz0, px0, eBot, sz1, px0, ph, sz1, px0, ph, sz0, -1f,0f,0f, sideUvRect, shade(pc, SHADE_WEST));
			}
			return;
		}

		//Depth 1: floor tiles are low stone blocks with a grout seam.
		if (look == DungeonTileTable3D.Look.FLAT && mainSheetPass) {
			float seam = 0.045f;
			float fx0 = x0 + seam, fx1 = x1 - seam, fz0 = z0 + seam, fz1 = z1 - seam;
			//dark grout bed under the seam gap (visible only in the gap)
			Color grout = shade(fogMul, 0.45f);
			quadUV(part, fx0, yTop - 0.03f, fz0, fx0, yTop - 0.03f, fz1, fx1, yTop - 0.03f, fz1, fx1, yTop - 0.03f, fz0, 0f,1f,0f, uv, grout);
			quadUV(part, fx0, yTop, fz0, fx0, yTop, fz1, fx1, yTop, fz1, fx1, yTop, fz0, 0f,1f,0f, uv, topCol);
			quadUV(sidePart, fx0, yBot, fz1, fx1, yBot, fz1, fx1, yTop, fz1, fx0, yTop, fz1, 0f,0f,1f, sideUvRect, southCol);
			quadUV(sidePart, fx1, yBot, fz0, fx0, yBot, fz0, fx0, yTop, fz0, fx1, yTop, fz0, 0f,0f,-1f, sideUvRect, northCol);
			quadUV(sidePart, fx1, yBot, fz1, fx1, yBot, fz0, fx1, yTop, fz0, fx1, yTop, fz1, 1f,0f,0f, sideUvRect, eastCol);
			quadUV(sidePart, fx0, yBot, fz0, fx0, yBot, fz1, fx0, yTop, fz1, fx0, yTop, fz0, -1f,0f,0f, sideUvRect, westCol);
			return;
		}
		//BOX-like shapes: BLOCK, COLUMN (inset + cap), PEDESTAL (inset + wide cap),
		//BARRICADE (low, slightly inset), FLAT (thin slab, full footprint).
		float inset = 0f;
		float capOver = 0f;
		float capThick = 0f;
		if (look == DungeonTileTable3D.Look.COLUMN) { inset = 0.24f; capOver = 0.08f; capThick = 0.10f; }
		else if (look == DungeonTileTable3D.Look.PEDESTAL) { inset = 0.20f; capOver = 0.12f; capThick = 0.12f; }
		else if (look == DungeonTileTable3D.Look.BARRICADE) { inset = 0.06f; }
		float bx0 = x0 + inset, bx1 = x1 - inset, bz0 = z0 + inset, bz1 = z1 - inset;
		float bodyTop = (capThick > 0f) ? (yTop - capThick) : yTop;
		//top (textured, fog, brightest)
		float tx0 = bx0 - capOver, tx1 = bx1 + capOver, tz0 = bz0 - capOver, tz1 = bz1 + capOver;
		quadUV(part, tx0, yTop, tz0, tx0, yTop, tz1, tx1, yTop, tz1, tx1, yTop, tz0,
			0f, 1f, 0f, uv, topCol);
		//four sides (side atlas texture, fog, per-face shade)
		quadUV(sidePart, bx0, yBot, bz1, bx1, yBot, bz1, bx1, bodyTop, bz1, bx0, bodyTop, bz1,
			0f, 0f, 1f, sideUvRect, southCol);
		quadUV(sidePart, bx1, yBot, bz0, bx0, yBot, bz0, bx0, bodyTop, bz0, bx1, bodyTop, bz0,
			0f, 0f, -1f, sideUvRect, northCol);
		quadUV(sidePart, bx1, yBot, bz1, bx1, yBot, bz0, bx1, bodyTop, bz0, bx1, bodyTop, bz1,
			1f, 0f, 0f, sideUvRect, eastCol);
		quadUV(sidePart, bx0, yBot, bz0, bx0, yBot, bz1, bx0, bodyTop, bz1, bx0, bodyTop, bz0,
			-1f, 0f, 0f, sideUvRect, westCol);
		if (capThick > 0f) {
			//cap underside lip on south face (textured side)
			quadUV(sidePart, tx0, bodyTop, tz1, tx1, bodyTop, tz1, tx1, yTop, tz1, tx0, yTop, tz1,
				0f, 0f, 1f, sideUvRect, southCol);
			quadUV(sidePart, tx1, bodyTop, tz0, tx1, bodyTop, tz1, tx1, yTop, tz1, tx1, yTop, tz0,
				1f, 0f, 0f, sideUvRect, eastCol);
		}
	}

	/**
	 * Side colour for a tile: sample the tile's own pixels and average the
	 * opaque ones. Falls back to a darkened version of the average, never
	 * to flat grey, so a wall side always reads as belonging to its tile.
	 */
	private Color sideColour(SmartTexture tex, RectF uv, int visual) {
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


	/** Average colour of the opaque pixels in one tile cell of the
	 *  current pass sheet; null when the cell is clear (sparse art).
	 *  Reads the pixmap directly so the side-colour cache (keyed by
	 *  visual only) is never poisoned across sheets. */

	//Grass fix v2b: solid blade colour from the green pixels of this
	//tile's own cell (furrowed soil cells have none: brown fallback).
	private Color grassBladeColour(RectF uvOf) {
		try {
			SmartTexture st = TextureCache.get(mainSheetPass ? Dungeon.level.tilesTex() : Assets.Environment.RAISED_TERRAIN);
			if (st == null || st.bitmap == null || uvOf == null) return null;
			Pixmap pm = st.bitmap;
			int x0 = (int) (uvOf.left * pm.getWidth()), y0 = (int) (uvOf.top * pm.getHeight());
			int x1 = (int) (uvOf.right * pm.getWidth()), y1 = (int) (uvOf.bottom * pm.getHeight());
			long r = 0, g = 0, b = 0, n = 0;
			for (int yy = y0; yy < y1; yy++) for (int xx = x0; xx < x1; xx++) {
				if (xx < 0 || yy < 0 || xx >= pm.getWidth() || yy >= pm.getHeight()) continue;
				int px = pm.getPixel(xx, yy);
				if ((px & 0xFF) < 40) continue;
				int rr = (px >>> 24) & 0xFF, gg = (px >>> 16) & 0xFF, bb = (px >>> 8) & 0xFF;
				if (gg > rr + 15 && gg > bb + 8 && gg > 40) { r += rr; g += gg; b += bb; n++; }
			}
			if (n < 4) return null;
			return new Color(r / (float) n / 255f, g / (float) n / 255f, b / (float) n / 255f, 1f);
		} catch (Exception e) { return null; }
	}

	//One-pixel UV rect at the first strong green pixel of the cell, so
	//blade faces sample pure green and take only the face shade.
	private RectF grassBladeUv(RectF uvOf) {
		try {
			SmartTexture st = TextureCache.get(mainSheetPass ? Dungeon.level.tilesTex() : Assets.Environment.RAISED_TERRAIN);
			if (st == null || st.bitmap == null || uvOf == null) return uvOf;
			Pixmap pm = st.bitmap;
			int W = pm.getWidth(), H = pm.getHeight();
			int x0 = (int) (uvOf.left * W), y0 = (int) (uvOf.top * H);
			int x1 = (int) (uvOf.right * W), y1 = (int) (uvOf.bottom * H);
			for (int yy = y0; yy < y1; yy++) for (int xx = x0; xx < x1; xx++) {
				if (xx < 0 || yy < 0 || xx >= W || yy >= H) continue;
				int px = pm.getPixel(xx, yy);
				if ((px & 0xFF) < 40) continue;
				int rr = (px >>> 24) & 0xFF, gg = (px >>> 16) & 0xFF, bb = (px >>> 8) & 0xFF;
				if (gg > rr + 25 && gg > bb + 15 && gg > 70) {
					return new RectF((xx + 0.5f) / W, (yy + 0.5f) / H, (xx + 1.5f) / W, (yy + 1.5f) / H);
				}
			}
		} catch (Exception e) { }
		return uvOf;
	}

	private Color sampleBladeColour(RectF uvOf) {
		try {
			SmartTexture st = TextureCache.get(mainSheetPass ? Dungeon.level.tilesTex() : Assets.Environment.RAISED_TERRAIN);
			if (st == null || st.bitmap == null || uvOf == null) return null;
			Pixmap pm = st.bitmap;
			int x0 = (int) (uvOf.left * pm.getWidth()), y0 = (int) (uvOf.top * pm.getHeight());
			int x1 = (int) (uvOf.right * pm.getWidth()), y1 = (int) (uvOf.bottom * pm.getHeight());
			long r = 0, g = 0, b = 0, n = 0;
			for (int yy = y0; yy < y1; yy++) for (int xx = x0; xx < x1; xx++) {
				if (xx < 0 || yy < 0 || xx >= pm.getWidth() || yy >= pm.getHeight()) continue;
				int px = pm.getPixel(xx, yy);
				if ((px & 0xFF) < 40) continue;
				r += (px >>> 24) & 0xFF; g += (px >>> 16) & 0xFF; b += (px >>> 8) & 0xFF; n++;
			}
			if (n < 4) return null;
			return new Color(r / (float) n / 255f, g / (float) n / 255f, b / (float) n / 255f, 1f);
		} catch (Exception e) { return null; }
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
		waterKList.clear();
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
			ColorAttribute.createDiffuse(Color.WHITE),
			new BlendingAttribute(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA));
		VertexAttributes attrs = new VertexAttributes(
			VertexAttribute.Position(), VertexAttribute.Normal(), VertexAttribute.TexCoords(0), VertexAttribute.ColorUnpacked());
		ModelBuilder mb = new ModelBuilder();
		mb.begin();
		MeshPartBuilder part = mb.part("water", GL20.GL_TRIANGLES, attrs, mat);
		int w = Dungeon.level.width(), h = Dungeon.level.height();
		//one tile spans half the 32px texture in v (16px tile / 32px sheet);
//offset in UV = wrapped pixel offset / texture height (32)
		float offPx = waterOfsPx;
		while (offPx > 32f) offPx -= 32f;
		while (offPx < -32f) offPx += 32f;
		float off = 0f; //water fix: base UVs carry no scroll; applyWaterScroll adds it
		float off2 = 0.25f; //layer 2 phase shift; scrolls at 0.6 via UV offset
		for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
			int pos = x + y * w;
			if (Dungeon.level.map[pos] != com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WATER) continue;
			Color c = tileColour(pos); //fog dims water like tiles
			if (Math.max(c.r, Math.max(c.g, c.b)) <= 0f) continue;
			//Depth 2+6b: nothing outside the wall ring. A water tile
			//with no seen non-water neighbour within 2 tiles is an
			//isolated pond in the black; skip it.
			if (!hasLitNeighbour(x, y, w, h) && !hasLitNeighbour(x - 1, y, w, h) && !hasLitNeighbour(x + 1, y, w, h)) continue;
	float x0 = x, x1 = x + 1, z0 = y, z1 = y + 1, yy = WATER_SURF;
			//UVs in level space, like the single 2D SkinnedBlock: the 32px
			//texture repeats every 2 tiles, v scrolls by the pixel offset.
			//Colour attr is not in this mesh layout; fog needs colour, so
			//bake fog into the diffuse via vertex colour below if present.
			//(attrs here have no colour; fog dimming for water is applied
			// by skipping unseen tiles, remembered water stays bright -
			// accepted, water is flat and shallow.)
			float u0 = x * 0.5f, u1 = (x + 1) * 0.5f;
			float v0 = off + y * 0.5f, v1 = off + (y + 1) * 0.5f;
			//dark bed first (sunken 0.25 under floor top), then surface
			Color bed = shade(c, 0.42f);
			short b1 = part.vertex(x0, WATER_BED, z0, 0f, 1f, 0f, u0, v0 + 0.13f, bed.r, bed.g, bed.b, 1f);
			short b2 = part.vertex(x0, WATER_BED, z1, 0f, 1f, 0f, u0, v1 + 0.13f, bed.r, bed.g, bed.b, 1f);
			short b3 = part.vertex(x1, WATER_BED, z1, 0f, 1f, 0f, u1, v1 + 0.13f, bed.r, bed.g, bed.b, 1f);
			short b4 = part.vertex(x1, WATER_BED, z0, 0f, 1f, 0f, u1, v0 + 0.13f, bed.r, bed.g, bed.b, 1f);
			part.rect(b1, b2, b3, b4);
			for (int q = 0; q < 4; q++) waterKList.add(1f);
			c = new Color(c.r * 0.55f, c.g * 0.85f, c.b * 0.95f, c.a); //water fix: darker teal
			Color surfC = new Color(c.r, c.g, c.b, 0.82f);
			short i1 = part.vertex(x0, yy, z0, 0f, 1f, 0f, u0, v0, surfC.r, surfC.g, surfC.b, surfC.a);
			short i2 = part.vertex(x0, yy, z1, 0f, 1f, 0f, u0, v1, surfC.r, surfC.g, surfC.b, surfC.a);
			short i3 = part.vertex(x1, yy, z1, 0f, 1f, 0f, u1, v1, surfC.r, surfC.g, surfC.b, surfC.a);
			short i4 = part.vertex(x1, yy, z0, 0f, 1f, 0f, u1, v0, surfC.r, surfC.g, surfC.b, surfC.a);
			part.rect(i1, i2, i3, i4);
			for (int q = 0; q < 4; q++) waterKList.add(1f);
			//second scrolling layer just above, more transparent
			float v0b = off2 + y * 0.5f, v1b = off2 + (y + 1) * 0.5f;
			Color surf2 = new Color(c.r * 0.85f, c.g * 0.9f, c.b, 0.45f);
			short j1 = part.vertex(x0, yy + 0.03f, z0, 0f, 1f, 0f, u0, v0b, surf2.r, surf2.g, surf2.b, surf2.a);
			short j2 = part.vertex(x0, yy + 0.03f, z1, 0f, 1f, 0f, u0, v1b, surf2.r, surf2.g, surf2.b, surf2.a);
			short j3 = part.vertex(x1, yy + 0.03f, z1, 0f, 1f, 0f, u1, v1b, surf2.r, surf2.g, surf2.b, surf2.a);
			short j4 = part.vertex(x1, yy + 0.03f, z0, 0f, 1f, 0f, u1, v0b, surf2.r, surf2.g, surf2.b, surf2.a);
			part.rect(j1, j2, j3, j4);
			for (int q = 0; q < 4; q++) waterKList.add(0.6f);
			//Map-fix 2 shore edge: darker inset strip where water meets
			//non-water (stitched-edge read from the 2D tile).
			Color dark = shade(c, 0.32f); //second-pass 3: stronger shore line
			float in = 0.22f; //second-pass 3: wider shore at phone size
			//Depth 2 shore lip: real edge wall from floor top (0.18)
			//down to the bed, on each side facing non-water.
			{
				Color lip = shade(c, 0.55f);
				float lipT = FLOOR_TOP, lipB = WATER_BED;
				if (y > 0 && Dungeon.level.map[pos - w] != Terrain.WATER) {
					short a1 = part.vertex(x0, lipB, z0, 0f,1f,0f, u0, v0, lip.r,lip.g,lip.b,1f);
					short a2 = part.vertex(x1, lipB, z0, 0f,1f,0f, u1, v0, lip.r,lip.g,lip.b,1f);
					short a3 = part.vertex(x1, lipT, z0, 0f,1f,0f, u1, v0, lip.r,lip.g,lip.b,1f);
					short a4 = part.vertex(x0, lipT, z0, 0f,1f,0f, u0, v0, lip.r,lip.g,lip.b,1f);
					part.rect(a1, a2, a3, a4);
				}
				if (y + 1 < h && Dungeon.level.map[pos + w] != Terrain.WATER) {
					short a1 = part.vertex(x0, lipB, z1, 0f,1f,0f, u0, v1, lip.r,lip.g,lip.b,1f);
					short a2 = part.vertex(x1, lipB, z1, 0f,1f,0f, u1, v1, lip.r,lip.g,lip.b,1f);
					short a3 = part.vertex(x1, lipT, z1, 0f,1f,0f, u1, v1, lip.r,lip.g,lip.b,1f);
					short a4 = part.vertex(x0, lipT, z1, 0f,1f,0f, u0, v1, lip.r,lip.g,lip.b,1f);
					part.rect(a1, a2, a3, a4);
				}
				if (x > 0 && Dungeon.level.map[pos - 1] != Terrain.WATER) {
					short a1 = part.vertex(x0, lipB, z0, 0f,1f,0f, u0, v0, lip.r,lip.g,lip.b,1f);
					short a2 = part.vertex(x0, lipB, z1, 0f,1f,0f, u0, v1, lip.r,lip.g,lip.b,1f);
					short a3 = part.vertex(x0, lipT, z1, 0f,1f,0f, u0, v1, lip.r,lip.g,lip.b,1f);
					short a4 = part.vertex(x0, lipT, z0, 0f,1f,0f, u0, v0, lip.r,lip.g,lip.b,1f);
					part.rect(a1, a2, a3, a4);
				}
				if (x + 1 < w && Dungeon.level.map[pos + 1] != Terrain.WATER) {
					short a1 = part.vertex(x1, lipB, z0, 0f,1f,0f, u1, v0, lip.r,lip.g,lip.b,1f);
					short a2 = part.vertex(x1, lipB, z1, 0f,1f,0f, u1, v1, lip.r,lip.g,lip.b,1f);
					short a3 = part.vertex(x1, lipT, z1, 0f,1f,0f, u1, v1, lip.r,lip.g,lip.b,1f);
					short a4 = part.vertex(x1, lipT, z0, 0f,1f,0f, u1, v0, lip.r,lip.g,lip.b,1f);
					part.rect(a1, a2, a3, a4);
				}
			}
			if (y > 0 && Dungeon.level.map[pos - w] != Terrain.WATER) {
				short a = part.vertex(x0, yy + 0.012f, z0, 0f,1f,0f, u0, v0, dark.r,dark.g,dark.b,1f);
				short b = part.vertex(x1, yy + 0.012f, z0, 0f,1f,0f, u1, v0, dark.r,dark.g,dark.b,1f);
				short cc = part.vertex(x1, yy + 0.012f, z0 + in, 0f,1f,0f, u1, v0 + 0.07f, dark.r,dark.g,dark.b,1f);
				short d2 = part.vertex(x0, yy + 0.012f, z0 + in, 0f,1f,0f, u0, v0 + 0.07f, dark.r,dark.g,dark.b,1f);
				part.rect(a, b, cc, d2);
			}
			if (y + 1 < h && Dungeon.level.map[pos + w] != Terrain.WATER) {
				short a = part.vertex(x0, yy + 0.012f, z1 - in, 0f,1f,0f, u0, v1 - 0.07f, dark.r,dark.g,dark.b,1f);
				short b = part.vertex(x1, yy + 0.012f, z1 - in, 0f,1f,0f, u1, v1 - 0.07f, dark.r,dark.g,dark.b,1f);
				short cc = part.vertex(x1, yy + 0.012f, z1, 0f,1f,0f, u1, v1, dark.r,dark.g,dark.b,1f);
				short d2 = part.vertex(x0, yy + 0.012f, z1, 0f,1f,0f, u0, v1, dark.r,dark.g,dark.b,1f);
				part.rect(a, b, cc, d2);
			}
			if (x > 0 && Dungeon.level.map[pos - 1] != Terrain.WATER) {
				short a = part.vertex(x0, yy + 0.012f, z0, 0f,1f,0f, u0, v0, dark.r,dark.g,dark.b,1f);
				short b = part.vertex(x0 + in, yy + 0.012f, z0, 0f,1f,0f, u0 + 0.07f, v0, dark.r,dark.g,dark.b,1f);
				short cc = part.vertex(x0 + in, yy + 0.012f, z1, 0f,1f,0f, u0 + 0.07f, v1, dark.r,dark.g,dark.b,1f);
				short d2 = part.vertex(x0, yy + 0.012f, z1, 0f,1f,0f, u0, v1, dark.r,dark.g,dark.b,1f);
				part.rect(a, b, cc, d2);
			}
			if (x + 1 < w && Dungeon.level.map[pos + 1] != Terrain.WATER) {
				short a = part.vertex(x1 - in, yy + 0.012f, z0, 0f,1f,0f, u1 - 0.07f, v0, dark.r,dark.g,dark.b,1f);
				short b = part.vertex(x1, yy + 0.012f, z0, 0f,1f,0f, u1, v0, dark.r,dark.g,dark.b,1f);
				short cc = part.vertex(x1, yy + 0.012f, z1, 0f,1f,0f, u1, v1, dark.r,dark.g,dark.b,1f);
				short d2 = part.vertex(x1 - in, yy + 0.012f, z1, 0f,1f,0f, u1 - 0.07f, v1, dark.r,dark.g,dark.b,1f);
				part.rect(a, b, cc, d2);
			}
		}
		waterModel = mb.end();
		captureWaterVerts();
		waterInstance = new ModelInstance(waterModel);
	}

	/** Water fix: store built vertices once; per frame only V moves. */
	private void captureWaterVerts() {
		waterMesh = null; waterBaseVerts = null; waterVerts = null; waterUvIdx = null; waterUvK = null;
		try {
			if (waterModel == null || waterModel.meshParts == null || waterModel.meshParts.size == 0) return;
			//One part, one shared mesh. The V offset for vertex i is at
			//float index (part offset + i) * 12 + 7 in the shared buffer.
			//getVertices copies the WHOLE buffer; we then write back only
			//the water part range with setVertices(offset,count,...).
			com.badlogic.gdx.graphics.g3d.model.MeshPart mp = waterModel.meshParts.get(0);
			waterMesh = mp.mesh;
			if (waterMesh == null) return;
			int nv = waterMesh.getNumVertices();
			waterBaseVerts = new float[nv * 12];
			waterMesh.getVertices(0, nv * 12, waterBaseVerts);
			waterVerts = waterBaseVerts.clone();
			waterUvIdx = new int[mp.size]; waterUvK = new float[mp.size];
			for (int i = 0; i < mp.size; i++) {
				int vi = mp.offset + i;
				waterUvIdx[i] = vi * 12 + 7;
				waterUvK[i] = i < waterKList.size() ? waterKList.get(i) : 0f;
			}
			waterVertOff = mp.offset;
			waterVertCount = mp.size;
		} catch (Exception e) { waterMesh = null; }
	}
	private void applyWaterScroll() {
		if (waterMesh == null || waterBaseVerts == null || waterVerts == null || waterUvIdx == null) return;
		try {
			float off = waterOfsPx / 32f;
			for (int i = 0; i < waterUvIdx.length; i++) { int vi = waterUvIdx[i]; waterVerts[vi] = waterBaseVerts[vi] + off * waterUvK[i]; }
			waterMesh.updateVertices(waterVertOff * 12, waterVerts, waterVertOff * 12, waterVertCount * 12); //fix 3: in-place; setVertices copied the part to buffer start and overran the index buffer
		} catch (Exception e) { }
	}
	public void draw(Camera3D cam3d) {
		draw(cam3d, null, null);
	}

	public void draw(Camera3D cam3d, Group effects, Group spells) {
		if (levelInstance == null || cam3d == null) return;

		Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
		Gdx.gl.glDepthMask(true);

		ModelBatch3D.get().begin(cam3d.camera);
		glRender("level", levelInstance);
		glRender("levelSide", levelSideInstance);
		glRender("raised", raisedInstance);
		glRender("raisedSide", raisedSideInstance);

		//advance the water scroll exactly as GameScene does for its
		//SkinnedBlock: -5 px/sec of Game.elapsed, frozen while emitters freeze
		if (!Emitter.freezeEmitters) {
			waterOfsPx -= 4.0f * Game.elapsed; //second-pass 3: slower scroll reads as ripple at phone size (2D keeps -5)
			while (waterOfsPx > 32f) waterOfsPx -= 32f;
			while (waterOfsPx < -32f) waterOfsPx += 32f;
		}
			//Water fix: the scroll now only changes UVs. The water mesh is
			//built once per level (UV from one tile of the texture) and the
			//texture offset moves. No full rebuild per frame.
		applyWaterScroll();
		glRender("water", waterInstance);

		drawCutouts(cam3d.rightVector());
		drawEffects(effects, cam3d.rightVector());
		drawEffects(spells, cam3d.rightVector());

		ModelBatch3D.get().end();

		Gdx.gl.glDepthMask(true);
		Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
	}

	/**
	 * {@code draw(cam, effects, spells)} variant that also stands up the
	 * missiles. MissileSprites (thrown weapons, spirit arrows, boomerangs)
	 * live in the mobs group in the 2D scene (user.sprite.parent), so the
	 * mobs group is passed in and only its MissileSprite members are read.
	 * The 2D path is unchanged; the three-arg draw keeps working for tests.
	 */
	public void draw(Camera3D cam3d, Group effects, Group spells, Group mobs) {
		draw(cam3d, effects, spells, mobs, null);
	}

	public void draw(Camera3D cam3d, Group effects, Group spells, Group mobs, Group emitters) {
		if (levelInstance == null || cam3d == null) return;
		flatCards = cam3d.isFlat();

		Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
		Gdx.gl.glDepthMask(true);

		ModelBatch3D.get().begin(cam3d.camera);
		glRender("level", levelInstance);
		glRender("levelSide", levelSideInstance);
		glRender("raised", raisedInstance);
		glRender("raisedSide", raisedSideInstance);

		if (!Emitter.freezeEmitters) {
			waterOfsPx -= 4.0f * Game.elapsed; //second-pass 3: slower scroll reads as ripple at phone size (2D keeps -5)
			while (waterOfsPx > 32f) waterOfsPx -= 32f;
			while (waterOfsPx < -32f) waterOfsPx += 32f;
		}
		applyWaterScroll();
		glRender("water", waterInstance);

		Vector3 right = cam3d.rightVector();
		drawCutouts(right);
		drawEffects(effects, right);
		drawEffects(spells, right);
		if (emitters != null) drawEmitters(emitters, right);
		drawMissiles(mobs, right);

		ModelBatch3D.get().end();

		Gdx.gl.glDepthMask(true);
		Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
	}

	private Environment lightEnvCache;
	private Environment lightEnv() {
		Environment e = new Environment();
		if (Dungeon.hero != null && Dungeon.level != null) {
			int hx = Dungeon.hero.pos % Dungeon.level.width();
			int hy = Dungeon.hero.pos / Dungeon.level.width();
			// NOTE: lightEnv is kept for reference but is no longer passed to
			// ModelBatch. DefaultShader turns lighting on when an environment
			// is present, which REPLACES the v_color (tileColour) contribution
			// with tex*materialDiffuse*lightDiffuse, making tiles near-black.
			// Tile light comes from tileColour (fogMul) vertex colours only.
			// This method is unused; hero light is baked into vertex colours.
			e.add(new PointLight().set(1f, 0.95f, 0.85f, hx + 0.5f, 2.2f, hy + 0.5f, 9f));
		}
		lightEnvCache = e;
		return e;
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
		ArrayList<ModelInstance> instances = effectInstances;
		instances.clear();
		collectEffects(group, right, instances, 0);
		for (ModelInstance inst : instances) {
			glRender("effect", inst);
		}
		instances.clear();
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
		collectEffects(group, right, out, depth, 1f);
	}

	private void collectEffects(Group group, Vector3 right, ArrayList<ModelInstance> out, int depth, float particleScaleMul) {
		if (group == null || depth > 4 || !group.exists || !group.visible) return;
		ArrayList<Gizmo> members = membersOf(group);
		if (members == null) return;
		//Part 5: no per-frame snapshot allocation. One reused list per
		//recursion depth, so a nested group collect cannot clobber this loop.
		ArrayList<Gizmo> snapshot = membersSnapshots[depth];
		if (snapshot == null) { snapshot = new ArrayList<>(); membersSnapshots[depth] = snapshot; }
		synchronized (members) {
			snapshot.clear();
			snapshot.addAll(members);
		}
		for (int si = 0; si < snapshot.size(); si++) {
			Gizmo g = snapshot.get(si);
			if (g == null || !g.exists || !g.visible) continue;
			if (g instanceof PixelParticle) {
				if (particleScaleMul == 1f) addParticleCard(out, (PixelParticle) g, right); else addParticleCardScaled(out, (PixelParticle) g, right, particleScaleMul);
			} else if (g instanceof Group) {
				collectEffects((Group) g, right, out, depth + 1, particleScaleMul);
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
		Color c = spriteDiffuse(p);
		Model model = billboardModel(p.texture, frame, wTiles, hTiles, c.r, c.g, c.b, c.a);
		if (model == null) return;
		ModelInstance inst = new ModelInstance(model);
		float yaw = (float) Math.atan2(-right.z, right.x);
		inst.transform.setToTranslation(new Vector3(p.x / DungeonTilemap.SIZE, 0.1f, p.y / DungeonTilemap.SIZE));
		inst.transform.rotate(Vector3.Y, MathUtils.radiansToDegrees * yaw);
		out.add(inst);
	}

	private void addImageCard(ArrayList<ModelInstance> out, Image img, Vector3 right) {
		if (img.texture == null) return;
		RectF frame = img.frame();
		if (frame == null) return;
		//Part 3b, step 6: beams/lightning/chains keep their real length and
		//world direction. They store direction in angle and length in
		//scale.x, so build a card along that world direction, facing the
		//camera only across its width (yaw = world dir, roll = camera tilt
		//ignored: the width is short, the length stays in the ground plane).
		if (img instanceof Beam || isDirectionalBeam(img)) {
			addDirectionalCard(out, img, frame);
			return;
		}
		float wTiles = img.width() / DungeonTilemap.SIZE;
		float hTiles = img.height() / DungeonTilemap.SIZE;
		if (wTiles <= 0.02f || hTiles <= 0.02f) return;
		if (wTiles > 12f) wTiles = 12f; //beams can be long; cap sanity
		if (hTiles > 3f) hTiles = 3f;
		PointF c = img.center();
		float wx = c.x / DungeonTilemap.SIZE;
		float wz = c.y / DungeonTilemap.SIZE;
		Model model = billboardModel(img.texture, frame, wTiles, hTiles, spriteTint(img));
		if (model == null) return;
		ModelInstance inst = new ModelInstance(model);
		float yaw = (float) Math.atan2(-right.z, right.x);
		inst.transform.setToTranslation(new Vector3(wx, 0.1f, wz));
		inst.transform.rotate(Vector3.Y, MathUtils.radiansToDegrees * yaw);
		if (img.flipHorizontal) inst.transform.scale(-1f, 1f, 1f);
		out.add(inst);
	}

	private static boolean isDirectionalBeam(Image img) {
		//Beam subclasses and the lightning/chain stripe images are long,
		//thin and rotated; ordinary spell icons are not rotated.
		if (Math.abs(img.angle) < 0.01f) return false;
		float w = img.width(), h = img.height();
		if (w <= 0 || h <= 0) return false;
		return (w / Math.min(w, h)) > 2.5f && img.scale.x > 1.05f;
	}

	private void addDirectionalCard(ArrayList<ModelInstance> out, Image img, RectF frame) {
		//start point: image origin end (Beam sets origin at the left edge)
		PointF origin2d = new PointF(img.x + img.origin.x, img.y + img.origin.y);
		float lenTiles = Math.max(img.width(), 1f) / DungeonTilemap.SIZE;
		float wTiles = Math.max(img.height(), 1f) / DungeonTilemap.SIZE;
		if (lenTiles > 14f) lenTiles = 14f;
		if (wTiles > 2f) wTiles = 2f;
		Model model = billboardModel(img.texture, frame, lenTiles, wTiles, spriteTint(img));
		if (model == null) return;
		ModelInstance inst = new ModelInstance(model);
		float ang = (float) Math.toRadians(img.angle); //2D screen angle, +y down
		//world direction: east = +x, south = +z (2D +y is south on the ground)
		float dx = (float) Math.cos(ang), dz = (float) Math.sin(ang);
		float yaw = (float) Math.atan2(-dz, dx); //local +x (length after Z-tip) onto beam dir
		//the card model spans y=0..h and x=-w/2..w/2; rotate it so its width
		//runs along the beam and translate its base to the start point, at
		//hand height, so a north beam draws north on the ground plane.
		float sx = origin2d.x / DungeonTilemap.SIZE;
		float sz = origin2d.y / DungeonTilemap.SIZE;
		inst.transform.setToTranslation(new Vector3(sx, 0.55f, sz));
		inst.transform.rotate(Vector3.Y, MathUtils.radiansToDegrees * yaw);
		inst.transform.rotate(Vector3.Z, -90f); //lay the card along the beam
		inst.transform.translate(lenTiles / 2f, 0f, 0f);
		if (img.flipHorizontal) inst.transform.scale(-1f, 1f, 1f);
		out.add(inst);
	}

	// ---- Part 3b, step 5: hit sparks face the camera at hit height ----
	private void addParticleCardScaled(ArrayList<ModelInstance> out, PixelParticle p, Vector3 right, float scaleMul) {
		if (p.texture == null) return;
		RectF frame = p.frame();
		if (frame == null) return;
		float wTiles = Math.max(p.width(), 1f) / DungeonTilemap.SIZE * scaleMul;
		float hTiles = Math.max(p.height(), 1f) / DungeonTilemap.SIZE * scaleMul;
		if (wTiles <= 0.01f || hTiles <= 0.01f) return;
		wTiles = Math.min(wTiles, 1.4f);
		hTiles = Math.min(hTiles, 1.4f);
		Color pc = spriteDiffuse(p);
		Model model = billboardModel(p.texture, frame, wTiles, hTiles, pc.r, pc.g, pc.b, pc.a);
		if (model == null) return;
		ModelInstance inst = new ModelInstance(model);
		float yaw = (float) Math.atan2(-right.z, right.x);
		inst.transform.setToTranslation(new Vector3(p.x / DungeonTilemap.SIZE, 0.55f, p.y / DungeonTilemap.SIZE));
		inst.transform.rotate(Vector3.Y, MathUtils.radiansToDegrees * yaw);
		out.add(inst);
	}

	private float sparkScaleForEmitter(Object emitter) {
		//Splash bursts land on a char; size them by the hero's held weapon
		//when the burst is near the hero's attack target, else default.
		try {
			float ex = ((Emitter) emitter).x;
			for (Char ch : Dungeon.level.mobs) {
				if (ch == null || ch.sprite == null) continue;
				PointF c = ch.sprite.center();
				if (Math.abs(c.x - ex) < 20f) {
					Item held = null;
					if (ch == Dungeon.hero) held = heldItem(Dungeon.hero);
					float r = hitSparkRadius(held);
					return Math.max(0.6f, r / 0.65f);
				}
			}
		} catch (Exception e) { }
		return 1f;
	}



	/**
	 * Part 3b, step 1: per-class height (h) and lift off the floor (lift) for
	 * items lying on the ground, in tiles. A sword/spear/staff stands tall;
	 * a potion/scroll/ring sits low; chests/tombs stay near actor height.
	 * Keyed by item class, never by game state, so the 2D game is untouched.
	 */
	private static float[] itemHeightLift(Item item) {
		if (item == null) return new float[]{0.45f, 0.03f};
		//long weapons stand tall (2.0 reach owns the spear row, 3.0 the whip)
		if (item instanceof Whip)            return new float[]{1.05f, 0.06f};
		if (item instanceof Spear
				|| item instanceof Glaive)    return new float[]{1.10f, 0.06f};
		if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingSpear
				|| item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Trident
				|| item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.FishingSpear) return new float[]{1.05f, 0.05f};
		if (item instanceof Greataxe)        return new float[]{1.05f, 0.05f};
		if (item instanceof Greatsword)      return new float[]{1.10f, 0.06f};
		if (item instanceof MeleeWeapon)     return new float[]{0.95f, 0.05f};
		if (item instanceof MissileWeapon)   return new float[]{0.85f, 0.05f};
		if (item instanceof MagesStaff
				|| item instanceof Quarterstaff
				|| item instanceof Wand)      return new float[]{1.05f, 0.06f};
		if (item instanceof Armor)           return new float[]{0.85f, 0.05f};
		if (item instanceof Potion)          return new float[]{0.42f, 0.03f};
		if (item instanceof Scroll)          return new float[]{0.40f, 0.03f};
		if (item instanceof Ring)            return new float[]{0.36f, 0.03f};
		if (item instanceof Food)            return new float[]{0.45f, 0.03f};
		return new float[]{0.55f, 0.03f};
	}

	/** Hit spark radius on the target, in tiles, by weapon size. */
	private static float hitSparkRadius(Item held) {
		if (held instanceof Dagger || held instanceof Dirk) return 0.45f;
		if (held instanceof Greataxe)                       return 1.05f;
		if (held instanceof Greatsword || held instanceof Spear
				|| held instanceof Glaive)                   return 0.85f;
		if (held instanceof MeleeWeapon)                    return 0.65f;
		if (held instanceof MissileWeapon)                  return 0.55f;
		if (held instanceof Wand)                           return 0.60f;
		return 0.65f;
	}

	private void addHeapCutout(ArrayList<ModelInstance> out, Heap heap, Vector3 right) {
		if (heap.sprite == null || heap.sprite.texture == null) return;
		RectF frame = heap.sprite.frame();
		if (frame == null) return;
		Item item = null;
		try { item = heap.peek(); } catch (Exception ignored) { }
		switch (heap.type) {
			case CHEST: case LOCKED_CHEST: case CRYSTAL_CHEST:
				addHeapCard(out, heap, heap.sprite, heap.pos, right, 1.25f, 0.03f);
				return;
			case TOMB:
				addHeapCard(out, heap, heap.sprite, heap.pos, right, 1.35f, 0.03f);
				return;
			case SKELETON: case REMAINS:
				addHeapCard(out, heap, heap.sprite, heap.pos, right, 0.70f, 0.03f);
				return;
			default:
				break;
		}
		float[] hl = itemHeightLift(item);
		addHeapCard(out, heap, heap.sprite, heap.pos, right, hl[0], hl[1]);
	}

	private Item peekItemQuiet(Heap heap) {
		try { return heap != null ? heap.peek() : null; } catch (Exception ignored) { return null; }
	}

	private void addHeapCard(ArrayList<ModelInstance> out, Heap heap, Image sprite, int pos, Vector3 right, float hTiles, float lift) {
		if (sprite == null || sprite.texture == null) return;
		RectF frame = sprite.frame();
		if (frame == null) return;
		float texW = sprite.texture.width, texH = sprite.texture.height;
		if (texW <= 0 || texH <= 0) return;
		float frameW = (frame.right - frame.left) * texW;
		float frameH = (frame.bottom - frame.top) * texH;
		if (frameW <= 0 || frameH <= 0) return;
		float wTiles = Math.min(hTiles * (frameW / frameH), 1.6f);
		int tx = pos % Dungeon.level.width();
		int ty = pos / Dungeon.level.width();
		float cx = (tx + 0.5f) * TILE;
		float cz = (ty + 0.5f) * TILE;
		Model model = voxelHeapModel(heap, sprite, frame, wTiles, hTiles);
		if (model == null) { logItemBranch(peekItemQuiet(heap), "card"); model = billboardModel(sprite, frame, wTiles, hTiles); }
		else logItemBranch(peekItemQuiet(heap), "voxel");
		if (model == null) return;
		addShadow(out, cx, cz, Math.max(wTiles, 0.5f));
		ModelInstance inst = new ModelInstance(model);
		float yaw = (float) Math.atan2(-right.z, right.x);
		inst.transform.setToTranslation(new Vector3(cx, FLOOR_TOP + lift, cz));
		inst.transform.rotate(Vector3.Y, MathUtils.radiansToDegrees * yaw);
		if (sprite.flipHorizontal) inst.transform.scale(-1f, 1f, 1f);
		out.add(inst);
	}

	private void addItemCard(ArrayList<ModelInstance> out, Image sprite, int pos, Vector3 right, float hTiles, float lift) {
		if (sprite == null || sprite.texture == null) return;
		RectF frame = sprite.frame();
		if (frame == null) return;
		float texW = sprite.texture.width, texH = sprite.texture.height;
		if (texW <= 0 || texH <= 0) return;
		float frameW = (frame.right - frame.left) * texW;
		float frameH = (frame.bottom - frame.top) * texH;
		if (frameW <= 0 || frameH <= 0) return;
		//keep the icon's own aspect: height is the table value, width follows
		float wTiles = hTiles * (frameW / frameH);
		wTiles = Math.min(wTiles, 1.6f);
		int tx = pos % Dungeon.level.width();
		int ty = pos / Dungeon.level.width();
		float cx = (tx + 0.5f) * TILE;
		float cz = (ty + 0.5f) * TILE;
		Model model = voxelModel(sprite.texture, frame, wTiles, hTiles, 0.34f, spriteDiffuse(sprite));
		if (model == null) { System.err.println("WEBBENCH ITEMBRANCH kind=addItemCard branch=card"); model = billboardModel(sprite, frame, wTiles, hTiles); }
		if (model == null) return;
		addShadow(out, cx, cz, Math.max(wTiles, 0.5f));
		ModelInstance inst = new ModelInstance(model);
		float yaw = (float) Math.atan2(-right.z, right.x);
		inst.transform.setToTranslation(new Vector3(cx, FLOOR_TOP + lift, cz));
		inst.transform.rotate(Vector3.Y, MathUtils.radiansToDegrees * yaw);
		if (sprite.flipHorizontal) inst.transform.scale(-1f, 1f, 1f);
		out.add(inst);
	}

	private void drawSparkCard(ArrayList<ModelInstance> out, float cx, float cy, float cz, float radius, Vector3 right) {
		Model m = sparkModel(radius);
		if (m == null) return;
		ModelInstance inst = new ModelInstance(m);
		float yaw = (float) Math.atan2(-right.z, right.x);
		inst.transform.setToTranslation(new Vector3(cx, cy, cz));
		inst.transform.rotate(Vector3.Y, MathUtils.radiansToDegrees * yaw);
		out.add(inst);
	}

	/**
	 * Part 3b, steps 2+3: the held weapon, in front of the body, only while
	 * the hero's attack or zap animation is playing (so it moves with the
	 * attack and never floats). The card's yaw is the camera yaw plus the
	 * attack direction in the world, so a stab south leans south and a
	 * stab east leans east; the lean grows from rest to the strike and
	 * comes back, following the real 15 fps frame timing. Frame is the
	 * weapon item's own icon from items.png.
	 */
	private void addHeldWeapon(ArrayList<ModelInstance> out, Char hero, Vector3 right) {
		if (hero.sprite == null || !(hero.sprite instanceof CharSprite)) return;
		CharSprite cs = (CharSprite) hero.sprite;
		Object anim = curAnimOf(cs);
		if (anim == null) return;
		Item held = heldItem(hero);
		if (held == null) return;
		boolean isZap = isZapAnim(cs, anim);
		boolean attacking = isAttackOrZap(cs, anim);
		//Part 4 idle poses: a bow/wand/staff is held up while walking, so the
		//player sees what is in hand; melee weapons show only in the swing,
		//exactly as before. Idle uses the facing direction (sprite flip).
		boolean bowLike = held instanceof SpiritBow;
		boolean wandLike = held instanceof Wand
				|| held instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff
				|| held instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Quarterstaff;
		if (!attacking) {
			if (bowLike || wandLike) addHeldIdle(out, hero, held, right, bowLike);
			return;
		}
		//attack direction in world tiles (east +x, south +z)
		int target = attackTargetPos(hero);
		if (target < 0) return;
		float[] prog = attackProgress(cs); //{progress 0..1, frameIdx}
		float p = prog[0];
		if (p < 0f || p >= 1f) return;
		int image = held.image();
		if (image < 0) return;
		RectF frame = ItemSpriteSheet.film.get(image);
		if (frame == null) return;
		SmartTexture tex = TextureCache.get(Assets.Sprites.ITEMS);
		if (tex == null) return;
		float texW = tex.width, texH = tex.height;
		if (texW <= 0 || texH <= 0) return;
		float frameW = (frame.right - frame.left) * texW;
		float frameH = (frame.bottom - frame.top) * texH;
		if (frameH <= 0) return;
		float hTiles = 0.85f;
		if (held instanceof Wand) hTiles = 0.80f;
		else if (held instanceof Spear || held instanceof Glaive) hTiles = 1.05f;
		else if (held instanceof Greataxe || held instanceof Greatsword) hTiles = 1.00f;
		else if (held instanceof MeleeWeapon) hTiles = 0.90f;
		else if (held instanceof MissileWeapon) hTiles = 0.80f;
		else if (held instanceof SpiritBow) hTiles = 0.95f;
		float wTiles = Math.min(hTiles * (frameW / frameH), 1.4f);
		//swing/stab shape from the real frame index: frame 0 wind-up,
		//1..2 swing across, 3 strike toward the target, then it eases back
		float lean = 0f;      //extra yaw toward the target, degrees
		float reach = 0f;     //push toward the target, tiles
		float lift = 0.55f;   //hand height, tiles
		float tiltZ = 0f;     //roll of the card, degrees (bow/whip shapes)
		int fi = (int) prog[1];
		if (fi <= 0)      { lean = -18f; reach = 0.10f; lift = 0.50f; }
		else if (fi == 1) { lean = 10f;  reach = 0.28f; lift = 0.58f; }
		else if (fi == 2) { lean = 32f;  reach = 0.48f; lift = 0.62f; }
		else              { lean = 46f;  reach = 0.62f; lift = 0.60f; }
		if (held instanceof Whip) { reach *= 1.6f; lean = 24f; }
		else if (held instanceof Spear || held instanceof Glaive) { reach *= 1.35f; lean = 12f; }
		//Part 4 poses: each weapon keeps its own held shape.
		boolean bowShot = held instanceof SpiritBow;
		boolean wandShot = held instanceof Wand
				|| held instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff
				|| held instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Quarterstaff;
		if (bowShot) {
			//drawn back during the shot, released after: the card stays held
			//up toward the target, pulls back (negative reach) through the
			//draw frames, snaps forward on release, then settles
			if (fi <= 0)      { reach = -0.05f; lift = 0.55f; tiltZ = 6f; }
			else if (fi == 1) { reach = -0.22f; lift = 0.57f; tiltZ = 10f; }
			else if (fi == 2) { reach = 0.30f;  lift = 0.60f; tiltZ = -4f; }
			else              { reach = 0.14f;  lift = 0.58f; tiltZ = 0f; }
			lean = 0f;
		} else if (wandShot && isZap) {
			//short forward jab when it zaps: stays near upright, punches
			//toward the target on the strike frames, then comes back
			if (fi <= 0)      { reach = 0.08f; lift = 0.55f; }
			else if (fi == 1) { reach = 0.20f; lift = 0.60f; }
			else if (fi == 2) { reach = 0.42f; lift = 0.64f; }
			else              { reach = 0.18f; lift = 0.58f; }
			lean = 4f;
		}
		Model model = billboardModel(tex, frame, wTiles, hTiles, 1f, 1f, 1f, 1f);
		if (model == null) return;
		ModelInstance inst = new ModelInstance(model);
		int hx = hero.pos % Dungeon.level.width();
		hx = hero.pos % Dungeon.level.width();
		int hy = hero.pos / Dungeon.level.width();
		int tx = target % Dungeon.level.width();
		int ty = target / Dungeon.level.width();
		float dx = tx - hx, dz = ty - hy;
		float dl = (float) Math.hypot(dx, dz);
		if (dl < 0.01f) return;
		dx /= dl; dz /= dl;
		//in front of the body: half a tile toward the target, never at the
		//tile centre, and offset to the side so the hero stays visible
		float sideX = -dz, sideZ = dx;
		float px = (hx + 0.5f) + dx * reach * 0.5f + sideX * 0.22f;
		float pz = (hy + 0.5f) + dz * reach * 0.5f + sideZ * 0.22f;
		float yaw = (float) Math.atan2(-right.z, right.x);
		float targetYaw = (float) Math.atan2(dx, dz);
		float relYaw = targetYaw - yaw;
		while (relYaw > Math.PI) relYaw -= (float) (2 * Math.PI);
		while (relYaw < -Math.PI) relYaw += (float) (2 * Math.PI);
		inst.transform.setToTranslation(new Vector3(px, lift, pz));
		inst.transform.rotate(Vector3.Y, MathUtils.radiansToDegrees * yaw);
		inst.transform.rotate(Vector3.Y, MathUtils.radiansToDegrees
				* (relYaw * 0.55f + (float)Math.toRadians(lean)));
		if (tiltZ != 0f) inst.transform.rotate(Vector3.Z, tiltZ);
		out.add(inst);
		//Part 4 whip: the coiled icon alone reads as a slab. While it swings,
		//a second copy of the same real art is stretched long toward the
		//target, so the swing reads as a lash reaching out, not a block.
		if (held instanceof Whip) {
			float ext = 0.30f + p * 1.25f; //grows with the swing, up to ~1.5 tiles out
			float lashH = 0.32f;
			float lashW = Math.min(2.6f, hTiles * (frameW / frameH) * (0.5f + p));
			Model lash = billboardModel(tex, frame, lashW, lashH, 1f, 1f, 1f, 1f);
			if (lash != null) {
				ModelInstance li = new ModelInstance(lash);
				float lx = px + dx * ext, lz = pz + dz * ext;
				li.transform.setToTranslation(new Vector3(lx, lift + 0.02f, lz));
				li.transform.rotate(Vector3.Y, MathUtils.radiansToDegrees * (yaw + relYaw * 0.85f));
				li.transform.rotate(Vector3.Z, 68f); //tip the lash forward toward the target
				out.add(li);
			}
		}
		//hit spark at the strike end, sized by weapon (dagger small, greataxe big)
		if (fi >= 2 && !bowShot && !wandShot) {
			float r = hitSparkRadius(held);
			float sx = (tx + 0.5f) - dx * 0.15f;
			float sz = (ty + 0.5f) - dz * 0.15f;
			drawSparkCard(out, sx, 0.55f, sz, r, right);
		}
	}

	/** True when the current animation is the zap pose (not the attack pose). */
	private static boolean isZapAnim(CharSprite cs, Object anim) {
		initReflection();
		try {
			return anim != null && zapAnimField != null && anim == zapAnimField.get(cs);
		} catch (Exception e) { return false; }
	}

	/** Part 5: resolve every reflection field once. The helpers below were
	 *  calling getDeclaredField on every frame (attack/zap checks run per
	 *  frame while the hero card is drawn). */
	private static void initReflection() {
		if (reflectionTried) return;
		reflectionTried = true;
		try { curAnimField = MovieClip.class.getDeclaredField("curAnim"); curAnimField.setAccessible(true); } catch (Exception e) { curAnimField = null; }
		try { curFrameField = MovieClip.class.getDeclaredField("curFrame"); curFrameField.setAccessible(true); } catch (Exception e) { curFrameField = null; }
		try { frameTimerField = MovieClip.class.getDeclaredField("frameTimer"); frameTimerField.setAccessible(true); } catch (Exception e) { frameTimerField = null; }
		try { finishedField = MovieClip.class.getDeclaredField("finished"); finishedField.setAccessible(true); } catch (Exception e) { finishedField = null; }
		try { attackAnimField = CharSprite.class.getDeclaredField("attack"); attackAnimField.setAccessible(true); } catch (Exception e) { attackAnimField = null; }
		try { zapAnimField = CharSprite.class.getDeclaredField("zap"); zapAnimField.setAccessible(true); } catch (Exception e) { zapAnimField = null; }
	}

	/**
	 * Part 4 idle held pose: a bow, wand or staff is held up beside the hero
	 * while walking, so the player can see what is in hand. Upright, in the
	 * facing direction (sprite flip), offset to the side like the swing pose.
	 * Melee weapons never idle (they show only in the swing, as before).
	 */
	private void addHeldIdle(ArrayList<ModelInstance> out, Char hero, Item held, Vector3 right, boolean bowLike) {
		int image = held.image();
		if (image < 0) return;
		RectF frame = ItemSpriteSheet.film.get(image);
		if (frame == null) return;
		SmartTexture tex = TextureCache.get(Assets.Sprites.ITEMS);
		if (tex == null) return;
		float texW = tex.width, texH = tex.height;
		if (texW <= 0 || texH <= 0) return;
		float frameW = (frame.right - frame.left) * texW;
		float frameH = (frame.bottom - frame.top) * texH;
		if (frameH <= 0) return;
		float hTiles = bowLike ? 0.95f : 0.95f;
		float wTiles = Math.min(hTiles * (frameW / frameH), 1.2f);
		Model model = billboardModel(tex, frame, wTiles, hTiles, 1f, 1f, 1f, 1f);
		if (model == null) return;
		int hx = hero.pos % Dungeon.level.width();
		int hy = hero.pos / Dungeon.level.width();
		boolean flip = false;
		try { flip = hero.sprite.flipHorizontal; } catch (Exception ignored) { }
		float fx = flip ? -1f : 1f;
		float px = (hx + 0.5f) + fx * 0.28f;
		float pz = (hy + 0.5f) + 0.10f;
		ModelInstance inst = new ModelInstance(model);
		float yaw = (float) Math.atan2(-right.z, right.x);
		inst.transform.setToTranslation(new Vector3(px, 0.45f, pz));
		inst.transform.rotate(Vector3.Y, MathUtils.radiansToDegrees * yaw);
		if (flip) inst.transform.scale(-1f, 1f, 1f);
		out.add(inst);
		if (held instanceof Whip) {
			//idle whip hangs as a short lash beside the hand, never a slab
			float lashH = 0.28f;
			float lashW = Math.min(1.8f, hTiles * (frameW / frameH) * 1.4f);
			Model lash = billboardModel(tex, frame, lashW, lashH, 1f, 1f, 1f, 1f);
			if (lash != null) {
				ModelInstance li = new ModelInstance(lash);
				li.transform.setToTranslation(new Vector3(px + fx * 0.35f, 0.40f, pz));
				li.transform.rotate(Vector3.Y, MathUtils.radiansToDegrees * yaw);
				li.transform.rotate(Vector3.Z, flip ? -55f : 55f);
				out.add(li);
			}
		}
	}

	//Part 3b, step 5: hit sparks are emitted by Splash on the target sprite;
	//the particles already face the camera via addParticleCard, and are
	//scaled here by the attacker's weapon (see addHeldWeapon spark card).
	private Model sparkModel(float radius) {
		String key = "spark:" + radius;
		int id = key.hashCode();
		Model cached = billboardCache.get(id);
		if (cached != null) return cached;
		SmartTexture st = TextureCache.get(Assets.Effects.EFFECTS);
		Texture gt = gdxTexture(st);
		if (gt == null) return null;
		RectF fr = null;
		try {
			com.watabou.noosa.TextureFilm tf = new com.watabou.noosa.TextureFilm(st, 16, 16); // whole-sheet frame 0 (star) fallback full
			fr = tf.get(0);
		} catch (Exception ignored) { }
		if (fr == null) fr = new RectF(0f, 0f, 1f, 1f);
		Material mat = new Material(
			TextureAttribute.createDiffuse(gt),
			ColorAttribute.createDiffuse(new Color(1f, 0.9f, 0.4f, 1f)));
		VertexAttributes attrs = new VertexAttributes(
			VertexAttribute.Position(), VertexAttribute.Normal(), VertexAttribute.TexCoords(0));
		ModelBuilder mb = new ModelBuilder();
		mb.begin();
		MeshPartBuilder part = mb.part("spark", GL20.GL_TRIANGLES, attrs, mat);
		float hw = radius;
		short i1 = part.vertex(-hw, -hw, 0f, 0f, 0f, 1f, fr.left, fr.bottom);
		short i2 = part.vertex(hw, -hw, 0f, 0f, 0f, 1f, fr.right, fr.bottom);
		short i3 = part.vertex(hw, hw, 0f, 0f, 0f, 1f, fr.right, fr.top);
		short i4 = part.vertex(-hw, hw, 0f, 0f, 0f, 1f, fr.left, fr.top);
		part.rect(i1, i2, i3, i4);
		Model model = mb.end();
		billboardCache.put(id, model);
		return model;
	}

	// ---- reflection helpers (3D path only; 2D MovieClip fields are untouched) ----
	private static Object curAnimOf(MovieClip mc) {
		initReflection();
		try { return curAnimField != null ? curAnimField.get(mc) : null; }
		catch (Exception e) { return null; }
	}
	private static int curFrameOf(MovieClip mc) {
		initReflection();
		try { Object v = curFrameField != null ? curFrameField.get(mc) : null; return v instanceof Number ? ((Number) v).intValue() : 0; }
		catch (Exception e) { return 0; }
	}
	private static float frameTimerOf(MovieClip mc) {
		initReflection();
		try { Object v = frameTimerField != null ? frameTimerField.get(mc) : null; return v instanceof Number ? ((Number) v).floatValue() : 0f; }
		catch (Exception e) { return 0f; }
	}
	private static boolean finishedOf(MovieClip mc) {
		initReflection();
		try { Object v = finishedField != null ? finishedField.get(mc) : null; return v instanceof Boolean && (Boolean) v; }
		catch (Exception e) { return false; }
	}
	private static boolean isAttackOrZap(CharSprite cs, Object anim) {
		//CharSprite keeps its attack/zap Animation objects as protected fields
		initReflection();
		try {
			if (anim == null || attackAnimField == null || zapAnimField == null) return false;
			return anim == attackAnimField.get(cs) || anim == zapAnimField.get(cs);
		} catch (Exception e) { return false; }
	}
	private float[] attackProgress(CharSprite cs) {
		float delay = 1f / 15f;
		try {
			Object anim = curAnimOf(cs);
			if (anim instanceof MovieClip.Animation) {
				delay = ((MovieClip.Animation) anim).delay;
			}
		} catch (Exception e) { }
		int frames = 4;
		try {
			Object anim = curAnimOf(cs);
			if (anim instanceof MovieClip.Animation) {
				RectF[] fa = ((MovieClip.Animation) anim).frames;
				if (fa != null) frames = fa.length;
			}
		} catch (Exception e) { }
		int fi = curFrameOf(cs);
		float ft = frameTimerOf(cs);
		float p = frames <= 0 ? 0f : (fi + Math.min(1f, ft / Math.max(delay, 1e-4f))) / frames;
		progressScratch[0] = p; progressScratch[1] = fi; return progressScratch; //Part 5: reused, caller reads at once
	}
	private static Item heldItem(Char hero) {
		//direct field/method access: Hero.belongings and Belongings.weapon /
		//attackingWeapon are public. No reflection on this path, so TeaVM
		//needs no typed-getter stubs for the 3D renderer.
		try {
			if (!(hero instanceof Hero)) return null;
			Belongings bel = ((Hero) hero).belongings;
			if (bel == null) return null;
			KindOfWeapon w = bel.weapon;
			if (w != null) return w;
			KindOfWeapon aw = bel.attackingWeapon();
			return aw instanceof Item ? (Item) aw : null;
		} catch (Exception e) { }
		return null;
	}
	private static int attackTargetPos(Char hero) {
		try {
			if (hero instanceof Hero) {
				Char t = ((Hero) hero).attackTarget();
				if (t != null) return t.pos;
			}
		} catch (Exception e) { }
		//zap target is not stored on the hero; fall back to facing tile
		try {
			boolean flip = hero.sprite.flipHorizontal;
			int hx = hero.pos % Dungeon.level.width();
			int hy = hero.pos / Dungeon.level.width();
			int tx = hx + (flip ? -1 : 1);
			if (tx < 0 || tx >= Dungeon.level.width()) return -1;
			return tx + hy * Dungeon.level.width();
		} catch (Exception e) { return -1; }
	}

	/**
	 * Part 3b, step 4: thrown items and spirit arrows. MissileSprites are
	 * ItemSprites moved by a PosTweener every frame; each live one becomes
	 * a spinning camera-facing card at its tweened position (hand height
	 * over the floor line), so it visibly flies hero to target and never
	 * just appears there. Spin uses the sprite's own angle/angularSpeed.
	 */
	private void drawMissiles(Group mobs, Vector3 right) {
		if (mobs == null) return;
		ArrayList<Gizmo> members = membersOf(mobs);
		if (members == null) return;
		//Part 5: reused snapshot (drawMissiles does not recurse into collect).
		ArrayList<Gizmo> snapshot = membersSnapshots[0];
		if (snapshot == null) { snapshot = new ArrayList<>(); membersSnapshots[0] = snapshot; }
		synchronized (members) { snapshot.clear(); snapshot.addAll(members); }
		for (int si = 0; si < snapshot.size(); si++) {
			Gizmo g = snapshot.get(si);
			if (!(g instanceof MissileSprite)) continue;
			MissileSprite ms = (MissileSprite) g;
			if (!ms.exists || !ms.visible || ms.texture == null) continue;
			RectF frame = ms.frame();
			if (frame == null) continue;
			float wTiles = ms.width() / DungeonTilemap.SIZE;
		float hTiles = ms.height() / DungeonTilemap.SIZE;
			if (wTiles <= 0.02f || hTiles <= 0.02f) continue;
			Model model = billboardModel(ms.texture, frame, Math.min(wTiles, 1.2f), Math.min(hTiles, 1.2f),
					spriteTint(ms));
			if (model == null) continue;
			ModelInstance inst = new ModelInstance(model);
			float wx = (ms.x + ms.width() / 2f) / DungeonTilemap.SIZE;
			float wz = (ms.y + ms.height() / 2f) / DungeonTilemap.SIZE;
			float yaw = (float) Math.atan2(-right.z, right.x);
			inst.transform.setToTranslation(new Vector3(wx, 0.55f, wz));
			inst.transform.rotate(Vector3.Y, MathUtils.radiansToDegrees * yaw);
			inst.transform.rotate(Vector3.Z, ms.angle);
			if (ms.flipHorizontal) inst.transform.scale(-1f, 1f, 1f);
			glRender("missile", inst);
		}
	}

	/**
	 * Part 3b, step 6: wands and ranged effects keep their world length and
	 * direction; the card faces the camera only across its width. Beams
	 * (Beam/Effects images, lightning arcs, chains) store length in
	 * scale.x and direction in angle, so a beam that goes north draws
	 * north. MagicMissile emitters are particle cards along their path;
	 * cone emitters fan out in the attack direction. Splash hit bursts
	 * are re-centred at hit height on their target tile.
	 */
	private void drawEmitters(Group emitters, Vector3 right) {
		if (emitters == null || Dungeon.level == null) return;
		//Splash bursts land on chars; scale them by the hero's held weapon
		//(dagger small, greataxe big) when the hero is attacking, else 1.
		float mul = 1f;
		try {
			Item held = heldItem(Dungeon.hero);
			if (held != null) mul = Math.max(0.7f, Math.min(1.6f, hitSparkRadius(held) / 0.65f));
		} catch (Exception ignored) { }
		ArrayList<ModelInstance> instances = effectInstances;
		instances.clear();
		collectEffects(emitters, right, instances, 0, mul);
		glRenderList("emitter", instances);
		instances.clear();
	}


	/** Fix 1 (void sprites): a sprite may draw only when its tile is a
	 *  seen or remembered floor tile. "Floor tile" = not a wall-family
	 *  tile (wall, deco, bookshelf, solid door, secret door, exit door,
	 *  statue, region deco, mine crystal/boulder). Barricade and alchemy
	 *  pot tiles are solid objects too, never sprite ground. Water and
	 *  chasm also excluded. Bounds-checked. */
	private boolean spriteTileOk(int pos) {
		if (Dungeon.level == null || pos < 0) return false;
		int[] map = Dungeon.level.map;
		if (map == null || pos >= map.length) return false;
		int t = map[pos];
		if (t == Terrain.WALL || t == Terrain.WALL_DECO || t == Terrain.BOOKSHELF
				|| t == Terrain.SECRET_DOOR || t == Terrain.LOCKED_EXIT || t == Terrain.UNLOCKED_EXIT
				|| t == Terrain.STATUE || t == Terrain.STATUE_SP
				|| t == Terrain.REGION_DECO || t == Terrain.REGION_DECO_ALT
				|| t == Terrain.MINE_CRYSTAL || t == Terrain.MINE_BOULDER
				|| t == Terrain.BARRICADE || t == Terrain.ALCHEMY
				|| t == Terrain.WATER || t == Terrain.CHASM) return false;
		if (DungeonTileSheet.doorTile(t) && t != Terrain.OPEN_DOOR) return false;
		return fogTint(pos) > 0f;
	}

	/** Mobs stand on water in the original game (water is passable), so a mob
	 *  on a seen water tile is drawn, like 2D. Chasms and solid tiles stay
	 *  excluded; heap items keep the stricter spriteTileOk rule (never on
	 *  water or chasm). */
	private boolean mobTileOk(int pos) {
		if (Dungeon.level == null || pos < 0) return false;
		int[] map = Dungeon.level.map;
		if (map == null || pos >= map.length) return false;
		if (map[pos] == Terrain.WATER) return fogTint(pos) > 0f;
		return spriteTileOk(pos);
	}

	private void drawCutouts(Vector3 right) {
		if (Dungeon.level == null) return;

		ArrayList<ModelInstance> instances = cutoutInstances;
		instances.clear();

		//hero + mobs (only those in FOV, mirroring the 2D visibility rules).
		//Hit flash: CharSprite.flash() sets ra=ga=ba=1 on the sprite itself;
		//addCutout passes those into the card tint, so the flash shows in 3D
		//at the same strength as in 2D. No separate effect card is needed.
		if (Dungeon.hero != null && Dungeon.hero.sprite != null) {
			addCutout(instances, Dungeon.hero.sprite, Dungeon.hero.pos, right, true);
			//held weapon in the hero hand, while the attack/zap motion plays
			addHeldWeapon(instances, Dungeon.hero, right);
		}
		for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
			if (mob.sprite == null) continue;
			//Bug 4: also draw mobs on visited (fog-tinted) tiles, not only
			//heroFOV. The 2D health indicator group stays visible over 3D,
			//so a mob skipped here showed as a lone green bar with no body.
			if (!mobTileOk(mob.pos)) continue; //fix 1: never in the void, even when visibleOutOfFFOV
			addCutout(instances, mob.sprite, mob.pos, right, true);
		}

		//heap items on the ground, each with its own height/lift from the
		//item-class table below (a sword stands tall, a ring sits low)
		for (Heap heap : Dungeon.level.heaps.valueList()) {
			if (heap.sprite == null) continue;
			if (!spriteTileOk(heap.pos)) continue; //fix 1: items only on seen floor
			addHeapCutout(instances, heap, right);
		}

		//Depth 5: far-to-near by tile row (south larger z drawn last),
		//so actors/items stand above the floor and never under a wall.
		instances.sort((a, b) -> Float.compare(a.transform.val[14], b.transform.val[14]));
		for (ModelInstance inst : instances) {
			glRender("cutout", inst);
		}
		instances.clear();
	}

	/** Depth 5: one soft dark contact-shadow quad (unit, scaled per use).
	 *  Built once; every actor/item gets an instance at the floor top. */
	private Model shadowModel() {
		if (shadowModel != null) return shadowModel;
		VertexAttributes attrs = new VertexAttributes(
			VertexAttribute.Position(), VertexAttribute.Normal(),
			VertexAttribute.TexCoords(0), VertexAttribute.ColorUnpacked());
		Material mat = new Material(
			ColorAttribute.createDiffuse(new Color(0f, 0f, 0f, 0.42f)),
			new BlendingAttribute(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA),
			IntAttribute.createCullFace(0));
		ModelBuilder mb = new ModelBuilder();
		mb.begin();
		MeshPartBuilder part = mb.part("shadow", GL20.GL_TRIANGLES, attrs, mat);
		Color c = new Color(0f, 0f, 0f, 0.42f);
		short i1 = part.vertex(-0.5f, 0f, -0.5f, 0f,1f,0f, 0f,0f, c.r,c.g,c.b,c.a);
		short i2 = part.vertex(-0.5f, 0f, 0.5f, 0f,1f,0f, 0f,1f, c.r,c.g,c.b,c.a);
		short i3 = part.vertex(0.5f, 0f, 0.5f, 0f,1f,0f, 1f,1f, c.r,c.g,c.b,c.a);
		short i4 = part.vertex(0.5f, 0f, -0.5f, 0f,1f,0f, 1f,0f, c.r,c.g,c.b,c.a);
		part.rect(i1, i2, i3, i4);
		shadowModel = mb.end();
		depthShadowCount++;
		return shadowModel;
	}

	private void addShadow(ArrayList<ModelInstance> out, float cx, float cz, float size) {
		Model m = shadowModel();
		if (m == null) return;
		ModelInstance inst = new ModelInstance(m);
		inst.transform.setToTranslation(new Vector3(cx, FLOOR_TOP + 0.02f, cz));
		inst.transform.scale(size, 1f, size * 0.8f);
		out.add(inst);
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

		//Part 5: at the flat top-down tilt a vertical card is edge-on and
		//would vanish. Lie the card down on the floor (rotated 90 degrees
		//into the ground plane), so the hero and mobs stay readable as
		//flat figures seen from above, like the 2D map.
		float baseY = actor ? FLOOR_TOP : FLOOR_TOP + 0.02f; //depth 5: stand on the floor top
		float yaw = (float) Math.atan2(-right.z, right.x);
		float cx0 = (pos % Dungeon.level.width() + 0.5f) * TILE;
		float cz0 = (pos / Dungeon.level.width() + 0.5f) * TILE;
		if (flatCards) {
			Model model = billboardModel(sprite, frame, wTiles, hTiles);
			if (model == null) return;
			addShadow(out, cx0, cz0, Math.max(wTiles, 0.55f));
			ModelInstance inst = new ModelInstance(model);
			//lay the card flat: tip it toward the south (+z) so the sprite's
			//head points north on screen, matching the 2D orientation
			inst.transform.setToTranslation(new Vector3(cx0, FLOOR_TOP + 0.06f, cz0));
			inst.transform.rotate(Vector3.X, -90f);
			//card geometry runs y=0..h from its base; after the -90 tip it runs
			//north from the tile centre, so shift half its height south to
			//centre it on the tile (the hero marker stays on the hero tile)
			inst.transform.translate(0f, 0f, hTiles * 0.5f);
			if (sprite.flipHorizontal) inst.transform.scale(-1f, 1f, 1f);
			out.add(inst);
			return;
		}
		float tx = pos % Dungeon.level.width();
		int ty = pos / Dungeon.level.width();
		float cx = (tx + 0.5f) * TILE;
		float cz = (ty + 0.5f) * TILE;

		Model model = voxelModel(sprite.texture, frame, wTiles, hTiles, actor ? 0.30f : 0.28f, spriteDiffuse(sprite)); //items (non-actor) keep at least 0.25 depth; actors stay shallower so faces read
		if (model == null) { if (!actor) System.err.println("WEBBENCH ITEMBRANCH kind=addCutout branch=card"); model = billboardModel(sprite, frame, wTiles, hTiles); }
		if (model == null) return;

		addShadow(out, cx, cz, Math.max(wTiles, 0.55f));
		ModelInstance inst = new ModelInstance(model);
		//yaw the card so its local +x runs along the camera right vector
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

/*2D verbatim: tex * uColorM + uColorA -> r = tex*rm + ra. The
	 * additive fields (ra/ga/ba = 0 normally) are NOT a diffuse.
	 * Passing ra/ga/ba/aa as the card diffuse made every plain sprite
	 * transparent black (the web symptom: geometry only). rm/gm/bm/am
	 * is the real multiply, and flash() sets ra=ga=ba=1 while am stays
	 * 1, so adding the clamped sum keeps the hit flash exactly as in 2D. */
	private Color spriteTint(Image img) { return spriteDiffuse(img); }

	private Model billboardModel(SmartTexture tex, RectF frame, float wTiles, float hTiles, Color c) {
		return billboardModel(tex, frame, wTiles, hTiles, c.r, c.g, c.b, c.a);
	}

	private Color spriteDiffuse(Image img) {
		float r = clamp01(img.rm + img.ra), g = clamp01(img.gm + img.ga), b = clamp01(img.bm + img.ba);
		return new Color(r, g, b, clamp01(img.am + img.aa));
	}

	private static float clamp01(float v) { return v < 0f ? 0f : (v > 1f ? 1f : v); }

	private Model billboardModel(Image sprite, RectF frame, float wTiles, float hTiles) {
		Color c = spriteDiffuse(sprite);
		return billboardModel(sprite.texture, frame, wTiles, hTiles, c.r, c.g, c.b, c.a);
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
			ColorAttribute.createDiffuse(new Color(tr, tg, tb, ta)),
			new BlendingAttribute(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA),
			IntAttribute.createCullFace(0));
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

	/** Screen tap -> tile in 3D. The hit tile is the first tile the ray
	 *  meets: it tests each tile top (floor top, raised tops, wall tops)
	 *  and each tile front/side face, then takes the nearest hit. A tap
	 *  on a wall front picks the wall tile; a tap on a raised edge picks
	 *  that tile, not the floor behind it. One tap, one tile: the caller
	 *  (CellSelector) applies the original rule to that tile. */
	public int screenToTile3D(Camera3D cam3d, int screenX, int screenY) {
		if (cam3d == null || Dungeon.level == null) return -1;
		com.badlogic.gdx.math.collision.Ray ray = cam3d.pickRay(screenX, screenY);
		int w = Dungeon.level.width(), h = Dungeon.level.height();
		float bestT = Float.MAX_VALUE; int best = -1;
		Vector3 o = ray.origin, d = ray.direction;
		//near ray start: only tiles within 16 of the floor-plane point matter
		int cx = (int) Math.floor(hitX(o, d, FLOOR_TOP)), cz = (int) Math.floor(hitZ(o, d, FLOOR_TOP));
		for (int ty = Math.max(0, cz - 4); ty <= Math.min(h - 1, cz + 4); ty++) {
			for (int tx = Math.max(0, cx - 4); tx <= Math.min(w - 1, cx + 4); tx++) {
				int pos = tx + ty * w;
				float top = pickTop(d, o, tx, ty);
				if (top < 0f) continue;
				float t = rayBox(o, d, tx, top, ty, tx + 1, 0f, ty + 1);
				if (t >= 0f && t < bestT) { bestT = t; best = pos; }
			}
		}
		lastPickTile = best;
		return best;
	}
	public int getLastPickTile() { return lastPickTile; }
	private float hitX(Vector3 o, Vector3 d, float y) { return Math.abs(d.y) < 1e-6f ? o.x : o.x + d.x * ((y - o.y) / d.y); }
	private float hitZ(Vector3 o, Vector3 d, float y) { return Math.abs(d.y) < 1e-6f ? o.z : o.z + d.z * ((y - o.y) / d.y); }
	/** Top height a tap can land on for this tile: wall 0.7 (cut tiles 0.75x
	 *  are near enough), block/table heights, floor 0.18, water surface. */
	private float pickTop(Vector3 d, Vector3 o, int tx, int ty) {
		int pos = tx + ty * Dungeon.level.width();
		int terr = pos < Dungeon.level.map.length ? Dungeon.level.map[pos] : -1;
		if (terr == Terrain.WATER) return WATER_SURF;
		if (terr == Terrain.WALL || terr == Terrain.WALL_DECO || terr == Terrain.BOOKSHELF) return 0.7f;
		if (DungeonTileSheet.doorTile(terr) || terr == Terrain.SECRET_DOOR) return 0.7f;
		if (terr == Terrain.BARRICADE || terr == Terrain.ALCHEMY) return 0.5f;
		if (terr == Terrain.STATUE || terr == Terrain.STATUE_SP) return 0.8f;
		if (terr == Terrain.PEDESTAL) return 0.5f;
		if (terr == Terrain.HIGH_GRASS || terr == Terrain.FURROWED_GRASS) return 0.45f;
		return FLOOR_TOP;
	}
	/** Slab-box ray test (AABB). Returns t for the entry face or -1. */
	private float rayBox(Vector3 o, Vector3 d, float x0, float y0, float z0, float x1, float y1, float z1) {
		float tmin = 0f, tmax = Float.MAX_VALUE;
		if (Math.abs(d.x) < 1e-8f) { if (o.x < x0 || o.x > x1) return -1f; }
		else { float ta = (x0 - o.x) / d.x, tb = (x1 - o.x) / d.x; tmin = Math.max(tmin, Math.min(ta, tb)); tmax = Math.min(tmax, Math.max(ta, tb)); }
		if (Math.abs(d.y) < 1e-8f) { if (o.y < y0 || o.y > y1) return -1f; }
		else { float ta = (y0 - o.y) / d.y, tb = (y1 - o.y) / d.y; tmin = Math.max(tmin, Math.min(ta, tb)); tmax = Math.min(tmax, Math.max(ta, tb)); }
		if (Math.abs(d.z) < 1e-8f) { if (o.z < z0 || o.z > z1) return -1f; }
		else { float ta = (z0 - o.z) / d.z, tb = (z1 - o.z) / d.z; tmin = Math.max(tmin, Math.min(ta, tb)); tmax = Math.min(tmax, Math.max(ta, tb)); }
		return tmax >= Math.max(tmin, 0f) ? Math.max(tmin, 0f) : -1f;
	}
	public void dispose() {
		if (levelModel != null) {
			levelModel.dispose();
			levelModel = null;
			levelInstance = null;
		}
		if (levelSideModel != null) {
			levelSideModel.dispose();
			levelSideModel = null;
			levelSideInstance = null;
		}
		if (raisedModel != null) {
			raisedModel.dispose();
			raisedModel = null;
			raisedInstance = null;
		}
		if (raisedSideModel != null) {
			raisedSideModel.dispose();
			raisedSideModel = null;
			raisedSideInstance = null;
		}
		if (waterModel != null) {
			waterModel.dispose();
			waterModel = null;
			waterInstance = null;
			waterMesh = null;
			waterBaseVerts = null;
			waterVerts = null;
		}
		lastFogHeroPos = -1;
		lastWaterFrame = -1f;
		for (Model m : billboardCache.valueList()) {
			if (m != null) m.dispose();
		}
		billboardCache.clear();
		for (Model m : voxelCache.valueList()) {
			if (m != null) m.dispose();
		}
		voxelCache.clear();
	}
}
