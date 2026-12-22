package com.leonidascineland.ui.user;

import com.leonidascineland.db.CinemaDAO;
import com.leonidascineland.db.MoviePhotoDAO;
import com.leonidascineland.db.ReviewDAO;
import com.leonidascineland.db.SavedMovieDAO;
import com.leonidascineland.db.ShowtimeDAO;
import com.leonidascineland.i18n.LocalizationManager;
import com.leonidascineland.model.AbstractUser;
import com.leonidascineland.model.Movie;
import com.leonidascineland.model.MoviePhoto;
import com.leonidascineland.model.Review;
import com.leonidascineland.model.Showtime;
import com.leonidascineland.service.SessionManager;
import com.leonidascineland.theme.AppTheme;
import com.leonidascineland.theme.ThemeManager;
import com.leonidascineland.ui.UIFactory;
import com.leonidascineland.util.ImageUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.util.List;

/**
 * Rich Movie Detail modal allowing users to:
 * 1. Inspect synopsis, rating, status, and bookmark/save to watchlist
 * 2. Filter showtimes by city, see exact hall & available seats, and launch SeatSelectionDialog
 * 3. Read audience reviews and post their own star rating & comment
 */
public class MovieDetailDialog extends JDialog {
    private final Movie movie;
    private final Runnable onDataChanged;
    private final ShowtimeDAO showtimeDAO = new ShowtimeDAO();
    private final CinemaDAO cinemaDAO = new CinemaDAO();
    private final ReviewDAO reviewDAO = new ReviewDAO();
    private final SavedMovieDAO savedMovieDAO = new SavedMovieDAO();
    private final MoviePhotoDAO moviePhotoDAO = new MoviePhotoDAO();

    private JComboBox<String> cityFilterCombo;
    private JPanel showtimesListPanel;
    private JPanel stillsGridPanel;
    private JPanel reviewsListPanel;
    private UIFactory.RoundedButton saveBtn;

    public MovieDetailDialog(Window owner, Movie movie, Runnable onDataChanged) {
        super(owner, movie.getTitle() + " — " + LocalizationManager.getInstance().get("detail.title"), ModalityType.APPLICATION_MODAL);
        this.movie = movie;
        this.onDataChanged = onDataChanged;

        AppTheme th = ThemeManager.getInstance().getTheme();
        LocalizationManager loc = LocalizationManager.getInstance();

        setSize(900, 690);
        setLocationRelativeTo(owner);

        JPanel root = new JPanel(new BorderLayout(0, 14)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setPaint(new GradientPaint(0, 0, th.bgTop, 0, getHeight(), th.bgMid));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        root.setBorder(new EmptyBorder(18, 22, 18, 22));
        setContentPane(root);

        // Top Movie Summary Card
        UIFactory.GlassCard topCard = new UIFactory.GlassCard(new BorderLayout(18, 0), 18);
        topCard.setBorder(new EmptyBorder(14, 16, 14, 16));

        JLabel posterLbl = new JLabel(ImageUtil.getRoundedIcon(movie.getPosterPath(), 145, 210, 14));
        topCard.add(posterLbl, BorderLayout.WEST);

        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));

        JPanel badgeRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        badgeRow.setOpaque(false);
        badgeRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        UIFactory.BadgeLabel statusBadge = new UIFactory.BadgeLabel(
                movie.isNowShowing() ? loc.get("movies.nowShowing") : loc.get("movies.comingSoon"),
                movie.isNowShowing() ? AppTheme.SUCCESS : th.primaryAccent,
                movie.isNowShowing() ? new Color(10, 26, 14) : Color.WHITE
        );
        UIFactory.BadgeLabel ratingBadge = new UIFactory.BadgeLabel(
                "★ " + movie.getDisplayRating() + " / 10",
                th.goldAccent, new Color(25, 16, 4)
        );
        badgeRow.add(statusBadge);
        badgeRow.add(ratingBadge);
        if (movie.isViral()) {
            badgeRow.add(new UIFactory.BadgeLabel("🔥 VIRAL", AppTheme.DANGER, Color.WHITE));
        }

        JLabel titleLbl = UIFactory.createTitleLabel(movie.getTitle(), 25, th.textPrimary);
        titleLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel metaLbl = UIFactory.createLabel(
                movie.getGenre() + "  •  " + movie.getDurationMinutes() + " " + loc.get("home.minutes")
                        + "  •  " + loc.get("movies.releaseDate") + ": " + movie.getReleaseDate(),
                Font.PLAIN, 13, th.textSecondary);
        metaLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextArea descArea = new JTextArea(movie.getDescription());
        descArea.setEditable(false);
        descArea.setOpaque(false);
        descArea.setLineWrap(true);
        descArea.setWrapStyleWord(true);
        descArea.setFont(UIFactory.font(Font.PLAIN, 13));
        descArea.setForeground(new Color(235, 238, 250));
        descArea.setAlignmentX(Component.LEFT_ALIGNMENT);
        descArea.setMaximumSize(new Dimension(650, 90));

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        btnRow.setOpaque(false);
        btnRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        saveBtn = new UIFactory.RoundedButton("", UIFactory.RoundedButton.Style.SECONDARY);
        saveBtn.addActionListener(e -> toggleSave());
        refreshSaveButton();
        btnRow.add(saveBtn);

        info.add(badgeRow);
        info.add(Box.createVerticalStrut(6));
        info.add(titleLbl);
        info.add(Box.createVerticalStrut(4));
        info.add(metaLbl);
        info.add(Box.createVerticalStrut(10));
        info.add(descArea);
        info.add(Box.createVerticalStrut(10));
        info.add(btnRow);

        topCard.add(info, BorderLayout.CENTER);
        root.add(topCard, BorderLayout.NORTH);

        // Tabs: Showtimes & Tickets | Scene Stills | Audience Reviews
        JTabbedPane tabs = UIFactory.createStyledTabbedPane();

        tabs.addTab("🎟  " + loc.get("detail.showtimesTab"), buildShowtimesTab());
        tabs.addTab("🖼  " + loc.get("detail.stillsTab"), buildStillsTab());
        tabs.addTab("💬  " + loc.get("detail.reviewsTab"), buildReviewsTab());
        root.add(tabs, BorderLayout.CENTER);

        loadShowtimes();
        loadStills();
        loadReviews();
    }

    private JPanel buildStillsTab() {
        LocalizationManager loc = LocalizationManager.getInstance();
        AppTheme th = ThemeManager.getInstance().getTheme();

        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(10, 4, 4, 4));

        JLabel hint = UIFactory.createLabel("ℹ  " + loc.get("detail.clickToEnlarge"), Font.ITALIC, 12, th.textSecondary);
        p.add(hint, BorderLayout.NORTH);

        stillsGridPanel = new UIFactory.ScrollableVerticalPanel();
        stillsGridPanel.setBorder(new EmptyBorder(4, 2, 10, 6));
        p.add(UIFactory.createDarkScrollPane(stillsGridPanel), BorderLayout.CENTER);
        return p;
    }

    private void loadStills() {
        if (stillsGridPanel == null) return;
        stillsGridPanel.removeAll();
        LocalizationManager loc = LocalizationManager.getInstance();
        AppTheme th = ThemeManager.getInstance().getTheme();

        try {
            List<MoviePhoto> stills = moviePhotoDAO.findByMovieId(movie.getId());
            if (stills.isEmpty()) {
                UIFactory.GlassCard empty = new UIFactory.GlassCard(new FlowLayout(FlowLayout.CENTER, 12, 34), 16);
                empty.setAlignmentX(Component.LEFT_ALIGNMENT);
                empty.setMaximumSize(new Dimension(Integer.MAX_VALUE, 106));
                empty.add(UIFactory.createLabel("🖼  " + loc.get("detail.noStills"), Font.ITALIC, 14, th.textSecondary));
                stillsGridPanel.add(empty);
            } else {
                JPanel grid = new JPanel(new GridLayout(0, 2, 14, 14));
                grid.setOpaque(false);
                grid.setAlignmentX(Component.LEFT_ALIGNMENT);
                for (MoviePhoto mp : stills) {
                    UIFactory.GlassCard card = new UIFactory.GlassCard(new BorderLayout(0, 8), 16);
                    card.setHoverable(true);
                    card.setBorder(new EmptyBorder(10, 10, 10, 10));

                    JLabel thumb = new JLabel(ImageUtil.getRoundedIcon(mp.getPhotoPath(), 360, 210, 12), SwingConstants.CENTER);
                    card.add(thumb, BorderLayout.CENTER);

                    if (!mp.getCaption().isBlank()) {
                        JLabel cap = UIFactory.createLabel(mp.getCaption(), Font.PLAIN, 12, th.textSecondary);
                        cap.setHorizontalAlignment(SwingConstants.CENTER);
                        card.add(cap, BorderLayout.SOUTH);
                    }

                    card.addMouseListener(new MouseAdapter() {
                        @Override
                        public void mouseClicked(MouseEvent e) {
                            UIFactory.showPhotoLightbox(MovieDetailDialog.this, mp.getPhotoPath(),
                                    movie.getTitle(), mp.getCaption());
                        }
                    });
                    grid.add(card);
                }
                stillsGridPanel.add(grid);
            }
        } catch (SQLException ex) {
            stillsGridPanel.add(UIFactory.createLabel("Error: " + ex.getMessage(), Font.PLAIN, 13, AppTheme.DANGER));
        }
        stillsGridPanel.revalidate();
        stillsGridPanel.repaint();
    }

    private JPanel buildShowtimesTab() {
        LocalizationManager loc = LocalizationManager.getInstance();
        AppTheme th = ThemeManager.getInstance().getTheme();

        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(10, 4, 4, 4));

        if (!movie.isNowShowing()) {
            UIFactory.GlassCard notice = new UIFactory.GlassCard(new FlowLayout(FlowLayout.CENTER, 12, 26), 16);
            notice.add(UIFactory.createLabel("🎬 " + loc.get("movies.comingSoonNotice"), Font.BOLD, 15, th.goldAccent));
            p.add(notice, BorderLayout.NORTH);
            return p;
        }

        // City filter bar
        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 2));
        filterBar.setOpaque(false);
        filterBar.add(UIFactory.createLabel(loc.get("movies.cityFilter"), Font.BOLD, 13, Color.WHITE));
        cityFilterCombo = UIFactory.createComboBox();
        cityFilterCombo.addItem(loc.get("movies.allCities"));
        try {
            for (String city : cinemaDAO.findAllCities()) {
                cityFilterCombo.addItem(city);
            }
        } catch (SQLException ignored) {}
        cityFilterCombo.addActionListener(e -> loadShowtimes());
        filterBar.add(cityFilterCombo);
        p.add(filterBar, BorderLayout.NORTH);

        showtimesListPanel = new UIFactory.ScrollableVerticalPanel();
        p.add(UIFactory.createDarkScrollPane(showtimesListPanel), BorderLayout.CENTER);
        return p;
    }

    private void loadShowtimes() {
        if (showtimesListPanel == null) return;
        showtimesListPanel.removeAll();
        LocalizationManager loc = LocalizationManager.getInstance();
        AppTheme th = ThemeManager.getInstance().getTheme();

        String selectedCity = (cityFilterCombo != null && cityFilterCombo.getSelectedIndex() > 0)
                ? (String) cityFilterCombo.getSelectedItem() : null;

        try {
            List<Showtime> list = showtimeDAO.findFiltered(movie.getId(), selectedCity, null, false);
            if (list.isEmpty()) {
                JLabel empty = UIFactory.createLabel(loc.get("movies.noShowtimes"), Font.ITALIC, 14, th.textSecondary);
                empty.setBorder(new EmptyBorder(24, 16, 24, 16));
                showtimesListPanel.add(empty);
            } else {
                for (Showtime st : list) {
                    UIFactory.GlassCard row = new UIFactory.GlassCard(new BorderLayout(12, 0), 14);
                    row.setBorder(new EmptyBorder(10, 14, 10, 14));
                    row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 76));

                    JPanel left = new JPanel(new GridLayout(2, 1, 0, 3));
                    left.setOpaque(false);
                    left.add(UIFactory.createLabel(
                            "📍 " + st.getCity() + "  —  " + st.getCinemaName() + "  |  " + st.getHallName() + " (" + st.getHallType() + ")",
                            Font.BOLD, 14, Color.WHITE));
                    String seatTxt = st.isSoldOut()
                            ? loc.get("movies.soldOut")
                            : st.getAvailableSeatsCount() + " / " + st.getTotalSeats() + " " + loc.get("movies.seatsLeft");
                    left.add(UIFactory.createLabel(
                            "📅 " + st.getShowDate() + "   ⏰ " + st.getShowTime() + "   •   " + seatTxt,
                            Font.PLAIN, 12, st.isSoldOut() ? AppTheme.DANGER : th.textSecondary));

                    JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 6));
                    right.setOpaque(false);
                    AbstractUser curUser = SessionManager.getInstance().getCurrentUser();
                    boolean isStudent = curUser != null && curUser.isStudent() && st.getTicketPrice() > 0;
                    double displayPrice = isStudent ? curUser.calculateTicketPrice(st.getTicketPrice()) : st.getTicketPrice();
                    JLabel priceLbl = UIFactory.createLabel(
                            isStudent
                                    ? com.leonidascineland.model.Ticket.formatPrice(displayPrice) + " (-%30)"
                                    : com.leonidascineland.model.Ticket.formatPrice(displayPrice),
                            Font.BOLD, 16, isStudent ? AppTheme.SUCCESS : th.goldAccent);
                    if (isStudent) {
                        priceLbl.setToolTipText(loc.get("seat.regularPrice") + " " + com.leonidascineland.model.Ticket.formatPrice(st.getTicketPrice()) + " • " + loc.get("seat.studentDiscountApplied"));
                    }
                    right.add(priceLbl);
                    UIFactory.RoundedButton selectBtn = new UIFactory.RoundedButton(
                            st.isSoldOut() ? loc.get("movies.soldOut") : loc.get("movies.selectSeats"),
                            st.isSoldOut() ? UIFactory.RoundedButton.Style.DANGER : UIFactory.RoundedButton.Style.GOLD
                    );
                    selectBtn.setEnabled(!st.isSoldOut());
                    selectBtn.addActionListener(e -> {
                        SeatSelectionDialog dlg = new SeatSelectionDialog(this, st);
                        dlg.setVisible(true);
                        if (dlg.isPurchased()) {
                            loadShowtimes();
                            if (onDataChanged != null) onDataChanged.run();
                        }
                    });
                    right.add(selectBtn);

                    row.add(left, BorderLayout.CENTER);
                    row.add(right, BorderLayout.EAST);
                    showtimesListPanel.add(row);
                    showtimesListPanel.add(Box.createVerticalStrut(8));
                }
            }
        } catch (SQLException ex) {
            showtimesListPanel.add(UIFactory.createLabel("Error: " + ex.getMessage(), Font.PLAIN, 13, AppTheme.DANGER));
        }
        showtimesListPanel.revalidate();
        showtimesListPanel.repaint();
    }

    private JPanel buildReviewsTab() {
        LocalizationManager loc = LocalizationManager.getInstance();
        AppTheme th = ThemeManager.getInstance().getTheme();

        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(10, 4, 4, 4));

        // Write Review Box
        UIFactory.GlassCard form = new UIFactory.GlassCard(new BorderLayout(10, 8), 14);
        form.setBorder(new EmptyBorder(12, 14, 12, 14));

        JPanel topRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        topRow.setOpaque(false);
        topRow.add(UIFactory.createLabel(loc.get("detail.writeReview"), Font.BOLD, 14, th.goldAccent));
        topRow.add(Box.createHorizontalStrut(12));
        topRow.add(UIFactory.createLabel(loc.get("detail.rating"), Font.PLAIN, 13, Color.WHITE));
        JComboBox<String> ratingCombo = UIFactory.createComboBox();
        ratingCombo.addItem("★★★★★ (5)");
        ratingCombo.addItem("★★★★☆ (4)");
        ratingCombo.addItem("★★★☆☆ (3)");
        ratingCombo.addItem("★★☆☆☆ (2)");
        ratingCombo.addItem("★☆☆☆☆ (1)");
        topRow.add(ratingCombo);
        form.add(topRow, BorderLayout.NORTH);

        JTextArea commentArea = UIFactory.createTextArea(2, 40);
        form.add(new JScrollPane(commentArea), BorderLayout.CENTER);

        UIFactory.RoundedButton postBtn = new UIFactory.RoundedButton(loc.get("detail.submitReview"), UIFactory.RoundedButton.Style.PRIMARY);
        postBtn.addActionListener(e -> {
            AbstractUser u = SessionManager.getInstance().getCurrentUser();
            if (u == null) {
                JOptionPane.showMessageDialog(this, loc.get("detail.loginToReview"), loc.get("app.title"), JOptionPane.WARNING_MESSAGE);
                return;
            }
            String comment = commentArea.getText().trim();
            if (comment.isEmpty()) {
                JOptionPane.showMessageDialog(this, loc.get("detail.emptyComment"), loc.get("app.title"), JOptionPane.WARNING_MESSAGE);
                return;
            }
            int stars = 5 - ratingCombo.getSelectedIndex();
            Review r = new Review();
            r.setUserId(u.getId());
            r.setMovieId(movie.getId());
            r.setRating(stars);
            r.setComment(comment);
            try {
                reviewDAO.save(r);
                commentArea.setText("");
                loadReviews();
                if (onDataChanged != null) onDataChanged.run();
                JOptionPane.showMessageDialog(this, loc.get("detail.reviewAdded"), loc.get("app.title"), JOptionPane.INFORMATION_MESSAGE);
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(), loc.get("app.title"), JOptionPane.ERROR_MESSAGE);
            }
        });
        JPanel postWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        postWrap.setOpaque(false);
        postWrap.add(postBtn);
        form.add(postWrap, BorderLayout.EAST);

        p.add(form, BorderLayout.NORTH);

        reviewsListPanel = new UIFactory.ScrollableVerticalPanel();
        p.add(UIFactory.createDarkScrollPane(reviewsListPanel), BorderLayout.CENTER);
        return p;
    }

    private void loadReviews() {
        reviewsListPanel.removeAll();
        LocalizationManager loc = LocalizationManager.getInstance();
        AppTheme th = ThemeManager.getInstance().getTheme();

        try {
            List<Review> reviews = reviewDAO.findByMovieId(movie.getId());
            if (reviews.isEmpty()) {
                JLabel empty = UIFactory.createLabel(loc.get("detail.noReviews"), Font.ITALIC, 14, th.textSecondary);
                empty.setBorder(new EmptyBorder(20, 12, 20, 12));
                reviewsListPanel.add(empty);
            } else {
                for (Review r : reviews) {
                    UIFactory.GlassCard card = new UIFactory.GlassCard(new BorderLayout(12, 4), 14);
                    card.setBorder(new EmptyBorder(10, 14, 10, 14));
                    card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 95));

                    JLabel av = new JLabel(ImageUtil.getCircularAvatar(r.getUserAvatarPath(), 42, th.goldAccent));
                    card.add(av, BorderLayout.WEST);

                    JPanel body = new JPanel(new BorderLayout(0, 4));
                    body.setOpaque(false);
                    String stars = "★".repeat(Math.max(1, r.getRating())) + "☆".repeat(Math.max(0, 5 - r.getRating()));
                    JLabel head = UIFactory.createLabel(
                            r.getUserFullName() + " (@" + r.getUsername() + ")   " + stars,
                            Font.BOLD, 13, th.goldAccent);
                    JLabel dateLbl = UIFactory.createLabel(r.getCreatedAt(), Font.PLAIN, 11, th.textSecondary);
                    JPanel headRow = new JPanel(new BorderLayout());
                    headRow.setOpaque(false);
                    headRow.add(head, BorderLayout.WEST);
                    headRow.add(dateLbl, BorderLayout.EAST);

                    JTextArea cmt = UIFactory.createWrappingText(r.getComment(), 13, th.textPrimary);
                    body.add(headRow, BorderLayout.NORTH);
                    body.add(cmt, BorderLayout.CENTER);
                    card.add(body, BorderLayout.CENTER);

                    reviewsListPanel.add(card);
                    reviewsListPanel.add(Box.createVerticalStrut(8));
                }
            }
        } catch (SQLException ex) {
            reviewsListPanel.add(UIFactory.createLabel("Error: " + ex.getMessage(), Font.PLAIN, 13, AppTheme.DANGER));
        }
        reviewsListPanel.revalidate();
        reviewsListPanel.repaint();
    }

    private void toggleSave() {
        LocalizationManager loc = LocalizationManager.getInstance();
        AbstractUser u = SessionManager.getInstance().getCurrentUser();
        if (u == null) {
            JOptionPane.showMessageDialog(this, loc.get("detail.loginToSave"), loc.get("app.title"), JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            savedMovieDAO.toggleSave(u.getId(), movie.getId());
            refreshSaveButton();
            if (onDataChanged != null) onDataChanged.run();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(), loc.get("app.title"), JOptionPane.ERROR_MESSAGE);
        }
    }

    private void refreshSaveButton() {
        LocalizationManager loc = LocalizationManager.getInstance();
        AbstractUser u = SessionManager.getInstance().getCurrentUser();
        boolean isSaved = false;
        if (u != null) {
            try {
                isSaved = savedMovieDAO.isSaved(u.getId(), movie.getId());
            } catch (SQLException ignored) {}
        }
        saveBtn.setText(isSaved ? "♥  " + loc.get("home.saved") : "♡  " + loc.get("home.save"));
        saveBtn.setButtonStyle(isSaved ? UIFactory.RoundedButton.Style.PRIMARY : UIFactory.RoundedButton.Style.SECONDARY);
    }

    private String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}