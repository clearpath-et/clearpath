package et.clearpath.dao;

import et.clearpath.config.DbConfig;
import et.clearpath.model.Certificate;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;

/**
 * Reads certificate records joined with student, request, and issuer details.
 */
public class CertificateDao {

  private static final DateTimeFormatter ISO_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

  private static final String BASE_SQL = """
      SELECT c.id,
             c.request_id,
             c.student_id,
             s.full_name AS student_name,
             s.university_id,
             COALESCE(d.name, '') AS department_name,
             cr.type AS request_type,
             cr.academic_year,
             cr.status AS request_status,
             c.verification_code,
             c.file_path,
             c.issued_by,
             issuer.full_name AS issuer_name,
             c.issued_at
      FROM certificates c
      JOIN clearance_requests cr ON cr.id = c.request_id
      JOIN users s ON s.id = c.student_id
      LEFT JOIN departments d ON d.id = s.department_id
      JOIN users issuer ON issuer.id = c.issued_by
      """;

  public Certificate findById(long certificateId) throws SQLException {
    return findOne(BASE_SQL + "WHERE c.id = ?", certificateId);
  }

  public Certificate findByRequestId(long requestId) throws SQLException {
    return findOne(BASE_SQL + "WHERE c.request_id = ?", requestId);
  }

  private Certificate findOne(String sql, long id) throws SQLException {
    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setLong(1, id);
      try (ResultSet rows = statement.executeQuery()) {
        if (!rows.next()) {
          return null;
        }
        return mapRow(rows);
      }
    }
  }

  private static Certificate mapRow(ResultSet rows) throws SQLException {
    Timestamp issuedAt = rows.getTimestamp("issued_at");
    String issuedAtStr = issuedAt == null ? "" : issuedAt.toLocalDateTime().format(ISO_FORMAT);
    return new Certificate(
        rows.getLong("id"),
        rows.getLong("request_id"),
        rows.getLong("student_id"),
        rows.getString("student_name"),
        rows.getString("university_id"),
        rows.getString("department_name"),
        rows.getString("request_type"),
        rows.getString("academic_year"),
        rows.getString("request_status"),
        rows.getString("verification_code"),
        rows.getString("file_path"),
        rows.getLong("issued_by"),
        rows.getString("issuer_name"),
        issuedAtStr);
  }
}
