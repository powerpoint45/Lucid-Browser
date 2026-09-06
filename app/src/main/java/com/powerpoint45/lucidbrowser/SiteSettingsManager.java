package com.powerpoint45.lucidbrowser;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SiteSettingsManager {

    private static final String PREF_NAME = "site_settings_v2";
    public static final int USE_GLOBAL = 0;
    public static final int ENABLED    = 1;
    public static final int DISABLED   = 2;

    private static final String KEY_BLOCK_COOKIES  = "bc_";
    private static final String KEY_BLOCK_IMAGES   = "bi_";
    private static final String KEY_BLOCK_JS       = "bj_";
    private static final String KEY_DESKTOP_MODE   = "dm_";
    private static final String KEY_AD_BLOCK       = "ab_";
    private static final String KEY_TRACKER_BLOCK  = "tb_";
    private static final String KEY_READER_MODE    = "rm_";
    private static final String KEY_DARK_MODE      = "dk_";
    private static final String KEY_HOSTS_LIST     = "__hosts__";

    private static final String[] ALL_PREFIXES = {
        KEY_BLOCK_COOKIES, KEY_BLOCK_IMAGES, KEY_BLOCK_JS,
        KEY_DESKTOP_MODE, KEY_AD_BLOCK, KEY_TRACKER_BLOCK,
        KEY_READER_MODE, KEY_DARK_MODE
    };

    private final SharedPreferences prefs;

    public SiteSettingsManager(Context context) {
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    private String sanitizeHost(String host) {
        if (host == null) return "";
        return host.replace(".", "_").replace("-", "_").replace(":", "_").toLowerCase();
    }

    public SiteSettings getSettings(String host) {
        String key = sanitizeHost(host);
        SiteSettings s = new SiteSettings();
        s.host = host;
        s.blockCookies       = prefs.getInt(KEY_BLOCK_COOKIES   + key, USE_GLOBAL);
        s.blockImages        = prefs.getInt(KEY_BLOCK_IMAGES    + key, USE_GLOBAL);
        s.blockJavaScript    = prefs.getInt(KEY_BLOCK_JS        + key, USE_GLOBAL);
        s.desktopMode        = prefs.getInt(KEY_DESKTOP_MODE    + key, USE_GLOBAL);
        s.adBlockOverride    = prefs.getInt(KEY_AD_BLOCK        + key, USE_GLOBAL);
        s.trackerBlockOverride = prefs.getInt(KEY_TRACKER_BLOCK + key, USE_GLOBAL);
        s.readerMode         = prefs.getInt(KEY_READER_MODE     + key, USE_GLOBAL);
        s.darkModeOverride   = prefs.getInt(KEY_DARK_MODE       + key, USE_GLOBAL);
        return s;
    }

    public void saveSettings(SiteSettings settings) {
        String key = sanitizeHost(settings.host);
        prefs.edit()
            .putInt(KEY_BLOCK_COOKIES   + key, settings.blockCookies)
            .putInt(KEY_BLOCK_IMAGES    + key, settings.blockImages)
            .putInt(KEY_BLOCK_JS        + key, settings.blockJavaScript)
            .putInt(KEY_DESKTOP_MODE    + key, settings.desktopMode)
            .putInt(KEY_AD_BLOCK        + key, settings.adBlockOverride)
            .putInt(KEY_TRACKER_BLOCK   + key, settings.trackerBlockOverride)
            .putInt(KEY_READER_MODE     + key, settings.readerMode)
            .putInt(KEY_DARK_MODE       + key, settings.darkModeOverride)
            .apply();

        Set<String> hosts = getHostsSet();
        hosts.add(settings.host);
        prefs.edit().putStringSet(KEY_HOSTS_LIST, hosts).apply();
    }

    public void resetSettings(String host) {
        String key = sanitizeHost(host);
        prefs.edit()
            .remove(KEY_BLOCK_COOKIES   + key)
            .remove(KEY_BLOCK_IMAGES    + key)
            .remove(KEY_BLOCK_JS        + key)
            .remove(KEY_DESKTOP_MODE    + key)
            .remove(KEY_AD_BLOCK        + key)
            .remove(KEY_TRACKER_BLOCK   + key)
            .remove(KEY_READER_MODE     + key)
            .remove(KEY_DARK_MODE       + key)
            .apply();

        Set<String> hosts = getHostsSet();
        hosts.remove(host);
        prefs.edit().putStringSet(KEY_HOSTS_LIST, hosts).apply();
    }

    private Set<String> getHostsSet() {
        Set<String> existing = prefs.getStringSet(KEY_HOSTS_LIST, null);
        if (existing == null) {
            return new HashSet<>();
        }
        return new HashSet<>(existing);
    }

    public List<String> getAllHostsWithOverrides() {
        Set<String> hostsSet = prefs.getStringSet(KEY_HOSTS_LIST, null);
        if (hostsSet == null || hostsSet.isEmpty()) {
            return new ArrayList<>();
        }
        List<String> hosts = new ArrayList<>();
        for (String host : hostsSet) {
            if (hasOverrides(host)) {
                hosts.add(host);
            }
        }
        Collections.sort(hosts, String.CASE_INSENSITIVE_ORDER);
        return hosts;
    }

    public boolean hasOverrides(String host) {
        String key = sanitizeHost(host);
        for (String prefix : ALL_PREFIXES) {
            if (prefs.getInt(prefix + key, USE_GLOBAL) != USE_GLOBAL) return true;
        }
        return false;
    }

    public static class SiteSettings {
        public String host;
        public int blockCookies;
        public int blockImages;
        public int blockJavaScript;
        public int desktopMode;
        public int adBlockOverride;
        public int trackerBlockOverride;
        public int readerMode;
        public int darkModeOverride;

        public boolean effective(int value, boolean globalDefault) {
            if (value == ENABLED) return true;
            if (value == DISABLED) return false;
            return globalDefault;
        }

        public boolean effectiveBlockCookies()     { return effective(blockCookies, false); }
        public boolean effectiveBlockImages()      { return effective(blockImages, !Properties.webpageProp.enableimages); }
        public boolean effectiveLoadImages()       { return !effectiveBlockImages(); }
        public boolean effectiveBlockJavaScript()  { return effective(blockJavaScript, false); }
        public boolean effectiveDesktopMode()      { return effective(desktopMode, Properties.isDesktopMode()); }
        public boolean effectiveAdBlock()          { return effective(adBlockOverride, Properties.adBlocking); }
        public boolean effectiveTrackerBlock()     { return effective(trackerBlockOverride, Properties.trackerBlocking); }
        public boolean effectiveReaderMode()       { return effective(readerMode, false); }
        public boolean effectiveDarkMode()         { return effective(darkModeOverride, Properties.pageDarkMode); }

        public boolean isOverridden(int value) { return value != USE_GLOBAL; }
    }
}
