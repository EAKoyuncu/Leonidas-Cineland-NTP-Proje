package com.leonidascineland.ui;

import com.leonidascineland.i18n.LocalizationManager;
import com.leonidascineland.util.ImageUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;

/**
 * Interactive welcome curtain overlay using Giriş.png.
 * When the user clicks the closed red velvet curtain, the curtain splits in half
 * and smoothly opens toward both left and right sides to reveal the Home interface underneath!
 */
public class CurtainSplashPanel extends JComponent {
    private final BufferedImage curtainImage;
    private final BufferedImage logoImage;
    private final Runnable onOpened;

    private boolean opening = false;
    private float progress = 0.0f; // 0 = closed, 1 = fully opened
    private float pulsePhase = 0.0f;
    private final Timer pulseTimer;
    private Timer openTimer;

    public CurtainSplashPanel(Runnable onOpened) {
        this.onOpened = onOpened;
        this.curtainImage = ImageUtil.loadBufferedImage("resource:/assets/curtain_closed.png");
        this.logoImage = ImageUtil.loadBufferedImage("resource:/assets/logo_transparent.png");

        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        // Gentle pulsing glow on "Click to open curtain" prompt
        pulseTimer = new Timer(40, e -> {
            if (!opening) {
                pulsePhase += 0.12f;
                repaint();
            }
        });
        pulseTimer.start();

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                startOpening();
            }
        });
    }

    public void startOpening() {
        if (opening) return;
        opening = true;
        pulseTimer.stop();
        setCursor(Cursor.getDefaultCursor());

        long startTime = System.currentTimeMillis();
        final long durationMs = 900L;

        openTimer = new Timer(16, e -> {
            long elapsed = System.currentTimeMillis() - startTime;
            float t = Math.min(1.0f, (float) elapsed / durationMs);
            // Smooth cubic ease-in-out curve
            progress = t < 0.5f ? 4f * t * t * t : 1f - (float) Math.pow(-2f * t + 2f, 3) / 2f;
            repaint();
            if (t >= 1.0f) {
                openTimer.stop();
                setVisible(false);
                if (onOpened != null) {
                    onOpened.run();
                }
            }
        });
        openTimer.start();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        int w = getWidth();
        int h = getHeight();
        int halfW = w / 2;
        int shift = (int) (halfW * progress);

        if (curtainImage != null) {
            int imgHalfW = curtainImage.getWidth() / 2;
            int imgH = curtainImage.getHeight();

            // Left half of Giriş.png sliding left
            g2.drawImage(
                    curtainImage,
                    -shift, 0, halfW - shift, h,
                    0, 0, imgHalfW, imgH,
                    null
            );

            // Right half of Giriş.png sliding right
            g2.drawImage(
                    curtainImage,
                    halfW + shift, 0, w + shift, h,
                    imgHalfW, 0, curtainImage.getWidth(), imgH,
                    null
            );

            // Soft velvet seam shadow down the center while parting
            if (progress < 0.95f) {
                int seamAlpha = (int) (130 * (1.0f - progress));
                g2.setColor(new Color(0, 0, 0, seamAlpha));
                g2.fillRect(halfW - shift - 6, 0, 6, h);
                g2.fillRect(halfW + shift, 0, 6, h);
            }
        } else {
            g2.setColor(new Color(120, 8, 14));
            g2.fillRect(-shift, 0, halfW, h);
            g2.fillRect(halfW + shift, 0, halfW, h);
        }

        // Welcome branding & click prompt overlay (fades out rapidly as curtains part)
        float textAlpha = Math.max(0.0f, 1.0f - progress * 2.6f);
        if (textAlpha > 0.02f) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, textAlpha));

            int centerX = w / 2;
            int centerY = h / 2 - 24;

            // Golden spotlight halo behind logo
            RadialGradientPaint glow = new RadialGradientPaint(
                    centerX, centerY - 35, 175,
                    new float[]{0f, 1f},
                    new Color[]{new Color(255, 200, 90, 95), new Color(255, 200, 90, 0)}
            );
            g2.setPaint(glow);
            g2.fillOval(centerX - 175, centerY - 210, 350, 350);

            if (logoImage != null) {
                int logoH = 165;
                int logoW = (int) ((double) logoImage.getWidth() * logoH / logoImage.getHeight());
                g2.drawImage(logoImage, centerX - logoW / 2, centerY - 140, logoW, logoH, null);
            }

            // Company Title: LEONIDAS CINELAND (Prestige theatrical serif)
            g2.setFont(UIFactory.titleFont(Font.BOLD, 50));
            String title = "LEONIDAS CINELAND";
            FontMetrics fmTitle = g2.getFontMetrics();
            int titleW = fmTitle.stringWidth(title);
            g2.setColor(new Color(0, 0, 0, 175));
            g2.drawString(title, centerX - titleW / 2 + 3, centerY + 86);
            g2.setColor(new Color(238, 198, 112));
            g2.drawString(title, centerX - titleW / 2, centerY + 83);

            // Subtitle (Cinema marquee sans)
            LocalizationManager loc = LocalizationManager.getInstance();
            String sub = loc.get("splash.subtitle");
            g2.setFont(UIFactory.marqueeFont(Font.BOLD, 14));
            FontMetrics fmSub = g2.getFontMetrics();
            g2.setColor(new Color(246, 228, 196));
            g2.drawString(sub, centerX - fmSub.stringWidth(sub) / 2, centerY + 114);

            // Pulsing interactive pill prompt
            float pulse = 0.72f + 0.28f * (float) Math.sin(pulsePhase);
            String clickText = "✦  " + loc.get("splash.click") + "  ✦";
            g2.setFont(UIFactory.marqueeFont(Font.BOLD, 14));
            FontMetrics fmClick = g2.getFontMetrics();
            int pillW = fmClick.stringWidth(clickText) + 52;
            int pillH = 44;
            int pillX = centerX - pillW / 2;
            int pillY = centerY + 150;

            g2.setColor(new Color(18, 4, 8, (int) (185 * pulse)));
            g2.fillRoundRect(pillX, pillY, pillW, pillH, 24, 24);
            g2.setColor(new Color(245, 195, 85, (int) (235 * pulse)));
            g2.setStroke(new BasicStroke(2f));
            g2.drawRoundRect(pillX, pillY, pillW, pillH, 24, 24);

            g2.setColor(Color.WHITE);
            g2.drawString(clickText, centerX - fmClick.stringWidth(clickText) / 2, pillY + 28);
        }

        g2.dispose();
    }
}