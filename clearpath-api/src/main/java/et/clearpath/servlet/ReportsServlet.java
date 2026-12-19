package et.clearpath.servlet;

import et.clearpath.dao.ReportDao;
import et.clearpath.model.ApiResponse;
import et.clearpath.model.ReportSummary;
import et.clearpath.util.JsonWriter;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;

/**
 * {@code GET /api/admin/reports/summary} for the admin report page.
 */
@WebServlet(name = "ReportsServlet", urlPatterns = "/api/admin/reports/summary")
public class ReportsServlet extends HttpServlet {

  private final ReportDao reportDao = new ReportDao();

  @Override
  protected void doGet(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    try {
      ReportSummary summary = reportDao.summary();
      JsonWriter.writeJson(response, HttpServletResponse.SC_OK, ApiResponse.ok(summary));
    } catch (SQLException exception) {
      JsonWriter.writeJson(
          response,
          HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
          ApiResponse.fail("Could not load the report"));
    }
  }
}
