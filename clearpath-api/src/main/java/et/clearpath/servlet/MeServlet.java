package et.clearpath.servlet;

import et.clearpath.service.AuthService;
import et.clearpath.util.AuthCookie;
import et.clearpath.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * {@code GET /api/auth/me}.
 */
@WebServlet(name = "MeServlet", urlPatterns = "/api/auth/me")
public class MeServlet extends HttpServlet {

  private final AuthService authService = new AuthService();

  @Override
  protected void doGet(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    JsonUtil.writeOk(response, authService.me(AuthCookie.read(request)));
  }
}
