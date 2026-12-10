package restService;

import dao.BillingDao;
import dao.CustomerDaoImpl;
import model.BillingDetails;
import java.sql.SQLException;
import java.util.Map;
import javax.servlet.ServletContext;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import javax.ws.rs.*;
import javax.ws.rs.core.*;

@Path("/billing")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class BillingService {
    @Context private ServletContext context;
    @Context private HttpServletRequest request;

    @GET public Response get() {
        Integer id = signedInId();
        if (id == null) return error(401,"Please sign in.");
        try {
            if (new CustomerDaoImpl(context).findById(id) == null) return error(401,"Please sign in.");
            return json(200,new BillingDao(context).find(id));
        } catch (SQLException e) { return failed(e); }
    }
    @PUT public Response save(BillingDetails details) {
        Integer id = signedInId();
        if (id == null) return error(401,"Please sign in.");
        if (details == null || !details.valid()) return error(400,"Enter valid shipping and billing addresses and an unexpired demo payment profile.");
        try {
            if (new CustomerDaoImpl(context).findById(id) == null) return error(401,"Please sign in.");
            return json(200,new BillingDao(context).save(id,details));
        } catch (SQLException e) { return failed(e); }
    }
    private Integer signedInId() {
        HttpSession session = request.getSession(false);
        Object id = session == null ? null : session.getAttribute(AuthService.SESSION_CUSTOMER_ID);
        return id instanceof Integer ? (Integer) id : null;
    }
    private Response failed(SQLException e) {
        context.log("MarketNest billing error",e); return error(500,"Unable to process billing details.");
    }
    private static Response error(int code,String message) { return json(code,Map.of("message",message)); }
    private static Response json(int code,Object data) { return Response.status(code).entity(data).header("Cache-Control","no-store").build(); }
}
