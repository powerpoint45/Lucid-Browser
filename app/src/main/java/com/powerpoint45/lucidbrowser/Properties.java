package com.powerpoint45.lucidbrowser;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Build;
import android.util.TypedValue;

import com.powerpoint45.lucidbrowserpro.R;

import java.util.Set;

/**
 * Holds application-wide properties and settings.
 * Note: Consider refactoring for a more dynamic approach than static fields for better testability and flexibility.
 */
public class Properties {

	public static Set<String> adBlockHosts; // Hosts for ad blocking
	public static boolean adBlocking = true;
	public static boolean autoUpdateAdHosts = true;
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
		public static String assetHomePage = "file:///android_asset/ehome.html";
	}

	// Accessors and Mutators
	public static Set<String> getAdBlockHosts() {
		return adBlockHosts;
	}

	public static void setAdBlockHosts(Set<String> adBlockHosts) {
		Properties.adBlockHosts = adBlockHosts;
	}

	/**
	 * Updates application settings based on SharedPreferences.
	 * @param context The MainActivity context used to access resources and preferences.
	 */
	public static void updatePreferences(MainActivity context) {
		SharedPreferences globalPrefs = MainActivity.globalPrefs;

		Properties.adBlocking = globalPrefs.getBoolean("useadblocking", true);
		Properties.autoUpdateAdHosts = globalPrefs.getBoolean("autoUpdateAdHosts", true);

		// Updating webpage properties
		webpageProp.showBackdrop = globalPrefs.getBoolean("showbrowserbackdrop", true);
		webpageProp.useDesktopView = globalPrefs.getBoolean("usedesktopview", false);
		webpageProp.disablesuggestions = globalPrefs.getBoolean("disablesuggestions", false);
		webpageProp.clearonexit = globalPrefs.getBoolean("clearonexit", false);
		webpageProp.closetabsonexit = globalPrefs.getBoolean("closetabsonexit", false);
		webpageProp.exitconfirmation = globalPrefs.getBoolean("exitconfirmation", false);
		webpageProp.enableimages = globalPrefs.getBoolean("enableimages", true);
		webpageProp.enablecookies = globalPrefs.getBoolean("enablecookies", true);
		webpageProp.fontSize = globalPrefs.getInt("webfontsize", 2);
		webpageProp.engine = globalPrefs.getString("setsearchengine", "ec");
		// Default homepage and search engine based on the selected engine
		switch (webpageProp.engine) {
			case "ec":
				webpageProp.assetHomePage = "file:///android_asset/ehome.html";
				webpageProp.engine = "https://www.ecosia.org/search?tt=lucid&q=";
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
			case "i":
				webpageProp.assetHomePage = "file:///android_asset/ihome.html";
				webpageProp.engine = "https://www.ixquick.com/do/search?q=";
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
		}

		// Updating app properties
		appProp.actionBarColor = globalPrefs.getInt("actionbarcolor", context.getResources().getColor(R.color.def_url_ab_bg));
		appProp.primaryIntColor = globalPrefs.getInt("textcolor", context.getResources().getColor(R.color.def_url_txt));
		appProp.urlBarColor = globalPrefs.getInt("urlbarcolor", context.getResources().getColor(R.color.urlfront));
		appProp.fullscreen = globalPrefs.getBoolean("fullscreen", false);
		appProp.transparentNav = globalPrefs.getBoolean("transparentnav", false);
		appProp.TransparentStatus = globalPrefs.getBoolean("transparentstatus", true);
		appProp.darkTheme = globalPrefs.getBoolean("holodark", false);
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
}

