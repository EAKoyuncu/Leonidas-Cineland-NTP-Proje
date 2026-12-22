package com.leonidascineland.ui;

import com.leonidascineland.i18n.Language;
import com.leonidascineland.i18n.LanguageListener;
import com.leonidascineland.i18n.LocalizationManager;
import com.leonidascineland.theme.AppTheme;
import com.leonidascineland.theme.ThemeListener;
import com.leonidascineland.theme.ThemeManager;

import javax.swing.*;

/**
 * Abstract base Swing panel demonstrating OOP Inheritance & Observer pattern.
 * Automatically subscribes to live Theme (Laci/Efla) and Language (TR/EN) updates.
 */
public abstract class ThemedPanel extends JPanel implements ThemeListener, LanguageListener {

    protected ThemedPanel() {
        setOpaque(false);
        ThemeManager.getInstance().addListener(this);
        LocalizationManager.getInstance().addListener(this);
    }

    protected AppTheme theme() {
        return ThemeManager.getInstance().getTheme();
    }

    protected String t(String key) {
        return LocalizationManager.getInstance().get(key);
    }

    @Override
    public void onThemeChanged(AppTheme newTheme) {
        applyTheme(newTheme);
        revalidate();
        repaint();
    }

    @Override
    public void onLanguageChanged(Language newLanguage) {
        applyLanguage();
        revalidate();
        repaint();
    }

    protected abstract void applyTheme(AppTheme theme);

    protected abstract void applyLanguage();

    public void refreshData() {
        // Optional override for panels that display live SQL data
    }
}
