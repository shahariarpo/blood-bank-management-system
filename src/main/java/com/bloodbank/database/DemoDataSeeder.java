package com.bloodbank.database;

import com.bloodbank.model.BloodComponent;
import com.bloodbank.model.BloodRequest;
import com.bloodbank.model.Donation;
import com.bloodbank.model.Patient;
import com.bloodbank.model.Donor;
import com.bloodbank.service.DonationService;
import com.bloodbank.service.DonorService;
import com.bloodbank.service.InventoryService;
import com.bloodbank.service.IssueService;
import com.bloodbank.service.PatientService;
import com.bloodbank.service.RequestService;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Random;

/**
 * Generates a realistic demo dataset for presentations and manual testing.
 *
 * <p>Runs as {@code --seed-demo}. It refuses to touch a database that already
 * contains donors or patients, so it can never duplicate or overwrite real
 * data. All writes go through the normal services, which keeps units,
 * reservations, issues and request statuses consistent.</p>
 *
 * <p>Only Rh-positive donors are seeded. That keeps the Rh-negative groups at
 * zero stock, which is a realistic shortage and also keeps the console smoke
 * tests (which need one empty compatibility set) runnable.</p>
 */
public final class DemoDataSeeder {

    private static final int DONOR_COUNT = 90;
    private static final int PATIENT_COUNT = 45;
    private static final int REQUEST_COUNT = 55;

    private static final String[] FIRST_NAMES = {
            "Ayesha", "Tanvir", "Nusrat", "Rakib", "Sadia", "Farhan", "Mehjabin",
            "Imran", "Tasnim", "Shakib", "Rima", "Jahid", "Samiya", "Arif", "Lamia",
            "Mahmud", "Faria", "Rasel", "Sumaiya", "Nayeem", "Anika", "Sohel",
            "Jannat", "Rafiq", "Mim", "Hasan", "Tania", "Sohan", "Nabila", "Ashik"
    };

    private static final String[] LAST_NAMES = {
            "Rahman", "Ahmed", "Jahan", "Hasan", "Islam", "Kabir", "Chowdhury",
            "Hossain", "Akter", "Khan", "Sarker", "Mia", "Das", "Roy", "Alam"
    };

    private static final String[] CITIES = {
            "Dhaka", "Chattogram", "Sylhet", "Khulna", "Rajshahi", "Barishal", "Rangpur"
    };

    private static final String[] HOSPITALS = {
            "Dhaka Medical College Hospital", "Square Hospital", "Evercare Hospital",
            "Chattogram Medical College", "Sylhet MAG Osmani Medical", "Khulna Medical College"
    };

    private static final String[] POSITIVE_GROUPS = {"A+", "B+", "AB+", "O+"};
    private static final String[] ALL_GROUPS =
            {"A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"};

    private DemoDataSeeder() {
        // Utility class - no instances.
    }

    public static void run() throws SQLException {
        if (!DonorService.getAll().isEmpty() || !PatientService.getAll().isEmpty()) {
            System.out.println("Demo seeding skipped: the database already contains "
                    + "donors or patients. Use an empty database to seed again.");
            return;
        }

        Random random = new Random(20261203L);
        LocalDate today = LocalDate.now();

        System.out.println("Seeding demo data...");
        seedDonorsAndDonations(random, today);
        InventoryService.refreshStatuses();
        seedPatients(random);
        seedRequests(random, today);
        InventoryService.refreshStatuses();

        printSummary();
    }

    private static void seedDonorsAndDonations(Random random, LocalDate today)
            throws SQLException {
        for (int i = 0; i < DONOR_COUNT; i++) {
            String name = FIRST_NAMES[random.nextInt(FIRST_NAMES.length)] + " "
                    + LAST_NAMES[random.nextInt(LAST_NAMES.length)];
            String gender = random.nextBoolean() ? "Male" : "Female";
            Donor donor = DonorService.add(new Donor(
                    name,
                    18 + random.nextInt(43),
                    gender,
                    positiveGroup(random),
                    donorPhone(i),
                    CITIES[random.nextInt(CITIES.length)]));

            LocalDate donationDate = today.minusDays(random.nextInt(30));
            BloodComponent component = pickComponent(random);
            int roll = random.nextInt(100);
            String screening = roll < 82 ? "ACCEPTED" : roll < 94 ? "PENDING" : "REJECTED";
            Donation donation = new Donation(donor.getDonorId(), donationDate,
                    350 + random.nextInt(3) * 50, screening,
                    "Demo donation " + (i + 1));
            DonationService.add(donation, "ACCEPTED".equals(screening) ? component : null);
        }
    }

    private static void seedPatients(Random random) throws SQLException {
        for (int i = 0; i < PATIENT_COUNT; i++) {
            String name = FIRST_NAMES[random.nextInt(FIRST_NAMES.length)] + " "
                    + LAST_NAMES[random.nextInt(LAST_NAMES.length)];
            PatientService.add(new Patient(
                    name,
                    15 + random.nextInt(66),
                    random.nextBoolean() ? "Male" : "Female",
                    patientGroup(random),
                    patientPhone(i),
                    HOSPITALS[random.nextInt(HOSPITALS.length)]));
        }
    }

    private static void seedRequests(Random random, LocalDate today) throws SQLException {
        List<Patient> patients = PatientService.getAll();
        for (int i = 0; i < REQUEST_COUNT; i++) {
            Patient patient = patients.get(i % patients.size());
            BloodRequest request = RequestService.add(new BloodRequest(
                    patient.getPatientId(),
                    patient.getBloodGroup(),
                    1 + random.nextInt(3),
                    today.minusDays(random.nextInt(31)),
                    priority(random)));

            transition(request, random);
        }
    }

    /** Moves a seeded request through a realistic mix of statuses. */
    private static void transition(BloodRequest request, Random random) throws SQLException {
        int id = request.getRequestId();
        int roll = random.nextInt(100);

        // Rh-negative requests stay pending/rejected because no negative stock is seeded.
        boolean negative = request.getBloodGroup().endsWith("-");
        if (negative) {
            if (roll < 12) {
                RequestService.reject(id);
            } else if (roll < 20) {
                RequestService.cancel(id);
            }
            return;
        }

        if (roll < 12) {
            RequestService.reject(id);
        } else if (roll < 20) {
            RequestService.cancel(id);
        } else if (roll < 60) {
            try {
                RequestService.approve(id);
                if (random.nextInt(100) < 65) {
                    try {
                        IssueService.issue(id, request.getQuantity(), true);
                    } catch (IllegalStateException e) {
                        // Leave the approved request holding whatever was reserved.
                    }
                }
            } catch (IllegalStateException e) {
                // Request was already settled; leave it as recorded.
            }
        }
    }

    private static String positiveGroup(Random random) {
        int roll = random.nextInt(100);
        if (roll < 38) {
            return "O+";
        }
        if (roll < 70) {
            return "A+";
        }
        if (roll < 90) {
            return "B+";
        }
        return "AB+";
    }

    private static String patientGroup(Random random) {
        int roll = random.nextInt(100);
        if (roll < 35) {
            return "O+";
        }
        if (roll < 62) {
            return "A+";
        }
        if (roll < 82) {
            return "B+";
        }
        if (roll < 92) {
            return "AB+";
        }
        return ALL_GROUPS[1 + random.nextInt(ALL_GROUPS.length - 1)];
    }

    private static String priority(Random random) {
        int roll = random.nextInt(100);
        if (roll < 70) {
            return "NORMAL";
        }
        if (roll < 92) {
            return "URGENT";
        }
        return "CRITICAL";
    }

    private static BloodComponent pickComponent(Random random) {
        int roll = random.nextInt(100);
        if (roll < 50) {
            return BloodComponent.WHOLE_BLOOD;
        }
        if (roll < 80) {
            return BloodComponent.RED_CELLS;
        }
        if (roll < 95) {
            return BloodComponent.PLASMA;
        }
        return BloodComponent.PLATELETS;
    }

    private static String donorPhone(int index) {
        return String.format("0171%07d", 1000000 + index);
    }

    private static String patientPhone(int index) {
        return String.format("0181%07d", 1000000 + index);
    }

    private static void printSummary() throws SQLException {
        System.out.println("Demo data seeded:");
        printCount("donors");
        printCount("donations");
        printCount("blood_units");
        printCount("patients");
        printCount("blood_requests");
        printCount("blood_issues");
        printCount("blood_reservations");
        System.out.println("  available by group: "
                + InventoryService.getAvailableCountsByGroup());
        System.out.println("  requests by status: " + RequestService.getStatusCounts());
        System.out.println("Open the application to view the populated dashboard.");
    }

    private static void printCount(String table) throws SQLException {
        String sql = "SELECT COUNT(*) FROM " + table;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            resultSet.next();
            System.out.printf("  %-20s %d%n", table, resultSet.getInt(1));
        }
    }
}
