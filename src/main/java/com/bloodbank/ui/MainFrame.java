package com.bloodbank.ui;

import com.bloodbank.service.AuthService;
import com.bloodbank.ui.panels.DashboardPanel;
import com.bloodbank.ui.panels.DonationPanel;
import com.bloodbank.ui.panels.DonorPanel;
import com.bloodbank.ui.panels.InventoryPanel;
import com.bloodbank.ui.panels.PatientPanel;
import com.bloodbank.ui.panels.ReportsPanel;
import com.bloodbank.ui.panels.RequestPanel;
import com.bloodbank.ui.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.util.LinkedHashMap;
import java.util.Map;

/** Main application window: dark sidebar + CardLayout content area. */
public class MainFrame extends JFrame {

    private static final String DASHBOARD = "dashboard";
    private static final String DONORS = "donors";
    private static final String PATIENTS = "patients";
    private static final String DONATIONS = "donations";
    private static final String INVENTORY = "inventory";
    private static final String REQUESTS = "requests";
    private static final String REPORTS = "reports";

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentPanel = new JPanel(cardLayout);
    private final Map<String, JButton> navigationButtons = new LinkedHashMap<>();
    private final DashboardPanel dashboardPanel = new DashboardPanel();
    private final InventoryPanel inventoryPanel = new InventoryPanel();
    private final ReportsPanel reportsPanel = new ReportsPanel();
    private boolean navigationReady;

    public MainFrame() {
        super("Blood Bank Management System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1180, 760);
        setMinimumSize(new Dimension(980, 640));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        add(createSidebar(), BorderLayout.WEST);

        contentPanel.setBackground(UIComponents.LIGHT_GREY);
        contentPanel.add(dashboardPanel, DASHBOARD);
        contentPanel.add(new DonorPanel(), DONORS);
        contentPanel.add(new PatientPanel(), PATIENTS);
        contentPanel.add(new DonationPanel(), DONATIONS);
        contentPanel.add(inventoryPanel, INVENTORY);
        contentPanel.add(new RequestPanel(), REQUESTS);
        contentPanel.add(reportsPanel, REPORTS);
        add(contentPanel, BorderLayout.CENTER);

        showCard(DASHBOARD);
        setVisible(true);
    }

    private JPanel createSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(Theme.SIDEBAR);
        sidebar.setPreferredSize(new Dimension(232, 0));

        sidebar.add(createBrand());
        sidebar.add(Box.createVerticalStrut(18));

        Map<String, String> navigation = new LinkedHashMap<>();
        navigation.put("Dashboard", DASHBOARD);
        navigation.put("Donors", DONORS);
        navigation.put("Patients", PATIENTS);
        navigation.put("Donations", DONATIONS);
        navigation.put("Inventory", INVENTORY);
        navigation.put("Requests", REQUESTS);
        navigation.put("Reports", REPORTS);

        navigation.forEach((label, card) -> {
            JButton button = UIComponents.createSidebarButton(label);
            button.addActionListener(event -> showCard(card));
            navigationButtons.put(card, button);
            sidebar.add(createSidebarItem(button));
            sidebar.add(Box.createVerticalStrut(4));
        });

        sidebar.add(Box.createVerticalGlue());

        String username = AuthService.getCurrentAdmin() == null
                ? "Administrator" : AuthService.getCurrentAdmin().getUsername();
        JLabel userLabel = new JLabel("Signed in as " + username);
        userLabel.setForeground(Theme.TEXT_MUTED);
        userLabel.setFont(Theme.font(Font.PLAIN, 12));
        userLabel.setBorder(BorderFactory.createEmptyBorder(0, 22, 0, 22));
        userLabel.setAlignmentX(LEFT_ALIGNMENT);
        sidebar.add(userLabel);
        sidebar.add(Box.createVerticalStrut(10));

        JButton logoutButton = UIComponents.createPrimaryButton("Logout");
        logoutButton.setBorder(BorderFactory.createEmptyBorder(11, 16, 11, 16));
        logoutButton.addActionListener(event -> logout());
        sidebar.add(createSidebarItem(logoutButton));
        sidebar.add(Box.createVerticalStrut(20));

        return sidebar;
    }

    /**
     * Wraps a sidebar control so the rounded pill keeps a 10 px margin on both
     * sides while its text lines up on the shared 22 px gutter.
     */
    private JPanel createSidebarItem(JComponent component) {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
        wrapper.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        wrapper.setAlignmentX(LEFT_ALIGNMENT);
        wrapper.add(component, BorderLayout.CENTER);
        return wrapper;
    }

    private JPanel createBrand() {
        JPanel brand = new JPanel();
        brand.setLayout(new BoxLayout(brand, BoxLayout.Y_AXIS));
        brand.setBackground(Theme.SIDEBAR);
        brand.setBorder(BorderFactory.createEmptyBorder(24, 22, 16, 22));
        brand.setAlignmentX(LEFT_ALIGNMENT);

        JLabel name = new JLabel("BLOOD BANK");
        name.setForeground(Color.WHITE);
        name.setFont(Theme.font(Font.BOLD, 17));
        name.setAlignmentX(LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel("MANAGEMENT SYSTEM");
        subtitle.setForeground(Theme.ACCENT);
        subtitle.setFont(Theme.font(Font.BOLD, 10));
        subtitle.setAlignmentX(LEFT_ALIGNMENT);

        JPanel stripe = new JPanel();
        stripe.setBackground(Theme.ACCENT);
        stripe.setPreferredSize(new Dimension(44, 3));
        stripe.setMaximumSize(new Dimension(44, 3));
        stripe.setAlignmentX(LEFT_ALIGNMENT);

        brand.add(name);
        brand.add(Box.createVerticalStrut(3));
        brand.add(subtitle);
        brand.add(Box.createVerticalStrut(14));
        brand.add(stripe);
        return brand;
    }

    private void showCard(String card) {
        cardLayout.show(contentPanel, card);
        navigationButtons.forEach((name, button) ->
                button.setBackground(name.equals(card) ? UIComponents.RED : UIComponents.DARK));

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

    private void logout() {
        int answer = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to log out?", "Logout",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        AuthService.logout();
        dispose();
        SwingUtilities.invokeLater(() -> new LoginFrame());
    }
}
