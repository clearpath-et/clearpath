package et.clearpath.service;

import et.clearpath.dao.OfficeQueueDao;
import et.clearpath.model.ApiException;
import et.clearpath.model.CurrentUser;
import et.clearpath.model.OfficeQueueEntry;
import jakarta.servlet.http.HttpServletResponse;

import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Reads the queue owned by the authenticated staff member.
 */
public class OfficeQueueService {

  static final int MAX_SEARCH_LENGTH = 100;
  static final String BAD_FILTER = "Choose a valid queue status.";
  static final String BAD_SEARCH = "Search must be 100 characters or fewer.";

  private static final Set<String> STATUSES = Set.of("ALL", "PENDING", "APPROVED", "REJECTED");

  private final SessionLookup sessionLookup;
  private final QueueStore queueStore;

  public OfficeQueueService() {
    AuthService authService = new AuthService();
    OfficeQueueDao queueDao = new OfficeQueueDao();
    this.sessionLookup = authService::me;
    this.queueStore = new DaoStore(queueDao);
  }

  OfficeQueueService(SessionLookup sessionLookup, QueueStore queueStore) {
    this.sessionLookup = sessionLookup;
    this.queueStore = queueStore;
  }

  public List<OfficeQueueEntry> list(String token, String search, String status) {
    CurrentUser user = sessionLookup.find(token);
    if (user == null) {
      throw new ApiException(HttpServletResponse.SC_UNAUTHORIZED, "Sign in to continue.");
    }

    String normalizedSearch = search == null ? "" : search.trim();
    if (normalizedSearch.length() > MAX_SEARCH_LENGTH) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, BAD_SEARCH);
    }
    String normalizedStatus = status == null || status.isBlank()
        ? "PENDING"
        : status.trim().toUpperCase(Locale.ROOT);
    if (!STATUSES.contains(normalizedStatus)) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, BAD_FILTER);
    }

    try {
      if ("OFFICE_STAFF".equals(user.getRole())) {
        if (user.getOffice() == null) {
          throw forbidden();
        }
        return queueStore.findForOffice(
            user.getOffice().getId(), normalizedSearch, normalizedStatus);
      }
      if ("DEPARTMENT_HEAD".equals(user.getRole())) {
        if (user.getDepartment() == null) {
          throw forbidden();
        }
        return queueStore.findForDepartment(
            user.getDepartment().getId(), normalizedSearch, normalizedStatus);
      }
      throw forbidden();
    } catch (SQLException exception) {
      throw new ApiException(
          HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
          "Could not load your office queue. Try again.");
    }
  }

  private static ApiException forbidden() {
    return new ApiException(
        HttpServletResponse.SC_FORBIDDEN,
        "Only office staff and department heads can view an office queue.");
  }

  @FunctionalInterface
  interface SessionLookup {
    CurrentUser find(String token);
  }

  interface QueueStore {
    List<OfficeQueueEntry> findForOffice(long officeId, String search, String status)
        throws SQLException;

    List<OfficeQueueEntry> findForDepartment(long departmentId, String search, String status)
        throws SQLException;
  }

  private record DaoStore(OfficeQueueDao queueDao) implements QueueStore {
    @Override
    public List<OfficeQueueEntry> findForOffice(long officeId, String search, String status)
        throws SQLException {
      return queueDao.findForOffice(officeId, search, status);
    }

    @Override
    public List<OfficeQueueEntry> findForDepartment(long departmentId, String search, String status)
        throws SQLException {
      return queueDao.findForDepartment(departmentId, search, status);
    }
  }
}
