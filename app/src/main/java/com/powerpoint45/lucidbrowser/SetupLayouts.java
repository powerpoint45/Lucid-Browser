package com.powerpoint45.lucidbrowser;

import android.annotation.SuppressLint;
import androidx.appcompat.app.AlertDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import android.content.Intent;
import android.net.http.SslCertificate;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.PorterDuff.Mode;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewGroup.LayoutParams;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.CookieManager;
import android.widget.AdapterView;
import android.widget.AdapterView.OnItemClickListener;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import android.content.res.ColorStateList;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.widget.AppCompatAutoCompleteTextView;
import androidx.core.widget.TextViewCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.drawerlayout.widget.DrawerLayout.DrawerListener;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.powerpoint45.lucidbrowser.R;

import views.CustomWebView;

@SuppressLint("Registered")
public class SetupLayouts extends MainActivity {
	static int actionBarNum;
	static final int ACTIONBAR_BROWSER   = 2;
	static final int ACTIONBAR_FIND      = 4;

	public static void setuplayouts(final MainActivity activity) {

		//Setup actionbar
		activity.actionBar.setDisplayOptions(ActionBar.DISPLAY_SHOW_CUSTOM);
		activity.barHolder.setClickable(true);
		activity.barHolder.setFocusable(true);
		activity.barHolder.setFocusableInTouchMode(true);
		setupWindow(activity);

		setUpActionBar(ACTIONBAR_BROWSER, activity);
		activity.actionBar.setCustomView(activity.barHolder
				,new androidx.appcompat.app.ActionBar.LayoutParams(androidx.appcompat.app.ActionBar.LayoutParams.MATCH_PARENT
				, androidx.appcompat.app.ActionBar.LayoutParams.MATCH_PARENT));

		setBarColors(activity);


		//setup url bar
		AppCompatAutoCompleteTextView browserEditText = activity.browserBar.findViewById(R.id.browser_searchbar);
		if (browserEditText == null) return;

		if (!Properties.webpageProp.disablesuggestions && !activity.isPrivateMode)
			browserEditText.setAdapter(new BrowserBarAdapter(activity));

		browserEditText.setFocusable(true);
		browserEditText.setFocusableInTouchMode(true);
		browserEditText.setScrollContainer(true);
		browserEditText.setDropDownAnchor(R.id.toolbar);
		browserEditText.setDropDownWidth(LayoutParams.MATCH_PARENT);
		browserEditText.setDropDownBackgroundDrawable(
				new ColorDrawable(activity.getResources().getColor(R.color.surface_elevated)));
		browserEditText.setThreshold(0);
		browserEditText.setHint(activity.getResources().getString(R.string.urlbardefault));
		browserEditText.setHintTextColor(Properties.appProp.primaryIntColor);

		//When keyboard action go pressed, perform search
		browserEditText.setOnEditorActionListener(new TextView.OnEditorActionListener() {

			@Override
			public boolean onEditorAction(TextView view, int actionId, KeyEvent event) {
				if (actionId == EditorInfo.IME_ACTION_GO) {
					activity.webLayout.postDelayed(new Runnable() {
						@Override
						public void run() {
							activity.browserSearch();
							imm.hideSoftInputFromWindow(activity.browserBar.findViewById(R.id.browser_searchbar).getWindowToken(), 0);

							Log.d("LL", "GO");
						}
					}, 300);
				}
				return true;   // Consume the event
			}
		});

		//detect when keyboard press enter or go in browser
		browserEditText.setOnKeyListener(new View.OnKeyListener() {
			public boolean onKey(View v, int keyCode, KeyEvent event) {
				if ((event.getAction() == KeyEvent.ACTION_DOWN)
						&& (keyCode == KeyEvent.KEYCODE_ENTER)) {
					Log.d("LL", "key press");
					activity.webLayout.postDelayed(new Runnable() {
						@Override
						public void run() {
							activity.browserSearch();
							imm.hideSoftInputFromWindow(activity.browserBar.findViewById(R.id.browser_searchbar).getWindowToken(), 0);
							Log.d("LL", "GO");
						}
					}, 300);
					return true;
				}
				return false;
			}
		});


		//detect when clicking a browser suggested search
		browserEditText.setOnItemClickListener(new OnItemClickListener() {

			@Override
			public void onItemClick(AdapterView<?> arg0, View arg1,
									int arg2, long arg3) {
				activity.webLayout.postDelayed(new Runnable() {
					@Override
					public void run() {
						Log.d("LL", "key click");
						final EditText ET = activity.browserBar.findViewById(R.id.browser_searchbar);
						imm.hideSoftInputFromWindow(ET.getWindowToken(), 0);
						activity.browserSearch();
						ET.clearFocus();
					}
				}, 300);
			}
		});


		// Security icon click — popup menu with Certificate / Cookies / Site Settings
		View securityIcon = activity.barHolder.findViewById(R.id.browser_security_icon);
		if (securityIcon != null) {
			securityIcon.setOnClickListener(v -> {
				android.widget.PopupMenu popup = new android.widget.PopupMenu(activity, v);
				popup.inflate(R.menu.security_icon_menu);
				popup.setOnMenuItemClickListener(item -> {
					CustomWebView wv = activity.getFocussedWebView();
					int itemId = item.getItemId();
					if (itemId == R.id.security_menu_certificate) {
						showCertificateDialog(activity, wv);
						return true;
					} else if (itemId == R.id.security_menu_cookies) {
						showCookiesDialog(activity, wv);
						return true;
					} else if (itemId == R.id.security_menu_settings) {
						if (!PremiumManager.checkFeature(activity, PremiumManager.Feature.SITE_SETTINGS)) return false;
						activity.showSiteSettingsDialog();
						return true;
					}
					return false;
				});
				popup.show();
			});
		}

		//setup sidebar
		colorizeSidebar(activity);
		activity.browserListView.setAdapter(activity.browserListViewAdapter);
		activity.browserListView.setOnItemClickListener(new OnItemClickListener() {

			@Override
			public void onItemClick(AdapterView<?> arg0, View arg1, int pos,long arg3) {
				// Subtract header views so pos maps directly onto the adapter/webWindows indices
				int headerCount = activity.browserListView.getHeaderViewsCount();
				int adjPos = pos - headerCount;

				if (activity.barHolder.findViewById(R.id.finder)!=null)
					SetupLayouts.dismissFindBar(activity);

				MainActivity.imm.hideSoftInputFromInputMethod(activity.barHolder.findViewById(R.id.browser_searchbar).getWindowToken(), 0);

				ImageButton BookmarkButton = activity.barHolder.findViewById(R.id.browser_bookmark);
				ImageButton refreshButton = activity.barHolder.findViewById(R.id.browser_refresh);

				if (activity.barHolder.findViewById(R.id.browser_searchbar) !=null)
					activity.barHolder.findViewById(R.id.browser_searchbar).clearFocus();

				if (adjPos < 0) return; // clicked a header row

				if (adjPos==activity.webWindows.size()){
					activity.drawerLayout.closeDrawer(activity.browserListView);
					activity.openNewTab();
					if (activity.barHolder.findViewById(R.id.browser_searchbar) !=null)
						((EditText) activity.barHolder.findViewById(R.id.browser_searchbar)).setText("");

				}
				else if (adjPos >= 0 && adjPos < activity.webWindows.size()){
					activity.captureCurrentTabThumbnail();
					activity.drawerLayout.closeDrawer(activity.browserListView);
					((ViewGroup) activity.webLayout.findViewById(R.id.webviewholder)).removeAllViews();
					((ViewGroup) activity.webLayout.findViewById(R.id.webviewholder)).addView(activity.webWindows.get(adjPos));
					if (activity.webLayout.findViewById(R.id.webpgbar)!=null){
						if (activity.webWindows.get(adjPos).getProgress()<100){
							refreshButton.setImageResource(R.drawable.btn_toolbar_stop_loading_normal);
							activity.webLayout.findViewById(R.id.webpgbar).setVisibility(View.VISIBLE);
						}
						else{
							refreshButton.setImageResource(R.drawable.btn_toolbar_reload_normal);
							activity.webLayout.findViewById(R.id.webpgbar).setVisibility(View.INVISIBLE);
						}
					}


		    		String bookmarkName = null;

		    		if (activity.webWindows.get(adjPos)!=null)
						if (activity.webWindows.get(adjPos).getUrl()!=null)
							bookmarkName = BookmarksActivity.bookmarksMgr.root.containsBookmarkDeep(activity.webWindows.get(adjPos).getUrl());

		    		if (BookmarkButton!=null){
		    			if (bookmarkName!=null)
		    				BookmarkButton.setImageResource(R.drawable.btn_omnibox_bookmark_selected_normal);
		    			else
		    				BookmarkButton.setImageResource(R.drawable.btn_omnibox_bookmark_normal);
		    		}

					//set url bar initial text
					activity.refreshURLBar();
				}
				//refresh sidebar tabs
				activity.browserListViewAdapter.notifyDataSetChanged();
			}
		   });

		//setup drawer change state listener
		activity.drawerLayout.setDrawerListener(new DrawerListener() {

			@Override
			public void onDrawerStateChanged(int state) {
				// TODO Auto-generated method stub

				final Handler handler = new Handler();
				handler.post(new Runnable() {
					@Override
					public void run() {
						activity.closeVideoViewIfOpen();
					}
				});

				if (state == DrawerLayout.STATE_IDLE && activity.drawerLayout.isDrawerOpen(activity.browserListView)){
					activity.actionBarControls.clearFocuses();
				}

			}

			@Override
			public void onDrawerSlide(@NonNull View v, float arg1) {
			}

			@Override
			public void onDrawerOpened(@NonNull View arg0) {
				activity.updateDarkModeIndicator();
				activity.updateLoadImagesIndicator();
				activity.updateSearchEngineLabel();
				updateBlockCounters(activity);
			}

			@Override
			public void onDrawerClosed(@NonNull View arg0) {

			}
		});

		//setup swipe refresh
		SwipeRefreshLayout swipeRefresh = (SwipeRefreshLayout) activity.findViewById(R.id.swipe_refresh);
		swipeRefresh.setOnRefreshListener(new SwipeRefreshLayout.OnRefreshListener() {
			@Override
			public void onRefresh() {
				if (activity.getFocussedWebView()!=null)
					activity.getFocussedWebView().reload();
				swipeRefresh.setRefreshing(false);
			}
		});
		// Push the spinner below the toolbar so it doesn't render behind it
		int toolbarH = activity.getResources().getDimensionPixelSize(R.dimen.actionBarSize);
		swipeRefresh.setProgressViewOffset(false, toolbarH, toolbarH + 96);

	}
	
	
	
	static public int addTransparencyToColor(int alpha, int color) {
		int[] colorARGB = new int[4];

		// Cap the Alpha value at 255. (Happens at around 75% action barHolder
		// opacity)
		if (alpha > 255) {
			colorARGB[0] = 255;
		} else {
			colorARGB[0] = alpha;
		}
		colorARGB[1] = Color.red(color);
		colorARGB[2] = Color.green(color);
		colorARGB[3] = Color.blue(color);

		return Color.argb(colorARGB[0], colorARGB[1], colorARGB[2],
				colorARGB[3]);

	}

	@SuppressLint({"InflateParams", "PrivateResource"})
	static void setUpActionBar(int actionBarType, MainActivity activity) {

		//if activity is restarted actionBarNum could still be set but bar layout is empty
		boolean forceLayout = activity.barHolder.getChildCount()==0;

		if (forceLayout || actionBarType != actionBarNum) {
			switch (actionBarType) {
				case ACTIONBAR_BROWSER:
					activity.barHolder = (LinearLayout) activity.getLayoutInflater().inflate(R.layout.browser_bar, null);

					View seQuickBtn = activity.browserBar.findViewById(R.id.browser_search_engine_quick);
					View secIcon    = activity.browserBar.findViewById(R.id.browser_security_icon);

					// Populate and wire the quick search-engine button
					activity.refreshSearchEngineQuickLabel();
					if (seQuickBtn != null) {
						seQuickBtn.setOnClickListener(v2 -> activity.showSearchEngineQuickPicker(v2));
					}

					(activity.browserBar.findViewById(R.id.browser_searchbar)).setOnFocusChangeListener(new View.OnFocusChangeListener() {
						@Override
						public void onFocusChange(View v, boolean hasFocus) {
							if (!hasFocus){
								activity.refreshURLBar();
								if (seQuickBtn != null) seQuickBtn.setVisibility(View.GONE);
								if (secIcon    != null) secIcon.setVisibility(View.VISIBLE);
							} else {
								activity.hideTabs();
								if (seQuickBtn != null) seQuickBtn.setVisibility(View.VISIBLE);
								if (secIcon    != null) secIcon.setVisibility(View.GONE);
							}
						}
					});

					activity.barHolder.removeAllViews();
					activity.barHolder.addView(activity.browserBar,
							new RelativeLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
					activity.actionBar.setDisplayHomeAsUpEnabled(false);
					activity.actionBar.setCustomView(activity.barHolder);
					break;
				case ACTIONBAR_FIND:
					SetupLayouts.setUpFindBar(activity);
					activity.actionBar.setDisplayHomeAsUpEnabled(false);
					activity.actionBar.setHomeAsUpIndicator(R.drawable.abc_ic_clear_material);
					activity.setUpFindBarListeners();
					TextView findText = activity.actionBar.getCustomView().findViewById(R.id.find_searchbar);
					findText.requestFocus();
					MainActivity.imm.showSoftInput(findText, InputMethodManager.SHOW_IMPLICIT);
					break;

			}

			actionBarNum = actionBarType;
		}
	}



	static void setBarColors(MainActivity activity){
		activity.actionBarControls.setColor(Properties.appProp.actionBarColor);
		activity.barHolder.setBackgroundColor(Color.TRANSPARENT);
		activity.barHolder.requestLayout();
		if (activity.tabsScrollView != null)
			activity.tabsScrollView.setBackgroundColor(Properties.appProp.actionBarColor);

		if (Properties.webpageProp.showBackdrop){
			((ImageView)activity.browserBar.findViewById(R.id.backdrop)).setColorFilter(Color.argb(255, Color.red(Properties.appProp.urlBarColor), Color.green(Properties.appProp.urlBarColor), Color.blue(Properties.appProp.urlBarColor)),PorterDuff.Mode.SRC_ATOP);
			activity.browserBar.findViewById(R.id.backdrop).setAlpha(Color.alpha(Properties.appProp.urlBarColor)/255f);
		}else{
			activity.browserBar.findViewById(R.id.backdrop).setAlpha(0f);
		}


	}
	
	static public void setUpFindBar(MainActivity activity) {
		activity.barHolder.removeAllViews();

		@SuppressLint("InflateParams") View finderBar = inflater.inflate(
				R.layout.browser_bar_find_mode, null);

		ImageView finderBackdrop = finderBar.findViewById(R.id.backdrop);

		RelativeLayout.LayoutParams relativeParams = new RelativeLayout.LayoutParams(
				LayoutParams.MATCH_PARENT, Properties.numToDp(3,activity));
		relativeParams.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);

		// URL barHolder backdrop color
		// ----------------------------------------------
		if (Properties.webpageProp.showBackdrop) {
			// ShowBackdrop is active -> Set chosen backdrop color (with
			// opacity)

			// Apply color filter on backdrop with a little more opacity to make
			// it always visible
			finderBackdrop.setColorFilter(Properties.appProp.urlBarColor, Mode.SRC);
			finderBar.findViewById(R.id.find_searchbar).getBackground().setAlpha(0);
		} else {
			// ShowBackdrop is inactive -> make backdrop invisible but show underlining
			finderBackdrop.setColorFilter(Color.TRANSPARENT, Mode.CLEAR);
			finderBar.findViewById(R.id.find_searchbar).getBackground()
			.setColorFilter(Properties.appProp.primaryIntColor, Mode.SRC_ATOP);
			finderBar.findViewById(R.id.find_searchbar).getBackground().setAlpha(255);


		}

		// Paint the buttons and text with the user selected color
		((ImageButton) finderBar.findViewById(R.id.find_back))
				.setColorFilter(Properties.appProp.primaryIntColor,
						Mode.MULTIPLY);
		((ImageButton) finderBar.findViewById(R.id.find_forward))
				.setColorFilter(Properties.appProp.primaryIntColor,
						Mode.MULTIPLY);
		((ImageButton) finderBar.findViewById(R.id.find_exit))
				.setColorFilter(Properties.appProp.primaryIntColor,
						Mode.MULTIPLY);
		((EditText) finderBar.findViewById(R.id.find_searchbar))
				.setTextColor(Properties.appProp.primaryIntColor);

		activity.barHolder.addView(finderBar, new RelativeLayout.LayoutParams(LayoutParams.MATCH_PARENT, Properties.numToDp(50,activity)));
	}

	static public void dismissFindBar(MainActivity activity){
		activity.actionBarControls.lock(false);
		if (activity.barHolder.findViewById(R.id.find_searchbar)!=null)
			MainActivity.imm.hideSoftInputFromWindow(activity.barHolder.findViewById(R.id.find_searchbar).getWindowToken(),0);
		
		setUpActionBar(ACTIONBAR_BROWSER,activity);

		CustomWebView WV = activity.webLayout.findViewById(R.id.browser_page);
		WV.clearMatches();

		activity.refreshURLBar();
	}


	static LinearLayout LL;
	static LinearLayout sidebarHeader;

	public static void colorizeSidebar(MainActivity activity) {

		if (LL!=null){
			// Remove existing footers to avoid duplicates
			activity.browserListView.removeFooterView(LL); // Remove the view if it's already there
		}

		// Sidebar header (list/grid toggle + tab count)
		if (sidebarHeader != null) {
			activity.browserListView.removeHeaderView(sidebarHeader);
		}
		sidebarHeader = (LinearLayout) inflater.inflate(R.layout.web_sidebar_header, null);


		LL = (LinearLayout) inflater.inflate(R.layout.web_sidebar_footer, null);



		// Determine the text color based on the theme
		int textColor = Color.WHITE; // Default color
		if ("w".equals(Properties.sidebarProp.theme)) {
			textColor = Color.BLACK;
		} else if ("c".equals(Properties.sidebarProp.theme)) {
			textColor = Properties.sidebarProp.sideBarTextColor;
		}

		// Apply text color and icon tint to all TextViews
		ColorStateList iconTint = ColorStateList.valueOf(textColor);
		for (int i = 0; i < LL.getChildCount(); i++) {
			View child = LL.getChildAt(i);
			if (child instanceof TextView) {
				((TextView) child).setTextColor(textColor);
				TextViewCompat.setCompoundDrawableTintList((TextView) child, iconTint);
			} else if (child instanceof ViewGroup) {//Button Grouped with status Icon
				if(((ViewGroup) child).getChildAt(0) instanceof TextView) {
					TextView tv = (TextView) ((ViewGroup) child).getChildAt(0);
					tv.setTextColor(textColor);
					TextViewCompat.setCompoundDrawableTintList(tv, iconTint);
				}
			}
		}

		// Style combined adblock/tracker row (nested layout, not caught by loop above)
		TextView adblockLabel = LL.findViewById(R.id.adblock_row_label);
		if (adblockLabel != null) adblockLabel.setTextColor(textColor);
		for (int countId : new int[]{R.id.adblock_blocked_count, R.id.tracker_blocked_count}) {
			TextView tv = LL.findViewById(countId);
			if (tv != null) { tv.setTextColor(textColor); tv.setAlpha(0.6f); }
		}
		ImageView adblockRowIcon = LL.findViewById(R.id.adblock_row_icon);
		if (adblockRowIcon != null) androidx.core.widget.ImageViewCompat.setImageTintList(adblockRowIcon, iconTint);
		ImageView adblockGearIv = LL.findViewById(R.id.adblock_settings_gear);
		if (adblockGearIv != null) {
			androidx.core.widget.ImageViewCompat.setImageTintList(adblockGearIv, iconTint);
			adblockGearIv.setOnClickListener(v -> {
				if (!PremiumManager.isPremium(activity)) {
					PremiumManager.showUpgradeDialog(activity);
				} else {
					showAdblockUpdateInfo(activity);
				}
			});
			if (!PremiumManager.isPremium(activity)) {
				adblockGearIv.setAlpha(0.25f);
			}
		}

		// Grey out site settings for free users (still clickable to show upgrade)
		View siteSettingsRow = LL.findViewById(R.id.browser_site_settings);
		if (siteSettingsRow != null && !PremiumManager.isPremium(activity)) {
			siteSettingsRow.setAlpha(0.35f);
		}

		// Grey out user agent for free users
		View userAgentRow = LL.findViewById(R.id.browser_user_agent);
		if (userAgentRow != null && !PremiumManager.isPremium(activity)) {
			userAgentRow.setAlpha(0.35f);
			userAgentRow.setOnClickListener(v -> PremiumManager.showUpgradeDialog(activity));
		}

		// Set background color for the sidebar based on the theme
		if ("b".equals(Properties.sidebarProp.theme)) {
			activity.browserListView.setBackgroundColor(Color.argb(254, 17, 17, 17));
		} else if ("w".equals(Properties.sidebarProp.theme)) {
			activity.browserListView.setBackgroundColor(Color.argb(254, 255, 255, 255));
		} else {
			activity.browserListView.setBackgroundColor(Properties.sidebarProp.sideBarColor);
		}

		applyAdblockShieldState(Properties.adBlocking || Properties.trackerBlocking);
		updateBlockCounters(activity);

		View adblockRow = LL.findViewById(R.id.browser_toggle_adblock);
		if (adblockRow != null) {
			adblockRow.setOnLongClickListener(v -> {
				showAdblockUpdateInfo(activity);
				return true;
			});
			if (!PremiumManager.isPremium(activity)) {
				adblockRow.setAlpha(0.35f);
			}
		}

		TextView uaModeLabel = LL.findViewById(R.id.ua_current_mode_label);
		if (uaModeLabel != null) {
			uaModeLabel.setText(getCurrentUALabel(activity));
			uaModeLabel.setTextColor(textColor);
			uaModeLabel.setAlpha(0.6f);
		}

		TextView searchEngineLabel = LL.findViewById(R.id.search_engine_current_label);
		if (searchEngineLabel != null) {
			searchEngineLabel.setText(activity.getCurrentSearchEngineName());
			searchEngineLabel.setTextColor(textColor);
			searchEngineLabel.setAlpha(0.6f);
		}



		// Style sidebar header
		int headerBg;
		if ("b".equals(Properties.sidebarProp.theme)) {
			headerBg = Color.argb(254, 17, 17, 17);
		} else if ("w".equals(Properties.sidebarProp.theme)) {
			headerBg = Color.argb(254, 255, 255, 255);
		} else {
			headerBg = Properties.sidebarProp.sideBarColor;
		}
		sidebarHeader.setBackgroundColor(headerBg);
		TextView tabCountTv = sidebarHeader.findViewById(R.id.sidebar_tab_count);
		if (tabCountTv != null) {
			tabCountTv.setTextColor(textColor);
			tabCountTv.setAlpha(0.6f);
			int n = activity.webWindows != null ? activity.webWindows.size() : 0;
			tabCountTv.setText(activity.getResources().getQuantityString(R.plurals.tab_count_plural, n, n));
		}
		ImageView listBtn = sidebarHeader.findViewById(R.id.header_list_btn);
		ImageView gridBtn = sidebarHeader.findViewById(R.id.header_grid_btn);
		if (listBtn != null) {
			ColorStateList iconTintList = ColorStateList.valueOf(textColor);
			androidx.core.widget.ImageViewCompat.setImageTintList(listBtn, ColorStateList.valueOf(Properties.appProp.primaryIntColor));
			androidx.core.widget.ImageViewCompat.setImageTintList(gridBtn, iconTintList);
			listBtn.setOnClickListener(v -> { /* already in list mode – no-op */ });
			gridBtn.setOnClickListener(v -> activity.showTabOverview());
		}
		ImageView closeAllBtn = sidebarHeader.findViewById(R.id.header_close_all_btn);
		if (closeAllBtn != null) {
			androidx.core.widget.ImageViewCompat.setImageTintList(closeAllBtn, ColorStateList.valueOf(textColor));
			closeAllBtn.setAlpha(0.6f);
			closeAllBtn.setOnClickListener(v -> {
				MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(activity);
				builder.setTitle(R.string.close_all_tabs_title);
				builder.setMessage(R.string.close_all_tabs_message);
				builder.setPositiveButton(activity.getString(android.R.string.yes), (dialog, which) -> {
					activity.closeAllTabs();
					if (activity.drawerLayout != null && activity.browserListView != null) {
						activity.drawerLayout.closeDrawer(activity.browserListView);
					}
				});
				builder.setNegativeButton(activity.getString(android.R.string.cancel), null);
				builder.setCancelable(true);
				builder.show();
			});
		}
		activity.browserListView.addHeaderView(sidebarHeader, null, false);

		activity.browserListView.addFooterView(LL); // Add the newly styled layout as footer
	}

	static void updateSidebarTabCount(MainActivity activity) {
		if (sidebarHeader == null) return;
		TextView tv = sidebarHeader.findViewById(R.id.sidebar_tab_count);
		if (tv == null) return;
		int n = activity.webWindows != null ? activity.webWindows.size() : 0;
		tv.setText(activity.getString(n == 1 ? R.string.sidebar_tab_count_one : R.string.sidebar_tab_count_other, n));
	}
	
	
	
	@SuppressLint({ "InlinedApi", "NewApi" })
	public static void setupWindow(MainActivity activity){
		//enable fullscreen
		if (Properties.appProp.fullscreen)
			activity.getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
					
		int id =activity.getResources().getIdentifier("config_enableTranslucentDecor", "bool", "android");
		
		
		if (Properties.appProp.transparentNav || Properties.appProp.TransparentStatus)
			if (id == 0) {
				if (Build.VERSION.SDK_INT < Build.VERSION_CODES.KITKAT)
					activity.drawerLayout.setSystemUiVisibility(4096);
			}
		
		if (activity.tintManager!=null){
			activity.tintManager.setStatusBarTintEnabled(false);
			activity.tintManager.setNavigationBarTintEnabled(false);
			activity.tintManager = null;
		}

		activity.activity.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION);
		activity.activity.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
		
		if (Properties.appProp.transparentNav || Properties.appProp.TransparentStatus){
			if (id != 0) {
				if (Build.VERSION.SDK_INT<Build.VERSION_CODES.LOLLIPOP){
			        if (Properties.appProp.transparentNav)
						activity.activity.getWindow().setFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION, WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION);
			        
			        if (Properties.appProp.TransparentStatus)
						activity.activity.getWindow().setFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS, WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
				}
		        
		        if (Properties.appProp.TransparentStatus){
					activity.tintManager = new SystemBarTintManager(activity);
					activity.tintManager.setStatusBarTintEnabled(true);
					activity.tintManager.setStatusBarTintColor(Properties.appProp.actionBarColor);
		        	if (Properties.appProp.fullscreen)
						activity.tintManager.setStatusBarAlpha(0.0f);
		        }
		        
		        if (Properties.appProp.transparentNav){
					if (activity.tintManager==null)
						activity.tintManager = new SystemBarTintManager(activity);
					activity.tintManager.setNavigationBarTintEnabled(true);
					activity.tintManager.setNavigationBarAlpha(0f);
				}else{
					if (activity.tintManager!= null){
						activity.tintManager.setNavigationBarAlpha(0f);
						activity.tintManager.setNavigationBarTintEnabled(false);
					}
				}
		    }
		}

		activity.drawerLayout.setScrimColor(Color.TRANSPARENT);
		activity.drawerLayout.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
		activity.contentFrame.setFitsSystemWindows(true);
		activity.browserListView.setY(Tools.getStatusMargine(activity));
		// toolbar.getHeight() is 0 before the first layout pass — defer until measured
		activity.toolbar.post(new Runnable() {
			@Override
			public void run() {
				activity.webLayout.setY(Tools.getStatusMargine(activity));
			}
		});
		

		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
			activity.getWindow().addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
			if (Properties.appProp.transparentNav)
				activity.getWindow().setNavigationBarColor(Properties.appProp.actionBarColor);
			if (Properties.appProp.TransparentStatus)
				activity.getWindow().setStatusBarColor(Properties.appProp.actionBarColor);
			else
				activity.getWindow().setStatusBarColor(Color.BLACK);
	    }
		

	}




    /**
     * Restore tabs that were saved when browser was closed
     */
	static void setupWebWindows(MainActivity activity){
		if (activity.webLayout!=null){

			if (activity.webWindows!=null)
				activity.webWindows.clear();

			((ViewGroup) activity.webLayout.findViewById(R.id.webviewholder)).removeAllViews();

			class LoadRunner implements Runnable{
				MainActivity activity;

				private LoadRunner(MainActivity activity){
					this.activity = activity;
				}

				@Override
				public void run() {
					Bundle mainBundle = new BundleManager(activity).restoreFromPreferences();

					class UIRunner implements Runnable{
						private Bundle mainBundle;
						private UIRunner(Bundle mainBundle){
							this.mainBundle = mainBundle;
						}

						@Override
						public void run() {

							try {
								int numSavedTabs = -1;
								if (mainBundle != null)
									numSavedTabs = mainBundle.getInt("numtabs", -1);

								Intent intent = activity.getIntent();

								//detect if app was opened from a different app to open a site
								boolean urlOpenRequested = (intent.getAction() != null
										&& (intent.getAction().equals(Intent.ACTION_WEB_SEARCH) || intent.getAction().equals(Intent.ACTION_VIEW))
										&& intent.getDataString() != null);

								if (numSavedTabs > 0) {
									Log.d("LB", "RESTORING STATE");

									int tabNumber = mainBundle.getInt("tabnumber", 0);
									for (int I = 0; I < numSavedTabs; I++) {
										CustomWebView wv = new CustomWebView(activity, "na");
										wv.restoreState(mainBundle.getBundle("WV" + I));
										if (wv.getUrl() != null && wv.getUrl().startsWith("file:///android_asset/")
												&& wv.getUrl().contains("home.html") && !wv.getUrl().equals(Properties.webpageProp.assetHomePage)) {
											wv = new CustomWebView(activity, null);
										}
										activity.webWindows.add(wv);
										activity.browserListViewAdapter.notifyDataSetChanged();
									}
									if (!urlOpenRequested)
										((ViewGroup) activity.webLayout.findViewById(R.id.webviewholder)).addView(activity.webWindows.get(tabNumber));
								} else if (numSavedTabs != 0) {//If no InstanceState is found, just add a single page
									if (activity.getIntent().getAction() != null && !activity.getIntent().getAction().equals(Intent.ACTION_WEB_SEARCH)
											&& !activity.getIntent().getAction().equals(Intent.ACTION_VIEW)) {//if page was requested from a different app, do not load home page
										activity.webWindows.add(new CustomWebView(activity, null));
										if (!urlOpenRequested) {

											((ViewGroup) activity.webLayout.findViewById(R.id.webviewholder)).addView(activity.webWindows.get(0));

										}
										activity.browserListViewAdapter.notifyDataSetChanged();
										activity.refreshTabs();
									}
								} else {
									if (!urlOpenRequested)
										activity.displayNoTabsView();
								}

								if (urlOpenRequested) {
									activity.webWindows.add(new CustomWebView(activity, intent.getDataString()));
									((ViewGroup) activity.webLayout.findViewById(R.id.webviewholder)).removeAllViews();
									((ViewGroup) activity.webLayout.findViewById(R.id.webviewholder))
											.addView(activity.webWindows.get(activity.webWindows.size() - 1));
									((EditText) activity.barHolder.findViewById(R.id.browser_searchbar)).setText(intent.getDataString());
									activity.browserListViewAdapter.notifyDataSetChanged();
									activity.refreshTabs();
									activity.notifyTabsChanged();
									Log.d("LB", "onCreate ACTION_VIEW");
								}

							}catch (Exception e){
								e.printStackTrace();
								activity.displayNoTabsView();
							}

						}

					}
					activity.runOnUiThread(new UIRunner(mainBundle));
				}
			}

			new Thread(new LoadRunner(activity)).start();
		}
	}

	private static String hexColons(byte[] bytes) {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < bytes.length; i++) {
			if (i > 0) sb.append(':');
			sb.append(String.format("%02X", bytes[i]));
		}
		return sb.toString();
	}

	public static void updateSuggestionsAdapter(MainActivity activity) {
		AppCompatAutoCompleteTextView searchBar = activity.browserBar != null
				? activity.browserBar.findViewById(R.id.browser_searchbar) : null;
		if (searchBar == null) return;
		if (!Properties.webpageProp.disablesuggestions && !activity.isPrivateMode) {
			searchBar.setAdapter(new BrowserBarAdapter(activity));
		} else {
			searchBar.setAdapter(null);
		}
	}

	public static void updateUAModeLabel(MainActivity activity) {
		if (LL != null) {
			TextView uaModeLabel = LL.findViewById(R.id.ua_current_mode_label);
			if (uaModeLabel != null) {
				uaModeLabel.setText(getCurrentUALabel(activity));
			}
		}
	}

	private static String getCurrentUALabel(MainActivity activity) {
		if (activity.isPrivateMode) return activity.getString(R.string.user_agent_mode_private);
		switch (Properties.webpageProp.user_agent_mode) {
			case "desktop": return activity.getString(R.string.user_agent_mode_desktop);
			case "preset":
				switch (Properties.webpageProp.user_agent_preset) {
					case "chrome_windows":  return activity.getString(R.string.ua_preset_chrome_windows);
					case "firefox_windows": return activity.getString(R.string.ua_preset_firefox_windows);
					case "safari_macos":    return activity.getString(R.string.ua_preset_safari_macos);
					case "chrome_macos":    return activity.getString(R.string.ua_preset_chrome_macos);
					case "firefox_macos":   return activity.getString(R.string.ua_preset_firefox_macos);
					case "chrome_ios":      return activity.getString(R.string.ua_preset_chrome_ios);
					case "safari_ios":      return activity.getString(R.string.ua_preset_safari_ios);
					case "chrome_linux":    return activity.getString(R.string.ua_preset_chrome_linux);
					case "firefox_linux":   return activity.getString(R.string.ua_preset_firefox_linux);
					case "chrome_android":  return activity.getString(R.string.ua_preset_chrome_android);
					case "firefox_android": return activity.getString(R.string.ua_preset_firefox_android);
					case "safari_iphone":   return activity.getString(R.string.ua_preset_safari_iphone);
					default:                return activity.getString(R.string.user_agent_mode_preset);
				}
			case "custom": return activity.getString(R.string.user_agent_mode_custom);
			default:       return activity.getString(R.string.user_agent_mode_auto);
		}
	}

	/** Extracts the underlying X509Certificate from an SslCertificate. */
	private static java.security.cert.X509Certificate getX509Certificate(SslCertificate cert) {
		if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
			return cert.getX509Certificate();
		}
		// Pre-Q: pull DER bytes out of the bundle that saveState() stores
		try {
			android.os.Bundle bundle = SslCertificate.saveState(cert);
			byte[] bytes = bundle.getByteArray("x509-certificate");
			if (bytes != null) {
				java.security.cert.CertificateFactory cf =
						java.security.cert.CertificateFactory.getInstance("X.509");
				return (java.security.cert.X509Certificate)
						cf.generateCertificate(new java.io.ByteArrayInputStream(bytes));
			}
		} catch (Exception ignored) {}
		return null;
	}

	// --- Ad-block shield state helpers ---

	static void applyAdblockShieldState(boolean anyBlocking) {
 		if (LL == null) return;
 		ImageView circleIcon = LL.findViewById(R.id.status_toggle_adblock_icon);
 		ImageView shieldIcon = LL.findViewById(R.id.adblock_icon_overlay_shield_icon);
 		if (circleIcon == null || shieldIcon == null) return;
 		circleIcon.setImageResource(anyBlocking ? R.drawable.circle_green : R.drawable.circle_red);
 		shieldIcon.setVisibility(anyBlocking ? View.VISIBLE : View.GONE);
 		shieldIcon.setAlpha(1.0f);
 		shieldIcon.clearColorFilter();
 	}

	static void applyAdblockShieldLoading() {
 		if (LL == null) return;
 		ImageView circleIcon = LL.findViewById(R.id.status_toggle_adblock_icon);
 		ImageView shieldIcon = LL.findViewById(R.id.adblock_icon_overlay_shield_icon);
 		if (circleIcon == null || shieldIcon == null) return;
 		circleIcon.setImageResource(R.drawable.circle_orange);
 		shieldIcon.setVisibility(View.GONE);
 		shieldIcon.setAlpha(1.0f);
 		shieldIcon.clearColorFilter();
 	}

	static void updateBlockCounters(MainActivity activity) {
		if (LL == null) return;
		TextView adCount = LL.findViewById(R.id.adblock_blocked_count);
		if (adCount != null) {
			adCount.setText(activity.getString(R.string.ads_blocked_format,
				Properties.adBlockCount.get()));
		}
		TextView trackerCount = LL.findViewById(R.id.tracker_blocked_count);
		if (trackerCount != null) {
			trackerCount.setText(activity.getString(R.string.trackers_blocked_format,
				Properties.trackerBlockCount.get()));
		}
	}

	static void showAdblockUpdateInfo(MainActivity activity) {
		android.content.SharedPreferences prefs =
			activity.getSharedPreferences("ad_block_prefs", android.content.Context.MODE_PRIVATE);
		long lastUpdate = prefs.getLong("last_download_time", 0);

		String dateStr;
		if (lastUpdate == 0) {
			dateStr = activity.getString(R.string.adblock_info_never_downloaded);
		} else {
			java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat(
				"MMM d, yyyy 'at' h:mm a", java.util.Locale.getDefault());
			dateStr = activity.getString(R.string.adblock_info_last_updated,
				sdf.format(new java.util.Date(lastUpdate)));
		}

		int hostCount = Properties.adBlockHosts != null ? Properties.adBlockHosts.size() : 0;
		int trackerCount = Properties.trackerHosts != null ? Properties.trackerHosts.size() : 0;
		String notLoaded = activity.getString(R.string.adblock_info_not_loaded);

		android.view.View dlgView = android.view.LayoutInflater.from(activity)
			.inflate(R.layout.dialog_adblock_info, null);

		TextView lastUpdatedTv = dlgView.findViewById(R.id.dlg_last_updated);
		lastUpdatedTv.setText(dateStr);

		TextView adCountTv = dlgView.findViewById(R.id.dlg_adblock_count);
		adCountTv.setText(activity.getString(R.string.adblock_info_hosts,
			hostCount > 0 ? activity.getString(R.string.adblock_info_entries, hostCount) : notLoaded));

		TextView trackerCountTv = dlgView.findViewById(R.id.dlg_tracker_count);
		trackerCountTv.setText(activity.getString(R.string.adblock_info_trackers,
			trackerCount > 0 ? activity.getString(R.string.adblock_info_entries, trackerCount) : notLoaded));

		androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
			.setView(dlgView)
			.create();

		Runnable triggerDownload = () -> {
			dialog.dismiss();
			android.widget.Toast.makeText(activity, R.string.download_started, android.widget.Toast.LENGTH_SHORT).show();
			applyAdblockShieldLoading();
			DownloadHostsFileTask task = new DownloadHostsFileTask(activity, true);
			task.setDownloadFinishListener(() -> activity.runOnUiThread(() ->
				applyAdblockShieldState(Properties.adBlocking || Properties.trackerBlocking)));
			task.execute();
		};

		dlgView.findViewById(R.id.dlg_btn_update_adblock).setOnClickListener(v -> triggerDownload.run());
		dlgView.findViewById(R.id.dlg_btn_update_tracker).setOnClickListener(v -> triggerDownload.run());
		dlgView.findViewById(R.id.dlg_btn_update_both).setOnClickListener(v -> triggerDownload.run());
		dlgView.findViewById(R.id.dlg_btn_cancel).setOnClickListener(v -> dialog.dismiss());

		dialog.show();
	}

	/** Show the full SSL certificate info dialog. */
	static void showCertificateDialog(MainActivity activity, CustomWebView wv) {
		SslCertificate cert = wv != null ? wv.getCertificate() : null;
		MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(activity);
		if (cert != null) {
			java.security.cert.X509Certificate x509 = getX509Certificate(cert);
			StringBuilder msg = new StringBuilder();
			if (x509 != null) {
				msg.append(activity.getString(R.string.cert_version)).append("\nV").append(x509.getVersion()).append("\n\n");
				String serial = x509.getSerialNumber().toString(16).toUpperCase();
				if (serial.length() % 2 != 0) serial = "0" + serial;
				StringBuilder serialFmt = new StringBuilder();
				for (int i = 0; i < serial.length(); i++) {
					if (i > 0 && i % 2 == 0) serialFmt.append(':');
					serialFmt.append(serial.charAt(i));
				}
				msg.append(activity.getString(R.string.cert_serial_number)).append("\n").append(serialFmt).append("\n\n");
				msg.append(activity.getString(R.string.cert_subject)).append("\n").append(x509.getSubjectDN().getName()).append("\n\n");
				try {
					java.util.Collection<java.util.List<?>> sans = x509.getSubjectAlternativeNames();
					if (sans != null && !sans.isEmpty()) {
						StringBuilder sanStr = new StringBuilder();
						for (java.util.List<?> san : sans) {
							Integer type = (Integer) san.get(0);
							String val = san.get(1).toString();
							if (type == 2) sanStr.append(activity.getString(R.string.cert_san_dns, val)).append("\n");
							else if (type == 7) sanStr.append(activity.getString(R.string.cert_san_ip, val)).append("\n");
							else sanStr.append(val).append("\n");
						}
						msg.append(activity.getString(R.string.cert_san)).append("\n").append(sanStr).append("\n");
					}
				} catch (Exception ignored) {}
				msg.append(activity.getString(R.string.cert_issuer)).append("\n").append(x509.getIssuerDN().getName()).append("\n\n");
				msg.append(activity.getString(R.string.cert_valid_from)).append("\n").append(x509.getNotBefore()).append("\n\n");
				msg.append(activity.getString(R.string.cert_valid_to)).append("\n").append(x509.getNotAfter()).append("\n\n");
				msg.append(activity.getString(R.string.cert_signature_algorithm)).append("\n").append(x509.getSigAlgName()).append("\n\n");
				java.security.PublicKey pk = x509.getPublicKey();
				msg.append(activity.getString(R.string.cert_public_key_algorithm)).append("\n").append(pk.getAlgorithm()).append("\n\n");
				if (pk instanceof java.security.interfaces.RSAPublicKey) {
					java.security.interfaces.RSAPublicKey rsa = (java.security.interfaces.RSAPublicKey) pk;
					msg.append(activity.getString(R.string.cert_key_size)).append("\n").append(rsa.getModulus().bitLength()).append("-bit\n\n");
					msg.append(activity.getString(R.string.cert_public_exponent)).append("\n").append(rsa.getPublicExponent()).append("\n\n");
					String mod = rsa.getModulus().toString(16).toUpperCase();
					if (mod.length() % 2 != 0) mod = "0" + mod;
					StringBuilder modFmt = new StringBuilder();
					for (int i = 0; i < mod.length(); i++) {
						if (i > 0 && i % 2 == 0) modFmt.append(i % 32 == 0 ? '\n' : ':');
						modFmt.append(mod.charAt(i));
					}
					msg.append(activity.getString(R.string.cert_modulus)).append("\n").append(modFmt).append("\n\n");
				} else if (pk instanceof java.security.interfaces.ECPublicKey) {
					java.security.interfaces.ECPublicKey ec = (java.security.interfaces.ECPublicKey) pk;
					msg.append(activity.getString(R.string.cert_key_size)).append("\n").append(ec.getParams().getCurve().getField().getFieldSize()).append("-bit\n\n");
					java.security.spec.ECPoint w = ec.getW();
					msg.append(activity.getString(R.string.cert_public_point_x)).append("\n").append(w.getAffineX().toString(16).toUpperCase()).append("\n\n");
					msg.append(activity.getString(R.string.cert_public_point_y)).append("\n").append(w.getAffineY().toString(16).toUpperCase()).append("\n\n");
				} else {
					String b64 = android.util.Base64.encodeToString(pk.getEncoded(), android.util.Base64.DEFAULT);
					msg.append(activity.getString(R.string.cert_public_key_base64)).append("\n").append(b64).append("\n");
				}
				boolean[] ku = x509.getKeyUsage();
				if (ku != null) {
					String[] kuNames = {activity.getString(R.string.cert_ku_digital_signature),activity.getString(R.string.cert_ku_non_repudiation),activity.getString(R.string.cert_ku_key_encipherment),
							activity.getString(R.string.cert_ku_data_encipherment),activity.getString(R.string.cert_ku_key_agreement),activity.getString(R.string.cert_ku_key_cert_sign),activity.getString(R.string.cert_ku_crl_sign),
							activity.getString(R.string.cert_ku_encipher_only),activity.getString(R.string.cert_ku_decipher_only)};
					StringBuilder kuStr = new StringBuilder();
					for (int i = 0; i < ku.length && i < kuNames.length; i++)
						if (ku[i]) { if (kuStr.length() > 0) kuStr.append(", "); kuStr.append(kuNames[i]); }
					if (kuStr.length() > 0)
						msg.append(activity.getString(R.string.cert_key_usage)).append("\n").append(kuStr).append("\n\n");
				}
				try {
					java.util.List<String> ekus = x509.getExtendedKeyUsage();
					if (ekus != null && !ekus.isEmpty()) {
						java.util.Map<String,String> oidNames = new java.util.HashMap<>();
						oidNames.put("1.3.6.1.5.5.7.3.1",activity.getString(R.string.cert_eku_server_auth));
						oidNames.put("1.3.6.1.5.5.7.3.2",activity.getString(R.string.cert_eku_client_auth));
						oidNames.put("1.3.6.1.5.5.7.3.3",activity.getString(R.string.cert_eku_code_signing));
						oidNames.put("1.3.6.1.5.5.7.3.4",activity.getString(R.string.cert_eku_email_protection));
						StringBuilder ekuStr = new StringBuilder();
						for (String oid : ekus) {
							if (ekuStr.length() > 0) ekuStr.append("\n");
							ekuStr.append(oidNames.containsKey(oid) ? oidNames.get(oid) : oid);
						}
						msg.append(activity.getString(R.string.cert_extended_key_usage)).append("\n").append(ekuStr).append("\n\n");
					}
				} catch (Exception ignored) {}
				int bc = x509.getBasicConstraints();
				msg.append(activity.getString(R.string.cert_ca)).append("\n").append(bc >= 0 ? activity.getString(R.string.cert_yes) : activity.getString(R.string.cert_no)).append("\n\n");
				try {
					byte[] der = x509.getEncoded();
					java.security.MessageDigest sha1 = java.security.MessageDigest.getInstance("SHA-1");
					java.security.MessageDigest sha256 = java.security.MessageDigest.getInstance("SHA-256");
					msg.append(activity.getString(R.string.cert_sha1_fingerprint)).append("\n").append(hexColons(sha1.digest(der))).append("\n\n");
					msg.append(activity.getString(R.string.cert_sha256_fingerprint)).append("\n").append(hexColons(sha256.digest(der)));
				} catch (Exception ignored) {}
			} else {
				SslCertificate.DName issuedTo = cert.getIssuedTo();
				SslCertificate.DName issuedBy = cert.getIssuedBy();
				msg.append(activity.getString(R.string.cert_subject)).append("\nCN=").append(issuedTo.getCName());
				if (!issuedTo.getOName().isEmpty()) msg.append(", O=").append(issuedTo.getOName());
				msg.append("\n\n").append(activity.getString(R.string.cert_issuer)).append("\nCN=").append(issuedBy.getCName());
				if (!issuedBy.getOName().isEmpty()) msg.append(", O=").append(issuedBy.getOName());
				msg.append("\n\n").append(activity.getString(R.string.cert_valid_from)).append("\n").append(cert.getValidNotBefore());
				msg.append("\n\n").append(activity.getString(R.string.cert_valid_to)).append("\n").append(cert.getValidNotAfter());
			}
			builder.setTitle(activity.getString(R.string.security_secure));
			builder.setMessage(msg.toString());
		} else {
			builder.setTitle(activity.getString(R.string.security_insecure));
			builder.setMessage(activity.getString(R.string.security_insecure_message));
		}
		builder.setPositiveButton(android.R.string.ok, null);
		builder.show();
	}

	/** Show a clean cookie list with per-item and bulk clear. */
	@SuppressWarnings("deprecation")
	static void showCookiesDialog(MainActivity activity, CustomWebView wv) {
		String url = wv != null ? wv.getUrl() : null;
		if (url == null || url.isEmpty()) url = wv != null ? wv.lastValidUrl : null;
		if (url == null || url.isEmpty()) {
			MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(activity);
			builder.setTitle(R.string.security_icon_cookies);
			builder.setMessage(R.string.cookies_no_page_loaded);
			builder.setPositiveButton(android.R.string.ok, null);
			builder.show();
			return;
		}

		final String cookieUrl = url;
		final String host = Tools.extractHost(url);
		final CookieManager cm = CookieManager.getInstance();
		MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(activity);
		builder.setTitle(R.string.security_icon_cookies);

		LinearLayout container = new LinearLayout(activity);
		container.setOrientation(LinearLayout.VERTICAL);
		container.setPadding(32, 16, 32, 16);

		// Show loading state
		TextView loadingTv = new TextView(activity);
		loadingTv.setText(R.string.cookies_loading);
		loadingTv.setPadding(0, 24, 0, 24);
		loadingTv.setGravity(android.view.Gravity.CENTER);
		container.addView(loadingTv);

		builder.setView(container);
		builder.setPositiveButton(android.R.string.ok, null);
		AlertDialog dialog = builder.show();

		// Collect cookies via multiple strategies
		final java.util.LinkedHashMap<String, String> cookieMap = new java.util.LinkedHashMap<>();

		// Strategy 1: Try getCookie with many URL variations synchronously
		for (String tryUrl : new String[]{url, "https://" + host, "http://" + host}) {
			if (tryUrl != null) {
				String cookies = cm.getCookie(tryUrl);
				if (cookies != null && !cookies.isEmpty()) {
					parseCookies(cookies, cookieMap);
				}
			}
		}

		// Also try listing all cookies via JS evaluation in the WebView
		if (wv != null) {
			wv.evaluateJavascript("(function(){var c=document.cookie;if(!c)return null;var p=c.split(';');var r=[];for(var i=0;i<p.length;i++){var kv=p[i].trim().split('=');r.push({n:kv[0],v:kv.slice(1).join('=')});}return JSON.stringify(r);})()", value -> {
				String json = value != null ? value.replace("\"", "") : null;
				if (json != null && !json.equals("null") && !json.isEmpty()) {
					try {
						org.json.JSONArray arr = new org.json.JSONArray(json);
						for (int i = 0; i < arr.length(); i++) {
							org.json.JSONObject obj = arr.getJSONObject(i);
							String n = obj.optString("n", "");
							String v = obj.optString("v", "");
							cookieMap.putIfAbsent(n, v);
						}
					} catch (Exception ignored) {}
				}

				// Build UI on main thread
				activity.runOnUiThread(() -> {
					container.removeView(loadingTv);
					buildCookieList(activity, cookieUrl, host, cm, cookieMap, dialog, wv, container);
				});
			});
		} else {
			activity.runOnUiThread(() -> {
				container.removeView(loadingTv);
				buildCookieList(activity, cookieUrl, host, cm, cookieMap, dialog, wv, container);
			});
		}
	}

	/** Build the cookie list UI with checkboxes, clear buttons. */
	static void buildCookieList(MainActivity activity, String cookieUrl, String host, CookieManager cm,
	                             java.util.LinkedHashMap<String, String> cookieMap,
	                             AlertDialog dialog, CustomWebView wv, LinearLayout container) {

		if (!cookieMap.isEmpty()) {
			TextView hostHeader = new TextView(activity);
			hostHeader.setText(activity.getString(R.string.cookies_for_host, host));
			hostHeader.setTypeface(null, Typeface.BOLD);
			hostHeader.setTextSize(16f);
			hostHeader.setTextColor(Color.BLACK);
			hostHeader.setPadding(0, 8, 0, 8);
			container.addView(hostHeader);

			ScrollView scroll = new ScrollView(activity);
			LinearLayout list = new LinearLayout(activity);
			list.setOrientation(LinearLayout.VERTICAL);

			for (java.util.Map.Entry<String, String> entry : cookieMap.entrySet()) {
				LinearLayout row = new LinearLayout(activity);
				row.setOrientation(LinearLayout.HORIZONTAL);
				row.setPadding(8, 8, 8, 8);

				CheckBox cb = new CheckBox(activity);

				LinearLayout info = new LinearLayout(activity);
				info.setOrientation(LinearLayout.VERTICAL);
				info.setLayoutParams(new LinearLayout.LayoutParams(
						LinearLayout.LayoutParams.MATCH_PARENT,
						LinearLayout.LayoutParams.WRAP_CONTENT));
				info.setPadding(8, 0, 0, 0);

				TextView nameTv = new TextView(activity);
				nameTv.setText(entry.getKey());
				nameTv.setTypeface(null, Typeface.BOLD);
				nameTv.setTextColor(Color.BLACK);

				String value = entry.getValue() != null ? entry.getValue() : "";
				TextView valueTv = new TextView(activity);
				if (value.length() > 80) value = value.substring(0, 77) + "...";
				valueTv.setText(activity.getString(R.string.cookie_value, value));
				valueTv.setTextColor(Color.GRAY);
				valueTv.setTextSize(12f);

				info.addView(nameTv);
				info.addView(valueTv);
				row.addView(cb);
				row.addView(info);
				row.setTag(entry.getKey());

				row.setOnClickListener(rowView -> {
					ViewGroup vg = (ViewGroup) rowView;
					for (int i = 0; i < vg.getChildCount(); i++) {
						if (vg.getChildAt(i) instanceof CheckBox) {
							((CheckBox) vg.getChildAt(i)).setChecked(!((CheckBox) vg.getChildAt(i)).isChecked());
							break;
						}
					}
				});
				list.addView(row, new LinearLayout.LayoutParams(
						LinearLayout.LayoutParams.MATCH_PARENT,
						LinearLayout.LayoutParams.WRAP_CONTENT));
			}
			scroll.addView(list);
			container.addView(scroll, new LinearLayout.LayoutParams(
					LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

			LinearLayout btnRow = new LinearLayout(activity);
			btnRow.setOrientation(LinearLayout.HORIZONTAL);
			btnRow.setGravity(android.view.Gravity.END);
			btnRow.setPadding(0, 16, 0, 0);

			android.widget.Button clearSelected = new android.widget.Button(activity);
			clearSelected.setText(R.string.cookies_clear_selected);
			clearSelected.setMinWidth(0);
			clearSelected.setOnClickListener(v -> {
				for (int i = 0; i < list.getChildCount(); i++) {
					LinearLayout r = (LinearLayout) list.getChildAt(i);
					String cname = (String) r.getTag();
					boolean checked = false;
					for (int j = 0; j < r.getChildCount(); j++) {
						if (r.getChildAt(j) instanceof CheckBox) {
							checked = ((CheckBox) r.getChildAt(j)).isChecked();
							break;
						}
					}
					if (checked) {
						cm.setCookie(cookieUrl, cname + "=; Max-Age=0; domain=" + host);
					}
				}
				cm.flush();
				dialog.dismiss();
				if (wv != null) wv.reload();
			});
			btnRow.addView(clearSelected, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

			android.widget.Button clearAll = new android.widget.Button(activity);
			clearAll.setText(R.string.site_settings_list_clear_all);
			clearAll.setMinWidth(0);
			clearAll.setPadding(16, 0, 0, 0);
			clearAll.setOnClickListener(v -> {
				if (host != null) {
					cm.setCookie("https://" + host, "");
					cm.setCookie("http://" + host, "");
				}
				cm.flush();
				dialog.dismiss();
				if (wv != null) wv.reload();
			});
			btnRow.addView(clearAll, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

			container.addView(btnRow);
		} else {
			TextView empty = new TextView(activity);
			empty.setText(R.string.cookies_empty);
			empty.setPadding(0, 24, 0, 24);
			empty.setGravity(android.view.Gravity.CENTER);
			container.addView(empty);
		}
	}

	static void parseCookies(String cookies, java.util.LinkedHashMap<String, String> map) {
		if (cookies == null) return;
		for (String pair : cookies.split(";")) {
			int idx = pair.indexOf('=');
			if (idx > 0) {
				String name = pair.substring(0, idx).trim();
				String value = pair.substring(idx + 1).trim();
				map.putIfAbsent(name, value);
			}
		}
	}
}