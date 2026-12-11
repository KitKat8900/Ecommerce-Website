package database;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

import javax.servlet.ServletContext;

public class DatabaseConnection {

    // location of the bundled template database inside the webapp
    public static final String BUNDLED_DB = "/WEB-INF/marketnest.db";

    public static Path resolvePath(ServletContext context) throws SQLException {
        String location = System.getenv("MARKETNEST_DB_PATH");
        if (location == null || location.trim().isEmpty()) {
            location = System.getenv("MARKETNEST_DB");
        }
        if (location == null || location.trim().isEmpty()) {
            location = context.getRealPath(BUNDLED_DB);   // fallback: bundled copy
        }
        if (location == null) {
            throw new SQLException("Could not resolve database path. Set MARKETNEST_DB_PATH.");
        }
        return Paths.get(location.trim());
    }

    public static Connection getConnection(ServletContext context) throws SQLException {
        Path dbPath = resolvePath(context);
        if (!Files.isRegularFile(dbPath)) {
            throw new SQLException("Database file not found: " + dbPath);
        }
        System.out.println("Connecting to database: " + dbPath);
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new SQLException("SQLite JDBC driver not found.", e);
        }
        return DriverManager.getConnection("jdbc:sqlite:" + dbPath);
    }
}