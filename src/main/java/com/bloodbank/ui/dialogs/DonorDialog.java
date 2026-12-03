package com.bloodbank.ui.dialogs;

import com.bloodbank.model.Donor;
import com.bloodbank.service.DonorService;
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
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.concurrent.ExecutionException;

/** Modal form used for both new donors and edits. */
public class DonorDialog extends JDialog {

    private final ModernTextField nameField = new ModernTextField(22);
    private final ModernTextField ageField = new ModernTextField(6);
    private final ModernComboBox<String> genderCombo =
            new ModernComboBox<>(new String[]{"Male", "Female", "Other"});
    private final ModernComboBox<String> bloodGroupCombo =
            new ModernComboBox<>(Validators.BLOOD_GROUPS.toArray(new String[0]));
    private final ModernTextField phoneField = new ModernTextField(22);
    private final ModernTextField addressField = new ModernTextField(22);
    private final JButton saveButton = UIComponents.createPrimaryButton("Save");

    private final Donor existing;
    private boolean saved;
    private Donor savedDonor;

    public DonorDialog(Frame owner, Donor donor) {
        super(owner, donor == null ? "Register donor" : "Edit donor", true);
        this.existing = donor;

        buildUi();
        if (donor != null) {
            populate(donor);
        }

        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(owner);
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

        addField(form, c, 0, "Name:", nameField);
        addField(form, c, 1, "Age:", ageField);
        addField(form, c, 2, "Gender:", genderCombo);
        addField(form, c, 3, "Blood group:", bloodGroupCombo);
        addField(form, c, 4, "Phone:", phoneField);
        addField(form, c, 5, "Address:", addressField);

        wrapper.add(form, BorderLayout.CENTER);
        add(wrapper, BorderLayout.CENTER);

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
                          String label, java.awt.Component field) {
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

    private void populate(Donor donor) {
        nameField.setText(donor.getName());
        ageField.setText(String.valueOf(donor.getAge()));
        genderCombo.setSelectedItem(donor.getGender());
        bloodGroupCombo.setSelectedItem(donor.getBloodGroup());
        phoneField.setText(donor.getPhone());
        addressField.setText(donor.getAddress() == null ? "" : donor.getAddress());
    }

    private Donor collectDonor() {
        int age;
        try {
            age = Integer.parseInt(ageField.getText().trim());
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Age must be a whole number.",
                    "Validation error", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        return new Donor(
                nameField.getText(),
                age,
                (String) genderCombo.getSelectedItem(),
                (String) bloodGroupCombo.getSelectedItem(),
                phoneField.getText(),
                addressField.getText());
    }

    private void save() {
        Donor donor = collectDonor();
        if (donor == null) {
            return;
        }

        saveButton.setEnabled(false);
        saveButton.setText("Saving...");

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                if (existing == null) {
                    savedDonor = DonorService.add(donor);
                } else {
                    donor.setDonorId(existing.getDonorId());
                    savedDonor = DonorService.update(donor);
                }
                return null;
            }

            @Override
            protected void done() {
                saveButton.setEnabled(true);
                saveButton.setText("Save");
                try {
                    get();
                    saved = true;
                    dispose();
                } catch (ExecutionException e) {
                    JOptionPane.showMessageDialog(DonorDialog.this,
                            e.getCause().getMessage(), "Could not save donor",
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

    public Donor getSavedDonor() {
        return savedDonor;
    }
}
