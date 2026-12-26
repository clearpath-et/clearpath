package et.clearpath.service;

import et.clearpath.dao.StepRecheckDao;
import et.clearpath.filter.RolePaths;
import et.clearpath.model.ApiException;
import et.clearpath.model.CurrentUser;
import et.clearpath.model.StepDecisionResult;
import jakarta.servlet.http.HttpServletResponse;

import java.sql.SQLException;

/**
 * Lets a student send one rejected step on their own active request back for re-check.
 */
public class StepRecheckService {

  static final String UNAUTHORIZED = "Sign in to continue.";
  static final String ROLE_FORBIDDEN = "Only students can request a step re-check.";
  static final String OWNER_FORBIDDEN =
      "You can only request a re-check on your own clearance request.";
  static final String BAD_ID = "Enter a valid step id.";
  static final String NOT_FOUND = "That clearance step was not found.";
  static final String SAVE_ERROR = "Could not request a re-check. Try again.";

  private final SessionLookup sessionLookup;
  private final RecheckStore recheckStore;

  public StepRecheckService() {
    AuthService authService = new AuthService();
    StepRecheckDao recheckDao = new StepRecheckDao();
    this.sessionLookup = authService::me;
    this.recheckStore = recheckDao::requestRecheck;
  }

  StepRecheckService(SessionLookup sessionLookup, RecheckStore recheckStore) {
    this.sessionLookup = sessionLookup;
    this.recheckStore = recheckStore;
  }

  public StepDecisionResult requestRecheck(String token, String idText) {
    CurrentUser user = sessionLookup.find(token);
    if (user == null) {
      throw new ApiException(HttpServletResponse.SC_UNAUTHORIZED, UNAUTHORIZED);
    }
    if (!RolePaths.STUDENT.equals(user.getRole())) {
      throw new ApiException(HttpServletResponse.SC_FORBIDDEN, ROLE_FORBIDDEN);
    }
    long stepId = parseId(idText);
    try {
      return recheckStore.requestRecheck(stepId, user.getId());
    } catch (StepRecheckDao.StepNotFoundException exception) {
      throw new ApiException(HttpServletResponse.SC_NOT_FOUND, NOT_FOUND);
    } catch (StepRecheckDao.StepForbiddenException exception) {
      throw new ApiException(HttpServletResponse.SC_FORBIDDEN, OWNER_FORBIDDEN);
    } catch (StepRecheckDao.StepConflictException exception) {
      throw new ApiException(HttpServletResponse.SC_CONFLICT, exception.getMessage());
    } catch (SQLException exception) {
      throw new ApiException(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, SAVE_ERROR);
    }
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

  @FunctionalInterface
  interface RecheckStore {
    StepDecisionResult requestRecheck(long stepId, long studentId) throws SQLException;
  }
}
