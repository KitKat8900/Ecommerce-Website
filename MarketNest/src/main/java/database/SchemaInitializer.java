package database;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import javax.servlet.ServletContext;
import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;

import util.PasswordUtil;

// runs once on startup: makes sure the db file and the shared tables exist
public class SchemaInitializer implements ServletContextListener {

    private static final String[] TABLES = {
        "CREATE TABLE IF NOT EXISTS users ("
            + "user_id INTEGER PRIMARY KEY AUTOINCREMENT,"
            + "email TEXT NOT NULL UNIQUE COLLATE NOCASE,"
            + "password_hash TEXT NOT NULL,"
            + "first_name TEXT NOT NULL,"
            + "last_name TEXT NOT NULL,"
            + "phone TEXT,"
            + "role TEXT NOT NULL DEFAULT 'CUSTOMER',"
            + "active INTEGER NOT NULL DEFAULT 1,"
            + "shipping_street TEXT, shipping_city TEXT, shipping_province TEXT,"
            + "shipping_country TEXT, shipping_zip TEXT,"
            + "billing_street TEXT, billing_city TEXT, billing_province TEXT,"
            + "billing_country TEXT, billing_zip TEXT,"
            + "card_holder TEXT, card_last4 TEXT, card_expiry TEXT,"
            + "created_at TEXT DEFAULT CURRENT_TIMESTAMP)",

        "CREATE TABLE IF NOT EXISTS orders ("
            + "order_id INTEGER PRIMARY KEY AUTOINCREMENT,"
            + "user_id INTEGER NOT NULL REFERENCES users(user_id),"
            + "order_date TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,"
            + "status TEXT NOT NULL DEFAULT 'PLACED',"
            + "total REAL NOT NULL,"
            + "shipping_address TEXT,"
            + "billing_address TEXT, payment_reference TEXT)",

        // name and price are copied so history survives product edits
        "CREATE TABLE IF NOT EXISTS order_items ("
            + "order_id INTEGER NOT NULL REFERENCES orders(order_id) ON DELETE CASCADE,"
            + "product_id INTEGER NOT NULL REFERENCES products(product_id),"
            + "product_name TEXT NOT NULL,"
            + "quantity INTEGER NOT NULL CHECK (quantity > 0),"
            + "unit_price REAL NOT NULL,"
            + "PRIMARY KEY (order_id, product_id))",

        // no fk on product_id so history is kept after a product is removed
        "CREATE TABLE IF NOT EXISTS inventory_log ("
            + "log_id INTEGER PRIMARY KEY AUTOINCREMENT,"
            + "product_id INTEGER NOT NULL,"
            + "product_name TEXT,"
            + "change INTEGER NOT NULL,"
            + "quantity_after INTEGER NOT NULL,"
            + "reason TEXT,"
            + "changed_at TEXT DEFAULT CURRENT_TIMESTAMP)",

        "CREATE INDEX IF NOT EXISTS idx_orders_user ON orders(user_id)",
        "CREATE INDEX IF NOT EXISTS idx_orders_date ON orders(order_date)",
        "CREATE INDEX IF NOT EXISTS idx_items_product ON order_items(product_id)"
    };

    @Override
    public void contextInitialized(ServletContextEvent event) {
        ServletContext context = event.getServletContext();
        try {
            copyBundledDbIfMissing(context);
            try (Connection conn = DatabaseConnection.getConnection(context)) {
                try (Statement st = conn.createStatement()) {
                    for (String sql : TABLES) {
                        st.execute(sql);
                    }
                }
                ensurePaymentReference(conn);
                seedAdmin(conn);
                if (!"false".equalsIgnoreCase(env("SEED_DEMO_DATA"))) {
                    seedDemoData(conn);
                }
            }
        } catch (SQLException | IOException e) {
            throw new IllegalStateException("database setup failed", e);
        }
    }

    private static void ensurePaymentReference(Connection conn) throws SQLException {
        boolean present = false;
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery("PRAGMA table_info(orders)")) {
            while (rs.next()) if ("payment_reference".equals(rs.getString("name"))) present = true;
        }
        if (!present) try (Statement st = conn.createStatement()) {
            st.execute("ALTER TABLE orders ADD COLUMN payment_reference TEXT");
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
    }

    // first run with MARKETNEST_DB set: start from the bundled product catalogue
    private void copyBundledDbIfMissing(ServletContext context)
            throws SQLException, IOException {
        Path target = DatabaseConnection.resolvePath(context);
        if (Files.exists(target)) {
            return;
        }
        if (target.getParent() != null) {
            Files.createDirectories(target.getParent());
        }
        try (InputStream in = context.getResourceAsStream(DatabaseConnection.BUNDLED_DB)) {
            if (in == null) {
                throw new IOException("bundled database missing");
            }
            Files.copy(in, target);
        }
    }

    private void seedAdmin(Connection conn) throws SQLException {
        if (count(conn, "SELECT COUNT(*) FROM users WHERE role = 'ADMIN'") > 0) {
            return;
        }
        String email = envOr("ADMIN_EMAIL", "admin@marketnest.com");
        String password = env("ADMIN_PASSWORD");
        if (password == null || password.isEmpty()) {
            password = "admin123";
            System.out.println("ADMIN_PASSWORD not set, using default admin password");
        }
        insertUser(conn, email, password, "Store", "Admin", "ADMIN", null);
    }

    // a few customers and orders so the admin pages have something to show
    private void seedDemoData(Connection conn) throws SQLException {
        if (count(conn, "SELECT COUNT(*) FROM users WHERE role = 'CUSTOMER'") > 0
                || count(conn, "SELECT COUNT(*) FROM orders") > 0) {
            return;
        }

        List<double[]> products = new ArrayList<>();
        List<String> names = new ArrayList<>();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(
                 "SELECT product_id, name, price FROM products ORDER BY product_id LIMIT 6")) {
            while (rs.next()) {
                products.add(new double[] { rs.getInt(1), rs.getDouble(3) });
                names.add(rs.getString(2));
            }
        }
        if (products.size() < 3) {
            return;
        }

        String[][] customers = {
            { "jane.doe@example.com", "Jane", "Doe", "567 Yonge St", "Toronto", "ON", "M4Y 1Z2" },
            { "sam.lee@example.com", "Sam", "Lee", "945 Avenue Rd", "Toronto", "ON", "M5P 2K6" },
            { "priya.patel@example.com", "Priya", "Patel", "189 Keele St", "North York", "ON", "M3J 1P3" }
        };

        // {customer index, days ago, product index, qty, product index, qty}
        int[][] orders = {
            { 0, 21, 0, 1, 2, 1 },
            { 1, 14, 1, 1, 3, 2 },
            { 2, 9, 4, 1, 2, 2 },
            { 0, 5, 5, 3, 3, 1 },
            { 1, 2, 2, 1, 4, 1 },
            { 2, 0, 0, 1, 5, 2 }
        };

        boolean autoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);
        try {
            long[] ids = new long[customers.length];
            for (int i = 0; i < customers.length; i++) {
                ids[i] = insertUser(conn, customers[i][0], "password123",
                    customers[i][1], customers[i][2], "CUSTOMER", customers[i]);
            }
            for (int[] o : orders) {
                String[] c = customers[o[0]];
                String address = c[3] + ", " + c[4] + ", " + c[5] + " " + c[6] + ", Canada";
                int[][] lines = { { o[2], o[3] }, { o[4], o[5] } };
                double total = 0;
                for (int[] line : lines) {
                    total += products.get(line[0])[1] * line[1];
                }
                long orderId;
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO orders (user_id, order_date, total, shipping_address, billing_address) "
                            + "VALUES (?, datetime('now', ?), ?, ?, ?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    ps.setLong(1, ids[o[0]]);
                    ps.setString(2, "-" + o[1] + " days");
                    ps.setDouble(3, Math.round(total * 100) / 100.0);
                    ps.setString(4, address);
                    ps.setString(5, address);
                    ps.executeUpdate();
                    orderId = generatedKey(ps);
                }
                for (int[] line : lines) {
                    try (PreparedStatement ps = conn.prepareStatement(
                            "INSERT INTO order_items (order_id, product_id, product_name, quantity, unit_price) "
                                + "VALUES (?, ?, ?, ?, ?)")) {
                        ps.setLong(1, orderId);
                        ps.setInt(2, (int) products.get(line[0])[0]);
                        ps.setString(3, names.get(line[0]));
                        ps.setInt(4, line[1]);
                        ps.setDouble(5, products.get(line[0])[1]);
                        ps.executeUpdate();
                    }
                }
            }
            conn.commit();
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(autoCommit);
        }
    }

    private long insertUser(Connection conn, String email, String password,
            String first, String last, String role, String[] address) throws SQLException {
        String sql = "INSERT INTO users (email, password_hash, first_name, last_name, role, "
            + "shipping_street, shipping_city, shipping_province, shipping_country, shipping_zip, "
            + "billing_street, billing_city, billing_province, billing_country, billing_zip) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, email);
            ps.setString(2, PasswordUtil.hash(password));
            ps.setString(3, first);
            ps.setString(4, last);
            ps.setString(5, role);
            for (int i = 0; i < 2; i++) {
                int base = 6 + i * 5;
                ps.setString(base, address == null ? null : address[3]);
                ps.setString(base + 1, address == null ? null : address[4]);
                ps.setString(base + 2, address == null ? null : address[5]);
                ps.setString(base + 3, address == null ? null : "Canada");
                ps.setString(base + 4, address == null ? null : address[6]);
            }
            ps.executeUpdate();
            return generatedKey(ps);
        }
    }

    private static long generatedKey(PreparedStatement ps) throws SQLException {
        try (ResultSet keys = ps.getGeneratedKeys()) {
            if (keys.next()) {
                return keys.getLong(1);
            }
        }
        throw new SQLException("no generated key returned");
    }

    private static int count(Connection conn, String sql) throws SQLException {
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private static String env(String name) {
        String value = System.getenv(name);
        return value == null ? System.getProperty(name) : value;
    }

    private static String envOr(String name, String fallback) {
        String value = env(name);
        return value == null || value.trim().isEmpty() ? fallback : value.trim();
    }
}
