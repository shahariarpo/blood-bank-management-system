package com.bloodbank.ui.components;

import com.bloodbank.ui.theme.Theme;

import javax.swing.JPasswordField;
import java.awt.Dimension;
import java.awt.Font;

/** Rounded password field with the FlatLaf reveal button enabled. */
public class ModernPasswordField extends JPasswordField {

    public ModernPasswordField() {
        this(16);
    }

    public ModernPasswordField(int columns) {
        super(columns);
        setFont(Theme.font(Font.PLAIN, 13));
        putClientProperty("JComponent.roundRect", true);
        putClientProperty("JPasswordField.showRevealButton", true);
        setForeground(Theme.TEXT);
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension size = super.getPreferredSize();
        return new Dimension(size.width, Math.max(size.height, Theme.CONTROL_HEIGHT));
    }
}
