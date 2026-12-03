package com.bloodbank.ui.theme;

import com.formdev.flatlaf.extras.FlatSVGIcon;

import javax.swing.Icon;
import java.awt.Color;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Loads the Lucide SVG icons bundled in {@code src/main/resources/icons}.
 *
 * <p>Icons are rendered by FlatLaf's {@link FlatSVGIcon}, so they stay crisp at any
 * size and follow the shared palette. Instances are cached per name/size/colour
 * because the same icon is reused by navigation, tables and dialogs.</p>
 */
public final class Icons {

    // Navigation and action names required by AGENT.md section 3.
    public static final String DASHBOARD = "layout-dashboard";
    public static final String DONORS = "users";
    public static final String DONATIONS = "heart-pulse";
    public static final String INVENTORY = "droplets";
    public static final String PATIENTS = "user-round";
    public static final String REQUESTS = "clipboard-list";
    public static final String REPORTS = "chart-no-axes-combined";
    public static final String ADD = "plus";
    public static final String SEARCH = "search";
    public static final String EDIT = "pencil";
    public static final String DELETE = "trash-2";
    public static final String SETTINGS = "settings";
    public static final String LOGOUT = "log-out";
    public static final String NOTIFICATIONS = "bell";
    public static final String CALENDAR = "calendar-days";
    public static final String REFRESH = "refresh-cw";
    public static final String DONORS_ROUND = "users-round";
    public static final String PACKAGE = "package";
    public static final String ALERT_TRIANGLE = "triangle-alert";
    public static final String CALENDAR_X = "calendar-x";
    public static final String ALERT_CIRCLE = "alert-circle";
    public static final String CLOCK = "clock";
    public static final String RECENT_DONATIONS = "heart-handshake";
    public static final String RECENT_REQUESTS = "file-text";
    public static final String ARROW_RIGHT = "arrow-right";

    public static final int DEFAULT_SIZE = 18;

    private static final List<String> NAMES = List.of(
            DASHBOARD, DONORS, DONATIONS, INVENTORY, PATIENTS, REQUESTS, REPORTS,
            ADD, SEARCH, EDIT, DELETE, SETTINGS, LOGOUT, NOTIFICATIONS, CALENDAR,
            REFRESH, DONORS_ROUND, PACKAGE, ALERT_TRIANGLE, CALENDAR_X,
            ALERT_CIRCLE, CLOCK, RECENT_DONATIONS, RECENT_REQUESTS, ARROW_RIGHT);

    private static final Map<String, Icon> CACHE = new ConcurrentHashMap<>();

    private Icons() {
        // Utility class - no instances.
    }

    /** Returns the icon at the default size in the muted text colour. */
    public static Icon get(String name) {
        return get(name, DEFAULT_SIZE, Theme.TEXT_MUTED);
    }

    /** Returns the icon at the given size in the muted text colour. */
    public static Icon get(String name, int size) {
        return get(name, size, Theme.TEXT_MUTED);
    }

    /**
     * Returns the icon at the given size, recoloured to {@code color}.
     *
     * @throws IllegalArgumentException if no bundled SVG has that name
     */
    public static Icon get(String name, int size, Color color) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Icon name is required.");
        }
        if (size <= 0) {
            throw new IllegalArgumentException("Icon size must be positive.");
        }
        String key = name.toLowerCase(Locale.ROOT) + '@' + size
                + '#' + Integer.toHexString(color.getRGB());
        return CACHE.computeIfAbsent(key, ignored -> load(name, size, color));
    }

    /** All icon names bundled with the application. */
    public static List<String> names() {
        return NAMES;
    }

    private static Icon load(String name, int size, Color color) {
        String resource = "icons/" + name + ".svg";
        if (Icons.class.getClassLoader().getResource(resource) == null) {
            throw new IllegalArgumentException("Unknown icon: " + name);
        }
        FlatSVGIcon icon = new FlatSVGIcon(resource, size, size);
        icon.setColorFilter(new FlatSVGIcon.ColorFilter(original -> color));
        return icon;
    }
}
