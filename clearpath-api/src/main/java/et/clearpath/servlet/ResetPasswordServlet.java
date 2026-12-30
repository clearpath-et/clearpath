package et.clearpath.servlet;

import et.clearpath.model.ResetPasswordRequest;
import et.clearpath.service.PasswordResetService;
import et.clearpath.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * {@code POST /api/auth/reset-password}.
 */
@WebServlet(name = "ResetPasswordServlet", urlPatterns = "/api/auth/reset-password")
public class ResetPasswordServlet extends HttpServlet {

  private final PasswordResetService resetService;

  public ResetPasswordServlet() {
    this(new PasswordResetService());
  }

  ResetPasswordServlet(PasswordResetService resetService) {
    this.resetService = resetService;
  }

  @Override
  protected void doPost(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    ResetPasswordRequest body = JsonUtil.read(request, ResetPasswordRequest.class);
    JsonUtil.writeOk(response, resetService.reset(body));
  }
}
