package et.clearpath.dao;

import et.clearpath.config.DbConfig;
import et.clearpath.model.ClearanceRequest;
import et.clearpath.model.ClearanceStep;
import et.clearpath.model.StepReviewer;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Creates a request and one pending step for every non-registrar office.
 */
public class ClearanceRequestDao {

  static final List<String> REQUIRED_STEP_TYPES = List.of(
      "LIBRARY", "DORMITORY", "CAFETERIA", "DEPARTMENT");

  private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

  public boolean hasActiveRequest(long studentId, String academicYear) throws SQLException {
    String sql = """
        SELECT 1
        FROM clearance_requests
        WHERE student_id = ? AND academic_year = ?
          AND status NOT IN ('COMPLETED', 'CANCELLED')
        """;
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, studentId);
      statement.setString(2, academicYear);
      try (ResultSet rows = statement.executeQuery()) {
        return rows.next();
      }
    }
  }

  public List<ClearanceRequest> findByStudent(long studentId) throws SQLException {
    String sql = """
        SELECT id
        FROM clearance_requests
        WHERE student_id = ?
        ORDER BY id DESC
        """;
    List<Long> ids = new ArrayList<>();
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, studentId);
      try (ResultSet rows = statement.executeQuery()) {
        while (rows.next()) {
          ids.add(rows.getLong("id"));
        }
      }
      List<ClearanceRequest> requests = new ArrayList<>();
      for (Long id : ids) {
        requests.add(readRequest(connection, id));
      }
      return requests;
    }
  }

  public StoredRequest findById(long requestId) throws SQLException {
    String sql = """
        SELECT r.id, r.student_id, u.department_id
        FROM clearance_requests r
        JOIN users u ON u.id = r.student_id
        WHERE r.id = ?
        """;
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, requestId);
      try (ResultSet rows = statement.executeQuery()) {
        if (!rows.next()) {
          return null;
        }
        Long departmentId = rows.getObject("department_id", Long.class);
        return new StoredRequest(
            rows.getLong("student_id"),
            departmentId,
            readRequest(connection, requestId));
      }
    }
  }

  public boolean requestHasOffice(long requestId, long officeId) throws SQLException {
    String sql = """
        SELECT 1
        FROM clearance_steps
        WHERE request_id = ? AND office_id = ?
        """;
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, requestId);
      statement.setLong(2, officeId);
      try (ResultSet rows = statement.executeQuery()) {
        return rows.next();
      }
    }
  }

  public ClearanceRequest submit(long studentId, String type, String academicYear)
      throws SQLException {
    try (Connection connection = DbConfig.getConnection()) {
      boolean previousAutoCommit = connection.getAutoCommit();
      connection.setAutoCommit(false);
      try {
        if (hasActiveRequest(connection, studentId, academicYear)) {
          throw new ActiveRequestExistsException();
        }

        List<OfficeRow> offices = loadStepOffices(connection);
        long requestId = insertDraft(connection, studentId, type, academicYear);
        insertPendingSteps(connection, requestId, offices);
        markSubmitted(connection, requestId);
        markInProgress(connection, requestId);

        ClearanceRequest created = readRequest(connection, requestId);
        if (created.getSteps().size() != offices.size()) {
          throw new SQLException("Every campus office step must be saved.");
        }

        connection.commit();
        return created;
      } catch (SQLException | RuntimeException exception) {
        rollbackQuietly(connection);
        throw exception;
      } finally {
        connection.setAutoCommit(previousAutoCommit);
      }
    }
  }

  private boolean hasActiveRequest(Connection connection, long studentId, String academicYear)
      throws SQLException {
    String sql = """
        SELECT 1
        FROM clearance_requests
        WHERE student_id = ? AND academic_year = ?
          AND status NOT IN ('COMPLETED', 'CANCELLED')
        FOR UPDATE
        """;
    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, studentId);
      statement.setString(2, academicYear);
      try (ResultSet rows = statement.executeQuery()) {
        return rows.next();
      }
    }
  }

  private List<OfficeRow> loadStepOffices(Connection connection) throws SQLException {
    String sql = """
        SELECT id, name, type
        FROM offices
        WHERE type <> 'REGISTRAR'
        ORDER BY CASE type
          WHEN 'LIBRARY' THEN 1
          WHEN 'DORMITORY' THEN 2
          WHEN 'CAFETERIA' THEN 3
          WHEN 'DEPARTMENT' THEN 100
          ELSE 50
        END, id
        """;
    List<OfficeRow> offices = new ArrayList<>();
    try (PreparedStatement statement = connection.prepareStatement(sql);
         ResultSet rows = statement.executeQuery()) {
      while (rows.next()) {
        offices.add(new OfficeRow(
            rows.getLong("id"), rows.getString("name"), rows.getString("type")));
      }
    }
    for (String required : REQUIRED_STEP_TYPES) {
      boolean found = offices.stream().anyMatch(office -> required.equals(office.type()));
      if (!found) {
        throw new SQLException("The default clearance offices are not set up.");
      }
    }
    return offices;
  }

  private long insertDraft(Connection connection, long studentId, String type, String academicYear)
      throws SQLException {
    String sql = """
        INSERT INTO clearance_requests (student_id, type, academic_year, status)
        VALUES (?, ?, ?, 'DRAFT')
        """;
    try (PreparedStatement statement =
             connection.prepareStatement(sql, new String[] {"id"})) {
      statement.setLong(1, studentId);
      statement.setString(2, type);
      statement.setString(3, academicYear);
      statement.executeUpdate();
      try (ResultSet keys = statement.getGeneratedKeys()) {
        if (!keys.next()) {
          throw new SQLException("The request id was not created.");
        }
        return keys.getLong(1);
      }
    } catch (SQLException exception) {
      if (SqlErrors.uniqueViolation(exception) && isActiveYearConflict(exception)) {
        throw new ActiveRequestExistsException(exception);
      }
      throw exception;
    }
  }

  private void insertPendingSteps(
      Connection connection, long requestId, List<OfficeRow> offices) throws SQLException {
    String sql = """
        INSERT INTO clearance_steps (request_id, office_id, status)
        VALUES (?, ?, 'PENDING')
        """;
    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      for (OfficeRow office : offices) {
        statement.setLong(1, requestId);
        statement.setLong(2, office.id());
        statement.addBatch();
      }
      int[] written = statement.executeBatch();
      if (written.length != offices.size()) {
        throw new SQLException("The office steps were not saved.");
      }
      for (int count : written) {
        if (count == Statement.EXECUTE_FAILED) {
          throw new SQLException("An office step could not be saved.");
        }
      }
    }
  }

  private void markSubmitted(Connection connection, long requestId) throws SQLException {
    String sql = """
        UPDATE clearance_requests
        SET status = 'SUBMITTED', submitted_at = NOW()
        WHERE id = ?
        """;
    updateStatus(connection, sql, requestId);
  }

  private void markInProgress(Connection connection, long requestId) throws SQLException {
    String sql = "UPDATE clearance_requests SET status = 'IN_PROGRESS' WHERE id = ?";
    updateStatus(connection, sql, requestId);
  }

  private void updateStatus(Connection connection, String sql, long requestId) throws SQLException {
    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, requestId);
      if (statement.executeUpdate() != 1) {
        throw new SQLException("The request status could not be updated.");
      }
    }
  }

  private ClearanceRequest readRequest(Connection connection, long requestId) throws SQLException {
    String requestSql = """
        SELECT r.id, r.type, r.academic_year, r.status, r.submitted_at, c.verification_code
        FROM clearance_requests r
        LEFT JOIN certificates c ON c.request_id = r.id
        WHERE r.id = ?
        """;
    try (PreparedStatement statement = connection.prepareStatement(requestSql)) {
      statement.setLong(1, requestId);
      try (ResultSet rows = statement.executeQuery()) {
        if (!rows.next()) {
          throw new SQLException("The saved request could not be read.");
        }
        return new ClearanceRequest(
            rows.getLong("id"),
            rows.getString("type"),
            rows.getString("academic_year"),
            rows.getString("status"),
            formatTime(rows.getTimestamp("submitted_at")),
            readSteps(connection, requestId),
            rows.getString("verification_code"));
      }
    }
  }

  private List<ClearanceStep> readSteps(Connection connection, long requestId) throws SQLException {
    String sql = """
        SELECT s.id, s.office_id, o.name, o.type, s.status, s.comment, s.decided_at,
               u.id AS reviewer_id, u.full_name AS reviewer_name
        FROM clearance_steps s
        JOIN offices o ON o.id = s.office_id
        LEFT JOIN users u ON u.id = s.reviewer_id
        WHERE s.request_id = ?
        ORDER BY CASE o.type
          WHEN 'LIBRARY' THEN 1
          WHEN 'DORMITORY' THEN 2
          WHEN 'CAFETERIA' THEN 3
          WHEN 'DEPARTMENT' THEN 100
          ELSE 50
        END, o.id
        """;
    List<ClearanceStep> steps = new ArrayList<>();
    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, requestId);
      try (ResultSet rows = statement.executeQuery()) {
        while (rows.next()) {
          Long reviewerId = rows.getObject("reviewer_id", Long.class);
          StepReviewer reviewer = reviewerId == null
              ? null
              : new StepReviewer(reviewerId, rows.getString("reviewer_name"));
          steps.add(new ClearanceStep(
              rows.getLong("id"),
              rows.getLong("office_id"),
              rows.getString("name"),
              rows.getString("type"),
              rows.getString("status"),
              rows.getString("comment"),
              reviewer,
              formatTime(rows.getTimestamp("decided_at"))));
        }
      }
    }
    return steps;
  }

  private static String formatTime(Timestamp value) {
    return value == null ? null : ISO.format(value.toLocalDateTime());
  }

  private static boolean isActiveYearConflict(SQLException exception) {
    String message = exception.getMessage() == null ? "" : exception.getMessage().toLowerCase();
    return message.contains("uq_requests_active_student_year");
  }

  private static void rollbackQuietly(Connection connection) {
    try {
      connection.rollback();
    } catch (SQLException ignored) {
      // The caller still sees the original failure.
    }
  }

  private record OfficeRow(long id, String name, String type) {
  }

  public record StoredRequest(long studentId, Long departmentId, ClearanceRequest request) {
  }

  public static final class ActiveRequestExistsException extends SQLException {
    public ActiveRequestExistsException() {
      super("An active request already exists for this academic year.");
    }

    public ActiveRequestExistsException(Throwable cause) {
      super("An active request already exists for this academic year.", cause);
    }
  }
}
