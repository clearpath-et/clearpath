package et.clearpath.servlet;

import et.clearpath.service.VerifyService;
import et.clearpath.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * {@code GET /api/verify/{code}}. No login cookie is required.
 */
@WebServlet(name = "VerifyServlet", urlPatterns = {"/api/verify", "/api/verify/*"})
public class VerifyServlet extends HttpServlet {

  private final VerifyService verifyService;

  public VerifyServlet() {
    this(new VerifyService());
  }

  VerifyServlet(VerifyService verifyService) {
    this.verifyService = verifyService;
  }

  @Override
  protected void doGet(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    response.setHeader("Cache-Control", "no-store");
    JsonUtil.writeOk(response, verifyService.verify(codeFrom(request.getPathInfo())));
  }

  static String codeFrom(String extra) {
    if (extra == null || extra.isBlank() || "/".equals(extra)) {
      return "";
    }
    String clean = extra.startsWith("/") ? extra.substring(1) : extra;
    if (clean.endsWith("/")) {
      clean = clean.substring(0, clean.length() - 1);
    }
    if (clean.isBlank() || clean.contains("/")) {
      return "";
    }
    return clean;
  }
}
