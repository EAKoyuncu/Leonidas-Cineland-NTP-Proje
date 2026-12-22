package com.leonidascineland.ui.user;

import com.leonidascineland.db.TicketDAO;
import com.leonidascineland.i18n.LocalizationManager;
import com.leonidascineland.model.AbstractUser;
import com.leonidascineland.model.Showtime;
import com.leonidascineland.model.Ticket;
import com.leonidascineland.service.SessionManager;
import com.leonidascineland.theme.AppTheme;
import com.leonidascineland.theme.ThemeManager;
import com.leonidascineland.ui.UIFactory;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.QuadCurve2D;
import java.sql.SQLException;
import java.util.*;
import java.util.List;

/**
 * Classic interactive cinema seat selector modal with curved screen graphic,
 * available/selected/occupied seat states, live price calculation, and atomic SQLite checkout.
 */
public class SeatSelectionDialog extends JDialog {
    private final Showtime showtime;
    private final TicketDAO ticketDAO = new TicketDAO();
    private final Map<String, Ticket> occupiedSeats;
    private final Set<String> selectedSeats = new LinkedHashSet<>();
    private final JLabel selectedInfoLabel;
    private final JLabel totalPriceLabel;
    private boolean purchased = false;

    public SeatSelectionDialog(Window owner, Showtime showtime) {
        super(owner, LocalizationManager.getInstance().get("seat.title"), ModalityType.APPLICATION_MODAL);
        this.showtime = showtime;
        Map<String, Ticket> loaded;
        try {
            loaded = ticketDAO.getOccupiedSeatMap(showtime.getId());
        } catch (SQLException e) {
            loaded = new HashMap<>();
        }
        this.occupiedSeats = loaded;

        AppTheme th = ThemeManager.getInstance().getTheme();
        LocalizationManager loc = LocalizationManager.getInstance();

        setSize(820, 650);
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

        // Header info card
        AbstractUser activeUser = SessionManager.getInstance().getCurrentUser();
        boolean studentActive = activeUser != null && activeUser.isStudent();
        double unitPrice = studentActive ? activeUser.calculateTicketPrice(showtime.getTicketPrice()) : showtime.getTicketPrice();
        String priceDisplay = studentActive && showtime.getTicketPrice() > 0
                ? String.format("%s → %s (%s)",
                        Ticket.formatPrice(showtime.getTicketPrice()),
                        Ticket.formatPrice(unitPrice),
                        loc.get("seat.studentBadgeShort"))
                : Ticket.formatPrice(showtime.getTicketPrice());

        UIFactory.GlassCard header = new UIFactory.GlassCard(new BorderLayout(10, 4), 16);
        header.setBorder(new EmptyBorder(12, 16, 12, 16));
        JLabel titleLbl = UIFactory.createTitleLabel(showtime.getMovieTitle(), 21, th.goldAccent);
        JLabel metaLbl = UIFactory.createLabel(
                String.format("%s  •  %s  •  %s (%s)  •  %s  %s  •  %s",
                        showtime.getCity(), showtime.getCinemaName(), showtime.getHallName(),
                        showtime.getHallType(), showtime.getShowDate(), showtime.getShowTime(),
                        priceDisplay),
                Font.PLAIN, 13, studentActive ? AppTheme.SUCCESS : th.textSecondary);
        header.add(titleLbl, BorderLayout.NORTH);
        header.add(metaLbl, BorderLayout.SOUTH);
        root.add(header, BorderLayout.NORTH);

        // Center: Screen Curve + Seat Grid + Legend
        JPanel centerPanel = new JPanel(new BorderLayout(0, 12));
        centerPanel.setOpaque(false);

        JPanel screenBanner = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                g2.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.setColor(th.goldAccent);
                g2.draw(new QuadCurve2D.Float(w * 0.12f, 32, w * 0.5f, 4, w * 0.88f, 32));
                g2.setFont(UIFactory.marqueeFont(Font.BOLD, 12));
                String text = loc.get("seat.screen");
                FontMetrics fm = g2.getFontMetrics();
                g2.setColor(th.textSecondary);
                g2.drawString(text, (w - fm.stringWidth(text)) / 2, 46);
                g2.dispose();
            }
        };
        screenBanner.setOpaque(false);
        screenBanner.setPreferredSize(new Dimension(0, 54));
        centerPanel.add(screenBanner, BorderLayout.NORTH);

        // Seat Grid
        int rows = Math.max(3, showtime.getRowsCount());
        int cols = Math.max(4, showtime.getColsCount());
        JPanel gridHolder = new JPanel(new GridBagLayout());
        gridHolder.setOpaque(false);
        JPanel seatGrid = new JPanel(new GridLayout(rows, cols + 1, 7, 8));
        seatGrid.setOpaque(false);

        for (int r = 0; r < rows; r++) {
            char rowLetter = (char) ('A' + r);
            JLabel rowLbl = UIFactory.createLabel(String.valueOf(rowLetter), Font.BOLD, 13, th.goldAccent);
            rowLbl.setHorizontalAlignment(SwingConstants.CENTER);
            seatGrid.add(rowLbl);

            for (int c = 0; c < cols; c++) {
                String key = r + "," + c;
                String label = Ticket.formatSeatLabel(r, c);
                boolean occupied = occupiedSeats.containsKey(key);
                SeatButton btn = new SeatButton(label, occupied);
                if (!occupied) {
                    final String seatKey = key;
                    btn.addActionListener(e -> {
                        if (selectedSeats.contains(seatKey)) {
                            selectedSeats.remove(seatKey);
                            btn.setSelectedSeat(false);
                        } else {
                            selectedSeats.add(seatKey);
                            btn.setSelectedSeat(true);
                        }
                        updateSummary();
                    });
                }
                seatGrid.add(btn);
            }
        }
        gridHolder.add(seatGrid);
        centerPanel.add(UIFactory.createDarkScrollPane(gridHolder), BorderLayout.CENTER);

        // Legend bar
        JPanel legend = new JPanel(new FlowLayout(FlowLayout.CENTER, 24, 4));
        legend.setOpaque(false);
        legend.add(legendChip(AppTheme.SEAT_AVAILABLE, loc.get("seat.available")));
        legend.add(legendChip(AppTheme.SEAT_SELECTED, loc.get("seat.selected")));
        legend.add(legendChip(AppTheme.SEAT_OCCUPIED, loc.get("seat.occupied")));
        centerPanel.add(legend, BorderLayout.SOUTH);

        root.add(centerPanel, BorderLayout.CENTER);

        // Bottom Checkout Bar
        UIFactory.GlassCard footer = new UIFactory.GlassCard(new BorderLayout(12, 0), 16);
        footer.setBorder(new EmptyBorder(12, 16, 12, 16));

        JPanel infoBox = new JPanel(new GridLayout(2, 1, 0, 4));
        infoBox.setOpaque(false);
        selectedInfoLabel = UIFactory.createLabel(loc.get("seat.selectedList") + " " + loc.get("seat.none"), Font.BOLD, 13, Color.WHITE);
        totalPriceLabel = UIFactory.createLabel(loc.get("seat.total") + " 0 ₺", Font.BOLD, 15, th.goldAccent);
        infoBox.add(selectedInfoLabel);
        infoBox.add(totalPriceLabel);
        footer.add(infoBox, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 2));
        actions.setOpaque(false);
        UIFactory.RoundedButton cancelBtn = new UIFactory.RoundedButton(loc.get("seat.cancel"), UIFactory.RoundedButton.Style.SECONDARY);
        cancelBtn.addActionListener(e -> dispose());
        UIFactory.RoundedButton confirmBtn = new UIFactory.RoundedButton(loc.get("seat.confirm"), UIFactory.RoundedButton.Style.GOLD);
        confirmBtn.addActionListener(e -> handlePurchase());
        actions.add(cancelBtn);
        actions.add(confirmBtn);
        footer.add(actions, BorderLayout.EAST);

        root.add(footer, BorderLayout.SOUTH);
    }

    public boolean isPurchased() {
        return purchased;
    }

    private void updateSummary() {
        LocalizationManager loc = LocalizationManager.getInstance();
        if (selectedSeats.isEmpty()) {
            selectedInfoLabel.setText(loc.get("seat.selectedList") + " " + loc.get("seat.none"));
            totalPriceLabel.setText(loc.get("seat.total") + " 0 ₺");
            return;
        }
        List<String> labels = new ArrayList<>();
        for (String key : selectedSeats) {
            String[] p = key.split(",");
            labels.add(Ticket.formatSeatLabel(Integer.parseInt(p[0]), Integer.parseInt(p[1])));
        }
        AbstractUser user = SessionManager.getInstance().getCurrentUser();
        boolean isStudent = user != null && user.isStudent();
        double baseTotal = selectedSeats.size() * showtime.getTicketPrice();
        double unitPrice = isStudent ? user.calculateTicketPrice(showtime.getTicketPrice()) : showtime.getTicketPrice();
        double finalTotal = Math.round(selectedSeats.size() * unitPrice * 100.0) / 100.0;

        selectedInfoLabel.setText(loc.get("seat.selectedList") + " " + String.join(", ", labels));
        if (isStudent && showtime.getTicketPrice() > 0) {
            totalPriceLabel.setText(String.format("%s %s  (%s %s • %s)",
                    loc.get("seat.total"), Ticket.formatPrice(finalTotal),
                    loc.get("seat.regularPrice"), Ticket.formatPrice(baseTotal),
                    loc.get("seat.studentDiscountApplied")));
        } else {
            totalPriceLabel.setText(String.format("%s %s", loc.get("seat.total"), Ticket.formatPrice(finalTotal)));
        }
    }

    private void handlePurchase() {
        LocalizationManager loc = LocalizationManager.getInstance();
        AbstractUser user = SessionManager.getInstance().getCurrentUser();
        if (user == null) {
            JOptionPane.showMessageDialog(this, loc.get("seat.loginRequired"), loc.get("app.title"), JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (selectedSeats.isEmpty()) {
            JOptionPane.showMessageDialog(this, loc.get("seat.selectAtLeastOne"), loc.get("app.title"), JOptionPane.WARNING_MESSAGE);
            return;
        }

        List<int[]> pairs = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        for (String key : selectedSeats) {
            String[] p = key.split(",");
            int r = Integer.parseInt(p[0]);
            int c = Integer.parseInt(p[1]);
            pairs.add(new int[]{r, c});
            labels.add(Ticket.formatSeatLabel(r, c));
        }

        double effectiveUnitPrice = user.calculateTicketPrice(showtime.getTicketPrice());
        double totalPaid = Math.round(pairs.size() * effectiveUnitPrice * 100.0) / 100.0;

        try {
            ticketDAO.purchaseSeats(user.getId(), showtime.getId(), pairs, effectiveUnitPrice);
            purchased = true;
            String discountNote = (user.isStudent() && showtime.getTicketPrice() > 0)
                    ? "\n" + loc.get("seat.studentDiscountApplied")
                      + " (" + loc.get("seat.regularPrice") + " " + Ticket.formatPrice(pairs.size() * showtime.getTicketPrice()) + ")"
                    : "";
            String receipt = String.format(
                    "%s\n\n%s\n%s - %s (%s)\n%s %s\n%s %s\n%s %s%s",
                    loc.get("seat.successMsg"),
                    showtime.getMovieTitle(),
                    showtime.getCity(), showtime.getCinemaName(), showtime.getHallName(),
                    showtime.getShowDate(), showtime.getShowTime(),
                    loc.get("seat.selectedList"), String.join(", ", labels),
                    loc.get("seat.total"), Ticket.formatPrice(totalPaid),
                    discountNote
            );
            JOptionPane.showMessageDialog(this, receipt, loc.get("seat.successTitle"), JOptionPane.INFORMATION_MESSAGE);
            dispose();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "SQL Error: " + ex.getMessage(), loc.get("app.title"), JOptionPane.ERROR_MESSAGE);
        }
    }

    private JPanel legendChip(Color color, String text) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        p.setOpaque(false);
        JPanel swatch = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 6, 6);
                g2.dispose();
            }
        };
        swatch.setOpaque(false);
        swatch.setPreferredSize(new Dimension(18, 18));
        p.add(swatch);
        p.add(UIFactory.createLabel(text, Font.BOLD, 12, Color.WHITE));
        return p;
    }

    /**
     * Custom-painted cinema armchair seat button.
     */
    private static class SeatButton extends JButton {
        private final boolean occupied;
        private boolean selectedSeat;

        SeatButton(String label, boolean occupied) {
            super(label);
            this.occupied = occupied;
            setPreferredSize(new Dimension(48, 40));
            setFont(UIFactory.font(Font.BOLD, 11));
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setEnabled(!occupied);
            setCursor(occupied ? Cursor.getDefaultCursor() : Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        void setSelectedSeat(boolean sel) {
            this.selectedSeat = sel;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            Color base = occupied ? AppTheme.SEAT_OCCUPIED
                    : (selectedSeat ? AppTheme.SEAT_SELECTED : AppTheme.SEAT_AVAILABLE);

            // Cinema armchair silhouette: backrest + bottom cushion
            g2.setColor(base);
            g2.fillRoundRect(4, 2, w - 8, h - 10, 12, 12);
            g2.setColor(base.darker());
            g2.fillRoundRect(1, h - 12, w - 2, 9, 6, 6);

            g2.setColor(selectedSeat ? new Color(26, 16, 4) : Color.WHITE);
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            String txt = getText();
            g2.drawString(txt, (w - fm.stringWidth(txt)) / 2, (h - 6 + fm.getAscent()) / 2 - 2);
            g2.dispose();
        }
    }
}