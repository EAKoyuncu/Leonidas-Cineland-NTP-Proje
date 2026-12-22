package com.leonidascineland.ui.user;

import com.leonidascineland.db.CinemaDAO;
import com.leonidascineland.db.MovieDAO;
import com.leonidascineland.db.SavedMovieDAO;
import com.leonidascineland.db.ShowtimeDAO;
import com.leonidascineland.model.AbstractUser;
import com.leonidascineland.model.Movie;
import com.leonidascineland.model.Showtime;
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
import java.sql.SQLException;
import java.util.*;
import java.util.List;

/**
 * Movies catalog screen showing Now Showing & Coming Soon films, city-level showtime availability,
 * quick seat booking access, reviews, and watchlist saving.
 */
public class MoviesPanel extends ThemedPanel {
    private final MovieDAO movieDAO = new MovieDAO();
    private final CinemaDAO cinemaDAO = new CinemaDAO();
    private final ShowtimeDAO showtimeDAO = new ShowtimeDAO();
    private final SavedMovieDAO savedMovieDAO = new SavedMovieDAO();

    private String statusFilter = "ALL";
    private final JPanel listContainer;
    private final JLabel headerTitle;
    private final UIFactory.RoundedButton btnAll;
    private final UIFactory.RoundedButton btnNow;
    private final UIFactory.RoundedButton btnSoon;
    private final JLabel cityLbl;
    private final JComboBox<String> cityCombo;
    private final UIFactory.PlaceholderTextField searchField;
    private boolean updatingCombos = false;

    public MoviesPanel() {
        setLayout(new BorderLayout(0, 12));
        setBorder(new EmptyBorder(4, 4, 12, 4));

        // Top Filter Bar Card
        UIFactory.GlassCard topBar = new UIFactory.GlassCard(new BorderLayout(12, 8), 18);
        topBar.setBorder(new EmptyBorder(12, 16, 12, 16));

        headerTitle = UIFactory.createTitleLabel("", 21, theme().textPrimary);
        topBar.add(headerTitle, BorderLayout.NORTH);

        JPanel controls = new JPanel(new BorderLayout(10, 0));
        controls.setOpaque(false);

        JPanel statusBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        statusBtns.setOpaque(false);
        btnAll = new UIFactory.RoundedButton("", UIFactory.RoundedButton.Style.GOLD, 16);
        btnNow = new UIFactory.RoundedButton("", UIFactory.RoundedButton.Style.SECONDARY, 16);
        btnSoon = new UIFactory.RoundedButton("", UIFactory.RoundedButton.Style.SECONDARY, 16);
        btnAll.addActionListener(e -> setStatusFilter("ALL"));
        btnNow.addActionListener(e -> setStatusFilter(Movie.STATUS_NOW_SHOWING));
        btnSoon.addActionListener(e -> setStatusFilter(Movie.STATUS_COMING_SOON));
        statusBtns.add(btnAll);
        statusBtns.add(btnNow);
        statusBtns.add(btnSoon);
        controls.add(statusBtns, BorderLayout.WEST);

        JPanel rightFilters = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightFilters.setOpaque(false);
        cityLbl = UIFactory.createLabel("", Font.BOLD, 12, theme().textSecondary);
        cityCombo = UIFactory.createComboBox();
        cityCombo.setPreferredSize(new Dimension(145, 34));
        cityCombo.addActionListener(e -> {
            if (!updatingCombos) refreshMovieCards();
        });

        searchField = UIFactory.createSearchField(15, "");
        searchField.setPreferredSize(new Dimension(195, 34));
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { refreshMovieCards(); }
            @Override public void removeUpdate(DocumentEvent e) { refreshMovieCards(); }
            @Override public void changedUpdate(DocumentEvent e) { refreshMovieCards(); }
        });

        rightFilters.add(cityLbl);
        rightFilters.add(cityCombo);
        rightFilters.add(searchField);
        controls.add(rightFilters, BorderLayout.EAST);

        topBar.add(controls, BorderLayout.SOUTH);
        add(topBar, BorderLayout.NORTH);

        listContainer = new UIFactory.ScrollableVerticalPanel();
        listContainer.setBorder(new EmptyBorder(0, 0, 8, 4));
        add(UIFactory.createDarkScrollPane(listContainer), BorderLayout.CENTER);

        applyLanguage();
        refreshData();
    }

    private void setStatusFilter(String status) {
        this.statusFilter = status;
        updateStatusButtons();
        refreshMovieCards();
    }

    private void updateStatusButtons() {
        btnAll.setButtonStyle("ALL".equals(statusFilter) ? UIFactory.RoundedButton.Style.GOLD : UIFactory.RoundedButton.Style.SECONDARY);
        btnNow.setButtonStyle(Movie.STATUS_NOW_SHOWING.equals(statusFilter) ? UIFactory.RoundedButton.Style.GOLD : UIFactory.RoundedButton.Style.SECONDARY);
        btnSoon.setButtonStyle(Movie.STATUS_COMING_SOON.equals(statusFilter) ? UIFactory.RoundedButton.Style.GOLD : UIFactory.RoundedButton.Style.SECONDARY);
    }

    @Override
    public void refreshData() {
        reloadCities();
        refreshMovieCards();
    }

    private void reloadCities() {
        updatingCombos = true;
        Object prev = cityCombo.getSelectedIndex() > 0 ? cityCombo.getSelectedItem() : null;
        cityCombo.removeAllItems();
        cityCombo.addItem(t("movies.allCities"));
        try {
            for (String city : cinemaDAO.findAllCities()) {
                cityCombo.addItem(city);
            }
        } catch (SQLException ignored) {}
        if (prev != null) {
            cityCombo.setSelectedItem(prev);
        }
        updatingCombos = false;
    }

    private void refreshMovieCards() {
        listContainer.removeAll();
        String query = searchField.getText();
        String selectedCity = (cityCombo.getSelectedIndex() > 0) ? (String) cityCombo.getSelectedItem() : null;

        try {
            List<Movie> movies = movieDAO.search(query, statusFilter);
            int shown = 0;
            for (Movie m : movies) {
                List<Showtime> showtimes = showtimeDAO.findFiltered(m.getId(), selectedCity, null, false);
                // If user picked a specific city AND wants Now Showing films (or Ardahan), skip films with 0 showtimes in that city
                if (selectedCity != null && (m.isNowShowing() || selectedCity.toLowerCase(Locale.forLanguageTag("tr")).contains("ardahan")) && showtimes.isEmpty()) {
                    continue;
                }
                listContainer.add(buildMovieRowCard(m, showtimes));
                listContainer.add(Box.createVerticalStrut(12));
                shown++;
            }
            if (shown == 0) {
                UIFactory.GlassCard emptyCard = new UIFactory.GlassCard(new FlowLayout(FlowLayout.CENTER, 12, 34), 16);
                emptyCard.setAlignmentX(Component.LEFT_ALIGNMENT);
                emptyCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 108));
                emptyCard.add(UIFactory.createLabel(t("movies.noMovies"), Font.ITALIC, 15, theme().textSecondary));
                listContainer.add(emptyCard);
            }
        } catch (SQLException ex) {
            listContainer.add(UIFactory.createLabel("SQL Error: " + ex.getMessage(), Font.BOLD, 14, AppTheme.DANGER));
        }

        listContainer.revalidate();
        listContainer.repaint();
    }

    private JPanel buildMovieRowCard(Movie m, List<Showtime> showtimes) {
        UIFactory.GlassCard card = new UIFactory.GlassCard(new BorderLayout(16, 0), 18);
        card.setHoverable(true);
        card.setBorder(new EmptyBorder(14, 16, 14, 16));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 232));

        JLabel poster = new JLabel(ImageUtil.getRoundedIcon(m.getPosterPath(), 126, 186, 14));
        card.add(poster, BorderLayout.WEST);

        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));

        JPanel topRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        topRow.setOpaque(false);
        topRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        topRow.add(new UIFactory.BadgeLabel(
                m.isNowShowing() ? t("movies.nowShowing") : t("movies.comingSoon"),
                m.isNowShowing() ? AppTheme.SUCCESS : theme().primaryAccent,
                m.isNowShowing() ? new Color(10, 28, 16) : Color.WHITE
        ));
        topRow.add(new UIFactory.BadgeLabel("★ " + m.getDisplayRating() + " / 10", theme().goldAccent, new Color(24, 14, 4)));
        if (m.isViral()) {
            topRow.add(new UIFactory.BadgeLabel("🔥 VIRAL", AppTheme.DANGER, Color.WHITE));
        }

        JLabel titleLbl = UIFactory.createTitleLabel(m.getTitle(), 21, theme().textPrimary);
        titleLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel metaLbl = UIFactory.createLabel(
                m.getGenre() + "  •  " + m.getDurationMinutes() + " " + t("home.minutes")
                        + "  •  " + t("movies.releaseDate") + ": " + m.getReleaseDate(),
                Font.PLAIN, 12, theme().textSecondary);
        metaLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        String shortDesc = m.getDescription().length() > 175 ? m.getDescription().substring(0, 172) + "..." : m.getDescription();
        JTextArea descLbl = UIFactory.createWrappingText(shortDesc, 13, new Color(220, 224, 240));
        descLbl.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));

        // Quick Showtime Chips right on the movie card!
        JPanel showtimeRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        showtimeRow.setOpaque(false);
        showtimeRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        if (!m.isNowShowing()) {
            showtimeRow.add(UIFactory.createLabel("🗓 " + t("movies.comingSoonNotice"), Font.ITALIC, 12, theme().goldAccent));
        } else if (showtimes.isEmpty()) {
            showtimeRow.add(UIFactory.createLabel(t("movies.noShowtimes"), Font.ITALIC, 12, theme().textSecondary));
        } else {
            int maxChips = Math.min(showtimes.size(), 3);
            for (int i = 0; i < maxChips; i++) {
                Showtime st = showtimes.get(i);
                String chipText = String.format("%s %s • %s (%d)",
                        st.getCity(), st.getShowTime(), st.getHallType(), st.getAvailableSeatsCount());
                UIFactory.RoundedButton chip = new UIFactory.RoundedButton(
                        chipText,
                        st.isSoldOut() ? UIFactory.RoundedButton.Style.DANGER : UIFactory.RoundedButton.Style.SECONDARY,
                        12);
                chip.setFont(UIFactory.font(Font.BOLD, 11));
                chip.setMargin(new Insets(4, 10, 4, 10));
                chip.setToolTipText(st.getCinemaName() + " - " + st.getHallName() + " | " + st.getShowDate() + " " + st.getShowTime());
                chip.setEnabled(!st.isSoldOut());
                chip.addActionListener(e -> {
                    SeatSelectionDialog dlg = new SeatSelectionDialog(SwingUtilities.getWindowAncestor(this), st);
                    dlg.setVisible(true);
                    if (dlg.isPurchased()) refreshMovieCards();
                });
                showtimeRow.add(chip);
            }
            if (showtimes.size() > maxChips) {
                showtimeRow.add(UIFactory.createLabel("+" + (showtimes.size() - maxChips) + " ...", Font.BOLD, 12, theme().goldAccent));
            }
        }

        center.add(topRow);
        center.add(Box.createVerticalStrut(5));
        center.add(titleLbl);
        center.add(Box.createVerticalStrut(2));
        center.add(metaLbl);
        center.add(Box.createVerticalStrut(6));
        center.add(descLbl);
        center.add(Box.createVerticalGlue());
        center.add(showtimeRow);
        card.add(center, BorderLayout.CENTER);

        // Right Action Stack
        JPanel rightCol = new JPanel();
        rightCol.setOpaque(false);
        rightCol.setLayout(new BoxLayout(rightCol, BoxLayout.Y_AXIS));
        rightCol.setPreferredSize(new Dimension(176, 186));

        UIFactory.RoundedButton ticketBtn = new UIFactory.RoundedButton(
                m.isNowShowing() ? "🎟 " + t("home.buyTicket") : "🎬 " + t("home.details"),
                UIFactory.RoundedButton.Style.GOLD, 16);
        ticketBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        ticketBtn.setMaximumSize(new Dimension(172, 36));
        ticketBtn.addActionListener(e -> openDetail(m));

        UIFactory.RoundedButton reviewsBtn = new UIFactory.RoundedButton("💬 " + t("home.details"), UIFactory.RoundedButton.Style.PRIMARY, 16);
        reviewsBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        reviewsBtn.setMaximumSize(new Dimension(172, 35));
        reviewsBtn.addActionListener(e -> openDetail(m));

        boolean isSaved = isMovieSaved(m.getId());
        UIFactory.RoundedButton saveBtn = new UIFactory.RoundedButton(
                isSaved ? "♥ " + t("home.saved") : "♡ " + t("home.save"),
                isSaved ? UIFactory.RoundedButton.Style.PRIMARY : UIFactory.RoundedButton.Style.SECONDARY, 16);
        saveBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        saveBtn.setMaximumSize(new Dimension(172, 35));
        saveBtn.addActionListener(e -> toggleSave(m));

        JLabel statsLbl = UIFactory.createLabel(
                String.format("🎟 %d  •  💬 %d  •  ♥ %d", m.getTicketCount(), m.getReviewCount(), m.getSavedCount()),
                Font.BOLD, 11, theme().textSecondary);
        statsLbl.setAlignmentX(Component.CENTER_ALIGNMENT);

        rightCol.add(Box.createVerticalGlue());
        rightCol.add(ticketBtn);
        rightCol.add(Box.createVerticalStrut(8));
        rightCol.add(reviewsBtn);
        rightCol.add(Box.createVerticalStrut(8));
        rightCol.add(saveBtn);
        rightCol.add(Box.createVerticalStrut(10));
        rightCol.add(statsLbl);
        rightCol.add(Box.createVerticalGlue());

        card.add(rightCol, BorderLayout.EAST);
        return card;
    }

    private boolean isMovieSaved(int movieId) {
        AbstractUser u = SessionManager.getInstance().getCurrentUser();
        if (u == null) return false;
        try { return savedMovieDAO.isSaved(u.getId(), movieId); } catch (SQLException e) { return false; }
    }

    private void toggleSave(Movie m) {
        AbstractUser u = SessionManager.getInstance().getCurrentUser();
        if (u == null) {
            JOptionPane.showMessageDialog(this, t("detail.loginToSave"), t("app.title"), JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            savedMovieDAO.toggleSave(u.getId(), m.getId());
            refreshMovieCards();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "SQL Error: " + ex.getMessage());
        }
    }

    private void openDetail(Movie m) {
        MovieDetailDialog dlg = new MovieDetailDialog(SwingUtilities.getWindowAncestor(this), m, this::refreshMovieCards);
        dlg.setVisible(true);
    }

    private String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    @Override
    protected void applyTheme(AppTheme theme) {
        UIFactory.styleInput(searchField);
        UIFactory.styleComboBox(cityCombo);
        refreshMovieCards();
    }

    @Override
    protected void applyLanguage() {
        headerTitle.setText("🎬  " + t("movies.title"));
        btnAll.setText(t("movies.all"));
        btnNow.setText(t("movies.nowShowing"));
        btnSoon.setText(t("movies.comingSoon"));
        cityLbl.setText(t("movies.cityFilter"));
        searchField.setToolTipText(t("movies.searchPlaceholder"));
        searchField.setPlaceholder(t("movies.searchPlaceholder"));
        reloadCities();
        updateStatusButtons();
        refreshMovieCards();
    }
}