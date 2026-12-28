package et.clearpath.servlet;

import et.clearpath.service.RegistrarService;
import et.clearpath.util.AuthCookie;
import et.clearpath.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * {@code GET /api/registrar/requests} for {@code REGISTRAR}.
 */
@WebServlet(name = "RegistrarRequestsServlet", urlPatterns = "/api/registrar/requests")
public class RegistrarRequestsServlet extends HttpServlet {

  private final RegistrarService registrarService = new RegistrarService();

  @Override
  protected void doGet(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    JsonUtil.writeOk(
        response,
        registrarService.listRequests(
            AuthCookie.read(request),
            request.getParameter("search"),
            request.getParameter("status")));
  }
}
