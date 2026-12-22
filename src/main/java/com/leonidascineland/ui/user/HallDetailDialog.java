package com.leonidascineland.ui.user;

import com.leonidascineland.db.*;
import com.leonidascineland.i18n.LocalizationManager;
import com.leonidascineland.model.*;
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
 * Rich Hall Detail modal allowing users to:
 * 1. Browse interior photographs of the hall (uploaded by Admin) with click-to-enlarge lightbox
 * 2. See all movies & showtimes currently scheduled in this hall and jump straight to seat booking
 * 3. Read hall reviews and post a review ONLY if they have previously purchased a ticket in this hall
 */
public class HallDetailDialog extends JDialog {
    private final Cinema cinema;
    private final Hall hall;
    private final Runnable onDataChanged;

    private final HallPhotoDAO hallPhotoDAO = new HallPhotoDAO();
    private final ShowtimeDAO showtimeDAO = new ShowtimeDAO();
    private final MovieDAO movieDAO = new MovieDAO();
    private final HallReviewDAO hallReviewDAO = new HallReviewDAO();
    private final TicketDAO ticketDAO = new TicketDAO();

    private JPanel photosGrid;
    private JPanel showtimesList;
    private JPanel reviewsList;

    public HallDetailDialog(Window owner, Cinema cinema, Hall hall, Runnable onDataChanged) {
        super(owner, hall.getName() + " — " + LocalizationManager.getInstance().get("halls.detailTitle"), ModalityType.APPLICATION_MODAL);
        this.cinema = cinema;
        this.hall = hall;
        this.onDataChanged = onDataChanged;

        AppTheme th = ThemeManager.getInstance().getTheme();
        LocalizationManager loc = LocalizationManager.getInstance();

        setSize(920, 690);
        setMinimumSize(new Dimension(780, 580));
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

        // Top Hall Summary Card
        UIFactory.GlassCard header = new UIFactory.GlassCard(new BorderLayout(16, 6), 18);
        header.setBorder(new EmptyBorder(16, 20, 16, 20));

        JPanel headLeft = new JPanel();
        headLeft.setOpaque(false);
        headLeft.setLayout(new BoxLayout(headLeft, BoxLayout.Y_AXIS));

        JPanel badges = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        badges.setOpaque(false);
        badges.setAlignmentX(Component.LEFT_ALIGNMENT);
        badges.add(new UIFactory.BadgeLabel(cinema.getCity().toUpperCase(java.util.Locale.forLanguageTag("tr")), th.primaryAccent, Color.WHITE));
        badges.add(new UIFactory.BadgeLabel(hall.getHallType(), th.goldAccent, new Color(24, 14, 4)));
        badges.add(new UIFactory.BadgeLabel(
                hall.getRowsCount() + "×" + hall.getColsCount() + " • " + hall.getCapacity() + " " + loc.get("halls.seats"),
                new Color(255, 255, 255, 30), th.textPrimary
        ));

        double avg = 0.0;
        try { avg = hallReviewDAO.getAverageRatingForHall(hall.getId()); } catch (SQLException ignored) {}
        if (avg > 0) {
            badges.add(new UIFactory.BadgeLabel(String.format("★ %.1f / 5", avg), AppTheme.SUCCESS, new Color(10, 26, 16)));
        }

        AbstractUser curUser = SessionManager.getInstance().getCurrentUser();
        boolean visited = hasVisitedHall(curUser);
        if (visited) {
            badges.add(new UIFactory.BadgeLabel("✓ " + loc.get("halls.visitedBadge"), AppTheme.SUCCESS, new Color(10, 26, 16)));
        }

        JLabel titleLbl = UIFactory.createTitleLabel(hall.getName(), 24, th.textPrimary);
        titleLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel cinemaLbl = UIFactory.createLabel(
                "🏛  " + cinema.getName() + "   •   📍 " + cinema.getAddress(),
                Font.PLAIN, 13, th.textSecondary
        );
        cinemaLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        headLeft.add(badges);
        headLeft.add(Box.createVerticalStrut(8));
        headLeft.add(titleLbl);
        headLeft.add(Box.createVerticalStrut(4));
        headLeft.add(cinemaLbl);
        header.add(headLeft, BorderLayout.CENTER);
        root.add(header, BorderLayout.NORTH);

        // 3 Tabs: Interior Photos | Movies & Showtimes | Hall Reviews
        JTabbedPane tabs = UIFactory.createStyledTabbedPane();
        tabs.addTab("📷  " + loc.get("halls.photosTab"), buildPhotosTab());
        tabs.addTab("🎬  " + loc.get("halls.moviesTab"), buildMoviesTab());
        tabs.addTab("💬  " + loc.get("halls.reviewsTab"), buildReviewsTab(curUser, visited));
        root.add(tabs, BorderLayout.CENTER);

        loadPhotos();
        loadShowtimes();
        loadReviews();
    }

    private boolean hasVisitedHall(AbstractUser user) {
        if (user == null) return false;
        try {
            return ticketDAO.hasUserVisitedHall(user.getId(), hall.getId());
        } catch (SQLException e) {
            return false;
        }
    }

    private JPanel buildPhotosTab() {
        LocalizationManager loc = LocalizationManager.getInstance();
        AppTheme th = ThemeManager.getInstance().getTheme();

        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(10, 4, 4, 4));

        JLabel hint = UIFactory.createLabel("ℹ  " + loc.get("detail.clickToEnlarge"), Font.ITALIC, 12, th.textSecondary);
        p.add(hint, BorderLayout.NORTH);

        photosGrid = new UIFactory.ScrollableVerticalPanel();
        photosGrid.setBorder(new EmptyBorder(4, 2, 10, 6));
        p.add(UIFactory.createDarkScrollPane(photosGrid), BorderLayout.CENTER);
        return p;
    }

    private void loadPhotos() {
        photosGrid.removeAll();
        LocalizationManager loc = LocalizationManager.getInstance();
        AppTheme th = ThemeManager.getInstance().getTheme();

        try {
            List<HallPhoto> photos = hallPhotoDAO.findByHallId(hall.getId());
            if (photos.isEmpty()) {
                UIFactory.GlassCard empty = new UIFactory.GlassCard(new FlowLayout(FlowLayout.CENTER, 12, 34), 16);
                empty.setAlignmentX(Component.LEFT_ALIGNMENT);
                empty.setMaximumSize(new Dimension(Integer.MAX_VALUE, 106));
                empty.add(UIFactory.createLabel("📷  " + loc.get("halls.noPhotos"), Font.ITALIC, 14, th.textSecondary));
                photosGrid.add(empty);
            } else {
                JPanel grid = new JPanel(new GridLayout(0, 2, 14, 14));
                grid.setOpaque(false);
                grid.setAlignmentX(Component.LEFT_ALIGNMENT);
                for (HallPhoto hp : photos) {
                    UIFactory.GlassCard card = new UIFactory.GlassCard(new BorderLayout(0, 8), 16);
                    card.setHoverable(true);
                    card.setBorder(new EmptyBorder(10, 10, 10, 10));

                    JLabel thumb = new JLabel(ImageUtil.getRoundedIcon(hp.getPhotoPath(), 370, 220, 12), SwingConstants.CENTER);
                    card.add(thumb, BorderLayout.CENTER);

                    if (!hp.getCaption().isBlank()) {
                        JLabel cap = UIFactory.createLabel(hp.getCaption(), Font.PLAIN, 12, th.textSecondary);
                        cap.setHorizontalAlignment(SwingConstants.CENTER);
                        card.add(cap, BorderLayout.SOUTH);
                    }

                    card.addMouseListener(new MouseAdapter() {
                        @Override
                        public void mouseClicked(MouseEvent e) {
                            UIFactory.showPhotoLightbox(HallDetailDialog.this, hp.getPhotoPath(),
                                    cinema.getName() + " — " + hall.getName(), hp.getCaption());
                        }
                    });
                    grid.add(card);
                }
                photosGrid.add(grid);
            }
        } catch (SQLException ex) {
            photosGrid.add(UIFactory.createLabel("SQL Error: " + ex.getMessage(), Font.PLAIN, 13, AppTheme.DANGER));
        }
        photosGrid.revalidate();
        photosGrid.repaint();
    }

    private JPanel buildMoviesTab() {
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(10, 4, 4, 4));

        showtimesList = new UIFactory.ScrollableVerticalPanel();
        showtimesList.setBorder(new EmptyBorder(4, 2, 10, 6));
        p.add(UIFactory.createDarkScrollPane(showtimesList), BorderLayout.CENTER);
        return p;
    }

    private void loadShowtimes() {
        showtimesList.removeAll();
        LocalizationManager loc = LocalizationManager.getInstance();
        AppTheme th = ThemeManager.getInstance().getTheme();

        try {
            List<Showtime> list = showtimeDAO.findByHallId(hall.getId());
            if (list.isEmpty()) {
                UIFactory.GlassCard empty = new UIFactory.GlassCard(new FlowLayout(FlowLayout.CENTER, 12, 34), 16);
                empty.setAlignmentX(Component.LEFT_ALIGNMENT);
                empty.setMaximumSize(new Dimension(Integer.MAX_VALUE, 106));
                empty.add(UIFactory.createLabel("🎬  " + loc.get("halls.noMoviesInHall"), Font.ITALIC, 14, th.textSecondary));
                showtimesList.add(empty);
            } else {
                for (Showtime st : list) {
                    Movie movie = movieDAO.findById(st.getMovieId()).orElse(null);
                    UIFactory.GlassCard row = new UIFactory.GlassCard(new BorderLayout(14, 0), 14);
                    row.setBorder(new EmptyBorder(10, 14, 10, 14));
                    row.setAlignmentX(Component.LEFT_ALIGNMENT);
                    row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 96));

                    if (movie != null) {
                        row.add(new JLabel(ImageUtil.getRoundedIcon(movie.getPosterPath(), 52, 74, 8)), BorderLayout.WEST);
                    }

                    JPanel mid = new JPanel(new GridLayout(2, 1, 0, 3));
                    mid.setOpaque(false);
                    mid.add(UIFactory.createTitleLabel(st.getMovieTitle(), 17, th.textPrimary));
                    String seatTxt = st.isSoldOut()
                            ? loc.get("movies.soldOut")
                            : st.getAvailableSeatsCount() + " / " + st.getTotalSeats() + " " + loc.get("movies.seatsLeft");
                    mid.add(UIFactory.createLabel(
                            "📅 " + st.getShowDate() + "   ⏰ " + st.getShowTime() + "   •   " + seatTxt,
                            Font.PLAIN, 12, st.isSoldOut() ? AppTheme.DANGER : th.textSecondary
                    ));
                    row.add(mid, BorderLayout.CENTER);

                    JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 16));
                    right.setOpaque(false);
                    AbstractUser curUser = SessionManager.getInstance().getCurrentUser();
                    boolean isStudent = curUser != null && curUser.isStudent() && st.getTicketPrice() > 0;
                    double displayPrice = isStudent ? curUser.calculateTicketPrice(st.getTicketPrice()) : st.getTicketPrice();
                    JLabel priceLbl = UIFactory.createLabel(
                            isStudent
                                    ? Ticket.formatPrice(displayPrice) + " (-%30)"
                                    : Ticket.formatPrice(displayPrice),
                            Font.BOLD, 16, isStudent ? AppTheme.SUCCESS : th.goldAccent);
                    if (isStudent) {
                        priceLbl.setToolTipText(loc.get("seat.regularPrice") + " " + Ticket.formatPrice(st.getTicketPrice()) + " • " + loc.get("seat.studentDiscountApplied"));
                    }
                    right.add(priceLbl);
                    if (movie != null) {
                        UIFactory.RoundedButton detailBtn = new UIFactory.RoundedButton(loc.get("home.details"), UIFactory.RoundedButton.Style.SECONDARY, 14);
                        detailBtn.addActionListener(e -> {
                            MovieDetailDialog md = new MovieDetailDialog(this, movie, () -> {
                                loadShowtimes();
                                if (onDataChanged != null) onDataChanged.run();
                            });
                            md.setVisible(true);
                        });
                        right.add(detailBtn);
                    }
                    UIFactory.RoundedButton bookBtn = new UIFactory.RoundedButton(
                            st.isSoldOut() ? loc.get("movies.soldOut") : loc.get("movies.selectSeats"),
                            st.isSoldOut() ? UIFactory.RoundedButton.Style.DANGER : UIFactory.RoundedButton.Style.GOLD, 14
                    );
                    bookBtn.setEnabled(!st.isSoldOut());
                    bookBtn.addActionListener(e -> {
                        SeatSelectionDialog dlg = new SeatSelectionDialog(this, st);
                        dlg.setVisible(true);
                        if (dlg.isPurchased()) {
                            loadShowtimes();
                            if (onDataChanged != null) onDataChanged.run();
                        }
                    });
                    right.add(bookBtn);
                    row.add(right, BorderLayout.EAST);

                    showtimesList.add(row);
                    showtimesList.add(Box.createVerticalStrut(10));
                }
            }
        } catch (SQLException ex) {
            showtimesList.add(UIFactory.createLabel("SQL Error: " + ex.getMessage(), Font.PLAIN, 13, AppTheme.DANGER));
        }
        showtimesList.revalidate();
        showtimesList.repaint();
    }

    private JPanel buildReviewsTab(AbstractUser curUser, boolean visited) {
        LocalizationManager loc = LocalizationManager.getInstance();
        AppTheme th = ThemeManager.getInstance().getTheme();

        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(10, 4, 4, 4));

        // Write Hall Review Box (Gated by prior ticket purchase in this hall!)
        UIFactory.GlassCard form = new UIFactory.GlassCard(new BorderLayout(10, 8), 14);
        form.setBorder(new EmptyBorder(12, 14, 12, 14));

        boolean canReview = curUser != null && visited;

        JPanel topRow = new JPanel(new BorderLayout(8, 0));
        topRow.setOpaque(false);

        JPanel leftHead = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        leftHead.setOpaque(false);
        leftHead.add(UIFactory.createHeaderLabel(loc.get("halls.writeReview"), 14, th.goldAccent));
        leftHead.add(UIFactory.createLabel(loc.get("detail.rating"), Font.PLAIN, 13, th.textPrimary));
        JComboBox<String> ratingCombo = UIFactory.createComboBox();
        ratingCombo.addItem("★★★★★ (5)");
        ratingCombo.addItem("★★★★☆ (4)");
        ratingCombo.addItem("★★★☆☆ (3)");
        ratingCombo.addItem("★★☆☆☆ (2)");
        ratingCombo.addItem("★☆☆☆☆ (1)");
        ratingCombo.setEnabled(canReview);
        leftHead.add(ratingCombo);
        topRow.add(leftHead, BorderLayout.WEST);

        String statusMsg = (curUser == null)
                ? "ℹ  " + loc.get("halls.reviewLoginRequired")
                : (visited ? "✓  " + loc.get("halls.reviewVerified") : "🔒  " + loc.get("halls.reviewVisitRequired"));
        Color statusColor = (curUser != null && visited) ? AppTheme.SUCCESS : th.goldAccent;
        JLabel statusLbl = UIFactory.createLabel(statusMsg, Font.ITALIC, 12, statusColor);
        topRow.add(statusLbl, BorderLayout.SOUTH);
        form.add(topRow, BorderLayout.NORTH);

        JTextArea commentArea = UIFactory.createTextArea(2, 40);
        commentArea.setEnabled(canReview);
        form.add(new JScrollPane(commentArea), BorderLayout.CENTER);

        UIFactory.RoundedButton postBtn = new UIFactory.RoundedButton(loc.get("detail.submitReview"), UIFactory.RoundedButton.Style.PRIMARY);
        postBtn.setEnabled(canReview);
        postBtn.addActionListener(e -> {
            if (curUser == null) {
                JOptionPane.showMessageDialog(this, loc.get("halls.reviewLoginRequired"), loc.get("app.title"), JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (!hasVisitedHall(curUser)) {
                JOptionPane.showMessageDialog(this, loc.get("halls.reviewVisitRequired"), loc.get("app.title"), JOptionPane.WARNING_MESSAGE);
                return;
            }
            String comment = commentArea.getText().trim();
            if (comment.isEmpty()) {
                JOptionPane.showMessageDialog(this, loc.get("detail.emptyComment"), loc.get("app.title"), JOptionPane.WARNING_MESSAGE);
                return;
            }
            HallReview hr = new HallReview();
            hr.setUserId(curUser.getId());
            hr.setHallId(hall.getId());
            hr.setRating(5 - ratingCombo.getSelectedIndex());
            hr.setComment(comment);
            try {
                hallReviewDAO.save(hr);
                commentArea.setText("");
                loadReviews();
                if (onDataChanged != null) onDataChanged.run();
                JOptionPane.showMessageDialog(this, loc.get("halls.reviewAdded"), loc.get("app.title"), JOptionPane.INFORMATION_MESSAGE);
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "SQL Error: " + ex.getMessage(), loc.get("app.title"), JOptionPane.ERROR_MESSAGE);
            }
        });
        JPanel postWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        postWrap.setOpaque(false);
        postWrap.add(postBtn);
        form.add(postWrap, BorderLayout.EAST);

        p.add(form, BorderLayout.NORTH);

        reviewsList = new UIFactory.ScrollableVerticalPanel();
        p.add(UIFactory.createDarkScrollPane(reviewsList), BorderLayout.CENTER);
        return p;
    }

    private void loadReviews() {
        reviewsList.removeAll();
        LocalizationManager loc = LocalizationManager.getInstance();
        AppTheme th = ThemeManager.getInstance().getTheme();

        try {
            List<HallReview> reviews = hallReviewDAO.findByHallId(hall.getId());
            if (reviews.isEmpty()) {
                JLabel empty = UIFactory.createLabel(loc.get("halls.noReviews"), Font.ITALIC, 14, th.textSecondary);
                empty.setBorder(new EmptyBorder(20, 12, 20, 12));
                reviewsList.add(empty);
            } else {
                for (HallReview r : reviews) {
                    UIFactory.GlassCard card = new UIFactory.GlassCard(new BorderLayout(12, 4), 14);
                    card.setBorder(new EmptyBorder(10, 14, 10, 14));
                    card.setAlignmentX(Component.LEFT_ALIGNMENT);
                    card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));

                    card.add(new JLabel(ImageUtil.getCircularAvatar(r.getUserAvatarPath(), 42, th.goldAccent)), BorderLayout.WEST);

                    JPanel body = new JPanel(new BorderLayout(0, 4));
                    body.setOpaque(false);
                    String stars = "★".repeat(Math.max(1, r.getRating())) + "☆".repeat(Math.max(0, 5 - r.getRating()));
                    JLabel head = UIFactory.createLabel(
                            r.getUserFullName() + " (@" + r.getUsername() + ")   " + stars,
                            Font.BOLD, 13, th.goldAccent
                    );
                    JLabel dateLbl = UIFactory.createLabel(r.getCreatedAt(), Font.PLAIN, 11, th.textSecondary);
                    JPanel headRow = new JPanel(new BorderLayout());
                    headRow.setOpaque(false);
                    headRow.add(head, BorderLayout.WEST);
                    headRow.add(dateLbl, BorderLayout.EAST);

                    JTextArea cmt = UIFactory.createWrappingText(r.getComment(), 13, th.textPrimary);
                    body.add(headRow, BorderLayout.NORTH);
                    body.add(cmt, BorderLayout.CENTER);
                    card.add(body, BorderLayout.CENTER);

                    reviewsList.add(card);
                    reviewsList.add(Box.createVerticalStrut(8));
                }
            }
        } catch (SQLException ex) {
            reviewsList.add(UIFactory.createLabel("SQL Error: " + ex.getMessage(), Font.PLAIN, 13, AppTheme.DANGER));
        }
        reviewsList.revalidate();
        reviewsList.repaint();
    }
}