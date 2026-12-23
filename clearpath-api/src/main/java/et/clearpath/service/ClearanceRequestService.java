package et.clearpath.service;

import et.clearpath.dao.ClearanceRequestDao;
import et.clearpath.model.ApiException;
import et.clearpath.model.ClearanceRequest;
import et.clearpath.model.CurrentUser;
import et.clearpath.model.SubmitRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.sql.SQLException;
import java.util.List;

/**
 * Lets a signed-in student submit and read clearance requests.
 * Staff can open a request only when their office or department is allowed.
 */
public class ClearanceRequestService {

  static final String DUPLICATE =
      "You already have an active clearance request for this academic year.";
  static final String NOT_FOUND = "That clearance request was not found.";
  static final String FORBIDDEN = "You cannot open this clearance request.";
  static final String BAD_ID = "Enter a valid request id.";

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
    CurrentUser user = requireUser(token);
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

  public List<ClearanceRequest> mine(String token) {
    CurrentUser user = requireUser(token);
    if (!"STUDENT".equals(user.getRole())) {
      throw new ApiException(
          HttpServletResponse.SC_FORBIDDEN,
          "Only a student can list their own clearance requests.");
    }
    try {
      return requestStore.findByStudent(user.getId());
    } catch (SQLException exception) {
      throw new ApiException(
          HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
          "Could not load your clearance requests. Try again.");
    }
  }

  public ClearanceRequest findVisible(String token, String idText) {
    CurrentUser user = requireUser(token);
    long requestId = parseId(idText);
    try {
      ClearanceRequestDao.StoredRequest stored = requestStore.findById(requestId);
      if (stored == null) {
        throw notFound();
      }
      if (!canSee(user, stored)) {
        if ("STUDENT".equals(user.getRole())) {
          throw notFound();
        }
        throw new ApiException(HttpServletResponse.SC_FORBIDDEN, FORBIDDEN);
      }
      return stored.request();
    } catch (SQLException exception) {
      throw new ApiException(
          HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
          "Could not load the clearance request. Try again.");
    }
  }

  private CurrentUser requireUser(String token) {
    CurrentUser user = sessionLookup.find(token);
    if (user == null) {
      throw new ApiException(HttpServletResponse.SC_UNAUTHORIZED, "Sign in to continue.");
    }
    return user;
  }

  private boolean canSee(CurrentUser user, ClearanceRequestDao.StoredRequest stored)
      throws SQLException {
    String role = user.getRole();
    if ("STUDENT".equals(role)) {
      return stored.studentId() == user.getId();
    }
    if ("REGISTRAR".equals(role)) {
      return true;
    }
    if ("DEPARTMENT_HEAD".equals(role)) {
      return user.getDepartment() != null
          && stored.departmentId() != null
          && user.getDepartment().getId() == stored.departmentId();
    }
    if ("OFFICE_STAFF".equals(role)) {
      return user.getOffice() != null
          && requestStore.requestHasOffice(stored.request().getId(), user.getOffice().getId());
    }
    return false;
  }

  private static long parseId(String idText) {
    try {
      long id = Long.parseLong(idText);
      if (id < 1) {
        throw new NumberFormatException("id");
      }
      return id;
    } catch (NumberFormatException exception) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, BAD_ID);
    }
  }

  private static ApiException duplicate() {
    return new ApiException(HttpServletResponse.SC_CONFLICT, DUPLICATE);
  }

  private static ApiException notFound() {
    return new ApiException(HttpServletResponse.SC_NOT_FOUND, NOT_FOUND);
  }

  @FunctionalInterface
  interface SessionLookup {
    CurrentUser find(String token);
  }

  interface RequestStore {
    boolean hasActiveRequest(long studentId, String academicYear) throws SQLException;

    ClearanceRequest submit(long studentId, String type, String academicYear) throws SQLException;

    List<ClearanceRequest> findByStudent(long studentId) throws SQLException;

    ClearanceRequestDao.StoredRequest findById(long requestId) throws SQLException;

    boolean requestHasOffice(long requestId, long officeId) throws SQLException;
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

    @Override
    public List<ClearanceRequest> findByStudent(long studentId) throws SQLException {
      return requestDao.findByStudent(studentId);
    }

    @Override
    public ClearanceRequestDao.StoredRequest findById(long requestId) throws SQLException {
      return requestDao.findById(requestId);
    }

    @Override
    public boolean requestHasOffice(long requestId, long officeId) throws SQLException {
      return requestDao.requestHasOffice(requestId, officeId);
    }
  }
}
