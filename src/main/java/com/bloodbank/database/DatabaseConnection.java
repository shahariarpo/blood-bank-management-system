package com.bloodbank.database;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Opens JDBC connections to the local SQLite database.
 *
 * <p>A new connection is created for every call. SQLite connections are cheap,
 * and a fresh connection per operation keeps the code safe when SwingWorker
 * threads are introduced later. Callers must close the connection using
 * try-with-resources.</p>
 *
 * <p>The location defaults to {@code data/bloodbank.db} and can be overridden
 * with the {@code bloodbank.database} system property. The override is used by
 * the empty-database dashboard check so it never touches real data.</p>
 */
public final class DatabaseConnection {

    /** Optional override of the SQLite file, used by isolated console checks. */
    public static final String DATABASE_PROPERTY = "bloodbank.database";

    private static final Path DEFAULT_DATABASE_FILE =
            Paths.get("data").resolve("bloodbank.db").toAbsolutePath().normalize();

    private DatabaseConnection() {
        // Utility class - no instances.
    }

    /**
     * Returns a ready-to-use connection with SQLite foreign key enforcement ON.
     * The PRAGMA is per-connection, so it must be set every time.
     */
    public static Connection getConnection() throws SQLException {
        Path databaseFile = getDatabaseFile();
        Path directory = databaseFile.getParent();
        if (directory != null) {
            try {
                Files.createDirectories(directory);
            } catch (IOException e) {
                throw new SQLException(
                        "Could not create data directory: " + directory, e);
            }
        }

        Connection connection = DriverManager.getConnection("jdbc:sqlite:" + databaseFile);
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON;");
        } catch (SQLException e) {
            connection.close();
            throw e;
        }
        return connection;
    }

    /** Useful for showing the user where the database file lives. */
    public static Path getDatabaseFile() {
        String override = System.getProperty(DATABASE_PROPERTY);
        if (override != null && !override.isBlank()) {
            return Paths.get(override).toAbsolutePath().normalize();
        }
        return DEFAULT_DATABASE_FILE;
    }
}
