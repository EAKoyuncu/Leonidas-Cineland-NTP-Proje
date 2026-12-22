package com.leonidascineland.ui;

import com.leonidascineland.theme.AppTheme;
import com.leonidascineland.theme.ThemeManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.text.StyleContext;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.font.TextAttribute;
import java.awt.geom.RoundRectangle2D;
import java.util.HashMap;
import java.util.Map;

/**
 * Factory for custom-painted cinema-grade Swing UI components (glass cards, rounded buttons,
 * dark inputs, styled tables, badges, luxury cinema typography, and clean scrollbars).
 */
public final class UIFactory {
    public static final String FONT_DISPLAY = resolveFont("Segoe UI Semibold", "Segoe UI", "SansSerif");
    public static final String FONT_HEADER  = resolveFont("Segoe UI Semibold", "Segoe UI", "SansSerif");
    public static final String FONT_BODY    = resolveFont("Segoe UI", "Calibri", "SansSerif");
    public static final String FONT_FAMILY  = FONT_BODY;

    private UIFactory() {}

    private static String resolveFont(String... preferred) {
        String[] available = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        for (String want : preferred) {
            for (String avail : available) {
                if (avail.equalsIgnoreCase(want)) {
                    return avail;
                }
            }
        }
        return "SansSerif";
    }

    /**
     * Builds a clean, upright composite-backed FontUIResource via StyleContext so Turkish glyphs,
     * stars, currency symbols (₺), and icons all render crisply with native kerning and zero italic slant.
     */
    private static Font createCompositeFont(String family, int style, int size) {
        int uprightStyle = style & ~Font.ITALIC;
        return StyleContext.getDefaultStyleContext().getFont(family, uprightStyle, size);
    }

    /** Clean modern display sans for brand header, cinema names, hall titles, and movie titles. */
    public static Font titleFont(int style, int size) {
        return createCompositeFont(FONT_DISPLAY, style, size);
    }

    /** Crisp modern UI sans for badges, marquee subtitles, and pills. */
    public static Font marqueeFont(int style, int size) {
        return createCompositeFont(FONT_HEADER, style, size);
    }

    /** Clean modern sans for section headers, navigation items, tabs, and action buttons. */
    public static Font headerFont(int style, int size) {
        return createCompositeFont(FONT_HEADER, style, size);
    }

    /** Crisp modern UI sans for descriptions, form inputs, tables, and metadata. */
    public static Font bodyFont(int style, int size) {
        return createCompositeFont(FONT_BODY, style, size);
    }

    /** General-purpose font selector respecting cinema typographic hierarchy. */
    public static Font font(int style, int size) {
        if ((style & Font.BOLD) != 0 && size >= 15) {
            return headerFont(style, size);
        }
        return bodyFont(style, size);
    }

    /**
     * Vertical BoxLayout panel that always tracks its JScrollPane viewport width,
     * preventing horizontal overflow or clipping against the side stage curtains.
     */
    public static class ScrollableVerticalPanel extends JPanel implements Scrollable {
        public ScrollableVerticalPanel() {
            setOpaque(false);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 24;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 120;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    /**
     * Transparent, responsive multi-line text area that wraps naturally to its parent container
     * instead of forcing fixed HTML widths that can push cards outside the curtains.
     */
    public static JTextArea createWrappingText(String text, int size, Color color) {
        JTextArea area = new JTextArea(text == null ? "" : text);
        area.setEditable(false);
        area.setFocusable(false);
        area.setOpaque(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(bodyFont(Font.PLAIN, size));
        area.setForeground(color);
        area.setBorder(BorderFactory.createEmptyBorder());
        area.setAlignmentX(Component.LEFT_ALIGNMENT);
        return area;
    }

    public static JLabel createTitleLabel(String text, int size, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(titleFont(Font.BOLD, size));
        l.setForeground(color);
        return l;
    }

    public static JLabel createHeaderLabel(String text, int size, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(headerFont(Font.BOLD, size));
        l.setForeground(color);
        return l;
    }

    /**
     * Rounded translucent card matching the active Laci / Efla theme.
     */
    public static class GlassCard extends JPanel {
        private final int arc;
        private boolean hoverable;
        private boolean hovered;

        public GlassCard(LayoutManager layout, int arc) {
            super(layout);
            this.arc = arc;
            setOpaque(false);
        }

        public GlassCard(int arc) {
            this(new BorderLayout(), arc);
        }

        public void setHoverable(boolean hoverable) {
            this.hoverable = hoverable;
            if (hoverable) {
                setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                addMouseListener(new MouseAdapter() {
                    @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                    @Override public void mouseExited(MouseEvent e)  { hovered = false; repaint(); }
                });
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            AppTheme th = ThemeManager.getInstance().getTheme();
            Color fill = (hoverable && hovered) ? th.cardBgHover : th.cardBg;
            Shape rr = new RoundRectangle2D.Float(1, 1, getWidth() - 2, getHeight() - 2, arc, arc);
            g2.setColor(fill);
            g2.fill(rr);
            g2.setColor((hoverable && hovered) ? th.goldAccent : th.borderColor);
            g2.setStroke(new BasicStroke((hoverable && hovered) ? 1.8f : 1.1f));
            g2.draw(rr);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Sleek rounded pill/action button.
     */
    public static class RoundedButton extends JButton {
        public enum Style { PRIMARY, GOLD, SECONDARY, DANGER, SUCCESS }

        private Style style;
        private boolean hovered;
        private final int arc;

        public RoundedButton(String text, Style style) {
            this(text, style, 18);
        }

        public RoundedButton(String text, Style style, int arc) {
            super(text);
            this.style = style;
            this.arc = arc;
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setFont(headerFont(Font.BOLD, 12));
            setMargin(new Insets(8, 16, 8, 16));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                @Override public void mouseExited(MouseEvent e)  { hovered = false; repaint(); }
            });
        }

        public void setButtonStyle(Style style) {
            this.style = style;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            AppTheme th = ThemeManager.getInstance().getTheme();
            Color bg;
            Color fg = Color.WHITE;
            switch (style) {
                case GOLD:
                    bg = th.goldAccent;
                    fg = new Color(24, 16, 6);
                    break;
                case DANGER:
                    bg = AppTheme.DANGER;
                    break;
                case SUCCESS:
                    bg = AppTheme.SUCCESS;
                    fg = new Color(10, 26, 16);
                    break;
                case SECONDARY:
                    bg = new Color(255, 255, 255, 28);
                    break;
                case PRIMARY:
                default:
                    bg = th.primaryAccent;
                    break;
            }
            if (!isEnabled()) {
                bg = new Color(100, 100, 120, 120);
                fg = new Color(190, 190, 205);
            } else if (hovered) {
                bg = brighten(bg, 22);
            }
            Shape rr = new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), arc, arc);
            g2.setColor(bg);
            g2.fill(rr);
            if (style == Style.SECONDARY) {
                g2.setColor(th.borderColor);
                g2.setStroke(new BasicStroke(1.2f));
                g2.draw(new RoundRectangle2D.Float(1, 1, getWidth() - 2, getHeight() - 2, arc, arc));
            }
            setForeground(fg);
            g2.dispose();
            super.paintComponent(g);
        }

        private Color brighten(Color c, int delta) {
            return new Color(
                    Math.min(255, c.getRed() + delta),
                    Math.min(255, c.getGreen() + delta),
                    Math.min(255, c.getBlue() + delta),
                    c.getAlpha()
            );
        }
    }

    /**
     * Rounded pill badge label.
     */
    public static class BadgeLabel extends JLabel {
        private Color bgColor;
        private Color fgColor;

        public BadgeLabel(String text, Color bg, Color fg) {
            super(text, SwingConstants.CENTER);
            this.bgColor = bg;
            this.fgColor = fg;
            setOpaque(false);
            setFont(marqueeFont(Font.BOLD, 10));
            setForeground(fg);
            setBorder(new EmptyBorder(4, 10, 4, 10));
        }

        public void setBadgeColors(Color bg, Color fg) {
            this.bgColor = bg;
            this.fgColor = fg;
            setForeground(fg);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(bgColor);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static JTextField createTextField(int columns) {
        JTextField tf = new JTextField(columns);
        styleInput(tf);
        return tf;
    }

    public static PlaceholderTextField createSearchField(int columns, String placeholder) {
        PlaceholderTextField tf = new PlaceholderTextField(columns, placeholder);
        styleInput(tf);
        return tf;
    }

    /**
     * Dark-themed text field that renders a subtle placeholder prompt when empty.
     */
    public static class PlaceholderTextField extends JTextField {
        private String placeholder;

        public PlaceholderTextField(int columns, String placeholder) {
            super(columns);
            this.placeholder = placeholder == null ? "" : placeholder;
        }

        public void setPlaceholder(String placeholder) {
            this.placeholder = placeholder == null ? "" : placeholder;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getText().isEmpty() && placeholder != null && !placeholder.isEmpty()) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                AppTheme th = ThemeManager.getInstance().getTheme();
                g2.setColor(new Color(th.textSecondary.getRed(), th.textSecondary.getGreen(), th.textSecondary.getBlue(), 155));
                g2.setFont(getFont().deriveFont(Font.PLAIN));
                Insets ins = getInsets();
                FontMetrics fm = g2.getFontMetrics();
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(placeholder, ins.left + 2, y);
                g2.dispose();
            }
        }
    }

    public static JPasswordField createPasswordField(int columns) {
        JPasswordField pf = new JPasswordField(columns);
        styleInput(pf);
        return pf;
    }

    public static JTextArea createTextArea(int rows, int cols) {
        JTextArea ta = new JTextArea(rows, cols);
        ta.setLineWrap(true);
        ta.setWrapStyleWord(true);
        styleInput(ta);
        return ta;
    }

    public static void styleInput(javax.swing.text.JTextComponent comp) {
        AppTheme th = ThemeManager.getInstance().getTheme();
        comp.setFont(font(Font.PLAIN, 13));
        comp.setBackground(new Color(th.inputBg.getRed(), th.inputBg.getGreen(), th.inputBg.getBlue()));
        comp.setForeground(Color.WHITE);
        comp.setCaretColor(th.goldAccent);
        comp.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(th.borderColor.getRed(), th.borderColor.getGreen(), th.borderColor.getBlue()), 1, true),
                new EmptyBorder(7, 10, 7, 10)
        ));
    }

    public static <T> JComboBox<T> createComboBox() {
        JComboBox<T> cb = new JComboBox<>();
        styleComboBox(cb);
        return cb;
    }

    public static void styleComboBox(JComboBox<?> cb) {
        AppTheme th = ThemeManager.getInstance().getTheme();
        Color bg = new Color(th.inputBg.getRed(), th.inputBg.getGreen(), th.inputBg.getBlue());
        Color border = new Color(th.borderColor.getRed(), th.borderColor.getGreen(), th.borderColor.getBlue());
        cb.setFont(bodyFont(Font.PLAIN, 13));
        cb.setBackground(bg);
        cb.setForeground(th.textPrimary);
        cb.setFocusable(false);
        cb.setBorder(BorderFactory.createLineBorder(border, 1, true));
        cb.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                AppTheme cur = ThemeManager.getInstance().getTheme();
                Color itemBg = new Color(cur.inputBg.getRed(), cur.inputBg.getGreen(), cur.inputBg.getBlue());
                lbl.setFont(bodyFont(Font.PLAIN, 13));
                lbl.setBorder(new EmptyBorder(5, 9, 5, 9));
                lbl.setBackground(isSelected ? cur.primaryAccent : itemBg);
                lbl.setForeground(cur.textPrimary);
                return lbl;
            }
        });
    }

    public static JScrollPane createDarkScrollPane(Component view) {
        JScrollPane sp = new JScrollPane(view);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getVerticalScrollBar().setUnitIncrement(22);
        sp.getHorizontalScrollBar().setUnitIncrement(22);
        styleScrollBar(sp.getVerticalScrollBar());
        styleScrollBar(sp.getHorizontalScrollBar());
        return sp;
    }

    public static void styleScrollBar(JScrollBar sb) {
        sb.setOpaque(false);
        sb.setPreferredSize(new Dimension(10, 10));
        sb.setUI(new BasicScrollBarUI() {
            @Override
            protected void configureScrollBarColors() {
                this.thumbColor = new Color(255, 255, 255, 75);
                this.trackColor = new Color(0, 0, 0, 40);
            }
            @Override protected JButton createDecreaseButton(int o) { return zeroButton(); }
            @Override protected JButton createIncreaseButton(int o) { return zeroButton(); }
            private JButton zeroButton() {
                JButton b = new JButton();
                b.setPreferredSize(new Dimension(0, 0));
                return b;
            }
            @Override
            protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(255, 255, 255, 95));
                g2.fillRoundRect(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 8, 8);
                g2.dispose();
            }
            @Override
            protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
                // Transparent track
            }
        });
    }

    public static void styleTable(JTable table) {
        AppTheme th = ThemeManager.getInstance().getTheme();
        table.setFont(font(Font.PLAIN, 13));
        table.setRowHeight(30);
        table.setForeground(Color.WHITE);
        table.setBackground(new Color(th.inputBg.getRed(), th.inputBg.getGreen(), th.inputBg.getBlue()));
        table.setGridColor(new Color(255, 255, 255, 35));
        table.setSelectionBackground(th.primaryAccent);
        table.setSelectionForeground(Color.WHITE);
        table.setShowVerticalLines(false);
        table.setFillsViewportHeight(true);

        JTableHeader header = table.getTableHeader();
        header.setFont(headerFont(Font.BOLD, 12));
        header.setBackground(th.tableHeaderBg);
        header.setForeground(th.goldAccent);
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(0, 34));

        DefaultTableCellRenderer cellRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object val, boolean sel, boolean foc, int row, int col) {
                Component c = super.getTableCellRendererComponent(tbl, val, sel, foc, row, col);
                AppTheme cur = ThemeManager.getInstance().getTheme();
                if (!sel) {
                    Color base = new Color(cur.inputBg.getRed(), cur.inputBg.getGreen(), cur.inputBg.getBlue());
                    c.setBackground(row % 2 == 0 ? base : new Color(
                            Math.min(255, base.getRed() + 14),
                            Math.min(255, base.getGreen() + 14),
                            Math.min(255, base.getBlue() + 18)
                    ));
                    c.setForeground(Color.WHITE);
                }
                setBorder(new EmptyBorder(0, 8, 0, 8));
                return c;
            }
        };
        table.setDefaultRenderer(Object.class, cellRenderer);
    }

    public static JLabel createLabel(String text, int style, int size, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(font(style, size));
        l.setForeground(color);
        return l;
    }

    /**
     * Custom-painted dark transparent JTabbedPane matching Laci & Efla themes
     * without the default Metal light-blue content box.
     */
    public static JTabbedPane createStyledTabbedPane() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.setOpaque(false);
        tabs.setFont(headerFont(Font.BOLD, 13));
        tabs.setForeground(Color.WHITE);
        tabs.setUI(new javax.swing.plaf.basic.BasicTabbedPaneUI() {
            @Override
            protected void installDefaults() {
                super.installDefaults();
                tabAreaInsets = new Insets(4, 6, 6, 6);
                contentBorderInsets = new Insets(2, 0, 0, 0);
                tabInsets = new Insets(8, 16, 8, 16);
                selectedTabPadInsets = new Insets(0, 0, 0, 0);
            }

            @Override
            protected void paintContentBorder(Graphics g, int tabPlacement, int selectedIndex) {
                // Transparent content area — let the Laci/Efla stage shine through cleanly
            }

            @Override
            protected void paintTabBackground(Graphics g, int tabPlacement, int tabIndex,
                                              int x, int y, int w, int h, boolean isSelected) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                AppTheme th = ThemeManager.getInstance().getTheme();
                if (isSelected) {
                    g2.setColor(th.goldAccent);
                } else {
                    g2.setColor(new Color(th.cardBg.getRed(), th.cardBg.getGreen(), th.cardBg.getBlue(), 210));
                }
                g2.fillRoundRect(x + 2, y + 2, w - 4, h - 4, 14, 14);
                g2.dispose();
            }

            @Override
            protected void paintTabBorder(Graphics g, int tabPlacement, int tabIndex,
                                          int x, int y, int w, int h, boolean isSelected) {
                if (!isSelected) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(ThemeManager.getInstance().getTheme().borderColor);
                    g2.drawRoundRect(x + 2, y + 2, w - 4, h - 4, 14, 14);
                    g2.dispose();
                }
            }

            @Override
            protected void paintText(Graphics g, int tabPlacement, Font font, FontMetrics metrics,
                                     int tabIndex, String title, Rectangle textRect, boolean isSelected) {
                g.setFont(font);
                g.setColor(isSelected ? new Color(22, 14, 4) : Color.WHITE);
                g.drawString(title, textRect.x, textRect.y + metrics.getAscent());
            }

            @Override
            protected void paintFocusIndicator(Graphics g, int tabPlacement, Rectangle[] rects,
                                               int tabIndex, Rectangle iconRect, Rectangle textRect, boolean isSelected) {
                // Suppress dotted focus rectangle
            }
        });
        return tabs;
    }

    /**
     * Full-size dark cinema lightbox modal for inspecting hall interior photos or movie scene stills.
     */
    public static void showPhotoLightbox(Window owner, String photoPath, String title, String caption) {
        AppTheme th = ThemeManager.getInstance().getTheme();
        JDialog dlg = new JDialog(owner, title == null ? "Leonidas Cineland" : title, Dialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(860, 620);
        dlg.setLocationRelativeTo(owner);

        JPanel root = new JPanel(new BorderLayout(0, 12)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setPaint(new GradientPaint(0, 0, th.bgTop, 0, getHeight(), th.bgMid));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        root.setBorder(new EmptyBorder(16, 20, 16, 20));

        JLabel imgLbl = new JLabel(com.leonidascineland.util.ImageUtil.getRoundedIcon(photoPath, 800, 490, 14), SwingConstants.CENTER);
        root.add(imgLbl, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(12, 0));
        bottom.setOpaque(false);
        if (caption != null && !caption.isBlank()) {
            bottom.add(createLabel(caption, Font.ITALIC, 13, th.textSecondary), BorderLayout.CENTER);
        }
        RoundedButton closeBtn = new RoundedButton("✕", RoundedButton.Style.GOLD, 14);
        closeBtn.addActionListener(e -> dlg.dispose());
        bottom.add(closeBtn, BorderLayout.EAST);
        root.add(bottom, BorderLayout.SOUTH);

        dlg.setContentPane(root);
        dlg.setVisible(true);
    }
}