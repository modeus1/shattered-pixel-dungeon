package com.shatteredpixel.shatteredpixeldungeon.webbench;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.g2d.PixmapPacker;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.watabou.noosa.Game;
import com.watabou.utils.PlatformSupport;

import java.util.HashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Bench-only platform support (TeaVM). Copy of the desktop font logic; no window
 * calls, no fullscreen. Shared code is untouched. */
public class WebPlatformSupport extends PlatformSupport {

	@Override public void updateDisplaySize() { /* browser canvas size comes from Game */ }
	@Override public void updateSystemUI() { /* nothing to do in a page */ }
	@Override public boolean connectedToUnmeteredNetwork() { return true; }
	@Override public boolean supportsVibration() { return false; }
	@Override public boolean supportsFullScreen() { return false; }

	private static FreeTypeFontGenerator pixelFontGenerator;
	private static FreeTypeFontGenerator smoothFontGenerator;

	@Override
	public void setupFontGenerators(int pageSize, boolean systemfont) {
		if (fonts != null && this.pageSize == pageSize && this.systemfont == systemfont) return;
		this.pageSize = pageSize;
		this.systemfont = systemfont;
		resetGenerators(false);
		fonts = new HashMap<>();
		if (systemfont) {
			pixelFontGenerator = smoothFontGenerator = new FreeTypeFontGenerator(Gdx.files.internal("fonts/droid_sans.ttf"));
		} else {
			pixelFontGenerator = new FreeTypeFontGenerator(Gdx.files.internal("fonts/pixel_font.ttf"));
			smoothFontGenerator = new FreeTypeFontGenerator(Gdx.files.internal("fonts/droid_sans.ttf"));
		}
		fonts.put(pixelFontGenerator, new HashMap<>());
		fonts.put(smoothFontGenerator, new HashMap<>());
		packer = new PixmapPacker(pageSize, pageSize, Pixmap.Format.RGBA8888, 1, false);
	}

	private static Matcher smoothMatcher = Pattern.compile("\\p{InHangul_Syllables}|" +
			"\\p{InCJK_Unified_Ideographs}|\\p{InCJK_Symbols_and_Punctuation}|\\p{InHalfwidth_and_Fullwidth_Forms}|" +
			"\\p{InArabic}|\\p{InARABIC_PRESENTATION_FORMS_B}").matcher("");

	@Override
	protected FreeTypeFontGenerator getGeneratorForString(String input) {
		if (smoothMatcher.reset(input).find()) return smoothFontGenerator;
		return pixelFontGenerator;
	}

	private Pattern regularsplitter = Pattern.compile(
			"(?<=\\n)|(?=\\n)|(?<=_)|(?=_)|(?<=\\\\*\\\\*)|(?=\\\\*\\\\*)|" +
			"(?<=\\\\))|(?=\\\\))|(?<=\\\\()|(?=\\\\()|" +
			"(?<=\\\\p{InHiragana})|(?=\\\\p{InHiragana})|" +
			"(?<=\\\\p{InArabic})|(?=\\\\p{InArabic})|" +
			"(?<=\\\\p{InCJK_Unified_Ideographs})|(?=\\\\p{InCJK_Unified_Ideographs})|" +
			"(?<=\\\\p{InHangul_Syllables})|(?=\\\\p{InHangul_Syllables})|" +
			"(?<=\\\\p{InHalfwidth_and_Fullwidth_Forms})|(?=\\\\p{InHalfwidth_and_Fullwidth_Forms})|" +
			"(?<=\\\\p{InARABIC_PRESENTATION_FORMS_B})|(?=\\\\p{InARABIC_PRESENTATION_FORMS_B})");

	@Override
	public String[] splitforTextBlock(String text, boolean multiline) {
		if (multiline) return regularsplitterMultiline.split(text);
		return regularsplitter.split(text);
	}

	private Pattern regularsplitterMultiline = Pattern.compile(
			"(?<= )|(?= )|(?<=\\n)|(?=\\n)|(?<=_)|(?=_)|(?<=\\\\*\\\\*)|(?=\\\\*\\\\*)|" +
			"(?<=\\\\))|(?=\\\\))|(?<=\\\\()|(?=\\\\()|" +
			"(?<=\\\\p{InHiragana})|(?=\\\\p{InHiragana})|" +
			"(?<=\\\\p{InArabic})|(?=\\\\p{InArabic})|" +
			"(?<=\\\\p{InCJK_Unified_Ideographs})|(?=\\\\p{InCJK_Unified_Ideographs})|" +
			"(?<=\\\\p{InHangul_Syllables})|(?=\\\\p{InHangul_Syllables})|" +
			"(?<=\\\\p{InHalfwidth_and_Fullwidth_Forms})|(?=\\\\p{InHalfwidth_and_Fullwidth_Forms})|" +
			"(?<=\\\\p{InARABIC_PRESENTATION_FORMS_B})|(?=\\\\p{InARABIC_PRESENTATION_FORMS_B})");
}
