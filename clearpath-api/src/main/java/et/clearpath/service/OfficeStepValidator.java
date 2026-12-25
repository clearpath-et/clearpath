package et.clearpath.service;

import et.clearpath.model.ApiException;
import et.clearpath.model.StepDecisionRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.util.Locale;

/**
 * Validates step queue filters and approve/reject payloads before touching the database.
 */
final class OfficeStepValidator {

  static final int MAX_COMMENT_LENGTH = 500;
  static final String BAD_STATUS = "Status must be PENDING, APPROVED, REJECTED, or ALL.";
  static final String REASON_REQUIRED = "Enter a reason before rejecting this step.";
  static final String COMMENT_TOO_LONG = "Comment must be 500 characters or fewer.";

  private OfficeStepValidator() {
  }

  static String normalizeStatus(String raw) {
    if (raw == null || raw.isBlank()) {
      return "PENDING";
    }
    String normalized = raw.trim().toUpperCase(Locale.ROOT);
    return switch (normalized) {
      case "PENDING", "APPROVED", "REJECTED", "ALL" -> normalized;
      default -> throw badRequest(BAD_STATUS);
    };
  }

  static String normalizeApproveComment(StepDecisionRequest body) {
    if (body == null || body.getComment() == null) {
      return null;
    }
    String trimmed = body.getComment().trim();
    if (trimmed.isEmpty()) {
      return null;
    }
    requireLength(trimmed);
    return trimmed;
  }

  static String requireRejectReason(StepDecisionRequest body) {
    String raw = null;
    if (body != null) {
      if (body.getReason() != null && !body.getReason().isBlank()) {
        raw = body.getReason();
      } else if (body.getComment() != null && !body.getComment().isBlank()) {
        raw = body.getComment();
      }
    }
    if (raw == null) {
      throw badRequest(REASON_REQUIRED);
    }
    String trimmed = raw.trim();
    requireLength(trimmed);
    return trimmed;
  }

  private static void requireLength(String text) {
    if (text.length() > MAX_COMMENT_LENGTH) {
      throw badRequest(COMMENT_TOO_LONG);
    }
  }

  private static ApiException badRequest(String message) {
    return new ApiException(HttpServletResponse.SC_BAD_REQUEST, message);
  }
}
