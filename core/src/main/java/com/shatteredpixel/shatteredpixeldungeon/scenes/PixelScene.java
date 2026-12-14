/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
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

package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.badlogic.gdx.Input;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.effects.BadgeBanner;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.TitleBackground;
import com.shatteredpixel.shatteredpixeldungeon.ui.Tooltip;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.Holiday;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndJournal;
import com.watabou.gltextures.TextureCache;
import com.watabou.glwrap.Blending;
import com.watabou.input.ControllerHandler;
import com.watabou.input.KeyEvent;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.BitmapText.Font;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Image;
import com.watabou.noosa.NoosaScript;
import com.watabou.noosa.Scene;
import com.watabou.noosa.Visual;
import com.watabou.noosa.ui.Component;
import com.watabou.noosa.ui.Cursor;
import com.watabou.utils.Callback;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.GameMath;
import com.watabou.utils.PlatformSupport;
import com.watabou.utils.PointF;
import com.watabou.utils.RectF;
import com.watabou.utils.Reflection;
import com.watabou.utils.Signal;

import java.util.ArrayList;

public class PixelScene extends Scene {

	// Minimum virtual display size for mobile portrait orientation
	public static final float MIN_WIDTH_P = 135;
	public static final float MIN_HEIGHT_P = 225;

	// Minimum virtual display size for mobile landscape orientation
	public static final float MIN_WIDTH_L = 240;
	public static final float MIN_HEIGHT_L = 160;

	// Minimum virtual display size for full desktop UI (landscape only)
	//TODO maybe include another scale for mixed UI? might make it more accessible to mobile devices
	// mixed UI has similar requirements to mobile landscape tbh... Maybe just merge them?
	// mixed UI can possible be used on mobile portrait for tablets though.. Does that happen often?
	public static final float MIN_WIDTH_FULL = 360;
	public static final float MIN_HEIGHT_FULL = 200;

	public static int defaultZoom = 0;
	public static int maxDefaultZoom = 0;
	public static float minZoom;
	public static float maxZoom;

	public static Camera uiCamera;

	//stylized 3x5 bitmapped pixel font. Only latin characters supported.
	public static BitmapText.Font pixelFont;

	protected boolean inGameScene = false;

	private Signal.Listener<KeyEvent> fullscreenListener;

	@Override
	public void create() {

		super.create();

		GameScene.scene = null;

		//flush the texture cache whenever moving from ingame to menu, helps reduce memory load
		if (!inGameScene && InterlevelScene.lastRegion != -1){
			InterlevelScene.lastRegion = -1;
			TextureCache.clear();
			TitleBackground.reset();
			//good time to clear holiday cache as well
			Holiday.clearCachedHoliday();
		}

		float minWidth, minHeight, scaleFactor;
		if (SPDSettings.interfaceSize() > 0){
			minWidth = MIN_WIDTH_FULL;
			minHeight = MIN_HEIGHT_FULL;
			scaleFactor = 3.75f;
		} else if (landscape()) {
			minWidth = MIN_WIDTH_L;
			minHeight = MIN_HEIGHT_L;
			scaleFactor = 2.5f;
		} else {
			minWidth = MIN_WIDTH_P;
			minHeight = MIN_HEIGHT_P;
			scaleFactor = 2.5f;
		}

		//TODO all insets? or just blockers?
		RectF insets = Game.platform.getSafeInsets(PlatformSupport.INSET_ALL);

		float w = Game.width - insets.left - insets.right;
		float h = Game.height - insets.top - insets.bottom;

		maxDefaultZoom = (int)Math.min(w/minWidth, h/minHeight);
		maxDefaultZoom = Math.max(2, maxDefaultZoom);
		defaultZoom = SPDSettings.scale();

		if (defaultZoom < Math.ceil( Game.density * 2 ) || defaultZoom > maxDefaultZoom){
			defaultZoom = (int)GameMath.gate(2, (int)Math.ceil( Game.density * scaleFactor ), maxDefaultZoom);

			if (SPDSettings.interfaceSize() > 0 && defaultZoom < (maxDefaultZoom+1)/2){
				defaultZoom = (maxDefaultZoom+1)/2;
			}
		}

		// Web bench only: at phone widths (<=480px) the mobile zoom of 3 makes
		// the HUD tiny and clipped. Cap to 2 so the full-width UI fits and is
		// readable. Desktop/Android/iOS unaffected (WebGL-gated, narrow only).
		if (DeviceCompat.isWebGL() && Game.width <= 480 && defaultZoom > 2){
			defaultZoom = 2;
		}

		minZoom = 1;
		maxZoom = defaultZoom * 2;

		Camera.reset( new PixelCamera( defaultZoom ) );

		float uiZoom = defaultZoom;
		uiCamera = Camera.createFullscreen( uiZoom );
		Camera.add( uiCamera );

		// 3x5 (6)
		pixelFont = Font.colorMarked(
			TextureCache.get( Assets.Fonts.PIXELFONT), 0x00000000, BitmapText.Font.LATIN_FULL );
		pixelFont.baseLine = 6;
		pixelFont.tracking = -1;
		
		//set up the texture size which rendered text will use for any new glyphs.
		int renderedTextPageSize;
		if (defaultZoom <= 3){
			renderedTextPageSize = 256;
		} else if (defaultZoom <= 8){
			renderedTextPageSize = 512;
		} else {
			renderedTextPageSize = 1024;
		}
		//asian languages have many more unique characters, so increase texture size to anticipate that
		if (Messages.lang() == Languages.CHI_SMPL || Messages.lang() == Languages.CHI_TRAD ||
				Messages.lang() == Languages.KOREAN || Messages.lang() == Languages.JAPANESE){
			renderedTextPageSize *= 2;
		}
		Game.platform.setupFontGenerators(renderedTextPageSize, SPDSettings.systemFont());

		Tooltip.resetLastUsedTime();

		Cursor.setCustomCursor(Cursor.Type.DEFAULT, defaultZoom);

		// 0.8/0.91/1/1.11/1.25
		NoosaScript.brightness(1f/(1f-SPDSettings.brightness()/10f));

	}

	@Override
	public void update() {
		//we create this here so that it is last in the scene
		if (DeviceCompat.isDesktop() && fullscreenListener == null){
			KeyEvent.addKeyListener(fullscreenListener = new Signal.Listener<KeyEvent>() {

				private boolean alt;
				private boolean enter;

				@Override
				public boolean onSignal(KeyEvent keyEvent) {

					//we don't use keybindings for these as we want the user to be able to
					// bind these keys to other actions when pressed individually
					if (keyEvent.code == Input.Keys.ALT_RIGHT){
						alt = keyEvent.pressed;
					} else if (keyEvent.code == Input.Keys.ENTER){
						enter = keyEvent.pressed;
					}

					if (alt && enter){
						SPDSettings.fullscreen(!SPDSettings.fullscreen());
						return true;
					}

					return false;
				}
			});
		}

		super.update();
		//20% deadzone
		if (!Cursor.isCursorCaptured()) {
			if (Math.abs(ControllerHandler.rightStickPosition.x) >= 0.2f
					|| Math.abs(ControllerHandler.rightStickPosition.y) >= 0.2f) {
				if (!ControllerHandler.controllerPointerActive()) {
					ControllerHandler.setControllerPointer(true);
				}

				int sensitivity = SPDSettings.controllerPointerSensitivity() * 100;

				//cursor moves 100xsens scaled pixels per second at full speed
				//35x at 50% movement, ~9x at 20% deadzone threshold
				float xMove = (float) Math.pow(Math.abs(ControllerHandler.rightStickPosition.x), 1.5);
				if (ControllerHandler.rightStickPosition.x < 0) xMove = -xMove;

				float yMove = (float) Math.pow(Math.abs(ControllerHandler.rightStickPosition.y), 1.5);
				if (ControllerHandler.rightStickPosition.y < 0) yMove = -yMove;

				PointF virtualCursorPos = ControllerHandler.getControllerPointerPos();
				virtualCursorPos.x += defaultZoom * sensitivity * Game.elapsed * xMove;
				virtualCursorPos.y += defaultZoom * sensitivity * Game.elapsed * yMove;

				PointF cameraShift = new PointF();

				if (virtualCursorPos.x < 0){
					cameraShift.x = virtualCursorPos.x;
					virtualCursorPos.x = 0;
				} else if (virtualCursorPos.x > Camera.main.screenWidth()){
					cameraShift.x = (virtualCursorPos.x - Camera.main.screenWidth());
					virtualCursorPos.x = Camera.main.screenWidth();
				}

				if (virtualCursorPos.y < 0){
					cameraShift.y = virtualCursorPos.y;
					virtualCursorPos.y = 0;
				} else if (virtualCursorPos.y > Camera.main.screenHeight()){
					cameraShift.y = (virtualCursorPos.y - Camera.main.screenHeight());
					virtualCursorPos.y = Camera.main.screenHeight();
				}

				cameraShift.invScale(Camera.main.zoom);
				cameraShift.x *= Camera.main.edgeScroll.x;
				cameraShift.y *= Camera.main.edgeScroll.y;
				if (cameraShift.length() > 0){
					Camera.main.shift(cameraShift);
				}
				ControllerHandler.updateControllerPointer(virtualCursorPos, true);
			}
		}
	}

	private Image cursor = null;

	@Override
	public synchronized void draw() {
		super.draw();

		//cursor is separate from the rest of the scene, always appears above
		if (ControllerHandler.controllerPointerActive()){
			if (cursor == null){
				cursor = new Image(Cursor.Type.CONTROLLER.file);
			}

			PointF virtualCursorPos = ControllerHandler.getControllerPointerPos();
			cursor.x = (virtualCursorPos.x / defaultZoom) - cursor.width()/2f;
			cursor.y = (virtualCursorPos.y / defaultZoom) - cursor.height()/2f;
			cursor.camera = uiCamera;
			align(cursor);
			cursor.draw();
		}
	}

	//this system only preserves windows with a public zero-arg constructor
	private static ArrayList<Class<?extends Window>> savedWindows = new ArrayList<>();
	private static Class<?extends PixelScene> savedClass = null;
	
	public synchronized void saveWindows(){
		if (members == null) return;

		savedWindows.clear();
		savedClass = getClass();
		for (Gizmo g : members.toArray(new Gizmo[0])){
			if (g instanceof Window){
				savedWindows.add((Class<? extends Window>) g.getClass());
			}
		}
	}
	
	public synchronized void restoreWindows(){
		if (getClass().equals(savedClass)){
			for (Class<?extends Window> w : savedWindows){
				try{
					add(Reflection.newInstanceUnhandled(w));
				} catch (Exception e){
					//just eat the exception
				}
			}
		}
		savedWindows.clear();
	}

	@Override
	public void destroy() {
		super.destroy();
		PointerEvent.clearListeners();
		if (fullscreenListener != null){
			KeyEvent.removeKeyListener(fullscreenListener);
		}
		if (cursor != null){
			cursor.destroy();
		}
	}

	// Web bench only: BitmapText-backed stand-in for RenderedTextBlock.
	// Keeps the surface windows use (text, maxWidth, hardlight,
	// resetColor, alpha, invert, align, highlighting, zoom) but
	// draws with the pixel font, which is proven correct here.
	// Highlighted words draw in TITLE_COLOR. Size N uses glyph
	// scale N/6 so blocks keep their old heights.
	private static class WebTextBlock extends RenderedTextBlock {

		private final ArrayList<BitmapText> runs = new ArrayList<>();
		private final ArrayList<Float> runLineX = new ArrayList<>();
		private String plainText = "";
		private int blockSize;
		private int webColor = -1;
		private int hlColor = Window.TITLE_COLOR;
		private boolean hlEnabled = true;
		private int alignMode = LEFT_ALIGN;
		private int maxW = Integer.MAX_VALUE;
		private float scaleFactor = 1f;
		private boolean invertOn = false;
		private float alphaVal = 1f;

		WebTextBlock(int size){
			super(size);
			blockSize = size;
		}

		private float glyphScale(){
			return scaleFactor * (blockSize / 6f);
		}

		private float glyphH(){
			return 6f * glyphScale();
		}

		private static float textW(String s){
			if (pixelFont == null) return s.length() * 2f;
			BitmapText bt = new BitmapText(s, pixelFont);
			bt.measure();
			return bt.width();
		}

		@Override
		public synchronized void text(String t){
			clear();
			runs.clear();
			runLineX.clear();
			if (t == null) t = "";
			plainText = t;
			super.text(t);
			rebuild();
		}

		@Override
		public synchronized void tokens(String... words){
			StringBuilder full = new StringBuilder();
			for (String w : words) full.append(w);
			text(full.toString());
		}

		@Override
		public String text(){
			return plainText;
		}

		private float spaceW(){
			if (pixelFont == null) return 2f;
			BitmapText bt = new BitmapText(" ", pixelFont);
			bt.measure();
			return Math.max(1f, bt.width());
		}

		private void rebuild(){
			for (BitmapText bt : runs) remove(bt);
			runs.clear();
			runLineX.clear();
			float maxWidthPx = (maxW == Integer.MAX_VALUE) ? 1e9f : (float)maxW;
			float sw = spaceW() * glyphScale();
			nLines = 0;
			float maxLineW = 0;
			float totalH = 0;
			String[] paras = plainText.split("\n", -1);
			for (String para : paras){
				ArrayList<String[]> segs = new ArrayList<>();
				boolean hl = false;
				if (hlEnabled){
					int i = 0;
					StringBuilder cur = new StringBuilder();
					while (i < para.length()){
						if (para.startsWith("**", i)){
							if (cur.length() > 0){ segs.add(new String[]{cur.toString(), hl ? "1" : "0"}); cur = new StringBuilder(); }
							hl = !hl; i += 2;
						} else if (para.charAt(i) == '_'){
							if (cur.length() > 0){ segs.add(new String[]{cur.toString(), hl ? "1" : "0"}); cur = new StringBuilder(); }
							hl = !hl; i += 1;
						} else { cur.append(para.charAt(i)); i++; }
					}
					if (cur.length() > 0) segs.add(new String[]{cur.toString(), hl ? "1" : "0"});
				} else {
					segs.add(new String[]{para, "0"});
				}
				ArrayList<String[]> words = new ArrayList<>();
				for (String[] seg : segs){
					String[] ws = seg[0].split(" ", -1);
					for (String w : ws) if (w.length() > 0) words.add(new String[]{w, seg[1]});
				}
				if (words.isEmpty()){ nLines++; totalH += glyphH() + 2f; continue; }
				ArrayList<ArrayList<String[]>> wrap = new ArrayList<>();
				ArrayList<String[]> curLine = new ArrayList<>();
				float curW = 0;
				for (String[] w : words){
					float ww = textW(w[0]) * glyphScale();
					float add = curLine.isEmpty() ? ww : curW + sw + ww;
					if (!curLine.isEmpty() && add > maxWidthPx){
						wrap.add(curLine);
						curLine = new ArrayList<>();
						curLine.add(w);
						curW = ww;
					} else { curLine.add(w); curW = add; }
				}
				if (!curLine.isEmpty()) wrap.add(curLine);
				for (ArrayList<String[]> wl : wrap){
					nLines++;
					totalH += glyphH() + 2f;
					float lx = 0;
					String curStr = null;
					int curHl = -1;
					for (int wi = 0; wi < wl.size(); wi++){
						String[] w = wl.get(wi);
						int wHl = "1".equals(w[1]) ? 1 : 0;
						if (curStr == null || wHl != curHl){
							if (curStr != null) lx = flushRun(curStr, curHl, lx);
							curStr = w[0]; curHl = wHl;
						} else { curStr += " " + w[0]; }
						if (wi == wl.size() - 1 && curStr != null) lx = flushRun(curStr, curHl, lx);
					}
					if (lx > maxLineW) maxLineW = lx;
				}
			}
			width = maxLineW;
			height = (totalH > 0) ? totalH - 2f : 0;
			if (nLines == 0) nLines = 1;
			layout();
		}

		private float flushRun(String s, int hl, float lx){
			BitmapText bt = new BitmapText(s, pixelFont);
			bt.measure();
			bt.scale.set(glyphScale());
			bt.x = lx;
			bt.y = 0;
			runLineX.add(lx);
			applyColor(bt, hl);
			runs.add(bt);
			add(bt);
			return lx + bt.width() * glyphScale();
		}

		private void applyColor(BitmapText bt, int hl){
			if (invertOn){
				bt.ra = 0.77f; bt.ga = 0.73f; bt.ba = 0.62f;
				bt.rm = -0.77f; bt.gm = -0.73f; bt.bm = -0.62f;
			} else if (hl == 1){
				bt.hardlight(hlColor);
			} else if (webColor != -1){
				bt.hardlight(webColor);
			} else {
				bt.resetColor();
			}
			bt.alpha(alphaVal);
		}

		@Override
		public synchronized void hardlight(int color){
			webColor = color;
			rebuild();
		}

		@Override
		public synchronized void resetColor(){
			webColor = -1;
			rebuild();
		}

		@Override
		public synchronized void alpha(float value){
			alphaVal = value;
			for (BitmapText bt : runs) bt.alpha(value);
		}

		@Override
		public synchronized void invert(){
			invertOn = true;
			rebuild();
		}

		@Override
		public synchronized void align(int align){
			alignMode = align;
			layout();
		}

		@Override
		public synchronized void setHightlighting(boolean enabled){
			setHightlighting(enabled, Window.TITLE_COLOR);
		}

		@Override
		public synchronized void setHightlighting(boolean enabled, int color){
			if (enabled != hlEnabled || color != hlColor){
				hlEnabled = enabled;
				hlColor = color;
				rebuild();
			}
		}

		@Override
		public synchronized void zoom(float zoom){
			scaleFactor = zoom;
			rebuild();
		}

		@Override
		public void maxWidth(int mw){
			if (maxW != mw){
				maxW = mw;
				super.maxWidth(mw);
				rebuild();
			}
		}

		@Override
		public int maxWidth(){
			return maxW;
		}

		@Override
		public synchronized void text(String t, int mw){
			maxW = mw;
			super.maxWidth(mw);
			text(t);
		}

		@Override
		protected synchronized void layout(){
			super.layout();
			if (runs.isEmpty()){ height = 0; return; }
			// runs are in reading order; a run with stored x 0 after
			// the first starts a new line (flushRun resets lx per line)
			float ly = y;
			float prevStoredX = -1;
			float lineStart = Float.MAX_VALUE;
			float lineEnd = -Float.MAX_VALUE;
			for (int i = 0; i < runs.size(); i++){
				BitmapText bt = runs.get(i);
				float storedX = runLineX.get(i);
				if (i > 0 && storedX == 0f){
					finishLine(lineStart, lineEnd);
					ly += glyphH() + 2f;
					lineStart = Float.MAX_VALUE; lineEnd = -Float.MAX_VALUE;
				}
				bt.x = x + storedX;
				bt.y = ly;
				lineStart = Math.min(lineStart, bt.x);
				lineEnd = Math.max(lineEnd, bt.x + bt.width() * glyphScale());
				prevStoredX = storedX;
			}
			finishLine(lineStart, lineEnd);
			height = (ly - y) + glyphH();
		}

		private void finishLine(float lineStart, float lineEnd){
			if (alignMode == LEFT_ALIGN) return;
			if (lineStart == Float.MAX_VALUE) return;
			float lineW = lineEnd - lineStart;
			float shift = (alignMode == CENTER_ALIGN) ? (width - lineW) / 2f : (width - lineW);
			if (shift == 0) return;
			for (int i = 0; i < runs.size(); i++){
				if (runs.get(i).y == y + (linesBefore(i) * (glyphH() + 2f))){
					runs.get(i).x += shift;
				}
			}
		}

		private int linesBefore(int idx){
			int n = 0;
			for (int i = 1; i <= idx && i < runs.size(); i++){
				if (runLineX.get(i) == 0f) n++;
			}
			return n;
		}
	}

	public static boolean landscape(){
		return SPDSettings.interfaceSize() > 0 || Game.width > Game.height;
	}


	public static RenderedTextBlock renderTextBlock(int size ){
		return renderTextBlock("", size);
	}

	public static RenderedTextBlock renderTextBlock(String text, int size ){
		//some systems (macOS mainly) require this back buffer check to ensure
		// that we're working with real pixels, not logical ones
		float scale = DeviceCompat.getRealPixelScaleX();
		// Web bench only: the libGDX BitmapFont path inside
		// RenderedText draws wrong glyph shapes on this backend
		// (proven). BitmapText over the 2D pixel font draws true
		// shapes (version label, GameLog). Route every window text
		// block through that path. Desktop/Android/iOS unchanged.
		if (DeviceCompat.isWebGL()){
			RenderedTextBlock webResult = new WebTextBlock(size);
			webResult.zoom(1f);
			if (text != null && !text.equals("")) webResult.text(text);
			return webResult;
		}
		RenderedTextBlock result = new RenderedTextBlock( text, size*Math.round(defaultZoom*scale));
		result.zoom(1/(float)Math.round(defaultZoom*scale));
		return result;
	}

	/**
	 * These methods align UI elements to device pixels.
	 * e.g. if we have a scale of 3x then valid positions are #.0, #.33, #.67
	 */

	public static float align( float pos ) {
		return Math.round(pos * defaultZoom) / (float)defaultZoom;
	}

	public static float align( Camera camera, float pos ) {
		return Math.round(pos * camera.zoom) / camera.zoom;
	}

	public static void align( Visual v ) {
		v.x = align( v.x );
		v.y = align( v.y );
	}

	public static void align( Component c ){
		c.setPos(align(c.left()), align(c.top()));
	}

	public static boolean noFade = false;
	protected void fadeIn() {
		if (noFade) {
			noFade = false;
		} else {
			fadeIn( 0xFF000000, false );
		}
	}
	
	protected void fadeIn( int color, boolean light ) {
		add( new Fader( color, light ) );
	}
	
	public static void showBadge( Badges.Badge badge ) {
		Game.runOnRenderThread(new Callback() {
			@Override
			public void call() {
				Scene s = Game.scene();
				if (s != null) {
					BadgeBanner banner = BadgeBanner.show(badge.image);
					s.add(banner);
					float offset = Camera.main.centerOffset.y;

					int left = uiCamera.width/2 - BadgeBanner.SIZE/2;
					left -= (BadgeBanner.SIZE * BadgeBanner.DEFAULT_SCALE * (BadgeBanner.showing.size()-1))/2;
					for (int i = 0; i < BadgeBanner.showing.size(); i++){
						banner = BadgeBanner.showing.get(i);
						banner.camera = uiCamera;
						banner.x = align(banner.camera, left);
						banner.y = align(uiCamera, (uiCamera.height - banner.height) / 2 - banner.height / 2 - 16 - offset);
						left += BadgeBanner.SIZE * BadgeBanner.DEFAULT_SCALE;
					}

					WndJournal.last_index = 4;
					WndJournal.BadgesTab.global = badge.type != Badges.BadgeType.LOCAL;

				}
			}
		});
	}
	
	public static void shake( float magnitude, float duration){
		magnitude *= SPDSettings.screenShake();
		Camera.main.shake(magnitude, duration);
	}

	//returns insets for the common case of all on top/bottom and only blocking on left/right
	//plus scaled to pixel zoom
	public RectF getCommonInsets(){
		RectF all = Game.platform.getSafeInsets(PlatformSupport.INSET_ALL);
		RectF blocking = Game.platform.getSafeInsets(PlatformSupport.INSET_BLK);

		all.left =  blocking.left;
		all.right = blocking.right;

		return all.scale(1f/defaultZoom);
	}
	
	protected static class Fader extends ColorBlock {
		
		private static float FADE_TIME = 1f;
		
		private boolean light;
		
		private float time;

		private static Fader INSTANCE;
		
		public Fader( int color, boolean light ) {
			super( uiCamera.width, uiCamera.height, color );
			
			this.light = light;
			
			camera = uiCamera;
			
			alpha( 1f );
			time = FADE_TIME;

			if (INSTANCE != null){
				INSTANCE.killAndErase();
			}
			INSTANCE = this;
		}
		
		@Override
		public void update() {
			
			super.update();
			
			if ((time -= Game.elapsed) <= 0) {
				alpha( 0f );
				parent.remove( this );
				destroy();
				if (INSTANCE == this) {
					INSTANCE = null;
				}
			} else {
				alpha( time / FADE_TIME );
			}
		}
		
		@Override
		public void draw() {
			if (light) {
				Blending.setLightMode();
				super.draw();
				Blending.setNormalMode();
			} else {
				super.draw();
			}
		}
	}
	
	private static class PixelCamera extends Camera {
		
		public PixelCamera( float zoom ) {
			super(
				(int)(Game.width - Math.ceil( Game.width / zoom ) * zoom) / 2,
				(int)(Game.height - Math.ceil( Game.height / zoom ) * zoom) / 2,
				(int)Math.ceil( Game.width / zoom ),
				(int)Math.ceil( Game.height / zoom ), zoom );
			fullScreen = true;
		}
		
		@Override
		protected void updateMatrix() {
			float sx = align( this, scroll.x + shakeX );
			float sy = align( this, scroll.y + shakeY );
			
			matrix[0] = +zoom * invW2;
			matrix[5] = -zoom * invH2;
			
			matrix[12] = -1 + x * invW2 - sx * matrix[0];
			matrix[13] = +1 - y * invH2 - sy * matrix[5];
			
		}
	}
}
