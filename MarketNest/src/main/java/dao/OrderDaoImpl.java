package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.ServletContext;

import database.DatabaseConnection;
import model.Order;
import model.OrderItem;

public class OrderDaoImpl implements OrderDao {

    private static final String SELECT_ORDER =
        "SELECT o.*, u.first_name || ' ' || u.last_name AS customer_name, u.email AS customer_email, "
            + "(SELECT COALESCE(SUM(i.quantity), 0) FROM order_items i WHERE i.order_id = o.order_id) AS item_count "
            + "FROM orders o LEFT JOIN users u ON u.user_id = o.user_id ";

    private final ServletContext context;

    public OrderDaoImpl(ServletContext context) {
        this.context = context;
    }

    private Order mapOrder(ResultSet rs) throws SQLException {
        Order o = new Order();
        o.setOrderId(rs.getInt("order_id"));
        o.setUserId(rs.getInt("user_id"));
        o.setCustomerName(rs.getString("customer_name"));
        o.setCustomerEmail(rs.getString("customer_email"));
        o.setOrderDate(rs.getString("order_date"));
        o.setStatus(rs.getString("status"));
        o.setTotal(rs.getDouble("total"));
        o.setItemCount(rs.getInt("item_count"));
        o.setShippingAddress(rs.getString("shipping_address"));
        o.setBillingAddress(rs.getString("billing_address"));
        return o;
    }

    @Override
    public List<Order> getOrders(Integer userId, Integer productId, String fromDate, String toDate) {
        List<Order> orders = new ArrayList<>();
        List<Object> params = new ArrayList<>();
        StringBuilder sql = new StringBuilder(SELECT_ORDER).append("WHERE 1 = 1 ");

        if (userId != null) {
            sql.append("AND o.user_id = ? ");
            params.add(userId);
        }
        if (productId != null) {
            sql.append("AND EXISTS (SELECT 1 FROM order_items i WHERE i.order_id = o.order_id AND i.product_id = ?) ");
            params.add(productId);
        }
        if (fromDate != null) {
            sql.append("AND date(o.order_date) >= date(?) ");
            params.add(fromDate);
        }
        if (toDate != null) {
            sql.append("AND date(o.order_date) <= date(?) ");
            params.add(toDate);
        }
        sql.append("ORDER BY o.order_date DESC, o.order_id DESC");

        try (Connection conn = DatabaseConnection.getConnection(context);
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    orders.add(mapOrder(rs));
                }
            }
            for (Order o : orders) {
                o.setItems(loadItems(conn, o.getOrderId()));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return orders;
    }

    @Override
    public Order getOrderById(int orderId) {
        try (Connection conn = DatabaseConnection.getConnection(context);
             PreparedStatement ps = conn.prepareStatement(SELECT_ORDER + "WHERE o.order_id = ?")) {

            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Order o = mapOrder(rs);
                    o.setItems(loadItems(conn, orderId));
                    return o;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    private List<OrderItem> loadItems(Connection conn, int orderId) throws SQLException {
        List<OrderItem> items = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT * FROM order_items WHERE order_id = ? ORDER BY product_name")) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    OrderItem item = new OrderItem();
                    item.setProductId(rs.getInt("product_id"));
                    item.setProductName(rs.getString("product_name"));
                    item.setQuantity(rs.getInt("quantity"));
                    item.setUnitPrice(rs.getDouble("unit_price"));
                    items.add(item);
                }
            }
        }
        return items;
    }

    @Override
    public Map<String, Object> getSalesSummary() {
        Map<String, Object> summary = new LinkedHashMap<>();

        try (Connection conn = DatabaseConnection.getConnection(context);
             Statement st = conn.createStatement()) {

            try (ResultSet rs = st.executeQuery(
                    "SELECT COUNT(*), COALESCE(SUM(total), 0) FROM orders")) {
                rs.next();
                summary.put("orderCount", rs.getInt(1));
                summary.put("totalRevenue", round(rs.getDouble(2)));
            }
            try (ResultSet rs = st.executeQuery(
                    "SELECT COALESCE(SUM(quantity), 0) FROM order_items")) {
                rs.next();
                summary.put("unitsSold", rs.getInt(1));
            }
            try (ResultSet rs = st.executeQuery(
                    "SELECT COUNT(*) FROM users WHERE role = 'CUSTOMER'")) {
                rs.next();
                summary.put("customerCount", rs.getInt(1));
            }
            try (ResultSet rs = st.executeQuery(
                    "SELECT COUNT(*), COALESCE(SUM(CASE WHEN quantity <= 5 THEN 1 ELSE 0 END), 0) FROM products")) {
                rs.next();
                summary.put("productCount", rs.getInt(1));
                summary.put("lowStockCount", rs.getInt(2));
            }

            List<Map<String, Object>> top = new ArrayList<>();
            try (ResultSet rs = st.executeQuery(
                    "SELECT product_id, product_name, SUM(quantity) AS units, "
                        + "SUM(quantity * unit_price) AS revenue FROM order_items "
                        + "GROUP BY product_id ORDER BY revenue DESC LIMIT 5")) {
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("productId", rs.getInt("product_id"));
                    row.put("productName", rs.getString("product_name"));
                    row.put("units", rs.getInt("units"));
                    row.put("revenue", round(rs.getDouble("revenue")));
                    top.add(row);
                }
            }
            summary.put("topProducts", top);

            List<Map<String, Object>> daily = new ArrayList<>();
            try (ResultSet rs = st.executeQuery(
                    "SELECT date(order_date) AS day, COUNT(*) AS orders, SUM(total) AS revenue "
                        + "FROM orders WHERE date(order_date) >= date('now', '-29 days') "
                        + "GROUP BY day ORDER BY day")) {
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("day", rs.getString("day"));
                    row.put("orders", rs.getInt("orders"));
                    row.put("revenue", round(rs.getDouble("revenue")));
                    daily.add(row);
                }
            }
            summary.put("revenueByDay", daily);
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return summary;
    }

    @Override
    public int countOrdersForProduct(int productId) {
        try (Connection conn = DatabaseConnection.getConnection(context);
             PreparedStatement ps = conn.prepareStatement(
                 "SELECT COUNT(*) FROM order_items WHERE product_id = ?")) {

            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    private static double round(double value) {
        return Math.round(value * 100) / 100.0;
    }
}
