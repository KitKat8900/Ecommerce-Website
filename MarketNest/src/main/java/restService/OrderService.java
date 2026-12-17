package restService;
import dao.CustomerOrderDao;
import java.sql.SQLException;
import java.util.Map;
import javax.servlet.ServletContext;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import javax.ws.rs.*;
import javax.ws.rs.core.*;

@Path("/orders")
@Produces(MediaType.APPLICATION_JSON)
public class OrderService {
    @Context private ServletContext context;
    @Context private HttpServletRequest request;
    @GET public Response list() {
        HttpSession session = request.getSession(false);
        Object id = session == null ? null : session.getAttribute(AuthService.SESSION_CUSTOMER_ID);
        if (!(id instanceof Integer)) return json(401, Map.of("message", "Please sign in."));
        try {
            if (new dao.CustomerDaoImpl(context).findById((Integer)id)==null) return json(401,Map.of("message","Please sign in."));
            return json(200, new CustomerOrderDao(context).list((Integer)id));
        } catch (SQLException e) {
            context.log("MarketNest order history error", e);
            return json(500, Map.of("message", "Unable to load purchase history."));
        }
    }
    @GET @Path("/{id}") public Response find(@PathParam("id") long orderId) {
        HttpSession session=request.getSession(false);
        Object id=session==null?null:session.getAttribute(AuthService.SESSION_CUSTOMER_ID);
        if(!(id instanceof Integer)) return json(401,Map.of("message","Please sign in."));
        try {
            if (new dao.CustomerDaoImpl(context).findById((Integer)id)==null) return json(401,Map.of("message","Please sign in."));
            Map<String,Object> order=new CustomerOrderDao(context).find((Integer)id,orderId);
            return order==null?json(404,Map.of("message","Order not found.")):json(200,order);
        } catch(SQLException e) { context.log("MarketNest order lookup error",e); return json(500,Map.of("message","Unable to load order.")); }
    }
    private static Response json(int code,Object body) { return Response.status(code).entity(body).header("Cache-Control","no-store").build(); }
}
