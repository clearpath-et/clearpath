package et.clearpath.service;

import et.clearpath.dao.ReportDao;
import et.clearpath.filter.RolePaths;
import et.clearpath.model.ApiException;
import et.clearpath.model.CurrentUser;
import et.clearpath.model.ReportSummary;
import jakarta.servlet.http.HttpServletResponse;

import java.sql.SQLException;

/**
 * Returns request summary counts for {@code ADMIN} and {@code REGISTRAR}.
 */
public class ReportService {

  static final String UNAUTHORIZED = "Sign in to continue.";
  static final String FORBIDDEN = "Only admin and registrar can view the report summary.";
  static final String LOAD_ERROR = "Could not load the report.";

  private final SessionLookup sessionLookup;
  private final SummaryStore summaryStore;

  public ReportService() {
    AuthService authService = new AuthService();
    ReportDao reportDao = new ReportDao();
    this.sessionLookup = authService::me;
    this.summaryStore = reportDao::summary;
  }

  ReportService(SessionLookup sessionLookup, SummaryStore summaryStore) {
    this.sessionLookup = sessionLookup;
    this.summaryStore = summaryStore;
  }

  public ReportSummary summary(String token) {
    CurrentUser user = sessionLookup.find(token);
    if (user == null) {
      throw new ApiException(HttpServletResponse.SC_UNAUTHORIZED, UNAUTHORIZED);
    }
    if (!RolePaths.canViewReports(user.getRole())) {
      throw new ApiException(HttpServletResponse.SC_FORBIDDEN, FORBIDDEN);
    }
    try {
      ReportSummary summary = summaryStore.summary();
      if (summary == null) {
        throw new ApiException(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, LOAD_ERROR);
      }
      return summary;
    } catch (SQLException exception) {
      throw new ApiException(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, LOAD_ERROR);
    }
  }

  @FunctionalInterface
  interface SessionLookup {
    CurrentUser find(String token);
  }

  @FunctionalInterface
  interface SummaryStore {
    ReportSummary summary() throws SQLException;
  }
}
