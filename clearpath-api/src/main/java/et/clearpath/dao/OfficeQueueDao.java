package et.clearpath.dao;

import et.clearpath.config.DbConfig;
import et.clearpath.model.OfficeQueueEntry;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Lists clearance steps visible to one office or department.
 */
public class OfficeQueueDao {

  static final int FIRST_PAGE_SIZE = 100;

  private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

  public List<OfficeQueueEntry> findForOffice(
      long officeId, String search, String status) throws SQLException {
    return findQueue(officeId, null, search, status);
  }

  public List<OfficeQueueEntry> findForDepartment(
      long departmentId, String search, String status) throws SQLException {
    return findQueue(null, departmentId, search, status);
  }

  private List<OfficeQueueEntry> findQueue(
      Long officeId, Long departmentId, String search, String status) throws SQLException {
    String scope = departmentId == null
        ? "s.office_id = ?"
        : "o.type = 'DEPARTMENT' AND u.department_id = ?";
    String sql = """
        SELECT s.id AS step_id, r.id AS request_id, u.full_name AS student_name,
               u.university_id, d.name AS department_name, o.name AS office_name,
               o.type AS office_type, r.type AS request_type, r.academic_year,
               s.status, s.comment, r.submitted_at
        FROM clearance_steps s
        JOIN clearance_requests r ON r.id = s.request_id
        JOIN users u ON u.id = r.student_id
        LEFT JOIN departments d ON d.id = u.department_id
        JOIN offices o ON o.id = s.office_id
        WHERE %s
          AND r.status IN ('SUBMITTED', 'IN_PROGRESS', 'READY_FOR_REGISTRAR', 'COMPLETED')
          AND (? = 'ALL' OR s.status = ?)
          AND (? = '' OR u.full_name LIKE ? ESCAPE '!' OR u.university_id LIKE ? ESCAPE '!')
        ORDER BY r.submitted_at DESC, r.id DESC, s.id DESC
        LIMIT %d
        """.formatted(scope, FIRST_PAGE_SIZE);

    List<OfficeQueueEntry> entries = new ArrayList<>();
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, departmentId == null ? officeId : departmentId);
      statement.setString(2, status);
      statement.setString(3, status);
      statement.setString(4, search);
      String searchPattern = "%" + escapeLike(search) + "%";
      statement.setString(5, searchPattern);
      statement.setString(6, searchPattern);
      try (ResultSet rows = statement.executeQuery()) {
        while (rows.next()) {
          entries.add(new OfficeQueueEntry(
              rows.getLong("step_id"),
              rows.getLong("request_id"),
              rows.getString("student_name"),
              rows.getString("university_id"),
              rows.getString("department_name"),
              rows.getString("office_name"),
              rows.getString("office_type"),
              rows.getString("request_type"),
              rows.getString("academic_year"),
              rows.getString("status"),
              rows.getString("comment"),
              formatTime(rows.getTimestamp("submitted_at"))));
        }
      }
    }
    return entries;
  }

  private static String escapeLike(String value) {
    return value.replace("!", "!!").replace("%", "!%").replace("_", "!_");
  }

  private static String formatTime(Timestamp value) {
    return value == null ? null : ISO.format(value.toLocalDateTime());
  }
}
