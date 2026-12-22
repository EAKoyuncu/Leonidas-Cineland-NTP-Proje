package com.leonidascineland.util;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Utility class for loading, caching, rounding, and storing movie posters, avatars, and UI textures.
 */
public final class ImageUtil {
    private static final Map<String, BufferedImage> RAW_CACHE = new ConcurrentHashMap<>();
    private static final Map<String, ImageIcon> ICON_CACHE = new ConcurrentHashMap<>();

    private ImageUtil() {}

    public static BufferedImage loadBufferedImage(String path) {
        if (path == null || path.isBlank()) return null;
        return RAW_CACHE.computeIfAbsent(path, key -> {
            try {
                String normalized = key.replace('\\', '/');
                if (normalized.startsWith("resource:")) {
                    String resPath = normalized.substring("resource:".length());
                    try (InputStream is = ImageUtil.class.getResourceAsStream(resPath)) {
                        if (is != null) return ImageIO.read(is);
                    }
                } else {
                    File f = new File(normalized);
                    if (f.exists()) return ImageIO.read(f);
                    // Fallback try as classpath resource directly or under /assets/
                    try (InputStream is = ImageUtil.class.getResourceAsStream(normalized.startsWith("/") ? normalized : "/" + normalized)) {
                        if (is != null) return ImageIO.read(is);
                    }
                    if (normalized.startsWith("data/")) {
                        String assetFallback = "/assets/" + normalized.substring("data/".length());
                        try (InputStream is = ImageUtil.class.getResourceAsStream(assetFallback)) {
                            if (is != null) return ImageIO.read(is);
                        }
                    }
                }
            } catch (Exception ignored) {
            }
            return null;
        });
    }

    public static ImageIcon getScaledIcon(String path, int width, int height) {
        String cacheKey = path + "|" + width + "x" + height + "|rect";
        return ICON_CACHE.computeIfAbsent(cacheKey, k -> {
            BufferedImage src = loadBufferedImage(path);
            if (src == null) return new ImageIcon(createPlaceholder(width, height, "LC"));
            return new ImageIcon(scaleCover(src, width, height));
        });
    }

    public static ImageIcon getRoundedIcon(String path, int width, int height, int arc) {
        String cacheKey = path + "|" + width + "x" + height + "|r" + arc;
        return ICON_CACHE.computeIfAbsent(cacheKey, k -> {
            BufferedImage src = loadBufferedImage(path);
            BufferedImage scaled = (src != null) ? scaleCover(src, width, height) : createPlaceholder(width, height, "FILM");
            BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = out.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setClip(new RoundRectangle2D.Float(0, 0, width, height, arc, arc));
            g2.drawImage(scaled, 0, 0, null);
            g2.dispose();
            return new ImageIcon(out);
        });
    }

    public static ImageIcon getCircularAvatar(String path, int size, Color borderColor) {
        String cacheKey = path + "|" + size + "|circ|" + (borderColor != null ? borderColor.getRGB() : 0);
        return ICON_CACHE.computeIfAbsent(cacheKey, k -> {
            BufferedImage src = loadBufferedImage(path);
            BufferedImage scaled = (src != null) ? scaleCover(src, size, size) : createPlaceholder(size, size, "U");
            BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = out.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setClip(new Ellipse2D.Float(2, 2, size - 4, size - 4));
            g2.drawImage(scaled, 0, 0, null);
            g2.setClip(null);
            if (borderColor != null) {
                g2.setColor(borderColor);
                g2.setStroke(new BasicStroke(2.5f));
                g2.draw(new Ellipse2D.Float(2, 2, size - 4, size - 4));
            }
            g2.dispose();
            return new ImageIcon(out);
        });
    }

    public static ImageIcon getLogoIcon(int height) {
        String cacheKey = "logo_transparent|" + height;
        return ICON_CACHE.computeIfAbsent(cacheKey, k -> {
            BufferedImage src = loadBufferedImage("resource:/assets/logo_transparent.png");
            if (src == null) return new ImageIcon(createPlaceholder(height, height, "LC"));
            int w = Math.max(1, (int) Math.round((double) src.getWidth() * height / src.getHeight()));
            BufferedImage out = new BufferedImage(w, height, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = out.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.drawImage(src, 0, 0, w, height, null);
            g2.dispose();
            return new ImageIcon(out);
        });
    }

    public static String copyUploadedImage(File sourceFile, String subDir) throws Exception {
        return copyUploadedFile(sourceFile, subDir, ".png");
    }

    public static String copyUploadedFile(File sourceFile, String subDir, String defaultExt) throws Exception {
        File dir = new File("data/" + subDir);
        if (!dir.exists()) dir.mkdirs();
        String name = sourceFile.getName();
        String ext = defaultExt;
        int dot = name.lastIndexOf('.');
        if (dot >= 0) ext = name.substring(dot);
        String uniqueName = subDir + "_" + System.currentTimeMillis() + ext;
        Path target = new File(dir, uniqueName).toPath();
        Files.copy(sourceFile.toPath(), target, StandardCopyOption.REPLACE_EXISTING);
        return target.toString().replace('\\', '/');
    }

    private static BufferedImage scaleCover(BufferedImage src, int targetW, int targetH) {
        double scaleX = (double) targetW / src.getWidth();
        double scaleY = (double) targetH / src.getHeight();
        double scale = Math.max(scaleX, scaleY);
        int drawW = (int) Math.ceil(src.getWidth() * scale);
        int drawH = (int) Math.ceil(src.getHeight() * scale);
        int x = (targetW - drawW) / 2;
        int y = (targetH - drawH) / 2;

        BufferedImage out = new BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = out.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.drawImage(src, x, y, drawW, drawH, null);
        g2.dispose();
        return out;
    }

    private static BufferedImage createPlaceholder(int w, int h, String label) {
        BufferedImage img = new BufferedImage(Math.max(1, w), Math.max(1, h), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setColor(new Color(18, 22, 44));
        g2.fillRect(0, 0, w, h);
        g2.setColor(new Color(224, 176, 84));
        g2.setFont(com.leonidascineland.ui.UIFactory.titleFont(Font.BOLD, Math.max(12, Math.min(w, h) / 4)));
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(label, (w - fm.stringWidth(label)) / 2, (h + fm.getAscent()) / 2 - 2);
        g2.dispose();
        return img;
    }
}