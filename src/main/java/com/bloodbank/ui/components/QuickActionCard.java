package com.bloodbank.ui.components;

import com.bloodbank.ui.theme.Icons;
import com.bloodbank.ui.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Clickable dashboard quick-action card with a tinted icon badge, title, and
 * short subtitle, reusing {@link RoundedPanel} and {@link Icons}.
 */
public class QuickActionCard extends RoundedPanel {

    private final JLabel titleLabel = new JLabel();
    private final JLabel subtitleLabel = new JLabel();
    private final Color accentColor;
    private boolean hovered;

    public QuickActionCard(String title, String subtitle, String iconName,
                           Color accentColor, Runnable onAction) {
        super(Theme.RADIUS, Theme.HEADER_BACKGROUND, false);
        this.accentColor = accentColor != null ? accentColor : Theme.ACCENT;

        setLayout(new BorderLayout(10, 0));
        setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        setBorderColor(Theme.BORDER);
        setMinimumSize(new Dimension(0, 62));

        Color badgeFill = Theme.mix(this.accentColor, Theme.CARD, 0.90f);
        RoundedPanel iconBadge = new RoundedPanel(Theme.RADIUS, badgeFill, false);
        iconBadge.setBorderColor(Theme.mix(this.accentColor, Theme.CARD, 0.80f));
        iconBadge.setLayout(new GridBagLayout());
        iconBadge.setPreferredSize(new Dimension(36, 36));
        iconBadge.setMinimumSize(new Dimension(36, 36));
        iconBadge.setMaximumSize(new Dimension(36, 36));
        iconBadge.add(new JLabel(Icons.get(iconName, 17, this.accentColor)));

        JPanel iconWrap = new JPanel(new GridBagLayout());
        iconWrap.setOpaque(false);
        iconWrap.add(iconBadge);
        add(iconWrap, BorderLayout.WEST);

        titleLabel.setText(title);
        titleLabel.setFont(Theme.font(Font.BOLD, 13));
        titleLabel.setForeground(Theme.TEXT);
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        subtitleLabel.setText(subtitle);
        subtitleLabel.setFont(Theme.font(Font.PLAIN, 11));
        subtitleLabel.setForeground(Theme.TEXT_MUTED);
        subtitleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel textStack = new JPanel();
        textStack.setOpaque(false);
        textStack.setLayout(new BoxLayout(textStack, BoxLayout.Y_AXIS));
        textStack.add(titleLabel);
        textStack.add(Box.createVerticalStrut(2));
        textStack.add(subtitleLabel);
        add(textStack, BorderLayout.CENTER);

        if (onAction != null) {
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText(title);
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    applyStyle();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    applyStyle();
                }

                @Override
                public void mouseClicked(MouseEvent e) {
                    onAction.run();
                }
            });
        }
    }

    public String getTitleText() {
        return titleLabel.getText();
    }

    private void applyStyle() {
        if (hovered) {
            setFillColor(Theme.mix(Theme.HEADER_BACKGROUND, Theme.BORDER, 0.45f));
            setBorderColor(Theme.mix(accentColor, Theme.BORDER, 0.5f));
        } else {
            setFillColor(Theme.HEADER_BACKGROUND);
            setBorderColor(Theme.BORDER);
        }
    }
}
