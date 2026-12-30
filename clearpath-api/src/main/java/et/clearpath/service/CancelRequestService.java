package et.clearpath.service;

import et.clearpath.dao.CancelRequestDao;
import et.clearpath.filter.RolePaths;
import et.clearpath.model.ApiException;
import et.clearpath.model.ClearanceRequest;
import et.clearpath.model.CurrentUser;
import jakarta.servlet.http.HttpServletResponse;

import java.sql.SQLException;

/**
 * Lets the owning student cancel a request that no office has decided yet.
 */
public class CancelRequestService {

  static final String UNAUTHORIZED = "Sign in to continue.";
  static final String ROLE_FORBIDDEN = "Only a student can cancel a clearance request.";
  static final String BAD_ID = "Enter a valid request id.";
  static final String NOT_FOUND = "That clearance request was not found.";
  static final String SAVE_ERROR = "Could not cancel the clearance request. Try again.";

  private final SessionLookup sessionLookup;
  private final CancelStore cancelStore;

  public CancelRequestService() {
    AuthService authService = new AuthService();
    CancelRequestDao cancelDao = new CancelRequestDao();
    this.sessionLookup = authService::me;
    this.cancelStore = cancelDao::cancel;
  }

  CancelRequestService(SessionLookup sessionLookup, CancelStore cancelStore) {
    this.sessionLookup = sessionLookup;
    this.cancelStore = cancelStore;
  }

  public ClearanceRequest cancel(String token, String idText) {
    CurrentUser user = sessionLookup.find(token);
    if (user == null) {
      throw new ApiException(HttpServletResponse.SC_UNAUTHORIZED, UNAUTHORIZED);
    }
    if (!RolePaths.STUDENT.equals(user.getRole())) {
      throw new ApiException(HttpServletResponse.SC_FORBIDDEN, ROLE_FORBIDDEN);
    }
    long requestId = parseId(idText);
    try {
      return cancelStore.cancel(requestId, user.getId());
    } catch (CancelRequestDao.RequestNotFoundException exception) {
      throw new ApiException(HttpServletResponse.SC_NOT_FOUND, NOT_FOUND);
    } catch (CancelRequestDao.RequestConflictException exception) {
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
  interface CancelStore {
    ClearanceRequest cancel(long requestId, long studentId) throws SQLException;
  }
}
