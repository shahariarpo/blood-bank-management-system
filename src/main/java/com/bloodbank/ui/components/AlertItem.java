package com.bloodbank.ui.components;

import com.bloodbank.ui.theme.Icons;
import com.bloodbank.ui.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Structured alert row used inside the Dashboard Stock Alerts panel.
 * Supports an icon, primary message, optional trailing badge, and optional click action.
 */
public class AlertItem extends RoundedPanel {

    public AlertItem(String iconName, Color accentColor, Color background,
                     String message, StatusBadge badge, Runnable onClick) {
        super(8, background, false);
        setBorderColor(Theme.mix(accentColor, Theme.CARD, 0.78f));
        setLayout(new BorderLayout(10, 0));
        setBorder(BorderFactory.createEmptyBorder(7, 10, 7, 10));

        if (iconName != null && !iconName.isBlank()) {
            JLabel iconLabel = new JLabel(Icons.get(iconName, 15, accentColor));
            add(iconLabel, BorderLayout.WEST);
        }

        JLabel textLabel = new JLabel(message);
        textLabel.setFont(Theme.font(Font.PLAIN, 12));
        textLabel.setForeground(Theme.TEXT);
        textLabel.setToolTipText(message);
        add(textLabel, BorderLayout.CENTER);

        if (badge != null) {
            add(badge, BorderLayout.EAST);
        }

        if (onClick != null) {
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    setFillColor(Theme.mix(accentColor, Theme.CARD, 0.88f));
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    setFillColor(background);
                }

                @Override
                public void mouseClicked(MouseEvent e) {
                    onClick.run();
                }
            });
        }
    }

    @Override
    public java.awt.Dimension getMaximumSize() {
        java.awt.Dimension pref = getPreferredSize();
        return new java.awt.Dimension(Integer.MAX_VALUE, pref.height);
    }
}
