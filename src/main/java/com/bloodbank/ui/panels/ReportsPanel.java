package com.bloodbank.ui.panels;

import com.bloodbank.model.BloodIssue;
import com.bloodbank.model.BloodRequest;
import com.bloodbank.model.BloodReservation;
import com.bloodbank.model.Donation;
import com.bloodbank.service.BackupService;
import com.bloodbank.service.ReportService;
import com.bloodbank.ui.UIComponents;
import com.bloodbank.ui.components.ModernButton;
import com.bloodbank.ui.components.ModernTable;
import com.bloodbank.ui.components.ModernTextField;
import com.bloodbank.ui.components.RoundedPanel;
import com.bloodbank.ui.components.StatCard;
import com.bloodbank.ui.theme.Icons;
import com.bloodbank.ui.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.SwingWorker;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.concurrent.ExecutionException;

/** Real reports screen with live figures, date filtering, histories and SQLite backup. */
public class ReportsPanel extends JPanel {

    private final StatCard donorCard = UIComponents.createStatCard(
            "Total donors", "…", UIComponents.DARK, Icons.DONORS);
    private final StatCard patientCard = UIComponents.createStatCard(
            "Total patients", "…", UIComponents.DARK, Icons.PATIENTS);
    private final StatCard donationCard = UIComponents.createStatCard(
            "Total donations", "…", UIComponents.RED, Icons.DONATIONS);
    private final StatCard acceptedCard = UIComponents.createStatCard(
            "Accepted donations", "…", Theme.SUCCESS, Icons.DONATIONS);
    private final StatCard issuedCard = UIComponents.createStatCard(
            "Issued units", "…", UIComponents.RED, Icons.INVENTORY);
    private final StatCard expiredCard = UIComponents.createStatCard(
            "Expired units", "…", UIComponents.RED, Icons.NOTIFICATIONS);
    private final StatCard reservedCard = UIComponents.createStatCard(
            "Reserved units", "…", Theme.INFO, Icons.INVENTORY);
    private final StatCard pendingCard = UIComponents.createStatCard(
            "Pending requests", "…", Theme.WARNING_TEXT, Icons.REQUESTS);
    private final StatCard fulfilledCard = UIComponents.createStatCard(
            "Fulfilled requests", "…", Theme.SUCCESS, Icons.REQUESTS);

    private final JTable inventoryTable = UIComponents.createTable(
            new String[]{"Blood group", "Available units"});
    private final DefaultTableModel inventoryModel = (DefaultTableModel) inventoryTable.getModel();
    private final JTable unitStatusTable = UIComponents.createTable(
            new String[]{"Unit status", "Units"});
    private final DefaultTableModel unitStatusModel = (DefaultTableModel) unitStatusTable.getModel();
    private final JTable requestStatusTable = UIComponents.createTable(
            new String[]{"Request status", "Requests"});
    private final DefaultTableModel requestStatusModel =
            (DefaultTableModel) requestStatusTable.getModel();
    private final JTable donationTable = UIComponents.createTable(
            new String[]{"ID", "Donor", "Date", "Qty (ml)", "Status"});
    private final DefaultTableModel donationModel = (DefaultTableModel) donationTable.getModel();
    private final javax.swing.JScrollPane donationScroll =
            UIComponents.createScrollPane(donationTable);
    private final JTable requestTable = UIComponents.createTable(
            new String[]{"ID", "Patient", "Group", "Qty", "Date", "Priority", "Status"});
    private final DefaultTableModel requestModel = (DefaultTableModel) requestTable.getModel();
    private final javax.swing.JScrollPane requestScroll =
            UIComponents.createScrollPane(requestTable);
    private final JTable issueTable = UIComponents.createTable(
            new String[]{"Issue", "Request", "Patient", "Unit", "Group", "Component", "Date"});
    private final DefaultTableModel issueModel = (DefaultTableModel) issueTable.getModel();
    private final javax.swing.JScrollPane issueScroll =
            UIComponents.createScrollPane(issueTable);
    private final JTable reservationTable = UIComponents.createTable(
            new String[]{"Request", "Patient", "Unit", "Group", "Component", "Expires", "Reserved"});
    private final DefaultTableModel reservationModel =
            (DefaultTableModel) reservationTable.getModel();
    private final javax.swing.JScrollPane reservationScroll =
            UIComponents.createScrollPane(reservationTable);

    private final ModernTextField fromDateField = new ModernTextField(10);
    private final ModernTextField toDateField = new ModernTextField(10);
    private final JButton applyFilterButton =
            new ModernButton("Apply", ModernButton.Variant.SECONDARY);
    private final JButton clearFilterButton =
            new ModernButton("Clear", ModernButton.Variant.GHOST);
    private final JButton refreshButton =
            new ModernButton("Refresh", ModernButton.Variant.GHOST);
    private final JButton backupButton = UIComponents.createPrimaryButton("Backup database");
    private final JLabel statusLabel = UIComponents.createSubtitle("Loading report...");
    private boolean busy;

    public ReportsPanel() {
        setLayout(new BorderLayout());
        setBackground(UIComponents.LIGHT_GREY);

        JPanel top = new JPanel(new BorderLayout());
        top.add(UIComponents.createPageHeader(
                "Reports", "Donation, inventory and issuing summaries"), BorderLayout.NORTH);
        top.add(createToolbar(), BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        wireStatusColumns();

        JPanel body = UIComponents.createPageBody(new BorderLayout(0, 14));

        JPanel metrics = new JPanel(new GridLayout(3, 3, 12, 12));
        metrics.setBackground(UIComponents.LIGHT_GREY);
        metrics.add(donorCard);
        metrics.add(patientCard);
        metrics.add(donationCard);
        metrics.add(acceptedCard);
        metrics.add(issuedCard);
        metrics.add(expiredCard);
        metrics.add(reservedCard);
        metrics.add(pendingCard);
        metrics.add(fulfilledCard);
        body.add(metrics, BorderLayout.NORTH);

        RoundedPanel tabsCard = new RoundedPanel(Theme.RADIUS, Theme.CARD, true);
        tabsCard.setLayout(new BorderLayout());
        tabsCard.setBorder(BorderFactory.createEmptyBorder(10, 14, 14, 14));
        tabsCard.add(createHistoryTabs(), BorderLayout.CENTER);
        body.add(tabsCard, BorderLayout.CENTER);

        body.add(statusLabel, BorderLayout.SOUTH);

        add(body, BorderLayout.CENTER);

        applyFilterButton.addActionListener(event -> loadData());
        fromDateField.addActionListener(event -> loadData());
        toDateField.addActionListener(event -> loadData());
        clearFilterButton.addActionListener(event -> {
            fromDateField.setText("");
            toDateField.setText("");
            loadData();
        });
        refreshButton.addActionListener(event -> loadData());
        backupButton.addActionListener(event -> openBackupDialog());
        loadData();
    }

    /** Called when the Reports card becomes visible so live figures are never stale. */
    public void reload() {
        loadData();
    }

    private void wireStatusColumns() {
        if (unitStatusTable instanceof ModernTable modern) {
            modern.setStatusColumn(0);
        }
        if (requestStatusTable instanceof ModernTable modern) {
            modern.setStatusColumn(0);
        }
        if (donationTable instanceof ModernTable modern) {
            modern.setStatusColumn(4);
        }
        if (requestTable instanceof ModernTable modern) {
            modern.setStatusColumn(5);
            modern.setStatusColumn(6);
        }
    }

    private JPanel createToolbar() {
        JPanel toolbar = UIComponents.createToolbar(new GridBagLayout());

        fromDateField.setPlaceholder("From yyyy-MM-dd");
        toDateField.setPlaceholder("To yyyy-MM-dd");
        Dimension dateSize = new Dimension(132, Theme.CONTROL_HEIGHT);
        fromDateField.setPreferredSize(dateSize);
        fromDateField.setMinimumSize(new Dimension(100, Theme.CONTROL_HEIGHT));
        toDateField.setPreferredSize(dateSize);
        toDateField.setMinimumSize(new Dimension(100, Theme.CONTROL_HEIGHT));

        GridBagConstraints c = new GridBagConstraints();
        c.gridy = 0;
        c.insets = new Insets(0, 0, 0, 6);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.NONE;

        int col = 0;
        c.gridx = col++;
        toolbar.add(new JLabel(Icons.get(Icons.CALENDAR, 16, Theme.TEXT_MUTED)), c);

        c.gridx = col++;
        toolbar.add(fromDateField, c);

        c.gridx = col++;
        toolbar.add(UIComponents.createSubtitle("to"), c);

        c.gridx = col++;
        toolbar.add(toDateField, c);

        c.gridx = col++;
        toolbar.add(applyFilterButton, c);

        c.gridx = col++;
        toolbar.add(clearFilterButton, c);

        c.gridx = col++;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        toolbar.add(Box.createHorizontalGlue(), c);

        c.weightx = 0;
        c.fill = GridBagConstraints.NONE;

        c.gridx = col++;
        toolbar.add(refreshButton, c);

        c.gridx = col;
        c.insets = new Insets(0, 0, 0, 0);
        toolbar.add(backupButton, c);

        return toolbar;
    }

    private JTabbedPane createHistoryTabs() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Inventory by group", UIComponents.createScrollPane(inventoryTable));
        tabs.addTab("Unit statuses", UIComponents.createScrollPane(unitStatusTable));
        tabs.addTab("Request statuses", UIComponents.createScrollPane(requestStatusTable));
        tabs.addTab("Donation history", donationScroll);
        tabs.addTab("Request history", requestScroll);
        tabs.addTab("Issuing history", issueScroll);
        tabs.addTab("Reservations", reservationScroll);
        return tabs;
    }

    private LocalDate parseDateField(ModernTextField field, String label) {
        String raw = field.getText().trim();
        if (raw.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(raw);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(label + " must be in yyyy-MM-dd format.");
        }
    }

    private void loadData() {
        if (busy) {
            return;
        }
        final LocalDate fromDate;
        final LocalDate toDate;
        try {
            fromDate = parseDateField(fromDateField, "From date");
            toDate = parseDateField(toDateField, "To date");
            if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
                throw new IllegalArgumentException("From date cannot be after To date.");
            }
        } catch (IllegalArgumentException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(),
                    "Invalid date filter", JOptionPane.WARNING_MESSAGE);
            return;
        }

        busy = true;
        setToolbarEnabled(false);
        statusLabel.setText("Loading report...");

        new SwingWorker<ReportService.ReportData, Void>() {
            @Override
            protected ReportService.ReportData doInBackground() throws Exception {
                return ReportService.getReportData(fromDate, toDate);
            }

            @Override
            protected void done() {
                try {
                    populate(get());
                    if (fromDate == null && toDate == null) {
                        statusLabel.setText("Report loaded from SQLite (all dates).");
                    } else {
                        String fromText = fromDate == null ? "start" : fromDate.toString();
                        String toText = toDate == null ? "today" : toDate.toString();
                        statusLabel.setText("Filtered report: " + fromText + " to " + toText
                                + " (stock & donor totals reflect current state).");
                    }
                } catch (ExecutionException e) {
                    statusLabel.setText("Could not load report.");
                    JOptionPane.showMessageDialog(ReportsPanel.this,
                            e.getCause().getMessage(), "Could not load report",
                            JOptionPane.ERROR_MESSAGE);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    statusLabel.setText("Load interrupted.");
                } finally {
                    busy = false;
                    setToolbarEnabled(true);
                }
            }
        }.execute();
    }

    private void setToolbarEnabled(boolean enabled) {
        fromDateField.setEnabled(enabled);
        toDateField.setEnabled(enabled);
        applyFilterButton.setEnabled(enabled);
        clearFilterButton.setEnabled(enabled);
        refreshButton.setEnabled(enabled);
        backupButton.setEnabled(enabled);
    }

    private void populate(ReportService.ReportData data) {
        donorCard.setValue(String.valueOf(data.getTotalDonors()));
        patientCard.setValue(String.valueOf(data.getTotalPatients()));
        donationCard.setValue(String.valueOf(data.getTotalDonations()));
        acceptedCard.setValue(String.valueOf(data.getAcceptedDonations()));
        issuedCard.setValue(String.valueOf(data.getIssuedUnits()));
        expiredCard.setValue(String.valueOf(data.getExpiredUnits()));
        reservedCard.setValue(String.valueOf(data.getReservedUnits()));
        pendingCard.setValue(String.valueOf(data.getPendingRequests()));
        fulfilledCard.setValue(String.valueOf(data.getFulfilledRequests()));

        fillCounts(inventoryModel, data.getInventoryByGroup());
        fillCounts(unitStatusModel, data.getUnitStatuses());
        fillCounts(requestStatusModel, data.getRequestStatuses());

        donationModel.setRowCount(0);
        for (Donation donation : data.getDonationHistory()) {
            donationModel.addRow(new Object[]{
                    donation.getDonationId(),
                    donation.getDonorName(),
                    donation.getDonationDate(),
                    donation.getQuantityMl(),
                    donation.getScreeningStatus()
            });
        }

        requestModel.setRowCount(0);
        for (BloodRequest request : data.getRequestHistory()) {
            requestModel.addRow(new Object[]{
                    request.getRequestId(),
                    request.getPatientName(),
                    request.getBloodGroup(),
                    request.getQuantity(),
                    request.getRequestDate(),
                    request.getPriority(),
                    request.getStatus()
            });
        }

        issueModel.setRowCount(0);
        for (BloodIssue issue : data.getIssuingHistory()) {
            issueModel.addRow(new Object[]{
                    issue.getIssueId(),
                    issue.getRequestId(),
                    issue.getPatientName(),
                    issue.getUnitId(),
                    issue.getBloodGroup(),
                    issue.getComponentType(),
                    issue.getIssueDate()
            });
        }

        reservationModel.setRowCount(0);
        for (BloodReservation reservation : data.getReservations()) {
            reservationModel.addRow(new Object[]{
                    reservation.getRequestId(),
                    reservation.getPatientName(),
                    reservation.getUnitId(),
                    reservation.getBloodGroup(),
                    reservation.getComponentType(),
                    reservation.getExpiryDate(),
                    reservation.getReservedOn()
            });
        }
        UIComponents.showTableEmptyState(donationScroll, donationTable,
                data.getDonationHistory().isEmpty(), "No donations in the selected range.");
        UIComponents.showTableEmptyState(requestScroll, requestTable,
                data.getRequestHistory().isEmpty(), "No blood requests in the selected range.");
        UIComponents.showTableEmptyState(issueScroll, issueTable,
                data.getIssuingHistory().isEmpty(), "No blood issues in the selected range.");
        UIComponents.showTableEmptyState(reservationScroll, reservationTable,
                data.getReservations().isEmpty(), "No active reservations.");
    }

    private void fillCounts(DefaultTableModel model, Map<String, Integer> counts) {
        model.setRowCount(0);
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            model.addRow(new Object[]{entry.getKey(), entry.getValue()});
        }
    }

    private void openBackupDialog() {
        if (busy) {
            return;
        }

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Save database backup");
        chooser.setFileFilter(new FileNameExtensionFilter("SQLite database (*.db)", "db"));
        chooser.setSelectedFile(new java.io.File(
                BackupService.suggestedFileName()));
        int answer = chooser.showSaveDialog(this);
        if (answer != JFileChooser.APPROVE_OPTION) {
            return;
        }

        java.io.File selected = chooser.getSelectedFile();
        String name = selected.getName();
        if (!name.toLowerCase().endsWith(".db")) {
            selected = new java.io.File(selected.getParentFile(), name + ".db");
        }
        createBackup(selected.toPath());
    }

    private void createBackup(Path destination) {
        busy = true;
        setToolbarEnabled(false);
        statusLabel.setText("Creating backup...");

        new SwingWorker<Path, Void>() {
            @Override
            protected Path doInBackground() throws Exception {
                Path backup = BackupService.createBackup(destination);
                BackupService.verifyBackup(backup);
                return backup;
            }

            @Override
            protected void done() {
                try {
                    Path backup = get();
                    statusLabel.setText("Backup saved: " + backup.getFileName());
                    JOptionPane.showMessageDialog(ReportsPanel.this,
                            "Backup created successfully:\n" + backup,
                            "Database backup", JOptionPane.INFORMATION_MESSAGE);
                } catch (ExecutionException e) {
                    statusLabel.setText("Backup failed.");
                    JOptionPane.showMessageDialog(ReportsPanel.this,
                            e.getCause().getMessage(), "Could not create backup",
                            JOptionPane.ERROR_MESSAGE);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    statusLabel.setText("Backup interrupted.");
                } finally {
                    busy = false;
                    setToolbarEnabled(true);
                }
            }
        }.execute();
    }
}
