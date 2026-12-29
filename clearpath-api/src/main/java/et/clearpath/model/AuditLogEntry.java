package et.clearpath.model;

/**
 * Represents one row written to {@code audit_log} inside a decision transaction.
 */
public record AuditLogEntry(
    Long actorId,
    String action,
    String entityType,
    long entityId,
    String detail) {

  public static final String ACTION_STEP_APPROVED = "STEP_APPROVED";
  public static final String ACTION_STEP_REJECTED = "STEP_REJECTED";
  public static final String ACTION_RECHECK_REQUESTED = "RECHECK_REQUESTED";
  public static final String ACTION_REQUEST_FINALIZED = "REQUEST_FINALIZED";

  public static final String ENTITY_CLEARANCE_STEP = "clearance_step";
  public static final String ENTITY_CLEARANCE_REQUEST = "clearance_request";

  public static final int MAX_DETAIL_LENGTH = 500;
  public static final int MAX_NAME_LENGTH = 64;

  public AuditLogEntry {
    if (actorId != null && actorId < 1) {
      throw new IllegalArgumentException("Audit actor id must be positive.");
    }
    if (action == null || action.isBlank()) {
      throw new IllegalArgumentException("Audit action is required.");
    }
    if (entityType == null || entityType.isBlank()) {
      throw new IllegalArgumentException("Audit entity type is required.");
    }
    if (entityId < 1) {
      throw new IllegalArgumentException("Audit entity id must be positive.");
    }
    action = action.trim();
    entityType = entityType.trim();
    if (action.length() > MAX_NAME_LENGTH || entityType.length() > MAX_NAME_LENGTH) {
      throw new IllegalArgumentException(
          "Audit action and entity type must be 64 characters or fewer.");
    }
    detail = normalizeDetail(detail);
  }

  /** Builds the audit row for an {@code APPROVED} or {@code REJECTED} step decision. */
  public static AuditLogEntry stepDecision(
      String decisionStatus, long actorId, long stepId, String officeName, String comment) {
    if ("APPROVED".equals(decisionStatus)) {
      return stepApproved(actorId, stepId, officeName, comment);
    }
    if ("REJECTED".equals(decisionStatus)) {
      return stepRejected(actorId, stepId, officeName, comment);
    }
    throw new IllegalArgumentException("A step decision must be APPROVED or REJECTED.");
  }

  public static AuditLogEntry stepApproved(
      long actorId, long stepId, String officeName, String comment) {
    String label = officeLabel(officeName);
    String message = hasText(comment)
        ? label + " step approved. Note: " + comment.trim()
        : label + " step approved.";
    return new AuditLogEntry(
        actorId, ACTION_STEP_APPROVED, ENTITY_CLEARANCE_STEP, stepId, message);
  }

  public static AuditLogEntry stepRejected(
      long actorId, long stepId, String officeName, String reason) {
    String label = officeLabel(officeName);
    String message = hasText(reason)
        ? label + " step rejected. Reason: " + reason.trim()
        : label + " step rejected.";
    return new AuditLogEntry(
        actorId, ACTION_STEP_REJECTED, ENTITY_CLEARANCE_STEP, stepId, message);
  }

  public static AuditLogEntry recheckRequested(
      long actorId, long stepId, String officeName, String previousReason) {
    String label = officeLabel(officeName);
    String message = hasText(previousReason)
        ? "Student requested re-check for " + label + ". Previous reason: " + previousReason.trim()
        : "Student requested re-check for " + label + ".";
    return new AuditLogEntry(
        actorId, ACTION_RECHECK_REQUESTED, ENTITY_CLEARANCE_STEP, stepId, message);
  }

  public static AuditLogEntry requestFinalized(long actorId, long requestId, String note) {
    String message = hasText(note)
        ? "Registrar finalized request. Note: " + note.trim()
        : "Registrar finalized request.";
    return new AuditLogEntry(
        actorId, ACTION_REQUEST_FINALIZED, ENTITY_CLEARANCE_REQUEST, requestId, message);
  }

  private static String normalizeDetail(String raw) {
    if (raw == null) {
      return null;
    }
    String trimmed = raw.trim();
    if (trimmed.isEmpty()) {
      return null;
    }
    if (trimmed.length() <= MAX_DETAIL_LENGTH) {
      return trimmed;
    }
    int end = MAX_DETAIL_LENGTH - 3;
    if (Character.isHighSurrogate(trimmed.charAt(end - 1))) {
      end--;
    }
    return trimmed.substring(0, end).stripTrailing() + "...";
  }

  private static String officeLabel(String officeName) {
    return hasText(officeName) ? officeName.trim() : "Office";
  }

  private static boolean hasText(String value) {
    return value != null && !value.isBlank();
  }
}
