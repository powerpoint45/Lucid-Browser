package com.powerpoint45.lucidbrowser;

import android.content.Context;
import android.content.SharedPreferences;

import com.powerpoint45.lucidbrowser.R;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class ColorThemes {

    public static final List<ColorTheme> PRESET_THEMES = Collections.unmodifiableList(Arrays.asList(
        new ColorTheme("aurora",   R.string.theme_aurora,   0xFF0A1120, 0xFF2DD4BF, 0xA00C1825, true,  "b", true),
        new ColorTheme("midnight", R.string.theme_midnight, 0xFF0D0D14, 0xFF6366F1, 0xA00A0A12, true,  "b", true),
        new ColorTheme("ocean",    R.string.theme_ocean,    0xFF001830, 0xFF22D3EE, 0xA0001428, true,  "b", true),
        new ColorTheme("sunset",   R.string.theme_sunset,   0xFF1C0A00, 0xFFFF6B35, 0xA0160800, true,  "b", true),
        new ColorTheme("forest",   R.string.theme_forest,   0xFF041A06, 0xFF4ADE80, 0xA0031404, true,  "b", true),
        new ColorTheme("rose",     R.string.theme_rose,     0xFF1A0614, 0xFFEC4899, 0xA014050F, true,  "b", true),
        new ColorTheme("titanium", R.string.theme_titanium, 0xFF111318, 0xFFD4D8E1, 0xA00D1015, true,  "b", true),
        new ColorTheme("glacier",  R.string.theme_glacier,  0xFFDCEEFB, 0xFF1565C0, 0xA0C5E0F5, false, "w", false),
        new ColorTheme("sand",     R.string.theme_sand,     0xFFF5EFE6, 0xFF7C5430, 0xA0EDE4D6, false, "w", false),
        new ColorTheme("nebula",   R.string.theme_nebula,   0xFF0D0520, 0xFFD946EF, 0xA00A0318, true,  "b", true),
        new ColorTheme("cherry",   R.string.theme_cherry,   0xFF1A0508, 0xFFFF4B6E, 0xA0140306, true,  "b", true),
        new ColorTheme("carbon",   R.string.theme_carbon,   0xFF0A0A0A, 0xFFFBBF24, 0xA0080808, true,  "b", false),
        new ColorTheme("slate",    R.string.theme_slate,    0xFF0F172A, 0xFF94A3B8, 0xA00C1424, true,  "b", false),
        new ColorTheme("mint",     R.string.theme_mint,     0xFFE8F8F0, 0xFF059669, 0xA0D8F0E4, false, "w", true),
        new ColorTheme("lavender", R.string.theme_lavender, 0xFFF0ECF8, 0xFF7C3AED, 0xA0E4DCF4, false, "w", true),
        new ColorTheme("crimson",  R.string.theme_crimson,  0xFF140008, 0xFFEF4444, 0xA00F0005, true,  "b", true),
        new ColorTheme("void",     R.string.theme_void,     0xFF030305, 0xFF00E5FF, 0xA0020203, true,  "b", true),
        new ColorTheme("brass",    R.string.theme_brass,    0xFF120E00, 0xFFD97706, 0xA00E0B00, true,  "b", true)
    ));

    // Backup pref keys
    static final String BACKUP_EXISTS_KEY = "theme_backup_exists";
    static final String BACKUP_ACTION_BAR = "theme_backup_actionbarcolor";
    static final String BACKUP_TEXT_COLOR = "theme_backup_textcolor";
    static final String BACKUP_URL_BAR    = "theme_backup_urlbarcolor";
    static final String BACKUP_DARK_THEME = "theme_backup_holodark";
    static final String BACKUP_SIDEBAR    = "theme_backup_sidebartheme";

    /**
     * Applies a preset ColorTheme to SharedPreferences and the live Properties fields.
     *
     * @return true if the darkTheme value changed (caller may need to recreate the activity).
     */
    @SuppressWarnings("deprecation")
    public static boolean applyTheme(ColorTheme theme, SharedPreferences prefs, Context context) {
        boolean previousDark = prefs.getBoolean("holodark", false);

        prefs.edit()
            .putInt("actionbarcolor", theme.actionBarColor)
            .putInt("textcolor",      theme.textColor)
            .putInt("urlbarcolor",    theme.urlBarColor)
            .putBoolean("holodark",   theme.darkTheme)
            .putString("sidebartheme", theme.sidebarTheme)
            .apply();

        Properties.appProp.actionBarColor  = theme.actionBarColor;
        Properties.appProp.primaryIntColor = theme.textColor;
        Properties.appProp.urlBarColor     = theme.urlBarColor;
        Properties.appProp.darkTheme       = theme.darkTheme;
        Properties.sidebarProp.theme       = theme.sidebarTheme;

        return previousDark != theme.darkTheme;
    }

    /**
     * Saves the current theme prefs into backup keys so they can be restored later as "My Theme".
     */
    @SuppressWarnings("deprecation")
    public static void backupCurrentTheme(SharedPreferences prefs, Context context) {
        int actionBarColor = prefs.getInt("actionbarcolor",
                context.getResources().getColor(R.color.def_url_ab_bg));
        int textColor      = prefs.getInt("textcolor",
                context.getResources().getColor(R.color.def_url_txt));
        int urlBarColor    = prefs.getInt("urlbarcolor",
                context.getResources().getColor(R.color.urlfront));
        boolean darkTheme  = prefs.getBoolean("holodark", false);
        String sidebarTheme = prefs.getString("sidebartheme", "w");

        prefs.edit()
            .putInt(BACKUP_ACTION_BAR, actionBarColor)
            .putInt(BACKUP_TEXT_COLOR, textColor)
            .putInt(BACKUP_URL_BAR,    urlBarColor)
            .putBoolean(BACKUP_DARK_THEME, darkTheme)
            .putString(BACKUP_SIDEBAR, sidebarTheme)
            .putBoolean(BACKUP_EXISTS_KEY, true)
            .apply();
    }

    /**
     * Returns a ColorTheme representing the backed-up "My Theme", or null if no backup exists.
     */
    public static ColorTheme getMyTheme(SharedPreferences prefs, Context context) {
        if (!prefs.getBoolean(BACKUP_EXISTS_KEY, false)) {
            return null;
        }

        @SuppressWarnings("deprecation")
        int defActionBar = context.getResources().getColor(R.color.def_url_ab_bg);
        @SuppressWarnings("deprecation")
        int defText      = context.getResources().getColor(R.color.def_url_txt);
        @SuppressWarnings("deprecation")
        int defUrlBar    = context.getResources().getColor(R.color.urlfront);

        int actionBarColor  = prefs.getInt(BACKUP_ACTION_BAR, defActionBar);
        int textColor       = prefs.getInt(BACKUP_TEXT_COLOR, defText);
        int urlBarColor     = prefs.getInt(BACKUP_URL_BAR,    defUrlBar);
        boolean darkTheme   = prefs.getBoolean(BACKUP_DARK_THEME, false);
        String sidebarTheme = prefs.getString(BACKUP_SIDEBAR, "w");

        return new ColorTheme(
            "my_theme",
            R.string.theme_my_theme,
            actionBarColor,
            textColor,
            urlBarColor,
            darkTheme,
            sidebarTheme
        );
    }

    /**
     * Compares current pref values against all presets (and the my_theme backup if it exists)
     * and returns the matching theme key, or null if there is no exact match.
     */
    @SuppressWarnings("deprecation")
    public static String getActiveThemeKey(SharedPreferences prefs, Context context) {
        int currentActionBar  = prefs.getInt("actionbarcolor",
                context.getResources().getColor(R.color.def_url_ab_bg));
        int currentText       = prefs.getInt("textcolor",
                context.getResources().getColor(R.color.def_url_txt));
        int currentUrlBar     = prefs.getInt("urlbarcolor",
                context.getResources().getColor(R.color.urlfront));
        boolean currentDark   = prefs.getBoolean("holodark", false);
        String currentSidebar = prefs.getString("sidebartheme", "w");

        for (ColorTheme theme : PRESET_THEMES) {
            if (theme.actionBarColor == currentActionBar
                    && theme.textColor == currentText
                    && theme.urlBarColor == currentUrlBar
                    && theme.darkTheme == currentDark
                    && currentSidebar != null && theme.sidebarTheme != null && theme.sidebarTheme.equals(currentSidebar)) {
                return theme.key;
            }
        }

        ColorTheme myTheme = getMyTheme(prefs, context);
        if (myTheme != null
                && myTheme.actionBarColor == currentActionBar
                && myTheme.textColor == currentText
                && myTheme.urlBarColor == currentUrlBar
                && myTheme.darkTheme == currentDark
                && currentSidebar != null && myTheme.sidebarTheme != null && myTheme.sidebarTheme.equals(currentSidebar)) {
            return myTheme.key;
        }

        return null;
    }
}
