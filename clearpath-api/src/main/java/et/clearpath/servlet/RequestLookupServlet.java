package et.clearpath.servlet;

import et.clearpath.model.ApiException;
import et.clearpath.service.ClearanceRequestService;
import et.clearpath.util.AuthCookie;
import et.clearpath.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * {@code GET /api/requests/mine} and {@code GET /api/requests/{id}}.
 */
@WebServlet(
    name = "RequestLookupServlet",
    urlPatterns = {"/api/requests/mine", "/api/requests/*"})
public class RequestLookupServlet extends HttpServlet {

  private final ClearanceRequestService requestService = new ClearanceRequestService();

  @Override
  protected void doGet(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    String path = request.getServletPath();
    String extra = request.getPathInfo();
    String token = AuthCookie.read(request);

    if ("/api/requests/mine".equals(path) || "/mine".equals(extra)) {
      JsonUtil.writeOk(response, requestService.mine(token));
      return;
    }

    String idText = extra == null ? "" : extra.startsWith("/") ? extra.substring(1) : extra;
    if (idText.isBlank() || idText.contains("/")) {
      throw new ApiException(HttpServletResponse.SC_NOT_FOUND, "That clearance request was not found.");
    }

    JsonUtil.writeOk(response, requestService.findVisible(token, idText));
  }
}
