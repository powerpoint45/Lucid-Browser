package com.powerpoint45.lucidbrowser;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import android.content.Intent;
import android.net.http.SslCertificate;
import android.graphics.Color;
import android.graphics.PorterDuff;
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
import android.widget.AdapterView;
import android.widget.AdapterView.OnItemClickListener;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;

import android.content.res.ColorStateList;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.widget.AppCompatAutoCompleteTextView;
import androidx.core.widget.TextViewCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.drawerlayout.widget.DrawerLayout.DrawerListener;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.powerpoint45.lucidbrowserpro.R;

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


		// Security icon click — show certificate info
		View securityIcon = activity.barHolder.findViewById(R.id.browser_security_icon);
		if (securityIcon != null) {
			securityIcon.setOnClickListener(v -> {
				CustomWebView wv = activity.getFocussedWebView();
				SslCertificate cert = wv != null ? wv.getCertificate() : null;
				AlertDialog.Builder builder = new AlertDialog.Builder(activity);
				if (cert != null) {
					java.security.cert.X509Certificate x509 = getX509Certificate(cert);
					StringBuilder msg = new StringBuilder();
					if (x509 != null) {
						// Version
						msg.append("Version\n").append("V").append(x509.getVersion()).append("\n\n");

						// Serial number
						String serial = x509.getSerialNumber().toString(16).toUpperCase();
						if (serial.length() % 2 != 0) serial = "0" + serial;
						StringBuilder serialFmt = new StringBuilder();
						for (int i = 0; i < serial.length(); i++) {
							if (i > 0 && i % 2 == 0) serialFmt.append(':');
							serialFmt.append(serial.charAt(i));
						}
						msg.append("Serial number\n").append(serialFmt).append("\n\n");

						// Subject
						msg.append("Subject\n").append(x509.getSubjectDN().getName()).append("\n\n");

						// Subject Alternative Names
						try {
							java.util.Collection<java.util.List<?>> sans = x509.getSubjectAlternativeNames();
							if (sans != null && !sans.isEmpty()) {
								StringBuilder sanStr = new StringBuilder();
								for (java.util.List<?> san : sans) {
									Integer type = (Integer) san.get(0);
									String val = san.get(1).toString();
									if (type == 2) sanStr.append("DNS: ").append(val).append("\n");
									else if (type == 7) sanStr.append("IP: ").append(val).append("\n");
									else sanStr.append(val).append("\n");
								}
								msg.append("Subject Alternative Names\n").append(sanStr).append("\n");
							}
						} catch (Exception ignored) {}

						// Issuer
						msg.append("Issuer\n").append(x509.getIssuerDN().getName()).append("\n\n");

						// Validity
						msg.append("Valid from\n").append(x509.getNotBefore()).append("\n\n");
						msg.append("Valid to\n").append(x509.getNotAfter()).append("\n\n");

						// Signature algorithm
						msg.append("Signature algorithm\n").append(x509.getSigAlgName()).append("\n\n");

						// Public key — full details
						java.security.PublicKey pk = x509.getPublicKey();
						msg.append("Public key algorithm\n").append(pk.getAlgorithm()).append("\n\n");
						if (pk instanceof java.security.interfaces.RSAPublicKey) {
							java.security.interfaces.RSAPublicKey rsa = (java.security.interfaces.RSAPublicKey) pk;
							int bits = rsa.getModulus().bitLength();
							msg.append("Key size\n").append(bits).append("-bit\n\n");
							msg.append("Public exponent\n").append(rsa.getPublicExponent()).append("\n\n");
							String mod = rsa.getModulus().toString(16).toUpperCase();
							if (mod.length() % 2 != 0) mod = "0" + mod;
							StringBuilder modFmt = new StringBuilder();
							for (int i = 0; i < mod.length(); i++) {
								if (i > 0 && i % 2 == 0) modFmt.append(i % 32 == 0 ? '\n' : ':');
								modFmt.append(mod.charAt(i));
							}
							msg.append("Modulus\n").append(modFmt).append("\n\n");
						} else if (pk instanceof java.security.interfaces.ECPublicKey) {
							java.security.interfaces.ECPublicKey ec = (java.security.interfaces.ECPublicKey) pk;
							int bits = ec.getParams().getCurve().getField().getFieldSize();
							msg.append("Key size\n").append(bits).append("-bit\n\n");
							java.security.spec.ECPoint w = ec.getW();
							msg.append("Public point X\n").append(w.getAffineX().toString(16).toUpperCase()).append("\n\n");
							msg.append("Public point Y\n").append(w.getAffineY().toString(16).toUpperCase()).append("\n\n");
						} else {
							// Generic: show base64-encoded SubjectPublicKeyInfo
							String b64 = android.util.Base64.encodeToString(pk.getEncoded(), android.util.Base64.DEFAULT);
							msg.append("Public key (Base64)\n").append(b64).append("\n");
						}

						// Key usage
						boolean[] ku = x509.getKeyUsage();
						if (ku != null) {
							String[] kuNames = {"Digital Signature","Non Repudiation","Key Encipherment",
									"Data Encipherment","Key Agreement","Key Cert Sign","CRL Sign",
									"Encipher Only","Decipher Only"};
							StringBuilder kuStr = new StringBuilder();
							for (int i = 0; i < ku.length && i < kuNames.length; i++)
								if (ku[i]) { if (kuStr.length() > 0) kuStr.append(", "); kuStr.append(kuNames[i]); }
							if (kuStr.length() > 0)
								msg.append("Key usage\n").append(kuStr).append("\n\n");
						}

						// Extended key usage
						try {
							java.util.List<String> ekus = x509.getExtendedKeyUsage();
							if (ekus != null && !ekus.isEmpty()) {
								java.util.Map<String,String> oidNames = new java.util.HashMap<>();
								oidNames.put("1.3.6.1.5.5.7.3.1","TLS Web Server Authentication");
								oidNames.put("1.3.6.1.5.5.7.3.2","TLS Web Client Authentication");
								oidNames.put("1.3.6.1.5.5.7.3.3","Code Signing");
								oidNames.put("1.3.6.1.5.5.7.3.4","Email Protection");
								StringBuilder ekuStr = new StringBuilder();
								for (String oid : ekus) {
									if (ekuStr.length() > 0) ekuStr.append("\n");
									ekuStr.append(oidNames.containsKey(oid) ? oidNames.get(oid) : oid);
								}
								msg.append("Extended key usage\n").append(ekuStr).append("\n\n");
							}
						} catch (Exception ignored) {}

						// Basic constraints
						int bc = x509.getBasicConstraints();
						msg.append("CA certificate\n").append(bc >= 0 ? "Yes" : "No").append("\n\n");

						// Fingerprints
						try {
							byte[] der = x509.getEncoded();
							java.security.MessageDigest sha1 = java.security.MessageDigest.getInstance("SHA-1");
							java.security.MessageDigest sha256 = java.security.MessageDigest.getInstance("SHA-256");
							msg.append("SHA-1 fingerprint\n").append(hexColons(sha1.digest(der))).append("\n\n");
							msg.append("SHA-256 fingerprint\n").append(hexColons(sha256.digest(der)));
						} catch (Exception ignored) {}
					} else {
						// Fallback to basic SslCertificate fields
						SslCertificate.DName issuedTo = cert.getIssuedTo();
						SslCertificate.DName issuedBy = cert.getIssuedBy();
						msg.append("Subject\nCN=").append(issuedTo.getCName());
						if (!issuedTo.getOName().isEmpty()) msg.append(", O=").append(issuedTo.getOName());
						msg.append("\n\nIssuer\nCN=").append(issuedBy.getCName());
						if (!issuedBy.getOName().isEmpty()) msg.append(", O=").append(issuedBy.getOName());
						msg.append("\n\nValid from\n").append(cert.getValidNotBefore());
						msg.append("\n\nValid to\n").append(cert.getValidNotAfter());
					}
					builder.setTitle(activity.getString(R.string.security_secure));
					builder.setMessage(msg.toString());
				} else {
					builder.setTitle(activity.getString(R.string.security_insecure));
					builder.setMessage("This site does not use HTTPS. Information you send could be visible to others.");
				}
				builder.setPositiveButton(android.R.string.ok, null);
				builder.show();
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
			adblockGearIv.setOnClickListener(v -> showAdblockUpdateInfo(activity));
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
		activity.browserListView.addHeaderView(sidebarHeader, null, false);

		activity.browserListView.addFooterView(LL); // Add the newly styled layout as footer
	}

	static void updateSidebarTabCount(MainActivity activity) {
		if (sidebarHeader == null) return;
		TextView tv = sidebarHeader.findViewById(R.id.sidebar_tab_count);
		if (tv == null) return;
		int n = activity.webWindows != null ? activity.webWindows.size() : 0;
		tv.setText(n + (n == 1 ? " Tab" : " Tabs"));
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
		shieldIcon.setAlpha(anyBlocking ? 1.0f : 0.3f);
		if (anyBlocking) shieldIcon.clearColorFilter();
		else shieldIcon.setColorFilter(android.graphics.Color.GRAY, android.graphics.PorterDuff.Mode.MULTIPLY);
	}

	static void applyAdblockShieldLoading() {
		if (LL == null) return;
		ImageView circleIcon = LL.findViewById(R.id.status_toggle_adblock_icon);
		ImageView shieldIcon = LL.findViewById(R.id.adblock_icon_overlay_shield_icon);
		if (circleIcon == null || shieldIcon == null) return;
		circleIcon.setImageResource(R.drawable.circle_orange);
		shieldIcon.setAlpha(0.3f);
		shieldIcon.setColorFilter(android.graphics.Color.GRAY, android.graphics.PorterDuff.Mode.MULTIPLY);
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
}