package com.bloodbank.ui.components;

import com.bloodbank.ui.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.Locale;

/**
 * Small rounded pill used to show statuses and priorities.
 *
 * <p>{@link #toneFor(String)} maps the application's stored status values to a
 * consistent colour, so every screen renders "ACCEPTED" or "REJECTED" the same way.</p>
 */
public class StatusBadge extends JLabel {

    /** Semantic colour of a badge. */
    public enum Tone {
        SUCCESS,
        WARNING,
        DANGER,
        NEUTRAL,
        INFO
    }

    private static final int PAD_X = 10;
    private static final int PILL_HEIGHT = 22;

    private Tone tone;

    public StatusBadge(String text, Tone tone) {
        super(text);
        this.tone = tone;
        setOpaque(false);
        setFont(Theme.font(Font.BOLD, 11));
        setBorder(BorderFactory.createEmptyBorder(2, PAD_X, 2, PAD_X));
    }

    public void apply(String text, Tone tone) {
        setText(text);
        this.tone = tone;
        repaint();
    }

    public void setTone(Tone tone) {
        this.tone = tone;
        repaint();
    }

    public Tone getTone() {
        return tone;
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension size = super.getPreferredSize();
        return new Dimension(size.width, Math.max(size.height, PILL_HEIGHT + 4));
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);

        String text = getText() == null ? "" : getText();
        FontMetrics metrics = g.getFontMetrics(getFont());
        int pillHeight = Math.min(PILL_HEIGHT, Math.max(16, getHeight() - 2));
        int pillWidth = Math.min(getWidth(), metrics.stringWidth(text) + PAD_X * 2);
        int y = (getHeight() - pillHeight) / 2;

        g.setColor(toneBackground());
        g.fillRoundRect(0, y, pillWidth, pillHeight, pillHeight, pillHeight);

        g.setColor(toneForeground());
        g.setFont(getFont());
        int textY = y + (pillHeight - metrics.getHeight()) / 2 + metrics.getAscent();
        g.drawString(text, PAD_X, textY);
        g.dispose();
    }

    private Color toneBackground() {
        return switch (tone) {
            case SUCCESS -> Theme.SUCCESS_SOFT;
            case WARNING -> Theme.WARNING_SOFT;
            case DANGER -> Theme.DANGER_SOFT;
            case INFO -> Theme.INFO_SOFT;
            case NEUTRAL -> Theme.NEUTRAL_SOFT;
        };
    }

    private Color toneForeground() {
        return switch (tone) {
            case SUCCESS -> Theme.SUCCESS;
            case WARNING -> Theme.WARNING_TEXT;
            case DANGER -> Theme.DANGER;
            case INFO -> Theme.INFO;
            case NEUTRAL -> Theme.NEUTRAL;
        };
    }

    /** Maps a stored status/priority value to a badge tone. */
    public static Tone toneFor(String value) {
        if (value == null) {
            return Tone.NEUTRAL;
        }
        return switch (value.trim().toUpperCase(Locale.ROOT)) {
            case "ACCEPTED", "AVAILABLE", "FULFILLED", "APPROVED", "ACTIVE", "COMPLETED" ->
                    Tone.SUCCESS;
            case "PENDING", "PARTIALLY_FULFILLED", "URGENT", "QUARANTINED", "EXPIRING" ->
                    Tone.WARNING;
            case "REJECTED", "EXPIRED", "CRITICAL", "CANCELLED", "FAILED" -> Tone.DANGER;
            case "ISSUED", "RESERVED" -> Tone.INFO;
            default -> Tone.NEUTRAL;
        };
    }

    /** Turns {@code PARTIALLY_FULFILLED} into {@code Partially fulfilled}. */
    public static String humanize(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        String spaced = value.trim().replace('_', ' ').toLowerCase(Locale.ROOT);
        return Character.toUpperCase(spaced.charAt(0)) + spaced.substring(1);
    }
}
