
package dao;

// Temporary class to test if the implementation is working

import java.lang.reflect.Proxy;
import java.nio.file.Paths;
import java.util.List;

import javax.servlet.ServletContext;

import model.Product;

public class TestProductDao {

    public static void main(String[] args) {

        // Get the database file path
        String dbPath = Paths.get(
                "src/main/webapp/WEB-INF/marketnest.db"
        ).toAbsolutePath().toString();

        // Create a mock ServletContext
        ServletContext context = (ServletContext) Proxy.newProxyInstance(
                ServletContext.class.getClassLoader(),
                new Class<?>[] { ServletContext.class },
                (proxy, method, methodArgs) -> {

                    if ("getRealPath".equals(method.getName())) {
                        return dbPath;
                    }

                    return null;
                }
        );

        // Initialize DAO with ServletContext
        ProductDaoImpl dao = new ProductDaoImpl(context);

        // 1. Retrieve all products
        System.out.println("----- ALL PRODUCTS -----");

        List<Product> products = dao.getAllProducts();

        for (Product p : products) {
            System.out.println(
                p.getProductId() + " | " +
                p.getName() + " | $" +
                p.getPrice() + " | Stock: " +
                p.getQuantity()
            );
        }

        // 2. Retrieve one product
        System.out.println("\n----- PRODUCT BY ID -----");

        Product product = dao.getProductById(1);

        if (product != null) {
            System.out.println(product.getName());
        } else {
            System.out.println("Product not found.");
        }

        // 3. Search products
        System.out.println("\n----- SEARCH PRODUCTS -----");

        List<Product> results = dao.searchProducts("Apple");

        for (Product p : results) {
            System.out.println(p.getName());
        }

        // 4. Filter by category
        System.out.println("\n----- CATEGORY FILTER -----");

        List<Product> electronics =
            dao.getProductsByCategory("Electronics");

        for (Product p : electronics) {
            System.out.println(p.getName());
        }

        // 5. Sort by price
        System.out.println("\n----- SORT BY PRICE -----");

        List<Product> sorted =
            dao.getProductsSorted("price", "asc");

        for (Product p : sorted) {
            System.out.println(
                p.getName() + " - $" + p.getPrice()
            );
        }
    }
}
