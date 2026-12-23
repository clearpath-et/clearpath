package et.clearpath.servlet;

import et.clearpath.model.SubmitRequest;
import et.clearpath.service.ClearanceRequestService;
import et.clearpath.util.AuthCookie;
import et.clearpath.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * {@code POST /api/requests} for {@code STUDENT}.
 */
@WebServlet(name = "RequestsServlet", urlPatterns = "/api/requests")
public class RequestsServlet extends HttpServlet {

  private final ClearanceRequestService requestService = new ClearanceRequestService();

  @Override
  protected void doPost(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    SubmitRequest body = JsonUtil.read(request, SubmitRequest.class);
    JsonUtil.writeOk(response, requestService.submit(AuthCookie.read(request), body));
  }
}
