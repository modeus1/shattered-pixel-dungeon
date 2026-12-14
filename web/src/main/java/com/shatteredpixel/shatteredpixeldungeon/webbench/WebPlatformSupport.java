package com.shatteredpixel.shatteredpixeldungeon.webbench;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.utils.GameMath;
import com.watabou.utils.PlatformSupport;
import com.watabou.utils.RectF;

import java.util.HashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Bench-only platform support (TeaVM). No window calls, no fullscreen.
 * Shared code is untouched.
 *
 * <p>Route 2 (bitmap fonts): the browser build never constructs a
 * {@link FreeTypeFontGenerator}. The old-backend FreeType emulation in
 * gdx-freetype-teavm 1.2.0 needs the class
 * com.github.xpenatan.gdx.backends.teavm.dom.typedarray.TypedArrays, which
 * exists only in the old backend-teavm:1.2.0 jar that we exclude (it
 * registers a second TeaVM plugin next to backend-web 1.6.2), so the
 * FreeType path cannot resolve in the browser. Instead fonts are built
 * from the shipped sheet {@code fonts/pixel_font.png} (1024x8), segmented
 * exactly like {@code BitmapText.Font.splitBy} over {@code LATIN_FULL}
 * with color 0x00000000. The em size {@code size} maps to sheet scale
 * {@code size/8f} (the sheet's 8px line is one em), matching how
 * FreeType data scales with pixel size. Non-Latin text falls back to '?'
 * via missingGlyph. Android/iOS/desktop are unaffected: this class
 * exists only in the web module. */
public class WebPlatformSupport extends PlatformSupport {

	@Override public void updateDisplaySize() { /* browser canvas size comes from Game */ }
	@Override public RectF getSafeInsets( int level ) { return new RectF( 0, 0, 0, 0 ); } // bench: no browser chrome insets
	@Override public void updateSystemUI() { /* nothing to do in a page */ }
	@Override public boolean connectedToUnmeteredNetwork() { return true; }
	@Override public boolean supportsVibration() { return false; }
	@Override public boolean supportsFullScreen() { return false; }

	// own cache; base-class fonts/packer stay null so nothing reachable
	// from this class ever references FreeType at runtime
	private HashMap<Integer, BitmapFont> bitmapFonts;
	private SmartTexture sheet;
	private Pixmap fontPixmap;
	//libGDX Texture wrapping the same sheet pixmap (SmartTexture is the
	//watabou glwrap Texture, not a libGDX one, so BitmapFont needs this)
	private Texture fontTexture;
	//Web-only copy of the sheet with black converted to transparent.
	//The sheet stores glyphs as white strokes plus black outline pixels
	//on a transparent ground. On the web backend, Pixmap.getPixel does
	//not report alpha the way the native backend does, so the splitBy
	//test reads many background pixels as glyph pixels and every glyph
	//frame shifts (the unreadable dialog text). This copy makes the
	//sheet match the test on every backend: solid ink is white opaque,
	//everything else is transparent. Fonts and the 2D pixel font share
	//no texture, so 2D rendering is unchanged.
	private Pixmap fontInkPixmap;
	private Texture fontInkTexture;

	private static final HashMap<Character, RectF> RGB_FRAMES = new HashMap<>();
	private static boolean rgbMeasured;
	private boolean rgbLogged;

	public java.util.Map<Character, RectF> getRGBFontFrames() {
		detectWebPixelSwap();
		ensureFontPixmap();
		fixFontTextures();
		// Log once (bench only): RGB_FRAMES size + a tile-pixel probe so a
		// screen that still shows green noise can be told apart from a
		// texture that is blank. Expected at boot: frames=~94.
		try {
			if (!rgbMeasured) measureRGBFontFrames();
			if (!rgbLogged) {
				rgbLogged = true;
				int ink = 0;
				if (fontInkPixmap != null) {
					int p = fontInkPixmap.getPixel(0, 0);
					if (p != 0) ink++;
					p = fontInkPixmap.getPixel(200, 3);
					if (p != 0) ink++;
				}
				com.watabou.noosa.Game.platform.getClass();
				System.out.println("WEBBENCH rgbFrames=" + RGB_FRAMES.size() + " inkProbe=" + ink);
			}
		} catch (Exception e) { }
		return RGB_FRAMES;
	}

	private void measureRGBFontFrames() {
		rgbMeasured = true;
		Pixmap bitmap = new Pixmap(Gdx.files.internal(FONT_FILE));
		int width = bitmap.getWidth();
		int height = 8;
		float vHeight = (float) height / bitmap.getHeight();
		int pos;
		spaceMeasuring:
		for (pos = 0; pos < width; pos++) {
			for (int j = 0; j < height; j++) {
				if (isInk(bitmap.getPixel(pos, j))) break spaceMeasuring;
			}
		}
		RGB_FRAMES.put(' ', new RectF(0, 0, (float) pos / width, vHeight - 0.01f));
		int separator = pos;
		for (int i = 0; i < LATIN_FULL.length(); i++) {
			char ch = LATIN_FULL.charAt(i);
			if (ch == ' ') continue;
			boolean found;
			do {
				if (separator >= width) { separator = 0; }
				found = false;
				for (int j = 0; j < height; j++) {
					if (isInk(bitmap.getPixel(separator, j))) { found = true; break; }
				}
				if (!found) separator++;
			} while (!found && separator < width);
			int start = separator;
			do {
				found = true;
				for (int j = 0; j < height; j++) {
					if (isInk(bitmap.getPixel(separator < width ? separator : width - 1, j))) break;
				}
				if (separator >= width) break;
				if (found) {
					found = false;
					for (int j = 0; j < height; j++) {
						if (isInk(bitmap.getPixel(separator, j))) { found = true; break; }
					}
				}
				if (!found) break;
				separator++;
			} while (separator < width);
			RGB_FRAMES.put(ch, new RectF((float) start / width, 0, (float) separator / width, vHeight));
			separator++;
		}
		bitmap.dispose();
	}

	private static final String LATIN_FULL =
		" !\"#$%&'()*+,-./0123456789:;<=>?@ABCDEFGHIJKLMNOPQRSTUVWXYZ[\\]^_`abcdefghijklmnopqrstuvwxyz{|}~\u007F";

	private static final String FONT_FILE = "fonts/pixel_font.png";

	@Override
	public void setupFontGenerators(int pageSize, boolean systemfont) {
		detectWebPixelSwap();
		if (bitmapFonts != null && this.pageSize == pageSize && this.systemfont == systemfont) return;
		this.pageSize = pageSize;
		this.systemfont = systemfont;
		resetGenerators(false);
		bitmapFonts = new HashMap<>();
		// Load the sheet pixmap directly. TextureCache.get() returns a
		// SmartTexture whose bitmap is null until its async GL upload
		// finishes; under backend-web that never happens before the
		// first fonts are built (NullPointer on Pixmap.getWidth at
		// boot, black canvas). new Pixmap(FileHandle) loads synchronously
		// on the web backend, so segmentation always sees real pixels.
		// TextureCache still loads its own copy for the 2D pixel font.
		sheet = TextureCache.get(FONT_FILE);
		fontPixmap = new Pixmap(Gdx.files.internal(FONT_FILE));
		if (fontTexture == null) {
			fontTexture = new Texture(fontPixmap);
			fontTexture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
		}
		buildInkSheet();
		installInkSheetIntoCache();
	}

	@Override
	protected FreeTypeFontGenerator getGeneratorForString(String input) {
		return null; // never called: getFont is overridden below
	}

	@Override
	public BitmapFont getFont(int size, String text, boolean flipped, boolean border) {
		if (bitmapFonts == null) setupFontGenerators(pageSize, systemfont);
		ensureFontPixmap();
		fixFontTextures();
		if (fontsNeedRegionFix && bitmapFonts != null && !bitmapFonts.isEmpty()) {
			fontsNeedRegionFix = false;
			bitmapFonts.clear(); // fonts built with the dead texture; rebuild lazily
		}
		int key = size;
		if (border) key += Short.MAX_VALUE;
		if (flipped) key = -key;
		BitmapFont font = bitmapFonts.get(key);
		if (font == null) {
			font = buildBitmapFont(size, flipped);
			bitmapFonts.put(key, font);
		}
		return font;
	}

	@Override
	public void resetGenerators() {
		resetGenerators(true);
	}

	@Override
	public void resetGenerators(boolean setupAfter) {
		if (bitmapFonts != null) {
			for (BitmapFont f : bitmapFonts.values()) f.dispose();
			bitmapFonts.clear();
			bitmapFonts = null;
		}
		if (fontTexture != null) {
			fontTexture.dispose();
			fontTexture = null;
		}
		if (fontPixmap != null) {
			fontPixmap.dispose();
			fontPixmap = null;
		}
		if (fontInkTexture != null) {
			fontInkTexture.dispose();
			fontInkTexture = null;
		}
		if (fontInkPixmap != null) {
			fontInkPixmap.dispose();
			fontInkPixmap = null;
		}
		if (setupAfter) setupFontGenerators(pageSize, systemfont);
	}

	@Override
	public void reloadGenerators() {
		// fonts no longer hold generated pages; textures reload via TextureCache
	}

	/** Segments the sheet exactly like BitmapText.Font.splitBy with color
	 * 0x00000000 over LATIN_FULL and maps each segment to a libGDX glyph,
	 * scaled so the sheet's 8px line counts as one em of {@code size}. */
	/** Loads the segmentation pixmap synchronously if needed. The
	 *  SmartTexture pixmap can still be null (async upload pending),
	 *  so fonts always read fontPixmap, created from the file itself. */
	private void ensureFontPixmap() {
		detectWebPixelSwap();
		if (fontPixmap == null) {
			fontPixmap = new Pixmap(Gdx.files.internal(FONT_FILE));
			if (fontTexture == null) {
				fontTexture = new Texture(fontPixmap);
				fontTexture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
			}
			buildInkSheet();
		}
	}

	/** Builds the ink-only sheet: white opaque where the sheet has a
	 * light pixel, transparent elsewhere. A light pixel is one whose
	 * red, green and blue channels are all at least 0x70. The test reads
	 * the three channels directly, so it gives the same result on the
	 * web backend and on the native backends. */
	private void buildInkSheet() {
		detectWebPixelSwap();
		if (fontInkPixmap != null) return;
		fontInkPixmap = new Pixmap(fontPixmap.getWidth(), fontPixmap.getHeight(), Pixmap.Format.RGBA8888);
		fontInkPixmap.setColor(0x00000000);
		fontInkPixmap.fill();
		for (int y = 0; y < fontPixmap.getHeight(); y++) {
			for (int x = 0; x < fontPixmap.getWidth(); x++) {
				if (isInk(fontPixmap.getPixel(x, y))) {
					fontInkPixmap.drawPixel(x, y, 0xFFFFFFFF);
				}
			}
		}
		fontInkTexture = new Texture(copyViaPixels(fontInkPixmap));
		fontInkTexture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
	}

	private boolean inkInstalled;
	private boolean fontsNeedRegionFix;
	/** Replaces the cached SmartTexture backing for the pixel font with
	 * the ink pixmap, so BitmapText.Font.splitBy (which reads
	 * tex.bitmap) segments the ink copy and frames that the web
	 * getPixel byte order broke are rebuilt correctly. Called from
	 * setupFontGenerators, which PixelScene.create calls AFTER creating
	 * pixelFont; the next call to TextureCache.get(PIXELFONT) then
	 * returns the ink-backed texture. Existing pixelFont frames are
	 * also patched in place when setup runs again (scene reload). */
	private void installInkSheetIntoCache() {
		if (fontInkPixmap == null) return;
		SmartTexture st = TextureCache.get(FONT_FILE);
		if (st == null) return;
		try {
			st.bitmap = fontInkPixmap;
			st.width = fontInkPixmap.getWidth();
			st.height = fontInkPixmap.getHeight();
			// Force GL re-upload on next bind: SmartTexture.generate()
			// reads this.bitmap. id=-1 makes bind() call generate().
			st.id = -1;
			inkInstalled = true;
		} catch (Exception e) {
			// fall back: next Font.colorMarked on web uses RGB frames
		}
	}

	/** Re-creates the font textures from the ink pixmap. Both the libGDX
	 *  BitmapFont texture and the cached SmartTexture backing (PixelScene's
	 *  pixelFont) are built before the GL context exists on web, so a
	 *  Texture made then uploads as an empty (black/transparent) image
	 *  and every glyph draws as a dark speck. Recreating them here —
	 *  first font request, context live — binds the real ink pixels.
	 *  Called lazily from getFont()/getRGBFontFrames() so no shared
	 *  (desktop/Android/iOS) code path changes. */
	private boolean fontTexFixed;
	/** Per-pixel copy via setPixel/getPixel. On the web backend the
	 *  Pixmap.drawPixmap copy swaps channels in the destination buffer
	 *  (white ink uploads green, which is the bright-green glyph noise
	 *  in GameLog after hardlight multiplies), while setPixel/getPixel
	 *  round-trip correctly (bench probe: 11223344/aabbccdd). */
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

	private void fixFontTextures() {
		if (fontTexFixed || fontInkPixmap == null) return;
		fontTexFixed = true;
		//fix17: textures are recreated FRESH on the first getFont call
		// (GL context live) and every cached BitmapFont is rebuilt
		// against the new texture. Evidence: fix16 runtime glyph UVs are
		// exactly srcX/1024..(srcX+width)/1024, yet drawn shapes match no
		// sheet glyph at any offset (best err 247/728) on BOTH the ink
		// texture (fix14) and the original texture (fix15) - the common
		// factor is a Texture object created before the WebGL context
		// existed, whose GL upload sampled garbage rows/cols. A fresh
		// Texture created after the first frame uploads the real pixels.
		if (fontInkTexture != null) { try { fontInkTexture.dispose(); } catch (Exception e) { } fontInkTexture = null; }
		if (fontTexture != null) { try { fontTexture.dispose(); } catch (Exception e) { } fontTexture = null; }
		Pixmap inkCopy = copyViaPixels(fontInkPixmap);
		fontInkTexture = new Texture(inkCopy);
		inkCopy.dispose();
		fontInkTexture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
		Pixmap origCopy2 = copyViaPixels(fontPixmap);
		fontTexture = new Texture(origCopy2);
		origCopy2.dispose();
		fontTexture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
		if (bitmapFonts != null) {
			for (BitmapFont f : bitmapFonts.values()) { try { f.dispose(); } catch (Exception e) { } }
			bitmapFonts.clear();
		}
		fontsNeedRegionFix = false;
		// 2D pixel font path (PixelScene.pixelFont): fresh SmartTexture
		stFix:
		try {
			SmartTexture st = TextureCache.get(FONT_FILE);
			if (st == null) return;
			Pixmap c2 = copyViaPixels(fontInkPixmap);
			st.bitmap = c2;
			st.width = c2.getWidth();
			st.height = c2.getHeight();
			st.id = -1; // force re-upload on next bind (SmartTexture.generate())
			inkInstalled = true;
		} catch (Exception e) {
			// fall back: RGB frames path in BitmapText
		}
	}

	/** True when all three colour channels of a libGDX RGBA pixel are
	 * at least 0x70. The alpha byte is never read. */
	static boolean isInk(int pixel) {
		//fix9 (provisional, probe-verified): backend-web's wasm getPixel
		//returns the pixel bytes little-endian (alpha in the low byte),
		//so the RGBA8888 fields are reversed here. detect() confirms at
		//runtime with a set/get round-trip before this is trusted.
		if (webPixelSwapped) pixel = Integer.reverseBytes(pixel);
		return ((pixel >>> 24) & 0xFF) >= 0x70
			&& ((pixel >>> 16) & 0xFF) >= 0x70
			&& ((pixel >>> 8) & 0xFF) >= 0x70;
	}

	/** True once the runtime probe proved getPixel returns ABGR-packed
	 *  values on this backend. Detected once, then fixed everywhere. */
	private static boolean webPixelSwapped;
	private static boolean webPixelProbed;
	static boolean detectWebPixelSwap() {
		if (webPixelProbed) return webPixelSwapped;
		webPixelProbed = true;
		try {
			Pixmap probe = new Pixmap(2, 1, Pixmap.Format.RGBA8888);
			probe.drawPixel(0, 0, 0x11223344);
			probe.drawPixel(1, 0, 0xAABBCCDD);
			int a = probe.getPixel(0, 0), b = probe.getPixel(1, 0);
			probe.dispose();
			webPixelSwapped = (a == 0x44332211) || (b == 0xDDCCBBAA);
		} catch (Exception e) { webPixelSwapped = false; }
		return webPixelSwapped;
	}

	private BitmapFont buildBitmapFont(int size, boolean flipped) {
		// Segment and draw the ink copy, so the test and the texture
		// always agree. The original sheet still backs the 2D pixel font.
		Pixmap bitmap;
		{
			//fix15: segment the ORIGINAL sheet by light-stroke ink, and draw
			//the ORIGINAL sheet. The sheet's glyphs are thin white/grey
			//strokes inside solid alpha blocks (alpha mask = rectangles).
			//fix13/14 evidence (own 412x915 screenshots): drawn shapes matched
			//the alpha blocks, i.e. frames are alpha-segmented while the
			//texture samples strokes; and the ink sheet (strokes only, no
			//outline) shifted every glyph ~5px vs alpha frames -> noise.
			//One consistent pair fixes it: ink frames + original sheet.
			//(On desktop splitBy/colorMarked does exactly this pairing via
			//the alpha test on the opaque sheet.)
			bitmap = fontPixmap;
		}
		int width = bitmap.getWidth();
		int height = bitmap.getHeight();
		int lineHeight = 8;

		// space glyph: leading all-transparent column run, like splitBy
		int pos = 0;
		spaceMeasuring:
		for (; pos < width; pos++) {
			for (int j = 0; j < lineHeight && j < height; j++) {
				if (normPixel(bitmap.getPixel(pos, j)) != 0) break spaceMeasuring;
			}
		}
		int spaceAdvance = Math.max(1, pos);

		BitmapFont.BitmapFontData data = new BitmapFont.BitmapFontData();
		data.flipped = flipped;
		data.scaleX = data.scaleY = size / 8f;
		data.setLineHeight(lineHeight);
		data.ascent = lineHeight * data.scaleY;
		data.descent = 0;
		data.capHeight = 6 * data.scaleY;
		data.xHeight = 5 * data.scaleY;
		data.spaceXadvance = spaceAdvance * data.scaleX;

		int separator = pos;
		for (int i = 0; i < LATIN_FULL.length(); i++) {
			char ch = LATIN_FULL.charAt(i);
			if (ch == ' ') continue;
			int start;
			//fix15: find glyph bounds by the ink test (all RGB >= 0x70),
			//the same test measureRGBFontFrames uses. The previous
			//colorNotMatch(alpha) test on the ORIGINAL sheet segment by
			//the solid alpha blocks, giving frames 5px wide whose window
			//on the ink texture shows a neighbouring glyph's strokes.
			while (true) {
				if (separator >= width) break;
				boolean found = false;
				for (int j = 0; j < lineHeight && j < height; j++) {
					if (isInk(bitmap.getPixel(separator, j))) { found = true; break; }
				}
				if (found) break;
				separator++;
			}
			start = separator;
			// find end of glyph: separator column after it (same ink test)
			while (true) {
				separator++;
				if (separator >= width) break;
				boolean matchesGlyph = false;
				for (int j = 0; j < lineHeight && j < height; j++) {
					if (isInk(bitmap.getPixel(separator, j))) { matchesGlyph = true; break; }
				}
				if (!matchesGlyph) break;
			}
			int glyphW = Math.max(1, separator - start);
			BitmapFont.Glyph glyph = new BitmapFont.Glyph();
			glyph.id = ch;
			glyph.srcX = start;
			glyph.srcY = 0;
			glyph.width = glyphW;
			glyph.height = lineHeight;
			glyph.page = 0;
			glyph.xadvance = glyphW + 1;
			glyph.xoffset = 0;
			glyph.yoffset = Math.round(2 * data.scaleY);
			data.setGlyph(ch, glyph);
			separator++;
		}

		// space glyph, sized like a narrow blank
		BitmapFont.Glyph spaceGlyph = new BitmapFont.Glyph();
		spaceGlyph.id = ' ';
		spaceGlyph.srcX = 0;
		spaceGlyph.srcY = 0;
		spaceGlyph.width = spaceAdvance;
		spaceGlyph.height = lineHeight;
		spaceGlyph.page = 0;
		spaceGlyph.xadvance = spaceAdvance;
		spaceGlyph.xoffset = 0;
		spaceGlyph.yoffset = Math.round(2 * data.scaleY);
		data.setGlyph(' ', spaceGlyph);

		// missing glyph falls back to '?', like base class '�' fallback
		BitmapFont.Glyph missing = new BitmapFont.Glyph();
		missing.id = '?';
		BitmapFont.Glyph q = data.getGlyph('?');
		if (q != null) {
			missing.srcX = q.srcX;
			missing.srcY = q.srcY;
			missing.width = q.width;
			missing.height = q.height;
			missing.page = 0;
			missing.xadvance = q.xadvance;
			missing.xoffset = q.xoffset;
			missing.yoffset = q.yoffset;
		}
		data.setGlyph('�', missing);
		data.missingGlyph = missing;

		//fix15: draw the ORIGINAL sheet (fontTexture), with ink frames.
		//The glyph windows then show each glyph plus its black outline
		//on transparent ground, exactly like desktop. fontInkTexture is
		//kept only for the SmartTexture/pixelFont path.
		if (fontTexture == null) {
			Pixmap origCopy = copyViaPixels(fontPixmap);
			fontTexture = new Texture(origCopy);
			origCopy.dispose();
			fontTexture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
		}
		TextureRegion region = new TextureRegion(fontTexture);
		BitmapFont font = new BitmapFont(data, region, true);
		font.setOwnsTexture(false);
		return font;
	}

	private boolean colorNotMatch(Pixmap pixmap, int x, int y, int color) {
		int pixel = normPixel(pixmap.getPixel(x, y));
		if ((pixel & 0xFF) == 0) {
			return color != 0;
		}
		return pixel != color;
	}

	/** Normalises a raw web getPixel value to logical RGBA8888. The
	 *  background test in splitBy/buildBitmapFont/colorNotMatch is
	 *  alpha-aware only when the alpha byte is where RGBA8888 puts it;
	 *  on the web backend it is in the low byte, so transparent pixels
	 *  read as opaque ink and every glyph frame shifts. */
	private static int normPixel(int pixel) {
		return webPixelSwapped ? Integer.reverseBytes(pixel) : pixel;
	}

	// TeaVM's regex engine cannot compile \p{In...} Unicode-block classes
	// (PatternSyntaxException at boot, index ~183). These web-only patterns
	// therefore use explicit code-point ranges for the same blocks:
	// Hiragana 3040-309F, Arabic 0600-06FF, Arabic Presentation Forms-B
	// FB50-FDFF, CJK Unified 4E00-9FFF, Hangul Syllables AC00-D7AF,
	// CJK Symbols 3000-303F, Halfwidth/Fullwidth FF00-FFEF. On desktop the
	// base PlatformSupport patterns are unchanged.
	private static final String HIRAGANA = "[\u3040-\u309F]";
	private static final String ARABIC = "[\u0600-\u06FF]";
	private static final String ARABIC_PF_B = "[\uFB50-\uFDFF]";
	private static final String CJK_UNIFIED = "[\u4E00-\u9FFF]";
	private static final String HANGUL = "[\uAC00-\uD7AF]";
	private static final String CJK_SYMBOLS = "[\u3000-\u303F]";
	private static final String FULLWIDTH = "[\uFF00-\uFFEF]";

	private static Matcher smoothMatcher = Pattern.compile(HANGUL + "|" +
			CJK_UNIFIED + "|" + CJK_SYMBOLS + "|" + FULLWIDTH + "|" +
			ARABIC + "|" + ARABIC_PF_B).matcher("");

	private Pattern regularsplitter = Pattern.compile(
			"(?<=\\n)|(?=\\n)|(?<=_)|(?=_)|(?<=\\*\\*)|(?=\\*\\*)|(?<=\\))|(?=\\))|(?<=\\()|(?=\\()|" +
			"(?<=" + HIRAGANA + ")|(?=" + HIRAGANA + ")|" +
			"(?<=" + ARABIC + ")|(?=" + ARABIC + ")|" +
			"(?<=" + CJK_UNIFIED + ")|(?=" + CJK_UNIFIED + ")|" +
			"(?<=" + HANGUL + ")|(?=" + HANGUL + ")|" +
			"(?<=" + CJK_SYMBOLS + ")|(?=" + CJK_SYMBOLS + ")|" +
			"(?<=" + FULLWIDTH + ")|(?=" + FULLWIDTH + ")|" +
			"(?<=" + ARABIC_PF_B + ")|(?=" + ARABIC_PF_B + ")");

	@Override
	public String[] splitforTextBlock(String text, boolean multiline) {
		if (multiline) return regularsplitterMultiline.split(text);
		return regularsplitter.split(text);
	}

	private Pattern regularsplitterMultiline = Pattern.compile(
			"(?<= )|(?= )|(?<=\\n)|(?=\\n)|(?<=_)|(?=_)|(?<=\\*\\*)|(?=\\*\\*)|(?<=\\))|(?=\\))|(?<=\\()|(?=\\()|" +
			"(?<=" + HIRAGANA + ")|(?=" + HIRAGANA + ")|" +
			"(?<=" + ARABIC + ")|(?=" + ARABIC + ")|" +
			"(?<=" + CJK_UNIFIED + ")|(?=" + CJK_UNIFIED + ")|" +
			"(?<=" + HANGUL + ")|(?=" + HANGUL + ")|" +
			"(?<=" + CJK_SYMBOLS + ")|(?=" + CJK_SYMBOLS + ")|" +
			"(?<=" + FULLWIDTH + ")|(?=" + FULLWIDTH + ")|" +
			"(?<=" + ARABIC_PF_B + ")|(?=" + ARABIC_PF_B + ")");
}
