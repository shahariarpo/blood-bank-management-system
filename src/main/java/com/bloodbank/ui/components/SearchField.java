package com.bloodbank.ui.components;

import java.awt.Dimension;

/** Rounded search input with a placeholder and a comfortable minimum width. */
public class SearchField extends ModernTextField {

    private static final int MINIMUM_WIDTH = 240;

    public SearchField() {
        super();
        setPlaceholder("Search…");
    }

    public SearchField(int columns) {
        super(columns);
        setPlaceholder("Search…");
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension size = super.getPreferredSize();
        return new Dimension(Math.max(size.width, MINIMUM_WIDTH), size.height);
    }
}
