package et.clearpath.servlet;

import et.clearpath.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Unknown {@code /api/*} paths still use the shared error shape.
 */
@WebServlet(name = "ApiNotFoundServlet", urlPatterns = "/api/*")
public class ApiNotFoundServlet extends HttpServlet {

  @Override
  protected void service(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    JsonUtil.writeError(
        response,
        HttpServletResponse.SC_NOT_FOUND,
        "That API path was not found.");
  }
}
