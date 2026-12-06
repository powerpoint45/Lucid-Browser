package com.powerpoint45.lucidbrowser;

import android.annotation.SuppressLint;
import android.app.Dialog;
import androidx.appcompat.app.AlertDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.ColorDrawable;
import android.widget.ArrayAdapter;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;

import android.preference.PreferenceManager;
import android.print.PrintAttributes;
import android.print.PrintManager;
import android.text.Editable;
import android.text.SpannableStringBuilder;
import android.text.style.ForegroundColorSpan;
import android.text.TextWatcher;
import android.view.Gravity;
import android.util.Log;
import android.view.ContextMenu;
import android.view.ContextMenu.ContextMenuInfo;
import android.view.DragEvent;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.View.OnClickListener;
import android.view.ViewGroup;
import android.view.GestureDetector;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.webkit.CookieManager;
import android.webkit.WebView;
import android.webkit.WebViewDatabase;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ScrollView;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.widget.LinearLayoutCompat;
import androidx.appcompat.widget.Toolbar;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.powerpoint45.lucidbrowser.R;

import java.io.File;
import java.io.FileOutputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Vector;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import bookmarkModel.Bookmark;
import bookmarkModel.BookmarksManager;
import database.AppDatabase;
import views.CustomToolbar;
import views.CustomWebView;
import views.WebLayoutView;

public class MainActivity extends AppCompatActivity {
	public MainActivity activity;
	public Context context;
	public static SharedPreferences prefs;
	public static SharedPreferences globalPrefs;
	static LayoutInflater inflater;
	public static InputMethodManager imm;

	public LinearLayout barHolder;
	public LinearLayout browserBar;
	public ActionBar actionBar;
	public ActionBarControls actionBarControls;
	public Toolbar toolbar;
	FrameLayout contentFrame;

	public FrameLayout mainLayout;

	ChipGroup tabsChipGroup;
	HorizontalScrollView tabsScrollView;
	public DrawerLayout drawerLayout;

	public WebLayoutView webLayout;
	public ListView browserListView;
	public BrowserImageAdapter browserListViewAdapter;
	public Vector <CustomWebView> webWindows;
	public SystemBarTintManager tintManager;

	static Dialog dialog;
	public static final List<String> consoleLog = new ArrayList<>();

	public boolean isPrivateMode = false;
	private Vector<CustomWebView> normalWebWindows;
	private Vector<CustomWebView> privateWebWindows;

	// Tab thumbnail cache for the grid overview
	final java.util.HashMap<CustomWebView, Bitmap> tabThumbnails = new java.util.HashMap<>();
	private TabGridAdapter tabGridAdapter;
	private boolean tabGridShowingPrivate = false;
	private boolean tabOverviewVisible = false;
	private View privacyCoverView;

	String readerModeOriginalUrl = null;
	String readerModeTitle = null;
	String readerModeHtml = null;
	public boolean readerModeActive = false;
	boolean readerModeContentLoading = false;

	// Returns a JS object so evaluateJavascript delivers it unpacked (not double-encoded).
	// Strict extraction: requires semantic article element + 300 chars (auto-activation only)
	private static final String READER_EXTRACT_JS =
		"(function(){" +
		"var t=document.title||'';" +
		"var c=document.querySelector('article')" +
		"||document.querySelector('[itemprop=\"articleBody\"]')" +
		"||document.querySelector('[role=\"article\"]')" +
		"||document.querySelector('main article')" +
		"||document.querySelector('.post-content')" +
		"||document.querySelector('.entry-content')" +
		"||document.querySelector('.article-content')" +
		"||document.querySelector('.story-body')" +
		"||document.querySelector('.content-body')" +
		"||document.querySelector('.article-body')" +
		"||document.querySelector('#article-body');" +
		"if(!c)return null;" +
		"var d=c.cloneNode(true);" +
		"['script','style','nav','header','footer','aside','noscript','iframe','form','button'].forEach(function(n){" +
		"Array.prototype.forEach.call(d.querySelectorAll(n),function(e){e.parentNode&&e.parentNode.removeChild(e);});});" +
		"['ad','ads','banner','sidebar','share','social','comment','popup','modal','newsletter','subscribe','related','promo'].forEach(function(k){" +
		"Array.prototype.forEach.call(d.querySelectorAll('[class*=\"'+k+'\"],[id*=\"'+k+'\"]'),function(e){e.parentNode&&e.parentNode.removeChild(e);});});" +
		"var imgs=d.getElementsByTagName('img');" +
		"for(var i=0;i<imgs.length;i++){imgs[i].removeAttribute('width');imgs[i].removeAttribute('height');imgs[i].style.maxWidth='100%';imgs[i].style.height='auto';}" +
		"var txt=(d.textContent||d.innerText||'').trim();" +
		"if(txt.length<300)return null;" +
		"return{title:t,html:d.innerHTML};" +
		"})();";

	// Lenient extraction: includes main + body fallback (manual toggle)
	private static final String READER_EXTRACT_JS_MANUAL =
		"(function(){" +
		"var t=document.title||'';" +
		"var c=document.querySelector('article')" +
		"||document.querySelector('[itemprop=\"articleBody\"]')" +
		"||document.querySelector('[role=\"article\"]')" +
		"||document.querySelector('main article')" +
		"||document.querySelector('main')" +
		"||document.querySelector('.post-content')" +
		"||document.querySelector('.entry-content')" +
		"||document.querySelector('.article-content')" +
		"||document.querySelector('.story-body')" +
		"||document.querySelector('.content-body')" +
		"||document.querySelector('.article-body')" +
		"||document.querySelector('#article-body')" +
		"||document.querySelector('#main-content')" +
		"||document.querySelector('#content')" +
		"||document.body;" +
		"if(!c)return null;" +
		"var d=c.cloneNode(true);" +
		"['script','style','nav','header','footer','aside','noscript','iframe','form','button'].forEach(function(n){" +
		"Array.prototype.forEach.call(d.querySelectorAll(n),function(e){e.parentNode&&e.parentNode.removeChild(e);});});" +
		"['ad','ads','banner','sidebar','share','social','comment','popup','modal','newsletter','subscribe','related','promo'].forEach(function(k){" +
		"Array.prototype.forEach.call(d.querySelectorAll('[class*=\"'+k+'\"],[id*=\"'+k+'\"]'),function(e){e.parentNode&&e.parentNode.removeChild(e);});});" +
		"var imgs=d.getElementsByTagName('img');" +
		"for(var i=0;i<imgs.length;i++){imgs[i].removeAttribute('width');imgs[i].removeAttribute('height');imgs[i].style.maxWidth='100%';imgs[i].style.height='auto';}" +
		"var txt=(d.textContent||d.innerText||'').trim();" +
		"if(txt.length<100)return null;" +
		"return{title:t,html:d.innerHTML};" +
		"})();";



	@SuppressLint("InflateParams")
	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);

		activity     = this;
		context = getApplicationContext();

		prefs = getSharedPreferences("pref",0);
		globalPrefs = PreferenceManager.getDefaultSharedPreferences(context);

		inflater     = (LayoutInflater) getSystemService(LAYOUT_INFLATER_SERVICE);
		imm          = (InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);

		barHolder = new LinearLayout(this);
		browserBar = (LinearLayout)inflater.inflate(R.layout.browser_bar,null);

		webLayout                 = (WebLayoutView) inflater.inflate(R.layout.page_web, null);
		browserListViewAdapter    = new BrowserImageAdapter(this);
		normalWebWindows          = new Vector<>();
		privateWebWindows         = new Vector<>();
		webWindows                = normalWebWindows;



		BookmarksManager.initBookmarksActivity(activity);
		Properties.updatePreferences(activity);

		// Force download ad/tracker blocker hosts on first launch if not already downloaded
		if (!DownloadHostsFileTask.hasBeenDownloaded(activity)
			&& (Properties.adBlocking || Properties.trackerBlocking)) {
			DownloadHostsFileTask firstLaunchTask = new DownloadHostsFileTask(activity, true);
			firstLaunchTask.execute();
		}


		if (Properties.sidebarProp.swapLayout)
			mainLayout = (FrameLayout) inflater.inflate(R.layout.main_swapped, null);
		else
			mainLayout = (FrameLayout) inflater.inflate(R.layout.main, null);

		drawerLayout = mainLayout.findViewById(R.id.drawer_layout);


		tabsScrollView = mainLayout.findViewById(R.id.tabs_sv);
		tabsChipGroup = mainLayout.findViewById(R.id.tabs_cg);
		contentFrame = mainLayout.findViewById(R.id.content_frame);
		browserListView = mainLayout.findViewById(R.id.right_drawer);
		toolbar = mainLayout.findViewById(R.id.toolbar);

		// Initialize ChipGroup



		contentFrame.addView(webLayout,0);
		setSupportActionBar(toolbar);
		actionBar = getSupportActionBar();
		actionBarControls = new ActionBarControls(actionBar,activity);
		setContentView(mainLayout);






		if (Properties.appProp.fullscreen)
			getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);

		setupPrivacyCover();

		tintManager = new SystemBarTintManager(activity);

		SetupLayouts.setuplayouts(activity);
        SetupLayouts.setupWebWindows(activity);

        if (!globalPrefs.getBoolean("showcased",false))
            new Showcaser(activity, Showcaser.STEP_BROWSER_SIDEBAR);




		EditText myEditText = ((EditText) barHolder.findViewById(R.id.browser_searchbar));
		myEditText.setOnDragListener(new View.OnDragListener() {
			@Override
			public boolean onDrag(View v, DragEvent event) {
				return true;
			}
		});


		//MainActivity.this.refreshTabs();

		setupBackPressedCallback();
	}


	public void hideTabs(){
		if (activity.tabsScrollView !=null){
			activity.tabsScrollView.setY(-activity.tabsScrollView.getHeight());
		}
	}


	/**
	 * start searching in current tab based on url barHolder input
	 */
	public void browserSearch(){
		if (webLayout == null || barHolder == null) return;

		if (webWindows.isEmpty()) {
			webWindows.add(new CustomWebView(activity, null));
			((ViewGroup) webLayout.findViewById(R.id.webviewholder)).removeAllViews();
			((ViewGroup) webLayout.findViewById(R.id.webviewholder)).addView(webWindows.get(0));
		}

		CustomWebView WV = webLayout.findViewById(R.id.browser_page);
		if (WV == null) return;

		WV.stopLoading();

		EditText searchBar = barHolder.findViewById(R.id.browser_searchbar);
		if (searchBar == null) return;

		String q = searchBar.getText().toString();
		WV.loadUrl(Tools.fixURL(q));

		if (SetupLayouts.actionBarNum == SetupLayouts.ACTIONBAR_BROWSER)
			barHolder.findViewById(R.id.browser_searchbar).clearFocus();
	}

	public void refreshURLBar(){
		if (!activity.webWindows.isEmpty()) {
			int pos = getTabNumber();
			if (pos < 0 || pos >= activity.webWindows.size()) return;
			String url = activity.webWindows.get(pos).getUrl();

			if (url != null) {
				if (url.startsWith("file:///android_asset/")) {
					((EditText) activity.barHolder.findViewById(R.id.browser_searchbar)).setText("");
					((EditText) activity.barHolder.findViewById(R.id.browser_searchbar)).setHint(R.string.urlbardefault);
				} else {
					((EditText) activity.barHolder.findViewById(R.id.browser_searchbar)).setText(url.replace("http://", "").replace("https://", ""));
				}
			} else {
				((EditText) activity.barHolder.findViewById(R.id.browser_searchbar)).setText("");
				((EditText) activity.barHolder.findViewById(R.id.browser_searchbar)).setHint(R.string.urlbardefault);
			}

			// Update the security lock icon
			ImageView secIcon = activity.barHolder.findViewById(R.id.browser_security_icon);
			if (secIcon != null) {
				if (url != null && url.startsWith("https://")) {
					final PorterDuffColorFilter colorFilter
							= new PorterDuffColorFilter(Properties.appProp.primaryIntColor, PorterDuff.Mode.SRC_IN);

					secIcon.setImageResource(R.drawable.ic_lock);
					secIcon.getDrawable().setColorFilter(colorFilter);
					secIcon.setAlpha(0.55f);
					secIcon.setVisibility(View.VISIBLE);
				} else if (url == null || url.startsWith("file:///android_asset/")) {
					secIcon.setVisibility(View.GONE);
				} else {
					secIcon.setImageResource(R.drawable.ic_lock_open);
					secIcon.setAlpha(0.85f);
					secIcon.setVisibility(View.VISIBLE);
				}
			}
		}
	}

	/**
	 *
	 * @param url
	 */
	public void loadURL(String url){
		if (webWindows.size() == 0) {
			webWindows.add(new CustomWebView(activity, null));
			((ViewGroup) webLayout.findViewById(R.id.webviewholder)).removeAllViews();
			((ViewGroup) webLayout.findViewById(R.id.webviewholder)).addView(webWindows.get(0));
		}

		WebView WV = getFocussedWebView();
		if (WV!=null){
			WV.stopLoading();
			WV.loadUrl(Tools.fixURL(url));
		}
	}

	/**
 	 * onClick method for most all buttons relating to the web browser
 	 * @param v provided by onClick
	 */
	@SuppressLint("InflateParams")
	public void browserActionClicked(View v) {

 		boolean justAddedWV = false;
 		// Do NOT close sidebar for clicks originating from sidebar items
 		int id = v.getId();
 		boolean fromSidebar = id == R.id.browser_toggle_adblock ||
 			id == R.id.browser_toggle_load_images ||
 			id == R.id.browser_toggle_dark_mode ||
 			id == R.id.browser_reader_mode ||
 			id == R.id.browser_private_mode ||
 			id == R.id.browser_user_agent ||
 			id == R.id.browser_search_engine ||
 			id == R.id.browser_bookmark ||
 			id == R.id.browser_menu_btn ||
 			id == R.id.browser_refresh ||
 			id == R.id.browser_open_bookmarks ||
 			id == R.id.browser_open_history ||
 			id == R.id.browser_open_downloads ||
 			id == R.id.browser_home ||
  			id == R.id.browser_share ||
  			id == R.id.browser_print ||
 			id == R.id.browser_find_on_page ||
 			id == R.id.browser_set_home ||
 			id == R.id.browser_open_reading_list ||
 			id == R.id.browser_save_to_reading_list ||
 			id == R.id.browser_site_settings ||
 			id == R.id.browser_error_console ||
 			id == R.id.browser_settings ||
 			id == R.id.browser_color_theme ||
 			id == R.id.browser_exit;
 		if (!fromSidebar) {
 			Handler handler = new Handler();
 			Runnable r = new Runnable() {
 				public void run() {
 					drawerLayout.closeDrawers();
 				}
 			};
 			handler.postDelayed(r, 500);
 			justAddedWV = true;
 		}

		dismissDialog();


		if (webWindows.size() == 0 && v.getId() != R.id.browser_open_bookmarks) {
			webWindows.add(new CustomWebView(activity, null));
			if (webLayout!=null && webLayout.findViewById(R.id.webviewholder)!=null) {
				((ViewGroup) webLayout.findViewById(R.id.webviewholder)).removeAllViews();
				((ViewGroup) webLayout.findViewById(R.id.webviewholder)).addView(webWindows.get(0));
				justAddedWV = true;
			}
			notifyTabsChanged();
		}

		assert webLayout != null;
		CustomWebView WV = webLayout.findViewById(R.id.browser_page);

		if (WV == null && v.getId() != R.id.browser_open_bookmarks && v.getId() != R.id.browser_exit) {
			return;
		}

		int viewId = v.getId();
		if (viewId == R.id.browser_home) {
			WV.loadUrl(prefs.getString("setbrowserhome", Properties.webpageProp.assetHomePage));
			WV.clearHistory();
		} else if (viewId == R.id.browser_menu_btn) {
			if (drawerLayout.isDrawerOpen(browserListView)){
				drawerLayout.closeDrawer(browserListView);
			}else {
				drawerLayout.openDrawer(browserListView);
			}
		} else if (viewId == R.id.browser_share) {
			Intent sharingIntent = new Intent(Intent.ACTION_SEND);
			sharingIntent.setType("text/plain");
			sharingIntent.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.share_link_subject));
			sharingIntent.putExtra(Intent.EXTRA_TEXT, WV.getUrl());
			startActivity(Intent.createChooser(sharingIntent, getResources().getString(R.string.share)));
		} else if (viewId == R.id.browser_back) {
			backPressed();
		} else if (viewId == R.id.browser_forward) {
			WV.goForward();
		} else if (viewId == R.id.browser_refresh) {
			Log.d("lbb","refresh requestt");
			if (!justAddedWV) {

				if (WV.getProgress() != 100)
					WV.stopLoading();
				else
					WV.loadUrl(WV.getUrl());

				Log.d("lbb","refreshed");
			}
		} else if (viewId == R.id.browser_find_on_page) {
			SetupLayouts.setUpActionBar(SetupLayouts.ACTIONBAR_FIND, activity);
		} else if (viewId == R.id.browser_bookmark) {
			ImageButton BI = barHolder.findViewById(R.id.browser_bookmark);

			String url = WV.getUrl();
			if (url != null) {
				String bookmarkName = BookmarksActivity.bookmarksMgr.root.containsBookmarkDeep(WV.getUrl());

				if (bookmarkName != null) {
					BookmarksActivity.bookmarksMgr.root.removeBookmarkDeep(bookmarkName);
					BI.setImageResource(R.drawable.btn_omnibox_bookmark_normal);
				} else {
					Bookmark newBookmark = new Bookmark(url, WV.getTitle());

					try {
						Bitmap b = WV.getFavicon();
						if (b.getRowBytes() > 1) {
							new File(getApplicationInfo().dataDir + "/icons/").mkdirs();
							URL wvURL = new URL(url);
							String pathToFavicon = getApplicationInfo().dataDir + "/icons/" + wvURL.getHost();
							FileOutputStream out = new FileOutputStream(pathToFavicon);
							WV.getFavicon().compress(Bitmap.CompressFormat.PNG, 100, out);
							out.flush();
							out.close();
							newBookmark.setPathToFavicon(pathToFavicon);
						}
					} catch (Exception e) {
						e.printStackTrace();
					}

					BookmarksActivity.bookmarksMgr.root.addBookmark(newBookmark);
					BI.setImageResource(R.drawable.btn_omnibox_bookmark_selected_normal);
				}

			}
			BookmarksActivity.bookmarksMgr.saveBookmarksManager(MainActivity.this);
			CustomToolbar.colorizeToolbar(toolbar, Properties.appProp.primaryIntColor);
		} else if (viewId == R.id.browser_open_history) {
			Intent historyActivity = new Intent(MainActivity.this, HistoryActivity.class);
			startActivityForResult(historyActivity, ActivityIds.REQUEST_PICK_HISTORY);
		} else if (viewId == R.id.browser_open_downloads) {
			startActivity(new Intent(MainActivity.this, DownloadsActivity.class));
		} else if (viewId == R.id.browser_open_reading_list) {
			startActivity(new Intent(MainActivity.this, ReadingListActivity.class));
		} else if (viewId == R.id.browser_save_to_reading_list) {
			saveToReadingList();
		} else if (viewId == R.id.browser_open_bookmarks) {
			Intent i = new Intent(activity, BookmarksActivity.class);
			Tools.launchIntentForResult(i,v,activity,ActivityIds.REQUEST_PICK_BOOKMARK);
		} else if (viewId == R.id.browser_set_home) {
			MaterialAlertDialogBuilder adb = new MaterialAlertDialogBuilder(this);
			adb.setTitle(R.string.set_home);
			adb.setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
				@Override
				public void onClick(DialogInterface dialogInterface, int which) {
					if (dialog == null) return;
					String url = ((EditText) dialog.findViewById(R.id.homepage_url)).getText().toString();
					if (url == null || url.equals(""))
						prefs.edit().remove("setbrowserhome").apply();
					else
						prefs.edit().putString("setbrowserhome", Tools.fixURL(url)).apply();
				}
			});
			adb.setNegativeButton(android.R.string.cancel, null);
			adb.setView(getLayoutInflater().inflate(R.layout.homepage_enter, null));
			dialog = adb.create();
			dialog.show();

			if (!Properties.appProp.darkTheme)
				((ImageView) dialog.findViewById(R.id.reset_homepage)).setColorFilter(Color.BLACK, PorterDuff.Mode.MULTIPLY);
			else
				((ImageView) dialog.findViewById(R.id.reset_homepage)).setColorFilter(Color.WHITE, PorterDuff.Mode.MULTIPLY);
			String currentUrl = WV.getUrl();
			if (currentUrl != null && !currentUrl.equals(Properties.webpageProp.assetHomePage))
				((EditText) dialog.findViewById(R.id.homepage_url)).setText(currentUrl);
		} else if (viewId == R.id.reset_homepage) {
			if (dialog != null)
				((EditText) dialog.findViewById(R.id.homepage_url)).setText("");
        } else if (viewId == R.id.browser_toggle_adblock) {
			if (!PremiumManager.checkFeature(this, PremiumManager.Feature.AD_BLOCKING)) return;
			CustomWebView adWV = webLayout != null ? webLayout.findViewById(R.id.browser_page) : null;
			String adUrl = adWV != null ? adWV.getUrl() : null;
			if ((adUrl == null || adUrl.isEmpty() || adUrl.equals("about:blank")) && adWV != null) {
				adUrl = adWV.lastValidUrl;
			}
			String adHost = adUrl != null && !adUrl.startsWith("file://") && !adUrl.startsWith("about:")
				? Tools.extractHost(adUrl) : null;
			SiteSettingsManager adSiteMgr = adHost != null && !adHost.isEmpty()
				? new SiteSettingsManager(this) : null;
			boolean adSiteHasOverrides = adSiteMgr != null && adSiteMgr.hasOverrides(adHost);

			if (adSiteHasOverrides && adWV != null) {
				SiteSettingsManager.SiteSettings adSettings = adSiteMgr.getSettings(adHost);
				boolean currentEffective = adSettings.effectiveAdBlock();
				adSettings.adBlockOverride = !currentEffective
					? (Properties.adBlocking ? SiteSettingsManager.USE_GLOBAL : SiteSettingsManager.ENABLED)
					: (Properties.adBlocking ? SiteSettingsManager.DISABLED : SiteSettingsManager.USE_GLOBAL);
				adSettings.trackerBlockOverride = adSettings.adBlockOverride;
				adSiteMgr.saveSettings(adSettings);
				adWV.applySiteSettings(adSettings);
				updateSidebarOverrideVisibility();
				Tools.toastString(R.string.site_settings_updated, this);
			} else {
				boolean anyWasOn = Properties.adBlocking || Properties.trackerBlocking;
				boolean newState = !anyWasOn;
				globalPrefs.edit()
					.putBoolean("useadblocking", newState)
					.putBoolean("trackerblocking", newState)
					.apply();
				Properties.adBlocking = newState;
				Properties.trackerBlocking = newState;
				SetupLayouts.applyAdblockShieldState(newState);
				for (int I = 0; I < webWindows.size(); I++) webWindows.get(I).recomputeEffectiveSettings();
				Tools.toastString(R.string.site_settings_updated, this);
				if (newState && (Properties.adBlockHosts == null || Properties.trackerHosts == null)) {
  					SetupLayouts.applyAdblockShieldLoading();
  					DownloadHostsFileTask dlTask = new DownloadHostsFileTask(this, false);
  					dlTask.setDownloadFinishListener(() -> MainActivity.this.runOnUiThread(() -> {
  						SetupLayouts.applyAdblockShieldState(Properties.adBlocking || Properties.trackerBlocking);
  						for (int J = 0; J < webWindows.size(); J++) webWindows.get(J).reload();
  					}));
  					dlTask.execute();
  				} else {
  					for (int I = 0; I < webWindows.size(); I++) webWindows.get(I).reload();
  				}
			}
        } else if (viewId == R.id.browser_toggle_load_images) {
			CustomWebView liWV = webLayout != null ? webLayout.findViewById(R.id.browser_page) : null;
			String liUrl = liWV != null ? liWV.getUrl() : null;
			if ((liUrl == null || liUrl.isEmpty() || liUrl.equals("about:blank")) && liWV != null) {
				liUrl = liWV.lastValidUrl;
			}
			String liHost = liUrl != null && !liUrl.startsWith("file://") && !liUrl.startsWith("about:")
				? Tools.extractHost(liUrl) : null;
			SiteSettingsManager liSiteMgr = liHost != null && !liHost.isEmpty()
				? new SiteSettingsManager(this) : null;
			boolean liSiteHasOverrides = liSiteMgr != null && liSiteMgr.hasOverrides(liHost);

			if (liSiteHasOverrides && liWV != null) {
				SiteSettingsManager.SiteSettings liSettings = liSiteMgr.getSettings(liHost);
				boolean currentEffective = liSettings.effectiveLoadImages();
				liSettings.blockImages = currentEffective
					? (!Properties.webpageProp.enableimages ? SiteSettingsManager.USE_GLOBAL : SiteSettingsManager.ENABLED)
					: (!Properties.webpageProp.enableimages ? SiteSettingsManager.DISABLED : SiteSettingsManager.USE_GLOBAL);
				liSiteMgr.saveSettings(liSettings);
				liWV.applySiteSettings(liSettings);
				updateSidebarOverrideVisibility();
				Tools.toastString(R.string.site_settings_updated, this);
			} else {
				Properties.webpageProp.enableimages = !Properties.webpageProp.enableimages;
				globalPrefs.edit().putBoolean("enableimages", Properties.webpageProp.enableimages).apply();
				updateLoadImagesIndicator();
				for (CustomWebView wv : webWindows) {
					wv.recomputeEffectiveSettings();
				}
				Tools.toastString(R.string.site_settings_updated, this);
			}
		} else if (viewId == R.id.browser_site_settings) {
			if (!PremiumManager.checkFeature(this, PremiumManager.Feature.SITE_SETTINGS)) return;
			showSiteSettingsDialog();
		} else if (viewId == R.id.browser_user_agent) {
			if (!PremiumManager.checkFeature(this, PremiumManager.Feature.USER_AGENT_PRESET)) return;
			showUserAgentDialog();
		} else if (viewId == R.id.browser_error_console) {
			if (!PremiumManager.checkFeature(this, PremiumManager.Feature.CONSOLE)) return;
			showErrorConsole();
		} else if (viewId == R.id.browser_settings) {
			Intent settingsIntent = new Intent(activity, SettingsActivity.class);
			Tools.launchIntentForResult(settingsIntent,v,activity,ActivityIds.REQUEST_OPEN_SETTINGS);
		} else if (viewId == R.id.browser_search_engine) {
			showSearchEngineDialog();
		} else if (viewId == R.id.browser_color_theme) {
			showThemePickerFromSidebar();
		} else if (viewId == R.id.browser_toggle_dark_mode) {
			if (!PremiumManager.checkFeature(this, PremiumManager.Feature.DARK_WEBPAGE_MODE)) return;
			if (readerModeActive && readerModeOriginalUrl != null) {
				String rmHost = !readerModeOriginalUrl.startsWith("file://") && !readerModeOriginalUrl.startsWith("about:")
					? Tools.extractHost(readerModeOriginalUrl) : null;
				SiteSettingsManager rmSiteMgr = rmHost != null && !rmHost.isEmpty()
					? new SiteSettingsManager(this) : null;
				boolean rmSiteHasOverrides = rmSiteMgr != null && rmSiteMgr.hasOverrides(rmHost);
				CustomWebView rmWV = webLayout != null ? webLayout.findViewById(R.id.browser_page) : null;

				if (rmSiteHasOverrides && rmSiteMgr != null) {
					SiteSettingsManager.SiteSettings rmSettings = rmSiteMgr.getSettings(rmHost);
					boolean currentEffective = rmSettings.effectiveDarkMode();
					rmSettings.darkModeOverride = !currentEffective
						? (Properties.pageDarkMode ? SiteSettingsManager.USE_GLOBAL : SiteSettingsManager.ENABLED)
						: (Properties.pageDarkMode ? SiteSettingsManager.DISABLED : SiteSettingsManager.USE_GLOBAL);
					rmSiteMgr.saveSettings(rmSettings);
				} else {
					Properties.pageDarkMode = !Properties.pageDarkMode;
					globalPrefs.edit().putBoolean("page_dark_mode", Properties.pageDarkMode).apply();
					updateDarkModeIndicator();
					for (CustomWebView wv : webWindows) wv.recomputeEffectiveSettings();
				}
				if (readerModeTitle != null && readerModeHtml != null && rmWV != null) {
					SiteSettingsManager.SiteSettings rmSettings = rmSiteMgr != null ? rmSiteMgr.getSettings(rmHost) : null;
					boolean rmDark;
					if (rmSettings != null && rmSettings.isOverridden(rmSettings.darkModeOverride)) {
						rmDark = rmSettings.effectiveDarkMode();
					} else {
						rmDark = Properties.pageDarkMode;
					}
					rmWV.loadDataWithBaseURL(readerModeOriginalUrl, buildReaderHtml(readerModeTitle, readerModeHtml, rmDark), "text/html", "UTF-8", null);
				}
				return;
			}
			CustomWebView dmWV = webLayout != null ? webLayout.findViewById(R.id.browser_page) : null;
			String dmUrl = dmWV != null ? dmWV.getUrl() : null;
			if ((dmUrl == null || dmUrl.isEmpty() || dmUrl.equals("about:blank")) && dmWV != null) {
				dmUrl = dmWV.lastValidUrl;
			}
			String dmHost = dmUrl != null && !dmUrl.startsWith("file://") && !dmUrl.startsWith("about:")
				? Tools.extractHost(dmUrl) : null;
			SiteSettingsManager dmSiteMgr = dmHost != null && !dmHost.isEmpty()
				? new SiteSettingsManager(this) : null;
			boolean dmSiteHasOverrides = dmSiteMgr != null && dmSiteMgr.hasOverrides(dmHost);

			if (dmSiteHasOverrides && dmWV != null) {
				SiteSettingsManager.SiteSettings dmSettings = dmSiteMgr.getSettings(dmHost);
				boolean currentEffective = dmSettings.effectiveDarkMode();
				dmSettings.darkModeOverride = !currentEffective
					? (Properties.pageDarkMode ? SiteSettingsManager.USE_GLOBAL : SiteSettingsManager.ENABLED)
					: (Properties.pageDarkMode ? SiteSettingsManager.DISABLED : SiteSettingsManager.USE_GLOBAL);
				dmSiteMgr.saveSettings(dmSettings);
				dmWV.applySiteSettings(dmSettings);
				updateSidebarOverrideVisibility();
				Tools.toastString(R.string.site_settings_updated, this);
				dmWV.reload();
			} else {
				Properties.pageDarkMode = !Properties.pageDarkMode;
				globalPrefs.edit().putBoolean("page_dark_mode", Properties.pageDarkMode).apply();
				updateDarkModeIndicator();
				for (CustomWebView wv : webWindows) wv.recomputeEffectiveSettings();
				if (dmWV != null) dmWV.reload();
			}
		} else if (viewId == R.id.find_exit) {
			SetupLayouts.dismissFindBar(activity);
		} else if (viewId == R.id.browser_private_mode) {
			togglePrivateMode();
		} else if (viewId == R.id.browser_print) {
			printCurrentPage();
		} else if (viewId == R.id.browser_reader_mode) {
			CustomWebView rmWV = webLayout != null ? webLayout.findViewById(R.id.browser_page) : null;
			String rmUrl = rmWV != null ? rmWV.getUrl() : null;
			if ((rmUrl == null || rmUrl.isEmpty() || rmUrl.equals("about:blank")) && rmWV != null) {
				rmUrl = rmWV.lastValidUrl;
			}
			String rmHost = rmUrl != null && !rmUrl.startsWith("file://") && !rmUrl.startsWith("about:")
				? Tools.extractHost(rmUrl) : null;
			SiteSettingsManager rmSiteMgr = rmHost != null && !rmHost.isEmpty()
				? new SiteSettingsManager(this) : null;
			boolean rmSiteHasOverrides = rmSiteMgr != null && rmSiteMgr.hasOverrides(rmHost);

			if (rmSiteHasOverrides && rmWV != null) {
				SiteSettingsManager.SiteSettings rmSettings = rmSiteMgr.getSettings(rmHost);
				boolean currentEffective = rmSettings.effectiveReaderMode();
				if (currentEffective) {
					rmSettings.readerMode = SiteSettingsManager.DISABLED;
				} else {
					rmSettings.readerMode = SiteSettingsManager.ENABLED;
				}
				rmSiteMgr.saveSettings(rmSettings);
				applyReaderModeChange(rmWV, !currentEffective);
				updateSidebarOverrideVisibility();
				Tools.toastString(R.string.site_settings_updated, this);
			} else if (readerModeActive) {
				activateReaderMode();
			} else {
				activateReaderMode();
			}
		} else if (viewId == R.id.browser_exit) {
			doExiting();
		}



	}




	/**
	 * Set up listeners for searching current webpage
	 */
	public void setUpFindBarListeners() {
		final CustomWebView WV = webLayout.findViewById(R.id.browser_page);

		// Setup Button Listeners
		actionBar.getCustomView().findViewById(R.id.find_back).setOnClickListener(new OnClickListener() {

			@Override
			public void onClick(View v) {
				WV.findNext(false);
			}
		});

		actionBar.getCustomView().findViewById(R.id.find_forward).setOnClickListener(new OnClickListener() {

			@Override
			public void onClick(View v) {
				WV.findNext(true);
			}
		});

		((EditText) actionBar.getCustomView().findViewById(R.id.find_searchbar)).addTextChangedListener(new TextWatcher() {

			@SuppressWarnings("deprecation")
			@Override
			public void onTextChanged(CharSequence s, int start, int before, int count) {
				WV.findAll(s.toString());
			}

			@Override
			public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

			@Override
			public void afterTextChanged(Editable s) { }
		});

		actionBar.getCustomView().findViewById(R.id.find_searchbar).setOnClickListener(new OnClickListener() {

			@Override
			public void onClick(View v) {
				drawerLayout.closeDrawers();
			}
		});
	}


	/**
	 * simply finish activity or clear browser traces and finish (if enabled in settings)
	 */
	private void exitBrowser(){
		if (Properties.webpageProp.clearonexit)
			clearTraces();
		else if (Properties.webpageProp.closetabsonexit)
			closeAllTabs();

		finish();
	}

	public void closeAllTabs() {
		ViewGroup holder = webLayout != null ? (ViewGroup) webLayout.findViewById(R.id.webviewholder) : null;
		if (holder != null) holder.removeAllViews();
		for (Vector<CustomWebView> list : new Vector[]{normalWebWindows, privateWebWindows}) {
			for (CustomWebView wv : list) {
				try { unregisterForContextMenu(wv); wv.destroy(); } catch (Exception ignored) {}
			}
			list.clear();
		}
		webWindows = normalWebWindows;
		refreshTabs();
		notifyTabsChanged();
		displayNoTabsView();
	}


	/**
	 * should be called before finishing activity. Displays an exit confirmation (if enabled in settings)
	 */
	private void doExiting() {
		if (Properties.webpageProp.exitconfirmation){
			exitBrowserWithConfirmation();
		} else {
			exitBrowser();
		}
	}

	/**
	 * Called when the upgrade dialog is dismissed.
	 * (No-op for now, reserved for future analytics)
	 */
	public void supportDismissed() {
	}

	/**
	 * displays an exit confirmation before calling exitBrowser
	 */
	private void exitBrowserWithConfirmation() {
		MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(activity);
		builder.setMessage(R.string.confirm_exit_text)
		       .setPositiveButton(android.R.string.yes, new DialogInterface.OnClickListener() {
		           public void onClick(DialogInterface dialog, int id) {
		        	   exitBrowser();
		           }
		       })
		       .setNegativeButton(android.R.string.no, new DialogInterface.OnClickListener() {
		           public void onClick(DialogInterface dialog, int id) {
		           }
		       });
		Dialog d = builder.create();
		d.show();
	}


	/**
	 * Closes tab defined by View
	 * @param v view clicked. Must have a tag with the tab position
	 */
	public void closeTab(View v) {
		int pos = (Integer) v.getTag();
		if (webLayout == null || browserBar == null || pos < 0 || pos >= webWindows.size()) return;
		ProgressBar PB = webLayout.findViewById(R.id.webpgbar);
		ImageButton BookmarkButton = browserBar.findViewById(R.id.browser_bookmark);
		ImageButton refreshButton = browserBar.findViewById(R.id.browser_refresh);
		CustomWebView closingWv = webWindows.get(pos);
		if (closingWv == null) return;
		closingWv.loadUrl("about:blank");
		closingWv.client.dismissSSLSnack();
		unregisterForContextMenu(closingWv);
		closingWv.destroy();

		View searchBar = browserBar.findViewById(R.id.browser_searchbar);
		if (searchBar != null) searchBar.clearFocus();

		Log.d("lucid", "closing child count" + pos + "," + getTabNumber() );
		if (pos == getTabNumber()) {
			if (pos <= (webWindows.size() - 1)) {
				if (webLayout.findViewById(R.id.browser_page) == webWindows.get(pos)) {
					if (webWindows.size() - 1 > 0) {
						int newTab = 0;
						if (pos == 0)
							newTab = 1;
						if (pos > 0)
							newTab = pos - 1;

						((ViewGroup) webLayout.findViewById(R.id.webviewholder)).removeAllViews();
						((ViewGroup) webLayout.findViewById(R.id.webviewholder)).addView(webWindows.get(newTab));

						if (browserBar.findViewById(R.id.browser_searchbar) != null && webWindows.get(newTab).getUrl() != null) {
							webWindows.get(newTab).setUrlBarText(webWindows.get(newTab).getUrl());
						}

						if (webWindows.get(newTab).getProgress() < 100) {
							PB.setVisibility(View.VISIBLE);
							if (refreshButton != null)
								refreshButton.setImageResource(R.drawable.btn_toolbar_stop_loading_normal);
						} else {
							PB.setVisibility(View.INVISIBLE);
							if (refreshButton != null)
								refreshButton.setImageResource(R.drawable.btn_toolbar_reload_normal);
						}

						// Find out if already a bookmark
						String bookmarkName = null;
						if (webWindows.get(newTab) != null && webWindows.get(newTab).getUrl() != null) {
							bookmarkName = BookmarksActivity.bookmarksMgr.root.containsBookmarkDeep(webWindows.get(newTab).getUrl());
						}

						if (bookmarkName != null) {
							BookmarkButton.setImageResource(R.drawable.btn_omnibox_bookmark_selected_normal);
						} else {
							BookmarkButton.setImageResource(R.drawable.btn_omnibox_bookmark_normal);
						}
					} else {
                        displayNoTabsView();
						PB.setVisibility(View.INVISIBLE);
						BookmarkButton.setImageResource(R.drawable.btn_omnibox_bookmark_normal);
						if (refreshButton != null)
							refreshButton.setImageResource(R.drawable.btn_toolbar_reload_normal);
					}
				}
			}
		}
		webWindows.set(pos, null);
		webWindows.remove(pos);
		removeTabThumbnail(closingWv);
		notifyTabsChanged();
		refreshTabs();
	}

    /**
     * remove any visible webview and place a web icon in its place to show no tabs are open
     */
    public void displayNoTabsView() {
		findViewById(R.id.swipe_refresh).setEnabled(false);
        ((ViewGroup) webLayout.findViewById(R.id.webviewholder)).removeAllViews();
        if (browserBar.findViewById(R.id.browser_searchbar) != null)
            ((TextView) browserBar.findViewById(R.id.browser_searchbar)).setText("");

		LinearLayoutCompat noTabsLayout = (LinearLayoutCompat) getLayoutInflater().inflate(R.layout.no_tabs_layout, null);

		if (BookmarksActivity.bookmarksMgr!=null){
			if (BookmarksActivity.bookmarksMgr.root!=null){
				ArrayList<Bookmark> bookmarks = BookmarksActivity.bookmarksMgr.root.getAllBookMarks();
				OnClickListener cl = new OnClickListener() {
					@Override
					public void onClick(View view) {
						loadURL(view.getTag().toString());
					}
				};

				for (Bookmark b: bookmarks) {
					Chip c = new Chip(this);
					c.setChipIconVisible(true);
					c.setTag(b.getUrl());
					c.setText(b.getDisplayName());
					Bitmap bit = b.getIconBitmap();
					c.setOnClickListener(cl);
					if (bit == null)
						c.setChipIcon(getResources().getDrawable(R.drawable.ic_browser));
					else
						c.setChipIcon(new BitmapDrawable(b.getIconBitmap()));
					((ChipGroup) noTabsLayout.findViewById(R.id.bookmarks_chip_group)).addView(c);
				}
			}
		}

        ((ViewGroup) webLayout.findViewById(R.id.webviewholder)).addView(noTabsLayout);
    }

    /**
     * adds a new WebView and displays it in webLayout
     */
    public void openNewTab(){
        activity.webWindows.add(new CustomWebView(activity, null));
        if (activity.webLayout!=null)
            if (activity.webLayout.findViewById(R.id.webviewholder) !=null){
                ((ViewGroup) activity.webLayout.findViewById(R.id.webviewholder)).removeAllViews();
                ((ViewGroup) activity.webLayout.findViewById(R.id.webviewholder)).addView(activity.webWindows.get(activity.webWindows.size()-1));
            }

		int newIndex = webWindows.size()-1;
		addTabChip(newIndex);
		switchToTab(newIndex);
    }



    /**
	 * When an app chooses to open a link with this browser (and the browser is already open), onNewIntent is called
	 * @param intent provided by different app/activity
	 */
	@Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        Log.d("LB", "onNewIntent");
        if ((intent.getFlags() & Intent.FLAG_ACTIVITY_BROUGHT_TO_FRONT) !=
                Intent.FLAG_ACTIVITY_BROUGHT_TO_FRONT) {
        	drawerLayout.closeDrawers();
        }

        if (intent.getAction()!=null && (intent.getAction().equals(Intent.ACTION_WEB_SEARCH) ||intent.getAction().equals(Intent.ACTION_VIEW))){
        		if (intent.getDataString()!=null){
        			int tabNumber = intent.getIntExtra("tabNumber", -1); //used if intent is coming from Lucid Browser

        			if (tabNumber!=-1 && tabNumber < webWindows.size()){
        				webWindows.get(tabNumber).loadUrl(intent.getDataString());
        			}else
        				tabNumber=-1;

        			if (tabNumber==-1){
	    	    		openURLInNewTab(intent.getDataString());
        			}

        		}
        }
	}

	/**
	 * @param url to open in new tab
	 */
	public void openURLInNewTab(String url) {
		if (url != null && webWindows != null && webLayout != null) {
			webWindows.add(new CustomWebView(activity, url));
			((ViewGroup) webLayout.findViewById(R.id.webviewholder)).removeAllViews();
			((ViewGroup) webLayout.findViewById(R.id.webviewholder)).addView(webWindows.get(webWindows.size() - 1));
			if (barHolder.findViewById(R.id.browser_searchbar) != null)
				((EditText) barHolder.findViewById(R.id.browser_searchbar)).setText(url);
			notifyTabsChanged();
		}
	}

	/**
	 * Hides Fullscreen video if it is playing in fullscreen
	 */
	public void closeVideoViewIfOpen(){
		try{
			CustomWebView WV = getFocussedWebView();
			if (WV!=null)
				if (WV.isVideoPlaying())
					WV.getChromeClient().onHideCustomView();
		}catch(Exception e){
			e.printStackTrace();
		}
	}


	/**
	 * @return true if a video is playing in fullscreen
	 */
	public boolean isVideoViewOpen(){
		try {
			CustomWebView WV = getFocussedWebView();
			if (WV != null) {
				return WV.getChromeClient().isVideoFullscreen();
			}
		} catch (Exception e) {
			e.printStackTrace();
		}
		return false;
	}


	/**
	 * @return Webview that is curently being displayed
	 */
	public CustomWebView getFocussedWebView(){
		if (drawerLayout!=null){
			return drawerLayout.findViewById(R.id.web_holder).findViewById(R.id.browser_page);
		}
		return null;
	}

	private void setupContextDialogDismissListener(Dialog dialog, final View webView) {
		dialog.setOnDismissListener(d -> {
			if (!(webView instanceof WebView)) return;
			// Restore WebView focus without clearing it first — clearFocus() was causing
			// Chromium to drop click handling on the second dismiss cycle.
			((WebView) webView).requestFocus();
		});
	}

	private void saveToReadingList() {
		CustomWebView WV = getFocussedWebView();
		String url = WV.getUrl();
		String title = WV.getTitle();
		if (url == null || url.equals("about:blank")) return;
		final String fUrl = url;
		final String fTitle = (title != null && !title.isEmpty()) ? title : url;
		new Thread(() -> {
			database.AppDatabase db = database.AppDatabase.getDb(MainActivity.this);
			database.ReadingListItem existing = db.readingListItemDao().getAll().stream()
				.filter(item -> item.url != null && item.url.equals(fUrl)).findFirst().orElse(null);
			if (existing != null) {
				runOnUiThread(() -> Tools.toastString(R.string.reading_list_already_saved, MainActivity.this));
				return;
			}
			database.ReadingListItem item = new database.ReadingListItem();
			item.url = fUrl;
			item.title = fTitle;
			item.savedTime = String.valueOf(System.currentTimeMillis());
			db.readingListItemDao().insertAll(item);
			runOnUiThread(() -> Tools.toastString(R.string.reading_list_saved, MainActivity.this));
		}).start();
	}

	private void togglePrivateMode() {
		isPrivateMode = !isPrivateMode;
		final boolean targetMode = isPrivateMode;

		// FLAG_SECURE and cookies can be applied immediately — no adapter interaction
		if (isPrivateMode) {
			getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
			CookieManager.getInstance().setAcceptCookie(false);
		} else {
			getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
			if (privacyCoverView != null) privacyCoverView.setVisibility(View.GONE);
			CookieManager.getInstance().setAcceptCookie(Properties.webpageProp.enablecookies);
			CookieManager.getInstance().flush();
		}

		// Detach current WebView immediately (safe — no adapter count change)
		final ViewGroup holder = webLayout.findViewById(R.id.webviewholder);
		holder.removeAllViews();

		// Defer the webWindows swap + adapter notifications to the next frame.
		// Changing webWindows synchronously alters getCount() mid-draw, causing
		// HeaderViewListAdapter to map items to wrong footer indices → crash.
		browserListView.post(() -> {
			webWindows = targetMode ? privateWebWindows : normalWebWindows;

			if (webWindows.isEmpty()) {
				openNewTab();
			} else {
				int last = webWindows.size() - 1;
				holder.addView(webWindows.get(last));
				CustomWebView wv = webLayout.findViewById(R.id.browser_page);
				if (wv != null) wv.setUrlBarText(wv.getUrl());
			}

			notifyTabsChanged();
			updatePrivateModeIndicator();
			SetupLayouts.updateUAModeLabel(this);
			SetupLayouts.updateSuggestionsAdapter(this);
		});
	}

	private void setupPrivacyCover() {
		int dp = (int) getResources().getDisplayMetrics().density;

		FrameLayout cover = new FrameLayout(this);
		cover.setBackgroundColor(Color.BLACK);
		cover.setVisibility(View.GONE);

		LinearLayout inner = new LinearLayout(this);
		inner.setOrientation(LinearLayout.VERTICAL);
		inner.setGravity(android.view.Gravity.CENTER);

		ImageView icon = new ImageView(this);
		icon.setImageResource(R.drawable.ic_sidebar_private);
		int iconSize = 56 * dp;
		LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(iconSize, iconSize);
		icon.setLayoutParams(iconLp);
		icon.setColorFilter(Color.WHITE, android.graphics.PorterDuff.Mode.SRC_IN);

		TextView label = new TextView(this);
		label.setText(R.string.private_mode);
		label.setTextColor(Color.WHITE);
		label.setTextSize(18f);
		label.setPadding(0, 16 * dp, 0, 8 * dp);

		TextView hint = new TextView(this);
		hint.setText(R.string.splash_tap_to_continue);
		hint.setTextColor(0xAAFFFFFF);
		hint.setTextSize(13f);

		inner.addView(icon);
		inner.addView(label);
		inner.addView(hint);

		cover.addView(inner, new FrameLayout.LayoutParams(
			FrameLayout.LayoutParams.MATCH_PARENT,
			FrameLayout.LayoutParams.WRAP_CONTENT,
			android.view.Gravity.CENTER
		));

		cover.setOnClickListener(v -> cover.setVisibility(View.GONE));

		mainLayout.addView(cover, new FrameLayout.LayoutParams(
			FrameLayout.LayoutParams.MATCH_PARENT,
			FrameLayout.LayoutParams.MATCH_PARENT
		));

		privacyCoverView = cover;
	}

	private void updatePrivateModeIndicator() {
		ImageView dot = findViewById(R.id.status_private_mode_icon);
		if (dot != null)
			dot.setImageResource(isPrivateMode ? R.drawable.circle_green : R.drawable.circle_gray);
	}

	private void addToHomeScreen() {
		CustomWebView wv = webLayout != null ? (CustomWebView) webLayout.findViewById(R.id.browser_page) : null;
		if (wv == null) return;
		final String url = wv.getUrl();
		if (url == null || url.startsWith("file:///android_asset/")) return;
		final String title = (wv.getTitle() != null && !wv.getTitle().isEmpty()) ? wv.getTitle() : url;
		final android.graphics.Bitmap favicon = wv.getFavicon();

		// Check whether the page declares a web app manifest
		wv.evaluateJavascript(
			"(function(){var l=document.querySelector('link[rel=\"manifest\"]');return l?l.href:'';})()",
			rawResult -> {
				String manifestUrl = rawResult != null ? rawResult.replace("\"", "") : "";
				if (!manifestUrl.isEmpty() && !manifestUrl.equals("null")) {
					showInstallOrAddDialog(url, title, favicon, manifestUrl);
				} else {
					createPinShortcut(url, title, favicon);
				}
			});
	}

	private void showInstallOrAddDialog(String url, String pageTitle, android.graphics.Bitmap favicon, String manifestUrl) {
		new MaterialAlertDialogBuilder(this)
			.setTitle(R.string.add_to_home_screen)
			.setMessage(R.string.pwa_install_message)
			.setPositiveButton(R.string.pwa_install_button, (d, w) ->
				fetchManifestAndInstall(url, pageTitle, favicon, manifestUrl))
			.setNeutralButton(R.string.pwa_add_shortcut, (d, w) ->
				createPinShortcut(url, pageTitle, favicon))
			.setNegativeButton(android.R.string.cancel, null)
			.show();
	}

	private void fetchManifestAndInstall(String url, String fallbackTitle, android.graphics.Bitmap favicon, String manifestUrl) {
		new Thread(() -> {
			String appName = fallbackTitle;
			android.graphics.Bitmap iconBitmap = favicon;
			try {
				java.net.HttpURLConnection conn =
					(java.net.HttpURLConnection) new java.net.URL(manifestUrl).openConnection();
				conn.setConnectTimeout(5000);
				conn.setReadTimeout(5000);
				java.io.BufferedReader reader = new java.io.BufferedReader(
					new java.io.InputStreamReader(conn.getInputStream()));
				StringBuilder sb = new StringBuilder();
				String line;
				while ((line = reader.readLine()) != null) sb.append(line);
				reader.close();
				org.json.JSONObject json = new org.json.JSONObject(sb.toString());
				String name = json.optString("short_name", json.optString("name", ""));
				if (!name.isEmpty()) appName = name;

				// Pick the largest icon from the manifest icons array
				org.json.JSONArray icons = json.optJSONArray("icons");
				if (icons != null) {
					String bestIconUrl = null;
					int bestSize = 0;
					for (int i = 0; i < icons.length(); i++) {
						org.json.JSONObject iconObj = icons.getJSONObject(i);
						String src = iconObj.optString("src", "");
						if (src.isEmpty()) continue;
						String sizes = iconObj.optString("sizes", "");
						int size = 0;
						if (sizes.equals("any")) {
							size = 512;
						} else if (sizes.contains("x")) {
							try { size = Integer.parseInt(sizes.split("x")[0].trim()); } catch (Exception ignored2) {}
						}
						if (size > bestSize) { bestSize = size; bestIconUrl = src; }
					}
					if (bestIconUrl != null) {
						if (!bestIconUrl.startsWith("http")) {
							bestIconUrl = new java.net.URL(new java.net.URL(manifestUrl), bestIconUrl).toString();
						}
						java.net.HttpURLConnection iconConn =
							(java.net.HttpURLConnection) new java.net.URL(bestIconUrl).openConnection();
						iconConn.setConnectTimeout(5000);
						iconConn.setReadTimeout(5000);
						android.graphics.Bitmap fetched =
							android.graphics.BitmapFactory.decodeStream(iconConn.getInputStream());
						if (fetched != null) iconBitmap = fetched;
					}
				}
			} catch (Exception ignored) {}
			final String label = appName;
			final android.graphics.Bitmap icon = iconBitmap;
			runOnUiThread(() -> createPinShortcut(url, label, icon, true));
		}).start();
	}

	private void createPinShortcut(String url, String label, android.graphics.Bitmap favicon) {
		createPinShortcut(url, label, favicon, false);
	}

	private void createPinShortcut(String url, String label, android.graphics.Bitmap favicon, boolean standalone) {
		Intent launchIntent = new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url));
		launchIntent.setClass(this, standalone ? PwaActivity.class : MainActivity.class);
		launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

		// Build icon bitmap once — reused by both paths
		android.graphics.Bitmap iconBitmap = null;
		if (favicon != null && !favicon.isRecycled()) {
			int size = (int) (72 * getResources().getDisplayMetrics().density);
			iconBitmap = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888);
			android.graphics.Canvas canvas = new android.graphics.Canvas(iconBitmap);
			canvas.drawColor(android.graphics.Color.WHITE);
			int pad = size / 6;
			android.graphics.Rect dst = new android.graphics.Rect(pad, pad, size - pad, size - pad);
			canvas.drawBitmap(favicon, null, dst, null);
		}

		String shortLabel = label.length() > 25 ? label.substring(0, 25) : label;

		boolean pinned = false;
		if (androidx.core.content.pm.ShortcutManagerCompat.isRequestPinShortcutSupported(this)) {
			androidx.core.graphics.drawable.IconCompat icon = iconBitmap != null
				? androidx.core.graphics.drawable.IconCompat.createWithBitmap(iconBitmap)
				: androidx.core.graphics.drawable.IconCompat.createWithResource(this, R.drawable.ic_launcher);
			androidx.core.content.pm.ShortcutInfoCompat shortcut =
				new androidx.core.content.pm.ShortcutInfoCompat.Builder(this, url)
					.setShortLabel(shortLabel)
					.setLongLabel(label)
					.setIcon(icon)
					.setIntent(launchIntent)
					.build();
			pinned = androidx.core.content.pm.ShortcutManagerCompat.requestPinShortcut(this, shortcut, null);
		}

		if (!pinned) {
			// Fallback: legacy broadcast that works on virtually all launchers
			installShortcutLegacy(label, iconBitmap, launchIntent);
		}
	}

	@SuppressWarnings("deprecation")
	private void installShortcutLegacy(String label, android.graphics.Bitmap iconBitmap, Intent launchIntent) {
		Intent addIntent = new Intent("com.android.launcher.action.INSTALL_SHORTCUT");
		addIntent.putExtra(Intent.EXTRA_SHORTCUT_INTENT, launchIntent);
		addIntent.putExtra(Intent.EXTRA_SHORTCUT_NAME, label);
		addIntent.putExtra("duplicate", false);
		if (iconBitmap != null) {
			addIntent.putExtra(Intent.EXTRA_SHORTCUT_ICON, iconBitmap);
		} else {
			addIntent.putExtra(Intent.EXTRA_SHORTCUT_ICON_RESOURCE,
				Intent.ShortcutIconResource.fromContext(this, R.drawable.ic_launcher));
		}
		sendBroadcast(addIntent);
		android.widget.Toast.makeText(this, R.string.shortcut_added_toast, android.widget.Toast.LENGTH_SHORT).show();
	}

	private void printCurrentPage() {
		CustomWebView wv = webLayout.findViewById(R.id.browser_page);
		if (wv == null) return;
		PrintManager pm = (PrintManager) getSystemService(PRINT_SERVICE);
		if (pm == null) return;
		String jobName = wv.getTitle() != null ? wv.getTitle() : getString(R.string.print_job_default_name);
		pm.print(jobName, wv.createPrintDocumentAdapter(jobName), new PrintAttributes.Builder().build());
	}

	public void activateReaderMode() {
		activateReaderMode(false, false);
	}

	void activateReaderMode(boolean strict) {
		activateReaderMode(strict, false);
	}

	void activateReaderMode(boolean strict, boolean silent) {
		CustomWebView wv = webLayout.findViewById(R.id.browser_page);
		if (wv == null) return;

		if (readerModeOriginalUrl != null) {
			String url = readerModeOriginalUrl;
			readerModeOriginalUrl = null;
			readerModeTitle = null;
			readerModeHtml = null;
			readerModeActive = false;
			updateReaderModeIndicator();
			wv.loadUrl(url);
			return;
		}

		String originalUrl = wv.getUrl();
		if (originalUrl == null || originalUrl.equals("about:blank")) originalUrl = wv.lastValidUrl;
		if (originalUrl == null) return;
		final String finalUrl = originalUrl;
		readerModeOriginalUrl = finalUrl;

		String js = strict ? READER_EXTRACT_JS : READER_EXTRACT_JS_MANUAL;
		wv.evaluateJavascript(js, value -> runOnUiThread(() -> {
			if (value == null || value.equals("null")) {
				readerModeOriginalUrl = null;
				if (!strict && !silent) Tools.toastString(R.string.reader_mode_no_content, MainActivity.this);
				return;
			}
			try {
				org.json.JSONObject obj = new org.json.JSONObject(value);
				String title = obj.optString("title", "");
				String html  = obj.optString("html", "");
				readerModeTitle = title;
				readerModeHtml = html;
				boolean dark = wv.currentHostHasOverrides
					? new SiteSettingsManager(MainActivity.this).getSettings(Tools.extractHost(finalUrl)).effectiveDarkMode()
					: Properties.pageDarkMode;
				readerModeContentLoading = true;
				wv.loadDataWithBaseURL(finalUrl, buildReaderHtml(title, html, dark), "text/html", "UTF-8", null);
				readerModeActive = true;
				updateReaderModeIndicator();
			} catch (Exception e) {
				readerModeOriginalUrl = null;
			}
		}));
	}

	public void applyReaderModeChange(CustomWebView wv, boolean wantReader) {
		if (wantReader && !readerModeActive) {
			activateReaderMode(false);
		} else if (!wantReader && readerModeActive) {
			activateReaderMode(false);
		} else if (!readerModeActive) {
			// No reader mode state change — reload so other settings (dark mode, images, JS) take effect
			String reloadUrl = wv.getUrl();
			if (reloadUrl == null || reloadUrl.isEmpty() || reloadUrl.equals("about:blank")) {
				reloadUrl = wv.lastValidUrl;
			}
			if (reloadUrl != null && !reloadUrl.startsWith("file://") && !reloadUrl.startsWith("about:")) {
				wv.loadUrl(reloadUrl);
			}
		}
		// If wantReader && readerModeActive: settings already applied to WebView, no reload needed
	}

	private String buildReaderHtml(String title, String html, boolean dark) {
		String t = title.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
		String bg = dark ? "#1c1c1e" : "#fafafa";
		String text = dark ? "#e5e5ea" : "#222";
		String link = dark ? "#64b5f6" : "#1565c0";
		String border = dark ? "#3a3a3c" : "#ddd";
		String subtle = dark ? "#8e8e93" : "#666";
		String codeBg = dark ? "#2c2c2e" : "#f0f0f0";
		return "<!DOCTYPE html><html><head>" +
			"<meta charset='utf-8'>" +
			"<meta name='viewport' content='width=device-width,initial-scale=1,user-scalable=yes,minimum-scale=0.25,maximum-scale=10'>" +
			"<style>" +
			":root{--bg:" + bg + ";--text:" + text + ";--link:" + link + ";--border:" + border + ";--subtle:" + subtle + ";--code-bg:" + codeBg + "}" +
			"body{font-family:Georgia,'Times New Roman',serif;max-width:700px;margin:0 auto;" +
			"padding:0 20px 80px;line-height:1.8;font-size:18px;color:var(--text);background:var(--bg)}" +
			".reader-bar{position:sticky;top:0;background:var(--bg);border-bottom:1px solid var(--border);" +
			"padding:8px 0;margin-bottom:16px;display:flex;align-items:center;gap:8px}" +
			".reader-exit{font-size:12px;color:var(--link);text-decoration:none;padding:3px 8px;" +
			"border:1px solid var(--link);border-radius:4px;white-space:nowrap;flex-shrink:0}" +
			".reader-site{font-size:11px;color:var(--subtle);overflow:hidden;text-overflow:ellipsis;white-space:nowrap}" +
			"h1.reader-title{font-size:1.7em;line-height:1.3;margin:0 0 1em;" +
			"border-bottom:1px solid var(--border);padding-bottom:0.5em;color:var(--text)}" +
			"h1,h2,h3,h4,h5,h6{line-height:1.3;color:var(--text)}" +
			"img{max-width:100%;height:auto!important;display:block!important;margin:1em auto;" +
			"float:none!important;position:relative!important;clear:both!important}" +
			"img.reader-natural{margin:1em auto}" +
			"img.reader-small{display:inline!important;width:auto!important;maxWidth:none!important;margin:0 0.2em 0 0!important;vertical-align:text-bottom!important;float:none!important;position:relative!important}" +
			"svg{max-width:100%;height:auto}" +
			"a{color:var(--link)}" +
			"p{margin:0 0 1em}" +
			"blockquote{border-left:3px solid var(--border);margin:1em 0;padding:0 1em;color:var(--subtle)}" +
			"pre,code{font-family:monospace;background:var(--code-bg);padding:2px 5px;border-radius:3px;font-size:0.9em}" +
			"pre{padding:12px;overflow-x:auto;white-space:pre-wrap}" +
			"table{border-collapse:collapse;width:100%}td,th{border:1px solid var(--border);padding:6px}" +
			"</style><script>" +
			"var imgs=document.querySelectorAll('img');for(var i=0;i<imgs.length;i++){var img=imgs[i];img.removeAttribute('width');img.removeAttribute('height');var n=img.naturalWidth;if(n&&n<100){img.classList.add('reader-small');img.style.width=n+'px'}else if(n&&n<700){img.style.setProperty('maxWidth',n+'px','important');img.classList.add('reader-natural')}}" +
			"var svgs=document.querySelectorAll('svg');for(var i=0;i<svgs.length;i++){var svg=svgs[i];var w=svg.getAttribute('width');var h=svg.getAttribute('height');if(w&&parseInt(w)<100){svg.removeAttribute('width');svg.removeAttribute('height');svg.style.setProperty('maxWidth',w.replace(/px$/,'')+'px','important');svg.style.width='auto';svg.style.height='auto'}}" +
			"</script>" +
			"</head><body>" +
			"<div class='reader-bar'>" +
			"<a href='javascript:_CustomWebView.exitReaderMode()' class='reader-exit'>&#8592; Exit</a>" +
			"<span class='reader-site'>" + t + "</span>" +
			"</div>" +
			"<h1 class='reader-title'>" + t + "</h1>" +
			html +
			"</body></html>";
	}

	@Override
	public void onWindowFocusChanged(boolean hasFocus) {
		super.onWindowFocusChanged(hasFocus);
		if (hasFocus) {
			CustomWebView wv = getFocussedWebView();
			if (wv != null) wv.requestFocus();
		}
	}

	/**
	 * Shows the long-press context bottom sheet for a WebView.
	 * Called from CustomWebView's OnLongClickListener so performLongClick() returns true,
	 * telling Chromium the gesture was handled and cleanly terminating the touch sequence.
	 */
	@SuppressLint({"InflateParams", "HandlerLeak"})
	public void showWebViewLongPressDialog(View v) {
		Handler mHandler = new Handler() {
			@Override
			public void handleMessage(Message msg) {
				final String url = (String) msg.getData().get("url");
				if (url != null) {
					runOnUiThread(() -> {
						LinearLayout inflateView = ((LinearLayout) MainActivity.inflater.inflate(R.layout.bottom_sheet_context_menu, null));
						inflateView.findViewById(R.id.saveimage).setVisibility(View.GONE);
						inflateView.setTag(url);
						BottomSheetDialog bsd = new BottomSheetDialog(activity, R.style.ContextMenuBottomSheetDialog);
						bsd.setContentView(inflateView);
						bsd.getBehavior().setSkipCollapsed(true);
						setupContextDialogDismissListener(bsd, v);
						MainActivity.dialog = bsd;
						bsd.show();
					});
				}
			}
		};

		if (!(v instanceof WebView)) return;
		WebView.HitTestResult result = ((WebView) v).getHitTestResult();
		if (result == null || result.getExtra() == null || result.getExtra().startsWith("file:")) return;
		int type = result.getType();

		if (type == WebView.HitTestResult.SRC_ANCHOR_TYPE || result.getExtra().startsWith("data:")) {
			LinearLayout inflateView = ((LinearLayout) MainActivity.inflater.inflate(R.layout.bottom_sheet_context_menu, null));
			if (type != WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE || result.getExtra().startsWith("data:")) {
				inflateView.findViewById(R.id.saveimage).setVisibility(View.GONE);
			}
			if (type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE) {
				Message msg = mHandler.obtainMessage();
				webWindows.get(getTabNumber()).requestFocusNodeHref(msg);
			} else {
				inflateView.setTag(result.getExtra());
				BottomSheetDialog bsd = new BottomSheetDialog(activity, R.style.ContextMenuBottomSheetDialog);
				bsd.setContentView(inflateView);
				bsd.getBehavior().setSkipCollapsed(true);
				setupContextDialogDismissListener(bsd, v);
				MainActivity.dialog = bsd;
				bsd.show();
			}
		} else if (type == WebView.HitTestResult.IMAGE_TYPE || type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE) {
			LinearLayout inflateView = ((LinearLayout) MainActivity.inflater.inflate(R.layout.bottom_sheet_context_menu, null));
			if (type == WebView.HitTestResult.IMAGE_TYPE) {
				inflateView.findViewById(R.id.copyurl).setVisibility(View.GONE);
			}
			inflateView.setTag(result.getExtra());
			BottomSheetDialog bsd = new BottomSheetDialog(activity, R.style.ContextMenuBottomSheetDialog);
			bsd.setContentView(inflateView);
			bsd.getBehavior().setSkipCollapsed(true);
			setupContextDialogDismissListener(bsd, v);
			MainActivity.dialog = bsd;
			bsd.show();
		}
	}

	/**
	 * When Webview needs to make a menu (whwn you long press on an item) onCreateContextMenu is called
	 * @param menu provided
	 * @param v view showing menu
	 * @param menuInfo provided
	 */
	@SuppressLint({"InflateParams", "HandlerLeak"})
	public void onCreateContextMenu(ContextMenu menu, View v, ContextMenuInfo menuInfo) {
		Handler mHandler = new Handler() {

	    @Override
	        public void handleMessage(Message msg) {
	            // Get link-URL.
	            final String url = (String) msg.getData().get("url");

	            // Do something with it.
	            if (url != null){
	            	runOnUiThread(new Runnable() {

						@Override
						public void run() {
							LinearLayout inflateView = ((LinearLayout) MainActivity.inflater.inflate(R.layout.bottom_sheet_context_menu, null));
			            	inflateView.findViewById(R.id.saveimage).setVisibility(View.GONE);
			            	inflateView.setTag(url);
			                BottomSheetDialog bsd = new BottomSheetDialog(activity, R.style.ContextMenuBottomSheetDialog);
							bsd.setContentView(inflateView);
							bsd.getBehavior().setSkipCollapsed(true);
							setupContextDialogDismissListener(bsd, v);
							MainActivity.dialog = bsd;
							bsd.show();
						}
					});

	            }
	        }
	    };

 	    // Confirm the view is a webview
 	    if (v instanceof WebView) {
 	        WebView.HitTestResult result = ((WebView) v).getHitTestResult();
 	       if (result != null && result.getExtra()!=null && !result.getExtra().startsWith("file:")) {
 	            int type = result.getType();

 	            if (type == WebView.HitTestResult.SRC_ANCHOR_TYPE || result.getExtra().startsWith("data:")) {
	                LinearLayout inflateView = ((LinearLayout) MainActivity.inflater.inflate(R.layout.bottom_sheet_context_menu, null));

		           if (type != WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE || result.getExtra().startsWith("data:")){
		        	   inflateView.findViewById(R.id.saveimage).setVisibility(View.GONE);
		           }


	                if (type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE){
		                Message msg = mHandler.obtainMessage();
		                webWindows.get(getTabNumber()).requestFocusNodeHref(msg);
	                }else{
	                	inflateView.setTag(result.getExtra());
	                	BottomSheetDialog bsd = new BottomSheetDialog(activity, R.style.ContextMenuBottomSheetDialog);
						bsd.setContentView(inflateView);
						bsd.getBehavior().setSkipCollapsed(true);
						setupContextDialogDismissListener(bsd, v);
						MainActivity.dialog = bsd;
						bsd.show();
	                }

	           }
 	           else if (type == WebView.HitTestResult.IMAGE_TYPE || type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE) {
 	                LinearLayout inflateView = ((LinearLayout) MainActivity.inflater.inflate(R.layout.bottom_sheet_context_menu, null));

 	                if (type==WebView.HitTestResult.IMAGE_TYPE){
 	                	inflateView.findViewById(R.id.copyurl).setVisibility(View.GONE);
 	                }

 	                inflateView.setTag(result.getExtra());
 	                BottomSheetDialog bsd = new BottomSheetDialog(activity, R.style.ContextMenuBottomSheetDialog);
					bsd.setContentView(inflateView);
					bsd.getBehavior().setSkipCollapsed(true);
					setupContextDialogDismissListener(bsd, v);
					MainActivity.dialog = bsd;
					bsd.show();
 	            }

 	        }
 	    }
 	}

	/**
	 * Deals with menu buttons after long pressing on a WebView item
	 * such as a link or image
	 * @param v handled by onClick
	 */
	public void webviewActionClicked(View v) {
		int viewId = v.getId();
		if (viewId == R.id.saveimage) {
			dismissDialog();
			String url1 = ((LinearLayout) v.getParent()).getTag().toString();

			Tools.DownloadAsyncTask download = new Tools.DownloadAsyncTask(url1, activity);
			download.execute(url1);
		} else if (viewId == R.id.openinnewtab) {
			dismissDialog();
			webWindows.add(new CustomWebView(activity, ((LinearLayout) v.getParent()).getTag().toString()));
			((ViewGroup) webLayout.findViewById(R.id.webviewholder)).removeAllViews();
			((ViewGroup) webLayout.findViewById(R.id.webviewholder)).addView(webWindows.get(webWindows.size() - 1));
			((EditText) barHolder.findViewById(R.id.browser_searchbar)).setText("...");
			notifyTabsChanged();
			if (activity.barHolder.findViewById(R.id.browser_searchbar) !=null)
				activity.barHolder.findViewById(R.id.browser_searchbar).clearFocus();
		} else if (viewId == R.id.copyurl) {
			dismissDialog();
			String url = ((LinearLayout) v.getParent()).getTag().toString();
			ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
			ClipData clip = ClipData.newPlainText(getString(R.string.clipboard_url_label), url);
			assert clipboard != null;
			clipboard.setPrimaryClip(clip);
		}
	}

	/**
	 * Used to deal with back button presses
	 * @param keyCode provided by key event
	 * @param event provided by key event
	 * @return true if managed manually
	 */
	@Override
	public boolean onKeyUp(int keyCode, KeyEvent event) {
		if (event.getKeyCode() == KeyEvent.KEYCODE_MENU) {
			if (!drawerLayout.isDrawerOpen(browserListView))
				drawerLayout.openDrawer(browserListView);
			else
				drawerLayout.closeDrawer(browserListView);
			return true;
        }
		if (event.getKeyCode() == KeyEvent.KEYCODE_BACK) {
			//Finder is active, close it then
			 if (barHolder.findViewById(R.id.finder)!=null){
			    SetupLayouts.dismissFindBar(activity);
			 	return true;
			 }else{
				backPressed();
			 }
			 return true;
        }
	    return false;
	}

	public void backPressed(){
		Log.d("LB", "backPressed");
		// Dismiss tab grid overview first if visible
		if (tabOverviewVisible) {
			hideTabOverview();
			return;
		}
		// Exit fullscreen video first
		CustomWebView WV = webLayout.findViewById(R.id.browser_page);
		if (WV!=null && WV.isVideoPlaying()) {
			WV.getChromeClient().onHideCustomView();
			return;
		}
		// Navigate back in web history
		if (WV!=null && WV.canGoBack()) {
			WV.goBack();
			Log.d("LB", "WV.goBack();");
			return;
		}
		// If sidebar is open, close it
		if (drawerLayout.isDrawerOpen(browserListView)) {
			drawerLayout.closeDrawer(browserListView);
			return;
		}
		// Nothing else to handle — open sidebar
		drawerLayout.openDrawer(browserListView);
	}

	private void setupBackPressedCallback() {
 		getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
 			@Override
 			public void handleOnBackPressed() {
 				backPressed();
 			}
 		});
 	}

	@Override
	protected void onDestroy() {
		// If clearonexit is on and tabs were not already closed by exitBrowser()
		// (e.g. system killed the activity), do a lightweight clear without UI updates.
		if (Properties.webpageProp.clearonexit && !webWindows.isEmpty()) {
			for (CustomWebView wv : webWindows) {
				try { wv.clearHistory(); wv.clearCache(true); wv.destroy(); } catch (Exception ignored) {}
			}
			webWindows.clear();
			try {
				CookieManager.getInstance().removeAllCookies(null);
				CookieManager.getInstance().flush();
			} catch (Exception ignored) {}
		}
		super.onDestroy();
	}

	/**
	 * closes any open popup windows etc
	 */
    static void dismissDialog(){
   	 if (dialog!=null){
   		 dialog.dismiss();
   		 dialog=null;
   	 }
    }

	/**
	 * Clears all tabs and browser data (history, cache, cookies, form data).
	 */
    protected void clearTraces(){
		Log.d("LB","Clearing traces");

		// Detach all webviews from the view hierarchy first
		ViewGroup holder = webLayout != null ? (ViewGroup) webLayout.findViewById(R.id.webviewholder) : null;
		if (holder != null) holder.removeAllViews();

		// Clear and destroy every open tab
		for (CustomWebView wv : webWindows) {
			try {
				wv.stopLoading();
				wv.clearHistory();
				wv.clearCache(true);
				unregisterForContextMenu(wv);
				wv.destroy();
			} catch (Exception ignored) {}
		}
		webWindows.clear();

		// Notify UI so the ListView and chip strip don't crash on the next frame
		refreshTabs();
		notifyTabsChanged();

		// Clear browser-level storage
		try { WebViewDatabase.getInstance(activity).clearFormData(); } catch (Exception ignored) {}
		try {
			CookieManager.getInstance().removeAllCookies(null);
			CookieManager.getInstance().flush();
		} catch (Exception ignored) {}

		new Thread(() -> {
			try { AppDatabase.getDb(getApplicationContext()).historyItemDao().deleteAll(); }
			catch (Exception ignored) {}
		}).start();
		new Thread(() -> {
			try { AppDatabase.getDb(getApplicationContext()).downloadItemDao().deleteAll(); }
			catch (Exception ignored) {}
		}).start();
    }



//    public void restoreInstance(){
//        Bundle mainBundle = new BundleManager(activity).restoreFromPreferences();
//        int numSavedTabs = 0;
//        if (mainBundle!=null)
//			numSavedTabs = mainBundle.getInt("numtabs",0);
//
//        if (numSavedTabs>0){
//            Log.d("LB","RESTORING STATE");
//
//            int tabNumber = mainBundle.getInt("tabnumber",0);
//            for (int I=0;I<numSavedTabs;I++){
//				CustomWebView wv = new CustomWebView(MainActivity.this, "na");
//				wv.restoreState(mainBundle.getBundle("WV"+I));
//				webWindows.add(wv);
//                notifyTabsChanged();
//            }
//            ((ViewGroup) webLayout.findViewById(R.id.webviewholder)).addView(webWindows.get(tabNumber));
//        }else{//If no InstanceState is found, just add a single page
//            if (getIntent().getAction()!=null &&
//					!getIntent().getAction().equals(Intent.ACTION_WEB_SEARCH) &&
//					!getIntent().getAction().equals(Intent.ACTION_VIEW)){//if page was requested from a different app, do not load home page
//                webWindows.add(new CustomWebView(MainActivity.this, null));
//                ((ViewGroup) webLayout.findViewById(R.id.webviewholder)).addView(webWindows.get(0));
//                notifyTabsChanged();
//            }
//        }
//    }

	 @Override
	 public void onPause(){
	 	super.onPause();
		if (isPrivateMode && privacyCoverView != null) {
			privacyCoverView.setVisibility(View.VISIBLE);
		}
	 }

	@Override
	protected void onResume() {
		super.onResume();

		// Check if global settings changed during a restart from Settings screen
		if (globalPrefs.getBoolean("global_settings_changed", false)) {
			globalPrefs.edit().putBoolean("global_settings_changed", false).apply();
			Properties.updatePreferences(MainActivity.this);
			for (int I = 0; I < webWindows.size(); I++) {
				webWindows.get(I).recomputeEffectiveSettings();
			}
			Tools.toastString(R.string.site_settings_updated, this);
		}

		if (isPrivateMode && privacyCoverView != null && privacyCoverView.getVisibility() == View.VISIBLE) {
			final String home = prefs.getString("setbrowserhome", Properties.webpageProp.assetHomePage);
			privacyCoverView.post(() -> {
				if (webWindows.isEmpty()) {
					openNewTab();
				} else {
					// Ensure the WebView is in the holder (it may have been removed if the holder was rebuilt)
					ViewGroup holder = webLayout != null ? (ViewGroup) webLayout.findViewById(R.id.webviewholder) : null;
					if (holder != null && holder.getChildCount() == 0) {
						holder.addView(webWindows.get(webWindows.size() - 1));
					}
					CustomWebView wv = webLayout != null ? (CustomWebView) webLayout.findViewById(R.id.browser_page) : null;
					if (wv == null) wv = webWindows.get(webWindows.size() - 1);
					wv.loadUrl(home);
					// Clear URL bar directly — bypasses the WV.equals(this) guard in setUrlBarText
					EditText searchBar = barHolder != null ? (EditText) barHolder.findViewById(R.id.browser_searchbar) : null;
					if (searchBar != null) searchBar.setText("");
				}
				privacyCoverView.setVisibility(View.GONE);
			});
		}
	}

	@Override
 	public void onStop(){
	    super.onStop();
        saveState();
        if (isFinishing())
            clearAllTabsForExit();
	}

	@SuppressLint("NewApi")
	@Override
	 protected void onActivityResult(int requestCode, int resultCode,
	                                    Intent intent) {

		super.onActivityResult(requestCode, resultCode, intent);
		switch (requestCode) {
			case ActivityIds.REQUEST_OPEN_SETTINGS:

				if (intent != null && intent.getExtras() != null && intent.getExtras().getBoolean("restart", false)) {
					// Mark that global settings changed so the restart can detect it
					globalPrefs.edit().putBoolean("global_settings_changed", true).apply();
					finish();
					startActivity(new Intent(MainActivity.this, MainActivity.class));
				} else {
					// Capture old global settings before update
					boolean oldAdBlocking = Properties.adBlocking;
					boolean oldTrackerBlocking = Properties.trackerBlocking;
					boolean oldEnableImages = Properties.webpageProp.enableimages;
					boolean oldPageDarkMode = Properties.pageDarkMode;
					boolean oldEnableCookies = Properties.webpageProp.enablecookies;
					boolean oldDesktopMode = Properties.isDesktopMode();

					//update settings and appearence
					Properties.updatePreferences(MainActivity.this);
					for (int I = 0; I < webWindows.size(); I++) {
						webWindows.get(I).setUserAgent();
					}

					// Detect if any global setting that affects site settings changed
					boolean globalSettingChanged =
						Properties.adBlocking != oldAdBlocking ||
						Properties.trackerBlocking != oldTrackerBlocking ||
						Properties.webpageProp.enableimages != oldEnableImages ||
						Properties.pageDarkMode != oldPageDarkMode ||
						Properties.webpageProp.enablecookies != oldEnableCookies ||
						Properties.isDesktopMode() != oldDesktopMode;

					if (globalSettingChanged) {
						for (int I = 0; I < webWindows.size(); I++) {
							webWindows.get(I).recomputeEffectiveSettings();
						}
						Tools.toastString(R.string.site_settings_updated, this);
					}

					SetupLayouts.setUpActionBar(SetupLayouts.ACTIONBAR_BROWSER, MainActivity.this);
					SetupLayouts.colorizeSidebar(activity);
					SetupLayouts.setupWindow(activity);
					SetupLayouts.setBarColors(activity);
					if (webWindows.size() > 0)
						webWindows.get(getTabNumber()).setUrlBarText(webWindows.get(getTabNumber()).getUrl());
					notifyTabsChanged();
					actionBarControls.show();
				}

				if (intent != null && intent.getBooleanExtra("initBrowser", false))
					SetupLayouts.setupWebWindows(activity);

				break;
			case ActivityIds.REQUEST_PICK_BOOKMARK:
			case ActivityIds.REQUEST_PICK_HISTORY:
				if (intent != null) {
					String url = intent.getStringExtra("url");
					if (url != null) {
						if (intent.getBooleanExtra("newtab", true))
							openURLInNewTab(url);
						else {
							CustomWebView WV = webLayout.findViewById(R.id.browser_page);
							if (WV != null) {
								WV.stopLoading();
								WV.loadUrl(url);
							} else
								openURLInNewTab(url);
						}
					}
					break;
				}
				break;
			case VideoEnabledWebChromeClient.FILECHOOSER_RESULTCODE:
				if (VideoEnabledWebChromeClient.mUploadMessage != null) {
					Uri result = intent == null || resultCode != RESULT_OK ? null
							: intent.getData();
					VideoEnabledWebChromeClient.mUploadMessage.onReceiveValue(result);
					VideoEnabledWebChromeClient.mUploadMessage = null;
				}
				if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
					if (VideoEnabledWebChromeClient.mUploadMessageLol != null) {
						Uri[] uris = VideoEnabledWebChromeClient.FileChooserParams.parseResult(resultCode, intent);
						VideoEnabledWebChromeClient.mUploadMessageLol.onReceiveValue(uris);
						VideoEnabledWebChromeClient.mUploadMessageLol = null;
					} else {
						Uri result = intent == null || resultCode != RESULT_OK ? null
								: intent.getData();
						Uri[] uriss = new Uri[1];
						uriss[0] = result;

						if (VideoEnabledWebChromeClient.mUploadMessageLol != null)
							VideoEnabledWebChromeClient.mUploadMessageLol.onReceiveValue(uriss);

						VideoEnabledWebChromeClient.mUploadMessageLol = null;
					}
 					break;

 				}
  		case ActivityIds.REQUEST_SITE_SETTINGS:
  			if (intent != null && resultCode == RESULT_OK) {
  				String selectedHost = intent.getStringExtra("selected_host");
  				if (selectedHost != null && !selectedHost.isEmpty()) {
  					CustomWebView wv = webLayout.findViewById(R.id.browser_page);
  					showSiteSettingsDialogForHost(selectedHost, wv);
  				}
  			}
  			break;
 		}
 	}

	/**
	 * Saves tabs that are opened to be reopened when app is opened again
	 */
 	void saveState(){
        Log.d("LB","saving state now");
         Bundle mainBundle = new Bundle();
         if (Properties.webpageProp.closetabsonexit && isFinishing()){
             new BundleManager(activity).saveToPreferences(new Bundle());
         } else {
			 // Always save NORMAL tabs — private tabs are never persisted
			 int tabNumber = isPrivateMode ? 0 : getTabNumber();
			 if (tabNumber == -1) tabNumber = 0;
			 mainBundle.putInt("numtabs", normalWebWindows.size());
			 mainBundle.putInt("tabnumber", tabNumber);
			 for (int I = 0; I < normalWebWindows.size(); I++) {
				 CustomWebView wv = normalWebWindows.get(I);
				 if (wv == null) {
					 Log.w("LB", "Skipping destroyed WebView tab " + I);
					 continue;
				 }
				 Bundle bundle = new Bundle();
				 try {
					 wv.saveState(bundle);
					 mainBundle.putBundle("WV" + I, bundle);
				 } catch (Exception e) {
					 Log.e("LB", "Failed to save state for tab " + I, e);
				 }
			 }
			 new BundleManager(activity).saveToPreferences(mainBundle);
         }

		 // Destroy private tabs only when actually exiting — backgrounding preserves them so
		 // the user can resume their private session.
		 if (isFinishing()) {
			 for (CustomWebView wv : privateWebWindows) {
				 try { wv.stopLoading(); wv.clearHistory(); wv.clearCache(true); wv.destroy(); }
				 catch (Exception ignored) {}
			 }
			 privateWebWindows.clear();
		 }
    }

	/**
	 * @return active browser tab.
	 * Returns -1 if no active tab found
	 * Returns 0 if webLayout is null
	 */
	public int getTabNumber() {
		int tabNumber = -1;
		if (webLayout != null) {
			CustomWebView WV = webLayout.findViewById(R.id.browser_page);
			if (WV != null)
				for (int I = 0; I < webWindows.size(); I++) {
					if (webWindows.get(I) == WV)
						tabNumber = I;
				}
		} else
			return 0;
		return tabNumber;
	}
















	protected void notifyTabsChanged() {
		browserListView.post(() -> browserListViewAdapter.notifyDataSetChanged());
		SetupLayouts.updateSidebarTabCount(this);
	}

	// --- Tab thumbnail capture ---

	void captureCurrentTabThumbnail() {
		CustomWebView wv = getFocussedWebView();
		if (wv == null || wv.getWidth() <= 0 || wv.getHeight() <= 0) return;
		try {
			int w = wv.getWidth();
			int h = wv.getHeight();
			float scale = Math.min(420f / w, 300f / h);
			int bw = Math.max(1, (int)(w * scale));
			int bh = Math.max(1, (int)(h * scale));
			Bitmap bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.RGB_565);
			android.graphics.Canvas canvas = new android.graphics.Canvas(bmp);
			canvas.scale(scale, scale);
			wv.draw(canvas);
			Bitmap old = tabThumbnails.put(wv, bmp);
			if (old != null && !old.isRecycled()) old.recycle();
		} catch (Exception ignored) {}
	}

	void removeTabThumbnail(CustomWebView wv) {
		Bitmap bmp = tabThumbnails.remove(wv);
		if (bmp != null && !bmp.isRecycled()) bmp.recycle();
	}

	// --- Tab grid overview ---

	public void showTabOverview() {
		captureCurrentTabThumbnail();

		View overlay = mainLayout.findViewById(R.id.tab_overview_overlay);
		if (overlay == null) return;

		if (drawerLayout.isDrawerOpen(browserListView))
			drawerLayout.closeDrawer(browserListView);

		tabGridShowingPrivate = isPrivateMode;
		rebuildTabGrid();

		final float density = getResources().getDisplayMetrics().density;
		final float minSwipeDist = 80 * density;
		final float minSwipeVel = 500 * density;
		final float[] downPos = new float[2];
		final long[] downTime = new long[1];

		overlay.setOnTouchListener((v, event) -> {
			switch (event.getAction()) {
				case android.view.MotionEvent.ACTION_DOWN:
					downPos[0] = event.getRawX();
					downPos[1] = event.getRawY();
					downTime[0] = event.getDownTime();
					return false;
				case android.view.MotionEvent.ACTION_UP:
					float dx = event.getRawX() - downPos[0];
					float dy = event.getRawY() - downPos[1];
					long dt = event.getEventTime() - downTime[0];
					if (downPos[0] < 50 * density && dx > minSwipeDist && Math.abs(dx) > Math.abs(dy)) {
						float vel = dx / (dt == 0 ? 1 : dt) * 1000;
						if (vel > minSwipeVel) {
							hideTabOverview();
							return true;
						}
					}
					return false;
			}
			return false;
		});

		overlay.setVisibility(View.VISIBLE);
		tabOverviewVisible = true;
	}

	private void rebuildTabGrid() {
		View overlay = mainLayout.findViewById(R.id.tab_overview_overlay);
		if (overlay == null) return;
		androidx.recyclerview.widget.RecyclerView rv = mainLayout.findViewById(R.id.tab_overview_rv);

		Vector<CustomWebView> gridSource = tabGridShowingPrivate ? privateWebWindows : normalWebWindows;
		int activeIndex = tabGridShowingPrivate == isPrivateMode ? getTabNumber() : -1;

		List<CustomWebView> tabs = new ArrayList<>(gridSource);
		tabGridAdapter = new TabGridAdapter(tabs, tabThumbnails, activeIndex, tabGridShowingPrivate,
			new TabGridAdapter.Listener() {
				@Override
				public void onTabClicked(int position) {
					Vector<CustomWebView> src = tabGridShowingPrivate ? privateWebWindows : normalWebWindows;
					final CustomWebView targetWv = (position >= 0 && position < src.size()) ? src.get(position) : null;
					hideTabOverview();
					if (targetWv == null) return;

					if (tabGridShowingPrivate != isPrivateMode) {
						togglePrivateMode();
						browserListView.post(() -> {
							int idx = webWindows.indexOf(targetWv);
							if (idx >= 0) {
								((ViewGroup) webLayout.findViewById(R.id.webviewholder)).removeAllViews();
								((ViewGroup) webLayout.findViewById(R.id.webviewholder)).addView(webWindows.get(idx));
								refreshURLBar();
								browserListViewAdapter.notifyDataSetChanged();
							}
						});
					} else if (position >= 0 && position < webWindows.size()) {
						((ViewGroup) webLayout.findViewById(R.id.webviewholder)).removeAllViews();
						((ViewGroup) webLayout.findViewById(R.id.webviewholder)).addView(webWindows.get(position));
						refreshURLBar();
						browserListViewAdapter.notifyDataSetChanged();
					}
				}

				@Override
				public void onTabClosed(int position) {
					Vector<CustomWebView> src = tabGridShowingPrivate ? privateWebWindows : normalWebWindows;
					if (position < 0 || position >= src.size()) return;
					CustomWebView closedWv = src.get(position);
					tabGridAdapter.removeAt(position);
					if (tabGridShowingPrivate == isPrivateMode) {
						// closeTab handles thumbnail removal and WebView destruction internally
						closeTab(position);
					} else {
						// Closing a tab from the inactive mode — must destroy manually
						removeTabThumbnail(closedWv);
						closedWv.stopLoading();
						closedWv.loadUrl("about:blank");
						closedWv.destroy();
						src.remove(position);
					}
					updateTabOverviewCount();
					if (gridSource.isEmpty()) hideTabOverview();
				}
			});

		if (rv.getLayoutManager() == null) {
			rv.setLayoutManager(new androidx.recyclerview.widget.GridLayoutManager(this, 2));
		}
		rv.setAdapter(tabGridAdapter);

		updateTabOverviewCount();

		// Private toggle button: dim when showing normal, highlight when showing private
		ImageView privateTgl = mainLayout.findViewById(R.id.tab_overview_private_toggle);
		if (privateTgl != null) {
			privateTgl.setAlpha(tabGridShowingPrivate ? 1.0f : 0.35f);
			if (tabGridShowingPrivate) {
				privateTgl.setColorFilter(android.graphics.Color.argb(255, 150, 100, 210),
					android.graphics.PorterDuff.Mode.SRC_IN);
			} else {
				privateTgl.clearColorFilter();
			}
			privateTgl.setOnClickListener(v -> {
				tabGridShowingPrivate = !tabGridShowingPrivate;
				rebuildTabGrid();
			});
		}

		mainLayout.findViewById(R.id.tab_overview_close).setOnClickListener(v -> hideTabOverview());
		mainLayout.findViewById(R.id.tab_overview_new).setOnClickListener(v -> {
			boolean openPrivate = tabGridShowingPrivate;
			hideTabOverview();
			if (openPrivate != isPrivateMode) {
				togglePrivateMode();
				browserListView.post(this::openNewTab);
			} else {
				openNewTab();
			}
		});
	}

	private void updateTabOverviewCount() {
		TextView countTv = mainLayout.findViewById(R.id.tab_overview_count);
		if (countTv == null) return;
		Vector<CustomWebView> src = tabGridShowingPrivate ? privateWebWindows : normalWebWindows;
		int n = src.size();
		String label = tabGridShowingPrivate
			? getString(R.string.tab_overview_private_tabs)
			: getResources().getQuantityString(R.plurals.tab_count_plural, n, n);
		countTv.setText(tabGridShowingPrivate ? label + " (" + n + ")" : label);
	}

	public void hideTabOverview() {
		View overlay = mainLayout.findViewById(R.id.tab_overview_overlay);
		if (overlay != null) overlay.setVisibility(View.GONE);
		tabGridAdapter = null;
		tabOverviewVisible = false;
	}

	public void onSwipeBackFromTabOverview() {
		hideTabOverview();
	}

	public void refreshTabs() {
		if (Properties.appProp.useQuickTabs) {
			tabsChipGroup.removeAllViews();
			for (int i = 0; i < webWindows.size(); i++) {
				addTabChip(i);
			}
			addNewTabChip();

			tabsChipGroup.setOnDragListener((v, event) -> {
				switch (event.getAction()) {
					case DragEvent.ACTION_DRAG_STARTED:
						return true;
					case DragEvent.ACTION_DROP: {
						View draggedChip = (View) event.getLocalState();
						int fromIndex = (int) draggedChip.getTag();
						// find target index by x position within chipgroup
						int toIndex = fromIndex;
						float dropX = event.getX();
						for (int i = 0; i < tabsChipGroup.getChildCount() - 1; i++) { // -1 skips the "+" chip
							View child = tabsChipGroup.getChildAt(i);
							if (dropX < child.getRight()) {
								toIndex = i;
								break;
							}
							toIndex = i;
						}
						if (fromIndex != toIndex) {
							CustomWebView moved = webWindows.remove(fromIndex);
							webWindows.add(toIndex, moved);
							refreshTabs();
							notifyTabsChanged();
							switchToTab(toIndex);
						}
						return true;
					}
					default:
						return false;
				}
			});

			if (tabsChipGroup.getVisibility()!=View.VISIBLE)
				tabsChipGroup.setVisibility(View.VISIBLE);
		}else {
			if (tabsChipGroup.getChildCount() > 0)
				tabsChipGroup.removeAllViews();

			if (tabsChipGroup.getVisibility()!=View.GONE)
				tabsChipGroup.setVisibility(View.GONE);
		}


	}


	private void addNewTabChip() {
		Chip chip = new Chip(this);

		chip.setFocusable(true);
		// Remove text from the chip
		chip.setText(null); // or chip.setText("") to ensure no text is shown

		int p = 0;
		chip.setPadding(p, p, p, p);

		float chipPadding = 8f; // Example padding value in pixels or dp converted to pixels as needed

		// Remove text padding and check if more settings are needed for full padding removal
		//chip.setPadding(0, 0, 0, 0);  // This sets padding for the whole chip
		chip.setTextStartPadding(0);
		chip.setTextEndPadding(0);
		chip.setTextSize(0); // This effectively hides any default text size that might take space

		// Set chip icon and remove padding around it
		chip.setChipIcon(getResources().getDrawable(R.drawable.ic_content_add_circle_outline));
		chip.setChipIconSize(Properties.numToDp(40,this)); // Adjust if needed based on your icon's size


		chip.setOnClickListener(new OnClickListener() {
			@Override
			public void onClick(View v) {
				openNewTab();
				//openURLInNewTab(Properties.webpageProp.assetHomePage);
			}
		});

		// Set the background color of the chip — white interior on light theme
		int chipBg = Properties.appProp.darkTheme
				? Properties.appProp.urlBarColor
				: Color.WHITE;
		chip.setChipBackgroundColor(ColorStateList.valueOf(chipBg));

		ColorStateList bgColor2 = ColorStateList.valueOf(Properties.appProp.primaryIntColor);
		chip.setChipIconTint(bgColor2);

		// Set the text color of the chip
		chip.setTextColor(Properties.appProp.primaryIntColor);

		tabsChipGroup.addView(chip);

		// Force layout update if needed
		//tabsChipGroup.requestLayout();
		//tabsChipGroup.invalidate();
		chip.postDelayed(new Runnable() {
			@Override
			public void run() {
				chip.requestFocus();
			}
		},100);
	}


	private void addTabChip(int index) {
		if (index < 0 || index >= webWindows.size()) return;
		CustomWebView wv = webWindows.get(index);
		Chip chip = new Chip(this);
		String title = wv.getTitle();
		if (title == null || title.isEmpty()) {
			title = wv.getUrl();
		}
		if (title == null || title.isEmpty()) {
			title = getString(R.string.new_tab_title);
		}

		String url = wv.getUrl();
		if (url != null && url.equals(Properties.webpageProp.assetHomePage)) {
			title = getResources().getString(R.string.home);
		}

		String postString = title.length() > 15 ? ".." : "";

		// Assuming 'p' is for padding, set to 0 in this example
		int p = 0;
		chip.setPadding(p, p, p, p);
		chip.setText(title.substring(0, Math.min(title.length(), 15)) + postString);
		chip.setCloseIconVisible(true);
		chip.setTag(index);
		chip.setFocusable(true);

		if (isPrivateMode) {
			chip.setChipBackgroundColor(ColorStateList.valueOf(Color.argb(255, 55, 20, 90)));
			chip.setTextColor(Color.WHITE);
			chip.setCloseIconTint(ColorStateList.valueOf(Color.WHITE));
			chip.setChipIconResource(R.drawable.ic_private_tab);
			chip.setChipIconVisible(true);
			chip.setChipIconTint(ColorStateList.valueOf(Color.WHITE));
			chip.setChipIconSize(Properties.numToDp(14, this));
		} else {
			int tabChipBg = Properties.appProp.darkTheme
					? Properties.appProp.urlBarColor
					: Color.WHITE;
			chip.setChipBackgroundColor(ColorStateList.valueOf(tabChipBg));
			chip.setTextColor(Properties.appProp.primaryIntColor);
			chip.setCloseIconTint(ColorStateList.valueOf(Properties.appProp.primaryIntColor));
			// Show favicon for normal tabs
			Bitmap favicon = wv.getFavicon();
			if (favicon == null && url != null) {
				try {
					favicon = BitmapFactory.decodeFile(getApplicationInfo().dataDir + "/icons/" + new URL(url).getHost());
				} catch (Exception ignored) {}
			}
			if (favicon != null && !favicon.isRecycled()) {
				chip.setChipIcon(new BitmapDrawable(getResources(), favicon));
			} else {
				chip.setChipIconResource(R.drawable.ic_browser);
			}
			chip.setChipIconVisible(true);
			chip.setChipIconSize(Properties.numToDp(14, this));
		}

		chip.setOnClickListener(new OnClickListener() {
			@Override
			public void onClick(View v) {
				int position = (int) v.getTag();
				Log.d("MainActivity", "Switching to tab: " + position);
				switchToTab(position);
			}
		});

		chip.setOnCloseIconClickListener(new OnClickListener() {
			@Override
			public void onClick(View v) {
				int position = (int) v.getTag();
				Log.d("MainActivity", "Closing tab: " + position);
				closeTab(position);
			}
		});

		chip.setOnLongClickListener(v -> {
			ClipData data = ClipData.newPlainText("tab_drag", String.valueOf(index));
			View.DragShadowBuilder shadow = new View.DragShadowBuilder(v);
			v.startDragAndDrop(data, shadow, v, 0);
			return true;
		});

		tabsChipGroup.addView(chip);
	}

	private void switchToTab(int position) {
		if (webLayout == null || position < 0 || position >= webWindows.size()) return;
		captureCurrentTabThumbnail();
		((ViewGroup) webLayout.findViewById(R.id.webviewholder)).removeAllViews();
		((ViewGroup) webLayout.findViewById(R.id.webviewholder)).addView(webWindows.get(position));
		CustomWebView WV = webLayout.findViewById(R.id.browser_page);
		if (WV != null) WV.setUrlBarText(WV.getUrl());
	}

	public void closeTab(int position) {
		View v = new View(this);
		v.setTag(position);
		closeTab(v);
	}

	private void updateChipTags() {
		for (int i = 0; i < tabsChipGroup.getChildCount(); i++) {
			Chip chip = (Chip) tabsChipGroup.getChildAt(i);
			chip.setTag(i);
			chip.setText(getString(R.string.tab_chip_label, i + 1));
		}
	}


















	private void showUserAgentDialog() {
		final String[] presetKeys = {
			"chrome_windows","firefox_windows","safari_macos","chrome_macos","firefox_macos",
			"chrome_linux","firefox_linux","chrome_ios","safari_ios",
			"chrome_android","firefox_android","safari_iphone"
		};
		final int privateIndex = 2 + presetKeys.length;     // 14
		final int customIndex  = 2 + presetKeys.length + 1; // 15

		String[] labels = {
			getString(R.string.user_agent_mode_auto),
			getString(R.string.user_agent_mode_desktop),
			getString(R.string.ua_preset_chrome_windows),
			getString(R.string.ua_preset_firefox_windows),
			getString(R.string.ua_preset_safari_macos),
			getString(R.string.ua_preset_chrome_macos),
			getString(R.string.ua_preset_firefox_macos),
			getString(R.string.ua_preset_chrome_linux),
			getString(R.string.ua_preset_firefox_linux),
			getString(R.string.ua_preset_chrome_ios),
			getString(R.string.ua_preset_safari_ios),
			getString(R.string.ua_preset_chrome_android),
			getString(R.string.ua_preset_firefox_android),
			getString(R.string.ua_preset_safari_iphone),
			getString(R.string.user_agent_mode_private),
			getString(R.string.user_agent_mode_custom) + "…",
		};

		int checked = 0;
		if (isPrivateMode) {
			checked = privateIndex;
		} else {
			String mode = Properties.webpageProp.user_agent_mode;
			if ("desktop".equals(mode)) {
				checked = 1;
			} else if ("preset".equals(mode)) {
				for (int i = 0; i < presetKeys.length; i++) {
					if (presetKeys[i].equals(Properties.webpageProp.user_agent_preset)) { checked = i + 2; break; }
				}
			} else if ("custom".equals(mode)) {
				checked = customIndex;
			}
		}

		int dp8 = (int)(8 * getResources().getDisplayMetrics().density);
		int dp16 = dp8 * 2;

		LinearLayout titleLayout = new LinearLayout(this);
		titleLayout.setOrientation(LinearLayout.VERTICAL);
		titleLayout.setPadding(dp16, dp16, dp16, dp8);

		TextView titleTv = new TextView(this);
		titleTv.setText(R.string.user_agent_title);
		titleTv.setTextSize(18f);
		titleTv.setTypeface(null, Typeface.BOLD);
		titleTv.setTextColor(0xFFE2F0F5);
		titleLayout.addView(titleTv);

		final TextView uaPreviewTv = new TextView(this);
		uaPreviewTv.setTextSize(10f);
		uaPreviewTv.setTypeface(Typeface.MONOSPACE);
		uaPreviewTv.setMaxLines(3);
		uaPreviewTv.setEllipsize(android.text.TextUtils.TruncateAt.END);
		uaPreviewTv.setPadding(0, dp8, 0, 0);
		uaPreviewTv.setTextColor(0xFFE2F0F5);
		uaPreviewTv.setText(getFullUAForIndex(checked, presetKeys, privateIndex, customIndex));
		titleLayout.addView(uaPreviewTv);

		final int[] selectedIndex = {checked};

		new MaterialAlertDialogBuilder(activity)
			.setCustomTitle(titleLayout)
			.setSingleChoiceItems(labels, checked, (dialog, which) -> {
				selectedIndex[0] = which;
				uaPreviewTv.setText(getFullUAForIndex(which, presetKeys, privateIndex, customIndex));
			})
			.setPositiveButton(android.R.string.ok, (dialog, which) -> {
				int sel = selectedIndex[0];
				if (sel == 0) {
					applyUASelection("auto", null);
				} else if (sel == 1) {
					applyUASelection("desktop", null);
				} else if (sel >= 2 && sel < privateIndex) {
					applyUASelection("preset", presetKeys[sel - 2]);
				} else if (sel == privateIndex) {
					// Private UA — enable private mode if not already active
					if (!isPrivateMode) togglePrivateMode();
				} else {
					showCustomUAInput();
				}
			})
			.setNegativeButton(android.R.string.cancel, null)
			.show();
	}

	@SuppressLint("NewApi")
	private String getFullUAForIndex(int index, String[] presetKeys, int privateIndex, int customIndex) {
		String defaultUA = Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1
			? android.webkit.WebSettings.getDefaultUserAgent(this) : "";
		String chromeVer = Properties.extractChromeVersion(defaultUA);
		if (index == 0) {
			return defaultUA;
		} else if (index == 1) {
			return "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) " + chromeVer + " Safari/537.36";
		} else if (index >= 2 && index < privateIndex) {
			return Properties.getPresetUserAgent(presetKeys[index - 2], chromeVer);
		} else if (index == privateIndex) {
			return "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) " + chromeVer + " Safari/537.36";
		} else {
			String custom = Properties.webpageProp.user_agent_custom;
			return custom != null ? custom : "";
		}
	}

	private void applyUASelection(String mode, String preset) {
		SharedPreferences.Editor editor = globalPrefs.edit().putString("useragentmode", mode);
		if (preset != null) editor.putString("useragentpreset", preset);
		editor.apply();

		Properties.webpageProp.user_agent_mode = mode;
		if (preset != null) Properties.webpageProp.user_agent_preset = preset;
		Properties.webpageProp.useDesktopView = Properties.isDesktopMode();

		SetupLayouts.updateUAModeLabel(this);

		for (int i = 0; i < webWindows.size(); i++) {
			webWindows.get(i).setUserAgent();
			webWindows.get(i).reload();
		}
	}

	private void showCustomUAInput() {
		EditText input = new EditText(this);
		input.setText(Properties.webpageProp.user_agent_custom);
		input.setSingleLine(true);
		int pad = (int) (16 * getResources().getDisplayMetrics().density);
		input.setPadding(pad, pad / 2, pad, pad / 2);

		new MaterialAlertDialogBuilder(activity)
			.setTitle(R.string.user_agent_custom_title)
			.setView(input)
			.setPositiveButton(android.R.string.ok, (dialog, which) -> {
				String customUA = input.getText().toString().trim();
				globalPrefs.edit()
					.putString("useragentmode", "custom")
					.putString("useragentcustom", customUA)
					.apply();
				Properties.webpageProp.user_agent_mode = "custom";
				Properties.webpageProp.user_agent_custom = customUA;
				Properties.webpageProp.useDesktopView = true;

				SetupLayouts.updateUAModeLabel(this);

				for (int i = 0; i < webWindows.size(); i++) {
					webWindows.get(i).setUserAgent();
					webWindows.get(i).reload();
				}
			})
			.setNegativeButton(android.R.string.cancel, null)
			.show();
	}

	private void showErrorConsole() {
		float density = getResources().getDisplayMetrics().density;
		int dp8  = (int)(8  * density);
		int dp12 = (int)(12 * density);
		int dp16 = (int)(16 * density);
		int dp40 = (int)(40 * density);

		int bgColor     = 0xFF1A1A2E;
		int inputBg     = 0xFF16213E;
		int dividerColor= 0xFF0F3460;
		int promptColor = 0xFF50FA7B;

		// Root layout
		LinearLayout root = new LinearLayout(this);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setBackgroundColor(bgColor);

		// Toolbar row (Copy All button)
		LinearLayout toolbarRow = new LinearLayout(this);
		toolbarRow.setOrientation(LinearLayout.HORIZONTAL);
		toolbarRow.setBackgroundColor(bgColor);
		toolbarRow.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
		toolbarRow.setPadding(dp8, dp8, dp8, dp8);

		TextView copyAllBtn = new TextView(this);
		copyAllBtn.setText(R.string.js_console_copy_all);
		copyAllBtn.setTextSize(12f);
		copyAllBtn.setTextColor(0xFF8BE9FD);
		copyAllBtn.setPadding(dp12, dp8, dp12, dp8);
		copyAllBtn.setTypeface(null, Typeface.BOLD);
		toolbarRow.addView(copyAllBtn);
		root.addView(toolbarRow, new LinearLayout.LayoutParams(
			LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

		// Log output
		ScrollView sv = new ScrollView(this);
		sv.setBackgroundColor(bgColor);
		final TextView tv = new TextView(this);
		tv.setTypeface(Typeface.MONOSPACE);
		tv.setTextSize(11f);
		tv.setTextColor(0xFFE0E0E0);
		tv.setPadding(dp12, dp12, dp12, dp12);
		tv.setLineSpacing(density * 2, 1f);
		updateConsoleText(tv);
		sv.addView(tv);

		// Long-press on TextView to copy individual console entry
		GestureDetector gestureDetector = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
			@Override
			public boolean onDown(android.view.MotionEvent e) {
				return true;
			}
			@Override
			public void onLongPress(android.view.MotionEvent e) {
				int x = (int) e.getX();
				int y = (int) e.getY();
				android.text.Layout layout = tv.getLayout();
				if (layout == null) return;
				int line = layout.getLineForVertical(y);
				int off = layout.getLineStart(line);
				int idx = getConsoleEntryIndex(off);
				if (idx >= 0 && idx < consoleLog.size()) {
					String entry = consoleLog.get(idx);
					ClipboardManager cb = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
					if (cb != null) {
						cb.setPrimaryClip(ClipData.newPlainText(getString(R.string.error_console), entry));
					}
					Toast.makeText(MainActivity.this, getString(R.string.js_console_copied), Toast.LENGTH_SHORT).show();
				}
			}
		});
		tv.setOnTouchListener((v, event) -> {
			gestureDetector.onTouchEvent(event);
			return false;
		});

		LinearLayout.LayoutParams svParams = new LinearLayout.LayoutParams(
			LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
		root.addView(sv, svParams);

		// Divider
		View divider = new View(this);
		divider.setBackgroundColor(dividerColor);
		root.addView(divider, new LinearLayout.LayoutParams(
			LinearLayout.LayoutParams.MATCH_PARENT, (int)density));

		// Input row
		LinearLayout inputRow = new LinearLayout(this);
		inputRow.setOrientation(LinearLayout.HORIZONTAL);
		inputRow.setBackgroundColor(inputBg);
		inputRow.setGravity(Gravity.CENTER_VERTICAL);
		inputRow.setPadding(dp8, dp8, dp8, dp8);

		TextView prompt = new TextView(this);
		prompt.setText("›");
		prompt.setTypeface(Typeface.MONOSPACE);
		prompt.setTextSize(18f);
		prompt.setTextColor(promptColor);
		prompt.setPadding(dp8, 0, dp8, 0);
		inputRow.addView(prompt);

		EditText jsInput = new EditText(this);
		jsInput.setTypeface(Typeface.MONOSPACE);
		jsInput.setTextSize(12f);
		jsInput.setTextColor(0xFFE0E0E0);
		jsInput.setHintTextColor(0xFF6272A4);
		jsInput.setHint(R.string.js_console_hint);
		jsInput.setBackgroundColor(android.graphics.Color.TRANSPARENT);
		jsInput.setSingleLine(false);
		jsInput.setMaxLines(3);
		jsInput.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_ENTER_ACTION);
		inputRow.addView(jsInput, new LinearLayout.LayoutParams(0,
			LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

		TextView runBtn = new TextView(this);
		runBtn.setText("▶");
		runBtn.setTextSize(16f);
		runBtn.setTextColor(promptColor);
		runBtn.setPadding(dp12, dp8, dp8, dp8);
		runBtn.setTypeface(null, Typeface.BOLD);
		inputRow.addView(runBtn);

		root.addView(inputRow, new LinearLayout.LayoutParams(
			LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

		AlertDialog d = new MaterialAlertDialogBuilder(this)
			.setTitle(R.string.js_console_title)
			.setView(root)
			.setNeutralButton(R.string.clear_all, null)
			.setPositiveButton(android.R.string.ok, null)
			.create();

		Runnable scrollToBottom = () -> sv.post(() -> sv.fullScroll(ScrollView.FOCUS_DOWN));

		Runnable runJs = () -> {
			String code = jsInput.getText().toString().trim();
			if (code.isEmpty()) return;
			CustomWebView wv = webLayout != null ? webLayout.findViewById(R.id.browser_page) : null;
			if (wv == null) return;
			String displayCode = code.length() > 80 ? code.substring(0, 77) + "…" : code;
			consoleLog.add("[>] " + displayCode);
			updateConsoleText(tv);
			scrollToBottom.run();
			wv.evaluateJavascript(code, result -> runOnUiThread(() -> {
				if (result != null && !result.equals("null")) {
					consoleLog.add("[<] " + result);
				} else {
					consoleLog.add("[<] undefined");
				}
				updateConsoleText(tv);
				scrollToBottom.run();
			}));
			jsInput.setText("");
		};

		jsInput.setOnEditorActionListener((v, actionId, event) -> {
			if (event != null && event.getKeyCode() == android.view.KeyEvent.KEYCODE_ENTER
					&& event.getAction() == android.view.KeyEvent.ACTION_DOWN) {
				runJs.run();
				return true;
			}
			return false;
		});
		runBtn.setOnClickListener(v -> runJs.run());

		d.setOnShowListener(di -> {
			d.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(vv -> {
				consoleLog.clear();
				updateConsoleText(tv);
			});
			copyAllBtn.setOnClickListener(vv -> {
				if (consoleLog.isEmpty()) return;
				StringBuilder all = new StringBuilder();
				for (int i = 0; i < consoleLog.size(); i++) {
					if (i > 0) all.append("\n\n");
					all.append(consoleLog.get(i));
				}
				ClipboardManager cb = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
				if (cb != null) {
					cb.setPrimaryClip(ClipData.newPlainText(getString(R.string.error_console), all.toString()));
				}
				Toast.makeText(MainActivity.this,
					getString(R.string.js_console_copied_all, consoleLog.size()),
					Toast.LENGTH_SHORT).show();
			});
			scrollToBottom.run();
		});
		d.show();
		if (d.getWindow() != null)
			d.getWindow().setBackgroundDrawable(new ColorDrawable(getThemeAttrColor(this, android.R.attr.colorBackground)));
	}

	private void updateConsoleText(TextView tv) {
		if (consoleLog.isEmpty()) {
			tv.setText(getString(R.string.console_no_output));
			return;
		}
		SpannableStringBuilder sb = new SpannableStringBuilder();
		for (int i = 0; i < consoleLog.size(); i++) {
			String entry = consoleLog.get(i);
			int start = sb.length();
			sb.append(entry);
			int color;
			if      (entry.startsWith("[E]")) color = 0xFFFF5555;
			else if (entry.startsWith("[W]")) color = 0xFFFFB86C;
			else if (entry.startsWith("[>]")) color = 0xFF8BE9FD;
			else if (entry.startsWith("[<]")) color = 0xFF50FA7B;
			else if (entry.startsWith("[D]")) color = 0xFF6272A4;
			else                              color = 0xFFE0E0E0;
			sb.setSpan(new ForegroundColorSpan(color), start, sb.length(),
				android.text.Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
			if (i < consoleLog.size() - 1) sb.append("\n\n");
		}
		tv.setText(sb);
	}

	// Returns the consoleLog index that contains the given character offset.
	// Mirrors the layout logic in updateConsoleText (entry + "\n\n" separators).
	private int getConsoleEntryIndex(int offset) {
		int cursor = 0;
		for (int i = 0; i < consoleLog.size(); i++) {
			int entryLen = consoleLog.get(i).length();
			if (offset >= cursor && offset < cursor + entryLen) return i;
			cursor += entryLen + 2; // "\n\n" separator
			if (i == consoleLog.size() - 1) cursor -= 2; // no trailing separator
		}
		return -1;
	}

	public String getCurrentSearchEngineName() {
		String[] keys   = getResources().getStringArray(R.array.searchengines_values);
		String[] names  = getResources().getStringArray(R.array.searchengines);
		String current  = globalPrefs.getString("setsearchengine", "d");
		for (int i = 0; i < keys.length; i++) {
			if (keys[i].equals(current)) return names[i];
		}
		return current;
	}

	public void updateSearchEngineLabel() {
		View footer = browserListView.getFooterViewsCount() > 0
				? browserListView.getChildAt(browserListView.getChildCount() - 1) : null;
		if (footer != null) {
			TextView label = footer.findViewById(R.id.search_engine_current_label);
			if (label != null) label.setText(getCurrentSearchEngineName());
		}
	}

	public void refreshSearchEngineQuickLabel() {
		if (browserBar == null) return;
		TextView btn = browserBar.findViewById(R.id.browser_search_engine_quick);
		if (btn == null) return;
		btn.setText(getSearchEngineShortLabel());
	}

	private String getSearchEngineShortLabel() {
		String key = globalPrefs.getString("setsearchengine", "d");
		switch (key) {
			case "g":  return "G";
			case "d":  return "DDG";
			case "b":  return "Bing";
			case "y":  return "Yahoo";
			case "a":  return "Ask";
			case "qw": return "Qwant";
			case "yu": return "You";
			case "yd": return "Yandex";
			case "bd": return "Baidu";
			case "nv": return "Naver";
			case "ec": return "Eco";
			case "bv": return "Brave";
			case "sp": return "Start";
			case "wf": return "Wolfram";
			case "sg": return "Sogou";
			case "az": return "Amazon";
			case "eb": return "eBay";
			default:   return "?";
		}
	}

 	public void showSearchEngineQuickPicker(View anchor) {
 		String[] keys  = getResources().getStringArray(R.array.searchengines_values);
 		String[] names = getResources().getStringArray(R.array.searchengines);

 		float density = getResources().getDisplayMetrics().density;
 		int padV = Math.round(12 * density);
 		int padH = Math.round(20 * density);
 		int surfaceColor = getThemeAttrColor(this, com.google.android.material.R.attr.colorSurface);

 		android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
 		int anchorBottom = 0;
 		anchor.getLocationOnScreen(new int[2]);
 		anchorBottom = anchor.getBottom();
 		int maxHeight = dm.heightPixels - anchorBottom - Math.round(32 * density);

 		android.widget.LinearLayout list = new android.widget.LinearLayout(this);
 		list.setOrientation(android.widget.LinearLayout.VERTICAL);

 		android.widget.ScrollView scrollView = new android.widget.ScrollView(this);
 		scrollView.addView(list);

 		android.widget.PopupWindow popup = new android.widget.PopupWindow(
 				scrollView,
 				android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
 				Math.min(maxHeight, dm.heightPixels / 2),
 				true);
 		popup.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(surfaceColor));
 		scrollView.setBackgroundColor(surfaceColor);

 		for (int i = 0; i < names.length; i++) {
 			final String chosenKey = keys[i];
 			android.widget.LinearLayout itemLayout = new android.widget.LinearLayout(this);
 			itemLayout.setOrientation(android.widget.LinearLayout.HORIZONTAL);
 			itemLayout.setPadding(padH, padV, padH, padV);
 			itemLayout.setGravity(android.view.Gravity.CENTER_VERTICAL);
 			itemLayout.setBackgroundColor(0x00000000);

 			android.widget.ImageView iv = new android.widget.ImageView(this);
 			int iconRes = 0;
 			switch (keys[i]) {
 				case "ec": iconRes = R.drawable.ic_search_ecosia; break;
 				case "g":  iconRes = R.drawable.ic_search_google; break;
 				case "y":  iconRes = R.drawable.ic_search_yahoo; break;
 				case "b":  iconRes = R.drawable.ic_search_bing; break;
 				case "d":  iconRes = R.drawable.ic_search_duckduckgo; break;
 				case "a":  iconRes = R.drawable.ic_search_ask; break;
 				case "qw": iconRes = R.drawable.ic_search_qwant; break;
 				case "yu": iconRes = R.drawable.ic_search_you; break;
 				case "yd": iconRes = R.drawable.ic_search_yandex; break;
 				case "bd": iconRes = R.drawable.ic_search_baidu; break;
 				case "nv": iconRes = R.drawable.ic_search_naver; break;
 				case "bv": iconRes = R.drawable.ic_search_brave; break;
 				case "sp": iconRes = R.drawable.ic_search_startpage; break;
 				case "wf": iconRes = R.drawable.ic_search_wolfram; break;
 				case "sg": iconRes = R.drawable.ic_search_sogou; break;
 				case "az": iconRes = R.drawable.ic_search_amazon; break;
 				case "eb": iconRes = R.drawable.ic_search_ebay; break;
 			}
 			if (iconRes != 0) {
 				iv.setImageResource(iconRes);
 				iv.setVisibility(View.VISIBLE);
 				iv.setLayoutParams(new android.widget.LinearLayout.LayoutParams(
 						Math.round(24 * density), Math.round(24 * density)));
 				iv.setScaleType(android.widget.ImageView.ScaleType.CENTER_INSIDE);
 				setMarginEnd(iv, Math.round(12 * density));
 				itemLayout.addView(iv);
 			}

 			android.widget.TextView tv = new android.widget.TextView(this);
 			tv.setText(names[i]);
 			tv.setTextColor(0xFFE2F0F5);
 			tv.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 15);
 			itemLayout.addView(tv);

 			itemLayout.setOnClickListener(v -> {
 				popup.dismiss();
 				globalPrefs.edit().putString("setsearchengine", chosenKey).apply();
 				Properties.updatePreferences(this);
 				updateSearchEngineLabel();
 				refreshSearchEngineQuickLabel();
 			});
 			list.addView(itemLayout);
 		}

 		popup.setElevation(8 * density);
 		popup.showAsDropDown(anchor);
 	}

	private void setMarginEnd(View v, int margin) {
		android.view.ViewGroup.MarginLayoutParams params = (android.view.ViewGroup.MarginLayoutParams) v.getLayoutParams();
		params.setMarginEnd(margin);
	}

	private void showSearchEngineDialog() {
		String[] keys  = getResources().getStringArray(R.array.searchengines_values);
		String[] names = getResources().getStringArray(R.array.searchengines);
		String current = globalPrefs.getString("setsearchengine", "d");

		int checkedItem = 0;
		for (int i = 0; i < keys.length; i++) {
			if (keys[i].equals(current)) { checkedItem = i; break; }
		}

		ArrayAdapter<String> adapter = new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, names) {
			@Override
			public View getView(int position, View convertView, ViewGroup parent) {
				View view = LayoutInflater.from(getContext()).inflate(R.layout.search_engine_dialog_item, parent, false);
				ImageView icon = view.findViewById(R.id.search_engine_icon);
				TextView name = view.findViewById(R.id.search_engine_name);
				name.setText(names[position]);
				String key = keys[position];
				int iconRes = 0;
				switch (key) {
					case "ec": iconRes = R.drawable.ic_search_ecosia; break;
					case "g":  iconRes = R.drawable.ic_search_google; break;
					case "y":  iconRes = R.drawable.ic_search_yahoo; break;
					case "b":  iconRes = R.drawable.ic_search_bing; break;
					case "d":  iconRes = R.drawable.ic_search_duckduckgo; break;
					case "a":  iconRes = R.drawable.ic_search_ask; break;
					case "qw": iconRes = R.drawable.ic_search_qwant; break;
					case "yu": iconRes = R.drawable.ic_search_you; break;
					case "yd": iconRes = R.drawable.ic_search_yandex; break;
					case "bd": iconRes = R.drawable.ic_search_baidu; break;
					case "nv": iconRes = R.drawable.ic_search_naver; break;
					case "bv": iconRes = R.drawable.ic_search_brave; break;
					case "sp": iconRes = R.drawable.ic_search_startpage; break;
					case "wf": iconRes = R.drawable.ic_search_wolfram; break;
					case "sg": iconRes = R.drawable.ic_search_sogou; break;
					case "az": iconRes = R.drawable.ic_search_amazon; break;
					case "eb": iconRes = R.drawable.ic_search_ebay; break;
				}
				if (iconRes != 0) {
					icon.setImageResource(iconRes);
					icon.setVisibility(View.VISIBLE);
				}
				return view;
			}
		};

		new MaterialAlertDialogBuilder(this)
				.setTitle(R.string.search_engine)
				.setSingleChoiceItems(adapter, checkedItem, (dialog, which) -> {
					dialog.dismiss();
					String chosen = keys[which];
					globalPrefs.edit().putString("setsearchengine", chosen).apply();
					Properties.updatePreferences(this);
					updateSearchEngineLabel();
					refreshSearchEngineQuickLabel();
				})
				.setNegativeButton(android.R.string.cancel, null)
				.show();
	}

	private void showThemePickerFromSidebar() {
		java.util.List<ColorTheme> allThemes = ColorThemes.PRESET_THEMES;
		java.util.List<ColorTheme> themes = new java.util.ArrayList<>(allThemes);
		ColorTheme myTheme = ColorThemes.getMyTheme(globalPrefs, this);
		if (myTheme != null) themes.add(myTheme);
		String activeKey = ColorThemes.getActiveThemeKey(globalPrefs, this);
		boolean premium = PremiumManager.isPremium(this);

		ArrayAdapter<ColorTheme> adapter = new ArrayAdapter<ColorTheme>(
				this, R.layout.theme_picker_item, themes) {
			@Override
			public View getView(int position, View convertView, ViewGroup parent) {
				if (convertView == null)
					convertView = LayoutInflater.from(getContext())
							.inflate(R.layout.theme_picker_item, parent, false);
				ColorTheme theme = getItem(position);
				if (theme == null) return convertView;
				TextView nameView   = convertView.findViewById(R.id.theme_name);
				View check          = convertView.findViewById(R.id.theme_check);
				View swatchBg       = convertView.findViewById(R.id.swatch_bg);
				View swatchAccent   = convertView.findViewById(R.id.swatch_accent);
				View swatchBar      = convertView.findViewById(R.id.swatch_bar);
				nameView.setText(getString(theme.nameResId));
				check.setVisibility(theme.key.equals(activeKey) ? View.VISIBLE : View.INVISIBLE);
				check.getBackground().setColorFilter(theme.textColor, android.graphics.PorterDuff.Mode.SRC_IN);
				swatchBg.getBackground().setColorFilter(theme.actionBarColor, android.graphics.PorterDuff.Mode.SRC_IN);
				swatchAccent.getBackground().setColorFilter(theme.textColor, android.graphics.PorterDuff.Mode.SRC_IN);
				swatchBar.getBackground().setColorFilter(theme.urlBarColor | 0xFF000000, android.graphics.PorterDuff.Mode.SRC_IN);
				boolean locked = theme.isPremium && !premium;
				nameView.setAlpha(locked ? 0.35f : 1f);
				swatchBg.setAlpha(locked ? 0.35f : 1f);
				swatchAccent.setAlpha(locked ? 0.35f : 1f);
				swatchBar.setAlpha(locked ? 0.35f : 1f);
				return convertView;
			}
		};

		new MaterialAlertDialogBuilder(this)
				.setTitle(R.string.theme_picker_title)
				.setAdapter(adapter, (dialog, which) -> {
					ColorTheme selected = themes.get(which);
					if (selected.isPremium && !premium) {
						PremiumManager.showUpgradeDialog(MainActivity.this, MainActivity.this.getResources().getString(selected.nameResId));
					} else {
						ColorThemes.applyTheme(selected, globalPrefs, MainActivity.this);
						Properties.updatePreferences(MainActivity.this);
						SetupLayouts.setUpActionBar(SetupLayouts.ACTIONBAR_BROWSER, MainActivity.this);
						SetupLayouts.colorizeSidebar(MainActivity.this);
						SetupLayouts.setBarColors(MainActivity.this);
						notifyTabsChanged();
					}
				})
				.setNegativeButton(android.R.string.cancel, null)
				.show();
	}

	public void updateLoadImagesIndicator() {
		ImageView icon = findViewById(R.id.status_toggle_load_images_icon);
		if (icon == null) return;
		CustomWebView wv = webLayout != null ? webLayout.findViewById(R.id.browser_page) : null;
		boolean loaded = wv != null ? !wv.imagesBlocked : Properties.webpageProp.enableimages;
		icon.setImageResource(loaded ? R.drawable.circle_green : R.drawable.circle_red);
	}

	public void updateReaderModeIndicator() {
		ImageView icon = findViewById(R.id.status_reader_mode_icon);
		if (icon != null)
			icon.setImageResource(readerModeActive ? R.drawable.circle_green : R.drawable.circle_gray);
	}

	@SuppressLint("InflateParams")
	public void showSiteSettingsDialog() {
		CustomWebView WV = webLayout.findViewById(R.id.browser_page);
		if (WV == null) return;

		String url = WV.getUrl();
		if (url == null || url.isEmpty() || url.equals("about:blank")) {
			url = WV.lastValidUrl;
		}
		if (url == null || url.isEmpty() || url.startsWith("file://") || url.startsWith("about:")) {
			Tools.toastString(R.string.urlbardefault, this);
			return;
		}

		String host = Tools.extractHost(url);
		if (host == null || host.isEmpty()) {
			Tools.toastString(R.string.urlbardefault, this);
			return;
		}

		showSiteSettingsDialogForHost(host, WV);
	}

	@SuppressLint("InflateParams")
	public void showSiteSettingsDialogForHost(String host, CustomWebView WV) {

		SiteSettingsManager siteManager = new SiteSettingsManager(this);
		SiteSettingsManager.SiteSettings settings = siteManager.getSettings(host);

		// Check if site has any overrides
		final boolean hasAnyOverrides = siteManager.hasOverrides(host);

		// Store effective values for restore when unchecking "use global"
		final boolean effBlockCookies   = settings.effectiveBlockCookies();
		final boolean effLoadImages     = settings.effectiveLoadImages();
		final boolean effBlockJs        = settings.effectiveBlockJavaScript();
		final boolean effReaderMode     = settings.effectiveReaderMode();
		final boolean effAdBlock        = settings.effectiveAdBlock();
		final boolean effTrackerBlock   = settings.effectiveTrackerBlock();
		final boolean effDesktopMode    = settings.effectiveDesktopMode();
		final boolean effDarkMode       = settings.effectiveDarkMode();

		View dialogView = inflater.inflate(R.layout.dialog_site_settings, null);
		TextView hostLabel = dialogView.findViewById(R.id.site_settings_host_label);
		hostLabel.setText(String.format(getResources().getString(R.string.site_settings_host), host));

		// Use global values checkbox
		android.widget.CheckBox cbUseGlobal = dialogView.findViewById(R.id.site_use_global_values);
		cbUseGlobal.setChecked(!hasAnyOverrides);

		Switch swBlockCookies   = dialogView.findViewById(R.id.site_block_cookies_switch);
		Switch swLoadImages     = dialogView.findViewById(R.id.site_load_images_switch);
		Switch swBlockJs        = dialogView.findViewById(R.id.site_block_javascript_switch);
		Switch swReaderMode     = dialogView.findViewById(R.id.site_reader_mode_switch);
		Switch swAdBlock        = dialogView.findViewById(R.id.site_ad_block_switch);
		Switch swTrackerBlock   = dialogView.findViewById(R.id.site_tracker_block_switch);
		Switch swDesktopMode    = dialogView.findViewById(R.id.site_desktop_mode_switch);
		Switch swDarkMode       = dialogView.findViewById(R.id.site_dark_mode_switch);

		Switch[] allSwitches = {swBlockCookies, swLoadImages, swBlockJs, swReaderMode, swAdBlock, swTrackerBlock, swDesktopMode, swDarkMode};

		// Set global default values on switches
		swBlockCookies.setChecked(false);
		swLoadImages.setChecked(Properties.webpageProp.enableimages);
		swBlockJs.setChecked(false);
		swReaderMode.setChecked(false);
		swAdBlock.setChecked(Properties.adBlocking);
		swTrackerBlock.setChecked(Properties.trackerBlocking);
		swDesktopMode.setChecked(Properties.isDesktopMode());
		swDarkMode.setChecked(Properties.pageDarkMode);

		// If site has overrides, uncheck "use global" and apply effective values
		if (hasAnyOverrides) {
			cbUseGlobal.setChecked(false);
			swBlockCookies.setChecked(settings.effectiveBlockCookies());
			swLoadImages.setChecked(settings.effectiveLoadImages());
			swBlockJs.setChecked(settings.effectiveBlockJavaScript());
			swReaderMode.setChecked(settings.effectiveReaderMode());
			swAdBlock.setChecked(settings.effectiveAdBlock());
			swTrackerBlock.setChecked(settings.effectiveTrackerBlock());
			swDesktopMode.setChecked(settings.effectiveDesktopMode());
			swDarkMode.setChecked(settings.effectiveDarkMode());
		}

		// When "use global" is checked, disable all switches and show global values
		cbUseGlobal.setOnCheckedChangeListener((buttonView, isChecked) -> {
			if (isChecked) {
				swBlockCookies.setChecked(false);
				swLoadImages.setChecked(Properties.webpageProp.enableimages);
				swBlockJs.setChecked(false);
				swReaderMode.setChecked(false);
				swAdBlock.setChecked(Properties.adBlocking);
				swTrackerBlock.setChecked(Properties.trackerBlocking);
				swDesktopMode.setChecked(Properties.isDesktopMode());
				swDarkMode.setChecked(Properties.pageDarkMode);
			} else if (hasAnyOverrides) {
				// Restore effective (override) values when unchecking
				swBlockCookies.setChecked(effBlockCookies);
				swLoadImages.setChecked(effLoadImages);
				swBlockJs.setChecked(effBlockJs);
				swReaderMode.setChecked(effReaderMode);
				swAdBlock.setChecked(effAdBlock);
				swTrackerBlock.setChecked(effTrackerBlock);
				swDesktopMode.setChecked(effDesktopMode);
				swDarkMode.setChecked(effDarkMode);
			}
			for (Switch sw : allSwitches) {
				sw.setEnabled(!isChecked);
				((View) sw.getParent()).setAlpha(isChecked ? 0.35f : 1.0f);
			}
		});

		// Apply initial disabled/transparent state immediately on open
		boolean startGlobal = cbUseGlobal.isChecked();
		for (Switch sw : allSwitches) {
			sw.setEnabled(!startGlobal);
			((View) sw.getParent()).setAlpha(startGlobal ? 0.35f : 1.0f);
		}

  		// "View all site settings" link
  		TextView viewAllLink = dialogView.findViewById(R.id.site_settings_view_all);
  		viewAllLink.setOnClickListener(v -> {
  			if (!PremiumManager.checkFeature(MainActivity.this, PremiumManager.Feature.SITE_SETTINGS_LIST)) return;
  			startActivityForResult(new Intent(MainActivity.this, SiteSettingsListActivity.class), ActivityIds.REQUEST_SITE_SETTINGS);
  		});

		MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this);
		builder.setTitle(R.string.site_settings_title);
		builder.setView(dialogView);
		builder.setPositiveButton(android.R.string.ok, (d, w) -> {
			if (cbUseGlobal.isChecked()) {
				siteManager.resetSettings(host);
				WV.clearSiteSettingsOverrides();
				applyReaderModeChange(WV, false);
			} else {
				int newBlockCookies   = computeOverride(swBlockCookies.isChecked(), false);
				int newBlockImages    = invertOverride(computeOverride(swLoadImages.isChecked(), Properties.webpageProp.enableimages));
				int newBlockJs        = computeOverride(swBlockJs.isChecked(), false);
				int newReaderMode     = computeOverride(swReaderMode.isChecked(), false);
				int newAdBlock        = computeOverride(swAdBlock.isChecked(), Properties.adBlocking);
				int newTrackerBlock   = computeOverride(swTrackerBlock.isChecked(), Properties.trackerBlocking);
				int newDesktopMode    = computeOverride(swDesktopMode.isChecked(), Properties.isDesktopMode());
				int newDarkMode       = computeOverride(swDarkMode.isChecked(), Properties.pageDarkMode);

				settings.blockCookies         = newBlockCookies;
				settings.blockImages          = newBlockImages;
				settings.blockJavaScript      = newBlockJs;
				settings.readerMode           = newReaderMode;
				settings.adBlockOverride      = newAdBlock;
				settings.trackerBlockOverride = newTrackerBlock;
				settings.desktopMode          = newDesktopMode;
				settings.darkModeOverride     = newDarkMode;

				siteManager.saveSettings(settings);
				WV.applySiteSettings(settings);
				applyReaderModeChange(WV, settings.effectiveReaderMode());
			}
			updateSidebarOverrideVisibility();
			Tools.toastString(R.string.site_settings_applied, this);
		});
		builder.setNeutralButton(R.string.site_reset, (d, w) -> {
			siteManager.resetSettings(host);
			WV.clearSiteSettingsOverrides();
			applyReaderModeChange(WV, false);
			updateSidebarOverrideVisibility();
			Tools.toastString(R.string.site_settings_applied, this);
		});
		builder.setNegativeButton(android.R.string.cancel, null);
		builder.create().show();
	}

	/**
	 * Convert a boolean value + global default into an override int.
	 * If value matches global default → USE_GLOBAL (0).
	 * If value is true → ENABLED (1).
	 * If value is false → DISABLED (2).
	 */
	private int computeOverride(boolean value, boolean globalDefault) {
		if (value == globalDefault) return SiteSettingsManager.USE_GLOBAL;
		return value ? SiteSettingsManager.ENABLED : SiteSettingsManager.DISABLED;
	}

	/**
	 * Invert an override value: ENABLED <-> DISABLED, USE_GLOBAL stays USE_GLOBAL.
	 */
	private int invertOverride(int value) {
		if (value == SiteSettingsManager.USE_GLOBAL) return SiteSettingsManager.USE_GLOBAL;
		return value == SiteSettingsManager.ENABLED ? SiteSettingsManager.DISABLED : SiteSettingsManager.ENABLED;
	}

	private void setOverrideIndicator(View root, int id, boolean overridden) {
		ImageView iv = root.findViewById(id);
		if (iv != null) iv.setVisibility(overridden ? View.VISIBLE : View.GONE);
	}

public void updateDarkModeIndicator() {
		ImageView icon = findViewById(R.id.status_toggle_dark_mode_icon);
		if (icon != null)
			icon.setImageResource(Properties.pageDarkMode ? R.drawable.circle_green : R.drawable.circle_red);
	}

	/** Refresh sidebar toggles with the effective (global + site override) state */
	public void updateSidebarOverrideVisibility() {
		CustomWebView WV = webLayout != null ? webLayout.findViewById(R.id.browser_page) : null;
		if (WV == null) return;

		showSidebarButtons(true);

		String url = WV.getUrl();
		String host = (url != null && !url.isEmpty() && !url.startsWith("file://"))
				? Tools.extractHost(url) : null;

		boolean imagesLoaded, darkMode, anyBlocking;
		if (host != null && !host.isEmpty()) {
			SiteSettingsManager.SiteSettings s = new SiteSettingsManager(this).getSettings(host);
			imagesLoaded  = s.effectiveLoadImages();
			darkMode      = s.effectiveDarkMode();
			anyBlocking   = s.effectiveAdBlock() || s.effectiveTrackerBlock();
		} else {
			imagesLoaded  = Properties.webpageProp.enableimages;
			darkMode      = Properties.pageDarkMode;
			anyBlocking   = Properties.adBlocking || Properties.trackerBlocking;
		}

		ImageView imgIcon = findViewById(R.id.status_toggle_load_images_icon);
		if (imgIcon != null)
			imgIcon.setImageResource(imagesLoaded ? R.drawable.circle_green : R.drawable.circle_red);

		ImageView darkIcon = findViewById(R.id.status_toggle_dark_mode_icon);
		if (darkIcon != null)
			darkIcon.setImageResource(darkMode ? R.drawable.circle_green : R.drawable.circle_red);

		SetupLayouts.applyAdblockShieldState(anyBlocking);
	}

	void showSidebarButtons(boolean visible) {
		final int[] idsToToggle = {
			R.id.sidebar_adblock_container,
			R.id.sidebar_load_images_container,
			R.id.sidebar_dark_mode_container,
			R.id.sidebar_reader_mode_container
		};
		for (int id : idsToToggle) {
			View v = findViewById(id);
			if (v != null) v.setVisibility(visible ? View.VISIBLE : View.GONE);
		}
	}

	/**
	 * Gets webviews ready for app close. Helps to clear out memory
	 */
  	void clearAllTabsForExit(){
          for (int i =0; i<webWindows.size();i++){
              webWindows.get(i).loadUrl("about:blank");
          }
     }

	private int getThemeAttrColor(MainActivity context, int attr) {
		android.util.TypedValue value = new android.util.TypedValue();
		getTheme().resolveAttribute(attr, value, true);
		return value.data;
	}
}
