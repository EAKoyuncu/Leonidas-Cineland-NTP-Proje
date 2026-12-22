package com.leonidascineland.ui;

import com.leonidascineland.i18n.Language;
import com.leonidascineland.i18n.LanguageListener;
import com.leonidascineland.i18n.LocalizationManager;
import com.leonidascineland.model.AbstractUser;
import com.leonidascineland.service.SessionManager;
import com.leonidascineland.theme.AppTheme;
import com.leonidascineland.theme.ThemeListener;
import com.leonidascineland.theme.ThemeManager;
import com.leonidascineland.util.ImageUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;

/**
 * Top navigation header modeled faithfully after Laci.png and Efla.png:
 *   Home   Movies   [Spartan Logo]   Account   Settings     (plus subtle Admin Portal button)
 */
public class TopNavBar extends JPanel implements ThemeListener, LanguageListener, SessionManager.SessionListener {

    public static final String TAB_HOME = "HOME";
    public static final String TAB_MOVIES = "MOVIES";
    public static final String TAB_HALLS = "HALLS";
    public static final String TAB_ACCOUNT = "ACCOUNT";
    public static final String TAB_SETTINGS = "SETTINGS";

    private String activeTab = TAB_HOME;
    private final JPanel leftBox;
    private final JPanel centerBar;
    private final JPanel rightBox;
    private final NavItemLabel homeBtn;
    private final NavItemLabel moviesBtn;
    private final NavItemLabel hallsBtn;
    private final NavItemLabel accountBtn;
    private final NavItemLabel settingsBtn;
    private final JLabel logoLabel;
    private final UIFactory.RoundedButton adminSwitchBtn;
    private final JLabel userChip;
    private int appliedTier = -1;
    private int currentAvatarSize = 28;

    public TopNavBar(Consumer<String> onTabSelected, Runnable onAdminClicked) {
        setOpaque(false);
        setLayout(new BorderLayout(8, 0));
        setBorder(new EmptyBorder(10, 6, 8, 6));

        // Left box: current user greeting chip (vertically centered, kept cleanly inside left curtain)
        leftBox = new JPanel(new GridBagLayout());
        leftBox.setOpaque(false);
        userChip = UIFactory.createLabel("", Font.BOLD, 13, ThemeManager.getInstance().getTheme().goldAccent);
        GridBagConstraints leftGc = new GridBagConstraints();
        leftGc.anchor = GridBagConstraints.WEST;
        leftGc.weightx = 1.0;
        leftBox.add(userChip, leftGc);
        add(leftBox, BorderLayout.WEST);

        // Centered template nav bar: Home  Movies  [Logo]  Account  Settings
        centerBar = new JPanel(new GridBagLayout());
        centerBar.setOpaque(false);

        homeBtn = new NavItemLabel(TAB_HOME, () -> selectTab(TAB_HOME, onTabSelected));
        moviesBtn = new NavItemLabel(TAB_MOVIES, () -> selectTab(TAB_MOVIES, onTabSelected));
        hallsBtn = new NavItemLabel(TAB_HALLS, () -> selectTab(TAB_HALLS, onTabSelected));
        accountBtn = new NavItemLabel(TAB_ACCOUNT, () -> selectTab(TAB_ACCOUNT, onTabSelected));
        settingsBtn = new NavItemLabel(TAB_SETTINGS, () -> selectTab(TAB_SETTINGS, onTabSelected));

        logoLabel = new JLabel();
        logoLabel.setToolTipText("Leonidas Cineland");
        logoLabel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        logoLabel.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { selectTab(TAB_HOME, onTabSelected); }
        });
        add(centerBar, BorderLayout.CENTER);

        // Right box: Admin Portal button (vertically centered, kept cleanly inside right curtain)
        rightBox = new JPanel(new GridBagLayout());
        rightBox.setOpaque(false);
        adminSwitchBtn = new UIFactory.RoundedButton("", UIFactory.RoundedButton.Style.GOLD, 18);
        adminSwitchBtn.addActionListener(e -> onAdminClicked.run());
        GridBagConstraints rightGc = new GridBagConstraints();
        rightGc.anchor = GridBagConstraints.EAST;
        rightGc.weightx = 1.0;
        rightBox.add(adminSwitchBtn, rightGc);
        add(rightBox, BorderLayout.EAST);

        applySizeTier(1);

        ThemeManager.getInstance().addListener(this);
        LocalizationManager.getInstance().addListener(this);
        SessionManager.getInstance().addListener(this);

        updateTexts();
        updateActiveHighlight();
        updateUserChip();
    }

    @Override
    public void doLayout() {
        int w = getWidth();
        if (w > 0) {
            int tier = (w >= 1220) ? 2 : (w >= 960 ? 1 : 0);
            if (tier != appliedTier) {
                applySizeTier(tier);
            }
        }
        super.doLayout();
    }

    private void applySizeTier(int tier) {
        appliedTier = tier;

        int barH;
        int sideW;
        int navFontSize;
        int itemGap;
        int logoGap;
        int logoH;
        int adminFontSize;
        Insets adminMargin;
        int chipFontSize;

        if (tier == 2) {
            // Maximized / wide desktop (e.g. 1920x1080)
            barH = 104;
            sideW = 198;
            navFontSize = 22;
            itemGap = 18;
            logoGap = 28;
            logoH = 74;
            adminFontSize = 14;
            adminMargin = new Insets(11, 20, 11, 20);
            chipFontSize = 14;
            currentAvatarSize = 30;
        } else if (tier == 1) {
            // Standard desktop (e.g. 1340x820)
            barH = 96;
            sideW = 166;
            navFontSize = 19;
            itemGap = 11;
            logoGap = 18;
            logoH = 64;
            adminFontSize = 13;
            adminMargin = new Insets(9, 15, 9, 15);
            chipFontSize = 13;
            currentAvatarSize = 27;
        } else {
            // Compact minimum window (e.g. 1120x700)
            barH = 88;
            sideW = 140;
            navFontSize = 15;
            itemGap = 6;
            logoGap = 10;
            logoH = 54;
            adminFontSize = 11;
            adminMargin = new Insets(7, 10, 7, 10);
            chipFontSize = 11;
            currentAvatarSize = 23;
        }

        setPreferredSize(new Dimension(0, barH));
        leftBox.setPreferredSize(new Dimension(sideW, barH - 18));
        rightBox.setPreferredSize(new Dimension(sideW, barH - 18));

        Font navFont = UIFactory.headerFont(Font.BOLD, navFontSize);
        homeBtn.setFont(navFont);
        moviesBtn.setFont(navFont);
        hallsBtn.setFont(navFont);
        accountBtn.setFont(navFont);
        settingsBtn.setFont(navFont);
        logoLabel.setIcon(ImageUtil.getLogoIcon(logoH));

        centerBar.removeAll();
        GridBagConstraints gc = new GridBagConstraints();
        gc.gridy = 0;
        gc.insets = new Insets(0, itemGap, 0, itemGap);
        gc.gridx = 0; centerBar.add(homeBtn, gc);
        gc.gridx = 1; centerBar.add(moviesBtn, gc);
        gc.gridx = 2; centerBar.add(hallsBtn, gc);
        gc.gridx = 3; gc.insets = new Insets(0, logoGap, 0, logoGap); centerBar.add(logoLabel, gc);
        gc.gridx = 4; gc.insets = new Insets(0, itemGap, 0, itemGap); centerBar.add(accountBtn, gc);
        gc.gridx = 5; centerBar.add(settingsBtn, gc);

        adminSwitchBtn.setFont(UIFactory.headerFont(Font.BOLD, adminFontSize));
        adminSwitchBtn.setMargin(adminMargin);
        userChip.setFont(UIFactory.headerFont(Font.BOLD, chipFontSize));
        updateUserChip();
        revalidate();
    }

    public void setActiveTab(String tab) {
        this.activeTab = tab;
        updateActiveHighlight();
    }

    private void selectTab(String tab, Consumer<String> callback) {
        this.activeTab = tab;
        updateActiveHighlight();
        callback.accept(tab);
    }

    private void updateActiveHighlight() {
        homeBtn.setActive(TAB_HOME.equals(activeTab));
        moviesBtn.setActive(TAB_MOVIES.equals(activeTab));
        hallsBtn.setActive(TAB_HALLS.equals(activeTab));
        accountBtn.setActive(TAB_ACCOUNT.equals(activeTab));
        settingsBtn.setActive(TAB_SETTINGS.equals(activeTab));
    }

    private void updateTexts() {
        LocalizationManager loc = LocalizationManager.getInstance();
        homeBtn.setText(loc.get("nav.home"));
        moviesBtn.setText(loc.get("nav.movies"));
        hallsBtn.setText(loc.get("nav.halls"));
        accountBtn.setText(loc.get("nav.account"));
        settingsBtn.setText(loc.get("nav.settings"));
        adminSwitchBtn.setText("⚙ " + loc.get("nav.admin"));
    }

    private void updateUserChip() {
        AbstractUser u = SessionManager.getInstance().getCurrentUser();
        if (u == null) {
            userChip.setText("");
            userChip.setIcon(null);
        } else {
            userChip.setIcon(ImageUtil.getCircularAvatar(u.getAvatarPath(), currentAvatarSize, ThemeManager.getInstance().getTheme().goldAccent));
            String displayName = u.getFullName();
            if (displayName != null && displayName.length() > 14) {
                displayName = displayName.substring(0, 12) + "…";
            }
            userChip.setForeground(ThemeManager.getInstance().getTheme().goldAccent);
            userChip.setText(" " + displayName);
        }
    }

    @Override
    public void onThemeChanged(AppTheme newTheme) {
        updateUserChip();
        repaint();
    }

    @Override
    public void onLanguageChanged(Language newLanguage) {
        updateTexts();
        revalidate();
        repaint();
    }

    @Override
    public void onSessionChanged(AbstractUser currentUser) {
        updateUserChip();
    }

    private static class NavItemLabel extends JLabel {
        private boolean active;
        private boolean hovered;

        NavItemLabel(String id, Runnable onClick) {
            super("", SwingConstants.CENTER);
            setFont(UIFactory.headerFont(Font.BOLD, 20));
            setForeground(Color.WHITE);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(6, 6, 9, 6));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                @Override public void mouseExited(MouseEvent e)  { hovered = false; repaint(); }
                @Override public void mouseClicked(MouseEvent e) { onClick.run(); }
            });
        }

        void setActive(boolean active) {
            this.active = active;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            AppTheme th = ThemeManager.getInstance().getTheme();
            setForeground(active ? th.goldAccent : (hovered ? new Color(255, 240, 195) : Color.WHITE));
            super.paintComponent(g);
            if (active || hovered) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(active ? th.goldAccent : new Color(255, 255, 255, 130));
                int barW = getWidth() - 16;
                g2.fillRoundRect(8, getHeight() - 4, barW, 3, 3, 3);
                g2.dispose();
            }
        }
    }
}