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

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.Signal;

import java.util.ArrayList;
import java.util.regex.Pattern;

public class GameLog extends Component implements Signal.Listener<String> {

	private static final int MAX_LINES = 3;

	private static final Pattern PUNCTUATION = Pattern.compile( ".*[.,;?! ]$" );

	private RenderedTextBlock lastEntry;
	private int lastColor;

	private static ArrayList<Entry> entries = new ArrayList<>();

	public GameLog() {
		super();
		GLog.update.replace( this );

		recreateLines();
	}
	
	private static ArrayList<String> textsToAdd = new ArrayList<>();
	
	@Override
	public synchronized void update() {

		synchronized (textsToAdd){
			if (!textsToAdd.isEmpty()){
				int maxLines = SPDSettings.interfaceSize() > 0 ? 5 : 3;
				for (String text : textsToAdd){
					if (length != entries.size()){
						clear();
						recreateLines();
					}

					if (text.equals( GLog.NEW_LINE )){
						lastEntry = null;
						continue;
					}

					int color = CharSprite.DEFAULT;
					// Web bench only: draw every log line in the
					// normal white colour. The bright green positive
					// colour reads as noise on the phone. The
					// meaning of the line is unchanged.
					if (webGL()) color = 0xFFFFFF;
					if (text.startsWith( GLog.POSITIVE )) {
						text = text.substring( GLog.POSITIVE.length() );
						color = CharSprite.POSITIVE;
					} else
					if (text.startsWith( GLog.NEGATIVE )) {
						text = text.substring( GLog.NEGATIVE.length() );
						color = CharSprite.NEGATIVE;
					} else
					if (text.startsWith( GLog.WARNING )) {
						text = text.substring( GLog.WARNING.length() );
						color = CharSprite.WARNING;
					} else
					if (text.startsWith( GLog.HIGHLIGHT )) {
						text = text.substring( GLog.HIGHLIGHT.length() );
						color = CharSprite.NEUTRAL;
					}
					if (webGL()) color = 0xFFFFFF;

					if (lastEntry != null && color == lastColor && lastEntry.nLines < maxLines) {

						String lastMessage = lastEntry.text();
						lastEntry.text( lastMessage.length() == 0 ? text : lastMessage + " " + text );

						entries.get( entries.size() - 1 ).text = lastEntry.text();

					} else {

						lastEntry = webGL() ? webLogEntry( text ) : PixelScene.renderTextBlock( text, 6 );
						lastEntry.hardlight( color );
						lastColor = color;
						add( lastEntry );

						entries.add( new Entry( text, color ) );

					}

					if (length > 0) {
						int nLines;
						do {
							nLines = 0;
							for (int i = 0; i < length-1; i++) {
								nLines += ((RenderedTextBlock) members.get(i)).nLines;
							}

							if (nLines > maxLines) {
								RenderedTextBlock r = ((RenderedTextBlock) members.get(0));
								remove(r);
								r.destroy();

								entries.remove( 0 );
							}
						} while (nLines > maxLines);
						if (entries.isEmpty()) {
							lastEntry = null;
						}
					}
				}

				layout();
				textsToAdd.clear();
			}
		}
		super.update();
	}
	
	private synchronized void recreateLines() {
		for (Entry entry : entries) {
			lastEntry = webGL() ? webLogEntry( entry.text ) : PixelScene.renderTextBlock( entry.text, 6 );
			lastEntry.hardlight( lastColor = entry.color );
			add( lastEntry );
		}
	}

	public synchronized void newLine() {
		lastEntry = null;
	}

	@Override
	public boolean onSignal( String text ) {
		synchronized (textsToAdd) {
			textsToAdd.add(text);
		}
		return false;
	}

	@Override
	protected void layout() {
		float pos = y;
		for (int i=length-1; i >= 0; i--) {
			RenderedTextBlock entry = (RenderedTextBlock)members.get( i );
			entry.setHightlighting(false);
			entry.maxWidth((int)width);
			entry.setPos(x, pos-entry.height());
			pos -= entry.height()+2;
		}
	}

	// WebGL stopgap: the libGDX BitmapFont path used by RenderedText /
	// RenderedTextBlock draws garbled glyphs on the TeaVM backend (proven
	// per earlier probes), while BitmapText over the 2D pixelFont renders
	// correctly (e.g. the version label). On WebGL only, GameLog lines use
	// that working path. Desktop/Android/iOS keep the rendered path.
	private static boolean webGL(){
		return DeviceCompat.isWebGL();
	}

	private static WebLogEntry webLogEntry( String text ){
		WebLogEntry e = new WebLogEntry( text );
		// same visual size as renderTextBlock( text, 6 ) at defaultZoom 2:
		// logical 6px tall line, pixelFont glyphs are 6px
		return e;
	}

	// BitmapText-backed stand-in for a RenderedTextBlock. Keeps the one
	// field and the few methods GameLog uses (text(), nLines, hardlight).
	private static class WebLogEntry extends RenderedTextBlock {

		private final ArrayList<BitmapText> lines = new ArrayList<>();
		private String plainText = "";
		private int logColor = -1;
		private int lineHeight = 8;

		WebLogEntry( String text ){
			super( 6 );
			plainText = text == null ? "" : text;
			text( plainText );
		}

		@Override
		public void text( String t ){
			if (t != null) plainText = t;
			super.text( plainText ); // keep base field in sync, no words built
			clear();
			lines.clear();
			BitmapText probe = new BitmapText( " ", PixelScene.pixelFont );
			probe.measure();
			// pixelFont: 3x5 glyphs, tracking -1 -> advance 2; space ~2px
			float spaceW = Math.max( 2f, probe.width() );
			float maxW = (maxWidth() == Integer.MAX_VALUE) ? 1e9f : (float)maxWidth();
			String[] words = plainText.replace( '\n', ' ' ).split( " " );
			StringBuilder cur = new StringBuilder();
			float curW = 0f;
			nLines = 1;
			for (String w : words) {
				if (w.length() == 0) continue;
				BitmapText bt = new BitmapText( w, PixelScene.pixelFont );
				bt.measure();
				float add = (cur.length() == 0 ? bt.width() : curW + spaceW + bt.width());
				if (cur.length() > 0 && add > maxW) {
					flushLine( cur.toString() );
					nLines++;
					cur = new StringBuilder( w );
					curW = bt.width();
				} else {
					if (cur.length() > 0) cur.append( ' ' );
					cur.append( w );
					curW = add;
				}
			}
			flushLine( cur.toString() );
			if (logColor != -1) {
				for (BitmapText l : lines) l.hardlight( logColor );
			}
			layout();
		}

		private void flushLine( String s ){
			if (s.length() == 0 && !lines.isEmpty()) return;
			BitmapText bt = new BitmapText( s, PixelScene.pixelFont );
			bt.measure();
			lines.add( bt );
			add( bt );
		}

		@Override
		public String text(){
			return plainText;
		}

		@Override
		public synchronized void hardlight( int color ){
			logColor = color;
			for (BitmapText l : lines) l.hardlight( color );
		}

		@Override
		public synchronized void resetColor(){
			logColor = -1;
			for (BitmapText l : lines) l.resetColor();
		}

		@Override
		public synchronized void setHightlighting( boolean enabled ){
			// no-op: GameLog.layout() calls this on every entry; the base
			// implementation would rebuild garbled RenderedText words.
		}

		@Override
		public synchronized void setHightlighting( boolean enabled, int color ){
		}

		@Override
		public void maxWidth( int mw ){
			super.maxWidth( mw );
			text( plainText );
		}

		@Override
		protected synchronized void layout(){
			float ly = y;
			width = 0;
			for (BitmapText l : lines) {
				l.x = x; l.y = ly;
				if (l.width() > width) width = l.width();
				ly += lineHeight + 2;
			}
			height = lines.isEmpty() ? 0 : ly - 2 - y;
		}
	}

	private static class Entry {
		public String text;
		public int color;
		public Entry( String text, int color ) {
			this.text = text;
			this.color = color;
		}
	}

	public static void wipe() {
		synchronized (textsToAdd) {
			entries.clear();
			textsToAdd.clear();
		}
	}
}
