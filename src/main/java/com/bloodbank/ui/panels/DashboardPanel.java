package com.bloodbank.ui.panels;

import com.bloodbank.model.BloodRequest;
import com.bloodbank.model.BloodUnit;
import com.bloodbank.model.Donation;
import com.bloodbank.service.ReportService;
import com.bloodbank.ui.MainView;
import com.bloodbank.ui.UIComponents;
import com.bloodbank.ui.components.AlertItem;
import com.bloodbank.ui.components.InventoryIndicator;
import com.bloodbank.ui.components.ModernButton;
import com.bloodbank.ui.components.ModernTable;
import com.bloodbank.ui.components.RoundedPanel;
import com.bloodbank.ui.components.SectionHeader;
import com.bloodbank.ui.components.StatCard;
import com.bloodbank.ui.components.StatusBadge;
import com.bloodbank.ui.theme.Icons;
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
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** Live dashboard backed entirely by SQLite through ReportService. */
public class DashboardPanel extends JPanel {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final int EXPIRY_WINDOW_DAYS = ReportService.EXPIRING_WINDOW_DAYS;
    private static final int SECTION_RADIUS = 12;

    private final Consumer<String> onNavigate;
    private final BiConsumer<String, String> onOpenInventory;

    private final StatCard donorCard = UIComponents.createStatCard(
            "Total donors", "…", Theme.TEXT, Icons.DONORS_ROUND);
    private final StatCard availableCard = UIComponents.createStatCard(
            "Available units", "…", Theme.ACCENT, Icons.INVENTORY);
    private final StatCard pendingCard = UIComponents.createStatCard(
            "Pending requests", "…", Theme.TEXT, Icons.REQUESTS);
    private final StatCard donationCard = UIComponents.createStatCard(
            "Total donations", "…", Theme.ACCENT, Icons.DONATIONS);

    private final Map<String, InventoryIndicator> inventoryIndicators = new LinkedHashMap<>();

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
            new ModernButton("Refresh", ModernButton.Variant.SECONDARY);
    private final JLabel updatedLabel = UIComponents.createSubtitle("Loading live figures...");
    private boolean busy;

    public DashboardPanel() {
        this(true, null, null);
    }

    public DashboardPanel(Consumer<String> onNavigate,
                          BiConsumer<String, String> onOpenInventory) {
        this(true, onNavigate, onOpenInventory);
    }

    /** Test hook: allows a deterministic render without firing the database worker. */
    DashboardPanel(boolean autoLoad) {
        this(autoLoad, null, null);
    }

    private DashboardPanel(boolean autoLoad, Consumer<String> onNavigate,
                           BiConsumer<String, String> onOpenInventory) {
        this.onNavigate = onNavigate;
        this.onOpenInventory = onOpenInventory;

        setLayout(new BorderLayout());
        setBackground(Theme.BACKGROUND);

        add(createHeader(), BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(Theme.BACKGROUND);
        body.setBorder(BorderFactory.createEmptyBorder(16, UIComponents.PAGE_PADDING,
                14, UIComponents.PAGE_PADDING));

        JPanel metrics = new JPanel(new GridLayout(1, 4, 14, 14));
        metrics.setBackground(Theme.BACKGROUND);
        metrics.setAlignmentX(LEFT_ALIGNMENT);
        metrics.add(donorCard);
        metrics.add(availableCard);
        metrics.add(pendingCard);
        metrics.add(donationCard);
        metrics.setMaximumSize(new Dimension(Integer.MAX_VALUE, 108));
        body.add(metrics);
        body.add(Box.createVerticalStrut(14));

        JPanel primaryRow = new JPanel(new GridLayout(1, 2, 14, 14));
        primaryRow.setBackground(Theme.BACKGROUND);
        primaryRow.setAlignmentX(LEFT_ALIGNMENT);
        primaryRow.add(createInventorySection());
        primaryRow.add(createAlertsSection());
        body.add(primaryRow);
        body.add(Box.createVerticalStrut(14));

        configureRecentTables();
        JPanel recentRow = new JPanel(new GridLayout(1, 2, 14, 14));
        recentRow.setBackground(Theme.BACKGROUND);
        recentRow.setAlignmentX(LEFT_ALIGNMENT);
        recentRow.add(createRecentSection("Recent donations", Icons.RECENT_DONATIONS,
                Theme.ACCENT, donationScroll, () -> navigateTo(MainView.DONATIONS)));
        recentRow.add(createRecentSection("Recent requests", Icons.RECENT_REQUESTS,
                Theme.TEXT, requestScroll, () -> navigateTo(MainView.REQUESTS)));
        body.add(recentRow);
        body.add(Box.createVerticalStrut(10));

        JPanel footer = UIComponents.createNoteLine(
                "All figures are calculated from current database records.");
        footer.setAlignmentX(LEFT_ALIGNMENT);
        body.add(footer);

        JScrollPane pageScroll = new JScrollPane(body);
        pageScroll.setBorder(BorderFactory.createEmptyBorder());
        pageScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        pageScroll.getVerticalScrollBar().setUnitIncrement(16);
        pageScroll.getViewport().setBackground(Theme.BACKGROUND);
        add(pageScroll, BorderLayout.CENTER);

        refreshButton.addActionListener(event -> loadData());
        if (autoLoad) {
            loadData();
        }
    }

    /** Called when the Dashboard card becomes visible so live counts are never stale. */
    public void reload() {
        loadData();
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setBackground(Theme.CARD);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(18, UIComponents.PAGE_PADDING,
                        16, UIComponents.PAGE_PADDING)));

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        JLabel title = UIComponents.createTitle("Dashboard");
        title.setAlignmentX(LEFT_ALIGNMENT);
        JLabel subtitle = UIComponents.createSubtitle("Overview of your blood bank");
        subtitle.setAlignmentX(LEFT_ALIGNMENT);
        left.add(title);
        left.add(Box.createVerticalStrut(3));
        left.add(subtitle);
        header.add(left, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        right.setOpaque(false);
        updatedLabel.setFont(Theme.font(Font.PLAIN, 12));
        refreshButton.setIcon(Icons.get(Icons.REFRESH, 15, Theme.TEXT));
        refreshButton.setIconTextGap(7);
        right.add(updatedLabel);
        right.add(refreshButton);

        JPanel rightWrap = new JPanel(new GridBagLayout());
        rightWrap.setOpaque(false);
        rightWrap.add(right);
        header.add(rightWrap, BorderLayout.EAST);

        return header;
    }

    private JPanel createInventorySection() {
        JPanel list = new JPanel(new GridLayout(8, 1, 0, 4));
        list.setOpaque(false);
        for (String group : Validators.BLOOD_GROUPS) {
            InventoryIndicator indicator = new InventoryIndicator(group,
                    selected -> openInventory(selected, null));
            inventoryIndicators.put(group, indicator);
            list.add(indicator);
        }

        JButton openBtn = createLinkButton("Open inventory",
                () -> openInventory(null, null));
        SectionHeader header = new SectionHeader("Available units by blood group",
                Icons.PACKAGE, Theme.ACCENT, openBtn);
        return createCardSection(header, list);
    }

    private JPanel createAlertsSection() {
        alertsContent.setLayout(new BoxLayout(alertsContent, BoxLayout.Y_AXIS));
        alertsContent.setOpaque(false);
        alertsContent.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 4));
        JScrollPane scroll = UIComponents.createScrollPane(alertsContent);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setPreferredSize(new Dimension(0, 260));

        JButton openBtn = createLinkButton("View inventory",
                () -> openInventory(null, null));
        SectionHeader header = new SectionHeader("Stock alerts",
                Icons.ALERT_TRIANGLE, Theme.WARNING_TEXT, openBtn);
        return createCardSection(header, scroll);
    }

    private JPanel createRecentSection(String title, String iconName, Color iconColor,
                                       JScrollPane scroll, Runnable onViewAll) {
        JButton viewAll = createLinkButton("View all", onViewAll);
        SectionHeader header = new SectionHeader(title, iconName, iconColor, viewAll);
        return createCardSection(header, scroll);
    }

    private JPanel createCardSection(SectionHeader header, JComponent content) {
        RoundedPanel section = new RoundedPanel(SECTION_RADIUS, Theme.CARD, true);
        section.setLayout(new BorderLayout(0, 12));
        section.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        section.add(header, BorderLayout.NORTH);
        section.add(content, BorderLayout.CENTER);
        return section;
    }

    private JButton createLinkButton(String text, Runnable action) {
        ModernButton button = new ModernButton(text, ModernButton.Variant.GHOST);
        button.setFont(Theme.font(Font.BOLD, 12));
        button.setForeground(Theme.ACCENT);
        button.setIcon(Icons.get(Icons.ARROW_RIGHT, 14, Theme.ACCENT));
        button.setHorizontalTextPosition(SwingConstants.LEADING);
        button.setIconTextGap(5);
        button.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        button.addActionListener(e -> action.run());
        return button;
    }

    private void configureRecentTables() {
        configureTableColumns(donationTable);
        configureTableColumns(requestTable);
        makeReadOnlyUnselectable(donationTable, donationScroll);
        makeReadOnlyUnselectable(requestTable, requestScroll);
    }

    private void makeReadOnlyUnselectable(JTable table, JScrollPane scroll) {
        table.setRowSelectionAllowed(false);
        table.setColumnSelectionAllowed(false);
        table.setCellSelectionEnabled(false);
        table.setFocusable(false);
        table.setPreferredScrollableViewportSize(new Dimension(0, Theme.TABLE_ROW_HEIGHT * 5));

        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_NEVER);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setWheelScrollingEnabled(false);
        scroll.setPreferredSize(new Dimension(0, Theme.TABLE_ROW_HEIGHT * 5 + 40));
    }

    private void configureTableColumns(JTable table) {
        table.getColumnModel().getColumn(0).setPreferredWidth(46);
        table.getColumnModel().getColumn(0).setMaxWidth(64);
        table.getColumnModel().getColumn(1).setPreferredWidth(140);
        table.getColumnModel().getColumn(2).setPreferredWidth(95);
        table.getColumnModel().getColumn(3).setPreferredWidth(130);
        if (table instanceof ModernTable modernTable) {
            modernTable.setStatusColumn(3);
        }
    }

    private void navigateTo(String card) {
        if (onNavigate != null) {
            onNavigate.accept(card);
        }
    }

    private void openInventory(String bloodGroup, String status) {
        if (onOpenInventory != null) {
            onOpenInventory.accept(bloodGroup, status);
        } else {
            navigateTo(MainView.INVENTORY);
        }
    }

    private void loadData() {
        if (busy) {
            return;
        }
        busy = true;
        refreshButton.setEnabled(false);
        refreshButton.setText("Refreshing...");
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
                    refreshButton.setText("Refresh");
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

        int maxGroupCount = data.getInventoryByGroup().values().stream()
                .mapToInt(Integer::intValue)
                .max()
                .orElse(1);
        for (Map.Entry<String, InventoryIndicator> entry : inventoryIndicators.entrySet()) {
            int count = data.getInventoryByGroup().getOrDefault(entry.getKey(), 0);
            entry.getValue().update(count, Math.max(1, maxGroupCount));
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

        // 1. Expired Units
        addAlertHeading("Expired units", Icons.CALENDAR_X,
                data.getExpiredUnits() > 0 ? Theme.DANGER : Theme.TEXT_MUTED);
        if (data.getExpiredUnits() > 0) {
            String msg = data.getExpiredUnits() + " expired unit(s) need attention.";
            alertsContent.add(new AlertItem(
                    Icons.CALENDAR_X, Theme.DANGER, Theme.DANGER_SOFT,
                    msg, new StatusBadge("Review", StatusBadge.Tone.DANGER),
                    () -> openInventory(null, "EXPIRED")));
            alertsContent.add(Box.createVerticalStrut(4));
        } else {
            addAlertNote("No expired units.");
        }

        alertsContent.add(Box.createVerticalStrut(10));

        // 2. Low Stock
        addAlertHeading("Low stock (" + ReportService.LOW_STOCK_THRESHOLD + " units or fewer)",
                Icons.ALERT_CIRCLE,
                data.getLowStockByGroup().isEmpty() ? Theme.SUCCESS : Theme.WARNING_TEXT);
        if (data.getAvailableUnits() == 0) {
            addAlertNote("No available stock recorded.");
        } else if (data.getLowStockByGroup().isEmpty()) {
            alertsContent.add(new AlertItem(
                    Icons.ALERT_CIRCLE, Theme.SUCCESS, Theme.SUCCESS_SOFT,
                    "All blood groups have healthy stock.",
                    new StatusBadge("Healthy", StatusBadge.Tone.SUCCESS), null));
        } else {
            data.getLowStockByGroup().forEach((group, count) -> {
                boolean out = count == 0;
                Color accent = out ? Theme.DANGER : Theme.WARNING_TEXT;
                Color bg = out ? Theme.DANGER_SOFT : Theme.WARNING_SOFT;
                StatusBadge badge = new StatusBadge(
                        out ? "Out of stock" : "Low stock",
                        out ? StatusBadge.Tone.DANGER : StatusBadge.Tone.WARNING);
                alertsContent.add(new AlertItem(
                        Icons.ALERT_CIRCLE, accent, bg,
                        stockText(group, count), badge,
                        () -> openInventory(group, "AVAILABLE")));
                alertsContent.add(Box.createVerticalStrut(4));
            });
        }

        alertsContent.add(Box.createVerticalStrut(10));

        // 3. Expiring Soon
        addAlertHeading("Expiring within " + EXPIRY_WINDOW_DAYS + " days",
                Icons.CLOCK,
                data.getExpiringSoon().isEmpty() ? Theme.TEXT_MUTED : Theme.WARNING_TEXT);
        if (data.getExpiringSoon().isEmpty()) {
            addAlertNote("No units expire in the next " + EXPIRY_WINDOW_DAYS + " days.");
        } else {
            for (BloodUnit unit : data.getExpiringSoon()) {
                long days = Math.max(0,
                        ChronoUnit.DAYS.between(LocalDate.now(), unit.getExpiryDate()));
                String daysText = days == 0 ? "Today" : days + "d left";
                alertsContent.add(new AlertItem(
                        Icons.CLOCK, Theme.WARNING_TEXT, Theme.WARNING_SOFT,
                        expiryText(unit),
                        new StatusBadge(daysText, StatusBadge.Tone.WARNING),
                        () -> openInventory(unit.getBloodGroup(), "AVAILABLE")));
                alertsContent.add(Box.createVerticalStrut(4));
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
        return "Unit #" + unit.getUnitId() + " - " + unit.getBloodGroup()
                + " - expires " + unit.getExpiryDate();
    }

    private void addAlertHeading(String text, String iconName, Color iconColor) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.add(new JLabel(Icons.get(iconName, 14, iconColor)));
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(Font.BOLD, 12));
        label.setForeground(Theme.TEXT);
        row.add(label);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        alertsContent.add(row);
        alertsContent.add(Box.createVerticalStrut(6));
    }

    private void addAlertNote(String text) {
        JLabel label = UIComponents.createSubtitle(text);
        label.setFont(Theme.font(Font.PLAIN, 12));
        label.setAlignmentX(LEFT_ALIGNMENT);
        alertsContent.add(label);
    }

    private void finishAlerts() {
        alertsContent.revalidate();
        alertsContent.repaint();
    }
}
