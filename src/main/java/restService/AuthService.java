package restService;

import java.sql.SQLException;
import java.util.Locale;
import java.util.Map;
import javax.servlet.ServletContext;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import javax.ws.rs.*;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import dao.CustomerDao;
import dao.CustomerDaoImpl;
import model.Customer;
import model.BillingDetails;
import util.PasswordUtil;

@Path("/auth")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AuthService {
    public static final String SESSION_CUSTOMER_ID = "customerId";
    @Context private ServletContext context;
    @Context private HttpServletRequest request;

    // JSON request bodies. No role or customer ID is accepted from the client.
    public static class Credentials {
        public String firstName, lastName, email, password;
        public BillingDetails billingDetails;
    }

    @POST
    @Path("/register")
    public Response register(Credentials data) {
        if (data == null || !nameValid(data.firstName) || !nameValid(data.lastName)
                || !emailValid(data.email) || data.password == null
                || data.password.length() < 8 || data.password.length() > 128) {
            return error(400, "Enter valid names, email and a password of 8-128 characters.");
        }
        if (data.billingDetails != null && !data.billingDetails.valid()) {
            return error(400, "Enter valid shipping and billing addresses and an unexpired demo payment profile.");
        }
        try {
            CustomerDaoImpl dao = new CustomerDaoImpl(context);
            boolean created = dao.registerWithBilling(data.firstName.trim(), data.lastName.trim(),
                    normalizeEmail(data.email), PasswordUtil.hash(data.password), data.billingDetails);
            if (!created) return error(409, "Email is already registered.");
            return json(201, Map.of("message", "Account created. Please sign in."));
        } catch (SQLException e) { return databaseError(e); }
    }

    @POST
    @Path("/login")
    public Response login(Credentials data) {
        if (data == null || !emailValid(data.email) || data.password == null
                || data.password.isEmpty() || data.password.length() > 128) {
            return error(400, "Enter a valid email and password.");
        }
        try {
            Customer customer = new CustomerDaoImpl(context)
                    .authenticate(normalizeEmail(data.email), data.password);
            if (customer == null) return error(401, "Invalid email or password.");
            HttpSession session = request.getSession(true);
            request.changeSessionId(); // Prevent session fixation; preserve guest cart.
            Object previous = session.getAttribute(SESSION_CUSTOMER_ID);
            if (previous != null && !previous.equals(customer.getCustomerId())) session.removeAttribute(model.Cart.SESSION_KEY);
            session.removeAttribute(AdminAuthFilter.SESSION_ADMIN_ID);
            session.setAttribute(SESSION_CUSTOMER_ID, customer.getCustomerId());
            session.setMaxInactiveInterval(30 * 60);
            return json(200, customer);
        } catch (SQLException e) { return databaseError(e); }
    }

    @GET
    @Path("/me")
    public Response me() {
        HttpSession session = request.getSession(false);
        Object id = session == null ? null : session.getAttribute(SESSION_CUSTOMER_ID);
        if (!(id instanceof Integer)) return error(401, "Please sign in.");
        try {
            Customer customer = new CustomerDaoImpl(context).findById((Integer) id);
            if (customer == null) {
                session.invalidate();
                return error(401, "Please sign in.");
            }
            return json(200, customer);
        } catch (SQLException e) { return databaseError(e); }
    }

    @POST
    @Path("/logout")
    public Response logout() {
        HttpSession session = request.getSession(false);
        if (session != null) session.invalidate();
        return json(200, Map.of("message", "Signed out."));
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
    private static boolean emailValid(String email) {
        return email != null && email.trim().length() <= 254
                && email.trim().matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+");
    }
    private static boolean nameValid(String name) {
        return name != null && !name.trim().isEmpty() && name.trim().length() <= 100;
    }
    private Response databaseError(SQLException e) {
        context.log("MarketNest authentication database error", e);
        return error(500, "Unable to process request.");
    }
    private static Response error(int status, String message) {
        return json(status, Map.of("message", message));
    }
    private static Response json(int status, Object body) {
        return Response.status(status).entity(body).header("Cache-Control", "no-store").build();
    }
}
