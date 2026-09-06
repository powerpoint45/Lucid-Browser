package views;

import android.annotation.SuppressLint;
import android.app.Activity;
import androidx.appcompat.app.AlertDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import android.app.DownloadManager;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;

import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.Log;
import android.view.ViewTreeObserver;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.WebBackForwardList;
import android.webkit.WebSettings;

import android.webkit.WebView;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;

import com.powerpoint45.lucidbrowser.CustomWebViewClient;
import com.powerpoint45.lucidbrowser.MainActivity;
import com.powerpoint45.lucidbrowser.Properties;
import com.powerpoint45.lucidbrowser.SiteSettingsManager;
import com.powerpoint45.lucidbrowser.Tools;
import com.powerpoint45.lucidbrowser.VideoEnabledWebChromeClient;
import com.powerpoint45.lucidbrowser.WebAddress;
import com.powerpoint45.lucidbrowserpro.R;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;


public class CustomWebView extends WebView {

	private static Field sConfigCallback;
	protected WeakReference<MainActivity> activityRef;
	private static String origionalUserAgent;
	static DownloadManager.Request request;
	public CustomWebViewClient client;

	static {
		try {
			sConfigCallback = Class.forName("android.webkit.BrowserFrame").getDeclaredField("sConfigCallback");
			sConfigCallback.setAccessible(true);
		} catch (Exception e) {
			// ignored
		}

	}


	private boolean videoPlaying;
	VideoEnabledWebChromeClient chromeClient;
	private android.view.GestureDetector swipeDetector;

	// Cached effective settings for current page (set by applySiteSettings)
	public volatile boolean effectiveAdBlocking = true;
	public volatile boolean effectiveTrackerBlocking = true;
	public volatile boolean imagesBlocked = false;
	public volatile boolean currentHostHasOverrides = false;
	public volatile String currentOverrideHost = null;
	// Last confirmed http/https URL — fallback when getUrl() returns about:blank
	public String lastValidUrl = null;

	private static final float SWIPE_MIN_VELOCITY = 800f;  // dp/s
	private static final float SWIPE_MIN_DISTANCE = 80f;   // dp
	private static final float SWIPE_AXIS_RATIO   = 1.5f;  // horizontal must dominate by this factor


	@SuppressLint({ "SetJavaScriptEnabled", "NewApi" })
	public CustomWebView(MainActivity activity, String url) {
		super(activity);


		activityRef = new WeakReference<>(activity);

		activity.mainLayout.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
			@Override
			public void onGlobalLayout() {
				Rect r = new Rect();
				activity.mainLayout.getWindowVisibleDisplayFrame(r);
				int screenHeight = activity.mainLayout.getRootView().getHeight();
				int keypadHeight = screenHeight - r.bottom;

				boolean isKeyboardVisible = keypadHeight > 100; // Adjust this threshold as needed

				if (isKeyboardVisible) {
					activity.hideTabs();
				}
			}
		});


		//setWebContentsDebuggingEnabled(true);

		//setLayerType(View.LAYER_TYPE_SOFTWARE, null);

		this.setId(R.id.browser_page);
		setUserAgent();

		// Enable / Disable cookies — private mode overrides the user pref
		if (activity.isPrivateMode || !Properties.webpageProp.enablecookies) {
			CookieManager cookieManager = CookieManager.getInstance();
			cookieManager.setAcceptCookie(false);
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP)
				cookieManager.setAcceptThirdPartyCookies(this, false);
		} else {
			CookieManager cookieManager = CookieManager.getInstance();
			cookieManager.setAcceptCookie(true);
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP)
				cookieManager.setAcceptThirdPartyCookies(this, !Properties.trackerBlocking);
		}

		// Uncomment if wanted by users
		//
		// // Enable / Disable JavaScript
		// if (!Properties.webpageProp.enablejavascript) {
		// this.getSettings().setJavaScriptEnabled(false);
		// } else {
		this.getSettings().setJavaScriptEnabled(true);
		// }


		this.getSettings().setLoadsImagesAutomatically(true);
		this.getSettings().setSupportZoom(true);
		this.getSettings().setBuiltInZoomControls(true);
		this.getSettings().setDisplayZoomControls(false);
		this.getSettings().setDomStorageEnabled(!activity.isPrivateMode);
		this.getSettings().setUseWideViewPort(true);
		this.getSettings().setSaveFormData(!activity.isPrivateMode);
		this.getSettings().setSavePassword(!activity.isPrivateMode);
		this.getSettings().setAllowFileAccess(true);
		methodInvoke(this.getSettings(), "setAllowUniversalAccessFromFileURLs", new Class[] { boolean.class }, new Object[] { true });
		methodInvoke(this.getSettings(), "setAllowFileAccessFromFileURLs", new Class[] { boolean.class }, new Object[] { true });

		if (Properties.webpageProp.fontSize==0)
			this.getSettings().setTextSize(WebSettings.TextSize.SMALLEST);
		if (Properties.webpageProp.fontSize==1)
			this.getSettings().setTextSize(WebSettings.TextSize.SMALLER);
		if (Properties.webpageProp.fontSize==2)
			this.getSettings().setTextSize(WebSettings.TextSize.NORMAL);
		if (Properties.webpageProp.fontSize==3)
			this.getSettings().setTextSize(WebSettings.TextSize.LARGER);
		if (Properties.webpageProp.fontSize==4)
			this.getSettings().setTextSize(WebSettings.TextSize.LARGEST);

		applyDarkMode(Properties.pageDarkMode);

		// Initialize effective blocking to global defaults
		effectiveAdBlocking = Properties.adBlocking;
		effectiveTrackerBlocking = Properties.trackerBlocking;
		imagesBlocked = !Properties.webpageProp.enableimages;

		this.setLayoutParams(new RelativeLayout.LayoutParams(
				LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));


		// Only intercept long presses on actionable elements (links/images).
		// For plain text (null extra), return false so Chromium handles text
		// selection and shows the native copy/paste action bar.
		setOnLongClickListener(v -> {
			WebView.HitTestResult r = getHitTestResult();
			if (r == null || r.getExtra() == null || r.getExtra().startsWith("file:"))
				return false;
			MainActivity act = activityRef != null ? activityRef.get() : null;
			if (act != null) act.showWebViewLongPressDialog(v);
			return true;
		});
		client = new CustomWebViewClient(activity);
		this.setWebViewClient(client);

		chromeClient = new VideoEnabledWebChromeClient(CustomWebView.this, activity);
		this.setWebChromeClient(chromeClient);


		//Load initial page
		if (url!=null && url.equals("na")){
			//Do nothing. will load from instance
		}else {
			if (url == null) {
				String urlLoad = MainActivity.prefs.getString("setbrowserhome",
						Properties.webpageProp.assetHomePage);

				Log.d("LB","url load:" + urlLoad);
				this.loadUrl(urlLoad);
			}
			else
				this.loadUrl(url);
		}

		this.setDownloadListener(new DownloadListener() {

			public void onDownloadStart(String url, String userAgent, String contentDisposition, String mimetype, long contentLength) {
				Log.d("LB","onDownloadStart");
				Uri downloadUri = Uri.parse(url);

				// get file name. if filename exists in contentDisposition, use it. otherwise, use the last part of the url.
				String fileName = downloadUri.getLastPathSegment();

				String headerFileName = Tools.getFileNameFromHeader(contentDisposition);
				if (headerFileName!=null)
					fileName = headerFileName;

				onDownloadStartNoStream(activityRef != null ? activityRef.get() : null, url, userAgent, contentDisposition, mimetype, fileName, false);
			}
		});

		final float density = getResources().getDisplayMetrics().density;
		swipeDetector = new android.view.GestureDetector(activity,
				new android.view.GestureDetector.SimpleOnGestureListener() {
					@Override
					public boolean onFling(android.view.MotionEvent e1, android.view.MotionEvent e2,
										   float velocityX, float velocityY) {
						if (e1 == null || e2 == null) return false;
						float dx = e2.getX() - e1.getX();
						float dy = e2.getY() - e1.getY();
						float minDist = SWIPE_MIN_DISTANCE * density;
						float minVel  = SWIPE_MIN_VELOCITY * density;
						if (Math.abs(dx) < minDist) return false;
						if (Math.abs(velocityX) < minVel) return false;
						if (Math.abs(velocityX) < SWIPE_AXIS_RATIO * Math.abs(velocityY)) return false;
						if (velocityX > 0 && canGoForward()) {
							goForward();
							return true;
						} else if (velocityX < 0 && canGoBack()) {
							goBack();
							return true;
						}
						return false;
					}
				});
		swipeDetector.setIsLongpressEnabled(false);

	}




	@Override
	public boolean onTouchEvent(android.view.MotionEvent event) {
		if (swipeDetector != null) swipeDetector.onTouchEvent(event);
		return super.onTouchEvent(event);
	}

	public void notifyVideoEnded(){
		Log.d("LB","notifyVideoEnded");
	}



	//Only Enable Swipe refresh when top of page is reeched
	@Override
	protected void onScrollChanged(int l, int t, int oldl, int oldt) {
		MainActivity act = activityRef != null ? activityRef.get() : null;
		if (act == null) {
			super.onScrollChanged(l, t, oldl, oldt);
			return;
		}
		View swipeView = act.findViewById(R.id.swipe_refresh);
		if (swipeView == null) {
			super.onScrollChanged(l, t, oldl, oldt);
			return;
		}
		boolean enableSwipeRefresh = this.getScrollY()==0 && act.webLayout.getY()==Tools.getStatusMargine(getContext());
		if (swipeView.isEnabled()!= enableSwipeRefresh)
			swipeView.setEnabled(enableSwipeRefresh);
		super.onScrollChanged(l, t, oldl, oldt);
	}



	public CustomWebView(Context context) {
		super(context);
	}

	public CustomWebView(Context context, AttributeSet attrs, int defStyle) {
		super(context, attrs, defStyle);
	}

	public boolean isVideoPlaying() {
		return videoPlaying;
	}



	public void applyDarkMode(boolean dark) {
		WebSettings ws = getSettings();
		if (ws == null) return;
		try {
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
				ws.setAlgorithmicDarkeningAllowed(dark);
				ws.setForceDark(dark ? WebSettings.FORCE_DARK_ON : WebSettings.FORCE_DARK_OFF);
			} else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
				ws.setForceDark(dark ? WebSettings.FORCE_DARK_ON : WebSettings.FORCE_DARK_OFF);
			}
		} catch (Throwable t) {
			android.util.Log.w("LucidBrowser", "applyDarkMode failed: " + t.getMessage());
		}
	}

	public void applySiteSettings(SiteSettingsManager.SiteSettings settings) {
		WebSettings ws = getSettings();
		MainActivity act = activityRef != null ? activityRef.get() : null;

		imagesBlocked = settings.effective(settings.blockImages, !Properties.webpageProp.enableimages);
		ws.setLoadsImagesAutomatically(!imagesBlocked);

		boolean effBlockJs = settings.effective(settings.blockJavaScript, false);
		ws.setJavaScriptEnabled(!effBlockJs);

		boolean effBlockCookies = settings.effective(settings.blockCookies, false);
		if (effBlockCookies) {
			CookieManager cm = CookieManager.getInstance();
			cm.setAcceptCookie(false);
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP)
				cm.setAcceptThirdPartyCookies(this, false);
		} else {
			CookieManager cm = CookieManager.getInstance();
			cm.setAcceptCookie(true);
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP)
				cm.setAcceptThirdPartyCookies(this, !settings.effectiveTrackerBlock());
		}

		if (settings.isOverridden(settings.desktopMode)) {
			boolean effDesktop = settings.effectiveDesktopMode();
			if (effDesktop) {
				applyUserAgent("desktop", "", "");
			} else {
				applyUserAgent("auto", "", "");
			}
		}

		effectiveAdBlocking = settings.effectiveAdBlock();
		effectiveTrackerBlocking = settings.effectiveTrackerBlock();

		if (settings.isOverridden(settings.darkModeOverride)) {
			applyDarkMode(settings.effectiveDarkMode());
		}
	}

	public void clearSiteSettingsOverrides() {
		WebSettings ws = getSettings();
		MainActivity act = activityRef != null ? activityRef.get() : null;
		currentHostHasOverrides = false;
		currentOverrideHost = null;

		imagesBlocked = !Properties.webpageProp.enableimages;
		ws.setLoadsImagesAutomatically(!imagesBlocked);

		ws.setJavaScriptEnabled(true);

		if (Properties.webpageProp.enablecookies) {
			CookieManager cm = CookieManager.getInstance();
			cm.setAcceptCookie(true);
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP)
				cm.setAcceptThirdPartyCookies(this, !Properties.trackerBlocking);
		} else {
			CookieManager cm = CookieManager.getInstance();
			cm.setAcceptCookie(false);
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP)
				cm.setAcceptThirdPartyCookies(this, false);
		}

		applyUserAgent(
			Properties.webpageProp.user_agent_mode,
			Properties.webpageProp.user_agent_preset,
			Properties.webpageProp.user_agent_custom
		);

		effectiveAdBlocking = Properties.adBlocking;
		effectiveTrackerBlocking = Properties.trackerBlocking;
		applyDarkMode(Properties.pageDarkMode);
	}

 public void recomputeEffectiveSettings() {
		String url = getUrl();
		if (url == null || url.isEmpty()) return;
		String host = Tools.extractHost(url);
		if (host == null) return;
		MainActivity act = activityRef != null ? activityRef.get() : null;
		if (act == null) return;
		SiteSettingsManager mgr = new SiteSettingsManager(act);
		SiteSettingsManager.SiteSettings settings = mgr.getSettings(host);
		if (mgr.hasOverrides(host)) {
			applySiteSettings(settings);
		} else {
			clearSiteSettingsOverrides();
		}
		getSettings().setLoadsImagesAutomatically(!imagesBlocked);
		if (imagesBlocked) {
			loadUrl("javascript:(function(){var imgs=document.getElementsByTagName('img');for(var i=0;i<imgs.length;i++){imgs[i].style.display='none';imgs[i].removeAttribute('src');}})()");
		}
		// Apply reader mode if overridden — use activity's helper to handle state change
		if (settings.isOverridden(settings.readerMode) && act.readerModeActive != settings.effectiveReaderMode()) {
			act.applyReaderModeChange(this, settings.effectiveReaderMode());
		}
		act.updateSidebarOverrideVisibility();
	}

	public void setDesktopMode(final boolean enabled) {
		String mode = Properties.webpageProp.user_agent_mode;
		if (mode != null) {
			applyUserAgent(mode, Properties.webpageProp.user_agent_preset, Properties.webpageProp.user_agent_custom);
		} else {
			applyDesktopModeLegacy(enabled);
		}
	}

	public void applyUserAgent(String mode, String preset, String custom) {
		final WebSettings webSettings = getSettings();

		if (origionalUserAgent == null) {
			origionalUserAgent = webSettings.getUserAgentString();
			Log.d("LB", "Your user agent is:" + origionalUserAgent);
		}

		String newUserAgent;
		boolean desktopMode = false;

		switch (mode) {
			case "auto":
				newUserAgent = origionalUserAgent;
				desktopMode = false;
				break;
			case "desktop":
				String chromeVerDesktop = Properties.extractChromeVersion(origionalUserAgent);
				newUserAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) " + chromeVerDesktop + " Safari/537.36";
				desktopMode = true;
				break;
			case "preset":
				String chromeVerPreset = Properties.extractChromeVersion(origionalUserAgent);
				newUserAgent = Properties.getPresetUserAgent(preset, chromeVerPreset);
				desktopMode = Properties.isDesktopMode();
				break;
			case "custom":
				newUserAgent = custom.isEmpty() ? origionalUserAgent : custom;
				desktopMode = true;
				break;
			default:
				newUserAgent = origionalUserAgent;
				desktopMode = false;
				break;
		}

		webSettings.setUserAgentString(newUserAgent);
		webSettings.setUseWideViewPort(desktopMode);
		webSettings.setLoadWithOverviewMode(desktopMode);
	}

	public void setUserAgent() {
		MainActivity act = activityRef != null ? activityRef.get() : null;
		if (act != null && act.isPrivateMode) {
			// Spoof as generic desktop Chrome — hides device, OS, and Android WebView fingerprint
			getSettings().setUserAgentString(
				"Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Safari/537.36"
			);
			getSettings().setUseWideViewPort(true);
			getSettings().setLoadWithOverviewMode(true);
			return;
		}
		applyUserAgent(
			Properties.webpageProp.user_agent_mode,
			Properties.webpageProp.user_agent_preset,
			Properties.webpageProp.user_agent_custom
		);
	}

	private void applyDesktopModeLegacy(final boolean enabled) {
		final WebSettings webSettings = getSettings();

		if (origionalUserAgent == null) {
			origionalUserAgent = webSettings.getUserAgentString();
			Log.d("LB", "Your user agent is:" + origionalUserAgent);
		}

		String newUserAgent = origionalUserAgent;
		if (enabled) {
			String chromeVer = Properties.extractChromeVersion(origionalUserAgent);
			newUserAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) " + chromeVer + " Safari/537.36";
		}

		webSettings.setUserAgentString(newUserAgent);
		webSettings.setUseWideViewPort(enabled);
		webSettings.setLoadWithOverviewMode(enabled);
	}

	boolean justRestoredState;
	@Override
	public WebBackForwardList restoreState(Bundle inState) {
		justRestoredState = true;
		return super.restoreState(inState);

	}

	@Override
	protected void onWindowVisibilityChanged(int visibility) {
		super.onWindowVisibilityChanged(visibility);
		Log.d("LB", "onWindowVisibilityChanged");
		if (justRestoredState){
			justRestoredState = false;
			reload();
		}
	}

	@Override
	public void setVisibility(int visibility) {
		super.setVisibility(visibility);
		Log.d("LB", "vis:"+visibility);
	}

	public void setVideoPlaying(boolean b) {
		videoPlaying = b;
	}

	public VideoEnabledWebChromeClient getChromeClient() {
		return chromeClient;
	}

	public void setUrlBarText(String url){
		if (url != null && activityRef != null && activityRef.get() != null){
			CustomWebView WV = activityRef.get().webLayout.findViewById(R.id.browser_page);
			if (WV!=null && this!=null && WV.equals(this)){
				if ((activityRef.get().findViewById(R.id.browser_searchbar))!=null && !activityRef.get().findViewById(R.id.browser_searchbar).isFocused()){
					if (url.startsWith("file:///android_asset/")) {
						((EditText) activityRef.get().findViewById(R.id.browser_searchbar)).setText("");
						((EditText) activityRef.get().findViewById(R.id.browser_searchbar)).setHint(R.string.urlbardefault);
					}else{
						((EditText) activityRef.get().findViewById(R.id.browser_searchbar))
								.setText(url
										.replace("http://", "")
										.replace("https://", ""));
					}
				}
				updateSecurityIcon(activityRef.get().barHolder.findViewById(R.id.browser_security_icon), url);
			}
		}
	}

	private void updateSecurityIcon(ImageView icon, String url) {
		if (icon == null) return;
		// If the URL bar is focused the user is typing — keep the icon hidden so the
		// focus listener's visibility state isn't overridden by async page-load callbacks.
		MainActivity act = activityRef != null ? activityRef.get() : null;
		if (act != null && act.browserBar != null) {
			View searchBar = act.browserBar.findViewById(R.id.browser_searchbar);
			if (searchBar != null && searchBar.isFocused()) return;
		}
		if (url.startsWith("https://")) {
			icon.setImageResource(R.drawable.ic_lock);

			final PorterDuffColorFilter colorFilter
					= new PorterDuffColorFilter(Properties.appProp.primaryIntColor, PorterDuff.Mode.SRC_IN);

			icon.getDrawable().setColorFilter(colorFilter);

			icon.setAlpha(0.55f);
			icon.setVisibility(View.VISIBLE);
		} else if (url.startsWith("file:///android_asset/")) {
			icon.setVisibility(View.GONE);
		} else {
			icon.setImageResource(R.drawable.ic_lock_open);
			icon.setAlpha(1.0f);
			icon.setVisibility(View.VISIBLE);
		}
	}



	/**
	 * Notify the host application a download should be done, even if there
	 * is a streaming viewer available for this type.
	 * @param activity Activity requesting the download.
	 * @param url The full URL to the content that should be downloaded.
	 * @param userAgent User agent of the downloading application.
	 * @param contentDisposition Content-disposition HTTP header, if present.
	 * @param mimetype The MIME type of the content reported by the server.
	 * @param fileName The file name for the downloaded file.
	 * @param privateBrowsing If the request is coming from a private browsing tab.
	 */
	public static void onDownloadStartNoStream(final Activity activity,
	                                           String url, String userAgent, String contentDisposition,
	                                           String mimetype, String fileName, boolean privateBrowsing) {

		Log.d("LB", "onDownloadStartNoStream " + url);

		// Attempt to parse the URL.
		WebAddress webAddress;
		try {
			webAddress = new WebAddress(url);
			webAddress.setPath(encodePath(webAddress.getPath()));
		} catch (Exception e) {
			Log.e("browser", "Exception trying to parse url: " + url, e);
			return;
		}

		String addressString = webAddress.toString();
		Uri uri = Uri.parse(addressString);

		final String safeFileName;
		if (fileName == null || fileName.isEmpty()) {
			String fallback = uri.getLastPathSegment();
			safeFileName = (fallback != null && !fallback.isEmpty()) ? fallback : activity.getString(R.string.download_dialog_default_name);
		} else {
			safeFileName = fileName;
		}

		final String[] chosenFileName = {safeFileName};

		activity.runOnUiThread(() -> {
			EditText input = new EditText(activity);
			input.setText(safeFileName);
			input.setSelection(0, safeFileName.length());
			input.setHint(activity.getString(R.string.download_dialog_hint));

			TextView info = new TextView(activity);
			info.setText(webAddress.getHost());
			info.setTextSize(12f);
			info.setPadding(0, 0, 0, 8);

			LinearLayout content = new LinearLayout(activity);
			content.setOrientation(LinearLayout.VERTICAL);
			content.setPadding(24, 16, 24, 8);
			content.addView(info);
			content.addView(input);

			new MaterialAlertDialogBuilder(activity)
				.setTitle(activity.getString(R.string.download_dialog_title))
				.setView(content)
				.setPositiveButton(android.R.string.ok, (dialog, which) -> {
					String name = input.getText().toString().trim();
					if (!name.isEmpty()) chosenFileName[0] = name;
					proceedDownload(activity, url, userAgent, mimetype, webAddress, chosenFileName[0]);
				})
				.setNegativeButton(android.R.string.cancel, null)
				.show();
		});
	}

	private static void proceedDownload(Activity activity, String url, String userAgent,
	                                    String mimetype, WebAddress webAddress, String fileName) {
		Uri uri = Uri.parse(webAddress.toString());

		try {
			request = new DownloadManager.Request(uri);
		} catch (IllegalArgumentException e) {
			Log.e("LB", "IllegalArgumentException: " + url, e);
			return;
		}

		request.setTitle(fileName);
		request.setMimeType(mimetype);
		request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName);
		request.allowScanningByMediaScanner();
		request.setDescription(webAddress.getHost());

		String cookies = CookieManager.getInstance().getCookie(url);
		request.addRequestHeader("cookie", cookies);
		request.addRequestHeader("User-Agent", userAgent);
		request.setNotificationVisibility(
			DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);

		final String recordFileName = fileName;
		final String recordUrl = url;
		final String recordMime = mimetype != null ? mimetype : "";

		new Thread("Browser download") {
			public void run() {
				long downloadId = enqueDownload(activity);
				if (downloadId > 0) {
					database.DownloadItem item = new database.DownloadItem();
					item.fileName = recordFileName;
					item.url = recordUrl;
					item.mimeType = recordMime;
					item.downloadId = downloadId;
					item.time = Tools.getTime();
					database.AppDatabase.getDb(activity.getApplicationContext())
						.downloadItemDao().insert(item);
				}
			}
		}.start();
	}

	public static long enqueDownload(final Activity c){
		DownloadManager manager = (DownloadManager) c.getSystemService(Context.DOWNLOAD_SERVICE);
		if (manager != null) {
			c.runOnUiThread(() -> Tools.toastString(R.string.download_started, c));
			return manager.enqueue(request);
		}
		return -1L;
	}

	// This is to work around the fact that java.net.URI throws Exceptions
	// instead of just encoding URL's properly
	// Helper method for onDownloadStartNoStream
	private static String encodePath(String path) {
		char[] chars = path.toCharArray();
		boolean needed = false;
		for (char c : chars) {
			if (c == '[' || c == ']' || c == '|') {
				needed = true;
				break;
			}
		}
		if (needed == false) {
			return path;
		}
		StringBuilder sb = new StringBuilder();
		for (char c : chars) {
			if (c == '[' || c == ']' || c == '|') {
				sb.append('%');
				sb.append(Integer.toHexString(c));
			} else {
				sb.append(c);
			}
		}
		return sb.toString();
	}

	private final static Object methodInvoke(Object obj, String method, Class<?>[] parameterTypes, Object[] args) {
		try {
			Method m = obj.getClass().getMethod(method, boolean.class);
			m.invoke(obj, args);
		} catch (Exception e) {
			e.printStackTrace();
		}

		return null;
	}

	@Override
	public boolean performLongClick() {
		// super calls our OnLongClickListener which returns true → showContextMenu()
		// is skipped → performLongClick() returns true → Chromium sees the long press
		// as handled and cleanly terminates the gesture.
		boolean result = super.performLongClick();
		// Directly reset WebLayoutView.fingerDown to prevent spurious showOrHide()
		// when the finger lifts after a long press.
		android.view.ViewParent p = getParent();
		if (p instanceof WebLayoutView) {
			((WebLayoutView) p).fingerDown = false;
		}
		return result;
	}

	@Override
	public void destroy() {
		super.destroy();
		Log.d("LL","called destroy on CustomWebView");
		removeAllViews();
		setWebChromeClient(null);
		setWebViewClient(null);
		setDownloadListener(null);

		chromeClient = null;
		activityRef = null;

		try {
			if( sConfigCallback!=null )
				sConfigCallback.set(null, null);
		} catch (Exception e) {
			throw new RuntimeException(e);
		}
	}


	


}
