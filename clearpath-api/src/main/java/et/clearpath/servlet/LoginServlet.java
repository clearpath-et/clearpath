package et.clearpath.servlet;

import et.clearpath.model.LoginRequest;
import et.clearpath.service.AuthService;
import et.clearpath.util.AuthCookie;
import et.clearpath.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * {@code POST /api/auth/login}.
 */
@WebServlet(name = "LoginServlet", urlPatterns = "/api/auth/login")
public class LoginServlet extends HttpServlet {

  private final AuthService authService = new AuthService();

  @Override
  protected void doPost(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    LoginRequest body = JsonUtil.read(request, LoginRequest.class);
    AuthService.LoginResult result = authService.login(body);
    AuthCookie.set(request, response, result.token());
    JsonUtil.writeOk(response, result.user());
  }
}
