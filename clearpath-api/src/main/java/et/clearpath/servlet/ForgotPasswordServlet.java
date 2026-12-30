package et.clearpath.servlet;

import et.clearpath.model.ForgotPasswordRequest;
import et.clearpath.service.PasswordResetService;
import et.clearpath.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * {@code POST /api/auth/forgot-password}.
 */
@WebServlet(name = "ForgotPasswordServlet", urlPatterns = "/api/auth/forgot-password")
public class ForgotPasswordServlet extends HttpServlet {

  private final PasswordResetService resetService;

  public ForgotPasswordServlet() {
    this(new PasswordResetService());
  }

  ForgotPasswordServlet(PasswordResetService resetService) {
    this.resetService = resetService;
  }

  @Override
  protected void doPost(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    ForgotPasswordRequest body = JsonUtil.read(request, ForgotPasswordRequest.class);
    JsonUtil.writeOk(response, resetService.forgot(body));
  }
}
