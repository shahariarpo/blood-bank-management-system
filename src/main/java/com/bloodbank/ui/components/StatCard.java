package com.bloodbank.ui.components;

import com.bloodbank.ui.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagLayout;

/**
 * Dashboard metric card: a muted label, a large value and an optional icon
 * housed in a subtle tinted badge. The value can be replaced after a background load.
 */
public class StatCard extends RoundedPanel {

    private static final int CARD_RADIUS = 12;

    private final JLabel valueField;
    private final JLabel labelField;
    private final Color valueColor;

    public StatCard(String label, String value, Color valueColor) {
        this(label, value, valueColor, null);
    }

    public StatCard(String label, String value, Color valueColor, Icon icon) {
        super(CARD_RADIUS, Theme.CARD, true);
        this.valueColor = valueColor;
        setBorderColor(Theme.mix(Theme.BORDER, Theme.TEXT_MUTED, 0.20f));

        setLayout(new BorderLayout(14, 0));
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        labelField = new JLabel(label);
        labelField.setFont(Theme.font(Font.PLAIN, 12));
        labelField.setForeground(Theme.TEXT_MUTED);
        labelField.setToolTipText(label);
        labelField.setAlignmentX(Component.LEFT_ALIGNMENT);

        valueField = new JLabel(value, SwingConstants.LEFT);
        valueField.setFont(Theme.font(Font.BOLD, 28));
        valueField.setForeground(valueColor);
        valueField.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel stack = new JPanel();
        stack.setOpaque(false);
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
        stack.add(labelField);
        stack.add(Box.createVerticalStrut(6));
        stack.add(valueField);
        add(stack, BorderLayout.CENTER);

        if (icon != null) {
            Color badgeFill = Theme.mix(valueColor, Theme.CARD, 0.90f);
            RoundedPanel iconBadge = new RoundedPanel(10, badgeFill, false);
            iconBadge.setBorderColor(Theme.mix(valueColor, Theme.CARD, 0.80f));
            iconBadge.setLayout(new GridBagLayout());
            iconBadge.setPreferredSize(new Dimension(40, 40));
            iconBadge.setMinimumSize(new Dimension(40, 40));
            iconBadge.setMaximumSize(new Dimension(40, 40));

            JLabel iconLabel = new JLabel(icon);
            iconBadge.add(iconLabel);

            JPanel iconWrap = new JPanel(new BorderLayout());
            iconWrap.setOpaque(false);
            iconWrap.add(iconBadge, BorderLayout.NORTH);
            add(iconWrap, BorderLayout.EAST);
        }
    }

    public void setValue(String value) {
        valueField.setText(value);
        valueField.setForeground(valueColor);
    }

    public void setLabel(String label) {
        labelField.setText(label);
    }

    /** Current label text, used by dashboard checks. */
    public String getLabelText() {
        return labelField.getText();
    }

    /** Current value text, used by dashboard checks. */
    public String getValueText() {
        return valueField.getText();
    }
}
