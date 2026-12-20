package et.clearpath.servlet;

import et.clearpath.dao.UserDao;
import et.clearpath.model.ApiException;
import et.clearpath.model.RegisterRequest;
import et.clearpath.util.JsonUtil;
import et.clearpath.util.PasswordUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.util.regex.Pattern;

/**
 * {@code POST /api/auth/register}.
 */
@WebServlet(name = "RegisterServlet", urlPatterns = "/api/auth/register")
public class RegisterServlet extends HttpServlet {

  private static final Pattern PHONE = Pattern.compile("^(?:\\+251 9\\d{8}|07\\d{8})$");
  private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

  private final UserDao userDao = new UserDao();

  @Override
  protected void doPost(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    RegisterRequest body = JsonUtil.read(request, RegisterRequest.class);
    String universityId = required(body.getUniversityId(), "Enter your university ID.");
    String fullName = required(body.getFullName(), "Enter your full name.");
    String email = required(body.getEmail(), "Enter your email.");
    String phone = required(body.getPhone(), "Enter your phone number.");
    String password = body.getPassword() == null ? "" : body.getPassword();
    Long departmentId = body.getDepartmentId();

    if (universityId.length() > 32) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, "University ID is too long.");
    }
    if (fullName.length() < 2) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, "Enter your full name.");
    }
    if (!EMAIL.matcher(email).matches()) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, "Enter a valid email.");
    }
    if (!PHONE.matcher(phone).matches()) {
      throw new ApiException(
          HttpServletResponse.SC_BAD_REQUEST,
          "Enter a phone number like +251 9XXXXXXXX or 07XXXXXXXX.");
    }
    try {
      PasswordUtil.requireLength(password);
    } catch (IllegalArgumentException exception) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, exception.getMessage());
    }
    if (departmentId == null || departmentId < 1) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, "Select your department.");
    }

    try {
      if (!userDao.departmentExists(departmentId)) {
        throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, "Select a department that exists.");
      }
      if (userDao.universityIdTaken(universityId)) {
        throw new ApiException(
            HttpServletResponse.SC_BAD_REQUEST,
            "University ID is already registered.");
      }
      if (userDao.emailTaken(email)) {
        throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, "Email is already registered.");
      }
      String hash = PasswordUtil.hash(password);
      JsonUtil.writeOk(
          response,
          userDao.insertStudent(universityId, fullName, email, phone, hash, departmentId));
    } catch (SQLException exception) {
      throw new ApiException(
          HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
          "Could not create the account. Try again.");
    }
  }

  private static String required(String value, String message) {
    if (value == null || value.isBlank()) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, message);
    }
    return value.trim();
  }
}
