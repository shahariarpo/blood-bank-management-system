package com.bloodbank.ui.components;

import com.bloodbank.ui.theme.Icons;
import com.bloodbank.ui.theme.Theme;

import java.awt.Dimension;

/** Rounded search input with a leading icon and a comfortable minimum width. */
public class SearchField extends ModernTextField {

    private static final int MINIMUM_WIDTH = 240;
    private static final int ICON_SIZE = 16;

    public SearchField() {
        super();
        style();
    }

    public SearchField(int columns) {
        super(columns);
        style();
    }

    private void style() {
        setPlaceholder("Search…");
        putClientProperty("JTextField.leadingIcon",
                Icons.get(Icons.SEARCH, ICON_SIZE, Theme.TEXT_MUTED));
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension size = super.getPreferredSize();
        return new Dimension(Math.max(size.width, MINIMUM_WIDTH), size.height);
    }
}
