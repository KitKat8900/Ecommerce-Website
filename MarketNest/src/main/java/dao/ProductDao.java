package dao;

import java.util.List;
import model.Product;

public interface ProductDao {
	List<Product> getAllProducts();
    Product getProductById(int productId);
    List<Product> searchProducts(String keyword);
    List<Product> getProductsByCategory(String category);
    List<Product> getProductsSorted(String sortBy, String order);
    boolean addProduct(Product product);
    boolean updateProduct(Product product); //existing product
    boolean deleteProduct(int productId);
    boolean updateInventory(int productId, int quantity);
}
