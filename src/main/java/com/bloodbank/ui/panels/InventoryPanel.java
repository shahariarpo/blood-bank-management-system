package com.bloodbank.ui.panels;

import com.bloodbank.model.BloodComponent;
import com.bloodbank.model.BloodUnit;
import com.bloodbank.service.InventoryService;
import com.bloodbank.service.ReportService;
import com.bloodbank.ui.UIComponents;
import com.bloodbank.ui.components.ModernButton;
import com.bloodbank.ui.components.ModernComboBox;
import com.bloodbank.ui.components.ModernTable;
import com.bloodbank.ui.components.RoundedPanel;
import com.bloodbank.ui.components.SearchField;
import com.bloodbank.ui.theme.Theme;
import com.bloodbank.util.Validators;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;

/** Real inventory screen with filters, summary cards, expiry highlighting and quarantine. */
public class InventoryPanel extends JPanel {

    private static final String[] UNIT_COLUMNS = {
            "ID", "Donation", "Group", "Component", "Collected", "Expires", "Status",
            "Reserved for", "Donor"
    };
    private static final int EXPIRY_WINDOW_DAYS = ReportService.EXPIRING_WINDOW_DAYS;
    private static final String ALL_GROUPS = "All groups";
    private static final String ALL_COMPONENTS = "All types";
    private static final String ALL_STATUSES = "All statuses";

    private final SearchField searchField = new SearchField();
    private final ModernComboBox<String> groupFilter = new ModernComboBox<>();
    private final ModernComboBox<String> componentFilter = new ModernComboBox<>();
    private final ModernComboBox<String> statusFilter = new ModernComboBox<>();
    private final JButton searchButton =
            new ModernButton("Search", ModernButton.Variant.SECONDARY);
    private final JButton clearButton =
            new ModernButton("Clear", ModernButton.Variant.GHOST);
    private final JButton refreshButton =
            new ModernButton("Refresh", ModernButton.Variant.GHOST);
    private final JButton quarantineButton =
            new ModernButton("Quarantine", ModernButton.Variant.SECONDARY);
    private final JButton releaseButton =
            new ModernButton("Release", ModernButton.Variant.SECONDARY);

    private final JTable table = UIComponents.createTable(UNIT_COLUMNS);
    private final DefaultTableModel tableModel = (DefaultTableModel) table.getModel();
    private final javax.swing.JScrollPane tableScroll = UIComponents.createScrollPane(table);
    private final Map<String, GroupCard> groupCards = new LinkedHashMap<>();
    private final JLabel expiringLabel = UIComponents.createSubtitle("Loading expiry monitor...");

    private List<BloodUnit> displayedUnits = new ArrayList<>();
    private Map<Integer, Integer> displayedReservations = Map.of();
    private boolean busy;

    public InventoryPanel() {
        setLayout(new BorderLayout());
        setBackground(UIComponents.LIGHT_GREY);

        groupFilter.addItem(ALL_GROUPS);
        Validators.BLOOD_GROUPS.forEach(groupFilter::addItem);

        componentFilter.addItem(ALL_COMPONENTS);
        for (BloodComponent component : BloodComponent.values()) {
            componentFilter.addItem(component.getDisplayName());
        }

        statusFilter.addItem(ALL_STATUSES);
        InventoryService.STATUSES.forEach(statusFilter::addItem);

        JPanel top = new JPanel(new BorderLayout());
        top.add(UIComponents.createPageHeader(
                "Inventory", "Track individual blood units and expiry dates"), BorderLayout.NORTH);
        top.add(createToolbar(), BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        add(createActions(), BorderLayout.SOUTH);

        JPanel center = UIComponents.createPageBody(new BorderLayout(0, 12));

        table.getColumnModel().getColumn(0).setPreferredWidth(50);
        table.getColumnModel().getColumn(1).setPreferredWidth(70);
        table.getColumnModel().getColumn(2).setPreferredWidth(65);
        table.getColumnModel().getColumn(3).setPreferredWidth(110);
        table.getColumnModel().getColumn(4).setPreferredWidth(95);
        table.getColumnModel().getColumn(5).setPreferredWidth(135);
        table.getColumnModel().getColumn(6).setPreferredWidth(120);
        table.getColumnModel().getColumn(7).setPreferredWidth(95);
        table.getColumnModel().getColumn(8).setPreferredWidth(145);
        table.getColumnModel().getColumn(5).setCellRenderer(new ExpiryCellRenderer());
        if (table instanceof ModernTable modernTable) {
            modernTable.setStatusColumn(6);
        }
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                updateActionButtons();
            }
        });
        center.add(UIComponents.createSection("Blood units",
                tableScroll), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new GridLayout(1, 2, 12, 12));
        bottom.setBackground(UIComponents.LIGHT_GREY);
        bottom.add(createSummaryCardsSection());
        bottom.add(createHealthPanel());
        center.add(bottom, BorderLayout.SOUTH);

        add(center, BorderLayout.CENTER);

        searchButton.addActionListener(event -> loadUnits());
        searchField.addActionListener(event -> loadUnits());
        clearButton.addActionListener(event -> {
            searchField.setText("");
            groupFilter.setSelectedItem(ALL_GROUPS);
            componentFilter.setSelectedItem(ALL_COMPONENTS);
            statusFilter.setSelectedItem(ALL_STATUSES);
            loadUnits();
        });
        refreshButton.addActionListener(event -> loadUnits());
        groupFilter.addActionListener(event -> loadUnits());
        componentFilter.addActionListener(event -> loadUnits());
        statusFilter.addActionListener(event -> loadUnits());
        quarantineButton.addActionListener(event -> changeStatus("QUARANTINED"));
        releaseButton.addActionListener(event -> changeStatus("AVAILABLE"));

        updateActionButtons();
        loadUnits();
    }

    /** Called when the Inventory card becomes visible so new/expired units are not stale. */
    public void reload() {
        if (!busy) {
            loadUnits();
        }
    }

    /** Pre-selects blood group and/or status filters before the Inventory card is shown. */
    public void applyFilter(String bloodGroup, String status) {
        searchField.setText("");
        componentFilter.setSelectedItem(ALL_COMPONENTS);
        groupFilter.setSelectedItem(bloodGroup != null && !bloodGroup.isBlank()
                ? bloodGroup : ALL_GROUPS);
        statusFilter.setSelectedItem(status != null && !status.isBlank()
                ? status : ALL_STATUSES);
    }

    private JPanel createToolbar() {
        JPanel toolbar = UIComponents.createToolbar(new GridBagLayout());

        searchField.setPlaceholder("Search units…");
        searchField.setMinimumSize(new Dimension(80, Theme.CONTROL_HEIGHT));
        groupFilter.setPreferredSize(new Dimension(102, Theme.CONTROL_HEIGHT));
        componentFilter.setPreferredSize(new Dimension(126, Theme.CONTROL_HEIGHT));
        statusFilter.setPreferredSize(new Dimension(122, Theme.CONTROL_HEIGHT));

        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridy = 0;
        constraints.insets = new Insets(0, 0, 0, 6);
        constraints.anchor = GridBagConstraints.WEST;
        constraints.fill = GridBagConstraints.NONE;

        int column = 0;

        // Only the search field grows, so the filter row never wraps.
        constraints.gridx = column++;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        toolbar.add(searchField, constraints);

        constraints.weightx = 0;
        constraints.fill = GridBagConstraints.NONE;

        constraints.gridx = column++;
        toolbar.add(groupFilter, constraints);

        constraints.gridx = column++;
        toolbar.add(componentFilter, constraints);

        constraints.gridx = column++;
        toolbar.add(statusFilter, constraints);

        constraints.gridx = column++;
        toolbar.add(searchButton, constraints);

        constraints.gridx = column++;
        toolbar.add(clearButton, constraints);

        constraints.gridx = column;
        constraints.insets = new Insets(0, 0, 0, 0);
        toolbar.add(refreshButton, constraints);

        return toolbar;
    }

    private JPanel createActions() {
        JPanel actions = UIComponents.createActionRow(new FlowLayout(FlowLayout.LEFT));
        quarantineButton.setToolTipText("Temporarily remove this unit from availability");
        releaseButton.setToolTipText("Return a quarantined unit to availability");
        actions.add(quarantineButton);
        actions.add(releaseButton);
        actions.add(Box.createHorizontalStrut(8));
        actions.add(UIComponents.createSubtitle(
                "RESERVED units are held by approvals. ISSUED/EXPIRED cannot be changed here."));
        return actions;
    }

    private JPanel createSummaryCardsSection() {
        JPanel grid = new JPanel(new GridLayout(2, 4, 8, 8));
        grid.setOpaque(false);
        for (String group : Validators.BLOOD_GROUPS) {
            GroupCard card = new GroupCard(group);
            groupCards.put(group, card);
            grid.add(card);
        }
        return UIComponents.createSection("Available units by blood group", grid);
    }

    private JPanel createHealthPanel() {
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);

        expiringLabel.setAlignmentX(JComponent.LEFT_ALIGNMENT);
        JLabel note = UIComponents.createSubtitle(
                "Expired units are flagged automatically on load.");
        note.setAlignmentX(JComponent.LEFT_ALIGNMENT);
        JLabel fefo = UIComponents.createSubtitle(
                "Approval reserves FEFO units; issuing consumes those holds first.");
        fefo.setAlignmentX(JComponent.LEFT_ALIGNMENT);

        content.add(expiringLabel);
        content.add(Box.createVerticalStrut(6));
        content.add(note);
        content.add(Box.createVerticalStrut(6));
        content.add(fefo);
        return UIComponents.createSection("Expiry monitor", content);
    }

    private void loadUnits() {
        busy = true;
        updateActionButtons();
        setControlsEnabled(false);

        String keyword = searchField.getText();
        String groupSelection = (String) groupFilter.getSelectedItem();
        String group = ALL_GROUPS.equals(groupSelection) ? "ALL" : groupSelection;
        String componentSelection = (String) componentFilter.getSelectedItem();
        String statusSelection = (String) statusFilter.getSelectedItem();
        String status = ALL_STATUSES.equals(statusSelection) ? "ALL" : statusSelection;

        new SwingWorker<InventorySnapshot, Void>() {
            @Override
            protected InventorySnapshot doInBackground() throws Exception {
                List<BloodUnit> units = InventoryService.search(keyword, group, status);
                if (componentSelection != null && !ALL_COMPONENTS.equals(componentSelection)) {
                    units = units.stream()
                            .filter(unit -> componentSelection.equals(
                                    componentLabel(unit.getComponentType())))
                            .toList();
                }
                return new InventorySnapshot(
                        units,
                        InventoryService.getAvailableCountsByGroup(),
                        InventoryService.findExpiringSoon(EXPIRY_WINDOW_DAYS),
                        InventoryService.getReservedRequestIds());
            }

            @Override
            protected void done() {
                busy = false;
                try {
                    populate(get());
                } catch (ExecutionException e) {
                    JOptionPane.showMessageDialog(InventoryPanel.this,
                            e.getCause().getMessage(), "Could not load inventory",
                            JOptionPane.ERROR_MESSAGE);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    setControlsEnabled(true);
                    updateActionButtons();
                }
            }
        }.execute();
    }

    private void setControlsEnabled(boolean enabled) {
        searchField.setEnabled(enabled);
        searchButton.setEnabled(enabled);
        clearButton.setEnabled(enabled);
        refreshButton.setEnabled(enabled);
        groupFilter.setEnabled(enabled);
        componentFilter.setEnabled(enabled);
        statusFilter.setEnabled(enabled);
    }

    private void populate(InventorySnapshot snapshot) {
        displayedUnits = snapshot.units;
        displayedReservations = snapshot.reservations;
        tableModel.setRowCount(0);
        for (BloodUnit unit : snapshot.units) {
            Integer requestId = snapshot.reservations.get(unit.getUnitId());
            tableModel.addRow(new Object[]{
                    unit.getUnitId(),
                    unit.getDonationId(),
                    unit.getBloodGroup(),
                    componentLabel(unit.getComponentType()),
                    unit.getCollectionDate(),
                    unit.getExpiryDate(),
                    requestId == null ? unit.getStatus() : "RESERVED",
                    requestId == null ? "-" : "#" + requestId,
                    unit.getDonorName() == null ? "-" : unit.getDonorName()
            });
        }
        UIComponents.showTableEmptyState(tableScroll, table, snapshot.units.isEmpty(),
                "No blood units match the selected filters.");

        for (String group : Validators.BLOOD_GROUPS) {
            GroupCard card = groupCards.get(group);
            if (card != null) {
                card.setCount(snapshot.counts.getOrDefault(group, 0));
            }
        }

        expiringLabel.setText(snapshot.expiring.size() + " available unit(s) expire within "
                + EXPIRY_WINDOW_DAYS + " days.");
        expiringLabel.setForeground(snapshot.expiring.isEmpty()
                ? Theme.TEXT_MUTED : Theme.DANGER);
    }

    private String componentLabel(String raw) {
        if (raw == null) {
            return "-";
        }
        try {
            return BloodComponent.valueOf(raw).getDisplayName();
        } catch (IllegalArgumentException e) {
            return raw;
        }
    }

    private BloodUnit selectedUnit() {
        int row = table.getSelectedRow();
        return row < 0 || row >= displayedUnits.size() ? null : displayedUnits.get(row);
    }

    private void updateActionButtons() {
        BloodUnit unit = selectedUnit();
        boolean reserved = unit != null && displayedReservations.containsKey(unit.getUnitId());
        boolean usable = !busy && unit != null && !reserved && !InventoryService.isExpired(unit);
        quarantineButton.setEnabled(usable && "AVAILABLE".equals(unit.getStatus()));
        releaseButton.setEnabled(usable && "QUARANTINED".equals(unit.getStatus()));
    }

    private void changeStatus(String target) {
        BloodUnit unit = selectedUnit();
        if (unit == null) {
            return;
        }

        busy = true;
        updateActionButtons();
        setControlsEnabled(false);

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                InventoryService.setStatus(unit.getUnitId(), target);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    loadUnits();
                } catch (ExecutionException e) {
                    busy = false;
                    setControlsEnabled(true);
                    updateActionButtons();
                    JOptionPane.showMessageDialog(InventoryPanel.this,
                            e.getCause().getMessage(), "Could not update unit",
                            JOptionPane.ERROR_MESSAGE);
                } catch (InterruptedException e) {
                    busy = false;
                    setControlsEnabled(true);
                    Thread.currentThread().interrupt();
                    updateActionButtons();
                }
            }
        }.execute();
    }

    /** Compact blood-group inventory card with low-stock colour coding. */
    private static final class GroupCard extends RoundedPanel {
        private final JLabel groupLabel;
        private final JLabel countLabel;

        private GroupCard(String group) {
            super(Theme.RADIUS, Theme.HEADER_BACKGROUND, false);
            setLayout(new BorderLayout(0, 2));
            setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
            setBorderColor(Theme.BORDER);

            groupLabel = new JLabel(group, SwingConstants.LEFT);
            groupLabel.setFont(Theme.font(Font.BOLD, 12));
            groupLabel.setForeground(Theme.TEXT_MUTED);

            countLabel = new JLabel("0", SwingConstants.LEFT);
            countLabel.setFont(Theme.font(Font.BOLD, 18));
            countLabel.setForeground(Theme.TEXT);

            add(groupLabel, BorderLayout.NORTH);
            add(countLabel, BorderLayout.CENTER);
        }

        private void setCount(int count) {
            countLabel.setText(String.valueOf(count));
            if (count == 0) {
                setFillColor(Theme.DANGER_SOFT);
                setBorderColor(Theme.mix(Theme.DANGER, Theme.BORDER, 0.5f));
                countLabel.setForeground(Theme.DANGER);
            } else if (count <= ReportService.LOW_STOCK_THRESHOLD) {
                setFillColor(Theme.WARNING_SOFT);
                setBorderColor(Theme.mix(Theme.WARNING, Theme.BORDER, 0.5f));
                countLabel.setForeground(Theme.WARNING_TEXT);
            } else {
                setFillColor(Theme.HEADER_BACKGROUND);
                setBorderColor(Theme.BORDER);
                countLabel.setForeground(Theme.TEXT);
            }
        }
    }

    /** Highlights expired and soon-to-expire dates in the units table. */
    private final class ExpiryCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, false, row, column);
            label.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
            label.setFont(Theme.font(Font.PLAIN, 13));
            label.setOpaque(true);

            BloodUnit unit = row >= 0 && row < displayedUnits.size()
                    ? displayedUnits.get(row) : null;
            boolean hovered = table instanceof ModernTable modern && modern.isRowHovered(row);
            LocalDate today = LocalDate.now();

            if (unit != null && !"ISSUED".equals(unit.getStatus())) {
                LocalDate expiry = unit.getExpiryDate();
                if ("EXPIRED".equals(unit.getStatus()) || !expiry.isAfter(today)) {
                    label.setText(expiry + " (Expired)");
                    label.setFont(Theme.font(Font.BOLD, 12));
                    if (!isSelected) {
                        label.setBackground(hovered ? Theme.ROW_HOVER : Theme.DANGER_SOFT);
                        label.setForeground(Theme.DANGER);
                    } else {
                        label.setBackground(Theme.ACCENT);
                        label.setForeground(Color.WHITE);
                    }
                    return label;
                }
                long daysLeft = ChronoUnit.DAYS.between(today, expiry);
                if (daysLeft <= EXPIRY_WINDOW_DAYS) {
                    label.setText(expiry + " (" + daysLeft + "d)");
                    label.setFont(Theme.font(Font.BOLD, 12));
                    if (!isSelected) {
                        label.setBackground(hovered ? Theme.ROW_HOVER : Theme.WARNING_SOFT);
                        label.setForeground(Theme.WARNING_TEXT);
                    } else {
                        label.setBackground(Theme.ACCENT);
                        label.setForeground(Color.WHITE);
                    }
                    return label;
                }
            }

            if (isSelected) {
                label.setBackground(Theme.ACCENT);
                label.setForeground(Color.WHITE);
            } else if (hovered) {
                label.setBackground(Theme.ROW_HOVER);
                label.setForeground(Theme.TEXT);
            } else {
                label.setBackground(row % 2 == 0 ? Theme.CARD : Theme.ROW_ALTERNATE);
                label.setForeground(Theme.TEXT);
            }
            return label;
        }
    }

    private static final class InventorySnapshot {
        private final List<BloodUnit> units;
        private final Map<String, Integer> counts;
        private final List<BloodUnit> expiring;
        private final Map<Integer, Integer> reservations;

        private InventorySnapshot(List<BloodUnit> units, Map<String, Integer> counts,
                                  List<BloodUnit> expiring, Map<Integer, Integer> reservations) {
            this.units = units;
            this.counts = counts;
            this.expiring = expiring;
            this.reservations = reservations;
        }
    }
}
