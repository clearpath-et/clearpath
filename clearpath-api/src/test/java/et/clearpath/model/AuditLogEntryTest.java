package et.clearpath.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuditLogEntryTest {

  @Test
  void buildsStandardEntriesForEveryDecisionAction() {
    AuditLogEntry approved = AuditLogEntry.stepApproved(2L, 10L, "Library", "  All clear ");
    assertEquals(2L, approved.actorId());
    assertEquals(AuditLogEntry.ACTION_STEP_APPROVED, approved.action());
    assertEquals(AuditLogEntry.ENTITY_CLEARANCE_STEP, approved.entityType());
    assertEquals(10L, approved.entityId());
    assertEquals("Library step approved. Note: All clear", approved.detail());

    AuditLogEntry rejected = AuditLogEntry.stepRejected(2L, 10L, "Library", "1 unreturned book");
    assertEquals(AuditLogEntry.ACTION_STEP_REJECTED, rejected.action());
    assertEquals("Library step rejected. Reason: 1 unreturned book", rejected.detail());

    AuditLogEntry recheck = AuditLogEntry.recheckRequested(7L, 10L, "Library", "1 unreturned book");
    assertEquals(AuditLogEntry.ACTION_RECHECK_REQUESTED, recheck.action());
    assertEquals(
        "Student requested re-check for Library. Previous reason: 1 unreturned book",
        recheck.detail());

    AuditLogEntry finalized = AuditLogEntry.requestFinalized(6L, 1L, "Issued certificate");
    assertEquals(AuditLogEntry.ACTION_REQUEST_FINALIZED, finalized.action());
    assertEquals(AuditLogEntry.ENTITY_CLEARANCE_REQUEST, finalized.entityType());
    assertEquals(1L, finalized.entityId());
    assertEquals("Registrar finalized request. Note: Issued certificate", finalized.detail());
  }

  @Test
  void truncatesDetailAndNormalizesBlankValues() {
    String longReason = "x".repeat(AuditLogEntry.MAX_DETAIL_LENGTH + 50);
    AuditLogEntry entry = AuditLogEntry.stepRejected(2L, 10L, "Dormitory", longReason);
    assertEquals(AuditLogEntry.MAX_DETAIL_LENGTH, entry.detail().length());

    AuditLogEntry blank = new AuditLogEntry(
        2L, "  STEP_APPROVED ", " clearance_step ", 10L, "   ");
    assertEquals("STEP_APPROVED", blank.action());
    assertEquals("clearance_step", blank.entityType());
    assertNull(blank.detail());
  }

  @Test
  void rejectsInvalidActionEntityTypeOrEntityId() {
    assertThrows(IllegalArgumentException.class,
        () -> new AuditLogEntry(1L, " ", "clearance_step", 10L, null));
    assertThrows(IllegalArgumentException.class,
        () -> new AuditLogEntry(1L, "STEP_APPROVED", "", 10L, null));
    assertThrows(IllegalArgumentException.class,
        () -> new AuditLogEntry(1L, "STEP_APPROVED", "clearance_step", 0L, null));
    assertThrows(IllegalArgumentException.class,
        () -> AuditLogEntry.stepApproved(0L, 10L, "Library", null));
    assertThrows(IllegalArgumentException.class,
        () -> new AuditLogEntry(1L, "A".repeat(65), "clearance_step", 10L, null));
  }

  @Test
  void picksTheAuditActionFromTheStepDecision() {
    assertEquals(AuditLogEntry.ACTION_STEP_APPROVED,
        AuditLogEntry.stepDecision("APPROVED", 2L, 10L, "Library", null).action());
    assertEquals(AuditLogEntry.ACTION_STEP_REJECTED,
        AuditLogEntry.stepDecision("REJECTED", 2L, 10L, "Library", "Overdue").action());
    assertThrows(IllegalArgumentException.class,
        () -> AuditLogEntry.stepDecision("PENDING", 2L, 10L, "Library", null));
  }

  @Test
  void marksShortenedDetailWithoutSplittingAnEmoji() {
    String prefix = "Library step rejected. Reason: ";
    String reason = "x".repeat(AuditLogEntry.MAX_DETAIL_LENGTH - 4 - prefix.length())
        + "😀".repeat(10);

    String detail = AuditLogEntry.stepRejected(2L, 10L, "Library", reason).detail();

    assertTrue(detail.endsWith("x..."));
    assertTrue(detail.length() <= AuditLogEntry.MAX_DETAIL_LENGTH);
  }
}
