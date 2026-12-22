package com.leonidascineland.ui;

import com.leonidascineland.util.ImageUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.image.BufferedImage;

/**
 * Fast theatrical red-velvet curtain close-and-open transition overlay
 * played when switching between main customer screens (Home, Movies, Halls, Account, Settings).
 */
public class CurtainTransitionOverlay extends JComponent {
    private enum Phase { IDLE, CLOSING, HOLD, OPENING }

    private static final long CLOSE_DURATION_MS = 495L;
    private static final long HOLD_DURATION_MS  = 75L;
    private static final long OPEN_DURATION_MS  = 570L;

    private final BufferedImage curtainImage;
    private final Timer timer;

    private Phase phase = Phase.IDLE;
    private float openRatio = 1.0f; // 1.0 = fully open (off-screen), 0.0 = fully closed in center
    private float startRatio = 1.0f;
    private long phaseStartTime = 0L;
    private Runnable onClosedMidpoint;

    public CurtainTransitionOverlay() {
        this.curtainImage = ImageUtil.loadBufferedImage("resource:/assets/curtain_closed.png");
        setOpaque(false);
        setVisible(false);

        // Absorb stray mouse clicks only while the curtain is actively sweeping
        addMouseListener(new MouseAdapter() {});

        timer = new Timer(12, e -> step());
        timer.setCoalesce(true);
    }

    public boolean isTransitioning() {
        return phase != Phase.IDLE;
    }

    /**
     * Rapidly closes both velvet curtains to the center, runs {@code onMidpointClosed}
     * while the stage is completely covered, and briskly parts them back open.
     */
    public void play(Runnable onMidpointClosed) {
        this.onClosedMidpoint = onMidpointClosed;

        if (phase == Phase.CLOSING) {
            // Already closing toward center; keep momentum and use the updated target callback
            return;
        }

        if (phase == Phase.HOLD) {
            // Already closed in center: immediately swap to the latest target and restart hold briefly
            if (this.onClosedMidpoint != null) {
                Runnable r = this.onClosedMidpoint;
                this.onClosedMidpoint = null;
                r.run();
            }
            phaseStartTime = System.currentTimeMillis();
            return;
        }

        // Start closing from current openRatio (1.0 if IDLE, or intermediate if interrupted while OPENING)
        startRatio = (phase == Phase.IDLE) ? 1.0f : openRatio;
        openRatio = startRatio;
        phase = Phase.CLOSING;
        phaseStartTime = System.currentTimeMillis();
        setVisible(true);
        repaint();
        if (!timer.isRunning()) {
            timer.start();
        }
    }

    private void step() {
        long now = System.currentTimeMillis();
        long elapsed = now - phaseStartTime;

        switch (phase) {
            case CLOSING -> {
                long effectiveDuration = Math.max(180L, (long) (CLOSE_DURATION_MS * Math.max(0.25f, startRatio)));
                float t = Math.min(1.0f, (float) elapsed / effectiveDuration);
                // Crisp ease-in-out curve for brisk velvet sweep inward
                float eased = easeInOutQuad(t);
                openRatio = startRatio * (1.0f - eased);
                repaint();
                if (t >= 1.0f) {
                    openRatio = 0.0f;
                    phase = Phase.HOLD;
                    phaseStartTime = now;
                    if (onClosedMidpoint != null) {
                        Runnable r = onClosedMidpoint;
                        onClosedMidpoint = null;
                        r.run();
                    }
                    repaint();
                }
            }
            case HOLD -> {
                if (elapsed >= HOLD_DURATION_MS) {
                    phase = Phase.OPENING;
                    phaseStartTime = now;
                }
            }
            case OPENING -> {
                float t = Math.min(1.0f, (float) elapsed / OPEN_DURATION_MS);
                // Snappy ease-out curve for quick theatrical reveal
                openRatio = easeOutCubic(t);
                repaint();
                if (t >= 1.0f) {
                    openRatio = 1.0f;
                    phase = Phase.IDLE;
                    timer.stop();
                    setVisible(false);
                }
            }
            case IDLE -> {
                timer.stop();
                setVisible(false);
            }
        }
    }

    private static float easeInOutQuad(float t) {
        return t < 0.5f ? 2f * t * t : 1f - (float) Math.pow(-2f * t + 2f, 2) / 2f;
    }

    private static float easeOutCubic(float t) {
        float inv = 1.0f - t;
        return 1.0f - inv * inv * inv;
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (phase == Phase.IDLE) return;

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        int w = getWidth();
        int h = getHeight();
        int halfW = (w + 1) / 2;
        int shift = Math.round(halfW * openRatio);

        // Subtle darkening behind the closing curtains so the stage feels grounded
        float backdropAlpha = Math.max(0.0f, Math.min(0.45f, (1.0f - openRatio) * 0.45f));
        if (backdropAlpha > 0.01f) {
            g2.setColor(new Color(4, 2, 6, (int) (255 * backdropAlpha)));
            g2.fillRect(0, 0, w, h);
        }

        if (curtainImage != null) {
            int imgHalfW = curtainImage.getWidth() / 2;
            int imgH = curtainImage.getHeight();

            // Left half sweeping from left edge toward center
            g2.drawImage(
                    curtainImage,
                    -shift, 0, halfW - shift, h,
                    0, 0, imgHalfW, imgH,
                    null
            );

            // Right half sweeping from right edge toward center
            g2.drawImage(
                    curtainImage,
                    halfW + shift - 1, 0, w + shift, h,
                    imgHalfW, 0, curtainImage.getWidth(), imgH,
                    null
            );
        } else {
            g2.setColor(new Color(120, 8, 14));
            g2.fillRect(-shift, 0, halfW, h);
            g2.fillRect(halfW + shift - 1, 0, halfW + 1, h);
        }

        // Soft velvet inner edge shadow while curtains are moving
        if (openRatio < 0.98f) {
            int seamAlpha = (int) (135 * (1.0f - openRatio));
            g2.setColor(new Color(0, 0, 0, seamAlpha));
            g2.fillRect(halfW - shift - 6, 0, 6, h);
            g2.fillRect(halfW + shift, 0, 6, h);
        }

        // Subtle golden theater shimmer right as the two curtains kiss closed
        if (openRatio < 0.16f) {
            float shimmer = 1.0f - (openRatio / 0.16f);
            g2.setColor(new Color(242, 198, 98, (int) (90 * shimmer)));
            g2.fillRect(halfW - 1, 0, 2, h);
        }

        g2.dispose();
    }
}
