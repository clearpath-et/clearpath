package et.clearpath.servlet;

import et.clearpath.model.ApiResponse;
import et.clearpath.model.HealthStatus;
import et.clearpath.service.HealthService;
import et.clearpath.util.JsonWriter;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * {@code GET /api/health} → {@code {"success":true,"data":{"status":"ok"}}}.
 */
@WebServlet(name = "HealthServlet", urlPatterns = "/api/health")
public class HealthServlet extends HttpServlet {

  private final HealthService healthService = new HealthService();

  @Override
  protected void doGet(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    ApiResponse<HealthStatus> body = healthService.check();
    JsonWriter.write(response, body);
  }
}
