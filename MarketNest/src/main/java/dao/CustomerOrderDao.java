package dao;

import database.DatabaseConnection;
import model.BillingDetails;
import model.BillingDetails.Address;
import util.PaymentSimulator;
import javax.servlet.ServletContext;
import java.sql.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

public class CustomerOrderDao {
    private final ServletContext context;
    public CustomerOrderDao(ServletContext context) { this.context = context; }
    public static class Rejected extends Exception {
        public final int status;
        public Rejected(int status, String message) { super(message); this.status = status; }
    }
    private static class Line {
        int id, quantity; String name; long cents;
        Line(int id, int quantity, String name, long cents) { this.id=id; this.quantity=quantity; this.name=name; this.cents=cents; }
    }
    private static String address(Address a) {
        return a.street.trim()+", "+a.city.trim()+", "+a.province.trim()+", "+a.postalCode.trim()+", "+a.country.trim();
    }
    private static BigDecimal money(long cents) { return BigDecimal.valueOf(cents, 2); }
    /** Checkout: read actual prices, authorize, store order and reduce inventory atomically. */
    public long place(int customerId, Map<Integer,Integer> cart, BillingDetails details, long expectedCents) throws SQLException, Rejected {
        if (cart.isEmpty()) throw new Rejected(409,"Your cart is empty.");
        if (details == null || !details.valid()) throw new Rejected(400,"Enter valid shipping and billing details and an unexpired demo payment profile.");
        try (Connection c = DatabaseConnection.getConnection(context)) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement s=c.prepareStatement("SELECT user_id FROM users WHERE user_id=? AND active=1 AND role='CUSTOMER'")) {
                    s.setInt(1,customerId); try(ResultSet r=s.executeQuery()) { if(!r.next()) throw new Rejected(401,"Please sign in."); }
                }
                List<Line> lines=new ArrayList<>(); long total=0;
                try (PreparedStatement s=c.prepareStatement("SELECT name,price,quantity FROM products WHERE product_id=?")) {
                    for (Map.Entry<Integer,Integer> entry:cart.entrySet()) {
                        int id=entry.getKey(), qty=entry.getValue(); s.setInt(1,id);
                        try(ResultSet r=s.executeQuery()) {
                            if(!r.next() || qty<=0 || r.getInt("quantity")<qty) throw new Rejected(409,"A product is unavailable or has insufficient stock. Review your cart.");
                            long cents=BigDecimal.valueOf(r.getDouble("price")).setScale(2,RoundingMode.HALF_UP).movePointRight(2).longValueExact();
                            if(cents<0) throw new Rejected(409,"Invalid product price. Review your cart.");
                            lines.add(new Line(id,qty,r.getString("name"),cents)); total=Math.addExact(total,Math.multiplyExact(cents,qty));
                        }
                    }
                }
                if(total!=expectedCents) throw new Rejected(409,"The cart total has changed. Return to the cart and review the updated price.");
                String reference=PaymentSimulator.authorize(details.payment);
                if(reference==null) throw new Rejected(402,"Credit Card Authorization Failed.");
                long orderId;
                try(PreparedStatement s=c.prepareStatement("INSERT INTO orders(user_id,total,status,shipping_address,billing_address,payment_reference) VALUES(?,?,'PAID',?,?,?)")) {
                    s.setInt(1,customerId); s.setBigDecimal(2,money(total)); s.setString(3,address(details.shipping)); s.setString(4,address(details.billing)); s.setString(5,reference); s.executeUpdate();
                }
                try(Statement s=c.createStatement(); ResultSet r=s.executeQuery("SELECT last_insert_rowid()")) { if(!r.next()) throw new SQLException("Missing order ID"); orderId=r.getLong(1); }
                try(PreparedStatement stock=c.prepareStatement("UPDATE products SET quantity=quantity-? WHERE product_id=? AND quantity>=?");
                    PreparedStatement item=c.prepareStatement("INSERT INTO order_items(order_id,product_id,product_name,quantity,unit_price) VALUES(?,?,?,?,?)")) {
                    for(Line l:lines) {
                        stock.setInt(1,l.quantity); stock.setInt(2,l.id); stock.setInt(3,l.quantity);
                        if(stock.executeUpdate()!=1) throw new Rejected(409,"Stock changed. Review your cart.");
                        item.setLong(1,orderId); item.setInt(2,l.id); item.setString(3,l.name); item.setInt(4,l.quantity); item.setBigDecimal(5,money(l.cents)); item.executeUpdate();
                        try (PreparedStatement log=c.prepareStatement("INSERT INTO inventory_log(product_id,product_name,change,quantity_after,reason) SELECT product_id,name,?,quantity,? FROM products WHERE product_id=?")) {
                            log.setInt(1,-l.quantity); log.setString(2,"Checkout order #"+orderId); log.setInt(3,l.id);
                            if(log.executeUpdate()!=1) throw new SQLException("Inventory history missing");
                        }
                    }
                }
                c.commit(); return orderId;
            } catch(SQLException | Rejected | RuntimeException e) { c.rollback(); throw e; }
        }
    }
    /** List only the signed-in customer's orders, newest first. */
    public List<Map<String,Object>> list(int customerId) throws SQLException {
        String sql = "SELECT o.order_id, o.order_date, o.status, o.total, "
                + "(SELECT COALESCE(SUM(i.quantity),0) FROM order_items i "
                + "WHERE i.order_id=o.order_id) AS item_count "
                + "FROM orders o WHERE o.user_id=? AND EXISTS (SELECT 1 FROM users u WHERE u.user_id=o.user_id AND u.active=1 AND u.role='CUSTOMER') "
                + "ORDER BY o.order_date DESC, o.order_id DESC";
        List<Map<String,Object>> orders = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection(context);
             PreparedStatement s = c.prepareStatement(sql)) {
            s.setInt(1, customerId);
            try (ResultSet r = s.executeQuery()) {
                while (r.next()) {
                    Map<String,Object> order = new LinkedHashMap<>();
                    order.put("orderId", r.getLong("order_id"));
                    order.put("orderDate", r.getString("order_date"));
                    order.put("status", r.getString("status"));
                    order.put("total", r.getBigDecimal("total").setScale(2,RoundingMode.HALF_UP));
                    order.put("itemCount", r.getLong("item_count"));
                    orders.add(order);
                }
            }
        }
        return orders;
    }

    /** Retrieve one order, restricted to its owner. Prices and addresses are snapshots. */
    public Map<String,Object> find(int customerId,long orderId) throws SQLException {
        try(Connection c=DatabaseConnection.getConnection(context)) {
            Map<String,Object> order=new LinkedHashMap<>();
            try(PreparedStatement s=c.prepareStatement("SELECT * FROM orders WHERE order_id=? AND user_id=? AND EXISTS (SELECT 1 FROM users u WHERE u.user_id=orders.user_id AND u.active=1 AND u.role='CUSTOMER')")) {
                s.setLong(1,orderId); s.setInt(2,customerId);
                try(ResultSet r=s.executeQuery()) {
                    if(!r.next()) return null;
                    order.put("orderId",orderId); order.put("orderDate",r.getString("order_date")); order.put("status",r.getString("status")); order.put("total",r.getBigDecimal("total").setScale(2,RoundingMode.HALF_UP));
                    order.put("shipping",r.getString("shipping_address")); order.put("billing",r.getString("billing_address")); order.put("paymentReference",r.getString("payment_reference"));
                }
            }
            List<Map<String,Object>> items=new ArrayList<>();
            try(PreparedStatement s=c.prepareStatement("SELECT * FROM order_items WHERE order_id=? ORDER BY product_id")) {
                s.setLong(1,orderId); try(ResultSet r=s.executeQuery()) { while(r.next()) {
                    Map<String,Object> item=new LinkedHashMap<>(); long cents=r.getBigDecimal("unit_price").setScale(2,RoundingMode.HALF_UP).movePointRight(2).longValueExact(); int qty=r.getInt("quantity");
                    item.put("productId",r.getObject("product_id")); item.put("name",r.getString("product_name")); item.put("quantity",qty); item.put("unitPrice",money(cents)); item.put("subtotal",money(Math.multiplyExact(cents,qty))); items.add(item);
                }}
            }
            order.put("items",items); return order;
        }
    }
}
