package com.bloodbank.ui.components;

import com.bloodbank.ui.theme.Theme;

import javax.swing.JTextField;
import java.awt.Dimension;
import java.awt.Font;

/** Rounded text field with FlatLaf placeholder support. */
public class ModernTextField extends JTextField {

    public ModernTextField() {
        this(16);
    }

    public ModernTextField(int columns) {
        super(columns);
        setFont(Theme.font(Font.PLAIN, 13));
        putClientProperty("JComponent.roundRect", true);
        putClientProperty("JTextField.placeholderText", "");
        setForeground(Theme.TEXT);
    }

    /** Shows grey helper text while the field is empty. */
    public void setPlaceholder(String text) {
        putClientProperty("JTextField.placeholderText", text == null ? "" : text);
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension size = super.getPreferredSize();
        return new Dimension(size.width, Math.max(size.height, Theme.CONTROL_HEIGHT));
    }
}
