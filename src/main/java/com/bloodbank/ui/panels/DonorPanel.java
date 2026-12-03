package com.bloodbank.ui.panels;

import com.bloodbank.model.Donor;
import com.bloodbank.service.DonorService;
import com.bloodbank.ui.UIComponents;
import com.bloodbank.ui.components.ConfirmDialog;
import com.bloodbank.ui.components.ModernButton;
import com.bloodbank.ui.components.ModernComboBox;
import com.bloodbank.ui.components.SearchField;
import com.bloodbank.ui.dialogs.DonorDialog;
import com.bloodbank.ui.dialogs.DonorProfileDialog;
import com.bloodbank.ui.theme.Icons;
import com.bloodbank.ui.theme.Theme;
import com.bloodbank.util.Validators;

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

/** Real donor management screen with search, blood group filter, CRUD actions and view dialog. */
public class DonorPanel extends JPanel {

    private final SearchField searchField = new SearchField();
    private final ModernComboBox<String> groupFilter = new ModernComboBox<>();
    private final JButton searchButton =
            new ModernButton("Search", ModernButton.Variant.SECONDARY);
    private final JButton clearButton =
            new ModernButton("Clear", ModernButton.Variant.GHOST);
    private final JButton refreshButton =
            new ModernButton("Refresh", ModernButton.Variant.GHOST);
    private final JButton addButton = UIComponents.createPrimaryButton("Add donor");
    private final JButton viewButton =
            new ModernButton("View", ModernButton.Variant.SECONDARY);
    private final JButton editButton =
            new ModernButton("Edit", ModernButton.Variant.SECONDARY);
    private final JButton deleteButton =
            new ModernButton("Delete", ModernButton.Variant.DANGER);

    private final JTable table = UIComponents.createTable(new String[]{
            "ID", "Name", "Age", "Gender", "Blood group",
            "Phone", "Address", "Registered"
    });
    private final DefaultTableModel tableModel = (DefaultTableModel) table.getModel();
    private final javax.swing.JScrollPane tableScroll = UIComponents.createScrollPane(table);

    private List<Donor> displayedDonors = new ArrayList<>();
    private boolean busy;

    public DonorPanel() {
        setLayout(new BorderLayout());
        setBackground(UIComponents.LIGHT_GREY);

        groupFilter.addItem("ALL");
        Validators.BLOOD_GROUPS.forEach(groupFilter::addItem);

        addButton.setIcon(Icons.get(Icons.ADD, 16, Color.WHITE));
        editButton.setIcon(Icons.get(Icons.EDIT, 16, Theme.TEXT));
        deleteButton.setIcon(Icons.get(Icons.DELETE, 16, Theme.DANGER));

        JPanel top = new JPanel(new BorderLayout());
        top.add(UIComponents.createPageHeader(
                "Donors", "Register, search and manage blood donors"), BorderLayout.NORTH);
        top.add(createToolbar(), BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        add(createActions(), BorderLayout.SOUTH);

        table.getColumnModel().getColumn(0).setPreferredWidth(50);
        table.getColumnModel().getColumn(1).setPreferredWidth(150);
        table.getColumnModel().getColumn(5).setPreferredWidth(110);
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                updateActionButtons();
            }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (event.getClickCount() == 2 && !busy && selectedDonor() != null) {
                    openViewDialog();
                }
            }
        });

        JPanel body = UIComponents.createPageBody();
        body.add(UIComponents.createSection(
                "Registered donors", tableScroll), BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);

        searchButton.addActionListener(event -> loadDonors());
        searchField.addActionListener(event -> loadDonors());
        groupFilter.addActionListener(event -> loadDonors());
        clearButton.addActionListener(event -> {
            searchField.setText("");
            groupFilter.setSelectedItem("ALL");
            loadDonors();
        });
        refreshButton.addActionListener(event -> loadDonors());
        addButton.addActionListener(event -> openAddDialog());
        viewButton.addActionListener(event -> openViewDialog());
        editButton.addActionListener(event -> openEditDialog());
        deleteButton.addActionListener(event -> deleteSelectedDonor());

        updateActionButtons();
        loadDonors();
    }

    private JPanel createToolbar() {
        JPanel toolbar = UIComponents.createToolbar(new GridBagLayout());
        searchField.setPlaceholder("Search donors…");
        searchField.setMinimumSize(new Dimension(100, Theme.CONTROL_HEIGHT));
        groupFilter.setPreferredSize(new Dimension(100, Theme.CONTROL_HEIGHT));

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
        toolbar.add(UIComponents.createSubtitle("Group:"), constraints);

        constraints.gridx = column++;
        toolbar.add(groupFilter, constraints);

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
        return actions;
    }

    private void loadDonors() {
        busy = true;
        updateActionButtons();
        setControlsEnabled(false);

        String keyword = searchField.getText();
        String group = (String) groupFilter.getSelectedItem();
        new SwingWorker<List<Donor>, Void>() {
            @Override
            protected List<Donor> doInBackground() throws Exception {
                return DonorService.search(keyword, group);
            }

            @Override
            protected void done() {
                busy = false;
                try {
                    populate(get());
                } catch (ExecutionException e) {
                    JOptionPane.showMessageDialog(DonorPanel.this,
                            e.getCause().getMessage(), "Could not load donors",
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
        groupFilter.setEnabled(enabled);
        searchButton.setEnabled(enabled);
        clearButton.setEnabled(enabled);
        refreshButton.setEnabled(enabled);
        addButton.setEnabled(enabled);
    }

    private void populate(List<Donor> donors) {
        displayedDonors = donors;
        tableModel.setRowCount(0);
        for (Donor donor : donors) {
            tableModel.addRow(new Object[]{
                    donor.getDonorId(),
                    donor.getName(),
                    donor.getAge(),
                    donor.getGender(),
                    donor.getBloodGroup(),
                    donor.getPhone(),
                    donor.getAddress() == null ? "" : donor.getAddress(),
                    donor.getCreatedAt() == null ? "" : donor.getCreatedAt()
            });
        }
        UIComponents.showTableEmptyState(tableScroll, table, donors.isEmpty(),
                "No donors found.");
    }

    private Donor selectedDonor() {
        int row = table.getSelectedRow();
        return row < 0 || row >= displayedDonors.size() ? null : displayedDonors.get(row);
    }

    private void updateActionButtons() {
        boolean enabled = !busy && selectedDonor() != null;
        viewButton.setEnabled(enabled);
        editButton.setEnabled(enabled);
        deleteButton.setEnabled(enabled);
    }

    private Frame ownerFrame() {
        return (Frame) SwingUtilities.getWindowAncestor(this);
    }

    private void openAddDialog() {
        DonorDialog dialog = new DonorDialog(ownerFrame(), null);
        if (dialog.isSaved()) {
            loadDonors();
        }
    }

    private void openEditDialog() {
        Donor donor = selectedDonor();
        if (donor == null) {
            return;
        }
        DonorDialog dialog = new DonorDialog(ownerFrame(), donor);
        if (dialog.isSaved()) {
            loadDonors();
        }
    }

    private void openViewDialog() {
        Donor donor = selectedDonor();
        if (donor != null) {
            new DonorProfileDialog(ownerFrame(), donor);
        }
    }

    private void deleteSelectedDonor() {
        Donor donor = selectedDonor();
        if (donor == null) {
            return;
        }
        if (!ConfirmDialog.confirm(this, "Confirm delete",
                "Delete donor " + donor.getName() + "? This cannot be undone.")) {
            return;
        }

        busy = true;
        updateActionButtons();
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                DonorService.delete(donor.getDonorId());
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    loadDonors();
                } catch (ExecutionException e) {
                    busy = false;
                    updateActionButtons();
                    JOptionPane.showMessageDialog(DonorPanel.this,
                            e.getCause().getMessage(), "Could not delete donor",
                            JOptionPane.ERROR_MESSAGE);
                } catch (InterruptedException e) {
                    busy = false;
                    Thread.currentThread().interrupt();
                    updateActionButtons();
                }
            }
        }.execute();
    }
}
