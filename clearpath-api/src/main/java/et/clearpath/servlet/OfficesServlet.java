package et.clearpath.servlet;

import et.clearpath.dao.OfficeDao;
import et.clearpath.model.ApiException;
import et.clearpath.model.Office;
import et.clearpath.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

/**
 * Sample pool query: {@code GET /api/offices}.
 */
@WebServlet(name = "OfficesServlet", urlPatterns = "/api/offices")
public class OfficesServlet extends HttpServlet {

  private final OfficeDao officeDao = new OfficeDao();

  @Override
  protected void doGet(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    try {
      List<Office> offices = officeDao.list();
      JsonUtil.writeOk(response, offices);
    } catch (SQLException exception) {
      throw new ApiException(
          HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
          "Could not list offices.");
    }
  }
}
