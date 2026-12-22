package com.leonidascineland;

import com.leonidascineland.db.DatabaseManager;
import com.leonidascineland.ui.MainFrame;
import com.leonidascineland.ui.UIFactory;

import javax.swing.*;
import java.awt.*;

/**
 * Entry point for Leonidas Cineland Desktop Application.
 */
public class Main {
    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");

        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            UIManager.put("OptionPane.background", new Color(11, 14, 28));
            UIManager.put("Panel.background", new Color(11, 14, 28));
            UIManager.put("OptionPane.messageForeground", new Color(244, 246, 252));
            UIManager.put("OptionPane.messageFont", UIFactory.bodyFont(Font.PLAIN, 13));
            UIManager.put("OptionPane.buttonFont", UIFactory.headerFont(Font.BOLD, 12));
            UIManager.put("ToolTip.font", UIFactory.bodyFont(Font.PLAIN, 12));
            UIManager.put("TabbedPane.contentOpaque", Boolean.FALSE);
            UIManager.put("TabbedPane.selected", new Color(224, 176, 84));
            UIManager.put("TabbedPane.foreground", Color.WHITE);
        } catch (Exception ignored) {
        }

        // Initialize SQLite relational database & seed initial cinema data
        DatabaseManager.getInstance();

        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame();
            frame.setVisible(true);
        });
    }
}