package com.bloodbank.service;

import com.bloodbank.dao.BloodRequestDAO;
import com.bloodbank.dao.BloodUnitDAO;
import com.bloodbank.dao.DonationDAO;
import com.bloodbank.dao.DonorDAO;
import com.bloodbank.dao.PatientDAO;
import com.bloodbank.model.BloodIssue;
import com.bloodbank.model.BloodRequest;
import com.bloodbank.model.BloodReservation;
import com.bloodbank.model.BloodUnit;
import com.bloodbank.model.Donation;
import com.bloodbank.util.Validators;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Aggregates live figures for the dashboard and reports. Every value comes from
 * SQLite through the DAO layer; there are no hardcoded or cached counters.
 */
public final class ReportService {

    /** A group at or below this figure is shown in the dashboard low-stock alert. */
    public static final int LOW_STOCK_THRESHOLD = 2;

    /** Units expiring inside this window are shown on the dashboard. */
    public static final int EXPIRING_WINDOW_DAYS = 7;

    private ReportService() {
        // Service class - no instances.
    }

    public static DashboardData getDashboardData() throws SQLException {
        InventoryService.refreshStatuses();

        LocalDate today = LocalDate.now();
        Map<String, Integer> inventory = BloodUnitDAO.countAvailableByGroup(today);
        int availableUnits = inventory.values().stream().mapToInt(Integer::intValue).sum();
        Map<String, Integer> unitStatuses = BloodUnitDAO.countByStatus();
        Map<String, Integer> requestStatuses = BloodRequestDAO.countByStatus();

        Map<String, Integer> lowStock = new LinkedHashMap<>();
        inventory.forEach((group, count) -> {
            if (count <= LOW_STOCK_THRESHOLD) {
                lowStock.put(group, count);
            }
        });

        return new DashboardData(
                DonorDAO.count(),
                availableUnits,
                requestStatuses.get("PENDING"),
                requestStatuses.get("FULFILLED"),
                unitStatuses.get("EXPIRED"),
                DonationDAO.count(),
                inventory,
                lowStock,
                BloodUnitDAO.findExpiringSoon(EXPIRING_WINDOW_DAYS, today),
                DonationDAO.findRecent(5),
                BloodRequestDAO.findRecent(5));
    }

    public static ReportData getReportData() throws SQLException {
        return getReportData(null, null);
    }

    public static ReportData getReportData(LocalDate fromDate, LocalDate toDate) throws SQLException {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException("From date cannot be after To date.");
        }
        InventoryService.refreshStatuses();

        Map<String, Integer> inventory = BloodUnitDAO.countAvailableByGroup(LocalDate.now());
        int availableUnits = inventory.values().stream().mapToInt(Integer::intValue).sum();
        int reservedUnits = ReservationService.count();

        Map<String, Integer> unitStatuses = new LinkedHashMap<>(BloodUnitDAO.countByStatus());
        unitStatuses.put("AVAILABLE", availableUnits);
        unitStatuses.put("RESERVED", reservedUnits);

        boolean filtered = fromDate != null || toDate != null;
        List<Donation> donations = DonationDAO.findAll().stream()
                .filter(d -> inRange(d.getDonationDate(), fromDate, toDate))
                .toList();
        List<BloodRequest> requests = BloodRequestDAO.findAll().stream()
                .filter(r -> inRange(r.getRequestDate(), fromDate, toDate))
                .toList();
        List<BloodIssue> issues = IssueService.getIssuingHistory().stream()
                .filter(i -> inRange(i.getIssueDate(), fromDate, toDate))
                .toList();
        List<BloodReservation> reservations = ReservationService.getAll().stream()
                .filter(res -> inRange(parseDatePrefix(res.getReservedOn()), fromDate, toDate))
                .toList();

        Map<String, Integer> requestStatuses = filtered
                ? countRequestStatuses(requests)
                : BloodRequestDAO.countByStatus();

        int issuedCount = filtered ? issues.size() : unitStatuses.get("ISSUED");
        int reservedCount = filtered ? reservations.size() : reservedUnits;

        return new ReportData(
                DonorDAO.count(),
                PatientDAO.count(),
                donations.size(),
                countWithStatus(donations, "ACCEPTED"),
                issuedCount,
                unitStatuses.get("EXPIRED"),
                unitStatuses.get("QUARANTINED"),
                reservedCount,
                requestStatuses.getOrDefault("PENDING", 0),
                requestStatuses.getOrDefault("FULFILLED", 0),
                requestStatuses.getOrDefault("PARTIALLY_FULFILLED", 0),
                requestStatuses.getOrDefault("REJECTED", 0),
                inventory,
                unitStatuses,
                requestStatuses,
                donations,
                requests,
                issues,
                reservations);
    }

    private static boolean inRange(LocalDate date, LocalDate fromDate, LocalDate toDate) {
        if (date == null) {
            return fromDate == null && toDate == null;
        }
        if (fromDate != null && date.isBefore(fromDate)) {
            return false;
        }
        return toDate == null || !date.isAfter(toDate);
    }

    private static LocalDate parseDatePrefix(String value) {
        if (value == null || value.length() < 10) {
            return null;
        }
        try {
            return LocalDate.parse(value.substring(0, 10));
        } catch (Exception e) {
            return null;
        }
    }

    private static Map<String, Integer> countRequestStatuses(List<BloodRequest> requests) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String status : RequestService.STATUSES) {
            counts.put(status, 0);
        }
        for (BloodRequest request : requests) {
            counts.merge(request.getStatus(), 1, Integer::sum);
        }
        return counts;
    }

    private static int countWithStatus(List<Donation> donations, String status) {
        int total = 0;
        for (Donation donation : donations) {
            if (status.equals(donation.getScreeningStatus())) {
                total++;
            }
        }
        return total;
    }

    /** Figures shown on the dashboard cards and tables. */
    public static final class DashboardData {
        private final int totalDonors;
        private final int availableUnits;
        private final int pendingRequests;
        private final int fulfilledRequests;
        private final int expiredUnits;
        private final int totalDonations;
        private final Map<String, Integer> inventoryByGroup;
        private final Map<String, Integer> lowStockByGroup;
        private final List<BloodUnit> expiringSoon;
        private final List<Donation> recentDonations;
        private final List<BloodRequest> recentRequests;

        private DashboardData(int totalDonors, int availableUnits, int pendingRequests,
                              int fulfilledRequests, int expiredUnits, int totalDonations,
                              Map<String, Integer> inventoryByGroup,
                              Map<String, Integer> lowStockByGroup,
                              List<BloodUnit> expiringSoon,
                              List<Donation> recentDonations, List<BloodRequest> recentRequests) {
            this.totalDonors = totalDonors;
            this.availableUnits = availableUnits;
            this.pendingRequests = pendingRequests;
            this.fulfilledRequests = fulfilledRequests;
            this.expiredUnits = expiredUnits;
            this.totalDonations = totalDonations;
            this.inventoryByGroup = inventoryByGroup;
            this.lowStockByGroup = lowStockByGroup;
            this.expiringSoon = expiringSoon;
            this.recentDonations = recentDonations;
            this.recentRequests = recentRequests;
        }

        /** Empty snapshot used for first-run and empty-state rendering. */
        public static DashboardData empty() {
            Map<String, Integer> groups = new LinkedHashMap<>();
            for (String group : Validators.BLOOD_GROUPS) {
                groups.put(group, 0);
            }
            return new DashboardData(0, 0, 0, 0, 0, 0,
                    groups, new LinkedHashMap<>(groups), List.of(), List.of(), List.of());
        }

        public int getTotalDonors() { return totalDonors; }
        public int getAvailableUnits() { return availableUnits; }
        public int getPendingRequests() { return pendingRequests; }
        public int getFulfilledRequests() { return fulfilledRequests; }
        public int getExpiredUnits() { return expiredUnits; }
        public int getTotalDonations() { return totalDonations; }
        public Map<String, Integer> getInventoryByGroup() { return inventoryByGroup; }
        public Map<String, Integer> getLowStockByGroup() { return lowStockByGroup; }
        public List<BloodUnit> getExpiringSoon() { return expiringSoon; }
        public List<Donation> getRecentDonations() { return recentDonations; }
        public List<BloodRequest> getRecentRequests() { return recentRequests; }
    }

    /** Complete data set used by the reports screen. */
    public static final class ReportData {
        private final int totalDonors;
        private final int totalPatients;
        private final int totalDonations;
        private final int acceptedDonations;
        private final int issuedUnits;
        private final int expiredUnits;
        private final int quarantinedUnits;
        private final int reservedUnits;
        private final int pendingRequests;
        private final int fulfilledRequests;
        private final int partiallyFulfilledRequests;
        private final int rejectedRequests;
        private final Map<String, Integer> inventoryByGroup;
        private final Map<String, Integer> unitStatuses;
        private final Map<String, Integer> requestStatuses;
        private final List<Donation> donationHistory;
        private final List<BloodRequest> requestHistory;
        private final List<BloodIssue> issuingHistory;
        private final List<BloodReservation> reservations;

        private ReportData(int totalDonors, int totalPatients, int totalDonations,
                           int acceptedDonations, int issuedUnits, int expiredUnits,
                           int quarantinedUnits, int reservedUnits, int pendingRequests,
                           int fulfilledRequests, int partiallyFulfilledRequests,
                           int rejectedRequests,
                           Map<String, Integer> inventoryByGroup,
                           Map<String, Integer> unitStatuses,
                           Map<String, Integer> requestStatuses,
                           List<Donation> donationHistory, List<BloodRequest> requestHistory,
                           List<BloodIssue> issuingHistory,
                           List<BloodReservation> reservations) {
            this.totalDonors = totalDonors;
            this.totalPatients = totalPatients;
            this.totalDonations = totalDonations;
            this.acceptedDonations = acceptedDonations;
            this.issuedUnits = issuedUnits;
            this.expiredUnits = expiredUnits;
            this.quarantinedUnits = quarantinedUnits;
            this.reservedUnits = reservedUnits;
            this.pendingRequests = pendingRequests;
            this.fulfilledRequests = fulfilledRequests;
            this.partiallyFulfilledRequests = partiallyFulfilledRequests;
            this.rejectedRequests = rejectedRequests;
            this.inventoryByGroup = inventoryByGroup;
            this.unitStatuses = unitStatuses;
            this.requestStatuses = requestStatuses;
            this.donationHistory = donationHistory;
            this.requestHistory = requestHistory;
            this.issuingHistory = issuingHistory;
            this.reservations = reservations;
        }

        public int getTotalDonors() { return totalDonors; }
        public int getTotalPatients() { return totalPatients; }
        public int getTotalDonations() { return totalDonations; }
        public int getAcceptedDonations() { return acceptedDonations; }
        public int getIssuedUnits() { return issuedUnits; }
        public int getExpiredUnits() { return expiredUnits; }
        public int getQuarantinedUnits() { return quarantinedUnits; }
        public int getReservedUnits() { return reservedUnits; }
        public int getPendingRequests() { return pendingRequests; }
        public int getFulfilledRequests() { return fulfilledRequests; }
        public int getPartiallyFulfilledRequests() { return partiallyFulfilledRequests; }
        public int getRejectedRequests() { return rejectedRequests; }
        public Map<String, Integer> getInventoryByGroup() { return inventoryByGroup; }
        public Map<String, Integer> getUnitStatuses() { return unitStatuses; }
        public Map<String, Integer> getRequestStatuses() { return requestStatuses; }
        public List<Donation> getDonationHistory() { return donationHistory; }
        public List<BloodRequest> getRequestHistory() { return requestHistory; }
        public List<BloodIssue> getIssuingHistory() { return issuingHistory; }
        public List<BloodReservation> getReservations() { return reservations; }
    }
}
