package com.bloodbank.ui.components;

import javax.swing.JOptionPane;
import java.awt.Component;

/** Themed confirmation prompt used before destructive actions. */
public final class ConfirmDialog {

    private ConfirmDialog() {
        // Utility class - no instances.
    }

    /** Returns true only when the user explicitly confirms. */
    public static boolean confirm(Component parent, String title, String message) {
        Object[] options = {"Cancel", "Confirm"};
        int choice = JOptionPane.showOptionDialog(parent, message, title,
                JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE,
                null, options, options[1]);
        return choice == 1;
    }
}
