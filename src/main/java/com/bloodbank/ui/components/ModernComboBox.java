package com.bloodbank.ui.components;

import com.bloodbank.ui.theme.Theme;

import javax.swing.JComboBox;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;

/** Rounded combo box with the shared font and control height. */
public class ModernComboBox<E> extends JComboBox<E> {

    public ModernComboBox() {
        super();
        style();
    }

    public ModernComboBox(E[] items) {
        super(items);
        style();
    }

    private void style() {
        setFont(Theme.font(Font.PLAIN, 13));
        setBackground(Color.WHITE);
        setForeground(Theme.TEXT);
        putClientProperty("JComponent.roundRect", true);
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension size = super.getPreferredSize();
        return new Dimension(size.width, Math.max(size.height, Theme.CONTROL_HEIGHT));
    }
}
