package com.leonidascineland.ui;

import com.leonidascineland.theme.AppTheme;
import com.leonidascineland.theme.ThemeListener;
import com.leonidascineland.theme.ThemeManager;
import com.leonidascineland.util.ImageUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

/**
 * Root stage canvas that frames Leonidas Cineland in a deep cinema atmosphere:
 * - Deep, velvety vertical stage gradient (Laci midnight navy / Efla dark aubergine)
 * - Soft theatrical vignette + draped red velvet curtains framing the left and right edges
 * - Dynamic curtain-safe horizontal insets so ALL UI content stays strictly between the curtains.
 */
public class StageBackgroundPanel extends JPanel implements ThemeListener {
    private final BufferedImage leftCurtain;
    private final BufferedImage rightCurtain;
    private final JPanel contentHolder;
    private int lastSafeInset = -1;

    public StageBackgroundPanel() {
        super(new BorderLayout());
        setOpaque(true);
        leftCurtain = ImageUtil.loadBufferedImage("resource:/assets/curtain_left.png");
        rightCurtain = ImageUtil.loadBufferedImage("resource:/assets/curtain_right.png");

        contentHolder = new JPanel(new BorderLayout());
        contentHolder.setOpaque(false);
        updateSafeMargins(1340);
        add(contentHolder, BorderLayout.CENTER);

        ThemeManager.getInstance().addListener(this);
    }

    public static int computeCurtainWidth(int panelWidth) {
        int effectiveW = panelWidth > 0 ? panelWidth : 1340;
        return Math.max(92, Math.min(162, (int) (effectiveW * 0.105)));
    }

    public static int computeSafeHorizontalInset(int panelWidth) {
        // Widest top drape reaches ~93% of curtainW; add 20px clear breathing room on each side
        return computeCurtainWidth(panelWidth) + 20;
    }

    private void updateSafeMargins(int panelWidth) {
        int safeInset = computeSafeHorizontalInset(panelWidth);
        if (safeInset != lastSafeInset) {
            lastSafeInset = safeInset;
            contentHolder.setBorder(BorderFactory.createEmptyBorder(4, safeInset, 14, safeInset));
        }
    }

    @Override
    public void doLayout() {
        updateSafeMargins(getWidth());
        super.doLayout();
    }

    public JPanel getContentHolder() {
        return contentHolder;
    }

    @Override
    public void onThemeChanged(AppTheme newTheme) {
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        AppTheme th = ThemeManager.getInstance().getTheme();
        int w = getWidth();
        int h = getHeight();

        // Deep velvety vertical cinema gradient
        LinearGradientPaint gp = new LinearGradientPaint(
                0, 0, 0, Math.max(1, h),
                new float[]{0.0f, 0.55f, 1.0f},
                new Color[]{th.bgTop, th.bgMid, th.bgBottom}
        );
        g2.setPaint(gp);
        g2.fillRect(0, 0, w, h);

        // Subtle side shadow vignette near curtains to deepen stage focus
        int vignetteW = Math.max(120, (int) (w * 0.18));
        g2.setPaint(new GradientPaint(0, 0, new Color(0, 0, 0, 145), vignetteW, 0, new Color(0, 0, 0, 0)));
        g2.fillRect(0, 0, vignetteW, h);
        g2.setPaint(new GradientPaint(w - vignetteW, 0, new Color(0, 0, 0, 0), w, 0, new Color(0, 0, 0, 145)));
        g2.fillRect(w - vignetteW, 0, vignetteW, h);

        // Draw draped red velvet side curtains
        int curtainW = computeCurtainWidth(w);
        if (leftCurtain != null) {
            g2.drawImage(leftCurtain, 0, 0, curtainW, h, null);
        }
        if (rightCurtain != null) {
            g2.drawImage(rightCurtain, w - curtainW, 0, curtainW, h, null);
        }

        g2.dispose();
    }
}