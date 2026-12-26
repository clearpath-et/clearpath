package et.clearpath.dao;

import et.clearpath.config.DbConfig;
import et.clearpath.model.AuditLogEntry;
import et.clearpath.model.ClearanceStep;
import et.clearpath.model.OfficeStepItem;
import et.clearpath.model.StepDecisionResult;
import et.clearpath.model.StepReviewer;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads office-scoped clearance steps and saves approve/reject decisions atomically.
 */
public class OfficeStepDao {

  static final int MAX_ROWS = 100;

  private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

  private final AuditLogDao auditLogDao;

  public OfficeStepDao() {
    this(new AuditLogDao());
  }

  OfficeStepDao(AuditLogDao auditLogDao) {
    this.auditLogDao = auditLogDao;
  }

  public List<OfficeStepItem> findForOffice(long officeId, String status) throws SQLException {
    return list(officeId, null, status);
  }

  public List<OfficeStepItem> findForDepartment(long departmentId, String status)
      throws SQLException {
    return list(null, departmentId, status);
  }

  public StoredStep findForDecision(long stepId) throws SQLException {
    String sql = """
        SELECT s.id, s.request_id, s.office_id, o.type AS office_type, s.status AS step_status,
               r.status AS request_status, u.department_id AS student_department_id
        FROM clearance_steps s
        JOIN offices o ON o.id = s.office_id
        JOIN clearance_requests r ON r.id = s.request_id
        JOIN users u ON u.id = r.student_id
        WHERE s.id = ?
        """;
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, stepId);
      try (ResultSet rows = statement.executeQuery()) {
        if (!rows.next()) {
          return null;
        }
        return new StoredStep(
            rows.getLong("id"),
            rows.getLong("request_id"),
            rows.getLong("office_id"),
            rows.getString("office_type"),
            rows.getString("step_status"),
            rows.getString("request_status"),
            rows.getObject("student_department_id", Long.class));
      }
    }
  }

  public StepDecisionResult decide(
      long stepId,
      long reviewerId,
      String decisionStatus,
      String comment,
      OwnershipCheck ownershipCheck) throws SQLException {
    try (Connection connection = DbConfig.getConnection()) {
      boolean previousAutoCommit = connection.getAutoCommit();
      connection.setAutoCommit(false);
      try {
        LockedStep locked = lockStep(connection, stepId);
        if (locked == null) {
          throw new StepNotFoundException();
        }
        StoredStep step = locked.step();
        if (ownershipCheck == null || !ownershipCheck.allows(step)) {
          throw new StepForbiddenException();
        }
        if (!isActiveRequest(step.requestStatus())) {
          throw new StepConflictException("This clearance request is no longer active.");
        }
        if (!"PENDING".equals(step.stepStatus())) {
          throw new StepConflictException("This clearance step has already been decided.");
        }

        updateStep(connection, stepId, step.officeId(), reviewerId, decisionStatus, comment);
        AuditLogEntry auditEntry = "APPROVED".equals(decisionStatus)
            ? AuditLogEntry.stepApproved(reviewerId, stepId, locked.officeName(), comment)
            : AuditLogEntry.stepRejected(reviewerId, stepId, locked.officeName(), comment);
        auditLogDao.record(connection, auditEntry);
        String requestStatus = step.requestStatus();
        if ("APPROVED".equals(decisionStatus)
            && allStepsApproved(connection, step.requestId())
            && ("SUBMITTED".equals(requestStatus) || "IN_PROGRESS".equals(requestStatus))) {
          markReadyForRegistrar(connection, step.requestId());
          requestStatus = "READY_FOR_REGISTRAR";
        }

        ClearanceStep updated = readStep(connection, stepId);
        connection.commit();
        return new StepDecisionResult(step.requestId(), requestStatus, updated);
      } catch (SQLException | RuntimeException exception) {
        rollbackQuietly(connection);
        throw exception;
      } finally {
        connection.setAutoCommit(previousAutoCommit);
      }
    }
  }

  private List<OfficeStepItem> list(Long officeId, Long departmentId, String status)
      throws SQLException {
    String scope = departmentId == null
        ? "s.office_id = ?"
        : "o.type = 'DEPARTMENT' AND u.department_id = ?";
    String sql = """
        SELECT s.id, s.request_id, u.full_name AS student_name, u.university_id,
               d.name AS department_name, r.type AS request_type, r.academic_year,
               r.status AS request_status, r.submitted_at,
               s.office_id, o.name AS office_name, o.type AS office_type,
               s.status, s.comment, s.decided_at,
               rev.id AS reviewer_id, rev.full_name AS reviewer_name
        FROM clearance_steps s
        JOIN clearance_requests r ON r.id = s.request_id
        JOIN users u ON u.id = r.student_id
        LEFT JOIN departments d ON d.id = u.department_id
        JOIN offices o ON o.id = s.office_id
        LEFT JOIN users rev ON rev.id = s.reviewer_id
        WHERE %s
          AND r.status IN ('SUBMITTED', 'IN_PROGRESS', 'READY_FOR_REGISTRAR', 'COMPLETED')
          AND (? = 'ALL' OR s.status = ?)
        ORDER BY r.submitted_at DESC NULLS LAST, r.id DESC, s.id DESC
        LIMIT ?
        """.formatted(scope);
    List<OfficeStepItem> items = new ArrayList<>();
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, departmentId == null ? officeId : departmentId);
      statement.setString(2, status);
      statement.setString(3, status);
      statement.setInt(4, MAX_ROWS);
      try (ResultSet rows = statement.executeQuery()) {
        while (rows.next()) {
          items.add(new OfficeStepItem(
              rows.getLong("id"),
              rows.getLong("request_id"),
              rows.getString("student_name"),
              rows.getString("university_id"),
              rows.getString("department_name"),
              rows.getString("request_type"),
              rows.getString("academic_year"),
              rows.getString("request_status"),
              formatTime(rows.getTimestamp("submitted_at")),
              rows.getLong("office_id"),
              rows.getString("office_name"),
              rows.getString("office_type"),
              rows.getString("status"),
              rows.getString("comment"),
              readReviewer(rows),
              formatTime(rows.getTimestamp("decided_at"))));
        }
      }
    }
    return items;
  }

  private LockedStep lockStep(Connection connection, long stepId) throws SQLException {
    String sql = """
        SELECT s.id, s.request_id, s.office_id, o.name AS office_name, o.type AS office_type,
               s.status AS step_status, r.status AS request_status,
               u.department_id AS student_department_id
        FROM clearance_steps s
        JOIN offices o ON o.id = s.office_id
        JOIN clearance_requests r ON r.id = s.request_id
        JOIN users u ON u.id = r.student_id
        WHERE s.id = ?
        FOR UPDATE OF s, r
        FOR SHARE OF o, u
        """;
    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, stepId);
      try (ResultSet rows = statement.executeQuery()) {
        if (!rows.next()) {
          return null;
        }
        StoredStep step = new StoredStep(
            rows.getLong("id"),
            rows.getLong("request_id"),
            rows.getLong("office_id"),
            rows.getString("office_type"),
            rows.getString("step_status"),
            rows.getString("request_status"),
            rows.getObject("student_department_id", Long.class));
        return new LockedStep(step, rows.getString("office_name"));
      }
    }
  }

  private void updateStep(
      Connection connection,
      long stepId,
      long officeId,
      long reviewerId,
      String decisionStatus,
      String comment)
      throws SQLException {
    String sql = """
        UPDATE clearance_steps
        SET status = ?, reviewer_id = ?, comment = ?, decided_at = NOW()
        WHERE id = ? AND office_id = ? AND status = 'PENDING'
        """;
    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setString(1, decisionStatus);
      statement.setLong(2, reviewerId);
      statement.setString(3, comment);
      statement.setLong(4, stepId);
      statement.setLong(5, officeId);
      if (statement.executeUpdate() != 1) {
        throw new SQLException("The clearance step could not be updated.");
      }
    }
  }

  private boolean allStepsApproved(Connection connection, long requestId) throws SQLException {
    String sql = """
        SELECT COUNT(*)
        FROM clearance_steps
        WHERE request_id = ? AND status <> 'APPROVED'
        """;
    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, requestId);
      try (ResultSet rows = statement.executeQuery()) {
        rows.next();
        return rows.getInt(1) == 0;
      }
    }
  }

  private void markReadyForRegistrar(Connection connection, long requestId) throws SQLException {
    String sql = """
        UPDATE clearance_requests
        SET status = 'READY_FOR_REGISTRAR'
        WHERE id = ?
        """;
    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, requestId);
      if (statement.executeUpdate() != 1) {
        throw new SQLException("The request status could not be updated.");
      }
    }
  }

  private ClearanceStep readStep(Connection connection, long stepId) throws SQLException {
    String sql = """
        SELECT s.id, s.office_id, o.name, o.type, s.status, s.comment, s.decided_at,
               u.id AS reviewer_id, u.full_name AS reviewer_name
        FROM clearance_steps s
        JOIN offices o ON o.id = s.office_id
        LEFT JOIN users u ON u.id = s.reviewer_id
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
            readReviewer(rows),
            formatTime(rows.getTimestamp("decided_at")));
      }
    }
  }

  private static StepReviewer readReviewer(ResultSet rows) throws SQLException {
    Long reviewerId = rows.getObject("reviewer_id", Long.class);
    return reviewerId == null
        ? null
        : new StepReviewer(reviewerId, rows.getString("reviewer_name"));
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

  private record LockedStep(StoredStep step, String officeName) {
  }

  @FunctionalInterface
  public interface OwnershipCheck {
    boolean allows(StoredStep step);
  }

  public record StoredStep(
      long id,
      long requestId,
      long officeId,
      String officeType,
      String stepStatus,
      String requestStatus,
      Long studentDepartmentId) {
  }

  public static final class StepNotFoundException extends SQLException {
    public StepNotFoundException() {
      super("That clearance step was not found.");
    }
  }

  public static final class StepForbiddenException extends SQLException {
    public StepForbiddenException() {
      super("You cannot access clearance steps for another office.");
    }
  }

  public static final class StepConflictException extends SQLException {
    public StepConflictException(String message) {
      super(message);
    }
  }
}
