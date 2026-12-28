package et.clearpath.dao;

import et.clearpath.config.DbConfig;
import et.clearpath.model.CertificateSummary;
import et.clearpath.model.ClearanceRequestDetail;
import et.clearpath.model.ClearanceStepItem;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads clearance request details, office steps, and any issued certificate.
 */
public class ClearanceRequestDao {

  private static final DateTimeFormatter ISO_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

  public ClearanceRequestDetail findDetailById(long requestId) throws SQLException {
    String requestSql = """
        SELECT cr.id,
               cr.student_id,
               u.full_name AS student_name,
               u.university_id,
               cr.type,
               cr.academic_year,
               cr.status,
               cr.submitted_at,
               cr.completed_at,
               c.id AS cert_id,
               c.verification_code,
               c.issued_at
        FROM clearance_requests cr
        JOIN users u ON u.id = cr.student_id
        LEFT JOIN certificates c ON c.request_id = cr.id
        WHERE cr.id = ?
        """;

    try (Connection connection = DbConfig.getConnection();
         PreparedStatement statement = connection.prepareStatement(requestSql)) {
      statement.setLong(1, requestId);
      try (ResultSet rows = statement.executeQuery()) {
        if (!rows.next()) {
          return null;
        }
        List<ClearanceStepItem> steps = loadSteps(connection, requestId);
        long certId = rows.getLong("cert_id");
        CertificateSummary certificate = rows.wasNull()
            ? null
            : new CertificateSummary(
                certId,
                rows.getString("verification_code"),
                formatTimestamp(rows.getTimestamp("issued_at")));

        return new ClearanceRequestDetail(
            rows.getLong("id"),
            rows.getLong("student_id"),
            rows.getString("student_name"),
            rows.getString("university_id"),
            rows.getString("type"),
            rows.getString("academic_year"),
            rows.getString("status"),
            formatTimestamp(rows.getTimestamp("submitted_at")),
            formatTimestamp(rows.getTimestamp("completed_at")),
            steps,
            certificate);
      }
    }
  }

  private List<ClearanceStepItem> loadSteps(Connection connection, long requestId)
      throws SQLException {
    String stepsSql = """
        SELECT cs.id,
               cs.office_id,
               o.name AS office_name,
               o.type AS office_type,
               cs.status,
               cs.comment,
               cs.decided_at
        FROM clearance_steps cs
        JOIN offices o ON o.id = cs.office_id
        WHERE cs.request_id = ?
        ORDER BY o.id ASC
        """;
    List<ClearanceStepItem> steps = new ArrayList<>();
    try (PreparedStatement statement = connection.prepareStatement(stepsSql)) {
      statement.setLong(1, requestId);
      try (ResultSet rows = statement.executeQuery()) {
        while (rows.next()) {
          steps.add(new ClearanceStepItem(
              rows.getLong("id"),
              rows.getLong("office_id"),
              rows.getString("office_name"),
              rows.getString("office_type"),
              rows.getString("status"),
              rows.getString("comment"),
              formatTimestamp(rows.getTimestamp("decided_at"))));
        }
      }
    }
    return steps;
  }

  private static String formatTimestamp(Timestamp timestamp) {
    return timestamp == null ? null : timestamp.toLocalDateTime().format(ISO_FORMAT);
  }
}
