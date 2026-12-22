package com.leonidascineland.ui.user;

import com.leonidascineland.db.MovieDAO;
import com.leonidascineland.db.SavedMovieDAO;
import com.leonidascineland.model.AbstractUser;
import com.leonidascineland.model.Movie;
import com.leonidascineland.service.SessionManager;
import com.leonidascineland.theme.AppTheme;
import com.leonidascineland.ui.ThemedPanel;
import com.leonidascineland.ui.UIFactory;
import com.leonidascineland.util.ImageUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Home screen showcasing viral & highest-engagement movies in large, eye-catching cards
 * ranked live from SQLite interaction metrics (tickets, reviews, saves),
 * plus an interactive bottom-stage magnifying glass that ignites upward theatrical spotlights
 * and smoothly morphs into a live cinema search bar when clicked.
 */
public class HomePanel extends ThemedPanel {
    private static final Locale TR_LOCALE = Locale.forLanguageTag("tr");

    private final MovieDAO movieDAO = new MovieDAO();
    private final SavedMovieDAO savedMovieDAO = new SavedMovieDAO();
    private final JPanel scrollContent;
    private final JScrollPane scrollPane;
    private final Runnable onNavigateToMovies;

    private final SpotlightOverlay spotlightOverlay;
    private final MorphingSearchBar searchDock;

    private boolean searchExpanded = false;
    private float morphProgress = 0.0f;     // 0 = circular magnifier, 1 = expanded search bar
    private float spotlightLevel = 0.0f;    // 0 = spotlights off, 1 = full theatrical spotlights
    private float swayPhase = 0.0f;
    private String activeQuery = "";

    private final Timer animTimer;

    public HomePanel(Runnable onNavigateToMovies) {
        this.onNavigateToMovies = onNavigateToMovies;
        setLayout(null);

        scrollContent = new UIFactory.ScrollableVerticalPanel();
        scrollContent.setBorder(new EmptyBorder(6, 4, 92, 6));
        scrollPane = UIFactory.createDarkScrollPane(scrollContent);

        spotlightOverlay = new SpotlightOverlay();
        searchDock = new MorphingSearchBar();

        // Z-order in Swing Container (index 0 paints LAST / on top):
        // 0: searchDock (topmost interactive pill/bar)
        // 1: spotlightOverlay (non-blocking theatrical beams over bottom stage)
        // 2: scrollPane (main scrollable home content)
        add(searchDock);
        add(spotlightOverlay);
        add(scrollPane);

        animTimer = new Timer(16, e -> stepAnimation());
        animTimer.setCoalesce(true);

        refreshData();
    }

    private void stepAnimation() {
        float target = searchExpanded ? 1.0f : 0.0f;
        float speed = searchExpanded ? 0.095f : 0.11f;

        if (Math.abs(morphProgress - target) <= speed) {
            morphProgress = target;
        } else {
            morphProgress += (morphProgress < target ? speed : -speed);
        }

        // Spotlights rise slightly faster & linger gently during collapse
        float spotSpeed = searchExpanded ? 0.085f : 0.095f;
        if (Math.abs(spotlightLevel - target) <= spotSpeed) {
            spotlightLevel = target;
        } else {
            spotlightLevel += (spotlightLevel < target ? spotSpeed : -spotSpeed);
        }

        if (spotlightLevel > 0.01f) {
            swayPhase += 0.032f;
        }

        layoutSearchDock();
        searchDock.syncMorphState(easeOutCubic(morphProgress));
        spotlightOverlay.repaint();
        searchDock.repaint();

        if (!searchExpanded && morphProgress <= 0.001f && spotlightLevel <= 0.001f) {
            morphProgress = 0.0f;
            spotlightLevel = 0.0f;
            animTimer.stop();
        }
    }

    private static float easeOutCubic(float t) {
        float inv = 1.0f - Math.max(0.0f, Math.min(1.0f, t));
        return 1.0f - inv * inv * inv;
    }

    private void openSearch() {
        if (searchExpanded) return;
        searchExpanded = true;
        if (!animTimer.isRunning()) {
            animTimer.start();
        }
        SwingUtilities.invokeLater(searchDock::focusInput);
    }

    private void closeSearch() {
        if (!searchExpanded) return;
        searchExpanded = false;
        boolean hadQuery = !activeQuery.isEmpty();
        activeQuery = "";
        searchDock.clearInputSilently();
        if (hadQuery) {
            refreshData();
        }
        if (!animTimer.isRunning()) {
            animTimer.start();
        }
    }

    @Override
    public boolean isOptimizedDrawingEnabled() {
        return false;
    }

    @Override
    public void doLayout() {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        scrollPane.setBounds(0, 0, w, h);
        scrollPane.validate();
        spotlightOverlay.setBounds(0, 0, w, h);
        layoutSearchDock();
    }

    private void layoutSearchDock() {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        float eased = easeOutCubic(morphProgress);
        int collapsedSize = 54;
        int expandedW = Math.min(520, Math.max(300, w - 64));
        int barW = Math.round(collapsedSize + (expandedW - collapsedSize) * eased);
        int barH = collapsedSize;
        int x = (w - barW) / 2;
        int y = Math.max(8, h - barH - 14);
        searchDock.setBounds(x, y, barW, barH);
    }

    @Override
    public void refreshData() {
        scrollContent.removeAll();
        try {
            String trimmed = activeQuery == null ? "" : activeQuery.trim();
            if (!trimmed.isEmpty()) {
                renderSearchResults(trimmed);
            } else {
                renderDefaultShowcase();
            }
        } catch (SQLException ex) {
            scrollContent.add(UIFactory.createLabel("SQL Error: " + ex.getMessage(), Font.BOLD, 14, AppTheme.DANGER));
        }

        scrollContent.revalidate();
        scrollContent.repaint();
    }

    private void renderDefaultShowcase() throws SQLException {
        List<Movie> trending = movieDAO.findViralAndTopInteracted();
        if (trending.isEmpty()) return;

        // #1 Hero Viral Spotlight Card (Extra Large & Eye-Catching)
        scrollContent.add(buildHeroCard(trending.get(0)));
        scrollContent.add(Box.createVerticalStrut(20));

        // Section Title
        JPanel sectionHead = new JPanel(new BorderLayout());
        sectionHead.setOpaque(false);
        sectionHead.setAlignmentX(Component.LEFT_ALIGNMENT);
        sectionHead.setMaximumSize(new Dimension(Integer.MAX_VALUE, 54));

        JPanel titleStack = new JPanel(new GridLayout(2, 1, 0, 2));
        titleStack.setOpaque(false);
        titleStack.add(UIFactory.createHeaderLabel("🔥  " + t("home.viralTitle"), 19, theme().textPrimary));
        titleStack.add(UIFactory.createLabel(t("home.viralSubtitle"), Font.PLAIN, 13, theme().textSecondary));
        sectionHead.add(titleStack, BorderLayout.WEST);

        UIFactory.RoundedButton allMoviesBtn = new UIFactory.RoundedButton(t("nav.movies") + " →", UIFactory.RoundedButton.Style.SECONDARY);
        allMoviesBtn.addActionListener(e -> {
            if (onNavigateToMovies != null) onNavigateToMovies.run();
        });
        JPanel rightWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 8));
        rightWrap.setOpaque(false);
        rightWrap.add(allMoviesBtn);
        sectionHead.add(rightWrap, BorderLayout.EAST);

        scrollContent.add(sectionHead);
        scrollContent.add(Box.createVerticalStrut(12));

        // Large 2-column Viral & Most-Interacted Showcase Grid
        JPanel grid = new JPanel(new GridLayout(0, 2, 16, 16));
        grid.setOpaque(false);
        grid.setAlignmentX(Component.LEFT_ALIGNMENT);
        int count = Math.min(trending.size(), 5);
        for (int i = 1; i < count; i++) {
            grid.add(buildFeaturedCard(trending.get(i), i + 1));
        }
        scrollContent.add(grid);
    }

    private void renderSearchResults(String query) throws SQLException {
        String lowerQ = query.toLowerCase(TR_LOCALE);
        List<Movie> allMovies = movieDAO.findViralAndTopInteracted();
        List<Movie> matches = new ArrayList<>();
        for (Movie m : allMovies) {
            String title = m.getTitle() == null ? "" : m.getTitle().toLowerCase(TR_LOCALE);
            String genre = m.getGenre() == null ? "" : m.getGenre().toLowerCase(TR_LOCALE);
            String desc = m.getDescription() == null ? "" : m.getDescription().toLowerCase(TR_LOCALE);
            if (title.contains(lowerQ) || genre.contains(lowerQ) || desc.contains(lowerQ)) {
                matches.add(m);
            }
        }

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.setAlignmentX(Component.LEFT_ALIGNMENT);
        head.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        head.add(UIFactory.createHeaderLabel(
                "🔍  " + t("home.searchResultsTitle") + "  —  \"" + query + "\"  (" + matches.size() + ")",
                19, theme().goldAccent
        ), BorderLayout.WEST);
        scrollContent.add(head);
        scrollContent.add(Box.createVerticalStrut(12));

        if (matches.isEmpty()) {
            UIFactory.GlassCard empty = new UIFactory.GlassCard(new FlowLayout(FlowLayout.CENTER, 12, 38), 18);
            empty.setAlignmentX(Component.LEFT_ALIGNMENT);
            empty.setMaximumSize(new Dimension(Integer.MAX_VALUE, 114));
            empty.add(UIFactory.createLabel(t("home.searchNoResults"), Font.ITALIC, 15, theme().textSecondary));
            scrollContent.add(empty);
            return;
        }

        JPanel grid = new JPanel(new GridLayout(0, 2, 16, 16));
        grid.setOpaque(false);
        grid.setAlignmentX(Component.LEFT_ALIGNMENT);
        for (int i = 0; i < matches.size(); i++) {
            grid.add(buildFeaturedCard(matches.get(i), i + 1));
        }
        scrollContent.add(grid);
    }

    private JPanel buildHeroCard(Movie m) {
        UIFactory.GlassCard hero = new UIFactory.GlassCard(new BorderLayout(24, 0), 22);
        hero.setBorder(new EmptyBorder(18, 22, 18, 22));
        hero.setAlignmentX(Component.LEFT_ALIGNMENT);
        hero.setMaximumSize(new Dimension(Integer.MAX_VALUE, 320));

        // Large Hero Poster
        JLabel poster = new JLabel(ImageUtil.getRoundedIcon(m.getPosterPath(), 182, 264, 16));
        hero.add(poster, BorderLayout.WEST);

        // Hero Information & Actions
        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));

        JPanel topBadges = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        topBadges.setOpaque(false);
        topBadges.setAlignmentX(Component.LEFT_ALIGNMENT);
        topBadges.add(new UIFactory.BadgeLabel("★ " + t("home.heroBadge"), theme().goldAccent, new Color(24, 14, 4)));
        topBadges.add(new UIFactory.BadgeLabel("★ " + m.getDisplayRating() + " / 10", theme().primaryAccent, Color.WHITE));
        topBadges.add(new UIFactory.BadgeLabel(
                m.isNowShowing() ? t("movies.nowShowing") : t("movies.comingSoon"),
                m.isNowShowing() ? AppTheme.SUCCESS : new Color(96, 82, 168),
                m.isNowShowing() ? new Color(10, 28, 16) : Color.WHITE
        ));

        JLabel title = UIFactory.createTitleLabel(m.getTitle(), 29, theme().textPrimary);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel meta = UIFactory.createLabel(
                m.getGenre() + "   •   " + m.getDurationMinutes() + " " + t("home.minutes") + "   •   " + m.getReleaseDate(),
                Font.BOLD, 13, theme().goldAccent);
        meta.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextArea desc = UIFactory.createWrappingText(m.getDescription(), 13, new Color(224, 228, 244));
        desc.setMaximumSize(new Dimension(Integer.MAX_VALUE, 76));

        JLabel stats = UIFactory.createLabel(
                String.format("🎟 %d %s    •    💬 %d %s    •    ♥ %d %s",
                        m.getTicketCount(), t("home.tickets"),
                        m.getReviewCount(), t("home.reviews"),
                        m.getSavedCount(), t("home.saves")),
                Font.BOLD, 12, theme().textSecondary);
        stats.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actions.setOpaque(false);
        actions.setAlignmentX(Component.LEFT_ALIGNMENT);

        UIFactory.RoundedButton buyBtn = new UIFactory.RoundedButton("🎟  " + t("home.buyTicket"), UIFactory.RoundedButton.Style.GOLD);
        buyBtn.setFont(UIFactory.headerFont(Font.BOLD, 13));
        buyBtn.addActionListener(e -> openMovieDetail(m));

        UIFactory.RoundedButton detailBtn = new UIFactory.RoundedButton("💬  " + t("home.details"), UIFactory.RoundedButton.Style.PRIMARY);
        detailBtn.addActionListener(e -> openMovieDetail(m));

        UIFactory.RoundedButton saveBtn = createSaveButton(m);

        actions.add(buyBtn);
        actions.add(detailBtn);
        actions.add(saveBtn);

        info.add(topBadges);
        info.add(Box.createVerticalStrut(10));
        info.add(title);
        info.add(Box.createVerticalStrut(4));
        info.add(meta);
        info.add(Box.createVerticalStrut(12));
        info.add(desc);
        info.add(Box.createVerticalStrut(12));
        info.add(stats);
        info.add(Box.createVerticalStrut(14));
        info.add(actions);

        hero.add(info, BorderLayout.CENTER);
        return hero;
    }

    private JPanel buildFeaturedCard(Movie m, int rank) {
        UIFactory.GlassCard card = new UIFactory.GlassCard(new BorderLayout(14, 0), 18);
        card.setHoverable(true);
        card.setBorder(new EmptyBorder(14, 14, 14, 14));
        card.setPreferredSize(new Dimension(380, 228));

        JLabel poster = new JLabel(ImageUtil.getRoundedIcon(m.getPosterPath(), 122, 182, 14));
        card.add(poster, BorderLayout.WEST);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        JPanel badges = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        badges.setOpaque(false);
        badges.setAlignmentX(Component.LEFT_ALIGNMENT);
        badges.add(new UIFactory.BadgeLabel("#" + rank + " TREND", theme().goldAccent, new Color(22, 14, 4)));
        badges.add(new UIFactory.BadgeLabel("★ " + m.getDisplayRating(), theme().primaryAccent, Color.WHITE));

        JLabel title = UIFactory.createTitleLabel(m.getTitle(), 18, theme().textPrimary);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel genre = UIFactory.createLabel(m.getGenre() + " • " + m.getDurationMinutes() + " " + t("home.minutes"),
                Font.PLAIN, 12, theme().textSecondary);
        genre.setAlignmentX(Component.LEFT_ALIGNMENT);

        String shortDesc = m.getDescription().length() > 110 ? m.getDescription().substring(0, 107) + "..." : m.getDescription();
        JTextArea desc = UIFactory.createWrappingText(shortDesc, 12, new Color(216, 220, 238));
        desc.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));

        JLabel engagement = UIFactory.createLabel(
                String.format("🎟 %d  •  💬 %d  •  ♥ %d", m.getTicketCount(), m.getReviewCount(), m.getSavedCount()),
                Font.BOLD, 12, theme().goldAccent);
        engagement.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        btns.setOpaque(false);
        btns.setAlignmentX(Component.LEFT_ALIGNMENT);
        UIFactory.RoundedButton openBtn = new UIFactory.RoundedButton(
                m.isNowShowing() ? t("home.buyTicket") : t("home.details"),
                UIFactory.RoundedButton.Style.GOLD, 14);
        openBtn.setFont(UIFactory.headerFont(Font.BOLD, 11));
        openBtn.addActionListener(e -> openMovieDetail(m));
        btns.add(openBtn);
        btns.add(createSaveButton(m));

        body.add(badges);
        body.add(Box.createVerticalStrut(6));
        body.add(title);
        body.add(Box.createVerticalStrut(2));
        body.add(genre);
        body.add(Box.createVerticalStrut(6));
        body.add(desc);
        body.add(Box.createVerticalGlue());
        body.add(engagement);
        body.add(Box.createVerticalStrut(6));
        body.add(btns);

        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private UIFactory.RoundedButton createSaveButton(Movie m) {
        boolean saved = false;
        AbstractUser u = SessionManager.getInstance().getCurrentUser();
        if (u != null) {
            try { saved = savedMovieDAO.isSaved(u.getId(), m.getId()); } catch (SQLException ignored) {}
        }
        UIFactory.RoundedButton btn = new UIFactory.RoundedButton(
                saved ? "♥ " + t("home.saved") : "♡ " + t("home.save"),
                saved ? UIFactory.RoundedButton.Style.PRIMARY : UIFactory.RoundedButton.Style.SECONDARY, 14
        );
        btn.setFont(UIFactory.font(Font.BOLD, 12));
        btn.addActionListener(e -> {
            AbstractUser cur = SessionManager.getInstance().getCurrentUser();
            if (cur == null) {
                JOptionPane.showMessageDialog(this, t("detail.loginToSave"), t("app.title"), JOptionPane.WARNING_MESSAGE);
                return;
            }
            try {
                savedMovieDAO.toggleSave(cur.getId(), m.getId());
                refreshData();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "SQL Error: " + ex.getMessage());
            }
        });
        return btn;
    }

    private void openMovieDetail(Movie m) {
        Window win = SwingUtilities.getWindowAncestor(this);
        MovieDetailDialog dlg = new MovieDetailDialog(win, m, this::refreshData);
        dlg.setVisible(true);
    }

    @Override
    protected void applyTheme(AppTheme theme) {
        searchDock.refreshStyle();
        refreshData();
    }

    @Override
    protected void applyLanguage() {
        searchDock.refreshTexts();
        refreshData();
    }

    /**
     * Non-mouse-blocking theatrical spotlight beam overlay shining upward from the bottom edge
     * whenever the user clicks the bottom magnifying glass.
     */
    private class SpotlightOverlay extends JComponent {
        SpotlightOverlay() {
            setOpaque(false);
        }

        @Override
        public boolean contains(int x, int y) {
            // Never intercept mouse clicks or scroll wheel events!
            return false;
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (spotlightLevel <= 0.01f) return;

            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            float intensity = easeOutCubic(spotlightLevel);
            AppTheme th = theme();
            Color gold = th.goldAccent;

            // 1. Seamless radial floor glow rising from bottom center (reaches 0 alpha cleanly with zero clip arc)
            float floorR = Math.max(260f, Math.min(w * 0.52f, h * 0.46f));
            RadialGradientPaint floorWash = new RadialGradientPaint(
                    w * 0.5f, h + 24f, floorR,
                    new float[]{0.0f, 0.45f, 1.0f},
                    new Color[]{
                            new Color(gold.getRed(), gold.getGreen(), gold.getBlue(), (int) (112 * intensity)),
                            new Color(gold.getRed(), gold.getGreen(), gold.getBlue(), (int) (36 * intensity)),
                            new Color(gold.getRed(), gold.getGreen(), gold.getBlue(), 0)
                    }
            );
            g2.setPaint(floorWash);
            g2.fillRect(0, 0, w, h);

            // 2. Five layered volumetric upward premiere spotlight cones fanning from bottom floor lamps
            float sway1 = (float) Math.sin(swayPhase) * 28f;
            float sway2 = (float) Math.cos(swayPhase * 0.85f) * 24f;

            // Left outer spotlight sweeping diagonally up-right
            paintVolumetricBeam(g2, w * 0.14f, h + 8f, 20f, w * 0.45f + sway1, h * 0.05f, w * 0.16f,
                    gold, 0.30f * intensity);
            // Left inner spotlight sweeping upward
            paintVolumetricBeam(g2, w * 0.34f, h + 8f, 18f, w * 0.55f + sway2, h * 0.09f, w * 0.13f,
                    new Color(255, 232, 165), 0.24f * intensity);
            // Center hero beam rising right behind the search bar
            paintVolumetricBeam(g2, w * 0.50f, h + 6f, 32f, w * 0.50f, h * 0.10f, w * 0.21f,
                    new Color(255, 226, 138), 0.32f * intensity);
            // Right inner spotlight sweeping upward
            paintVolumetricBeam(g2, w * 0.66f, h + 8f, 18f, w * 0.45f - sway2, h * 0.09f, w * 0.13f,
                    new Color(255, 232, 165), 0.24f * intensity);
            // Right outer spotlight sweeping diagonally up-left
            paintVolumetricBeam(g2, w * 0.86f, h + 8f, 20f, w * 0.55f - sway1, h * 0.05f, w * 0.16f,
                    gold, 0.30f * intensity);

            // 3. Bright floor spotlight lamp halos along the bottom edge
            float[] lampXs = { w * 0.14f, w * 0.34f, w * 0.50f, w * 0.66f, w * 0.86f };
            for (int i = 0; i < lampXs.length; i++) {
                float r = (i == 2) ? 98f : 58f;
                float lx = lampXs[i];
                float ly = h - 2f;
                RadialGradientPaint lamp = new RadialGradientPaint(
                        lx, ly, r,
                        new float[]{0.0f, 0.42f, 1.0f},
                        new Color[]{
                                new Color(255, 248, 215, (int) ((i == 2 ? 165 : 140) * intensity)),
                                new Color(gold.getRed(), gold.getGreen(), gold.getBlue(), (int) (72 * intensity)),
                                new Color(gold.getRed(), gold.getGreen(), gold.getBlue(), 0)
                        }
                );
                g2.setPaint(lamp);
                g2.fill(new Ellipse2D.Float(lx - r, ly - r, r * 2f, r * 2f));
            }

            g2.dispose();
        }

        private void paintVolumetricBeam(Graphics2D g2, float baseX, float baseY, float baseHalfW,
                                         float topX, float topY, float topHalfW, Color tint, float peakAlpha) {
            // Soft outer atmospheric halo cone
            paintBeamLayer(g2, baseX, baseY, baseHalfW * 1.45f, topX, topY, topHalfW * 1.38f, tint, peakAlpha * 0.36f);
            // Main golden beam cone
            paintBeamLayer(g2, baseX, baseY, baseHalfW, topX, topY, topHalfW, tint, peakAlpha * 0.68f);
            // Bright narrow core shaft
            paintBeamLayer(g2, baseX, baseY, baseHalfW * 0.45f, topX, topY, topHalfW * 0.42f,
                    new Color(255, 246, 214), peakAlpha * 0.45f);
        }

        private void paintBeamLayer(Graphics2D g2, float baseX, float baseY, float baseHalfW,
                                    float topX, float topY, float topHalfW, Color tint, float peakAlpha) {
            Path2D.Float cone = new Path2D.Float();
            cone.moveTo(baseX - baseHalfW, baseY);
            cone.lineTo(topX - topHalfW, topY);
            cone.lineTo(topX + topHalfW, topY);
            cone.lineTo(baseX + baseHalfW, baseY);
            cone.closePath();

            int a0 = Math.min(255, Math.max(0, (int) (255 * peakAlpha)));
            int a1 = Math.min(255, Math.max(0, (int) (255 * peakAlpha * 0.38f)));

            LinearGradientPaint beamPaint = new LinearGradientPaint(
                    baseX, baseY, topX, topY,
                    new float[]{0.0f, 0.50f, 1.0f},
                    new Color[]{
                            new Color(tint.getRed(), tint.getGreen(), tint.getBlue(), a0),
                            new Color(tint.getRed(), tint.getGreen(), tint.getBlue(), a1),
                            new Color(tint.getRed(), tint.getGreen(), tint.getBlue(), 0)
                    }
            );
            g2.setPaint(beamPaint);
            g2.fill(cone);
        }
    }

    /**
     * Bottom-center circular magnifying glass button that smoothly morphs horizontally
     * into an illuminated search bar with live query input and ESC/close collapse.
     */
    private class MorphingSearchBar extends JPanel {
        private final UIFactory.PlaceholderTextField inputField;
        private final JButton closeBtn;
        private boolean hovered = false;
        private boolean updatingInput = false;

        MorphingSearchBar() {
            setOpaque(false);
            setLayout(null);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            inputField = new UIFactory.PlaceholderTextField(20, t("home.searchPlaceholder"));
            inputField.setOpaque(false);
            inputField.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
            inputField.setFont(UIFactory.bodyFont(Font.PLAIN, 14));
            inputField.setForeground(Color.WHITE);
            inputField.setCaretColor(theme().goldAccent);
            inputField.setVisible(false);

            inputField.getDocument().addDocumentListener(new DocumentListener() {
                @Override public void insertUpdate(DocumentEvent e) { onQueryEdited(); }
                @Override public void removeUpdate(DocumentEvent e) { onQueryEdited(); }
                @Override public void changedUpdate(DocumentEvent e) { onQueryEdited(); }
            });
            inputField.addKeyListener(new KeyAdapter() {
                @Override
                public void keyPressed(KeyEvent e) {
                    if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                        closeSearch();
                    }
                }
            });

            closeBtn = new JButton() {
                private boolean btnHover = false;
                {
                    setOpaque(false);
                    setContentAreaFilled(false);
                    setBorderPainted(false);
                    setFocusPainted(false);
                    setMargin(new Insets(0, 0, 0, 0));
                    setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                    setToolTipText(t("home.searchCloseTooltip"));
                    addMouseListener(new MouseAdapter() {
                        @Override public void mouseEntered(MouseEvent e) { btnHover = true; repaint(); }
                        @Override public void mouseExited(MouseEvent e)  { btnHover = false; repaint(); }
                    });
                }

                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    int bw = getWidth();
                    int bh = getHeight();
                    if (btnHover) {
                        g2.setColor(new Color(255, 255, 255, 36));
                        g2.fillOval(2, 2, bw - 4, bh - 4);
                    }
                    g2.setColor(btnHover ? theme().goldAccent : new Color(224, 222, 232));
                    g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    float pad = 9.5f;
                    g2.draw(new Line2D.Float(pad, pad, bw - pad, bh - pad));
                    g2.draw(new Line2D.Float(bw - pad, pad, pad, bh - pad));
                    g2.dispose();
                }
            };
            closeBtn.setVisible(false);
            closeBtn.addActionListener(e -> closeSearch());

            add(inputField);
            add(closeBtn);

            setToolTipText(t("home.searchTooltip"));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                @Override public void mouseExited(MouseEvent e)  { hovered = false; repaint(); }
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (!searchExpanded) {
                        openSearch();
                    } else {
                        focusInput();
                    }
                }
            });
        }

        private void onQueryEdited() {
            if (updatingInput) return;
            activeQuery = inputField.getText();
            refreshData();
        }

        void clearInputSilently() {
            updatingInput = true;
            inputField.setText("");
            updatingInput = false;
        }

        void focusInput() {
            if (inputField.isVisible()) {
                inputField.requestFocusInWindow();
            }
        }

        void refreshTexts() {
            setToolTipText(t("home.searchTooltip"));
            inputField.setPlaceholder(t("home.searchPlaceholder"));
            closeBtn.setToolTipText(t("home.searchCloseTooltip"));
        }

        void refreshStyle() {
            inputField.setCaretColor(theme().goldAccent);
            repaint();
        }

        void syncMorphState(float eased) {
            boolean showControls = eased > 0.55f;
            if (inputField.isVisible() != showControls) {
                inputField.setVisible(showControls);
                closeBtn.setVisible(showControls);
                if (showControls && searchExpanded) {
                    SwingUtilities.invokeLater(inputField::requestFocusInWindow);
                }
            }
            setCursor(Cursor.getPredefinedCursor(searchExpanded ? Cursor.TEXT_CURSOR : Cursor.HAND_CURSOR));
            doLayout();
        }

        @Override
        public void doLayout() {
            int w = getWidth();
            int h = getHeight();
            if (w > 110) {
                int closeSize = 30;
                int closeX = w - closeSize - 12;
                int closeY = (h - closeSize) / 2;
                closeBtn.setBounds(closeX, closeY, closeSize, closeSize);
                inputField.setBounds(50, 10, Math.max(20, closeX - 56), h - 20);
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            AppTheme th = theme();
            int w = getWidth();
            int h = getHeight();
            float eased = easeOutCubic(morphProgress);

            // Outer soft golden spotlight halo around the dock
            Color haloColor = new Color(
                    th.goldAccent.getRed(), th.goldAccent.getGreen(), th.goldAccent.getBlue(),
                    (int) (hovered ? 78 : (42 + 48 * eased))
            );
            g2.setColor(haloColor);
            g2.setStroke(new BasicStroke(3.2f));
            g2.draw(new RoundRectangle2D.Float(2, 2, w - 4, h - 4, h - 4, h - 4));

            // Deep glossy cinema pill background
            Color fillTop = new Color(
                    Math.min(255, th.inputBg.getRed() + (hovered ? 16 : 6)),
                    Math.min(255, th.inputBg.getGreen() + (hovered ? 16 : 6)),
                    Math.min(255, th.inputBg.getBlue() + (hovered ? 22 : 10)),
                    236
            );
            Color fillBot = new Color(
                    Math.max(0, th.bgTop.getRed() - 2),
                    Math.max(0, th.bgTop.getGreen() - 2),
                    Math.max(0, th.bgTop.getBlue() + 2),
                    244
            );
            Shape pill = new RoundRectangle2D.Float(3, 3, w - 6, h - 6, h - 6, h - 6);
            g2.setPaint(new GradientPaint(0, 3, fillTop, 0, h - 3, fillBot));
            g2.fill(pill);

            // Crisp golden rim
            g2.setColor(hovered || eased > 0.05f ? th.goldAccent : new Color(th.goldAccent.getRed(), th.goldAccent.getGreen(), th.goldAccent.getBlue(), 195));
            g2.setStroke(new BasicStroke(1.8f));
            g2.draw(pill);

            // Custom vector Magnifying Glass icon:
            // Centered when collapsed (x = w/2), smoothly anchored at left (x = 27) when expanded
            float collapsedCx = w / 2.0f;
            float expandedCx = 27.0f;
            float iconCx = collapsedCx + (expandedCx - collapsedCx) * eased;
            float iconCy = h / 2.0f;

            float lensR = 7.8f - 0.8f * eased;
            float lensCx = iconCx - 2.0f;
            float lensCy = iconCy - 2.0f;

            g2.setColor(hovered || eased > 0.1f ? th.goldAccent : Color.WHITE);
            g2.setStroke(new BasicStroke(2.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new Ellipse2D.Float(lensCx - lensR, lensCy - lensR, lensR * 2f, lensR * 2f));

            float handleStartX = lensCx + lensR * 0.707f;
            float handleStartY = lensCy + lensR * 0.707f;
            float handleEndX = handleStartX + 5.8f;
            float handleEndY = handleStartY + 5.8f;
            g2.draw(new Line2D.Float(handleStartX, handleStartY, handleEndX, handleEndY));

            g2.dispose();
        }
    }
}