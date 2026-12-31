package et.clearpath.servlet;

import et.clearpath.model.ChangePasswordRequest;
import et.clearpath.service.ChangePasswordService;
import et.clearpath.util.AuthCookie;
import et.clearpath.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * {@code POST /api/auth/change-password}.
 */
@WebServlet(name = "ChangePasswordServlet", urlPatterns = "/api/auth/change-password")
public class ChangePasswordServlet extends HttpServlet {

  private final ChangePasswordService changePasswordService;

  public ChangePasswordServlet() {
    this(new ChangePasswordService());
  }

  ChangePasswordServlet(ChangePasswordService changePasswordService) {
    this.changePasswordService = changePasswordService;
  }

  @Override
  protected void doPost(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    ChangePasswordRequest body = JsonUtil.read(request, ChangePasswordRequest.class);
    JsonUtil.writeOk(response, changePasswordService.change(AuthCookie.read(request), body));
  }
}
