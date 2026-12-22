package com.leonidascineland.ui.admin;

import com.leonidascineland.db.CinemaDAO;
import com.leonidascineland.db.HallDAO;
import com.leonidascineland.db.MovieDAO;
import com.leonidascineland.db.MoviePhotoDAO;
import com.leonidascineland.db.ShowtimeDAO;
import com.leonidascineland.model.Hall;
import com.leonidascineland.model.Movie;
import com.leonidascineland.model.MoviePhoto;
import com.leonidascineland.model.Showtime;
import com.leonidascineland.theme.AppTheme;
import com.leonidascineland.ui.ThemedPanel;
import com.leonidascineland.ui.UIFactory;
import com.leonidascineland.util.ImageUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Admin Tab 1: Add/Delete Movies (with custom poster image upload) AND
 * Schedule Showtimes by City, Cinema, Hall, Date, Time, and Ticket Price.
 */
public class AdminMoviesShowtimesTab extends ThemedPanel {
    private final MovieDAO movieDAO = new MovieDAO();
    private final MoviePhotoDAO moviePhotoDAO = new MoviePhotoDAO();
    private final CinemaDAO cinemaDAO = new CinemaDAO();
    private final HallDAO hallDAO = new HallDAO();
    private final ShowtimeDAO showtimeDAO = new ShowtimeDAO();
    private final Runnable onDataMutated;
    private JPanel movieStillsStrip;

    // Movie form fields
    private JTextField titleField;
    private JTextField genreField;
    private JTextField durationField;
    private JTextField releaseField;
    private JComboBox<String> statusCombo;
    private JTextField ratingField;
    private JCheckBox viralCheck;
    private JTextArea descArea;
    private JLabel posterPreview;
    private String selectedPosterPath = "resource:/assets/posters/poster_sparta.png";

    // Showtime form fields
    private JComboBox<Movie> stMovieCombo;
    private JComboBox<String> stCityCombo;
    private JComboBox<Hall> stHallCombo;
    private JTextField stDateField;
    private JTextField stTimeField;
    private JTextField stPriceField;
    private boolean updatingCombos = false;

    // Tables
    private DefaultTableModel moviesModel;
    private JTable moviesTable;
    private DefaultTableModel showtimesModel;
    private JTable showtimesTable;

    public AdminMoviesShowtimesTab(Runnable onDataMutated) {
        this.onDataMutated = onDataMutated;
        setLayout(new BorderLayout());
        buildUI();
        refreshData();
    }

    private void buildUI() {
        removeAll();
        JPanel content = new JPanel(new GridLayout(1, 2, 16, 0));
        content.setOpaque(false);
        content.setBorder(new EmptyBorder(10, 4, 6, 4));

        content.add(buildLeftMovieColumn());
        content.add(buildRightShowtimeColumn());

        add(content, BorderLayout.CENTER);
    }

    private JPanel buildLeftMovieColumn() {
        JPanel col = new JPanel(new BorderLayout(0, 12));
        col.setOpaque(false);

        UIFactory.GlassCard formCard = new UIFactory.GlassCard(new BorderLayout(12, 8), 16);
        formCard.setBorder(new EmptyBorder(12, 14, 12, 14));
        formCard.add(UIFactory.createLabel("🎬  " + t("admin.addMovie"), Font.BOLD, 16, theme().goldAccent), BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(3, 4, 3, 4);

        titleField = UIFactory.createTextField(14);
        genreField = UIFactory.createTextField(14);
        durationField = UIFactory.createTextField(6);
        durationField.setText("125");
        releaseField = UIFactory.createTextField(10);
        releaseField.setText(LocalDate.now().toString());
        statusCombo = UIFactory.createComboBox();
        statusCombo.addItem(Movie.STATUS_NOW_SHOWING);
        statusCombo.addItem(Movie.STATUS_COMING_SOON);
        ratingField = UIFactory.createTextField(5);
        ratingField.setText("8.6");
        viralCheck = new JCheckBox(t("admin.movieViral"));
        viralCheck.setOpaque(false);
        viralCheck.setForeground(Color.WHITE);
        viralCheck.setFont(UIFactory.font(Font.BOLD, 12));
        descArea = UIFactory.createTextArea(2, 18);

        int row = 0;
        addPair(grid, g, row++, t("admin.movieTitle"), titleField);
        addPair(grid, g, row++, t("admin.movieGenre"), genreField);

        // Duration + Rating row
        g.gridy = row++; g.gridx = 0; g.weightx = 0;
        grid.add(UIFactory.createLabel(t("admin.movieDuration"), Font.BOLD, 11, theme().textSecondary), g);
        JPanel durRate = new JPanel(new BorderLayout(8, 0));
        durRate.setOpaque(false);
        durationField.setPreferredSize(new Dimension(62, 30));
        ratingField.setPreferredSize(new Dimension(56, 30));
        JPanel ratingPair = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        ratingPair.setOpaque(false);
        ratingPair.add(UIFactory.createLabel("★ (1-10):", Font.BOLD, 11, theme().goldAccent));
        ratingPair.add(ratingField);
        durRate.add(durationField, BorderLayout.CENTER);
        durRate.add(ratingPair, BorderLayout.EAST);
        g.gridx = 1; g.weightx = 1;
        grid.add(durRate, g);

        // Release date + Status row
        g.gridy = row++; g.gridx = 0; g.weightx = 0;
        grid.add(UIFactory.createLabel(t("col.date") + ":", Font.BOLD, 11, theme().textSecondary), g);
        JPanel relStat = new JPanel(new GridLayout(1, 2, 6, 0));
        relStat.setOpaque(false);
        relStat.add(releaseField);
        relStat.add(statusCombo);
        g.gridx = 1; g.weightx = 1;
        grid.add(relStat, g);

        JScrollPane descScroll = new JScrollPane(descArea);
        descScroll.setPreferredSize(new Dimension(200, 48));
        addPair(grid, g, row++, t("admin.movieDesc"), descScroll);

        g.gridy = row++; g.gridx = 0; g.gridwidth = 2; g.weightx = 1;
        grid.add(viralCheck, g);
        g.gridwidth = 1;

        formCard.add(grid, BorderLayout.CENTER);

        // Poster upload panel on East
        JPanel posterBox = new JPanel();
        posterBox.setOpaque(false);
        posterBox.setLayout(new BoxLayout(posterBox, BoxLayout.Y_AXIS));
        posterPreview = new JLabel(ImageUtil.getRoundedIcon(selectedPosterPath, 96, 138, 10));
        posterPreview.setAlignmentX(Component.CENTER_ALIGNMENT);
        UIFactory.RoundedButton browseBtn = new UIFactory.RoundedButton("📷 " + t("admin.browsePoster"), UIFactory.RoundedButton.Style.SECONDARY, 12);
        browseBtn.setFont(UIFactory.font(Font.BOLD, 11));
        browseBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        browseBtn.addActionListener(e -> choosePoster());
        posterBox.add(Box.createVerticalGlue());
        posterBox.add(posterPreview);
        posterBox.add(Box.createVerticalStrut(8));
        posterBox.add(browseBtn);
        posterBox.add(Box.createVerticalGlue());
        formCard.add(posterBox, BorderLayout.EAST);

        // Save Movie button
        JPanel saveBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        saveBar.setOpaque(false);
        UIFactory.RoundedButton saveMovieBtn = new UIFactory.RoundedButton("＋ " + t("admin.saveMovieBtn"), UIFactory.RoundedButton.Style.GOLD);
        saveMovieBtn.addActionListener(e -> saveMovie());
        saveBar.add(saveMovieBtn);
        formCard.add(saveBar, BorderLayout.SOUTH);

        col.add(formCard, BorderLayout.NORTH);

        // Movies SQL Table
        UIFactory.GlassCard tableCard = new UIFactory.GlassCard(new BorderLayout(0, 8), 16);
        tableCard.setBorder(new EmptyBorder(10, 12, 10, 12));

        moviesModel = new DefaultTableModel(new String[]{
                t("col.id"), t("col.title"), t("col.genre"), t("col.status"), t("col.duration"), t("col.photos")
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        moviesTable = new JTable(moviesModel);
        UIFactory.styleTable(moviesTable);
        moviesTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) reloadSelectedMovieStills();
        });
        tableCard.add(UIFactory.createDarkScrollPane(moviesTable), BorderLayout.CENTER);

        // Movie Scene Stills gallery strip + action bar
        JPanel bottomStack = new JPanel(new BorderLayout(0, 6));
        bottomStack.setOpaque(false);

        movieStillsStrip = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        movieStillsStrip.setOpaque(false);
        JScrollPane stillsScroll = UIFactory.createDarkScrollPane(movieStillsStrip);
        stillsScroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER);
        stillsScroll.setPreferredSize(new Dimension(0, 88));
        bottomStack.add(stillsScroll, BorderLayout.CENTER);

        JPanel delBar = new JPanel(new BorderLayout(6, 0));
        delBar.setOpaque(false);
        UIFactory.RoundedButton addStillBtn = new UIFactory.RoundedButton("🖼 " + t("admin.addMovieStillBtn"), UIFactory.RoundedButton.Style.PRIMARY, 14);
        addStillBtn.setFont(UIFactory.headerFont(Font.BOLD, 11));
        addStillBtn.addActionListener(e -> uploadMovieStill());
        UIFactory.RoundedButton delBtn = new UIFactory.RoundedButton("🗑 " + t("admin.deleteMovieBtn"), UIFactory.RoundedButton.Style.DANGER, 14);
        delBtn.addActionListener(e -> deleteSelectedMovie());
        delBar.add(addStillBtn, BorderLayout.WEST);
        delBar.add(delBtn, BorderLayout.EAST);
        bottomStack.add(delBar, BorderLayout.SOUTH);

        tableCard.add(bottomStack, BorderLayout.SOUTH);

        col.add(tableCard, BorderLayout.CENTER);
        return col;
    }

    private JPanel buildRightShowtimeColumn() {
        JPanel col = new JPanel(new BorderLayout(0, 12));
        col.setOpaque(false);

        UIFactory.GlassCard formCard = new UIFactory.GlassCard(new BorderLayout(0, 8), 16);
        formCard.setBorder(new EmptyBorder(12, 14, 12, 14));
        formCard.add(UIFactory.createLabel("🗓  " + t("admin.addShowtime"), Font.BOLD, 16, theme().goldAccent), BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(4, 4, 4, 4);

        stMovieCombo = UIFactory.createComboBox();
        stCityCombo = UIFactory.createComboBox();
        stHallCombo = UIFactory.createComboBox();
        stDateField = UIFactory.createTextField(10);
        stDateField.setText(LocalDate.now().toString());
        stTimeField = UIFactory.createTextField(8);
        stTimeField.setText("20:30");
        stPriceField = UIFactory.createTextField(8);
        stPriceField.setText("250");

        stCityCombo.addActionListener(e -> {
            if (!updatingCombos) reloadHallsForSelectedCity();
        });

        int row = 0;
        addPair(grid, g, row++, t("admin.selectMovie"), stMovieCombo);
        addPair(grid, g, row++, t("admin.selectCity"), stCityCombo);
        addPair(grid, g, row++, t("admin.selectHall"), stHallCombo);

        // Date / Time / Price inline
        g.gridy = row++; g.gridx = 0; g.weightx = 0;
        grid.add(UIFactory.createLabel(t("admin.showDate"), Font.BOLD, 11, theme().textSecondary), g);
        JPanel dtp = new JPanel(new GridLayout(1, 3, 6, 0));
        dtp.setOpaque(false);
        dtp.add(stDateField);
        dtp.add(stTimeField);
        dtp.add(stPriceField);
        g.gridx = 1; g.weightx = 1;
        grid.add(dtp, g);

        g.gridy = row; g.gridx = 1;
        grid.add(UIFactory.createLabel("YYYY-MM-DD   |   HH:MM   |   ₺", Font.ITALIC, 11, theme().textSecondary), g);

        formCard.add(grid, BorderLayout.CENTER);

        JPanel saveBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        saveBar.setOpaque(false);
        UIFactory.RoundedButton addStBtn = new UIFactory.RoundedButton("＋ " + t("admin.saveShowtimeBtn"), UIFactory.RoundedButton.Style.PRIMARY);
        addStBtn.addActionListener(e -> saveShowtime());
        saveBar.add(addStBtn);
        formCard.add(saveBar, BorderLayout.SOUTH);

        col.add(formCard, BorderLayout.NORTH);

        // Showtimes SQL Table
        UIFactory.GlassCard tableCard = new UIFactory.GlassCard(new BorderLayout(0, 8), 16);
        tableCard.setBorder(new EmptyBorder(10, 12, 10, 12));

        showtimesModel = new DefaultTableModel(new String[]{
                t("col.id"), t("col.title"), t("col.city"), t("col.cinema"), t("col.hall"), t("col.date"), t("col.time"), t("col.occupancy")
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        showtimesTable = new JTable(showtimesModel);
        UIFactory.styleTable(showtimesTable);
        tableCard.add(UIFactory.createDarkScrollPane(showtimesTable), BorderLayout.CENTER);

        JPanel delBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        delBar.setOpaque(false);
        UIFactory.RoundedButton delBtn = new UIFactory.RoundedButton("🗑 " + t("admin.deleteShowtimeBtn"), UIFactory.RoundedButton.Style.DANGER, 14);
        delBtn.addActionListener(e -> deleteSelectedShowtime());
        delBar.add(delBtn);
        tableCard.add(delBar, BorderLayout.SOUTH);

        col.add(tableCard, BorderLayout.CENTER);
        return col;
    }

    private void addPair(JPanel panel, GridBagConstraints g, int row, String label, Component field) {
        g.gridy = row;
        g.gridx = 0;
        g.weightx = 0;
        panel.add(UIFactory.createLabel(label, Font.BOLD, 11, theme().textSecondary), g);
        g.gridx = 1;
        g.weightx = 1;
        panel.add(field, g);
    }

    private void choosePoster() {
        JFileChooser fc = new JFileChooser();
        fc.setFileFilter(new FileNameExtensionFilter("Images (PNG, JPG, JPEG)", "png", "jpg", "jpeg"));
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = fc.getSelectedFile();
            try {
                selectedPosterPath = ImageUtil.copyUploadedImage(file, "posters");
                posterPreview.setIcon(ImageUtil.getRoundedIcon(selectedPosterPath, 96, 138, 10));
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error copying image: " + ex.getMessage());
            }
        }
    }

    private void saveMovie() {
        String title = titleField.getText().trim();
        String genre = genreField.getText().trim();
        String desc = descArea.getText().trim();
        String release = releaseField.getText().trim();
        if (title.isEmpty() || genre.isEmpty() || desc.isEmpty() || release.isEmpty()) {
            JOptionPane.showMessageDialog(this, t("account.fillFields"), t("app.title"), JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            int duration = Integer.parseInt(durationField.getText().trim());
            double rating = Double.parseDouble(ratingField.getText().trim());
            Movie m = new Movie(0, title, desc, genre, duration, release,
                    (String) statusCombo.getSelectedItem(), selectedPosterPath, viralCheck.isSelected(), rating, "");
            movieDAO.save(m);
            titleField.setText("");
            genreField.setText("");
            descArea.setText("");
            viralCheck.setSelected(false);
            refreshData();
            if (onDataMutated != null) onDataMutated.run();
            JOptionPane.showMessageDialog(this, t("admin.movieSaved"), t("app.title"), JOptionPane.INFORMATION_MESSAGE);
        } catch (NumberFormatException nfe) {
            JOptionPane.showMessageDialog(this, "Invalid duration or rating number!", t("app.title"), JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "SQL Error: " + ex.getMessage(), t("app.title"), JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deleteSelectedMovie() {
        int r = moviesTable.getSelectedRow();
        if (r < 0) return;
        int id = (int) moviesModel.getValueAt(r, 0);
        try {
            movieDAO.deleteById(id);
            refreshData();
            if (onDataMutated != null) onDataMutated.run();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "SQL Error: " + ex.getMessage());
        }
    }

    private void uploadMovieStill() {
        int r = moviesTable.getSelectedRow();
        if (r < 0) {
            JOptionPane.showMessageDialog(this, t("admin.selectMovieFirst"), t("app.title"), JOptionPane.WARNING_MESSAGE);
            return;
        }
        int movieId = (int) moviesModel.getValueAt(r, 0);
        JFileChooser fc = new JFileChooser();
        fc.setMultiSelectionEnabled(true);
        fc.setFileFilter(new FileNameExtensionFilter("Images (PNG, JPG, JPEG)", "png", "jpg", "jpeg"));
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File[] chosen = fc.getSelectedFiles();
            if (chosen == null || chosen.length == 0) {
                File single = fc.getSelectedFile();
                if (single != null) chosen = new File[]{ single };
            }
            if (chosen == null || chosen.length == 0) return;

            String caption = JOptionPane.showInputDialog(this, t("admin.photoCaptionPrompt"), "");
            if (caption == null) caption = "";

            try {
                for (File f : chosen) {
                    String savedPath = ImageUtil.copyUploadedImage(f, "movie_stills");
                    moviePhotoDAO.save(new MoviePhoto(0, movieId, savedPath, caption.trim(), ""));
                }
                refreshData();
                selectMovieRowById(movieId);
                if (onDataMutated != null) onDataMutated.run();
                JOptionPane.showMessageDialog(this, t("admin.movieStillAdded"), t("app.title"), JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(), t("app.title"), JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void selectMovieRowById(int movieId) {
        for (int i = 0; i < moviesModel.getRowCount(); i++) {
            if (((int) moviesModel.getValueAt(i, 0)) == movieId) {
                moviesTable.setRowSelectionInterval(i, i);
                return;
            }
        }
    }

    private void reloadSelectedMovieStills() {
        if (movieStillsStrip == null) return;
        movieStillsStrip.removeAll();
        int r = moviesTable.getSelectedRow();
        if (r < 0) {
            movieStillsStrip.add(UIFactory.createLabel("🖼  " + t("admin.movieStillsSection") + " — " + t("admin.selectMovieFirst"),
                    Font.ITALIC, 11, theme().textSecondary));
            movieStillsStrip.revalidate();
            movieStillsStrip.repaint();
            return;
        }
        int movieId = (int) moviesModel.getValueAt(r, 0);
        String movieTitle = String.valueOf(moviesModel.getValueAt(r, 1));
        try {
            List<MoviePhoto> stills = moviePhotoDAO.findByMovieId(movieId);
            if (stills.isEmpty()) {
                movieStillsStrip.add(UIFactory.createLabel(t("detail.noStills"), Font.ITALIC, 11, theme().textSecondary));
            } else {
                for (MoviePhoto mp : stills) {
                    JPanel tile = new JPanel(new BorderLayout(0, 2));
                    tile.setOpaque(false);
                    JLabel thumb = new JLabel(ImageUtil.getRoundedIcon(mp.getPhotoPath(), 88, 52, 6));
                    thumb.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                    thumb.addMouseListener(new java.awt.event.MouseAdapter() {
                        @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                            UIFactory.showPhotoLightbox(SwingUtilities.getWindowAncestor(AdminMoviesShowtimesTab.this),
                                    mp.getPhotoPath(), movieTitle, mp.getCaption());
                        }
                    });
                    tile.add(thumb, BorderLayout.CENTER);
                    UIFactory.RoundedButton rm = new UIFactory.RoundedButton("✕", UIFactory.RoundedButton.Style.DANGER, 8);
                    rm.setFont(UIFactory.headerFont(Font.BOLD, 9));
                    rm.setMargin(new Insets(1, 5, 1, 5));
                    rm.addActionListener(e -> {
                        try {
                            moviePhotoDAO.deleteById(mp.getId());
                            refreshData();
                            selectMovieRowById(movieId);
                            if (onDataMutated != null) onDataMutated.run();
                        } catch (SQLException ex) {
                            JOptionPane.showMessageDialog(this, "SQL Error: " + ex.getMessage());
                        }
                    });
                    tile.add(rm, BorderLayout.SOUTH);
                    movieStillsStrip.add(tile);
                }
            }
        } catch (SQLException ex) {
            movieStillsStrip.add(UIFactory.createLabel("SQL Error: " + ex.getMessage(), Font.PLAIN, 11, AppTheme.DANGER));
        }
        movieStillsStrip.revalidate();
        movieStillsStrip.repaint();
    }

    private void saveShowtime() {
        Movie movie = (Movie) stMovieCombo.getSelectedItem();
        Hall hall = (Hall) stHallCombo.getSelectedItem();
        String date = stDateField.getText().trim();
        String time = stTimeField.getText().trim();
        if (movie == null || hall == null || date.isEmpty() || time.isEmpty()) {
            JOptionPane.showMessageDialog(this, t("account.fillFields"), t("app.title"), JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            double price = Double.parseDouble(stPriceField.getText().trim());
            Showtime st = new Showtime();
            st.setMovieId(movie.getId());
            st.setHallId(hall.getId());
            st.setShowDate(date);
            st.setShowTime(time);
            st.setTicketPrice(price);
            showtimeDAO.save(st);
            refreshData();
            if (onDataMutated != null) onDataMutated.run();
            JOptionPane.showMessageDialog(this, t("admin.showtimeSaved"), t("app.title"), JOptionPane.INFORMATION_MESSAGE);
        } catch (NumberFormatException nfe) {
            JOptionPane.showMessageDialog(this, "Invalid ticket price!", t("app.title"), JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "SQL Error: " + ex.getMessage(), t("app.title"), JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deleteSelectedShowtime() {
        int r = showtimesTable.getSelectedRow();
        if (r < 0) return;
        int id = (int) showtimesModel.getValueAt(r, 0);
        try {
            showtimeDAO.deleteById(id);
            refreshData();
            if (onDataMutated != null) onDataMutated.run();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "SQL Error: " + ex.getMessage());
        }
    }

    @Override
    public void refreshData() {
        updatingCombos = true;
        try {
            moviesModel.setRowCount(0);
            stMovieCombo.removeAllItems();
            List<Movie> movies = movieDAO.findAll();
            for (Movie m : movies) {
                int stillCount = moviePhotoDAO.findByMovieId(m.getId()).size();
                moviesModel.addRow(new Object[]{
                        m.getId(), m.getTitle(), m.getGenre(),
                        m.isNowShowing() ? t("movies.nowShowing") : t("movies.comingSoon"),
                        m.getDurationMinutes() + " " + t("home.minutes"),
                        stillCount
                });
                stMovieCombo.addItem(m);
            }

            stCityCombo.removeAllItems();
            stCityCombo.addItem(t("movies.allCities"));
            for (String city : cinemaDAO.findAllCities()) {
                stCityCombo.addItem(city);
            }
            reloadHallsForSelectedCity();

            showtimesModel.setRowCount(0);
            for (Showtime st : showtimeDAO.findAll()) {
                showtimesModel.addRow(new Object[]{
                        st.getId(), st.getMovieTitle(), st.getCity(), st.getCinemaName(),
                        st.getHallName(), st.getShowDate(), st.getShowTime(),
                        st.getBookedSeatsCount() + "/" + st.getTotalSeats()
                });
            }
        } catch (SQLException ignored) {}
        updatingCombos = false;
        reloadSelectedMovieStills();
    }

    private void reloadHallsForSelectedCity() {
        stHallCombo.removeAllItems();
        String chosenCity = (stCityCombo.getSelectedIndex() > 0) ? (String) stCityCombo.getSelectedItem() : null;
        try {
            for (Hall h : hallDAO.findAll()) {
                if (chosenCity == null || chosenCity.equals(h.getCity())) {
                    stHallCombo.addItem(h);
                }
            }
        } catch (SQLException ignored) {}
    }

    @Override
    protected void applyTheme(AppTheme theme) {
        buildUI();
        refreshData();
    }

    @Override
    protected void applyLanguage() {
        buildUI();
        refreshData();
    }
}