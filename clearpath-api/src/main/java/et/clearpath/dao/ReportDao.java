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
 * Counts clearance requests and the requests waiting at each office.
 *
 * <p>Totals and office counts come from one SQL statement, so every number in the
 * summary describes the same moment in the database.
 */
public class ReportDao {

  static final String SUMMARY_SQL = """
      WITH requests AS (
        SELECT r.id,
               r.status,
               r.status IN ('SUBMITTED', 'IN_PROGRESS', 'READY_FOR_REGISTRAR') AS active,
               EXISTS (
                 SELECT 1 FROM clearance_steps s
                 WHERE s.request_id = r.id AND s.status = 'REJECTED'
               ) AS has_rejection
        FROM clearance_requests r
        WHERE r.status <> 'DRAFT'
      ),
      totals AS (
        SELECT
          COUNT(*) AS total,
          COUNT(*) FILTER (WHERE active AND NOT has_rejection) AS pending,
          COUNT(*) FILTER (WHERE active AND has_rejection) AS rejected,
          COUNT(*) FILTER (WHERE status = 'COMPLETED') AS completed
        FROM requests
      ),
      waiting AS (
        SELECT s.office_id, s.request_id
        FROM clearance_steps s
        JOIN requests r ON r.id = s.request_id
        JOIN offices o ON o.id = s.office_id
        WHERE s.status = 'PENDING'
          AND r.active
          AND o.type <> 'REGISTRAR'
        UNION ALL
        -- Registrar has no step row. A request waits there once every office approved.
        SELECT o.id, r.id
        FROM offices o
        JOIN requests r ON r.status = 'READY_FOR_REGISTRAR'
        WHERE o.type = 'REGISTRAR'
      ),
      by_office AS (
        SELECT o.id,
               o.name,
               COUNT(w.request_id) AS pending,
               CASE o.type
                 WHEN 'LIBRARY' THEN 1
                 WHEN 'DORMITORY' THEN 2
                 WHEN 'CAFETERIA' THEN 3
                 WHEN 'DEPARTMENT' THEN 4
                 WHEN 'REGISTRAR' THEN 100
                 ELSE 50
               END AS position
        FROM offices o
        LEFT JOIN waiting w ON w.office_id = o.id
        GROUP BY o.id, o.name, o.type
      )
      SELECT t.total, t.pending, t.rejected, t.completed,
             b.id AS office_id, b.name AS office_name, b.pending AS office_pending
      FROM totals t
      LEFT JOIN by_office b ON TRUE
      ORDER BY b.position, b.id
      """;

  public ReportSummary summary() throws SQLException {
    try (Connection connection = DbConfig.getConnection()) {
      return summary(connection);
    }
  }

  ReportSummary summary(Connection connection) throws SQLException {
    try (PreparedStatement statement = connection.prepareStatement(SUMMARY_SQL);
         ResultSet rows = statement.executeQuery()) {
      if (!rows.next()) {
        throw new SQLException("The report summary query returned no rows.");
      }
      int total = rows.getInt("total");
      int pending = rows.getInt("pending");
      int rejected = rows.getInt("rejected");
      int completed = rows.getInt("completed");

      List<OfficePending> offices = new ArrayList<>();
      do {
        long officeId = rows.getLong("office_id");
        if (!rows.wasNull()) {
          offices.add(new OfficePending(
              officeId,
              rows.getString("office_name"),
              rows.getInt("office_pending")));
        }
      } while (rows.next());

      return new ReportSummary(total, pending, rejected, completed, offices);
    }
  }
}
