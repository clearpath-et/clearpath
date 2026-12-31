package et.clearpath.service;

import et.clearpath.dao.AdminUserDao;
import et.clearpath.dao.SqlErrors;
import et.clearpath.filter.RolePaths;
import et.clearpath.model.AdminUser;
import et.clearpath.model.AdminUserRequest;
import et.clearpath.model.ApiException;
import et.clearpath.model.CurrentUser;
import et.clearpath.model.Office;
import et.clearpath.util.PasswordUtil;
import jakarta.servlet.http.HttpServletResponse;

import java.sql.SQLException;
import java.util.List;

/**
 * Lets an admin create, edit, and disable accounts. Password hashes are never returned.
 */
public class AdminUserService {

  static final String UNAUTHORIZED = "Sign in to continue.";
  static final String FORBIDDEN = "Admin access required.";
  static final String NOT_FOUND = "That user was not found.";
  static final String BAD_ID = "Enter a valid user id.";
  static final String LAST_ADMIN = "The last active admin cannot be disabled.";
  static final String LAST_ADMIN_ROLE = "The last active admin must stay an admin.";
  static final String LOAD_ERROR = "Could not load users. Try again.";
  static final String SAVE_ERROR = "Could not save the user. Try again.";

  private final SessionLookup sessionLookup;
  private final UserStore store;

  public AdminUserService() {
    AuthService authService = new AuthService();
    this.sessionLookup = authService::me;
    this.store = new DaoStore(new AdminUserDao());
  }

  AdminUserService(SessionLookup sessionLookup, UserStore store) {
    this.sessionLookup = sessionLookup;
    this.store = store;
  }

  public List<AdminUser> list(String token) {
    requireAdmin(token);
    try {
      return store.list();
    } catch (SQLException exception) {
      throw new ApiException(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, LOAD_ERROR);
    }
  }

  public AdminUser create(String token, AdminUserRequest body) {
    requireAdmin(token);
    AdminUserValidator.ValidUser valid = AdminUserValidator.validate(body, true);
    try {
      AdminUserValidator.Assignment assignment = resolveAssignment(valid);
      rejectDuplicates(valid.universityId(), valid.email(), null);
      return store.insert(
          valid.universityId(),
          valid.fullName(),
          valid.email(),
          valid.phone(),
          PasswordUtil.hash(valid.password()),
          valid.role(),
          assignment.departmentId(),
          assignment.officeId());
    } catch (SQLException exception) {
      throw writeError(exception);
    }
  }

  public AdminUser update(String token, String idText, AdminUserRequest body) {
    requireAdmin(token);
    long userId = parseId(idText);
    AdminUserValidator.ValidUser valid = AdminUserValidator.validate(body, false);
    try {
      AdminUser current = store.findById(userId);
      if (current == null) {
        throw notFound();
      }
      if (isLastActiveAdmin(current) && !RolePaths.ADMIN.equals(valid.role())) {
        throw new ApiException(HttpServletResponse.SC_CONFLICT, LAST_ADMIN_ROLE);
      }
      AdminUserValidator.Assignment assignment = resolveAssignment(valid);
      rejectDuplicates(valid.universityId(), valid.email(), userId);
      String passwordHash = valid.password() == null ? null : PasswordUtil.hash(valid.password());
      AdminUser updated = store.update(
          userId,
          valid.universityId(),
          valid.fullName(),
          valid.email(),
          valid.phone(),
          passwordHash,
          valid.role(),
          assignment.departmentId(),
          assignment.officeId());
      if (updated == null) {
        throw notFound();
      }
      return updated;
    } catch (SQLException exception) {
      throw writeError(exception);
    }
  }

  public AdminUser disable(String token, String idText) {
    requireAdmin(token);
    long userId = parseId(idText);
    try {
      AdminUser current = store.findById(userId);
      if (current == null) {
        throw notFound();
      }
      if (!current.isActive()) {
        return current;
      }
      if (isLastActiveAdmin(current)) {
        throw new ApiException(HttpServletResponse.SC_CONFLICT, LAST_ADMIN);
      }
      AdminUser disabled = store.disable(userId);
      if (disabled == null) {
        throw notFound();
      }
      return disabled;
    } catch (SQLException exception) {
      throw new ApiException(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, SAVE_ERROR);
    }
  }

  public AdminUser enable(String token, String idText) {
    requireAdmin(token);
    long userId = parseId(idText);
    try {
      AdminUser current = store.findById(userId);
      if (current == null) {
        throw notFound();
      }
      if (current.isActive()) {
        return current;
      }
      AdminUser enabled = store.enable(userId);
      if (enabled == null) {
        throw notFound();
      }
      return enabled;
    } catch (SQLException exception) {
      throw new ApiException(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, SAVE_ERROR);
    }
  }

  private AdminUserValidator.Assignment resolveAssignment(AdminUserValidator.ValidUser valid)
      throws SQLException {
    if (valid.departmentId() != null && valid.departmentId() > 0
        && !store.departmentExists(valid.departmentId())) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, "Select a department that exists.");
    }
    Office office = null;
    if (valid.officeId() != null && valid.officeId() > 0) {
      office = store.findOffice(valid.officeId());
      if (office == null) {
        throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, "Select an office that exists.");
      }
    }
    Long departmentId = valid.departmentId() == null || valid.departmentId() < 1
        ? null
        : valid.departmentId();
    return AdminUserValidator.assignment(valid.role(), departmentId, office);
  }

  private void rejectDuplicates(String universityId, String email, Long exceptUserId)
      throws SQLException {
    if (store.universityIdTaken(universityId, exceptUserId)) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, "University ID is already registered.");
    }
    if (store.emailTaken(email, exceptUserId)) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, "Email is already registered.");
    }
  }

  private boolean isLastActiveAdmin(AdminUser user) throws SQLException {
    return user.isActive()
        && RolePaths.ADMIN.equals(user.getRole())
        && store.countActiveAdmins() <= 1;
  }

  private CurrentUser requireAdmin(String token) {
    CurrentUser user = sessionLookup.find(token);
    if (user == null) {
      throw new ApiException(HttpServletResponse.SC_UNAUTHORIZED, UNAUTHORIZED);
    }
    if (!RolePaths.ADMIN.equals(user.getRole())) {
      throw new ApiException(HttpServletResponse.SC_FORBIDDEN, FORBIDDEN);
    }
    return user;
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

  private static ApiException notFound() {
    return new ApiException(HttpServletResponse.SC_NOT_FOUND, NOT_FOUND);
  }

  private static ApiException writeError(SQLException exception) {
    if (SqlErrors.uniqueViolation(exception)) {
      String message = exception.getMessage() == null ? "" : exception.getMessage().toLowerCase();
      if (message.contains("email")) {
        return new ApiException(HttpServletResponse.SC_BAD_REQUEST, "Email is already registered.");
      }
      return new ApiException(HttpServletResponse.SC_BAD_REQUEST, "University ID is already registered.");
    }
    return new ApiException(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, SAVE_ERROR);
  }

  @FunctionalInterface
  interface SessionLookup {
    CurrentUser find(String token);
  }

  interface UserStore {
    List<AdminUser> list() throws SQLException;

    AdminUser findById(long userId) throws SQLException;

    boolean universityIdTaken(String universityId, Long exceptUserId) throws SQLException;

    boolean emailTaken(String email, Long exceptUserId) throws SQLException;

    boolean departmentExists(long departmentId) throws SQLException;

    Office findOffice(long officeId) throws SQLException;

    int countActiveAdmins() throws SQLException;

    AdminUser insert(
        String universityId,
        String fullName,
        String email,
        String phone,
        String passwordHash,
        String role,
        Long departmentId,
        Long officeId) throws SQLException;

    AdminUser update(
        long userId,
        String universityId,
        String fullName,
        String email,
        String phone,
        String passwordHash,
        String role,
        Long departmentId,
        Long officeId) throws SQLException;

    AdminUser disable(long userId) throws SQLException;

    AdminUser enable(long userId) throws SQLException;
  }

  private record DaoStore(AdminUserDao dao) implements UserStore {
    @Override
    public List<AdminUser> list() throws SQLException {
      return dao.list();
    }

    @Override
    public AdminUser findById(long userId) throws SQLException {
      return dao.findById(userId);
    }

    @Override
    public boolean universityIdTaken(String universityId, Long exceptUserId) throws SQLException {
      return dao.universityIdTaken(universityId, exceptUserId);
    }

    @Override
    public boolean emailTaken(String email, Long exceptUserId) throws SQLException {
      return dao.emailTaken(email, exceptUserId);
    }

    @Override
    public boolean departmentExists(long departmentId) throws SQLException {
      return dao.departmentExists(departmentId);
    }

    @Override
    public Office findOffice(long officeId) throws SQLException {
      return dao.findOffice(officeId);
    }

    @Override
    public int countActiveAdmins() throws SQLException {
      return dao.countActiveAdmins();
    }

    @Override
    public AdminUser insert(
        String universityId,
        String fullName,
        String email,
        String phone,
        String passwordHash,
        String role,
        Long departmentId,
        Long officeId) throws SQLException {
      return dao.insert(
          universityId, fullName, email, phone, passwordHash, role, departmentId, officeId);
    }

    @Override
    public AdminUser update(
        long userId,
        String universityId,
        String fullName,
        String email,
        String phone,
        String passwordHash,
        String role,
        Long departmentId,
        Long officeId) throws SQLException {
      return dao.update(
          userId, universityId, fullName, email, phone, passwordHash, role, departmentId, officeId);
    }

    @Override
    public AdminUser disable(long userId) throws SQLException {
      return dao.disable(userId);
    }

    @Override
    public AdminUser enable(long userId) throws SQLException {
      return dao.enable(userId);
    }
  }
}
