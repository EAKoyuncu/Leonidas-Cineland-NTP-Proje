package com.leonidascineland.ui.admin;

import com.leonidascineland.theme.AppTheme;
import com.leonidascineland.ui.ThemedPanel;
import com.leonidascineland.ui.UIFactory;
import com.leonidascineland.util.ImageUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Dedicated Administrator Portal interface separated from the Customer interface.
 */
public class AdminDashboardPanel extends ThemedPanel {
    private final Runnable onBackToUser;
    private final Runnable onGlobalDataChanged;

    private JLabel titleLabel;
    private UIFactory.RoundedButton backBtn;
    private JTabbedPane tabs;
    private AdminMoviesShowtimesTab moviesTab;
    private AdminCinemasHallsTab cinemasTab;
    private AdminOccupancyTab occupancyTab;

    public AdminDashboardPanel(Runnable onBackToUser, Runnable onGlobalDataChanged) {
        this.onBackToUser = onBackToUser;
        this.onGlobalDataChanged = onGlobalDataChanged;
        setLayout(new BorderLayout(0, 10));
        setBorder(new EmptyBorder(10, 8, 10, 8));

        // Dedicated Admin Header Bar
        UIFactory.GlassCard header = new UIFactory.GlassCard(new BorderLayout(12, 0), 16);
        header.setBorder(new EmptyBorder(10, 18, 10, 18));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        left.setOpaque(false);
        left.add(new JLabel(ImageUtil.getLogoIcon(46)));
        titleLabel = UIFactory.createTitleLabel("", 21, theme().goldAccent);
        left.add(titleLabel);
        header.add(left, BorderLayout.WEST);

        backBtn = new UIFactory.RoundedButton("", UIFactory.RoundedButton.Style.GOLD, 16);
        backBtn.addActionListener(e -> onBackToUser.run());
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 6));
        right.setOpaque(false);
        right.add(backBtn);
        header.add(right, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        Runnable syncAll = () -> {
            if (moviesTab != null) moviesTab.refreshData();
            if (cinemasTab != null) cinemasTab.refreshData();
            if (occupancyTab != null) occupancyTab.refreshData();
            if (onGlobalDataChanged != null) onGlobalDataChanged.run();
        };

        moviesTab = new AdminMoviesShowtimesTab(syncAll);
        cinemasTab = new AdminCinemasHallsTab(syncAll);
        occupancyTab = new AdminOccupancyTab();

        tabs = UIFactory.createStyledTabbedPane();

        tabs.addTab("", moviesTab);
        tabs.addTab("", cinemasTab);
        tabs.addTab("", occupancyTab);
        tabs.addChangeListener(e -> refreshData());

        add(tabs, BorderLayout.CENTER);
        applyLanguage();
    }

    public void selectTab(int index) {
        tabs.setSelectedIndex(index);
    }

    @Override
    public void refreshData() {
        moviesTab.refreshData();
        cinemasTab.refreshData();
        occupancyTab.refreshData();
    }

    @Override
    protected void applyTheme(AppTheme theme) {
        titleLabel.setForeground(theme.goldAccent);
        tabs.setBackground(theme.tableHeaderBg);
    }

    @Override
    protected void applyLanguage() {
        titleLabel.setText(t("admin.title"));
        backBtn.setText("←  " + t("nav.backToUser"));
        tabs.setTitleAt(0, "🎬  " + t("admin.tabMovies"));
        tabs.setTitleAt(1, "🏛  " + t("admin.tabCinemas"));
        tabs.setTitleAt(2, "💺  " + t("admin.tabOccupancy"));
    }
}