package com.powerpoint45.lucidbrowser;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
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
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.ContextMenu;
import android.view.ContextMenu.ContextMenuInfo;
import android.view.DragEvent;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.View.OnClickListener;
import android.view.ViewGroup;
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
import android.widget.TextView;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.widget.LinearLayoutCompat;
import androidx.appcompat.widget.Toolbar;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.powerpoint45.lucidbrowserpro.R;

import java.io.File;
import java.io.FileOutputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Vector;

import bookmarkModel.Bookmark;
import bookmarkModel.BookmarksManager;
import database.AppDatabase;
import views.CustomToolbar;
import views.CustomWebView;
import views.WebLayoutView;

public class MainActivity extends BrowserHandler {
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
		webWindows                = new Vector<>();



		BookmarksManager.initBookmarksActivity(activity);
		Properties.updatePreferences(activity);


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

		tintManager = new SystemBarTintManager(activity);

		SetupLayouts.setuplayouts(activity);
        SetupLayouts.setupWebWindows(activity);

        if (!globalPrefs.getBoolean("showcased",false))
            new Showcaser(activity, Showcaser.STEP_BROWSER_SIDEBAR);

		//Start loading adBlock Hosts if enabled
		if (Properties.adBlocking){
			new DownloadHostsFileTask(context, false).execute();
		}


		EditText myEditText = ((EditText) barHolder.findViewById(R.id.browser_searchbar));
		myEditText.setOnDragListener(new View.OnDragListener() {
			@Override
			public boolean onDrag(View v, DragEvent event) {
				return true;
			}
		});


		//MainActivity.this.refreshTabs();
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

		if (webWindows.size() == 0) {
			webWindows.add(new CustomWebView(activity, null));
			((ViewGroup) webLayout.findViewById(R.id.webviewholder)).removeAllViews();
			((ViewGroup) webLayout.findViewById(R.id.webviewholder)).addView(webWindows.get(0));
		}

		CustomWebView WV = webLayout.findViewById(R.id.browser_page);

		WV.stopLoading();

		String q = ((EditText) barHolder.findViewById(R.id.browser_searchbar)).getText().toString();
		WV.loadUrl(Tools.fixURL(q));

		if (SetupLayouts.actionBarNum == SetupLayouts.ACTIONBAR_BROWSER)
			barHolder.findViewById(R.id.browser_searchbar).clearFocus();
	}

	public void refreshURLBar(){
		if (!activity.webWindows.isEmpty()) {
			int pos = getTabNumber();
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
		if (v.getId() != R.id.browser_bookmark && v.getId() != R.id.browser_menu_btn && v.getId() != R.id.browser_toggle_adblock && v.getId() != R.id.browser_user_agent && v.getId() != R.id.browser_refresh) {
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
			browserListViewAdapter.notifyDataSetChanged();
		}

		assert webLayout != null;
		CustomWebView WV = webLayout.findViewById(R.id.browser_page);

		switch (v.getId()) {
			case R.id.browser_home:
				WV.loadUrl(prefs.getString("setbrowserhome", Properties.webpageProp.assetHomePage));
				WV.clearHistory();
				break;
			case R.id.browser_menu_btn:
				if (drawerLayout.isDrawerOpen(browserListView)){
					drawerLayout.closeDrawer(browserListView);
				}else {
					drawerLayout.openDrawer(browserListView);
				}
				break;
			case R.id.browser_share:
				Intent sharingIntent = new Intent(Intent.ACTION_SEND);
				sharingIntent.setType("text/plain");
				sharingIntent.putExtra(Intent.EXTRA_SUBJECT, "Link");
				sharingIntent.putExtra(Intent.EXTRA_TEXT, WV.getUrl());
				startActivity(Intent.createChooser(sharingIntent, getResources().getString(R.string.share)));
				break;
			case R.id.browser_back:
				backPressed();
				break;
			case R.id.browser_forward:
				WV.goForward();
				break;
			case R.id.browser_refresh:
				Log.d("lbb","refresh requestt");
				if (!justAddedWV) {

					if (WV.getProgress() != 100)
						WV.stopLoading();
					else
						WV.reload();

					Log.d("lbb","refreshed");
				}
				break;
			case R.id.browser_find_on_page:
				SetupLayouts.setUpActionBar(SetupLayouts.ACTIONBAR_FIND, activity);
				break;
			case R.id.browser_bookmark:
				ImageButton BI = barHolder.findViewById(R.id.browser_bookmark);

				// Find out if already a bookmark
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
				break;
			case R.id.browser_open_history:
				Intent historyActivity = new Intent(MainActivity.this, HistoryActivity.class);
				startActivityForResult(historyActivity, ActivityIds.REQUEST_PICK_HISTORY);
				break;
			case R.id.browser_open_downloads:
				startActivity(new Intent(MainActivity.this, DownloadsActivity.class));
				break;
			case R.id.browser_open_bookmarks:
				Intent i = new Intent(activity, BookmarksActivity.class);
				Tools.launchIntentForResult(i,v,activity,ActivityIds.REQUEST_PICK_BOOKMARK);
				break;
			case R.id.browser_set_home:
				AlertDialog.Builder adb = new AlertDialog.Builder(this);
				adb.setTitle(R.string.set_home);
				adb.setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int which) {
						String url = ((EditText) MainActivity.dialog.findViewById(R.id.homepage_url)).getText().toString();
						if (url.equals(""))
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
				if (!WV.getUrl().equals(Properties.webpageProp.assetHomePage))
					((EditText) dialog.findViewById(R.id.homepage_url)).setText(WV.getUrl());
				break;
			case R.id.reset_homepage:
				((EditText) dialog.findViewById(R.id.homepage_url)).setText("");
				break;
			case R.id.browser_toggle_adblock:

				globalPrefs.edit().putBoolean("useadblocking", !Properties.adBlocking).apply();
				Properties.adBlocking = !Properties.adBlocking;
				((ImageView) findViewById(R.id.status_toggle_adblock_icon)).setImageResource(Properties.adBlocking ? R.drawable.circle_green : R.drawable.circle_gray);
				findViewById(R.id.adblock_icon_overlay_shield_icon).setVisibility(Properties.adBlocking ? View.VISIBLE : View.GONE);



				if (Properties.adBlocking && Properties.adBlockHosts==null){
					findViewById(R.id.adblock_icon_overlay_shield_icon).setVisibility(View.GONE);

					((ImageView) findViewById(R.id.status_toggle_adblock_icon)).setImageResource(R.drawable.circle_orange);
					DownloadHostsFileTask downloadHostsFileTask	= new DownloadHostsFileTask(this, false);
					downloadHostsFileTask.setDownloadFinishListener(new DownloadHostsFileTask.DownloadFinishListener() {
						@Override
						public void onDownloadFinish() {
							MainActivity.this.runOnUiThread(new Runnable() {
								@Override
								public void run() {
									((ImageView) findViewById(R.id.status_toggle_adblock_icon)).setImageResource(Properties.adBlocking ? R.drawable.circle_green : R.drawable.circle_gray);
									findViewById(R.id.adblock_icon_overlay_shield_icon).setVisibility(Properties.adBlocking ? View.VISIBLE : View.GONE);
									//Reload windows
									for (int I = 0; I < webWindows.size(); I++) {
										webWindows.get(I).reload();
									}
									drawerLayout.closeDrawers();
								}
							});
						}
					});
					downloadHostsFileTask.execute();
				}else {
					Handler handler = new Handler();
					Runnable r = new Runnable() {
						public void run() {
							drawerLayout.closeDrawers();
						}
					};
					handler.postDelayed(r, 500);
					//Reload windows
					for (int I = 0; I < webWindows.size(); I++) {
						webWindows.get(I).reload();
					}
				}

				break;

			case R.id.browser_user_agent:
				showUserAgentDialog();
				break;
			case R.id.browser_error_console:
				showErrorConsole();
				break;
			case R.id.browser_settings:
				Intent settingsIntent = new Intent(activity, SettingsActivity.class);
				Tools.launchIntentForResult(settingsIntent,v,activity,ActivityIds.REQUEST_OPEN_SETTINGS);
				break;

			case R.id.find_exit:
				SetupLayouts.dismissFindBar(activity);
				break;
			case R.id.browser_exit:
				doExiting();
				break;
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

	private void closeAllTabs() {
		ViewGroup holder = webLayout != null ? (ViewGroup) webLayout.findViewById(R.id.webviewholder) : null;
		if (holder != null) holder.removeAllViews();
		for (CustomWebView wv : webWindows) {
			try { unregisterForContextMenu(wv); wv.destroy(); } catch (Exception ignored) {}
		}
		webWindows.clear();
		refreshTabs();
		browserListViewAdapter.notifyDataSetChanged();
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
	 * displays an exit confirmation before calling exitBrowser
	 */
	private void exitBrowserWithConfirmation() {
		AlertDialog.Builder builder = new AlertDialog.Builder(activity);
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
		ProgressBar PB = webLayout.findViewById(R.id.webpgbar);
		ImageButton BookmarkButton = browserBar.findViewById(R.id.browser_bookmark);
		ImageButton refreshButton = browserBar.findViewById(R.id.browser_refresh);
		webWindows.get(pos).loadUrl("about:blank");
		webWindows.get(pos).client.dismissSSLSnack();
		unregisterForContextMenu(webWindows.get(pos));
		webWindows.get(pos).destroy();

		browserBar.findViewById(R.id.browser_searchbar).clearFocus();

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
		webWindows.set(pos,null);
		webWindows.remove(pos);
		browserListViewAdapter.notifyDataSetChanged();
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
			browserListViewAdapter.notifyDataSetChanged();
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
		switch (v.getId()) {
			case R.id.saveimage:
				dismissDialog();
				String url1 = ((LinearLayout) v.getParent()).getTag().toString();

				Tools.DownloadAsyncTask download = new Tools.DownloadAsyncTask(url1, activity);
				download.execute(url1);
				break;
			case R.id.openinnewtab:
				dismissDialog();
				webWindows.add(new CustomWebView(activity, ((LinearLayout) v.getParent()).getTag().toString()));
				((ViewGroup) webLayout.findViewById(R.id.webviewholder)).removeAllViews();
				((ViewGroup) webLayout.findViewById(R.id.webviewholder)).addView(webWindows.get(webWindows.size() - 1));
				((EditText) barHolder.findViewById(R.id.browser_searchbar)).setText("...");
				browserListViewAdapter.notifyDataSetChanged();
				if (activity.barHolder.findViewById(R.id.browser_searchbar) !=null)
					activity.barHolder.findViewById(R.id.browser_searchbar).clearFocus();
				break;
			case R.id.copyurl:
				dismissDialog();
				String url = ((LinearLayout) v.getParent()).getTag().toString();
				ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
				ClipData clip = ClipData.newPlainText("URL", url);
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
		CustomWebView WV = webLayout.findViewById(R.id.browser_page);

		if (WV!=null && WV.isVideoPlaying()) {
			WV.getChromeClient().onHideCustomView();
		}else if (WV!=null && WV.canGoBack()) {
			WV.goBack();
			Log.d("LB", "WV.goBack();");
		}else if (drawerLayout.isDrawerOpen(browserListView)) {
			doExiting();
		}else {
			drawerLayout.openDrawer(browserListView);
		}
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
		browserListViewAdapter.notifyDataSetChanged();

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
//                browserListViewAdapter.notifyDataSetChanged();
//            }
//            ((ViewGroup) webLayout.findViewById(R.id.webviewholder)).addView(webWindows.get(tabNumber));
//        }else{//If no InstanceState is found, just add a single page
//            if (getIntent().getAction()!=null &&
//					!getIntent().getAction().equals(Intent.ACTION_WEB_SEARCH) &&
//					!getIntent().getAction().equals(Intent.ACTION_VIEW)){//if page was requested from a different app, do not load home page
//                webWindows.add(new CustomWebView(MainActivity.this, null));
//                ((ViewGroup) webLayout.findViewById(R.id.webviewholder)).addView(webWindows.get(0));
//                browserListViewAdapter.notifyDataSetChanged();
//            }
//        }
//    }

	 @Override
	 public void onPause(){
	 	//BookmarksActivity.bookmarksMgr.saveBookmarksManager();
	 	super.onPause();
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
					finish();
					startActivity(new Intent(MainActivity.this, MainActivity.class));
				} else {
					//update settings and appearence
					Properties.updatePreferences(MainActivity.this);
					for (int I = 0; I < webWindows.size(); I++) {
						webWindows.get(I).setUserAgent();
					}
					SetupLayouts.setUpActionBar(SetupLayouts.ACTIONBAR_BROWSER, MainActivity.this);
					SetupLayouts.colorizeSidebar(activity);
					SetupLayouts.setupWindow(activity);
					SetupLayouts.setBarColors(activity);
					if (webWindows.size() > 0)
						webWindows.get(getTabNumber()).setUrlBarText(webWindows.get(getTabNumber()).getUrl());
					browserListViewAdapter.notifyDataSetChanged();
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
         } else{
			 CustomWebView WV = webLayout.findViewById(R.id.browser_page);
             int tabNumber = getTabNumber();
             mainBundle.putInt("numtabs",webWindows.size());

			 if (tabNumber==-1)
				 tabNumber = 0;
			 mainBundle.putInt("tabnumber", tabNumber);

			 if (WV!=null)
				 for (int I=0;I<webWindows.size();I++){
					 Bundle bundle = new Bundle();
					 webWindows.get(I).saveState(bundle);
					 mainBundle.putBundle("WV"+I,bundle);
				 }

			 new BundleManager(activity).saveToPreferences(mainBundle);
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
							browserListViewAdapter.notifyDataSetChanged();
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
		Chip chip = new Chip(this);
		String title = webWindows.get(index).getTitle() != null
				? webWindows.get(index).getTitle()
				: webWindows.get(index).getUrl();

		String postString = "";
		if (title.length() > 15) {
			postString = "..";
		}

		if (webWindows.get(index).getUrl().equals(Properties.webpageProp.assetHomePage))
			title = getResources().getString(R.string.home);

		// Assuming 'p' is for padding, set to 0 in this example
		int p = 0;
		chip.setPadding(p, p, p, p);
		chip.setText(title.substring(0, Math.min(title.length(), 15)) + postString);
		chip.setCloseIconVisible(true);
		chip.setTag(index);
		chip.setFocusable(true);

		// Set the background color of the chip
		int tabChipBg = Properties.appProp.darkTheme
				? Properties.appProp.urlBarColor
				: Color.WHITE;
		chip.setChipBackgroundColor(ColorStateList.valueOf(tabChipBg));

		// Set the text and close icon color of the chip
		chip.setTextColor(Properties.appProp.primaryIntColor);
		chip.setCloseIconTint(ColorStateList.valueOf(Properties.appProp.primaryIntColor));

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
		((ViewGroup) webLayout.findViewById(R.id.webviewholder)).removeAllViews();
		((ViewGroup) webLayout.findViewById(R.id.webviewholder)).addView(webWindows.get(position));
		CustomWebView WV = webLayout.findViewById(R.id.browser_page);
		WV.setUrlBarText(WV.getUrl());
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
			chip.setText("Tab " + (i + 1));
		}
	}


















	private void showUserAgentDialog() {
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
			getString(R.string.user_agent_mode_custom) + "…",
		};
		final String[] presetKeys = {
			"chrome_windows","firefox_windows","safari_macos","chrome_macos","firefox_macos",
			"chrome_linux","firefox_linux","chrome_ios","safari_ios",
			"chrome_android","firefox_android","safari_iphone"
		};
		final int customIndex = 2 + presetKeys.length; // 14

		int checked = 0;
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

		int dp8 = (int)(8 * getResources().getDisplayMetrics().density);
		int dp16 = dp8 * 2;

		LinearLayout titleLayout = new LinearLayout(this);
		titleLayout.setOrientation(LinearLayout.VERTICAL);
		titleLayout.setPadding(dp16, dp16, dp16, dp8);

		TextView titleTv = new TextView(this);
		titleTv.setText(R.string.user_agent_title);
		titleTv.setTextSize(18f);
		titleTv.setTypeface(null, Typeface.BOLD);
		titleTv.setTextColor(Properties.appProp.darkTheme ? Color.WHITE : Color.BLACK);
		titleLayout.addView(titleTv);

		final TextView uaPreviewTv = new TextView(this);
		uaPreviewTv.setTextSize(10f);
		uaPreviewTv.setTypeface(Typeface.MONOSPACE);
		uaPreviewTv.setMaxLines(3);
		uaPreviewTv.setEllipsize(android.text.TextUtils.TruncateAt.END);
		uaPreviewTv.setPadding(0, dp8, 0, 0);
		uaPreviewTv.setTextColor(Properties.appProp.darkTheme ? 0xBBFFFFFF : 0xBB000000);
		uaPreviewTv.setText(getFullUAForIndex(checked, presetKeys, customIndex));
		titleLayout.addView(uaPreviewTv);

		final int[] selectedIndex = {checked};

		new AlertDialog.Builder(activity)
			.setCustomTitle(titleLayout)
			.setSingleChoiceItems(labels, checked, (dialog, which) -> {
				selectedIndex[0] = which;
				uaPreviewTv.setText(getFullUAForIndex(which, presetKeys, customIndex));
			})
			.setPositiveButton(android.R.string.ok, (dialog, which) -> {
				int sel = selectedIndex[0];
				if (sel == 0) {
					applyUASelection("auto", null);
				} else if (sel == 1) {
					applyUASelection("desktop", null);
				} else if (sel >= 2 && sel < customIndex) {
					applyUASelection("preset", presetKeys[sel - 2]);
				} else {
					showCustomUAInput();
				}
			})
			.setNegativeButton(android.R.string.cancel, null)
			.show();
	}

	@SuppressLint("NewApi")
	private String getFullUAForIndex(int index, String[] presetKeys, int customIndex) {
		if (index == 0) {
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
				return android.webkit.WebSettings.getDefaultUserAgent(this);
			}
			return "";
		} else if (index == 1) {
			String orig = Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1
				? android.webkit.WebSettings.getDefaultUserAgent(this) : "";
			try {
				String osStr = orig.substring(orig.indexOf("("), orig.indexOf(")") + 1);
				return orig.replace(osStr, "(X11; Linux x86_64)");
			} catch (Exception e) {
				return orig;
			}
		} else if (index >= 2 && index < customIndex) {
			return Properties.getPresetUserAgent(presetKeys[index - 2]);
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

		new AlertDialog.Builder(activity)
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
		int dp12 = (int)(12 * getResources().getDisplayMetrics().density);
		ScrollView sv = new ScrollView(this);
		final TextView tv = new TextView(this);
		tv.setTypeface(Typeface.MONOSPACE);
		tv.setTextSize(11f);
		tv.setPadding(dp12, dp12, dp12, dp12);
		updateConsoleText(tv);
		sv.addView(tv);

		AlertDialog d = new AlertDialog.Builder(this)
			.setTitle(R.string.error_console_title)
			.setView(sv)
			.setNeutralButton(R.string.clear_all, null)
			.setPositiveButton(android.R.string.ok, null)
			.create();
		d.setOnShowListener(di -> {
			d.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(vv -> {
				consoleLog.clear();
				updateConsoleText(tv);
			});
			sv.post(() -> sv.fullScroll(ScrollView.FOCUS_DOWN));
		});
		d.show();
	}

	private void updateConsoleText(TextView tv) {
		if (consoleLog.isEmpty()) {
			tv.setText(getString(R.string.console_no_output));
		} else {
			StringBuilder sb = new StringBuilder();
			for (String entry : consoleLog) {
				sb.append(entry).append("\n\n");
			}
			tv.setText(sb.toString().trim());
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
}
