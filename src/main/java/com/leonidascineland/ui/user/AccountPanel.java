package com.leonidascineland.ui.user;

import com.leonidascineland.db.*;
import com.leonidascineland.model.*;
import com.leonidascineland.service.PasswordUtil;
import com.leonidascineland.service.SessionManager;
import com.leonidascineland.theme.AppTheme;
import com.leonidascineland.ui.ThemedPanel;
import com.leonidascineland.ui.UIFactory;
import com.leonidascineland.util.ImageUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.io.File;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Account screen supporting:
 * - Login & Registration when logged out
 * - Profile Name & Profile Photo editing (preset avatars OR upload from PC)
 * - Purchased Ticket History
 * - User's Movie Reviews
 * - User's Saved / Watchlist Movies
 */
public class AccountPanel extends ThemedPanel implements SessionManager.SessionListener {
    private static final String[] PRESET_AVATARS = {
            "resource:/assets/avatars/avatar_spartan.png",
            "resource:/assets/avatars/avatar_laci.png",
            "resource:/assets/avatars/avatar_efla.png",
            "resource:/assets/avatars/avatar_gold.png"
    };

    private final UserDAO userDAO = new UserDAO();
    private final TicketDAO ticketDAO = new TicketDAO();
    private final ReviewDAO reviewDAO = new ReviewDAO();
    private final HallReviewDAO hallReviewDAO = new HallReviewDAO();
    private final SavedMovieDAO savedMovieDAO = new SavedMovieDAO();

    private final JPanel bodyHolder;

    public AccountPanel() {
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(4, 4, 12, 4));
        bodyHolder = new JPanel(new BorderLayout());
        bodyHolder.setOpaque(false);
        add(bodyHolder, BorderLayout.CENTER);

        SessionManager.getInstance().addListener(this);
        rebuildView();
    }

    @Override
    public void refreshData() {
        rebuildView();
    }

    @Override
    public void onSessionChanged(AbstractUser currentUser) {
        rebuildView();
    }

    private void rebuildView() {
        bodyHolder.removeAll();
        AbstractUser user = SessionManager.getInstance().getCurrentUser();
        if (user == null) {
            bodyHolder.add(buildAuthView(), BorderLayout.CENTER);
        } else {
            bodyHolder.add(buildLoggedInView(user), BorderLayout.CENTER);
        }
        bodyHolder.revalidate();
        bodyHolder.repaint();
    }

    private JComponent buildAuthView() {
        JPanel wrapper = new JPanel(new GridBagLayout());
        wrapper.setOpaque(false);

        JPanel columns = new JPanel(new GridLayout(1, 2, 20, 0));
        columns.setOpaque(false);
        columns.setPreferredSize(new Dimension(840, 520));

        // Login Card
        UIFactory.GlassCard loginCard = new UIFactory.GlassCard(new BorderLayout(0, 14), 20);
        loginCard.setBorder(new EmptyBorder(22, 24, 22, 24));
        loginCard.add(UIFactory.createTitleLabel("🔑  " + t("account.loginTitle"), 19, theme().goldAccent), BorderLayout.NORTH);

        JPanel loginForm = new JPanel();
        loginForm.setOpaque(false);
        loginForm.setLayout(new BoxLayout(loginForm, BoxLayout.Y_AXIS));

        JTextField loginUserField = UIFactory.createTextField(20);
        JPasswordField loginPassField = UIFactory.createPasswordField(20);
        loginForm.add(formRow(t("account.usernameOrEmail"), loginUserField));
        loginForm.add(Box.createVerticalStrut(12));
        loginForm.add(formRow(t("account.password"), loginPassField));
        loginForm.add(Box.createVerticalStrut(16));

        UIFactory.RoundedButton loginBtn = new UIFactory.RoundedButton(t("account.loginBtn"), UIFactory.RoundedButton.Style.GOLD);
        loginBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        loginBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        loginBtn.addActionListener(e -> {
            String u = loginUserField.getText().trim();
            String p = new String(loginPassField.getPassword());
            if (u.isEmpty() || p.isEmpty()) {
                JOptionPane.showMessageDialog(this, t("account.fillFields"), t("app.title"), JOptionPane.WARNING_MESSAGE);
                return;
            }
            try {
                Optional<AbstractUser> auth = userDAO.authenticate(u, p);
                if (auth.isPresent()) {
                    SessionManager.getInstance().login(auth.get());
                } else {
                    JOptionPane.showMessageDialog(this, t("account.loginError"), t("app.title"), JOptionPane.ERROR_MESSAGE);
                }
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "SQL Error: " + ex.getMessage());
            }
        });
        loginForm.add(loginBtn);
        loginForm.add(Box.createVerticalStrut(18));
        JTextArea hint = UIFactory.createWrappingText(t("account.demoHint"), 12, theme().textSecondary);
        hint.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        loginForm.add(hint);
        loginCard.add(loginForm, BorderLayout.CENTER);

        // Register Card
        UIFactory.GlassCard regCard = new UIFactory.GlassCard(new BorderLayout(0, 14), 20);
        regCard.setBorder(new EmptyBorder(22, 24, 22, 24));
        regCard.add(UIFactory.createTitleLabel("✨  " + t("account.registerTitle"), 19, theme().textPrimary), BorderLayout.NORTH);

        JPanel regForm = new JPanel();
        regForm.setOpaque(false);
        regForm.setLayout(new BoxLayout(regForm, BoxLayout.Y_AXIS));

        JTextField regFullName = UIFactory.createTextField(20);
        JTextField regUsername = UIFactory.createTextField(20);
        JTextField regEmail = UIFactory.createTextField(20);
        JPasswordField regPassword = UIFactory.createPasswordField(20);

        regForm.add(formRow(t("account.fullName"), regFullName));
        regForm.add(Box.createVerticalStrut(6));
        regForm.add(formRow(t("account.username"), regUsername));
        regForm.add(Box.createVerticalStrut(6));
        regForm.add(formRow(t("account.email"), regEmail));
        regForm.add(Box.createVerticalStrut(6));
        regForm.add(formRow(t("account.password"), regPassword));
        regForm.add(Box.createVerticalStrut(10));

        // Student Discount Option (30% off — requires uploading a student certificate)
        final File[] chosenStudentDoc = { null };
        JCheckBox studentCheck = new JCheckBox(t("account.studentCheckbox"));
        studentCheck.setOpaque(false);
        studentCheck.setForeground(theme().goldAccent);
        studentCheck.setFont(UIFactory.font(Font.BOLD, 12));
        studentCheck.setFocusPainted(false);
        studentCheck.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel studentDocBox = new JPanel(new BorderLayout(8, 4));
        studentDocBox.setOpaque(false);
        studentDocBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        studentDocBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        studentDocBox.setBorder(new EmptyBorder(4, 4, 4, 4));

        UIFactory.RoundedButton uploadDocBtn = new UIFactory.RoundedButton(
                t("account.uploadStudentDoc"), UIFactory.RoundedButton.Style.SECONDARY, 12);
        uploadDocBtn.setFont(UIFactory.font(Font.BOLD, 11));
        uploadDocBtn.setEnabled(false);

        JLabel docStatusLbl = UIFactory.createLabel(t("account.studentDocNone"), Font.ITALIC, 11, theme().textSecondary);

        uploadDocBtn.addActionListener(ev -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setFileFilter(new FileNameExtensionFilter(
                    "Öğrenci Belgesi / Student Certificate (PDF, PNG, JPG, JPEG)",
                    "pdf", "png", "jpg", "jpeg"));
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                File f = chooser.getSelectedFile();
                if (f != null && f.exists()) {
                    chosenStudentDoc[0] = f;
                    docStatusLbl.setText("✓ " + t("account.studentDocSelected") + " " + f.getName());
                    docStatusLbl.setForeground(AppTheme.SUCCESS);
                }
            }
        });

        studentCheck.addActionListener(ev -> {
            boolean checked = studentCheck.isSelected();
            uploadDocBtn.setEnabled(checked);
            if (!checked) {
                chosenStudentDoc[0] = null;
                docStatusLbl.setText(t("account.studentDocNone"));
                docStatusLbl.setForeground(theme().textSecondary);
            } else if (chosenStudentDoc[0] == null) {
                docStatusLbl.setForeground(theme().goldAccent);
            }
        });

        studentDocBox.add(uploadDocBtn, BorderLayout.NORTH);
        studentDocBox.add(docStatusLbl, BorderLayout.CENTER);

        regForm.add(studentCheck);
        regForm.add(Box.createVerticalStrut(4));
        regForm.add(studentDocBox);
        regForm.add(Box.createVerticalStrut(10));

        UIFactory.RoundedButton regBtn = new UIFactory.RoundedButton(t("account.registerBtn"), UIFactory.RoundedButton.Style.PRIMARY);
        regBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        regBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        regBtn.addActionListener(e -> {
            String full = regFullName.getText().trim();
            String uname = regUsername.getText().trim();
            String email = regEmail.getText().trim();
            String pass = new String(regPassword.getPassword());
            if (full.isEmpty() || uname.isEmpty() || email.isEmpty() || pass.isEmpty()) {
                JOptionPane.showMessageDialog(this, t("account.fillFields"), t("app.title"), JOptionPane.WARNING_MESSAGE);
                return;
            }
            boolean isStudentReg = studentCheck.isSelected();
            if (isStudentReg && (chosenStudentDoc[0] == null || !chosenStudentDoc[0].exists())) {
                JOptionPane.showMessageDialog(this, t("account.studentDocRequired"), t("app.title"), JOptionPane.WARNING_MESSAGE);
                return;
            }
            try {
                if (userDAO.existsByUsernameOrEmail(uname, email)) {
                    JOptionPane.showMessageDialog(this, t("account.userExists"), t("app.title"), JOptionPane.WARNING_MESSAGE);
                    return;
                }
                AbstractUser newUser;
                if (isStudentReg) {
                    String savedDocPath = ImageUtil.copyUploadedFile(chosenStudentDoc[0], "student_docs", ".pdf");
                    newUser = new StudentUser(
                            0, uname, full, email, PasswordUtil.hash(pass),
                            PRESET_AVATARS[0], savedDocPath, ""
                    );
                } else {
                    newUser = new CustomerUser(
                            0, uname, full, email, PasswordUtil.hash(pass),
                            PRESET_AVATARS[0], ""
                    );
                }
                userDAO.save(newUser);
                JOptionPane.showMessageDialog(
                        this,
                        isStudentReg ? t("account.registerStudentSuccess") : t("account.registerSuccess"),
                        t("app.title"),
                        JOptionPane.INFORMATION_MESSAGE
                );
                SessionManager.getInstance().login(newUser);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(), t("app.title"), JOptionPane.ERROR_MESSAGE);
            }
        });
        regForm.add(regBtn);
        regCard.add(regForm, BorderLayout.CENTER);

        columns.add(loginCard);
        columns.add(regCard);
        wrapper.add(columns);
        return UIFactory.createDarkScrollPane(wrapper);
    }

    private JPanel buildLoggedInView(AbstractUser user) {
        JPanel main = new JPanel(new BorderLayout(0, 14));
        main.setOpaque(false);

        // Profile Summary Header
        UIFactory.GlassCard header = new UIFactory.GlassCard(new BorderLayout(16, 0), 18);
        header.setBorder(new EmptyBorder(14, 20, 14, 20));

        JLabel avatarLbl = new JLabel(ImageUtil.getCircularAvatar(user.getAvatarPath(), 72, theme().goldAccent));
        header.add(avatarLbl, BorderLayout.WEST);

        JPanel userMeta = new JPanel(new GridLayout(3, 1, 0, 2));
        userMeta.setOpaque(false);
        JPanel nameRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        nameRow.setOpaque(false);
        nameRow.add(UIFactory.createTitleLabel(user.getFullName(), 22, theme().textPrimary));
        nameRow.add(new UIFactory.BadgeLabel(
                t(user.getRoleBadgeKey()),
                user.isStudent() ? AppTheme.SUCCESS : theme().goldAccent,
                user.isStudent() ? new Color(10, 28, 16) : new Color(24, 14, 4)
        ));
        userMeta.add(nameRow);
        userMeta.add(UIFactory.createLabel("@" + user.getUsername() + "   •   " + user.getEmail(), Font.PLAIN, 13, theme().textSecondary));
        header.add(userMeta, BorderLayout.CENTER);

        UIFactory.RoundedButton logoutBtn = new UIFactory.RoundedButton("⏻  " + t("account.logoutBtn"), UIFactory.RoundedButton.Style.DANGER);
        logoutBtn.addActionListener(e -> SessionManager.getInstance().logout());
        JPanel rightWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 16));
        rightWrap.setOpaque(false);
        rightWrap.add(logoutBtn);
        header.add(rightWrap, BorderLayout.EAST);

        main.add(header, BorderLayout.NORTH);

        // 4 Account Sub-Tabs
        JTabbedPane tabs = UIFactory.createStyledTabbedPane();

        tabs.addTab("👤  " + t("account.profileTab"), buildProfileEditTab(user));
        tabs.addTab("🎟  " + t("account.ticketsTab"), buildMyTicketsTab(user));
        tabs.addTab("💬  " + t("account.reviewsTab"), buildMyReviewsTab(user));
        tabs.addTab("♥  " + t("account.savedTab"), buildSavedMoviesTab(user));

        main.add(tabs, BorderLayout.CENTER);
        return main;
    }

    private JPanel buildProfileEditTab(AbstractUser user) {
        JPanel wrap = new JPanel(new GridBagLayout());
        wrap.setOpaque(false);

        UIFactory.GlassCard card = new UIFactory.GlassCard(new BorderLayout(24, 0), 18);
        card.setBorder(new EmptyBorder(22, 26, 22, 26));
        card.setPreferredSize(new Dimension(720, user.isStudent() ? 390 : 340));

        final String[] selectedAvatar = { user.getAvatarPath() };

        // Left: Large Avatar Preview + Upload Photo Button
        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        JLabel bigAvatar = new JLabel(ImageUtil.getCircularAvatar(selectedAvatar[0], 130, theme().goldAccent));
        bigAvatar.setAlignmentX(Component.CENTER_ALIGNMENT);

        UIFactory.RoundedButton uploadBtn = new UIFactory.RoundedButton("📷 " + t("account.choosePhoto"), UIFactory.RoundedButton.Style.SECONDARY);
        uploadBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        uploadBtn.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setFileFilter(new FileNameExtensionFilter("Images (PNG, JPG, JPEG)", "png", "jpg", "jpeg"));
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                File chosen = chooser.getSelectedFile();
                try {
                    selectedAvatar[0] = ImageUtil.copyUploadedImage(chosen, "avatars");
                    bigAvatar.setIcon(ImageUtil.getCircularAvatar(selectedAvatar[0], 130, theme().goldAccent));
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "Error copying photo: " + ex.getMessage());
                }
            }
        });

        left.add(Box.createVerticalGlue());
        left.add(bigAvatar);
        left.add(Box.createVerticalStrut(14));
        left.add(uploadBtn);
        left.add(Box.createVerticalGlue());
        card.add(left, BorderLayout.WEST);

        // Right: Full Name Edit + Preset Avatars + Save Button
        JPanel right = new JPanel();
        right.setOpaque(false);
        right.setLayout(new BoxLayout(right, BoxLayout.Y_AXIS));

        JTextField nameField = UIFactory.createTextField(22);
        nameField.setText(user.getFullName());
        right.add(formRow(t("account.fullName"), nameField));
        right.add(Box.createVerticalStrut(16));

        JLabel presetLbl = UIFactory.createLabel(t("account.presetAvatars"), Font.BOLD, 13, theme().textSecondary);
        presetLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        right.add(presetLbl);
        right.add(Box.createVerticalStrut(8));

        JPanel presetsRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        presetsRow.setOpaque(false);
        presetsRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        for (String avPath : PRESET_AVATARS) {
            JButton avBtn = new JButton(ImageUtil.getCircularAvatar(avPath, 54, theme().borderColor));
            avBtn.setOpaque(false);
            avBtn.setContentAreaFilled(false);
            avBtn.setBorderPainted(false);
            avBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            avBtn.addActionListener(e -> {
                selectedAvatar[0] = avPath;
                bigAvatar.setIcon(ImageUtil.getCircularAvatar(avPath, 130, theme().goldAccent));
            });
            presetsRow.add(avBtn);
        }
        right.add(presetsRow);
        right.add(Box.createVerticalStrut(16));

        if (user.isStudent()) {
            JPanel studentInfoRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            studentInfoRow.setOpaque(false);
            studentInfoRow.setAlignmentX(Component.LEFT_ALIGNMENT);
            studentInfoRow.add(new UIFactory.BadgeLabel(t("account.studentStatusActive"), AppTheme.SUCCESS, new Color(10, 28, 16)));
            if (user.getStudentDocPath() != null && !user.getStudentDocPath().isBlank()) {
                File docFile = new File(user.getStudentDocPath());
                UIFactory.RoundedButton viewDocBtn = new UIFactory.RoundedButton(
                        "📄 " + t("account.viewStudentDoc"), UIFactory.RoundedButton.Style.SECONDARY, 12);
                viewDocBtn.setFont(UIFactory.font(Font.BOLD, 11));
                viewDocBtn.setToolTipText(docFile.getName());
                viewDocBtn.addActionListener(ev -> {
                    String p = user.getStudentDocPath().toLowerCase(java.util.Locale.ROOT);
                    if (p.endsWith(".png") || p.endsWith(".jpg") || p.endsWith(".jpeg")) {
                        UIFactory.showPhotoLightbox(
                                SwingUtilities.getWindowAncestor(this),
                                user.getStudentDocPath(),
                                user.getFullName() + " — " + t("account.studentDocLabel"),
                                docFile.getName()
                        );
                    } else if (docFile.exists() && Desktop.isDesktopSupported()) {
                        try {
                            Desktop.getDesktop().open(docFile);
                        } catch (Exception ex) {
                            JOptionPane.showMessageDialog(this, t("account.studentDocLabel") + " " + docFile.getAbsolutePath());
                        }
                    } else {
                        JOptionPane.showMessageDialog(this, t("account.studentDocLabel") + " " + user.getStudentDocPath());
                    }
                });
                studentInfoRow.add(viewDocBtn);
            }
            right.add(studentInfoRow);
            right.add(Box.createVerticalStrut(14));
        }

        UIFactory.RoundedButton saveBtn = new UIFactory.RoundedButton("✓  " + t("account.saveProfile"), UIFactory.RoundedButton.Style.GOLD);
        saveBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        saveBtn.addActionListener(e -> {
            String newName = nameField.getText().trim();
            if (newName.isEmpty()) {
                JOptionPane.showMessageDialog(this, t("account.fillFields"), t("app.title"), JOptionPane.WARNING_MESSAGE);
                return;
            }
            try {
                userDAO.updateProfile(user.getId(), newName, selectedAvatar[0]);
                user.setFullName(newName);
                user.setAvatarPath(selectedAvatar[0]);
                SessionManager.getInstance().updateCurrentUser(user);
                JOptionPane.showMessageDialog(this, t("account.profileUpdated"), t("app.title"), JOptionPane.INFORMATION_MESSAGE);
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "SQL Error: " + ex.getMessage());
            }
        });
        right.add(saveBtn);
        card.add(right, BorderLayout.CENTER);

        wrap.add(card);
        return wrap;
    }

    private JComponent buildMyTicketsTab(AbstractUser user) {
        JPanel list = new UIFactory.ScrollableVerticalPanel();
        list.setBorder(new EmptyBorder(10, 4, 10, 6));

        try {
            List<Ticket> tickets = ticketDAO.findByUserId(user.getId());
            if (tickets.isEmpty()) {
                list.add(UIFactory.createLabel(t("account.noTickets"), Font.ITALIC, 14, theme().textSecondary));
            } else {
                for (Ticket tk : tickets) {
                    UIFactory.GlassCard stub = new UIFactory.GlassCard(new BorderLayout(14, 0), 16);
                    stub.setBorder(new EmptyBorder(10, 14, 10, 14));
                    stub.setMaximumSize(new Dimension(Integer.MAX_VALUE, 102));

                    stub.add(new JLabel(ImageUtil.getRoundedIcon(tk.getPosterPath(), 58, 82, 8)), BorderLayout.WEST);

                    JPanel mid = new JPanel(new GridLayout(3, 1, 0, 2));
                    mid.setOpaque(false);
                    mid.add(UIFactory.createLabel(tk.getMovieTitle(), Font.BOLD, 16, Color.WHITE));
                    mid.add(UIFactory.createLabel(
                            "📍 " + tk.getCity() + " — " + tk.getCinemaName() + " | " + tk.getHallName() + " (" + tk.getHallType() + ")",
                            Font.PLAIN, 13, theme().textSecondary));
                    mid.add(UIFactory.createLabel(
                            "📅 " + tk.getShowDate() + "  ⏰ " + tk.getShowTime() + "   •   #" + tk.getId() + " (" + tk.getPurchasedAt() + ")",
                            Font.PLAIN, 12, new Color(210, 215, 235)));
                    stub.add(mid, BorderLayout.CENTER);

                    JPanel right = new JPanel(new GridLayout(2, 1, 0, 6));
                    right.setOpaque(false);
                    right.add(new UIFactory.BadgeLabel("💺 " + tk.getSeatLabel(), theme().goldAccent, new Color(24, 14, 4)));
                    String priceText = Ticket.formatPrice(tk.getPricePaid()) + (user.isStudent() ? "  🎓" : "");
                    JLabel pr = UIFactory.createLabel(priceText, Font.BOLD, 15, AppTheme.SUCCESS);
                    pr.setHorizontalAlignment(SwingConstants.CENTER);
                    right.add(pr);
                    stub.add(right, BorderLayout.EAST);

                    list.add(stub);
                    list.add(Box.createVerticalStrut(10));
                }
            }
        } catch (SQLException ex) {
            list.add(UIFactory.createLabel("SQL Error: " + ex.getMessage(), Font.PLAIN, 13, AppTheme.DANGER));
        }
        return UIFactory.createDarkScrollPane(list);
    }

    private JComponent buildMyReviewsTab(AbstractUser user) {
        JPanel list = new UIFactory.ScrollableVerticalPanel();
        list.setBorder(new EmptyBorder(10, 4, 10, 6));

        try {
            List<Review> reviews = reviewDAO.findByUserId(user.getId());
            List<HallReview> hallReviews = hallReviewDAO.findByUserId(user.getId());
            if (reviews.isEmpty() && hallReviews.isEmpty()) {
                list.add(UIFactory.createLabel(t("account.noUserReviews"), Font.ITALIC, 14, theme().textSecondary));
            } else {
                for (Review r : reviews) {
                    UIFactory.GlassCard card = new UIFactory.GlassCard(new BorderLayout(12, 4), 14);
                    card.setBorder(new EmptyBorder(12, 16, 12, 16));
                    card.setAlignmentX(Component.LEFT_ALIGNMENT);
                    card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 96));

                    String stars = "★".repeat(Math.max(1, r.getRating())) + "☆".repeat(Math.max(0, 5 - r.getRating()));
                    JLabel head = UIFactory.createTitleLabel("🎬  " + r.getMovieTitle() + "   " + stars, 16, theme().goldAccent);
                    JTextArea body = UIFactory.createWrappingText(r.getComment(), 13, theme().textPrimary);
                    JLabel date = UIFactory.createLabel(r.getCreatedAt(), Font.PLAIN, 11, theme().textSecondary);

                    JPanel left = new JPanel(new BorderLayout(0, 4));
                    left.setOpaque(false);
                    left.add(head, BorderLayout.NORTH);
                    left.add(body, BorderLayout.CENTER);
                    card.add(left, BorderLayout.CENTER);
                    card.add(date, BorderLayout.EAST);

                    list.add(card);
                    list.add(Box.createVerticalStrut(10));
                }
                for (HallReview hr : hallReviews) {
                    UIFactory.GlassCard card = new UIFactory.GlassCard(new BorderLayout(12, 4), 14);
                    card.setBorder(new EmptyBorder(12, 16, 12, 16));
                    card.setAlignmentX(Component.LEFT_ALIGNMENT);
                    card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 96));

                    String stars = "★".repeat(Math.max(1, hr.getRating())) + "☆".repeat(Math.max(0, 5 - hr.getRating()));
                    JLabel head = UIFactory.createTitleLabel(
                            "🏛  " + hr.getCity() + " — " + hr.getCinemaName() + " | " + hr.getHallName() + "   " + stars,
                            15, theme().goldAccent
                    );
                    JTextArea body = UIFactory.createWrappingText(hr.getComment(), 13, theme().textPrimary);
                    JLabel date = UIFactory.createLabel(hr.getCreatedAt(), Font.PLAIN, 11, theme().textSecondary);

                    JPanel left = new JPanel(new BorderLayout(0, 4));
                    left.setOpaque(false);
                    left.add(head, BorderLayout.NORTH);
                    left.add(body, BorderLayout.CENTER);
                    card.add(left, BorderLayout.CENTER);
                    card.add(date, BorderLayout.EAST);

                    list.add(card);
                    list.add(Box.createVerticalStrut(10));
                }
            }
        } catch (SQLException ex) {
            list.add(UIFactory.createLabel("SQL Error: " + ex.getMessage(), Font.PLAIN, 13, AppTheme.DANGER));
        }
        return UIFactory.createDarkScrollPane(list);
    }

    private JComponent buildSavedMoviesTab(AbstractUser user) {
        JPanel list = new UIFactory.ScrollableVerticalPanel();
        list.setBorder(new EmptyBorder(10, 4, 10, 6));

        try {
            List<SavedMovie> saved = savedMovieDAO.findByUserId(user.getId());
            if (saved.isEmpty()) {
                list.add(UIFactory.createLabel(t("account.noSaved"), Font.ITALIC, 14, theme().textSecondary));
            } else {
                for (SavedMovie sm : saved) {
                    Movie m = sm.getMovie();
                    UIFactory.GlassCard card = new UIFactory.GlassCard(new BorderLayout(14, 0), 14);
                    card.setBorder(new EmptyBorder(10, 14, 10, 14));
                    card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 104));

                    card.add(new JLabel(ImageUtil.getRoundedIcon(m.getPosterPath(), 58, 84, 8)), BorderLayout.WEST);

                    JPanel mid = new JPanel(new GridLayout(2, 1, 0, 4));
                    mid.setOpaque(false);
                    mid.add(UIFactory.createLabel(m.getTitle(), Font.BOLD, 16, Color.WHITE));
                    mid.add(UIFactory.createLabel(
                            m.getGenre() + " • " + m.getDurationMinutes() + " " + t("home.minutes")
                                    + " • " + (m.isNowShowing() ? t("movies.nowShowing") : t("movies.comingSoon")),
                            Font.PLAIN, 13, theme().textSecondary));
                    card.add(mid, BorderLayout.CENTER);

                    JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 22));
                    actions.setOpaque(false);
                    UIFactory.RoundedButton openBtn = new UIFactory.RoundedButton(t("home.details"), UIFactory.RoundedButton.Style.GOLD, 14);
                    openBtn.addActionListener(e -> {
                        MovieDetailDialog dlg = new MovieDetailDialog(SwingUtilities.getWindowAncestor(this), m, this::rebuildView);
                        dlg.setVisible(true);
                    });
                    UIFactory.RoundedButton rmBtn = new UIFactory.RoundedButton(t("account.removeSaved"), UIFactory.RoundedButton.Style.DANGER, 14);
                    rmBtn.addActionListener(e -> {
                        try {
                            savedMovieDAO.remove(user.getId(), m.getId());
                            rebuildView();
                        } catch (SQLException ignored) {}
                    });
                    actions.add(openBtn);
                    actions.add(rmBtn);
                    card.add(actions, BorderLayout.EAST);

                    list.add(card);
                    list.add(Box.createVerticalStrut(10));
                }
            }
        } catch (SQLException ex) {
            list.add(UIFactory.createLabel("SQL Error: " + ex.getMessage(), Font.PLAIN, 13, AppTheme.DANGER));
        }
        return UIFactory.createDarkScrollPane(list);
    }

    private JPanel formRow(String label, JComponent input) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setOpaque(false);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        p.add(UIFactory.createLabel(label, Font.BOLD, 12, theme().textSecondary), BorderLayout.NORTH);
        p.add(input, BorderLayout.CENTER);
        return p;
    }

    @Override
    protected void applyTheme(AppTheme theme) {
        rebuildView();
    }

    @Override
    protected void applyLanguage() {
        rebuildView();
    }
}