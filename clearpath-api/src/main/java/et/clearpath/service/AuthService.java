package et.clearpath.service;

import et.clearpath.dao.UserDao;
import et.clearpath.model.ApiException;
import et.clearpath.model.CurrentUser;
import et.clearpath.model.LoginRequest;
import et.clearpath.util.JwtUtil;
import et.clearpath.util.PasswordUtil;
import jakarta.servlet.http.HttpServletResponse;

import java.sql.SQLException;

/**
 * Signs a user in, reads the current session, and never returns a password hash.
 */
public class AuthService {

  static final String GENERIC_LOGIN_ERROR = "University ID or password is incorrect.";

  private final UserDao userDao = new UserDao();

  public LoginResult login(LoginRequest body) {
    String login = first(body.getUniversityId(), body.getEmail(), body.getLogin());
    String password = body.getPassword() == null ? "" : body.getPassword();
    if (login == null || password.isBlank()) {
      throw new ApiException(
          HttpServletResponse.SC_BAD_REQUEST,
          "Enter your university ID or email, and your password.");
    }

    try {
      UserDao.Account account = userDao.findForLogin(login);
      if (account == null || !PasswordUtil.matches(password, account.passwordHash())) {
        throw new ApiException(HttpServletResponse.SC_UNAUTHORIZED, GENERIC_LOGIN_ERROR);
      }
      if (!account.user().isActive()) {
        throw new ApiException(HttpServletResponse.SC_FORBIDDEN, "This account is disabled.");
      }
      UserDao.SessionUser session = userDao.findCurrentUser(account.user().getId());
      if (session == null || !session.active()) {
        throw new ApiException(HttpServletResponse.SC_FORBIDDEN, "This account is disabled.");
      }
      String token = JwtUtil.create(session.user().getId(), session.user().getRole());
      return new LoginResult(session.user(), token);
    } catch (SQLException exception) {
      throw new ApiException(
          HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
          "Could not sign you in. Try again.");
    }
  }

  public CurrentUser me(String token) {
    long userId = JwtUtil.requireUserId(token);
    try {
      UserDao.SessionUser session = userDao.findCurrentUser(userId);
      if (session == null) {
        throw new ApiException(HttpServletResponse.SC_UNAUTHORIZED, "Sign in to continue.");
      }
      if (!session.active()) {
        throw new ApiException(HttpServletResponse.SC_FORBIDDEN, "This account is disabled.");
      }
      return session.user();
    } catch (SQLException exception) {
      throw new ApiException(
          HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
          "Could not load your account. Try again.");
    }
  }

  private static String first(String... values) {
    for (String value : values) {
      if (value != null && !value.isBlank()) {
        return value.trim();
      }
    }
    return null;
  }

  public record LoginResult(CurrentUser user, String token) {
  }
}
