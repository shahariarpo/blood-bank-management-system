package com.bloodbank.ui.components;

import com.bloodbank.ui.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Read-only table with the shared header, row striping and selection styling.
 * The model stays a {@link DefaultTableModel} so existing panels can keep
 * replacing rows through {@code getModel()}.
 */
public class ModernTable extends JTable {

    private int hoverRow = -1;

    public ModernTable(String[] columnNames) {
        super(new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        });

        setRowHeight(Theme.TABLE_ROW_HEIGHT);
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setFillsViewportHeight(true);
        setShowGrid(false);
        setIntercellSpacing(new Dimension(0, 0));
        setFont(Theme.font(Font.PLAIN, 13));
        setBackground(Theme.CARD);
        setForeground(Theme.TEXT);
        setSelectionBackground(Theme.ACCENT);
        setSelectionForeground(java.awt.Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder());

        JTableHeader header = getTableHeader();
        header.setReorderingAllowed(false);
        header.setFont(Theme.font(Font.BOLD, 12));
        header.setBackground(Theme.HEADER_BACKGROUND);
        header.setForeground(Theme.TEXT_MUTED);
        header.setPreferredSize(new Dimension(0, 38));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER));
        header.setDefaultRenderer(new HeaderRenderer());

        setDefaultRenderer(Object.class, new RowRenderer());

        MouseAdapter hover = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent event) {
                updateHoverRow(rowAtPoint(event.getPoint()));
            }

            @Override
            public void mouseExited(MouseEvent event) {
                updateHoverRow(-1);
            }
        };
        addMouseMotionListener(hover);
        addMouseListener(hover);
    }

    private void updateHoverRow(int row) {
        if (row == hoverRow) {
            return;
        }
        hoverRow = row;
        repaint();
    }

    /** True while the pointer is over {@code row}; renderers use it for the hover fill. */
    public boolean isRowHovered(int row) {
        return row == hoverRow;
    }

    @Override
    public DefaultTableModel getModel() {
        return (DefaultTableModel) super.getModel();
    }

    /** Applies pixel widths in column order; extra values are ignored. */
    public void setColumnWidths(int... widths) {
        for (int column = 0; column < widths.length && column < getColumnCount(); column++) {
            getColumnModel().getColumn(column).setPreferredWidth(widths[column]);
        }
    }

    /** Renders the given column as coloured status pills instead of plain text. */
    public void setStatusColumn(int column) {
        getColumnModel().getColumn(column).setCellRenderer(StatusBadge.tableRenderer());
    }

    @Override
    public String getToolTipText(MouseEvent event) {
        int row = rowAtPoint(event.getPoint());
        int column = columnAtPoint(event.getPoint());
        if (row < 0 || column < 0) {
            return null;
        }
        Object value = getValueAt(row, column);
        if (value == null) {
            return null;
        }
        String text = value.toString().trim();
        if (text.isEmpty()) {
            return null;
        }
        int cellWidth = getCellRect(row, column, false).width - 24;
        int textWidth = getFontMetrics(getFont()).stringWidth(text);
        return textWidth > cellWidth ? text : null;
    }

    private static final class HeaderRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(
                    table, value, false, false, row, column);
            label.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
            label.setFont(Theme.font(Font.BOLD, 12));
            label.setForeground(Theme.TEXT_MUTED);
            label.setBackground(Theme.HEADER_BACKGROUND);
            label.setHorizontalAlignment(SwingConstants.LEFT);
            label.setOpaque(true);
            return label;
        }
    }

    private final class RowRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, false, row, column);
            label.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
            label.setFont(Theme.font(Font.PLAIN, 13));
            if (isSelected) {
                label.setBackground(Theme.ACCENT);
                label.setForeground(java.awt.Color.WHITE);
            } else if (row == hoverRow) {
                label.setBackground(Theme.ROW_HOVER);
                label.setForeground(Theme.TEXT);
            } else {
                label.setBackground(row % 2 == 0 ? Theme.CARD : Theme.ROW_ALTERNATE);
                label.setForeground(Theme.TEXT);
            }
            label.setOpaque(true);
            return label;
        }
    }
}
