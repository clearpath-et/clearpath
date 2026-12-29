package et.clearpath.service;

import et.clearpath.model.ApiException;
import et.clearpath.model.CreateUserRequest;
import et.clearpath.model.UpdateUserStatusRequest;
import et.clearpath.util.AuthUtil;
import et.clearpath.util.PasswordUtil;
import jakarta.servlet.http.HttpServletResponse;

import java.util.Set;
import java.util.regex.Pattern;

/**
 * Authorization and input validation for admin user management.
 */
public class AdminUserService {

  private static final Pattern PHONE = Pattern.compile("^(?:\\+251 9\\d{8}|07\\d{8})$");
  private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
  private static final Set<String> VALID_ROLES = Set.of(
      "STUDENT",
      "OFFICE_STAFF",
      "DEPARTMENT_HEAD",
      "REGISTRAR",
      "ADMIN");
  private static final Set<String> OFFICE_ROLES = Set.of(
      "OFFICE_STAFF",
      "DEPARTMENT_HEAD",
      "REGISTRAR");

  public void requireAdmin(AuthUtil.AuthUser actor) {
    if (actor == null) {
      throw new ApiException(HttpServletResponse.SC_UNAUTHORIZED, "Sign in to continue.");
    }
    if (!"ADMIN".equals(actor.role())) {
      throw new ApiException(
          HttpServletResponse.SC_FORBIDDEN,
          "Only admins can manage users.");
    }
  }

  public ValidatedCreateUser validateCreate(CreateUserRequest body) {
    if (body == null) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, "Send the form as JSON.");
    }
    String universityId = required(body.getUniversityId(), "Enter a university ID.");
    String fullName = required(body.getFullName(), "Enter a full name.");
    String email = required(body.getEmail(), "Enter an email.");
    String phone = required(body.getPhone(), "Enter a phone number.");
    String password = body.getPassword() == null ? "" : body.getPassword();
    String role = required(body.getRole(), "Select a role.").toUpperCase();

    if (universityId.length() > 32) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, "University ID is too long.");
    }
    if (fullName.length() < 2) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, "Enter a full name.");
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
    if (!VALID_ROLES.contains(role)) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, "Select a valid role.");
    }

    Long officeId = body.getOfficeId();
    if (OFFICE_ROLES.contains(role) && (officeId == null || officeId < 1)) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, "Select an office for this role.");
    }
    if (officeId != null && officeId < 1) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, "Select a valid office.");
    }

    Long departmentId = body.getDepartmentId();
    if (departmentId != null && departmentId < 1) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, "Select a valid department.");
    }

    return new ValidatedCreateUser(
        universityId,
        fullName,
        email,
        phone,
        password,
        role,
        departmentId,
        officeId);
  }

  public boolean validateStatusUpdate(
      long targetUserId,
      AuthUtil.AuthUser actor,
      UpdateUserStatusRequest body) {
    if (body == null || body.getActive() == null) {
      throw new ApiException(
          HttpServletResponse.SC_BAD_REQUEST,
          "Specify whether the account should be active.");
    }
    boolean active = body.getActive();
    if (actor != null && targetUserId == actor.id() && !active) {
      throw new ApiException(
          HttpServletResponse.SC_BAD_REQUEST,
          "You cannot disable your own account.");
    }
    return active;
  }

  private static String required(String value, String message) {
    if (value == null || value.isBlank()) {
      throw new ApiException(HttpServletResponse.SC_BAD_REQUEST, message);
    }
    return value.trim();
  }

  public record ValidatedCreateUser(
      String universityId,
      String fullName,
      String email,
      String phone,
      String password,
      String role,
      Long departmentId,
      Long officeId) {
  }
}
