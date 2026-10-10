package com.powerpoint45.lucidbrowser;

import android.annotation.SuppressLint;
import androidx.appcompat.app.AlertDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.DocumentsContract;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.WebView;
import android.webkit.WebViewDatabase;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.RequiresApi;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceManager;
import androidx.preference.SwitchPreferenceCompat;

import com.powerpoint45.lucidbrowser.R;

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
import preferences.ColorPickerDialogFragmentCompat;
import preferences.ColorPickerPreferenceCompat;

public class SettingsFragment extends PreferenceFragmentCompat {

    private static final int OPEN_BOOKMARKS_FILE = 88;
    private static final int CREATE_BOOKMARKS_FILE = 19;

    private SharedPreferences globalPref;
    private BookmarksManager manager;

    private SharedPreferences.OnSharedPreferenceChangeListener changeListener;

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        globalPref = PreferenceManager.getDefaultSharedPreferences(requireContext());
        setPreferencesFromResource(R.xml.settings_modern, rootKey);
        setupPreferenceListeners();
        updateUserAgentVisibility();
        applySdkRestrictions();
        setupSidebarColorVisibility();
        applyPremiumRestrictions();
    }

    @Override
    public void onDisplayPreferenceDialog(Preference preference) {
        if (preference instanceof ColorPickerPreferenceCompat) {
            ColorPickerDialogFragmentCompat dialog =
                    ColorPickerDialogFragmentCompat.newInstance(preference.getKey());
            dialog.setTargetFragment(this, 0);
            dialog.show(getParentFragmentManager(), "ColorPickerDialog");
        } else {
            super.onDisplayPreferenceDialog(preference);
        }
    }

    @Override
    public void onStart() {
        super.onStart();
        globalPref.registerOnSharedPreferenceChangeListener(changeListener);
    }

    @Override
    public void onStop() {
        super.onStop();
        globalPref.unregisterOnSharedPreferenceChangeListener(changeListener);
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private void setKillBrowser() {
        ((SettingsActivity) requireActivity()).killBrowser = true;
    }

    private void setInitWebViews() {
        ((SettingsActivity) requireActivity()).initWebViewsOnFinish = true;
    }

    private <T extends Preference> T pref(String key) {
        return findPreference(key);
    }

    // ── Listener setup ───────────────────────────────────────────────────────

    private void setupPreferenceListeners() {
        changeListener = (prefs, key) -> {
            if (key == null) return;
            switch (key) {
                case "fullscreen":
                case "swapLayout":
                case "enableimages":
                case "enablecookies":
                case "usedesktopview":
                case "useragentmode":
                case "useragentpreset":
                case "useragentcustom":
                case "webfontsize":
                case "systempersistent":
                case "transparentnav":
                case "reset":
                case "useadblocking":
                case "disablesuggestions":
                    setKillBrowser();
                    break;
                case "setsearchengine":
                    setInitWebViews();
                    break;
            }
            if ("useragentmode".equals(key)) {
                updateUserAgentVisibility();
            }
        };

        // Update ad hosts
        Preference updateHosts = pref("update_ad_hosts");
        if (updateHosts != null) {
            updateHosts.setOnPreferenceClickListener(p -> {
                if (Properties.adBlocking || Properties.trackerBlocking) {
                    Tools.toastString(R.string.download_started, requireContext());
                    new DownloadHostsFileTask(requireActivity(), true).execute();
                }
                return false;
            });
        }

        // Dark theme toggle — recreate after the new value is persisted
        Preference holodark = pref("holodark");
        if (holodark != null) {
            holodark.setOnPreferenceChangeListener((p, newValue) -> {
                // post so SharedPreferences write completes before recreate reads it
                requireView().post(() -> requireActivity().recreate());
                return true;
            });
        }

        // Reset all preferences
        Preference reset = pref("reset");
        if (reset != null) {
            reset.setOnPreferenceClickListener(p -> {
                globalPref.edit().clear().apply();
                Toast.makeText(requireContext(), R.string.complete, Toast.LENGTH_LONG).show();
                return false;
            });
        }

        // Clear cache
        Preference clearCache = pref("clearbrowsercache");
        if (clearCache != null) {
            clearCache.setOnPreferenceClickListener(p -> {
                SettingsV2.HelperMethods.clearBrowsingTrace("cache", requireActivity());
                WebViewDatabase.getInstance(requireContext()).clearFormData();
                Toast.makeText(requireContext(), R.string.complete, Toast.LENGTH_SHORT).show();
                return false;
            });
        }

        // Clear history
        Preference clearHistory = pref("clearbrowserhistory");
        if (clearHistory != null) {
            clearHistory.setOnPreferenceClickListener(p -> {
                new Thread(() ->
                    AppDatabase.getDb(requireContext()).historyItemDao().deleteAll()
                ).start();
                SettingsV2.HelperMethods.clearBrowsingTrace("history", requireActivity());
                Toast.makeText(requireContext(), R.string.complete, Toast.LENGTH_SHORT).show();
                return false;
            });
        }

        // Clear cookies
        Preference clearCookies = pref("clearbrowsercookies");
        if (clearCookies != null) {
            clearCookies.setOnPreferenceClickListener(p -> {
                SettingsV2.HelperMethods.clearBrowsingTrace("cookies", requireActivity());
                CookieManager.getInstance().removeAllCookies(null);
                CookieManager.getInstance().flush();
                Toast.makeText(requireContext(), R.string.complete, Toast.LENGTH_SHORT).show();
                return false;
            });
        }

        // Clear downloads history
        Preference clearDownloads = pref("cleardownloads");
        if (clearDownloads != null) {
            clearDownloads.setOnPreferenceClickListener(p -> {
                new Thread(() ->
                    AppDatabase.getDb(requireContext()).downloadItemDao().deleteAll()
                ).start();
                Toast.makeText(requireContext(), R.string.complete, Toast.LENGTH_SHORT).show();
                return false;
            });
        }

        // Sidebar theme — show/hide color pickers
        ListPreference sidebarTheme = pref("sidebartheme");
        if (sidebarTheme != null) {
            sidebarTheme.setOnPreferenceChangeListener((p, newValue) -> {
                boolean showColors = "c".equals(newValue);
                ColorPickerPreferenceCompat sideColor = pref("sidebarcolor");
                ColorPickerPreferenceCompat sideTextColor = pref("sidebartextcolor");
                if (sideColor != null) sideColor.setVisible(showColors);
                if (sideTextColor != null) sideTextColor.setVisible(showColors);
                return true;
            });
        }

        // Color theme picker
        Preference colorTheme = pref("colortheme");
        if (colorTheme != null) {
            colorTheme.setOnPreferenceClickListener(p -> {
                showThemePicker();
                return true;
            });
        }

        // Backup current theme
        Preference colorThemeBackup = pref("colortheme_backup");
        if (colorThemeBackup != null) {
            colorThemeBackup.setOnPreferenceClickListener(p -> {
                ColorThemes.backupCurrentTheme(globalPref, requireContext());
                Toast.makeText(requireContext(), R.string.pref_backup_theme_done, Toast.LENGTH_SHORT).show();
                return true;
            });
        }

        // Bookmark import external
        Preference importExternal = pref("import_bookmark_external");

        // User agent mode - update summary on change
        ListPreference modePref = pref("useragentmode");
        if (modePref != null) {
            modePref.setOnPreferenceChangeListener((p, newValue) -> {
                updateUserAgentVisibility();
                return true;
            });
        }

        // User agent preset - update summary on change
        ListPreference presetPref = pref("useragentpreset");
        if (presetPref != null) {
            presetPref.setOnPreferenceChangeListener((p, newValue) -> {
                if (presetPref.getEntry() != null) {
                    presetPref.setSummary(presetPref.getEntry().toString());
                }
                return true;
            });
        }
        if (importExternal != null) {
            importExternal.setOnPreferenceClickListener(p -> {
                startActivity(new Intent(requireContext(), ImportBookmarksActivity.class));
                return true;
            });
        }

        // Delete all bookmarks
        Preference deleteBookmarks = pref("delete_bookmarks");
        if (deleteBookmarks != null) {
            deleteBookmarks.setOnPreferenceClickListener(p -> {
                manager = new BookmarksManager();
                manager.saveBookmarksManager(requireContext());
                BookmarksActivity.bookmarksMgr = manager;
                Tools.toastString(R.string.complete, requireContext());
                return true;
            });
        }

        // Export bookmarks
        Preference exportBookmarks = pref("bookmark_export");
        if (exportBookmarks != null) {
            exportBookmarks.setOnPreferenceClickListener(p -> {
                bookmarkExportPopup();
                return false;
            });
        }

        // Import bookmarks
        Preference importBookmarks = pref("bookmark_import");
        if (importBookmarks != null) {
            importBookmarks.setOnPreferenceClickListener(p -> {
                bookmarkImport();
                return true;
            });
        }
    }

    // ── Premium restrictions ──────────────────────────────────────────────────

    private boolean isPremium() {
        return PremiumManager.isPremium(requireContext());
    }

    private void applyPremiumRestrictions() {
        if (isPremium()) return;

        // Gate ad blocking individual toggles (section remains visible)
        gatePremiumSwitch("useadblocking");
        gatePremiumSwitch("trackerblocking");
        greyOutPremiumSwitch("useadblocking");
        greyOutPremiumSwitch("trackerblocking");

        // Gate backup theme for premium users only
        gatePremiumPreference("colortheme_backup");

        // Gate user agent preset and custom
        ListPreference presetPref = pref("useragentpreset");
        Preference customPref = pref("useragentcustom");
        if (presetPref != null && !isPremium()) {
            presetPref.setOnPreferenceChangeListener((p, newValue) -> {
                PremiumManager.checkFeature(requireActivity(), PremiumManager.Feature.USER_AGENT_PRESET);
                return false;
            });
        }
        if (customPref != null && !isPremium()) {
            customPref.setOnPreferenceClickListener(p -> {
                PremiumManager.checkFeature(requireActivity(), PremiumManager.Feature.USER_AGENT_CUSTOM);
                return true;
            });
        }

        // Gate bookmark import/export
        Preference exportBookmarks = pref("bookmark_export");
        if (exportBookmarks != null && !isPremium()) {
            Preference original = exportBookmarks;
            exportBookmarks.setOnPreferenceClickListener(p -> {
                PremiumManager.checkFeature(requireActivity(), PremiumManager.Feature.BOOKMARK_IMPORT_EXPORT);
                return true;
            });
        }
        Preference importBookmarks = pref("bookmark_import");
        if (importBookmarks != null && !isPremium()) {
            importBookmarks.setOnPreferenceClickListener(p -> {
                PremiumManager.checkFeature(requireActivity(), PremiumManager.Feature.BOOKMARK_IMPORT_EXPORT);
                return true;
            });
        }
    }

    private void gatePremiumPreference(String key) {
        Preference pref = findPreference(key);
        if (pref != null) {
            pref.setOnPreferenceClickListener(p -> {
                PremiumManager.showUpgradeDialog(requireActivity());
                return true;
            });
        }
    }

    private void gatePremiumSwitch(String key) {
        SwitchPreferenceCompat switchPref = findPreference(key);
        if (switchPref != null) {
            switchPref.setOnPreferenceChangeListener((p, newValue) -> {
                if ((Boolean) newValue) {
                    PremiumManager.showUpgradeDialog(requireActivity());
                }
                return false;
            });
        }
    }

    private void greyOutPremiumSwitch(String key) {
        SwitchPreferenceCompat switchPref = findPreference(key);
        if (switchPref != null) {
            switchPref.setSelectable(false);
            switchPref.setEnabled(false);
        }
    }

    // ── SDK restrictions ─────────────────────────────────────────────────────

    private void applySdkRestrictions() {
        if (Build.VERSION.SDK_INT >= 23) {
            Preference importExternal = pref("import_bookmark_external");
            if (importExternal != null) importExternal.setVisible(false);
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.KITKAT) {
            int id = requireContext().getResources().getIdentifier(
                    "config_enableTranslucentDecor", "bool", "android");
            if (id == 0) {
                Preference transpNav = pref("transparentnav");
                Preference transpStatus = pref("transparentstatus");
                if (transpNav != null) transpNav.setVisible(false);
                if (transpStatus != null) transpStatus.setVisible(false);
            }
        }
    }

    // ── Sidebar color visibility ──────────────────────────────────────────────

    private void setupSidebarColorVisibility() {
        String theme = globalPref.getString("sidebartheme", "b");
        boolean showColors = "c".equals(theme);
        ColorPickerPreferenceCompat sideColor = pref("sidebarcolor");
        ColorPickerPreferenceCompat sideTextColor = pref("sidebartextcolor");
        if (sideColor != null) sideColor.setVisible(showColors);
        if (sideTextColor != null) sideTextColor.setVisible(showColors);
    }

    private void updateUserAgentVisibility() {
        String mode = globalPref.getString("useragentmode", "auto");
        Preference preset = pref("useragentpreset");
        Preference custom = pref("useragentcustom");
        if (preset != null) preset.setVisible("preset".equals(mode));
        if (custom != null) custom.setVisible("custom".equals(mode));

        ListPreference modePref = pref("useragentmode");
        if (modePref != null && modePref.getEntry() != null) {
            modePref.setSummary(modePref.getEntry().toString());
        }
        ListPreference presetPref = pref("useragentpreset");
        if (presetPref != null && presetPref.getEntry() != null) {
            presetPref.setSummary(presetPref.getEntry().toString());
        }
    }

    // ── Color theme picker ────────────────────────────────────────────────────

    private void showThemePicker() {
        java.util.List<ColorTheme> allThemes = ColorThemes.PRESET_THEMES;
        java.util.List<ColorTheme> themes = new java.util.ArrayList<>();
        boolean premium = isPremium();
        for (ColorTheme t : allThemes) {
            if (premium || !t.isPremium) {
                themes.add(t);
            }
        }
        ColorTheme myTheme = ColorThemes.getMyTheme(globalPref, requireContext());
        if (myTheme != null && premium) themes.add(myTheme);

        String activeKey = ColorThemes.getActiveThemeKey(globalPref, requireContext());

        ArrayAdapter<ColorTheme> adapter = new ArrayAdapter<ColorTheme>(
                requireContext(), R.layout.theme_picker_item, themes) {

            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                if (convertView == null) {
                    convertView = LayoutInflater.from(getContext())
                            .inflate(R.layout.theme_picker_item, parent, false);
                }
                ColorTheme theme = getItem(position);
                if (theme == null) return convertView;
                TextView nameView = convertView.findViewById(R.id.theme_name);
                View check       = convertView.findViewById(R.id.theme_check);
                View swatchBg    = convertView.findViewById(R.id.swatch_bg);
                View swatchAccent = convertView.findViewById(R.id.swatch_accent);
                View swatchBar   = convertView.findViewById(R.id.swatch_bar);

                nameView.setText(getString(theme.nameResId));

                check.setVisibility(theme.key.equals(activeKey) ? View.VISIBLE : View.INVISIBLE);
                // Tint the check dot with the accent color so it stands out on any background
                check.getBackground().setColorFilter(theme.textColor,
                        android.graphics.PorterDuff.Mode.SRC_IN);

                swatchBg.getBackground().setColorFilter(theme.actionBarColor,
                        android.graphics.PorterDuff.Mode.SRC_IN);
                swatchAccent.getBackground().setColorFilter(theme.textColor,
                        android.graphics.PorterDuff.Mode.SRC_IN);
                swatchBar.getBackground().setColorFilter(theme.urlBarColor | 0xFF000000,
                        android.graphics.PorterDuff.Mode.SRC_IN);

                return convertView;
            }
        };

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.theme_picker_title)
                .setAdapter(adapter, (dialog, which) -> {
                    ColorTheme selected = themes.get(which);
                    boolean darkChanged = ColorThemes.applyTheme(selected, globalPref, requireContext());
                    if (darkChanged) {
                        requireView().post(() -> requireActivity().recreate());
                    } else {
                        // Sidebar pickers must hide when switching away from "custom" sidebar theme
                        setupSidebarColorVisibility();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    // ── Bookmark I/O ─────────────────────────────────────────────────────────

    public void bookmarkImport() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            openBookmarksPicker();
        } else {
            startActivityForResult(
                    new Intent(requireContext(), OpenFileActivity.class),
                    ActivityIds.REQUEST_OPEN_BOOKMARK);
        }
    }

    @RequiresApi(api = Build.VERSION_CODES.KITKAT)
    private void openBookmarksPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"text/plain", "text/html"});
        Uri folderUri = Uri.parse("content://com.android.externalstorage.documents/document/primary:Documents/");
        intent.putExtra(DocumentsContract.EXTRA_INITIAL_URI, folderUri);
        startActivityForResult(intent, OPEN_BOOKMARKS_FILE);
    }

    @SuppressLint("SimpleDateFormat")
    public void bookmarkExportPopup() {
        final EditText inputText = new EditText(requireContext());
        DateFormat df = new SimpleDateFormat("ddMMyyyyhhmm");
        inputText.setHint(getString(R.string.bookmarks) + df.format(new Date()) + "LB.txt");

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.backup_title)
                .setView(inputText)
                .setPositiveButton(android.R.string.ok, (dialog, which) -> {
                    manager = BookmarksManager.loadBookmarksManager(requireContext());
                    if (manager != null) {
                        try {
                            String fileName = inputText.getText().toString().isEmpty()
                                    ? inputText.getHint().toString()
                                    : inputText.getText().toString().replace(".txt", "") + ".txt";

                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                                exportToDocuments(fileName);
                            } else {
                                File folder = new File(Environment.getExternalStorageDirectory().getPath() + "/LucidBrowser/");
                                folder.mkdirs();
                                writeBookmarks(new FileOutputStream(folder.getAbsolutePath() + fileName), folder.getAbsolutePath() + fileName);
                            }
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    @RequiresApi(api = Build.VERSION_CODES.KITKAT)
    private void exportToDocuments(String title) {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TITLE, title);
        Uri folderUri = Uri.parse("content://com.android.externalstorage.documents/document/primary:Documents/");
        intent.putExtra(DocumentsContract.EXTRA_INITIAL_URI, folderUri);
        startActivityForResult(intent, CREATE_BOOKMARKS_FILE);
    }

    public void writeBookmarks(OutputStream os, String toastPath) throws Exception {
        PrintWriter pw = new PrintWriter(os);
        for (int i = 0; i < manager.root.getContainedBookmarks().size(); i++) {
            JSONObject obj = new JSONObject();
            obj.put("order", i);
            obj.put("folder", "");
            obj.put("title", manager.root.getContainedBookmarks().get(i).getDisplayName());
            obj.put("url", manager.root.getContainedBookmarks().get(i).getURL());
            pw.write(obj.toString() + "\n");
        }
        for (int i = 0; i < manager.root.getContainedFolders().size(); i++) {
            for (int j = 0; j < manager.root.getContainedFolders().get(i).getContainedBookmarks().size(); j++) {
                JSONObject obj = new JSONObject();
                obj.put("order", j);
                obj.put("folder", manager.root.getContainedFolders().get(i).getDisplayName());
                obj.put("title", manager.root.getContainedFolders().get(i).getContainedBookmarks().get(j).getDisplayName());
                obj.put("url", manager.root.getContainedFolders().get(i).getContainedBookmarks().get(j).getURL());
                pw.write(obj.toString() + "\n");
            }
        }
        pw.close();
        Tools.toastString(R.string.complete, requireContext());
        Tools.toastString(toastPath, requireContext());
    }

    public void importBookmarksFromFile(File file, Uri uri) {
        BookmarksManager mgr = BookmarksManager.loadBookmarksManager(requireContext());
        if (mgr == null) mgr = new BookmarksManager();

        final int FILE_JSON = 1;
        final int FILE_HTML = 2;
        int fileType = 0;
        boolean failed = false;

        if (uri != null) {
            String t = requireContext().getContentResolver().getType(uri);
            if (t != null && t.endsWith("plain")) fileType = FILE_JSON;
            else if (t != null && t.endsWith("html")) fileType = FILE_HTML;
        }
        if (file != null && file.getName().endsWith(".html")) fileType = FILE_HTML;

        try {
            Scanner s = (file != null)
                    ? new Scanner(file)
                    : new Scanner(requireContext().getContentResolver().openInputStream(uri));

            String currentFolder = null;
            while (s.hasNext()) {
                String line = s.nextLine();
                if (fileType == 0) {
                    if (line.startsWith("{") && line.contains("\"url\"")) fileType = FILE_JSON;
                    else { failed = true; break; }
                }
                if (fileType == FILE_JSON) {
                    JSONObject obj = new JSONObject(line);
                    String folder = obj.has("folder") ? obj.getString("folder") : null;
                    importBookmark(new Bookmark(obj.getString("url"), obj.getString("title")), folder, mgr);
                } else {
                    if (line.contains("<DT>") && line.contains("<H3")) {
                        String part = line.substring(line.indexOf("<H3"));
                        int gtIdx = part.indexOf(">");
                        int endIdx = part.indexOf("</H3");
                        if (gtIdx >= 0 && endIdx > gtIdx) currentFolder = part.substring(gtIdx + 1, endIdx);
                    } else if (line.contains("<DT>") && line.contains("<A HREF=")) {
                        String url = "";
                        String title = "";
                        int hrefStart = line.indexOf("<A HREF=\"") + 9;
                        if (hrefStart >= 9) {
                            String part1 = line.substring(hrefStart);
                            int quoteIdx = part1.indexOf('"');
                            int gtIdx = part1.indexOf('>');
                            int ltIdx = part1.indexOf('<', gtIdx > 0 ? gtIdx : 0);
                            if (quoteIdx >= 0) url = part1.substring(0, quoteIdx);
                            if (gtIdx >= 0 && ltIdx > gtIdx) title = part1.substring(gtIdx + 1, ltIdx);
                        }
                        Bookmark b = new Bookmark();
                        b.setDisplayName(title);
                        b.setUrl(url);
                        importBookmark(b, currentFolder, mgr);
                    }
                }
            }

            if (!failed && fileType != 0) Tools.toastString(R.string.complete, requireContext());
            else Tools.toastString(R.string.failed, requireContext());

            mgr.saveBookmarksManager(requireContext());
            BookmarksActivity.bookmarksMgr = mgr;
        } catch (Exception e) {
            e.printStackTrace();
            Tools.toastString(R.string.failed, requireContext());
        }
    }

    private void importBookmark(Bookmark bookmark, String folderName, BookmarksManager mgr) {
        BookmarkFolder target = null;
        if (folderName != null && !folderName.isEmpty()) {
            for (BookmarkFolder f : mgr.root.getContainedFolders()) {
                if (f.getDisplayName() != null && f.getDisplayName().equals(folderName)) { target = f; break; }
            }
            if (target == null) {
                target = new BookmarkFolder(folderName);
                mgr.root.addFolder(target);
            }
        }
        List<Bookmark> existing = (target != null)
                ? target.getAllBookMarks()
                : mgr.root.getAllBookMarks();
        for (Bookmark b : existing) {
            if (b.getUrl() != null && bookmark.getUrl() != null && b.getUrl().equals(bookmark.getUrl())) return;
        }
        if (target != null) target.addBookmark(bookmark);
        else mgr.root.addBookmark(bookmark);
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (resultCode == android.app.Activity.RESULT_OK && data != null) {
            if (requestCode == CREATE_BOOKMARKS_FILE) {
                try {
                    writeBookmarks(
                            requireContext().getContentResolver().openOutputStream(data.getData()),
                            data.getStringExtra(Intent.EXTRA_TITLE));
                } catch (Exception e) { e.printStackTrace(); }
            } else if (requestCode == OPEN_BOOKMARKS_FILE) {
                importBookmarksFromFile(null, data.getData());
            }
        }
    }
}
