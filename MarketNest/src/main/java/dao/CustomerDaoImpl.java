package dao;

import java.sql.*;
import javax.servlet.ServletContext;
import database.DatabaseConnection;
import model.Customer;
import model.BillingDetails;
import util.PasswordUtil;

public class CustomerDaoImpl implements CustomerDao {
    private final ServletContext context;
    // Run password verification even when an email does not exist.
    private static final String DUMMY_HASH = PasswordUtil.hash("not-a-real-account");

    public CustomerDaoImpl(ServletContext context) { this.context = context; }

    @Override
    public boolean register(String firstName, String lastName, String email,
                            String passwordHash) throws SQLException {
        return registerWithBilling(firstName, lastName, email, passwordHash, null);
    }

    public boolean registerWithBilling(String firstName, String lastName, String email,
                                       String passwordHash, BillingDetails details) throws SQLException {
        if (details != null && !details.valid()) throw new IllegalArgumentException("Invalid billing details");
        String sql = "INSERT INTO users(first_name,last_name,email,password_hash) "
                   + "VALUES(?,?,?,?) ON CONFLICT(email) DO NOTHING";
        try (Connection conn = DatabaseConnection.getConnection(context)) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    stmt.setString(1, firstName); stmt.setString(2, lastName);
                    stmt.setString(3, email); stmt.setString(4, passwordHash);
                    if (stmt.executeUpdate() != 1) { conn.rollback(); return false; }
                }
                if (details != null) {
                    int id;
                    try (PreparedStatement stmt = conn.prepareStatement("SELECT user_id FROM users WHERE email=?")) {
                        stmt.setString(1, email);
                        try (ResultSet rs = stmt.executeQuery()) {
                            if (!rs.next()) throw new SQLException("New customer missing");
                            id = rs.getInt(1);
                        }
                    }
                    new BillingDao(context).saveWithinTransaction(conn, id, details);
                }
                conn.commit(); return true;
            } catch (SQLException | RuntimeException e) { conn.rollback(); throw e; }
        }
    }

    @Override
    public Customer authenticate(String email, String password) throws SQLException {
        Customer customer = null;
        String hash = DUMMY_HASH;
        String sql = "SELECT * FROM users WHERE email = ? AND role='CUSTOMER' AND active=1";
        try (Connection conn = DatabaseConnection.getConnection(context);
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, email);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    customer = map(rs);
                    hash = rs.getString("password_hash");
                }
            }
        }
        return PasswordUtil.verify(password, hash) ? customer : null;
    }

    @Override
    public Customer findById(int customerId) throws SQLException {
        String sql = "SELECT user_id,first_name,last_name,email,phone,role "
                   + "FROM users WHERE user_id = ? AND role='CUSTOMER' AND active=1";
        try (Connection conn = DatabaseConnection.getConnection(context);
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, customerId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    @Override
    public boolean updateProfile(int customerId, String firstName, String lastName,
                                 String email, String phone) throws SQLException {
        // The UNIQUE email constraint also protects concurrent updates.
        String sql = "UPDATE OR IGNORE users SET first_name=?, last_name=?, "
                   + "email=?, phone=? WHERE user_id=? AND role='CUSTOMER' AND active=1";
        try (Connection conn = DatabaseConnection.getConnection(context);
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, firstName);
            stmt.setString(2, lastName);
            stmt.setString(3, email);
            stmt.setString(4, phone);
            stmt.setInt(5, customerId);
            return stmt.executeUpdate() == 1;
        }
    }

    private Customer map(ResultSet rs) throws SQLException {
        return new Customer(rs.getInt("user_id"), rs.getString("first_name"),
                rs.getString("last_name"), rs.getString("email"),
                rs.getString("phone"), rs.getString("role"));
    }
}
