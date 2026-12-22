package com.leonidascineland.ui.admin;

import com.leonidascineland.db.MovieDAO;
import com.leonidascineland.db.ShowtimeDAO;
import com.leonidascineland.db.TicketDAO;
import com.leonidascineland.model.Showtime;
import com.leonidascineland.model.Ticket;
import com.leonidascineland.theme.AppTheme;
import com.leonidascineland.ui.ThemedPanel;
import com.leonidascineland.ui.UIFactory;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * Admin Tab 3: Live KPI Analytics + Interactive Seat Occupancy Map (shows exactly WHO bought
 * which seat in each showtime) + Full SQL Bookings Table.
 */
public class AdminOccupancyTab extends ThemedPanel {
    private final TicketDAO ticketDAO = new TicketDAO();
    private final ShowtimeDAO showtimeDAO = new ShowtimeDAO();
    private final MovieDAO movieDAO = new MovieDAO();

    private JLabel kpiTicketsVal;
    private JLabel kpiRevenueVal;
    private JLabel kpiShowtimesVal;
    private JLabel kpiMoviesVal;

    private JComboBox<Showtime> showtimeCombo;
    private JPanel seatMapContainer;
    private JLabel seatOwnerInfoLabel;
    private DefaultTableModel bookingsModel;
    private boolean updatingCombo = false;

    public AdminOccupancyTab() {
        setLayout(new BorderLayout(0, 10));
        buildUI();
        refreshData();
    }

    private void buildUI() {
        removeAll();
        setBorder(new EmptyBorder(8, 4, 6, 4));

        // 1. Top KPI Row
        JPanel kpiRow = new JPanel(new GridLayout(1, 4, 12, 0));
        kpiRow.setOpaque(false);
        kpiRow.setPreferredSize(new Dimension(0, 74));

        kpiTicketsVal = UIFactory.createLabel("0", Font.BOLD, 24, theme().goldAccent);
        kpiRevenueVal = UIFactory.createLabel("0 ₺", Font.BOLD, 24, AppTheme.SUCCESS);
        kpiShowtimesVal = UIFactory.createLabel("0", Font.BOLD, 24, Color.WHITE);
        kpiMoviesVal = UIFactory.createLabel("0", Font.BOLD, 24, Color.WHITE);

        kpiRow.add(kpiCard("🎟  " + t("admin.kpiTickets"), kpiTicketsVal));
        kpiRow.add(kpiCard("💰  " + t("admin.kpiRevenue"), kpiRevenueVal));
        kpiRow.add(kpiCard("🗓  " + t("admin.kpiShowtimes"), kpiShowtimesVal));
        kpiRow.add(kpiCard("🎬  " + t("admin.kpiMovies"), kpiMoviesVal));
        add(kpiRow, BorderLayout.NORTH);

        // 2. Center Split: Seat Occupancy Map (Top) + All SQL Bookings Table (Bottom)
        JPanel centerSplit = new JPanel(new GridLayout(2, 1, 0, 12));
        centerSplit.setOpaque(false);

        // Seat Occupancy Inspector Card
        UIFactory.GlassCard mapCard = new UIFactory.GlassCard(new BorderLayout(0, 8), 16);
        mapCard.setBorder(new EmptyBorder(10, 14, 10, 14));

        JPanel mapHeader = new JPanel(new BorderLayout(10, 0));
        mapHeader.setOpaque(false);
        mapHeader.add(UIFactory.createLabel("💺  " + t("admin.inspectShowtime"), Font.BOLD, 14, theme().goldAccent), BorderLayout.WEST);

        showtimeCombo = UIFactory.createComboBox();
        showtimeCombo.addActionListener(e -> {
            if (!updatingCombo) renderSeatMap();
        });
        mapHeader.add(showtimeCombo, BorderLayout.CENTER);

        UIFactory.RoundedButton refreshBtn = new UIFactory.RoundedButton("↻ " + t("admin.refresh"), UIFactory.RoundedButton.Style.SECONDARY, 12);
        refreshBtn.addActionListener(e -> refreshData());
        mapHeader.add(refreshBtn, BorderLayout.EAST);
        mapCard.add(mapHeader, BorderLayout.NORTH);

        seatMapContainer = new JPanel(new GridBagLayout());
        seatMapContainer.setOpaque(false);
        mapCard.add(UIFactory.createDarkScrollPane(seatMapContainer), BorderLayout.CENTER);

        seatOwnerInfoLabel = UIFactory.createLabel("ℹ  " + t("admin.seatOwnerHint"), Font.BOLD, 13, Color.WHITE);
        seatOwnerInfoLabel.setBorder(new EmptyBorder(4, 6, 2, 6));
        mapCard.add(seatOwnerInfoLabel, BorderLayout.SOUTH);

        centerSplit.add(mapCard);

        // Full Bookings SQL Table Card
        UIFactory.GlassCard tableCard = new UIFactory.GlassCard(new BorderLayout(0, 8), 16);
        tableCard.setBorder(new EmptyBorder(10, 14, 10, 14));
        tableCard.add(UIFactory.createLabel("📋  " + t("admin.allBookings"), Font.BOLD, 14, theme().goldAccent), BorderLayout.NORTH);

        bookingsModel = new DefaultTableModel(new String[]{
                t("col.id"), t("col.customer"), t("col.title"), t("col.city"), t("col.cinema"),
                t("col.hall"), t("col.date"), t("col.time"), t("col.seat"), t("col.price"), t("col.purchasedAt")
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable bookingsTable = new JTable(bookingsModel);
        UIFactory.styleTable(bookingsTable);
        tableCard.add(UIFactory.createDarkScrollPane(bookingsTable), BorderLayout.CENTER);

        centerSplit.add(tableCard);
        add(centerSplit, BorderLayout.CENTER);
    }

    private JPanel kpiCard(String title, JLabel valueLbl) {
        UIFactory.GlassCard c = new UIFactory.GlassCard(new BorderLayout(0, 2), 14);
        c.setBorder(new EmptyBorder(10, 14, 10, 14));
        c.add(UIFactory.createLabel(title, Font.BOLD, 12, theme().textSecondary), BorderLayout.NORTH);
        c.add(valueLbl, BorderLayout.CENTER);
        return c;
    }

    @Override
    public void refreshData() {
        updatingCombo = true;
        try {
            List<Ticket> allTickets = ticketDAO.findAll();
            List<Showtime> allShowtimes = showtimeDAO.findAll();
            int movieCount = movieDAO.findAll().size();
            double revenue = ticketDAO.getTotalRevenue();

            kpiTicketsVal.setText(String.valueOf(allTickets.size()));
            kpiRevenueVal.setText(Ticket.formatPrice(revenue));
            kpiShowtimesVal.setText(String.valueOf(allShowtimes.size()));
            kpiMoviesVal.setText(String.valueOf(movieCount));

            Showtime prev = (Showtime) showtimeCombo.getSelectedItem();
            int prevId = prev != null ? prev.getId() : -1;
            showtimeCombo.removeAllItems();
            Showtime toSelect = null;
            for (Showtime st : allShowtimes) {
                showtimeCombo.addItem(st);
                if (st.getId() == prevId) toSelect = st;
            }
            if (toSelect != null) {
                showtimeCombo.setSelectedItem(toSelect);
            }

            bookingsModel.setRowCount(0);
            for (Ticket tk : allTickets) {
                String customerLabel = tk.getUserFullName() + " (@" + tk.getUsername() + ")"
                        + (tk.isUserStudent() ? " 🎓" : "");
                bookingsModel.addRow(new Object[]{
                        tk.getId(),
                        customerLabel,
                        tk.getMovieTitle(),
                        tk.getCity(),
                        tk.getCinemaName(),
                        tk.getHallName(),
                        tk.getShowDate(),
                        tk.getShowTime(),
                        tk.getSeatLabel(),
                        Ticket.formatPrice(tk.getPricePaid()),
                        tk.getPurchasedAt()
                });
            }
        } catch (SQLException ignored) {}
        updatingCombo = false;
        renderSeatMap();
    }

    private void renderSeatMap() {
        seatMapContainer.removeAll();
        seatOwnerInfoLabel.setText("ℹ  " + t("admin.seatOwnerHint"));
        Showtime st = (Showtime) showtimeCombo.getSelectedItem();
        if (st == null) {
            seatMapContainer.revalidate();
            seatMapContainer.repaint();
            return;
        }

        try {
            Map<String, Ticket> occupied = ticketDAO.getOccupiedSeatMap(st.getId());
            int rows = Math.max(3, st.getRowsCount());
            int cols = Math.max(4, st.getColsCount());

            JPanel grid = new JPanel(new GridLayout(rows, cols + 1, 5, 5));
            grid.setOpaque(false);
            for (int r = 0; r < rows; r++) {
                JLabel rowLbl = UIFactory.createLabel(String.valueOf((char) ('A' + r)), Font.BOLD, 12, theme().goldAccent);
                rowLbl.setHorizontalAlignment(SwingConstants.CENTER);
                grid.add(rowLbl);

                for (int c = 0; c < cols; c++) {
                    String key = r + "," + c;
                    String seatLabel = Ticket.formatSeatLabel(r, c);
                    Ticket ownerTicket = occupied.get(key);

                    JButton btn = new JButton(seatLabel);
                    btn.setPreferredSize(new Dimension(44, 28));
                    btn.setMargin(new Insets(1, 2, 1, 2));
                    btn.setFont(UIFactory.font(Font.BOLD, 10));
                    btn.setFocusPainted(false);
                    btn.setForeground(Color.WHITE);

                    if (ownerTicket != null) {
                        btn.setBackground(AppTheme.SEAT_OCCUPIED);
                        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                        String studentTag = ownerTicket.isUserStudent() ? "  •  🎓 Öğrenci (%30)" : "";
                        String info = String.format("💺 %s  •  👤 %s (@%s, %s)%s  •  %s  •  %s",
                                seatLabel, ownerTicket.getUserFullName(), ownerTicket.getUsername(),
                                ownerTicket.getUserEmail(), studentTag, Ticket.formatPrice(ownerTicket.getPricePaid()), ownerTicket.getPurchasedAt());
                        btn.setToolTipText(info);
                        btn.addActionListener(e -> seatOwnerInfoLabel.setText(info));
                    } else {
                        btn.setBackground(AppTheme.SEAT_AVAILABLE);
                        btn.setToolTipText(seatLabel + " — " + t("seat.available"));
                        btn.addActionListener(e -> seatOwnerInfoLabel.setText("💺 " + seatLabel + " — " + t("seat.available")));
                    }
                    grid.add(btn);
                }
            }
            seatMapContainer.add(grid);
        } catch (SQLException ex) {
            seatMapContainer.add(UIFactory.createLabel("SQL Error: " + ex.getMessage(), Font.PLAIN, 13, AppTheme.DANGER));
        }

        seatMapContainer.revalidate();
        seatMapContainer.repaint();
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