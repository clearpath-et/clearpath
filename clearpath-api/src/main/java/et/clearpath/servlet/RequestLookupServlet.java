package et.clearpath.servlet;

import et.clearpath.model.ApiException;
import et.clearpath.model.FinalizeRequestBody;
import et.clearpath.service.CancelRequestService;
import et.clearpath.service.ClearanceRequestService;
import et.clearpath.service.RegistrarService;
import et.clearpath.util.AuthCookie;
import et.clearpath.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * {@code GET /api/requests/mine}, {@code GET /api/requests/{id}},
 * {@code POST /api/requests/{id}/cancel}, and {@code POST /api/requests/{id}/finalize}.
 */
@WebServlet(
    name = "RequestLookupServlet",
    urlPatterns = {"/api/requests/mine", "/api/requests/*"})
public class RequestLookupServlet extends HttpServlet {

  private final ClearanceRequestService requestService = new ClearanceRequestService();
  private final RegistrarService registrarService = new RegistrarService();
  private final CancelRequestService cancelService = new CancelRequestService();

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

  @Override
  protected void doPost(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    String path = request.getServletPath();
    String extra = request.getPathInfo();
    if ("/api/requests/mine".equals(path)) {
      throw actionNotFound();
    }
    String[] parts = split(extra);
    if (parts.length == 2 && "finalize".equals(parts[1])) {
      FinalizeRequestBody body = JsonUtil.readOptional(request, FinalizeRequestBody.class);
      JsonUtil.writeOk(
          response,
          registrarService.finalizeRequest(AuthCookie.read(request), parts[0], body));
      return;
    }
    if (parts.length == 2 && "cancel".equals(parts[1])) {
      JsonUtil.writeOk(response, cancelService.cancel(AuthCookie.read(request), parts[0]));
      return;
    }
    throw actionNotFound();
  }

  private static String[] split(String extra) {
    if (extra == null || extra.isBlank()) {
      return new String[0];
    }
    String clean = extra.startsWith("/") ? extra.substring(1) : extra;
    if (clean.endsWith("/")) {
      clean = clean.substring(0, clean.length() - 1);
    }
    return clean.isBlank() ? new String[0] : clean.split("/");
  }

  private static ApiException actionNotFound() {
    return new ApiException(
        HttpServletResponse.SC_NOT_FOUND, "That clearance request action was not found.");
  }
}
