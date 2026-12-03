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
import java.awt.Font;

/**
 * Dashboard metric card: a muted label, a large value and an optional icon.
 * The value can be replaced after a background load.
 */
public class StatCard extends RoundedPanel {

    private final JLabel valueField;
    private final JLabel labelField;
    private final Color valueColor;

    public StatCard(String label, String value, Color valueColor) {
        this(label, value, valueColor, null);
    }

    public StatCard(String label, String value, Color valueColor, Icon icon) {
        super(Theme.RADIUS, Theme.CARD, true);
        this.valueColor = valueColor;

        setLayout(new BorderLayout(12, 0));
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        labelField = new JLabel(label);
        labelField.setFont(Theme.font(Font.PLAIN, 11));
        labelField.setForeground(Theme.TEXT_MUTED);
        labelField.setToolTipText(label);
        labelField.setAlignmentX(Component.LEFT_ALIGNMENT);

        valueField = new JLabel(value, SwingConstants.LEFT);
        valueField.setFont(Theme.font(Font.BOLD, 26));
        valueField.setForeground(valueColor);
        valueField.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel stack = new JPanel();
        stack.setOpaque(false);
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
        stack.add(labelField);
        stack.add(Box.createVerticalStrut(8));
        stack.add(valueField);
        add(stack, BorderLayout.CENTER);

        if (icon != null) {
            JLabel iconLabel = new JLabel(icon);
            iconLabel.setVerticalAlignment(SwingConstants.TOP);
            add(iconLabel, BorderLayout.EAST);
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
