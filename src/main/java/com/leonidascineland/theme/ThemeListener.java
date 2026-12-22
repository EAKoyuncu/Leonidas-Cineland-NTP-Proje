package com.leonidascineland.theme;

/**
 * Observer interface notified whenever the user switches between Laci and Efla themes.
 */
public interface ThemeListener {
    void onThemeChanged(AppTheme newTheme);
}
