package et.clearpath.servlet;

import et.clearpath.service.ReportService;
import et.clearpath.util.AuthCookie;
import et.clearpath.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * {@code GET /api/admin/reports/summary} for {@code ADMIN} and {@code REGISTRAR}.
 */
@WebServlet(name = "ReportsServlet", urlPatterns = "/api/admin/reports/summary")
public class ReportsServlet extends HttpServlet {

  private final ReportService reportService = new ReportService();

  @Override
  protected void doGet(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    JsonUtil.writeOk(response, reportService.summary(AuthCookie.read(request)));
  }
}
