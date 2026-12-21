package et.clearpath.servlet;

import et.clearpath.util.AuthCookie;
import et.clearpath.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Map;

/**
 * {@code POST /api/auth/logout}.
 */
@WebServlet(name = "LogoutServlet", urlPatterns = "/api/auth/logout")
public class LogoutServlet extends HttpServlet {

  @Override
  protected void doPost(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    AuthCookie.clear(request, response);
    JsonUtil.writeOk(response, Map.of("loggedOut", true));
  }
}
