package com.shatteredpixel.shatteredpixeldungeon.webbench;

import com.github.xpenatan.gdx.teavm.backends.web.WebApplication;
import com.github.xpenatan.gdx.teavm.backends.web.WebApplicationConfiguration;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.FileUtils;


/** Bench-only launcher: real :core game on TeaVM, straight into a 3D run.
 *  One level (Sewers via a normal new run), 3D view on. No changes to shared code. */
public class WebBenchLauncher {

	public static void main(String[] args) {
		Game.version = "4.0.3-webbench";
		Game.versionCode = 932; // bench id only; settings write later needs app

		// Bench defaults are written in create() (below), after
		// ShatteredPixelDungeon.create() has set up the app. The settings
		// store needs the running app (Gdx.app.getPreferences): writing
		// them here, before the WebApplication starts, threw NullPointer
		// in GameSettings.get and the game never booted (black canvas).

		// Every launcher sets FileUtils defaults (desktop/android/ios);
		// without them defaultFileType stays null and the first
		// getFileHandle(name) on the loader thread dies in
		// Files.FileType.ordinal() (null switch) - levelgen fatal.
		// Local (IndexedDB), not Internal: on backend-web Internal
		// handles are read-only (WebFileHandle throws "Cannot write
		// to an internal file"), and the game writes its save bundles
		// (game1/game.dat, depth1.dat) through these defaults.
		// Local reads fall back to classpath assets, so asset reads
		// (messages, fonts, images) still resolve. This matches the
		// Android/iOS launchers, which also use Local.
		FileUtils.setDefaultFileProperties(
			com.badlogic.gdx.Files.FileType.Local, "");

		WebApplicationConfiguration config = new WebApplicationConfiguration();
		config.width = 0;   // fill the page canvas (example pattern)
		config.height = 0;
		config.showDownloadLogs = true;
		config.useGL30 = false;

		new WebApplication(new ShatteredPixelDungeon(new WebPlatformSupport()) {
			@Override
			public void create() {
				logBoot("bench create: entering");
				super.create();
				logBoot("bench create: super.create done");
				// Bench defaults: 3D on so the look under test is what loads.
				// (Settings need the running app; see note in main above.)
				SPDSettings.view3D(true);
				SPDSettings.tilt3D(3);
				SPDSettings.yaw3D(0);
				SPDSettings.music(false);
				SPDSettings.soundFx(false);
				// Silence the audio engine paths that need native/web-audio plumbing.
				try { Music.INSTANCE.enable(false); } catch (Throwable t) { }
				try { Sample.INSTANCE.enable(false); } catch (Throwable t) { }
				logBoot("bench create: settings+audio done, starting run");
				startBenchRun();
				logBoot("bench create: startBenchRun called");
			}

			@Override
			public void render() {
				super.render();
				frame++;
				if (frame == 1 || frame == 60 || frame == 600) {
					logBoot("bench render frame " + frame);
				}
			}
		}, config);
	}

	/** Bench heartbeat to the browser console: shows where boot stalls. */
	private static int frame;
	private static void logBoot(String msg) {
		// System.err reaches the browser console on backend-web; Gdx.app.log does not.
		System.err.println("WEBBENCH " + msg);
	}
	private static void startBenchRun() {
		GamesInProgress.selectedClass = HeroClass.WARRIOR;
		GamesInProgress.curSlot = 1;
		Dungeon.hero = null;
		Dungeon.daily = Dungeon.dailyReplay = false;
		Dungeon.initSeed();
		InterlevelScene.mode = InterlevelScene.Mode.DESCEND;
		Game.switchScene(InterlevelScene.class);
	}
}
