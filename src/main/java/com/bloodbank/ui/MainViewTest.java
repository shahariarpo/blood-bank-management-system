package com.bloodbank.ui;

import com.bloodbank.ui.components.Sidebar;
import com.bloodbank.ui.theme.Icons;
import com.bloodbank.ui.theme.Theme;

import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Headless verification of the Phase 3 main-window shell.
 *
 * <p>Runs as a console suite ({@code --test-main}) so the sidebar order, Lucide
 * icons, active/hover states, CardLayout navigation and minimum-width layouts
 * are checked without opening a window.</p>
 */
public final class MainViewTest {

    private static int passed;
    private static int failed;

    private MainViewTest() {
        // Utility class - no instances.
    }

    public static void run() throws Exception {
        Theme.install();

        AtomicReference<Throwable> error = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                checkShell();
            } catch (Throwable throwable) {
                error.set(throwable);
            }
        });
        if (error.get() != null) {
            throw new IllegalStateException("Main window checks crashed.", error.get());
        }

        System.out.printf("%nMain window test: %d passed, %d failed%n", passed, failed);
        if (failed > 0) {
            throw new IllegalStateException(failed + " main window check(s) failed.");
        }
        System.out.println("Main window test completed successfully.");
    }

    private static void checkShell() {
        AtomicBoolean logoutRequested = new AtomicBoolean();
        MainView view = new MainView(() -> logoutRequested.set(true));
        Sidebar sidebar = view.sidebar();

        List<String> cards = List.of(
                MainView.DASHBOARD, MainView.DONORS, MainView.DONATIONS,
                MainView.INVENTORY, MainView.PATIENTS, MainView.REQUESTS,
                MainView.REPORTS);
        List<String> labels = List.of(
                "Dashboard", "Donors", "Donations", "Inventory",
                "Patients", "Blood Requests", "Reports");
        List<String> icons = List.of(
                Icons.DASHBOARD, Icons.DONORS, Icons.DONATIONS, Icons.INVENTORY,
                Icons.PATIENTS, Icons.REQUESTS, Icons.REPORTS);

        check("Sidebar exposes the required cards in order", view.cards().equals(cards));
        check("Sidebar uses the required Lucide icons", sidebar.iconNames().equals(icons));

        for (int i = 0; i < cards.size(); i++) {
            String card = cards.get(i);
            JButton button = sidebar.navigationButton(card);
            check("Sidebar label: " + labels.get(i), labels.get(i).equals(button.getText()));
            check("Sidebar icon present: " + labels.get(i), button.getIcon() != null);
        }
        check("Logout has an icon", sidebar.logoutButton().getIcon() != null);
        check("Logout is labelled", "Logout".equals(sidebar.logoutButton().getText()));
        sidebar.logoutButton().doClick(0);
        check("Logout item fires the callback", logoutRequested.get());

        check("Dashboard is active on startup", MainView.DASHBOARD.equals(view.activeCard()));
        checkActiveState(sidebar, cards, MainView.DASHBOARD);

        checkHoverState(sidebar.navigationButton(MainView.DONORS), "inactive");
        checkHoverState(sidebar.navigationButton(MainView.DASHBOARD), "active");

        for (int i = 0; i < cards.size(); i++) {
            String card = cards.get(i);
            sidebar.navigationButton(card).doClick(0);
            check("Navigation switches to " + labels.get(i), card.equals(view.activeCard()));
            check("CardLayout shows the " + labels.get(i) + " panel",
                    view.visiblePanel() == view.contentPanel().getComponent(i));
            checkActiveState(sidebar, cards, card);
        }

        checkMinimumLayout(view, cards, labels);
    }

    private static void checkActiveState(Sidebar sidebar, List<String> cards, String expected) {
        for (String card : cards) {
            JButton button = sidebar.navigationButton(card);
            boolean selected = card.equals(expected);
            check("Active pill colour: " + card,
                    (selected ? Theme.ACCENT : Theme.SIDEBAR).equals(button.getBackground()));
            check("Active label colour: " + card,
                    (selected ? Color.WHITE : Theme.SIDEBAR_TEXT).equals(button.getForeground()));
            Icon expectedIcon = Icons.get(sidebar.iconNames().get(cards.indexOf(card)),
                    Sidebar.ICON_SIZE, selected ? Color.WHITE : Theme.SIDEBAR_TEXT);
            check("Active icon colour: " + card, expectedIcon == button.getIcon());
        }
    }

    private static void checkHoverState(JButton button, String state) {
        int normal = rgb(paint(button, 180, 46), 12, 23);
        button.getModel().setRollover(true);
        int hover = rgb(paint(button, 180, 46), 12, 23);
        button.getModel().setRollover(false);
        check(state + " navigation hover changes the fill", normal != hover);
    }

    private static void checkMinimumLayout(
            MainView view, List<String> cards, List<String> labels) {
        int[][] sizes = {{980, 640}, {1180, 760}, {1440, 900}};
        for (int[] size : sizes) {
            int width = size[0];
            int height = size[1];
            view.setSize(width, height);
            view.doLayout();
            String suffix = " at " + width + "x" + height;
            check("Sidebar keeps its fixed width" + suffix,
                    view.sidebar().getWidth() == Sidebar.WIDTH);
            check("Content fills the remaining width" + suffix,
                    view.contentPanel().getWidth() == width - Sidebar.WIDTH);

            for (int i = 0; i < cards.size(); i++) {
                String card = cards.get(i);
                view.showCard(card);
                JPanel content = view.contentPanel();
                content.doLayout();
                JComponent panel = (JComponent) content.getComponent(i);
                check("Panel fills the content width" + suffix + ": " + labels.get(i),
                        panel.getWidth() == content.getWidth());
                check("No horizontal overflow" + suffix + ": " + labels.get(i),
                        fitsWidth(panel));
            }
        }
    }

    private static boolean fitsWidth(Container container) {
        for (Component child : container.getComponents()) {
            if (child instanceof JScrollPane || child.getWidth() == 0) {
                continue;
            }
            if (child.getX() < 0 || child.getX() + child.getWidth()
                    > container.getWidth() + 1) {
                return false;
            }
        }
        return true;
    }

    private static BufferedImage paint(Component component, int width, int height) {
        component.setSize(width, height);
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        component.paint(graphics);
        graphics.dispose();
        return image;
    }

    private static int rgb(BufferedImage image, int x, int y) {
        return image.getRGB(x, y) & 0xFFFFFF;
    }

    private static void check(String label, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("  OK   " + label);
        } else {
            failed++;
            System.out.println("  FAIL " + label);
        }
    }
}
