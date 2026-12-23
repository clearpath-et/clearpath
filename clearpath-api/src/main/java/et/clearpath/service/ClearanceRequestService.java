package et.clearpath.service;

import et.clearpath.dao.ClearanceRequestDao;
import et.clearpath.model.ApiException;
import et.clearpath.model.ClearanceRequest;
import et.clearpath.model.CurrentUser;
import et.clearpath.model.SubmitRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.sql.SQLException;

/**
 * Lets a signed-in student submit one clearance request for an academic year.
 */
public class ClearanceRequestService {

  static final String DUPLICATE =
      "You already have an active clearance request for this academic year.";

  private final SessionLookup sessionLookup;
  private final RequestStore requestStore;

  public ClearanceRequestService() {
    AuthService authService = new AuthService();
    ClearanceRequestDao requestDao = new ClearanceRequestDao();
    this.sessionLookup = authService::me;
    this.requestStore = new DaoStore(requestDao);
  }

  ClearanceRequestService(SessionLookup sessionLookup, RequestStore requestStore) {
    this.sessionLookup = sessionLookup;
    this.requestStore = requestStore;
  }

  public ClearanceRequest submit(String token, SubmitRequest body) {
    CurrentUser user = sessionLookup.find(token);
    if (user == null) {
      throw new ApiException(HttpServletResponse.SC_UNAUTHORIZED, "Sign in to continue.");
    }
    if (!"STUDENT".equals(user.getRole())) {
      throw new ApiException(
          HttpServletResponse.SC_FORBIDDEN,
          "Only a student can submit a clearance request.");
    }

    SubmitRequestValidator.ValidSubmit valid = SubmitRequestValidator.validate(body);
    try {
      if (requestStore.hasActiveRequest(user.getId(), valid.academicYear())) {
        throw duplicate();
      }
      return requestStore.submit(user.getId(), valid.type(), valid.academicYear());
    } catch (ClearanceRequestDao.ActiveRequestExistsException exception) {
      throw duplicate();
    } catch (SQLException exception) {
      throw new ApiException(
          HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
          "Could not submit the clearance request. Try again.");
    }
  }

  private static ApiException duplicate() {
    return new ApiException(HttpServletResponse.SC_CONFLICT, DUPLICATE);
  }

  @FunctionalInterface
  interface SessionLookup {
    CurrentUser find(String token);
  }

  interface RequestStore {
    boolean hasActiveRequest(long studentId, String academicYear) throws SQLException;

    ClearanceRequest submit(long studentId, String type, String academicYear) throws SQLException;
  }

  private record DaoStore(ClearanceRequestDao requestDao) implements RequestStore {
    @Override
    public boolean hasActiveRequest(long studentId, String academicYear) throws SQLException {
      return requestDao.hasActiveRequest(studentId, academicYear);
    }

    @Override
    public ClearanceRequest submit(long studentId, String type, String academicYear)
        throws SQLException {
      return requestDao.submit(studentId, type, academicYear);
    }
  }
}
