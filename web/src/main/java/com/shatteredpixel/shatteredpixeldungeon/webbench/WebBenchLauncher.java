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
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.TitleScene;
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
				logBoot("bench create: settings+audio done");
				// Bench mode '?bench=N': start of the title flow, then a run.
				// Super.create() already switched to the title scene, which
				// shows the game banner and the Play button. Left alone, the
				// player sees the title first, as in the real game. After a
				// short pause the bench starts a run by itself, so automated
				// tests still reach the level without a second input path.
				benchTitleShown = true;
				logBoot("bench create: title scene shown, run starts next tick");
			}

			@Override
			public void render() {
				super.render();
				frame++;
				if (benchTitleShown && !benchRunStarted && frame >= 240) {
					benchRunStarted = true;
					logBoot("bench start: title shown for 240 frames, starting run");
					startBenchRun();
				}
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
	private static boolean benchTitleShown;
	private static boolean benchRunStarted;
	private static Mob benchRat;
	private static int benchRatPos=-1, benchItemPos=-1;
	private static Mob benchTarget;
	private static int benchTargetPos=-1;
	private static Wand benchWand;
	private static ThrowingKnife knivesStaged;
	private static int knifeQty=-1, wandCharges=-1;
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
				benchRat = rat; benchRatPos = ratPos;
				GameScene.add(rat); // creates sprite via sprite(), adds to mobs group, schedules actor
				logBoot("staged rat at "+ratPos+" hp="+rat.HP);
			}
			if (itemPos>=0) {
				benchItemPos = itemPos;
				PotionOfHealing pot = new PotionOfHealing();
				Dungeon.level.drop(pot, itemPos);
				logBoot("staged potion at "+itemPos);
			}
			// give throwing knives + a wand for later manual test if simple
			try {
				ThrowingKnife k = new ThrowingKnife(); k.quantity(2);
				if (k.collect(Dungeon.hero.belongings.backpack)) {
					knivesStaged = k;
					knifeQty = 2;
					logBoot("gave knives qty=2");
				}
			} catch(Throwable e){ logBoot("knife err "+e); }
			try {
				benchWand = new WandOfMagicMissile();
				wandCharges = benchWand.curCharges;
				if (benchWand.collect(Dungeon.hero.belongings.backpack)) logBoot("gave wand charges="+wandCharges);
			} catch(Throwable e){ logBoot("wand err "+e); }
			// A second rat as a ranged target, placed on a clear line from the
			// hero so a thrown knife and a zap can reach it. Bench staging
			// only; the taps that hit it stay the game's own tap path.
			try {
				int tx=-1;
				int[][] dirs={{1,0},{-1,0},{0,1},{0,-1},{1,1},{-1,-1},{1,-1},{-1,1}};
				for(int[] d: dirs){
					int c=-1;
					for(int s=4;s<=7;s++){
						int x=hx+d[0]*s, y=hy+d[1]*s;
						if(x<1||y<1||x>=w-1||y>=Dungeon.level.height()-1) break;
						int p=x+y*w;
						if(!Dungeon.level.passable[p]) break;
						if(s>=4 && Dungeon.level.heroFOV[p] && !occupied(p)) c=p;
					}
					if(c>=0){ tx=c; break; }
				}
				if(tx>=0){
					Rat t=new Rat(); t.pos=tx; benchTarget=t; benchTargetPos=tx;
					GameScene.add(t);
					logBoot("staged target at "+tx+" hp="+t.HP);
				}
			} catch(Throwable e){ logBoot("target err "+e); }
			// Open the doors on the route to the stairs. Same rule the'
			// tap path uses in 2D: a closed door opens when the hero comes
			// to it, a secret or locked door never opens by tapping. The
			// bench opens closed and secret doors so the route to the exit
			// is walkable. Setup only; taps stay the game's own.
			try {
				int opened=0;
				for(int i=0;i<Dungeon.level.map.length;i++){
					int t=Dungeon.level.map[i];
					if(t==Terrain.DOOR || t==Terrain.SECRET_DOOR){
						Dungeon.level.set(i, Terrain.OPEN_DOOR); opened++;
					}
				}
				if(opened>0){ GameScene.updateMap(); Dungeon.observe(); logBoot("opened doors="+opened); }
			} catch(Throwable e){ logBoot("doors err "+e); }
			staged = true;
			Dungeon.observe();
		} catch(Throwable e){ logBoot("stageBench err "+e); }
	}
	private static boolean occupied(int c){ if(Dungeon.level.mobs!=null) for(Mob m:Dungeon.level.mobs) if(m.pos==c) return true; return Dungeon.hero!=null && Dungeon.hero.pos==c; }
	private static void logState() {
		try {
			if (Dungeon.level==null||Dungeon.hero==null) return;
			int cnt=0; if(Dungeon.hero.belongings!=null && Dungeon.hero.belongings.backpack!=null) cnt=Dungeon.hero.belongings.backpack.items.size();
			String ratInfo="RID=none";
			boolean ratAlive=false;
			if (benchRat!=null) {
				ratAlive = Dungeon.level.mobs!=null && Dungeon.level.mobs.contains(benchRat);
				ratInfo="rat@"+benchRat.pos+" HP="+benchRat.HP+"/"+benchRat.HT+" alive="+ratAlive+" st="+(benchRat.state!=null?benchRat.state.getClass().getSimpleName():"?");
			}
			String tgtInfo="";
			try{
				if(benchTarget!=null){
					boolean ta = Dungeon.level.mobs!=null && Dungeon.level.mobs.contains(benchTarget);
					tgtInfo=" tgt@"+benchTarget.pos+" HP="+benchTarget.HP+"/"+benchTarget.HT+" alive="+ta;
				}
				if(knivesStaged!=null) knifeQty = knivesStaged.quantity();
				if(benchWand!=null) wandCharges = benchWand.curCharges;
				tgtInfo += " knives="+knifeQty+" wandCharges="+wandCharges;
			}catch(Throwable e){ tgtInfo=" tgtErr"; }
			String proj="";
			try {
				if (Game.scene()!=null && Game.scene().camera3D()!=null) {
					com.watabou.noosa.Camera3D c3 = Game.scene().camera3D();
					int w=Dungeon.level.width();
					proj = " ratPx="+project(c3, benchRat!=null?benchRat.pos:benchRatPos, w)+" itemPx="+project(c3, benchItemPos, w)+" tgtPx="+project(c3, benchTarget!=null?benchTarget.pos:benchTargetPos, w)+" exitPx="+project(c3, Dungeon.level.exit(), w)+" exitStepPx="+project(c3, exitStep(), w)+" exitStep="+exitStep()+" stepTerr="+(exitStep()>=0?Dungeon.level.map[exitStep()]:-1)+"/"+(exitStep()>=0&&Dungeon.level.passable[exitStep()]?1:0)+" heroPx="+project(c3, Dungeon.hero.pos, w);
				}
			} catch(Throwable e){ proj=" projErr="+e; }
			String nbInfo="";
			try{ int ww=Dungeon.level.width(); int hp0=Dungeon.hero.pos; int[] offs={0,-1,1,-ww,ww,-ww-1,-ww+1,ww-1,ww+1}; String[] names={"C","W","E","N","S","NW","NE","SW","SE"}; StringBuilder sb=new StringBuilder(); for(int i=0;i<offs.length;i++){ int c=hp0+offs[i]; if(c>=0&&c< Dungeon.level.map.length){ sb.append(names[i]).append(":t").append(Dungeon.level.map[c]).append("/p").append(Dungeon.level.passable[c]?1:0).append(" "); } } nbInfo=" NB["+sb+"]"; }catch(Throwable e){ nbInfo=" NBerr"; }
			logBoot("state depth="+Dungeon.depth+" hero="+Dungeon.hero.pos+" HP="+Dungeon.hero.HP+" items="+cnt+" "+ratInfo+tgtInfo+" itemPos="+benchItemPos+" exit="+Dungeon.level.exit()+" scene="+(Game.scene()!=null?Game.scene().getClass().getSimpleName():"null")+nbInfo+proj);
		} catch(Throwable e){ logBoot("logState err "+e); }
	}
	private static int exitStep(){
		try{
			int from=Dungeon.hero.pos, to=Dungeon.level.exit();
			if(from==to) return to;
			int w=Dungeon.level.width(), h=Dungeon.level.height();
			// bench-only BFS over every tile the hero could walk (passable or door/exit), ignoring fog: only used to log a tap point.
			int[] prev=new int[w*h]; java.util.Arrays.fill(prev,-2);
			int[] q=new int[w*h]; int head=0,tail=0; q[tail++]=from; prev[from]=-1;
			while(head<tail){
				int s=q[head++]; if(s==to) break;
				int sx=s%w, sy=s/w;
				int[] nb={s-1,s+1,s-w,s+w,s-w-1,s-w+1,s+w-1,s+w+1};
				for(int n: nb){
					if(n<0||n>=w*h) continue; int nx=n%w, ny=n/w;
					if(Math.abs(nx-sx)>1||Math.abs(ny-sy)>1) continue;
					if(prev[n]!=-2) continue;
					int terr=Dungeon.level.map[n];
					boolean walk = Dungeon.level.passable[n] || terr==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.DOOR || terr==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.OPEN_DOOR || terr==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EXIT || terr==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.LOCKED_EXIT || terr==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.UNLOCKED_EXIT || terr==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.ENTRANCE || n==to;
					if(!walk) continue;
					// No diagonal corner-cutting: a diagonal step is only legal,
					// in the real game, when both orthogonal neighbours are
					// walkable. PathFinder does the same check. Without it the
					// logged "next step" was a tile the hero can never enter.
					int ddx=nx-sx, ddy=ny-sy;
					if(ddx!=0 && ddy!=0){
						int ox=s+ddx, oy=s+ddy*w;
						if(!(Dungeon.level.passable[ox]||Dungeon.level.map[ox]==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.OPEN_DOOR)) continue;
						if(!(Dungeon.level.passable[oy]||Dungeon.level.map[oy]==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.OPEN_DOOR)) continue;
					}
					prev[n]=s; q[tail++]=n;
				}
			}
			if(prev[to]==-2) return to;
			int cur=to; while(prev[cur]!=from && prev[cur]!=-1) cur=prev[cur];
			return cur;
		}catch(Throwable e){}
		return Dungeon.level.exit();
	}
	private static String project(com.watabou.noosa.Camera3D c3, int pos, int w){
		if(pos<0) return "none";
		com.badlogic.gdx.math.Vector3 v=new com.badlogic.gdx.math.Vector3((pos%w)+0.5f, 0f, (pos/w)+0.5f);
		c3.camera.project(v);
		return ((int)v.x)+","+((int)v.y);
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
