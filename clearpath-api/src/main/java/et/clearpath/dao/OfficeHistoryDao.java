package et.clearpath.dao;

import et.clearpath.config.DbConfig;
import et.clearpath.model.OfficeDecision;
import et.clearpath.model.OfficeHistory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads one office's past decisions for the student on a queue row.
 */
public class OfficeHistoryDao {

  static final int MAX_ROWS = 50;

  private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

  public VisibleRequest findVisibleRequest(long requestId) throws SQLException {
    String sql = """
        SELECT r.id, r.student_id, u.full_name, u.university_id, u.department_id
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
        return new VisibleRequest(
            rows.getLong("id"),
            rows.getLong("student_id"),
            rows.getString("full_name"),
            rows.getString("university_id"),
            rows.getObject("department_id", Long.class));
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

  public OfficeHistory findForOffice(
      long studentId,
      long officeId,
      String studentName,
      String universityId,
      String officeName) throws SQLException {
    String sql = """
        SELECT r.id AS request_id, r.academic_year, r.type, s.status, s.comment, s.decided_at,
               reviewer.full_name AS reviewer_name
        FROM clearance_steps s
        JOIN clearance_requests r ON r.id = s.request_id
        LEFT JOIN users reviewer ON reviewer.id = s.reviewer_id
        WHERE r.student_id = ?
          AND s.office_id = ?
          AND s.status IN ('APPROVED', 'REJECTED')
        ORDER BY s.decided_at DESC NULLS LAST, s.id DESC
        LIMIT ?
        """;
    List<OfficeDecision> decisions = new ArrayList<>();
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, studentId);
      statement.setLong(2, officeId);
      statement.setInt(3, MAX_ROWS);
      try (ResultSet rows = statement.executeQuery()) {
        while (rows.next()) {
          decisions.add(new OfficeDecision(
              rows.getLong("request_id"),
              rows.getString("academic_year"),
              rows.getString("type"),
              rows.getString("status"),
              rows.getString("comment"),
              formatTime(rows.getTimestamp("decided_at")),
              rows.getString("reviewer_name")));
        }
      }
    }
    return new OfficeHistory(studentName, universityId, officeName, decisions);
  }

  private static String formatTime(Timestamp value) {
    return value == null ? null : ISO.format(value.toLocalDateTime());
  }

  public record VisibleRequest(
      long requestId,
      long studentId,
      String studentName,
      String universityId,
      Long departmentId) {
  }
}
