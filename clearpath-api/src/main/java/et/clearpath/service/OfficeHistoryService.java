package et.clearpath.service;

import et.clearpath.dao.OfficeHistoryDao;
import et.clearpath.filter.RolePaths;
import et.clearpath.model.ApiException;
import et.clearpath.model.CurrentUser;
import et.clearpath.model.OfficeHistory;
import jakarta.servlet.http.HttpServletResponse;

import java.sql.SQLException;

/**
 * Returns this office's earlier decisions for the student on a queue row.
 */
public class OfficeHistoryService {

  static final String BAD_ID = "Enter a valid request id.";
  static final String NOT_FOUND = "That clearance request was not found.";
  static final String FORBIDDEN = "You cannot open this clearance request.";
  static final String LOAD_ERROR = "Could not load earlier decisions. Try again.";

  private final SessionLookup sessionLookup;
  private final HistoryStore store;

  public OfficeHistoryService() {
    AuthService authService = new AuthService();
    this.sessionLookup = authService::me;
    this.store = new DaoStore(new OfficeHistoryDao());
  }

  OfficeHistoryService(SessionLookup sessionLookup, HistoryStore store) {
    this.sessionLookup = sessionLookup;
    this.store = store;
  }

  public OfficeHistory find(String token, String requestIdText) {
    CurrentUser user = StepOwnershipPolicy.requireReviewer(sessionLookup.find(token));
    long requestId = parseId(requestIdText);
    try {
      OfficeHistoryDao.VisibleRequest request = store.findVisibleRequest(requestId);
      if (request == null) {
        throw new ApiException(HttpServletResponse.SC_NOT_FOUND, NOT_FOUND);
      }
      if (!canSee(user, request)) {
        throw new ApiException(HttpServletResponse.SC_FORBIDDEN, FORBIDDEN);
      }
      return store.findForOffice(
          request.studentId(),
          user.getOffice().getId(),
          request.studentName(),
          request.universityId(),
          user.getOffice().getName());
    } catch (SQLException exception) {
      throw new ApiException(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, LOAD_ERROR);
    }
  }

  private boolean canSee(CurrentUser user, OfficeHistoryDao.VisibleRequest request)
      throws SQLException {
    if (RolePaths.DEPARTMENT_HEAD.equals(user.getRole())) {
      return user.getDepartment() != null
          && request.departmentId() != null
          && user.getDepartment().getId() == request.departmentId()
          && store.requestHasOffice(request.requestId(), user.getOffice().getId());
    }
    return store.requestHasOffice(request.requestId(), user.getOffice().getId());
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

  @FunctionalInterface
  interface SessionLookup {
    CurrentUser find(String token);
  }

  interface HistoryStore {
    OfficeHistoryDao.VisibleRequest findVisibleRequest(long requestId) throws SQLException;

    boolean requestHasOffice(long requestId, long officeId) throws SQLException;

    OfficeHistory findForOffice(
        long studentId,
        long officeId,
        String studentName,
        String universityId,
        String officeName) throws SQLException;
  }

  private record DaoStore(OfficeHistoryDao dao) implements HistoryStore {
    @Override
    public OfficeHistoryDao.VisibleRequest findVisibleRequest(long requestId) throws SQLException {
      return dao.findVisibleRequest(requestId);
    }

    @Override
    public boolean requestHasOffice(long requestId, long officeId) throws SQLException {
      return dao.requestHasOffice(requestId, officeId);
    }

    @Override
    public OfficeHistory findForOffice(
        long studentId,
        long officeId,
        String studentName,
        String universityId,
        String officeName) throws SQLException {
      return dao.findForOffice(studentId, officeId, studentName, universityId, officeName);
    }
  }
}
