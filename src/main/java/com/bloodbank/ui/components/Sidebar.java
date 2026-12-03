package com.bloodbank.ui.components;

import com.bloodbank.service.AuthService;
import com.bloodbank.ui.MainView;
import com.bloodbank.ui.theme.Icons;
import com.bloodbank.ui.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Dark application sidebar used by the main window.
 *
 * <p>The sidebar owns its navigation pills, Lucide icons and active state; the
 * host frame only supplies navigation and logout callbacks. Keeping it as a
 * plain {@link JPanel} lets the layout be verified without opening a window.</p>
 */
public class Sidebar extends JPanel {

    /** Fixed sidebar width used by the main window. */
    public static final int WIDTH = 232;

    /** Icon size shared by navigation and logout items. */
    public static final int ICON_SIZE = 18;

    private static final int ITEM_HEIGHT = 46;

    private final Map<String, JButton> navigationButtons = new LinkedHashMap<>();
    private final Map<String, String> iconNames = new LinkedHashMap<>();
    private final JButton logoutButton;
    private String activeCard;

    /**
     * Creates the sidebar.
     *
     * @param onNavigate called with the card name when a navigation item is clicked
     * @param onLogout  called when the Logout item is confirmed by the host frame
     */
    public Sidebar(Consumer<String> onNavigate, Runnable onLogout) {
        Objects.requireNonNull(onNavigate, "Navigation callback is required.");
        Objects.requireNonNull(onLogout, "Logout callback is required.");

        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(Theme.SIDEBAR);
        setPreferredSize(new Dimension(WIDTH, 0));

        add(createBrand());
        add(Box.createVerticalStrut(18));

        addItem("Dashboard", MainView.DASHBOARD, Icons.DASHBOARD, onNavigate);
        addItem("Donors", MainView.DONORS, Icons.DONORS, onNavigate);
        addItem("Donations", MainView.DONATIONS, Icons.DONATIONS, onNavigate);
        addItem("Inventory", MainView.INVENTORY, Icons.INVENTORY, onNavigate);
        addItem("Patients", MainView.PATIENTS, Icons.PATIENTS, onNavigate);
        addItem("Blood Requests", MainView.REQUESTS, Icons.REQUESTS, onNavigate);
        addItem("Reports", MainView.REPORTS, Icons.REPORTS, onNavigate);

        add(Box.createVerticalGlue());

        String username = AuthService.getCurrentAdmin() == null
                ? "Administrator" : AuthService.getCurrentAdmin().getUsername();
        JLabel userLabel = new JLabel("Signed in as " + username);
        userLabel.setForeground(Theme.TEXT_MUTED);
        userLabel.setFont(Theme.font(Font.PLAIN, 12));
        userLabel.setBorder(BorderFactory.createEmptyBorder(0, 22, 0, 22));
        userLabel.setAlignmentX(LEFT_ALIGNMENT);
        add(userLabel);
        add(Box.createVerticalStrut(10));

        logoutButton = createLogoutButton(onLogout);
        add(wrap(logoutButton));
        add(Box.createVerticalStrut(20));
    }

    /** Card names in the order required by AGENT.md. */
    public List<String> cards() {
        return List.copyOf(navigationButtons.keySet());
    }

    /** Bundled icon name used by each card's navigation item. */
    public List<String> iconNames() {
        return List.copyOf(iconNames.values());
    }

    public JButton navigationButton(String card) {
        return navigationButtons.get(card);
    }

    public JButton logoutButton() {
        return logoutButton;
    }

    public String activeCard() {
        return activeCard;
    }

    /** Highlights one navigation item and recolours its icon for the red pill. */
    public void setActive(String card) {
        if (!navigationButtons.containsKey(card)) {
            throw new IllegalArgumentException("Unknown navigation card: " + card);
        }
        activeCard = card;
        navigationButtons.forEach((name, button) -> {
            boolean selected = name.equals(card);
            button.setBackground(selected ? Theme.ACCENT : Theme.SIDEBAR);
            button.setForeground(selected ? Color.WHITE : Theme.SIDEBAR_TEXT);
            button.setIcon(icon(name, selected));
        });
    }

    private void addItem(String label, String card, String iconName, Consumer<String> onNavigate) {
        JButton button = new ModernButton(label, ModernButton.Variant.NAV);
        styleAsSidebarItem(button);
        iconNames.put(card, iconName);
        button.setIcon(icon(card, false));
        button.setIconTextGap(12);
        button.addActionListener(event -> onNavigate.accept(card));
        navigationButtons.put(card, button);
        add(wrap(button));
        add(Box.createVerticalStrut(4));
    }

    private Icon icon(String card, boolean selected) {
        return Icons.get(iconNames.get(card), ICON_SIZE,
                selected ? Color.WHITE : Theme.SIDEBAR_TEXT);
    }

    private JButton createLogoutButton(Runnable onLogout) {
        JButton button = new ModernButton("Logout", ModernButton.Variant.DANGER);
        styleAsSidebarItem(button);
        button.setIcon(Icons.get(Icons.LOGOUT, ICON_SIZE, Color.WHITE));
        button.setIconTextGap(12);
        button.addActionListener(event -> onLogout.run());
        return button;
    }

    private void styleAsSidebarItem(JButton button) {
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setFont(Theme.font(Font.PLAIN, 14));
        button.setBorder(BorderFactory.createEmptyBorder(11, 12, 11, 12));
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, ITEM_HEIGHT));
        button.setAlignmentX(LEFT_ALIGNMENT);
    }

    /**
     * Wraps a sidebar control so its rounded pill keeps a 10 px margin on both
     * sides while its text lines up on the shared 22 px gutter.
     */
    private JPanel wrap(JComponent component) {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
        wrapper.setMaximumSize(new Dimension(Integer.MAX_VALUE, ITEM_HEIGHT));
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

        JLabel name = new JLabel("BloodBank");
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
}
