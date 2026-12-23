package et.clearpath.service;

import et.clearpath.model.ApiException;
import et.clearpath.model.SubmitRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.util.Set;
import java.util.regex.Pattern;

/**
 * Checks a student submit body before anything is saved.
 */
public final class SubmitRequestValidator {

  public static final Set<String> TYPES = Set.of("semester-end", "graduation", "withdrawal");
  private static final Pattern ACADEMIC_YEAR = Pattern.compile("^20\\d{2}$");

  private SubmitRequestValidator() {
  }

  public static ValidSubmit validate(SubmitRequest body) {
    if (body == null) {
      throw bad("Send the form as JSON.");
    }

    String type = body.getType() == null ? "" : body.getType().trim().toLowerCase();
    if (!TYPES.contains(type)) {
      throw bad("Choose semester-end, graduation, or withdrawal.");
    }

    String academicYear = body.getAcademicYear() == null ? "" : body.getAcademicYear().trim();
    if (!ACADEMIC_YEAR.matcher(academicYear).matches()) {
      throw bad("Enter the academic year as four digits, like 2026.");
    }

    return new ValidSubmit(type, academicYear);
  }

  private static ApiException bad(String message) {
    return new ApiException(HttpServletResponse.SC_BAD_REQUEST, message);
  }

  public record ValidSubmit(String type, String academicYear) {
  }
}
