package et.clearpath.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NotificationMessagesTest {

  @Test
  void rejectKeepsTheOfficeAndTheReason() {
    assertEquals(
        "Library rejected your clearance: Unreturned item",
        NotificationMessages.rejected("Library", "Unreturned item"));
  }

  @Test
  void approveRecheckAndCompleteStayShort() {
    assertEquals("Dormitory approved your clearance.", NotificationMessages.approved("Dormitory"));
    assertEquals("Cafeteria is waiting for a re-check.", NotificationMessages.rechecked("Cafeteria"));
    assertEquals(
        "Your clearance is complete. Code CP-2026-AB12CD.",
        NotificationMessages.completed("CP-2026-AB12CD"));
  }

  @Test
  void clipsALongRejectReasonToTheColumnLimit() {
    String reason = "x".repeat(500);
    String message = NotificationMessages.rejected("Library", reason);
    assertEquals(500, message.length());
    assertTrue(message.startsWith("Library rejected your clearance: "));
  }
}
