package com.bloodbank.ui.panels;

import com.bloodbank.model.BloodRequest;
import com.bloodbank.model.BloodUnit;
import com.bloodbank.model.Donation;
import com.bloodbank.service.ReportService;
import com.bloodbank.ui.UIComponents;
import com.bloodbank.ui.components.ModernButton;
import com.bloodbank.ui.components.StatCard;
import com.bloodbank.ui.theme.Icons;
import com.bloodbank.ui.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.concurrent.ExecutionException;

/** Live dashboard backed entirely by SQLite through ReportService. */
public class DashboardPanel extends JPanel {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final int EXPIRY_WINDOW_DAYS = ReportService.EXPIRING_WINDOW_DAYS;

    private final StatCard donorCard = UIComponents.createStatCard(
            "Total donors", "…", UIComponents.DARK, Icons.DONORS);
    private final StatCard availableCard = UIComponents.createStatCard(
            "Available units", "…", UIComponents.RED, Icons.INVENTORY);
    private final StatCard pendingCard = UIComponents.createStatCard(
            "Pending requests", "…", UIComponents.DARK, Icons.REQUESTS);
    private final StatCard donationCard = UIComponents.createStatCard(
            "Total donations", "…", UIComponents.RED, Icons.DONATIONS);

    private final JTable inventoryTable = UIComponents.createTable(
            new String[]{"Blood group", "Available units"});
    private final DefaultTableModel inventoryModel = (DefaultTableModel) inventoryTable.getModel();
    private final JTable donationTable = UIComponents.createTable(
            new String[]{"ID", "Donor", "Date", "Status"});
    private final DefaultTableModel donationModel = (DefaultTableModel) donationTable.getModel();
    private final JTable requestTable = UIComponents.createTable(
            new String[]{"ID", "Patient", "Date", "Status"});
    private final DefaultTableModel requestModel = (DefaultTableModel) requestTable.getModel();

    private final JScrollPane donationScroll = UIComponents.createScrollPane(donationTable);
    private final JScrollPane requestScroll = UIComponents.createScrollPane(requestTable);
    private final JPanel alertsContent = new JPanel();

    private final JButton refreshButton =
            new ModernButton("Refresh", ModernButton.Variant.GHOST);
    private final JLabel updatedLabel = UIComponents.createSubtitle("Loading live figures...");
    private boolean busy;

    public DashboardPanel() {
        this(true);
    }

    /** Test hook: allows a deterministic render without firing the database worker. */
    DashboardPanel(boolean autoLoad) {
        setLayout(new BorderLayout());
        setBackground(UIComponents.LIGHT_GREY);

        JPanel top = new JPanel(new BorderLayout());
        top.add(UIComponents.createPageHeader(
                "Dashboard", "Overview of your blood bank"), BorderLayout.NORTH);
        top.add(createToolbar(), BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        JPanel body = UIComponents.createPageBody(new BorderLayout(0, 16));

        JPanel metrics = new JPanel(new GridLayout(1, 4, 12, 12));
        metrics.setBackground(UIComponents.LIGHT_GREY);
        metrics.add(donorCard);
        metrics.add(availableCard);
        metrics.add(pendingCard);
        metrics.add(donationCard);
        body.add(metrics, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(2, 2, 12, 12));
        grid.setBackground(UIComponents.LIGHT_GREY);
        grid.add(UIComponents.createSection(
                "Available units by blood group",
                UIComponents.createScrollPane(inventoryTable)));
        grid.add(createAlertsSection());
        grid.add(UIComponents.createSection("Recent donations", donationScroll));
        grid.add(UIComponents.createSection("Recent requests", requestScroll));
        body.add(grid, BorderLayout.CENTER);

        body.add(UIComponents.createNoteLine(
                "All figures are calculated from current database rows."), BorderLayout.SOUTH);

        add(body, BorderLayout.CENTER);
        refreshButton.addActionListener(event -> loadData());
        if (autoLoad) {
            loadData();
        }
    }

    /** Called when the Dashboard card becomes visible so live counts are never stale. */
    public void reload() {
        loadData();
    }

    private JPanel createToolbar() {
        JPanel toolbar = UIComponents.createToolbar(new FlowLayout(FlowLayout.LEFT));
        toolbar.add(refreshButton);
        toolbar.add(Box.createHorizontalStrut(10));
        toolbar.add(updatedLabel);
        return toolbar;
    }

    private JPanel createAlertsSection() {
        alertsContent.setLayout(new BoxLayout(alertsContent, BoxLayout.Y_AXIS));
        alertsContent.setOpaque(false);
        alertsContent.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 6));
        JScrollPane scroll = UIComponents.createScrollPane(alertsContent);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        return UIComponents.createSection("Stock alerts", scroll);
    }

    private void loadData() {
        if (busy) {
            return;
        }
        busy = true;
        refreshButton.setEnabled(false);
        updatedLabel.setText("Loading live figures...");

        new SwingWorker<ReportService.DashboardData, Void>() {
            @Override
            protected ReportService.DashboardData doInBackground() throws Exception {
                return ReportService.getDashboardData();
            }

            @Override
            protected void done() {
                try {
                    populate(get());
                } catch (ExecutionException e) {
                    updatedLabel.setText("Could not load dashboard figures.");
                    JOptionPane.showMessageDialog(DashboardPanel.this,
                            e.getCause().getMessage(), "Could not load dashboard",
                            JOptionPane.ERROR_MESSAGE);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    updatedLabel.setText("Load interrupted.");
                } finally {
                    busy = false;
                    refreshButton.setEnabled(true);
                }
            }
        }.execute();
    }

    /** Renders one dashboard snapshot; package-private for the headless UI check. */
    void populate(ReportService.DashboardData data) {
        donorCard.setValue(String.valueOf(data.getTotalDonors()));
        availableCard.setValue(String.valueOf(data.getAvailableUnits()));
        pendingCard.setValue(String.valueOf(data.getPendingRequests()));
        donationCard.setValue(String.valueOf(data.getTotalDonations()));

        inventoryModel.setRowCount(0);
        for (Map.Entry<String, Integer> entry : data.getInventoryByGroup().entrySet()) {
            inventoryModel.addRow(new Object[]{entry.getKey(), entry.getValue()});
        }

        donationModel.setRowCount(0);
        for (Donation donation : data.getRecentDonations()) {
            donationModel.addRow(new Object[]{
                    donation.getDonationId(),
                    donation.getDonorName(),
                    donation.getDonationDate(),
                    donation.getScreeningStatus()
            });
        }
        showRecent(donationScroll, donationTable, data.getRecentDonations().isEmpty(),
                "No donations recorded yet.");

        requestModel.setRowCount(0);
        for (BloodRequest request : data.getRecentRequests()) {
            requestModel.addRow(new Object[]{
                    request.getRequestId(),
                    request.getPatientName(),
                    request.getRequestDate(),
                    request.getStatus()
            });
        }
        showRecent(requestScroll, requestTable, data.getRecentRequests().isEmpty(),
                "No blood requests recorded yet.");

        populateAlerts(data);
        updatedLabel.setText("Updated " + LocalTime.now().format(TIME));
    }

    private void showRecent(JScrollPane scroll, JTable table, boolean empty, String message) {
        scroll.setViewportView(empty ? emptyState(message) : table);
    }

    private JPanel emptyState(String message) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(Theme.CARD);
        panel.add(UIComponents.createSubtitle(message));
        return panel;
    }

    private void populateAlerts(ReportService.DashboardData data) {
        alertsContent.removeAll();

        boolean noActivity = data.getTotalDonors() == 0
                && data.getAvailableUnits() == 0
                && data.getTotalDonations() == 0
                && data.getPendingRequests() == 0
                && data.getFulfilledRequests() == 0
                && data.getExpiredUnits() == 0;
        if (noActivity) {
            addAlertNote("No stock or activity recorded yet.");
            finishAlerts();
            return;
        }

        if (data.getExpiredUnits() > 0) {
            addAlertRow(data.getExpiredUnits() + " expired unit(s) need attention.",
                    Theme.DANGER);
            alertsContent.add(Box.createVerticalStrut(12));
        }

        addAlertHeading("Low stock (" + ReportService.LOW_STOCK_THRESHOLD
                + " units or fewer)");
        if (data.getAvailableUnits() == 0) {
            addAlertNote("No available stock recorded.");
        } else if (data.getLowStockByGroup().isEmpty()) {
            addAlertNote("All blood groups have healthy stock.");
        } else {
            data.getLowStockByGroup().forEach((group, count) ->
                    addAlertRow(stockText(group, count),
                            count == 0 ? Theme.DANGER : Theme.WARNING_TEXT));
        }

        alertsContent.add(Box.createVerticalStrut(12));
        addAlertHeading("Expiring within " + EXPIRY_WINDOW_DAYS + " days");
        if (data.getExpiringSoon().isEmpty()) {
            addAlertNote("No units expire in the next " + EXPIRY_WINDOW_DAYS + " days.");
        } else {
            for (BloodUnit unit : data.getExpiringSoon()) {
                addAlertRow(expiryText(unit), Theme.WARNING_TEXT);
            }
        }

        finishAlerts();
    }

    private String stockText(String group, int count) {
        if (count == 0) {
            return group + " - out of stock";
        }
        return group + " - " + count + (count == 1 ? " unit left" : " units left");
    }

    private String expiryText(BloodUnit unit) {
        long days = ChronoUnit.DAYS.between(LocalDate.now(), unit.getExpiryDate());
        return "Unit #" + unit.getUnitId() + " - " + unit.getBloodGroup()
                + " - expires " + unit.getExpiryDate() + " (" + Math.max(0, days) + "d)";
    }

    private void addAlertHeading(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(Font.BOLD, 12));
        label.setForeground(Theme.TEXT);
        label.setAlignmentX(LEFT_ALIGNMENT);
        alertsContent.add(label);
        alertsContent.add(Box.createVerticalStrut(4));
    }

    private void addAlertRow(String text, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(Font.PLAIN, 12));
        label.setForeground(color);
        label.setAlignmentX(LEFT_ALIGNMENT);
        label.setToolTipText(text);
        alertsContent.add(label);
        alertsContent.add(Box.createVerticalStrut(3));
    }

    private void addAlertNote(String text) {
        JLabel label = UIComponents.createSubtitle(text);
        label.setAlignmentX(LEFT_ALIGNMENT);
        alertsContent.add(label);
    }

    private void finishAlerts() {
        alertsContent.revalidate();
        alertsContent.repaint();
    }
}
