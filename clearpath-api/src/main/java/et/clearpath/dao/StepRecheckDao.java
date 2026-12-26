package et.clearpath.dao;

import et.clearpath.config.DbConfig;
import et.clearpath.model.ClearanceStep;
import et.clearpath.model.StepDecisionResult;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;

/**
 * Resets a single rejected clearance step back to {@code PENDING} for its owner
 * and records {@code RECHECK_REQUESTED} in {@code audit_log} within one transaction.
 */
public class StepRecheckDao {

  public static final String AUDIT_ACTION = "RECHECK_REQUESTED";
  public static final String AUDIT_ENTITY_TYPE = "clearance_step";

  private static final int MAX_DETAIL_LENGTH = 500;
  private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

  public StepDecisionResult requestRecheck(long stepId, long studentId) throws SQLException {
    try (Connection connection = DbConfig.getConnection()) {
      boolean previousAutoCommit = connection.getAutoCommit();
      connection.setAutoCommit(false);
      try {
        LockedStep locked = lockStep(connection, stepId);
        if (locked == null) {
          throw new StepNotFoundException();
        }
        if (locked.studentId() != studentId) {
          throw new StepForbiddenException();
        }
        if (!isActiveRequest(locked.requestStatus())) {
          throw new StepConflictException("This clearance request is no longer active.");
        }
        if (!"REJECTED".equals(locked.stepStatus())) {
          throw new StepConflictException("Only a rejected step can be sent for a re-check.");
        }

        resetStepToPending(connection, stepId);
        insertAuditLog(connection, studentId, stepId, buildAuditDetail(locked));
        ClearanceStep updated = readStep(connection, stepId);

        connection.commit();
        return new StepDecisionResult(locked.requestId(), locked.requestStatus(), updated);
      } catch (SQLException | RuntimeException exception) {
        rollbackQuietly(connection);
        throw exception;
      } finally {
        connection.setAutoCommit(previousAutoCommit);
      }
    }
  }

  private LockedStep lockStep(Connection connection, long stepId) throws SQLException {
    String sql = """
        SELECT s.id, s.request_id, s.status AS step_status, s.comment AS previous_comment,
               o.name AS office_name, r.status AS request_status, r.student_id
        FROM clearance_steps s
        JOIN clearance_requests r ON r.id = s.request_id
        JOIN offices o ON o.id = s.office_id
        WHERE s.id = ?
        FOR UPDATE OF s, r
        """;
    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, stepId);
      try (ResultSet rows = statement.executeQuery()) {
        if (!rows.next()) {
          return null;
        }
        return new LockedStep(
            rows.getLong("id"),
            rows.getLong("request_id"),
            rows.getLong("student_id"),
            rows.getString("office_name"),
            rows.getString("step_status"),
            rows.getString("request_status"),
            rows.getString("previous_comment"));
      }
    }
  }

  private void resetStepToPending(Connection connection, long stepId) throws SQLException {
    String sql = """
        UPDATE clearance_steps
        SET status = 'PENDING', reviewer_id = NULL, comment = NULL, decided_at = NULL
        WHERE id = ? AND status = 'REJECTED'
        """;
    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, stepId);
      if (statement.executeUpdate() != 1) {
        throw new StepConflictException("Only a rejected step can be sent for a re-check.");
      }
    }
  }

  private void insertAuditLog(
      Connection connection, long actorId, long stepId, String detail) throws SQLException {
    String sql = """
        INSERT INTO audit_log (actor_id, action, entity_type, entity_id, detail)
        VALUES (?, ?, ?, ?, ?)
        """;
    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, actorId);
      statement.setString(2, AUDIT_ACTION);
      statement.setString(3, AUDIT_ENTITY_TYPE);
      statement.setLong(4, stepId);
      statement.setString(5, detail);
      statement.executeUpdate();
    }
  }

  private ClearanceStep readStep(Connection connection, long stepId) throws SQLException {
    String sql = """
        SELECT s.id, s.office_id, o.name, o.type, s.status, s.comment, s.decided_at
        FROM clearance_steps s
        JOIN offices o ON o.id = s.office_id
        WHERE s.id = ?
        """;
    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, stepId);
      try (ResultSet rows = statement.executeQuery()) {
        if (!rows.next()) {
          throw new SQLException("The updated clearance step could not be read.");
        }
        return new ClearanceStep(
            rows.getLong("id"),
            rows.getLong("office_id"),
            rows.getString("name"),
            rows.getString("type"),
            rows.getString("status"),
            rows.getString("comment"),
            null,
            formatTime(rows.getTimestamp("decided_at")));
      }
    }
  }

  private static String buildAuditDetail(LockedStep step) {
    String base = step.previousComment() == null || step.previousComment().isBlank()
        ? "Student requested re-check for " + step.officeName() + "."
        : "Student requested re-check for " + step.officeName()
            + ". Previous reason: " + step.previousComment().trim();
    return base.length() <= MAX_DETAIL_LENGTH ? base : base.substring(0, MAX_DETAIL_LENGTH);
  }

  private static boolean isActiveRequest(String status) {
    return "SUBMITTED".equals(status)
        || "IN_PROGRESS".equals(status)
        || "READY_FOR_REGISTRAR".equals(status);
  }

  private static String formatTime(Timestamp value) {
    return value == null ? null : ISO.format(value.toLocalDateTime());
  }

  private static void rollbackQuietly(Connection connection) {
    try {
      connection.rollback();
    } catch (SQLException ignored) {
      // The caller still sees the original failure.
    }
  }

  private record LockedStep(
      long id,
      long requestId,
      long studentId,
      String officeName,
      String stepStatus,
      String requestStatus,
      String previousComment) {
  }

  public static final class StepNotFoundException extends SQLException {
    public StepNotFoundException() {
      super("That clearance step was not found.");
    }
  }

  public static final class StepForbiddenException extends SQLException {
    public StepForbiddenException() {
      super("You can only request a re-check on your own clearance request.");
    }
  }

  public static final class StepConflictException extends SQLException {
    public StepConflictException(String message) {
      super(message);
    }
  }
}
