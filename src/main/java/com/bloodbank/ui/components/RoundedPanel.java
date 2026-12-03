package com.bloodbank.ui.components;

import com.bloodbank.ui.theme.Theme;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * A panel that paints a rounded, optionally shadowed card surface.
 * Children are laid out normally; the paint only replaces the background.
 */
public class RoundedPanel extends JPanel {

    private int radius;
    private Color fillColor;
    private Color borderColor;
    private boolean shadow;

    public RoundedPanel() {
        this(Theme.RADIUS);
    }

    public RoundedPanel(int radius) {
        this(radius, Theme.CARD, false);
    }

    public RoundedPanel(int radius, Color fillColor) {
        this(radius, fillColor, false);
    }

    public RoundedPanel(int radius, Color fillColor, boolean shadow) {
        this.radius = radius;
        this.fillColor = fillColor;
        this.borderColor = Theme.BORDER;
        this.shadow = shadow;
        setOpaque(false);
    }

    public void setRadius(int radius) {
        this.radius = radius;
        repaint();
    }

    public void setFillColor(Color fillColor) {
        this.fillColor = fillColor;
        repaint();
    }

    public void setBorderColor(Color borderColor) {
        this.borderColor = borderColor;
        repaint();
    }

    public void setShadow(boolean shadow) {
        this.shadow = shadow;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);

        int width = getWidth();
        int height = getHeight();
        int arc = Math.max(0, Math.min(radius, Math.min(width, height)));
        // The card is inset when a shadow is requested so the drop shadow stays
        // visible along the bottom and right edges instead of being clipped.
        int inset = shadow ? 4 : 0;

        if (shadow) {
            g.setColor(new Color(0x20, 0x24, 0x2C, 10));
            g.fillRoundRect(1, 2, width - 3, height - 3, arc + 2, arc + 2);
            g.setColor(new Color(0x20, 0x24, 0x2C, 16));
            g.fillRoundRect(1, 2, width - 4, height - 4, arc + 1, arc + 1);
            g.setColor(new Color(0x20, 0x24, 0x2C, 22));
            g.fillRoundRect(1, 1, width - 5, height - 5, arc, arc);
        }

        g.setColor(fillColor);
        g.fillRoundRect(0, 0, width - 1 - inset, height - 1 - inset, arc, arc);

        if (borderColor != null) {
            g.setColor(borderColor);
            g.drawRoundRect(0, 0, width - 1 - inset, height - 1 - inset, arc, arc);
        }
        g.dispose();
    }
}
