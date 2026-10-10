package com.powerpoint45.lucidbrowser;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Resources;

import androidx.appcompat.app.AlertDialog;

import com.powerpoint45.lucidbrowser.R;

/**
 * Manages premium feature access for the free version of Lucid Browser.
 * Free users see upgrade prompts when trying to use premium features.
 */
public class PremiumManager {

    private static final String PREFS_NAME = "premium_prefs";
    private static final String KEY_IS_PREMIUM = "is_premium";

    /** Premium feature identifiers */
    public enum Feature {
        AD_BLOCKING,
        TRACKER_BLOCKING,
        READER_MODE,
        DARK_WEBPAGE_MODE,
        SITE_SETTINGS,
        SITE_SETTINGS_LIST,
        USER_AGENT_CUSTOM,
        USER_AGENT_PRESET,
        COLOR_THEMES,
        BACKUP_THEME,
        PRINT,
        READING_LIST,
        BOOKMARK_IMPORT_EXPORT,
        CONSOLE,
    }

    /**
     * Returns true if the user has premium access.
     */
    public static boolean isPremium(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getBoolean(KEY_IS_PREMIUM, false);
    }

    /**
     * Set premium status (for future billing integration).
     */
    public static void setPremium(Context context, boolean premium) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putBoolean(KEY_IS_PREMIUM, premium).apply();
    }

    /**
     * Check if a feature is available to the user.
     * If the feature is locked, shows the upgrade dialog.
     *
     * @param activity  The activity context
     * @param feature   The feature to check
     * @return true if the feature is available, false if locked (dialog shown)
     */
    public static boolean checkFeature(Activity activity, Feature feature) {
        if (isPremium(activity)) return true;
        showUpgradeDialog(activity, getFeatureName(activity, feature));
        return false;
    }

    /**
     * Show upgrade dialog prompting the user to support the browser.
     */
    public static void showUpgradeDialog(Activity activity) {
        showUpgradeDialog(activity, null);
    }

    /**
     * Show upgrade dialog with the specific feature name.
     */
    public static void showUpgradeDialog(Activity activity, String featureName) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;

        Resources res = activity.getResources();
        String title = res.getString(R.string.upgrade_title);
        String message;
        if (featureName != null && !featureName.isEmpty()) {
            message = res.getString(R.string.upgrade_feature_message, featureName);
        } else {
            message = res.getString(R.string.upgrade_message);
        }

        new AlertDialog.Builder(activity)
                .setTitle(title)
                .setMessage(message)
                .setCancelable(true)
                .setPositiveButton(R.string.upgrade_support, (dialog, which) -> {
                    openSupportPage(activity);
                })
                .setNegativeButton(activity.getResources().getString(android.R.string.cancel), null)
                .setOnDismissListener(dialog -> {
                    if (activity instanceof MainActivity) {
                        ((MainActivity) activity).supportDismissed();
                    }
                })
                .show();
    }

    /**
     * Open the support/donation page.
     */
    private static void openSupportPage(Context context) {
        try {
            android.content.Intent intent = new android.content.Intent(
                    android.content.Intent.ACTION_VIEW,
                    android.net.Uri.parse("https://play.google.com/store/apps/details?id=com.powerpoint45.lucidbrowserpro"));
            intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Exception e) {
            // Silently fail if no browser available
        }
    }

    /**
     * Get the display name for a feature.
     */
    private static String getFeatureName(Context context, Feature feature) {
        Resources res = context.getResources();
        switch (feature) {
            case AD_BLOCKING:
                return res.getString(R.string.enable_ad_blocking);
            case TRACKER_BLOCKING:
                return res.getString(R.string.tracker_blocking);
            case READER_MODE:
                return res.getString(R.string.reader_mode);
            case DARK_WEBPAGE_MODE:
                return res.getString(R.string.dark_webpage_mode);
            case SITE_SETTINGS:
            case SITE_SETTINGS_LIST:
                return res.getString(R.string.site_settings);
            case USER_AGENT_CUSTOM:
            case USER_AGENT_PRESET:
                return res.getString(R.string.user_agent_title);
            case COLOR_THEMES:
                return res.getString(R.string.colortheme_settings_title);
            case BACKUP_THEME:
                return res.getString(R.string.pref_backup_theme_title);
            case PRINT:
                return res.getString(R.string.print_page);
            case READING_LIST:
                return res.getString(R.string.reading_list);
            case BOOKMARK_IMPORT_EXPORT:
                return res.getString(R.string.import_bookmarks);
            case CONSOLE:
                return res.getString(R.string.error_console);
            default:
                return null;
        }
    }
}
