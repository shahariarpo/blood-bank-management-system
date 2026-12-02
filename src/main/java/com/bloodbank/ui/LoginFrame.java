package com.bloodbank.ui;

import com.bloodbank.model.Admin;
import com.bloodbank.service.AuthService;
import com.bloodbank.ui.components.ModernButton;
import com.bloodbank.ui.components.ModernPasswordField;
import com.bloodbank.ui.components.ModernTextField;
import com.bloodbank.ui.components.RoundedPanel;
import com.bloodbank.ui.theme.Icons;
import com.bloodbank.ui.theme.Theme;
import com.bloodbank.util.Validators;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.JTextComponent;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.image.BufferedImage;
import java.util.Optional;
import java.util.concurrent.ExecutionException;

/**
 * Redesigned login screen: a centred, elevated card on a minimal light surface.
 *
 * <p>Uses the shared design-system components ({@link RoundedPanel},
 * {@link ModernTextField}, {@link ModernPasswordField}, {@link ModernButton}) and
 * keeps the existing {@link AuthService} authentication flow unchanged.</p>
 */
public class LoginFrame extends JFrame {

    private static final int CARD_WIDTH = 400;

    private final ModernTextField usernameField = new ModernTextField(20);
    private final ModernPasswordField passwordField = new ModernPasswordField(20);
    private final JButton loginButton =
            new ModernButton("Sign in", ModernButton.Variant.PRIMARY);
    private final JLabel errorLabel = new JLabel();

    public LoginFrame() {
        super("Blood Bank Management System - Login");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);
        setIconImage(createAppIcon());

        add(buildBackground(), BorderLayout.CENTER);
        pack();
        setLocationRelativeTo(null);

        JRootPane root = getRootPane();
        root.setDefaultButton(loginButton);
        loginButton.addActionListener(event -> performLogin());

        clearErrorOnEdit(usernameField);
        clearErrorOnEdit(passwordField);

        setVisible(true);
        SwingUtilities.invokeLater(usernameField::requestFocusInWindow);
    }

    /** Minimal light background that centres the login card. */
    private JPanel buildBackground() {
        JPanel background = new JPanel(new GridBagLayout());
        background.setBackground(Theme.BACKGROUND);
        background.setBorder(BorderFactory.createEmptyBorder(32, 32, 32, 32));
        background.add(buildCard());
        return background;
    }

    private RoundedPanel buildCard() {
        RoundedPanel card = new RoundedPanel(Theme.RADIUS, Theme.CARD, true);
        card.setLayout(new GridBagLayout());
        card.setBorder(BorderFactory.createEmptyBorder(34, 36, 30, 36));
        card.setPreferredSize(new Dimension(CARD_WIDTH, 512));

        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;

        // ---- Logo and brand -------------------------------------------------
        constraints.gridy = 0;
        constraints.fill = GridBagConstraints.NONE;
        constraints.anchor = GridBagConstraints.CENTER;
        constraints.insets = new Insets(0, 0, 14, 0);
        card.add(buildLogo(), constraints);

        constraints.gridy = 1;
        constraints.insets = new Insets(0, 0, 2, 0);
        card.add(centeredLabel("Blood Bank", Theme.font(Font.BOLD, 25), Theme.TEXT),
                constraints);

        constraints.gridy = 2;
        constraints.insets = new Insets(0, 0, 26, 0);
        card.add(centeredLabel("Management System", Theme.font(Font.PLAIN, 13),
                Theme.TEXT_MUTED), constraints);

        // ---- Credentials ----------------------------------------------------
        constraints.gridy = 3;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.anchor = GridBagConstraints.WEST;
        constraints.insets = new Insets(0, 0, 6, 0);
        card.add(fieldLabel("Username"), constraints);

        constraints.gridy = 4;
        constraints.insets = new Insets(0, 0, 14, 0);
        usernameField.setName("usernameField");
        usernameField.setPlaceholder("Enter your username");
        usernameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, Theme.CONTROL_HEIGHT));
        card.add(usernameField, constraints);

        constraints.gridy = 5;
        constraints.insets = new Insets(0, 0, 6, 0);
        card.add(fieldLabel("Password"), constraints);

        constraints.gridy = 6;
        constraints.insets = new Insets(0, 0, 8, 0);
        passwordField.setName("passwordField");
        passwordField.putClientProperty("JTextField.placeholderText", "Enter your password");
        passwordField.setMaximumSize(new Dimension(Integer.MAX_VALUE, Theme.CONTROL_HEIGHT));
        card.add(passwordField, constraints);

        // ---- Inline feedback ------------------------------------------------
        constraints.gridy = 7;
        constraints.insets = new Insets(0, 0, 8, 0);
        errorLabel.setFont(Theme.font(Font.PLAIN, 12));
        errorLabel.setForeground(Theme.DANGER);
        errorLabel.setPreferredSize(new Dimension(0, 18));
        errorLabel.setMinimumSize(new Dimension(0, 18));
        errorLabel.setToolTipText(null);
        card.add(errorLabel, constraints);

        // ---- Action ---------------------------------------------------------
        constraints.gridy = 8;
        constraints.insets = new Insets(0, 0, 18, 0);
        loginButton.setName("loginButton");
        loginButton.setFont(Theme.font(Font.BOLD, 14));
        loginButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, Theme.CONTROL_HEIGHT));
        card.add(loginButton, constraints);

        constraints.gridy = 9;
        constraints.insets = new Insets(0, 0, 0, 0);
        card.add(centeredLabel("Secure administrator access",
                Theme.font(Font.PLAIN, 11), Theme.TEXT_MUTED), constraints);

        return card;
    }

    private RoundedPanel buildLogo() {
        RoundedPanel logo = new RoundedPanel(Theme.RADIUS, Theme.ACCENT_SOFT, false);
        logo.setLayout(new GridBagLayout());
        logo.setPreferredSize(new Dimension(60, 60));
        logo.setMinimumSize(new Dimension(60, 60));
        logo.setMaximumSize(new Dimension(60, 60));

        JLabel glyph = new JLabel(Icons.get(Icons.INVENTORY, 30, Theme.ACCENT));
        glyph.setName("logoIcon");
        logo.add(glyph);
        return logo;
    }

    private static JLabel centeredLabel(String text, Font font, Color color) {
        JLabel label = new JLabel(text, SwingConstants.CENTER);
        label.setFont(font);
        label.setForeground(color);
        return label;
    }

    private static JLabel fieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(Font.BOLD, 12));
        label.setForeground(Theme.TEXT);
        return label;
    }

    private void clearErrorOnEdit(JTextComponent field) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                clearError();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                clearError();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                clearError();
            }
        });
    }

    private void performLogin() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());

        if (Validators.isBlank(username) || Validators.isBlank(password)) {
            showError("Enter both username and password.");
            if (Validators.isBlank(username)) {
                usernameField.requestFocusInWindow();
            } else {
                passwordField.requestFocusInWindow();
            }
            return;
        }

        clearError();
        loginButton.setEnabled(false);
        loginButton.setText("Signing in…");
        new LoginWorker(username, password).execute();
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setToolTipText(message);
    }

    private void clearError() {
        if (errorLabel.getText() != null && !errorLabel.getText().isEmpty()) {
            errorLabel.setText("");
            errorLabel.setToolTipText(null);
        }
    }

    private Image createAppIcon() {
        Icon icon = Icons.get(Icons.INVENTORY, 64, Theme.ACCENT);
        BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        icon.paintIcon(this, graphics, 0, 0);
        graphics.dispose();
        return image;
    }

    /** Database work runs off the Event Dispatch Thread so the UI stays responsive. */
    private class LoginWorker extends SwingWorker<Optional<Admin>, Void> {

        private final String username;
        private final String password;

        LoginWorker(String username, String password) {
            this.username = username;
            this.password = password;
        }

        @Override
        protected Optional<Admin> doInBackground() throws Exception {
            return AuthService.login(username, password);
        }

        @Override
        protected void done() {
            loginButton.setEnabled(true);
            loginButton.setText("Sign in");

            try {
                Optional<Admin> result = get();
                if (result.isPresent()) {
                    passwordField.setText("");
                    dispose();
                    SwingUtilities.invokeLater(() -> new MainFrame());
                } else {
                    // Clear the field first: the document listener would otherwise
                    // erase the error we are about to show.
                    passwordField.setText("");
                    showError("Invalid username or password.");
                    passwordField.requestFocusInWindow();
                }
            } catch (ExecutionException e) {
                Throwable cause = e.getCause();
                String detail = cause == null || cause.getMessage() == null
                        ? "unknown error" : cause.getMessage();
                showError("Database error: " + detail);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
