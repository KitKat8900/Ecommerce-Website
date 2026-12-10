package dao;

import database.DatabaseConnection;
import model.Product;
import javax.servlet.ServletContext;
import java.sql.*;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** Read current product prices and inventory; propagate database failures. */
public class CartProductDao {
    private final ServletContext context;
    public CartProductDao(ServletContext context) { this.context = context; }
    public Map<Integer, Product> findProducts(Set<Integer> ids) throws SQLException {
        Map<Integer, Product> products = new LinkedHashMap<>();
        if (ids.isEmpty()) return products;
        try (Connection c = DatabaseConnection.getConnection(context);
             PreparedStatement ps = c.prepareStatement("SELECT product_id, name, price, quantity, image_url FROM products WHERE product_id = ?")) {
            c.setAutoCommit(false);
            for (int id : ids) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        Product p = new Product();
                        p.setProductId(id); p.setName(rs.getString("name"));
                        p.setPrice(rs.getDouble("price")); p.setQuantity(rs.getInt("quantity"));
                        p.setImageUrl(rs.getString("image_url")); products.put(id, p);
                    }
                }
            }
            c.commit();
        }
        return products;
    }
}
