package com.bloodbank.ui.components;

import com.bloodbank.service.ReportService;
import com.bloodbank.ui.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;

/**
 * Compact blood-group inventory row with group label, horizontal stock bar,
 * status indicator and exact unit count. Clicking the row navigates to that
 * blood group in the inventory screen when a handler is attached.
 */
public class InventoryIndicator extends JPanel {

    private final String bloodGroup;
    private final JLabel groupLabel = new JLabel();
    private final StockBar bar = new StockBar();
    private final StatusBadge statusBadge = new StatusBadge("Healthy", StatusBadge.Tone.SUCCESS);
    private final JLabel countLabel = new JLabel("0 units", SwingConstants.RIGHT);

    private int count;
    private int maxCount = 1;
    private boolean hovered;

    public InventoryIndicator(String bloodGroup, Consumer<String> onSelect) {
        super(new BorderLayout(12, 0));
        this.bloodGroup = bloodGroup;

        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));

        groupLabel.setText(bloodGroup);
        groupLabel.setFont(Theme.font(Font.BOLD, 13));
        groupLabel.setForeground(Theme.TEXT);
        groupLabel.setPreferredSize(new Dimension(38, 22));

        countLabel.setFont(Theme.font(Font.BOLD, 13));
        countLabel.setForeground(Theme.TEXT);
        countLabel.setPreferredSize(new Dimension(68, 22));

        JPanel right = new JPanel(new BorderLayout(8, 0));
        right.setOpaque(false);
        right.add(statusBadge, BorderLayout.WEST);
        right.add(countLabel, BorderLayout.EAST);

        add(groupLabel, BorderLayout.WEST);
        add(bar, BorderLayout.CENTER);
        add(right, BorderLayout.EAST);

        if (onSelect != null) {
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("View " + bloodGroup + " units in Inventory");
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }

                @Override
                public void mouseClicked(MouseEvent e) {
                    onSelect.accept(bloodGroup);
                }
            });
        }

        update(0, 1);
    }

    /** Updates the displayed unit count and scales the bar against {@code maxCount}. */
    public void update(int count, int maxCount) {
        this.count = Math.max(0, count);
        this.maxCount = Math.max(1, maxCount);

        countLabel.setText(this.count + (this.count == 1 ? " unit" : " units"));

        if (this.count == 0) {
            statusBadge.apply("Empty", StatusBadge.Tone.DANGER);
            countLabel.setForeground(Theme.DANGER);
            bar.setStyle(0f, Theme.DANGER, Theme.DANGER_SOFT);
        } else if (this.count <= ReportService.LOW_STOCK_THRESHOLD) {
            statusBadge.apply("Low", StatusBadge.Tone.WARNING);
            countLabel.setForeground(Theme.WARNING_TEXT);
            float ratio = Math.max(0.14f, Math.min(1f, (float) this.count / this.maxCount));
            bar.setStyle(ratio, Theme.WARNING, Theme.WARNING_SOFT);
        } else {
            statusBadge.apply("Healthy", StatusBadge.Tone.SUCCESS);
            countLabel.setForeground(Theme.TEXT);
            float ratio = Math.max(0.18f, Math.min(1f, (float) this.count / this.maxCount));
            bar.setStyle(ratio, Theme.SUCCESS, Theme.NEUTRAL_SOFT);
        }
        repaint();
    }

    public String getBloodGroup() {
        return bloodGroup;
    }

    public int getCount() {
        return count;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        if (hovered) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(Theme.ROW_ALTERNATE);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
            g.dispose();
        }
        super.paintComponent(graphics);
    }

    private static final class StockBar extends JComponent {
        private float ratio;
        private Color fill = Theme.SUCCESS;
        private Color track = Theme.NEUTRAL_SOFT;

        StockBar() {
            setPreferredSize(new Dimension(110, 14));
            setMinimumSize(new Dimension(60, 14));
        }

        void setStyle(float ratio, Color fill, Color track) {
            this.ratio = ratio;
            this.fill = fill;
            this.track = track;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int barHeight = 8;
            int y = (getHeight() - barHeight) / 2;
            int width = Math.max(10, getWidth());

            g.setColor(track);
            g.fillRoundRect(0, y, width, barHeight, barHeight, barHeight);

            if (ratio > 0f) {
                int fillWidth = Math.max(barHeight, Math.round(width * ratio));
                g.setColor(fill);
                g.fillRoundRect(0, y, Math.min(width, fillWidth), barHeight, barHeight, barHeight);
            }
            g.dispose();
        }
    }
}
