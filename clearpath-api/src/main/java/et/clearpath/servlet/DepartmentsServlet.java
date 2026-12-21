package et.clearpath.servlet;

import et.clearpath.dao.DepartmentDao;
import et.clearpath.model.ApiException;
import et.clearpath.model.Department;
import et.clearpath.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

/**
 * {@code GET /api/departments} for the register form.
 */
@WebServlet(name = "DepartmentsServlet", urlPatterns = "/api/departments")
public class DepartmentsServlet extends HttpServlet {

  private final DepartmentDao departmentDao = new DepartmentDao();

  @Override
  protected void doGet(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    try {
      List<Department> departments = departmentDao.list();
      JsonUtil.writeOk(response, departments);
    } catch (SQLException exception) {
      throw new ApiException(
          HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
          "Could not list departments.");
    }
  }
}
