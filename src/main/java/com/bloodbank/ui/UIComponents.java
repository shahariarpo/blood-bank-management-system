package com.bloodbank.ui;

import com.bloodbank.ui.components.ModernButton;
import com.bloodbank.ui.components.ModernTable;
import com.bloodbank.ui.components.RoundedPanel;
import com.bloodbank.ui.components.StatCard;
import com.bloodbank.ui.theme.Icons;
import com.bloodbank.ui.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.LayoutManager;

/**
 * Shared factory methods for the Swing widgets used across panels.
 *
 * <p>This class is a thin façade over {@link Theme} and the reusable components
 * in {@code com.bloodbank.ui.components}, so existing screens automatically pick
 * up the design system without duplicating styling code.</p>
 */
public final class UIComponents {

    public static final Color RED = Theme.ACCENT;
    public static final Color DARK = Theme.SIDEBAR;
    public static final Color LIGHT_GREY = Theme.BACKGROUND;
    public static final Color BORDER = Theme.BORDER;
    public static final Color MUTED = Theme.TEXT_MUTED;

    /** Shared horizontal inset for every page region: header, toolbar, body and actions. */
    public static final int PAGE_PADDING = 28;

    private UIComponents() {
        // Utility class - no instances.
    }

    public static JPanel createPanel(Color background) {
        JPanel panel = new JPanel();
        panel.setBackground(background);
        return panel;
    }

    public static JLabel createTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(Font.BOLD, 23));
        label.setForeground(Theme.TEXT);
        return label;
    }

    public static JLabel createSectionTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(Font.BOLD, 15));
        label.setForeground(Theme.TEXT);
        return label;
    }

    public static JLabel createSubtitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(Font.PLAIN, 13));
        label.setForeground(Theme.TEXT_MUTED);
        return label;
    }

    /** Card-coloured toolbar row with the shared padding and bottom border. */
    public static JPanel createToolbar(LayoutManager layout) {
        JPanel toolbar = new JPanel(layout);
        toolbar.setBackground(Theme.CARD);
        int side = sideInset(layout);
        toolbar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(8, side, 8, side)));
        return toolbar;
    }

    /** Padded page body so every screen starts its content at the same gutter. */
    public static JPanel createPageBody(LayoutManager layout) {
        JPanel body = new JPanel(layout);
        body.setBackground(Theme.BACKGROUND);
        body.setBorder(pageBorder());
        return body;
    }

    /** Padded page body with a {@link BorderLayout}. */
    public static JPanel createPageBody() {
        return createPageBody(new BorderLayout());
    }

    /** Outer page gutter used for content that manages its own layout (e.g. a split pane). */
    public static javax.swing.border.Border pageBorder() {
        return BorderFactory.createEmptyBorder(8, PAGE_PADDING, 8, PAGE_PADDING);
    }

    /** Padded action row shown under a page's content. */
    public static JPanel createActionRow(LayoutManager layout) {
        JPanel row = new JPanel(layout);
        row.setBackground(Theme.BACKGROUND);
        int side = sideInset(layout);
        row.setBorder(BorderFactory.createEmptyBorder(8, side, 10, side));
        return row;
    }

    /**
     * Flow layouts add their own leading gap, so subtract it from the border to
     * keep the first control on the shared {@link #PAGE_PADDING} gutter.
     */
    private static int sideInset(LayoutManager layout) {
        int gap = layout instanceof FlowLayout flow ? flow.getHgap() : 0;
        return Math.max(0, PAGE_PADDING - gap);
    }

    /** Header shown at the top of every content panel. */
    public static JPanel createPageHeader(String title, String subtitle) {
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setBackground(Theme.CARD);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(22, 28, 16, 28)));

        JLabel titleLabel = createTitle(title);
        titleLabel.setAlignmentX(JComponent.LEFT_ALIGNMENT);
        JLabel subtitleLabel = createSubtitle(subtitle);
        subtitleLabel.setAlignmentX(JComponent.LEFT_ALIGNMENT);

        header.add(titleLabel);
        header.add(Box.createVerticalStrut(4));
        header.add(subtitleLabel);
        return header;
    }

    public static JButton createPrimaryButton(String text) {
        return new ModernButton(text, ModernButton.Variant.PRIMARY);
    }

    /** Full-width button for the dark sidebar; highlight it by changing its background. */
    public static JButton createSidebarButton(String text) {
        return createSidebarButton(text, null);
    }

    /** Full-width sidebar button with a leading icon. */
    public static JButton createSidebarButton(String text, javax.swing.Icon icon) {
        ModernButton button = new ModernButton(text, ModernButton.Variant.NAV);
        button.setIcon(icon);
        button.setIconTextGap(12);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setFont(Theme.font(Font.PLAIN, 14));
        button.setBorder(BorderFactory.createEmptyBorder(11, 12, 11, 12));
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        button.setAlignmentX(JComponent.LEFT_ALIGNMENT);
        return button;
    }

    /** Dashboard metric card with a label and a large, updatable value. */
    public static StatCard createStatCard(String label, String value, Color valueColor) {
        return new StatCard(label, value, valueColor);
    }

    /** Dashboard metric card with a subtle Lucide icon on the trailing edge. */
    public static StatCard createStatCard(String label, String value, Color valueColor,
                                          String iconName) {
        return new StatCard(label, value, valueColor,
                Icons.get(iconName, 20, valueColor));
    }

    /** White card with a heading and any content component inside it. */
    public static JPanel createSection(String title, JComponent content) {
        RoundedPanel section = new RoundedPanel(Theme.RADIUS, Theme.CARD, true);
        section.setLayout(new BorderLayout(0, 10));
        section.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        section.add(createSectionTitle(title), BorderLayout.NORTH);
        section.add(content, BorderLayout.CENTER);

        if (content instanceof JScrollPane scrollPane) {
            scrollPane.setBorder(BorderFactory.createEmptyBorder());
            scrollPane.getViewport().setBackground(Theme.CARD);
            scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        }
        return section;
    }

    /** Read-only table with a fixed header. */
    public static JTable createTable(String[] columnNames) {
        return new ModernTable(columnNames);
    }

    /** Borderless scroll pane used for tables and long content. */
    public static JScrollPane createScrollPane(JComponent content) {
        JScrollPane scrollPane = new JScrollPane(content);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setBackground(Theme.CARD);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        return scrollPane;
    }

    /** Swaps a scroll pane's viewport between {@code table} and a centred empty-state message. */
    public static void showTableEmptyState(JScrollPane scroll, JTable table,
                                           boolean empty, String message) {
        if (scroll == null) {
            return;
        }
        scroll.setViewportView(empty ? createEmptyState(message) : table);
        scroll.revalidate();
        scroll.repaint();
    }

    /** Centred empty-state label used inside empty table cards. */
    public static JPanel createEmptyState(String message) {
        JPanel empty = new JPanel(new GridBagLayout());
        empty.setBackground(Theme.CARD);
        JLabel label = createSubtitle(message);
        empty.add(label);
        return empty;
    }

    /** Centred empty-state message used by panels with no records. */
    public static JPanel createPlaceholder(String title, String message) {
        JPanel wrapper = createPanel(LIGHT_GREY);
        wrapper.setLayout(new GridBagLayout());

        RoundedPanel box = new RoundedPanel(Theme.RADIUS, Theme.CARD, true);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setBorder(BorderFactory.createEmptyBorder(32, 40, 32, 40));

        JLabel heading = createSectionTitle(title);
        heading.setAlignmentX(JComponent.CENTER_ALIGNMENT);
        JLabel detail = createSubtitle(message);
        detail.setAlignmentX(JComponent.CENTER_ALIGNMENT);

        box.add(heading);
        box.add(Box.createVerticalStrut(10));
        box.add(detail);
        wrapper.add(box);
        return wrapper;
    }

    /** Small note line used under the dashboard. */
    public static JPanel createNoteLine(String text) {
        JPanel note = createPanel(LIGHT_GREY);
        note.setLayout(new FlowLayout(FlowLayout.LEFT, 0, 0));
        note.add(createSubtitle(text));
        return note;
    }
}
