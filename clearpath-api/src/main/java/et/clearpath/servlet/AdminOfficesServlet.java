package et.clearpath.servlet;

import et.clearpath.model.AdminOfficeRequest;
import et.clearpath.model.Office;
import et.clearpath.service.AdminOfficeService;
import et.clearpath.util.AuthCookie;
import et.clearpath.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

/**
 * {@code GET/POST /api/admin/offices} for {@code ADMIN}.
 */
@WebServlet(name = "AdminOfficesServlet", urlPatterns = "/api/admin/offices")
public class AdminOfficesServlet extends HttpServlet {

  private final AdminOfficeService adminOfficeService = new AdminOfficeService();

  @Override
  protected void doGet(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    List<Office> offices = adminOfficeService.listForAdmin(AuthCookie.read(request));
    JsonUtil.writeOk(response, offices);
  }

  @Override
  protected void doPost(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    AdminOfficeRequest body = JsonUtil.read(request, AdminOfficeRequest.class);
    Office created = adminOfficeService.create(AuthCookie.read(request), body);
    JsonUtil.writeOk(response, created);
  }
}
