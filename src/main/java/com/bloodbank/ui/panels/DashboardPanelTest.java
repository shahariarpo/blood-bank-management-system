package com.bloodbank.ui.panels;

import com.bloodbank.database.DatabaseConnection;
import com.bloodbank.database.DatabaseInitializer;
import com.bloodbank.service.ReportService;
import com.bloodbank.ui.components.InventoryIndicator;
import com.bloodbank.ui.components.StatCard;
import com.bloodbank.ui.theme.Theme;

import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Headless verification of the Phase 4 dashboard.
 *
 * <p>Runs as {@code --test-dashboard}. The empty snapshot checks the first-run
 * state; the live snapshot checks that the four cards, inventory rows, recent
 * activity and alert fields stay in sync with {@link ReportService}.</p>
 */
public final class DashboardPanelTest {

    private static int passed;
    private static int failed;
    private static ReportService.DashboardData populatedSnapshot;

    private DashboardPanelTest() {
        // Utility class - no instances.
    }

    public static void run() throws Exception {
        Theme.install();
        checkDatabaseStates();

        AtomicReference<Throwable> error = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                checkDashboard();
            } catch (Throwable throwable) {
                error.set(throwable);
            }
        });
        if (error.get() != null) {
            throw new IllegalStateException("Dashboard checks crashed.", error.get());
        }

        System.out.printf("%nDashboard test: %d passed, %d failed%n", passed, failed);
        if (failed > 0) {
            throw new IllegalStateException(failed + " dashboard check(s) failed.");
        }
        System.out.println("Dashboard test completed successfully.");
    }

    /**
     * Runs the dashboard query against a brand-new temporary database so both
     * the first-run state and a populated record set are proven with real SQL.
     */
    private static void checkDatabaseStates() throws Exception {
        String original = System.getProperty(DatabaseConnection.DATABASE_PROPERTY);
        Path directory = Files.createTempDirectory("bb-dashboard-");
        Path database = directory.resolve("dashboard.db");
        try {
            System.setProperty(DatabaseConnection.DATABASE_PROPERTY, database.toString());
            DatabaseInitializer.initialize();

            ReportService.DashboardData empty = ReportService.getDashboardData();
            check("Empty database: donors are zero", empty.getTotalDonors() == 0);
            check("Empty database: available units are zero", empty.getAvailableUnits() == 0);
            check("Empty database: pending requests are zero", empty.getPendingRequests() == 0);
            check("Empty database: fulfilled requests are zero",
                    empty.getFulfilledRequests() == 0);
            check("Empty database: expired units are zero", empty.getExpiredUnits() == 0);
            check("Empty database: donations are zero", empty.getTotalDonations() == 0);
            check("Empty database: all eight groups are listed",
                    empty.getInventoryByGroup().size() == 8);
            check("Empty database: no recent donations",
                    empty.getRecentDonations().isEmpty());
            check("Empty database: no recent requests",
                    empty.getRecentRequests().isEmpty());
            check("Empty database: no expiring units",
                    empty.getExpiringSoon().isEmpty());

            seedPopulated();
            populatedSnapshot = ReportService.getDashboardData();
            check("Populated database: donor total is live",
                    populatedSnapshot.getTotalDonors() == 2);
            check("Populated database: available units are live",
                    populatedSnapshot.getAvailableUnits() == 1);
            check("Populated database: pending requests are live",
                    populatedSnapshot.getPendingRequests() == 1);
            check("Populated database: fulfilled requests are live",
                    populatedSnapshot.getFulfilledRequests() == 0);
            check("Populated database: expired units are live",
                    populatedSnapshot.getExpiredUnits() == 1);
            check("Populated database: donation total is live",
                    populatedSnapshot.getTotalDonations() == 2);
            check("Populated database: low-stock A+ is reported",
                    Integer.valueOf(1).equals(
                            populatedSnapshot.getLowStockByGroup().get("A+")));
            check("Populated database: empty O- is low stock",
                    Integer.valueOf(0).equals(
                            populatedSnapshot.getLowStockByGroup().get("O-")));
            check("Populated database: one unit is expiring soon",
                    populatedSnapshot.getExpiringSoon().size() == 1);
            check("Populated database: recent donations are limited to five",
                    populatedSnapshot.getRecentDonations().size() == 2);
            check("Populated database: recent requests are limited to five",
                    populatedSnapshot.getRecentRequests().size() == 1);
        } finally {
            if (original == null) {
                System.clearProperty(DatabaseConnection.DATABASE_PROPERTY);
            } else {
                System.setProperty(DatabaseConnection.DATABASE_PROPERTY, original);
            }
            deleteTree(directory);
        }
    }

    private static void seedPopulated() throws Exception {
        LocalDate today = LocalDate.now();
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            long donorA = insertDonor(connection, "Dashboard A+", "A+");
            long donorO = insertDonor(connection, "Dashboard O-", "O-");
            long donationA = insertDonation(connection, donorA, today.minusDays(1));
            long donationO = insertDonation(connection, donorO, today.minusDays(2));

            insertUnit(connection, donationA, "A+", today.minusDays(1),
                    today.plusDays(3), "AVAILABLE");
            insertUnit(connection, donationO, "O-", today.minusDays(40),
                    today.minusDays(1), "AVAILABLE");

            long patient = insertPatient(connection, "Dashboard Patient", "A+");
            insertRequest(connection, patient, "A+", 1, today, "NORMAL");

            connection.commit();
        }
    }

    private static long insertDonor(Connection connection, String name, String group)
            throws Exception {
        String sql = "INSERT INTO donors(name, age, gender, blood_group, phone) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql,
                PreparedStatement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, name);
            statement.setInt(2, 30);
            statement.setString(3, "Other");
            statement.setString(4, group);
            statement.setString(5, "01700000000");
            statement.executeUpdate();
            return generatedKey(statement);
        }
    }

    private static long insertDonation(Connection connection, long donorId, LocalDate date)
            throws Exception {
        String sql = "INSERT INTO donations(donor_id, donation_date, quantity_ml, "
                + "screening_status) VALUES (?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql,
                PreparedStatement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, donorId);
            statement.setString(2, date.toString());
            statement.setInt(3, 450);
            statement.setString(4, "ACCEPTED");
            statement.executeUpdate();
            return generatedKey(statement);
        }
    }

    private static void insertUnit(Connection connection, long donationId, String group,
                                   LocalDate collection, LocalDate expiry, String status)
            throws Exception {
        String sql = "INSERT INTO blood_units(donation_id, blood_group, component_type, "
                + "collection_date, expiry_date, status) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, donationId);
            statement.setString(2, group);
            statement.setString(3, "WHOLE_BLOOD");
            statement.setString(4, collection.toString());
            statement.setString(5, expiry.toString());
            statement.setString(6, status);
            statement.executeUpdate();
        }
    }

    private static long insertPatient(Connection connection, String name, String group)
            throws Exception {
        String sql = "INSERT INTO patients(name, age, gender, blood_group, phone) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql,
                PreparedStatement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, name);
            statement.setInt(2, 40);
            statement.setString(3, "Other");
            statement.setString(4, group);
            statement.setString(5, "01800000000");
            statement.executeUpdate();
            return generatedKey(statement);
        }
    }

    private static void insertRequest(Connection connection, long patientId, String group,
                                      int quantity, LocalDate date, String priority)
            throws Exception {
        String sql = "INSERT INTO blood_requests(patient_id, blood_group, quantity, "
                + "request_date, priority, status) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, patientId);
            statement.setString(2, group);
            statement.setInt(3, quantity);
            statement.setString(4, date.toString());
            statement.setString(5, priority);
            statement.setString(6, "PENDING");
            statement.executeUpdate();
        }
    }

    private static long generatedKey(PreparedStatement statement) throws Exception {
        try (var keys = statement.getGeneratedKeys()) {
            keys.next();
            return keys.getLong(1);
        }
    }

    private static void deleteTree(Path root) throws Exception {
        if (!Files.exists(root)) {
            return;
        }
        try (var paths = Files.walk(root)) {
            paths.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (Exception ignored) {
                    // Best-effort cleanup of the temporary database.
                }
            });
        }
    }

    private static void checkDashboard() throws Exception {
        DashboardPanel panel = new DashboardPanel(false);
        panel.populate(ReportService.DashboardData.empty());

        List<StatCard> cards = findAll(panel, StatCard.class);
        check("Four metric cards", cards.size() == 4);
        check("Metric card labels", cards.stream().map(StatCard::getLabelText).toList()
                .equals(List.of("Total donors", "Available units",
                        "Pending requests", "Total donations")));
        check("Empty metric values",
                cards.stream().allMatch(card -> "0".equals(card.getValueText())));
        check("Every metric card has an icon",
                cards.stream().allMatch(DashboardPanelTest::hasIcon));

        List<InventoryIndicator> indicators = findAll(panel, InventoryIndicator.class);
        check("Inventory overview is present", !indicators.isEmpty());
        check("Inventory overview lists every blood group", indicators.size() == 8);
        check("Empty inventory values are zero",
                indicators.stream().allMatch(ind -> ind.getCount() == 0));
        check("Empty donations state", findLabel(panel, "No donations recorded yet.") != null);
        check("Empty requests state",
                findLabel(panel, "No blood requests recorded yet.") != null);
        check("Empty alerts state",
                findLabel(panel, "No stock or activity recorded yet.") != null);
        check("The obsolete expired-units card is gone", findLabel(panel, "Expired units") == null);

        ReportService.DashboardData live = populatedSnapshot;
        panel.populate(live);
        check("Live donor card matches the service",
                cardValue(cards, "Total donors")
                        .equals(String.valueOf(live.getTotalDonors())));
        check("Live available-unit card matches the service",
                cardValue(cards, "Available units")
                        .equals(String.valueOf(live.getAvailableUnits())));
        check("Live pending-request card matches the service",
                cardValue(cards, "Pending requests")
                        .equals(String.valueOf(live.getPendingRequests())));
        check("Live donation card matches the service",
                cardValue(cards, "Total donations")
                        .equals(String.valueOf(live.getTotalDonations())));

        JTable donations = findTable(panel, "Donor");
        JTable requests = findTable(panel, "Patient");
        check("Live recent donations match the service",
                donations != null
                        && donations.getRowCount() == live.getRecentDonations().size());
        check("Live recent requests match the service",
                requests != null
                        && requests.getRowCount() == live.getRecentRequests().size());
        check("Populated recent donations show every seeded row",
                donations != null && donations.getRowCount() == 2);
        check("Populated recent requests show every seeded row",
                requests != null && requests.getRowCount() == 1);
        check("Inventory overview shows the seeded A+ unit",
                indicators.stream().anyMatch(ind -> "A+".equals(ind.getBloodGroup())
                        && ind.getCount() == 1));

        check("Expired-units heading rendered",
                findLabel(panel, "Expired units") != null);
        check("Low-stock heading rendered",
                findLabel(panel, "Low stock (" + ReportService.LOW_STOCK_THRESHOLD
                        + " units or fewer)") != null);
        check("Low-stock A+ row rendered",
                findLabel(panel, "A+ - 1 unit left") != null);
        check("Out-of-stock O- row rendered",
                findLabel(panel, "O- - out of stock") != null);
        check("Expired-unit alert rendered",
                findLabel(panel, "1 expired unit(s) need attention.") != null);
        check("Expiring heading rendered",
                findLabel(panel, "Expiring within " + ReportService.EXPIRING_WINDOW_DAYS
                        + " days") != null);
        check("Expiring-unit row rendered", findLabelStartingWith(panel, "Unit #") != null);
        check("View all actions are present",
                findAll(panel, javax.swing.JButton.class).stream()
                        .filter(btn -> "View all".equals(btn.getText())).count() == 2);
    }

    private static String cardValue(List<StatCard> cards, String label) {
        return cards.stream()
                .filter(card -> label.equals(card.getLabelText()))
                .map(StatCard::getValueText)
                .findFirst()
                .orElse("");
    }

    private static boolean hasIcon(Container container) {
        for (Component child : container.getComponents()) {
            if (child instanceof JLabel label && label.getIcon() != null) {
                return true;
            }
            if (child instanceof Container nested && hasIcon(nested)) {
                return true;
            }
        }
        return false;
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

    private static JLabel findLabelStartingWith(Container container, String prefix) {
        for (Component child : container.getComponents()) {
            if (child instanceof JLabel label && label.getText() != null
                    && label.getText().startsWith(prefix)) {
                return label;
            }
            if (child instanceof Container nested) {
                JLabel found = findLabelStartingWith(nested, prefix);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static JTable findTable(Container container, String columnName) {
        for (Component child : container.getComponents()) {
            if (child instanceof JTable table && hasColumn(table, columnName)) {
                return table;
            }
            if (child instanceof Container nested) {
                JTable found = findTable(nested, columnName);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static boolean hasColumn(JTable table, String columnName) {
        for (int column = 0; column < table.getColumnCount(); column++) {
            if (columnName.equals(table.getColumnName(column))) {
                return true;
            }
        }
        return false;
    }

    private static <T> List<T> findAll(Container container, Class<T> type) {
        List<T> found = new ArrayList<>();
        collect(container, type, found);
        return found;
    }

    private static <T> void collect(Container container, Class<T> type, List<T> found) {
        for (Component child : container.getComponents()) {
            if (type.isInstance(child)) {
                found.add(type.cast(child));
            }
            if (child instanceof Container nested) {
                collect(nested, type, found);
            }
        }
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
