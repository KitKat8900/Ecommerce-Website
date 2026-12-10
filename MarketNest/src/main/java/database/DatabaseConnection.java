
package database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import javax.servlet.ServletContext;

public class DatabaseConnection {

    // bundled copy, kept under WEB-INF so it is never served as a static file
    public static final String BUNDLED_DB = "/WEB-INF/marketnest.db";

    // set to keep the database outside the deployed app (e.g. a docker volume)
    public static final String DB_PATH_ENV = "MARKETNEST_DB";

    public static Connection getConnection(ServletContext context)
            throws SQLException {

        Path dbPath = resolvePath(context);

        if (!Files.isRegularFile(dbPath)) {
            throw new SQLException("Database file not found: " + dbPath);
        }

        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new SQLException("SQLite JDBC driver not found.", e);
        }

        Connection conn = DriverManager.getConnection("jdbc:sqlite:" + dbPath);

        try (Statement st = conn.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
            st.execute("PRAGMA busy_timeout = 5000");
        }

        return conn;
    }

    public static Path resolvePath(ServletContext context)
            throws SQLException {

        String configured = System.getenv(DB_PATH_ENV);

        if (configured == null || configured.trim().isEmpty()) {
            configured = System.getProperty("marketnest.db");
        }

        if (configured != null && !configured.trim().isEmpty()) {
            return Paths.get(configured.trim());
        }

        String dbLocation = context.getRealPath(BUNDLED_DB);

        if (dbLocation == null) {
            throw new SQLException("Could not resolve database path.");
        }

        return Paths.get(dbLocation);
    }
}
