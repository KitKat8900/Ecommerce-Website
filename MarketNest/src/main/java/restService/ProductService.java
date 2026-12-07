package restService;

import java.util.List;

import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import dao.ProductDaoImpl;
import model.Product;

@Path("/products")
@Produces(MediaType.APPLICATION_JSON)
public class ProductService {

    private ProductDaoImpl productDAO = new ProductDaoImpl();

    // Get all products
    @GET
    public List<Product> getAllProducts() {
        return productDAO.getAllProducts();
    }

    // Get a product by ID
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
}