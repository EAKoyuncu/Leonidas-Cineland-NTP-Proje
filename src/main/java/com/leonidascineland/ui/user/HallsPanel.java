package com.leonidascineland.ui.user;

import com.leonidascineland.db.*;
import com.leonidascineland.model.*;
import com.leonidascineland.service.SessionManager;
import com.leonidascineland.theme.AppTheme;
import com.leonidascineland.ui.ThemedPanel;
import com.leonidascineland.ui.UIFactory;
import com.leonidascineland.util.ImageUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.sql.SQLException;
import java.util.*;
import java.util.List;

/**
 * Cinemas & Halls showcase screen ("Salonlar") displaying:
 * - City filter bar across all 5 fixed Turkish cities
 * - Compact collapsible cinema complex cards (collapsed by default to avoid clutter)
 * - Clicking any cinema smoothly expands/collapses its auditoriums/halls grid
 * - Each hall card showcases its tailored interior photograph (click to enlarge),
 *   hall type, seat grid, currently playing movies, and hall reviews.
 */
public class HallsPanel extends ThemedPanel implements SessionManager.SessionListener {
    private final CinemaDAO cinemaDAO = new CinemaDAO();
    private final HallDAO hallDAO = new HallDAO();
    private final ShowtimeDAO showtimeDAO = new ShowtimeDAO();
    private final HallPhotoDAO hallPhotoDAO = new HallPhotoDAO();
    private final HallReviewDAO hallReviewDAO = new HallReviewDAO();
    private final TicketDAO ticketDAO = new TicketDAO();

    private String selectedCity = "ALL";
    private final Set<Integer> expandedCinemaIds = new HashSet<>();
    private final JLabel headerTitle;
    private final JLabel headerSub;
    private final JPanel cityChipBar;
    private final JPanel contentList;

    public HallsPanel() {
        setLayout(new BorderLayout(0, 12));
        setBorder(new EmptyBorder(4, 4, 12, 4));

        // Top Filter Bar Card
        UIFactory.GlassCard topBar = new UIFactory.GlassCard(new BorderLayout(0, 10), 18);
        topBar.setBorder(new EmptyBorder(14, 18, 14, 18));

        JPanel headStack = new JPanel(new GridLayout(2, 1, 0, 3));
        headStack.setOpaque(false);
        headerTitle = UIFactory.createTitleLabel("", 22, theme().textPrimary);
        headerSub = UIFactory.createLabel("", Font.PLAIN, 13, theme().textSecondary);
        headStack.add(headerTitle);
        headStack.add(headerSub);
        topBar.add(headStack, BorderLayout.NORTH);

        cityChipBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        cityChipBar.setOpaque(false);
        topBar.add(cityChipBar, BorderLayout.SOUTH);

        add(topBar, BorderLayout.NORTH);

        contentList = new UIFactory.ScrollableVerticalPanel();
        contentList.setBorder(new EmptyBorder(0, 0, 16, 6));
        add(UIFactory.createDarkScrollPane(contentList), BorderLayout.CENTER);

        SessionManager.getInstance().addListener(this);
        applyLanguage();
        refreshData();
    }

    @Override
    public void onSessionChanged(AbstractUser currentUser) {
        refreshData();
    }

    @Override
    public void refreshData() {
        rebuildCityChips();
        rebuildCinemasList();
    }

    private void rebuildCityChips() {
        cityChipBar.removeAll();
        UIFactory.RoundedButton allBtn = new UIFactory.RoundedButton(
                t("movies.allCities"),
                "ALL".equals(selectedCity) ? UIFactory.RoundedButton.Style.GOLD : UIFactory.RoundedButton.Style.SECONDARY,
                16
        );
        allBtn.addActionListener(e -> {
            selectedCity = "ALL";
            refreshData();
        });
        cityChipBar.add(allBtn);

        try {
            for (String city : cinemaDAO.findAllCities()) {
                boolean active = city.equals(selectedCity);
                UIFactory.RoundedButton btn = new UIFactory.RoundedButton(
                        city,
                        active ? UIFactory.RoundedButton.Style.GOLD : UIFactory.RoundedButton.Style.SECONDARY,
                        16
                );
                btn.addActionListener(e -> {
                    selectedCity = city;
                    refreshData();
                });
                cityChipBar.add(btn);
            }
        } catch (SQLException ignored) {}

        cityChipBar.revalidate();
        cityChipBar.repaint();
    }

    private void rebuildCinemasList() {
        contentList.removeAll();
        AbstractUser curUser = SessionManager.getInstance().getCurrentUser();
        Set<Integer> visitedHallIds = Collections.emptySet();
        if (curUser != null) {
            try {
                visitedHallIds = ticketDAO.findVisitedHallIds(curUser.getId());
            } catch (SQLException ignored) {}
        }

        try {
            List<Cinema> cinemas = "ALL".equals(selectedCity)
                    ? cinemaDAO.findAll()
                    : cinemaDAO.findByCity(selectedCity);

            if (cinemas.isEmpty()) {
                UIFactory.GlassCard empty = new UIFactory.GlassCard(new FlowLayout(FlowLayout.CENTER, 12, 34), 16);
                empty.setAlignmentX(Component.LEFT_ALIGNMENT);
                empty.setMaximumSize(new Dimension(Integer.MAX_VALUE, 108));
                empty.add(UIFactory.createLabel(t("halls.noCinemas"), Font.ITALIC, 15, theme().textSecondary));
                contentList.add(empty);
            } else {
                for (Cinema cinema : cinemas) {
                    List<Hall> halls = hallDAO.findByCinemaId(cinema.getId());
                    contentList.add(buildCinemaSectionCard(cinema, halls, visitedHallIds));
                    contentList.add(Box.createVerticalStrut(12));
                }
            }
        } catch (SQLException ex) {
            contentList.add(UIFactory.createLabel("SQL Error: " + ex.getMessage(), Font.BOLD, 14, AppTheme.DANGER));
        }

        contentList.revalidate();
        contentList.repaint();
    }

    private JPanel buildCinemaSectionCard(Cinema cinema, List<Hall> halls, Set<Integer> visitedHallIds) {
        boolean initiallyExpanded = expandedCinemaIds.contains(cinema.getId());

        UIFactory.GlassCard section = new UIFactory.GlassCard(new BorderLayout(0, 0), 20) {
            @Override
            public Dimension getMaximumSize() {
                Dimension pref = getPreferredSize();
                return new Dimension(Integer.MAX_VALUE, pref.height);
            }
        };
        section.setBorder(new EmptyBorder(14, 20, 14, 20));
        section.setAlignmentX(Component.LEFT_ALIGNMENT);

        int totalSeats = 0;
        for (Hall h : halls) totalSeats += h.getCapacity();

        // Clickable Cinema Header Row
        JPanel header = new JPanel(new BorderLayout(12, 4)) {
            private boolean hovered = false;

            {
                setOpaque(false);
                setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                setBorder(new EmptyBorder(2, 2, 2, 2));
                addMouseListener(new MouseAdapter() {
                    @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                    @Override public void mouseExited(MouseEvent e)  { hovered = false; repaint(); }
                });
            }

            @Override
            protected void paintComponent(Graphics g) {
                if (hovered) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(new Color(255, 255, 255, 16));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));

        JPanel titleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        titleRow.setOpaque(false);
        titleRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        titleRow.add(new UIFactory.BadgeLabel(cinema.getCity().toUpperCase(Locale.forLanguageTag("tr")), theme().primaryAccent, Color.WHITE));
        titleRow.add(UIFactory.createTitleLabel(cinema.getName(), 19, theme().textPrimary));

        JLabel addrLbl = UIFactory.createLabel("📍  " + cinema.getAddress(), Font.PLAIN, 12, theme().textSecondary);
        addrLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        addrLbl.setBorder(new EmptyBorder(4, 4, 0, 0));

        left.add(titleRow);
        left.add(addrLbl);
        header.add(left, BorderLayout.CENTER);

        JPanel statsWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        statsWrap.setOpaque(false);
        statsWrap.add(new UIFactory.BadgeLabel("🎭 " + halls.size() + " " + t("halls.hallCount"), theme().goldAccent, new Color(24, 14, 4)));
        statsWrap.add(new UIFactory.BadgeLabel("💺 " + totalSeats + " " + t("halls.seats"), new Color(255, 255, 255, 28), theme().textPrimary));

        UIFactory.BadgeLabel toggleBadge = new UIFactory.BadgeLabel(
                initiallyExpanded ? t("halls.hideHalls") : t("halls.showHalls"),
                initiallyExpanded ? theme().primaryAccent : new Color(255, 255, 255, 36),
                Color.WHITE
        );
        statsWrap.add(toggleBadge);
        header.add(statsWrap, BorderLayout.EAST);

        section.add(header, BorderLayout.NORTH);

        // Collapsible Halls Wrapper (lazily populated when user clicks this cinema)
        JPanel hallsWrapper = new JPanel(new BorderLayout());
        hallsWrapper.setOpaque(false);
        hallsWrapper.setBorder(new EmptyBorder(14, 0, 4, 0));
        hallsWrapper.setVisible(initiallyExpanded);

        final boolean[] populated = { false };
        Runnable ensureHallsBuilt = () -> {
            if (populated[0]) return;
            populated[0] = true;
            JPanel hallsGrid = new JPanel(new GridLayout(0, 2, 14, 14));
            hallsGrid.setOpaque(false);
            for (Hall hall : halls) {
                hallsGrid.add(buildHallCard(cinema, hall, visitedHallIds.contains(hall.getId())));
            }
            hallsWrapper.add(hallsGrid, BorderLayout.CENTER);
        };

        if (initiallyExpanded) {
            ensureHallsBuilt.run();
        }
        section.add(hallsWrapper, BorderLayout.CENTER);

        // Toggle expand/collapse on click anywhere in header or its children
        MouseAdapter toggleClick = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                boolean nowExpanded;
                if (expandedCinemaIds.contains(cinema.getId())) {
                    expandedCinemaIds.remove(cinema.getId());
                    nowExpanded = false;
                } else {
                    expandedCinemaIds.add(cinema.getId());
                    ensureHallsBuilt.run();
                    nowExpanded = true;
                }
                hallsWrapper.setVisible(nowExpanded);
                toggleBadge.setText(nowExpanded ? t("halls.hideHalls") : t("halls.showHalls"));
                toggleBadge.setBadgeColors(
                        nowExpanded ? theme().primaryAccent : new Color(255, 255, 255, 36),
                        Color.WHITE
                );
                section.revalidate();
                contentList.revalidate();
                contentList.repaint();
            }
        };
        attachClickRecursively(header, toggleClick);

        return section;
    }

    private void attachClickRecursively(Component comp, MouseAdapter listener) {
        comp.addMouseListener(listener);
        if (comp instanceof Container container) {
            for (Component child : container.getComponents()) {
                attachClickRecursively(child, listener);
            }
        }
    }

    private JPanel buildHallCard(Cinema cinema, Hall hall, boolean visited) {
        UIFactory.GlassCard card = new UIFactory.GlassCard(new BorderLayout(0, 10), 16);
        card.setHoverable(true);
        card.setBorder(new EmptyBorder(14, 16, 14, 16));

        List<HallPhoto> photos = Collections.emptyList();
        List<Showtime> showtimes = Collections.emptyList();
        List<HallReview> reviews = Collections.emptyList();
        double avgRating = 0.0;
        try {
            photos = hallPhotoDAO.findByHallId(hall.getId());
            showtimes = showtimeDAO.findByHallId(hall.getId());
            reviews = hallReviewDAO.findByHallId(hall.getId());
            avgRating = hallReviewDAO.getAverageRatingForHall(hall.getId());
        } catch (SQLException ignored) {}

        // Top badges & title
        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));

        JPanel badgeRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        badgeRow.setOpaque(false);
        badgeRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        Color typeBg = switch (hall.getHallType().toUpperCase(Locale.ROOT)) {
            case "IMAX" -> theme().goldAccent;
            case "VIP" -> new Color(148, 72, 168);
            case "3D" -> theme().primaryAccent;
            default -> new Color(255, 255, 255, 34);
        };
        Color typeFg = "IMAX".equalsIgnoreCase(hall.getHallType()) ? new Color(24, 14, 4) : Color.WHITE;
        badgeRow.add(new UIFactory.BadgeLabel(hall.getHallType(), typeBg, typeFg));
        badgeRow.add(new UIFactory.BadgeLabel(
                hall.getRowsCount() + "×" + hall.getColsCount() + " • " + hall.getCapacity() + " " + t("halls.seats"),
                new Color(255, 255, 255, 22), theme().textPrimary
        ));
        if (avgRating > 0) {
            badgeRow.add(new UIFactory.BadgeLabel(String.format("★ %.1f", avgRating), theme().goldAccent, new Color(24, 14, 4)));
        }
        if (visited) {
            badgeRow.add(new UIFactory.BadgeLabel("✓ " + t("halls.visitedBadge"), AppTheme.SUCCESS, new Color(10, 26, 16)));
        }

        JLabel hallName = UIFactory.createTitleLabel(hall.getName(), 17, theme().textPrimary);
        hallName.setAlignmentX(Component.LEFT_ALIGNMENT);

        top.add(badgeRow);
        top.add(Box.createVerticalStrut(6));
        top.add(hallName);
        card.add(top, BorderLayout.NORTH);

        // Middle: Responsive interior photo banner (click to enlarge) + Movies currently playing
        JPanel mid = new JPanel();
        mid.setOpaque(false);
        mid.setLayout(new BoxLayout(mid, BoxLayout.Y_AXIS));

        if (!photos.isEmpty()) {
            HallPhoto primary = photos.get(0);
            HallPhotoBanner banner = new HallPhotoBanner(primary.getPhotoPath(), primary.getCaption(), photos.size());
            banner.setAlignmentX(Component.LEFT_ALIGNMENT);
            banner.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    UIFactory.showPhotoLightbox(
                            SwingUtilities.getWindowAncestor(HallsPanel.this),
                            primary.getPhotoPath(),
                            cinema.getName() + " — " + hall.getName(),
                            primary.getCaption()
                    );
                }
            });
            mid.add(banner);
            mid.add(Box.createVerticalStrut(10));
        }

        // Distinct movie titles playing in this hall
        LinkedHashMap<String, List<String>> movieTimes = new LinkedHashMap<>();
        for (Showtime st : showtimes) {
            movieTimes.computeIfAbsent(st.getMovieTitle(), k -> new ArrayList<>()).add(st.getShowTime());
        }

        if (movieTimes.isEmpty()) {
            JLabel noneLbl = UIFactory.createLabel("🎬  " + t("halls.noMoviesInHall"), Font.ITALIC, 12, theme().textSecondary);
            noneLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
            mid.add(noneLbl);
        } else {
            JLabel playingHead = UIFactory.createLabel("🎬  " + t("halls.playingNow"), Font.BOLD, 12, theme().goldAccent);
            playingHead.setAlignmentX(Component.LEFT_ALIGNMENT);
            mid.add(playingHead);
            mid.add(Box.createVerticalStrut(4));
            int shown = 0;
            for (Map.Entry<String, List<String>> entry : movieTimes.entrySet()) {
                if (shown >= 3) {
                    JLabel more = UIFactory.createLabel("+" + (movieTimes.size() - shown) + " ...", Font.BOLD, 11, theme().textSecondary);
                    more.setAlignmentX(Component.LEFT_ALIGNMENT);
                    mid.add(more);
                    break;
                }
                String timesStr = String.join(", ", entry.getValue().subList(0, Math.min(3, entry.getValue().size())));
                JLabel mv = UIFactory.createLabel("• " + entry.getKey() + "  (" + timesStr + ")", Font.PLAIN, 12, theme().textPrimary);
                mv.setAlignmentX(Component.LEFT_ALIGNMENT);
                mid.add(mv);
                shown++;
            }
        }
        card.add(mid, BorderLayout.CENTER);

        // Footer: Photo/Review counters + Inspect Details button
        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.setOpaque(false);
        JLabel meta = UIFactory.createLabel(
                String.format("📷 %d %s   •   💬 %d %s", photos.size(), t("halls.photos"), reviews.size(), t("halls.reviews")),
                Font.BOLD, 11, theme().textSecondary
        );
        footer.add(meta, BorderLayout.WEST);

        UIFactory.RoundedButton openBtn = new UIFactory.RoundedButton(
                t("halls.inspectBtn"),
                UIFactory.RoundedButton.Style.SECONDARY,
                14
        );
        openBtn.setFont(UIFactory.headerFont(Font.BOLD, 11));
        openBtn.setMargin(new Insets(6, 12, 6, 12));
        openBtn.addActionListener(e -> {
            HallDetailDialog dlg = new HallDetailDialog(SwingUtilities.getWindowAncestor(this), cinema, hall, this::refreshData);
            dlg.setVisible(true);
        });
        footer.add(openBtn, BorderLayout.EAST);
        card.add(footer, BorderLayout.SOUTH);

        return card;
    }

    /**
     * Responsive rounded interior photo banner that cover-scales smoothly to any card width,
     * displays a subtle bottom gradient with the photo caption, and opens the lightbox on click.
     */
    private class HallPhotoBanner extends JComponent {
        private final BufferedImage image;
        private final String caption;
        private final int photoCount;
        private boolean hovered = false;

        HallPhotoBanner(String photoPath, String caption, int photoCount) {
            this.image = ImageUtil.loadBufferedImage(photoPath);
            this.caption = caption == null ? "" : caption;
            this.photoCount = photoCount;
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText(this.caption.isEmpty() ? t("detail.clickToEnlarge") : this.caption);
            setPreferredSize(new Dimension(280, 152));
            setMinimumSize(new Dimension(180, 140));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 162));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                @Override public void mouseExited(MouseEvent e)  { hovered = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            Shape clip = new RoundRectangle2D.Float(0, 0, w, h, 14, 14);
            g2.setClip(clip);

            if (image != null) {
                double scale = Math.max((double) w / image.getWidth(), (double) h / image.getHeight());
                int drawW = (int) Math.ceil(image.getWidth() * scale);
                int drawH = (int) Math.ceil(image.getHeight() * scale);
                int x = (w - drawW) / 2;
                int y = (h - drawH) / 2;
                g2.drawImage(image, x, y, drawW, drawH, null);
            } else {
                g2.setColor(new Color(18, 22, 42));
                g2.fillRect(0, 0, w, h);
            }

            // Bottom cinema gradient for crisp caption legibility
            g2.setPaint(new GradientPaint(0, h * 0.45f, new Color(0, 0, 0, 0), 0, h, new Color(6, 8, 16, 205)));
            g2.fillRect(0, (int) (h * 0.45f), w, h);

            if (!caption.isEmpty()) {
                g2.setFont(UIFactory.bodyFont(Font.PLAIN, 11));
                g2.setColor(new Color(242, 240, 232));
                FontMetrics fm = g2.getFontMetrics();
                String text = caption;
                int maxTextW = w - (photoCount > 1 ? 66 : 22);
                if (fm.stringWidth(text) > maxTextW) {
                    while (text.length() > 4 && fm.stringWidth(text + "…") > maxTextW) {
                        text = text.substring(0, text.length() - 1);
                    }
                    text = text + "…";
                }
                g2.drawString(text, 10, h - 10);
            }

            if (photoCount > 1) {
                String badge = "+" + (photoCount - 1);
                g2.setFont(UIFactory.headerFont(Font.BOLD, 10));
                FontMetrics fm = g2.getFontMetrics();
                int bw = fm.stringWidth(badge) + 14;
                int bh = 20;
                g2.setColor(new Color(12, 14, 24, 195));
                g2.fillRoundRect(w - bw - 8, h - bh - 7, bw, bh, 10, 10);
                g2.setColor(theme().goldAccent);
                g2.drawString(badge, w - bw - 1, h - 13);
            }

            // Subtle hover border
            g2.setClip(null);
            g2.setColor(hovered ? theme().goldAccent : new Color(255, 255, 255, 42));
            g2.setStroke(new BasicStroke(hovered ? 1.8f : 1.0f));
            g2.draw(new RoundRectangle2D.Float(1, 1, w - 2, h - 2, 14, 14));
            g2.dispose();
        }
    }

    @Override
    protected void applyTheme(AppTheme theme) {
        headerTitle.setForeground(theme.textPrimary);
        headerSub.setForeground(theme.textSecondary);
        refreshData();
    }

    @Override
    protected void applyLanguage() {
        headerTitle.setText("🏛  " + t("halls.title"));
        headerSub.setText(t("halls.subtitle"));
        refreshData();
    }
}