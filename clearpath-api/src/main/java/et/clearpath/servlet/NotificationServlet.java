package et.clearpath.servlet;

import et.clearpath.model.ApiException;
import et.clearpath.service.NotificationService;
import et.clearpath.util.AuthCookie;
import et.clearpath.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * {@code GET /api/notifications} and {@code POST /api/notifications/{id}/read}.
 */
@WebServlet(name = "NotificationServlet", urlPatterns = {"/api/notifications", "/api/notifications/*"})
public class NotificationServlet extends HttpServlet {

  private final NotificationService notificationService;

  public NotificationServlet() {
    this(new NotificationService());
  }

  NotificationServlet(NotificationService notificationService) {
    this.notificationService = notificationService;
  }

  @Override
  protected void doGet(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    if (!isInboxPath(request.getPathInfo())) {
      throw notFound();
    }
    response.setHeader("Cache-Control", "no-store");
    JsonUtil.writeOk(response, notificationService.list(AuthCookie.read(request)));
  }

  @Override
  protected void doPost(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    String notificationId = readIdFrom(request.getPathInfo());
    response.setHeader("Cache-Control", "no-store");
    JsonUtil.writeOk(
        response, notificationService.markRead(AuthCookie.read(request), notificationId));
  }

  static boolean isInboxPath(String extra) {
    return extra == null || extra.isBlank() || "/".equals(extra);
  }

  static String readIdFrom(String extra) {
    if (extra == null || extra.isBlank()) {
      throw notFound();
    }
    String clean = extra.startsWith("/") ? extra.substring(1) : extra;
    if (clean.endsWith("/")) {
      clean = clean.substring(0, clean.length() - 1);
    }
    String[] parts = clean.split("/");
    if (parts.length != 2 || parts[0].isBlank() || !"read".equals(parts[1])) {
      throw notFound();
    }
    return parts[0];
  }

  private static ApiException notFound() {
    return new ApiException(
        HttpServletResponse.SC_NOT_FOUND, "That notification was not found.");
  }
}
