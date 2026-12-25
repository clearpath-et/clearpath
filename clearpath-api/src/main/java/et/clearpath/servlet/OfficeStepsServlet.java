package et.clearpath.servlet;

import et.clearpath.service.OfficeStepService;
import et.clearpath.util.AuthCookie;
import et.clearpath.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * {@code GET /api/office/steps?status=PENDING} for {@code OFFICE_STAFF} and {@code DEPARTMENT_HEAD}.
 */
@WebServlet(name = "OfficeStepsServlet", urlPatterns = "/api/office/steps")
public class OfficeStepsServlet extends HttpServlet {

  private final OfficeStepService stepService = new OfficeStepService();

  @Override
  protected void doGet(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    String status = request.getParameter("status");
    JsonUtil.writeOk(response, stepService.list(AuthCookie.read(request), status));
  }
}
