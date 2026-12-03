package com.bloodbank.ui.components;

import com.bloodbank.ui.theme.Icons;
import com.bloodbank.ui.theme.Theme;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;

/**
 * Reusable card section header with an optional leading icon, title, and
 * optional trailing action component (such as a "View all" button).
 */
public class SectionHeader extends JPanel {

    private final JLabel titleLabel;

    public SectionHeader(String title, String iconName, Color iconColor, JButton trailingAction) {
        super(new BorderLayout(10, 0));
        setOpaque(false);

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.X_AXIS));

        if (iconName != null && !iconName.isBlank()) {
            JLabel iconLabel = new JLabel(Icons.get(iconName, 17,
                    iconColor != null ? iconColor : Theme.TEXT_MUTED));
            left.add(iconLabel);
            left.add(Box.createHorizontalStrut(8));
        }

        titleLabel = new JLabel(title);
        titleLabel.setFont(Theme.font(Font.BOLD, 15));
        titleLabel.setForeground(Theme.TEXT);
        left.add(titleLabel);

        add(left, BorderLayout.WEST);

        if (trailingAction != null) {
            add(trailingAction, BorderLayout.EAST);
        }
    }

    public void setTitle(String title) {
        titleLabel.setText(title);
    }
}
