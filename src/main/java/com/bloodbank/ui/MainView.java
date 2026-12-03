package com.bloodbank.ui;

import com.bloodbank.ui.components.Sidebar;
import com.bloodbank.ui.panels.DashboardPanel;
import com.bloodbank.ui.panels.DonationPanel;
import com.bloodbank.ui.panels.DonorPanel;
import com.bloodbank.ui.panels.InventoryPanel;
import com.bloodbank.ui.panels.PatientPanel;
import com.bloodbank.ui.panels.ReportsPanel;
import com.bloodbank.ui.panels.RequestPanel;
import com.bloodbank.ui.theme.Theme;

import javax.swing.JComponent;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Shell of the main application: sidebar plus {@link CardLayout} content.
 *
 * <p>This is a plain panel so navigation, active states and minimum window
 * layout can be checked without opening a top-level window.</p>
 */
public class MainView extends JPanel {

    public static final String DASHBOARD = "dashboard";
    public static final String DONORS = "donors";
    public static final String DONATIONS = "donations";
    public static final String INVENTORY = "inventory";
    public static final String PATIENTS = "patients";
    public static final String REQUESTS = "requests";
    public static final String REPORTS = "reports";

    private static final List<String> CARDS = List.of(
            DASHBOARD, DONORS, DONATIONS, INVENTORY, PATIENTS, REQUESTS, REPORTS);

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentPanel = new JPanel(cardLayout);
    private final Map<String, JComponent> panels = new LinkedHashMap<>();
    private final Sidebar sidebar;
    private final DashboardPanel dashboardPanel;
    private final InventoryPanel inventoryPanel = new InventoryPanel();
    private final ReportsPanel reportsPanel = new ReportsPanel();
    private String activeCard;
    private boolean navigationReady;

    /** Creates the shell with navigation and logout callbacks supplied by the frame. */
    public MainView(Runnable onLogout) {
        super(new BorderLayout());
        setBackground(Theme.BACKGROUND);

        dashboardPanel = new DashboardPanel(this::showCard, this::openInventory);
        sidebar = new Sidebar(this::showCard, onLogout);
        add(sidebar, BorderLayout.WEST);

        contentPanel.setBackground(Theme.BACKGROUND);
        addPanel(DASHBOARD, dashboardPanel);
        addPanel(DONORS, new DonorPanel());
        addPanel(DONATIONS, new DonationPanel());
        addPanel(INVENTORY, inventoryPanel);
        addPanel(PATIENTS, new PatientPanel());
        addPanel(REQUESTS, new RequestPanel());
        addPanel(REPORTS, reportsPanel);
        add(contentPanel, BorderLayout.CENTER);

        showCard(DASHBOARD);
    }

    /** Card names in sidebar and content order. */
    public List<String> cards() {
        return CARDS;
    }

    public String activeCard() {
        return activeCard;
    }

    public Sidebar sidebar() {
        return sidebar;
    }

    public JPanel contentPanel() {
        return contentPanel;
    }

    /** Shows one screen and refreshes live panels when they are revisited. */
    public void showCard(String card) {
        if (!CARDS.contains(card)) {
            throw new IllegalArgumentException("Unknown navigation card: " + card);
        }
        cardLayout.show(contentPanel, card);
        sidebar.setActive(card);
        activeCard = card;

        // Panels load once in their constructors. Refresh live data when revisited.
        if (navigationReady) {
            if (DASHBOARD.equals(card)) {
                dashboardPanel.reload();
            } else if (INVENTORY.equals(card)) {
                inventoryPanel.reload();
            } else if (REPORTS.equals(card)) {
                reportsPanel.reload();
            }
        }
        navigationReady = true;
    }

    /** The currently displayed content card. */
    public JComponent visiblePanel() {
        for (JComponent component : panels.values()) {
            if (component.isVisible()) {
                return component;
            }
        }
        return null;
    }

    private void openInventory(String bloodGroup, String status) {
        inventoryPanel.applyFilter(bloodGroup, status);
        showCard(INVENTORY);
    }

    private void addPanel(String card, JComponent panel) {
        panels.put(card, panel);
        contentPanel.add(panel, card);
    }
}
