package et.clearpath.service;

import et.clearpath.model.ApiException;
import et.clearpath.model.RegisterRequest;
import et.clearpath.util.PasswordUtil;
import jakarta.servlet.http.HttpServletResponse;

import java.util.regex.Pattern;

/**
 * Checks a student register body before anything is saved.
 */
public final class RegisterValidator {

  public static final Pattern PHONE = Pattern.compile("^(?:\\+251 9\\d{8}|07\\d{8})$");
  private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

  private RegisterValidator() {
  }

  public static ValidRegister validate(RegisterRequest body) {
    if (body == null) {
      throw bad("Send the form as JSON.");
    }
    String universityId = required(body.getUniversityId(), "Enter your university ID.");
    String fullName = required(body.getFullName(), "Enter your full name.");
    String email = required(body.getEmail(), "Enter your email.");
    String phone = required(body.getPhone(), "Enter your phone number.");
    String password = body.getPassword() == null ? "" : body.getPassword();
    Long departmentId = body.getDepartmentId();

    if (universityId.length() > 32) {
      throw bad("University ID is too long.");
    }
    if (fullName.length() < 2 || fullName.length() > 160) {
      throw bad("Enter your full name.");
    }
    if (!EMAIL.matcher(email).matches() || email.length() > 255) {
      throw bad("Enter a valid email.");
    }
    if (!PHONE.matcher(phone).matches()) {
      throw bad("Enter a phone number like +251 9XXXXXXXX or 07XXXXXXXX.");
    }
    try {
      PasswordUtil.requireLength(password);
    } catch (IllegalArgumentException exception) {
      throw bad(exception.getMessage());
    }
    if (password.length() > 128) {
      throw bad("Password is too long.");
    }
    if (departmentId == null || departmentId < 1) {
      throw bad("Select your department.");
    }

    return new ValidRegister(universityId, fullName, email, phone, departmentId, password);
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

  public record ValidRegister(
      String universityId,
      String fullName,
      String email,
      String phone,
      long departmentId,
      String password) {
  }
}
