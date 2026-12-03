package com.bloodbank.ui.dialogs;

import com.bloodbank.dao.DonationDAO;
import com.bloodbank.model.Donation;
import com.bloodbank.model.Donor;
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

/** Read-only donor detail view with their donation history. */
public class DonorProfileDialog extends JDialog {

    private final Donor donor;
    private final ModernTable historyTable = new ModernTable(
            new String[]{"ID", "Date", "Qty (ml)", "Screening", "Notes"});
    private final DefaultTableModel historyModel = historyTable.getModel();

    public DonorProfileDialog(Frame owner, Donor donor) {
        super(owner, "Donor details — " + donor.getName(), true);
        this.donor = donor;

        setSize(680, 480);
        setMinimumSize(new Dimension(560, 400));
        setLocationRelativeTo(owner);
        getContentPane().setBackground(Theme.BACKGROUND);
        setLayout(new BorderLayout());

        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setBackground(Theme.BACKGROUND);
        content.setBorder(BorderFactory.createEmptyBorder(16, 20, 8, 20));
        content.add(buildDetails(), BorderLayout.NORTH);

        historyTable.setColumnWidths(55, 105, 85, 115, 220);
        historyTable.setStatusColumn(3);
        content.add(UIComponents.createSection(
                "Donation history", UIComponents.createScrollPane(historyTable)),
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

        addPair(card, c, 0, 0, "Donor ID", "#" + donor.getDonorId());
        addPair(card, c, 0, 1, "Name", donor.getName());
        addPair(card, c, 0, 2, "Age / Gender", donor.getAge() + " / " + donor.getGender());
        addPair(card, c, 0, 3, "Blood group", donor.getBloodGroup());
        addPair(card, c, 1, 0, "Phone", donor.getPhone());
        addPair(card, c, 1, 1, "Address",
                donor.getAddress() == null || donor.getAddress().isBlank() ? "-" : donor.getAddress());
        addPair(card, c, 1, 2, "Registered",
                donor.getCreatedAt() == null ? "-" : donor.getCreatedAt());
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
        new SwingWorker<List<Donation>, Void>() {
            @Override
            protected List<Donation> doInBackground() throws Exception {
                return DonationDAO.findByDonorId(donor.getDonorId());
            }

            @Override
            protected void done() {
                try {
                    List<Donation> donations = get();
                    historyModel.setRowCount(0);
                    for (Donation d : donations) {
                        historyModel.addRow(new Object[]{
                                d.getDonationId(),
                                d.getDonationDate(),
                                d.getQuantityMl(),
                                d.getScreeningStatus(),
                                d.getNotes() == null ? "" : d.getNotes()
                        });
                    }
                } catch (ExecutionException e) {
                    historyModel.setRowCount(0);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }
}
