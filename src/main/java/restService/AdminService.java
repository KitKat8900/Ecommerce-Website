package restService;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

import javax.annotation.PostConstruct;
import javax.servlet.ServletContext;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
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
import javax.ws.rs.core.Response.Status;

import dao.InventoryLogDao;
import dao.InventoryLogDaoImpl;
import dao.OrderDao;
import dao.OrderDaoImpl;
import dao.ProductDao;
import dao.ProductDaoImpl;
import dao.UserDao;
import dao.UserDaoImpl;
import model.Address;
import model.Order;
import model.Product;
import model.User;

// admin api: sales history, customer accounts and inventory
@Path("/admin")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AdminService {

    private static final Pattern DATE = Pattern.compile("\\d{4}-\\d{2}-\\d{2}");
    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");
    private static final Pattern LAST4 = Pattern.compile("\\d{4}");
    private static final Pattern EXPIRY = Pattern.compile("(0[1-9]|1[0-2])/\\d{2}");
    private static final Pattern IMAGE = Pattern.compile("(https?://|images/)[^\\s\"'<>]+");

    @Context
    private ServletContext context;

    @Context
    private HttpServletRequest request;

    private ProductDao productDAO;
    private UserDao userDAO;
    private OrderDao orderDAO;
    private InventoryLogDao inventoryLog;

    @PostConstruct
    public void init() {
        productDAO = new ProductDaoImpl(context);
        userDAO = new UserDaoImpl(context);
        orderDAO = new OrderDaoImpl(context);
        inventoryLog = new InventoryLogDaoImpl(context);
    }

    public static class LoginRequest {
        public String email;
        public String password;
    }

    public static class InventoryRequest {
        public Integer change;
        public Integer quantity;
        public String reason;
    }

    public static class StatusRequest {
        public Boolean active;
    }

    // ---- session ----

    @POST
    @Path("/login")
    public Response login(LoginRequest body) {
        if (body == null || blank(body.email) || blank(body.password)) {
            return error(Status.BAD_REQUEST, "Email and password are required");
        }
        User user = userDAO.authenticate(body.email, body.password);
        if (user == null || !"ADMIN".equals(user.getRole())) {
            return error(Status.UNAUTHORIZED, "Invalid admin credentials");
        }
        request.getSession(true);
        request.changeSessionId();
        request.getSession().removeAttribute(AuthService.SESSION_CUSTOMER_ID);
        request.getSession().removeAttribute(model.Cart.SESSION_KEY);
        request.getSession().setAttribute(AdminAuthFilter.SESSION_ADMIN_ID, user.getUserId());
        return Response.ok(user).build();
    }

    @POST
    @Path("/logout")
    public Response logout() {
        HttpSession session = request.getSession(false);
        if (session != null) {
            // only drop the admin flag, a customer login on the same session stays
            session.removeAttribute(AdminAuthFilter.SESSION_ADMIN_ID);
        }
        return message("Logged out");
    }

    @GET
    @Path("/session")
    public Response session() {
        HttpSession session = request.getSession(false);
        Object id = session == null ? null : session.getAttribute(AdminAuthFilter.SESSION_ADMIN_ID);
        User user = id == null ? null : userDAO.getUserById((Integer) id);
        if (user == null) {
            return error(Status.UNAUTHORIZED, "Not logged in");
        }
        return Response.ok(user).build();
    }

    // ---- dashboard / sales ----

    @GET
    @Path("/stats")
    public Response stats() {
        return Response.ok(orderDAO.getSalesSummary()).build();
    }

    @GET
    @Path("/orders")
    public Response orders(@QueryParam("customerId") Integer customerId,
            @QueryParam("productId") Integer productId,
            @QueryParam("from") String from,
            @QueryParam("to") String to) {
        from = blank(from) ? null : from.trim();
        to = blank(to) ? null : to.trim();
        if ((from != null && !DATE.matcher(from).matches())
                || (to != null && !DATE.matcher(to).matches())) {
            return error(Status.BAD_REQUEST, "Dates must be in YYYY-MM-DD format");
        }
        return Response.ok(orderDAO.getOrders(customerId, productId, from, to)).build();
    }

    @GET
    @Path("/orders/{id}")
    public Response order(@PathParam("id") int id) {
        Order order = orderDAO.getOrderById(id);
        if (order == null) {
            return error(Status.NOT_FOUND, "Order not found");
        }
        return Response.ok(order).build();
    }

    // ---- customers ----

    @GET
    @Path("/customers")
    public Response customers(@QueryParam("search") String search) {
        return Response.ok(userDAO.getCustomers(search)).build();
    }

    @GET
    @Path("/customers/{id}")
    public Response customer(@PathParam("id") int id) {
        User user = userDAO.getUserById(id);
        if (user == null || !"CUSTOMER".equals(user.getRole())) {
            return error(Status.NOT_FOUND, "Customer not found");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("customer", user);
        body.put("orders", orderDAO.getOrders(id, null, null, null));
        return Response.ok(body).build();
    }

    @PUT
    @Path("/customers/{id}")
    public Response updateCustomer(@PathParam("id") int id, User changes) {
        User existing = userDAO.getUserById(id);
        if (existing == null || !"CUSTOMER".equals(existing.getRole())) {
            return error(Status.NOT_FOUND, "Customer not found");
        }
        if (changes == null) {
            return error(Status.BAD_REQUEST, "Customer information is required");
        }

        String problem = validateCustomer(changes);
        if (problem != null) {
            return error(Status.BAD_REQUEST, problem);
        }
        if (userDAO.emailTaken(changes.getEmail().trim(), id)) {
            return error(Status.CONFLICT, "Email is already used by another account");
        }

        changes.setUserId(id);
        changes.setEmail(changes.getEmail().trim());
        changes.setFirstName(changes.getFirstName().trim());
        changes.setLastName(changes.getLastName().trim());
        changes.setCardLast4(emptyToNull(changes.getCardLast4()));
        changes.setCardExpiry(emptyToNull(changes.getCardExpiry()));

        if (!userDAO.updateUser(changes)) {
            return error(Status.INTERNAL_SERVER_ERROR, "Failed to update customer");
        }
        return Response.ok(userDAO.getUserById(id)).build();
    }

    @PUT
    @Path("/customers/{id}/status")
    public Response setCustomerStatus(@PathParam("id") int id, StatusRequest body) {
        if (body == null || body.active == null) {
            return error(Status.BAD_REQUEST, "active is required");
        }
        if (!userDAO.setActive(id, body.active)) {
            return error(Status.NOT_FOUND, "Customer not found");
        }
        return Response.ok(userDAO.getUserById(id)).build();
    }

    // ---- inventory ----

    @POST
    @Path("/products")
    public Response addProduct(Product product) {
        String problem = validateProduct(product);
        if (problem != null) {
            return error(Status.BAD_REQUEST, problem);
        }
        clean(product);
        if (!productDAO.addProduct(product)) {
            return error(Status.INTERNAL_SERVER_ERROR, "Failed to add product");
        }
        inventoryLog.log(product.getProductId(), product.getName(),
            product.getQuantity(), product.getQuantity(), "Product added");
        return Response.status(Status.CREATED).entity(productDAO.getProductById(product.getProductId())).build();
    }

    @PUT
    @Path("/products/{id}")
    public Response updateProduct(@PathParam("id") int id, Product product) {
        Product existing = productDAO.getProductById(id);
        if (existing == null) {
            return error(Status.NOT_FOUND, "Product not found");
        }
        String problem = validateProduct(product);
        if (problem != null) {
            return error(Status.BAD_REQUEST, problem);
        }
        clean(product);
        product.setProductId(id);
        if (!productDAO.updateProduct(product)) {
            return error(Status.INTERNAL_SERVER_ERROR, "Failed to update product");
        }
        int diff = product.getQuantity() - existing.getQuantity();
        if (diff != 0) {
            inventoryLog.log(id, product.getName(), diff, product.getQuantity(), "Product edited");
        }
        return Response.ok(productDAO.getProductById(id)).build();
    }

    @DELETE
    @Path("/products/{id}")
    public Response deleteProduct(@PathParam("id") int id) {
        Product existing = productDAO.getProductById(id);
        if (existing == null) {
            return error(Status.NOT_FOUND, "Product not found");
        }
        if (orderDAO.countOrdersForProduct(id) > 0) {
            return error(Status.CONFLICT,
                "Product appears in past orders; set its stock to 0 instead of deleting it");
        }
        if (!productDAO.deleteProduct(id)) {
            return error(Status.INTERNAL_SERVER_ERROR, "Failed to delete product");
        }
        inventoryLog.log(id, existing.getName(), -existing.getQuantity(), 0, "Product removed");
        return message("Product deleted");
    }

    // either {"change": -2} to adjust or {"quantity": 40} to set the level
    @PUT
    @Path("/products/{id}/inventory")
    public Response adjustInventory(@PathParam("id") int id, InventoryRequest body) {
        if (body == null || (body.change == null) == (body.quantity == null)) {
            return error(Status.BAD_REQUEST, "Send exactly one of change or quantity");
        }
        Product product = productDAO.getProductById(id);
        if (product == null) {
            return error(Status.NOT_FOUND, "Product not found");
        }

        int newQuantity = body.quantity != null
            ? body.quantity
            : product.getQuantity() + body.change;
        if (newQuantity < 0) {
            return error(Status.BAD_REQUEST, "Stock cannot go below zero");
        }
        int diff = newQuantity - product.getQuantity();
        if (diff == 0) {
            return Response.ok(product).build();
        }

        if (!productDAO.updateInventory(id, newQuantity)) {
            return error(Status.INTERNAL_SERVER_ERROR, "Failed to update inventory");
        }
        String reason = blank(body.reason) ? "Manual adjustment" : limit(body.reason.trim(), 200);
        inventoryLog.log(id, product.getName(), diff, newQuantity, reason);
        return Response.ok(productDAO.getProductById(id)).build();
    }

    @GET
    @Path("/inventory/history")
    public Response inventoryHistory(@QueryParam("productId") Integer productId,
            @QueryParam("limit") Integer limit) {
        int n = limit == null ? 100 : Math.max(1, Math.min(limit, 500));
        return Response.ok(inventoryLog.getHistory(productId, n)).build();
    }

    // ---- validation ----

    private static String validateProduct(Product p) {
        if (p == null) {
            return "Product information is required";
        }
        if (blank(p.getName()) || p.getName().trim().length() > 100) {
            return "Name is required (max 100 characters)";
        }
        if (Double.isNaN(p.getPrice()) || Double.isInfinite(p.getPrice())
                || p.getPrice() < 0 || p.getPrice() > 1_000_000) {
            return "Price must be between 0 and 1,000,000";
        }
        if (p.getQuantity() < 0) {
            return "Quantity cannot be negative";
        }
        if (!blank(p.getImageUrl()) && !IMAGE.matcher(p.getImageUrl().trim()).matches()) {
            return "Image must be an http(s) URL or a path under images/";
        }
        for (String s : new String[] { p.getDescription(), p.getCategory(), p.getBrand(), p.getModel() }) {
            if (s != null && s.length() > 500) {
                return "Text fields are limited to 500 characters";
            }
        }
        return null;
    }

    private static void clean(Product p) {
        p.setName(p.getName().trim());
        p.setDescription(emptyToNull(p.getDescription()));
        p.setCategory(emptyToNull(p.getCategory()));
        p.setBrand(emptyToNull(p.getBrand()));
        p.setModel(emptyToNull(p.getModel()));
        p.setImageUrl(emptyToNull(p.getImageUrl()));
        p.setPrice(Math.round(p.getPrice() * 100) / 100.0);
    }

    private static String validateCustomer(User u) {
        if (blank(u.getEmail()) || !EMAIL.matcher(u.getEmail().trim()).matches()) {
            return "A valid email is required";
        }
        if (blank(u.getFirstName()) || blank(u.getLastName())) {
            return "First and last name are required";
        }
        if (!blank(u.getCardLast4()) && !LAST4.matcher(u.getCardLast4().trim()).matches()) {
            return "Card last 4 must be exactly 4 digits";
        }
        if (!blank(u.getCardExpiry()) && !EXPIRY.matcher(u.getCardExpiry().trim()).matches()) {
            return "Card expiry must be MM/YY";
        }
        for (Address a : new Address[] { u.getShippingAddress(), u.getBillingAddress() }) {
            if (a == null) {
                continue;
            }
            for (String s : new String[] { a.getStreet(), a.getCity(), a.getProvince(), a.getCountry(), a.getZip() }) {
                if (s != null && s.length() > 200) {
                    return "Address fields are limited to 200 characters";
                }
            }
        }
        return null;
    }

    // ---- helpers ----

    private static boolean blank(String s) {
        return s == null || s.trim().isEmpty();
    }

    private static String emptyToNull(String s) {
        return blank(s) ? null : s.trim();
    }

    private static String limit(String s, int max) {
        return s.length() > max ? s.substring(0, max) : s;
    }

    private static Response error(Status status, String message) {
        return Response.status(status).entity(Collections.singletonMap("error", message)).build();
    }

    private static Response message(String message) {
        return Response.ok(Collections.singletonMap("message", message)).build();
    }
}
