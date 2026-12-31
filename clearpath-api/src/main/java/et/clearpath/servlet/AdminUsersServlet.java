package et.clearpath.servlet;

import et.clearpath.model.AdminUserRequest;
import et.clearpath.model.ApiException;
import et.clearpath.service.AdminUserService;
import et.clearpath.util.AuthCookie;
import et.clearpath.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * {@code GET/POST /api/admin/users}, {@code PUT /api/admin/users/{id}},
 * {@code POST /api/admin/users/{id}/disable}, and
 * {@code POST /api/admin/users/{id}/enable} for {@code ADMIN}.
 */
@WebServlet(name = "AdminUsersServlet", urlPatterns = {"/api/admin/users", "/api/admin/users/*"})
public class AdminUsersServlet extends HttpServlet {

  private final AdminUserService userService;

  public AdminUsersServlet() {
    this(new AdminUserService());
  }

  AdminUsersServlet(AdminUserService userService) {
    this.userService = userService;
  }

  @Override
  protected void doGet(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    if (!isCollection(request.getPathInfo())) {
      throw notFound();
    }
    response.setHeader("Cache-Control", "no-store");
    JsonUtil.writeOk(response, userService.list(AuthCookie.read(request)));
  }

  @Override
  protected void doPost(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    String extra = request.getPathInfo();
    if (isCollection(extra)) {
      AdminUserRequest body = JsonUtil.read(request, AdminUserRequest.class);
      JsonUtil.writeOk(response, userService.create(AuthCookie.read(request), body));
      return;
    }
    String[] parts = split(extra);
    if (parts.length == 2 && "disable".equals(parts[1])) {
      JsonUtil.writeOk(response, userService.disable(AuthCookie.read(request), parts[0]));
      return;
    }
    if (parts.length == 2 && "enable".equals(parts[1])) {
      JsonUtil.writeOk(response, userService.enable(AuthCookie.read(request), parts[0]));
      return;
    }
    throw notFound();
  }

  @Override
  protected void doPut(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    String[] parts = split(request.getPathInfo());
    if (parts.length != 1) {
      throw notFound();
    }
    AdminUserRequest body = JsonUtil.read(request, AdminUserRequest.class);
    JsonUtil.writeOk(response, userService.update(AuthCookie.read(request), parts[0], body));
  }

  static boolean isCollection(String extra) {
    return extra == null || extra.isBlank() || "/".equals(extra);
  }

  static String[] split(String extra) {
    if (extra == null || extra.isBlank()) {
      return new String[0];
    }
    String clean = extra.startsWith("/") ? extra.substring(1) : extra;
    if (clean.endsWith("/")) {
      clean = clean.substring(0, clean.length() - 1);
    }
    return clean.isBlank() ? new String[0] : clean.split("/");
  }

  private static ApiException notFound() {
    return new ApiException(HttpServletResponse.SC_NOT_FOUND, "That user action was not found.");
  }
}
