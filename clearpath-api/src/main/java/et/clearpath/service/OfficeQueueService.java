package et.clearpath.service;

import et.clearpath.dao.OfficeQueueDao;
import et.clearpath.filter.RolePaths;
import et.clearpath.model.ApiException;
import et.clearpath.model.CurrentUser;
import et.clearpath.model.OfficeQueuePage;
import jakarta.servlet.http.HttpServletResponse;

import java.sql.SQLException;
import java.util.Locale;
import java.util.Set;

/**
 * Reads the queue owned by the authenticated staff member.
 */
public class OfficeQueueService {

  static final int MAX_SEARCH_LENGTH = 100;
  static final int DEFAULT_PAGE = 1;
  static final int DEFAULT_PAGE_SIZE = 20;
  static final int MAX_PAGE_SIZE = 100;
  static final String BAD_FILTER = "Choose a valid queue status.";
  static final String BAD_SEARCH = "Search must be 100 characters or fewer.";
  static final String BAD_PAGE = "Page must be 1 or greater.";
  static final String BAD_PAGE_SIZE = "Page size must be between 1 and 100.";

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

  public OfficeQueuePage list(
      String token, String search, String status, String pageText, String pageSizeText) {
    CurrentUser user = StepOwnershipPolicy.requireReviewer(sessionLookup.find(token));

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
    int page = parsePage(pageText);
    int pageSize = parsePageSize(pageSizeText);

    try {
      if (RolePaths.DEPARTMENT_HEAD.equals(user.getRole())) {
        return queueStore.findForDepartment(
            user.getDepartment().getId(), normalizedSearch, normalizedStatus, page, pageSize);
      }
      return queueStore.findForOffice(
          user.getOffice().getId(), normalizedSearch, normalizedStatus, page, pageSize);
    } catch (SQLException exception) {
      throw new ApiException(
          HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
          "Could not load your office queue. Try again.");
    }
  }

  static int parsePage(String pageText) {
    if (pageText == null || pageText.isBlank()) {
      return DEFAULT_PAGE;
    }
    try {
      int page = Integer.parseInt(pageText.trim());
      if (page < 1) {
        throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, BAD_PAGE);
      }
      return page;
    } catch (NumberFormatException exception) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, BAD_PAGE);
    }
  }

  static int parsePageSize(String pageSizeText) {
    if (pageSizeText == null || pageSizeText.isBlank()) {
      return DEFAULT_PAGE_SIZE;
    }
    try {
      int pageSize = Integer.parseInt(pageSizeText.trim());
      if (pageSize < 1 || pageSize > MAX_PAGE_SIZE) {
        throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, BAD_PAGE_SIZE);
      }
      return pageSize;
    } catch (NumberFormatException exception) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, BAD_PAGE_SIZE);
    }
  }

  @FunctionalInterface
  interface SessionLookup {
    CurrentUser find(String token);
  }

  interface QueueStore {
    OfficeQueuePage findForOffice(
        long officeId, String search, String status, int page, int pageSize)
        throws SQLException;

    OfficeQueuePage findForDepartment(
        long departmentId, String search, String status, int page, int pageSize)
        throws SQLException;
  }

  private record DaoStore(OfficeQueueDao queueDao) implements QueueStore {
    @Override
    public OfficeQueuePage findForOffice(
        long officeId, String search, String status, int page, int pageSize)
        throws SQLException {
      return queueDao.findForOffice(officeId, search, status, page, pageSize);
    }

    @Override
    public OfficeQueuePage findForDepartment(
        long departmentId, String search, String status, int page, int pageSize)
        throws SQLException {
      return queueDao.findForDepartment(departmentId, search, status, page, pageSize);
    }
  }
}
