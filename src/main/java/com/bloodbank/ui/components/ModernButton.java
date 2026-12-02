package com.bloodbank.ui.components;

import com.bloodbank.ui.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Flat, rounded button with hover and pressed states.
 *
 * <p>The fill colour is read from {@link #getBackground()}, so callers can still
 * change a button's colour (for example the active sidebar item) with
 * {@code setBackground(...)}.</p>
 */
public class ModernButton extends JButton {

    /** Visual weight of a button. */
    public enum Variant {
        PRIMARY,
        SECONDARY,
        GHOST,
        DANGER,
        NAV
    }

    private final Variant variant;
    private int radius = Theme.CONTROL_RADIUS;
    private Color baseForeground;

    public ModernButton(String text, Variant variant) {
        super(text);
        this.variant = variant;

        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setFont(Theme.font(Font.BOLD, 13));
        setBorder(BorderFactory.createEmptyBorder(9, 16, 9, 16));
        applyVariantColors();
    }

    public Variant getVariant() {
        return variant;
    }

    public void setRadius(int radius) {
        this.radius = radius;
        repaint();
    }

    private void applyVariantColors() {
        switch (variant) {
            case PRIMARY -> {
                setBackground(Theme.ACCENT);
                baseForeground = Color.WHITE;
            }
            case DANGER -> {
                setBackground(Theme.DANGER);
                baseForeground = Color.WHITE;
            }
            case SECONDARY -> {
                setBackground(Theme.CARD);
                baseForeground = Theme.TEXT;
            }
            case GHOST -> {
                setBackground(Theme.BACKGROUND);
                baseForeground = Theme.TEXT;
            }
            case NAV -> {
                setBackground(Theme.SIDEBAR);
                baseForeground = Theme.SIDEBAR_TEXT;
            }
        }
        setForeground(baseForeground);
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        if (baseForeground != null) {
            setForeground(enabled
                    ? baseForeground
                    : Theme.mix(baseForeground, Theme.BACKGROUND, 0.55f));
        }
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension size = super.getPreferredSize();
        return new Dimension(size.width, Math.max(size.height, Theme.CONTROL_HEIGHT));
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);

        int width = getWidth();
        int height = getHeight();
        int arc = Math.max(0, Math.min(radius, Math.min(width, height)));

        Color base = getBackground();
        Color fill = base;
        if (!isEnabled()) {
            fill = Theme.mix(base, Theme.BACKGROUND, 0.55f);
        } else if (getModel().isPressed() && getModel().isArmed()) {
            fill = Theme.darken(base, 0.10f);
        } else if (getModel().isRollover()) {
            fill = Theme.lighten(base, 0.08f);
        }

        g.setColor(fill);
        g.fillRoundRect(0, 0, width - 1, height - 1, arc, arc);

        if (variant == Variant.SECONDARY || variant == Variant.GHOST) {
            g.setColor(Theme.BORDER);
            g.drawRoundRect(0, 0, width - 1, height - 1, arc, arc);
        }

        if (isFocusOwner() && isEnabled()) {
            g.setColor(filledVariant() ? new Color(255, 255, 255, 170) : Theme.ACCENT);
            g.setStroke(new BasicStroke(2f));
            g.drawRoundRect(2, 2, width - 5, height - 5,
                    Math.max(0, arc - 4), Math.max(0, arc - 4));
        }
        g.dispose();

        // Draws the text/icon only; the background was painted above.
        super.paintComponent(graphics);
    }

    private boolean filledVariant() {
        return variant == Variant.PRIMARY || variant == Variant.DANGER;
    }
}
