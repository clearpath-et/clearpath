package et.clearpath.servlet;

import et.clearpath.service.OfficeQueueService;
import et.clearpath.util.AuthCookie;
import et.clearpath.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * {@code GET /api/office/queue} for office staff and department heads.
 */
@WebServlet(name = "OfficeQueueServlet", urlPatterns = "/api/office/queue")
public class OfficeQueueServlet extends HttpServlet {

  private final OfficeQueueService queueService = new OfficeQueueService();

  @Override
  protected void doGet(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    JsonUtil.writeOk(response, queueService.list(
        AuthCookie.read(request),
        request.getParameter("search"),
        request.getParameter("status"),
        request.getParameter("page"),
        request.getParameter("pageSize")));
  }
}
