package com.bloodbank.ui.panels;

import com.bloodbank.model.BloodUnit;
import com.bloodbank.service.ReportService;
import com.bloodbank.ui.MainView;
import com.bloodbank.ui.UIComponents;
import com.bloodbank.ui.components.AlertItem;
import com.bloodbank.ui.components.BloodGroupCard;
import com.bloodbank.ui.components.ModernButton;
import com.bloodbank.ui.components.QuickActionCard;
import com.bloodbank.ui.components.RoundedPanel;
import com.bloodbank.ui.components.SectionHeader;
import com.bloodbank.ui.components.StatCard;
import com.bloodbank.ui.components.StatusBadge;
import com.bloodbank.ui.dialogs.DonationDialog;
import com.bloodbank.ui.dialogs.DonorDialog;
import com.bloodbank.ui.dialogs.PatientDialog;
import com.bloodbank.ui.dialogs.RequestDialog;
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
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Window;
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

    private final Map<String, BloodGroupCard> bloodGroupCards = new LinkedHashMap<>();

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

        JPanel quickActionsSection = createQuickActionsSection();
        quickActionsSection.setAlignmentX(LEFT_ALIGNMENT);
        quickActionsSection.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                quickActionsSection.getPreferredSize().height));
        body.add(quickActionsSection);
        body.add(Box.createVerticalStrut(14));

        JPanel inventorySection = createInventorySection();
        inventorySection.setAlignmentX(LEFT_ALIGNMENT);
        inventorySection.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                inventorySection.getPreferredSize().height));
        body.add(inventorySection);
        body.add(Box.createVerticalStrut(14));

        JPanel alertsSection = createAlertsSection();
        alertsSection.setAlignmentX(LEFT_ALIGNMENT);
        body.add(alertsSection);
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

    private JPanel createQuickActionsSection() {
        JPanel grid = new JPanel(new GridLayout(1, 4, 12, 12));
        grid.setOpaque(false);
        grid.add(new QuickActionCard("Add donors", "Register a donor",
                Icons.DONORS, Theme.TEXT, this::openAddDonor));
        grid.add(new QuickActionCard("Add patient", "Register a patient",
                Icons.PATIENTS, Theme.TEXT, this::openAddPatient));
        grid.add(new QuickActionCard("Add donation", "Record a donation",
                Icons.DONATIONS, Theme.ACCENT, this::openAddDonation));
        grid.add(new QuickActionCard("Add request", "Create a request",
                Icons.REQUESTS, Theme.ACCENT, this::openAddRequest));

        SectionHeader header = new SectionHeader("Quick actions",
                Icons.ADD, Theme.ACCENT, null);
        return createCardSection(header, grid);
    }

    private JPanel createInventorySection() {
        JPanel grid = new JPanel(new GridLayout(1, 8, 10, 10));
        grid.setOpaque(false);
        for (String group : Validators.BLOOD_GROUPS) {
            BloodGroupCard card = new BloodGroupCard(group,
                    selected -> openInventory(selected, null));
            bloodGroupCards.put(group, card);
            grid.add(card);
        }

        JButton openBtn = createLinkButton("Open inventory",
                () -> openInventory(null, null));
        SectionHeader header = new SectionHeader("Available units by blood group",
                Icons.PACKAGE, Theme.ACCENT, openBtn);
        return createCardSection(header, grid);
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

    private Frame ownerFrame() {
        Window window = SwingUtilities.getWindowAncestor(this);
        return window instanceof Frame frame ? frame : null;
    }

    private void openAddDonor() {
        if (new DonorDialog(ownerFrame(), null).isSaved()) {
            loadData();
        }
    }

    private void openAddPatient() {
        if (new PatientDialog(ownerFrame(), null).isSaved()) {
            loadData();
        }
    }

    private void openAddDonation() {
        if (new DonationDialog(ownerFrame()).isSaved()) {
            loadData();
        }
    }

    private void openAddRequest() {
        if (new RequestDialog(ownerFrame()).isSaved()) {
            loadData();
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

        for (Map.Entry<String, BloodGroupCard> entry : bloodGroupCards.entrySet()) {
            int count = data.getInventoryByGroup().getOrDefault(entry.getKey(), 0);
            entry.getValue().update(count);
        }

        populateAlerts(data);
        updatedLabel.setText("Updated " + LocalTime.now().format(TIME));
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

        // 2. Expiring Soon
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
