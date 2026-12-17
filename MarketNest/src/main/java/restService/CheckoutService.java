package restService;
import dao.CustomerOrderDao;
import model.BillingDetails;
import model.Cart;
import java.sql.SQLException;
import java.util.Map;
import javax.servlet.ServletContext;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import javax.ws.rs.*;
import javax.ws.rs.core.*;

@Path("/checkout")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CheckoutService {
    @Context private ServletContext context;
    @Context private HttpServletRequest request;
    public static class CheckoutInput { public BillingDetails details; public Long expectedTotalCents; }
    @POST public Response checkout(CheckoutInput input) {
        HttpSession session=request.getSession(false);
        Object id=session==null?null:session.getAttribute(AuthService.SESSION_CUSTOMER_ID);
        if(!(id instanceof Integer)) return json(401,Map.of("message","Please sign in."));
        if(input==null || input.expectedTotalCents==null || input.expectedTotalCents<0 || input.details==null || !input.details.valid()) return json(400,Map.of("message","Enter valid checkout details."));
        Cart cart=Cart.fromSession(session);
        synchronized(cart) {
            try {
                long orderId=new CustomerOrderDao(context).place((Integer)id,cart.snapshot(),input.details,input.expectedTotalCents);
                cart.clear();
                return json(201,Map.of("orderId",orderId,"message","Order placed successfully."));
            } catch(CustomerOrderDao.Rejected e) { return json(e.status,Map.of("message",e.getMessage())); }
            catch(SQLException | ArithmeticException e) { context.log("MarketNest checkout error",e); return json(500,Map.of("message","Checkout could not be completed. Review your cart and try again.")); }
        }
    }
    private static Response json(int code,Object body) { return Response.status(code).entity(body).header("Cache-Control","no-store").build(); }
}
