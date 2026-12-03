package com.bloodbank.ui.panels;

import com.bloodbank.model.Donation;
import com.bloodbank.service.DonationService;
import com.bloodbank.ui.UIComponents;
import com.bloodbank.ui.components.ModernButton;
import com.bloodbank.ui.components.ModernComboBox;
import com.bloodbank.ui.components.ModernTable;
import com.bloodbank.ui.components.SearchField;
import com.bloodbank.ui.dialogs.DonationDialog;
import com.bloodbank.ui.dialogs.DonationProcessDialog;
import com.bloodbank.ui.theme.Icons;
import com.bloodbank.ui.theme.Theme;

import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;

/** Real donation history with screening actions. */
public class DonationPanel extends JPanel {

    private static final String[] COLUMNS = {
            "ID", "Donor", "Group", "Date", "Qty (ml)", "Screening", "Notes"
    };

    private final SearchField searchField = new SearchField();
    private final ModernComboBox<String> screeningFilter = new ModernComboBox<>();
    private final JButton searchButton =
            new ModernButton("Search", ModernButton.Variant.SECONDARY);
    private final JButton clearButton =
            new ModernButton("Clear", ModernButton.Variant.GHOST);
    private final JButton refreshButton =
            new ModernButton("Refresh", ModernButton.Variant.GHOST);
    private final JButton addButton = UIComponents.createPrimaryButton("Record donation");
    private final JButton processButton =
            new ModernButton("Process screening", ModernButton.Variant.SECONDARY);

    private final JTable table = UIComponents.createTable(COLUMNS);
    private final DefaultTableModel tableModel = (DefaultTableModel) table.getModel();
    private final javax.swing.JScrollPane tableScroll = UIComponents.createScrollPane(table);

    private List<Donation> displayedDonations = new ArrayList<>();
    private boolean busy;

    public DonationPanel() {
        setLayout(new BorderLayout());
        setBackground(UIComponents.LIGHT_GREY);

        screeningFilter.addItem("ALL");
        DonationService.SCREENING_STATUSES.forEach(screeningFilter::addItem);
        addButton.setIcon(Icons.get(Icons.ADD, 16, Color.WHITE));

        JPanel top = new JPanel(new BorderLayout());
        top.add(UIComponents.createPageHeader(
                "Donations", "Record donations and screening results"), BorderLayout.NORTH);
        top.add(createToolbar(), BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        add(createActions(), BorderLayout.SOUTH);

        table.getColumnModel().getColumn(0).setPreferredWidth(50);
        table.getColumnModel().getColumn(1).setPreferredWidth(150);
        table.getColumnModel().getColumn(2).setPreferredWidth(70);
        table.getColumnModel().getColumn(3).setPreferredWidth(100);
        table.getColumnModel().getColumn(4).setPreferredWidth(80);
        table.getColumnModel().getColumn(5).setPreferredWidth(115);
        table.getColumnModel().getColumn(6).setPreferredWidth(220);
        if (table instanceof ModernTable modernTable) {
            modernTable.setStatusColumn(5);
        }
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                updateActionButtons();
            }
        });
        JPanel body = UIComponents.createPageBody();
        body.add(UIComponents.createSection(
                "Donation records", tableScroll), BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);

        searchButton.addActionListener(event -> loadDonations());
        searchField.addActionListener(event -> loadDonations());
        clearButton.addActionListener(event -> {
            searchField.setText("");
            screeningFilter.setSelectedItem("ALL");
            loadDonations();
        });
        refreshButton.addActionListener(event -> loadDonations());
        screeningFilter.addActionListener(event -> loadDonations());
        addButton.addActionListener(event -> openAddDialog());
        processButton.addActionListener(event -> openProcessDialog());

        updateActionButtons();
        loadDonations();
    }

    private JPanel createToolbar() {
        JPanel toolbar = UIComponents.createToolbar(new GridBagLayout());

        searchField.setPlaceholder("Search donations…");
        searchField.setMinimumSize(new Dimension(100, Theme.CONTROL_HEIGHT));
        screeningFilter.setPreferredSize(new Dimension(140, Theme.CONTROL_HEIGHT));

        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridy = 0;
        constraints.insets = new Insets(0, 0, 0, 6);
        constraints.anchor = GridBagConstraints.WEST;
        constraints.fill = GridBagConstraints.NONE;

        int column = 0;

        // Only the search field grows, so the filter row never wraps.
        constraints.gridx = column++;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        toolbar.add(searchField, constraints);

        constraints.weightx = 0;
        constraints.fill = GridBagConstraints.NONE;

        constraints.gridx = column++;
        toolbar.add(UIComponents.createSubtitle("Screening:"), constraints);

        constraints.gridx = column++;
        toolbar.add(screeningFilter, constraints);

        constraints.gridx = column++;
        toolbar.add(searchButton, constraints);

        constraints.gridx = column++;
        toolbar.add(clearButton, constraints);

        constraints.gridx = column++;
        constraints.weightx = 0.15;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        toolbar.add(Box.createHorizontalGlue(), constraints);

        constraints.weightx = 0;
        constraints.fill = GridBagConstraints.NONE;

        constraints.gridx = column++;
        toolbar.add(refreshButton, constraints);

        constraints.gridx = column;
        constraints.insets = new Insets(0, 0, 0, 0);
        toolbar.add(addButton, constraints);

        return toolbar;
    }

    private JPanel createActions() {
        JPanel actions = UIComponents.createActionRow(new FlowLayout(FlowLayout.LEFT));
        processButton.setToolTipText("Accept or reject a PENDING donation");
        actions.add(processButton);
        actions.add(Box.createHorizontalStrut(8));
        actions.add(UIComponents.createSubtitle(
                "ACCEPTED donations automatically create an available blood unit."));
        return actions;
    }

    private void loadDonations() {
        busy = true;
        updateActionButtons();
        setControlsEnabled(false);

        String keyword = searchField.getText();
        String screeningStatus = (String) screeningFilter.getSelectedItem();

        new SwingWorker<List<Donation>, Void>() {
            @Override
            protected List<Donation> doInBackground() throws Exception {
                return DonationService.search(keyword, screeningStatus);
            }

            @Override
            protected void done() {
                busy = false;
                try {
                    populate(get());
                } catch (ExecutionException e) {
                    JOptionPane.showMessageDialog(DonationPanel.this,
                            e.getCause().getMessage(), "Could not load donations",
                            JOptionPane.ERROR_MESSAGE);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    setControlsEnabled(true);
                    updateActionButtons();
                }
            }
        }.execute();
    }

    private void setControlsEnabled(boolean enabled) {
        searchField.setEnabled(enabled);
        screeningFilter.setEnabled(enabled);
        searchButton.setEnabled(enabled);
        clearButton.setEnabled(enabled);
        refreshButton.setEnabled(enabled);
        addButton.setEnabled(enabled);
    }

    private void populate(List<Donation> donations) {
        displayedDonations = donations;
        tableModel.setRowCount(0);
        for (Donation donation : donations) {
            tableModel.addRow(new Object[]{
                    donation.getDonationId(),
                    donation.getDonorName(),
                    donation.getBloodGroup(),
                    donation.getDonationDate(),
                    donation.getQuantityMl(),
                    donation.getScreeningStatus(),
                    donation.getNotes() == null ? "" : donation.getNotes()
            });
        }
        UIComponents.showTableEmptyState(tableScroll, table, donations.isEmpty(),
                "No donations found.");
    }

    private Donation selectedDonation() {
        int row = table.getSelectedRow();
        return row < 0 || row >= displayedDonations.size() ? null : displayedDonations.get(row);
    }

    private void updateActionButtons() {
        Donation donation = selectedDonation();
        boolean pending = donation != null && "PENDING".equals(donation.getScreeningStatus());
        processButton.setEnabled(!busy && pending);
    }

    private Frame ownerFrame() {
        return (Frame) SwingUtilities.getWindowAncestor(this);
    }

    private void openAddDialog() {
        DonationDialog dialog = new DonationDialog(ownerFrame());
        if (dialog.isSaved()) {
            loadDonations();
        }
    }

    private void openProcessDialog() {
        Donation donation = selectedDonation();
        if (donation == null || !"PENDING".equals(donation.getScreeningStatus())) {
            return;
        }
        DonationProcessDialog dialog = new DonationProcessDialog(ownerFrame(), donation);
        if (dialog.isChanged()) {
            loadDonations();
        }
    }
}
