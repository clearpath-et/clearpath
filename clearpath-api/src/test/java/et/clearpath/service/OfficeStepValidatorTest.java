package et.clearpath.service;

import com.google.gson.Gson;
import et.clearpath.model.ApiException;
import et.clearpath.model.StepDecisionRequest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OfficeStepValidatorTest {

  private static final Gson GSON = new Gson();

  @Test
  void statusDefaultsToPendingAndAcceptsAllowedValues() {
    assertEquals("PENDING", OfficeStepValidator.normalizeStatus(null));
    assertEquals("PENDING", OfficeStepValidator.normalizeStatus("   "));
    assertEquals("APPROVED", OfficeStepValidator.normalizeStatus("approved"));
    assertEquals("REJECTED", OfficeStepValidator.normalizeStatus(" Rejected "));
    assertEquals("ALL", OfficeStepValidator.normalizeStatus("all"));
  }

  @Test
  void invalidStatusReturns400() {
    ApiException error = assertThrows(
        ApiException.class, () -> OfficeStepValidator.normalizeStatus("WAITING"));
    assertEquals(400, error.getStatus());
    assertEquals(OfficeStepValidator.BAD_STATUS, error.getMessage());
  }

  @Test
  void approveCommentIsOptionalAndTrimmed() {
    assertNull(OfficeStepValidator.normalizeApproveComment(null));
    assertNull(OfficeStepValidator.normalizeApproveComment(body("{}")));
    assertNull(OfficeStepValidator.normalizeApproveComment(body("{\"comment\":\"   \"}")));
    assertEquals(
        "Books returned.",
        OfficeStepValidator.normalizeApproveComment(body("{\"comment\":\"  Books returned.  \"}")));
  }

  @Test
  void rejectRequiresNonBlankReasonOrComment() {
    ApiException missing = assertThrows(
        ApiException.class, () -> OfficeStepValidator.requireRejectReason(null));
    ApiException blankReason = assertThrows(
        ApiException.class,
        () -> OfficeStepValidator.requireRejectReason(body("{\"reason\":\"   \"}")));
    ApiException blankComment = assertThrows(
        ApiException.class,
        () -> OfficeStepValidator.requireRejectReason(body("{\"comment\":\"\"}")));

    assertEquals(400, missing.getStatus());
    assertEquals(OfficeStepValidator.REASON_REQUIRED, missing.getMessage());
    assertEquals(400, blankReason.getStatus());
    assertEquals(400, blankComment.getStatus());
  }

  @Test
  void rejectAcceptsReasonOrCommentAndChecksMaxLength() {
    assertEquals(
        "Unpaid fine",
        OfficeStepValidator.requireRejectReason(body("{\"reason\":\"  Unpaid fine  \"}")));
    assertEquals(
        "Missing ID card",
        OfficeStepValidator.requireRejectReason(body("{\"comment\":\"Missing ID card\"}")));

    String tooLong = "x".repeat(OfficeStepValidator.MAX_COMMENT_LENGTH + 1);
    ApiException error = assertThrows(
        ApiException.class,
        () -> OfficeStepValidator.requireRejectReason(body("{\"reason\":\"" + tooLong + "\"}")));
    assertEquals(400, error.getStatus());
    assertEquals(OfficeStepValidator.COMMENT_TOO_LONG, error.getMessage());
  }

  private static StepDecisionRequest body(String json) {
    return GSON.fromJson(json, StepDecisionRequest.class);
  }
}
