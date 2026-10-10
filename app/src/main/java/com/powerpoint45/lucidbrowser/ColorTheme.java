package com.powerpoint45.lucidbrowser;

public class ColorTheme {
    public final String key;
    public final int nameResId;
    public final int actionBarColor;   // pref "actionbarcolor"
    public final int textColor;        // pref "textcolor"
    public final int urlBarColor;      // pref "urlbarcolor"
    public final boolean darkTheme;    // pref "holodark"
    public final String sidebarTheme;  // pref "sidebartheme": "b", "w"
    public final boolean isPremium;    // true = premium only, false = free

    public ColorTheme(String key, int nameResId, int actionBarColor, int textColor,
                      int urlBarColor, boolean darkTheme, String sidebarTheme) {
        this(key, nameResId, actionBarColor, textColor, urlBarColor, darkTheme, sidebarTheme, true);
    }

    public ColorTheme(String key, int nameResId, int actionBarColor, int textColor,
                      int urlBarColor, boolean darkTheme, String sidebarTheme, boolean isPremium) {
        this.key = key;
        this.nameResId = nameResId;
        this.actionBarColor = actionBarColor;
        this.textColor = textColor;
        this.urlBarColor = urlBarColor;
        this.darkTheme = darkTheme;
        this.sidebarTheme = sidebarTheme;
        this.isPremium = isPremium;
    }
}
