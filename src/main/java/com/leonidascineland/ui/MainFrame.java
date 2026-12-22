package com.leonidascineland.ui;

import com.leonidascineland.service.SessionManager;
import com.leonidascineland.ui.admin.AdminDashboardPanel;
import com.leonidascineland.ui.admin.AdminLoginDialog;
import com.leonidascineland.ui.user.AccountPanel;
import com.leonidascineland.ui.user.HallsPanel;
import com.leonidascineland.ui.user.HomePanel;
import com.leonidascineland.ui.user.MoviesPanel;
import com.leonidascineland.ui.user.SettingsPanel;
import com.leonidascineland.util.ImageUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.image.BufferedImage;

/**
 * Main desktop JFrame for Leonidas Cineland.
 * Hosts:
 * - Giriş.png interactive split-curtain splash overlay
 * - Customer Interface (Home, Movies, Account, Settings) over Laci/Efla draped curtain stage
 * - Dedicated Admin Interface (Movies & Showtimes, Cinemas & Halls, Bookings & Seat Occupancy)
 */
public class MainFrame extends JFrame {
    public static final String MODE_USER = "USER";
    public static final String MODE_ADMIN = "ADMIN";

    private final JLayeredPane layeredPane;
    private final StageBackgroundPanel stagePanel;
    private final CardLayout modeCards;
    private final JPanel modeContainer;

    private final TopNavBar topNavBar;
    private final CardLayout userTabCards;
    private final JPanel userTabContainer;

    private final HomePanel homePanel;
    private final MoviesPanel moviesPanel;
    private final HallsPanel hallsPanel;
    private final AccountPanel accountPanel;
    private final SettingsPanel settingsPanel;
    private final AdminDashboardPanel adminDashboard;
    private final CurtainSplashPanel curtainSplash;
    private final CurtainTransitionOverlay curtainTransition;
    private String currentUserTab = TopNavBar.TAB_HOME;

    public MainFrame() {
        super("Leonidas Cineland");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1340, 820);
        setMinimumSize(new Dimension(1120, 700));
        setLocationRelativeTo(null);

        BufferedImage appIcon = ImageUtil.loadBufferedImage("resource:/assets/logo_transparent.png");
        if (appIcon != null) {
            setIconImage(appIcon);
        }

        layeredPane = new JLayeredPane() {
            @Override
            public void doLayout() {
                int w = getWidth();
                int h = getHeight();
                for (Component c : getComponents()) {
                    c.setBounds(0, 0, w, h);
                }
            }
        };
        setContentPane(layeredPane);

        stagePanel = new StageBackgroundPanel();
        modeCards = new CardLayout();
        modeContainer = new JPanel(modeCards);
        modeContainer.setOpaque(false);
        stagePanel.getContentHolder().add(modeContainer, BorderLayout.CENTER);

        // --- USER INTERFACE ---
        JPanel userShell = new JPanel(new BorderLayout());
        userShell.setOpaque(false);

        userTabCards = new CardLayout();
        userTabContainer = new JPanel(userTabCards);
        userTabContainer.setOpaque(false);

        homePanel = new HomePanel(() -> switchUserTab(TopNavBar.TAB_MOVIES));
        moviesPanel = new MoviesPanel();
        hallsPanel = new HallsPanel();
        accountPanel = new AccountPanel();
        settingsPanel = new SettingsPanel();

        userTabContainer.add(homePanel, TopNavBar.TAB_HOME);
        userTabContainer.add(moviesPanel, TopNavBar.TAB_MOVIES);
        userTabContainer.add(hallsPanel, TopNavBar.TAB_HALLS);
        userTabContainer.add(accountPanel, TopNavBar.TAB_ACCOUNT);
        userTabContainer.add(settingsPanel, TopNavBar.TAB_SETTINGS);

        topNavBar = new TopNavBar(this::switchUserTab, this::openAdminPortal);
        userShell.add(topNavBar, BorderLayout.NORTH);
        userShell.add(userTabContainer, BorderLayout.CENTER);

        // --- ADMIN INTERFACE ---
        adminDashboard = new AdminDashboardPanel(
                this::switchToUserInterface,
                this::refreshAllUserPanels
        );

        modeContainer.add(userShell, MODE_USER);
        modeContainer.add(adminDashboard, MODE_ADMIN);

        // --- CURTAIN SPLASH OVERLAY (Giriş.png) ---
        curtainSplash = new CurtainSplashPanel(this::onCurtainOpened);
        curtainTransition = new CurtainTransitionOverlay();

        layeredPane.add(stagePanel, JLayeredPane.DEFAULT_LAYER);
        layeredPane.add(curtainTransition, JLayeredPane.PALETTE_LAYER);
        layeredPane.add(curtainSplash, JLayeredPane.MODAL_LAYER);

        // Keep both layers tightly synced to frame dimensions
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                syncLayerBounds();
            }
        });
        syncLayerBounds();
    }

    private void syncLayerBounds() {
        Dimension d = getContentPane().getSize();
        stagePanel.setBounds(0, 0, d.width, d.height);
        curtainTransition.setBounds(0, 0, d.width, d.height);
        curtainSplash.setBounds(0, 0, d.width, d.height);
        stagePanel.revalidate();
    }

    public void switchUserTab(String tab) {
        if (tab == null) return;
        topNavBar.setActiveTab(tab);

        if (tab.equals(currentUserTab) && !curtainTransition.isTransitioning()) {
            return;
        }

        // If the welcome splash curtain is still covering the frame, swap directly without double-curtain
        if (curtainSplash.getParent() != null && curtainSplash.isVisible()) {
            applyUserTabSwitch(tab);
            return;
        }

        curtainTransition.play(() -> applyUserTabSwitch(tab));
    }

    private void applyUserTabSwitch(String tab) {
        currentUserTab = tab;
        topNavBar.setActiveTab(tab);
        userTabCards.show(userTabContainer, tab);
        switch (tab) {
            case TopNavBar.TAB_HOME -> homePanel.refreshData();
            case TopNavBar.TAB_MOVIES -> moviesPanel.refreshData();
            case TopNavBar.TAB_HALLS -> hallsPanel.refreshData();
            case TopNavBar.TAB_ACCOUNT -> accountPanel.refreshData();
            default -> {}
        }
    }

    public void openAdminPortal() {
        if (SessionManager.getInstance().isAdmin()) {
            showAdminInterface();
            return;
        }
        AdminLoginDialog dlg = new AdminLoginDialog(this);
        dlg.setVisible(true);
        if (dlg.isAuthenticated()) {
            showAdminInterface();
        }
    }

    public void showAdminInterface() {
        adminDashboard.refreshData();
        modeCards.show(modeContainer, MODE_ADMIN);
    }

    public AdminDashboardPanel getAdminDashboard() {
        return adminDashboard;
    }

    public void switchToUserInterface() {
        refreshAllUserPanels();
        modeCards.show(modeContainer, MODE_USER);
    }

    private void onCurtainOpened() {
        homePanel.refreshData();
        layeredPane.remove(curtainSplash);
        layeredPane.revalidate();
        layeredPane.repaint();
    }

    public void dismissCurtainImmediately() {
        curtainSplash.setVisible(false);
        layeredPane.remove(curtainSplash);
        layeredPane.revalidate();
        layeredPane.repaint();
    }

    private void refreshAllUserPanels() {
        homePanel.refreshData();
        moviesPanel.refreshData();
        hallsPanel.refreshData();
        accountPanel.refreshData();
    }
}