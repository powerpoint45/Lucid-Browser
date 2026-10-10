package com.powerpoint45.lucidbrowser;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Build;
import android.util.TypedValue;

import com.powerpoint45.lucidbrowser.R;

import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Holds application-wide properties and settings.
 * Note: Consider refactoring for a more dynamic approach than static fields for better testability and flexibility.
 */
public class Properties {

	public static Set<String> adBlockHosts;
	public static boolean adBlocking = true;
	public static boolean autoUpdateAdHosts = true;
	public static Set<String> trackerHosts;
	public static boolean trackerBlocking = true;
	public static final AtomicInteger adBlockCount = new AtomicInteger(0);
	public static final AtomicInteger trackerBlockCount = new AtomicInteger(0);
	public static boolean pageDarkMode = false;
	//public static int ActionbarSize = 0; // Action bar size


	/**
	 * Application property settings, including UI customization and feature toggles.
	 */
	public static class appProp {
		public static int actionBarColor;
		public static int primaryIntColor;
		public static int urlBarColor;
		public static boolean fullscreen;
		public static boolean transparentNav;
		public static boolean TransparentStatus;
		private static boolean systemPersistent;
		public static boolean darkTheme;
		public static boolean historyPaused = false;

		public static boolean useQuickTabs;
	}

	/**
	 * Sidebar property settings, including size, theme, and visibility toggles.
	 */
	public static class sidebarProp {
		private static int SidebarIconSize;
		private static int SidebarIconPadding;
		private static int SidebarSize;
		public static String theme;
		private static boolean showLabel;
		public static int sideBarColor;
		public static int sideBarTextColor;
		public static boolean swapLayout;
	}

	/**
	 * Webpage property settings, including view preferences and default search engine.
	 */
	public static class webpageProp {
		public static boolean showBackdrop;
		public static boolean useDesktopView;
		public static boolean disablesuggestions;
		public static boolean clearonexit;
		public static boolean closetabsonexit;
		public static boolean enableimages;
		public static boolean exitconfirmation;
		public static boolean enablecookies;
		public static int fontSize;
		public static String engine;
		public static String assetHomePage = "file:///android_asset/dhome.html";
		public static String user_agent_mode = "auto";
		public static String user_agent_preset = "chrome_windows";
		public static String user_agent_custom = "";
	}

	// Accessors and Mutators
	public static Set<String> getAdBlockHosts() {
		return adBlockHosts;
	}

	public static void setAdBlockHosts(Set<String> adBlockHosts) {
		Properties.adBlockHosts = adBlockHosts;
	}

	public static Set<String> getTrackerHosts() {
		return trackerHosts;
	}

	public static void setTrackerHosts(Set<String> trackerHosts) {
		Properties.trackerHosts = trackerHosts;
	}

	/**
	 * Updates application settings based on SharedPreferences.
	 * @param context The MainActivity context used to access resources and preferences.
	 */
	public static void updatePreferences(MainActivity context) {
		SharedPreferences globalPrefs = MainActivity.globalPrefs;

		Properties.adBlocking = globalPrefs.getBoolean("useadblocking", false);
		Properties.autoUpdateAdHosts = globalPrefs.getBoolean("hosts_auto_update", false);
		Properties.trackerBlocking = globalPrefs.getBoolean("trackerblocking", false);
		Properties.pageDarkMode = globalPrefs.getBoolean("page_dark_mode", false);

		// Updating webpage properties
		webpageProp.showBackdrop = globalPrefs.getBoolean("showbrowserbackdrop", true);
		String savedMode = globalPrefs.getString("useragentmode", null);
		if (savedMode != null) {
			webpageProp.user_agent_mode = savedMode;
		} else if (globalPrefs.getBoolean("usedesktopview", false)) {
			webpageProp.user_agent_mode = "desktop";
		} else {
			webpageProp.user_agent_mode = "auto";
		}
		webpageProp.user_agent_preset = globalPrefs.getString("useragentpreset", "chrome_windows");
		webpageProp.user_agent_custom = globalPrefs.getString("useragentcustom", "");
		if (webpageProp.user_agent_custom == null) webpageProp.user_agent_custom = "";
		webpageProp.useDesktopView = "desktop".equals(webpageProp.user_agent_mode);
		webpageProp.disablesuggestions = globalPrefs.getBoolean("disablesuggestions", false);
		webpageProp.clearonexit = globalPrefs.getBoolean("clearonexit", false);
		webpageProp.closetabsonexit = globalPrefs.getBoolean("closetabsonexit", false);
		webpageProp.exitconfirmation = globalPrefs.getBoolean("exitconfirmation", false);
		webpageProp.enableimages = globalPrefs.getBoolean("enableimages", true);
		webpageProp.enablecookies = globalPrefs.getBoolean("enablecookies", true);
		webpageProp.fontSize = globalPrefs.getInt("webfontsize", 2);
		webpageProp.engine = globalPrefs.getString("setsearchengine", "d");
		// Default homepage and search engine based on the selected engine
		switch (webpageProp.engine) {
			case "ec":
				webpageProp.assetHomePage = "file:///android_asset/ehome.html";
				webpageProp.engine = "https://www.ecosia.org/search?q=";
				break;
			case "g":
				webpageProp.assetHomePage = "file:///android_asset/home.html";
				webpageProp.engine = "https://www.google.com/search?q=";
				break;
			case "y":
				webpageProp.assetHomePage = "file:///android_asset/yhome.html";
				webpageProp.engine = "https://search.yahoo.com/search?p=";
				break;
			case "b":
				webpageProp.assetHomePage = "file:///android_asset/bhome.html";
				webpageProp.engine = "https://www.bing.com/search?q=";
				break;
			case "d":
				webpageProp.assetHomePage = "file:///android_asset/dhome.html";
				webpageProp.engine = "https://www.duckduckgo.com/?q=";
				break;
			case "a":
				webpageProp.assetHomePage = "file:///android_asset/ahome.html";
				webpageProp.engine = "http://www.ask.com/web?q=";
				break;
			case "qw":
				webpageProp.assetHomePage = "file:///android_asset/home.html";
				webpageProp.engine = "https://www.qwant.com/?q=";
				break;
			case "yu":
				webpageProp.assetHomePage = "file:///android_asset/home.html";
				webpageProp.engine = "https://you.com/search?q=";
				break;
			case "yd":
				webpageProp.assetHomePage = "file:///android_asset/ydhome.html";
				webpageProp.engine = "https://www.yandex.com/search/?text=";
				break;
			case "bd":
				webpageProp.assetHomePage = "file:///android_asset/bdhome.html";
				webpageProp.engine = "https://www.baidu.com/s?wd=";
				break;
			case "nv":
				webpageProp.assetHomePage = "file:///android_asset/nvhome.html";
				webpageProp.engine = "https://search.naver.com/search.naver?query=";
				break;
			case "bv":
				webpageProp.assetHomePage = "file:///android_asset/home.html";
				webpageProp.engine = "https://search.brave.com/search?q=";
				break;
			case "sp":
				webpageProp.assetHomePage = "file:///android_asset/home.html";
				webpageProp.engine = "https://www.startpage.com/do/dsearch?query=";
				break;
			case "wf":
				webpageProp.assetHomePage = "file:///android_asset/home.html";
				webpageProp.engine = "https://www.wolframalpha.com/input/?i=";
				break;
			case "sg":
				webpageProp.assetHomePage = "file:///android_asset/home.html";
				webpageProp.engine = "https://www.sogou.com/web?query=";
				break;
			case "az":
				webpageProp.assetHomePage = "file:///android_asset/home.html";
				webpageProp.engine = "https://www.amazon.com/s?k=";
				break;
			case "eb":
				webpageProp.assetHomePage = "file:///android_asset/home.html";
				webpageProp.engine = "https://www.ebay.com/sch/i.html?_nkw=";
				break;
		}

		// Updating app properties
		appProp.actionBarColor = globalPrefs.getInt("actionbarcolor", context.getResources().getColor(R.color.def_url_ab_bg));
		appProp.primaryIntColor = globalPrefs.getInt("textcolor", context.getResources().getColor(R.color.def_url_txt));
		appProp.urlBarColor = globalPrefs.getInt("urlbarcolor", context.getResources().getColor(R.color.urlfront));
		appProp.fullscreen = globalPrefs.getBoolean("fullscreen", false);
		appProp.transparentNav = globalPrefs.getBoolean("transparentnav", false);
		appProp.TransparentStatus = globalPrefs.getBoolean("transparentstatus", true);
		appProp.darkTheme = globalPrefs.getBoolean("holodark", true);
		appProp.historyPaused = globalPrefs.getBoolean("history_paused", false);
		appProp.systemPersistent = globalPrefs.getBoolean("systempersistent", false);
		appProp.useQuickTabs = globalPrefs.getBoolean("enablequicktabs", true);

		// Updating sidebar properties
		sidebarProp.SidebarIconSize = numToDp(globalPrefs.getInt("sidebariconsize", 80), context);
		sidebarProp.SidebarIconPadding = numToDp(globalPrefs.getInt("sidebariconpadding", 10), context);
		sidebarProp.theme = globalPrefs.getString("sidebartheme", "w");
		sidebarProp.sideBarColor = globalPrefs.getInt("sidebarcolor", Color.BLACK);
		sidebarProp.sideBarTextColor = globalPrefs.getInt("sidebartextcolor", Color.WHITE);
		sidebarProp.showLabel = globalPrefs.getBoolean("showfavoriteslabels", true);
		sidebarProp.swapLayout = globalPrefs.getBoolean("swapLayout", false);
		sidebarProp.SidebarSize = sidebarProp.showLabel ? numToDp(250, context) : sidebarProp.SidebarIconSize;

		//ActionbarSize = Tools.getActionBarSize(context);

		// Sync legacy desktop view preference with new user agent mode
		if ("desktop".equals(webpageProp.user_agent_mode)) {
			globalPrefs.edit().putBoolean("usedesktopview", true).apply();
		} else if (!"auto".equals(webpageProp.user_agent_mode)) {
			globalPrefs.edit().putBoolean("usedesktopview", false).apply();
		}

		// Handle system UI visibility flags for older Android versions
		int id = context.getResources().getIdentifier("config_enableTranslucentDecor", "bool", "android");
		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.KITKAT) {
			if (appProp.transparentNav || appProp.TransparentStatus) {
				if (id == 0) {
					appProp.transparentNav = false;
					appProp.TransparentStatus = false;
				}
			}
		}
	}


	/**
	 * Converts an integer value to its dp equivalent.
	 * @param in The integer value to convert.
	 * @param context The context used to access display metrics.
	 * @return The converted value in dp.
	 */
	public static int numToDp(int in, Context context) {
		return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, in, context.getResources().getDisplayMetrics());
	}

	/**
	 * Returns the preset user agent string for the given preset key.
	 */
	public static String getPresetUserAgent(String preset, String chromeVersion) {
		switch (preset) {
			case "chrome_windows":
				return "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) " + chromeVersion + " Safari/537.36";
			case "firefox_windows":
				return "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:134.0) Gecko/20100101 Firefox/134.0";
			case "safari_macos":
				return "Mozilla/5.0 (Macintosh; Intel Mac OS X 15_3_1) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.3 Safari/605.1.15";
			case "chrome_macos":
				return "Mozilla/5.0 (Macintosh; Intel Mac OS X 15_3_1) AppleWebKit/537.36 (KHTML, like Gecko) " + chromeVersion + " Safari/537.36";
			case "firefox_macos":
				return "Mozilla/5.0 (Macintosh; Intel Mac OS X x.y; rv:134.0) Gecko/20100101 Firefox/134.0";
			case "chrome_ios":
				return "Mozilla/5.0 (iPhone; CPU iPhone OS 18_3 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) CriOS/" + chromeVersion.substring(7) + ".80 Mobile/15E148 Safari/604.1";
			case "safari_ios":
				return "Mozilla/5.0 (iPhone; CPU iPhone OS 18_3 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.3 Mobile/15E148 Safari/604.1";
			case "chrome_linux":
				return "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) " + chromeVersion + " Safari/537.36";
			case "firefox_linux":
				return "Mozilla/5.0 (X11; Ubuntu; Linux x86_64; rv:134.0) Gecko/20100101 Firefox/134.0";
			case "chrome_android":
				return "Mozilla/5.0 (Linux; Android 14; Pixel 9) AppleWebKit/537.36 (KHTML, like Gecko) " + chromeVersion + " Mobile Safari/537.36";
			case "firefox_android":
				return "Mozilla/5.0 (Android 14; Mobile; rv:134.0) Gecko/134.0 Firefox/134.0";
			case "safari_iphone":
				return "Mozilla/5.0 (iPhone; CPU iPhone OS 18_3 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.3 Mobile/15E148 Safari/604.1";
			default:
				return "";
		}
	}

	/**
	 * Extracts the Chrome version from the installed WebView's user agent.
	 * Returns "Chrome/131.0.0.0" as fallback.
	 */
	public static String extractChromeVersion(String webViewUserAgent) {
		if (webViewUserAgent == null) return "Chrome/131.0.0.0";
		try {
			int start = webViewUserAgent.indexOf("Chrome/");
			int end = webViewUserAgent.indexOf(" ", start);
			if (start != -1 && end != -1) {
				return webViewUserAgent.substring(start, end);
			}
		} catch (Exception e) { /* fallback */ }
		return "Chrome/131.0.0.0";
	}

	/**
	 * Returns the effective desktop mode flag based on the user agent mode.
	 */
	public static boolean isDesktopMode() {
		if ("desktop".equals(webpageProp.user_agent_mode)) return true;
		if ("preset".equals(webpageProp.user_agent_mode)) {
			return "chrome_windows".equals(webpageProp.user_agent_preset) ||
				   "firefox_windows".equals(webpageProp.user_agent_preset) ||
				   "safari_macos".equals(webpageProp.user_agent_preset) ||
				   "chrome_macos".equals(webpageProp.user_agent_preset) ||
				   "firefox_macos".equals(webpageProp.user_agent_preset) ||
				   "chrome_linux".equals(webpageProp.user_agent_preset) ||
				   "firefox_linux".equals(webpageProp.user_agent_preset);
		}
		if ("custom".equals(webpageProp.user_agent_mode)) return true;
		return false;
	}
}

