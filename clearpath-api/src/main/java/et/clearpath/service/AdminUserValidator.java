package et.clearpath.service;

import et.clearpath.filter.RolePaths;
import et.clearpath.model.AdminUserRequest;
import et.clearpath.model.ApiException;
import et.clearpath.model.Office;
import et.clearpath.util.PasswordUtil;
import jakarta.servlet.http.HttpServletResponse;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Checks an admin create or edit body before anything is saved.
 */
final class AdminUserValidator {

  private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
  private static final Set<String> ROLES = Set.of(
      RolePaths.STUDENT,
      RolePaths.OFFICE_STAFF,
      RolePaths.DEPARTMENT_HEAD,
      RolePaths.REGISTRAR,
      RolePaths.ADMIN);
  private static final Set<String> STAFF_OFFICES = Set.of("LIBRARY", "DORMITORY", "CAFETERIA");

  private AdminUserValidator() {
  }

  static ValidUser validate(AdminUserRequest body, boolean passwordRequired) {
    if (body == null) {
      throw bad("Send the form as JSON.");
    }
    String universityId = required(body.getUniversityId(), "Enter a university ID.");
    String fullName = required(body.getFullName(), "Enter a full name.");
    String email = required(body.getEmail(), "Enter an email.");
    String phone = required(body.getPhone(), "Enter a phone number.");
    String role = required(body.getRole(), "Choose a role.").toUpperCase(Locale.ROOT);
    String password = body.getPassword() == null ? "" : body.getPassword();

    if (universityId.length() > 32) {
      throw bad("University ID is too long.");
    }
    if (fullName.length() < 2 || fullName.length() > 160) {
      throw bad("Enter a full name.");
    }
    if (!EMAIL.matcher(email).matches() || email.length() > 255) {
      throw bad("Enter a valid email.");
    }
    if (!RegisterValidator.PHONE.matcher(phone).matches()) {
      throw bad("Enter a phone number like +251 9XXXXXXXX or 07XXXXXXXX.");
    }
    if (!ROLES.contains(role)) {
      throw bad("Choose a valid role.");
    }
    if (passwordRequired || !password.isBlank()) {
      try {
        PasswordUtil.requireLength(password);
      } catch (IllegalArgumentException exception) {
        throw bad(exception.getMessage());
      }
      if (password.length() > 128) {
        throw bad("Password is too long.");
      }
    } else {
      password = null;
    }

    return new ValidUser(
        universityId,
        fullName,
        email,
        phone,
        password,
        role,
        body.getDepartmentId(),
        body.getOfficeId());
  }

  static Assignment assignment(String role, Long departmentId, Office office) {
    if (RolePaths.STUDENT.equals(role)) {
      if (departmentId == null || departmentId < 1) {
        throw bad("Select a department.");
      }
      if (office != null) {
        throw bad("A student is not assigned to an office.");
      }
      return new Assignment(departmentId, null);
    }
    if (RolePaths.OFFICE_STAFF.equals(role)) {
      if (office == null || !STAFF_OFFICES.contains(office.getType())) {
        throw bad("Assign office staff to Library, Dormitory, or Cafeteria.");
      }
      if (departmentId != null) {
        throw bad("Office staff are not assigned to a department.");
      }
      return new Assignment(null, office.getId());
    }
    if (RolePaths.DEPARTMENT_HEAD.equals(role)) {
      if (departmentId == null || departmentId < 1) {
        throw bad("Select a department.");
      }
      if (office == null || !"DEPARTMENT".equals(office.getType())) {
        throw bad("Assign the department head to the Department office.");
      }
      return new Assignment(departmentId, office.getId());
    }
    if (RolePaths.REGISTRAR.equals(role)) {
      if (office == null || !"REGISTRAR".equals(office.getType())) {
        throw bad("Assign the registrar to the Registrar office.");
      }
      if (departmentId != null) {
        throw bad("The registrar is not assigned to a department.");
      }
      return new Assignment(null, office.getId());
    }
    if (departmentId != null || office != null) {
      throw bad("An admin is not assigned to a department or office.");
    }
    return new Assignment(null, null);
  }

  private static String required(String value, String message) {
    if (value == null || value.isBlank()) {
      throw bad(message);
    }
    return value.trim();
  }

  private static ApiException bad(String message) {
    return new ApiException(HttpServletResponse.SC_BAD_REQUEST, message);
  }

  record ValidUser(
      String universityId,
      String fullName,
      String email,
      String phone,
      String password,
      String role,
      Long departmentId,
      Long officeId) {
  }

  record Assignment(Long departmentId, Long officeId) {
  }
}
