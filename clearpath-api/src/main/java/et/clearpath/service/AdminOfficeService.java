package et.clearpath.service;

import et.clearpath.dao.OfficeDao;
import et.clearpath.model.ApiException;
import et.clearpath.model.CurrentUser;
import et.clearpath.model.Office;
import jakarta.servlet.http.HttpServletResponse;

import java.sql.SQLException;
import java.util.List;

/**
 * Lists offices for the admin screens.
 */
public class AdminOfficeService {

  private final SessionLookup sessionLookup;
  private final OfficeListLookup officeLookup;

  public AdminOfficeService() {
    AuthService authService = new AuthService();
    OfficeDao officeDao = new OfficeDao();
    this.sessionLookup = authService::me;
    this.officeLookup = officeDao::list;
  }

  AdminOfficeService(SessionLookup sessionLookup, OfficeListLookup officeLookup) {
    this.sessionLookup = sessionLookup;
    this.officeLookup = officeLookup;
  }

  public List<Office> listForAdmin(String token) {
    CurrentUser user = sessionLookup.find(token);
    if (user == null) {
      throw new ApiException(HttpServletResponse.SC_UNAUTHORIZED, "Sign in to continue.");
    }
    if (!"ADMIN".equals(user.getRole())) {
      throw new ApiException(HttpServletResponse.SC_FORBIDDEN, "Admin access required.");
    }

    try {
      return officeLookup.list();
    } catch (SQLException exception) {
      throw new ApiException(
          HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
          "Could not list offices.");
    }
  }

  @FunctionalInterface
  interface SessionLookup {
    CurrentUser find(String token);
  }

  @FunctionalInterface
  interface OfficeListLookup {
    List<Office> list() throws SQLException;
  }
}
