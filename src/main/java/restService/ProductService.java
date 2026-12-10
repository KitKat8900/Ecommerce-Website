
package restService;

import java.util.List;

import javax.annotation.PostConstruct;
import javax.servlet.ServletContext;
import javax.ws.rs.Consumes;
import javax.ws.rs.DELETE;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.PUT;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import dao.ProductDaoImpl;
import model.Product;

@Path("/products")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ProductService {

    @Context
    private ServletContext context;

    private ProductDaoImpl productDAO;

    // Initialize DAO after ServletContext is injected
    @PostConstruct
    public void init() {
        productDAO = new ProductDaoImpl(context);
    }

    // Get all products
    @GET
    public Response getAllProducts() {

        List<Product> products = productDAO.getAllProducts();

        return Response.ok(products).build();
    }

    // Get product by ID
    @GET
    @Path("/{id}")
    public Response getProductById(@PathParam("id") int id) {

        Product product = productDAO.getProductById(id);

        if (product == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("Product not found")
                    .build();
        }

        return Response.ok(product).build();
    }

    // Search products by keyword
    @GET
    @Path("/search")
    public Response searchProducts(@QueryParam("keyword") String keyword) {

        if (keyword == null || keyword.trim().isEmpty()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("Keyword is required")
                    .build();
        }

        List<Product> products = productDAO.searchProducts(keyword);

        return Response.ok(products).build();
    }

    // Get products by category
    @GET
    @Path("/category/{category}")
    public Response getProductsByCategory(
            @PathParam("category") String category) {

        List<Product> products =
                productDAO.getProductsByCategory(category);

        return Response.ok(products).build();
    }

    // Get products sorted by name or price
    @GET
    @Path("/sort")
    public Response getProductsSorted(
            @QueryParam("sortBy") String sortBy,
            @QueryParam("order") String order) {

        if (sortBy == null || sortBy.trim().isEmpty()) {
            sortBy = "name";
        }

        if (order == null || order.trim().isEmpty()) {
            order = "asc";
        }

        List<Product> products =
                productDAO.getProductsSorted(sortBy, order);

        return Response.ok(products).build();
    }

    // Add a new product
    @POST
    public Response addProduct(Product product) {

        if (product == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("Product information is required")
                    .build();
        }

        boolean success = productDAO.addProduct(product);

        if (success) {
            return Response.status(Response.Status.CREATED)
                    .entity("Product added successfully")
                    .build();
        }

        return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                .entity("Failed to add product")
                .build();
    }

    // Update an existing product
    @PUT
    @Path("/{id}")
    public Response updateProduct(
            @PathParam("id") int id, Product product) {

        if (product == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("Product information is required")
                    .build();
        }

        product.setProductId(id);

        boolean success = productDAO.updateProduct(product);

        if (success) {
            return Response.ok("Product updated successfully").build();
        }

        return Response.status(Response.Status.NOT_FOUND)
                .entity("Product not found or update failed")
                .build();
    }

    // Delete a product
    @DELETE
    @Path("/{id}")
    public Response deleteProduct(@PathParam("id") int id) {

        boolean success = productDAO.deleteProduct(id);

        if (success) {
            return Response.ok("Product deleted successfully").build();
        }

        return Response.status(Response.Status.NOT_FOUND)
                .entity("Product not found or deletion failed")
                .build();
    }

    // Update product inventory
    @PUT
    @Path("/{id}/inventory")
    public Response updateInventory(
            @PathParam("id") int id,
            @QueryParam("quantity") int quantity) {

        if (quantity < 0) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("Quantity cannot be negative")
                    .build();
        }

        boolean success = productDAO.updateInventory(id, quantity);

        if (success) {
            return Response.ok("Inventory updated successfully").build();
        }

        return Response.status(Response.Status.NOT_FOUND)
                .entity("Product not found or inventory update failed")
                .build();
    }
}
