package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import javax.servlet.ServletContext;

import database.DatabaseConnection;
import model.InventoryChange;

public class InventoryLogDaoImpl implements InventoryLogDao {

    private final ServletContext context;

    public InventoryLogDaoImpl(ServletContext context) {
        this.context = context;
    }

    @Override
    public boolean log(int productId, String productName, int change, int quantityAfter, String reason) {
        String sql = "INSERT INTO inventory_log (product_id, product_name, change, quantity_after, reason) "
            + "VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection(context);
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, productId);
            ps.setString(2, productName);
            ps.setInt(3, change);
            ps.setInt(4, quantityAfter);
            ps.setString(5, reason);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public List<InventoryChange> getHistory(Integer productId, int limit) {
        List<InventoryChange> history = new ArrayList<>();
        String sql = "SELECT * FROM inventory_log "
            + (productId != null ? "WHERE product_id = ? " : "")
            + "ORDER BY changed_at DESC, log_id DESC LIMIT ?";

        try (Connection conn = DatabaseConnection.getConnection(context);
             PreparedStatement ps = conn.prepareStatement(sql)) {

            int i = 1;
            if (productId != null) {
                ps.setInt(i++, productId);
            }
            ps.setInt(i, limit);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    InventoryChange c = new InventoryChange();
                    c.setLogId(rs.getInt("log_id"));
                    c.setProductId(rs.getInt("product_id"));
                    c.setProductName(rs.getString("product_name"));
                    c.setChange(rs.getInt("change"));
                    c.setQuantityAfter(rs.getInt("quantity_after"));
                    c.setReason(rs.getString("reason"));
                    c.setChangedAt(rs.getString("changed_at"));
                    history.add(c);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return history;
    }
}
