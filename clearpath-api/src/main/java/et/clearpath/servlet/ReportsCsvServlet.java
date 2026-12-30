package et.clearpath.servlet;

import et.clearpath.model.ReportSummary;
import et.clearpath.service.ReportService;
import et.clearpath.util.AuthCookie;
import et.clearpath.util.ReportCsv;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * {@code GET /api/admin/reports/summary.csv} for {@code ADMIN} and {@code REGISTRAR}.
 */
@WebServlet(name = "ReportsCsvServlet", urlPatterns = "/api/admin/reports/summary.csv")
public class ReportsCsvServlet extends HttpServlet {

  private final ReportService reportService;

  public ReportsCsvServlet() {
    this(new ReportService());
  }

  ReportsCsvServlet(ReportService reportService) {
    this.reportService = reportService;
  }

  @Override
  protected void doGet(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    ReportSummary summary = reportService.summary(AuthCookie.read(request));
    byte[] body = ReportCsv.write(summary).getBytes(StandardCharsets.UTF_8);
    response.setStatus(HttpServletResponse.SC_OK);
    response.setHeader("Cache-Control", "no-store");
    response.setCharacterEncoding("UTF-8");
    response.setContentType("text/csv; charset=UTF-8");
    response.setHeader("Content-Disposition", "attachment; filename=\"clearpath-report.csv\"");
    response.setContentLength(body.length);
    response.getOutputStream().write(body);
  }
}
