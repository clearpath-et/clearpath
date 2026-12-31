package et.clearpath.service;

import et.clearpath.dao.OfficeDao;
import et.clearpath.dao.SqlErrors;
import et.clearpath.model.AdminOfficeRequest;
import et.clearpath.model.ApiException;
import et.clearpath.model.CurrentUser;
import et.clearpath.model.Office;
import jakarta.servlet.http.HttpServletResponse;

import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Lists offices for the admin screens and lets an admin add a campus office.
 */
public class AdminOfficeService {

  static final String UNAUTHORIZED = "Sign in to continue.";
  static final String FORBIDDEN = "Admin access required.";
  static final String MISSING_NAME = "Enter an office name.";
  static final String BAD_TYPE =
      "Enter an office type with letters and numbers, such as FINANCE.";
  static final String REGISTRAR_TYPE =
      "Registrar stays the final step. Choose another office type.";
  static final String DUPLICATE_NAME = "An office with that name already exists.";
  static final String DUPLICATE_TYPE = "An office with that type already exists.";

  private static final Pattern TYPE = Pattern.compile("^[A-Z][A-Z0-9_]{1,31}$");

  private final SessionLookup sessionLookup;
  private final OfficeStore officeStore;

  public AdminOfficeService() {
    AuthService authService = new AuthService();
    this.sessionLookup = authService::me;
    this.officeStore = new DaoStore(new OfficeDao());
  }

  AdminOfficeService(SessionLookup sessionLookup, OfficeListLookup officeLookup) {
    this(sessionLookup, new ListOnlyStore(officeLookup));
  }

  AdminOfficeService(SessionLookup sessionLookup, OfficeStore officeStore) {
    this.sessionLookup = sessionLookup;
    this.officeStore = officeStore;
  }

  public List<Office> listForAdmin(String token) {
    requireAdmin(token);
    try {
      return officeStore.list();
    } catch (SQLException exception) {
      throw new ApiException(
          HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
          "Could not list offices.");
    }
  }

  public Office create(String token, AdminOfficeRequest body) {
    requireAdmin(token);
    String name = body == null || body.getName() == null ? "" : body.getName().trim();
    if (name.length() < 2 || name.length() > 80) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, MISSING_NAME);
    }
    String type = normalizeType(body == null ? null : body.getType(), name);
    if ("REGISTRAR".equals(type)) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, REGISTRAR_TYPE);
    }
    if (!TYPE.matcher(type).matches()) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, BAD_TYPE);
    }

    try {
      if (officeStore.nameTaken(name)) {
        throw new ApiException(HttpServletResponse.SC_CONFLICT, DUPLICATE_NAME);
      }
      if (officeStore.typeTaken(type)) {
        throw new ApiException(HttpServletResponse.SC_CONFLICT, DUPLICATE_TYPE);
      }
      return officeStore.insert(name, type);
    } catch (SQLException exception) {
      if (SqlErrors.uniqueViolation(exception)) {
        throw new ApiException(HttpServletResponse.SC_CONFLICT, DUPLICATE_NAME);
      }
      throw new ApiException(
          HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
          "Could not save the office. Try again.");
    }
  }

  static String normalizeType(String rawType, String name) {
    String source = rawType == null || rawType.isBlank() ? name : rawType;
    return source.trim()
        .toUpperCase(Locale.ROOT)
        .replaceAll("[^A-Z0-9]+", "_")
        .replaceAll("^_+|_+$", "");
  }

  private CurrentUser requireAdmin(String token) {
    CurrentUser user = sessionLookup.find(token);
    if (user == null) {
      throw new ApiException(HttpServletResponse.SC_UNAUTHORIZED, UNAUTHORIZED);
    }
    if (!"ADMIN".equals(user.getRole())) {
      throw new ApiException(HttpServletResponse.SC_FORBIDDEN, FORBIDDEN);
    }
    return user;
  }

  @FunctionalInterface
  interface SessionLookup {
    CurrentUser find(String token);
  }

  @FunctionalInterface
  interface OfficeListLookup {
    List<Office> list() throws SQLException;
  }

  interface OfficeStore {
    List<Office> list() throws SQLException;

    boolean nameTaken(String name) throws SQLException;

    boolean typeTaken(String type) throws SQLException;

    Office insert(String name, String type) throws SQLException;
  }

  private record DaoStore(OfficeDao dao) implements OfficeStore {
    @Override
    public List<Office> list() throws SQLException {
      return dao.list();
    }

    @Override
    public boolean nameTaken(String name) throws SQLException {
      return dao.nameTaken(name);
    }

    @Override
    public boolean typeTaken(String type) throws SQLException {
      return dao.typeTaken(type);
    }

    @Override
    public Office insert(String name, String type) throws SQLException {
      return dao.insert(name, type);
    }
  }

  private record ListOnlyStore(OfficeListLookup lookup) implements OfficeStore {
    @Override
    public List<Office> list() throws SQLException {
      return lookup.list();
    }

    @Override
    public boolean nameTaken(String name) {
      return false;
    }

    @Override
    public boolean typeTaken(String type) {
      return false;
    }

    @Override
    public Office insert(String name, String type) {
      throw new UnsupportedOperationException("Office create is not available.");
    }
  }
}
