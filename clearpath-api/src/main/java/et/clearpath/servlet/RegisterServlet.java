package et.clearpath.servlet;

import et.clearpath.model.RegisterRequest;
import et.clearpath.service.RegisterService;
import et.clearpath.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * {@code POST /api/auth/register}.
 */
@WebServlet(name = "RegisterServlet", urlPatterns = "/api/auth/register")
public class RegisterServlet extends HttpServlet {

  private final RegisterService registerService = new RegisterService();

  @Override
  protected void doPost(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    RegisterRequest body = JsonUtil.read(request, RegisterRequest.class);
    JsonUtil.writeOk(response, registerService.register(body));
  }
}
