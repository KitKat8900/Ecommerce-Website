
package database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import javax.servlet.ServletContext;

public class DatabaseConnection {

    public static Connection getConnection(ServletContext context)
            throws SQLException {

        String dbLocation = context.getRealPath("/marketnest.db");

        if (dbLocation == null) {
            throw new SQLException("Could not resolve database path.");
        }

        Path dbPath = Paths.get(dbLocation);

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
