package et.clearpath.service;

import et.clearpath.dao.UserDao;
import et.clearpath.model.ApiException;
import et.clearpath.model.PublicUser;
import et.clearpath.model.RegisterRequest;
import et.clearpath.util.PasswordUtil;
import jakarta.servlet.http.HttpServletResponse;

import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;

/**
 * Creates a student account and returns the public profile.
 */
public class RegisterService {

  private final UserDao userDao = new UserDao();

  public PublicUser register(RegisterRequest body) {
    RegisterValidator.ValidRegister valid = RegisterValidator.validate(body);
    try {
      if (!userDao.departmentExists(valid.departmentId())) {
        throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, "Select a department that exists.");
      }
      if (userDao.universityIdTaken(valid.universityId())) {
        throw new ApiException(
            HttpServletResponse.SC_BAD_REQUEST,
            "University ID is already registered.");
      }
      if (userDao.emailTaken(valid.email())) {
        throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, "Email is already registered.");
      }
      String hash = PasswordUtil.hash(valid.password());
      return userDao.insertStudent(
          valid.universityId(),
          valid.fullName(),
          valid.email(),
          valid.phone(),
          hash,
          valid.departmentId());
    } catch (SQLIntegrityConstraintViolationException exception) {
      throw duplicate(exception);
    } catch (SQLException exception) {
      if (exception.getCause() instanceof SQLIntegrityConstraintViolationException cause) {
        throw duplicate(cause);
      }
      throw new ApiException(
          HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
          "Could not create the account. Try again.");
    }
  }

  private static ApiException duplicate(SQLException exception) {
    String message = exception.getMessage() == null ? "" : exception.getMessage().toLowerCase();
    if (message.contains("email")) {
      return new ApiException(HttpServletResponse.SC_BAD_REQUEST, "Email is already registered.");
    }
    return new ApiException(
        HttpServletResponse.SC_BAD_REQUEST,
        "University ID is already registered.");
  }
}
