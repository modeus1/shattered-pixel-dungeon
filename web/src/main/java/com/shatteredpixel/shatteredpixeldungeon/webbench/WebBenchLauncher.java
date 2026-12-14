package com.shatteredpixel.shatteredpixeldungeon.webbench;

import com.github.xpenatan.gdx.teavm.backends.web.WebApplication;
import com.github.xpenatan.gdx.teavm.backends.web.WebApplicationConfiguration;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.FileUtils;


/** Bench-only launcher: real :core game on TeaVM, straight into a 3D run.
 *  One level (Sewers via a normal new run), 3D view on. No changes to shared code. */
public class WebBenchLauncher { // retrigger build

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
				if (frame % 60 == 0) {
					try { stageBench(); } catch (Throwable e) { logBoot("stage err " + e); }
					logState();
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
	private static boolean staged;
	private static void stageBench() {
		if (staged || Dungeon.level == null || Dungeon.hero == null) return;
		// wait until in GameScene (level created)
		if (!(Game.scene() instanceof GameScene)) return;
		try {
			int w = Dungeon.level.width();
			int hx = Dungeon.hero.pos % w, hy = Dungeon.hero.pos / w;
			// find a passable empty tile 3 east/north in FOV
			int ratPos = -1, itemPos = -1;
			for (int dy=-4; dy<=4 && ratPos<0; dy++) for (int dx=-4; dx<=4; dx++) {
				int x=hx+dx, y=hy+dy; if(x<1||y<1||x>=w-1||y>=Dungeon.level.height()-1) continue;
				int c=x+y*w;
				if (Math.abs(dx)+Math.abs(dy)==3 && Dungeon.level.passable[c] && Dungeon.level.heroFOV[c] && !occupied(c)) { ratPos=c; break; }
			}
			for (int dy=-4; dy<=4 && itemPos<0; dy++) for (int dx=-4; dx<=4; dx++) {
				int x=hx+dx, y=hy+dy; if(x<1||y<1||x>=w-1||y>=Dungeon.level.height()-1) continue;
				int c=x+y*w;
				if (Math.abs(dx)+Math.abs(dy)==2 && Dungeon.level.passable[c] && Dungeon.level.heroFOV[c]) { itemPos=c; break; }
			}
			logBoot("stage try hero="+Dungeon.hero.pos+" ratPos="+ratPos+" itemPos="+itemPos+" exit="+Dungeon.level.exit());
			if (ratPos>=0) {
				Rat rat = new Rat();
				rat.pos = ratPos;
				GameScene.add(rat); // creates sprite via sprite(), adds to mobs group, schedules actor
				logBoot("staged rat at "+ratPos+" hp="+rat.HP);
			}
			if (itemPos>=0) {
				PotionOfHealing pot = new PotionOfHealing();
				Dungeon.level.drop(pot, itemPos);
				logBoot("staged potion at "+itemPos);
			}
			// give throwing knives + a wand for later manual test if simple
			try {
				ThrowingKnife k = new ThrowingKnife(); k.quantity(2);
				if (k.collect(Dungeon.hero.belongings.backpack)) logBoot("gave knives");
			} catch(Throwable e){ logBoot("knife err "+e); }
			staged = true;
			Dungeon.observe();
		} catch(Throwable e){ logBoot("stageBench err "+e); }
	}
	private static boolean occupied(int c){ if(Dungeon.level.mobs!=null) for(Mob m:Dungeon.level.mobs) if(m.pos==c) return true; return Dungeon.hero!=null && Dungeon.hero.pos==c; }
	private static void logState() {
		try {
			if (Dungeon.level==null||Dungeon.hero==null) return;
			int cnt=0; if(Dungeon.hero.belongings!=null && Dungeon.hero.belongings.backpack!=null) cnt=Dungeon.hero.belongings.backpack.items.size();
			String mobInfo="none";
			if(Dungeon.level.mobs!=null) for(Mob m: Dungeon.level.mobs){ if(m!=null){ mobInfo=m.getClass().getSimpleName()+"@"+m.pos+" HP="+//HP
m.HP+"/"+m.HT; break; } }
			logBoot("state depth="+Dungeon.depth+" hero="+Dungeon.hero.pos+" HP="+Dungeon.hero.HP+" items="+cnt+" firstMob="+mobInfo+" exit="+Dungeon.level.exit()+" scene="+(Game.scene()!=null?Game.scene().getClass().getSimpleName():"null"));
		} catch(Throwable e){ logBoot("logState err "+e); }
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
