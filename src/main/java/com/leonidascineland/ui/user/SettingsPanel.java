package com.leonidascineland.ui.user;

import com.leonidascineland.i18n.Language;
import com.leonidascineland.i18n.LocalizationManager;
import com.leonidascineland.theme.AppTheme;
import com.leonidascineland.theme.ThemeManager;
import com.leonidascineland.ui.ThemedPanel;
import com.leonidascineland.ui.UIFactory;
import com.leonidascineland.util.ImageUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

/**
 * Settings screen providing live switching between:
 * 1. Language: Turkish (Türkçe) & English
 * 2. Theme: Laci (deep velvet navy) & Efla (deep velvet aubergine) with live stage previews
 */
public class SettingsPanel extends ThemedPanel {
    private final JPanel container;
    private final BufferedImage miniLeftCurtain;
    private final BufferedImage miniRightCurtain;
    private final BufferedImage miniLogo;

    public SettingsPanel() {
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(4, 4, 12, 4));
        miniLeftCurtain = ImageUtil.loadBufferedImage("resource:/assets/curtain_left.png");
        miniRightCurtain = ImageUtil.loadBufferedImage("resource:/assets/curtain_right.png");
        miniLogo = ImageUtil.loadBufferedImage("resource:/assets/logo_transparent.png");

        container = new UIFactory.ScrollableVerticalPanel();
        container.setBorder(new EmptyBorder(4, 2, 18, 6));
        add(UIFactory.createDarkScrollPane(container), BorderLayout.CENTER);
        rebuild();
    }

    private void rebuild() {
        container.removeAll();
        AppTheme curTheme = ThemeManager.getInstance().getTheme();
        Language curLang = LocalizationManager.getInstance().getLanguage();

        JLabel title = UIFactory.createTitleLabel("⚙  " + t("settings.title"), 24, curTheme.textPrimary);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        container.add(title);
        container.add(Box.createVerticalStrut(16));

        // 1. Language Section Card
        UIFactory.GlassCard langCard = new UIFactory.GlassCard(new BorderLayout(0, 14), 20);
        langCard.setBorder(new EmptyBorder(18, 22, 20, 22));
        langCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        langCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 170));

        JPanel langHead = new JPanel(new GridLayout(2, 1, 0, 4));
        langHead.setOpaque(false);
        langHead.add(UIFactory.createHeaderLabel("🌐  " + t("settings.languageSection"), 17, curTheme.goldAccent));
        langHead.add(UIFactory.createLabel(t("settings.languageDesc"), Font.PLAIN, 13, curTheme.textSecondary));
        langCard.add(langHead, BorderLayout.NORTH);

        JPanel langBtns = new JPanel(new GridLayout(1, 2, 16, 0));
        langBtns.setOpaque(false);
        langBtns.add(buildLanguageChoiceButton(Language.TR, "TR  •  Türkçe", curLang == Language.TR));
        langBtns.add(buildLanguageChoiceButton(Language.EN, "EN  •  English", curLang == Language.EN));
        langCard.add(langBtns, BorderLayout.CENTER);

        container.add(langCard);
        container.add(Box.createVerticalStrut(18));

        // 2. Theme Section Card (Laci vs Efla stacked vertically)
        UIFactory.GlassCard themeCard = new UIFactory.GlassCard(new BorderLayout(0, 16), 20);
        themeCard.setBorder(new EmptyBorder(18, 22, 22, 22));
        themeCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        themeCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 470));

        JPanel themeHead = new JPanel(new GridLayout(2, 1, 0, 4));
        themeHead.setOpaque(false);
        themeHead.add(UIFactory.createHeaderLabel("🎨  " + t("settings.themeSection"), 17, curTheme.goldAccent));
        themeHead.add(UIFactory.createLabel(t("settings.themeDesc"), Font.PLAIN, 13, curTheme.textSecondary));
        themeCard.add(themeHead, BorderLayout.NORTH);

        JPanel themeChoices = new JPanel(new GridLayout(2, 1, 0, 16));
        themeChoices.setOpaque(false);
        themeChoices.add(buildThemePreviewCard(AppTheme.LACI, t("settings.laciDesc"), curTheme == AppTheme.LACI));
        themeChoices.add(buildThemePreviewCard(AppTheme.EFLA, t("settings.eflaDesc"), curTheme == AppTheme.EFLA));
        themeCard.add(themeChoices, BorderLayout.CENTER);

        container.add(themeCard);
        container.revalidate();
        container.repaint();
    }

    private JButton buildLanguageChoiceButton(Language lang, String label, boolean active) {
        UIFactory.RoundedButton btn = new UIFactory.RoundedButton(
                label + (active ? "   ✓ " + t("settings.active") : ""),
                active ? UIFactory.RoundedButton.Style.GOLD : UIFactory.RoundedButton.Style.SECONDARY,
                16
        );
        btn.setFont(UIFactory.headerFont(Font.BOLD, 15));
        btn.setPreferredSize(new Dimension(220, 52));
        btn.addActionListener(e -> LocalizationManager.getInstance().setLanguage(lang));
        return btn;
    }

    private JPanel buildThemePreviewCard(AppTheme targetTheme, String desc, boolean active) {
        UIFactory.GlassCard card = new UIFactory.GlassCard(new BorderLayout(20, 0), 18);
        card.setBorder(new EmptyBorder(14, 16, 14, 18));
        card.setPreferredSize(new Dimension(0, 168));

        // Left: 16:9 miniature cinema stage preview faithfully showing the darkened Laci / Efla palette
        JPanel previewCanvas = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

                int pw = getWidth();
                int ph = getHeight();
                Shape rr = new RoundRectangle2D.Float(2, 2, pw - 4, ph - 4, 14, 14);
                g2.setClip(rr);

                // Deep velvety vertical gradient of targetTheme
                LinearGradientPaint gp = new LinearGradientPaint(
                        0, 2, 0, Math.max(4, ph - 2),
                        new float[]{0.0f, 0.55f, 1.0f},
                        new Color[]{targetTheme.bgTop, targetTheme.bgMid, targetTheme.bgBottom}
                );
                g2.setPaint(gp);
                g2.fillRect(2, 2, pw - 4, ph - 4);

                // Miniature draped side curtains
                int cw = Math.max(24, (int) (pw * 0.13));
                if (miniLeftCurtain != null) {
                    g2.drawImage(miniLeftCurtain, 2, 2, cw, ph - 4, null);
                }
                if (miniRightCurtain != null) {
                    g2.drawImage(miniRightCurtain, pw - cw - 2, 2, cw, ph - 4, null);
                }

                // Miniature top logo + cinema stage card preview cleanly inside the curtains
                int safeX = cw + 10;
                int safeW = Math.max(40, pw - safeX * 2);
                if (miniLogo != null) {
                    int lh = 20;
                    int lw = (int) ((double) miniLogo.getWidth() * lh / Math.max(1, miniLogo.getHeight()));
                    g2.drawImage(miniLogo, (pw - lw) / 2, 9, lw, lh, null);
                }

                // Mock stage glass card inside safe curtain bounds
                int cardY = 36;
                int cardH = Math.max(36, ph - 50);
                g2.setColor(targetTheme.cardBg);
                g2.fillRoundRect(safeX, cardY, safeW, cardH, 10, 10);
                g2.setColor(targetTheme.borderColor);
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(safeX, cardY, safeW, cardH, 10, 10);

                // Mock title + accent pill inside mini card
                g2.setColor(targetTheme.goldAccent);
                g2.fillRoundRect(safeX + 10, cardY + 12, Math.min(64, safeW / 3), 9, 5, 5);
                g2.setColor(new Color(255, 255, 255, 160));
                g2.fillRoundRect(safeX + 10, cardY + 28, Math.min(115, safeW - 20), 6, 3, 3);
                g2.setColor(targetTheme.primaryAccent);
                g2.fillRoundRect(safeX + 10, cardY + 42, Math.min(58, safeW / 3), 13, 6, 6);

                g2.setClip(null);
                g2.setColor(active ? targetTheme.goldAccent : targetTheme.borderColor);
                g2.setStroke(new BasicStroke(active ? 2.6f : 1.3f));
                g2.draw(rr);
                g2.dispose();
            }
        };
        previewCanvas.setOpaque(false);
        previewCanvas.setPreferredSize(new Dimension(250, 138));
        card.add(previewCanvas, BorderLayout.WEST);

        // Center: Theme title, description, and color palette swatches
        JPanel centerInfo = new JPanel();
        centerInfo.setOpaque(false);
        centerInfo.setLayout(new BoxLayout(centerInfo, BoxLayout.Y_AXIS));

        JLabel nameLbl = UIFactory.createTitleLabel(targetTheme.displayName, 22, theme().textPrimary);
        nameLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel descLbl = UIFactory.createLabel(desc, Font.PLAIN, 13, theme().textSecondary);
        descLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel swatches = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        swatches.setOpaque(false);
        swatches.setAlignmentX(Component.LEFT_ALIGNMENT);
        swatches.add(createColorDot(targetTheme.bgMid));
        swatches.add(createColorDot(targetTheme.bgBottom));
        swatches.add(createColorDot(targetTheme.primaryAccent));
        swatches.add(createColorDot(targetTheme.goldAccent));

        centerInfo.add(Box.createVerticalGlue());
        centerInfo.add(nameLbl);
        centerInfo.add(Box.createVerticalStrut(5));
        centerInfo.add(descLbl);
        centerInfo.add(Box.createVerticalStrut(12));
        centerInfo.add(swatches);
        centerInfo.add(Box.createVerticalGlue());
        card.add(centerInfo, BorderLayout.CENTER);

        // Right: Apply / Active button vertically centered
        UIFactory.RoundedButton selectBtn = new UIFactory.RoundedButton(
                active ? "✓ " + t("settings.active") : t("settings.apply"),
                active ? UIFactory.RoundedButton.Style.GOLD : UIFactory.RoundedButton.Style.PRIMARY,
                16
        );
        selectBtn.setFont(UIFactory.headerFont(Font.BOLD, 13));
        selectBtn.setMargin(new Insets(10, 20, 10, 20));
        selectBtn.addActionListener(e -> ThemeManager.getInstance().setTheme(targetTheme));

        JPanel rightWrap = new JPanel(new GridBagLayout());
        rightWrap.setOpaque(false);
        rightWrap.add(selectBtn);
        card.add(rightWrap, BorderLayout.EAST);

        return card;
    }

    private JPanel createColorDot(Color color) {
        JPanel dot = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.fillOval(1, 1, getWidth() - 2, getHeight() - 2);
                g2.setColor(new Color(255, 255, 255, 75));
                g2.drawOval(1, 1, getWidth() - 3, getHeight() - 3);
                g2.dispose();
            }
        };
        dot.setOpaque(false);
        dot.setPreferredSize(new Dimension(18, 18));
        return dot;
    }

    @Override
    protected void applyTheme(AppTheme theme) {
        rebuild();
    }

    @Override
    protected void applyLanguage() {
        rebuild();
    }
}