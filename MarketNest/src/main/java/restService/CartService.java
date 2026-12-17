package restService;

import dao.CartProductDao;
import model.Cart;
import model.Product;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.util.*;
import javax.servlet.ServletContext;
import javax.servlet.http.HttpServletRequest;
import javax.ws.rs.*;
import javax.ws.rs.core.*;

@Path("/cart")
@Produces(MediaType.APPLICATION_JSON)
public class CartService {
    @Context private ServletContext context;
    @Context private HttpServletRequest request;
    public static class ItemInput { public Integer productId, quantity; }

    @GET public Response get() { return change(null, 0, "get"); }
    @POST @Path("/items") @Consumes(MediaType.APPLICATION_JSON)
    public Response add(ItemInput input) {
        if (input == null || input.productId == null || input.productId <= 0 || input.quantity == null || input.quantity <= 0)
            return error(400, "Enter a valid product ID and positive quantity.");
        return change(input.productId, input.quantity, "add");
    }
    @PUT @Path("/items/{id}") @Consumes(MediaType.APPLICATION_JSON)
    public Response update(@PathParam("id") int id, ItemInput input) {
        if (id <= 0 || input == null || input.quantity == null || input.quantity <= 0)
            return error(400, "Enter a positive quantity. Use Remove to delete an item.");
        return change(id, input.quantity, "update");
    }
    @DELETE @Path("/items/{id}")
    public Response remove(@PathParam("id") int id) {
        if (id <= 0) return error(400, "Invalid product ID.");
        return change(id, 0, "remove");
    }
    private Response change(Integer id, int amount, String action) {
        Cart cart = Cart.fromSession(request.getSession(true));
        synchronized (cart) {
            Map<Integer, Integer> quantities = cart.snapshot();
            if ("update".equals(action) && !quantities.containsKey(id)) return error(404, "Item is not in your cart.");
            if ("remove".equals(action)) quantities.remove(id);
            if ("add".equals(action) && !quantities.containsKey(id) && quantities.size() >= 200)
                return error(400, "Cart contains too many different products.");
            Set<Integer> ids = new LinkedHashSet<>(quantities.keySet());
            if ("add".equals(action)) ids.add(id);
            try {
                Map<Integer, Product> products = new CartProductDao(context).findProducts(ids);
                if ("add".equals(action) || "update".equals(action)) {
                    Product p = products.get(id);
                    if (p == null) return error(404, "Product not found.");
                    long requested = "add".equals(action) ? (long) cart.quantity(id) + amount : amount;
                    if (requested > p.getQuantity()) return error(409, "Only " + Math.max(0, p.getQuantity()) + " units available.");
                    quantities.put(id, (int) requested);
                }
                Map<String, Object> result = summarize(quantities, products);
                if ("remove".equals(action)) cart.set(id, 0);
                if ("add".equals(action) || "update".equals(action)) cart.set(id, quantities.get(id));
                return json(200, result);
            } catch (SQLException | ArithmeticException e) {
                context.log("MarketNest cart error", e);
                return error(500, "Unable to load the shopping cart.");
            }
        }
    }
    public static Map<String, Object> summarize(Map<Integer, Integer> quantities, Map<Integer, Product> products) {
        List<Map<String, Object>> items = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO.setScale(2);
        long count = 0;
        boolean valid = !quantities.isEmpty();
        for (Map.Entry<Integer, Integer> entry : quantities.entrySet()) {
            int id = entry.getKey(), quantity = entry.getValue();
            Product p = products.get(id);
            boolean available = p != null && p.getQuantity() >= quantity;
            BigDecimal unit = p == null ? null : BigDecimal.valueOf(p.getPrice()).setScale(2, RoundingMode.HALF_UP);
            BigDecimal subtotal = unit == null ? null : unit.multiply(BigDecimal.valueOf(quantity));
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("productId", id); item.put("name", p == null ? "Unavailable product" : p.getName());
            item.put("imageUrl", p == null ? null : p.getImageUrl()); item.put("quantity", quantity);
            item.put("availableQuantity", p == null ? 0 : p.getQuantity()); item.put("available", available);
            item.put("unitPrice", unit); item.put("subtotal", subtotal); items.add(item);
            if (subtotal != null) total = total.add(subtotal);
            count += quantity; valid &= available;
        }
        return Map.of("items", items, "itemCount", count, "total", total, "checkoutAllowed", valid);
    }
    private static Response error(int code, String message) { return json(code, Map.of("message", message)); }
    private static Response json(int code, Object body) {
        return Response.status(code).entity(body).header("Cache-Control", "no-store").build();
    }
}
