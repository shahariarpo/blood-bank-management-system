package com.bloodbank.ui.dialogs;

import com.bloodbank.model.BloodRequest;
import com.bloodbank.model.Patient;
import com.bloodbank.service.RequestService;
import com.bloodbank.ui.UIComponents;
import com.bloodbank.ui.components.ModernButton;
import com.bloodbank.ui.components.ModernTable;
import com.bloodbank.ui.components.RoundedPanel;
import com.bloodbank.ui.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;
import java.util.concurrent.ExecutionException;

/** Read-only patient detail view with their blood request history. */
public class PatientProfileDialog extends JDialog {

    private final Patient patient;
    private final ModernTable requestTable = new ModernTable(
            new String[]{"ID", "Requested", "Qty", "Date", "Priority", "Status"});
    private final DefaultTableModel requestModel = requestTable.getModel();

    public PatientProfileDialog(Frame owner, Patient patient) {
        super(owner, "Patient details — " + patient.getName(), true);
        this.patient = patient;

        setSize(680, 480);
        setMinimumSize(new Dimension(560, 400));
        setLocationRelativeTo(owner);
        getContentPane().setBackground(Theme.BACKGROUND);
        setLayout(new BorderLayout());

        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setBackground(Theme.BACKGROUND);
        content.setBorder(BorderFactory.createEmptyBorder(16, 20, 8, 20));
        content.add(buildDetails(), BorderLayout.NORTH);

        requestTable.setColumnWidths(55, 90, 55, 105, 110, 130);
        requestTable.setStatusColumn(4);
        requestTable.setStatusColumn(5);
        content.add(UIComponents.createSection(
                "Blood request history", UIComponents.createScrollPane(requestTable)),
                BorderLayout.CENTER);
        add(content, BorderLayout.CENTER);

        JButton closeButton = new ModernButton("Close", ModernButton.Variant.PRIMARY);
        closeButton.addActionListener(event -> dispose());
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        footer.setBackground(Theme.BACKGROUND);
        footer.setBorder(BorderFactory.createEmptyBorder(8, 20, 16, 20));
        footer.add(closeButton);
        add(footer, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(closeButton);

        loadHistory();
        setVisible(true);
    }

    private JPanel buildDetails() {
        RoundedPanel card = new RoundedPanel(Theme.RADIUS, Theme.CARD, true);
        card.setLayout(new GridBagLayout());
        card.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 8, 4, 12);

        addPair(card, c, 0, 0, "Patient ID", "#" + patient.getPatientId());
        addPair(card, c, 0, 1, "Name", patient.getName());
        addPair(card, c, 0, 2, "Age / Gender", patient.getAge() + " / " + patient.getGender());
        addPair(card, c, 1, 0, "Blood group", patient.getBloodGroup());
        addPair(card, c, 1, 1, "Phone", patient.getPhone());
        addPair(card, c, 1, 2, "Hospital",
                patient.getHospital() == null || patient.getHospital().isBlank()
                        ? "-" : patient.getHospital());
        return card;
    }

    private void addPair(JPanel panel, GridBagConstraints c, int colGroup, int row,
                         String label, String value) {
        c.gridx = colGroup * 2;
        c.gridy = row;
        c.weightx = 0;
        c.anchor = GridBagConstraints.LINE_END;
        JLabel key = new JLabel(label + ":");
        key.setFont(Theme.font(Font.BOLD, 12));
        key.setForeground(Theme.TEXT_MUTED);
        panel.add(key, c);

        c.gridx = colGroup * 2 + 1;
        c.weightx = 0.5;
        c.anchor = GridBagConstraints.LINE_START;
        JLabel val = new JLabel(value);
        val.setFont(Theme.font(Font.PLAIN, 13));
        val.setForeground(Theme.TEXT);
        panel.add(val, c);
    }

    private void loadHistory() {
        new SwingWorker<List<BloodRequest>, Void>() {
            @Override
            protected List<BloodRequest> doInBackground() throws Exception {
                int id = patient.getPatientId();
                return RequestService.getAll().stream()
                        .filter(request -> request.getPatientId() == id)
                        .toList();
            }

            @Override
            protected void done() {
                try {
                    List<BloodRequest> requests = get();
                    requestModel.setRowCount(0);
                    for (BloodRequest r : requests) {
                        requestModel.addRow(new Object[]{
                                r.getRequestId(),
                                r.getBloodGroup(),
                                r.getQuantity(),
                                r.getRequestDate(),
                                r.getPriority(),
                                r.getStatus()
                        });
                    }
                } catch (ExecutionException e) {
                    requestModel.setRowCount(0);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }
}
