package com.leonidascineland.ui.admin;

import com.leonidascineland.db.UserDAO;
import com.leonidascineland.i18n.LocalizationManager;
import com.leonidascineland.model.AbstractUser;
import com.leonidascineland.service.SessionManager;
import com.leonidascineland.theme.AppTheme;
import com.leonidascineland.theme.ThemeManager;
import com.leonidascineland.ui.UIFactory;
import com.leonidascineland.util.ImageUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Arc2D;
import java.awt.geom.RoundRectangle2D;
import java.sql.SQLException;
import java.util.Optional;

/**
 * Dedicated Admin Portal authentication modal.
 * Uses OOP polymorphism (AbstractUser#canAccessAdminPanel) to enforce admin access.
 */
public class AdminLoginDialog extends JDialog {
    private final UserDAO userDAO = new UserDAO();
    private boolean authenticated = false;

    public AdminLoginDialog(Window owner) {
        super(owner, LocalizationManager.getInstance().get("admin.loginTitle"), ModalityType.APPLICATION_MODAL);
        AppTheme th = ThemeManager.getInstance().getTheme();
        LocalizationManager loc = LocalizationManager.getInstance();

        setSize(540, 505);
        setMinimumSize(new Dimension(500, 475));
        setLocationRelativeTo(owner);

        JPanel root = new JPanel(new BorderLayout(0, 18)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setPaint(new GradientPaint(0, 0, th.bgTop, 0, getHeight(), th.bgMid));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        root.setBorder(new EmptyBorder(24, 30, 24, 30));
        setContentPane(root);

        JPanel head = new JPanel();
        head.setOpaque(false);
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        JLabel logo = new JLabel(ImageUtil.getLogoIcon(66));
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel title = UIFactory.createTitleLabel(loc.get("admin.loginTitle"), 25, th.goldAccent);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel desc = UIFactory.createLabel(loc.get("admin.loginDesc"), Font.PLAIN, 13, th.textSecondary);
        desc.setHorizontalAlignment(SwingConstants.CENTER);
        desc.setAlignmentX(Component.CENTER_ALIGNMENT);

        head.add(logo);
        head.add(Box.createVerticalStrut(10));
        head.add(title);
        head.add(Box.createVerticalStrut(6));
        head.add(desc);
        root.add(head, BorderLayout.NORTH);

        UIFactory.GlassCard form = new UIFactory.GlassCard(new BorderLayout(), 18);
        form.setBorder(new EmptyBorder(22, 24, 22, 24));

        JPanel fieldsStack = new JPanel();
        fieldsStack.setOpaque(false);
        fieldsStack.setLayout(new BoxLayout(fieldsStack, BoxLayout.Y_AXIS));

        JLabel userLbl = UIFactory.createLabel(loc.get("account.username"), Font.BOLD, 13, th.textSecondary);
        userLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField userField = UIFactory.createTextField(22);
        userField.setFont(UIFactory.bodyFont(Font.PLAIN, 15));
        userField.setText("admin");
        userField.setPreferredSize(new Dimension(0, 42));
        userField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        userField.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel passLbl = UIFactory.createLabel(loc.get("account.password"), Font.BOLD, 13, th.textSecondary);
        passLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPasswordField passField = UIFactory.createPasswordField(22);
        passField.setFont(UIFactory.bodyFont(Font.PLAIN, 15));
        passField.setPreferredSize(new Dimension(0, 42));
        char defaultEcho = passField.getEchoChar() == 0 ? '•' : passField.getEchoChar();
        passField.setEchoChar(defaultEcho);

        // Press-and-hold reveal button right beside password field
        HoldRevealButton revealBtn = new HoldRevealButton(passField, defaultEcho, loc.get("admin.holdToReveal"));

        JPanel passRow = new JPanel(new BorderLayout(8, 0));
        passRow.setOpaque(false);
        passRow.setPreferredSize(new Dimension(0, 42));
        passRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        passRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        passRow.add(passField, BorderLayout.CENTER);
        passRow.add(revealBtn, BorderLayout.EAST);

        fieldsStack.add(Box.createVerticalGlue());
        fieldsStack.add(userLbl);
        fieldsStack.add(Box.createVerticalStrut(6));
        fieldsStack.add(userField);
        fieldsStack.add(Box.createVerticalStrut(18));
        fieldsStack.add(passLbl);
        fieldsStack.add(Box.createVerticalStrut(6));
        fieldsStack.add(passRow);
        fieldsStack.add(Box.createVerticalGlue());

        form.add(fieldsStack, BorderLayout.CENTER);
        root.add(form, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(0, 12));
        footer.setOpaque(false);
        JLabel hint = UIFactory.createLabel("Admin: admin / admin123", Font.ITALIC, 13, th.textSecondary);
        hint.setHorizontalAlignment(SwingConstants.CENTER);
        footer.add(hint, BorderLayout.NORTH);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        btns.setOpaque(false);
        UIFactory.RoundedButton cancelBtn = new UIFactory.RoundedButton(loc.get("seat.cancel"), UIFactory.RoundedButton.Style.SECONDARY);
        cancelBtn.setFont(UIFactory.headerFont(Font.BOLD, 13));
        cancelBtn.setMargin(new Insets(10, 20, 10, 20));
        cancelBtn.addActionListener(e -> dispose());

        UIFactory.RoundedButton loginBtn = new UIFactory.RoundedButton(loc.get("account.loginBtn"), UIFactory.RoundedButton.Style.GOLD);
        loginBtn.setFont(UIFactory.headerFont(Font.BOLD, 13));
        loginBtn.setMargin(new Insets(10, 22, 10, 22));
        Runnable submit = () -> {
            String u = userField.getText().trim();
            String p = new String(passField.getPassword());
            try {
                Optional<AbstractUser> opt = userDAO.authenticate(u, p);
                if (opt.isEmpty()) {
                    JOptionPane.showMessageDialog(this, loc.get("account.loginError"), loc.get("app.title"), JOptionPane.ERROR_MESSAGE);
                    return;
                }
                AbstractUser found = opt.get();
                if (!found.canAccessAdminPanel()) {
                    JOptionPane.showMessageDialog(this, loc.get("admin.notAdmin"), loc.get("app.title"), JOptionPane.WARNING_MESSAGE);
                    return;
                }
                SessionManager.getInstance().login(found);
                authenticated = true;
                dispose();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "SQL Error: " + ex.getMessage());
            }
        };
        loginBtn.addActionListener(e -> submit.run());
        passField.addActionListener(e -> submit.run());

        btns.add(cancelBtn);
        btns.add(loginBtn);
        footer.add(btns, BorderLayout.SOUTH);
        root.add(footer, BorderLayout.SOUTH);
    }

    public boolean isAuthenticated() {
        return authenticated;
    }

    /**
     * Press-and-hold password peek button: reveals the JPasswordField text ONLY while held down
     * (mouse press or Spacebar hold) and immediately re-masks upon release or exit.
     */
    private static class HoldRevealButton extends JButton {
        private final JPasswordField targetField;
        private final char maskedEcho;
        private boolean revealing = false;
        private boolean hovered = false;

        HoldRevealButton(JPasswordField targetField, char maskedEcho, String tooltip) {
            this.targetField = targetField;
            this.maskedEcho = maskedEcho;
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setToolTipText(tooltip);
            setPreferredSize(new Dimension(46, 42));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    setRevealing(false);
                }

                @Override
                public void mousePressed(MouseEvent e) {
                    if (SwingUtilities.isLeftMouseButton(e)) {
                        setRevealing(true);
                    }
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    setRevealing(false);
                }
            });

            addKeyListener(new KeyAdapter() {
                @Override
                public void keyPressed(KeyEvent e) {
                    if (e.getKeyCode() == KeyEvent.VK_SPACE) {
                        setRevealing(true);
                    }
                }

                @Override
                public void keyReleased(KeyEvent e) {
                    if (e.getKeyCode() == KeyEvent.VK_SPACE) {
                        setRevealing(false);
                    }
                }
            });

            addFocusListener(new FocusAdapter() {
                @Override
                public void focusLost(FocusEvent e) {
                    setRevealing(false);
                }
            });
        }

        private void setRevealing(boolean reveal) {
            if (this.revealing == reveal) return;
            this.revealing = reveal;
            targetField.setEchoChar(reveal ? (char) 0 : maskedEcho);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            AppTheme th = ThemeManager.getInstance().getTheme();

            int w = getWidth();
            int h = getHeight();
            Shape rr = new RoundRectangle2D.Float(1, 1, w - 2, h - 2, 10, 10);

            Color bg = revealing
                    ? new Color(th.goldAccent.getRed(), th.goldAccent.getGreen(), th.goldAccent.getBlue(), 42)
                    : (hovered ? th.cardBgHover : new Color(th.inputBg.getRed(), th.inputBg.getGreen(), th.inputBg.getBlue()));
            g2.setColor(bg);
            g2.fill(rr);

            g2.setColor(revealing ? th.goldAccent : new Color(th.borderColor.getRed(), th.borderColor.getGreen(), th.borderColor.getBlue()));
            g2.setStroke(new BasicStroke(revealing ? 1.5f : 1f));
            g2.draw(rr);

            // Crisp vector eye icon (open eye when held/revealing, slashed eye when masked)
            Color iconColor = revealing ? th.goldAccent : (hovered ? th.textPrimary : th.textSecondary);
            g2.setColor(iconColor);
            g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            int cx = w / 2;
            int cy = h / 2;
            int ew = 20;
            int eh = 12;
            g2.draw(new Arc2D.Float(cx - ew / 2f, cy - eh / 2f, ew, eh * 1.5f, 20, 140, Arc2D.OPEN));
            g2.draw(new Arc2D.Float(cx - ew / 2f, cy - eh, ew, eh * 1.5f, 200, 140, Arc2D.OPEN));
            g2.fillOval(cx - 3, cy - 3, 6, 6);

            if (!revealing) {
                g2.drawLine(cx - 9, cy + 7, cx + 9, cy - 7);
            }

            g2.dispose();
        }
    }
}