package et.clearpath.service;

import et.clearpath.dao.RegistrarDao;
import et.clearpath.filter.RolePaths;
import et.clearpath.model.ApiException;
import et.clearpath.model.CurrentUser;
import et.clearpath.model.FinalizeRequestBody;
import et.clearpath.model.FinalizeResult;
import et.clearpath.model.RegistrarQueueItem;
import jakarta.servlet.http.HttpServletResponse;

import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Lets the registrar inspect requests ready for final approval or completed,
 * and finalize approved requests to issue a certificate.
 */
public class RegistrarService {

  static final int MAX_SEARCH_LENGTH = 100;
  static final int MAX_NOTE_LENGTH = 500;
  static final String UNAUTHORIZED = "Sign in to continue.";
  static final String FORBIDDEN = "Only the registrar can manage final clearance approvals.";
  static final String BAD_STATUS = "Status must be READY_FOR_REGISTRAR, COMPLETED, or ALL.";
  static final String BAD_SEARCH = "Search must be 100 characters or fewer.";
  static final String BAD_ID = "Enter a valid request id.";
  static final String NOTE_TOO_LONG = "Note must be 500 characters or fewer.";
  static final String NOT_FOUND = "That clearance request was not found.";

  private static final Set<String> STATUSES =
      Set.of("READY_FOR_REGISTRAR", "COMPLETED", "ALL");

  private final SessionLookup sessionLookup;
  private final RegistrarStore store;
  private final StudentDecisionMail studentMail;

  public RegistrarService() {
    AuthService authService = new AuthService();
    RegistrarDao registrarDao = new RegistrarDao();
    this.sessionLookup = authService::me;
    this.store = new DaoStore(registrarDao);
    this.studentMail = new StudentDecisionMail();
  }

  RegistrarService(SessionLookup sessionLookup, RegistrarStore store) {
    this(sessionLookup, store, StudentDecisionMail.noop());
  }

  RegistrarService(
      SessionLookup sessionLookup, RegistrarStore store, StudentDecisionMail studentMail) {
    this.sessionLookup = sessionLookup;
    this.store = store;
    this.studentMail = studentMail;
  }

  public List<RegistrarQueueItem> listRequests(String token, String search, String status) {
    requireRegistrar(token);

    String normalizedSearch = search == null ? "" : search.trim();
    if (normalizedSearch.length() > MAX_SEARCH_LENGTH) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, BAD_SEARCH);
    }

    String normalizedStatus = status == null || status.isBlank()
        ? "READY_FOR_REGISTRAR"
        : status.trim().toUpperCase(Locale.ROOT);
    if (!STATUSES.contains(normalizedStatus)) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, BAD_STATUS);
    }

    try {
      return store.listRequests(normalizedSearch, normalizedStatus);
    } catch (SQLException exception) {
      throw new ApiException(
          HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
          "Could not load the registrar queue. Try again.");
    }
  }

  public FinalizeResult finalizeRequest(
      String token, String idText, FinalizeRequestBody body) {
    CurrentUser registrar = requireRegistrar(token);
    long requestId = parseId(idText);
    String note = normalizeNote(body);

    try {
      FinalizeResult result = store.finalizeRequest(requestId, registrar.getId(), note);
      studentMail.sendCompleted(result.getRequestId(), result.getVerificationCode());
      return result;
    } catch (RegistrarDao.RequestNotFoundException exception) {
      throw new ApiException(HttpServletResponse.SC_NOT_FOUND, NOT_FOUND);
    } catch (RegistrarDao.RequestConflictException exception) {
      throw new ApiException(HttpServletResponse.SC_CONFLICT, exception.getMessage());
    } catch (SQLException exception) {
      throw new ApiException(
          HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
          "Could not finalize the clearance request. Try again.");
    }
  }

  private CurrentUser requireRegistrar(String token) {
    CurrentUser user = sessionLookup.find(token);
    if (user == null) {
      throw new ApiException(HttpServletResponse.SC_UNAUTHORIZED, UNAUTHORIZED);
    }
    if (!RolePaths.REGISTRAR.equals(user.getRole())) {
      throw new ApiException(HttpServletResponse.SC_FORBIDDEN, FORBIDDEN);
    }
    return user;
  }

  private static String normalizeNote(FinalizeRequestBody body) {
    if (body == null) {
      return null;
    }
    String raw = body.getNote() != null ? body.getNote() : body.getComment();
    if (raw == null) {
      return null;
    }
    String trimmed = raw.trim();
    if (trimmed.isEmpty()) {
      return null;
    }
    if (trimmed.length() > MAX_NOTE_LENGTH) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, NOTE_TOO_LONG);
    }
    return trimmed;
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

  interface RegistrarStore {
    List<RegistrarQueueItem> listRequests(String search, String status) throws SQLException;

    FinalizeResult finalizeRequest(long requestId, long registrarId, String note)
        throws SQLException;
  }

  private record DaoStore(RegistrarDao dao) implements RegistrarStore {
    @Override
    public List<RegistrarQueueItem> listRequests(String search, String status) throws SQLException {
      return dao.listRequests(search, status);
    }

    @Override
    public FinalizeResult finalizeRequest(long requestId, long registrarId, String note)
        throws SQLException {
      return dao.finalizeRequest(requestId, registrarId, note);
    }
  }
}
