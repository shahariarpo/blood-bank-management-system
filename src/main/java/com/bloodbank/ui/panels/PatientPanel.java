package com.bloodbank.ui.panels;

import com.bloodbank.model.Patient;
import com.bloodbank.service.PatientService;
import com.bloodbank.ui.UIComponents;
import com.bloodbank.ui.components.ConfirmDialog;
import com.bloodbank.ui.components.ModernButton;
import com.bloodbank.ui.components.SearchField;
import com.bloodbank.ui.dialogs.PatientDialog;
import com.bloodbank.ui.dialogs.PatientProfileDialog;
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
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;

/** Real patient management screen with search, CRUD actions and view dialog. */
public class PatientPanel extends JPanel {

    private final SearchField searchField = new SearchField();
    private final JButton searchButton =
            new ModernButton("Search", ModernButton.Variant.SECONDARY);
    private final JButton clearButton =
            new ModernButton("Clear", ModernButton.Variant.GHOST);
    private final JButton refreshButton =
            new ModernButton("Refresh", ModernButton.Variant.GHOST);
    private final JButton addButton = UIComponents.createPrimaryButton("Add patient");
    private final JButton viewButton =
            new ModernButton("View", ModernButton.Variant.SECONDARY);
    private final JButton editButton =
            new ModernButton("Edit", ModernButton.Variant.SECONDARY);
    private final JButton deleteButton =
            new ModernButton("Delete", ModernButton.Variant.DANGER);

    private final JTable table = UIComponents.createTable(new String[]{
            "ID", "Name", "Age", "Gender", "Group", "Phone", "Hospital"
    });
    private final DefaultTableModel tableModel = (DefaultTableModel) table.getModel();
    private final javax.swing.JScrollPane tableScroll = UIComponents.createScrollPane(table);

    private List<Patient> displayedPatients = new ArrayList<>();
    private boolean busy;

    public PatientPanel() {
        setLayout(new BorderLayout());
        setBackground(UIComponents.LIGHT_GREY);

        addButton.setIcon(Icons.get(Icons.ADD, 16, Color.WHITE));
        editButton.setIcon(Icons.get(Icons.EDIT, 16, Theme.TEXT));
        deleteButton.setIcon(Icons.get(Icons.DELETE, 16, Theme.DANGER));

        JPanel top = new JPanel(new BorderLayout());
        top.add(UIComponents.createPageHeader(
                "Patients", "Register and manage patients needing blood"), BorderLayout.NORTH);
        top.add(createToolbar(), BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        add(createActions(), BorderLayout.SOUTH);

        table.getColumnModel().getColumn(0).setPreferredWidth(50);
        table.getColumnModel().getColumn(1).setPreferredWidth(160);
        table.getColumnModel().getColumn(5).setPreferredWidth(120);
        table.getColumnModel().getColumn(6).setPreferredWidth(160);
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                updateActionButtons();
            }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (event.getClickCount() == 2 && !busy && selectedPatient() != null) {
                    openViewDialog();
                }
            }
        });

        JPanel body = UIComponents.createPageBody();
        body.add(UIComponents.createSection(
                "Registered patients", tableScroll), BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);

        searchButton.addActionListener(event -> loadPatients());
        searchField.addActionListener(event -> loadPatients());
        clearButton.addActionListener(event -> {
            searchField.setText("");
            loadPatients();
        });
        refreshButton.addActionListener(event -> loadPatients());
        addButton.addActionListener(event -> openAddDialog());
        viewButton.addActionListener(event -> openViewDialog());
        editButton.addActionListener(event -> openEditDialog());
        deleteButton.addActionListener(event -> deleteSelectedPatient());

        updateActionButtons();
        loadPatients();
    }

    private JPanel createToolbar() {
        JPanel toolbar = UIComponents.createToolbar(new GridBagLayout());
        searchField.setPlaceholder("Search patients…");
        searchField.setMinimumSize(new Dimension(100, Theme.CONTROL_HEIGHT));

        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridy = 0;
        constraints.insets = new Insets(0, 0, 0, 6);
        constraints.anchor = GridBagConstraints.WEST;
        constraints.fill = GridBagConstraints.NONE;

        int column = 0;

        constraints.gridx = column++;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        toolbar.add(searchField, constraints);

        constraints.weightx = 0;
        constraints.fill = GridBagConstraints.NONE;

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
        actions.add(viewButton);
        actions.add(editButton);
        actions.add(deleteButton);
        actions.add(Box.createHorizontalStrut(8));
        actions.add(UIComponents.createSubtitle(
                "A patient with requests cannot be deleted while those records exist."));
        return actions;
    }

    private void loadPatients() {
        busy = true;
        updateActionButtons();
        setControlsEnabled(false);

        String keyword = searchField.getText();
        new SwingWorker<List<Patient>, Void>() {
            @Override
            protected List<Patient> doInBackground() throws Exception {
                return PatientService.search(keyword);
            }

            @Override
            protected void done() {
                busy = false;
                try {
                    populate(get());
                } catch (ExecutionException e) {
                    JOptionPane.showMessageDialog(PatientPanel.this,
                            e.getCause().getMessage(), "Could not load patients",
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
        searchButton.setEnabled(enabled);
        clearButton.setEnabled(enabled);
        refreshButton.setEnabled(enabled);
        addButton.setEnabled(enabled);
    }

    private void populate(List<Patient> patients) {
        displayedPatients = patients;
        tableModel.setRowCount(0);
        for (Patient patient : patients) {
            tableModel.addRow(new Object[]{
                    patient.getPatientId(),
                    patient.getName(),
                    patient.getAge(),
                    patient.getGender(),
                    patient.getBloodGroup(),
                    patient.getPhone(),
                    patient.getHospital() == null ? "" : patient.getHospital()
            });
        }
        UIComponents.showTableEmptyState(tableScroll, table, patients.isEmpty(),
                "No patients found.");
    }

    private Patient selectedPatient() {
        int row = table.getSelectedRow();
        return row < 0 || row >= displayedPatients.size() ? null : displayedPatients.get(row);
    }

    private void updateActionButtons() {
        boolean enabled = !busy && selectedPatient() != null;
        viewButton.setEnabled(enabled);
        editButton.setEnabled(enabled);
        deleteButton.setEnabled(enabled);
    }

    private Frame ownerFrame() {
        return (Frame) SwingUtilities.getWindowAncestor(this);
    }

    private void openAddDialog() {
        PatientDialog dialog = new PatientDialog(ownerFrame(), null);
        if (dialog.isSaved()) {
            loadPatients();
        }
    }

    private void openViewDialog() {
        Patient patient = selectedPatient();
        if (patient != null) {
            new PatientProfileDialog(ownerFrame(), patient);
        }
    }

    private void openEditDialog() {
        Patient patient = selectedPatient();
        if (patient != null && new PatientDialog(ownerFrame(), patient).isSaved()) {
            loadPatients();
        }
    }

    private void deleteSelectedPatient() {
        Patient patient = selectedPatient();
        if (patient == null) {
            return;
        }
        if (!ConfirmDialog.confirm(this, "Confirm delete",
                "Delete patient " + patient.getName() + "? This cannot be undone.")) {
            return;
        }

        busy = true;
        updateActionButtons();
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                PatientService.delete(patient.getPatientId());
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    loadPatients();
                } catch (ExecutionException e) {
                    busy = false;
                    updateActionButtons();
                    JOptionPane.showMessageDialog(PatientPanel.this,
                            e.getCause().getMessage(), "Could not delete patient",
                            JOptionPane.ERROR_MESSAGE);
                } catch (InterruptedException e) {
                    busy = false;
                    updateActionButtons();
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }
}
