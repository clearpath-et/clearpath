package et.clearpath.util;

/**
 * Builds the student-facing text stored on a notification row.
 */
public final class NotificationMessages {

  static final int MAX_LENGTH = 500;

  private NotificationMessages() {
  }

  public static String approved(String officeName) {
    return clip(office(officeName) + " approved your clearance.");
  }

  public static String rejected(String officeName, String reason) {
    String detail = reason == null ? "" : reason.trim();
    if (detail.isEmpty()) {
      return clip(office(officeName) + " rejected your clearance.");
    }
    return clip(office(officeName) + " rejected your clearance: " + detail);
  }

  public static String rechecked(String officeName) {
    return clip(office(officeName) + " is waiting for a re-check.");
  }

  public static String completed(String verificationCode) {
    String code = verificationCode == null ? "" : verificationCode.trim();
    if (code.isEmpty()) {
      return "Your clearance is complete.";
    }
    return clip("Your clearance is complete. Code " + code + ".");
  }

  private static String office(String officeName) {
    if (officeName == null || officeName.isBlank()) {
      return "An office";
    }
    return officeName.trim();
  }

  private static String clip(String message) {
    if (message.length() <= MAX_LENGTH) {
      return message;
    }
    return message.substring(0, MAX_LENGTH);
  }
}
