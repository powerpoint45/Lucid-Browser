package com.powerpoint45.lucidbrowser;

import android.annotation.SuppressLint;
import android.app.Activity;
import androidx.appcompat.app.AlertDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.preference.Preference;
import android.preference.Preference.OnPreferenceChangeListener;
import android.preference.Preference.OnPreferenceClickListener;
import android.preference.PreferenceCategory;
import android.preference.PreferenceGroup;
import android.preference.PreferenceManager;
import android.preference.PreferenceScreen;
import android.provider.DocumentsContract;
import android.util.Log;
import android.view.MenuItem;
import android.webkit.WebView;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.RequiresApi;

import com.powerpoint45.lucidbrowserpro.R;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Scanner;

import bookmarkModel.Bookmark;
import bookmarkModel.BookmarkFolder;
import bookmarkModel.BookmarksManager;
import database.AppDatabase;
import preferences.ColorPickerPreference;

@SuppressLint("ExportedPreferenceActivity")
public class SettingsV2 extends AppCompatPreferenceActivity {
	private static final int OPEN_BOOKMARKS_FILE = 88;
	private static final int CREATE_BOOKMARKS_FILE = 19;

	SharedPreferences globalPref;
	ColorPickerPreference sideColor;
	ColorPickerPreference sideTextColor;
	Boolean firstStart = true;
	BookmarksManager manager;

    boolean killBrowser;
	boolean initWebViewsOnFinish;

    SharedPreferences.OnSharedPreferenceChangeListener changeListener;

	public static class HelperMethods {
		static void DeleteRecursive(File fileOrDirectory) {
			if (fileOrDirectory.exists()) {
				if (fileOrDirectory.isDirectory())
					for (File child : fileOrDirectory.listFiles())
						DeleteRecursive(child);
				fileOrDirectory.delete();
			}
		}

		static void clearBrowsingTrace(String trace, Activity activity) {
			SharedPreferences sslPreferences = activity.getSharedPreferences("sslurls", 0);
			sslPreferences.edit().clear().apply();

			ApplicationInfo appInfo = activity.getApplicationInfo();
			switch (trace) {
				case "cache":
					new WebView(activity).clearCache(true);
					DeleteRecursive(new File(appInfo.dataDir + "/app_webview/Cache/"));
					DeleteRecursive(new File(appInfo.dataDir + "/app_webview/GPUCache/"));
					DeleteRecursive(new File(appInfo.dataDir + "/app_webview/Service Worker/CacheStorage"));
					DeleteRecursive(new File(appInfo.dataDir + "/app_webview/Service Worker/ScriptCache"));
					DeleteRecursive(new File(appInfo.dataDir + "/app_webview/Local Storage/"));
					DeleteRecursive(new File(appInfo.dataDir + "/cache/"));

					break;
				case "cookies":
					DeleteRecursive(new File(appInfo.dataDir + "/databases/webviewCookiesChromium.db"));
					DeleteRecursive(new File(appInfo.dataDir + "/databases/webviewCookiesChromiumPrivate.db"));
					DeleteRecursive(new File(appInfo.dataDir + "/app_webview/Cookies"));
					DeleteRecursive(new File(appInfo.dataDir + "/app_webview/Cookies-journal"));

					break;
				case "history":
					//DeleteRecursive(new File(appInfo.dataDir+"/databases/webview.db"));
					DeleteRecursive(new File(appInfo.dataDir + "/databases/webview.db-shm"));
					DeleteRecursive(new File(appInfo.dataDir + "/databases/webview.db-wal"));
					DeleteRecursive(new File(appInfo.dataDir + "/app_webview/databases"));
					DeleteRecursive(new File(appInfo.dataDir + "/app_webview/IndexedDB"));
					DeleteRecursive(new File(appInfo.dataDir + "/app_webview/Web Data"));
					DeleteRecursive(new File(appInfo.dataDir + "/app_webview/Service Worker/Database"));
					DeleteRecursive(new File(appInfo.dataDir + "/app_webview/Web Data-journal"));
					DeleteRecursive(new File(appInfo.dataDir + "/app_webview/QuotaManager"));
					DeleteRecursive(new File(appInfo.dataDir + "/app_webview/QuotaManager-journal"));
					break;
				case "all":
					clearBrowsingTrace("cache", activity);
					clearBrowsingTrace("cookies", activity);
					clearBrowsingTrace("history", activity);

					break;
				default:
					System.err
							.println("clearBrowsingTrace(String trace) did nothing. Wrong parameter was given");
					break;
			}
		}

	}

	@Override
	public void onCreate(Bundle savedInstanceState) {
		
		globalPref = PreferenceManager
				.getDefaultSharedPreferences(SettingsV2.this);
		
		boolean useDark = globalPref.getBoolean("holodark", false);


		if (useDark)
			setTheme(R.style.SettingsDark);
		else
			setTheme(R.style.SettingsLight);


		
		super.onCreate(savedInstanceState);

		getSupportActionBar().setDisplayHomeAsUpEnabled(true);
		addPreferencesFromResource(R.xml.settings_v2);



        //START CHANGE LISTENER-------------------------------------------------------------------------------------------
        changeListener = new SharedPreferences.OnSharedPreferenceChangeListener() {

            @Override
            public void onSharedPreferenceChanged(SharedPreferences pref, String key) {
                if (!killBrowser) {
					switch (key) {
						case "fullscreen":
						case "swapLayout":
						case "enableimages":
						case "enablecookies":
						case "usedesktopview":
						case "webfontsize":
						case "systempersistent":
						case "transparentnav":
						case "reset":
						case "useadblocking":
						case "trackerblocking":
						case "disablesuggestions":
							killBrowser = true;
							break;
						case "setsearchengine":
							initWebViewsOnFinish = true;
							break;
						default:
							break;
					}

                }
            }
        };

        globalPref.registerOnSharedPreferenceChangeListener(changeListener);
		findPreference("update_ad_hosts").setOnPreferenceClickListener(new OnPreferenceClickListener() {
			public boolean onPreferenceClick(Preference preference) {
				if (Properties.adBlocking || Properties.trackerBlocking){
					Tools.toastString(R.string.download_started, SettingsV2.this);
					DownloadHostsFileTask task = new DownloadHostsFileTask(SettingsV2.this, true);
					task.execute();
				}
				return false;
			}
		});


		findPreference("holodark")
		.setOnPreferenceClickListener(new OnPreferenceClickListener() {
			public boolean onPreferenceClick(Preference preference) {
				
				Intent intent = getIntent();
				intent.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION);
				finish();
				startActivity(intent);
				return false;
			}
		});
		
		findPreference("reset")
				.setOnPreferenceClickListener(new OnPreferenceClickListener() {
					public boolean onPreferenceClick(Preference preference) {
						SharedPreferences.Editor ed = globalPref.edit();
						ed.clear();
						ed.apply();
						Toast.makeText(getApplicationContext(),
								(getResources().getText(R.string.complete)),
								Toast.LENGTH_LONG).show();
						return false;
					}
				});

		findPreference("clearbrowsercache")
				.setOnPreferenceClickListener(new OnPreferenceClickListener() {
					public boolean onPreferenceClick(Preference preference) {
						HelperMethods.clearBrowsingTrace("cache", SettingsV2.this);
						Toast.makeText(getApplicationContext(),
								(getResources().getText(R.string.complete)),
								Toast.LENGTH_LONG).show();
						return false;
					}
				});

		findPreference("clearbrowserhistory")
				.setOnPreferenceClickListener(new OnPreferenceClickListener() {
					public boolean onPreferenceClick(Preference preference) {
						new Thread(new Runnable() {
							@Override
							public void run() {
								AppDatabase.getDb(getApplicationContext()).historyItemDao().deleteAll();
							}
						}).start();
						HelperMethods.clearBrowsingTrace("history", SettingsV2.this);
						Toast.makeText(getApplicationContext(),
								(getResources().getText(R.string.complete)),
								Toast.LENGTH_LONG).show();
						return false;
					}
				});

		findPreference("clearbrowsercookies")
				.setOnPreferenceClickListener(new OnPreferenceClickListener() {
					public boolean onPreferenceClick(Preference preference) {
						HelperMethods.clearBrowsingTrace("cookies", SettingsV2.this);
						Toast.makeText(getApplicationContext(),
								(getResources().getText(R.string.complete)),
								Toast.LENGTH_LONG).show();
						return false;
					}
				});

		/*
		 * Customizable side barHolder
		 * 
		 * 1. Remove sidebar color settings from settings_v2.xml Save it
		 * globally, so that it can be added later
		 * 
		 * 2. Set OnPreferenceChangeListener to hide sidebarcolor and
		 * sidebartextcolor when sidebartheme = b or sidebartheme = w Add
		 * sidebar color settings when c (custom) is selected)
		 */
		
		PreferenceScreen preferenceScreen = getPreferenceScreen();
		sideColor = (ColorPickerPreference) preferenceScreen
				.findPreference("sidebarcolor");
		sideTextColor = (ColorPickerPreference) preferenceScreen
				.findPreference("sidebartextcolor");
		
		if (firstStart) {
			String sidebarTheme = globalPref.getString("sidebartheme", "b");
			if (sidebarTheme == null || !sidebarTheme.equals("c")) {

				
				((PreferenceGroup) findPreference("sideappearance"))
						.removePreference(sideColor);
				((PreferenceGroup) findPreference("sideappearance"))
						.removePreference(sideTextColor);

				firstStart = false;
			}
		}

		findPreference("sidebartheme")
				.setOnPreferenceChangeListener(new OnPreferenceChangeListener() {
					public boolean onPreferenceChange(Preference preference,
							Object newValue) {

						if (!newValue.equals("c")) {
							try {
								((PreferenceGroup) findPreference("sideappearance"))
										.removePreference(sideColor);
								((PreferenceGroup) findPreference("sideappearance"))
										.removePreference(sideTextColor);

							} catch (Exception e) {
								System.out
										.println("Sidebar color preferences already removed");
							}
						} else {
							PreferenceScreen preferenceScreen = getPreferenceScreen();

							ColorPickerPreference testSideColor = (ColorPickerPreference) preferenceScreen
									.findPreference("sidebarcolor");

							if (testSideColor == null) {

								((PreferenceGroup) findPreference("sideappearance"))
										.addPreference(sideColor);
								((PreferenceGroup) findPreference("sideappearance"))
										.addPreference(sideTextColor);
							}

						}
						return true;
					}
				});

		findPreference("import_bookmark_external").setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
			@Override
			public boolean onPreferenceClick(Preference preference) {
				startActivity(new Intent(SettingsV2.this,ImportBookmarksActivity.class));
				return true;
			}
		});

		findPreference("delete_bookmarks").setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
			@Override
			public boolean onPreferenceClick(Preference preference) {
				manager = new BookmarksManager();
				manager.saveBookmarksManager(SettingsV2.this);
				BookmarksActivity.bookmarksMgr = manager;
				Tools.toastString(R.string.complete,SettingsV2.this);
				return true;
			}
		});

		findPreference("bookmark_export").setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
			@Override
			public boolean onPreferenceClick(Preference preference) {
				bookmarkExportPopup();
				return false;
			}
		});


		findPreference("bookmark_import").setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
			@Override
			public boolean onPreferenceClick(Preference preference) {
				bookmarkImport();
				return true;
			}
		});



		if (Build.VERSION.SDK_INT >= 23) {
			//importing global bookmarks_activity is not allowed in marshamallow +
			try {
				PreferenceScreen screen = (PreferenceScreen) findPreference("browsersettings_tools");
				screen.removePreference(findPreference("import_bookmark_external"));
			}catch(Exception e){
				e.printStackTrace();
			}
		}

		
		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.KITKAT) {
			// Check if translucent is available
			PreferenceCategory mCategory = (PreferenceCategory) findPreference("mainsettings_appearance");
			int id = getResources().getIdentifier("config_enableTranslucentDecor",
					"bool", "android");
			if (id == 0) {
				try {
					//PreferenceScreen mCategory = (PreferenceScreen) findPreference("mainsettings");
					mCategory
							.removePreference(findPreference("transparentnav"));
					mCategory
							.removePreference(findPreference("transparentstatus"));
				} catch (Exception e) {
					e.printStackTrace();
				}
			}
		}

	}



	public void importBookmarksFromFile(File file, Uri uri){
		BookmarksManager manager = BookmarksManager.loadBookmarksManager(this);
		if (manager == null){
			Log.d("LB","BookmarksActivity.bookmarksMgr is null. Making new one");
			manager = new BookmarksManager();
		}


		final int FILE_JSON = 1;
		final int FILE_HTML = 2;
		int fileType = 0;
		boolean failed = false;

		if (uri!=null){

			String t = getContentResolver().getType(uri);

			if (t.endsWith("plain"))
				fileType = FILE_JSON;
			else if (t.endsWith("html"))
				fileType = FILE_HTML;

		}

		if(file!=null && file.getName().endsWith(".html"))
			fileType = FILE_HTML;

		try {
			String currentFolderName = null;
			Scanner s = null;
			if (file!=null)
				s= new Scanner(file);
			if (uri!=null)
				s = new Scanner(getContentResolver().openInputStream(uri));

			while (s.hasNext()) {
				String line = s.nextLine();
				if (fileType == 0) {
					if (line.startsWith("{") && line.contains('"' + "url" + '"')) {
						fileType = FILE_JSON;
					} else {
						failed = true;
						break;
					}
				}

				if (fileType == FILE_JSON) {
					JSONObject object = new JSONObject(line);
					String url = object.getString("url");
					String title = object.getString("title");
					String folder = null;
					if (object.has("folder"))
						folder = object.getString("folder");
					Log.d("LL", object.getString("url"));
					Bookmark bookmark = new Bookmark(url, title);
					importBookmark(bookmark, folder, manager);
				}else {
					//Log.d("LL", line);
				if (line.contains("<DT>") && line.contains("<H3")){//has a bookmark folder name
					String part = line.substring(line.indexOf("<H3"));
					int gtIdx = part.indexOf(">");
					int endIdx = part.indexOf("</H3");
					if (gtIdx >= 0 && endIdx > gtIdx) currentFolderName = part.substring(gtIdx + 1, endIdx);
					Log.d("LL", currentFolderName != null ? currentFolderName : "");
				}else if (line.contains("<DT>") && line.contains("<A HREF=")){
					int hrefStart = line.indexOf("<A HREF=\"") + 9;
					if (hrefStart >= 9) {
						String part1 = line.substring(hrefStart);
						int quoteIdx = part1.indexOf('"');
						int gtIdx = part1.indexOf('>');
						int ltIdx = part1.indexOf('<', gtIdx > 0 ? gtIdx : 0);
						String url = quoteIdx > 0 ? part1.substring(0, quoteIdx) : "";
						String title = (gtIdx >= 0 && ltIdx > gtIdx) ? part1.substring(gtIdx + 1, ltIdx) : "";
						Bookmark bookmark = new Bookmark();
						bookmark.setDisplayName(title);
						bookmark.setUrl(url);
						importBookmark(bookmark,currentFolderName, manager);
					}
				}
				}
			}

			if (!failed && fileType!=0)
				Tools.toastString(R.string.complete, this);
			else
				Tools.toastString(R.string.failed,this);

			manager.saveBookmarksManager(this);
			BookmarksActivity.bookmarksMgr = manager;
		}catch (Exception e){
			e.printStackTrace();
			Tools.toastString(R.string.failed,this);
		}
	}

	public void importBookmark(Bookmark bookmarkToAdd, String folderName, BookmarksManager manager){
		BookmarkFolder folder = null;
		if (folderName!=null && !folderName.equals("")){
			List<BookmarkFolder> folders = manager.root.getContainedFolders();
			for (int i = 0; i<folders.size(); i++){
				if (folders.get(i).getDisplayName() != null && folders.get(i).getDisplayName().equals(folderName)) {
					folder = folders.get(i);
					break;
				}
			}
			if (folder == null) {
				BookmarkFolder newFolder = new BookmarkFolder(folderName);
				manager.root.addFolder(newFolder);
				folder = newFolder;
			}
		}

		boolean bookmarkAlreadyExists = false;
		if (folder!=null){
			for (Bookmark b: folder.getAllBookMarks()){
				if (b.getUrl() != null && bookmarkToAdd.getUrl() != null && b.getUrl().equals(bookmarkToAdd.getUrl())){
					bookmarkAlreadyExists = true;
					break;
				}
			}

			if (!bookmarkAlreadyExists) {
				Log.d("LL", "Adding book to folder:" + bookmarkToAdd.getDisplayName());
				folder.addBookmark(bookmarkToAdd);
			}
		}else {
			for (Bookmark b: manager.root.getAllBookMarks()){
				if (b.getUrl() != null && bookmarkToAdd.getUrl() != null && b.getUrl().equals(bookmarkToAdd.getUrl())){
					bookmarkAlreadyExists = true;
					break;
				}
			}

			if (!bookmarkAlreadyExists)
				manager.root.addBookmark(bookmarkToAdd);
		}
	}

	public void bookmarkImport(){
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
			//Save Via Documents Provider
			openBookmarks();
		}else {
			startActivityForResult(new Intent(SettingsV2.this, OpenFileActivity.class), ActivityIds.REQUEST_OPEN_BOOKMARK);
		}
	}

	public final String filePickerInitialUri = "content://com.android.externalstorage.documents/document/primary:Documents/";
	@RequiresApi(api = Build.VERSION_CODES.KITKAT)
	public void openBookmarks(){
		Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
		intent.addCategory(Intent.CATEGORY_OPENABLE);
		intent.setType("text/plain");
		String [] mimeTypes = {"text/plain", "text/html"};
		intent.setType("*/*");
		intent.putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes);

		// Optionally, specify a URI for the file that should appear in the
		// system file picker when it loads.
		Uri folderUri = Uri.parse(filePickerInitialUri);
		intent.putExtra(DocumentsContract.EXTRA_INITIAL_URI, folderUri);

		startActivityForResult(intent, OPEN_BOOKMARKS_FILE);
	}

	public void bookmarkExportPopup(){
		final EditText inputText = new EditText(SettingsV2.this);
		@SuppressLint("SimpleDateFormat") DateFormat df = new SimpleDateFormat("ddMMyyyyhhmm");
		inputText.setHint(getResources().getString(R.string.bookmarks)+ df.format(new Date()) + "LB".replace(" ","")+".txt");

		new MaterialAlertDialogBuilder(SettingsV2.this)
				.setTitle(R.string.backup_title)
				.setView(inputText)
				.setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
					public void onClick(DialogInterface dialog, int whichButton) {
						manager = BookmarksManager.loadBookmarksManager(SettingsV2.this);

						if (manager!=null) {
							try {
								File folderLoc = new File(Environment.getExternalStorageDirectory().getPath()+"/LucidBrowser/");
								folderLoc.mkdirs();

								String fileNameToWrite = inputText.getHint().toString();
								String nameInput = inputText.getText().toString().replace(".txt","")+".txt";
								if (!inputText.getText().toString().equals(""))
									fileNameToWrite = nameInput;

								if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
									//Save Via Documents Provider
									exportBookmarksToDocuments(fileNameToWrite);
								}else{
									writeBookmarks(new FileOutputStream(folderLoc.getAbsolutePath()+fileNameToWrite),folderLoc.getAbsolutePath()+fileNameToWrite);
								}

							} catch (Exception e) {
								e.printStackTrace();
							}
						}
					}}).setNegativeButton(android.R.string.cancel, null).show();
	}

	@RequiresApi(api = Build.VERSION_CODES.KITKAT)
	public void exportBookmarksToDocuments(String documentTitle){
		Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
		intent.addCategory(Intent.CATEGORY_OPENABLE);
		intent.setType("text/plain");

		intent.putExtra(Intent.EXTRA_TITLE, documentTitle);


		// Optionally, specify a URI for the directory that should be opened in
		// the system file picker when your app creates the document.

		Uri folderUri = Uri.parse(filePickerInitialUri);
		intent.putExtra(DocumentsContract.EXTRA_INITIAL_URI, folderUri);

		startActivityForResult(intent, CREATE_BOOKMARKS_FILE);
	}

	public void writeBookmarks(OutputStream os, String fileLocationToast) throws Exception{
		PrintWriter printWriter = new PrintWriter(os);

		//add bookmarks from root first
		for (int i =0; i<manager.root.getContainedBookmarks().size(); i++){
			JSONObject obj = new JSONObject();
			//export root first
			obj.put("order",i);
			obj.put("folder","");
			obj.put("title", manager.root.getContainedBookmarks().get(i).getDisplayName());
			obj.put("url", manager.root.getContainedBookmarks().get(i).getURL());
			printWriter.write(obj.toString()+"\n");
		}

		for (int i=0; i<manager.root.getContainedFolders().size(); i++){
			for (int j = 0; j<manager.root.getContainedFolders().get(i).getContainedBookmarks().size(); j++){
				JSONObject obj = new JSONObject();
				//export root first
				obj.put("order",j);
				obj.put("folder",manager.root.getContainedFolders().get(i).getDisplayName());
				obj.put("title", manager.root.getContainedFolders().get(i).getContainedBookmarks().get(j).getDisplayName());
				obj.put("url", manager.root.getContainedFolders().get(i).getContainedBookmarks().get(j).getURL());
				printWriter.write(obj.toString()+"\n");
			}
		}

		printWriter.close();
		Tools.toastString(R.string.complete, SettingsV2.this);
		Tools.toastString(fileLocationToast,SettingsV2.this);
	}


	@SuppressWarnings("unchecked")
	@Override
	protected void onActivityResult(int requestCode, int resultCode, Intent data) {
		if (resultCode == RESULT_OK) {
			switch (requestCode) {
				case CREATE_BOOKMARKS_FILE:
					if (data!=null){
						try {
							writeBookmarks(getContentResolver().openOutputStream(data.getData()),data.getStringExtra(Intent.EXTRA_TITLE));
						} catch (Exception e) {
							e.printStackTrace();
						}
					}
					break;
				case OPEN_BOOKMARKS_FILE:
					if (data!=null){
						Uri fUri = data.getData();
						importBookmarksFromFile(null, fUri);
					}
					break;
			}
		}
	}





	public void bookmarkExport(){
		final EditText inputText = new EditText(SettingsV2.this);
		@SuppressLint("SimpleDateFormat") DateFormat df = new SimpleDateFormat("ddMMyyyyhhmm");
		inputText.setHint(getResources().getString(R.string.bookmarks)+ df.format(new Date()) +".txt");

		new MaterialAlertDialogBuilder(SettingsV2.this)
				.setTitle(R.string.backup_title)
				.setView(inputText)
				.setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
					public void onClick(DialogInterface dialog, int whichButton) {
						manager = BookmarksManager.loadBookmarksManager(SettingsV2.this);

						if (manager!=null) {
							try {
								File folderLoc = new File(Environment.getExternalStorageDirectory().getPath()+"/LucidBrowser/");
								folderLoc.mkdirs();
								String fileNameToWrite = inputText.getHint().toString();
								if (!inputText.getText().toString().equals(""))
									fileNameToWrite = inputText.getText().toString();

								PrintWriter printWriter = new PrintWriter(folderLoc.getPath()+"/"+fileNameToWrite);

								//add bookmarks from root first
								for (int i =0; i<manager.root.getContainedBookmarks().size(); i++){
									JSONObject obj = new JSONObject();
									//export root first
									obj.put("order",i);
									obj.put("folder","");
									obj.put("title", manager.root.getContainedBookmarks().get(i).getDisplayName());
									obj.put("url", manager.root.getContainedBookmarks().get(i).getURL());
									printWriter.write(obj.toString()+"\n");
								}

								for (int i=0; i<manager.root.getContainedFolders().size(); i++){
									for (int j = 0; j<manager.root.getContainedFolders().get(i).getContainedBookmarks().size(); j++){
										JSONObject obj = new JSONObject();
										//export root first
										obj.put("order",j);
										obj.put("folder",manager.root.getContainedFolders().get(i).getDisplayName());
										obj.put("title", manager.root.getContainedFolders().get(i).getContainedBookmarks().get(j).getDisplayName());
										obj.put("url", manager.root.getContainedFolders().get(i).getContainedBookmarks().get(j).getURL());
										printWriter.write(obj.toString()+"\n");
									}
								}

								printWriter.close();
								Tools.toastString(R.string.complete, SettingsV2.this);
								Tools.toastString(folderLoc.getPath()+"/"+fileNameToWrite,SettingsV2.this);
							} catch (Exception e) {
								e.printStackTrace();
								Tools.toastString(R.string.failed, SettingsV2.this);
							}
						}
					}
				})
				.setNegativeButton(android.R.string.cancel, null)
				.show();
	}



	@Override
	public boolean onOptionsItemSelected(MenuItem item) {
		switch (item.getItemId()) {
			case android.R.id.home:
				onBackPressed();
				return true;

			default:
				return super.onOptionsItemSelected(item);
		}
	}


    @Override
    public void finish() {
        Intent i = new Intent();
        i.putExtra("restart",killBrowser);
        i.putExtra("initBrowser", initWebViewsOnFinish && !killBrowser);
        setResult(RESULT_OK,i);

        super.finish();
    }



}