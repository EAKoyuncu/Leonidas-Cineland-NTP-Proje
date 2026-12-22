package com.leonidascineland.theme;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * Singleton ThemeManager supporting live switching between Laci and Efla themes.
 */
public final class ThemeManager {
    private static final String PREFS_FILE = "data/app_prefs.properties";
    private static ThemeManager instance;
    private AppTheme currentTheme = AppTheme.LACI;
    private final List<ThemeListener> listeners = new ArrayList<>();

    private ThemeManager() {
        loadSavedTheme();
    }

    public static synchronized ThemeManager getInstance() {
        if (instance == null) {
            instance = new ThemeManager();
        }
        return instance;
    }

    public AppTheme getTheme() {
        return currentTheme;
    }

    public void setTheme(AppTheme theme) {
        if (theme == null || theme == this.currentTheme) return;
        this.currentTheme = theme;
        saveTheme();
        for (ThemeListener l : new ArrayList<>(listeners)) {
            l.onThemeChanged(theme);
        }
    }

    public void addListener(ThemeListener listener) {
        if (!listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public void removeListener(ThemeListener listener) {
        listeners.remove(listener);
    }

    private void loadSavedTheme() {
        File f = new File(PREFS_FILE);
        if (!f.exists()) return;
        Properties props = new Properties();
        try (FileInputStream fis = new FileInputStream(f)) {
            props.load(fis);
            String t = props.getProperty("theme", "LACI");
            currentTheme = AppTheme.valueOf(t);
        } catch (Exception ignored) {
            currentTheme = AppTheme.LACI;
        }
    }

    private void saveTheme() {
        File f = new File(PREFS_FILE);
        if (f.getParentFile() != null) f.getParentFile().mkdirs();
        Properties props = new Properties();
        if (f.exists()) {
            try (FileInputStream fis = new FileInputStream(f)) {
                props.load(fis);
            } catch (Exception ignored) {}
        }
        props.setProperty("theme", currentTheme.name());
        try (FileOutputStream fos = new FileOutputStream(f)) {
            props.store(fos, "Leonidas Cineland Preferences");
        } catch (Exception ignored) {}
    }
}