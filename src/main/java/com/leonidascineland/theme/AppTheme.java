package com.leonidascineland.theme;

import java.awt.Color;

/**
 * Defines the two signature themes of Leonidas Cineland in deep, velvety cinema tones:
 * - LACI: Midnight Obsidian & Deep Velvet Navy
 * - EFLA: Deep Velvet Aubergine & Dark Plum
 */
public enum AppTheme {
    LACI(
            "Laci",
            new Color(4, 5, 11),              // bgTop: cinema obsidian
            new Color(10, 15, 34),            // bgMid: deep midnight navy
            new Color(17, 25, 58),            // bgBottom: dark velvety navy
            new Color(10, 14, 30, 230),       // cardBg: smoky dark navy glass
            new Color(17, 23, 48, 242),       // cardBgHover: subtle lift
            new Color(7, 10, 22, 245),        // inputBg: deep dark input
            new Color(52, 82, 162),           // primaryAccent: dignified muted royal navy
            new Color(224, 176, 84),          // goldAccent: refined champagne cinema gold
            new Color(88, 114, 178, 78),      // borderColor: delicate subtle hairline
            new Color(244, 246, 252),         // textPrimary: crisp cinema white
            new Color(162, 174, 206),         // textSecondary: calm muted silver-blue
            new Color(18, 25, 54)             // tableHeaderBg: deep navy header
    ),
    EFLA(
            "Efla",
            new Color(7, 3, 10),              // bgTop: theatrical black-plum
            new Color(25, 9, 30),             // bgMid: dark smoky plum
            new Color(46, 15, 52),            // bgBottom: deep velvet aubergine
            new Color(20, 8, 26, 230),        // cardBg: dark aubergine glass
            new Color(34, 14, 42, 242),       // cardBgHover: velvety hover lift
            new Color(14, 6, 19, 245),        // inputBg: deep plum input
            new Color(128, 46, 126),          // primaryAccent: muted wine-orchid plum
            new Color(226, 178, 86),          // goldAccent: warm antique cinema gold
            new Color(156, 86, 154, 78),      // borderColor: delicate plum hairline
            new Color(248, 244, 250),         // textPrimary: soft warm white
            new Color(192, 164, 196),         // textSecondary: muted dusty lavender
            new Color(38, 14, 44)             // tableHeaderBg: deep plum header
    );

    public final String displayName;
    public final Color bgTop;
    public final Color bgMid;
    public final Color bgBottom;
    public final Color cardBg;
    public final Color cardBgHover;
    public final Color inputBg;
    public final Color primaryAccent;
    public final Color goldAccent;
    public final Color borderColor;
    public final Color textPrimary;
    public final Color textSecondary;
    public final Color tableHeaderBg;

    AppTheme(String displayName, Color bgTop, Color bgMid, Color bgBottom,
             Color cardBg, Color cardBgHover, Color inputBg,
             Color primaryAccent, Color goldAccent, Color borderColor,
             Color textPrimary, Color textSecondary, Color tableHeaderBg) {
        this.displayName = displayName;
        this.bgTop = bgTop;
        this.bgMid = bgMid;
        this.bgBottom = bgBottom;
        this.cardBg = cardBg;
        this.cardBgHover = cardBgHover;
        this.inputBg = inputBg;
        this.primaryAccent = primaryAccent;
        this.goldAccent = goldAccent;
        this.borderColor = borderColor;
        this.textPrimary = textPrimary;
        this.textSecondary = textSecondary;
        this.tableHeaderBg = tableHeaderBg;
    }

    public static final Color DANGER = new Color(188, 44, 58);
    public static final Color SUCCESS = new Color(46, 168, 106);
    public static final Color SEAT_AVAILABLE = new Color(48, 146, 104);
    public static final Color SEAT_SELECTED = new Color(226, 178, 76);
    public static final Color SEAT_OCCUPIED = new Color(156, 38, 50);
}