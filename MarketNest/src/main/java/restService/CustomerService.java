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

@Path("/profile")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CustomerService {
    @Context private ServletContext context;
    @Context private HttpServletRequest request;

    // Only editable fields; IDs and roles are never taken from the request.
    public static class ProfileInput {
        public String firstName, lastName, email, phone, currentPassword;
    }

    @GET
    public Response getProfile() {
        Integer id = signedInId();
        if (id == null) return error(401, "Please sign in.");
        try {
            Customer customer = new CustomerDaoImpl(context).findById(id);
            return customer == null ? error(401, "Please sign in.") : json(200, customer);
        } catch (SQLException e) { return databaseError(e); }
    }

    @PUT
    public Response updateProfile(ProfileInput data) {
        Integer id = signedInId();
        if (id == null) return error(401, "Please sign in.");
        if (data == null || !validName(data.firstName) || !validName(data.lastName)
                || !validEmail(data.email)) {
            return error(400, "Enter valid first name, last name and email.");
        }
        String phone = data.phone == null ? null : data.phone.trim();
        if (phone != null && phone.isEmpty()) phone = null;
        if (phone != null && (!phone.matches("[+0-9(). -]{7,30}")
                || phone.replaceAll("[^0-9]", "").length() < 7)) {
            return error(400, "Enter a valid phone number or leave it blank.");
        }
        String email = data.email.trim().toLowerCase(Locale.ROOT);
        try {
            CustomerDao dao = new CustomerDaoImpl(context);
            Customer existing = dao.findById(id);
            if (existing == null) return error(401, "Please sign in.");
            // Re-authenticate before changing the account's login email.
            if (!email.equalsIgnoreCase(existing.getEmail())) {
                if (data.currentPassword == null || data.currentPassword.length() > 128
                        || dao.authenticate(existing.getEmail(), data.currentPassword) == null) {
                    return error(403, "Current password is required to change email.");
                }
            }
            if (!dao.updateProfile(id, data.firstName.trim(), data.lastName.trim(), email, phone)) {
                return dao.findById(id) == null ? error(401, "Please sign in.")
                        : error(409, "Email is already registered.");
            }
            return json(200, dao.findById(id));
        } catch (SQLException e) { return databaseError(e); }
    }

    private Integer signedInId() {
        HttpSession session = request.getSession(false);
        Object id = session == null ? null : session.getAttribute(AuthService.SESSION_CUSTOMER_ID);
        return id instanceof Integer ? (Integer) id : null;
    }
    private static boolean validName(String name) {
        return name != null && !name.trim().isEmpty() && name.trim().length() <= 100;
    }
    private static boolean validEmail(String email) {
        return email != null && email.trim().length() <= 254
                && email.trim().matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+");
    }
    private Response databaseError(SQLException e) {
        context.log("MarketNest profile database error", e);
        return error(500, "Unable to process request.");
    }
    private static Response error(int status, String message) {
        return json(status, Map.of("message", message));
    }
    private static Response json(int status, Object body) {
        return Response.status(status).entity(body).header("Cache-Control", "no-store").build();
    }
}
