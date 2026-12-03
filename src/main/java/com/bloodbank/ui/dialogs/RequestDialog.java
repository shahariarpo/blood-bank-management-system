package com.bloodbank.ui.dialogs;

import com.bloodbank.model.BloodRequest;
import com.bloodbank.model.Patient;
import com.bloodbank.service.PatientService;
import com.bloodbank.service.RequestService;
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

/** Form for creating a blood request. */
public class RequestDialog extends JDialog {

    private static final String[] PATIENT_COLUMNS = {"ID", "Name", "Group", "Phone"};

    private final SearchField patientSearchField = new SearchField();
    private final ModernComboBox<String> bloodGroupFilter = new ModernComboBox<>();
    private final JTable patientTable = UIComponents.createTable(PATIENT_COLUMNS);
    private final DefaultTableModel patientTableModel = (DefaultTableModel) patientTable.getModel();
    private final JLabel patientStatusLabel = UIComponents.createSubtitle("Loading patients…");

    private final ModernComboBox<String> bloodGroupCombo =
            new ModernComboBox<>(Validators.BLOOD_GROUPS.toArray(new String[0]));
    private final ModernTextField quantityField = new ModernTextField(12);
    private final ModernTextField dateField = new ModernTextField(14);
    private final ModernComboBox<String> priorityCombo =
            new ModernComboBox<>(RequestService.PRIORITIES.toArray(new String[0]));
    private final JButton saveButton = UIComponents.createPrimaryButton("Save request");

    private List<Patient> allPatients = new ArrayList<>();
    private List<Patient> displayedPatients = new ArrayList<>();
    private boolean saved;

    public RequestDialog(Frame owner) {
        super(owner, "New blood request", true);
        quantityField.setText("1");
        dateField.setText(LocalDate.now().toString());
        buildUi();
        pack();
        setMinimumSize(new Dimension(600, 560));
        setLocationRelativeTo(owner);
        loadPatients();
        setVisible(true);
    }

    private void buildUi() {
        getContentPane().setBackground(Theme.BACKGROUND);
        setLayout(new BorderLayout());

        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setBackground(Theme.BACKGROUND);
        content.setBorder(BorderFactory.createEmptyBorder(16, 20, 8, 20));
        content.add(buildPatientSelector(), BorderLayout.CENTER);
        content.add(buildDetailsForm(), BorderLayout.SOUTH);
        add(content, BorderLayout.CENTER);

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

    private JPanel buildPatientSelector() {
        RoundedPanel section = new RoundedPanel(Theme.RADIUS, Theme.CARD, true);
        section.setLayout(new BorderLayout(0, 8));
        section.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        bloodGroupFilter.addItem("ALL");
        Validators.BLOOD_GROUPS.forEach(bloodGroupFilter::addItem);
        bloodGroupFilter.setPreferredSize(new Dimension(110, Theme.CONTROL_HEIGHT));

        patientSearchField.setPlaceholder("Search patient ID or name…");
        patientSearchField.setMinimumSize(new Dimension(140, Theme.CONTROL_HEIGHT));

        JPanel filterRow = new JPanel(new GridBagLayout());
        filterRow.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = 0;
        c.insets = new Insets(0, 0, 0, 8);
        c.anchor = GridBagConstraints.WEST;

        c.gridx = 0;
        filterRow.add(new JLabel("Patient:"), c);

        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        filterRow.add(patientSearchField, c);

        c.gridx = 2;
        c.weightx = 0;
        c.fill = GridBagConstraints.NONE;
        filterRow.add(UIComponents.createSubtitle("Group:"), c);

        c.gridx = 3;
        c.insets = new Insets(0, 0, 0, 0);
        filterRow.add(bloodGroupFilter, c);

        patientTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        patientTable.getColumnModel().getColumn(0).setPreferredWidth(55);
        patientTable.getColumnModel().getColumn(1).setPreferredWidth(200);
        patientTable.getColumnModel().getColumn(2).setPreferredWidth(70);
        patientTable.getColumnModel().getColumn(3).setPreferredWidth(120);

        JScrollPane scrollPane = UIComponents.createScrollPane(patientTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        scrollPane.setPreferredSize(new Dimension(480, 150));

        patientSearchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                applyPatientFilter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applyPatientFilter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applyPatientFilter();
            }
        });
        patientSearchField.addActionListener(event -> {
            if (!displayedPatients.isEmpty() && patientTable.getSelectedRow() < 0) {
                patientTable.setRowSelectionInterval(0, 0);
            }
        });
        bloodGroupFilter.addActionListener(event -> applyPatientFilter());
        patientTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                onPatientSelectionChanged();
            }
        });

        section.add(filterRow, BorderLayout.NORTH);
        section.add(scrollPane, BorderLayout.CENTER);
        section.add(patientStatusLabel, BorderLayout.SOUTH);
        return section;
    }

    private JPanel buildDetailsForm() {
        RoundedPanel form = new RoundedPanel(Theme.RADIUS, Theme.CARD, true);
        form.setLayout(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 6, 6, 6);
        c.anchor = GridBagConstraints.LINE_END;

        addField(form, c, 0, "Requested group:", bloodGroupCombo);
        addField(form, c, 1, "Quantity (units):", quantityField);
        addField(form, c, 2, "Date (yyyy-MM-dd):", dateField);
        addField(form, c, 3, "Priority:", priorityCombo);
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

    private void loadPatients() {
        new SwingWorker<List<Patient>, Void>() {
            @Override
            protected List<Patient> doInBackground() throws Exception {
                return PatientService.getAll();
            }

            @Override
            protected void done() {
                try {
                    allPatients = get();
                    applyPatientFilter();
                    if (allPatients.isEmpty()) {
                        JOptionPane.showMessageDialog(RequestDialog.this,
                                "Register a patient before creating a request.",
                                "No patients", JOptionPane.WARNING_MESSAGE);
                    }
                } catch (ExecutionException e) {
                    patientStatusLabel.setText("Could not load patients.");
                    JOptionPane.showMessageDialog(RequestDialog.this,
                            e.getCause().getMessage(), "Could not load patients",
                            JOptionPane.ERROR_MESSAGE);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void applyPatientFilter() {
        Patient previouslySelected = selectedPatient();
        Integer previousId = previouslySelected == null ? null : previouslySelected.getPatientId();

        String rawQuery = patientSearchField.getText();
        String query = rawQuery == null ? "" : rawQuery.trim().toLowerCase(Locale.ROOT);
        String idQuery = query.startsWith("#") ? query.substring(1) : query;
        String selectedGroup = (String) bloodGroupFilter.getSelectedItem();

        List<Patient> filtered = new ArrayList<>();
        for (Patient patient : allPatients) {
            if (selectedGroup != null && !"ALL".equals(selectedGroup)
                    && !selectedGroup.equalsIgnoreCase(patient.getBloodGroup())) {
                continue;
            }
            if (!query.isEmpty()) {
                boolean idMatches = !idQuery.isEmpty()
                        && String.valueOf(patient.getPatientId()).contains(idQuery);
                boolean nameMatches = patient.getName() != null
                        && patient.getName().toLowerCase(Locale.ROOT).contains(query);
                if (!idMatches && !nameMatches) {
                    continue;
                }
            }
            filtered.add(patient);
        }

        displayedPatients = filtered;
        patientTableModel.setRowCount(0);
        int restoreRow = -1;
        for (int i = 0; i < filtered.size(); i++) {
            Patient patient = filtered.get(i);
            patientTableModel.addRow(new Object[]{
                    patient.getPatientId(),
                    patient.getName(),
                    patient.getBloodGroup(),
                    patient.getPhone()
            });
            if (previousId != null && patient.getPatientId() == previousId) {
                restoreRow = i;
            }
        }

        if (restoreRow >= 0) {
            patientTable.setRowSelectionInterval(restoreRow, restoreRow);
        } else if (filtered.size() == 1) {
            patientTable.setRowSelectionInterval(0, 0);
        } else {
            patientTable.clearSelection();
        }
        onPatientSelectionChanged();
    }

    private void onPatientSelectionChanged() {
        Patient selected = selectedPatient();
        if (selected != null) {
            patientStatusLabel.setText("Selected: #" + selected.getPatientId()
                    + " — " + selected.getName() + " (" + selected.getBloodGroup() + ")");
            bloodGroupCombo.setSelectedItem(selected.getBloodGroup());
        } else if (displayedPatients.isEmpty()) {
            patientStatusLabel.setText(allPatients.isEmpty()
                    ? "No patients registered."
                    : "No patients match the current filter.");
        } else {
            patientStatusLabel.setText("Select a patient from the list ("
                    + displayedPatients.size() + " matching).");
        }
    }

    private Patient selectedPatient() {
        int row = patientTable.getSelectedRow();
        return row < 0 || row >= displayedPatients.size() ? null : displayedPatients.get(row);
    }

    private BloodRequest collectRequest() {
        Patient patient = selectedPatient();
        if (patient == null) {
            JOptionPane.showMessageDialog(this, "Select a patient.",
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

        LocalDate date;
        try {
            date = LocalDate.parse(dateField.getText().trim());
        } catch (DateTimeParseException e) {
            JOptionPane.showMessageDialog(this, "Date must be in yyyy-MM-dd format.",
                    "Validation error", JOptionPane.WARNING_MESSAGE);
            return null;
        }

        return new BloodRequest(patient.getPatientId(),
                (String) bloodGroupCombo.getSelectedItem(), quantity, date,
                (String) priorityCombo.getSelectedItem());
    }

    private void save() {
        BloodRequest request = collectRequest();
        if (request == null) {
            return;
        }

        saveButton.setEnabled(false);
        saveButton.setText("Saving...");
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                RequestService.add(request);
                return null;
            }

            @Override
            protected void done() {
                saveButton.setEnabled(true);
                saveButton.setText("Save request");
                try {
                    get();
                    saved = true;
                    dispose();
                } catch (ExecutionException e) {
                    JOptionPane.showMessageDialog(RequestDialog.this,
                            e.getCause().getMessage(), "Could not save request",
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
