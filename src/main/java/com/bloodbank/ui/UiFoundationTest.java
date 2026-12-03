package com.bloodbank.ui;

import com.bloodbank.ui.components.ModernButton;
import com.bloodbank.ui.components.ModernComboBox;
import com.bloodbank.ui.components.ModernPasswordField;
import com.bloodbank.ui.components.ModernTable;
import com.bloodbank.ui.components.ModernTextField;
import com.bloodbank.ui.components.RoundedPanel;
import com.bloodbank.ui.components.SearchField;
import com.bloodbank.ui.components.StatCard;
import com.bloodbank.ui.components.StatusBadge;
import com.bloodbank.ui.theme.Icons;
import com.bloodbank.ui.theme.Theme;
import com.formdev.flatlaf.FlatIntelliJLaf;

import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Headless verification of the Phase 1 UI foundation.
 *
 * <p>Runs as a console suite ({@code --test-ui}) so the theme, the reusable
 * components and the bundled icons are checked on every build without needing a
 * display. It complements the interactive visual check.</p>
 */
public final class UiFoundationTest {

    private static int passed;
    private static int failed;

    private UiFoundationTest() {
        // Utility class - no instances.
    }

    public static void run() throws Exception {
        Theme.install();
        Theme.install(); // must be idempotent

        check("FlatLaf IntelliJ is installed",
                UIManager.getLookAndFeel() instanceof FlatIntelliJLaf);
        checkThemeTokens();
        checkUiDefaults();

        AtomicReference<Throwable> componentError = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                checkComponents();
            } catch (Throwable error) {
                componentError.set(error);
            }
        });
        if (componentError.get() != null) {
            throw new IllegalStateException("UI component checks crashed.", componentError.get());
        }

        System.out.printf("%nUI foundation test: %d passed, %d failed%n", passed, failed);
        if (failed > 0) {
            throw new IllegalStateException(failed + " UI foundation check(s) failed.");
        }
        System.out.println("UI foundation test completed successfully.");
    }

    private static void checkThemeTokens() {
        check("Palette background #F5F6F8", hex(Theme.BACKGROUND).equals("#F5F6F8"));
        check("Palette card #FFFFFF", hex(Theme.CARD).equals("#FFFFFF"));
        check("Palette sidebar #20242C", hex(Theme.SIDEBAR).equals("#20242C"));
        check("Palette accent #D93644", hex(Theme.ACCENT).equals("#D93644"));
        check("Palette border #E9EBEF", hex(Theme.BORDER).equals("#E9EBEF"));
        check("Palette text #20242C", hex(Theme.TEXT).equals("#20242C"));
        check("Palette muted text #858B98", hex(Theme.TEXT_MUTED).equals("#858B98"));
        check("All radii are 10 px",
                Theme.RADIUS == 10 && Theme.CONTROL_RADIUS == 10);
        check("Control height", Theme.CONTROL_HEIGHT == 38);
        check("Table row height", Theme.TABLE_ROW_HEIGHT == 36);
        check("Font family is resolved", Theme.font(13).getFamily() != null);
    }

    private static void checkUiDefaults() {
        check("Component arc default",
                Integer.valueOf(Theme.CONTROL_RADIUS).equals(UIManager.getInt("Component.arc")));
        check("Popup arc is 10 px",
                Integer.valueOf(10).equals(UIManager.getInt("Popup.arc")));
        check("Scrollbar thumb arc is 10 px",
                Integer.valueOf(10).equals(UIManager.getInt("ScrollBar.thumbArc")));
        check("Text fields use the 10 px arc",
                Integer.valueOf(10).equals(UIManager.getInt("TextComponent.arc")));
        check("Combo boxes use the 10 px arc",
                Integer.valueOf(10).equals(UIManager.getInt("ComboBox.arc")));
        Font defaultFont = UIManager.getFont("defaultFont");
        check("Default font installed",
                defaultFont != null && defaultFont.getFamily().equals(Theme.font(13).getFamily()));
        check("Table grid lines disabled",
                Boolean.FALSE.equals(UIManager.get("Table.showHorizontalLines")));
    }

    private static void checkComponents() {
        checkRoundedPanel();
        checkButtons();
        checkFields();
        checkToolbar();
        checkStatCard();
        checkStatusBadge();
        checkTable();
        checkIcons();
    }

    private static void checkRoundedPanel() {
        RoundedPanel card = new RoundedPanel(Theme.RADIUS, Color.WHITE, true);
        RoundedPanel plain = new RoundedPanel(Theme.RADIUS, Color.WHITE, false);
        BufferedImage image = paint(card, 200, 100);
        BufferedImage plainImage = paint(plain, 200, 100);
        check("RoundedPanel corners stay transparent", alpha(image, 0, 0) == 0);
        check("RoundedPanel centre uses the card colour",
                rgb(image, 100, 50) == (Color.WHITE.getRGB() & 0xFFFFFF));
        check("RoundedPanel paints a shadow",
                alpha(image, 100, 98) > 0
                        && alpha(image, 100, 98) < 255
                        && alpha(plainImage, 100, 98) == 255);
    }

    private static void checkButtons() {
        ModernButton button = new ModernButton("Save", ModernButton.Variant.PRIMARY);
        check("Button meets the control height",
                button.getPreferredSize().height >= Theme.CONTROL_HEIGHT);

        int normal = rgb(paint(button, 140, 40), 8, 20);
        button.getModel().setRollover(true);
        int hover = rgb(paint(button, 140, 40), 8, 20);
        check("Button hover changes the fill", normal != hover);

        button.getModel().setPressed(true);
        button.getModel().setArmed(true);
        int pressed = rgb(paint(button, 140, 40), 8, 20);
        check("Button pressed state changes the fill", pressed != hover);

        button.getModel().setPressed(false);
        button.getModel().setArmed(false);
        button.getModel().setRollover(false);
        button.setEnabled(false);
        int disabled = rgb(paint(button, 140, 40), 8, 20);
        check("Button disabled state mutes the fill", disabled != normal);
    }

    private static void checkFields() {
        check("Text field uses the control height",
                new ModernTextField().getPreferredSize().height == Theme.CONTROL_HEIGHT);
        check("Password field uses the control height",
                new ModernPasswordField().getPreferredSize().height == Theme.CONTROL_HEIGHT);
        check("Combo box uses the control height",
                new ModernComboBox<>(new String[]{"A", "B"}).getPreferredSize().height
                        == Theme.CONTROL_HEIGHT);

        SearchField search = new SearchField();
        check("Search field has a placeholder",
                "Search…".equals(search.getClientProperty("JTextField.placeholderText")));
        check("Search field has a leading icon",
                search.getClientProperty("JTextField.leadingIcon") instanceof Icon);
        check("Search field has a usable minimum width",
                search.getPreferredSize().width >= 240);

        // FlatLaf's roundRect flag forces a pill shape and ignores the arc tokens.
        check("Inputs are not forced into a pill shape",
                new ModernTextField().getClientProperty("JComponent.roundRect") == null
                        && new ModernPasswordField().getClientProperty("JComponent.roundRect") == null
                        && new ModernComboBox<String>().getClientProperty("JComponent.roundRect") == null
                        && search.getClientProperty("JComponent.roundRect") == null);
    }

    private static void checkToolbar() {
        JPanel toolbar = UIComponents.createToolbar(new FlowLayout(FlowLayout.LEFT));
        check("Toolbar uses the card surface", Theme.CARD.equals(toolbar.getBackground()));
        check("Toolbar has a separator border", toolbar.getBorder() != null);

        toolbar.add(new ModernButton("Search", ModernButton.Variant.SECONDARY));
        toolbar.add(new ModernButton("Clear", ModernButton.Variant.GHOST));
        toolbar.setSize(400, 64);
        toolbar.doLayout();
        check("Toolbar lays controls out on one row",
                toolbar.getComponent(0).getY() == toolbar.getComponent(1).getY());
        check("Toolbar starts on the page gutter",
                toolbar.getComponent(0).getX() == UIComponents.PAGE_PADDING);

        JPanel body = UIComponents.createPageBody();
        check("Page body uses the shared gutter",
                body.getBorder().getBorderInsets(body).left == UIComponents.PAGE_PADDING
                        && body.getBorder().getBorderInsets(body).right
                        == UIComponents.PAGE_PADDING);

        JPanel actions = UIComponents.createActionRow(new FlowLayout(FlowLayout.LEFT));
        actions.add(new ModernButton("Edit", ModernButton.Variant.SECONDARY));
        actions.setSize(400, 60);
        actions.doLayout();
        check("Action row starts on the page gutter",
                actions.getComponent(0).getX() == UIComponents.PAGE_PADDING);
    }

    private static void checkStatCard() {
        StatCard card = new StatCard("Total donors", "…", Theme.SIDEBAR);
        card.setValue("128");
        check("StatCard updates its value", findLabel(card, "128") != null);
        check("StatCard has a usable size",
                card.getPreferredSize().width > 0 && card.getPreferredSize().height > 0);
    }

    private static void checkStatusBadge() {
        check("ACCEPTED is a success tone",
                StatusBadge.toneFor("ACCEPTED") == StatusBadge.Tone.SUCCESS);
        check("PENDING is a warning tone",
                StatusBadge.toneFor("PENDING") == StatusBadge.Tone.WARNING);
        check("EXPIRED is a danger tone",
                StatusBadge.toneFor("EXPIRED") == StatusBadge.Tone.DANGER);
        check("ISSUED is an info tone",
                StatusBadge.toneFor("ISSUED") == StatusBadge.Tone.INFO);
        check("Unknown statuses are neutral",
                StatusBadge.toneFor("SOMETHING_ELSE") == StatusBadge.Tone.NEUTRAL);
        check("Null statuses are neutral",
                StatusBadge.toneFor(null) == StatusBadge.Tone.NEUTRAL);
        check("Status labels are humanised",
                "Partially fulfilled".equals(StatusBadge.humanize("PARTIALLY_FULFILLED")));

        StatusBadge badge = new StatusBadge("Accepted", StatusBadge.Tone.SUCCESS);
        check("Status badge paints a pill", countOpaque(paint(badge, 100, 26)) > 0);
    }

    private static void checkTable() {
        ModernTable table = new ModernTable(new String[]{"ID", "Status"});
        check("Table row height", table.getRowHeight() == Theme.TABLE_ROW_HEIGHT);
        check("Table cells are read-only", !table.isCellEditable(0, 0));

        table.setStatusColumn(1);
        Component cell = table.getCellRenderer(0, 1).getTableCellRendererComponent(
                table, "EXPIRED", false, false, 0, 1);
        check("Status column renderer produces a component", cell != null);
        check("Status column renderer paints a pill", countOpaque(paint(cell, 160, 36)) > 0);

        table.getModel().addRow(new Object[]{"1", "PENDING"});
        table.getModel().addRow(new Object[]{"2", "ISSUED"});
        table.setSize(320, 100);
        table.doLayout();
        java.awt.Rectangle first = table.getCellRect(0, 0, true);
        table.dispatchEvent(new java.awt.event.MouseEvent(table,
                java.awt.event.MouseEvent.MOUSE_MOVED, System.currentTimeMillis(), 0,
                first.x + 2, first.y + 2, 0, false));
        check("Pointer tracks the hovered row", table.isRowHovered(0));
        Component hoverCell = table.getCellRenderer(0, 0).getTableCellRendererComponent(
                table, "1", false, false, 0, 0);
        check("Hovered row uses the hover fill",
                Theme.ROW_HOVER.equals(hoverCell.getBackground()));
        Component hoverStatus = table.getCellRenderer(0, 1).getTableCellRendererComponent(
                table, "PENDING", false, false, 0, 1);
        check("Hovered status cell keeps the hover fill",
                Theme.ROW_HOVER.equals(hoverStatus.getBackground()));
        table.dispatchEvent(new java.awt.event.MouseEvent(table,
                java.awt.event.MouseEvent.MOUSE_EXITED, System.currentTimeMillis(), 0, -1, -1, 0,
                false));
        check("Leaving the table clears the hover row", !table.isRowHovered(0));

        table.clearSelection();
        table.getModel().addRow(new Object[]{"3", "PENDING"});
        table.setRowSelectionInterval(0, 0);
        Component selected = table.getCellRenderer(0, 0).getTableCellRendererComponent(
                table, "1", true, false, 0, 0);
        check("Selected row uses the selection fill",
                Theme.ACCENT.equals(selected.getBackground()));
        check("Selected row uses the white selection text",
                java.awt.Color.WHITE.equals(selected.getForeground()));
        check("Selected status cell keeps the selection fill",
                Theme.ACCENT.equals(((java.awt.Component) table.getCellRenderer(0, 1)
                        .getTableCellRendererComponent(table, "PENDING", true, false, 0, 1))
                        .getBackground()));
        check("Selected row reports as selected", table.getSelectedRow() == 0);
        table.clearSelection();
        table.dispatchEvent(new java.awt.event.MouseEvent(table,
                java.awt.event.MouseEvent.MOUSE_EXITED, System.currentTimeMillis(), 0, -1, -1, 0,
                false));
        check("Leaving the table clears the hover row", !table.isRowHovered(0));

        String longText = "Very long hospital or address string that exceeds column width";
        table.getModel().addRow(new Object[]{"2", longText});
        javax.swing.JScrollPane scroll = UIComponents.createScrollPane(table);
        scroll.setSize(200, 140);
        scroll.doLayout();
        table.setSize(200, Theme.TABLE_ROW_HEIGHT * 2);
        table.getTableHeader().setSize(200, 38);
        table.doLayout();
        java.awt.Rectangle shortRect = table.getCellRect(0, 0, false);
        int lastRow = table.getRowCount() - 1;
        java.awt.Rectangle longRect = table.getCellRect(lastRow, 1, false);
        String shortTip = table.getToolTipText(new java.awt.event.MouseEvent(table,
                java.awt.event.MouseEvent.MOUSE_MOVED, System.currentTimeMillis(), 0,
                shortRect.x + 4, shortRect.y + 4, 0, false));
        String longTip = table.getToolTipText(new java.awt.event.MouseEvent(table,
                java.awt.event.MouseEvent.MOUSE_MOVED, System.currentTimeMillis(), 0,
                longRect.x + 4, longRect.y + 4, 0, false));
        check("Short table cells omit tooltips", shortTip == null);
        check("Truncated table cells expose full-text tooltips", longText.equals(longTip));

        UIComponents.showTableEmptyState(scroll, table, true, "No records yet.");
        check("Empty state swaps viewport away from table",
                scroll.getViewport().getView() != table
                        && findLabel((Container) scroll.getViewport().getView(), "No records yet.") != null);
        UIComponents.showTableEmptyState(scroll, table, false, "No records yet.");
        check("Populated state restores table viewport",
                scroll.getViewport().getView() == table);
    }

    private static void checkIcons() {
        check("All 15+ required icons are bundled", Icons.names().size() >= 15);
        for (String name : Icons.names()) {
            Icon icon = Icons.get(name, 18, Theme.TEXT);
            BufferedImage image = new BufferedImage(18, 18, BufferedImage.TYPE_INT_ARGB);
            Graphics2D graphics = image.createGraphics();
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            icon.paintIcon(null, graphics, 0, 0);
            graphics.dispose();
            check("Icon renders: " + name, countOpaque(image) > 0);
        }
        try {
            Icons.get("not-a-real-icon");
            check("Unknown icon names are rejected", false);
        } catch (IllegalArgumentException expected) {
            check("Unknown icon names are rejected", true);
        }
    }

    private static BufferedImage paint(Component component, int width, int height) {
        if (component instanceof JComponent swingComponent) {
            swingComponent.setSize(width, height);
            swingComponent.doLayout();
        }
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        component.paint(graphics);
        graphics.dispose();
        return image;
    }

    private static int countOpaque(BufferedImage image) {
        int count = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if ((image.getRGB(x, y) >>> 24) != 0) {
                    count++;
                }
            }
        }
        return count;
    }

    private static int alpha(BufferedImage image, int x, int y) {
        return image.getRGB(x, y) >>> 24;
    }

    private static int rgb(BufferedImage image, int x, int y) {
        return image.getRGB(x, y) & 0xFFFFFF;
    }

    private static JLabel findLabel(Container container, String text) {
        for (Component child : container.getComponents()) {
            if (child instanceof JLabel label && text.equals(label.getText())) {
                return label;
            }
            if (child instanceof Container nested) {
                JLabel found = findLabel(nested, text);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static String hex(Color color) {
        return String.format("#%02X%02X%02X", color.getRed(), color.getGreen(), color.getBlue());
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
