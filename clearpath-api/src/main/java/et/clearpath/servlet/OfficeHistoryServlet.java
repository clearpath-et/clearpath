package et.clearpath.servlet;

import et.clearpath.service.OfficeHistoryService;
import et.clearpath.util.AuthCookie;
import et.clearpath.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * {@code GET /api/office/history?requestId=} for office staff and department heads.
 */
@WebServlet(name = "OfficeHistoryServlet", urlPatterns = "/api/office/history")
public class OfficeHistoryServlet extends HttpServlet {

  private final OfficeHistoryService historyService;

  public OfficeHistoryServlet() {
    this(new OfficeHistoryService());
  }

  OfficeHistoryServlet(OfficeHistoryService historyService) {
    this.historyService = historyService;
  }

  @Override
  protected void doGet(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    response.setHeader("Cache-Control", "no-store");
    JsonUtil.writeOk(
        response,
        historyService.find(AuthCookie.read(request), request.getParameter("requestId")));
  }
}
