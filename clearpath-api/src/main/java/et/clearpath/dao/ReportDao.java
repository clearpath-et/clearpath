package et.clearpath.dao;

import et.clearpath.config.DbConfig;
import et.clearpath.model.OfficePending;
import et.clearpath.model.ReportSummary;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Counts requests for the admin report.
 */
public class ReportDao {

  public ReportSummary summary() throws SQLException {
    try (Connection connection = DbConfig.getConnection()) {
      int total = count(connection,
          "SELECT COUNT(*) FROM clearance_requests WHERE status <> 'DRAFT'");
      int pending = count(connection, """
          SELECT COUNT(*) FROM clearance_requests r
          WHERE r.status IN ('SUBMITTED', 'IN_PROGRESS', 'READY_FOR_REGISTRAR')
            AND NOT EXISTS (
              SELECT 1 FROM clearance_steps s
              WHERE s.request_id = r.id AND s.status = 'REJECTED'
            )
          """);
      int rejected = count(connection, """
          SELECT COUNT(DISTINCT r.id) FROM clearance_requests r
          JOIN clearance_steps s ON s.request_id = r.id
          WHERE s.status = 'REJECTED'
            AND r.status NOT IN ('COMPLETED', 'CANCELLED', 'DRAFT')
          """);
      int completed = count(connection,
          "SELECT COUNT(*) FROM clearance_requests WHERE status = 'COMPLETED'");
      return new ReportSummary(total, pending, rejected, completed, pendingByOffice(connection));
    }
  }

  private int count(Connection connection, String sql) throws SQLException {
    try (PreparedStatement statement = connection.prepareStatement(sql);
         ResultSet rows = statement.executeQuery()) {
      rows.next();
      return rows.getInt(1);
    }
  }

  private List<OfficePending> pendingByOffice(Connection connection) throws SQLException {
    String sql = """
        SELECT o.id, o.name, COUNT(r.id) AS pending
        FROM offices o
        LEFT JOIN clearance_steps s
          ON s.office_id = o.id AND s.status = 'PENDING'
        LEFT JOIN clearance_requests r
          ON r.id = s.request_id
         AND r.status IN ('SUBMITTED', 'IN_PROGRESS', 'READY_FOR_REGISTRAR')
        GROUP BY o.id, o.name
        ORDER BY o.id
        """;
    List<OfficePending> offices = new ArrayList<>();
    try (PreparedStatement statement = connection.prepareStatement(sql);
         ResultSet rows = statement.executeQuery()) {
      while (rows.next()) {
        offices.add(new OfficePending(
            rows.getLong("id"),
            rows.getString("name"),
            rows.getInt("pending")));
      }
    }
    return offices;
  }
}
