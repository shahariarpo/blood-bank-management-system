package com.bloodbank.ui.theme;

import com.formdev.flatlaf.FlatIntelliJLaf;

import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.List;

/**
 * Single source of truth for the application's design tokens and look and feel.
 *
 * <p>Every colour, font and corner radius used by the Swing UI comes from here so
 * that screens stay visually consistent. {@link #install()} must run once, before
 * any window is created.</p>
 */
public final class Theme {

    // ---- Palette (AGENT.md design system) ---------------------------------
    public static final Color BACKGROUND = new Color(0xF5F6F8);
    public static final Color CARD = Color.WHITE;
    public static final Color SIDEBAR = new Color(0x20242C);
    public static final Color ACCENT = new Color(0xD93644);
    public static final Color ACCENT_DARK = new Color(0xBE2C39);
    public static final Color ACCENT_SOFT = new Color(0xFDECEE);
    public static final Color TEXT = new Color(0x20242C);
    public static final Color TEXT_MUTED = new Color(0x858B98);
    public static final Color BORDER = new Color(0xE9EBEF);
    public static final Color SUCCESS = new Color(0x16A36A);
    public static final Color SUCCESS_SOFT = new Color(0xE7F6EF);
    public static final Color WARNING = new Color(0xE9A23B);
    public static final Color WARNING_TEXT = new Color(0xA96F14);
    public static final Color WARNING_SOFT = new Color(0xFDF3E4);
    public static final Color DANGER = new Color(0xD93644);
    public static final Color DANGER_SOFT = new Color(0xFDECEE);
    public static final Color INFO = new Color(0x2F6FDB);
    public static final Color INFO_SOFT = new Color(0xEAF1FB);
    public static final Color NEUTRAL = new Color(0x5B6270);
    public static final Color NEUTRAL_SOFT = new Color(0xF0F2F5);

    // Neutral surfaces used by tables and headers.
    public static final Color HEADER_BACKGROUND = new Color(0xFAFBFC);
    public static final Color ROW_ALTERNATE = new Color(0xFAFBFC);
    public static final Color ROW_HOVER = new Color(0xF1F3F7);
    public static final Color SIDEBAR_TEXT = new Color(0xE2E8F0);
    public static final Color SHADOW = new Color(0x20, 0x24, 0x2C, 18);

    // ---- Metrics ----------------------------------------------------------
    public static final int RADIUS = 10;
    public static final int CONTROL_RADIUS = 10;
    public static final int CONTROL_HEIGHT = 38;
    public static final int TABLE_ROW_HEIGHT = 36;

    private static final List<String> PREFERRED_FAMILIES =
            List.of("Inter", "Noto Sans", "Cantarell", "DejaVu Sans");

    private static final String FAMILY = resolveFamily();
    private static boolean installed;

    private Theme() {
        // Utility class - no instances.
    }

    /** Installs FlatLaf and the global UI defaults. Safe to call more than once. */
    public static void install() {
        if (installed) {
            return;
        }
        FlatIntelliJLaf.setup();

        UIManager.put("defaultFont", font(Font.PLAIN, 13));
        UIManager.put("Panel.background", BACKGROUND);
        UIManager.put("Component.arc", CONTROL_RADIUS);
        UIManager.put("Button.arc", CONTROL_RADIUS);
        UIManager.put("TextComponent.arc", CONTROL_RADIUS);
        UIManager.put("ComboBox.arc", CONTROL_RADIUS);
        UIManager.put("Popup.arc", CONTROL_RADIUS);
        UIManager.put("Component.focusColor", ACCENT);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("Component.arrowType", "chevron");
        UIManager.put("ScrollBar.thumbArc", CONTROL_RADIUS);
        UIManager.put("ScrollBar.width", 12);
        UIManager.put("ScrollBar.showButtons", false);
        UIManager.put("Table.showHorizontalLines", false);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("Table.selectionBackground", ACCENT_SOFT);
        UIManager.put("Table.selectionInactiveBackground", ACCENT_SOFT);
        UIManager.put("Table.selectionForeground", TEXT);
        UIManager.put("Table.selectionInactiveForeground", TEXT);
        UIManager.put("OptionPane.messageForeground", TEXT);
        UIManager.put("SplitPane.dividerSize", 6);
        UIManager.put("ToolTip.background", SIDEBAR);
        UIManager.put("ToolTip.foreground", Color.WHITE);

        installed = true;
    }

    /** Returns the preferred UI font at the given size. */
    public static Font font(int size) {
        return font(Font.PLAIN, size);
    }

    /** Returns the preferred UI font with the given style and size. */
    public static Font font(int style, int size) {
        return new Font(FAMILY, style, size);
    }

    /** Blends two colours; {@code ratio} 0 returns {@code a}, 1 returns {@code b}. */
    public static Color mix(Color a, Color b, float ratio) {
        float r = Math.max(0f, Math.min(1f, ratio));
        return new Color(
                Math.round(a.getRed() + (b.getRed() - a.getRed()) * r),
                Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * r),
                Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * r));
    }

    public static Color lighten(Color color, float amount) {
        return mix(color, Color.WHITE, amount);
    }

    public static Color darken(Color color, float amount) {
        return mix(color, Color.BLACK, amount);
    }

    private static String resolveFamily() {
        try {
            if (!GraphicsEnvironment.isHeadless()) {
                List<String> available = List.of(GraphicsEnvironment
                        .getLocalGraphicsEnvironment()
                        .getAvailableFontFamilyNames());
                for (String candidate : PREFERRED_FAMILIES) {
                    if (available.contains(candidate)) {
                        return candidate;
                    }
                }
            }
        } catch (RuntimeException ignored) {
            // Fall through to the logical font.
        }
        return Font.SANS_SERIF;
    }
}
