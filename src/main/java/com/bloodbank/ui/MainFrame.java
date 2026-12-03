package com.bloodbank.ui;

import com.bloodbank.service.AuthService;
import com.bloodbank.ui.theme.Theme;

import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.awt.Dimension;

/** Main application window hosting the sidebar and CardLayout content shell. */
public class MainFrame extends JFrame {

    public MainFrame() {
        super("Blood Bank Management System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1180, 760);
        setMinimumSize(new Dimension(980, 640));
        setLocationRelativeTo(null);
        setBackground(Theme.BACKGROUND);
        add(new MainView(this::logout));
        setVisible(true);
    }

    private void logout() {
        int answer = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to log out?", "Logout",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        AuthService.logout();
        dispose();
        SwingUtilities.invokeLater(() -> new LoginFrame());
    }
}
