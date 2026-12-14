package com.shatteredpixel.shatteredpixeldungeon.webbench;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.utils.PlatformSupport;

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

	private static final String LATIN_FULL =
		" !\"#$%&'()*+,-./0123456789:;<=>?@ABCDEFGHIJKLMNOPQRSTUVWXYZ[\\]^_`abcdefghijklmnopqrstuvwxyz{|}~\u007F";

	private static final String FONT_FILE = "fonts/pixel_font.png";

	@Override
	public void setupFontGenerators(int pageSize, boolean systemfont) {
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
	}

	@Override
	protected FreeTypeFontGenerator getGeneratorForString(String input) {
		return null; // never called: getFont is overridden below
	}

	@Override
	public BitmapFont getFont(int size, String text, boolean flipped, boolean border) {
		if (bitmapFonts == null) setupFontGenerators(pageSize, systemfont);
		ensureFontPixmap();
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
		fontInkTexture = new Texture(fontInkPixmap);
		fontInkTexture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
	}

	/** True when all three colour channels of a libGDX RGBA pixel are
	 * at least 0x70. The alpha byte is never read. */
	static boolean isInk(int pixel) {
		return ((pixel >>> 24) & 0xFF) >= 0x70
			&& ((pixel >>> 16) & 0xFF) >= 0x70
			&& ((pixel >>> 8) & 0xFF) >= 0x70;
	}

	private BitmapFont buildBitmapFont(int size, boolean flipped) {
		// Segment and draw the ink copy, so the test and the texture
		// always agree. The original sheet still backs the 2D pixel font.
		Pixmap bitmap = fontInkPixmap != null ? fontInkPixmap : fontPixmap;
		int width = bitmap.getWidth();
		int height = bitmap.getHeight();
		int lineHeight = 8;

		// space glyph: leading all-transparent column run, like splitBy
		int pos = 0;
		spaceMeasuring:
		for (; pos < width; pos++) {
			for (int j = 0; j < lineHeight && j < height; j++) {
				if (bitmap.getPixel(pos, j) != 0) break spaceMeasuring;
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
			// find start of glyph: first column with a non-matching pixel
			while (true) {
				if (separator >= width) break;
				boolean found = false;
				for (int j = 0; j < lineHeight && j < height; j++) {
					if (colorNotMatch(bitmap, separator, j, 0)) { found = true; break; }
				}
				if (found) break;
				separator++;
			}
			start = separator;
			// find end of glyph: separator column after it
			while (true) {
				separator++;
				if (separator >= width) break;
				boolean found = true;
				for (int j = 0; j < lineHeight && j < height; j++) {
					if (colorNotMatch(bitmap, separator, j, 0)) { found = false; break; }
				}
				if (!found) break;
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

		TextureRegion region = new TextureRegion(fontInkTexture);
		BitmapFont font = new BitmapFont(data, region, true);
		font.setOwnsTexture(false);
		return font;
	}

	private boolean colorNotMatch(Pixmap pixmap, int x, int y, int color) {
		int pixel = pixmap.getPixel(x, y);
		if ((pixel & 0xFF) == 0) {
			return color != 0;
		}
		return pixel != color;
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
