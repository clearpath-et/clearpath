package et.clearpath.servlet;

import et.clearpath.dao.UserDao;
import et.clearpath.model.ApiException;
import et.clearpath.model.LoginRequest;
import et.clearpath.model.PublicUser;
import et.clearpath.util.AuthUtil;
import et.clearpath.util.JsonUtil;
import et.clearpath.util.PasswordUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;

/**
 * {@code POST /api/auth/login}.
 */
@WebServlet(name = "LoginServlet", urlPatterns = "/api/auth/login")
public class LoginServlet extends HttpServlet {

  private final UserDao userDao = new UserDao();

  @Override
  protected void doPost(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    LoginRequest body = JsonUtil.read(request, LoginRequest.class);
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
        throw new ApiException(
            HttpServletResponse.SC_UNAUTHORIZED,
            "University ID or password is incorrect.");
      }
      PublicUser user = account.user();
      if (!user.isActive()) {
        throw new ApiException(
            HttpServletResponse.SC_FORBIDDEN,
            "This account is disabled.");
      }
      AuthUtil.setAuthCookie(response, AuthUtil.createToken(user));
      JsonUtil.writeOk(response, user);
    } catch (SQLException exception) {
      throw new ApiException(
          HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
          "Could not sign you in. Try again.");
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
}
