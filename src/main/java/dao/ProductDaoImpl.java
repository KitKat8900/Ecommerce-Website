
package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import javax.servlet.ServletContext;

import database.DatabaseConnection;
import model.Product;

public class ProductDaoImpl implements ProductDao {

    private ServletContext context;

    // Constructor receives the ServletContext from ProductService
    public ProductDaoImpl(ServletContext context) {
        this.context = context;
    }

    // Convert database records into Product objects
    private Product mapProduct(ResultSet rs) throws SQLException {

        Product product = new Product();

        product.setProductId(rs.getInt("product_id"));
        product.setName(rs.getString("name"));
        product.setDescription(rs.getString("description"));
        product.setCategory(rs.getString("category"));
        product.setBrand(rs.getString("brand"));
        product.setModel(rs.getString("model"));
        product.setPrice(rs.getDouble("price"));
        product.setQuantity(rs.getInt("quantity"));
        product.setImageUrl(rs.getString("image_url"));

        return product;
    }

    @Override
    public List<Product> getAllProducts() {

        List<Product> products = new ArrayList<>();

        String sql = "SELECT * FROM products";

        try (Connection conn = DatabaseConnection.getConnection(context);
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                products.add(mapProduct(rs));
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return products;
    }

    @Override
    public Product getProductById(int productId) {

        String sql = "SELECT * FROM products WHERE product_id = ?";

        try (Connection conn = DatabaseConnection.getConnection(context);
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, productId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapProduct(rs);
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return null;
    }

    @Override
    public List<Product> searchProducts(String keyword) {

        List<Product> products = new ArrayList<>();

        if (keyword == null || keyword.trim().isEmpty()) {
            return products;
        }

        String sql = "SELECT * FROM products WHERE "
                + "name LIKE ? OR brand LIKE ? "
                + "OR description LIKE ? OR category LIKE ?";

        try (Connection conn = DatabaseConnection.getConnection(context);
             PreparedStatement ps = conn.prepareStatement(sql)) {

            String search = "%" + keyword.trim() + "%";

            ps.setString(1, search);
            ps.setString(2, search);
            ps.setString(3, search);
            ps.setString(4, search);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    products.add(mapProduct(rs));
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return products;
    }

    @Override
    public List<Product> getProductsByCategory(String category) {

        List<Product> products = new ArrayList<>();

        if (category == null || category.trim().isEmpty()) {
            return products;
        }

        String sql = "SELECT * FROM products "
                + "WHERE LOWER(category) = LOWER(?)";

        try (Connection conn = DatabaseConnection.getConnection(context);
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, category.trim());

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    products.add(mapProduct(rs));
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return products;
    }

    @Override
    public List<Product> getProductsSorted(String sortBy, String order) {

        List<Product> products = new ArrayList<>();

        if (!"price".equalsIgnoreCase(sortBy)
                && !"name".equalsIgnoreCase(sortBy)) {
            sortBy = "name";
        }

        if ("desc".equalsIgnoreCase(order)) {
            order = "DESC";
        } else {
            order = "ASC";
        }

        String sql = "SELECT * FROM products ORDER BY "
                + sortBy + " " + order;

        try (Connection conn = DatabaseConnection.getConnection(context);
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                products.add(mapProduct(rs));
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return products;
    }

    @Override
    public boolean addProduct(Product product) {

        if (product == null) {
            return false;
        }

        String sql = "INSERT INTO products "
                + "(name, description, category, brand, model, "
                + "price, quantity, image_url) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection(context);
             PreparedStatement ps = conn.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, product.getName());
            ps.setString(2, product.getDescription());
            ps.setString(3, product.getCategory());
            ps.setString(4, product.getBrand());
            ps.setString(5, product.getModel());
            ps.setDouble(6, product.getPrice());
            ps.setInt(7, product.getQuantity());
            ps.setString(8, product.getImageUrl());

            if (ps.executeUpdate() == 0) {
                return false;
            }

            // hand the new id back to the caller
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    product.setProductId(keys.getInt(1));
                }
            }

            return true;

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return false;
    }

    @Override
    public boolean updateProduct(Product product) {

        if (product == null) {
            return false;
        }

        String sql = "UPDATE products SET name = ?, "
                + "description = ?, category = ?, brand = ?, "
                + "model = ?, price = ?, quantity = ?, image_url = ? "
                + "WHERE product_id = ?";

        try (Connection conn = DatabaseConnection.getConnection(context);
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, product.getName());
            ps.setString(2, product.getDescription());
            ps.setString(3, product.getCategory());
            ps.setString(4, product.getBrand());
            ps.setString(5, product.getModel());
            ps.setDouble(6, product.getPrice());
            ps.setInt(7, product.getQuantity());
            ps.setString(8, product.getImageUrl());
            ps.setInt(9, product.getProductId());

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return false;
    }

    @Override
    public boolean deleteProduct(int productId) {

        String sql = "DELETE FROM products WHERE product_id = ?";

        try (Connection conn = DatabaseConnection.getConnection(context);
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, productId);

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return false;
    }

    @Override
    public boolean updateInventory(int productId, int quantity) {

        if (quantity < 0) {
            return false;
        }

        String sql = "UPDATE products "
                + "SET quantity = ? "
                + "WHERE product_id = ?";

        try (Connection conn = DatabaseConnection.getConnection(context);
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, quantity);
            ps.setInt(2, productId);

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return false;
    }
}
