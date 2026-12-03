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
import com.bloodbank.ui.theme.Theme;
import com.bloodbank.util.Validators;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingWorker;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;

/** Form for creating a blood request. */
public class RequestDialog extends JDialog {

    private final ModernComboBox<String> patientCombo = new ModernComboBox<>();
    private final Map<String, Patient> patientsByLabel = new LinkedHashMap<>();
    private final ModernComboBox<String> bloodGroupCombo =
            new ModernComboBox<>(Validators.BLOOD_GROUPS.toArray(new String[0]));
    private final ModernTextField quantityField = new ModernTextField(12);
    private final ModernTextField dateField = new ModernTextField(14);
    private final ModernComboBox<String> priorityCombo =
            new ModernComboBox<>(RequestService.PRIORITIES.toArray(new String[0]));
    private final JButton saveButton = UIComponents.createPrimaryButton("Save request");

    private boolean saved;

    public RequestDialog(Frame owner) {
        super(owner, "New blood request", true);
        quantityField.setText("1");
        dateField.setText(LocalDate.now().toString());
        buildUi();
        pack();
        setSize(640, 390);
        setMinimumSize(new Dimension(560, 360));
        setLocationRelativeTo(owner);
        loadPatients();
        setVisible(true);
    }

    private void buildUi() {
        getContentPane().setBackground(Theme.BACKGROUND);
        setLayout(new BorderLayout());

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(Theme.BACKGROUND);
        wrapper.setBorder(BorderFactory.createEmptyBorder(16, 20, 8, 20));

        RoundedPanel form = new RoundedPanel(Theme.RADIUS, Theme.CARD, true);
        form.setLayout(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 6, 6, 6);
        c.anchor = GridBagConstraints.LINE_END;

        addField(form, c, 0, "Patient:", patientCombo);
        addField(form, c, 1, "Requested group:", bloodGroupCombo);
        addField(form, c, 2, "Quantity (units):", quantityField);
        addField(form, c, 3, "Date (yyyy-MM-dd):", dateField);
        addField(form, c, 4, "Priority:", priorityCombo);
        wrapper.add(form, BorderLayout.CENTER);
        add(wrapper, BorderLayout.CENTER);

        patientCombo.addActionListener(event -> {
            Patient patient = patientsByLabel.get(patientCombo.getSelectedItem());
            if (patient != null) {
                bloodGroupCombo.setSelectedItem(patient.getBloodGroup());
            }
        });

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

    private void addField(JPanel panel, GridBagConstraints c, int row,
                          String label, Component field) {
        c.gridx = 0;
        c.gridy = row;
        c.weightx = 0;
        c.fill = GridBagConstraints.NONE;
        c.anchor = GridBagConstraints.LINE_END;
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
                    for (Patient patient : get()) {
                        String label = patient.getPatientId() + " - " + patient.getName()
                                + " (" + patient.getBloodGroup() + ")";
                        patientsByLabel.put(label, patient);
                        patientCombo.addItem(label);
                    }
                    if (patientCombo.getItemCount() == 0) {
                        JOptionPane.showMessageDialog(RequestDialog.this,
                                "Register a patient before creating a request.",
                                "No patients", JOptionPane.WARNING_MESSAGE);
                    }
                } catch (ExecutionException e) {
                    JOptionPane.showMessageDialog(RequestDialog.this,
                            e.getCause().getMessage(), "Could not load patients",
                            JOptionPane.ERROR_MESSAGE);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private BloodRequest collectRequest() {
        Patient patient = patientsByLabel.get(patientCombo.getSelectedItem());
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
