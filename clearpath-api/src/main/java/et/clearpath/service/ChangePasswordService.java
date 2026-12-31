package et.clearpath.service;

import et.clearpath.dao.UserDao;
import et.clearpath.model.ApiException;
import et.clearpath.model.ChangePasswordRequest;
import et.clearpath.model.CurrentUser;
import et.clearpath.model.PasswordResetMessage;
import et.clearpath.util.PasswordUtil;
import jakarta.servlet.http.HttpServletResponse;

import java.sql.SQLException;

/**
 * Lets a signed-in user replace their password after the current one is checked with BCrypt.
 */
public class ChangePasswordService {

  static final String UNAUTHORIZED = "Sign in to continue.";
  static final String MISSING = "Enter your current password and a new password.";
  static final String WRONG_CURRENT = "Current password is incorrect.";
  static final String SAME_PASSWORD = "Choose a new password that is different from the current one.";
  static final String UPDATED = "Your password was updated. Sign in with the new password next time.";
  static final String TOO_LONG = "Password is too long.";

  private final SessionLookup sessionLookup;
  private final PasswordStore store;

  public ChangePasswordService() {
    AuthService authService = new AuthService();
    this.sessionLookup = authService::me;
    this.store = new DaoStore(new UserDao());
  }

  ChangePasswordService(SessionLookup sessionLookup, PasswordStore store) {
    this.sessionLookup = sessionLookup;
    this.store = store;
  }

  public PasswordResetMessage change(String token, ChangePasswordRequest body) {
    CurrentUser user = sessionLookup.find(token);
    if (user == null) {
      throw new ApiException(HttpServletResponse.SC_UNAUTHORIZED, UNAUTHORIZED);
    }

    String currentPassword = body == null || body.getCurrentPassword() == null
        ? ""
        : body.getCurrentPassword();
    String newPassword = body == null || body.getNewPassword() == null
        ? ""
        : body.getNewPassword();
    if (currentPassword.isBlank() || newPassword.isBlank()) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, MISSING);
    }
    try {
      PasswordUtil.requireLength(newPassword);
    } catch (IllegalArgumentException exception) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, exception.getMessage());
    }
    if (newPassword.length() > 128) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, TOO_LONG);
    }
    if (currentPassword.equals(newPassword)) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, SAME_PASSWORD);
    }

    try {
      String storedHash = store.findPasswordHash(user.getId());
      if (storedHash == null || !PasswordUtil.matches(currentPassword, storedHash)) {
        throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, WRONG_CURRENT);
      }
      boolean updated = store.updatePasswordHash(user.getId(), PasswordUtil.hash(newPassword));
      if (!updated) {
        throw new ApiException(
            HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
            "Could not update the password. Try again.");
      }
      return new PasswordResetMessage(UPDATED);
    } catch (SQLException exception) {
      throw new ApiException(
          HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
          "Could not update the password. Try again.");
    }
  }

  @FunctionalInterface
  interface SessionLookup {
    CurrentUser find(String token);
  }

  interface PasswordStore {
    String findPasswordHash(long userId) throws SQLException;

    boolean updatePasswordHash(long userId, String passwordHash) throws SQLException;
  }

  private record DaoStore(UserDao userDao) implements PasswordStore {
    @Override
    public String findPasswordHash(long userId) throws SQLException {
      return userDao.findPasswordHash(userId);
    }

    @Override
    public boolean updatePasswordHash(long userId, String passwordHash) throws SQLException {
      return userDao.updatePasswordHash(userId, passwordHash);
    }
  }
}
