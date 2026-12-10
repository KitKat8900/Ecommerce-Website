package restService;

import java.util.Collections;

import javax.annotation.Priority;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import javax.ws.rs.Priorities;
import javax.ws.rs.container.ContainerRequestContext;
import javax.ws.rs.container.ContainerRequestFilter;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.Provider;

// guards /admin/* and any write to /products behind an admin session
@Provider
@Priority(Priorities.AUTHENTICATION)
public class AdminAuthFilter implements ContainerRequestFilter {

    public static final String SESSION_ADMIN_ID = "adminId";

    @Context
    private HttpServletRequest request;

    @Override
    public void filter(ContainerRequestContext ctx) {
        String path = ctx.getUriInfo().getPath();
        if (path.startsWith("/")) {
            path = path.substring(1);
        }
        String method = ctx.getMethod();

        boolean adminPath = path.equals("admin") || path.startsWith("admin/");
        boolean publicAdminPath = path.equals("admin/login") || path.equals("admin/session");
        boolean productWrite = (path.equals("products") || path.startsWith("products/"))
            && !"GET".equals(method) && !"OPTIONS".equals(method) && !"HEAD".equals(method);

        if ((adminPath && !publicAdminPath) || productWrite) {
            if (!isAdmin(request)) {
                ctx.abortWith(Response.status(Response.Status.UNAUTHORIZED)
                    .type(MediaType.APPLICATION_JSON)
                    .entity(Collections.singletonMap("error", "Admin login required"))
                    .build());
            }
        }
    }

    static boolean isAdmin(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session != null && session.getAttribute(SESSION_ADMIN_ID) != null;
    }
}
