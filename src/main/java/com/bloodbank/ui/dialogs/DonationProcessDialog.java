package com.bloodbank.ui.dialogs;

import com.bloodbank.model.BloodComponent;
import com.bloodbank.model.Donation;
import com.bloodbank.service.DonationService;
import com.bloodbank.ui.UIComponents;
import com.bloodbank.ui.components.ConfirmDialog;
import com.bloodbank.ui.components.ModernButton;
import com.bloodbank.ui.components.ModernComboBox;
import com.bloodbank.ui.components.RoundedPanel;
import com.bloodbank.ui.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.concurrent.ExecutionException;

/** Screening decision for a PENDING donation. */
public class DonationProcessDialog extends JDialog {

    private final Donation donation;
    private final ModernComboBox<BloodComponent> componentCombo =
            new ModernComboBox<>(BloodComponent.values());
    private final JButton acceptButton = UIComponents.createPrimaryButton("Accept & create unit");
    private final JButton rejectButton =
            new ModernButton("Reject", ModernButton.Variant.DANGER);
    private boolean changed;

    public DonationProcessDialog(Frame owner, Donation donation) {
        super(owner, "Process donation #" + donation.getDonationId(), true);
        this.donation = donation;

        setSize(500, 350);
        setMinimumSize(new Dimension(460, 320));
        setLocationRelativeTo(owner);
        getContentPane().setBackground(Theme.BACKGROUND);
        setLayout(new BorderLayout());

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(Theme.BACKGROUND);
        wrapper.setBorder(BorderFactory.createEmptyBorder(16, 20, 8, 20));

        RoundedPanel details = new RoundedPanel(Theme.RADIUS, Theme.CARD, true);
        details.setLayout(new GridBagLayout());
        details.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 6, 6, 8);
        c.anchor = GridBagConstraints.LINE_END;

        addRow(details, c, 0, "Donor:", donation.getDonorName());
        addRow(details, c, 1, "Blood group:", donation.getBloodGroup());
        addRow(details, c, 2, "Date:", donation.getDonationDate().toString());
        addRow(details, c, 3, "Quantity:", donation.getQuantityMl() + " ml");
        addRow(details, c, 4, "Component:", componentCombo);
        wrapper.add(details, BorderLayout.CENTER);
        add(wrapper, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setBackground(Theme.BACKGROUND);
        buttons.setBorder(BorderFactory.createEmptyBorder(8, 20, 18, 20));
        JButton cancelButton = new ModernButton("Cancel", ModernButton.Variant.GHOST);
        cancelButton.addActionListener(event -> dispose());
        rejectButton.addActionListener(event -> reject());
        acceptButton.addActionListener(event -> accept());
        buttons.add(cancelButton);
        buttons.add(rejectButton);
        buttons.add(acceptButton);
        add(buttons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(acceptButton);

        setVisible(true);
    }

    private void addRow(JPanel panel, GridBagConstraints c, int row,
                        String label, Object value) {
        c.gridx = 0;
        c.gridy = row;
        c.weightx = 0;
        c.fill = GridBagConstraints.NONE;
        JLabel key = new JLabel(label);
        key.setFont(Theme.font(Font.BOLD, 12));
        key.setForeground(Theme.TEXT_MUTED);
        panel.add(key, c);

        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.LINE_START;
        if (value instanceof java.awt.Component comp) {
            panel.add(comp, c);
        } else {
            JLabel val = new JLabel(String.valueOf(value));
            val.setFont(Theme.font(Font.PLAIN, 13));
            val.setForeground(Theme.TEXT);
            panel.add(val, c);
        }
        c.anchor = GridBagConstraints.LINE_END;
    }

    private void accept() {
        runDecision(true);
    }

    private void reject() {
        if (ConfirmDialog.confirm(this, "Confirm rejection",
                "Reject this donation? No blood unit will be created.")) {
            runDecision(false);
        }
    }

    private void runDecision(boolean accepting) {
        acceptButton.setEnabled(false);
        rejectButton.setEnabled(false);
        BloodComponent component = (BloodComponent) componentCombo.getSelectedItem();

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                if (accepting) {
                    DonationService.accept(donation.getDonationId(), component);
                } else {
                    DonationService.reject(donation.getDonationId());
                }
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    changed = true;
                    dispose();
                } catch (ExecutionException e) {
                    acceptButton.setEnabled(true);
                    rejectButton.setEnabled(true);
                    JOptionPane.showMessageDialog(DonationProcessDialog.this,
                            e.getCause().getMessage(), "Could not process donation",
                            JOptionPane.ERROR_MESSAGE);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    public boolean isChanged() {
        return changed;
    }
}
