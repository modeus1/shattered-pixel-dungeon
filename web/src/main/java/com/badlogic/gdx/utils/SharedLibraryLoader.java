package com.badlogic.gdx.utils;

/** Web-bench shadow of the libGDX native loader. TeaVM's classpath puts
 * this project's classes first, so this stub wins over the real
 * gdx-jnigen-loader class and backend-web's emu replacement. DeviceCompat
 * reads SharedLibraryLoader.os directly; the emu stub has no os field,
 * which made TeaVM report 'Field ...SharedLibraryLoader.os was not found'
 * (runner run 49135389640). The bench never loads native code, so load()
 * is a no-op and os is fixed to the web value. This class ships only in
 * the web module; desktop/Android/iOS keep the real loader. */
public class SharedLibraryLoader {

	public static Os os = Os.Linux;
	public static Architecture.Bitness bitness = Architecture.Bitness._64;
	public static Architecture architecture = Architecture.ARM;
	public static boolean isWindows = false;
	public static boolean isLinux = true;
	public static boolean isMac = false;
	public static boolean isIos = false;
	public static boolean isAndroid = false;
	public static boolean isARM = true;
	public static boolean is64Bit = true;

	public void load(String libraryName) {
		// no native libraries in the browser bench
	}

	public static synchronized void setLoaded(String libraryName) {
	}

	public static synchronized boolean isLoaded(String libraryName) {
		return false;
	}
}
