package et.clearpath.servlet;

import et.clearpath.model.ReportSummary;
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

  private final ReportService reportService;

  public ReportsServlet() {
    this(new ReportService());
  }

  ReportsServlet(ReportService reportService) {
    this.reportService = reportService;
  }

  @Override
  protected void doGet(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    ReportSummary summary = reportService.summary(AuthCookie.read(request));
    response.setHeader("Cache-Control", "no-store");
    JsonUtil.writeOk(response, summary);
  }
}
