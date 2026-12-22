package com.leonidascineland.ui.admin;

import com.leonidascineland.db.CinemaDAO;
import com.leonidascineland.db.DatabaseManager;
import com.leonidascineland.db.HallDAO;
import com.leonidascineland.db.HallPhotoDAO;
import com.leonidascineland.model.Cinema;
import com.leonidascineland.model.Hall;
import com.leonidascineland.model.HallPhoto;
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
import java.util.List;

/**
 * Admin Tab 2:
 * - Left: Fixed Cinema Locations (Read-Only / Locked — no adding or deleting cinemas)
 *         + Hall Interior Photo Gallery Manager (upload & delete interior photos per hall)
 * - Right: Manage Screening Halls (Add/Delete halls inside fixed cinemas)
 */
public class AdminCinemasHallsTab extends ThemedPanel {
    private final CinemaDAO cinemaDAO = new CinemaDAO();
    private final HallDAO hallDAO = new HallDAO();
    private final HallPhotoDAO hallPhotoDAO = new HallPhotoDAO();
    private final Runnable onDataMutated;

    private DefaultTableModel cinemasModel;
    private JTable cinemasTable;

    private JComboBox<Hall> photoHallCombo;
    private JPanel hallPhotosStrip;
    private boolean updatingCombos = false;

    private JComboBox<Cinema> hallCinemaCombo;
    private JTextField hallNameField;
    private JComboBox<String> hallTypeCombo;
    private JSpinner rowsSpinner;
    private JSpinner colsSpinner;
    private DefaultTableModel hallsModel;
    private JTable hallsTable;

    public AdminCinemasHallsTab(Runnable onDataMutated) {
        this.onDataMutated = onDataMutated;
        setLayout(new BorderLayout());
        buildUI();
        refreshData();
    }

    private void buildUI() {
        removeAll();
        JPanel split = new JPanel(new GridLayout(1, 2, 16, 0));
        split.setOpaque(false);
        split.setBorder(new EmptyBorder(10, 4, 6, 4));

        split.add(buildLeftFixedCinemasAndPhotosColumn());
        split.add(buildRightHallsColumn());

        add(split, BorderLayout.CENTER);
    }

    private JPanel buildLeftFixedCinemasAndPhotosColumn() {
        JPanel col = new JPanel(new BorderLayout(0, 12));
        col.setOpaque(false);

        // 1. Read-Only Fixed Cinemas Card (LOCKED — no add/delete)
        UIFactory.GlassCard fixedCard = new UIFactory.GlassCard(new BorderLayout(0, 8), 16);
        fixedCard.setBorder(new EmptyBorder(12, 14, 12, 14));

        JPanel head = new JPanel(new BorderLayout(0, 4));
        head.setOpaque(false);
        head.add(UIFactory.createHeaderLabel("🔒  " + t("admin.fixedCinemasTitle"), 15, theme().goldAccent), BorderLayout.NORTH);
        JTextArea lockNote = UIFactory.createWrappingText(t("admin.fixedCinemasNotice"), 12, theme().textSecondary);
        head.add(lockNote, BorderLayout.SOUTH);
        fixedCard.add(head, BorderLayout.NORTH);

        cinemasModel = new DefaultTableModel(new String[]{
                t("col.id"), t("col.city"), t("col.cinema"), t("col.hallsCount"), t("col.totalSeats")
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        cinemasTable = new JTable(cinemasModel);
        UIFactory.styleTable(cinemasTable);
        cinemasTable.getColumnModel().getColumn(0).setPreferredWidth(34);
        cinemasTable.getColumnModel().getColumn(1).setPreferredWidth(84);
        cinemasTable.getColumnModel().getColumn(2).setPreferredWidth(275);
        cinemasTable.getColumnModel().getColumn(3).setPreferredWidth(64);
        cinemasTable.getColumnModel().getColumn(4).setPreferredWidth(86);
        fixedCard.add(UIFactory.createDarkScrollPane(cinemasTable), BorderLayout.CENTER);

        col.add(fixedCard, BorderLayout.CENTER);

        // 2. Hall Interior Photos Upload & Gallery Manager Card
        UIFactory.GlassCard photoCard = new UIFactory.GlassCard(new BorderLayout(0, 8), 16);
        photoCard.setBorder(new EmptyBorder(12, 14, 12, 14));
        photoCard.setPreferredSize(new Dimension(0, 238));

        JPanel photoTop = new JPanel(new BorderLayout(8, 6));
        photoTop.setOpaque(false);
        photoTop.add(UIFactory.createHeaderLabel("📷  " + t("admin.hallPhotosSection"), 15, theme().goldAccent), BorderLayout.NORTH);

        JPanel selectorRow = new JPanel(new BorderLayout(8, 0));
        selectorRow.setOpaque(false);
        photoHallCombo = UIFactory.createComboBox();
        photoHallCombo.addActionListener(e -> {
            if (!updatingCombos) reloadSelectedHallPhotos();
        });
        UIFactory.RoundedButton addPhotoBtn = new UIFactory.RoundedButton("＋ " + t("admin.addHallPhotoBtn"), UIFactory.RoundedButton.Style.GOLD, 14);
        addPhotoBtn.setFont(UIFactory.headerFont(Font.BOLD, 11));
        addPhotoBtn.addActionListener(e -> uploadHallPhoto());

        selectorRow.add(photoHallCombo, BorderLayout.CENTER);
        selectorRow.add(addPhotoBtn, BorderLayout.EAST);
        photoTop.add(selectorRow, BorderLayout.SOUTH);
        photoCard.add(photoTop, BorderLayout.NORTH);

        hallPhotosStrip = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        hallPhotosStrip.setOpaque(false);
        JScrollPane stripScroll = UIFactory.createDarkScrollPane(hallPhotosStrip);
        stripScroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER);
        photoCard.add(stripScroll, BorderLayout.CENTER);

        col.add(photoCard, BorderLayout.SOUTH);
        return col;
    }

    private JPanel buildRightHallsColumn() {
        JPanel col = new JPanel(new BorderLayout(0, 12));
        col.setOpaque(false);

        UIFactory.GlassCard formCard = new UIFactory.GlassCard(new BorderLayout(0, 8), 16);
        formCard.setBorder(new EmptyBorder(12, 14, 12, 14));
        formCard.add(UIFactory.createHeaderLabel("🎭  " + t("admin.addHall"), 15, theme().goldAccent), BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(4, 4, 4, 4);

        hallCinemaCombo = UIFactory.createComboBox();
        hallNameField = UIFactory.createTextField(14);
        hallTypeCombo = UIFactory.createComboBox();
        hallTypeCombo.addItem("IMAX");
        hallTypeCombo.addItem("VIP");
        hallTypeCombo.addItem("3D");
        hallTypeCombo.addItem("2D");

        rowsSpinner = new JSpinner(new SpinnerNumberModel(7, 3, 15, 1));
        colsSpinner = new JSpinner(new SpinnerNumberModel(10, 4, 18, 1));

        addPair(grid, g, 0, t("admin.selectCinema"), hallCinemaCombo);
        addPair(grid, g, 1, t("admin.hallName"), hallNameField);
        addPair(grid, g, 2, t("admin.hallType"), hallTypeCombo);

        g.gridy = 3; g.gridx = 0; g.weightx = 0;
        grid.add(UIFactory.createLabel(t("admin.hallRows") + " / " + t("admin.hallCols"), Font.BOLD, 11, theme().textSecondary), g);
        JPanel dimRow = new JPanel(new GridLayout(1, 2, 8, 0));
        dimRow.setOpaque(false);
        dimRow.add(rowsSpinner);
        dimRow.add(colsSpinner);
        g.gridx = 1; g.weightx = 1;
        grid.add(dimRow, g);

        formCard.add(grid, BorderLayout.CENTER);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        UIFactory.RoundedButton saveBtn = new UIFactory.RoundedButton("＋ " + t("admin.saveHallBtn"), UIFactory.RoundedButton.Style.PRIMARY);
        saveBtn.addActionListener(e -> saveHall());
        btns.add(saveBtn);
        formCard.add(btns, BorderLayout.SOUTH);

        col.add(formCard, BorderLayout.NORTH);

        UIFactory.GlassCard tableCard = new UIFactory.GlassCard(new BorderLayout(0, 8), 16);
        tableCard.setBorder(new EmptyBorder(10, 12, 10, 12));

        hallsModel = new DefaultTableModel(new String[]{
                t("col.id"), t("col.city"), t("col.cinema"), t("col.hall"), t("col.type"), t("col.capacity"), t("col.photos")
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        hallsTable = new JTable(hallsModel);
        UIFactory.styleTable(hallsTable);
        // Clicking a hall row selects that hall in the interior photo manager
        hallsTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && hallsTable.getSelectedRow() >= 0) {
                int hallId = (int) hallsModel.getValueAt(hallsTable.getSelectedRow(), 0);
                selectPhotoComboByHallId(hallId);
            }
        });
        tableCard.add(UIFactory.createDarkScrollPane(hallsTable), BorderLayout.CENTER);

        JPanel delBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        delBar.setOpaque(false);
        UIFactory.RoundedButton delBtn = new UIFactory.RoundedButton("🗑 " + t("admin.deleteHallBtn"), UIFactory.RoundedButton.Style.DANGER, 14);
        delBtn.addActionListener(e -> deleteSelectedHall());
        delBar.add(delBtn);
        tableCard.add(delBar, BorderLayout.SOUTH);

        col.add(tableCard, BorderLayout.CENTER);
        return col;
    }

    private void addPair(JPanel panel, GridBagConstraints g, int row, String label, Component field) {
        g.gridy = row; g.gridx = 0; g.weightx = 0;
        panel.add(UIFactory.createLabel(label, Font.BOLD, 11, theme().textSecondary), g);
        g.gridx = 1; g.weightx = 1;
        panel.add(field, g);
    }

    private void selectPhotoComboByHallId(int hallId) {
        for (int i = 0; i < photoHallCombo.getItemCount(); i++) {
            Hall item = photoHallCombo.getItemAt(i);
            if (item != null && item.getId() == hallId) {
                photoHallCombo.setSelectedIndex(i);
                return;
            }
        }
    }

    private void uploadHallPhoto() {
        Hall hall = (Hall) photoHallCombo.getSelectedItem();
        if (hall == null) {
            JOptionPane.showMessageDialog(this, t("admin.selectHallFirst"), t("app.title"), JOptionPane.WARNING_MESSAGE);
            return;
        }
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
                    String savedPath = ImageUtil.copyUploadedImage(f, "halls");
                    hallPhotoDAO.save(new HallPhoto(0, hall.getId(), savedPath, caption.trim(), ""));
                }
                refreshData();
                selectPhotoComboByHallId(hall.getId());
                if (onDataMutated != null) onDataMutated.run();
                JOptionPane.showMessageDialog(this, t("admin.hallPhotoAdded"), t("app.title"), JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(), t("app.title"), JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void reloadSelectedHallPhotos() {
        hallPhotosStrip.removeAll();
        Hall hall = (Hall) photoHallCombo.getSelectedItem();
        if (hall == null) {
            hallPhotosStrip.revalidate();
            hallPhotosStrip.repaint();
            return;
        }
        try {
            List<HallPhoto> photos = hallPhotoDAO.findByHallId(hall.getId());
            if (photos.isEmpty()) {
                hallPhotosStrip.add(UIFactory.createLabel(t("halls.noPhotos"), Font.ITALIC, 12, theme().textSecondary));
            } else {
                for (HallPhoto hp : photos) {
                    JPanel tile = new JPanel(new BorderLayout(0, 4));
                    tile.setOpaque(false);
                    JLabel thumb = new JLabel(ImageUtil.getRoundedIcon(hp.getPhotoPath(), 124, 78, 8));
                    thumb.setToolTipText(hp.getCaption().isBlank() ? hall.getName() : hp.getCaption());
                    thumb.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                    thumb.addMouseListener(new java.awt.event.MouseAdapter() {
                        @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                            UIFactory.showPhotoLightbox(SwingUtilities.getWindowAncestor(AdminCinemasHallsTab.this),
                                    hp.getPhotoPath(), hall.getName(), hp.getCaption());
                        }
                    });
                    tile.add(thumb, BorderLayout.CENTER);

                    UIFactory.RoundedButton rm = new UIFactory.RoundedButton("✕ " + t("admin.deletePhotoBtn"), UIFactory.RoundedButton.Style.DANGER, 10);
                    rm.setFont(UIFactory.headerFont(Font.BOLD, 10));
                    rm.setMargin(new Insets(3, 6, 3, 6));
                    rm.addActionListener(e -> {
                        try {
                            hallPhotoDAO.deleteById(hp.getId());
                            refreshData();
                            selectPhotoComboByHallId(hall.getId());
                            if (onDataMutated != null) onDataMutated.run();
                        } catch (SQLException ex) {
                            JOptionPane.showMessageDialog(this, "SQL Error: " + ex.getMessage());
                        }
                    });
                    tile.add(rm, BorderLayout.SOUTH);
                    hallPhotosStrip.add(tile);
                }
            }
        } catch (SQLException ex) {
            hallPhotosStrip.add(UIFactory.createLabel("SQL Error: " + ex.getMessage(), Font.PLAIN, 12, AppTheme.DANGER));
        }
        hallPhotosStrip.revalidate();
        hallPhotosStrip.repaint();
    }

    private void saveHall() {
        Cinema cinema = (Cinema) hallCinemaCombo.getSelectedItem();
        String name = hallNameField.getText().trim();
        if (cinema == null || name.isEmpty()) {
            JOptionPane.showMessageDialog(this, t("account.fillFields"), t("app.title"), JOptionPane.WARNING_MESSAGE);
            return;
        }
        int rows = (int) rowsSpinner.getValue();
        int cols = (int) colsSpinner.getValue();
        String type = (String) hallTypeCombo.getSelectedItem();
        try {
            int newHallId = hallDAO.save(new Hall(0, cinema.getId(), name, rows, cols, type));
            if (newHallId > 0) {
                int existingCount = hallDAO.findByCinemaId(cinema.getId()).size();
                String[] defaultPhoto = DatabaseManager.resolveDefaultPhotoForHall(name, type, rows * cols, existingCount);
                hallPhotoDAO.save(new HallPhoto(0, newHallId, defaultPhoto[0], defaultPhoto[1], ""));
            }
            hallNameField.setText("");
            refreshData();
            if (onDataMutated != null) onDataMutated.run();
            JOptionPane.showMessageDialog(this, t("admin.hallSaved"), t("app.title"), JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "SQL Error: " + ex.getMessage());
        }
    }

    private void deleteSelectedHall() {
        int r = hallsTable.getSelectedRow();
        if (r < 0) return;
        int id = (int) hallsModel.getValueAt(r, 0);
        try {
            hallDAO.deleteById(id);
            refreshData();
            if (onDataMutated != null) onDataMutated.run();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "SQL Error: " + ex.getMessage());
        }
    }

    @Override
    public void refreshData() {
        updatingCombos = true;
        Hall prevPhotoHall = (Hall) photoHallCombo.getSelectedItem();
        int prevPhotoHallId = prevPhotoHall != null ? prevPhotoHall.getId() : -1;
        try {
            cinemasModel.setRowCount(0);
            hallCinemaCombo.removeAllItems();
            List<Cinema> cinemas = cinemaDAO.findAll();
            for (Cinema c : cinemas) {
                List<Hall> cHalls = hallDAO.findByCinemaId(c.getId());
                int seats = 0;
                for (Hall h : cHalls) seats += h.getCapacity();
                cinemasModel.addRow(new Object[]{ c.getId(), c.getCity(), c.getName(), cHalls.size(), seats });
                hallCinemaCombo.addItem(c);
            }

            hallsModel.setRowCount(0);
            photoHallCombo.removeAllItems();
            Hall toSelect = null;
            for (Hall h : hallDAO.findAll()) {
                int photoCount = hallPhotoDAO.findByHallId(h.getId()).size();
                hallsModel.addRow(new Object[]{
                        h.getId(), h.getCity(), h.getCinemaName(), h.getName(),
                        h.getHallType(), h.getRowsCount() + "×" + h.getColsCount() + " (" + h.getCapacity() + ")",
                        photoCount
                });
                photoHallCombo.addItem(h);
                if (h.getId() == prevPhotoHallId) toSelect = h;
            }
            if (toSelect != null) {
                photoHallCombo.setSelectedItem(toSelect);
            }
        } catch (SQLException ignored) {}
        updatingCombos = false;
        reloadSelectedHallPhotos();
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