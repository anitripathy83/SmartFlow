package com.smartflow.ui;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.border.Border;
import javax.swing.border.TitledBorder;
import java.awt.Color;
import java.awt.Font;

/** Colours and fonts shared by all SmartFlow windows. */
public final class UiTheme {

    public static final Color PRIMARY = new Color(0x0D47A1);
    public static final Color ACCENT = new Color(0x00897B);
    public static final Color DANGER = new Color(0xC62828);
    public static final Color PANEL_BG = new Color(0xF4F6F9);
    public static final Color CARD_BG = Color.WHITE;
    public static final Color TEXT_MUTED = new Color(0x607080);
    public static final Color FIXED_COLOR = new Color(0x90A4AE);
    public static final Color ADAPTIVE_COLOR = new Color(0x00897B);

    public static final Font TITLE = new Font(Font.SANS_SERIF, Font.BOLD, 13);
    public static final Font SMALL = new Font(Font.SANS_SERIF, Font.PLAIN, 11);
    public static final Font VALUE = new Font(Font.SANS_SERIF, Font.BOLD, 19);
    public static final Font MONO = new Font(Font.MONOSPACED, Font.PLAIN, 12);

    private UiTheme() {
    }

    /** Gives a component a titled section border. */
    public static void section(JComponent c, String title) {
        TitledBorder tb = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(0xCFD8DC)), title);
        tb.setTitleFont(TITLE);
        tb.setTitleColor(PRIMARY);
        Border padding = BorderFactory.createEmptyBorder(2, 6, 6, 6);
        c.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(4, 4, 4, 4),
                BorderFactory.createCompoundBorder(tb, padding)));
    }

    /** @return true if a strategy name belongs to the adaptive family */
    public static boolean isAdaptive(String strategyName) {
        return strategyName != null && strategyName.startsWith("Adaptive");
    }
}
