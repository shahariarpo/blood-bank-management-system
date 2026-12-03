package com.bloodbank.ui.dialogs;

import com.bloodbank.model.BloodComponent;
import com.bloodbank.model.Donation;
import com.bloodbank.model.Donor;
import com.bloodbank.service.DonationService;
import com.bloodbank.service.DonorService;
import com.bloodbank.ui.UIComponents;
import com.bloodbank.ui.components.ModernButton;
import com.bloodbank.ui.components.ModernComboBox;
import com.bloodbank.ui.components.ModernTextField;
import com.bloodbank.ui.components.RoundedPanel;
import com.bloodbank.ui.components.SearchField;
import com.bloodbank.ui.theme.Theme;
import com.bloodbank.util.Validators;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

/** Form for recording a donation and optionally screening it as accepted. */
public class DonationDialog extends JDialog {

    private static final String[] DONOR_COLUMNS = {"ID", "Name", "Group", "Phone"};

    private final SearchField donorSearchField = new SearchField();
    private final ModernComboBox<String> bloodGroupFilter = new ModernComboBox<>();
    private final JTable donorTable = UIComponents.createTable(DONOR_COLUMNS);
    private final DefaultTableModel donorTableModel = (DefaultTableModel) donorTable.getModel();
    private final JLabel donorStatusLabel = UIComponents.createSubtitle("Loading donors…");

    private final ModernTextField dateField = new ModernTextField(12);
    private final ModernTextField quantityField = new ModernTextField(12);
    private final ModernComboBox<String> statusCombo =
            new ModernComboBox<>(new String[]{"PENDING", "ACCEPTED", "REJECTED"});
    private final ModernComboBox<BloodComponent> componentCombo =
            new ModernComboBox<>(BloodComponent.values());
    private final ModernTextField notesField = new ModernTextField(22);
    private final JButton saveButton = UIComponents.createPrimaryButton("Save donation");

    private List<Donor> allDonors = new ArrayList<>();
    private List<Donor> displayedDonors = new ArrayList<>();
    private boolean saved;

    public DonationDialog(Frame owner) {
        super(owner, "Record donation", true);
        dateField.setText(LocalDate.now().toString());
        quantityField.setText("350");
        buildUi();
        pack();
        setMinimumSize(new Dimension(600, 560));
        setLocationRelativeTo(owner);
        loadDonors();
        setVisible(true);
    }

    private void buildUi() {
        getContentPane().setBackground(Theme.BACKGROUND);
        setLayout(new BorderLayout());

        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setBackground(Theme.BACKGROUND);
        content.setBorder(BorderFactory.createEmptyBorder(16, 20, 8, 20));
        content.add(buildDonorSelector(), BorderLayout.CENTER);
        content.add(buildDetailsForm(), BorderLayout.SOUTH);
        add(content, BorderLayout.CENTER);

        componentCombo.setEnabled(false);
        statusCombo.addActionListener(event ->
                componentCombo.setEnabled("ACCEPTED".equals(statusCombo.getSelectedItem())));

        JButton cancelButton = new ModernButton("Cancel", ModernButton.Variant.GHOST);
        cancelButton.addActionListener(event -> dispose());
        saveButton.addActionListener(event -> save());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setBackground(Theme.BACKGROUND);
        buttons.setBorder(BorderFactory.createEmptyBorder(8, 20, 18, 20));
        buttons.add(cancelButton);
        buttons.add(saveButton);
        add(buttons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(saveButton);
    }

    private JPanel buildDonorSelector() {
        RoundedPanel section = new RoundedPanel(Theme.RADIUS, Theme.CARD, true);
        section.setLayout(new BorderLayout(0, 8));
        section.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        bloodGroupFilter.addItem("ALL");
        Validators.BLOOD_GROUPS.forEach(bloodGroupFilter::addItem);
        bloodGroupFilter.setPreferredSize(new Dimension(110, Theme.CONTROL_HEIGHT));

        donorSearchField.setPlaceholder("Search donor ID or name…");
        donorSearchField.setMinimumSize(new Dimension(140, Theme.CONTROL_HEIGHT));

        JPanel filterRow = new JPanel(new GridBagLayout());
        filterRow.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = 0;
        c.insets = new Insets(0, 0, 0, 8);
        c.anchor = GridBagConstraints.WEST;

        c.gridx = 0;
        filterRow.add(new JLabel("Donor:"), c);

        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        filterRow.add(donorSearchField, c);

        c.gridx = 2;
        c.weightx = 0;
        c.fill = GridBagConstraints.NONE;
        filterRow.add(UIComponents.createSubtitle("Group:"), c);

        c.gridx = 3;
        c.insets = new Insets(0, 0, 0, 0);
        filterRow.add(bloodGroupFilter, c);

        donorTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        donorTable.getColumnModel().getColumn(0).setPreferredWidth(55);
        donorTable.getColumnModel().getColumn(1).setPreferredWidth(200);
        donorTable.getColumnModel().getColumn(2).setPreferredWidth(70);
        donorTable.getColumnModel().getColumn(3).setPreferredWidth(120);

        JScrollPane scrollPane = UIComponents.createScrollPane(donorTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        scrollPane.setPreferredSize(new Dimension(480, 150));

        donorSearchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                applyDonorFilter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applyDonorFilter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applyDonorFilter();
            }
        });
        donorSearchField.addActionListener(event -> {
            if (!displayedDonors.isEmpty() && donorTable.getSelectedRow() < 0) {
                donorTable.setRowSelectionInterval(0, 0);
            }
        });
        bloodGroupFilter.addActionListener(event -> applyDonorFilter());
        donorTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                updateDonorStatusLabel();
            }
        });

        section.add(filterRow, BorderLayout.NORTH);
        section.add(scrollPane, BorderLayout.CENTER);
        section.add(donorStatusLabel, BorderLayout.SOUTH);
        return section;
    }

    private JPanel buildDetailsForm() {
        RoundedPanel form = new RoundedPanel(Theme.RADIUS, Theme.CARD, true);
        form.setLayout(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 6, 6, 6);
        c.anchor = GridBagConstraints.LINE_END;

        addField(form, c, 0, "Date (yyyy-MM-dd):", dateField);
        addField(form, c, 1, "Quantity (ml):", quantityField);
        addField(form, c, 2, "Screening:", statusCombo);
        addField(form, c, 3, "Component:", componentCombo);
        addField(form, c, 4, "Notes:", notesField);
        return form;
    }

    private void addField(JPanel panel, GridBagConstraints c, int row,
                          String label, Component field) {
        c.gridx = 0;
        c.gridy = row;
        c.weightx = 0;
        c.fill = GridBagConstraints.NONE;
        JLabel title = new JLabel(label);
        title.setFont(Theme.font(Font.BOLD, 12));
        title.setForeground(Theme.TEXT_MUTED);
        panel.add(title, c);
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.LINE_START;
        panel.add(field, c);
        c.anchor = GridBagConstraints.LINE_END;
    }

    private void loadDonors() {
        new SwingWorker<List<Donor>, Void>() {
            @Override
            protected List<Donor> doInBackground() throws Exception {
                return DonorService.getAll();
            }

            @Override
            protected void done() {
                try {
                    allDonors = get();
                    applyDonorFilter();
                    if (allDonors.isEmpty()) {
                        JOptionPane.showMessageDialog(DonationDialog.this,
                                "Register a donor before recording a donation.",
                                "No donors", JOptionPane.WARNING_MESSAGE);
                    }
                } catch (ExecutionException e) {
                    donorStatusLabel.setText("Could not load donors.");
                    JOptionPane.showMessageDialog(DonationDialog.this,
                            e.getCause().getMessage(), "Could not load donors",
                            JOptionPane.ERROR_MESSAGE);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void applyDonorFilter() {
        Donor previouslySelected = selectedDonor();
        Integer previousId = previouslySelected == null ? null : previouslySelected.getDonorId();

        String rawQuery = donorSearchField.getText();
        String query = rawQuery == null ? "" : rawQuery.trim().toLowerCase(Locale.ROOT);
        String idQuery = query.startsWith("#") ? query.substring(1) : query;
        String selectedGroup = (String) bloodGroupFilter.getSelectedItem();

        List<Donor> filtered = new ArrayList<>();
        for (Donor donor : allDonors) {
            if (selectedGroup != null && !"ALL".equals(selectedGroup)
                    && !selectedGroup.equalsIgnoreCase(donor.getBloodGroup())) {
                continue;
            }
            if (!query.isEmpty()) {
                boolean idMatches = !idQuery.isEmpty()
                        && String.valueOf(donor.getDonorId()).contains(idQuery);
                boolean nameMatches = donor.getName() != null
                        && donor.getName().toLowerCase(Locale.ROOT).contains(query);
                if (!idMatches && !nameMatches) {
                    continue;
                }
            }
            filtered.add(donor);
        }

        displayedDonors = filtered;
        donorTableModel.setRowCount(0);
        int restoreRow = -1;
        for (int i = 0; i < filtered.size(); i++) {
            Donor donor = filtered.get(i);
            donorTableModel.addRow(new Object[]{
                    donor.getDonorId(),
                    donor.getName(),
                    donor.getBloodGroup(),
                    donor.getPhone()
            });
            if (previousId != null && donor.getDonorId() == previousId) {
                restoreRow = i;
            }
        }

        if (restoreRow >= 0) {
            donorTable.setRowSelectionInterval(restoreRow, restoreRow);
        } else if (filtered.size() == 1) {
            donorTable.setRowSelectionInterval(0, 0);
        } else {
            donorTable.clearSelection();
        }
        updateDonorStatusLabel();
    }

    private void updateDonorStatusLabel() {
        Donor selected = selectedDonor();
        if (selected != null) {
            donorStatusLabel.setText("Selected: #" + selected.getDonorId()
                    + " — " + selected.getName() + " (" + selected.getBloodGroup() + ")");
        } else if (displayedDonors.isEmpty()) {
            donorStatusLabel.setText(allDonors.isEmpty()
                    ? "No donors registered."
                    : "No donors match the current filter.");
        } else {
            donorStatusLabel.setText("Select a donor from the list ("
                    + displayedDonors.size() + " matching).");
        }
    }

    private Donor selectedDonor() {
        int row = donorTable.getSelectedRow();
        return row < 0 || row >= displayedDonors.size() ? null : displayedDonors.get(row);
    }

    private Donation collectDonation() {
        Donor donor = selectedDonor();
        if (donor == null) {
            JOptionPane.showMessageDialog(this, "Select a donor.",
                    "Validation error", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        int donorId = donor.getDonorId();

        LocalDate date;
        try {
            date = LocalDate.parse(dateField.getText().trim());
        } catch (DateTimeParseException e) {
            JOptionPane.showMessageDialog(this, "Date must be in yyyy-MM-dd format.",
                    "Validation error", JOptionPane.WARNING_MESSAGE);
            return null;
        }

        int quantity;
        try {
            quantity = Integer.parseInt(quantityField.getText().trim());
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Quantity must be a whole number.",
                    "Validation error", JOptionPane.WARNING_MESSAGE);
            return null;
        }

        return new Donation(donorId, date, quantity,
                (String) statusCombo.getSelectedItem(), notesField.getText());
    }

    private void save() {
        Donation donation = collectDonation();
        if (donation == null) {
            return;
        }
        BloodComponent component = "ACCEPTED".equals(donation.getScreeningStatus())
                ? (BloodComponent) componentCombo.getSelectedItem() : null;

        saveButton.setEnabled(false);
        saveButton.setText("Saving...");
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                DonationService.add(donation, component);
                return null;
            }

            @Override
            protected void done() {
                saveButton.setEnabled(true);
                saveButton.setText("Save donation");
                try {
                    get();
                    saved = true;
                    dispose();
                } catch (ExecutionException e) {
                    JOptionPane.showMessageDialog(DonationDialog.this,
                            e.getCause().getMessage(), "Could not save donation",
                            JOptionPane.ERROR_MESSAGE);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    public boolean isSaved() {
        return saved;
    }
}
