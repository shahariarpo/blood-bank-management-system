package com.bloodbank.ui.components;

import com.bloodbank.service.ReportService;
import com.bloodbank.ui.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;

/**
 * Clickable blood-group summary card showing the blood group and available
 * unit count with stock-level colour coding.
 */
public class BloodGroupCard extends RoundedPanel {

    private final String bloodGroup;
    private final JLabel groupLabel = new JLabel("", SwingConstants.LEFT);
    private final JLabel countLabel = new JLabel("0", SwingConstants.LEFT);
    private final JLabel unitLabel = new JLabel("units", SwingConstants.LEFT);

    private int count;
    private boolean hovered;

    public BloodGroupCard(String bloodGroup, Consumer<String> onSelect) {
        super(Theme.RADIUS, Theme.HEADER_BACKGROUND, false);
        this.bloodGroup = bloodGroup;

        setLayout(new BorderLayout(0, 2));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        groupLabel.setText(bloodGroup);
        groupLabel.setFont(Theme.font(Font.BOLD, 13));
        groupLabel.setForeground(Theme.TEXT_MUTED);

        countLabel.setFont(Theme.font(Font.BOLD, 22));
        countLabel.setForeground(Theme.TEXT);

        unitLabel.setFont(Theme.font(Font.PLAIN, 11));
        unitLabel.setForeground(Theme.TEXT_MUTED);

        add(groupLabel, BorderLayout.NORTH);
        add(countLabel, BorderLayout.CENTER);
        add(unitLabel, BorderLayout.SOUTH);

        if (onSelect != null) {
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("View " + bloodGroup + " units in Inventory");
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
                    onSelect.accept(bloodGroup);
                }
            });
        }

        update(0);
    }

    /** Updates the displayed unit count and stock-level styling. */
    public void update(int count) {
        this.count = Math.max(0, count);
        countLabel.setText(String.valueOf(this.count));
        unitLabel.setText(this.count == 1 ? "unit" : "units");
        applyStyle();
    }

    public String getBloodGroup() {
        return bloodGroup;
    }

    public int getCount() {
        return count;
    }

    private void applyStyle() {
        Color baseFill;
        Color baseBorder;
        if (count == 0) {
            baseFill = Theme.DANGER_SOFT;
            baseBorder = Theme.mix(Theme.DANGER, Theme.BORDER, 0.5f);
            countLabel.setForeground(Theme.DANGER);
        } else if (count <= ReportService.LOW_STOCK_THRESHOLD) {
            baseFill = Theme.WARNING_SOFT;
            baseBorder = Theme.mix(Theme.WARNING, Theme.BORDER, 0.5f);
            countLabel.setForeground(Theme.WARNING_TEXT);
        } else {
            baseFill = Theme.HEADER_BACKGROUND;
            baseBorder = Theme.BORDER;
            countLabel.setForeground(Theme.TEXT);
        }

        if (hovered) {
            setFillColor(Theme.mix(baseFill, Theme.BORDER, 0.4f));
            setBorderColor(Theme.mix(Theme.ACCENT, baseBorder, 0.5f));
        } else {
            setFillColor(baseFill);
            setBorderColor(baseBorder);
        }
    }
}
