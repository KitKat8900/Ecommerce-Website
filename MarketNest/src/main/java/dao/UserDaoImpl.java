package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import javax.servlet.ServletContext;

import database.DatabaseConnection;
import model.Address;
import model.User;
import util.PasswordUtil;

public class UserDaoImpl implements UserDao {

    private static final String SELECT_USER =
        "SELECT u.*, "
            + "(SELECT COUNT(*) FROM orders o WHERE o.user_id = u.user_id) AS order_count, "
            + "(SELECT COALESCE(SUM(o.total), 0) FROM orders o WHERE o.user_id = u.user_id) AS total_spent "
            + "FROM users u ";

    private final ServletContext context;

    public UserDaoImpl(ServletContext context) {
        this.context = context;
    }

    private Address mapAddress(ResultSet rs, String prefix) throws SQLException {
        Address a = new Address();
        a.setStreet(rs.getString(prefix + "_street"));
        a.setCity(rs.getString(prefix + "_city"));
        a.setProvince(rs.getString(prefix + "_province"));
        a.setCountry(rs.getString(prefix + "_country"));
        a.setZip(rs.getString(prefix + "_zip"));
        return a;
    }

    private User mapUser(ResultSet rs) throws SQLException {
        User u = new User();
        u.setUserId(rs.getInt("user_id"));
        u.setEmail(rs.getString("email"));
        u.setFirstName(rs.getString("first_name"));
        u.setLastName(rs.getString("last_name"));
        u.setPhone(rs.getString("phone"));
        u.setRole(rs.getString("role"));
        u.setActive(rs.getInt("active") == 1);
        u.setCreatedAt(rs.getString("created_at"));
        u.setShippingAddress(mapAddress(rs, "shipping"));
        u.setBillingAddress(mapAddress(rs, "billing"));
        u.setCardHolder(rs.getString("card_holder"));
        u.setCardLast4(rs.getString("card_last4"));
        u.setCardExpiry(rs.getString("card_expiry"));
        u.setOrderCount(rs.getInt("order_count"));
        u.setTotalSpent(rs.getDouble("total_spent"));
        return u;
    }

    @Override
    public List<User> getCustomers(String search) {
        List<User> users = new ArrayList<>();
        boolean filtered = search != null && !search.trim().isEmpty();

        String sql = SELECT_USER + "WHERE u.role = 'CUSTOMER' "
            + (filtered ? "AND (u.email LIKE ? OR u.first_name LIKE ? OR u.last_name LIKE ? "
                + "OR (u.first_name || ' ' || u.last_name) LIKE ?) " : "")
            + "ORDER BY u.last_name, u.first_name";

        try (Connection conn = DatabaseConnection.getConnection(context);
             PreparedStatement ps = conn.prepareStatement(sql)) {

            if (filtered) {
                String like = "%" + search.trim() + "%";
                for (int i = 1; i <= 4; i++) {
                    ps.setString(i, like);
                }
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    users.add(mapUser(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return users;
    }

    @Override
    public User getUserById(int userId) {
        try (Connection conn = DatabaseConnection.getConnection(context);
             PreparedStatement ps = conn.prepareStatement(SELECT_USER + "WHERE u.user_id = ?")) {

            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapUser(rs);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public User authenticate(String email, String password) {
        if (email == null || password == null) {
            return null;
        }
        try (Connection conn = DatabaseConnection.getConnection(context);
             PreparedStatement ps = conn.prepareStatement(
                 SELECT_USER + "WHERE u.email = ? AND u.active = 1")) {

            ps.setString(1, email.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && PasswordUtil.verify(password, rs.getString("password_hash"))) {
                    return mapUser(rs);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public boolean updateUser(User user) {
        if (user == null) {
            return false;
        }
        String sql = "UPDATE users SET email = ?, first_name = ?, last_name = ?, phone = ?, "
            + "shipping_street = ?, shipping_city = ?, shipping_province = ?, shipping_country = ?, shipping_zip = ?, "
            + "billing_street = ?, billing_city = ?, billing_province = ?, billing_country = ?, billing_zip = ?, "
            + "card_holder = ?, card_last4 = ?, card_expiry = ? "
            + "WHERE user_id = ?";

        try (Connection conn = DatabaseConnection.getConnection(context);
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, user.getEmail());
            ps.setString(2, user.getFirstName());
            ps.setString(3, user.getLastName());
            ps.setString(4, user.getPhone());
            setAddress(ps, 5, user.getShippingAddress());
            setAddress(ps, 10, user.getBillingAddress());
            ps.setString(15, user.getCardHolder());
            ps.setString(16, user.getCardLast4());
            ps.setString(17, user.getCardExpiry());
            ps.setInt(18, user.getUserId());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    private void setAddress(PreparedStatement ps, int start, Address a) throws SQLException {
        Address addr = a == null ? new Address() : a;
        ps.setString(start, addr.getStreet());
        ps.setString(start + 1, addr.getCity());
        ps.setString(start + 2, addr.getProvince());
        ps.setString(start + 3, addr.getCountry());
        ps.setString(start + 4, addr.getZip());
    }

    @Override
    public boolean setActive(int userId, boolean active) {
        try (Connection conn = DatabaseConnection.getConnection(context);
             PreparedStatement ps = conn.prepareStatement(
                 "UPDATE users SET active = ? WHERE user_id = ? AND role = 'CUSTOMER'")) {

            ps.setInt(1, active ? 1 : 0);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public boolean emailTaken(String email, int exceptUserId) {
        try (Connection conn = DatabaseConnection.getConnection(context);
             PreparedStatement ps = conn.prepareStatement(
                 "SELECT 1 FROM users WHERE email = ? AND user_id <> ?")) {

            ps.setString(1, email);
            ps.setInt(2, exceptUserId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
}
